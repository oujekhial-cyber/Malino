package ir.kharjyar.app

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class SmsHistoryBalanceSafetyGuardTest {
    @Test fun `history scan never invents fees and only stores matched newer balance snapshots`() {
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/SmsHistoryImportScreen.kt").readText()
        val scanning = screen.substringAfter("suspend fun read()").substringBefore("fun load()")
        assertFalse(scanning.contains("txDao.insert"))
        assertFalse(scanning.contains("کارمزد بانکی خودکار"))
        assertTrue(scanning.contains("BalanceSmsAccountResolver.resolve"))
        assertTrue(scanning.contains("saveBalanceSnapshotIfNewer"))
        val repo = File("src/main/java/ir/kharjyar/app/data/Repository.kt").readText()
        val save = repo.substringAfter("suspend fun saveBalanceSnapshotIfNewer").substringBefore("/** ثبت دستی")
        assertTrue(save.contains("sms.occurredAt >= previous.messageAt"))
        val settings = File("src/main/java/ir/kharjyar/app/ui/screens/SettingsScreen.kt").readText()
        assertTrue(settings.contains("کارمزد بانکی خودکار"))
        assertTrue(settings.contains("هیچ تراکنشی خودکار حذف نشده است"))
    }
}
