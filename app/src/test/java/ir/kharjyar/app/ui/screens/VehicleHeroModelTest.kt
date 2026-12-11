package ir.kharjyar.app.ui.screens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
class VehicleHeroModelTest {
 @Test fun mapsOnlyMatchingModels() {
  assertEquals(VehicleHeroModel.PEUGEOT_405, vehicleHeroModel("پژو ۴۰۵ GLX", "خودرو سواری"))
  assertEquals(VehicleHeroModel.PARS, vehicleHeroModel("پژو پارس سال", "خودرو سواری"))
  assertEquals(VehicleHeroModel.PEUGEOT_206, vehicleHeroModel("پژو ۲۰۶", "خودرو سواری"))
  assertEquals(VehicleHeroModel.SAMAND, vehicleHeroModel("سمند LX", "خودرو سواری"))
  assertEquals(VehicleHeroModel.PRIDE_131, vehicleHeroModel("پراید ۱۳۱", "خودرو سواری"))
  assertEquals(VehicleHeroModel.PEUGEOT_206_SD, vehicleHeroModel("پژو ۲۰۶ صندوقدار", "خودرو سواری"))
  assertNull(vehicleHeroModel("پراید ۱۵۱", "وانت"))
  assertNull(vehicleHeroModel("کوییک GX", "خودرو سواری"))
 }
 @Test fun supportsMoreDomesticAndChineseCars() {
  val cases = listOf(
   VehicleHeroModel.PEUGEOT_207 to listOf("پژو ۲۰۷", "Peugeot 207i", "207"),
   VehicleHeroModel.QUICK to listOf("کوییک", "کوییک R", "Quick R", "کوئیک"),
   VehicleHeroModel.TARA to listOf("تارا اتوماتیک", "Tara V4"),
   VehicleHeroModel.SAINA_S to listOf("ساینا S", "ساینا اس", "Saina S"),
   VehicleHeroModel.X55_PRO to listOf("ام وی ام ایکس ۵۵ پرو", "MVM X55 Pro", "ایکس۵۵پرو"),
   VehicleHeroModel.JAC_S5 to listOf("جک اس ۵", "جک S5", "JAC S5"),
   VehicleHeroModel.TIGGO_7_PRO to listOf("فونیکس تیگو ۷ پرو", "Tiggo 7 Pro", "تیگو هفت پرو"),
   VehicleHeroModel.ARRIZO_6_PRO to listOf("چری آریزو ۶ پرو", "Arrizo 6 Pro", "اریزو شش پرو"),
   VehicleHeroModel.FIDELITY_PRIME to listOf("بهمن فیدلیتی پرایم", "Fidelity Prime")
  )
  cases.forEach { (expected, names) -> names.forEach { assertEquals(expected, vehicleHeroModel(it, "خودرو سواری")) } }
 }
 @Test fun similarNumbersAndOtherVariantsAreNotMisidentified() {
  listOf("ام وی ام X55", "ام وی ام X550 پرو", "تیگو ۷", "تیگو ۷ پرو مکس", "آریزو ۶",
   "فیدلیتی پرستیژ", "فیدلیتی الیت", "جک S50", "آئودی S5", "جک S5 نیوفیس", "پژو ۲۰۷ صندوقدار",
   "ساینا EX", "تارانتولا", "کوییک GX").forEach { assertNull(vehicleHeroModel(it, "خودرو سواری")) }
  assertNull(vehicleHeroModel("جک اس ۵", "ماشین‌آلات"))
  assertNull(vehicleHeroModel("پژو ۲۰۷", "موتورسیکلت"))
 }

 @Test fun supportsAdditionalCommonIranianAndChineseModels() {
  val cases = listOf(
   VehicleHeroModel.PEUGEOT_206_SD to listOf("پژو ۲۰۶ صندوقدار", "Peugeot 206 SD"),
   VehicleHeroModel.SOREN_PLUS to listOf("سورن پلاس", "سمند سورن پلاس", "Soren Plus"),
   VehicleHeroModel.TIBA_2 to listOf("تیبا ۲", "Tiba 2"),
   VehicleHeroModel.TONDAR_90 to listOf("تندر ۹۰", "ال ۹۰", "L90", "Tondar 90"),
   VehicleHeroModel.DENA_BASE to listOf("دنا معمولی", "Dena"),
   VehicleHeroModel.TIGGO_8_PRO_MAX to listOf("تیگو ۸ پرو مکس", "Tiggo 8 Pro Max"),
   VehicleHeroModel.DIGNITY_PRIME to listOf("دیگنیتی پرایم", "Dignity Prime"),
   VehicleHeroModel.LAMARI_EAMA to listOf("لاماری ایما", "Lamari Eama"),
   VehicleHeroModel.JAC_J4 to listOf("جک J4", "جک جی ۴", "JAC J4")
  )
  cases.forEach { (expected, names) -> names.forEach { assertEquals(expected, vehicleHeroModel(it, "خودرو سواری")) } }
 }
 @Test fun visuallySimilarTrimsAndColorsUseOneSample() {
  val cases = listOf(
   VehicleHeroModel.DENA_PLUS to listOf("دنا پلاس توربو اتومات مشکی", "دنا پلاس دنده‌ای سفید", "Dena Plus Turbo"),
   VehicleHeroModel.TONDAR_90 to listOf("تندر ۹۰ پلاس مشکی", "ال ۹۰ E2 سفید", "رنو ال۹۰ اتومات", "Renault L90 Plus"),
   VehicleHeroModel.QUICK to listOf("کوییک R اتومات سفید", "کوییک اتومات مشکی"),
   VehicleHeroModel.PEUGEOT_405 to listOf("پژو ۴۰۵ GLX سفید", "پژو ۴۰۵ SLX مشکی"),
   VehicleHeroModel.TARA to listOf("تارا V4 مشکی", "تارا دنده‌ای سفید")
  )
  cases.forEach { (expected, names) -> names.forEach { assertEquals(expected, vehicleHeroModel(it, "خودرو سواری")) } }
  assertNull(vehicleHeroModel("تندر ۹۰ وانت", "خودرو سواری"))
  assertEquals(VehicleHeroModel.PEUGEOT_206_SD, vehicleHeroModel("پژو ۲۰۶ صندوقدار", "خودرو سواری"))
  assertEquals(VehicleHeroModel.PEUGEOT_206, vehicleHeroModel("پژو ۲۰۶ هاچ بک", "خودرو سواری"))
 }
 @Test fun similarNewVariantsAndDifferentTypesKeepFallback() {
  listOf("سورن معمولی", "تیبا ۱", "تیگو ۸ پرو", "دیگنیتی پرستیژ", "لاماری هیبرید", "جک J40", "فیدلیتی پرستیژ").forEach {
   assertNull(vehicleHeroModel(it, "خودرو سواری"))
  }
  assertNull(vehicleHeroModel("ال ۹۰", "وانت"))
  assertNull(vehicleHeroModel("جک J4", "موتورسیکلت"))
 }

 @Test fun commonMotorcyclesMatchOnlyTheirOwnTypeAndModel() {
  val cases = listOf(
   VehicleHeroModel.HONDA_CG125 to listOf("هوندا ۱۲۵", "هندا ۱۲۵ مشکی", "Honda CG125", "سی جی ۱۲۵"),
   VehicleHeroModel.BAJAJ_NS200 to listOf("باجاج پالس NS ۲۰۰", "Pulsar NS200", "ان اس ۲۰۰"),
   VehicleHeroModel.YAMAHA_NMAX155 to listOf("یاماها ان مکس ۱۵۵", "Yamaha NMAX155"),
   VehicleHeroModel.HONDA_CLICK150 to listOf("هوندا کلیک ۱۵۰", "Honda Click150i")
  )
  cases.forEach { (expected, names) -> names.forEach {
   assertEquals(it, expected, vehicleHeroModel(it, "موتورسیکلت"))
   assertNull(it, vehicleHeroModel(it, "خودرو سواری"))
  } }
  listOf("هوندا کلیک ۱۲۵", "هوندا ویو ۱۲۵", "Honda CB125", "پالس NS ۲۰۰۰", "NMAX 125", "موتور ناشناخته").forEach {
   assertNull(it, vehicleHeroModel(it, "موتورسیکلت"))
  }
  assertNull(vehicleHeroModel("Honda CG125", "وانت"))
 }
 @Test fun taxiImagesAreChosenOnlyForMatchingTaxiModels() {
  val cases = listOf(
   Triple("سمند LX", VehicleHeroModel.TAXI_SAMAND, VehicleHeroModel.SAMAND),
   Triple("پراید ۱۳۱", VehicleHeroModel.TAXI_PRIDE_131, VehicleHeroModel.PRIDE_131),
   Triple("پژو ۴۰۵ GLX", VehicleHeroModel.TAXI_PEUGEOT_405, VehicleHeroModel.PEUGEOT_405)
  )
  cases.forEach { (title, taxi, regular) ->
   assertEquals(taxi, vehicleHeroForDisplay(title, "تاکسی"))
   assertEquals(regular, vehicleHeroForDisplay(title, "خودرو سواری"))
   assertNull(vehicleHeroForDisplay(title, "وانت"))
  }
  assertEquals(VehicleHeroModel.TARA, vehicleHeroForDisplay("تارا", "تاکسی"))
  assertNull(vehicleHeroForDisplay("پراید ۱۵۱", "تاکسی"))
  assertNull(vehicleHeroForDisplay("خودروی ناشناخته", "تاکسی"))
 }
 @Test fun unknownMotorcyclesUseCgOnlyAsADisplayFallback() {
  assertNull(vehicleHeroModel("موتور ناشناخته", "موتورسیکلت"))
  assertEquals(VehicleHeroModel.HONDA_CG125, vehicleHeroForDisplay("موتور ناشناخته", "موتورسیکلت"))
  assertEquals(VehicleHeroModel.HONDA_CG125, vehicleHeroForDisplay("Honda CB125", "موتورسیکلت"))
  assertEquals(VehicleHeroModel.BAJAJ_NS200, vehicleHeroForDisplay("Pulsar NS200", "موتورسیکلت"))
  assertEquals(VehicleHeroModel.HONDA_CLICK150, vehicleHeroForDisplay("هوندا کلیک ۱۵۰", "موتورسیکلت"))
  assertNull(vehicleHeroForDisplay("ناشناخته", "وانت"))
  assertNull(vehicleHeroForDisplay("ناشناخته", "خودرو سواری"))
 }
 @Test fun genericCarOnlyUsedForPassengerCars() {
  org.junit.Assert.assertTrue(useGenericCarHero("خودرو سواری"))
  org.junit.Assert.assertTrue(useGenericCarHero("تاکسی"))
  listOf("موتورسیکلت", "وانت", "کامیون", "اتوبوس", "سایر").forEach {
   org.junit.Assert.assertFalse(it, useGenericCarHero(it))
  }
 }
}
