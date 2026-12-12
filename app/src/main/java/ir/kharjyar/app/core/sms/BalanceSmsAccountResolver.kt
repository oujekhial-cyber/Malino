package ir.kharjyar.app.core.sms

import ir.kharjyar.app.core.text.Digits

/** Conservative identity evidence for balance refresh; never uses amount, date or reference as an account. */
internal object BalanceSmsAccountResolver {
    private val labelled = Regex("(?:حساب|کارت|سپرده|برداشت از|واریز به)\\s*(?:(?:شماره|شماره ی|به شماره|مرتبط|منتهی به|پایان|به نام)\\s*)?[:：#=\\-]?\\s*([*٭xX\\d][*٭xX\\d.\\-/\\\\]{3,})")
    private val masked = Regex("(?<!\\d)(?:\\d{2,6}[*٭]{1,12}\\d{4,6}|[*٭]{2,12}\\d{4,6})(?!\\d)")

    fun resolve(sender: String, body: String, accounts: List<MatchableAccount>, mappings: List<SenderMapping>): AccountMatch {
        val normalized = Digits.normalizeForMatch(body)
        val evidence = (labelled.findAll(normalized).map { it.groupValues[1] } + masked.findAll(normalized).map { it.value })
            .filter { token -> token.count(Char::isDigit) >= 4 }.distinct().toList()
        if (evidence.isEmpty()) return AccountMatch.Unknown
        val decisions = evidence.mapNotNull { token ->
            val matchedIds = accounts.filter { account ->
                val fragments = token.split(Regex("[*٭xX]+"))
                    .map { it.filter(Char::isDigit) }.filter { it.isNotEmpty() }
                if (fragments.size >= 2) {
                    listOf(account.accountNumber, account.cardNumber, account.iban).any { raw ->
                        val saved = Digits.normalize(raw).filter(Char::isDigit)
                        var cursor = 0
                        fragments.all { fragment ->
                            val at = saved.indexOf(fragment, cursor)
                            if (at >= 0) cursor = at + fragment.length
                            at >= 0
                        }
                    }
                } else AccountNumberMatcher.match(token, listOf(account)) is AccountMatch.Single
            }.map { it.id }
            val number = when (matchedIds.size) { 0 -> AccountMatch.Unknown; 1 -> AccountMatch.Single(matchedIds.single()); else -> AccountMatch.Ambiguous(matchedIds) }
            val digits = token.filter(Char::isDigit)
            val ids = mappings.filter { mapping ->
                val hint = Digits.normalize(mapping.identifierHint).filter(Char::isDigit)
                AccountMatcher.normalizeSender(mapping.sender) == AccountMatcher.normalizeSender(sender) &&
                    hint.length >= 4 && digits.contains(hint)
            }.map { it.accountId }.distinct()
            val hint = if (token.split(Regex("[*٭xX]+" )).count { part -> part.any(Char::isDigit) } >= 2 && number is AccountMatch.Unknown) {
                AccountMatch.Unknown
            } else when (ids.size) { 0 -> AccountMatch.Unknown; 1 -> AccountMatch.Single(ids.single()); else -> AccountMatch.Ambiguous(ids) }
            mergeEvidence(number, hint)
        }
        val ids = decisions.flatMap { when (it) { is AccountMatch.Single -> listOf(it.accountId); is AccountMatch.Ambiguous -> it.accountIds; AccountMatch.Unknown -> emptyList() } }.distinct()
        return when (ids.size) { 0 -> AccountMatch.Unknown; 1 -> AccountMatch.Single(ids.single()); else -> AccountMatch.Ambiguous(ids) }
    }

    private fun mergeEvidence(number: AccountMatch, hint: AccountMatch): AccountMatch? {
        if (number is AccountMatch.Unknown && hint is AccountMatch.Unknown) return null
        val a = when (number) { is AccountMatch.Single -> listOf(number.accountId); is AccountMatch.Ambiguous -> number.accountIds; AccountMatch.Unknown -> emptyList() }
        val b = when (hint) { is AccountMatch.Single -> listOf(hint.accountId); is AccountMatch.Ambiguous -> hint.accountIds; AccountMatch.Unknown -> emptyList() }
        // Conflicting or ambiguous evidence is never silently reduced to a single account.
        val all = (a + b).distinct()
        return if (all.size == 1) AccountMatch.Single(all.single()) else AccountMatch.Ambiguous(all)
    }
}
