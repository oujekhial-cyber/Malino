package ir.kharjyar.app

import ir.kharjyar.app.widget.FreePoint
import ir.kharjyar.app.widget.FreeSize
import ir.kharjyar.app.widget.FreeWidgetPart
import ir.kharjyar.app.widget.FreeWidgetPlacement
import org.junit.Assert.*
import org.junit.Test

class WidgetFreePlacementTest {
    private val sizes = mapOf(
        FreeWidgetPart.TITLE to FreeSize(.13f, .12f),
        FreeWidgetPart.VALUES to FreeSize(.32f, .12f),
        FreeWidgetPart.VALUE2 to FreeSize(.32f, .12f),
        FreeWidgetPart.CLOCK to FreeSize(.20f, .20f)
    )
    @Test fun defaultsRoundTripAndIndependentPhysicalMovement() {
        val original = FreeWidgetPlacement.default.fit(sizes)!!
        assertEquals(original, FreeWidgetPlacement.decode(original.encode()))
        val title = original.points.getValue(FreeWidgetPart.TITLE)
        val movedLeft = original.move(FreeWidgetPart.TITLE, title.x - .03f, title.y, sizes)
        assertTrue(movedLeft.points.getValue(FreeWidgetPart.TITLE).x < title.x)
        assertEquals(original.points.getValue(FreeWidgetPart.VALUES), movedLeft.points.getValue(FreeWidgetPart.VALUES))
    }
    @Test fun boundsUseMeasuredContentAndCollidingDropReturnsToOrigin() {
        val original = FreeWidgetPlacement.default.fit(sizes)!!
        val row = original.points.getValue(FreeWidgetPart.VALUES)
        assertEquals(original, original.move(FreeWidgetPart.TITLE, row.x, row.y, sizes))
        val besideRow = original.move(FreeWidgetPart.TITLE, row.x + sizes.getValue(FreeWidgetPart.VALUES).width, row.y, sizes)
        assertNotEquals(original, besideRow)
        assertEquals(original, original.move(FreeWidgetPart.CLOCK, Float.NaN, 0f, sizes))
    }
    @Test fun rowsAreIndependentAndLegacyValuesPlacementMigrates() {
        val old = "CLOCK,0.02,0.01;DATES,0.02,0.39;WEATHER,0.02,0.63;TITLE,0.43,0.04;VALUES,0.43,0.32;REFRESH,0.88,0.04"
        val migrated = FreeWidgetPlacement.decode(old)!!
        assertEquals(FreePoint(.43f, .32f), migrated.points[FreeWidgetPart.VALUES])
        assertTrue(migrated.points.containsKey(FreeWidgetPart.VALUE2))
        assertTrue(migrated.points.containsKey(FreeWidgetPart.VALUE3))
        val fitted = migrated.fit(sizes)!!
        val row2 = fitted.points.getValue(FreeWidgetPart.VALUE2)
        val moved = fitted.move(FreeWidgetPart.VALUE2, row2.x + .1f, row2.y, sizes)
        assertNotEquals(fitted, moved)
        assertEquals(fitted.points[FreeWidgetPart.VALUES], moved.points[FreeWidgetPart.VALUES])
    }
    @Test fun invalidSavedDataAndImpossibleSizesAreRejected() {
        assertNull(FreeWidgetPlacement.decode("CLOCK,0,0"))
        assertNull(FreeWidgetPlacement.decode(FreeWidgetPlacement.default.encode().replace("CLOCK,0.02,0.02", "CLOCK,NaN,0.02")))
        assertNull(FreeWidgetPlacement.default.fit(mapOf(FreeWidgetPart.TITLE to FreeSize(1.1f, .2f))))
        assertNull(FreeWidgetPlacement.default.fit(mapOf(FreeWidgetPart.TITLE to FreeSize(.8f, .8f), FreeWidgetPart.CLOCK to FreeSize(.8f, .8f))))
    }
    @Test fun changedContentIsReflowedWithoutOverlapping() {
        val before = FreeWidgetPlacement.default.fit(sizes)!!
        val after = before.fit(sizes + (FreeWidgetPart.VALUES to FreeSize(.55f, .16f)))!!
        val row = after.points.getValue(FreeWidgetPart.VALUES)
        assertEquals(after, after.move(FreeWidgetPart.TITLE, row.x, row.y, sizes + (FreeWidgetPart.VALUES to FreeSize(.55f, .16f))))
    }
}
