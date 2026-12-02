package ir.kharjyar.app.ui.screens

import android.content.Context
import androidx.room.withTransaction
import ir.kharjyar.app.data.db.KharjYarDatabase
import ir.kharjyar.app.data.db.ReminderEntity
import ir.kharjyar.app.data.db.VehicleEntity
import ir.kharjyar.app.data.db.VehicleOilServiceEntity
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.work.LifeReminderWorker

/** Keep the service and its reminder together, then replace/cancel the associated work. */
internal suspend fun saveVehicleService(db: KharjYarDatabase, context: Context, vehicle: VehicleEntity, service: VehicleOilServiceEntity, old: VehicleOilServiceEntity?) {
    val oldReminderId = old?.reminderId
    val id = db.withTransaction {
        val reminders = db.reminderDao()
        val hasDate = service.nextDueAt != Long.MAX_VALUE
        val currentReminder = oldReminderId?.let { reminders.get(it) }
        val reminderId = if (hasDate) {
            val note = "پلاک ${vehicle.plate}" + if (service.nextKm == NO_SERVICE_MILEAGE) "" else " — موعد کیلومتر ${Digits.toPersian(service.nextKm.toString())}"
            if (currentReminder != null) {
                val dateChanged = currentReminder.nextAt != service.nextDueAt
                reminders.update(currentReminder.copy(title = "${service.serviceType} ${vehicle.title}", category = "سرویس خودرو", note = note,
                    nextAt = service.nextDueAt, enabled = if (dateChanged) true else currentReminder.enabled,
                    lastNotifiedAt = if (dateChanged) null else currentReminder.lastNotifiedAt))
                currentReminder.id
            } else reminders.insert(ReminderEntity(title = "${service.serviceType} ${vehicle.title}", category = "سرویس خودرو", note = note, nextAt = service.nextDueAt))
        } else {
            if (oldReminderId != null) reminders.delete(oldReminderId)
            null
        }
        val row = service.copy(reminderId = reminderId)
        if (old == null) db.civicDao().insertOilService(row) else db.civicDao().updateOilService(row)
        reminderId
    }
    if (oldReminderId != null && oldReminderId != id) LifeReminderWorker.cancel(context, oldReminderId)
    if (id != null && db.reminderDao().get(id)?.enabled == true) LifeReminderWorker.schedule(context, id, service.nextDueAt)
}

internal suspend fun deleteVehicleService(db: KharjYarDatabase, context: Context, service: VehicleOilServiceEntity) {
    db.withTransaction {
        db.civicDao().deleteOilService(service.id)
        service.reminderId?.let { db.reminderDao().delete(it) }
    }
    service.reminderId?.let { LifeReminderWorker.cancel(context, it) }
}
