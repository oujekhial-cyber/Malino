package ir.kharjyar.app

import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.ui.screens.financialCalendarSwipeDelta
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialCalendarSwipeTest {
    @Test fun `right swipe goes forward and left swipe goes backward`() {
        assertEquals(1, financialCalendarSwipeDelta(56f, 56f))
        assertEquals(-1, financialCalendarSwipeDelta(-56f, 56f))
        assertEquals(0, financialCalendarSwipeDelta(55f, 56f))
        assertEquals(0, financialCalendarSwipeDelta(-55f, 56f))
    }

    @Test fun `swipes cross year boundary correctly`() {
        assertEquals(PersianDate(1404, 1, 1), PersianDate(1403, 12, 1).plusMonths(financialCalendarSwipeDelta(80f, 56f)))
        assertEquals(PersianDate(1403, 12, 1), PersianDate(1404, 1, 1).plusMonths(financialCalendarSwipeDelta(-80f, 56f)))
    }

    @Test fun `gesture uses swipe direction and resets interrupted drag`() {
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/FinancialCalendarScreen.kt").readText()
        assertTrue(screen.contains("financialCalendarSwipeDelta(total, threshold)"))
        assertTrue(screen.contains("onDragStart = { total = 0f }"))
        assertTrue(screen.contains("onDragCancel = { total = 0f }"))
        assertTrue(screen.contains("CircleMonthButton(Icons.Filled.ChevronRight, \"ماه قبل\") { shiftMonth(-1) }"))
        assertTrue(screen.contains("CircleMonthButton(Icons.Filled.ChevronLeft, \"ماه بعد\") { shiftMonth(1) }"))
    }
}
