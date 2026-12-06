package ir.kharjyar.app.core.nlp

import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.AccountEntity
import ir.kharjyar.app.data.db.TransactionEntity
import ir.kharjyar.app.data.db.TxNature
import ir.kharjyar.app.data.db.TxStatus

sealed interface VoiceAccountMatch {
    data object NotFound:VoiceAccountMatch
    data class Ambiguous(val accounts:List<AccountEntity>):VoiceAccountMatch
    data class Selected(val account:AccountEntity):VoiceAccountMatch
}
data class VoiceMonthlyTotals(val incomeRial:Long,val expenseRial:Long,val pendingCount:Int)
object VoiceAccountQuery {
    private val generic=setOf("مانده","موجودی","حساب","حسابم","حسابهای","حسابها","های","ها","من","خودم","چقدره","چقده","چقدر","چنده","چند","است","هست","بگو","بده","نمایش","نشون","نشان","ایا","لطفا","رو","را","الان","امروز","این","ماه","ماهانه","جاری","فعلی","هزینه","هزینهها","هزینههای","خرج","خرجها","مخارج","درامد","درامدها","درامدهای","جمع","مجموع","چقدراست","بانک")
    private fun normalize(s:String)=Digits.normalizeForMatch(s).lowercase().replace(Regex("[^\\p{L}\\p{N}]+")," ").trim()
    private fun containsPhrase(text:String, phrase:String):Boolean = phrase.length>=2 &&
        Regex("(?:^| )"+Regex.escape(phrase)+"(?: |$)").containsMatchIn(text)
    fun resolve(text:String, accounts:List<AccountEntity>):VoiceAccountMatch {
        val active=accounts.filter { !it.archived }
        if(active.isEmpty())return VoiceAccountMatch.NotFound
        val query=normalize(text)
        val titleMatches=active.filter { containsPhrase(query,normalize(it.title)) }
        val precise=titleMatches.filter { normalize(it.title)!=normalize(it.bankName) && normalize(it.title).length>normalize(it.bankName).length }
        val matched=if(precise.isNotEmpty()) precise else active.filter { containsPhrase(query,normalize(it.title)) || containsPhrase(query,normalize(it.bankName)) }
        val unidentified=query.split(' ').any { it.isNotBlank() && it !in generic && !it.all(Char::isDigit) }
        val candidates=if(matched.isNotEmpty())matched else if(unidentified)emptyList() else active
        return when(candidates.size){0->VoiceAccountMatch.NotFound;1->VoiceAccountMatch.Selected(candidates.single());else->VoiceAccountMatch.Ambiguous(candidates)}
    }
    /** Confirmed actual income/expense only: excludes transfers, neutral flows, trash and drafts. */
    fun monthly(transactions:List<TransactionEntity>,accountId:Long,from:Long,to:Long):VoiceMonthlyTotals {
        val filtered=transactions.filter{it.accountId==accountId && it.deletedAt==null && it.occurredAt>=from && it.occurredAt<to}
        fun total(nature:Int)=filtered.filter{it.status==TxStatus.CONFIRMED && it.nature==nature}
            .fold(0L){sum,tx->Math.addExact(sum,tx.amountRial)}
        return VoiceMonthlyTotals(total(TxNature.INCOME),total(TxNature.EXPENSE),filtered.count{it.status==TxStatus.PENDING})
    }
}
