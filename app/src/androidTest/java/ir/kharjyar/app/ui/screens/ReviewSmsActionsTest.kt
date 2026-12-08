package ir.kharjyar.app.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ReviewSmsActionsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun draftChipAndEditOpenSameActionAndAdvertisingIsBelow() {
        var opened = 0
        var dismissed = 0
        var advertising = 0
        compose.setContent {
            MaterialTheme {
                ReviewSmsActions("پیش‌نویس آماده — تکمیل و تأیید", true,
                    onOpen = { opened++ }, onDismiss = { dismissed++ }, onMarkAdvertising = { advertising++ })
            }
        }
        compose.onNodeWithText("پیش‌نویس آماده — تکمیل و تأیید").performClick()
        compose.onNodeWithText("ویرایش و تکمیل").performClick()
        compose.runOnIdle { assertEquals(2, opened) }
        val adTop = compose.onNodeWithText("تبلیغاتی است").getUnclippedBoundsInRoot().top
        val editBottom = compose.onNodeWithText("ویرایش و تکمیل").getUnclippedBoundsInRoot().bottom
        val dismissBottom = compose.onNodeWithText("صرف‌نظر").getUnclippedBoundsInRoot().bottom
        assertTrue(adTop >= editBottom && adTop >= dismissBottom)
        compose.onNodeWithText("صرف‌نظر").performClick()
        compose.onNodeWithText("تبلیغاتی است").performClick()
        compose.runOnIdle { assertEquals(1, dismissed); assertEquals(1, advertising) }
    }

    @Test fun accountOrTemplateChipAlsoOpensItsAction() {
        var opened = 0
        compose.setContent { MaterialTheme { ReviewSmsActions("حساب ناشناخته — معرفی حساب", false, { opened++ }, {}, {}) } }
        compose.onNodeWithText("حساب ناشناخته — معرفی حساب").performClick()
        compose.runOnIdle { assertEquals(1, opened) }
    }
}
