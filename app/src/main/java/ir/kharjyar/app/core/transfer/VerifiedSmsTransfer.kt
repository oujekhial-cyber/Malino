package ir.kharjyar.app.core.transfer

import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.TransactionEntity
import ir.kharjyar.app.data.db.TxDirection
import ir.kharjyar.app.data.db.TxNature
import ir.kharjyar.app.data.db.TxSource
import ir.kharjyar.app.data.db.TxStatus

/** A reversible suggestion for two SMS drafts, not proof that the transfer was internal. */
data class SmsTransferEvidence(val transaction: TransactionEntity, val body: String)

object VerifiedSmsTransfer {
    const val GROUP_NOTE = "auto-sms-transfer-v1"
    const val WINDOW_MS = 60_000L

    fun ordinaryNature(direction: Int): Int = when (direction) {
        TxDirection.DEPOSIT -> TxNature.INCOME
        TxDirection.WITHDRAW -> TxNature.EXPENSE
        else -> TxNature.UNKNOWN
    }

    private fun eligible(e: SmsTransferEvidence): Boolean {
        val tx = e.transaction
        val body = Digits.normalizeForMatch(e.body)
        val excluded = listOf("کارمزد", "خرید", "قبض", "سود", "تسهیلات", "وام", "ناموفق", "لغو").any(body::contains)
        return tx.source == TxSource.SMS && tx.smsId != null && tx.status == TxStatus.PENDING &&
            tx.deletedAt == null && !tx.userEdited && tx.affectsBalanceWhilePending &&
            tx.transferGroupId == null && !tx.timeIsApproximate && tx.amountRial > 0 &&
            tx.direction in listOf(TxDirection.DEPOSIT, TxDirection.WITHDRAW) &&
            tx.nature in listOf(TxNature.UNKNOWN, ordinaryNature(tx.direction)) && !excluded
    }

    private fun compatible(a: SmsTransferEvidence, b: SmsTransferEvidence): Boolean {
        val x = a.transaction; val y = b.transaction
        // Compare the date and minute actually extracted from both messages, not receipt time.
        return x.id != y.id && x.accountId != y.accountId && x.direction != y.direction &&
            x.amountRial == y.amountRial && Math.floorDiv(x.occurredAt, WINDOW_MS) == Math.floorDiv(y.occurredAt, WINDOW_MS)
    }

    /** Both sides must have exactly one possible counterpart. Never pick among collisions. */
    fun match(targetId: Long, messages: List<SmsTransferEvidence>): Long? {
        val candidates = messages.filter(::eligible)
        val target = candidates.singleOrNull { it.transaction.id == targetId } ?: return null
        val other = candidates.filter { compatible(target, it) }.singleOrNull() ?: return null
        if (candidates.count { compatible(other, it) } != 1) return null
        return other.transaction.id
    }
}
