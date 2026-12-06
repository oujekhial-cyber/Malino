package ir.kharjyar.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Insert
    suspend fun insert(account: AccountEntity): Long

    @Update
    suspend fun update(account: AccountEntity)

    @Query("SELECT * FROM accounts WHERE archived = 0 ORDER BY createdAt")
    fun observeActive(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY archived, createdAt")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun byId(id: Long): AccountEntity?

    @Query("SELECT * FROM accounts")
    suspend fun allOnce(): List<AccountEntity>

    @Query("SELECT COUNT(*) FROM transactions WHERE accountId = :accountId AND deletedAt IS NULL")
    suspend fun transactionCount(accountId: Long): Int

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert
    suspend fun insertSender(sender: AccountSenderEntity): Long

    @Query("SELECT * FROM account_senders WHERE accountId = :accountId")
    suspend fun sendersOf(accountId: Long): List<AccountSenderEntity>

    @Query("SELECT * FROM account_senders")
    suspend fun allSenders(): List<AccountSenderEntity>

    @Query("DELETE FROM account_senders WHERE id = :id")
    suspend fun deleteSender(id: Long)
}

@Dao
interface BlockedSenderDao {
    @Query("SELECT * FROM blocked_senders ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BlockedSenderEntity>>

    @Query("SELECT * FROM blocked_senders ORDER BY createdAt DESC")
    suspend fun allOnce(): List<BlockedSenderEntity>

    @Query("SELECT COUNT(*) > 0 FROM blocked_senders WHERE sender = :sender")
    suspend fun isBlocked(sender: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: BlockedSenderEntity): Long

    @Query("DELETE FROM blocked_senders WHERE sender = :sender")
    suspend fun unblock(sender: String)
}

@Dao interface SpamSmsDao {
    @Query("SELECT * FROM spam_sms ORDER BY receivedAt DESC") fun observeAll():Flow<List<SpamSmsEntity>>
    @Query("SELECT * FROM spam_sms ORDER BY receivedAt DESC") suspend fun allOnce():List<SpamSmsEntity>
    @Query("SELECT * FROM spam_sms WHERE id=:id") suspend fun byId(id:Long):SpamSmsEntity?
    @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun insert(v:SpamSmsEntity):Long
    @Query("DELETE FROM spam_sms WHERE id=:id") suspend fun delete(id:Long)
    @Query("DELETE FROM spam_sms WHERE sender=:sender") suspend fun deleteSenderMessages(sender:String)
}

@Dao
interface SmsDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(sms: SmsCandidateEntity): Long

    @Update
    suspend fun update(sms: SmsCandidateEntity)

    @Query("SELECT * FROM sms_candidates WHERE id = :id")
    suspend fun byId(id: Long): SmsCandidateEntity?

    @Query("SELECT * FROM sms_candidates WHERE fingerprint=:fingerprint LIMIT 1")
    suspend fun byFingerprint(fingerprint:String):SmsCandidateEntity?

    @Query("SELECT * FROM sms_candidates WHERE status IN (:statuses) ORDER BY receivedAt DESC")
    fun observeByStatus(statuses: List<Int>): Flow<List<SmsCandidateEntity>>

    @Query("SELECT COUNT(*) FROM sms_candidates WHERE status IN (:statuses)")
    fun observeCountByStatus(statuses: List<Int>): Flow<Int>

    @Query("SELECT * FROM sms_candidates WHERE status IN (:statuses) ORDER BY receivedAt DESC")
    suspend fun listByStatus(statuses: List<Int>): List<SmsCandidateEntity>

    @Query("DELETE FROM sms_candidates WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM sms_candidates")
    suspend fun allOnce(): List<SmsCandidateEntity>
}

@Dao
interface TemplateDao {
    @Insert
    suspend fun insert(template: SmsTemplateEntity): Long

    @Update
    suspend fun update(template: SmsTemplateEntity)

    @Query("SELECT * FROM sms_templates ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SmsTemplateEntity>>

    @Query("SELECT * FROM sms_templates WHERE enabled = 1 AND sender = :sender")
    suspend fun enabledForSender(sender: String): List<SmsTemplateEntity>

    @Query("SELECT * FROM sms_templates WHERE enabled = 1")
    suspend fun allEnabled(): List<SmsTemplateEntity>

    @Query("SELECT * FROM sms_templates WHERE id = :id")
    suspend fun byId(id: Long): SmsTemplateEntity?

    @Query("DELETE FROM sms_templates WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM sms_templates")
    suspend fun allOnce(): List<SmsTemplateEntity>
}

/** ردیف تراکنش برای تشخیص پرداخت قبض: توضیح + دسته + متن پیامک منبع. */
data class BillPaymentRow(
    val amountRial: Long,
    val occurredAt: Long,
    val description: String,
    val counterparty: String,
    val categoryName: String?,
    val smsBody: String?
)

@Dao
interface TransactionDao {
    @Insert
    suspend fun insert(tx: TransactionEntity): Long

    @Update
    suspend fun update(tx: TransactionEntity)

    @Query("SELECT * FROM transactions WHERE id = :id AND deletedAt IS NULL")
    suspend fun byId(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun byIdIncludingTrash(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE smsId = :smsId AND deletedAt IS NULL LIMIT 1")
    suspend fun bySmsId(smsId: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE smsId = :smsId ORDER BY deletedAt IS NULL DESC, id DESC LIMIT 1")
    suspend fun bySmsIdIncludingTrash(smsId: Long): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE deletedAt IS NULL AND accountId=:accountId AND amountRial=:amount AND direction=:direction AND occurredAt BETWEEN :from AND :to AND (:ref = '' OR refNumber = '' OR refNumber = :ref) AND (:balance IS NULL OR balanceAfterRial IS NULL OR balanceAfterRial = :balance) ORDER BY ABS(occurredAt-:at) LIMIT 1")
    suspend fun findDuplicate(accountId:Long,amount:Long,direction:Int,at:Long,from:Long=at-120000,to:Long=at+120000,ref:String="",balance:Long?=null):TransactionEntity?

    @Query("SELECT * FROM transactions WHERE deletedAt IS NULL AND id != :excludeId AND status = 1 AND accountId=:accountId AND amountRial=:amount AND direction=:direction AND occurredAt BETWEEN :from AND :to AND (:ref = '' OR refNumber = '' OR refNumber = :ref) AND (:balance IS NULL OR balanceAfterRial IS NULL OR balanceAfterRial = :balance) ORDER BY ABS(occurredAt-:at) LIMIT 1")
    suspend fun findConfirmedDuplicateExcluding(excludeId:Long,accountId:Long,amount:Long,direction:Int,at:Long,from:Long=at-120000,to:Long=at+120000,ref:String="",balance:Long?=null):TransactionEntity?

    @Query("SELECT * FROM transactions WHERE deletedAt IS NULL ORDER BY occurredAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<TransactionEntity>>

    /** تراکنش‌های قطعیِ برداشت (بدون انتقال داخلی) برای تشخیص پرداخت قبض اشتراک‌ها. */
    @Query(
        """SELECT t.amountRial AS amountRial, t.occurredAt AS occurredAt, t.description AS description, t.counterparty AS counterparty, c.name AS categoryName, s.body AS smsBody
           FROM transactions t
           LEFT JOIN categories c ON c.id = t.categoryId
           LEFT JOIN sms_candidates s ON s.id = t.smsId
           WHERE t.deletedAt IS NULL AND t.status = 1 AND t.direction = 1 AND t.nature != 3 AND t.occurredAt >= :since
           ORDER BY t.occurredAt DESC LIMIT 300"""
    )
    fun observeBillCandidates(since: Long): Flow<List<BillPaymentRow>>

    @Query(
        """SELECT * FROM transactions
           WHERE deletedAt IS NULL AND occurredAt >= :from AND occurredAt < :to
           ORDER BY occurredAt DESC"""
    )
    fun observeRange(from: Long, to: Long): Flow<List<TransactionEntity>>

    @Query(
        """SELECT * FROM transactions
           WHERE deletedAt IS NULL AND occurredAt >= :from AND occurredAt < :to
           ORDER BY occurredAt ASC"""
    )
    suspend fun listRange(from: Long, to: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE deletedAt IS NULL ORDER BY occurredAt DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT COUNT(*) FROM transactions WHERE deletedAt IS NULL AND status = 0")
    fun observePendingCount(): Flow<Int>

    @Query("UPDATE transactions SET deletedAt=:deletedAt WHERE id = :id")
    suspend fun delete(id: Long, deletedAt: Long = System.currentTimeMillis())

    /** حذف گروهی برای انتخاب چندتایی. */
    @Query("UPDATE transactions SET deletedAt=:deletedAt WHERE id IN (:ids)")
    suspend fun deleteAll(ids: List<Long>, deletedAt: Long = System.currentTimeMillis())

    /** درج دوباره با همان شناسه، برای «بازگرداندن» پس از حذف. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restore(txs: List<TransactionEntity>)

    @Query("SELECT * FROM transactions WHERE deletedAt IS NOT NULL ORDER BY deletedAt DESC")
    fun observeTrash(): Flow<List<TransactionEntity>>

    @Query("UPDATE transactions SET deletedAt=NULL WHERE id=:id")
    suspend fun restoreFromTrash(id: Long)

    @Query("UPDATE transactions SET deletedAt=NULL WHERE transferGroupId=:groupId")
    suspend fun restoreTransferFromTrash(groupId: Long)

    @Query("DELETE FROM transactions WHERE id=:id AND deletedAt IS NOT NULL")
    suspend fun permanentlyDelete(id: Long)

    @Query("DELETE FROM transactions WHERE transferGroupId=:groupId AND deletedAt IS NOT NULL")
    suspend fun permanentlyDeleteTransfer(groupId: Long)

    @Query("DELETE FROM transactions WHERE deletedAt IS NOT NULL")
    suspend fun emptyTrash()

    @Query("DELETE FROM transactions WHERE deletedAt IS NOT NULL AND deletedAt <= :cutoff")
    suspend fun purgeTrashOlderThan(cutoff: Long)

    @Query("DELETE FROM transaction_attachments WHERE transactionId NOT IN (SELECT id FROM transactions)")
    suspend fun purgeOrphanAttachments()

    @Query(
        """SELECT * FROM transactions
           WHERE deletedAt IS NULL AND transferGroupId IS NULL AND nature = 3
             AND amountRial = :amount AND direction = :direction
             AND accountId != :excludeAccountId
             AND occurredAt BETWEEN :from AND :to"""
    )
    suspend fun findTransferCounterpart(
        amount: Long,
        direction: Int,
        excludeAccountId: Long,
        from: Long,
        to: Long
    ): List<TransactionEntity>

    @Query("""SELECT * FROM transactions WHERE deletedAt IS NULL AND source = 1 AND status = 0
        AND amountRial = :amount AND occurredAt BETWEEN :from AND :to""")
    suspend fun findSmsTransferCandidates(amount: Long, from: Long, to: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE deletedAt IS NULL")
    suspend fun allOnce(): List<TransactionEntity>

    /** Includes trash so backup/restore retains its deletion timestamp. */
    @Query("SELECT * FROM transactions")
    suspend fun allIncludingTrashOnce(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE deletedAt IS NULL AND accountId = :accountId AND balanceAfterRial IS NOT NULL ORDER BY occurredAt DESC LIMIT 1")
    suspend fun latestWithBalance(accountId: Long): TransactionEntity?
}

@Dao
interface TransferDao {
    @Insert
    suspend fun insert(group: TransferGroupEntity): Long

    @Update
    suspend fun update(group: TransferGroupEntity)

    @Query("SELECT * FROM transfer_groups WHERE id = :id")
    suspend fun byId(id: Long): TransferGroupEntity?

    @Query("SELECT * FROM transfer_groups")
    suspend fun allOnce(): List<TransferGroupEntity>
}

@Dao
interface CategoryDao {
    /** نام دسته در دیتابیس یکتا است؛ تکراری به‌جای crash با -1 رد می‌شود. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(category: CategoryEntity): Long

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("SELECT * FROM categories WHERE archived = 0 ORDER BY sortOrder, name")
    fun observeActive(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder, name")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("UPDATE categories SET sortOrder=:position WHERE id=:id")
    suspend fun setSortOrder(id:Long,position:Int)

    @Query("SELECT COALESCE(MAX(sortOrder),-1)+1 FROM categories")
    suspend fun nextSortOrder():Int

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun byId(id: Long): CategoryEntity?

    @Query("SELECT * FROM categories")
    suspend fun allOnce(): List<CategoryEntity>

    /** تعداد تراکنش‌هایی که این دسته را دارند. */
    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :id AND deletedAt IS NULL")
    suspend fun usageCount(id: Long): Int

    /** برداشتن دسته از تراکنش‌ها (پیش از حذف دسته، تا ارجاع بی‌صاحب نماند). */
    @Query("UPDATE transactions SET categoryId = NULL WHERE categoryId = :id")
    suspend fun detachTransactions(id: Long)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun delete(id: Long)

    /** حذف قوانین خودکاری که به این دسته اشاره می‌کنند. */
    @Query("DELETE FROM category_rules WHERE categoryId = :id")
    suspend fun deleteRulesOfCategory(id: Long)

    @Insert
    suspend fun insertRule(rule: CategoryRuleEntity): Long

    @Update
    suspend fun updateRule(rule: CategoryRuleEntity)

    @Query("SELECT * FROM category_rules ORDER BY priority DESC, createdAt DESC")
    fun observeRules(): Flow<List<CategoryRuleEntity>>

    @Query("SELECT * FROM category_rules WHERE enabled = 1 ORDER BY priority DESC")
    suspend fun enabledRules(): List<CategoryRuleEntity>

    @Query("DELETE FROM category_rules WHERE id = :id")
    suspend fun deleteRule(id: Long)

    @Query("SELECT * FROM category_rules")
    suspend fun allRulesOnce(): List<CategoryRuleEntity>
}
