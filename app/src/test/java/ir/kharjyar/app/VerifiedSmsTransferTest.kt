package ir.kharjyar.app

import ir.kharjyar.app.core.transfer.SmsTransferEvidence
import ir.kharjyar.app.core.transfer.VerifiedSmsTransfer
import ir.kharjyar.app.data.db.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class VerifiedSmsTransferTest {
    private fun row(id: Long, account: Long, direction: Int, time: Long = 1_020_000, amount: Long = 500_000,
                    body: String = "برداشت", status: Int = TxStatus.PENDING, edited: Boolean = false,
                    safe: Boolean = true, approximate: Boolean = false, nature: Int = VerifiedSmsTransfer.ordinaryNature(direction)) =
        SmsTransferEvidence(TransactionEntity(id=id, accountId=account, amountRial=amount, direction=direction,
            occurredAt=time, recordedAt=time, source=TxSource.SMS, smsId=id, status=status, userEdited=edited,
            nature=nature, affectsBalanceWhilePending=safe, timeIsApproximate=approximate), body)
    private val out = row(1, 10, TxDirection.WITHDRAW)
    private val incoming = row(2, 20, TxDirection.DEPOSIT, body="واریز", time=1_021_000)

    @Test fun `ordinary amounts get direction based nature`() {
        assertEquals(TxNature.EXPENSE, VerifiedSmsTransfer.ordinaryNature(TxDirection.WITHDRAW))
        assertEquals(TxNature.INCOME, VerifiedSmsTransfer.ordinaryNature(TxDirection.DEPOSIT))
    }
    @Test fun `same minute and amount different accounts pair in either order without references`() {
        assertEquals(2L, VerifiedSmsTransfer.match(1, listOf(out,incoming))!!)
        assertEquals(1L, VerifiedSmsTransfer.match(2, listOf(incoming,out))!!)
    }
    @Test fun `different minute amount account or direction never pair`() {
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,0,time=1_080_000))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,0,amount=500_001))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,10,0))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,1))))
    }
    @Test fun `ambiguous edited confirmed uncertain or purchase never pair`() {
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,incoming,row(3,30,0))))
        assertNull(VerifiedSmsTransfer.match(2,listOf(out,incoming,row(4,40,1))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,0,edited=true))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,0,status=TxStatus.CONFIRMED))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,0,safe=false))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,0,approximate=true))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,0,body="واریز سود"))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,0,nature=TxNature.NEUTRAL))))
    }
    @Test fun `repository retains drafts and validates timestamps`() {
        val repo=File("src/main/java/ir/kharjyar/app/data/Repository.kt").readText()
        assertTrue(repo.contains("ordinaryNature(direction)"))
        assertTrue(repo.contains("extracted.dateText == null || extracted.timeText == null"))
        assertTrue(repo.contains("status = TxStatus.PENDING"))
    }
}
