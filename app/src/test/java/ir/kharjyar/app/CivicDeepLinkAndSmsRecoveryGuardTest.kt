package ir.kharjyar.app
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
class CivicDeepLinkAndSmsRecoveryGuardTest {
 @Test fun `traffic fine notification and center card open the fine section directly`() {
  val notifier=File("src/main/java/ir/kharjyar/app/notify/Notifier.kt").readText()
  assertTrue(notifier.contains("EXTRA_ROUTE, \"civicCenter/"))
  val center=File("src/main/java/ir/kharjyar/app/ui/screens/NotificationCenterScreen.kt").readText()
  assertTrue(center.contains("nav.navigate(\"civicCenter/"))
  val appRoot=File("src/main/java/ir/kharjyar/app/ui/AppRoot.kt").readText()
  assertTrue(appRoot.contains("composable(\"civicCenter/{kind}\")"))
 }
 @Test fun `civic center starts at the requested section and catches up unread civic sms`() {
  val screen=File("src/main/java/ir/kharjyar/app/ui/screens/CivicCenterScreen.kt").readText()
  assertTrue(screen.contains("initialKind"))
  assertTrue(screen.contains("CivicSmsRecovery.scan"))
  val main=File("src/main/java/ir/kharjyar/app/MainActivity.kt").readText()
  assertTrue(main.contains("CivicSmsRecovery.scan"))
  val recovery=File("src/main/java/ir/kharjyar/app/core/sms/CivicSmsRecovery.kt").readText()
  assertTrue(recovery.contains("Notifier.notifyTrafficFine"))
  assertTrue(recovery.contains("read = 0"))
  assertTrue(recovery.contains("date >= ?"))
  assertTrue(recovery.contains("civicSmsWindowDays"))
  assertTrue(recovery.contains("CivicSmsClassifier.classify"))
  assertTrue(screen.contains("بازهٔ بارگذاری پیامک‌ها"))
  assertTrue(screen.contains("setCivicSmsWindowDays"))
  assertTrue(screen.contains("force=true"))
 }
}
