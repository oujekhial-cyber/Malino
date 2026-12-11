package ir.kharjyar.app.ui.screens

import ir.kharjyar.app.data.db.VehicleOilServiceEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleServiceHistoryTest {
    private fun service(id: Long, type: String, time: Long, parts: String = "") = VehicleOilServiceEntity(
        id = id, vehicleId = 1, servicedAt = time, currentKm = 1000, nextKm = 5000,
        nextDueAt = Long.MAX_VALUE, serviceType = type, partsStatus = parts
    )

    @Test fun groupsLatestPerTypeWithCompleteHistoryAndDeterministicTies() {
        val oil = listOf(service(1, OIL_SERVICE, 10), service(3, OIL_SERVICE, 20), service(5, OIL_SERVICE, 20))
        val belt = listOf(service(2, TIMING_BELT_SERVICE, 15), service(4, TIMING_BELT_SERVICE, 5))
        val groups = vehicleServiceGroups(oil + belt)
        assertEquals(listOf(OIL_SERVICE, TIMING_BELT_SERVICE), groups.map { it.serviceType })
        assertEquals(listOf(5L, 3L, 1L), groups[0].history.map { it.id })
        assertEquals(5L, groups[0].latest.id)
        assertEquals(listOf(2L, 4L), groups[1].history.map { it.id })
        assertTrue(vehicleServiceGroups(emptyList()).isEmpty())
    }

    @Test fun checklistDoesNotPretendToBeASeparateServiceRecord() {
        val groups = vehicleServiceGroups(listOf(service(1, OIL_SERVICE, 10, "فیلتر هوا: تعویض شد")))
        assertEquals(listOf(OIL_SERVICE), groups.map { it.serviceType })
        assertEquals("فیلتر هوا: تعویض شد", groups.single().latest.partsStatus)
    }
}
