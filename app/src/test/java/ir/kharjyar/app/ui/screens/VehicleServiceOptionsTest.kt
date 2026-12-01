package ir.kharjyar.app.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleServiceOptionsTest {
    @Test fun motorcycleChoicesExcludeCarOnlyPartsAndTimingBelt() {
        val motorcycle = servicePartsFor("موتورسیکلت")
        listOf("فیلتر اتاق", "روغن هیدرولیک", "روغن گیربکس", "صافی بنزین").forEach { assertFalse(it, it in motorcycle) }
        listOf("فیلتر روغن", "فیلتر هوا", "شمع", "زنجیر چرخ").forEach { assertTrue(it, it in motorcycle) }
        val motorServices = serviceTypesFor("موتورسیکلت")
        assertTrue(OIL_SERVICE in motorServices)
        assertTrue("تعویض زنجیر و دنده" in motorServices)
        assertTrue("تعویض تسمه انتقال اسکوتر" in motorServices)
        assertFalse(TIMING_BELT_SERVICE in motorServices)
        assertFalse("تعویض فیلتر اتاق" in motorServices)
        assertTrue("فیلتر اتاق" in servicePartsFor("خودرو سواری"))
        assertTrue(TIMING_BELT_SERVICE in serviceTypesFor("تاکسی"))
    }

    @Test fun switchingVehicleAvoidsNewIncompatibleServicesButKeepsLegacyEdit() {
        assertEquals(OIL_SERVICE, serviceTypeForVehicle("موتورسیکلت", TIMING_BELT_SERVICE, false))
        assertEquals(TIMING_BELT_SERVICE, serviceTypeForVehicle("موتورسیکلت", TIMING_BELT_SERVICE, true))
        assertEquals(TIMING_BELT_SERVICE, serviceTypeForVehicle("خودرو سواری", TIMING_BELT_SERVICE, false))
    }

    @Test fun optionalMileageIsSafeAndHasNoInventedDeadline() {
        assertEquals(NO_SERVICE_MILEAGE, nextServiceMileage("10000", ""))
        assertEquals(15000, nextServiceMileage("10000", "5000"))
        assertEquals(null, nextServiceMileage("10000", "0"))
        assertEquals(10000, nextServiceMileage("10000", "0", allowZero = true))
        assertEquals(null, nextServiceMileage("2147483640", "50"))
        assertEquals(null, nextServiceMileage("100", Long.MAX_VALUE.toString()))
        assertEquals(null, nextServiceMileage("99999999999999", "100"))
        assertEquals(null, nextServiceMileage("", "100"))
    }

    @Test fun saveKeepsHiddenHistoricalPartsButNotNewSelectionsFromOtherVehicleTypes() {
        val old = "فیلتر اتاق: تعویض شد؛ قطعه قدیمی: بررسی شد؛ توضیح قدیمی؛ فیلتر هوا: بررسی شد"
        val states = mapOf("فیلتر اتاق" to "بررسی شد", "فیلتر هوا" to "تعویض شد", "شمع" to "بررسی شد", "روغن گیربکس" to "تعویض شد")
        val saved = servicePartsForSave(states, old, servicePartsFor("موتورسیکلت"))
        assertTrue(saved.contains("فیلتر اتاق: تعویض شد"))
        assertTrue(saved.contains("قطعه قدیمی: بررسی شد"))
        assertTrue(saved.contains("توضیح قدیمی"))
        assertTrue(saved.contains("فیلتر هوا: تعویض شد"))
        assertTrue(saved.contains("شمع: بررسی شد"))
        assertFalse(saved.contains("فیلتر هوا: بررسی شد"))
        assertFalse(saved.contains("فیلتر اتاق: بررسی شد"))
        assertFalse(saved.contains("روغن گیربکس"))
        assertEquals("", servicePartsForSave(states, "", servicePartsFor("موتورسیکلت").filter { it !in states }))
    }
}
