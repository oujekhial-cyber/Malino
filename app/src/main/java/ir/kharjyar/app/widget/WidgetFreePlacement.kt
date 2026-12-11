package ir.kharjyar.app.widget

import kotlin.math.abs

/** Physical coordinates from the left/top, independent of the app's RTL direction. */
enum class FreeWidgetPart(val label: String) {
    CLOCK("ساعت"), DATES("تاریخ‌ها"), WEATHER("هوا"), TITLE("خرج‌یار"),
    VALUES("ردیف اول"), VALUE2("ردیف دوم"), VALUE3("ردیف سوم"), REFRESH("بروزرسانی")
}
data class FreePoint(val x: Float, val y: Float)
data class FreeSize(val width: Float, val height: Float)

data class FreeWidgetPlacement(val points: Map<FreeWidgetPart, FreePoint>) {
    /** Check the *measured* bounds, not a large, predefined grid cell. */
    fun move(part: FreeWidgetPart, x: Float, y: Float, sizes: Map<FreeWidgetPart, FreeSize>): FreeWidgetPlacement {
        val size = sizes[part] ?: return this
        if (!x.isFinite() || !y.isFinite() || !validSize(size)) return this
        val candidate = FreePoint(x.coerceIn(0f, 1f - size.width), y.coerceIn(0f, 1f - size.height))
        if (sizes.any { (other, otherSize) ->
                other != part && points[other]?.let { overlaps(candidate, size, it, otherSize) } == true
            }) return this
        return copy(points = points + (part to candidate))
    }

    /** Reflow only when content/widget size makes saved positions invalid. Never overlap. */
    fun fit(sizes: Map<FreeWidgetPart, FreeSize>): FreeWidgetPlacement? {
        if (sizes.values.any { !validSize(it) }) return null
        fun attempt(order: List<FreeWidgetPart>): FreeWidgetPlacement? {
            val placed = mutableMapOf<FreeWidgetPart, FreePoint>()
            for (part in order) {
                val size = sizes.getValue(part)
                val saved = points[part] ?: default.points.getValue(part)
                val target = FreePoint(saved.x.coerceIn(0f, 1f - size.width), saved.y.coerceIn(0f, 1f - size.height))
                val xs = mutableSetOf(target.x, 0f, 1f - size.width)
                val ys = mutableSetOf(target.y, 0f, 1f - size.height)
                placed.forEach { (other, p) ->
                    val otherSize = sizes.getValue(other)
                    xs.add((p.x + otherSize.width).coerceIn(0f, 1f - size.width))
                    xs.add((p.x - size.width).coerceIn(0f, 1f - size.width))
                    ys.add((p.y + otherSize.height).coerceIn(0f, 1f - size.height))
                    ys.add((p.y - size.height).coerceIn(0f, 1f - size.height))
                }
                val candidate = xs.flatMap { x -> ys.map { y -> FreePoint(x, y) } }
                    .filter { candidate -> placed.none { (other, p) -> overlaps(candidate, size, p, sizes.getValue(other)) } }
                    .minByOrNull { p -> abs(p.x - target.x) + abs(p.y - target.y) } ?: return null
                placed[part] = candidate
            }
            return copy(points = points + placed)
        }
        val active = FreeWidgetPart.entries.filter { it in sizes }
        // Prefer preserving the existing positions; retry largest-first when the first packing fails.
        return attempt(active) ?: attempt(active.sortedByDescending { sizes.getValue(it).width * sizes.getValue(it).height })
    }

    fun encode(): String = FreeWidgetPart.entries.joinToString(";") { part ->
        val p = points.getValue(part); "${part.name},${p.x},${p.y}"
    }
    companion object {
        val default = FreeWidgetPlacement(mapOf(
            FreeWidgetPart.CLOCK to FreePoint(.02f, .02f), FreeWidgetPart.DATES to FreePoint(.02f, .42f),
            FreeWidgetPart.WEATHER to FreePoint(.02f, .68f), FreeWidgetPart.TITLE to FreePoint(.70f, .04f),
            FreeWidgetPart.VALUES to FreePoint(.43f, .32f), FreeWidgetPart.VALUE2 to FreePoint(.43f, .55f),
            FreeWidgetPart.VALUE3 to FreePoint(.43f, .78f), FreeWidgetPart.REFRESH to FreePoint(.91f, .04f)
        ))
        fun decode(raw: String?): FreeWidgetPlacement? = runCatching {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split(';').map { item ->
                val fields = item.split(','); require(fields.size == 3)
                FreeWidgetPart.valueOf(fields[0]) to FreePoint(fields[1].toFloat(), fields[2].toFloat())
            }
            require(parts.map { it.first }.toSet().size == parts.size)
            val originalParts = setOf(FreeWidgetPart.CLOCK, FreeWidgetPart.DATES, FreeWidgetPart.WEATHER,
                FreeWidgetPart.TITLE, FreeWidgetPart.VALUES, FreeWidgetPart.REFRESH)
            require(parts.map { it.first }.containsAll(originalParts))
            parts.forEach { (_, p) -> require(p.x.isFinite() && p.y.isFinite() && p.x in 0f..1f && p.y in 0f..1f) }
            val map = parts.toMap().toMutableMap()
            // Legacy single values group: keep its origin for row one and seed other rows nearby.
            val values = map.getValue(FreeWidgetPart.VALUES)
            if (FreeWidgetPart.VALUE2 !in map) map[FreeWidgetPart.VALUE2] = FreePoint(values.x, (values.y + .20f).coerceAtMost(1f))
            if (FreeWidgetPart.VALUE3 !in map) map[FreeWidgetPart.VALUE3] = FreePoint(values.x, (values.y + .40f).coerceAtMost(1f))
            FreeWidgetPlacement(map)
        }.getOrNull()
    }
}

private fun validSize(size: FreeSize) = size.width.isFinite() && size.height.isFinite() &&
    size.width > 0f && size.height > 0f && size.width <= 1f && size.height <= 1f
private fun overlaps(p: FreePoint, a: FreeSize, q: FreePoint, b: FreeSize): Boolean {
    // A tiny tolerance avoids floating-point false collisions at touching edges.
    val epsilon = .00001f
    return p.x + epsilon < q.x + b.width && p.x + a.width > q.x + epsilon &&
        p.y + epsilon < q.y + b.height && p.y + a.height > q.y + epsilon
}
