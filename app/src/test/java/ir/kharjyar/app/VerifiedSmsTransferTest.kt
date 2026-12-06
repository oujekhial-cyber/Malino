package ir.kharjyar.app

import ir.kharjyar.app.core.transfer.SmsTransferEvidence
import ir.kharjyar.app.core.transfer.VerifiedSmsTransfer
import ir.kharjyar.app.data.db.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class VerifiedSmsTransferTest {
    private fun row(id:Long, account:Long, direction:Int, ref:String="123456789", body:String="انتقال وجه", amount:Long=500_000, time:Long=1_000_000, status:Int=TxStatus.PENDING, edited:Boolean=false, nature:Int=TxNature.UNKNOWN, safe:Boolean=true) =
        SmsTransferEvidence(TransactionEntity(id=id,accountId=account,amountRial=amount,direction=direction,occurredAt=time,recordedAt=time,
            refNumber=ref,source=TxSource.SMS,smsId=id,status=status,userEdited=edited,nature=nature,affectsBalanceWhilePending=safe),body)
    private val out=row(1,10,TxDirection.WITHDRAW)
    private val incoming=row(2,20,TxDirection.DEPOSIT,ref="۱۲۳۴۵۶۷۸۹",time=1_030_000)
    @Test fun exactReferenceAndBothDirectionsMatchInEitherOrder() {
        assertEquals(2L,VerifiedSmsTransfer.match(1,listOf(out,incoming))!!)
        assertEquals(1L,VerifiedSmsTransfer.match(2,listOf(incoming,out))!!)
    }
    @Test fun commonAmountAndCloseTimeAloneAreNotEvidence() {
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,incoming.copy(transaction=incoming.transaction.copy(refNumber="987654321")))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,incoming.copy(body="واریز حقوق"))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,incoming.copy(transaction=incoming.transaction.copy(refNumber="1234")))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,incoming.copy(body="انتقال ناموفق"))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,incoming.copy(body="انتقال بابت قبض"))))
    }
    @Test fun ambiguousOrEditedRowsAreNeverPaired() {
        val third=row(3,30,TxDirection.DEPOSIT)
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,incoming,third)))
        assertNull(VerifiedSmsTransfer.match(2,listOf(out,incoming,row(4,40,TxDirection.WITHDRAW))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,0,edited=true))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,0,status=TxStatus.CONFIRMED))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,0,safe=false))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,0,nature=TxNature.INCOME))))
    }
    @Test fun amountsAccountsDirectionsAndWindowsMustAgree() {
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,10,0))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,1))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,0,amount=500_001))))
        assertNull(VerifiedSmsTransfer.match(1,listOf(out,row(2,20,0,time=1_000_000+VerifiedSmsTransfer.WINDOW_MS+1))))
    }
    @Test fun unmatchedDraftRequiresExplicitFlowChoice() {
        val screen=File("src/main/java/ir/kharjyar/app/ui/screens/TransactionEditScreen.kt").readText()
        val form=File("src/main/java/ir/kharjyar/app/ui/screens/TxForm.kt").readText()
        assertTrue(screen.contains("nature = t.nature"))
        assertTrue(screen.contains("nature == 0 -> error"))
        assertTrue(form.contains("انتخاب کنید — نیاز به بررسی"))
        assertTrue(screen.contains("پیش از تأیید بررسی کنید"))
    }

}
