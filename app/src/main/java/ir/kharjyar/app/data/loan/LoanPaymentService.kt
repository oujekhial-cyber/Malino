package ir.kharjyar.app.data.loan

import androidx.room.withTransaction
import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.*

/** A payment and its optional account transaction are committed or rolled back together. */
class LoanPaymentService(private val db: KharjYarDatabase) {
    data class Payment(
        val loanId: Long,
        val installmentId: Long,
        val accountId: Long?,
        val amountRial: Long,
        val penaltyRial: Long,
        val paidAt: Long,
        val note: String,
        val registerTransaction: Boolean
    )

    suspend fun save(payment: Payment) = db.withTransaction {
        require(payment.amountRial > 0 && payment.penaltyRial >= 0)
        val total = Math.addExact(payment.amountRial, payment.penaltyRial)
        val dao = db.loanDao()
        val txDao = db.transactionDao()
        val loan = dao.loanById(payment.loanId) ?: error("Loan not found")
        val installment = dao.installmentById(payment.installmentId) ?: error("Installment not found")
        require(installment.loanId == loan.id && !installment.noInstallment)
        val previous = installment.paymentTransactionId?.let { txDao.byIdIncludingTrash(it) }
        if (previous != null && previous.deletedAt == null && !payment.registerTransaction) error("Linked transaction is active")
        var txId = installment.paymentTransactionId
        if (payment.registerTransaction) {
            val accountId = payment.accountId ?: error("Account not selected")
            val account = db.accountDao().byId(accountId) ?: error("Account not found")
            require(!account.archived || previous?.accountId == accountId)
            val lent = loan.kind == LoanKind.LENT
            val direction = if (lent) TxDirection.DEPOSIT else TxDirection.WITHDRAW
            if (previous == null) {
                txId = txDao.insert(TransactionEntity(
                    accountId = accountId, amountRial = total, direction = direction, nature = TxNature.NEUTRAL,
                    description = "${if (lent) "دریافت" else "پرداخت"} قسط ${Digits.toPersian(installment.number.toString())} وام ${loan.title}",
                    occurredAt = payment.paidAt, recordedAt = System.currentTimeMillis(), source = TxSource.MANUAL,
                    status = TxStatus.CONFIRMED, counterparty = loan.party, userEdited = true
                ))
            } else {
                // Reuse the same row, even in trash, so restoring it later cannot duplicate the payment.
                txDao.update(previous.copy(accountId = accountId, amountRial = total, direction = direction,
                    occurredAt = payment.paidAt, status = TxStatus.CONFIRMED, deletedAt = null, userEdited = true))
            }
        }
        dao.updateInstallment(installment.copy(paid = true, paidAt = payment.paidAt,
            paidAmountRial = payment.amountRial, penaltyRial = payment.penaltyRial,
            paymentNote = payment.note.trim(), paymentTransactionId = txId))
        val rows = dao.installmentsOfLoan(loan.id)
        val following = rows.filterNot { it.paid || it.noInstallment }.minByOrNull { it.number }
        val principalAfter = rows.filter { it.paid }.sumOf { it.paidAmountRial ?: it.amountRial }
        val residual = (loan.principalRial - principalAfter).coerceAtLeast(0)
        if (following == null && residual > 0) {
            val number = (rows.maxOfOrNull { it.number } ?: 0) + 1
            val due = PersianDate.fromMillis(installment.dueAt).plusMonths(1).startOfDayMillis()
            dao.insertInstallments(listOf(LoanInstallmentEntity(loanId = loan.id, number = number, amountRial = residual, dueAt = due)))
            dao.updateLoan(loan.copy(installmentCount = loan.installmentCount + 1, nextDueAt = due, closed = false))
        } else {
            dao.updateLoan(loan.copy(nextDueAt = following?.dueAt ?: loan.nextDueAt, closed = following == null && residual == 0L))
        }
    }

    /** The linked, app-created transaction is soft-deleted with the payment and its ID retained. */
    suspend fun remove(loanId: Long, installmentId: Long) = db.withTransaction {
        val dao = db.loanDao()
        val current = dao.installmentById(installmentId) ?: error("Installment not found")
        val loan = dao.loanById(loanId) ?: error("Loan not found")
        require(current.loanId == loan.id)
        if (current.paid) {
            current.paymentTransactionId?.let { txId -> db.transactionDao().byId(txId)?.let { db.transactionDao().delete(it.id) } }
            dao.updateInstallment(current.copy(paid = false, paidAt = null, paidAmountRial = null, penaltyRial = 0, paymentNote = ""))
            dao.updateLoan(loan.copy(nextDueAt = minOf(loan.nextDueAt, current.dueAt), closed = false))
        }
    }
}
