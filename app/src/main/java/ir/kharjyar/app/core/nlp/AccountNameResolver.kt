package ir.kharjyar.app.core.nlp

import ir.kharjyar.app.core.text.Digits

/** Finds explicit account titles and bank names; callers must not guess when multiple accounts remain. */
object AccountNameResolver {
    private fun normalize(s: String): String = Digits.normalizeForMatch(s).lowercase()
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim().replace(Regex("\\s+"), " ")

    private fun aliases(value: String): Set<String> {
        val full = normalize(value)
        val bare = full.removePrefix("حساب ").removePrefix("بانک ").removeSuffix(" خودم").trim()
        return setOf(bare).filter { it.length >= 2 }.toSet()
    }
    private data class Hit(val account: ParserAccount, val start: Int, val end: Int)
    private fun hits(query: String, accounts: List<ParserAccount>, names: (ParserAccount) -> Set<String>): List<ParserAccount> {
        val matches = accounts.flatMap { account ->
            names(account).flatMap { phrase ->
                Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(phrase) + "(?![\\p{L}\\p{N}])")
                    .findAll(query).map { Hit(account, it.range.first, it.range.last + 1) }.toList()
            }
        }
        // A shorter bank name inside a longer name is not a second bank mention.
        return matches.filter { hit -> matches.none { other ->
            other.start <= hit.start && other.end >= hit.end && other.end - other.start > hit.end - hit.start
        } }.map { it.account }.distinctBy { it.id }
    }

    fun candidates(text: String, accounts: List<ParserAccount>): List<ParserAccount> {
        val query = normalize(text)
        val bankHits = hits(query, accounts) { aliases(it.bankName) }
        val titleHits = hits(query, accounts) { account ->
            val bankAliases = aliases(account.bankName)
            val titleAliases = aliases(account.title)
            if (bankAliases.isNotEmpty() && titleAliases.any { it in bankAliases }) emptySet() else titleAliases
        }
        val result = when {
            titleHits.isNotEmpty() && bankHits.isNotEmpty() -> {
                val intersection = titleHits.filter { title -> bankHits.any { it.id == title.id } }
                // Contradictory names must not silently choose a financial account.
                if (intersection.isEmpty()) titleHits + bankHits else intersection
            }
            titleHits.isNotEmpty() -> titleHits
            else -> bankHits
        }
        return result.distinctBy { it.id }
    }
}
