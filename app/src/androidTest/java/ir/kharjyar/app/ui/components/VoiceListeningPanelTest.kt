package ir.kharjyar.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
  compose.setContent { MaterialTheme { VoiceListeningPanel("فرمان خود را بگویید ...", .5f) { closed = true } } }
  compose.onNodeWithTag("voice-listening-panel").assertExists()
  compose.onNodeWithTag("voice-neon-wave").assertExists()
  compose.onNodeWithText("فرمان خود را بگویید ...").assertExists()
  compose.onNodeWithContentDescription("بستن تشخیص صوتی").performClick()
  compose.runOnIdle { assertTrue(closed) }
 }
 @Test fun showsAndUpdatesPartialTextUnderWave() {
  var text by androidx.compose.runtime.mutableStateOf("پرداخت قبض")
  compose.setContent { MaterialTheme { VoiceListeningPanel("فرمان خود را بگویید ...", .5f, partialText = text, onClose = {}) } }
  compose.onNodeWithTag("voice-partial-text").assertExists()
  compose.onNodeWithText("پرداخت قبض").assertExists()
  compose.runOnIdle { text = "پرداخت قبض برق" }
  compose.onNodeWithText("پرداخت قبض برق").assertExists()
 }
}
