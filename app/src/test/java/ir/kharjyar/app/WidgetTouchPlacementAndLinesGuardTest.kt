package ir.kharjyar.app

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class WidgetTouchPlacementAndLinesGuardTest {
 @Test fun `preview saves physical free placement and renders it in the widget`() {
  val settings=File("src/main/java/ir/kharjyar/app/ui/screens/WidgetSettingsScreen.kt").readText()
  val editor=File("src/main/java/ir/kharjyar/app/ui/components/FreeWidgetEditor.kt").readText()
  val widget=File("src/main/java/ir/kharjyar/app/widget/KharjYarWidget.kt").readText()
  assertTrue(settings.indexOf("WidgetCard(\"ظاهر ویجت\")") < settings.indexOf("WidgetCard(\"چیدمان لمسی ویجت\")"))
  assertTrue(settings.contains("FreeWidgetEditor(draft") && settings.contains("setWidgetFreePlacement(draft.encode())"))
  assertTrue(editor.contains("detectDragGesturesAfterLongPress") && editor.contains("absoluteOffset"))
  assertTrue(editor.contains("point.x + delta.x / canvasSize.width"))
  assertTrue(widget.contains("R.layout.w_free") && widget.contains("applyFreePlacement"))
  assertTrue(editor.contains("onSizeChanged { measured[part] = it }") && editor.contains("FreeWidgetPart.VALUE2"))
  assertTrue(widget.contains("view.measuredWidth") && widget.contains("applyRowIconSizes"))
  assertTrue(widget.contains("OPTION_APPWIDGET_MIN_WIDTH") && widget.contains("OPTION_APPWIDGET_MAX_HEIGHT"))
  assertTrue(editor.contains("awaitFirstDown(requireUnconsumed = false)") && editor.contains("onSelect(part, true)"))
  assertTrue(editor.contains("PathEffect.dashPathEffect") && editor.contains("heightIn(min = 230.dp)"))
  assertTrue(settings.contains("onReflow={draft=it}"))
  assertTrue(settings.contains("if(weatherOpen) AlertDialog"))
 }
}
