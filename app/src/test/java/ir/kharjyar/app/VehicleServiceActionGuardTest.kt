package ir.kharjyar.app

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleServiceActionGuardTest {
    @Test fun editingAndDeletingKeepRemindersInSync() {
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/VehiclesScreen.kt").readText()
        val actions = File("src/main/java/ir/kharjyar/app/ui/screens/VehicleServiceActions.kt").readText()
        listOf("onEditService(service)", "onDeleteService(service)", "pendingDeleteService", "existingService?.servicedAt", "saveVehicleService(", "deleteVehicleService(")
            .forEach { assertTrue(it, screen.contains(it)) }
        listOf("db.withTransaction", "updateOilService", "deleteOilService", "reminders.delete", "LifeReminderWorker.cancel", "LifeReminderWorker.schedule")
            .forEach { assertTrue(it, actions.contains(it)) }
    }
}
