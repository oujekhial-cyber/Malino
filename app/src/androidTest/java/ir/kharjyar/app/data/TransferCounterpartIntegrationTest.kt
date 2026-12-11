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
class TransferCounterpartIntegrationTest {
    private lateinit var db: KharjYarDatabase
    private lateinit var repo: Repository
    private var a=0L; private var b=0L
    private val time=1_700_000_000_000L
    @Before fun setup() = runBlocking {
        db=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(),KharjYarDatabase::class.java).build()
        repo=Repository(db)
        a=db.accountDao().insert(AccountEntity(title="A",bankName="A",createdAt=0))
        b=db.accountDao().insert(AccountEntity(title="B",bankName="B",createdAt=0))
    }
    @After fun close() { db.close() }
    @Test fun missingSideCanBeCreatedAndLateSmsUsesDuplicateLookup() = runBlocking {
        val body = "واریز\nمبلغ: 50,000 ریال\nتاریخ: 1403/02/15 ساعت: 10:30"
        val at = ir.kharjyar.app.core.sms.Extractor.autoExtract(body).occurredAtMillis!!
        val first=db.transactionDao().insert(TransactionEntity(accountId=a,amountRial=50000,direction=TxDirection.WITHDRAW,
            nature=TxNature.EXPENSE,occurredAt=at,recordedAt=at,source=TxSource.SMS,status=TxStatus.PENDING,affectsBalanceWhilePending=true))
        repo.confirmTransaction(first,a,50000,TxDirection.WITHDRAW,TxNature.TRANSFER,null,"",at,counterpartAccountId=b)
        val rows=db.transactionDao().allOnce(); assertEquals(2,rows.size)
        assertTrue(rows.all { it.nature==TxNature.TRANSFER && it.status==TxStatus.CONFIRMED })
        assertEquals(rows[0].transferGroupId,rows[1].transferGroupId)
        val smsId=db.smsDao().insertIgnore(SmsCandidateEntity(sender="B",body=body,receivedAt=at,fingerprint="late-sms",updatedAt=at))
        val result=repo.processWithAccount(db.smsDao().byId(smsId)!!,b)
        assertTrue(result is Repository.ProcessOutcome.DuplicateFound)
        assertEquals(2,db.transactionDao().allOnce().size)
    }
    @Test fun existingSideIsLinkedWithoutCreatingAnotherAndCanBeDeferred() = runBlocking {
        val existing=repo.addManualTransaction(b,90000,TxDirection.DEPOSIT,TxNature.INCOME,null,"",time)
        val first=repo.addManualTransferWithCounterpart(a,90000,TxDirection.WITHDRAW,"",time,null,existing)
        assertEquals(2,db.transactionDao().allOnce().size)
        assertEquals(TxNature.TRANSFER,db.transactionDao().byId(existing)!!.nature)
        assertEquals(db.transactionDao().byId(first)!!.transferGroupId,db.transactionDao().byId(existing)!!.transferGroupId)
        repo.addManualTransferWithCounterpart(a,130000,TxDirection.WITHDRAW,"",time,null,null)
        assertEquals(3,db.transactionDao().allOnce().size)
    }
    @Test fun creationRefusesExistingDuplicateAndRollsBackBothSides() = runBlocking {
        repo.addManualTransaction(b,12000,TxDirection.DEPOSIT,TxNature.INCOME,null,"",time)
        try { repo.addManualTransferWithCounterpart(a,12000,TxDirection.WITHDRAW,"",time,b,null); fail("should refuse duplicate") }
        catch (_: IllegalArgumentException) { }
        assertEquals(1,db.transactionDao().allOnce().size)
    }
}
