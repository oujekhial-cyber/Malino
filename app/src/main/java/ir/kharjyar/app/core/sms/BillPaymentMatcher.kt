package ir.kharjyar.app.core.sms

import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.BillPaymentRow
import ir.kharjyar.app.data.db.UtilityBillProfileEntity

/**
 * تشخیص «پرداخت شده» برای هر اشتراک قبض از روی تراکنش‌های قطعیِ برداشت.
 * شاهد تطابق یکی از این دو است:
 * - شناسه/اشتراک قبض داخل متن پیامک بانکی پیدا شود (قوی‌ترین شاهد)؛
 * - کنار واژهٔ قبض/صورتحساب، نام همان خدمت (آب/برق/گاز/تلفن) آمده باشد؛
 *   برای نوعی که چند اشتراک فعال دارد حدس زده نمی‌شود.
 * تراکنش‌ها باید از جدیدترین به قدیمی‌تر بیایند تا آخرین پرداخت برگردد.
 */
object BillPaymentMatcher {
    private val billWords = listOf("قبض", "صورتحساب", "صورت حساب")

    /**
     * هم‌خوانی پیامک قبض با فیلتر نوع (آب/برق/گاز/تلفن/سایر):
     * پیامکِ لینک‌شده با نوع اشتراکش سنجیده می‌شود و پیامک بدون لینک
     * از روی نام خدمت در متن تشخیص داده می‌شود؛ اگر نامی نداشت «سایر» است.
     */
    fun matchesTypeFilter(profileType: String?, body: String, filter: String): Boolean {
        if (profileType != null) return profileType == filter
        val types = serviceTypes(body)
        return if (types.isEmpty()) filter == "سایر" else filter in types
    }

    fun serviceTypes(text: String): Set<String> {
        val t = text.lowercase()
        val types = linkedSetOf<String>()
        if ("آب" in t || "فاضلاب" in t) types += "آب"
        if ("برق" in t) types += "برق"
        if ("گاز" in t) types += "گاز"
        if ("تلفن" in t) types += "تلفن"
        return types
    }

    fun latestPaymentFor(
        profile: UtilityBillProfileEntity,
        txs: List<BillPaymentRow>,
        ambiguousTypes: Set<String>
    ): BillPaymentRow? {
        val id = UtilityBillMatcher.normalizeIdentifier(profile.identifier)
        for (tx in txs) {
            val text = listOf(tx.description, tx.counterparty, tx.categoryName, tx.smsBody)
                .filterNotNull().joinToString(" ").lowercase()
            if (billWords.none(text::contains)) continue
            val bodyDigits = tx.smsBody?.let {
                Digits.normalize(it).replace(Regex("[\\s.ـ_/-]"), "")
            }
            val idHit = id.length >= 4 && bodyDigits != null &&
                Regex("(?<!\\d)${Regex.escape(id)}(?!\\d)").containsMatchIn(bodyDigits)
            if (idHit) return tx
            if (profile.type !in ambiguousTypes && serviceTypes(text).contains(profile.type)) return tx
        }
        return null
    }
}
