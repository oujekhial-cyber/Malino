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

/** Height of a single bar in the sculptural waveform; RMS controls height, not pitch. */
internal fun voiceBarHeight(position: Float, phase: Float, level: Float, layer: Int): Float {
    val x = position.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val p = phase.takeIf { it.isFinite() } ?: 0f
    val loudness = level.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val envelope = voiceWaveEnvelope(x)
    val variation = kotlin.math.abs(sin(x * 73f + layer * 2.7f)) * .48f +
        kotlin.math.abs(sin(x * 131f + layer * 1.3f)) * .30f + .22f
    val motion = .78f + .22f * sin(p + x * 12f + layer * 1.2f)
    return (.018f + envelope * variation * motion * (.07f + .64f * loudness)).coerceIn(.018f, .78f)
}

/** Display-only sensitivity curve; recognizer and silence detection are unchanged. */
internal fun voiceVisualLevel(rmsDb: Float): Float {
    if (!rmsDb.isFinite()) return 0f
    val normalized = ((rmsDb + 4f) / 12f).coerceIn(0f, 1f)
    return kotlin.math.sqrt(normalized)
}

/** Neon filament shape, with stable endpoints and a periodic animation. */
internal fun neonFilament(position: Float, phase: Float, level: Float, layer: Int): Float {
    val x = position.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val p = phase.takeIf { it.isFinite() } ?: 0f
    val loudness = level.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    val t = (2 * PI).toFloat()
    val wave = .68f * sin(t * 2f * x - p + layer * .9f) +
        .32f * sin(t * 3f * x + p + layer * .65f)
    return voiceWaveEnvelope(x) * (.018f + .34f * loudness) * wave
}
