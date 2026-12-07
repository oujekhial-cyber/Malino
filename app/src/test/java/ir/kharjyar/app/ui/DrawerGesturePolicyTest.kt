package ir.kharjyar.app.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DrawerGesturePolicyTest {
    @Test fun `only immersive cheque views suppress the drawer swipe`() {
        listOf("checks", "checks/{checkId}").forEach { route ->
            assertFalse(drawerGesturesEnabled(route, checkImmersive = true))
            assertTrue(drawerGesturesEnabled(route, checkImmersive = false))
        }
        listOf(null, "home", "reports", "settings/appearance").forEach { route ->
            assertTrue(drawerGesturesEnabled(route, checkImmersive = true))
            assertTrue(drawerGesturesEnabled(route, checkImmersive = false))
        }
    }

    @Test fun `immersive state reaches drawer and resets on disposal`() {
        val root = File("src/main/java/ir/kharjyar/app/ui/AppRoot.kt").readText()
        val check = File("src/main/java/ir/kharjyar/app/ui/screens/ChecksScreen.kt").readText()
        assertTrue(root.contains("gesturesEnabled = drawerGesturesEnabled(currentRoute, checkImmersive)"))
        assertTrue(root.contains("onImmersiveChanged = { checkImmersive = it }"))
        assertTrue(root.contains("if (drawerState.isOpen) drawerState.close() else drawerState.open()"))
        assertTrue(check.contains("notifyImmersive(immersive)"))
        assertTrue(check.contains("onDispose { notifyImmersive(false) }"))
        assertTrue(check.contains("if(immersive){immersive=false}else onBack()"))
        assertTrue(check.contains("detectTransformGestures"))
    }
}
