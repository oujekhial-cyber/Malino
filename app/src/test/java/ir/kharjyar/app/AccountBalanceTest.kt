package ir.kharjyar.app

import ir.kharjyar.app.core.balance.AccountBalance
import ir.kharjyar.app.core.balance.BalanceSource
import ir.kharjyar.app.data.db.AccountEntity
import ir.kharjyar.app.data.db.TransactionEntity
import ir.kharjyar.app.data.db.TxDirection
import ir.kharjyar.app.data.db.TxStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountBalanceTest {

    private fun account(initial: Long? = null, at: Long? = null) = AccountEntity(
        id = 1,
        title = "جاری",
        bankName = "ملت",
        initialBalanceRial = initial,
        initialBalanceAt = at,
        createdAt = 0
    )

    private fun tx(
        id: Long,
        amount: Long,
        direction: Int,
        at: Long,
        status: Int = TxStatus.CONFIRMED,
        balanceAfter: Long? = null,
        accountId: Long = 1
    ) = TransactionEntity(
        id = id,
        accountId = accountId,
        amountRial = amount,
        direction = direction,
        occurredAt = at,
        recordedAt = at,
        status = status,
        balanceAfterRial = balanceAfter
    )

    @Test
    fun noBasis_returnsNone() {
        val e = AccountBalance.estimate(account(), emptyList())
        assertNull(e.rial)
        assertEquals(BalanceSource.NONE, e.source)
    }

    @Test
    fun initialPlusConfirmedTransactions() {
        val e = AccountBalance.estimate(
            account(initial = 1_000_000, at = 100),
            listOf(
                tx(1, 200_000, TxDirection.DEPOSIT, 200),
                tx(2, 50_000, TxDirection.WITHDRAW, 300)
            )
        )
        assertEquals(BalanceSource.INITIAL_PLUS_TX, e.source)
        assertEquals(1_150_000L, e.rial)
        assertEquals(100L, e.asOf)
    }

    @Test
    fun pendingTransactionsAreExcluded_butCounted() {
        val e = AccountBalance.estimate(
            account(initial = 1_000_000, at = 100),
            listOf(
                tx(1, 200_000, TxDirection.DEPOSIT, 200),
                tx(2, 999_000, TxDirection.WITHDRAW, 300, status = TxStatus.PENDING)
            )
        )
        assertEquals(1_200_000L, e.rial)
        assertEquals(1, e.pendingCount)
    }

    @Test
    fun smsDoesNotOverrideProgramBalance() {
        val e = AccountBalance.estimate(
            account(initial = 1_000_000, at = 100),
            listOf(
                tx(1, 300_000, TxDirection.WITHDRAW, 500, balanceAfter = 2_000_000),
                tx(2, 100_000, TxDirection.DEPOSIT, 600)
            )
        )
        assertEquals(BalanceSource.INITIAL_PLUS_TX, e.source)
        assertEquals(800_000L, e.rial)
        assertEquals(100L, e.asOf)
    }

    @Test
    fun olderSmsBalanceLosesToNewerInitialBalance() {
        val e = AccountBalance.estimate(
            account(initial = 5_000_000, at = 900),
            listOf(tx(1, 300_000, TxDirection.WITHDRAW, 500, balanceAfter = 2_000_000))
        )
        assertEquals(BalanceSource.INITIAL_PLUS_TX, e.source)
        assertEquals(5_000_000L, e.rial)
    }

    @Test
    fun otherAccountsAreIgnored() {
        val e = AccountBalance.estimate(
            account(initial = 1_000_000, at = 0),
            listOf(tx(1, 500_000, TxDirection.WITHDRAW, 200, accountId = 2))
        )
        assertEquals(1_000_000L, e.rial)
    }

    @Test
    fun transactionsWithoutInitialStillProduceProgramBalance() {
        val e=AccountBalance.estimate(account(),listOf(
            tx(1,10_000_000,TxDirection.DEPOSIT,100),
            tx(2,2_500_000,TxDirection.WITHDRAW,200)
        ))
        assertEquals(BalanceSource.TRANSACTIONS_ONLY,e.source)
        assertEquals(7_500_000L,e.rial)
    }

    @Test
    fun smsWithoutInitialDoesNotOverrideTransactionNet() {
        val e = AccountBalance.estimate(
            account(),
            listOf(tx(1, 10_000, TxDirection.WITHDRAW, 400, balanceAfter = 750_000))
        )
        assertEquals(BalanceSource.TRANSACTIONS_ONLY, e.source)
        assertEquals(-10_000L, e.rial)
    }
    @Test
    fun migrationFreezesLegacyBalanceAndDeletionAndRestorationChangeIt() {
        val original = account(initial = 1_000_000, at = 100)
        val old = listOf(tx(1, 300_000, TxDirection.WITHDRAW, 500, balanceAfter = 2_000_000), tx(2, 100_000, TxDirection.DEPOSIT, 600))
        val migrated = original.copy(programBalanceOffsetRial = AccountBalance.legacyOffset(original, old))
        assertEquals(2_100_000L, AccountBalance.estimate(migrated, old).rial)
        assertEquals(2_000_000L, AccountBalance.estimate(migrated, old.dropLast(1)).rial)
        assertEquals(2_400_000L, AccountBalance.estimate(migrated, old.drop(1)).rial)
        assertEquals(2_100_000L, AccountBalance.estimate(migrated, old).rial)
        val backdated = tx(3, 50_000, TxDirection.DEPOSIT, 50)
        assertEquals(2_150_000L, AccountBalance.estimate(migrated, old + backdated).rial)
        assertEquals(2_100_000L, AccountBalance.estimate(migrated, old + backdated.copy(status = TxStatus.PENDING)).rial)
        assertEquals(2_100_000L, AccountBalance.estimate(migrated, old + backdated.copy(deletedAt = 900)).rial)
    }

    @Test
    fun migratedAccountWithoutInitialRetainsSmsBalanceEvenIfSmsTransactionDeleted() {
        val a = account()
        val list = listOf(tx(1, 10_000, TxDirection.WITHDRAW, 400, balanceAfter = 750_000))
        val anchored = a.copy(programBalanceOffsetRial = AccountBalance.legacyOffset(a, list))
        assertEquals(750_000L, AccountBalance.estimate(anchored, list).rial)
        assertEquals(760_000L, AccountBalance.estimate(anchored, emptyList()).rial)
    }

    @Test
    fun firstSmsOffsetRetainsLaterConfirmedActivityAndIgnoresDrafts() {
        val transactions = listOf(
            tx(1, 200, TxDirection.DEPOSIT, 100),
            tx(2, 50, TxDirection.WITHDRAW, 300),
            tx(3, 999, TxDirection.DEPOSIT, 150, status = TxStatus.PENDING)
        )
        val offset = AccountBalance.offsetAtSms(1, 1_000, 200, transactions)
        val anchored = account().copy(programBalanceOffsetRial = offset)
        assertEquals(950L, AccountBalance.estimate(anchored, transactions).rial)
        assertEquals(1_000L, AccountBalance.estimate(anchored, transactions.filter { it.id != 2L }).rial)
    }

    @Test fun accountBalanceDoesNotApplyImplicitPercentageOrCrossAccountTransfers() {
        val from = account(initial = 100_000, at = 0)
        val outgoing = tx(1, 30_000, TxDirection.WITHDRAW, 200).copy(nature = ir.kharjyar.app.data.db.TxNature.TRANSFER)
        val incomingOtherAccount = tx(2, 30_000, TxDirection.DEPOSIT, 200, accountId = 2).copy(nature = ir.kharjyar.app.data.db.TxNature.TRANSFER)
        assertEquals(70_000L, AccountBalance.estimate(from, listOf(outgoing, incomingOtherAccount)).rial)
        assertEquals(100_000L, AccountBalance.estimate(from, emptyList()).rial)
        assertEquals(100_000L, AccountBalance.estimate(from, listOf(outgoing.copy(deletedAt = 300))).rial)
    }

}
