package ir.kharjyar.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Transparent luminous filaments, animated by the recognizer's display-only RMS level. */
@Composable
internal fun NeonVoiceWave(level: Float, phase: Float, modifier: Modifier = Modifier) {
    val target = level.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val smoothLevel by animateFloatAsState(targetValue = target, animationSpec = tween(90), label = "voice-level")
    Canvas(modifier.fillMaxWidth().height(145.dp).testTag("voice-neon-wave")) {
        val w = size.width
        val h = size.height
        val center = h / 2f
        val cycle = phase.takeIf { it.isFinite() } ?: 0f
        val neon = Brush.horizontalGradient(
            listOf(Color.Transparent, Color(0xFF8A40EA), Color(0xFFEE299F), Color(0xFF744BEE), Color(0xFF00B7D4), Color.Transparent), endX = w)
        val bright = Brush.horizontalGradient(
            listOf(Color.Transparent, Color(0xFFD7A4FF), Color(0xFFFFC1E4), Color(0xFFE1C7FF), Color(0xFFB7F7FF), Color.Transparent), endX = w)
        // Draw no rectangle, image or opaque background: the dialog remains visible underneath.
        drawLine(neon, Offset(0f, center), Offset(w, center), strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round, alpha = .12f)
        val steps = 100
        for (layer in 3 downTo 0) {
            val path = Path().apply {
                for (i in 0..steps) {
                    val x = i.toFloat() / steps
                    val y = center + h * neonFilament(x, cycle, smoothLevel, layer)
                    if (i == 0) moveTo(0f, y) else lineTo(w * x, y)
                }
            }
            drawPath(path, brush = neon, alpha = if (layer == 0) .12f else .06f, style = Stroke(14.dp.toPx(), cap = StrokeCap.Round))
            drawPath(path, brush = neon, alpha = if (layer == 0) .40f else .20f, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
            drawPath(path, brush = neon, alpha = if (layer == 0) .95f else .52f, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            drawPath(path, brush = bright, alpha = if (layer == 0) .95f else .48f, style = Stroke(.75.dp.toPx(), cap = StrokeCap.Round))
        }
        // A few light glints sit on the leading filament and move with the sound, not the background.
        for (x in listOf(.28f, .50f, .73f)) {
            val point = Offset(w * x, center + h * neonFilament(x, cycle, smoothLevel, 0))
            val glowRadius = (3f + 3f * smoothLevel).dp.toPx()
            drawCircle(brush = Brush.radialGradient(listOf(Color(0xFFFFD8F2).copy(alpha = .45f), Color.Transparent), center = point, radius = glowRadius), radius = glowRadius, center = point)
            drawCircle(color = Color.White.copy(alpha = .72f), radius = .8.dp.toPx(), center = point)
        }
    }
}
