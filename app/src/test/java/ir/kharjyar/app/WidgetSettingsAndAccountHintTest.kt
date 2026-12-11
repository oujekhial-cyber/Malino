package ir.kharjyar.app

import ir.kharjyar.app.core.sms.AccountMatcher
import ir.kharjyar.app.core.sms.Extractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WidgetSettingsAndAccountHintTest {
 @Test fun `short account hint preserves separators and removes masks`() {
  assertEquals("18267.1", AccountMatcher.shortIdentifier("2404.306.5918267.1"))
  assertEquals("12-3456", AccountMatcher.shortIdentifier("****12-3456"))
  assertFalse(AccountMatcher.shortIdentifier("6037****1234").contains('*'))
 }
 @Test fun `extractor retains punctuated account number`() {
  val r=Extractor.autoExtract("برداشت از حساب 2404.306.5918267.1 مبلغ 1,000,000 ریال مانده 2,000,000")
  assertEquals("2404.306.5918267.1",r.accountIdHint)
 }
 @Test fun `widget editor selects elements by touch instead of a separate card`() {
  val s=File("src/main/java/ir/kharjyar/app/ui/screens/WidgetSettingsScreen.kt").readText()
  assertFalse(s.contains("تنظیم جزء انتخابی")); assertFalse(s.contains("ComboBox(\"جزء ویجت\"")); assertTrue(s.contains("onSelect={part, label ->")); assertTrue(s.contains("sizeRange()")); assertTrue(s.contains("بازنشانی تنظیمات ویجت")); assertTrue(s.contains("قالب رنگی ویجت"))
 }
 @Test fun `weather has graphical view under date controls`() {
  val renderer=File("src/main/java/ir/kharjyar/app/widget/KharjYarWidget.kt").readText()
  assertTrue(renderer.contains("R.id.w_weather"));assertTrue(renderer.contains("setImageViewBitmap(R.id.w_weather_icon"));assertTrue(renderer.contains("settings.widgetWeatherIconSize"));assertTrue(renderer.contains("widgetDateSize"));assertTrue(renderer.contains("widgetShowDates"))
 }
}
