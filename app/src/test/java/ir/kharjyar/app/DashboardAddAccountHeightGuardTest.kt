package ir.kharjyar.app
import org.junit.Assert.*
import org.junit.Test
import java.io.File
class DashboardAddAccountHeightGuardTest{
 @Test fun allDashboardCardsShareCompactHeight(){
  val s=File("src/main/java/ir/kharjyar/app/ui/screens/DashboardScreen.kt").readText()
  assertTrue(s.contains("val compactAccountCardHeight = (330f + (accountFontScale-1f).coerceAtLeast(0f)*190f).dp"))
  assertTrue(s.contains("val accountCarouselHeight = compactAccountCardHeight + 10.dp"))
  assertTrue(s.contains("HeroCard(\n                                modifier = Modifier\n                                    .width(pageWidth)\n                                    .height(compactAccountCardHeight)"))
  assertTrue(s.contains("Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp))"))
  assertEquals(2, s.split(".height(compactAccountCardHeight)").size - 1)
  assertFalse(s.contains("آخرین صفحه: افزودن حساب"))
  val settings=File("src/main/java/ir/kharjyar/app/ui/screens/SettingsScreen.kt").readText()
  assertTrue(settings.contains("افزودن حساب جدید"))
 }
}
