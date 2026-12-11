package ir.kharjyar.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import ir.kharjyar.app.data.prefs.Palette
import ir.kharjyar.app.data.prefs.ThemeMode
import ir.kharjyar.app.ui.theme.KharjYarTheme
import ir.kharjyar.app.ui.theme.LocalUnscaledDensity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LiveFontScaleSliderTest {
    @get:Rule val compose = createComposeRule()

    @Test fun continuousDragKeepsUpdatingLiveTextUntilRelease() {
        var scale by mutableIntStateOf(100)
        var visualScale = 0f
        var systemScale = 0f
        var finishes = 0
        compose.setContent {
            KharjYarTheme(ThemeMode.LIGHT, Palette.SAKURA, appFontScale = scale) {
                visualScale = LocalDensity.current.fontScale
                systemScale = LocalUnscaledDensity.current!!.fontScale
                Column {
                    Text("نمونه نوشته و عدد ۱۲۳")
                    LiveFontScaleSlider(scale, onPreview = { scale = it }, onFinished = { finishes++ })
                }
            }
        }
        val slider = compose.onNodeWithTag("zoom-slider")
        slider.performTouchInput { down(center); moveBy(Offset(size.width * .12f, 0f)) }
        var first = 0
        compose.runOnIdle {
            first = scale
            assertTrue(first > 100)
            assertEquals(systemScale * first / 100f, visualScale, .001f)
            assertEquals(0, finishes)
        }
        // A second move with the same finger must still work after live recomposition.
        slider.performTouchInput { moveBy(Offset(size.width * .12f, 0f)) }
        var second = 0
        compose.runOnIdle {
            second = scale
            assertTrue(second > first)
            assertEquals(systemScale * second / 100f, visualScale, .001f)
            assertEquals(0, finishes)
        }
        slider.performTouchInput { moveBy(Offset(-size.width * .12f, 0f)) }
        compose.runOnIdle { assertTrue(scale < second); assertEquals(0, finishes) }
        slider.performTouchInput { up() }
        compose.runOnIdle { assertEquals(1, finishes) }
    }
}
