package ir.kharjyar.app.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import ir.kharjyar.app.core.money.MoneyUnit
import ir.kharjyar.app.data.db.CivicMessageEntity
import ir.kharjyar.app.data.db.CivicMessageKind
import ir.kharjyar.app.data.db.VehicleEntity
import ir.kharjyar.app.data.db.VehicleOilServiceEntity
import ir.kharjyar.app.data.prefs.Palette
import ir.kharjyar.app.data.prefs.ThemeMode
import ir.kharjyar.app.ui.theme.KharjYarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class VehicleDetailTabsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun tabsShowOnlyTheirRecordsAndKeepActions() {
        val vehicle = VehicleEntity(id = 1, title = "پژو", plate = "86س673ایران73")
        val message = CivicMessageEntity(id = 1, kind = CivicMessageKind.TRAFFIC_FINE, sender = "راهور", body = "مبلغ جریمه ۱۰۰۰۰ ریال", receivedAt = 1, fingerprint = "1")
        val service = VehicleOilServiceEntity(id = 2, vehicleId = 1, servicedAt = 1, currentKm = 100, nextKm = 200, nextDueAt = Long.MAX_VALUE, note = "یادداشت سرویس")
        val records = vehicleDetailRecords(vehicle, listOf(service), listOf(message.copy(vehicleId = 1)))
        var marked: Long? = null
        var add = false
        compose.setContent {
            var tab by remember { mutableIntStateOf(0) }
            MaterialTheme {
                VehicleDetailContent(vehicle, "خودم", records, MoneyUnit.RIAL, tab, { tab = it }, {}, { add = true }, { marked = it.id })
            }
        }
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-tab-messages"))
        compose.onNodeWithTag("vehicle-tab-messages").assertIsSelected()
        compose.onNodeWithTag("vehicle-tab-services").assertIsNotSelected()
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasText("علامت‌گذاری به‌عنوان خوانده‌شده"))
        compose.onNodeWithText("علامت‌گذاری به‌عنوان خوانده‌شده").performClick()
        compose.runOnIdle { assertEquals(1L, marked) }
        compose.onNodeWithTag("vehicle-service-2").assertDoesNotExist()
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-tab-services"))
        compose.onNodeWithTag("vehicle-tab-services").performClick().assertIsSelected()
        compose.onNodeWithTag("vehicle-message-1").assertDoesNotExist()
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-service-2"))
        compose.onNodeWithText("یادداشت سرویس").assertExists()
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-service-heading"))
        compose.onNodeWithText("ثبت سرویس").performClick()
        compose.runOnIdle { assertEquals(true, add) }
    }
    @Test fun emptyStatesRemainAvailableInAllReferenceStyles() {
        val vehicle = VehicleEntity(id = 7, title = "وسیله", plate = "12ب345ایران11")
        val records = vehicleDetailRecords(vehicle, emptyList(), emptyList())
        var style by mutableIntStateOf(0)
        compose.setContent {
            var tab by remember { mutableIntStateOf(0) }
            val palette = listOf(Palette.OCEAN, Palette.GOLD, Palette.VIOLET)[style]
            val mode = if (style == 1) ThemeMode.DARK else ThemeMode.LIGHT
            KharjYarTheme(mode, palette) {
                VehicleDetailContent(vehicle, "خودم", records, MoneyUnit.TOMAN, tab, { tab = it }, {}, {}, {})
            }
        }
        for (i in 0..2) {
            compose.runOnIdle { style = i }
            compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-tab-messages"))
            compose.onNodeWithTag("vehicle-tab-messages").performClick()
            compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasText("هنوز پیامکی برای این پلاک ثبت نشده است."))
            compose.onNodeWithText("هنوز پیامکی برای این پلاک ثبت نشده است.").assertExists()
            compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-tab-services"))
            compose.onNodeWithTag("vehicle-tab-services").performClick()
            compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasText("هنوز سابقه سرویسی ثبت نشده است."))
            compose.onNodeWithText("هنوز سابقه سرویسی ثبت نشده است.").assertExists()
        }
    }

}
