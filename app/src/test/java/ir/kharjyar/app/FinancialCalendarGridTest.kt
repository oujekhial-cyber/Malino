package ir.kharjyar.app

import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.ui.screens.financialCalendarStartColumn
import java.io.File
import java.time.DayOfWeek
import org.junit.Assert.*
import org.junit.Test

class FinancialCalendarGridTest {
    @Test fun `screenshot month starts on sunday in second column`() {
        val first = PersianDate(1405, 9, 1)
        assertEquals(DayOfWeek.SUNDAY, first.toLocalDate().dayOfWeek)
        assertEquals(1, financialCalendarStartColumn(first))
        assertEquals("یک‌شنبه", first.dayOfWeekName())
    }

    @Test fun `every date is placed under its actual weekday`() {
        for (year in 1402..1406) for (month in 1..12) {
            val first = PersianDate(year, month, 1)
            val start = financialCalendarStartColumn(first)
            assertEquals(start, financialCalendarStartColumn(first.copy(day = 15)))
            for (number in 1..first.monthLength()) {
                val column = (start + number - 1) % 7
                assertEquals(PersianDate.WEEK_DAY_NAMES[column], first.copy(day = number).dayOfWeekName())
            }
        }
    }

    @Test fun `weekday controls and empty cells use correct visuals`() {
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/FinancialCalendarScreen.kt").readText()
        assertTrue(screen.contains("LocalLayoutDirection provides LayoutDirection.Rtl"))
        assertTrue(screen.contains("Box(Modifier.weight(1f).testTag(\"calendar-weekday-\$column\"), contentAlignment = Alignment.Center)"))
        assertTrue(screen.contains("Modifier.size(38.dp).calendarDaySurface()"))
        assertTrue(screen.contains("Modifier.size(40.dp).calendarDaySurface().clip(CircleShape)"))
        assertTrue(screen.contains("Spacer(Modifier.weight(1f).height(54.dp))"))
        assertFalse(screen.contains("if (n > monthLength) Box("))
    }
}
