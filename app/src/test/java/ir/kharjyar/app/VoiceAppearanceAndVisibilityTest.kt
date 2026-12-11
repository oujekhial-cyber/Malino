package ir.kharjyar.app

import ir.kharjyar.app.core.nlp.SettingsCommand
import ir.kharjyar.app.core.nlp.SettingsCommandParser
import ir.kharjyar.app.core.nlp.VoiceQuery
import ir.kharjyar.app.core.nlp.VoiceQueryParser
import ir.kharjyar.app.data.prefs.Palette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VoiceAppearanceAndVisibilityTest {
    @Test fun `spoken template names and random changes are understood`() {
        listOf(
            "قالب برنامه رو اقیانوس کن" to Palette.OCEAN,
            "قالب رو شکوفه نئون بذار" to Palette.SAKURA,
            "قالب روشنای روز" to Palette.VIOLET,
            "قالب طلای شاهانه رو انتخاب کن" to Palette.GOLD,
            "قالب مینیمال شب" to Palette.MINIMAL_NIGHT,
            "تم آبی" to Palette.OCEAN
        ).forEach { (text, palette) -> assertEquals(text, SettingsCommand.Theme(palette), SettingsCommandParser.parse(text)) }
        listOf("قالب برنامه رو عوض کن", "قالب را تغییر بده", "تم رو عوض کن").forEach {
            assertEquals(it, SettingsCommand.Theme(null, true), SettingsCommandParser.parse(it))
        }
    }

    @Test fun `show and hide are explicit and negation wins`() {
        val hide = listOf("اعداد را پنهان کن", "اعداد رو مخفی کن", "اعداد رو نشان نده", "اعداد رو نشون نده",
            "نمایش اعداد را خاموش کن", "نمایش اعداد را غیرفعال کن", "نمایش اعداد رو غیر فعال کن",
            "مبلغ ها نمایش داده نشود", "اعداد نشان داده نشود", "نذار اعداد نمایش داده بشه")
        val show = listOf("اعداد رو نشون بده", "اعداد را نشان بده", "نمایش اعداد رو فعال کن", "نمایش مبالغ را روشن کن",
            "اعداد نمایش داده شود", "مبالغ را آشکار کن")
        hide.forEach { assertEquals(it, SettingsCommand.AmountsVisibility(false), SettingsCommandParser.parse(it)) }
        show.forEach { assertEquals(it, SettingsCommand.AmountsVisibility(true), SettingsCommandParser.parse(it)) }
    }

    @Test fun `queries and scoped requests do not change global settings`() {
        listOf("تنظیمات نمایش اعداد را باز کن", "عدد چنده", "مبلغ قبض را نمایش بده", "اعداد ویجت رو روشن کن",
            "قالب ویجت رو عوض کن", "قالب برنامه چیست؟", "موجودی حساب ملی رو نشان بده").forEach {
            assertNull(it, SettingsCommandParser.parse(it))
        }
        assertEquals(VoiceQuery.AccountBalance, VoiceQueryParser.parse("موجودی حساب ملی رو نشان بده"))
        assertEquals(VoiceQuery.Gold18, VoiceQueryParser.parse("قیمت طلا چنده"))
    }

    @Test fun `spoken changes use existing privacy and widget update path`() {
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/QuickAddScreen.kt").readText()
        val prefs = File("src/main/java/ir/kharjyar/app/data/prefs/SettingsRepository.kt").readText()
        val widget = File("src/main/java/ir/kharjyar/app/widget/KharjYarWidget.kt").readText()
        assertTrue(screen.contains("is SettingsCommand.AmountsVisibility -> if(spoken)"))
        assertTrue(screen.contains("viewModel.settingsRepo.setAmountsVisible(command.visible)"))
        assertTrue(screen.contains("بروزرسانی ویجت ناموفق بود"))
        assertTrue(screen.contains("is SettingsCommand.Theme -> if(spoken)"))
        assertTrue(screen.contains("differentPalette(settings.palette)"))
        assertTrue(prefs.substringAfter("suspend fun setAmountsVisible").substringBefore("suspend fun setShowHomeSummaryCard").contains("WidgetUpdater.updateNow(context)"))
        assertTrue(widget.contains("settings.widgetShowNumbersWhenLocked"))
        assertFalse(screen.contains("setWidgetShowNumbersWhenLocked(command.visible)"))
    }
}
