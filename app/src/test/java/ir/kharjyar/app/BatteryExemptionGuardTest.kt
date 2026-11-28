package ir.kharjyar.app
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
class BatteryExemptionGuardTest {
 @Test fun `app requests one time battery optimization exemption for background sms`() {
  val manifest=File("src/main/AndroidManifest.xml").readText()
  assertTrue(manifest.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"))
  val main=File("src/main/java/ir/kharjyar/app/MainActivity.kt").readText()
  assertTrue(main.contains("BatteryExemption.requestOnce"))
  val helper=File("src/main/java/ir/kharjyar/app/core/BatteryExemption.kt").readText()
  assertTrue(helper.contains("ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"))
  assertTrue(helper.contains("isIgnoringBatteryOptimizations"))
  assertTrue(helper.contains("KEY_ASKED"))
  assertTrue(helper.contains("ACTION_IGNORE_BATTERY_OPTIMIZATIONS_SETTINGS"))
 }
}
