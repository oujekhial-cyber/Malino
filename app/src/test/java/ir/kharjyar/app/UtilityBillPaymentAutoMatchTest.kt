package ir.kharjyar.app

import ir.kharjyar.app.core.sms.BillPaymentMatcher
import ir.kharjyar.app.data.db.BillPaymentRow
import ir.kharjyar.app.data.db.UtilityBillProfileEntity
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class UtilityBillPaymentAutoMatchTest {
 private val home=UtilityBillProfileEntity(id=1,title="برق خانه",type="برق",identifier="12345678")
 private fun tx(desc:String,body:String?=null,cat:String?=null,amount:Long=500_000,at:Long=1_700_000_000_000L)=
  BillPaymentRow(amountRial=amount,occurredAt=at,description=desc,counterparty="",categoryName=cat,smsBody=body)

 @Test fun paysByServiceWordNextToBillWord(){
  val t=tx(desc="پرداخت قبض برق مبلغ 500000 ریال")
  assertEquals(t,BillPaymentMatcher.latestPaymentFor(home,listOf(t),emptySet()))
  assertNull("قبض بدون نام خدمت برای اشتراک برق کافی نیست",BillPaymentMatcher.latestPaymentFor(home,listOf(tx(desc="پرداخت قبض")),emptySet()))
  assertNull("نام خدمت دیگر نباید اشتراک برق را پرداخت کند",BillPaymentMatcher.latestPaymentFor(home,listOf(tx(desc="پرداخت قبض آب")),emptySet()))
 }
 @Test fun identifierInSmsBodyWinsEvenWhenTypeIsAmbiguous(){
  val t=tx(desc="",body="بانک: پرداخت قبض به شناسه 12345678 مبلغ 500000 ریال")
  assertEquals(t,BillPaymentMatcher.latestPaymentFor(home,listOf(t),setOf("برق")))
 }
 @Test fun ambiguousTypeWithoutIdentifierIsNotGuessed(){
  val t=tx(desc="پرداخت قبض برق")
  assertNull(BillPaymentMatcher.latestPaymentFor(home,listOf(t),setOf("برق")))
 }
 @Test fun categoryOrCounterpartyAloneWithoutBillWordDoesNotPay(){
  assertNull(BillPaymentMatcher.latestPaymentFor(home,listOf(tx(desc="",cat="قبوض")),emptySet()))
 }
 @Test fun newestMatchingPaymentWins(){
  val old=tx(desc="پرداخت قبض برق",at=1_600_000_000_000L)
  val fresh=tx(desc="پرداخت قبض برق",at=1_700_000_000_000L)
  assertEquals(fresh,BillPaymentMatcher.latestPaymentFor(home,listOf(fresh,old),emptySet()))
 }
 @Test fun typeFilterDetectsLinkedAndAnonymousBills(){
  assertTrue("پیامک برق بدون لینک باید در فیلتر برق بیاید",BillPaymentMatcher.matchesTypeFilter(null,"قبض برق شناسه پرداخت 123","برق"))
  assertTrue(BillPaymentMatcher.matchesTypeFilter("آب","متن دلخواه","آب"))
  assertFalse("برق نباید در فیلتر آب بیاید",BillPaymentMatcher.matchesTypeFilter(null,"قبض برق","آب"))
  assertTrue("قبض بدون نام خدمت در «سایر» است",BillPaymentMatcher.matchesTypeFilter(null,"قبض عوارض","سایر"))
  assertFalse("قبض برق نباید در «سایر» بیاید",BillPaymentMatcher.matchesTypeFilter(null,"قبض برق","سایر"))
  assertTrue("قبض آب و برق در هر دو فیلتر می‌آید",BillPaymentMatcher.matchesTypeFilter(null,"قبض آب و برق","برق"))
  assertTrue(BillPaymentMatcher.matchesTypeFilter(null,"قبض آب و برق","آب"))
 }
 @Test fun screenOffersIdentifierEntryFirstAndShowsPaidPill(){
  val screen=File("src/main/java/ir/kharjyar/app/ui/screens/CivicCenterScreen.kt").readText()
  assertTrue(screen.contains("شناسه قبض یا شماره اشتراک"))
  assertTrue(screen.contains("entry=ENTRY_UTILITY_BILL"))
  assertTrue(screen.contains("پرداخت شده"))
  assertTrue(screen.contains("observeBillCandidates"))
  val dao=File("src/main/java/ir/kharjyar/app/data/db/Daos.kt").readText()
  assertTrue(dao.contains("fun observeBillCandidates"))
  assertTrue(dao.contains("LEFT JOIN sms_candidates"))
  assertTrue(dao.contains("t.status = 1 AND t.direction = 1 AND t.nature != 3"))
 }
}
