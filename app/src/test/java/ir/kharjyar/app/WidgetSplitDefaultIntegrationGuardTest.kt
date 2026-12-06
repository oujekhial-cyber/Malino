package ir.kharjyar.app
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class WidgetSplitDefaultIntegrationGuardTest {
 @Test fun `launcher placeholder and runtime settings both default to split`() {
  val xml=File("src/main/res/xml/widget_info.xml").readText()
  val prefs=File("src/main/java/ir/kharjyar/app/data/prefs/SettingsRepository.kt").readText()
  val root=File("src/main/java/ir/kharjyar/app/ui/AppRoot.kt").readText()
  assertTrue(xml.contains("android:initialLayout=\"@layout/w_split\""))
  assertTrue(prefs.contains("widgetLayout = WidgetLayout.SPLIT"))
  assertFalse(root.contains("setWidgetLayout(WidgetLayout.ROYAL)"))
 }
 @Test fun `split widget app name stays on physical right`() {
  val layout=File("src/main/res/layout/w_split.xml").readText()
  val widget=File("src/main/java/ir/kharjyar/app/widget/KharjYarWidget.kt").readText()
  val title=layout.substringAfter("android:id=\"@+id/w_title\"").substringBefore("/>")
  assertTrue(title.contains("android:layout_width=\"wrap_content\""))
  val appArea=layout.substringAfter("android:id=\"@+id/w_app_area\"").substringBefore(">")
  assertTrue(appArea.contains("android:gravity=\"top|end\""))
  assertTrue(widget.contains("views.setInt(R.id.w_app_area,\"setGravity\",titleGravity)"))
  assertTrue(widget.contains("views.setInt(R.id.w_clock_area,\"setGravity\",clockGravity)"))
 }
 @Test fun `legacy templates and restored templates cannot change the split layout`() {
  val prefs=File("src/main/java/ir/kharjyar/app/data/prefs/SettingsRepository.kt").readText()
  val screen=File("src/main/java/ir/kharjyar/app/ui/screens/WidgetSettingsScreen.kt").readText()
  val resolved=prefs.substringAfter("val settings: Flow<AppSettings>").substringBefore("widgetShowNumbers =")
  assertTrue(resolved.contains("widgetLayout = WidgetLayout.SPLIT"))
  assertFalse(resolved.contains("p[Keys.W_LAYOUT]"))
  assertFalse(screen.contains("ComboBox(\"قالب\""))
 }
 @Test fun `initial layout clears free placement and split alignment without resetting size`() {
  val prefs=File("src/main/java/ir/kharjyar/app/data/prefs/SettingsRepository.kt").readText()
  val screen=File("src/main/java/ir/kharjyar/app/ui/screens/WidgetSettingsScreen.kt").readText()
  val reset=prefs.substringAfter("suspend fun resetWidgetPlacement()").substringBefore("suspend fun setWidgetWeatherIconSize")
  listOf("WIDGET_FREE_PLACEMENT", "W_TITLE_ALIGN", "W_VALUES_ALIGN", "W_CLOCK_ALIGN", "W_TITLE_VALIGN", "W_VALUES_VALIGN", "W_CLOCK_VALIGN").forEach { assertTrue(reset.contains("p.remove(Keys.$it)")) }
  assertFalse(reset.contains("WIDGET_CLOCK_SIZE"))
  assertTrue(screen.contains("viewModel.settingsRepo.resetWidgetPlacement()"))
  assertTrue(screen.contains("draftChanged || settings.widgetFreePlacement!=null"))
 }
}
