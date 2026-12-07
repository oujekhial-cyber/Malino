package ir.kharjyar.app

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoomSliderDesignGuardTest {
    @Test fun `text and widget magnification share the glass slider without changing transparency`() {
        val app = File("src/main/java/ir/kharjyar/app/ui/screens/SettingsScreen.kt").readText()
        val widget = File("src/main/java/ir/kharjyar/app/ui/screens/WidgetSettingsScreen.kt").readText()
        val slider = File("src/main/java/ir/kharjyar/app/ui/components/ZoomSlider.kt").readText()
        assertTrue(app.contains("ZoomSlider("))
        assertTrue(app.contains("valueRange = 85f..130f"))
        assertTrue(app.contains("previewAppFontScale(it.roundToInt())"))
        assertTrue(app.contains("onValueChangeFinished = { viewModel.commitAppFontScale() }"))
        assertTrue(widget.contains("ZoomSlider(value=size().toFloat()"))
        assertTrue(widget.contains("valueRange=sizeRange().let"))
        assertTrue(widget.contains("LabeledSlider(\"شفافیت\""))
        assertFalse(widget.contains("LabeledSlider(\"اندازه"))
        listOf("Slider(", "thumb =", "track =", "valueLabel", "LayoutDirection.Ltr", "onValueChangeFinished", "clearAndSetSemantics").forEach {
            assertTrue(it, slider.contains(it))
        }
    }
}
