package ir.kharjyar.app.widget

/** Physical (left-to-right) fractions of the widget, independent of locale and launcher size. */
enum class FreeWidgetPart(val label: String, val width: Float, val height: Float) {
    CLOCK("ساعت", .38f, .36f), DATES("تاریخ‌ها", .38f, .22f), WEATHER("هوا", .38f, .35f),
    TITLE("خرج‌یار", .44f, .23f), VALUES("مبالغ", .55f, .63f), REFRESH("بروزرسانی", .10f, .23f)
}
data class FreePoint(val x: Float, val y: Float)

data class FreeWidgetPlacement(val points: Map<FreeWidgetPart, FreePoint>) {
    fun move(part: FreeWidgetPart, x: Float, y: Float): FreeWidgetPlacement {
        if (!x.isFinite() || !y.isFinite()) return this
        val candidate = FreePoint(x.coerceIn(0f, 1f - part.width), y.coerceIn(0f, 1f - part.height))
        if (points.any { (other, p) -> other != part && overlaps(part, candidate, other, p) }) return this
        return copy(points = points + (part to candidate))
    }
    fun encode(): String = FreeWidgetPart.entries.joinToString(";") { part ->
        val p = points.getValue(part); "${part.name},${p.x},${p.y}"
    }
    companion object {
        val default = FreeWidgetPlacement(mapOf(
            FreeWidgetPart.CLOCK to FreePoint(.02f, .01f), FreeWidgetPart.DATES to FreePoint(.02f, .39f),
            FreeWidgetPart.WEATHER to FreePoint(.02f, .63f), FreeWidgetPart.TITLE to FreePoint(.43f, .04f),
            FreeWidgetPart.VALUES to FreePoint(.43f, .32f), FreeWidgetPart.REFRESH to FreePoint(.88f, .04f)
        ))
        fun decode(raw: String?): FreeWidgetPlacement? = runCatching {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split(';').map { item ->
                val fields = item.split(','); require(fields.size == 3)
                FreeWidgetPart.valueOf(fields[0]) to FreePoint(fields[1].toFloat(), fields[2].toFloat())
            }
            require(parts.size == FreeWidgetPart.entries.size && parts.map { it.first }.toSet().size == parts.size)
            val map = parts.toMap()
            parts.forEach { (part, p) ->
                require(p.x.isFinite() && p.y.isFinite() && p.x >= 0f && p.y >= 0f && p.x + part.width <= 1.00001f && p.y + part.height <= 1.00001f)
                require(parts.none { (other, q) -> other != part && overlaps(part, p, other, q) })
            }
            FreeWidgetPlacement(map)
        }.getOrNull()
    }
}

private fun overlaps(a: FreeWidgetPart, p: FreePoint, b: FreeWidgetPart, q: FreePoint): Boolean =
    p.x < q.x + b.width && p.x + a.width > q.x && p.y < q.y + b.height && p.y + a.height > q.y
