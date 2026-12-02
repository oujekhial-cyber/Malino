package ir.kharjyar.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import ir.kharjyar.app.core.date.PersianDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FinancialCalendarGridTest {
    @get:Rule val compose = createComposeRule()

    @Test fun dayIsSelectedOnlyAfterUserTap() {
        val month = PersianDate(1405, 9, 1)
        compose.setContent {
            var chosen by remember { mutableStateOf<PersianDate?>(null) }
            MaterialTheme {
                Column(Modifier.fillMaxWidth()) {
                    FinancialCalendarGrid(month, chosen, month, emptyList(), true) { chosen = it }
                }
            }
        }
        compose.onNodeWithTag("calendar-day-1").assertIsNotSelected()
        compose.onNodeWithTag("calendar-day-20").assertIsNotSelected().performClick().assertIsSelected()
        compose.onNodeWithTag("calendar-day-1").assertIsNotSelected()
    }

    @Test fun weekdaysAndDatesShareColumnsAndSelectionWorks() {
        val month = PersianDate(1405, 9, 1)
        var selected: PersianDate? = null
        compose.setContent {
            // The grid stays Persian RTL even in an LTR host.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                MaterialTheme {
                    Column(Modifier.fillMaxWidth()) {
                        FinancialCalendarGrid(month, month, month, emptyList(), true) { selected = it }
                    }
                }
            }
        }
        for (number in 1..month.monthLength()) {
            val column = (financialCalendarStartColumn(month) + number - 1) % 7
            val header = compose.onNodeWithTag("calendar-weekday-$column").fetchSemanticsNode().boundsInRoot.center.x
            val date = compose.onNodeWithTag("calendar-day-$number").fetchSemanticsNode().boundsInRoot.center.x
            assertEquals("date $number is under its weekday", header, date, 1f)
        }
        compose.onNodeWithTag("calendar-day-1").performClick()
        compose.runOnIdle { assertEquals(month, selected) }
    }
}
