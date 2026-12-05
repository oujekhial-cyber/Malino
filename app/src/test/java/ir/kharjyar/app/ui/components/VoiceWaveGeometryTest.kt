package ir.kharjyar.app.ui.components

import org.junit.Assert.*
import org.junit.Test

class VoiceWaveGeometryTest {
 @Test fun waveIsBoundedAndFadesAtBothEdges() {
  for (level in listOf(0f, .5f, 1f)) for (phase in listOf(0f, 1f, 5f)) for (layer in 0..4) {
   assertEquals(0f, voiceWaveOffset(0f, phase, layer, level), 0.00001f)
   assertEquals(0f, voiceWaveOffset(1f, phase, layer, level), 0.00001f)
   for (i in 0..100) assertTrue(kotlin.math.abs(voiceWaveOffset(i / 100f, phase, layer, level)) <= voiceWaveAmplitude(level) + .00001f)
  }
 }
 @Test fun loudnessChangesAmplitudeAndBadInputsRemainSafe() {
  assertTrue(voiceWaveAmplitude(1f) > voiceWaveAmplitude(0f) * 3f)
  assertEquals(voiceWaveAmplitude(1f), voiceWaveAmplitude(99f), .00001f)
  assertEquals(voiceWaveAmplitude(0f), voiceWaveAmplitude(Float.NaN), .00001f)
  assertTrue(voiceWaveOffset(Float.NaN, Float.POSITIVE_INFINITY, 0, Float.NaN).isFinite())
 }
 @Test fun phaseLoopsSmoothly() {
  assertEquals(voiceWaveOffset(.37f, 0f, 2, .6f), voiceWaveOffset(.37f, (2 * kotlin.math.PI).toFloat(), 2, .6f), .00001f)
 }
}
