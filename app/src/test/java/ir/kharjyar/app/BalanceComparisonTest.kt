package ir.kharjyar.app

import ir.kharjyar.app.core.balance.BalanceComparison
import ir.kharjyar.app.core.balance.compareBalances
import ir.kharjyar.app.core.balance.balanceDifferenceDirection
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import org.junit.Assert.assertTrue

class BalanceComparisonTest {
    @Test fun equalValuesIncludingZeroMatch() {
        assertEquals(BalanceComparison.MATCH, compareBalances(0, 0))
        assertEquals(BalanceComparison.MATCH, compareBalances(125000, 125000))
    }
    @Test fun differentValuesAreDiscrepant() {
        assertEquals(BalanceComparison.MISMATCH, compareBalances(125000, 126000))
        assertEquals(BalanceComparison.MISMATCH, compareBalances(Long.MIN_VALUE, Long.MAX_VALUE))
    }
    @Test fun missingValuesAreNeverAFalseMatchOrMismatch() {
        assertEquals(BalanceComparison.UNKNOWN, compareBalances(null, 0))
        assertEquals(BalanceComparison.UNKNOWN, compareBalances(0, null))
        assertEquals(BalanceComparison.UNKNOWN, compareBalances(null, null))
    }
    @Test fun directionIsCorrectWithoutOverflow() {
        assertEquals("مانده برآوردی برنامه بیشتر از مانده پیامکی است", balanceDifferenceDirection(101, 100))
        assertEquals("مانده برآوردی برنامه کمتر از مانده پیامکی است", balanceDifferenceDirection(99, 100))
        assertEquals("مانده برآوردی برنامه بیشتر از مانده پیامکی است", balanceDifferenceDirection(Long.MAX_VALUE, Long.MIN_VALUE))
        assertNull(balanceDifferenceDirection(null, 100))
        assertNull(balanceDifferenceDirection(100, 100))
    }
    @Test fun refreshReadsPersistedSnapshotAndUsesIndependentTimers() {
        val dashboard = File("src/main/java/ir/kharjyar/app/ui/screens/DashboardScreen.kt").readText()
        assertTrue(dashboard.contains("bankBalanceSnapshotDao().byAccount(account.id)"))
        assertTrue(dashboard.contains("greenBalanceTimers.remove(accountId)?.cancel()"))
        assertTrue(dashboard.contains("delay(30_000)"))
        assertTrue(dashboard.contains("delay(5_000)"))
        assertTrue(dashboard.contains("timedMessageJob?.cancel()"))
        assertTrue(dashboard.contains("BalanceComparison.MISMATCH -> timedMessage(\"مانده برنامه دارای مغایرت است\")"))
        assertTrue(dashboard.contains("compareBalances(est.rial, bankSnapshot?.balanceRial) == BalanceComparison.MISMATCH"))
    }
}
