package ir.kharjyar.app

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleSelectedDesignGuardTest {
    @Test fun selectedDesignIsSharedByVehicleSectionAndPreservesActions() {
        val source = File("src/main/java/ir/kharjyar/app/ui/screens/VehiclesScreen.kt").readText()
        listOf("VehicleSectionHero(", "vehiclePageBackground()", "VehicleDetailHero(", "VehicleDetailSummary(",
            "VehicleGraphicKind.PEUGEOT_PARS", "vehicle_hero_pars", "vehicle_detail_road", "VehiclePlateBadge(vehicle.plate)",
            "vehicle-tab-messages", "vehicle-tab-services", "onMarkRead(message)", "onAddService", "onEdit=", "onDelete=", "setVehicleOrder(vehicleOrder)")
            .forEach { assertTrue(it, source.contains(it)) }
    }
}
