package ir.kharjyar.app.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class WidgetNumbersLockSettingTest {
    @get:Rule val compose = createComposeRule()

    @Test fun switchShowsAndChangesSavedChoice() {
        var changes = 0
        compose.setContent {
            var enabled by remember { mutableStateOf(false) }
            MaterialTheme { WidgetNumbersLockSetting(enabled) { enabled = it; changes++ } }
        }
        compose.onNodeWithText("نمایش مبالغ ویجت با قفل برنامه").assertExists()
        compose.onNodeWithTag("widget-numbers-with-lock").assertIsOff().performClick().assertIsOn()
        compose.onNodeWithTag("widget-numbers-with-lock").performClick().assertIsOff()
        compose.runOnIdle { assertEquals(2, changes) }
    }
}
