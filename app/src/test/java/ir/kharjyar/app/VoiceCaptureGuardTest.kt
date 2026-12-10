package ir.kharjyar.app

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class VoiceCaptureGuardTest {
 @Test fun voiceIsExplicitlyStoppedAndDoesNotRestartItself() {
  val voice = File("src/main/java/ir/kharjyar/app/ui/components/VoiceCaptureDialog.kt").readText()
  assertTrue(voice.contains("VOICE_SILENCE_TIMEOUT_MS = 5_000L"))
  assertTrue(voice.contains("handler.postDelayed(silenceTimeout, VOICE_SILENCE_TIMEOUT_MS)"))
  assertTrue(voice.contains("handler.removeCallbacks(silenceTimeout)"))
  assertTrue(voice.contains("engine?.cancel()"))
  assertTrue(voice.contains("engine?.destroy()"))
  assertTrue(voice.contains("Lifecycle.Event.ON_STOP"))
  assertTrue(voice.contains("if (!active) return"))
  assertTrue(voice.contains("onRmsChanged"))
  assertTrue(voice.contains("EXTRA_PARTIAL_RESULTS, true"))
  assertTrue(voice.contains("override fun onPartialResults"))
  assertTrue(voice.contains("if (!valid()) return"))
  assertTrue(voice.contains("partialText = partialText"))
  assertTrue(voice.contains("voice-partial-text"))
  assertTrue(voice.contains("onLevel(voiceVisualLevel(rmsdB))"))
  assertTrue(voice.contains("NeonVoiceWave(level = level, phase = phase)"))
  val wave = File("src/main/java/ir/kharjyar/app/ui/components/NeonVoiceWave.kt").readText()
  assertTrue(wave.contains("neonFilament") && wave.contains("animateFloatAsState"))
  assertFalse(wave.contains(".background("))
  assertTrue(wave.contains("Brush.horizontalGradient") && wave.contains("drawPath"))
  assertTrue(voice.contains("rememberInfiniteTransition"))
  assertTrue(voice.contains("voice-close"))
  assertTrue(voice.contains("سرویس گوشی و از طریق اینترنت"))
 }
}
