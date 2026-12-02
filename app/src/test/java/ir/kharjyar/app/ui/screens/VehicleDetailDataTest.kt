package ir.kharjyar.app.ui.screens

import ir.kharjyar.app.data.db.CivicMessageEntity
import ir.kharjyar.app.data.db.CivicMessageKind
import ir.kharjyar.app.data.db.VehicleEntity
import ir.kharjyar.app.data.db.VehicleOilServiceEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class VehicleDetailDataTest {
    private val vehicle = VehicleEntity(id = 1, title = "پژو", plate = "86س673ایران73")
    private fun message(id: Long, vehicleId: Long?, body: String, kind: Int = CivicMessageKind.TRAFFIC_FINE) =
        CivicMessageEntity(id = id, vehicleId = vehicleId, kind = kind, body = body, sender = "راهور", receivedAt = id, fingerprint = "$id")
    private fun service(id: Long, vehicleId: Long, time: Long) =
        VehicleOilServiceEntity(id = id, vehicleId = vehicleId, servicedAt = time, currentKm = 100, nextKm = 200, nextDueAt = Long.MAX_VALUE)

    @Test fun filtersMatchesAndOrdersWithoutStealingLinkedMessages() {
        val records = vehicleDetailRecords(vehicle, listOf(service(1, 1, 10), service(2, 2, 30), service(3, 1, 20)), listOf(
            message(1, 1, "مبلغ جریمه ۱۰۰۰۰ ریال"),
            message(2, null, "پلاک ۸۶ س ۶۷۳ ایران ۷۳ مبلغ ۲۰۰۰ تومان"),
            message(3, 2, "پلاک ۸۶ س ۶۷۳ ایران ۷۳ مبلغ ۹۰۰۰ ریال"),
            message(4, null, "پلاک ۱۲ ب ۳۴۵ ایران ۱۱ مبلغ ۹۰۰۰ ریال"),
            message(5, 1, "پیام دیگر", CivicMessageKind.INSURANCE),
            message(6, 1, "جریمه بدون مبلغ")
        ))
        assertEquals(listOf(6L, 5L, 2L, 1L), records.messages.map { it.id })
        assertEquals(listOf(3L, 1L), records.services.map { it.id })
        assertEquals(3, records.fineCount)
        assertEquals(30_000L, records.fineTotalRial)
    }

    @Test fun noRecordsProduceEmptySummary() {
        val records = vehicleDetailRecords(vehicle, emptyList(), emptyList())
        assertEquals(emptyList<CivicMessageEntity>(), records.messages)
        assertEquals(emptyList<VehicleOilServiceEntity>(), records.services)
        assertEquals(0, records.fineCount)
        assertEquals(0L, records.fineTotalRial)
    }
}
