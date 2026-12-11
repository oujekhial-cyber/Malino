package ir.kharjyar.app.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import ir.kharjyar.app.data.prefs.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BrightnessModeSelectorTest {
    @get:Rule val compose = createComposeRule()

    @Test fun eachIconSelectsItsOwnMode() {
        var lastSelection = ThemeMode.LIGHT
        compose.setContent {
            var selected by remember { mutableStateOf(ThemeMode.LIGHT) }
            MaterialTheme {
                BrightnessModeSelector(selected) { selected = it; lastSelection = it }
            }
        }
        compose.onNodeWithTag("brightness-LIGHT").assertIsSelected()
        compose.onNodeWithTag("brightness-DARK").performClick().assertIsSelected()
        compose.onNodeWithTag("brightness-LIGHT").assertIsNotSelected()
        compose.runOnIdle { assertEquals(ThemeMode.DARK, lastSelection) }
        compose.onNodeWithTag("brightness-SYSTEM").performClick().assertIsSelected()
        compose.onNodeWithTag("brightness-DARK").assertIsNotSelected()
        compose.runOnIdle { assertEquals(ThemeMode.SYSTEM, lastSelection) }
        compose.onNodeWithTag("brightness-LIGHT").performClick().assertIsSelected()
        compose.runOnIdle { assertEquals(ThemeMode.LIGHT, lastSelection) }
    }
}
