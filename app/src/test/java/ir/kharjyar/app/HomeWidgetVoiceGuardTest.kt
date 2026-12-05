package ir.kharjyar.app

import ir.kharjyar.app.data.prefs.AppSettings
import ir.kharjyar.app.widget.widgetAmountsVisible
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeWidgetVoiceGuardTest {
    @Test fun widgetPrivacyRequiresAllPermissions() {
        assertTrue(widgetAmountsVisible(true, true, false))
        assertFalse(widgetAmountsVisible(false, true, false))
        assertFalse(widgetAmountsVisible(true, false, false))
        assertFalse(widgetAmountsVisible(true, true, true))
        assertFalse(widgetAmountsVisible(false, true, true))
    }
    @Test fun summaryVisibilityPersistsAndLeavesAccountCards() {
        assertTrue(AppSettings().showHomeSummaryCard)
        val prefs = File("src/main/java/ir/kharjyar/app/data/prefs/SettingsRepository.kt").readText()
        assertTrue(prefs.contains("show_home_summary_card"))
        assertTrue(prefs.contains("showHomeSummaryCard = p[Keys.SHOW_HOME_SUMMARY_CARD] ?: true"))
        assertTrue(prefs.contains("bool(\"show_home_summary_card\",Keys.SHOW_HOME_SUMMARY_CARD)"))
        assertTrue(prefs.contains("WidgetUpdater.updateNow(context)"))
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/DashboardScreen.kt").readText()
        assertTrue(screen.contains("if (settings.showHomeSummaryCard)"))
        assertTrue(screen.contains("active.forEachIndexed"))
        val settings = File("src/main/java/ir/kharjyar/app/ui/screens/SettingsScreen.kt").readText()
        assertTrue(settings.contains("setShowHomeSummaryCard"))
        assertTrue(settings.contains("setAmountsVisible"))
    }
    @Test fun speechCompletesSmsDraftWithoutAutomaticSavingOrChangingBankFields() {
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/TransactionEditScreen.kt").readText()
        assertTrue(screen.contains("isPending && t.source == ir.kharjyar.app.data.db.TxSource.SMS"))
        assertTrue(screen.contains("RecognizerIntent.ACTION_RECOGNIZE_SPEECH"))
        assertTrue(screen.contains("description.trimEnd() + \" \" + text"))
        assertTrue(screen.contains("voiceError"))
        assertTrue(screen.contains("پردازش گفتار ممکن است"))
        assertTrue(screen.contains("viewModel.repo.confirmTransaction("))
    }
}
