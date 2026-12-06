package ir.kharjyar.app.core.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import ir.kharjyar.app.KharjYarApp
import ir.kharjyar.app.data.db.CivicMessageEntity
import ir.kharjyar.app.data.db.CivicMessageKind
import ir.kharjyar.app.notify.Notifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

/**
 * بازیابی پیامک‌های شهروندی (جریمه، قبض، بیمه، ابلاغیه) خوانده‌نشده‌ای که
 * SmsReceiver هنگام دریافت آن‌ها اجرا نشده است. همان مسیر طبقه‌بندی و
 * fingerprint پیام زنده را طی می‌کند؛ تکرارها به‌لطف ایندکس یکتای
 * fingerprint نادیده گرفته می‌شوند و جریمهٔ تازه مانند مسیر زنده اعلان می‌سازد.
 * وضعیت read پیامک در صندوق پیامک تغییر نمی‌کند.
 * بازهٔ بارگذاری از تنظیم کاربر (civicSmsWindowDays) می‌آید: روز جاری تا یک سال.
 */
object CivicSmsRecovery {
    private const val MAX_ROWS = 200
    @Volatile private var lastScanAt = 0L

    suspend fun scan(context: Context, force: Boolean = false) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) return
        val now = System.currentTimeMillis()
        synchronized(this) {
            // رفت‌وبرگشت سریع بین برنامه‌ها نباید صندوق پیامک را پی‌درپی اسکن کند.
            if (!force && now - lastScanAt < 60_000L) return
            lastScanAt = now
        }
        val app = context.applicationContext as? KharjYarApp ?: return
        val windowDays = app.settings.current().civicSmsWindowDays
        val sinceMs = LocalDate.now().minusDays(windowDays.toLong())
            .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        withContext(Dispatchers.IO) {
            val messages = ArrayList<PhoneSms>()
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                arrayOf("_id", "address", "body", "date"),
                "read = 0 AND date >= ?",
                arrayOf(sinceMs.toString()),
                "date DESC"
            )?.use { cursor ->
                while (cursor.moveToNext() && messages.size < MAX_ROWS) {
                    val sender = cursor.getString(1) ?: continue
                    val body = cursor.getString(2) ?: continue
                    if (body.isBlank()) continue
                    messages += PhoneSms(sender, body, cursor.getLong(3))
                }
            }
            val civicDao = app.database.civicDao()
            // قدیمی‌ترها اول تا مرکز اعلان‌ها ترتیب طبیعی داشته باشد.
            messages.asReversed().forEach { sms ->
                // خرابی یک پیامک نباید مانع بازیابی بقیه پیام‌ها شود.
                runCatching {
                    if (SmsClassifier.isOtp(sms.body)) return@forEach
                    val registeredBillId = if (UtilityBillMatcher.looksLikeBillMessage(sms.body))
                        UtilityBillMatcher.uniqueProfileId(sms.body, civicDao.allUtilityBillsOnce()) else null
                    // قبض بدون شناسهٔ ثبت‌شده هم درج می‌شود (utilityBillId خالی می‌ماند)؛
                    // فقط باید شبیه پیامک قبض باشد تا تبلیغات عادی وارد نشود.
                    val kind = if (registeredBillId != null) CivicMessageKind.UTILITY_BILL
                        else CivicSmsClassifier.classify(sms.sender, sms.body)
                            ?: if (UtilityBillMatcher.looksLikeBillMessage(sms.body)) CivicMessageKind.UTILITY_BILL else null
                    if (kind == null) return@forEach
                    val utilityBillId = if (kind == CivicMessageKind.UTILITY_BILL) registeredBillId else null
                    val vehicleId = if (kind == CivicMessageKind.TRAFFIC_FINE)
                        IranianPlateMatcher.uniqueVehicleId(sms.body, civicDao.allVehiclesOnce()) else null
                    val civicMessageId = civicDao.insertMessage(
                        CivicMessageEntity(
                            kind = kind, sender = sms.sender, body = sms.body, receivedAt = sms.receivedAt,
                            fingerprint = CivicSmsClassifier.fingerprint(sms.sender, sms.body, sms.receivedAt),
                            vehicleId = vehicleId, utilityBillId = utilityBillId
                        )
                    )
                    if (kind == CivicMessageKind.TRAFFIC_FINE && civicMessageId > 0) {
                        val vehicleTitle = vehicleId?.let { id -> civicDao.allVehiclesOnce().firstOrNull { it.id == id }?.let { "${it.title} (${it.plate})" } }
                        Notifier.notifyTrafficFine(context, civicMessageId, vehicleTitle, TrafficFineParser.amountRial(sms.body))
                    }
                }
            }
        }
    }

    private data class PhoneSms(val sender: String, val body: String, val receivedAt: Long)
}
