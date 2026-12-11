package ir.kharjyar.app

import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.ui.screens.financialCalendarPage
import ir.kharjyar.app.ui.screens.financialCalendarSelectionForPage
import ir.kharjyar.app.ui.screens.financialCalendarTravelDuration
import java.io.File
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

    @Test fun `continuous travel duration scales with distance and is bounded`() {
        assertEquals(350, financialCalendarTravelDuration(0f))
        assertEquals(350, financialCalendarTravelDuration(-1f))
        assertEquals(1400, financialCalendarTravelDuration(4f))
        assertEquals(1400, financialCalendarTravelDuration(-4f))
        assertEquals(15_000, financialCalendarTravelDuration(1000f))
    }

    @Test fun `screen reserves today slot and selects today only after moving`() {
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/FinancialCalendarScreen.kt").readText()
        assertTrue(screen.contains("mutableStateOf<PersianDate?>(null)"))
        assertTrue(screen.contains("selectedDay = financialCalendarSelectionForPage(selectedDay, page)"))
        assertTrue(screen.contains("showToday = month.year != today.year || month.month != today.month"))
        assertTrue(screen.contains("Box(Modifier.size(40.dp), contentAlignment = Alignment.Center)"))
        assertTrue(screen.contains("animateFinancialCalendarToPage(pagerState, target)"))
        assertTrue(screen.indexOf("selectedDay = actualToday") > screen.indexOf("animateFinancialCalendarToPage(pagerState, target)"))
        assertTrue(screen.contains("easing = LinearEasing"))
        assertTrue(screen.contains("برای مشاهده رویدادها، یک روز را انتخاب کنید"))
    }
}
