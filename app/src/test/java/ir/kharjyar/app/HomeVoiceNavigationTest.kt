package ir.kharjyar.app

import ir.kharjyar.app.core.nlp.AppCommandRouter
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class HomeVoiceNavigationTest {
    @Test fun `every settings page can be addressed explicitly`() {
        val routes = mapOf(
            "صفحه ویجت رو باز کن" to "widgetSettings",
            "قالب ها رو باز کن" to "settings/appearance",
            "مدیریت حساب رو باز کن" to "settings/account",
            "نمایش اعداد و واحد پول رو باز کن" to "settings/numbers",
            "مجوزها و اعلان ها رو باز کن" to "settings/permissions",
            "تنظیمات امنیت رو باز کن" to "settings/security",
            "حریم خصوصی رو باز کن" to "settings/privacy",
            "دستیار هوشمند آزمایشی رو باز کن" to "settings/experimentalAi",
            "درباره ما رو باز کن" to "settings/about",
            "دسته بندی ها رو باز کن" to "categories",
            "سطل زباله رو باز کن" to "trash",
            "پشتیبان گیری و بازیابی رو باز کن" to "backup",
            "پیامک های تبلیغاتی رو باز کن" to "blockedSenders",
            "جست و جوی سراسری رو باز کن" to "globalSearch"
        )
        routes.forEach { (speech, route) -> assertEquals(speech, route, AppCommandRouter.route(speech)) }
    }
    @Test fun `multiple pages are offered and no page is guessed`() {
        assertEquals(setOf("checks", "debts"), AppCommandRouter.navigationOptions("برو به صفحه چک و بدهی").toSet())
        assertNull(AppCommandRouter.route("برو به صفحه چک و بدهی"))
        assertNull(AppCommandRouter.route("چک را ثبت کن"))
        assertNull(AppCommandRouter.route("صفحه چک را باز کن و بدهی را حذف کن"))
    }
    @Test fun `home hands other commands to center and financial review is retained`() {
        val home = File("src/main/java/ir/kharjyar/app/ui/screens/DashboardScreen.kt").readText()
        val quick = File("src/main/java/ir/kharjyar/app/ui/screens/QuickAddScreen.kt").readText()
        val form = File("src/main/java/ir/kharjyar/app/ui/screens/ManualEntryScreen.kt").readText()
        assertTrue(home.contains("prepareHomeVoiceCommand(spoken)"))
        assertTrue(home.contains("startEngine = VoiceEngine.VOSK"))
        assertTrue(quick.contains("takeHomeVoiceCommand()"))
        assertTrue(quick.contains("if (homeVoiceCommand == null) showVoice = true"))
        assertTrue(quick.contains("if (ready) persistCompletedTransaction(p)"))
        assertTrue(quick.contains("کدام صفحه باز شود؟"))
        assertTrue(form.indexOf("AccountPicker(active,accountId)") < form.indexOf("AmountTextField(value=amountText"))
    }
}
