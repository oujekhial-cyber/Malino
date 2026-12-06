package ir.kharjyar.app.core.transfer

import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.TransactionEntity
import ir.kharjyar.app.data.db.TxDirection
import ir.kharjyar.app.data.db.TxNature
import ir.kharjyar.app.data.db.TxSource
import ir.kharjyar.app.data.db.TxStatus
import kotlin.math.abs

/** Conservative suggestion, not proof of ownership or a substitute for user review. */
data class SmsTransferEvidence(val transaction: TransactionEntity, val body: String)

object VerifiedSmsTransfer {
    const val GROUP_NOTE = "auto-sms-transfer-v1"
    const val WINDOW_MS = 10 * 60 * 1000L

    private fun eligible(e: SmsTransferEvidence): Boolean {
        val tx = e.transaction
        val body = Digits.normalizeForMatch(e.body)
        val reference = Digits.normalize(tx.refNumber).trim()
        val hasTransferWord = listOf("انتقال", "حواله", "کارت به کارت", "ساتنا", "پایا").any(body::contains)
        val excluded = listOf("کارمزد", "خرید", "قبض", "سود", "تسهیلات", "وام", "ناموفق", "لغو").any(body::contains)
        return tx.source == TxSource.SMS && tx.smsId != null && tx.status == TxStatus.PENDING &&
            tx.deletedAt == null && !tx.userEdited && tx.affectsBalanceWhilePending &&
            tx.transferGroupId == null && tx.nature == TxNature.UNKNOWN && tx.amountRial > 0 &&
            tx.direction in listOf(TxDirection.DEPOSIT, TxDirection.WITHDRAW) &&
            reference.length in 8..19 && reference.all { it in '0'..'9' } &&
            hasTransferWord && !excluded
    }

    private fun compatible(a: SmsTransferEvidence, b: SmsTransferEvidence): Boolean {
        val x = a.transaction; val y = b.transaction
        return x.id != y.id && x.accountId != y.accountId && x.direction != y.direction &&
            x.amountRial == y.amountRial && abs(x.occurredAt - y.occurredAt) <= WINDOW_MS &&
            Digits.normalize(x.refNumber).trim() == Digits.normalize(y.refNumber).trim()
    }

    /** Both sides must have exactly one possible counterpart. Never pick the nearest among collisions. */
    fun match(targetId: Long, messages: List<SmsTransferEvidence>): Long? {
        val candidates = messages.filter(::eligible)
        val target = candidates.singleOrNull { it.transaction.id == targetId } ?: return null
        val other = candidates.filter { compatible(target, it) }.singleOrNull() ?: return null
        if (candidates.count { compatible(other, it) } != 1) return null
        return other.transaction.id
    }
}
