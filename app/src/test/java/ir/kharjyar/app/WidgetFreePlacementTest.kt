package ir.kharjyar.app

import ir.kharjyar.app.widget.FreePoint
import ir.kharjyar.app.widget.FreeWidgetPart
import ir.kharjyar.app.widget.FreeWidgetPlacement
import org.junit.Assert.*
import org.junit.Test

class WidgetFreePlacementTest {
    @Test fun defaultsRoundTripAndIndependentPhysicalMovement() {
        val original = FreeWidgetPlacement.default
        assertEquals(original, FreeWidgetPlacement.decode(original.encode()))
        val title = original.points.getValue(FreeWidgetPart.TITLE)
        val movedLeft = original.move(FreeWidgetPart.TITLE, title.x - .02f, title.y)
        assertTrue(movedLeft.points.getValue(FreeWidgetPart.TITLE).x < title.x)
        assertEquals(original.points.getValue(FreeWidgetPart.WEATHER), movedLeft.points.getValue(FreeWidgetPart.WEATHER))
    }
    @Test fun droppingOnAnotherPartReturnsToOriginAndInvalidInputIsRejected() {
        val original = FreeWidgetPlacement.default
        val clock = original.points.getValue(FreeWidgetPart.CLOCK)
        assertEquals(original, original.move(FreeWidgetPart.WEATHER, clock.x, clock.y))
        assertEquals(original, original.move(FreeWidgetPart.CLOCK, Float.NaN, 0f))
        assertNull(FreeWidgetPlacement.decode(original.encode().replace("CLOCK,0.02,0.01", "CLOCK,NaN,0.01")))
        assertNull(FreeWidgetPlacement.decode("CLOCK,0,0"))
        val collision = original.copy(points = original.points + (FreeWidgetPart.WEATHER to FreePoint(clock.x, clock.y)))
        assertNull(FreeWidgetPlacement.decode(collision.encode()))
    }
    @Test fun draggingBeyondCanvasClampsToEdge() {
        val original = FreeWidgetPlacement.default
        val clock = original.points.getValue(FreeWidgetPart.CLOCK)
        val moved = original.move(FreeWidgetPart.CLOCK, -2f, clock.y)
        assertEquals(0f, moved.points.getValue(FreeWidgetPart.CLOCK).x, 0f)
    }
}
