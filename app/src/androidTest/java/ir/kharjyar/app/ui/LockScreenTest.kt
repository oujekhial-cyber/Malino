package ir.kharjyar.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LockScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun lockRequestsSystemAuthenticationAndAllowsRetry() {
        var requests = 0
        var credentialRequests = 0
        compose.setContent { MaterialTheme { LockScreen(onUnlockRequest = { requests++ }, onDeviceCredentialRequest = { credentialRequests++ }) } }
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(1, requests) }
        compose.onNodeWithText("ورود امن به خرج‌یار").assertIsDisplayed()
        compose.onNodeWithText("اطلاعات مالی تا تأیید هویت نمایش داده نمی‌شوند").assertIsDisplayed()
        compose.onNodeWithTag("lock-authenticate").performClick()
        compose.runOnIdle { assertEquals(2, requests); assertEquals(0, credentialRequests) }
        compose.onNodeWithTag("lock-device-credential").performClick()
        compose.runOnIdle { assertEquals(2, requests); assertEquals(1, credentialRequests) }
    }
}
