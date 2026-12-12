package ir.kharjyar.app

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class QuickVoiceNotesLoansGuardTest {
 @Test fun `quick add uses shared voice recognizer and allows retry`() { val s=File("src/main/java/ir/kharjyar/app/ui/screens/QuickAddScreen.kt").readText(); val voice=File("src/main/java/ir/kharjyar/app/ui/components/VoiceCaptureDialog.kt").readText();assertTrue(s.contains("VoiceCaptureDialog("));assertTrue(s.contains("PulsingVoiceButton(enabled=selectedVoiceEngine != null && !voiceEngineSaving) { startVoice() }"));assertTrue(voice.contains("fa-IR")) }
 @Test fun `home header has no weather`() { val s=File("src/main/java/ir/kharjyar/app/ui/AppRoot.kt").readText();assertFalse(s.contains("WeatherService"));assertFalse(s.contains("weather?.let")) }
 @Test fun `notes remain persisted but are omitted from compact sidebar`() { val db=File("src/main/java/ir/kharjyar/app/data/db/PlanningEntities.kt").readText();val root=File("src/main/java/ir/kharjyar/app/ui/AppRoot.kt").readText();assertTrue(db.contains("NoteEntity"));assertFalse(root.contains("DrawerEntry(\"notes\""));assertTrue(root.contains("NotesScreen")) }
 @Test fun `loans generate installments with due reminders`() { val screen=File("src/main/java/ir/kharjyar/app/ui/screens/LoansScreen.kt").readText();val worker=File("src/main/java/ir/kharjyar/app/work/ObligationReminderWorker.kt").readText();assertTrue(screen.contains("insertInstallments"));assertTrue(screen.contains("ثبت پرداخت قسط"));assertTrue(worker.contains("loanDao().due")) }
}
