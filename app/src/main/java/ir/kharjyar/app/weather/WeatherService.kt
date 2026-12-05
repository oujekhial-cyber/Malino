package ir.kharjyar.app.weather

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL

/** هواشناسی شهر انتخابی کاربر؛ بدون دسترسی به موقعیت گوشی. */
object WeatherService {
    private const val PREFS = "weather_cache"
    data class WeatherInfo(val temperature: String, val city: String, val icon: String, val code: Int = 0, val isDay: Boolean = true) {
        val displayText get() = "$icon $city $temperature"
    }

    private val cacheLock = Any()
    fun city(context: Context): String = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("city", "تهران") ?: "تهران"
    fun province(context: Context): String? = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("province", null)?.takeIf { it.isNotBlank() }
    fun setCity(context: Context, city: String, province: String? = null) = synchronized(cacheLock) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val normalized = city.trim().ifBlank { "تهران" }
        val normalizedProvince = province?.trim()?.takeIf { it.isNotBlank() }
        val edit = prefs.edit().putString("city", normalized).putLong("updated", 0)
        if (normalizedProvince == null) edit.remove("province") else edit.putString("province", normalizedProvince)
        // Cache is keyed by both province and city, including identically named cities.
        if (prefs.getString("city", "تهران") != normalized || prefs.getString("province", null) != normalizedProvince) {
            edit.remove("temperature").remove("resolved_city").remove("icon").remove("code").remove("is_day")
        }
        check(edit.commit()) { "Unable to save weather city" }
    }

    fun cached(context: Context): WeatherInfo? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val temp = p.getString("temperature", null) ?: return null
        return WeatherInfo(temp, p.getString("resolved_city", city(context)) ?: city(context), p.getString("icon", "☀️") ?: "☀️", p.getInt("code", 0), p.getBoolean("is_day", true))
    }

    suspend fun refresh(context: Context, force: Boolean = false): WeatherInfo? = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!force && System.currentTimeMillis() - prefs.getLong("updated", 0L) < 2 * 60 * 60 * 1000L) return@withContext cached(context)
        // در بروزرسانی دوره‌ای دیتابیس، نبود اینترنت نباید باعث timeout و بیدارماندن CPU شود.
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val network = connectivity.activeNetwork
        val online = network != null && connectivity.getNetworkCapabilities(network)
            ?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        if (!online) return@withContext if (force) null else cached(context)
        runCatching {
            val (requested, requestedProvince) = synchronized(cacheLock) { city(context) to province(context) }
            val selected = requestedProvince?.let { IranCityCatalog.find(IranCityCatalog.load(context), requested, it) ?: error("unknown city") }
            val latitude = selected?.city?.latitude
            val longitude = selected?.city?.longitude
            val (lat, lon, resolved) = if (selected != null && latitude != null && longitude != null) {
                Triple(latitude.toString(), longitude.toString(), selected.city.name)
            } else {
                val q = URLEncoder.encode(requested, "UTF-8")
                val suffix = if (selected == null) "count=1" else "count=100&countryCode=IR"
                val geo = get("https://geocoding-api.open-meteo.com/v1/search?name=$q&$suffix&language=fa&format=json")
                if (selected == null) {
                    // Previous manually entered cities continue to work until the user selects a new location.
                    val lat = Regex(""""latitude"\s*:\s*(-?\d+(?:\.\d+)?)""").find(geo)?.groupValues?.get(1) ?: error("city")
                    val lon = Regex(""""longitude"\s*:\s*(-?\d+(?:\.\d+)?)""").find(geo)?.groupValues?.get(1) ?: error("city")
                    val name = Regex(""""name"\s*:\s*"([^"]+)"""").find(geo)?.groupValues?.get(1) ?: requested
                    Triple(lat, lon, name)
                } else {
                    // A few catalogue entries have no coordinates; never pick a same-named city in another province.
                    val results = Json.parseToJsonElement(geo).jsonObject["results"]?.jsonArray ?: error("city")
                    val candidate = results.map { it.jsonObject }.firstOrNull { item ->
                        val admin = item["admin1"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        val name = item["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        item["country_code"]?.jsonPrimitive?.contentOrNull == "IR" &&
                            normalizePlaceSearch(name) == normalizePlaceSearch(selected.city.name) &&
                            (normalizePlaceSearch(admin) == normalizePlaceSearch(selected.province.name) ||
                                normalizePlaceSearch(admin.replace("-", " ")) == normalizePlaceSearch(selected.province.slug.replace("-", " ")))
                    } ?: error("city in province")
                    Triple(candidate.getValue("latitude").jsonPrimitive.content, candidate.getValue("longitude").jsonPrimitive.content, selected.city.name)
                }
            }
            val json = get("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code,is_day&timezone=auto")
            val value = Regex(""""temperature_2m"\s*:\s*(-?\d+(?:\.\d+)?)""").find(json)?.groupValues?.get(1)?.toDoubleOrNull() ?: error("temperature")
            val code = Regex(""""weather_code"\s*:\s*(\d+)""").find(json)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val isDay = Regex(""""is_day"\s*:\s*(\d+)""").find(json)?.groupValues?.get(1) != "0"
            val info = WeatherInfo("${value.toInt()}°", resolved, iconFor(code, isDay), code, isDay)
            synchronized(cacheLock) {
                if (city(context) == requested && province(context) == requestedProvince) {
                    prefs.edit().putString("temperature", info.temperature).putString("resolved_city", info.city)
                        .putString("icon", info.icon).putInt("code", code).putBoolean("is_day", isDay).putLong("updated", System.currentTimeMillis()).apply()
                    info
                } else null
            }
        }.getOrElse { if (force) null else cached(context) }
    }

    private fun get(address: String): String {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply { connectTimeout = 8_000; readTimeout = 8_000 }
        return connection.inputStream.bufferedReader().use { it.readText() }.also { connection.disconnect() }
    }

    internal fun iconFor(code: Int, isDay: Boolean = true): String = when (code) {
        0 -> if (isDay) "☀️" else "🌙"; 1, 2 -> if (isDay) "🌤️" else "☾☁"; 3 -> "☁️"; in 45..48 -> "🌫️"
        in 51..67, in 80..82 -> "🌧️"; in 71..77, in 85..86 -> "🌨️"; in 95..99 -> "⛈️"; else -> "🌡️"
    }
}
