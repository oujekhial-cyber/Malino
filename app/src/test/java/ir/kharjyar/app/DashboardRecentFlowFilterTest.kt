package ir.kharjyar.app

import ir.kharjyar.app.data.db.TransactionEntity
import ir.kharjyar.app.data.db.TxDirection
import ir.kharjyar.app.data.db.TxNature
import ir.kharjyar.app.data.db.TxStatus
import ir.kharjyar.app.ui.screens.dashboardRecentRows
import ir.kharjyar.app.ui.screens.nextDashboardRecentFilter
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class DashboardRecentFlowFilterTest {
    private fun tx(id: Long, account: Long, direction: Int, nature: Int = TxNature.UNKNOWN, status: Int = TxStatus.CONFIRMED) =
        TransactionEntity(id = id, accountId = account, amountRial = 100, direction = direction, nature = nature, status = status, occurredAt = id, recordedAt = id)

    @Test fun `same flow toggles to all in same account but another account selects its own flow`() {
        assertEquals(2, nextDashboardRecentFilter(0, 1, 2, 1))
        assertEquals(0, nextDashboardRecentFilter(2, 1, 2, 1))
        assertEquals(1, nextDashboardRecentFilter(2, 1, 1, 1))
        assertEquals(2, nextDashboardRecentFilter(2, 1, 2, 2))
        assertEquals(1, nextDashboardRecentFilter(1, 1, 1, null))
        assertEquals(0, nextDashboardRecentFilter(1, null, 1, null))
    }

    @Test fun `scope and direction apply before recent limit`() {
        val transactions = (30L downTo 21L).map { tx(it, 2, TxDirection.WITHDRAW) } +
            listOf(tx(20, 1, TxDirection.DEPOSIT), tx(19, 1, TxDirection.WITHDRAW, TxNature.TRANSFER), tx(18, 1, TxDirection.WITHDRAW, status = TxStatus.PENDING)) +
            (17L downTo 8L).map { tx(it, 1, TxDirection.DEPOSIT) }
        assertEquals(listOf(19L, 18L), dashboardRecentRows(transactions, 1, 2).map { it.id })
        assertEquals(listOf(20L, 17L, 16L, 15L, 14L, 13L, 12L, 11L), dashboardRecentRows(transactions, 1, 1).map { it.id })
        assertEquals(listOf(20L, 19L, 18L, 17L, 16L, 15L, 14L, 13L), dashboardRecentRows(transactions, 1, 0).map { it.id })
        assertEquals((30L downTo 23L).toList(), dashboardRecentRows(transactions, null, 2).map { it.id })
        assertTrue(dashboardRecentRows(transactions, 3, 2).isEmpty())
    }

    @Test fun `account and summary tiles trigger filtering without modifying default account`() {
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/DashboardScreen.kt").readText()
        assertTrue(screen.contains("onIncome = { toggleRecentFilter(account.id, 1) }"))
        assertTrue(screen.contains("onExpense = { toggleRecentFilter(account.id, 2) }"))
        assertTrue(screen.contains("onClick={toggleRecentFilter(null,1)}"))
        assertTrue(screen.contains("onClick={toggleRecentFilter(null,2)}"))
        assertTrue(screen.contains("dashboardRecentRows(allTx, recentAccountId, recentFilter)"))
        assertTrue(screen.contains("this.selected = selected"))
        val handler = screen.substringAfter("fun toggleRecentFilter(").substringBefore("val shownRecent")
        assertFalse(handler.contains("setDefaultAccount"))
    }
}
