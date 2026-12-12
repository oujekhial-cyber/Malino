package ir.kharjyar.app

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class VoskIntegrationGuardTest {
    @Test fun offlineEngineIsExplicitAndKeepsSystemChoice() {
        val ui = File("src/main/java/ir/kharjyar/app/ui/components/VoiceCaptureDialog.kt").readText()
        val engine = File("src/main/java/ir/kharjyar/app/ui/components/VoskVoiceSession.kt").readText()
        assertTrue(ui.contains("Vosk آفلاین"))
        assertTrue(ui.contains("موتور گوشی"))
        assertTrue(ui.contains("var engine by remember { mutableStateOf(startEngine) }"))
        assertTrue(ui.contains("VoiceEngine.SYSTEM -> SystemVoiceCaptureDialog"))
        assertTrue(ui.contains("VoiceEngine.VOSK -> VoskCaptureDialog"))
        assertTrue(ui.contains("موتور فعال: Vosk آفلاین"))
        assertTrue(ui.contains("موتور فعال: موتور گوشی"))
        assertTrue(engine.contains("if (active.get()) action()"))
        assertTrue(engine.contains("recorder?.stop()"))
        assertTrue(engine.contains("target.canonicalPath.startsWith"))
        assertFalse(engine.contains("java.net"))
        assertTrue(engine.contains("decoder.partialResult"))
    }
    @Test fun modelIsVerifiedBeforePackaging() {
        val build = File("build.gradle.kts").readText()
        assertTrue(build.contains("verifyVoskModel"))
        assertTrue(build.contains("977cb5faa538f3a835ccfd35f5f6d8284b5c450b89c700b9bd4736b66536ad46"))
        assertTrue(File("src/main/assets/licenses/vosk-apache-2.0.txt").exists())
    }
}
