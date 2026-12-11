package ir.kharjyar.app.core.nlp

import ir.kharjyar.app.core.sms.IranianPlateMatcher
import ir.kharjyar.app.core.sms.TrafficFineParser
import ir.kharjyar.app.data.db.CivicMessageEntity
import ir.kharjyar.app.data.db.CivicMessageKind
import ir.kharjyar.app.data.db.VehicleEntity

sealed interface VoiceFineResult {
    data object NoVehicle : VoiceFineResult
    data class Ambiguous(val vehicles: List<VehicleEntity>) : VoiceFineResult
    data class Summary(val vehicle: VehicleEntity, val messageCount: Int, val knownAmountRial: Long?, val missingAmounts: Int) : VoiceFineResult
}

/** Only locally received/linked SMS are summarized: this is not an official unpaid-fines inquiry. */
object VoiceFineQuery {
    fun summarize(text: String, vehicles: List<VehicleEntity>, messages: List<CivicMessageEntity>): VoiceFineResult {
        if (vehicles.isEmpty()) return VoiceFineResult.NoVehicle
        val candidates = SpokenVehicleMatcher.candidates(text, vehicles)
        if (candidates.isEmpty()) return VoiceFineResult.NoVehicle
        if (candidates.size != 1) return VoiceFineResult.Ambiguous(candidates)
        val vehicle = candidates.single()
        val fines = messages.filter { it.kind == CivicMessageKind.TRAFFIC_FINE &&
            (it.vehicleId == vehicle.id || (it.vehicleId == null && IranianPlateMatcher.matches(it.body, vehicle.plate))) }
        val amounts = fines.mapNotNull { TrafficFineParser.amountRial(it.body) }
        val sum = amounts.fold<Long, Long?>(0L) { total, value -> total?.let { runCatching { Math.addExact(it, value) }.getOrNull() } }
        return VoiceFineResult.Summary(vehicle, fines.size, sum, fines.size - amounts.size)
    }
}
