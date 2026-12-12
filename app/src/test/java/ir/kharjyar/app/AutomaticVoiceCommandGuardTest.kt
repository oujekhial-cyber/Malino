package ir.kharjyar.app

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class AutomaticVoiceCommandGuardTest {
    private val quick = File("src/main/java/ir/kharjyar/app/ui/screens/QuickAddScreen.kt").readText()
    private val voice = File("src/main/java/ir/kharjyar/app/ui/components/VoiceCaptureDialog.kt").readText()
    private val home = File("src/main/java/ir/kharjyar/app/ui/screens/DashboardScreen.kt").readText()
    private val editor = File("src/main/java/ir/kharjyar/app/ui/screens/TransactionEditScreen.kt").readText()

    @Test fun `home and command center start Vosk while engine remains selectable`() {
        assertTrue(voice.contains("var engine by remember { mutableStateOf(startEngine) }"))
        assertTrue(voice.contains("onSwitchEngine = { engine = \"system\" }"))
        assertTrue(voice.contains("onSwitchEngine = { engine = \"vosk\" }"))
        assertTrue(voice.contains("LaunchedEffect(granted) { if (granted) session.start() }"))
        assertTrue(home.contains("startEngine = \"vosk\""))
        assertTrue(quick.contains("startEngine = if (selectedVoiceEngine == VoiceEngine.SYSTEM)"))
        assertTrue(quick.contains("selectedVoiceEngine = viewModel.settingsRepo.current().commandVoiceEngine"))
        assertTrue(quick.contains("showVoice = true"))
        assertFalse(editor.contains("startEngine = \"vosk\""))
        assertTrue(voice.contains("if (engine == null)"))
    }
    @Test fun `home settings execute directly but command center retains its confirmation flow`() {
        assertFalse(quick.contains("HomeVoiceSettingsPolicy.parse(input)"))
        assertTrue(quick.contains("SettingsCommandParser.parse(input)?.let { handleSettingsCommand(it,false);return }"))
        assertTrue(quick.contains("if (ready) persistCompletedTransaction(p)"))
        assertEquals(2, Regex("persistCompletedTransaction\\(p").findAll(quick).count())
        assertTrue(quick.contains("draftReview = FinancialDraftReview.Feature"))
        assertTrue(home.contains("HomeVoiceSettingsPolicy.parse(spoken)"))
    }
    @Test fun `specific unrecognized message is limited to the home shortcut`() {
        assertTrue(home.contains("منظورت را متوجه نشدم، دوباره بفرمایید"))
        assertFalse(quick.contains("منظورت را متوجه نشدم، دوباره بفرمایید"))
        assertFalse(File("src/main/java/ir/kharjyar/app/ui/components/VoskVoiceSession.kt").readText().contains("منظورت را متوجه نشدم، دوباره بفرمایید"))
    }
}
