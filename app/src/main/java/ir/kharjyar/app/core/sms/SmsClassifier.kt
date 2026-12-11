package ir.kharjyar.app.core.sms

import ir.kharjyar.app.core.text.Digits

/**
 * تفکیک پیامک غیرمالی از مالی/مشکوک به مالی. کاملاً محلی و قانون‌محور.
 *
 * اصل طراحی: false negative (ازدست‌دادن تراکنش واقعی) بدتر از false positive است؛
 * موارد مشکوک به صف بررسی می‌روند و چیزی بی‌صدا ثبت نمی‌شود.
 */
enum class SmsKind { NON_FINANCIAL, FINANCIAL_LIKELY, SUSPICIOUS }

object SmsClassifier {

    private val transactionKeywords = listOf(
        "برداشت", "واریز", "خرید", "انتقال", "کسر", "کارت به کارت", "کارت‌به‌کارت",
        "پرداخت", "حواله", "تراکنش", "کسر شد", "واریز شد", "برداشت شد", "خرید از",
        "سود سپرده", "سود ماهانه", "سود علی الحساب", "سود علی‌الحساب", "واریز سود", "سود واریزی", "سود متعلقه", "سود دوره‌ای", "سود حساب پس‌انداز",
        "paya", "satna", "پایا", "ساتنا", "قبض", "بدهکار", "بستانکار", "وصول", "شارژ"
    )

    private val balanceKeywords = listOf("مانده", "موجودی", "مانده:", "موجودی:")

    // Require an actual short code near a credential label. A financial receipt may
    // legitimately contain a warning such as "رمز پویا را در اختیار دیگران نگذارید".
    private val otpLabel = Regex(
        "(?:رمز\\s*(?:(?:دوم|اول)\\s*)?(?:(?:پویا(?:ی)?|یک\\s*بار\\s*مصرف|موقت|اینترنتی|خرید|تراکنش)(?:\\s*(?:کارت|شما))?|شما|جهت\\s+خرید)|" +
        "رمز\\s*(?:دوم|اول)\\s*(?:کارت|شما)?|" +
        "رمز\\s*عبور\\s*(?:یک\\s*بار\\s*مصرف|موقت)|" +
        "رمز\\s*[:：=]|رمز\\s+(?=\\d{4,8}(?!\\d))|" +
        "کد\\s*(?:تایید|فعال\\s*سازی|ورود|اعتبارسنجی)|" +
        "\\botp\\b|\\bone[\\s-]*time[\\s-]*password\\b|\\bverification[\\s-]*code\\b)"
    )
    private val otpCode = Regex("(?<![0-9*٭•xX])\\d{4,8}(?![0-9*٭•xX])")
    private val otpWarning = listOf(
        "را در اختیار", "خود را", "را افشا", "را به کسی", "هرگز", "هیچگاه",
        "محرمانه نگه", "عدم افشا", "به اشتراک", "از افشای", "در اختیار دیگران"
    )

    private val securityNoticeKeywords = listOf(
        "ورود به همراه بانک", "ورود به اینترنت بانک", "ورود موفق", "تلاش برای ورود",
        "رمز ورود اشتباه", "رمز اشتباه", "نام کاربری", "دستگاه جدید", "نشست کاربری"
    )

    private val promoKeywords = listOf(
        "تخفیف", "جشنواره", "قرعه کشی", "قرعه‌کشی", "اقساط ویژه", "کلیک کنید",
        "لغو11", "لغو 11", "پیشنهاد ویژه", "تبلیغ"
    )

    fun isOtp(body:String):Boolean {
        val text=Digits.normalizeForMatch(body).lowercase()
        for (label in otpLabel.findAll(text)) {
            val from=label.range.last+1
            val fragment=text.substring(from, minOf(text.length,from+90))
            for (code in otpCode.findAll(fragment)) {
                val before=fragment.substring(0,code.range.first)
                // Only short, local label-to-code context; do not interpret amounts,
                // account fragments, or warnings in a transaction as a password.
                if ('\n' in before && before.count { it=='\n' } > 1) break
                if (otpWarning.any(before::contains)) break
                if (listOf("مبلغ", "مانده", "موجودی", "پیگیری", "مرجع", "حساب", "تاریخ", "واریز شد", "برداشت شد", "پرداخت شد").any(before::contains)) break
                val start=code.range.first
                val end=code.range.last+1
                val left=fragment.getOrNull(start-1)
                val right=fragment.getOrNull(end)
                if (left in listOf('/', '-', '*', '٭', '•') || right in listOf('/', '*', '٭', '•')) continue
                // A final full stop is punctuation; comma/decimal separators only
                // indicate a money/account number when adjacent to another digit.
                if (left in listOf(',', '.') && fragment.getOrNull(start-2)?.isDigit() == true) continue
                if (right in listOf(',', '.') && fragment.getOrNull(end+1)?.isDigit() == true) continue
                if (Regex("^\\s*(?:ریال|تومان|rial|toman)(?!\\p{L})").containsMatchIn(fragment.substring(end))) continue
                return true
            }
        }
        return false
    }

    /**
     * طبقه‌بندی پیامک.
     * وجود واژه «رمز» یا «مسدود» به‌تنهایی دلیل حذف نیست؛ اگر نشانه تراکنش + مبلغ باشد مالی است.
     */
    fun classify(body: String): SmsKind {
        // حروف عربی هم یکدست می‌شوند تا «خريد/كسر» عربی هم شناخته شود
        val text = Digits.normalizeForMatch(body).lowercase()
        val hasTxKeyword = transactionKeywords.any { text.contains(it) }
        val hasBalance = balanceKeywords.any { text.contains(it) }
        val hasAmountLike = Regex("\\d{1,3}([,،٬./]\\d{3})+|\\d{4,}").containsMatchIn(text)
        val isOtp = isOtp(body)
        val isSecurityNotice = securityNoticeKeywords.any { text.contains(it) }
        val isPromo = promoKeywords.any { text.contains(it) }

        // اعلان‌های امنیتی و ورود، حتی اگر عدد یا واژه‌هایی مثل «برداشت ناموفق» داشته باشند، تراکنش نیستند.
        if (isSecurityNotice && !hasBalance) return SmsKind.NON_FINANCIAL

        // پیامک رمز پویا ممکن است نام فروشگاه، مبلغ و واژه «خرید/پرداخت» هم داشته
        // باشد، اما وقوع تراکنش را اعلام نمی‌کند. بنابراین OTP همیشه پیش از قواعد
        // مبلغ و کلیدواژه کنار گذاشته می‌شود.
        if (isOtp) return SmsKind.NON_FINANCIAL

        // پیامک تراکنش قطعی: کلیدواژه مالی همراه مبلغ
        if (hasTxKeyword && hasAmountLike) return SmsKind.FINANCIAL_LIKELY

        // تبلیغ بدون نشانه تراکنش
        if (isPromo && !hasTxKeyword) return SmsKind.NON_FINANCIAL

        // فقط مانده حساب: تراکنش نیست ولی مشکوک نگه می‌داریم؟ خیر —
        // «صرف وجود عدد یا عبارت مانده به معنی وقوع تراکنش نیست».
        // مانده بدون کلیدواژه تراکنش => مشکوک (برای بررسی، نه ثبت خودکار)
        if (hasBalance && hasAmountLike) return SmsKind.SUSPICIOUS

        if (hasTxKeyword) return SmsKind.SUSPICIOUS

        return SmsKind.NON_FINANCIAL
    }
}
