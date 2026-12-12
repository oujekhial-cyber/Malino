package ir.kharjyar.app

import ir.kharjyar.app.data.prefs.AppSettings
import ir.kharjyar.app.data.prefs.VoiceEngine
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class CommandVoiceEnginePreferenceTest {
    private val settings = File("src/main/java/ir/kharjyar/app/data/prefs/SettingsRepository.kt").readText()
    private val quick = File("src/main/java/ir/kharjyar/app/ui/screens/QuickAddScreen.kt").readText()
    private val home = File("src/main/java/ir/kharjyar/app/ui/screens/DashboardScreen.kt").readText()

    @Test fun `default is offline Vosk and both options are supported`() {
        assertEquals(VoiceEngine.VOSK, AppSettings().commandVoiceEngine)
        assertEquals(setOf(VoiceEngine.VOSK, VoiceEngine.SYSTEM), VoiceEngine.entries.toSet())
        assertTrue(quick.contains("VoiceEngine.VOSK to \"Vosk آفلاین\""))
        assertTrue(quick.contains("VoiceEngine.SYSTEM to \"موتور گوشی\""))
        assertTrue(quick.contains("selectableGroup()"))
        assertTrue(quick.contains("role=Role.RadioButton"))
    }
    @Test fun `preference is saved restored and loaded before automatic listening`() {
        assertTrue(settings.contains("stringPreferencesKey(\"command_voice_engine_v2\")"))
        assertTrue(settings.contains("enumOf(p[Keys.COMMAND_VOICE_ENGINE], VoiceEngine.VOSK)"))
        assertTrue(settings.contains("setCommandVoiceEngine(v: VoiceEngine)"))
        assertTrue(settings.contains("\"command_voice_engine\" to s.commandVoiceEngine.name"))
        assertTrue(settings.contains("enum(\"command_voice_engine\",Keys.COMMAND_VOICE_ENGINE"))
        val automaticStart = quick.substringAfter("LaunchedEffect(Unit) {").substringBefore("fun startVoice()")
        assertTrue(automaticStart.indexOf("viewModel.settingsRepo.current().commandVoiceEngine") >= 0)
        assertTrue(automaticStart.indexOf("viewModel.settingsRepo.current().commandVoiceEngine") < automaticStart.indexOf("showVoice = true"))
        assertTrue(quick.contains("viewModel.settingsRepo.setCommandVoiceEngine(engine)"))
        assertTrue(quick.contains("startEngine = selectedVoiceEngine"))
        assertTrue(home.contains("startEngine = VoiceEngine.VOSK"))
    }
}
