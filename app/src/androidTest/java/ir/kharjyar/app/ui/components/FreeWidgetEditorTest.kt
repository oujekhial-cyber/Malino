package ir.kharjyar.app.ui.components

import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import ir.kharjyar.app.data.prefs.AppSettings
import ir.kharjyar.app.widget.FreeWidgetPart
import ir.kharjyar.app.widget.FreeWidgetPlacement
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class FreeWidgetEditorTest {
    @get:Rule val compose = createComposeRule()
    @Test fun titleHandleIsCompactAndDraggingLeftMovesLeft() {
        var current = FreeWidgetPlacement.default
        var fits = false
        val settings = AppSettings(widgetShowClock = false, widgetShowDates = false)
        compose.setContent {
            var placement by remember { mutableStateOf(current) }
            MaterialTheme {
                androidx.compose.foundation.layout.Box(Modifier.width(350.dp)) {
                    FreeWidgetEditor(placement, settings, { fits = it }) { placement = it; current = it }
                }
            }
        }
        compose.waitUntil(5_000) { fits }
        val node = compose.onNodeWithTag("widget-part-TITLE")
        val bounds = node.getUnclippedBoundsInRoot()
        assertTrue(bounds.width < 100.dp)
        val original = current.points.getValue(FreeWidgetPart.TITLE).x
        val row = current.points.getValue(FreeWidgetPart.VALUES)
        node.performTouchInput {
            down(center)
            advanceEventTime(650)
            moveBy(Offset(-30f, 0f))
            up()
        }
        compose.runOnIdle {
            assertTrue(current.points.getValue(FreeWidgetPart.TITLE).x < original)
            assertEquals(row, current.points.getValue(FreeWidgetPart.VALUES))
        }
        compose.onNodeWithTag("widget-part-VALUES").assertExists()
        compose.onNodeWithTag("widget-part-VALUE2").assertExists()
    }
}
