package ir.kharjyar.app

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiAutoRegistrationGuardTest {
    private val settings = File("src/main/java/ir/kharjyar/app/ui/screens/ExperimentalAiSettingsSection.kt").readText()
    private val quick = File("src/main/java/ir/kharjyar/app/ui/screens/QuickAddScreen.kt").readText()

    @Test fun `AI shortcut is described as requiring confirmation`() {
        assertTrue(settings.contains("میان‌بر بررسی و ثبت"))
        assertTrue(settings.contains("فقط پس از بررسی و تأیید شما"))
        assertTrue(quick.contains("تشخیص و تأیید ثبت"))
    }

    @Test fun `no state effect can auto persist a financial draft`() {
        assertFalse(quick.contains("LaunchedEffect(parsed,autoRegisterPending)"))
        assertFalse(quick.contains("autoRegisterPending=true;analyzeWithAi()"))
        assertTrue(quick.contains("showTransactionReview = true"))
        assertTrue(quick.contains("if (ready) persistCompletedTransaction(p)"))
        assertTrue(quick.contains("transactionReady(p)"))
    }
}
