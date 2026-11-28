package ir.kharjyar.app.core.sms

import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.CivicMessageKind
import java.security.MessageDigest

/**
 * طبقه‌بندی پیامک‌های شهروندی با شواهد ساختاری، نه صرف وجود کلمه.
 * «بیمه»، «جریمه» و «پلاک» در پیامک‌های تبلیغاتی بسیار پرکاربردند؛ بنابراین:
 * - جریمه: باید پلاک واقعی قابل استخراج باشد و شاهد ساختاری دیده شود؛
 *   یا شناسه قبض/پرداخت، یا زمینه جریمه (راهور/تخلف/…) همراه مبلغ یا تاریخ.
 * - بیمه: علاوه بر کلمه بیمه، نام سازمان بیمه یا نشانه بیمه‌گذار
 *   (کد رهگیری نسخه، شماره بیمه، کارفرما، حق بیمه و…) لازم است.
 * پیامی که هیچ‌کدام نباشد طبقه‌بندی نمی‌شود و از مسیر بانکی عبور می‌کند.
 */
object CivicSmsClassifier {
    private val fineContext = listOf("جریمه", "تخلف", "راهور", "rahvar", "پلیس", "سرعت", "دوربين", "دوربین")
    private val insuranceWords = listOf("بیمه", "insurance", "تامین اجتماعی", "تأمین اجتماعی")
    private val insuranceOrgs = listOf(
        "بیمه آسیا", "بیمه البرز", "بیمه دانا", "بیمه پاسارگاد", "بیمه پارسیان", "بیمه ملت",
        "بیمه تجارت نو", "بیمه سینا", "بیمه کارآفرین", "بیمه ما", "بیمه حکمت", "بیمه آتیه",
        "بیمه ایران", "ایرانیان", "بیمه مرکزی", "سازمان بیمه سلامت", "بیمه سلامت",
        "تامین اجتماعی", "تأمین اجتماعی"
    )
    private val insuranceEvidence = listOf(
        "کد رهگیری", "شماره بیمه", "شماره بیمه‌گذار", "شماره بیمه گذار", "بیمه‌گذار",
        "کارفرما", "حق بیمه", "بیمه‌شده", "بیمه شده", "بیمه شدگان", "کارنامه بیمه",
        "پرونده الکترونیک", "نسخه الکترونیک"
    )
    // واژه‌های قبض با فهرست UtilityBillMatcher هم‌راستا هستند تا پیامک‌هایی مثل
    // «صورتحساب گاز» یا «بدهی دوره برق» هم تشخیص داده شوند.
    private val billWords = listOf("قبض", "شناسه قبض", "شناسه پرداخت", "مهلت پرداخت", "بدهی دوره", "صورتحساب", "صورت حساب")
    private val serviceWords = listOf("آب", "برق", "گاز", "توانیر", "آبفا", "فاضلاب")

    fun classify(sender: String, body: String): Int? {
        val t = (sender + " " + body).lowercase()
        return when {
            listOf("عدل ایران", "adliran", "adl-iran", "ثنا", "ابلاغیه", "ابلاغ الکترونیک", "قوه قضاییه").any(t::contains) -> CivicMessageKind.ADLIRAN
            isTrafficFine(body, t) -> CivicMessageKind.TRAFFIC_FINE
            isInsurance(t) -> CivicMessageKind.INSURANCE
            billWords.any(t::contains) && serviceWords.any(t::contains) -> CivicMessageKind.UTILITY_BILL
            else -> null
        }
    }

    /** جریمه فقط با پلاک واقعی و شاهد ساختاری (شناسه قبض یا زمینه جریمه با مبلغ/تاریخ). */
    private fun isTrafficFine(body: String, t: String): Boolean {
        if (IranianPlateMatcher.extract(body) == null) return false
        if (listOf("شناسه قبض", "شناسه پرداخت").any(t::contains)) return true
        val hasContext = fineContext.any(t::contains)
        val hasAmount = TrafficFineParser.amountRial(body) != null
        val hasDate = Regex("""\d{4}[/-]\d{1,2}[/-]\d{1,2}""").containsMatchIn(Digits.normalizeForMatch(body))
        return hasContext && (hasAmount || hasDate)
    }

    /** بیمه با کلمه خام تأیید نمی‌شود؛ نام سازمان یا نشانه بیمه‌گذار لازم است. */
    private fun isInsurance(t: String): Boolean {
        if (!insuranceWords.any(t::contains)) return false
        return insuranceOrgs.any(t::contains) || insuranceEvidence.any(t::contains)
    }

    fun fingerprint(sender: String, body: String, receivedAt: Long): String {
        val raw = "$sender\u0000$body\u0000$receivedAt"
        return MessageDigest.getInstance("SHA-256").digest(raw.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}
