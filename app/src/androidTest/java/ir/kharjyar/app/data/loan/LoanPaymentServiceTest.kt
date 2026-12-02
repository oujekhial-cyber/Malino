package ir.kharjyar.app.data.loan

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.kharjyar.app.core.balance.AccountBalance
import ir.kharjyar.app.data.db.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LoanPaymentServiceTest {
    private lateinit var db: KharjYarDatabase
    private lateinit var service: LoanPaymentService
    private var accountId = 0L
    private var secondId = 0L
    @Before fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KharjYarDatabase::class.java).build()
        service = LoanPaymentService(db)
        accountId = db.accountDao().insert(AccountEntity(title = "A", bankName = "A", initialBalanceRial = 1000, createdAt = 0))
        secondId = db.accountDao().insert(AccountEntity(title = "B", bankName = "B", initialBalanceRial = 1000, createdAt = 0))
    }
    @After fun close() { db.close() }

    private suspend fun installment(kind: Int): Pair<Long, Long> {
        val loanId = db.loanDao().insertLoan(LoanEntity(title="Loan", party="P", kind=kind, principalRial=100,
            installmentAmountRial=100, installmentCount=1, startAt=1, nextDueAt=1))
        db.loanDao().insertInstallments(listOf(LoanInstallmentEntity(loanId=loanId, number=1, amountRial=100, dueAt=1)))
        return loanId to db.loanDao().installmentsOfLoan(loanId).single().id
    }
    private fun payment(ids: Pair<Long, Long>, account: Long? = accountId, amount: Long = 100, penalty: Long = 5, register: Boolean = true) =
        LoanPaymentService.Payment(ids.first, ids.second, account, amount, penalty, 1000, "note", register)

    @Test fun paymentEditTrashAndRepaymentReuseTransaction() = runBlocking {
        val ids = installment(LoanKind.BORROWED)
        service.save(payment(ids))
        val first = db.loanDao().installmentById(ids.second)!!
        val txId = first.paymentTransactionId!!
        assertEquals(895L, AccountBalance.estimate(db.accountDao().byId(accountId)!!, db.transactionDao().allIncludingTrashOnce()).rial)
        service.save(payment(ids, secondId, 90, 10))
        assertEquals(txId, db.loanDao().installmentById(ids.second)!!.paymentTransactionId)
        assertEquals(1000L, AccountBalance.estimate(db.accountDao().byId(accountId)!!, db.transactionDao().allIncludingTrashOnce()).rial)
        assertEquals(900L, AccountBalance.estimate(db.accountDao().byId(secondId)!!, db.transactionDao().allIncludingTrashOnce()).rial)
        db.transactionDao().delete(txId)
        service.save(payment(ids, accountId))
        assertNull(db.transactionDao().byId(txId)!!.deletedAt)
        service.remove(ids.first, ids.second)
        assertFalse(db.loanDao().installmentById(ids.second)!!.paid)
        assertNotNull(db.transactionDao().byIdIncludingTrash(txId)!!.deletedAt)
        assertEquals(1, db.loanDao().unpaidInstallmentLinks(txId))
        service.save(payment(ids))
        assertEquals(txId, db.loanDao().installmentById(ids.second)!!.paymentTransactionId)
        assertEquals(1, db.transactionDao().allIncludingTrashOnce().size)
    }

    @Test fun lentIsDepositAndOptOutDoesNotCreateTransaction() = runBlocking {
        val lent = installment(LoanKind.LENT)
        service.save(payment(lent))
        val tx = db.transactionDao().byId(db.loanDao().installmentById(lent.second)!!.paymentTransactionId!!)!!
        assertEquals(TxDirection.DEPOSIT, tx.direction)
        assertEquals(TxNature.NEUTRAL, tx.nature)
        val borrowed = installment(LoanKind.BORROWED)
        service.save(payment(borrowed, account = null, register = false))
        assertNull(db.loanDao().installmentById(borrowed.second)!!.paymentTransactionId)
        assertEquals(1, db.transactionDao().allIncludingTrashOnce().size)
    }

    @Test fun invalidAccountRollsBackPayment() = runBlocking {
        val ids = installment(LoanKind.BORROWED)
        try { service.save(payment(ids, account = 9999)); fail("expected failure") } catch (_: IllegalStateException) { }
        assertFalse(db.loanDao().installmentById(ids.second)!!.paid)
        assertTrue(db.transactionDao().allIncludingTrashOnce().isEmpty())
    }
}
