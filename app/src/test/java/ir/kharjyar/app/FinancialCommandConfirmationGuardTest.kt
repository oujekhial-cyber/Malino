package ir.kharjyar.app

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class FinancialCommandConfirmationGuardTest {
    private val src = File("src/main/java/ir/kharjyar/app/ui/screens/QuickAddScreen.kt").readText()
    @Test fun transactionWritesOnlyAfterExplicitReview() {
        assertTrue(src.contains("title = { Text(\"بررسی فرمان مالی\") }"))
        assertTrue(src.contains("parsedOriginal = requestText"))
        assertTrue(src.contains("if (input != requestText)"))
        assertTrue(src.contains("if (ready) persistCompletedTransaction(p)"))
        assertEquals(2, Regex("persistCompletedTransaction\\(p").findAll(src).count())
        assertFalse(src.contains("LaunchedEffect(parsed,autoRegisterPending)"))
        assertTrue(src.contains("if (savingTransaction || !transactionReady(p)) return"))
        assertTrue(src.contains("!showTransactionReview && parsed?.accountId==null"))
        assertTrue(src.contains("Text(\"اصلاح مبلغ\")"))
    }
    @Test fun specializedCommandsAreQueuedBeforeFormAndAreNotSavedByPopup() {
        assertTrue(src.contains("draftReview = FinancialDraftReview.Obligation"))
        assertTrue(src.contains("draftReview = FinancialDraftReview.Feature"))
        assertTrue(src.contains("هنوز چیزی ثبت نشده است"))
        assertTrue(src.contains("تأیید و تکمیل فرم"))
        assertTrue(src.contains("draftReview = null; autoRegisterPending = false"))
    }
}
