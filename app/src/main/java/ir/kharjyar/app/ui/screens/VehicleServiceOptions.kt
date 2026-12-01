package ir.kharjyar.app.ui.screens

import ir.kharjyar.app.core.text.Digits

internal const val OIL_SERVICE = "تعویض روغن"
internal const val TIMING_BELT_SERVICE = "تعویض تسمه تایم"

private val carServiceParts = listOf("فیلتر روغن", "فیلتر اتاق", "فیلتر هوا", "صافی بنزین", "روغن هیدرولیک", "روغن ترمز", "روغن گیربکس")
private val motorcycleServiceParts = listOf("فیلتر روغن", "فیلتر هوا", "شمع", "زنجیر چرخ", "روغن ترمز")

internal fun isMotorcycleService(type: String): Boolean = "موتور" in Digits.normalizeForMatch(type)
internal fun servicePartsFor(type: String): List<String> = if (isMotorcycleService(type)) motorcycleServiceParts else carServiceParts
internal fun serviceTypesFor(type: String): List<String> =
    if (isMotorcycleService(type)) listOf(OIL_SERVICE) else listOf(OIL_SERVICE, TIMING_BELT_SERVICE)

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
