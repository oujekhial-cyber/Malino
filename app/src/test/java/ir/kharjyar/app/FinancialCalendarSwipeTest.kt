package ir.kharjyar.app

import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.ui.screens.FINANCIAL_CALENDAR_PAGE_COUNT
import ir.kharjyar.app.ui.screens.financialCalendarMonth
import ir.kharjyar.app.ui.screens.financialCalendarPage
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class FinancialCalendarSwipeTest {
    @Test fun `month pages cross year boundary in both directions`() {
        val esfand = financialCalendarPage(1403, 12)
        val farvardin = financialCalendarPage(1404, 1)
        assertEquals(esfand + 1, farvardin)
        assertEquals(PersianDate(1404, 1, 1), financialCalendarMonth(esfand + 1))
        assertEquals(PersianDate(1403, 12, 1), financialCalendarMonth(farvardin - 1))
        assertEquals(PersianDate(1, 1, 1), financialCalendarMonth(0))
        assertEquals(PersianDate(3177, 12, 1), financialCalendarMonth(FINANCIAL_CALENDAR_PAGE_COUNT - 1))
    }

    @Test fun `pager uses full width soft snapping without fading`() {
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/FinancialCalendarScreen.kt").readText()
        assertTrue(screen.contains("HorizontalPager("))
        assertTrue(screen.contains("pageSize = PageSize.Fill"))
        assertTrue(screen.contains("LocalLayoutDirection.current == LayoutDirection.Ltr"))
        assertTrue(screen.contains("snapAnimationSpec = tween(650"))
        assertTrue(screen.contains("snapshotFlow { pagerState.settledPage }"))
        assertTrue(screen.contains("CircleMonthButton(Icons.Filled.ChevronRight, \"ماه قبل\") { shiftMonth(-1) }"))
        assertTrue(screen.contains("CircleMonthButton(Icons.Filled.ChevronLeft, \"ماه بعد\") { shiftMonth(1) }"))
        assertFalse(screen.contains("fadeIn("))
        assertFalse(screen.contains("fadeOut("))
    }
}
