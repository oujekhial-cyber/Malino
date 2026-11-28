package ir.kharjyar.app.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings

/**
 * درخواست معافیت از بهینه‌سازی باتری تا گیرنده پیامک در پس‌زمینه کار کند.
 * بدون این معافیت، رام‌های تهاجمی (MIUI/EMUI/One UI و…) پروسه بسته را
 * می‌کُشند و broadcast «پیامک رسید» به SmsReceiver نمی‌رسد. درخواست فقط
 * یک بار در هر نصب نشان داده می‌شود و در صورت نبود دیالوگ مستقیم، به
 * صفحه تنظیمات باتری می‌رود.
 */
object BatteryExemption {
    private const val PREFS = "battery_exemption"
    private const val KEY_ASKED = "asked"

    fun requestOnce(context: Context) {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_ASKED, false)) return
        prefs.edit().putBoolean(KEY_ASKED, true).apply()
        val pm = app.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        if (pm.isIgnoringBatteryOptimizations(app.packageName)) return
        val direct = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${app.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { app.startActivity(direct) }.onFailure {
            runCatching {
                app.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATIONS_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }
}
