package ir.kharjyar.app.ui.screens

import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.ui.components.normalizeVehicleTitle

/** Photo illustrations are matched conservatively, not applied to a different model or vehicle type. */
internal enum class VehicleHeroModel {
    PARS, PEUGEOT_405, PEUGEOT_206, PEUGEOT_207, SAMAND, PRIDE_131, DENA_PLUS, SHAHIN,
    QUICK, TARA, SAINA_S, X55_PRO, JAC_S5, TIGGO_7_PRO, ARRIZO_6_PRO, FIDELITY_PRIME,
    PEUGEOT_206_SD, SOREN_PLUS, TIBA_2, TONDAR_90, DENA_BASE,
    TIGGO_8_PRO_MAX, DIGNITY_PRIME, LAMARI_EAMA, JAC_J4,
    HONDA_CG125, BAJAJ_NS200, YAMAHA_NMAX155, HONDA_CLICK150,
    TAXI_SAMAND, TAXI_PRIDE_131, TAXI_PEUGEOT_405
}

/** Choose display-only samples without treating a fallback as a detected model. */
internal fun vehicleHeroForDisplay(title: String, type: String): VehicleHeroModel? {
    val model = vehicleHeroModel(title, type)
    val kind = Digits.normalizeForMatch(type).trim().lowercase()
    if (kind == "تاکسی") return when (model) {
        VehicleHeroModel.SAMAND -> VehicleHeroModel.TAXI_SAMAND
        VehicleHeroModel.PRIDE_131 -> VehicleHeroModel.TAXI_PRIDE_131
        VehicleHeroModel.PEUGEOT_405 -> VehicleHeroModel.TAXI_PEUGEOT_405
        else -> model
    }
    return model ?: if ("موتور" in kind) VehicleHeroModel.HONDA_CG125 else null
}

/** The generic sedan is only appropriate for passenger cars, never bikes or commercial vehicles. */
internal fun useGenericCarHero(type: String): Boolean =
    Digits.normalizeForMatch(type).trim() in setOf("خودرو سواری", "تاکسی")

internal fun vehicleHeroModel(title: String, type: String): VehicleHeroModel? {
    val value = Digits.normalizeForMatch(normalizeVehicleTitle(title)).lowercase()
    val kind = Digits.normalizeForMatch(type).lowercase()
    val compact = value.replace(Regex("[\\s_\\-]+"), "")
    fun number(n: String) = Regex("(?<![0-9])$n(?![0-9])").containsMatchIn(value)
    fun hasWord(word: String) = Regex("(?<![a-z0-9آ-ی])${Regex.escape(word)}(?![a-z0-9آ-ی])").containsMatchIn(value)
    if ("موتور" in kind) {
        val hasHonda = "هوندا" in value || hasWord("honda")
        val isClick = "کلیک" in compact || "click" in compact
        return when {
            isClick && number("150") -> VehicleHeroModel.HONDA_CLICK150
            ("ان مکس" in value || "انمکس" in compact || "nmax" in compact) && number("155") -> VehicleHeroModel.YAMAHA_NMAX155
            Regex("(?:ns|اناس)200(?![0-9])").containsMatchIn(compact) -> VehicleHeroModel.BAJAJ_NS200
            !isClick && (hasHonda || "cg" in compact || "سیجی" in compact) && number("125") &&
                !listOf("اسکوتر", "scooter", "ویو", "wave", "cb", "سیبی", "وینگ", "wing").any { it in compact } -> VehicleHeroModel.HONDA_CG125
            else -> null
        }
    }
    if (listOf("وانت", "کامیون", "تریلر", "اتوبوس", "مینی", "ماشین آلات").any { Digits.normalizeForMatch(it) in kind }) return null
    val isPro = "پرو" in compact || "pro" in compact
    val isMax = "مکس" in compact || "max" in compact
    val is206 = (("پژو" in value || "peugeot" in value) && number("206") || value == "206")
    val isSedan = "صندوقدار" in compact || "sedan" in compact || "sd" in compact
    return when {
        ("پژو پارس" in value || "پارس سال" in value || "پرشیا" in value) -> VehicleHeroModel.PARS
        (("پژو" in value || "peugeot" in value) && number("405") || value == "405") -> VehicleHeroModel.PEUGEOT_405
        is206 && isSedan -> VehicleHeroModel.PEUGEOT_206_SD
        is206 -> VehicleHeroModel.PEUGEOT_206
        ("سورن" in compact || "soren" in compact) && ("پلاس" in compact || "plus" in compact) -> VehicleHeroModel.SOREN_PLUS
        "سمند" in value && "سورن" !in value -> VehicleHeroModel.SAMAND
        "پراید" in value && listOf("111", "132", "141", "151").none { number(it) } -> VehicleHeroModel.PRIDE_131
        ("دنا" in value || hasWord("dena")) && ("پلاس" in value || "plus" in value) -> VehicleHeroModel.DENA_PLUS
        ("دنا" in value || hasWord("dena")) && !listOf("توربو", "turbo", "جوانان").any { it in value } -> VehicleHeroModel.DENA_BASE
        "شاهین" in value || "shahin" in value -> VehicleHeroModel.SHAHIN
        (("پژو" in value || "peugeot" in value) && number("207") || value == "207") &&
            !listOf("صندوقدار", "صندوق دار", "صندوق‌دار", "sedan").any { it in value } -> VehicleHeroModel.PEUGEOT_207
        ("کوییک" in compact || "quick" in compact || "quik" in compact || "koyik" in compact) &&
            !listOf("gx", "gxr", "s", "اس").any { variant -> hasWord(variant) } -> VehicleHeroModel.QUICK
        hasWord("تارا") || hasWord("tara") -> VehicleHeroModel.TARA
        ("ساینا" in compact || "saina" in compact) && (hasWord("s") || hasWord("اس") || "sainas" in compact || "ساینااس" in compact) -> VehicleHeroModel.SAINA_S
        Regex("(?:x|ایکس)55(?![0-9])").containsMatchIn(compact) && isPro && !isMax -> VehicleHeroModel.X55_PRO
        ("جک" in compact || "jac" in compact) && Regex("(?:s|اس)5(?![0-9])").containsMatchIn(compact) &&
            !listOf("newface", "نیوفیس", "نیو", "جدید", "1.5").any { it in compact } -> VehicleHeroModel.JAC_S5
        ("تیگو" in compact || "tiggo" in compact || "tigo" in compact) && (number("7") || "هفت" in compact) && isPro && !isMax -> VehicleHeroModel.TIGGO_7_PRO
        ("اریزو" in compact || "arizo" in compact || "arrizo" in compact) && (number("6") || "شش" in compact) && isPro && !isMax -> VehicleHeroModel.ARRIZO_6_PRO
        ("فیدلیتی" in compact || "fidelity" in compact) && ("پرایم" in compact || "prime" in compact) &&
            !listOf("پرستیژ", "prestige", "الیت", "elite").any { it in compact } -> VehicleHeroModel.FIDELITY_PRIME
        ("تیبا" in compact || "tiba" in compact) && number("2") -> VehicleHeroModel.TIBA_2
        ("تندر" in compact || "tondar" in compact || Regex("(?<![آ-ی])ال\\s*90(?![0-9])").containsMatchIn(value) || Regex("(?<![a-z])l\\s*90(?![0-9])").containsMatchIn(value)) &&
            number("90") && !listOf("وانت", "پیکاپ", "pickup").any { it in compact } -> VehicleHeroModel.TONDAR_90
        ("تیگو" in compact || "tiggo" in compact || "tigo" in compact) && (number("8") || "هشت" in compact) && isPro && isMax -> VehicleHeroModel.TIGGO_8_PRO_MAX
        ("دیگنیتی" in compact || "dignity" in compact) && ("پرایم" in compact || "prime" in compact) &&
            !listOf("پرستیژ", "prestige").any { it in compact } -> VehicleHeroModel.DIGNITY_PRIME
        ("لاماری" in compact || "lamari" in compact) && !listOf("هیبرید", "hybrid", "hev").any { it in compact } -> VehicleHeroModel.LAMARI_EAMA
        ("جک" in compact || "jac" in compact) && Regex("(?:j|جی)4(?![0-9])").containsMatchIn(compact) -> VehicleHeroModel.JAC_J4
        else -> null
    }
}
