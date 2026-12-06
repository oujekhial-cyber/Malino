package ir.kharjyar.app

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceModeSelectorGuardTest {
    @Test fun `appearance uses named icons and persists the selected mode`() {
        val settings = File("src/main/java/ir/kharjyar/app/ui/screens/SettingsScreen.kt").readText()
        val appearance = settings.substringAfter("if (section == \"appearance\")").substringBefore("// ---------- حساب پیش‌فرض ----------")
        assertTrue(appearance.contains("SectionCard(\"قالب‌ها\")"))
        assertTrue(appearance.contains("label = \"قالب\""))
        assertFalse(appearance.contains("تم برنامه"))
        assertFalse(appearance.contains("تم انتخابی روی پس‌زمینه"))
        assertFalse(appearance.contains("options = ThemeMode.entries"))
        assertTrue(appearance.contains("BrightnessModeSelector(settings.themeMode)"))
        assertTrue(appearance.contains("settingsRepo.setThemeMode(mode)"))
        listOf("ThemeMode.LIGHT, \"روشن\", Icons.Filled.LightMode",
            "ThemeMode.DARK, \"شب\", Icons.Filled.DarkMode",
            "ThemeMode.SYSTEM, \"خودکار\", Icons.Filled.Brightness6",
            "selectableGroup()", "role = Role.RadioButton").forEach { assertTrue(it, settings.contains(it)) }
        val theme = File("src/main/java/ir/kharjyar/app/ui/theme/Theme.kt").readText()
        assertTrue(theme.contains("ThemeMode.SYSTEM -> isSystemInDarkTheme()"))
    }
}
