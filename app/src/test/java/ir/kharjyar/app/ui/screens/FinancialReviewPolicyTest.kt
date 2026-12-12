package ir.kharjyar.app.ui.screens

import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.nlp.ParseConfidence
import ir.kharjyar.app.core.nlp.ParsedTransaction
import ir.kharjyar.app.data.db.TxDirection
import ir.kharjyar.app.data.db.TxNature
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialReviewPolicyTest {
    private val complete = ParsedTransaction(
        amountRial = 50000, direction = TxDirection.WITHDRAW, nature = TxNature.EXPENSE,
        accountId = 1, accountTitle = "حساب", categoryId = 2, categoryName = "خوراک",
        description = "", date = PersianDate(1403, 1, 1), hour = 12, minute = 0,
        dateExplicit = true, confidence = ParseConfidence.HIGH, warnings = emptyList()
    )
    @Test fun requiresAmountAccountCategoryDateAndExplicitDirection() {
        assertTrue(transactionReady(complete))
        assertFalse(transactionReady(complete.copy(amountRial = null)))
        assertFalse(transactionReady(complete.copy(amountRial = 0)))
        assertFalse(transactionReady(complete.copy(accountId = null)))
        assertFalse(transactionReady(complete.copy(categoryId = null)))
        assertFalse(transactionReady(complete.copy(dateExplicit = false)))
        assertTrue(transactionReady(complete.copy(dateExplicit = false, dateAssumedToday = true)))
        assertFalse(transactionReady(complete.copy(warnings = listOf("نوع تراکنش مشخص نبود"))))
    }
    @Test fun ownTransferNeedsDistinctDestination() {
        val transfer = complete.copy(nature = TxNature.TRANSFER, categoryId = null, transferToOwn = true)
        assertFalse(transactionReady(transfer))
        assertFalse(transactionReady(complete.copy(nature = TxNature.TRANSFER, warnings = listOf("مقصد انتقال مشخص نشد"))))
        assertFalse(transactionReady(transfer.copy(targetAccountId = 3, direction = TxDirection.DEPOSIT)))
        assertFalse(transactionReady(transfer.copy(targetAccountId = 1)))
        assertTrue(transactionReady(transfer.copy(targetAccountId = 3)))
    }
}
