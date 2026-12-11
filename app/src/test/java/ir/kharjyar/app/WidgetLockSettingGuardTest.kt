package ir.kharjyar.app

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetLockSettingGuardTest {
    @Test fun `security option reuses stored preference and immediately refreshes the widget`() {
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/SettingsScreen.kt").readText()
        val prefs = File("src/main/java/ir/kharjyar/app/data/prefs/SettingsRepository.kt").readText()
        val widget = File("src/main/java/ir/kharjyar/app/widget/KharjYarWidget.kt").readText()
        assertTrue(screen.contains("checked = settings.widgetShowNumbersWhenLocked"))
        assertTrue(screen.contains("setWidgetShowNumbersWhenLocked(show)"))
        assertTrue(screen.substringAfter("setWidgetShowNumbersWhenLocked(show)").substringBefore("زمان قفل پس از خروج").contains("WidgetUpdater.updateNow(context)"))
        assertTrue(screen.substringAfter("setAppLock(true)").substringBefore("} else {").contains("WidgetUpdater.updateNow(context)"))
        assertTrue(screen.substringAfter("setAppLock(false)").substringBefore("if (settings.appLockEnabled)").contains("WidgetUpdater.updateNow(context)"))
        assertTrue(prefs.contains("widgetShowNumbersWhenLocked = p[Keys.WIDGET_NUMBERS_LOCKED] ?: false"))
        assertTrue(widget.contains("settings.appLockEnabled && !settings.widgetShowNumbersWhenLocked"))
        assertTrue(widget.contains("widgetAmountsVisible(settings.amountsVisible, settings.widgetShowNumbers, hideNumbers)"))
    }
}
