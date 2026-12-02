package ir.kharjyar.app.core.sms

import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.text.Digits

/** Missing details remain unknown; receipt time and payment state are never inferred as offence facts. */
data class TrafficFineDetails(val title: String?, val offenceDate: PersianDate?, val amountRial: Long?)

object TrafficFineDetailsParser {
    fun parse(body: String): TrafficFineDetails {
        val text = Digits.normalizeForMatch(body)
        val labelledTitle = Regex("(?:نوع تخلف|عنوان تخلف|شرح تخلف|تخلف)\\s*[:：]\\s*([^\\n\\r؛;]{2,80})")
            .find(text)?.groupValues?.get(1)?.trim()?.takeIf { it.any(Char::isLetter) }
        val knownTitle = when {
            Regex("سرعت\\s*(?:غیر\\s*مجاز|بیش از حد|بیش از سرعت مجاز)").containsMatchIn(text) -> "تخلف سرعت غیرمجاز"
            Regex("توقف\\s*(?:ممنوع|غیر\\s*مجاز)").containsMatchIn(text) -> "تخلف توقف ممنوع"
            "عبور از چراغ قرمز" in text -> "عبور از چراغ قرمز"
            else -> null
        }
        // Only a date explicitly labelled as the offence date is treated as such.
        val dateMatch = Regex("(?:تاریخ(?: وقوع)? تخلف|تاریخ وقوع|زمان تخلف|در\\s*تاریخ)\\s*[:：]?\\s*(1[34]\\d{2})[/\\-.](\\d{1,2})[/\\-.](\\d{1,2})")
            .find(text) ?: Regex("(?:^|\\n)\\s*تاریخ\\s*[:：]\\s*(1[34]\\d{2})[/\\-.](\\d{1,2})[/\\-.](\\d{1,2})").find(text)
        val offenceDate = dateMatch?.let {
            val y = it.groupValues[1].toInt()
            val m = it.groupValues[2].toInt()
            val d = it.groupValues[3].toInt()
            if (m in 1..12 && d in 1..PersianDate.monthLength(y, m)) PersianDate(y, m, d) else null
        }
        return TrafficFineDetails(labelledTitle ?: knownTitle, offenceDate, TrafficFineParser.amountRial(body))
    }
}
