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
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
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
                VehicleDetailContent(vehicle, "خودم", records, MoneyUnit.RIAL, tab, { tab = it }, {}, { add = true }, onMarkRead = { marked = it.id })
            }
        }
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-tab-messages"))
        compose.onNodeWithTag("vehicle-tab-messages").assertIsSelected()
        compose.onNodeWithTag("vehicle-tab-services").assertIsNotSelected()
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-message-1"))
        compose.onNodeWithTag("vehicle-message-1").performClick()
        compose.onNodeWithText("مبلغ جریمه ۱۰۰۰۰ ریال").assertExists()
        compose.onNodeWithText("علامت‌گذاری به‌عنوان خوانده‌شده").performClick()
        compose.runOnIdle { assertEquals(1L, marked) }
        compose.onNodeWithTag("vehicle-service-2").assertDoesNotExist()
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-tab-services"))
        compose.onNodeWithTag("vehicle-tab-services").performClick().assertIsSelected()
        compose.onNodeWithTag("vehicle-message-1").assertDoesNotExist()
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-service-summary-2"))
        compose.onNodeWithTag("vehicle-service-summary-2").performClick()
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
                VehicleDetailContent(vehicle, "خودم", records, MoneyUnit.TOMAN, tab, { tab = it }, {}, {}, onMarkRead = {})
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

    @Test fun serviceCardsExposeSwipeEditAndDelete() {
        val vehicle = VehicleEntity(id = 1, title = "خودرو", plate = "86س673ایران73")
        val service = VehicleOilServiceEntity(id = 2, vehicleId = 1, servicedAt = 1, currentKm = 100, nextKm = 200, nextDueAt = Long.MAX_VALUE)
        val records = vehicleDetailRecords(vehicle, listOf(service), emptyList())
        var edit: Long? = null
        var delete: Long? = null
        compose.setContent {
            MaterialTheme {
                VehicleDetailContent(vehicle, "خودم", records, MoneyUnit.RIAL, 1, {}, {}, {},
                    onEditService = { edit = it.id }, onDeleteService = { delete = it.id }, onMarkRead = {})
            }
        }
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-service-summary-2"))
        compose.onNodeWithTag("vehicle-service-summary-2").performClick()
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-service-2"))
        compose.onNodeWithTag("vehicle-service-2").performTouchInput { swipeRight(durationMillis = 700) }
        compose.runOnIdle { assertEquals(2L, edit) }
        compose.onNodeWithTag("vehicle-service-2").performTouchInput { swipeLeft(durationMillis = 700) }
        compose.runOnIdle { assertEquals(2L, delete) }
    }

    @Test fun serviceSummaryExpandsOnlyItsOwnHistory() {
        val vehicle = VehicleEntity(id = 1, title = "خودرو", plate = "86س673ایران73")
        fun service(id: Long, type: String, timestamp: Long) = VehicleOilServiceEntity(id = id, vehicleId = 1,
            servicedAt = timestamp, currentKm = 100, nextKm = 200, nextDueAt = Long.MAX_VALUE, serviceType = type)
        val records = vehicleDetailRecords(vehicle, listOf(service(1, OIL_SERVICE, 100), service(2, OIL_SERVICE, 200),
            service(3, TIMING_BELT_SERVICE, 150)), emptyList())
        compose.setContent {
            MaterialTheme { VehicleDetailContent(vehicle, "خودم", records, MoneyUnit.RIAL, 1, {}, {}, {}, onMarkRead = {}) }
        }
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-service-summary-2"))
        compose.onNodeWithTag("vehicle-service-1").assertDoesNotExist()
        compose.onNodeWithTag("vehicle-service-summary-2").performClick()
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-service-1"))
        compose.onNodeWithTag("vehicle-service-1").assertExists()
        compose.onNodeWithTag("vehicle-service-2").assertExists()
        compose.onNodeWithTag("vehicle-service-3").assertDoesNotExist()
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-service-summary-3"))
        compose.onNodeWithTag("vehicle-service-summary-3").performClick()
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-service-3"))
        compose.onNodeWithTag("vehicle-service-3").assertExists()
        compose.onNodeWithTag("vehicle-service-1").assertDoesNotExist()
    }

    @Test fun fineCardShowsParsedFieldsAndOpensFullMessage() {
        val vehicle = VehicleEntity(id = 1, title = "پژو", plate = "86س673ایران73")
        val body = "نوع تخلف: توقف ممنوع\nتاریخ تخلف: ۱۴۰۴/۰۲/۱۰\nمبلغ جریمه: ۱،۵۰۰،۰۰۰ ریال"
        val message = CivicMessageEntity(id = 8, vehicleId = 1, kind = CivicMessageKind.TRAFFIC_FINE, sender = "راهور", body = body, receivedAt = 1, fingerprint = "8")
        val records = vehicleDetailRecords(vehicle, emptyList(), listOf(message))
        compose.setContent {
            MaterialTheme { VehicleDetailContent(vehicle, "خودم", records, MoneyUnit.RIAL, 0, {}, {}, {}, onMarkRead = {}) }
        }
        compose.onNodeWithTag("vehicle-detail").performScrollToNode(hasTestTag("vehicle-message-8"))
        compose.onNodeWithText("توقف ممنوع").assertExists()
        compose.onNodeWithText("۱۴۰۴/۰۲/۱۰").assertExists()
        compose.onNodeWithTag("vehicle-message-8").performClick()
        compose.onNodeWithText(body).assertExists()
        compose.onNodeWithText("بستن").performClick()
    }

}
