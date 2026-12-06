package ir.kharjyar.app

import ir.kharjyar.app.assets.GoldPriceService
import ir.kharjyar.app.core.nlp.*
import ir.kharjyar.app.data.db.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class VoiceVehicleAndFinanceTest {
    private val cars=listOf(
        VehicleEntity(id=1,title="پژو پارس TU5",plate="56س673ایران73"),
        VehicleEntity(id=2,title="پژو پارس معمولی",plate="56م673ایران73"),
        VehicleEntity(id=3,title="پراید",plate="56س673ایران45",ownerName="پدر")
    )
    private fun chosen(text:String)=SpokenVehicleMatcher.candidates(text,cars).map{it.id}
    @Test fun speechRecognizesAlphabetNamesAndIranCode() {
        listOf("جریمه پارس تیوفایو 56 سین 673 ایران 73 چقده",
            "جریمه ماشین پژو پارس تی یو فایو پلاک ۵۶ سین ۶۷۳ ۷۳ چقدره",
            "جریمه پلاک پنجاه و شش سین ششصد و هفتاد و سه ایران هفتاد و سه چقدره",
            "جریمه ۵۶ س ۶۷۳ ایران ۷۳ چقدره",
            "جریمه پلاک 56 حرف سین 673 ایران شماره 73 چقدره").forEach { assertEquals(it,listOf(1L),chosen(it)) }
        assertEquals(listOf(2L),chosen("جریمه 56 میم 673 ایران 73 چقدره"))
        assertEquals(listOf(1L,3L),chosen("جریمه 56 سین 673 چقدره"))
        assertEquals(emptyList<Long>(),chosen("جریمه پارس تیوفایو پلاک 56 میم 673 ایران 73 چقدره"))
        assertEquals(emptyList<Long>(),chosen("جریمه پارس پلاک 56 سین 673 ایران 99 چقدره"))
        assertEquals(emptyList<Long>(),chosen("جریمه پارس پلاک 56 سین چقدره"))
        assertEquals(emptyList<Long>(),chosen("جریمه پارس 56 سین 673 ایران چهل چقدره"))
        val alif=VehicleEntity(id=9,title="ماشین",plate="12الف345ایران11")
        assertEquals(listOf(9L),SpokenVehicleMatcher.candidates("جریمه ۱۲ الف ۳۴۵ ایران ۱۱ چنده",listOf(alif)).map{it.id})
    }
    @Test fun namesDisambiguateWithoutInventingAnotherVehicle() {
        assertEquals(listOf(1L),chosen("جریمه ماشین پارس تیوفایو چقدره"))
        assertEquals(listOf(1L,2L),chosen("جریمه پژو پارس چقدره"))
        assertEquals(emptyList<Long>(),chosen("جریمه ماشین سمند چقدره"))
        assertEquals(emptyList<Long>(),chosen("جریمه پارس سمند چقدره"))
        assertEquals(listOf(1L,2L),chosen("جریمه ماشین خودم چقدره"))
        assertEquals(listOf(1L,2L),chosen("جریمه پژو چقدره"))
    }
    @Test fun commonGoldAndMonthlyPhrasesRouteWithoutMutations() {
        assertEquals(VoiceQuery.Gold18,VoiceQueryParser.parse("قیمت طلا امروز چنده"))
        assertEquals(VoiceQuery.Gold18,VoiceQueryParser.parse("قیمت طلا چنده"))
        assertEquals(VoiceQuery.AccountMonthly,VoiceQueryParser.parse("هزینه های این ماه حساب ملی چقدره"))
        assertEquals(VoiceQuery.AccountMonthly,VoiceQueryParser.parse("درآمد این ماه حساب ملی"))
        assertEquals(VoiceQuery.AccountBalance,VoiceQueryParser.parse("موجودی حساب بانک ملی چقدره"))
        assertNull(VoiceQueryParser.parse("ثبت هزینه این ماه حساب ملی"))
    }
    @Test fun namedAccountsDoNotGuessAndMonthTotalsExcludeOtherFlows() {
        val a=AccountEntity(id=1,title="ملی شخصی",bankName="ملی",createdAt=0)
        val b=AccountEntity(id=2,title="ملی شرکت",bankName="ملی",createdAt=0)
        assertTrue(VoiceAccountQuery.resolve("موجودی حساب ملی چنده",listOf(a,b)) is VoiceAccountMatch.Ambiguous)
        assertEquals(a,(VoiceAccountQuery.resolve("هزینه این ماه حساب ملی شخصی چقدره",listOf(a,b)) as VoiceAccountMatch.Selected).account)
        assertTrue(VoiceAccountQuery.resolve("موجودی حساب ملت چنده",listOf(a)) is VoiceAccountMatch.NotFound)
        assertEquals(a,(VoiceAccountQuery.resolve("هزینه های این ماه حسابم چقدره",listOf(a)) as VoiceAccountMatch.Selected).account)
        fun tx(id:Long,account:Long,nature:Int,amount:Long,at:Long=50,status:Int=TxStatus.CONFIRMED,deleted:Long?=null)=
            TransactionEntity(id=id,accountId=account,amountRial=amount,direction=TxDirection.DEPOSIT,nature=nature,occurredAt=at,recordedAt=at,status=status,deletedAt=deleted)
        val items=listOf(tx(1,1,TxNature.INCOME,300),tx(2,1,TxNature.EXPENSE,100),tx(3,1,TxNature.TRANSFER,900),
            tx(4,1,TxNature.NEUTRAL,800),tx(5,1,TxNature.INCOME,600,status=TxStatus.PENDING),
            tx(6,1,TxNature.EXPENSE,700,deleted=80),tx(7,2,TxNature.INCOME,400),tx(8,1,TxNature.EXPENSE,500,at=100))
        assertEquals(VoiceMonthlyTotals(300,100,1),VoiceAccountQuery.monthly(items,1,0,100))
    }
    @Test fun voicePricesRequireTheInstrumentCurrentLabelAndNeverGuess() {
        assertEquals(200_000_000L,GoldPriceService.parseVoiceCurrentRial("<div>نرخ فعلی:</div><b>۲۰۰,۰۰۰,۰۰۰</b>","geram18")!!)
        assertNull(GoldPriceService.parseVoiceCurrentRial("<div>نرخ فعلی ناموجود</div><b>200,000,000</b>","geram18"))
        assertNull(GoldPriceService.parseVoiceCurrentRial("<script>{\"price\":\"200,000,000\"}</script>","geram18"))
        val screen=File("src/main/java/ir/kharjyar/app/ui/screens/QuickAddScreen.kt").readText()
        assertTrue(screen.contains("VoiceResultDialog(content, speechNotice)"))
        assertTrue(screen.contains("\"GOLD18\",\"GOLD24\",\"MESGHAL\",\"MELTED\""))
        assertTrue(screen.contains("if(!settings.amountsVisible)"))
        assertTrue(screen.contains("نه استعلام رسمی خلافی"))
    }
}
