package ir.kharjyar.app.ui.screens

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.kharjyar.app.data.db.KharjYarDatabase
import ir.kharjyar.app.data.db.VehicleEntity
import ir.kharjyar.app.data.db.VehicleOilServiceEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VehicleServiceActionsTest {
    private lateinit var db: KharjYarDatabase
    private lateinit var context: Context
    @Before fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, KharjYarDatabase::class.java).build()
    }
    @After fun close() { db.close() }

    @Test fun editingPreservesServiceAndReplacesOrRemovesReminder() = runBlocking {
        val vehicle = VehicleEntity(id = 1, title = "پژو", plate = "86س673ایران73")
        val initial = VehicleOilServiceEntity(vehicleId = 1, servicedAt = 42, currentKm = 1000, nextKm = 6000,
            nextDueAt = System.currentTimeMillis() + 86_400_000, partsStatus = "فیلتر هوا: بررسی شد", note = "یادداشت")
        saveVehicleService(db, context, vehicle, initial, null)
        val saved = db.civicDao().allOilServicesOnce().single()
        val reminderId = saved.reminderId!!
        assertNotNull(db.reminderDao().get(reminderId))
        val newTime = saved.nextDueAt + 86_400_000
        saveVehicleService(db, context, vehicle, saved.copy(currentKm = 1200, nextKm = 6200, nextDueAt = newTime), saved)
        val updated = db.civicDao().allOilServicesOnce().single()
        assertEquals(saved.id, updated.id)
        assertEquals(42L, updated.servicedAt)
        assertEquals(saved.partsStatus, updated.partsStatus)
        assertEquals("یادداشت", updated.note)
        assertEquals(reminderId, updated.reminderId!!)
        assertEquals(newTime, db.reminderDao().get(reminderId)!!.nextAt)
        saveVehicleService(db, context, vehicle, updated.copy(serviceType = "تعویض تسمه تایم", nextDueAt = Long.MAX_VALUE), updated)
        assertNull(db.reminderDao().get(reminderId))
        val belt = db.civicDao().allOilServicesOnce().single()
        assertNull(belt.reminderId)
        deleteVehicleService(db, context, belt)
        assertTrue(db.civicDao().allOilServicesOnce().isEmpty())
    }

    @Test fun dateOnlyCreatesReminderWithoutFakeMileageAndMileageOnlyDoesNot() = runBlocking {
        val vehicle = VehicleEntity(id = 1, title = "موتور", plate = "موتور123/12345", vehicleType = "موتورسیکلت")
        val dated = VehicleOilServiceEntity(vehicleId = 1, servicedAt = 1, currentKm = 100, nextKm = NO_SERVICE_MILEAGE,
            nextDueAt = System.currentTimeMillis() + 86_400_000, serviceType = "تعویض شمع")
        saveVehicleService(db, context, vehicle, dated, null)
        val saved = db.civicDao().allOilServicesOnce().single()
        val reminder = db.reminderDao().get(saved.reminderId!!)!!
        assertFalse(reminder.note.contains(NO_SERVICE_MILEAGE.toString()))
        assertFalse(reminder.note.contains("موعد کیلومتر"))
        saveVehicleService(db, context, vehicle, saved.copy(nextKm = 5000, nextDueAt = Long.MAX_VALUE), saved)
        val mileageOnly = db.civicDao().allOilServicesOnce().single()
        assertNull(mileageOnly.reminderId)
        assertNull(db.reminderDao().get(reminder.id))
        assertEquals(5000, mileageOnly.nextKm)
    }

    @Test fun deletingServiceAlsoDeletesReminder() = runBlocking {
        val vehicle = VehicleEntity(id = 1, title = "خودرو", plate = "86س673ایران73")
        val service = VehicleOilServiceEntity(vehicleId = 1, servicedAt = 1, currentKm = 10, nextKm = 100,
            nextDueAt = System.currentTimeMillis() + 86_400_000)
        saveVehicleService(db, context, vehicle, service, null)
        val saved = db.civicDao().allOilServicesOnce().single()
        val reminderId = saved.reminderId!!
        deleteVehicleService(db, context, saved)
        assertNull(db.reminderDao().get(reminderId))
        assertTrue(db.civicDao().allOilServicesOnce().isEmpty())
    }
}
