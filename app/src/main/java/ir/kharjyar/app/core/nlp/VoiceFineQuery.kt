package ir.kharjyar.app.core.nlp

import ir.kharjyar.app.core.sms.IranianPlateMatcher
import ir.kharjyar.app.core.sms.TrafficFineParser
import ir.kharjyar.app.core.text.Digits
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
        val query = Digits.normalizeForMatch(text)
        val specified = vehicles.filter { vehicle ->
            val title = Digits.normalizeForMatch(vehicle.title).trim()
            (title.length >= 2 && query.contains(title)) || IranianPlateMatcher.matches(text, vehicle.plate)
        }
        val own = listOf("خودم", "ماشینم", "ماشينم", "خودرویم", "خودروی من", "ماشین من").any(query::contains)
        // Do not substitute an unrelated vehicle when a name or plate was spoken but not matched.
        val genericWords = setOf("جریمه", "جریمهها", "جرایم", "خلافی", "ماشین", "ماشینم", "خودرو", "خودرویم", "خودروی", "خودم", "من", "موتور", "موتورم", "پلاک", "چقدره", "چقدر", "چنده", "چند", "است", "هست", "بگو", "بده", "ببین", "استعلام", "مجموع", "جمع", "ایا", "لطفا", "برای", "رو", "را", "های", "الان")
        val unknownTerms = query.replace(Regex("[^\\p{L}\\p{N} ]"), " ").split(Regex("\\s+"))
            .filter { it.isNotBlank() && it !in genericWords }
        if (specified.isEmpty() && unknownTerms.isNotEmpty()) return VoiceFineResult.NoVehicle
        val candidates = if (specified.isNotEmpty()) specified else if (own) vehicles.filter {
            it.ownerId == null && (it.ownerName.isBlank() || Digits.normalizeForMatch(it.ownerName) in setOf("خودم", "من"))
        } else vehicles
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
