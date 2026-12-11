package ir.kharjyar.app.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WidgetOpacitySliderTest {
    @get:Rule val compose = createComposeRule()

    @Test fun continuouslyPreviewsAndCommitsOnRelease() {
        var preview = 50f
        var saved = -1f
        compose.setContent {
            var value by remember { mutableFloatStateOf(50f) }
            MaterialTheme { WidgetOpacitySlider(value, { value = it; preview = it }, { saved = value }) }
        }
        compose.onNodeWithText("۰٪ شفاف، ۱۰۰٪ مات").assertExists()
        val slider = compose.onNodeWithTag("zoom-slider")
        slider.performTouchInput { down(center); moveBy(Offset(size.width * .12f, 0f)) }
        var first = 0f
        compose.runOnIdle { first = preview; assertTrue(first > 50f); assertEquals(-1f, saved, .01f) }
        slider.performTouchInput { moveBy(Offset(size.width * .12f, 0f)) }
        compose.runOnIdle { assertTrue(preview > first); assertEquals(-1f, saved, .01f) }
        slider.performTouchInput { up() }
        compose.runOnIdle { assertEquals(preview, saved, .01f) }
    }
}
