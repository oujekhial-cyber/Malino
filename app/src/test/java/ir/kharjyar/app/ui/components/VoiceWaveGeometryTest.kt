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
 @Test fun sculptedBarsReactToSoundAreBoundedAndLoopSmoothly() {
  for (x in 0..100) for (layer in 0..1) {
   val position = x / 100f
   val quiet = voiceBarHeight(position, 0f, 0f, layer)
   val loud = voiceBarHeight(position, 0f, 1f, layer)
   assertTrue(quiet.isFinite() && loud >= quiet && loud <= .78f)
   assertEquals(loud, voiceBarHeight(position, (2 * kotlin.math.PI).toFloat(), 1f, layer), .00001f)
  }
  assertTrue(voiceBarHeight(.5f, 0f, 1f, 0) > voiceBarHeight(.5f, 0f, 0f, 0) * 2f)
  assertTrue(voiceBarHeight(Float.NaN, Float.NaN, Float.NaN, 0).isFinite())
 }
 @Test fun visualSensitivityIsHigherForQuietSoundsAndHandlesBadValues() {
  assertEquals(0f, voiceVisualLevel(-8f), .0001f)
  assertTrue(voiceVisualLevel(-1f) > ((-1f + 2f) / 12f))
  assertTrue(voiceVisualLevel(1f) > voiceVisualLevel(-1f))
  assertEquals(1f, voiceVisualLevel(100f), .0001f)
  assertEquals(0f, voiceVisualLevel(Float.NaN), .0001f)
 }
 @Test fun neonFilamentsRespondSmoothlyAndStayFinite() {
  for (i in 0..100) for (layer in 0..3) {
   val x=i/100f
   val y=neonFilament(x,0f,.7f,layer)
   assertTrue(y.isFinite() && kotlin.math.abs(y) <= .36f)
   assertEquals(y,neonFilament(x,(2*kotlin.math.PI).toFloat(),.7f,layer),.00001f)
  }
  assertEquals(0f,neonFilament(0f,1f,1f,0),.00001f)
  assertEquals(0f,neonFilament(1f,1f,1f,0),.00001f)
  assertTrue(neonFilament(Float.NaN,Float.NaN,Float.NaN,0).isFinite())
 }
}
