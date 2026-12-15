package ir.kharjyar.app

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TransferCategoryPolicyGuardTest {
    private val db = File("src/main/java/ir/kharjyar/app/data/db/KharjYarDatabase.kt").readText()
    @Test fun defaultsApplyToBothTransferDirectionsWithoutChangingExistingCategories() {
        assertTrue(db.contains("Triple(\"انتقال به حساب دیگر\", 0xFFE53935, CategoryKind.EXPENSE)"))
        assertTrue(db.contains("Triple(\"انتقال از حساب دیگر\", 0xFF2E7D32, CategoryKind.INCOME)"))
        assertTrue(db.contains("INSERT OR IGNORE INTO categories"))
        assertTrue(db.contains("transfer_category_insert"))
        assertTrue(db.contains("transfer_category_update"))
        assertTrue(db.contains("transfer_category_revert"))
        assertTrue(db.contains("AND categoryId IS NULL"))
        assertTrue(db.contains("NEW.categoryId IS NULL"))
        val backup = File("src/main/java/ir/kharjyar/app/core/backup/BackupManager.kt").readText()
        assertTrue(backup.indexOf("payload.categories.forEach") < backup.indexOf("Older backups predate"))
        assertTrue(backup.indexOf("Older backups predate") < backup.indexOf("payload.transactions.forEach { repo.txDao.insert"))
    }
    @Test fun transferBadgeDistinguishesBothDirections() {
        val ui = File("src/main/java/ir/kharjyar/app/ui/components/Common.kt").readText()
        assertTrue(ui.contains("\"انتقال ورودی\", LocalAppSkin.current.incomeColor"))
        assertTrue(ui.contains("\"انتقال خروجی\", LocalAppSkin.current.expenseColor"))
    }
}
