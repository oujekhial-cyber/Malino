package ir.kharjyar.app.ui

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class DeviceLockWiringTest {
    @Test fun `only system success opens the app and credential fallback uses device pin`() {
        val activity = File("src/main/java/ir/kharjyar/app/MainActivity.kt").readText()
        val root = File("src/main/java/ir/kharjyar/app/ui/AppRoot.kt").readText()
        val screen = File("src/main/java/ir/kharjyar/app/ui/LockScreen.kt").readText()
        assertTrue(activity.contains("credentialOnly = true"))
        assertTrue(activity.contains("if (credentialOnly) BiometricManager.Authenticators.DEVICE_CREDENTIAL"))
        assertTrue(activity.contains("override fun onAuthenticationSucceeded"))
        assertTrue(activity.contains("setAllowedAuthenticators(authenticators)"))
        assertTrue(root.contains("onRequestDeviceCredential { viewModel.unlock() }"))
        assertTrue(screen.contains("onDeviceCredentialRequest"))
        assertTrue(screen.contains("LockDashboardBackdrop()"))
        assertFalse(screen.contains("MainScaffold("))
    }
}
