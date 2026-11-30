package ir.kharjyar.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.kharjyar.app.core.balance.AccountBalance
import ir.kharjyar.app.data.db.*
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PendingSmsBalanceIntegrationTest {
    private lateinit var db: KharjYarDatabase
    private lateinit var repo: Repository
    private var accountId = 0L
    @Before fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), KharjYarDatabase::class.java).build()
        repo = Repository(db)
        accountId = db.accountDao().insert(AccountEntity(title="bank", bankName="bank", createdAt=0,
            initialBalanceRial=12_000_000, programBalanceOffsetRial=12_000_000, firstBalanceSmsId=0))
    }
    @After fun close() { db.close() }
    private suspend fun sms(fingerprint: String, body: String, at: Long): SmsCandidateEntity {
        val id = db.smsDao().insertIgnore(SmsCandidateEntity(sender="bank",body=body,receivedAt=at,fingerprint=fingerprint,updatedAt=at))
        return db.smsDao().byId(id)!!
    }
    private suspend fun balance() = AccountBalance.estimate(db.accountDao().byId(accountId)!!, db.transactionDao().allOnce()).rial

    @Test fun firstAnchorDuplicatesConfirmationAndTrashStayConsistent() = runBlocking {
        val body="خريد: 1,250,000 ريال\nمانده: 9,870,000"
        val first=sms("one",body,1_000_000)
        val firstId=(repo.processWithAccount(first,accountId) as Repository.ProcessOutcome.DraftReady).txId
        assertTrue(db.transactionDao().byId(firstId)!!.affectsBalanceWhilePending)
        assertEquals(9_870_000L,balance())
        val repeated=sms("two",body,1_000_001)
        assertTrue(repo.processWithAccount(repeated,accountId) is Repository.ProcessOutcome.DuplicateFound)
        assertEquals(9_870_000L,balance())
        val another=sms("three","خريد: 1,250,000 ريال\nمانده: 8,620,000",1_000_002)
        val secondId=(repo.processWithAccount(another,accountId) as Repository.ProcessOutcome.DraftReady).txId
        assertEquals(8_620_000L,balance())
        repo.confirmTransaction(secondId,accountId,1_250_000,TxDirection.WITHDRAW,TxNature.EXPENSE,null,"",1_000_002)
        assertEquals(8_620_000L,balance())
        val dismissedId=repo.dismissSms(first.id)
        assertEquals(firstId,dismissedId)
        assertEquals(9_870_000L,balance())
        assertTrue(repo.undoDismissSms(first.id,SmsStatus.DRAFT_READY,dismissedId))
        assertEquals(8_620_000L,balance())
        repo.trashTransactions(listOf(firstId))
        assertEquals(SmsStatus.DISMISSED,db.smsDao().byId(first.id)!!.status)
        assertEquals(9_870_000L,balance())
        assertEquals(1,repo.restoreTransactions(listOf(firstId)))
        assertEquals(SmsStatus.DRAFT_READY,db.smsDao().byId(first.id)!!.status)
        assertEquals(8_620_000L,balance())
        repo.confirmTransaction(secondId,accountId,1_000_000,TxDirection.WITHDRAW,TxNature.EXPENSE,null,"",1_000_002)
        assertEquals(8_870_000L,balance())
    }

    @Test fun concurrentProcessingDoesNotDuplicateAndAmbiguousMessageDoesNotAffectBalance() = runBlocking {
        val message=sms("same","خريد: 1,250,000 ريال",1_000_000)
        val one=async { repo.processWithAccount(message,accountId) }
        val two=async { repo.processWithAccount(message,accountId) }
        assertEquals(1,listOf(one.await(),two.await()).count { it is Repository.ProcessOutcome.DraftReady })
        assertEquals(1,db.transactionDao().allOnce().size)
        val prior=balance()
        val unknown=sms("unknown","مبلغ نامشخص",1_001_000)
        assertTrue(repo.processWithAccount(unknown,accountId) is Repository.ProcessOutcome.NeedsTemplate)
        assertEquals(prior,balance())
    }

    @Test fun ambiguousIdentifierIsSentToAccountReviewEvenWithGenericSenderMapping() = runBlocking {
        val account=db.accountDao().byId(accountId)!!
        db.accountDao().update(account.copy(maskedNumber="****1234"))
        db.accountDao().insert(AccountEntity(title="other",bankName="bank",createdAt=0,maskedNumber="****1234"))
        db.accountDao().insertSender(AccountSenderEntity(accountId=accountId,sender="bank",identifierHint=""))
        val message=sms("conflict","کارت ****1234\nخريد: 1,250,000 ريال\nمانده: 9,870,000",1_000_000)
        assertTrue(repo.processSms(message.id) is Repository.ProcessOutcome.AmbiguousAccount)
        assertEquals(SmsStatus.NEEDS_ACCOUNT,db.smsDao().byId(message.id)!!.status)
        assertEquals(12_000_000L,balance())
        assertTrue(db.transactionDao().allOnce().isEmpty())
    }

    @Test fun ambiguousAccountDraftNeverChangesBalanceOrAnchorsIt() = runBlocking {
        val message=sms("ambiguous","خريد: 1,250,000 ريال\nمانده: 9,870,000",1_000_000)
        val id=(repo.processWithAccount(message,accountId,balanceMatchSafe=false) as Repository.ProcessOutcome.DraftReady).txId
        assertFalse(db.transactionDao().byId(id)!!.affectsBalanceWhilePending)
        assertEquals(12_000_000L,balance())
        assertEquals(0L,db.accountDao().byId(accountId)!!.firstBalanceSmsId)
        assertNull(db.bankBalanceSnapshotDao().byAccount(accountId))
    }

    @Test fun explicitlyIncludingLegacyAnchoredDraftDoesNotDoubleCount() = runBlocking {
        val id=db.transactionDao().insert(TransactionEntity(accountId=accountId,amountRial=100,direction=TxDirection.WITHDRAW,
            occurredAt=100,recordedAt=100,status=TxStatus.PENDING,source=TxSource.SMS))
        val acc=db.accountDao().byId(accountId)!!
        db.accountDao().update(acc.copy(programBalanceOffsetRial=1000,firstBalanceSmsId=AccountBalance.pendingTransactionAnchor(id)))
        assertEquals(1000L,balance())
        assertTrue(repo.includeSmsDraftInBalance(id))
        assertEquals(1000L,balance())
        assertTrue(db.transactionDao().byId(id)!!.affectsBalanceWhilePending)
        repo.trashTransactions(listOf(id))
        assertEquals(1100L,balance())
        repo.restoreTransactions(listOf(id))
        assertEquals(1000L,balance())
    }

    @Test fun deletingAndRestoringLegacyAnchorKeepsItsEffect() = runBlocking {
        val id=db.transactionDao().insert(TransactionEntity(accountId=accountId,amountRial=100,direction=TxDirection.WITHDRAW,
            occurredAt=100,recordedAt=100,status=TxStatus.PENDING))
        val acc=db.accountDao().byId(accountId)!!
        db.accountDao().update(acc.copy(programBalanceOffsetRial=1000,firstBalanceSmsId=AccountBalance.pendingTransactionAnchor(id)))
        assertEquals(1000L,balance())
        repo.trashTransactions(listOf(id))
        assertEquals(1100L,balance())
        repo.restoreTransactions(listOf(id))
        assertEquals(1000L,balance())
    }
}
