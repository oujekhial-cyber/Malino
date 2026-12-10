package ir.kharjyar.app

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransientBackupWidgetMessagesTest {
    @Test fun backupAndWidgetFeedbackUseTransientDashboardGlassHost() {
        val backup = File("src/main/java/ir/kharjyar/app/ui/screens/BackupScreen.kt").readText()
        val widget = File("src/main/java/ir/kharjyar/app/ui/screens/WidgetSettingsScreen.kt").readText()
        assertTrue(backup.contains("GlassSnackbarHost(snackbar"))
        assertTrue(backup.contains("snackbar.showSnackbar(shown, duration = SnackbarDuration.Short)"))
        assertTrue(backup.contains("if (message == shown) message = null"))
        assertFalse(backup.contains("message?.let {"))
        assertTrue(widget.contains("GlassSnackbarHost(layoutSnackbar"))
        assertTrue(widget.contains("layoutSnackbar.showSnackbar(shown, duration=SnackbarDuration.Short)"))
        assertTrue(widget.contains("if(layoutMessage==shown) layoutMessage=null"))
        assertFalse(widget.contains("layoutMessage?.let"))
        assertTrue(widget.contains("چیدمان ذخیره شد؛ بروزرسانی ویجت انجام نشد."))
        assertTrue(backup.contains("بازیابی انجام نشد؛ اطلاعات موجود بدون تغییر باقی ماند."))
    }
}
