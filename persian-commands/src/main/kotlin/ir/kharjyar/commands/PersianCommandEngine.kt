package ir.kharjyar.commands

/** A match is an interpretation, never permission to change user data. */
enum class CommandKind { NAVIGATION, CREATE_DRAFT, SETTING, EDIT, DELETE, QUERY }

data class CommandIntent(val id: String, val kind: CommandKind, val destination: String? = null)
data class CommandRule(val intent: CommandIntent, val subjects: List<String>, val actions: List<String>)
/** Evidence is normalized text, not a confidence score or a guarantee. */
data class MatchEvidence(val subject: String, val action: String)

sealed interface CommandResult {
    data class Matched(val intent: CommandIntent, val original: String, val evidence: MatchEvidence) : CommandResult
    data class Ambiguous(val candidates: List<CommandIntent>) : CommandResult
    data object Unsupported : CommandResult
}

/** Lightweight, deterministic, offline Persian intent classifier; no Android dependencies. */
class PersianCommandEngine(rules: List<CommandRule> = PersianCommandCatalog.rules) {
    private data class CompiledRule(val intent: CommandIntent, val subjects: List<String>, val actions: List<String>)
    private val compiled = rules.map { rule ->
        require(rule.subjects.isNotEmpty() && rule.actions.isNotEmpty())
        CompiledRule(rule.intent, rule.subjects.map(::normalizePersian).filter(String::isNotEmpty),
            rule.actions.map(::normalizePersian).filter(String::isNotEmpty))
    }
    // Explicit lexical forms only: a generic "ن" prefix would misclassify many Persian nouns.
    private val negation = listOf(
        "نکن", "نکنید", "نکنه", "نکنیم", "نکنم", "نکردم", "نکرده", "نکرد", "نکردند", "نکردن", "نکرده ام",
        "نشه", "نشود", "نشد", "نشده", "نباشه", "نباشد", "نیست", "نبود", "نده", "ندید", "ندادم", "نداد", "ندادن", "ندادند",
        "نگیر", "نگیرم", "نگرفتم", "نگرفت", "نخر", "نخریدم", "نخرید", "نفروش", "نفروختم", "نفروخت", "نپرداختم", "نپرداخت", "نفرستادم",
        "نرو", "نریم", "نبر", "نبرید", "نمیخوام", "نمی خوام", "نمیخواهم", "نمی خواهم", "نمیخواستم", "نمی خواستم", "نمیخاستم", "نباید",
        "نمیکنم", "نمی کنم", "نمیخریم", "نمی خریم", "نمیدم", "نمی دم", "نمی دهم", "نمیگیرم", "نمی گیرم",
        "نذار", "نگذار", "نزار", "نگزار", "لغو", "کنسل", "منصرف", "نشان نده", "نشون نده", "نمایش نده", "باز نکن", "حذف نکن", "ثبت نکن"
    ).map(::normalizePersian).distinct()
    private val questions = listOf("چطور", "چگونه", "آیا", "چجوری", "چرا", "میتونم", "می تونم", "میشه", "می شه", "میشود", "می شود").map(::normalizePersian)
    private val hypothetical = listOf("اگه", "اگر", "چنانچه", "فرض کن", "فرض کنید", "فرض کنیم", "به عنوان مثال", "به طور مثال", "مثلا", "مثلاً", "کاش", "شاید", "ممکنه", "ممکن است", "می خواستم", "میخواستم").map(::normalizePersian)
    private val privacyNegations = listOf("نشان نده", "نشون نده", "نمایش نده").map(::normalizePersian)

    /** Used by hosts before invoking older or remote parsers as well. */
    fun isExplicitlyNegated(text: String): Boolean {
        val normalized = normalizePersian(text)
        return negation.any { containsPhrase(normalized, it) }
    }

    /** Allows a host to support the specific privacy command “do not show amounts”.
     * The host must also verify its own privacy-specific intent and target. */
    fun isOnlyPrivacyHideNegation(text: String): Boolean {
        val value = normalizePersian(text)
        val spans = privacyNegations.flatMap { phraseSpans(value, it) }.sortedBy { it.first }
        if (spans.size != 1) return false
        val (start, end) = spans.single()
        val remainder = value.substring(0, start) + " " + value.substring(end)
        return !isExplicitlyNegated(remainder) && !hasHypotheticalContext(text) && !hasQuestionContext(text)
    }

    fun hasQuestionContext(text: String): Boolean = text.contains('?') || text.contains('؟') ||
        normalizePersian(text).let { value -> questions.any { containsPhrase(value, it) } }

    fun hasHypotheticalContext(text: String): Boolean =
        normalizePersian(text).let { value -> hypothetical.any { containsPhrase(value, it) } }

    fun interpret(text: String): CommandResult {
        if (text.length > 2000 || hasQuestionContext(text) || hasHypotheticalContext(text)) return CommandResult.Unsupported
        val value = normalizePersian(text)
        if (value.isBlank() || isExplicitlyNegated(text)) return CommandResult.Unsupported
        data class Hit(val intent: CommandIntent, val start: Int, val end: Int)
        val matches = compiled.flatMap { rule ->
            if (rule.actions.none { containsPhrase(value, it) }) emptyList() else
                rule.subjects.flatMap { phrase -> phraseSpans(value, phrase).map { (start, end) -> Hit(rule.intent, start, end) } }
        }
        if (matches.isEmpty()) return CommandResult.Unsupported
        // Suppress only a shorter subject at the same location, never a separate topic.
        val specific = matches.filter { hit -> matches.none { other ->
            other.start <= hit.start && other.end >= hit.end &&
                (other.start < hit.start || other.end > hit.end)
        } }
        val intents = specific.map { it.intent }.distinct().sortedBy { it.id }
        // Repeated/independent actions require a fresh request, even for the same intent.
        val actionSpans = compiled.filter { it.intent in intents }.flatMap { rule ->
            rule.actions.flatMap { phraseSpans(value, it) }
        }.distinct()
        val separateActions = actionSpans.filter { hit -> actionSpans.none { other ->
            other.first <= hit.first && other.second >= hit.second && other != hit
        } }
        if (intents.size == 1 && separateActions.size == 1) {
            val subject = specific.maxBy { it.end - it.start }
            val action = separateActions.single()
            return CommandResult.Matched(intents.single(), text,
                MatchEvidence(value.substring(subject.start, subject.end), value.substring(action.first, action.second)))
        }
        return CommandResult.Ambiguous(intents)
    }
}

/** Normalizes letter variants, numbers, marks and spacing without stemming or guessing. */
fun normalizePersian(text: String): String = buildString {
    text.forEach { ch ->
        when (ch) {
            'ي', 'ى' -> append('ی')
            'ك' -> append('ک')
            'ة', 'ۀ' -> append('ه')
            'أ', 'إ', 'ٱ' -> append('ا')
            '۰','۱','۲','۳','۴','۵','۶','۷','۸','۹' -> append('0' + (ch - '۰'))
            '٠','١','٢','٣','٤','٥','٦','٧','٨','٩' -> append('0' + (ch - '٠'))
            in '\u064B'..'\u065F', '\u0670', '\u0640' -> Unit
            '\u200c', '\u200d', '\u200e', '\u200f' -> append(' ')
            else -> if (ch.isLetterOrDigit()) append(ch.lowercaseChar()) else append(' ')
        }
    }
}.replace(Regex("\\s+"), " ").trim()

private fun containsPhrase(text: String, phrase: String): Boolean =
    phrase.isNotEmpty() && (" $text ").contains(" $phrase ")

private fun phraseSpans(text: String, phrase: String): List<Pair<Int, Int>> {
    if (phrase.isEmpty()) return emptyList()
    val results = mutableListOf<Pair<Int, Int>>()
    var from = 0
    while (from <= text.length - phrase.length) {
        val index = text.indexOf(phrase, from)
        if (index < 0) break
        val end = index + phrase.length
        if ((index == 0 || text[index - 1] == ' ') && (end == text.length || text[end] == ' ')) results += index to end
        from = index + 1
    }
    return results
}
