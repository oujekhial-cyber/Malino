package ir.kharjyar.app

import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.ui.screens.animateFinancialCalendarMonths
import ir.kharjyar.app.ui.screens.financialCalendarPage
import ir.kharjyar.app.ui.screens.financialCalendarSelectionForPage
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class FinancialCalendarSelectionTest {
    @Test fun `no default selection and moving to another month clears selection`() {
        val date = PersianDate(1405, 9, 20)
        val azar = financialCalendarPage(1405, 9)
        assertNull(financialCalendarSelectionForPage(null, azar))
        assertEquals(date, financialCalendarSelectionForPage(date, azar))
        val cleared = financialCalendarSelectionForPage(date, azar + 1)
        assertNull(cleared)
        assertNull(financialCalendarSelectionForPage(cleared, azar))
        assertNull(financialCalendarSelectionForPage(date, financialCalendarPage(1404, 9)))
    }

    @Test fun `today navigation animates each intervening month in both directions`() = runTest {
        val visited = mutableListOf<Int>()
        animateFinancialCalendarMonths(10, 6) { visited.add(it) }
        assertEquals(listOf(9, 8, 7, 6), visited)
        visited.clear()
        animateFinancialCalendarMonths(6, 10) { visited.add(it) }
        assertEquals(listOf(7, 8, 9, 10), visited)
        visited.clear()
        animateFinancialCalendarMonths(6, 6) { visited.add(it) }
        assertEquals(listOf(6), visited)
    }

    @Test fun `interrupted navigation does not visit or select destination`() = runTest {
        val visited = mutableListOf<Int>()
        var arrived = false
        try {
            animateFinancialCalendarMonths(10, 6) { page ->
                visited.add(page)
                if (page == 8) throw CancellationException("interrupted")
            }
            arrived = true
        } catch (_: CancellationException) { }
        assertEquals(listOf(9, 8), visited)
        assertFalse(arrived)
    }

    @Test fun `screen clears selection and selects today only after moving`() {
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/FinancialCalendarScreen.kt").readText()
        assertTrue(screen.contains("mutableStateOf<PersianDate?>(null)"))
        assertTrue(screen.contains("selectedDay = financialCalendarSelectionForPage(selectedDay, page)"))
        assertTrue(screen.contains("if (month.year != today.year || month.month != today.month)"))
        assertTrue(screen.contains("animateFinancialCalendarMonths(pagerState.currentPage, target)"))
        assertTrue(screen.indexOf("selectedDay = actualToday") > screen.indexOf("animateFinancialCalendarMonths(pagerState.currentPage, target)"))
        assertTrue(screen.contains("برای مشاهده رویدادها، یک روز را انتخاب کنید"))
    }
}
