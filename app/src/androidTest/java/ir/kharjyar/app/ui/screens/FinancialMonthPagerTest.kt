package ir.kharjyar.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import ir.kharjyar.app.core.date.PersianDate
import kotlinx.coroutines.launch
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class FinancialMonthPagerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun swipesFollowFingerAndSettleInRtl() = checkPager(LayoutDirection.Rtl)
    @Test fun swipesFollowFingerAndSettleInLtr() = checkPager(LayoutDirection.Ltr)

    private fun checkPager(direction: LayoutDirection) {
        lateinit var pager: PagerState
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                pager = rememberPagerState(initialPage = 5) { 12 }
                FinancialMonthPager(pager, Modifier.fillMaxWidth().height(240.dp).testTag("calendarPager")) { page ->
                    Box(Modifier.fillMaxSize()) { Text("month $page") }
                }
            }
        }
        val node = compose.onNodeWithTag("calendarPager")
        node.performTouchInput {
            down(center)
            moveBy(Offset(size.width * 0.35f, 0f))
        }
        compose.runOnIdle { assertTrue(abs(pager.currentPageOffsetFraction) > 0.01f) }
        node.performTouchInput { up() }
        compose.waitForIdle()
        compose.runOnIdle {
            assertEquals(6, pager.settledPage)
            assertEquals(0f, pager.currentPageOffsetFraction, 0.001f)
        }
        node.performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.runOnIdle {
            assertEquals(5, pager.settledPage)
            assertEquals(0f, pager.currentPageOffsetFraction, 0.001f)
        }
    }

    @Test fun todayButtonDoesNotMoveGrid() {
        var showToday by mutableStateOf(false)
        var clicked = false
        compose.setContent {
            MaterialTheme {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    FinancialCalendarHeader(PersianDate(1405, 9, 1), showToday, {}, {}, { clicked = true })
                    Box(Modifier.fillMaxWidth().height(240.dp).testTag("calendar-grid"))
                }
            }
        }
        val topBefore = compose.onNodeWithTag("calendar-grid").fetchSemanticsNode().boundsInRoot.top
        compose.runOnIdle { showToday = true }
        val topAfter = compose.onNodeWithTag("calendar-grid").fetchSemanticsNode().boundsInRoot.top
        assertEquals(topBefore, topAfter, 0.01f)
        compose.onNodeWithContentDescription("امروز").performClick()
        compose.runOnIdle { assertTrue(clicked); showToday = false }
        assertEquals(topBefore, compose.onNodeWithTag("calendar-grid").fetchSemanticsNode().boundsInRoot.top, 0.01f)
    }

    @Test fun todayTravelMovesContinuouslyForwardAcrossMonthBoundary() = checkContinuousTravel(5, 9, LayoutDirection.Rtl)
    @Test fun todayTravelMovesContinuouslyBackwardAcrossMonthBoundary() = checkContinuousTravel(9, 5, LayoutDirection.Ltr)

    private fun checkContinuousTravel(from: Int, target: Int, direction: LayoutDirection) {
        lateinit var pager: PagerState
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                pager = rememberPagerState(initialPage = from) { 15 }
                val scope = rememberCoroutineScope()
                Column {
                    TextButton(onClick = { scope.launch { animateFinancialCalendarToPage(pager, target) } }, modifier = Modifier.testTag("go-today")) { Text("امروز") }
                    FinancialMonthPager(pager, Modifier.fillMaxWidth().height(240.dp)) { Text("month $it") }
                }
            }
        }
        compose.onNodeWithTag("go-today").performClick()
        compose.mainClock.advanceTimeBy(300)
        var a = 0f
        var b = 0f
        var c = 0f
        compose.runOnIdle { a = pager.currentPage + pager.currentPageOffsetFraction }
        compose.mainClock.advanceTimeBy(70)
        compose.runOnIdle { b = pager.currentPage + pager.currentPageOffsetFraction }
        compose.mainClock.advanceTimeBy(70)
        compose.runOnIdle { c = pager.currentPage + pager.currentPageOffsetFraction }
        val sign = if (target > from) 1 else -1
        assertTrue("progress before month boundary: $a $b", (b - a) * sign > 0.05f)
        assertTrue("progress after month boundary: $b $c", (c - b) * sign > 0.05f)
        compose.mainClock.advanceTimeBy(2000)
        compose.runOnIdle {
            assertEquals(target, pager.settledPage)
            assertEquals(0f, pager.currentPageOffsetFraction, 0.001f)
        }
    }

    @Test fun interruptedTravelDoesNotSelectDestination() {
        lateinit var pager: PagerState
        var selected = false
        compose.mainClock.autoAdvance = false
        compose.setContent {
            pager = rememberPagerState(initialPage = 5) { 15 }
            val scope = rememberCoroutineScope()
            Column {
                TextButton(onClick = { scope.launch { animateFinancialCalendarToPage(pager, 10); selected = true } }, modifier = Modifier.testTag("go-today")) { Text("امروز") }
                FinancialMonthPager(pager, Modifier.fillMaxWidth().height(240.dp).testTag("interrupt-pager")) { Text("month $it") }
            }
        }
        compose.onNodeWithTag("go-today").performClick()
        compose.mainClock.advanceTimeBy(250)
        val node = compose.onNodeWithTag("interrupt-pager")
        node.performTouchInput { down(center); moveBy(Offset(size.width * 0.3f, 0f)) }
        node.performTouchInput { up() }
        compose.mainClock.advanceTimeBy(2000)
        compose.runOnIdle {
            assertTrue(!selected)
            assertTrue(pager.currentPage != 10)
        }
    }
}
