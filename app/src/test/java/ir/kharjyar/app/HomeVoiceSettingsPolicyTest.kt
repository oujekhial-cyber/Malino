package ir.kharjyar.app

import ir.kharjyar.app.core.money.MoneyUnit
import ir.kharjyar.app.core.nlp.HomeVoiceSettingsPolicy
import ir.kharjyar.app.core.nlp.SettingsCommand
import ir.kharjyar.app.data.prefs.Palette
import ir.kharjyar.app.data.prefs.ThemeMode
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class HomeVoiceSettingsPolicyTest {
    @Test fun `explicit single setting commands are recognized`() {
        assertEquals(SettingsCommand.Theme(Palette.OCEAN), HomeVoiceSettingsPolicy.parse("قالب برنامه را اقیانوس کن"))
        assertEquals(SettingsCommand.Theme(Palette.SAKURA), HomeVoiceSettingsPolicy.parse("تم را ساکورا کن"))
        assertEquals(SettingsCommand.Theme(null, true), HomeVoiceSettingsPolicy.parse("قالب را عوض کن"))
        assertEquals(SettingsCommand.Brightness(ThemeMode.DARK), HomeVoiceSettingsPolicy.parse("حالت شب را روشن کن"))
        assertEquals(SettingsCommand.Brightness(ThemeMode.LIGHT), HomeVoiceSettingsPolicy.parse("روشن"))
        assertEquals(SettingsCommand.Currency(MoneyUnit.TOMAN), HomeVoiceSettingsPolicy.parse("واحد پول را تومان کن"))
        assertEquals(SettingsCommand.Font(delta=10), HomeVoiceSettingsPolicy.parse("فونت را بزرگ تر کن"))
        assertEquals(SettingsCommand.AmountsVisibility(false), HomeVoiceSettingsPolicy.parse("مبالغ را نشان نده"))
        assertEquals(SettingsCommand.AmountsVisibility(true), HomeVoiceSettingsPolicy.parse("مبالغ را نمایش بده"))
    }
    @Test fun `negative hypothetical questions and multiple actions are rejected`() {
        listOf("قالب را اقیانوس نکن", "اگه قالب را اقیانوس کن", "قالب اقیانوس میشه؟",
            "قالب را اقیانوس کن و فونت را بزرگ کن", "تم را تیره کن و بعد روشن کن").forEach {
            assertNull(it, HomeVoiceSettingsPolicy.parse(it))
        }
    }
    @Test fun `no financial or destructive operation runs from home shortcut`() {
        listOf("صد هزار تومان ثبت کن", "حساب را حذف کن", "قالب اقیانوس کن و تراکنش ثبت کن",
            "قالب ویجت را اقیانوس کن", "یک بکاپ بگیر", "دسته بندی تفریح را حذف کن",
            "مانده حساب بانک ملی چنده").forEach {
            assertNull(it, HomeVoiceSettingsPolicy.parse(it))
        }
    }
    @Test fun `home places an independent accessible mic beside command shortcut`() {
        val dashboard = File("src/main/java/ir/kharjyar/app/ui/screens/DashboardScreen.kt").readText()
        assertTrue(dashboard.contains("HomeVoiceShortcut(accent = skin.accent, onClick = { showHomeVoice = true })"))
        assertTrue(dashboard.contains("if (showHomeVoice) VoiceCaptureDialog("))
        assertTrue(dashboard.contains("nav.navigate(\"quickAdd\")"))
        assertTrue(dashboard.contains("HomeVoiceSettingsPolicy.parse(spoken)"))
        assertTrue(dashboard.contains("Brush.radialGradient(listOf(accent.copy(alpha=glow), Color.Transparent))"))
        assertTrue(dashboard.contains("contentDescription=\"فرمان صوتی تنظیمات\""))
    }
}
