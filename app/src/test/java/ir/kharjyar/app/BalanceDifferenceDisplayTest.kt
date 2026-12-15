package ir.kharjyar.app

import ir.kharjyar.app.core.balance.BalanceComparison
import ir.kharjyar.app.core.balance.compareBalances
import ir.kharjyar.app.core.money.Money
import ir.kharjyar.app.core.money.MoneyUnit
import ir.kharjyar.app.core.text.Digits
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class BalanceDifferenceDisplayTest {
    private fun ascii(value: String) = Digits.normalize(value)

    @Test fun `sub-toman difference is reported in rials not zero tomans`() {
        assertEquals(BalanceComparison.MISMATCH, compareBalances(0, 3))
        assertEquals("3 ریال", ascii(Money.formatDifference(0, 3, MoneyUnit.TOMAN)))
        assertEquals(MoneyUnit.RIAL, Money.comparisonDisplayUnit(0, 3, MoneyUnit.TOMAN))
        assertEquals(MoneyUnit.RIAL, Money.comparisonDisplayUnit(1001, 1009, MoneyUnit.TOMAN))
    }
    @Test fun `difference preserves remainder even for more than one toman`() {
        assertEquals("11 ریال", ascii(Money.formatDifference(1, 12, MoneyUnit.TOMAN)))
        assertEquals("2 تومان", ascii(Money.formatDifference(10, 30, MoneyUnit.TOMAN)))
        assertEquals("20 ریال", ascii(Money.formatDifference(30, 10, MoneyUnit.RIAL)))
        assertEquals(MoneyUnit.TOMAN, Money.comparisonDisplayUnit(1000, 1000, MoneyUnit.TOMAN))
        assertEquals(MoneyUnit.TOMAN, Money.comparisonDisplayUnit(null, 3, MoneyUnit.TOMAN))
    }
    @Test fun `difference cannot overflow signed long`() {
        assertEquals("18،446،744،073،709،551،615 ریال", ascii(Money.formatDifference(Long.MIN_VALUE, Long.MAX_VALUE, MoneyUnit.TOMAN)))
    }
    @Test fun `dashboard uses exact display and keeps privacy masking`() {
        val dashboard = File("src/main/java/ir/kharjyar/app/ui/screens/DashboardScreen.kt").readText()
        assertTrue(dashboard.contains("Money.comparisonDisplayUnit(est.rial, bankSnapshot?.balanceRial, settings.moneyUnit)"))
        assertTrue(dashboard.contains("Money.formatDifference(est.rial!!,it.balanceRial,settings.moneyUnit) else \"••••••\""))
        assertFalse(dashboard.contains("kotlin.math.abs(est.rial!!-it.balanceRial)"))
        assertTrue(dashboard.contains("if (amountVisible && hasDiscrepancy) balanceDifferenceDirection"))
        assertTrue(dashboard.contains("discrepancyDirection?.let"))
    }
}
