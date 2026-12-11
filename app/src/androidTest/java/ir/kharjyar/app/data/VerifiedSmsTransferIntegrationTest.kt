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
class VerifiedSmsTransferIntegrationTest {
    private lateinit var db: KharjYarDatabase
    private lateinit var repo: Repository
    private var a=0L; private var b=0L
    @Before fun setup() = runBlocking {
        db=Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(),KharjYarDatabase::class.java).build()
        repo=Repository(db)
        a=db.accountDao().insert(AccountEntity(title="A",bankName="A",createdAt=0))
        b=db.accountDao().insert(AccountEntity(title="B",bankName="B",createdAt=0))
    }
    @After fun close() { db.close() }
    private suspend fun draft(account:Long, id:String, body:String, at:Long):Long {
        val smsId=db.smsDao().insertIgnore(SmsCandidateEntity(sender=id,body=body,receivedAt=at,fingerprint=id,updatedAt=at))
        return (repo.processWithAccount(db.smsDao().byId(smsId)!!,account) as Repository.ProcessOutcome.DraftReady).txId
    }
    @Test fun bothDraftsBecomeTransferAndUserCanRejectOneSide() = runBlocking {
        val out=draft(a,"out","برداشت\nمبلغ: 1,250,000 ریال\nتاریخ: 1403/02/15 ساعت: 10:30",1_000_000)
        assertEquals(TxNature.EXPENSE,db.transactionDao().byId(out)!!.nature)
        val incoming=draft(b,"in","واریز\nمبلغ: 1,250,000 ریال\nتاریخ: 1403/02/15 ساعت: 10:30",1_001_000)
        val first=db.transactionDao().byId(out)!!; val second=db.transactionDao().byId(incoming)!!
        assertEquals(TxNature.TRANSFER,first.nature);assertEquals(TxNature.TRANSFER,second.nature)
        assertNotNull(first.transferGroupId);assertEquals(first.transferGroupId,second.transferGroupId)
        assertEquals(TxStatus.PENDING,first.status);assertEquals(TxStatus.PENDING,second.status)
        repo.confirmTransaction(out,a,first.amountRial,first.direction,TxNature.EXPENSE,null,"",first.occurredAt)
        assertEquals(TxNature.EXPENSE,db.transactionDao().byId(out)!!.nature)
        assertNull(db.transactionDao().byId(out)!!.transferGroupId)
        assertEquals(TxNature.INCOME,db.transactionDao().byId(incoming)!!.nature)
        assertNull(db.transactionDao().byId(incoming)!!.transferGroupId)
    }
    @Test fun confirmationPreservesPairAndDoesNotCreateDuplicateTransactions() = runBlocking {
        val out=draft(a,"out","برداشت\nمبلغ: 1,250,000 ریال\nتاریخ: 1403/02/15 ساعت: 10:30",1_000_000)
        val incoming=draft(b,"in","واریز\nمبلغ: 1,250,000 ریال\nتاریخ: 1403/02/15 ساعت: 10:30",1_001_000)
        val first=db.transactionDao().byId(out)!!; val group=first.transferGroupId
        repo.confirmTransaction(out,a,first.amountRial,first.direction,TxNature.TRANSFER,null,"",first.occurredAt)
        assertEquals(group,db.transactionDao().byId(out)!!.transferGroupId)
        assertEquals(group,db.transactionDao().byId(incoming)!!.transferGroupId)
        assertEquals(2,db.transactionDao().allOnce().size)
    }
}
