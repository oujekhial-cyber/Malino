package ir.kharjyar.app.ui.screens

import ir.kharjyar.app.core.sms.IranianPlateMatcher
import ir.kharjyar.app.core.sms.TrafficFineParser
import ir.kharjyar.app.data.db.CivicMessageEntity
import ir.kharjyar.app.data.db.CivicMessageKind
import ir.kharjyar.app.data.db.VehicleEntity
import ir.kharjyar.app.data.db.VehicleOilServiceEntity

internal data class VehicleServiceGroup(val serviceType: String, val history: List<VehicleOilServiceEntity>) {
    val latest: VehicleOilServiceEntity get() = history.first()
}

/** Group actual recorded services, not inferred replacements from oil checklists. */
internal fun vehicleServiceGroups(services: List<VehicleOilServiceEntity>): List<VehicleServiceGroup> =
    services.groupBy { it.serviceType }.map { (type, entries) ->
        VehicleServiceGroup(type, entries.sortedWith(compareByDescending<VehicleOilServiceEntity> { it.servicedAt }.thenByDescending { it.id }))
    }.sortedWith(compareByDescending<VehicleServiceGroup> { it.latest.servicedAt }.thenByDescending { it.latest.id })

internal data class VehicleDetailRecords(
    val messages: List<CivicMessageEntity>,
    val services: List<VehicleOilServiceEntity>,
    val fineCount: Int,
    val fineTotalRial: Long
)

/** Preserve explicitly linked messages, or match a plate only if the message has no vehicle link. */
internal fun vehicleDetailRecords(
    vehicle: VehicleEntity,
    services: List<VehicleOilServiceEntity>,
    messages: List<CivicMessageEntity>
): VehicleDetailRecords {
    val relevant = messages.filter {
        it.vehicleId == vehicle.id || (it.vehicleId == null && IranianPlateMatcher.matches(it.body, vehicle.plate))
    }.sortedByDescending { it.receivedAt }
    val fines = relevant.filter { it.kind == CivicMessageKind.TRAFFIC_FINE }
    return VehicleDetailRecords(
        messages = relevant,
        services = services.filter { it.vehicleId == vehicle.id }.sortedByDescending { it.servicedAt },
        fineCount = fines.size,
        fineTotalRial = fines.mapNotNull { TrafficFineParser.amountRial(it.body) }.sum()
    )
}
