package ir.kharjyar.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VoiceResultDialogTest {
    @get:Rule val compose=createComposeRule()
    @Test fun dialogShowsRowsAndCanClose() {
        var closed=false
        compose.setContent { MaterialTheme { VoiceResultDialog(VoiceResultContent("نرخ طلا",rows=listOf(
            VoiceResultRow("طلای ۱۸ عیار","۱۰۰ تومان","هر گرم",true),VoiceResultRow("آبشده نقدی","دریافت نشد","هر مثقال"))),null){closed=true} } }
        compose.onNodeWithText("طلای ۱۸ عیار").assertExists()
        compose.onNodeWithText("آبشده نقدی").assertExists()
        compose.onNodeWithText("بستن").performClick()
        compose.runOnIdle { assertTrue(closed) }
    }
}
