package ir.kharjyar.app

import ir.kharjyar.app.core.sms.CivicSmsClassifier
import ir.kharjyar.app.core.sms.UtilityBillMatcher
import ir.kharjyar.app.data.db.CivicMessageKind
import ir.kharjyar.app.data.db.UtilityBillProfileEntity
import ir.kharjyar.app.data.prefs.CIVIC_SMS_WINDOWS
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class UtilityBillProfileMatcherTest {
 private val home=UtilityBillProfileEntity(id=7,title="برق خانه",type="برق",identifier="۱۲۳۴۵۶۷۸")
 @Test fun matchesOnlyPreviouslyRegisteredIdentifier(){
  assertEquals(7L,UtilityBillMatcher.uniqueProfileId("توانیر: شناسه قبض 12345678 مبلغ ۵۰۰٬۰۰۰ ریال",listOf(home)))
  assertNull(UtilityBillMatcher.uniqueProfileId("قبض برق با شناسه 87654321 صادر شد",listOf(home)))
 }
 @Test fun ambiguousIdentifierDoesNotGuessDestination(){
  val duplicate=home.copy(id=8,title="محل دیگر")
  assertNull(UtilityBillMatcher.uniqueProfileId("شناسه قبض 12345678",listOf(home,duplicate)))
 }
 @Test fun receiverLinksProfileWhenAvailableAndStillInsertsUnmatchedBills(){
  val receiver=File("src/main/java/ir/kharjyar/app/receiver/SmsReceiver.kt").readText()
  val db=File("src/main/java/ir/kharjyar/app/data/db/KharjYarDatabase.kt").readText()
  assertTrue(receiver.contains("allUtilityBillsOnce"))
  assertTrue(receiver.contains("utilityBillId = utilityBillId"))
  assertTrue(db.contains("MIGRATION_16_17")&&db.contains("version = 30"))
  assertFalse("قبض بدون شناسه نباید دیگر حذف شود",receiver.contains("utilityBillId == null) return@launch"))
 }
 @Test fun billMessagesWithoutProfileAreStillClassified(){
  assertEquals(CivicMessageKind.UTILITY_BILL,CivicSmsClassifier.classify("9000","صورتحساب گاز ماهانه مبلغ 300000 تومان"))
  assertEquals(CivicMessageKind.UTILITY_BILL,CivicSmsClassifier.classify("water","قبض آب و فاضلاب شناسه پرداخت 1234567"))
  assertEquals(CivicMessageKind.UTILITY_BILL,CivicSmsClassifier.classify("5000","بدهی دوره برق شما قابل پرداخت است"))
  assertNull(CivicSmsClassifier.classify("BANK","خرید از فروشگاه زنجیره‌ای 500000 ریال"))
 }
 @Test fun civicSmsWindowOptionsAreExactlyTheOfferedRanges(){
  assertEquals(listOf(0,7,30,180,365),CIVIC_SMS_WINDOWS)
 }
}
