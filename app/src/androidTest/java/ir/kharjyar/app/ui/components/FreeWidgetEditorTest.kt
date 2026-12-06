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
    @Test fun tappingPartsSelectsAndReflowDoesNotCountAsDragging() {
        var selected: FreeWidgetPart? = null
        var labels = false
        var dragged = false
        var fits = false
        compose.setContent {
            var placement by remember { mutableStateOf(FreeWidgetPlacement.default) }
            MaterialTheme {
                androidx.compose.foundation.layout.Box(Modifier.width(350.dp)) {
                    FreeWidgetEditor(placement, AppSettings(widgetShowClock = false, widgetShowDates = false),
                        onFitChanged = { fits = it }, onSelect = { part, isLabel -> selected = part; labels = isLabel },
                        onReflow = { placement = it }) { placement = it; dragged = true }
                }
            }
        }
        compose.waitUntil(5_000) { fits }
        compose.onNodeWithTag("widget-part-TITLE").performTouchInput { click() }
        compose.runOnIdle { assertEquals(FreeWidgetPart.TITLE, selected); assertFalse(dragged) }
        compose.onNodeWithText("واریز مهر").performClick()
        compose.runOnIdle { assertEquals(FreeWidgetPart.VALUES, selected); assertTrue(labels) }
    }

}
