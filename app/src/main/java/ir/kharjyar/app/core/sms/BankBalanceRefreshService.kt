package ir.kharjyar.app.core.sms

import android.content.Context
import android.provider.Telephony
import ir.kharjyar.app.data.db.AccountEntity
import ir.kharjyar.app.data.db.AccountSenderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

data class LatestAccountBalanceSms(val smsId:Long,val sender:String,val body:String,val sentAt:Long,val occurredAt:Long,val balanceRial:Long)

/** Reads bank inbox locally; unknown or ambiguous account identities are never guessed. */
object BankBalanceRefreshService {
 suspend fun latest(context:Context,account:AccountEntity,siblingAccounts:List<AccountEntity>,mappings:List<AccountSenderEntity>):LatestAccountBalanceSms?=withContext(Dispatchers.IO){
  val all=(siblingAccounts+account).distinctBy{it.id}
  val targetSenders=mappings.filter{it.accountId==account.id}.map{AccountMatcher.normalizeSender(it.sender)}.filter{it.isNotBlank()}.toSet()
  val sameSenderAccountIds=mappings.filter{AccountMatcher.normalizeSender(it.sender) in targetSenders}.map{it.accountId}.toSet()
  val bankName=account.bankName.trim()
  // Include archived accounts as well: an old card sharing the suffix must remain ambiguous.
  val candidates=all.filter{it.id==account.id || it.id in sameSenderAccountIds || bankName.isBlank() || BankSenderResolver.sameBank(bankName,it.bankName)}
  val matchables=candidates.map{MatchableAccount(it.id,it.maskedNumber,it.accountNumber,it.iban,it.cardNumber)}
  val candidateIds=candidates.map{it.id}.toSet()
  val senderMappings=mappings.filter{it.accountId in candidateIds}.map{SenderMapping(it.id,it.accountId,it.sender,it.identifierHint)}
  var best:LatestAccountBalanceSms?=null
  context.contentResolver.query(Telephony.Sms.Inbox.CONTENT_URI,arrayOf("_id","address","body","date"),null,null,"date DESC")?.use{c->
   var scanned=0
   while(c.moveToNext()){
    if(scanned++ % 128 == 0) currentCoroutineContext().ensureActive()
    val id=c.getLong(0);val sender=c.getString(1).orEmpty();val body=c.getString(2).orEmpty();val sent=c.getLong(3)
    if(SmsClassifier.isOtp(body))continue
    val senderKey=AccountMatcher.normalizeSender(sender)
    val senderOk=senderKey.isNotBlank() && (senderKey in targetSenders || (bankName.isNotBlank() && BankSenderResolver.bankName(sender)?.let{BankSenderResolver.sameBank(bankName,it)}==true))
    if(!senderOk)continue
    val match=BalanceSmsAccountResolver.resolve(sender,body,matchables,senderMappings) as? AccountMatch.Single ?: continue
    if(match.accountId!=account.id)continue
    val ex=Extractor.autoExtract(body);val balance=ex.balanceRial?:continue
    val occurred=ex.occurredAtMillis?.takeIf{it in 1..sent+86_400_000L}?:sent
    best=LatestAccountBalanceSms(id,sender,body,sent,occurred,balance)
    break
   }
  };best
 }
}
