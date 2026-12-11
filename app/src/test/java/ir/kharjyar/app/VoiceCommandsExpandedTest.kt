package ir.kharjyar.app

import ir.kharjyar.app.core.nlp.*
import ir.kharjyar.app.data.db.CivicMessageEntity
import ir.kharjyar.app.data.db.CivicMessageKind
import ir.kharjyar.app.data.db.VehicleEntity
import ir.kharjyar.app.data.prefs.Palette
import ir.kharjyar.app.data.prefs.ThemeMode
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class VoiceCommandsExpandedTest {
    @Test fun queriesTakePrecedenceAndDoNotPretendToBeMutations() {
        assertEquals(VoiceQuery.Gold18, VoiceQueryParser.parse("قیمت طلای ۱۸ عیار الان چنده"))
        assertEquals(VoiceQuery.Gold18, VoiceQueryParser.parse("نرخ طلای هجده عیار چقدر است"))
        assertEquals(VoiceQuery.VehicleFines, VoiceQueryParser.parse("جریمه ماشین خودم چقدره"))
        assertEquals(VoiceQuery.AccountBalance, VoiceQueryParser.parse("موجودی حساب ملی چقدره"))
        assertEquals(VoiceQuery.Help, VoiceQueryParser.parse("راهنمای دستورات صوتی"))
        assertNull(VoiceQueryParser.parse("ده گرم طلا خریدم"))
    }
    @Test fun navigationDoesNotRouteEveryDisplayRequestToTransactions() {
        assertEquals("reports", AppCommandRouter.route("گزارش را نمایش بده"))
        assertEquals("marketPulse", AppCommandRouter.route("قیمت طلا را نمایش بده"))
        assertEquals("widgetSettings", AppCommandRouter.route("تنظیمات ویجت رو باز کن"))
        assertEquals("financialCalendar", AppCommandRouter.route("تقویم مالی رو باز کن"))
        assertEquals("civicCenter", AppCommandRouter.route("قبض ها رو نمایش بده"))
        assertNull(AppCommandRouter.route("وام گرفتم"))
    }
    @Test fun appearanceUnderstandsDirectSpeechButDoesNotMisrouteGoldPrice() {
        assertEquals(SettingsCommand.Brightness(ThemeMode.DARK),SettingsCommandParser.parse("تیره"))
        assertEquals(SettingsCommand.Brightness(ThemeMode.LIGHT),SettingsCommandParser.parse("روشن"))
        assertEquals(SettingsCommand.Theme(Palette.OCEAN),SettingsCommandParser.parse("تم آبی"))
        assertNull(SettingsCommandParser.parse("قیمت طلا چنده"))
    }
    @Test fun fineSummaryOnlyIncludesMatchingMessagesAndFlagsMissingAmounts() {
        val own = VehicleEntity(id=1,title="پراید",plate="69ی519ایران83")
        val other = VehicleEntity(id=2,title="پژو",plate="15ب123ایران22",ownerName="پدر")
        val messages = listOf(
            CivicMessageEntity(id=1,kind=CivicMessageKind.TRAFFIC_FINE,sender="x",body="مبلغ جریمه: ۱۰۰٬۰۰۰ ریال",receivedAt=1,fingerprint="a",vehicleId=1),
            CivicMessageEntity(id=2,kind=CivicMessageKind.TRAFFIC_FINE,sender="x",body="جریمه بدون مبلغ",receivedAt=2,fingerprint="b",vehicleId=1),
            CivicMessageEntity(id=3,kind=CivicMessageKind.TRAFFIC_FINE,sender="x",body="مبلغ جریمه: ۲۰۰٬۰۰۰ ریال",receivedAt=3,fingerprint="c",vehicleId=2),
            CivicMessageEntity(id=4,kind=CivicMessageKind.UTILITY_BILL,sender="x",body="مبلغ جریمه: ۹۰۰٬۰۰۰ ریال",receivedAt=4,fingerprint="d",vehicleId=1)
        )
        val result=VoiceFineQuery.summarize("جریمه ماشین خودم چقدره",listOf(own,other),messages) as VoiceFineResult.Summary
        assertEquals(own.id,result.vehicle.id);assertEquals(2,result.messageCount)
        assertEquals(100_000L,result.knownAmountRial!!);assertEquals(1,result.missingAmounts)
        assertTrue(VoiceFineQuery.summarize("جریمه چقدره",listOf(own,other),messages) is VoiceFineResult.Ambiguous)
        assertTrue(VoiceFineQuery.summarize("خلافی",emptyList(),messages) is VoiceFineResult.NoVehicle)
        assertTrue(VoiceFineQuery.summarize("جریمه ماشین سمند چقدره",listOf(own),messages) is VoiceFineResult.NoVehicle)
    }
    @Test fun sensitiveOperationsRetainReviewAndOfflineSpeechPolicy() {
        val screen=File("src/main/java/ir/kharjyar/app/ui/screens/QuickAddScreen.kt").readText()
        val speaker=File("src/main/java/ir/kharjyar/app/ui/components/VoiceAnswerSpeaker.kt").readText()
        val voice=File("src/main/java/ir/kharjyar/app/ui/components/VoiceCaptureDialog.kt").readText()
        assertTrue(screen.contains("is SettingsCommand.Theme -> if(spoken)"))
        assertTrue(screen.contains("تأیید تغییر تنظیمات"))
        assertTrue(screen.contains("نه استعلام رسمی خلافی"))
        assertTrue(speaker.contains("!it.isNetworkConnectionRequired"))
        assertFalse(voice.contains("اگر تا ۵ ثانیه صحبت نکنید"))
        assertTrue(voice.contains("فرمان خود را بگویید"))
    }
}
