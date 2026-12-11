package ir.kharjyar.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.kharjyar.app.data.db.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OtpIngestionSafetyTest {
    private lateinit var db:KharjYarDatabase
    private lateinit var repo:Repository
    private var account=0L
    @Before fun setup()=runBlocking {
        db=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(),KharjYarDatabase::class.java).build()
        repo=Repository(db)
        account=db.accountDao().insert(AccountEntity(title="A",bankName="A",createdAt=0))
    }
    @After fun close()=db.close()
    @Test fun otpNeverCreatesSmsOrTransactionAndLeavesExistingTransactionAlone()=runBlocking {
        val prior=db.transactionDao().insert(TransactionEntity(accountId=account,amountRial=10000,direction=TxDirection.WITHDRAW,nature=TxNature.EXPENSE,occurredAt=1,recordedAt=1,status=TxStatus.CONFIRMED))
        val before=db.transactionDao().byId(prior)!!
        val out=repo.ingestSms("bank","رمز دوم: 123456\nخرید: 1,250,000 ریال\nمانده: 9,870,000",1_000_000)
        assertNull(out.smsId)
        assertEquals(before,db.transactionDao().byId(prior))
        assertEquals(1,db.transactionDao().allOnce().size)
        assertTrue(db.smsDao().allOnce().isEmpty())
    }
    @Test fun legacyQueuedOtpCannotBeTurnedIntoDraftOrChangeExistingRecords()=runBlocking {
        val raw=SmsCandidateEntity(sender="bank",body="رمز دوم: 123456\nخرید: 1,250,000 ریال",receivedAt=1_000_000,fingerprint="otp",updatedAt=1_000_000)
        val id=db.smsDao().insertIgnore(raw);val saved=db.smsDao().byId(id)!!
        assertTrue(repo.processSms(id) is Repository.ProcessOutcome.OtpIgnored)
        assertTrue(repo.processWithAccount(saved,account) is Repository.ProcessOutcome.OtpIgnored)
        assertEquals(saved,db.smsDao().byId(id))
        assertTrue(db.transactionDao().allOnce().isEmpty())
    }
}
