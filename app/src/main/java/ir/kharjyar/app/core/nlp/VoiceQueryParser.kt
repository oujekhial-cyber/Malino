package ir.kharjyar.app.core.nlp

import ir.kharjyar.app.core.text.Digits

sealed interface VoiceQuery {
    data object Gold18 : VoiceQuery
    data object VehicleFines : VoiceQuery
    data object AccountBalance : VoiceQuery
    data object AccountMonthly : VoiceQuery
    data object Help : VoiceQuery
}

/** Read-only requests are resolved locally before routing or optional online AI. */
object VoiceQueryParser {
    fun parse(text: String): VoiceQuery? {
        val value = Digits.normalizeForMatch(text).trim()
        val asks = listOf("قیمت", "نرخ", "چنده", "چقدره", "چقده", "چقدر", "چند است", "استعلام", "نشون بده", "نشان بده", "نمایش").any(value::contains)
        if (asks && ("طلا" in value)) return VoiceQuery.Gold18
        if (asks && listOf("جریمه", "جرایم", "جرائم", "خلافی").any(value::contains)) return VoiceQuery.VehicleFines
        if (("حساب" in value || "بانک" in value) &&
            listOf("این ماه", "ماه جاری", "ماه فعلی", "ماه من").any(value::contains) &&
            listOf("هزینه", "خرج", "مخارج", "درامد", "درآمد").map(Digits::normalizeForMatch).any(value::contains) &&
            listOf("ثبت", "حذف", "ویرایش", "پرداخت کردم", "خریدم").none(value::contains)) return VoiceQuery.AccountMonthly
        if (asks && ("مانده" in value || "موجودی" in value) && ("حساب" in value || "بانک" in value)) return VoiceQuery.AccountBalance
        if (listOf("راهنمای دستورات", "راهنمای فرمان", "دستورات صوتی", "فرمان های صوتی", "چه دستوراتی").any(value::contains)) return VoiceQuery.Help
        return null
    }
}
