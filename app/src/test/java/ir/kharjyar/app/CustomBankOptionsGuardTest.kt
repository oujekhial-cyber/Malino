package ir.kharjyar.app

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomBankOptionsGuardTest {
    @Test fun customBankCanBeAddedAndLegacyOtherKeepsItsValueWithoutCard() {
        val account = File("src/main/java/ir/kharjyar/app/ui/screens/AccountEditScreen.kt").readText()
        val logo = File("src/main/java/ir/kharjyar/app/ui/components/BankLogo.kt").readText()
        val backup = File("src/main/java/ir/kharjyar/app/core/backup/BackupManager.kt").readText()
        assertTrue(account.contains("افزودن بانک یا قرض‌الحسنه جدید"))
        assertTrue(account.contains("ActivityResultContracts.GetContent()"))
        assertTrue(account.contains("options = bankNames + customBanks"))
        assertTrue(account.contains("CustomBanks.add(context, name, logo)"))
        assertTrue(account.contains("if (bankAccountKind != \"OTHER\") Card("))
        assertTrue(logo.contains("CustomBanks.logo(context, bankName)"))
        assertTrue(backup.contains("CustomBanks.export(appContext)"))
        assertTrue(backup.contains("CustomBanks.restore(appContext, it)"))
        assertTrue(backup.contains("CustomBanks.mergeJson("))
    }
}
