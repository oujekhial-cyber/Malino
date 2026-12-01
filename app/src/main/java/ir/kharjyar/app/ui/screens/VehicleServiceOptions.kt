package ir.kharjyar.app.ui.screens

import ir.kharjyar.app.core.text.Digits

internal const val OIL_SERVICE = "تعویض روغن"
internal const val TIMING_BELT_SERVICE = "تعویض تسمه تایم"

private val carServiceParts = listOf("فیلتر روغن", "فیلتر اتاق", "فیلتر هوا", "صافی بنزین", "روغن هیدرولیک", "روغن ترمز", "روغن گیربکس")
private val motorcycleServiceParts = listOf("فیلتر روغن", "فیلتر هوا", "شمع", "زنجیر چرخ", "روغن ترمز")

internal fun isMotorcycleService(type: String): Boolean = "موتور" in Digits.normalizeForMatch(type)
internal fun servicePartsFor(type: String): List<String> = if (isMotorcycleService(type)) motorcycleServiceParts else carServiceParts
private val carServiceTypes = listOf(OIL_SERVICE, TIMING_BELT_SERVICE, "تعویض تسمه دینام", "تعویض فیلتر روغن", "تعویض فیلتر هوا", "تعویض فیلتر اتاق", "تعویض صافی بنزین", "تعویض شمع", "تعویض روغن ترمز", "تعویض روغن گیربکس", "تعویض مایع خنک‌کننده", "تعویض لنت ترمز", "تعویض لاستیک")
private val motorcycleServiceTypes = listOf(OIL_SERVICE, "تعویض فیلتر روغن", "تعویض فیلتر هوا", "تعویض شمع", "تعویض زنجیر و دنده", "تعویض تسمه انتقال اسکوتر", "تعویض روغن ترمز", "تعویض روغن گیربکس اسکوتر", "تعویض مایع خنک‌کننده", "تعویض لنت ترمز", "تعویض لاستیک")

internal fun serviceTypesFor(type: String): List<String> =
    if (isMotorcycleService(type)) motorcycleServiceTypes else carServiceTypes

/** Int.MAX_VALUE is reserved for an unset mileage deadline in existing non-null storage. */
internal const val NO_SERVICE_MILEAGE = Int.MAX_VALUE

internal fun nextServiceMileage(currentText: String, intervalText: String, allowZero: Boolean = false): Int? {
    val current = currentText.toIntOrNull()?.takeIf { it >= 0 && it < NO_SERVICE_MILEAGE } ?: return null
    if (intervalText.isBlank()) return NO_SERVICE_MILEAGE
    val interval = intervalText.toLongOrNull()?.takeIf { it > 0 || allowZero && it == 0L } ?: return null
    if (interval >= NO_SERVICE_MILEAGE.toLong() - current) return null
    return (current.toLong() + interval).toInt()
}

internal fun serviceTypeForVehicle(type: String, current: String, editingOriginal: Boolean): String =
    if (current in serviceTypesFor(type) || editingOriginal) current else OIL_SERVICE

/** Preserve existing hidden and unrecognized entries, but never persist newly selected parts for another vehicle type. */
internal fun servicePartsForSave(states: Map<String, String>, original: String, visibleParts: List<String>): String {
    val allowed = visibleParts.toSet()
    val visible = visibleParts.mapNotNull { part -> states[part]?.takeIf { it.isNotBlank() }?.let { "$part: $it" } }
    val preserved = original.split('؛').map { it.trim() }.filter { entry ->
        entry.isNotEmpty() && (':' !in entry || entry.substringBefore(':').trim() !in allowed)
    }
    return (visible + preserved).joinToString("؛ ")
}
