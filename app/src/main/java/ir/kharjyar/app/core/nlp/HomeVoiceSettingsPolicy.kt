package ir.kharjyar.app.core.nlp

import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.commands.PersianCommandEngine

/** Only a single, explicit, non-financial settings instruction may run from the home shortcut. */
object HomeVoiceSettingsPolicy {
    private val engine = PersianCommandEngine()
    private val polite = "(?:لطفا )?"
    private val objectMarker = "(?:را |رو )?"
    private val action = "(?:کن|کنید|بذار|بگذار|قرار بده|تغییر بده|عوض کن)"
    private val themeNames = "(?:ساکورا|شکوفه|بنفش|یاسی|نیلوفر|اقیانوس|آبی|طلایی|طلای شاهانه|طلا|مینیمال|مینیمال شب|مینیمال روز|روشنای روز)"
    private val patterns = listOf(
        Regex("${polite}(?:تیره|تاریک|روشن|حالت شب|حالت روز|دارک|لایت)"),
        Regex("${polite}(?:(?:حالت|ظاهر|برنامه|تم|قالب)(?: برنامه)? )?${objectMarker}(?:تیره|تاریک|روشن|دارک|لایت) $action"),
        Regex("${polite}حالت (?:شب|روز|سیستم) ${objectMarker}(?:روشن |فعال )?$action"),
        Regex("${polite}(?:تم|قالب)(?: برنامه)? ${objectMarker}$themeNames $action"),
        Regex("${polite}(?:تم|قالب)(?: برنامه)? ${objectMarker}(?:عوض کن|تغییر بده)"),
        Regex("${polite}واحد پول ${objectMarker}(?:تومان|ریال) $action"),
        Regex("${polite}(?:مبالغ|اعداد|ارقام) ${objectMarker}(?:مخفی|پنهان|خاموش|غیرفعال|فعال|روشن) $action"),
        Regex("${polite}(?:مبالغ|اعداد|ارقام) ${objectMarker}(?:نشان نده|نشون نده|نمایش نده|نشان بده|نشون بده|نمایش بده)"),
        Regex("${polite}(?:فونت|اندازه فونت|نوشته ها|متن) ${objectMarker}(?:بزرگ|بزرگ تر|کوچک|کوچک تر|استاندارد) $action")
    )

    fun parse(text: String): SettingsCommand? {
        if (text.length > 300 || engine.hasQuestionContext(text) || engine.hasHypotheticalContext(text)) return null
        val normalized = Digits.normalizeForMatch(text).replace(Regex("\\s+"), " ").trim().trimEnd('.', '!', '！').trim()
        if (patterns.none { it.matches(normalized) }) return null
        val parsed = SettingsCommandParser.parse(normalized)
        if (engine.isExplicitlyNegated(text) && !(parsed is SettingsCommand.AmountsVisibility && !parsed.visible && engine.isOnlyPrivacyHideNegation(text))) return null
        return when (val command = parsed) {
            is SettingsCommand.Theme, is SettingsCommand.Brightness, is SettingsCommand.Currency, is SettingsCommand.Font, is SettingsCommand.AmountsVisibility -> command
            else -> null
        }
    }
}
