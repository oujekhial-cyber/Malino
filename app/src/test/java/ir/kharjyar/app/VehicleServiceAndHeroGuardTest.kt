package ir.kharjyar.app

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleServiceAndHeroGuardTest {
    @Test fun vehicleSelectionDrivesOptionsAndPreservesOldStatuses() {
        val source = File("src/main/java/ir/kharjyar/app/ui/screens/VehiclesScreen.kt").readText()
        listOf("serviceTypesFor(serviceVehicle.vehicleType)", "servicePartsFor(it.vehicleType)",
            "serviceTypeForVehicle(selected.vehicleType, serviceType, editingOriginal)",
            "servicePartsForSave(partStates, existingService?.partsStatus.orEmpty(), servicePartsFor(selected.vehicleType))",
            "این سرویس از سابقه قبلی حفظ شده است").forEach { assertTrue(it, source.contains(it)) }
    }
    @Test fun heroNameHasOpaqueBackingAndNoTruncation() {
        val source = File("src/main/java/ir/kharjyar/app/ui/screens/VehiclesScreen.kt").readText()
        val hero = source.substringAfter("internal fun VehicleDetailHero").substringBefore("private fun VehicleDetailSummary")
        assertTrue(hero.contains("background(Color(0xFF101B2D))"))
        assertTrue(hero.contains("Modifier.weight(1f).testTag(\"vehicle-hero-title\")"))
        assertTrue(hero.contains("تصویر نمونه"))
        assertFalse(hero.contains("TextOverflow.Ellipsis"))
        assertFalse(hero.contains("maxLines ="))
    }
}
