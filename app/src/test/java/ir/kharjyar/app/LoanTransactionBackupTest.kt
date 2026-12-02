package ir.kharjyar.app

import ir.kharjyar.app.core.backup.BackupPayload
import ir.kharjyar.app.data.db.LoanEntity
import ir.kharjyar.app.data.db.LoanInstallmentEntity
import ir.kharjyar.app.data.db.LoanKind
import org.junit.Assert.*
import org.junit.Test

class LoanTransactionBackupTest {
    @Test fun oldBackupWithoutLinksStillLoads() {
        val old = """{"createdAt":1,"loans":[{"id":3,"title":"loan","party":"bank","kind":0,"principalRial":100,"installmentAmountRial":100,"installmentCount":1,"startAt":1,"nextDueAt":2}],"installments":[{"id":4,"loanId":3,"number":1,"amountRial":100,"dueAt":2}]}"""
        val payload = BackupPayload.fromJson(old)
        assertNull(payload.loans.single().principalTransactionId)
        assertNull(payload.installments.single().paymentTransactionId)
    }

    @Test fun linksSurviveBackupRoundTrip() {
        val loan = LoanEntity(id=3, title="loan", party="bank", kind=LoanKind.BORROWED, principalRial=100,
            installmentAmountRial=100, installmentCount=1, startAt=1, nextDueAt=2, principalTransactionId=12)
        val installment = LoanInstallmentEntity(id=4, loanId=3, number=1, amountRial=100, dueAt=2, paymentTransactionId=13)
        val restored = BackupPayload.fromJson(BackupPayload(createdAt=1, loans=listOf(loan), installments=listOf(installment)).toJson())
        assertEquals(loan, restored.loans.single())
        assertEquals(installment, restored.installments.single())
    }
}
