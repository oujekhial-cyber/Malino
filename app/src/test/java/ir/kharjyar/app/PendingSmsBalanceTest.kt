package ir.kharjyar.app

import ir.kharjyar.app.core.balance.AccountBalance
import ir.kharjyar.app.core.backup.BTransaction
import ir.kharjyar.app.core.backup.BackupPayload
import ir.kharjyar.app.data.db.*
import org.junit.Assert.*
import org.junit.Test

class PendingSmsBalanceTest {
    private val account = AccountEntity(id=1, title="bank", bankName="bank", createdAt=0, programBalanceOffsetRial=1000)
    private fun draft(id: Long, amount: Long, direction: Int = TxDirection.WITHDRAW) = TransactionEntity(
        id=id, accountId=1, amountRial=amount, direction=direction, occurredAt=id * 100, recordedAt=id * 100,
        source=TxSource.SMS, status=TxStatus.PENDING, affectsBalanceWhilePending=true)

    @Test fun `multiple drafts immediately affect balance but confirmation never counts twice`() {
        val a=draft(1,100); val b=draft(2,200)
        val before=AccountBalance.estimate(account,listOf(a,b))
        assertEquals(700L,before.rial)
        assertEquals(2,before.includedPendingCount)
        assertFalse(before.confirmedOnly)
        assertEquals(700L,AccountBalance.estimate(account,listOf(a.copy(status=TxStatus.CONFIRMED),b)).rial)
        assertEquals(650L,AccountBalance.estimate(account,listOf(a.copy(status=TxStatus.CONFIRMED,amountRial=150),b)).rial)
        assertEquals(800L,AccountBalance.estimate(account,listOf(a.copy(deletedAt=1),b)).rial)
        assertEquals(700L,AccountBalance.estimate(account,listOf(a,b)).rial)
        assertEquals(900L,AccountBalance.estimate(account,listOf(a,b.copy(accountId=2))).rial)
    }

    @Test fun `pending deposits and withdrawals work without changing income reports`() {
        val deposit=draft(1,300,TxDirection.DEPOSIT); val withdraw=draft(2,100)
        assertEquals(1200L,AccountBalance.estimate(account,listOf(deposit,withdraw)).rial)
        val summary=ir.kharjyar.app.core.balance.TxSummarizer.summarize(listOf(deposit,withdraw), 1)
        assertEquals(0L,summary.incomeRial); assertEquals(0L,summary.expenseRial)
    }

    @Test fun `first bank balance includes earlier drafts exactly once`() {
        val old=draft(1,100); val anchor=draft(2,200); val later=draft(3,50)
        val txs=listOf(old,anchor,later)
        val offset=AccountBalance.offsetAtSms(1,700,200,txs)
        val anchored=account.copy(programBalanceOffsetRial=offset,firstBalanceSmsId=-1)
        assertEquals(650L,AccountBalance.estimate(anchored,txs).rial)
        assertEquals(650L,AccountBalance.estimate(anchored,listOf(old,anchor.copy(status=TxStatus.CONFIRMED),later)).rial)
        assertEquals(850L,AccountBalance.estimate(anchored,listOf(old,anchor.copy(deletedAt=500),later)).rial)
    }

    @Test fun `initial balance cutoff and missing basis are respected`() {
        val old=draft(1,100)
        val newer=draft(3,200)
        val initial=account.copy(programBalanceOffsetRial=null,initialBalanceRial=1000,initialBalanceAt=200)
        assertEquals(800L,AccountBalance.estimate(initial,listOf(old,newer)).rial)
        assertEquals(1,AccountBalance.estimate(initial,listOf(old,newer)).includedPendingCount)
        val noBase=initial.copy(initialBalanceRial=null,initialBalanceAt=null)
        assertEquals(-300L,AccountBalance.estimate(noBase,listOf(old,newer)).rial)
    }

    @Test fun `legacy and unspecified drafts are excluded to protect an old balance basis`() {
        val old=draft(1,100).copy(affectsBalanceWhilePending=false)
        val marker=AccountBalance.pendingTransactionAnchor(old.id)
        val anchored=account.copy(firstBalanceSmsId=marker)
        assertEquals(1000L,AccountBalance.estimate(anchored,listOf(old)).rial)
        val released=anchored.copy(programBalanceOffsetRial=AccountBalance.releaseAnchorOffset(1000,old),firstBalanceSmsId=-1)
        assertEquals(1000L,AccountBalance.estimate(released,listOf(old.copy(status=TxStatus.CONFIRMED))).rial)
        assertEquals(1100L,AccountBalance.estimate(released,emptyList()).rial)
        assertEquals(1000L,AccountBalance.estimate(released,listOf(old.copy(affectsBalanceWhilePending=true))).rial)
    }

    @Test fun `backup preserves new draft setting and defaults to false for older backups`() {
        val original=BackupPayload(createdAt=1,transactions=listOf(BTransaction.of(draft(1,100))))
        val json=original.toJson()
        assertTrue(BackupPayload.fromJson(json).transactions.single().affectsBalanceWhilePending)
        val old=json.replace(",\"affectsBalanceWhilePending\":true", "")
        assertFalse(BackupPayload.fromJson(old).transactions.single().affectsBalanceWhilePending)
    }
}
