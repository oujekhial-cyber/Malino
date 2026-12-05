package ir.kharjyar.app.ui.components

import kotlin.math.PI
import kotlin.math.sin

/** Normalized waveform geometry; the speech API provides loudness (RMS), not pitch. */
internal fun voiceWaveEnvelope(position: Float): Float {
    val x = position.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val sine = sin(PI * x).toFloat()
    return sine * sine
}

internal fun voiceWaveAmplitude(level: Float): Float =
    0.035f + 0.14f * (level.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f)

/** The endpoints taper to zero; phase is a full 2π cycle to avoid loop jumps. */
internal fun voiceWaveOffset(position: Float, phase: Float, layer: Int, level: Float): Float {
    val x = position.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val p = phase.takeIf { it.isFinite() } ?: 0f
    val t = (2.0 * PI * x).toFloat()
    val wave = 0.78f * sin(t * 1.25f - p + layer * 0.54f) +
        0.22f * sin(t * 2.0f + p + layer * 0.38f)
    return voiceWaveEnvelope(x) * voiceWaveAmplitude(level) * wave
}
