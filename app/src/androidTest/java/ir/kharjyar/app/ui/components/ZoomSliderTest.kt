package ir.kharjyar.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ZoomSliderTest {
    @get:Rule val compose = createComposeRule()

    @Test fun supportsAccessibilityAndPreservesBoundsAndSteps() {
        var current = 100f
        var finished = 0
        compose.setContent {
            var value by remember { mutableFloatStateOf(100f) }
            MaterialTheme {
                ZoomSlider(value, { value = it; current = it }, 85f..130f, "${value.toInt()}٪", "اندازه متن",
                    steps = 8, onValueChangeFinished = { finished++ })
            }
        }
        compose.onNodeWithTag("zoom-slider").performSemanticsAction(SemanticsActions.SetProgress) { it(129f) }
        compose.runOnIdle { assertEquals(130f, current, .01f); assertTrue(finished > 0) }
        compose.onNodeWithTag("zoom-slider").performSemanticsAction(SemanticsActions.SetProgress) { it(86f) }
        compose.runOnIdle { assertEquals(85f, current, .01f) }
    }

    @Test fun increaseRemainsOnPhysicalRightInRtl() {
        var current = 100f
        compose.setContent {
            var value by remember { mutableFloatStateOf(100f) }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme { ZoomSlider(value, { value = it; current = it }, 85f..130f, "${value.toInt()}", "اندازه") }
            }
        }
        compose.onNodeWithTag("zoom-slider").performTouchInput { click(Offset(size.width * .9f, center.y)) }
        compose.runOnIdle { assertTrue(current > 110f) }
        compose.onNodeWithTag("zoom-slider").performTouchInput { click(Offset(size.width * .1f, center.y)) }
        compose.runOnIdle { assertTrue(current < 100f) }
    }
}
