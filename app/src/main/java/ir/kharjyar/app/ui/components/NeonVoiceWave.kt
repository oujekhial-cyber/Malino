package ir.kharjyar.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import ir.kharjyar.app.ui.theme.LocalAppSkin
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/** Animated ribbons respond to the recognizer's RMS level; no audio is recorded here. */
@Composable
internal fun NeonVoiceWave(level: Float, phase: Float, modifier: Modifier = Modifier) {
    val skin = LocalAppSkin.current
    val panelColor = MaterialTheme.colorScheme.surfaceVariant
    val target = level.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val smoothLevel by animateFloatAsState(targetValue = target, animationSpec = tween(140), label = "voice-level")
    Canvas(modifier.fillMaxWidth().height(145.dp).background(panelColor.copy(alpha = .65f), RoundedCornerShape(18.dp)).testTag("voice-neon-wave")) {
        val w = size.width
        val h = size.height
        val centerY = h * .5f
        val gradient = Brush.horizontalGradient(listOf(skin.heroGradient.first(), skin.accent, skin.heroGradient.last(), skin.accent), endX = w)
        val bright = Brush.horizontalGradient(listOf(Color.Transparent, skin.accent, skin.onBackdrop, skin.accent, Color.Transparent), endX = w)

        // Soft radial glows behind the translucent ribbons.
        drawCircle(brush = Brush.radialGradient(listOf(skin.accent.copy(alpha = .25f), Color.Transparent), center = Offset(w * .31f, centerY), radius = w * .32f), radius = w * .32f, center = Offset(w * .31f, centerY))
        drawCircle(brush = Brush.radialGradient(listOf(skin.heroGradient.last().copy(alpha = .25f), Color.Transparent), center = Offset(w * .7f, centerY), radius = w * .30f), radius = w * .30f, center = Offset(w * .7f, centerY))

        val steps = 64
        for (layer in 4 downTo 0) {
            val center = FloatArray(steps + 1) { i ->
                centerY + h * voiceWaveOffset(i.toFloat() / steps, phase, layer, smoothLevel)
            }
            val edge = Path().apply {
                moveTo(0f, center[0])
                for (i in 1..steps) lineTo(w * i / steps, center[i])
            }
            val ribbon = Path().apply {
                moveTo(0f, center[0])
                for (i in 1..steps) {
                    val x = i.toFloat() / steps
                    val thickness = h * voiceWaveEnvelope(x) * (.014f + .027f * smoothLevel) * (1f + layer * .12f)
                    lineTo(w * x, center[i] - thickness)
                }
                for (i in steps downTo 0) {
                    val x = i.toFloat() / steps
                    val thickness = h * voiceWaveEnvelope(x) * (.014f + .027f * smoothLevel) * (1f + layer * .12f)
                    lineTo(w * x, center[i] + thickness)
                }
                close()
            }
            drawPath(ribbon, brush = gradient, alpha = if (layer == 0) .43f else .16f)
            drawPath(edge, brush = gradient, alpha = .08f, style = Stroke(width = 12.dp.toPx()))
            drawPath(edge, brush = gradient, alpha = .23f, style = Stroke(width = 4.dp.toPx()))
            drawPath(edge, brush = bright, alpha = if (layer == 0) .92f else .35f, style = Stroke(width = if (layer == 0) 1.8.dp.toPx() else .9.dp.toPx()))
        }
        // A few subtle points of light retain the atmosphere of the reference image.
        listOf(.13f to .29f, .26f to .73f, .48f to .24f, .76f to .29f, .88f to .69f).forEachIndexed { i, (x, y) ->
            val color = if (i < 3) skin.accent else skin.heroGradient.last()
            val point = Offset(w * x, h * y)
            drawCircle(brush = Brush.radialGradient(listOf(color.copy(alpha = .42f), Color.Transparent), center = point, radius = 8.dp.toPx()), radius = 8.dp.toPx(), center = point)
            drawCircle(color = color.copy(alpha = .8f), radius = 1.1.dp.toPx(), center = point)
        }
    }
}
