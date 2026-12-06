package ir.kharjyar.app.core.nlp

import ir.kharjyar.app.core.text.Digits

sealed interface VoiceQuery {
    data object Gold18 : VoiceQuery
    data object VehicleFines : VoiceQuery
    data object AccountBalance : VoiceQuery
    data object Help : VoiceQuery
}

/** Read-only requests are resolved locally before routing or optional online AI. */
object VoiceQueryParser {
    fun parse(text: String): VoiceQuery? {
        val value = Digits.normalizeForMatch(text).trim()
        val asks = listOf("قیمت", "نرخ", "چنده", "چقدره", "چقدر", "چند است", "استعلام").any(value::contains)
        if (asks && ("طلا" in value) && listOf("18", "هجده", "۱۸", "هیجده").any(value::contains)) return VoiceQuery.Gold18
        if (asks && listOf("جریمه", "جرایم", "جرائم", "خلافی").any(value::contains)) return VoiceQuery.VehicleFines
        if (asks && ("مانده" in value || "موجودی" in value) && "حساب" in value) return VoiceQuery.AccountBalance
        if (listOf("راهنمای دستورات", "راهنمای فرمان", "دستورات صوتی", "فرمان های صوتی", "چه دستوراتی").any(value::contains)) return VoiceQuery.Help
        return null
    }
}
