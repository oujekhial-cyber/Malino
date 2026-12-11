package ir.kharjyar.app

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferCounterpartGuardTest {
    @Test fun explicitChoicesAreWiredToAnAtomicRepositoryPath() {
        val picker=File("src/main/java/ir/kharjyar/app/ui/screens/TxForm.kt").readText()
        val edit=File("src/main/java/ir/kharjyar/app/ui/screens/TransactionEditScreen.kt").readText()
        val manual=File("src/main/java/ir/kharjyar/app/ui/screens/ManualEntryScreen.kt").readText()
        val repository=File("src/main/java/ir/kharjyar/app/data/Repository.kt").readText()
        listOf("ثبت خودکار تراکنش مقابل", "قبلاً ثبت شده؛ انتخاب تراکنش", "بعداً خودم ثبت می‌کنم").forEach { assertTrue(picker.contains(it)) }
        assertTrue(edit.contains("TransferCounterpartPicker("))
        assertTrue(edit.contains("existingCounterpartId = counterpartTx.takeIf"))
        assertTrue(manual.contains("TransferCounterpartPicker("))
        assertTrue(manual.contains("addManualTransferWithCounterpart("))
        assertTrue(repository.contains("suspend fun addManualTransferWithCounterpart("))
        assertTrue(repository.contains("txDao.findDuplicate(otherId, amountRial, opposite"))
        assertTrue(repository.contains("txDao.update(linked.copy(nature = TxNature.TRANSFER"))
    }
}
