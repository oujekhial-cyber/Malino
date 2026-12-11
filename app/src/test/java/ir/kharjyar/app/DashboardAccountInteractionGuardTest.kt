package ir.kharjyar.app

import ir.kharjyar.app.ui.components.cashCardTitle
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class DashboardAccountInteractionGuardTest {
    @Test fun cashTitleCombinesOnlyPresentValues() {
        assertEquals("صندوق نقدی خودم", cashCardTitle("صندوق نقدی", "خودم"))
        assertEquals("کیف پول", cashCardTitle(" کیف پول ", " "))
        assertEquals("خودم", cashCardTitle("", " خودم "))
    }

    @Test fun cashCardsKeepTheirBalanceAndFlowsButNotBankControls() {
        val dashboard = File("src/main/java/ir/kharjyar/app/ui/screens/DashboardScreen.kt").readText()
        val card = File("src/main/java/ir/kharjyar/app/ui/components/BankCard.kt").readText()
        val panel = dashboard.substringAfter("private fun AccountBelowCardPanel(").substringBefore("private fun AccountBalanceTile(")
        val cash = card.substringAfter("private fun CashFundCard(").substringBefore("private fun CardField(")
        assertTrue(panel.contains("if (!isCash)"))
        assertTrue(panel.indexOf("if (!isCash)") < panel.indexOf("AccountBalanceTile(\"مانده برنامه\""))
        assertTrue(panel.contains("CompactAccountFlow(\"واریز\""))
        assertTrue(panel.contains("CompactAccountFlow(\"برداشت\""))
        assertTrue(cash.contains("cashCardTitle(title, ownerName)"))
        assertTrue(cash.contains("balanceText"))
        assertFalse(cash.contains("CashMetaPill"))
        assertFalse(dashboard.contains("آخرین صفحه: افزودن حساب"))
    }

    @Test fun refreshShowsProgressAndPreventsRepeatedRequests() {
        val dashboard = File("src/main/java/ir/kharjyar/app/ui/screens/DashboardScreen.kt").readText()
        assertTrue(dashboard.contains("account.id in refreshingBalanceAccounts"))
        assertTrue(dashboard.contains("enabled=!refreshing"))
        assertTrue(dashboard.contains("rememberInfiniteTransition(label=\"balanceRefresh\")"))
        assertTrue(dashboard.contains("rotationZ=rotation"))
        assertTrue(dashboard.contains("در حال خواندن"))
        assertTrue(dashboard.contains("refreshingBalanceAccounts=refreshingBalanceAccounts-account.id"))
    }
}
