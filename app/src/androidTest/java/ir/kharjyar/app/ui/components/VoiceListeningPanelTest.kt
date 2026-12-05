package ir.kharjyar.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VoiceListeningPanelTest {
 @get:Rule val compose = createComposeRule()
 @Test fun listeningPanelHasStatusAndCanBeClosed() {
  var closed = false
  compose.setContent { MaterialTheme { VoiceListeningPanel("در حال گوش دادن…", .5f) { closed = true } } }
  compose.onNodeWithTag("voice-listening-panel").assertExists()
  compose.onNodeWithTag("voice-neon-wave").assertExists()
  compose.onNodeWithText("در حال گوش دادن…").assertExists()
  compose.onNodeWithContentDescription("بستن تشخیص صوتی").performClick()
  compose.runOnIdle { assertTrue(closed) }
 }
}
