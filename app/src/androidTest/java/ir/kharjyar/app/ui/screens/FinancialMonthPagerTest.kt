package ir.kharjyar.app.ui.screens

import androidx.compose.foundation.layout.Box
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
}
