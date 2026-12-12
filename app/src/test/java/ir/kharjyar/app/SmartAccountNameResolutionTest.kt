package ir.kharjyar.app

import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.money.MoneyUnit
import ir.kharjyar.app.core.nlp.*
import ir.kharjyar.app.data.db.AccountEntity
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class SmartAccountNameResolutionTest {
    private val accounts = listOf(
        ParserAccount(1, "حساب ملی", "بانک ملی"),
        ParserAccount(2, "پس انداز", "ملی"),
        ParserAccount(3, "حقوق", "ملت")
    )
    private fun parse(text: String) = TransactionParser.parse(text, accounts, emptyList(), MoneyUnit.RIAL, PersianDate(1405, 7, 2))

    @Test fun `unique bank or title is detected but shared bank is ambiguous`() {
        assertEquals(3L, parse("امروز ۵۰۰ هزار ریال از بانک ملت برداشت کردم").accountId)
        assertEquals(2L, parse("امروز ۵۰۰ هزار ریال از حساب پس‌انداز برداشت کردم").accountId)
        assertNull(parse("امروز ۵۰۰ هزار ریال از حساب ملی برداشت کردم").accountId)
        assertEquals(2L, parse("امروز ۵۰۰ هزار ریال از حساب پس انداز بانک ملی برداشت کردم").accountId)
    }
    @Test fun `overlapping bank names use the complete spoken name`() {
        val overlapping = listOf(ParserAccount(10, "اول", "صادرات"), ParserAccount(11, "دوم", "توسعه صادرات"))
        assertEquals(listOf(11L), AccountNameResolver.candidates("از بانک توسعه صادرات برداشت کردم", overlapping).map { it.id })
        assertEquals(listOf(10L), AccountNameResolver.candidates("از بانک صادرات برداشت کردم", overlapping).map { it.id })
    }
    @Test fun `conflicting names and partial words never choose arbitrarily`() {
        assertNull(parse("امروز ۵۰۰ هزار ریال از حساب حقوق بانک ملی برداشت کردم").accountId)
        assertNull(parse("امروز یک میلیارد ریال برداشت کردم").accountId)
    }
    @Test fun `ambiguous source or destination is never guessed during transfer`() {
        val source = parse("از حساب ملی به حساب حقوق ۵۰۰ هزار ریال انتقال دادم")
        assertNull(source.accountId)
        assertEquals(3L, source.targetAccountId)
        val target = parse("از حساب حقوق به بانک ملی ۵۰۰ هزار ریال انتقال دادم")
        assertEquals(3L, target.accountId)
        assertNull(target.targetAccountId)
        assertTrue(target.warnings.any { it.contains("مقصد انتقال مشخص نشد") })
    }
    @Test fun `voice account queries share the same conservative resolver`() {
        val active = accounts.map { AccountEntity(id=it.id, title=it.title, bankName=it.bankName, createdAt=0) }
        assertTrue(VoiceAccountQuery.resolve("مانده بانک ملی چقدره", active) is VoiceAccountMatch.Ambiguous)
        assertEquals(2L, (VoiceAccountQuery.resolve("مانده حساب پس انداز بانک ملی چقدره", active) as VoiceAccountMatch.Selected).account.id)
        assertEquals(3L, (VoiceAccountQuery.resolve("مانده بانک ملت چقدره", active) as VoiceAccountMatch.Selected).account.id)
    }
    @Test fun `confirmation is separate and stale drafts are invalidated`() {
        val s = File("src/main/java/ir/kharjyar/app/ui/screens/QuickAddScreen.kt").readText()
        assertTrue(s.indexOf("تشخیص محلی ( آفلاین )") < s.indexOf("تأیید و ثبت فرمان"))
        assertFalse(s.contains("تشخیص و تأیید ثبت"))
        assertTrue(s.contains("parsedOriginal == input"))
        assertTrue(s.contains("if (value != input) { parsed=null"))
        assertTrue(s.contains("if (ready) persistCompletedTransaction(p)"))
        assertTrue(s.contains("onLongClick={showVoiceTooltip=true}"))
        assertTrue(s.contains("onClick={showVoiceTooltip=false;showVoiceGuide=true}"))
        assertTrue(s.contains("Popup(alignment=Alignment.TopEnd"))
    }
}
