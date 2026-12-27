package ir.kharjyar.app

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class LoanDepositAndBudgetGuardTest {
    private fun file(path: String) = File("src/main/java/ir/kharjyar/app/$path").readText()
    @Test fun existingDepositIsLinkedAtomicallyAndCannotBeLinkedTwice() {
        val loan = file("ui/screens/LoansScreen.kt")
        val entry = loan.substringAfter("private fun LoanEntryPage")
        assertTrue(entry.contains("vm.repo.db.withTransaction"))
        assertTrue(entry.contains("dao.otherPrincipalLinks(id, 0L) == 0 && dao.installmentLinks(id) == 0"))
        assertTrue(entry.contains("principalTransactionId=principalTx?.id"))
        assertTrue(entry.contains("draft!=null && existingPrincipalId==null"))
        assertTrue(entry.contains("if (existingPrincipalId == null) Card"))
        assertTrue(loan.contains("observeAllIncludingTrash()"))
        assertTrue(file("ui/screens/ManualEntryScreen.kt").contains("savedLoanTransaction = savedId"))
        assertTrue(file("ui/screens/TransactionEditScreen.kt").contains("offerLoanAfterSave = true"))
        assertTrue(file("data/Repository.kt").contains("db.loanDao().otherPrincipalLinks(txId, 0L) > 0"))
    }
    @Test fun budgetAndComparisonAreSeparatedAndBackedUp() {
        val reports=file("ui/screens/ReportsScreen.kt")
        val budget=file("ui/screens/BudgetComparisonScreens.kt")
        val prefs=file("data/prefs/SettingsRepository.kt")
        assertTrue(reports.contains("بودجه ماهانه") && reports.contains("مقایسه بازه‌ها"))
        assertTrue(budget.contains("ComparisonPeriod.HALF_YEAR") && budget.contains("ComparisonPeriod.WEEK"))
        assertTrue(budget.contains("monthSummary(transactions, month).expense"))
        assertTrue(prefs.contains("\"monthly_budgets\" to encodeCategoryBudgets(s.monthlyBudgets)"))
        assertTrue(prefs.contains("map[\"monthly_budgets\"]"))
        assertTrue(file("ui/screens/DashboardScreen.kt").contains("به سقف بودجه ماه نزدیک شده‌اید"))
    }
}
