package ir.kharjyar.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DrawerGesturePolicyTest {
    @get:Rule val compose = createComposeRule()

    @Test fun swipeIsRestoredAfterLeavingImmersiveCheck() {
        var immersive by mutableStateOf(true)
        lateinit var drawer: DrawerState
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    drawer = rememberDrawerState(DrawerValue.Closed)
                    ModalNavigationDrawer(
                        drawerState = drawer,
                        gesturesEnabled = drawerGesturesEnabled("checks", immersive),
                        drawerContent = { ModalDrawerSheet { Text("منو") } }
                    ) { Box(Modifier.fillMaxSize().testTag("check-canvas")) }
                }
            }
        }
        fun swipeFromRight() {
            compose.onNodeWithTag("check-canvas").performTouchInput {
                swipe(start = Offset(size.width * .95f, center.y), end = Offset(size.width * .2f, center.y), durationMillis = 400)
            }
            compose.waitForIdle()
        }
        swipeFromRight()
        compose.runOnIdle { assertFalse(drawer.isOpen); immersive = false }
        swipeFromRight()
        compose.runOnIdle { assertTrue(drawer.isOpen) }
    }
}
