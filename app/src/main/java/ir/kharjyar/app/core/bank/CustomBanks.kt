package ir.kharjyar.app.core.bank

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.runtime.mutableIntStateOf
import ir.kharjyar.app.core.text.Digits
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/** Custom names and small PNG logos; stored privately and included in app backups. */
object CustomBanks {
    private const val PREFS = "custom_banks"
    private const val KEY = "entries"
    val revision = mutableIntStateOf(0)
    fun normalize(name: String) = Digits.normalizeForMatch(name).trim().lowercase()
    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun read(context: Context): JSONObject = runCatching { JSONObject(prefs(context).getString(KEY, "{}").orEmpty()) }.getOrElse { JSONObject() }
    fun names(context: Context): List<String> = read(context).keys().asSequence().toList().sorted()
    fun logo(context: Context, name: String): Bitmap? = runCatching {
        val data = read(context)
        val key = data.keys().asSequence().firstOrNull { normalize(it) == normalize(name) } ?: return null
        val bytes = Base64.decode(data.getString(key), Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
    fun export(context: Context): String = prefs(context).getString(KEY, "{}").orEmpty()
    fun mergeJson(backup: String?, current: String?): String {
        val merged = JSONObject(backup ?: "{}")
        val existing = JSONObject(current ?: "{}")
        existing.keys().forEach { key ->
            val previous = merged.keys().asSequence().firstOrNull { normalize(it) == normalize(key) }
            if (previous != null) merged.remove(previous)
            merged.put(key, existing.getString(key))
        }
        return merged.toString()
    }
    fun restore(context: Context, json: String) {
        val parsed = JSONObject(json)
        check(prefs(context).edit().putString(KEY, parsed.toString()).commit())
        revision.intValue++
    }
    fun encodeLogo(context: Context, uri: Uri): String {
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                require(out.size() + count <= 5_000_000) { "حجم تصویر باید کمتر از ۵ مگابایت باشد" }
                out.write(buffer, 0, count)
            }
            out.toByteArray()
        } ?: error("خواندن تصویر ممکن نشد")
        require(bytes.size <= 5_000_000) { "حجم تصویر باید کمتر از ۵ مگابایت باشد" }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "تصویر معتبر نیست" }
        var sample = 1
        while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: error("تصویر معتبر نیست")
        val output = ByteArrayOutputStream()
        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
        bitmap.recycle()
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }
    fun add(context: Context, name: String, encodedLogo: String) {
        val clean = name.trim()
        require(clean.isNotBlank() && clean.length <= 60 && encodedLogo.isNotBlank())
        val data = read(context)
        require(data.keys().asSequence().none { normalize(it) == normalize(clean) }) { "این بانک قبلاً اضافه شده است" }
        data.put(clean, encodedLogo)
        check(prefs(context).edit().putString(KEY, data.toString()).commit())
        revision.intValue++
    }
}
