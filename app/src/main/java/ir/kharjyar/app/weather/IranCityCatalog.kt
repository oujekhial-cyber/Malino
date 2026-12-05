package ir.kharjyar.app.weather

import android.content.Context
import java.text.Normalizer
import kotlinx.serialization.json.*

/** Local, selectable city identity; a name alone is not unique across provinces. */
data class IranianCity(val name: String, val latitude: Double?, val longitude: Double?)
data class IranianProvince(val name: String, val slug: String, val cities: List<IranianCity>)
data class IranianLocation(val province: IranianProvince, val city: IranianCity)

/** Match Persian/Arabic keyboard variants, diacritics, half-spaces and initial alef forms. */
fun normalizePlaceSearch(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFKC)
    .lowercase(java.util.Locale.ROOT)
    .mapNotNull { c -> when {
        c in '\u064B'..'\u065F' || c == '\u0670' || c.isWhitespace() || c == '\u200c' || c == '\u200d' -> null
        c == 'ي' || c == 'ى' -> 'ی'
        c == 'ك' -> 'ک'
        c == 'آ' || c == 'أ' || c == 'إ' || c == 'ٱ' -> 'ا'
        else -> c
    } }.joinToString("")

fun placeStartsWith(value: String, query: String): Boolean =
    normalizePlaceSearch(value).startsWith(normalizePlaceSearch(query))

object IranCityCatalog {
    private fun cleanProvince(value: String): String = when (value) {
        "چهارمحال وبختیاری" -> "چهارمحال و بختیاری"
        "سیستان وبلوچستان" -> "سیستان و بلوچستان"
        "کهگیلویه وبویراحمد" -> "کهگیلویه و بویراحمد"
        else -> value
    }

    fun parse(json: String): List<IranianProvince> = Json.parseToJsonElement(json.removePrefix("\uFEFF")).jsonArray.map { node ->
        val p = node.jsonObject
        val cities = p.getValue("cities").jsonArray.map { item ->
            val c = item.jsonObject
            IranianCity(c.getValue("name").jsonPrimitive.content,
                c["latitude"]?.jsonPrimitive?.doubleOrNull, c["longitude"]?.jsonPrimitive?.doubleOrNull)
        }.sortedBy { normalizePlaceSearch(it.name) }
        IranianProvince(cleanProvince(p.getValue("province").jsonPrimitive.content), p.getValue("slug").jsonPrimitive.content, cities)
    }.sortedBy { normalizePlaceSearch(it.name) }

    @Volatile private var cached: List<IranianProvince>? = null
    fun load(context: Context): List<IranianProvince> = cached ?: synchronized(this) {
        cached ?: context.applicationContext.assets.open("weather/iran_cities.json")
            .bufferedReader(Charsets.UTF_8).use { parse(it.readText()) }.also { cached = it }
    }

    /** Only infer legacy names when unambiguous; do not silently choose a same-named city. */
    fun find(provinces: List<IranianProvince>, city: String, province: String?): IranianLocation? {
        val pkey = province?.let(::normalizePlaceSearch)
        val candidates = provinces.filter { pkey == null || normalizePlaceSearch(it.name) == pkey }.flatMap { p ->
            p.cities.filter { normalizePlaceSearch(it.name) == normalizePlaceSearch(city) }.map { IranianLocation(p, it) }
        }
        return candidates.singleOrNull()
    }
}
