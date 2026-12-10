package ir.kharjyar.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** A transparent field of illuminated, rounded cylinders reacting to speech RMS. */
@Composable
internal fun NeonVoiceWave(level: Float, phase: Float, modifier: Modifier = Modifier) {
    val target = level.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val smoothLevel by animateFloatAsState(targetValue = target, animationSpec = tween(140), label = "voice-level")
    Canvas(modifier.fillMaxWidth().height(145.dp).testTag("voice-neon-wave")) {
        val w = size.width
        val h = size.height
        val centerY = h * .5f
        val count = 55
        val spacing = w / (count + 1)
        val radius = (spacing * .36f).coerceAtLeast(1.dp.toPx())
        val cycle = phase.takeIf { it.isFinite() } ?: 0f
        // No background or solid panel: only a thin luminous spine and the bars are drawn.
        drawLine(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFD72598).copy(alpha = .36f), Color(0xFF7545C7).copy(alpha = .35f), Color.Transparent)),
            start = Offset(0f, centerY), end = Offset(w, centerY), strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round
        )
        // Rear row is smaller and offset, giving depth without a bitmap or opaque backdrop.
        for (layer in 1 downTo 0) {
            for (i in 0 until count) {
                val x = (i + 1f) / (count + 1f)
                val depth = if (layer == 1) .68f else 1f
                val width = radius * 2f * depth
                val height = (h * voiceBarHeight(x, cycle, smoothLevel, layer) * depth).coerceAtLeast(width)
                val left = w * x - width / 2f + if (layer == 1) spacing * .32f else 0f
                val top = centerY - height / 2f - if (layer == 1) 2.dp.toPx() else 0f
                val corner = CornerRadius(width / 2f, width / 2f)
                val shift = ((x - .36f) / .64f).coerceIn(0f, 1f)
                val body = lerp(Color(0xFFEF2A99), Color(0xFF754EE2), shift)
                val shadow = lerp(Color(0xFF711357), Color(0xFF332176), shift)
                val highlight = lerp(Color(0xFFFFB9E9), Color(0xFFDAC8FF), shift)
                // Displaced translucent shadow, dark rim, colored cylinder and narrow highlight.
                drawRoundRect(color = shadow.copy(alpha = if (layer == 1) .20f else .30f),
                    topLeft = Offset(left + width * .28f, top + 2.dp.toPx()), size = Size(width, height), cornerRadius = corner)
                drawRoundRect(brush = Brush.horizontalGradient(
                    0f to shadow, .24f to body, .56f to body, 1f to shadow,
                    startX = left, endX = left + width),
                    topLeft = Offset(left, top), size = Size(width, height), cornerRadius = corner,
                    alpha = if (layer == 1) .72f else 1f)
                drawRoundRect(brush = Brush.verticalGradient(
                    listOf(highlight.copy(alpha = .9f), highlight.copy(alpha = .22f), Color.Transparent),
                    startY = top, endY = top + height),
                    topLeft = Offset(left + width * .18f, top + width * .16f),
                    size = Size((width * .22f).coerceAtLeast(.6f), (height - width * .32f).coerceAtLeast(.6f)),
                    cornerRadius = CornerRadius(width * .12f), alpha = if (layer == 1) .55f else .9f)
            }
        }
    }
}
