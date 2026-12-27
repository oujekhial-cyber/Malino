package ir.kharjyar.app.data

import android.content.Context
import androidx.room.withTransaction
import ir.kharjyar.app.core.category.CategorySuggester
import ir.kharjyar.app.core.category.Rule
import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.sms.AccountMatch
import ir.kharjyar.app.core.sms.AccountMatcher
import ir.kharjyar.app.core.sms.BankBalanceRefreshService
import ir.kharjyar.app.core.sms.Confidence
import ir.kharjyar.app.core.sms.ExtractedDirection
import ir.kharjyar.app.core.sms.ExtractionResult
import ir.kharjyar.app.core.sms.Extractor
import ir.kharjyar.app.core.sms.FieldRule
import ir.kharjyar.app.core.sms.SenderMapping
import ir.kharjyar.app.core.sms.SmsClassifier
import ir.kharjyar.app.core.sms.SmsFingerprint
import ir.kharjyar.app.core.sms.SmsKind
import ir.kharjyar.app.core.balance.TxSummarizer
import ir.kharjyar.app.data.db.BlockedSenderEntity
import ir.kharjyar.app.data.db.BankBalanceSnapshotEntity
import ir.kharjyar.app.data.db.KharjYarDatabase
import ir.kharjyar.app.data.db.SmsCandidateEntity
import ir.kharjyar.app.data.db.SmsStatus
import ir.kharjyar.app.data.db.SmsTemplateEntity
import ir.kharjyar.app.data.db.TransactionEntity
import ir.kharjyar.app.data.db.TransferGroupEntity
import ir.kharjyar.app.data.db.TxDirection
import ir.kharjyar.app.data.db.TxNature
import ir.kharjyar.app.data.db.TxSource
import ir.kharjyar.app.data.db.TxStatus

/**
 * لایه Repository: منطق پردازش پیامک، ساخت پیش‌نویس، انتقال و دسته‌بندی.
 */
class Repository(val db: KharjYarDatabase, private val context: Context? = null) {

    val accountDao = db.accountDao()
    val smsDao = db.smsDao()
    val templateDao = db.templateDao()
    val txDao = db.transactionDao()
    val transferDao = db.transferDao()
    val categoryDao = db.categoryDao()
    val blockedSenderDao = db.blockedSenderDao()
    val spamSmsDao = db.spamSmsDao()

    /** Called inside a Room transaction after a confidently matched balance SMS. */
    private suspend fun recordBalanceSms(accountId: Long, balance: Long, at: Long, receivedAt: Long, pendingSmsId: Long?, pendingTxId: Long? = null) {
        val account = accountDao.byId(accountId) ?: return
        if (account.accountType != ir.kharjyar.app.data.db.AccountType.BANK || receivedAt < account.createdAt) return
        val snapshotDao = db.bankBalanceSnapshotDao()
        val previous = snapshotDao.byAccount(accountId)
        if (previous == null || at >= previous.messageAt) {
            snapshotDao.upsert(BankBalanceSnapshotEntity(accountId, balance, at, -(pendingSmsId ?: 0L)))
        }
        if (account.firstBalanceSmsId == 0L) {
            val offset = ir.kharjyar.app.core.balance.AccountBalance.offsetAtSms(accountId, balance, at, txDao.allOnce())
            val anchorDraft = pendingTxId?.let { txDao.byId(it) } ?: pendingSmsId?.let { txDao.bySmsId(it) }
            // Old drafts did not affect the balance and still need the legacy release on confirmation.
            // New SMS drafts are already subtracted by offsetAtSms and must not be released twice.
            val marker = if (anchorDraft != null && anchorDraft.status == TxStatus.PENDING && !anchorDraft.affectsBalanceWhilePending)
                ir.kharjyar.app.core.balance.AccountBalance.pendingTransactionAnchor(anchorDraft.id) else -1L
            accountDao.update(account.copy(programBalanceOffsetRial = offset, firstBalanceSmsId = marker,
                anchorReviewBalanceRial = balance, anchorReviewAt = at))
        }
    }

    /** Confirm or correct the original SMS basis without wiping subsequent transaction changes. */
    suspend fun reviewSmsBalanceAnchor(accountId: Long, revisedBalance: Long): Boolean {
        if (revisedBalance < 0) return false
        return db.withTransaction {
            val account = accountDao.byId(accountId) ?: return@withTransaction false
            val original = account.anchorReviewBalanceRial ?: return@withTransaction false
            val offset = account.programBalanceOffsetRial ?: return@withTransaction false
            val corrected = ir.kharjyar.app.core.balance.AccountBalance.correctedAnchorOffset(offset, original, revisedBalance)
                ?: return@withTransaction false
            accountDao.update(account.copy(programBalanceOffsetRial = corrected, anchorReviewBalanceRial = null, anchorReviewAt = null))
            true
        }
    }

    /** Remove the anchor transaction's original effect once, just before it becomes confirmed. */
    private suspend fun releasePendingBalanceAnchor(tx: TransactionEntity) {
        if (tx.status != TxStatus.PENDING) return
        val account = accountDao.byId(tx.accountId) ?: return
        if (!ir.kharjyar.app.core.balance.AccountBalance.anchorMatchesPending(account.firstBalanceSmsId, tx)) return
        val offset = ir.kharjyar.app.core.balance.AccountBalance.releaseAnchorOffset(account.programBalanceOffsetRial ?: 0L, tx)
        accountDao.update(account.copy(programBalanceOffsetRial = offset, firstBalanceSmsId = -1L))
    }

    /** نتیجه ثبت اولیه پیامک (از Receiver). */
    data class IngestResult(val smsId: Long?, val duplicate: Boolean, val kind: SmsKind)

    /**
     * ثبت اولیه پیامک: طبقه‌بندی + ذخیره idempotent.
     * پیامک غیرمالی ذخیره نمی‌شود (OTP و پیامک شخصی نگه داشته نمی‌شوند).
     */
    suspend fun ingestSms(sender: String, body: String, receivedAt: Long): IngestResult {
        // رمز پویا حتی برای فرستنده مسدودشده ذخیره نمی‌شود.
        if (SmsClassifier.isOtp(body)) return IngestResult(null,false,SmsKind.NON_FINANCIAL)
        val fp = SmsFingerprint.of(sender, body, receivedAt)
        val mappings=accountDao.allSenders()
        val normalizedSender=AccountMatcher.normalizeSender(sender)
        val knownFinancialSender=mappings.any{AccountMatcher.normalizeSender(it.sender)==normalizedSender}||
            ir.kharjyar.app.core.sms.BankSenderResolver.bankName(sender)!=null
        // همه مسیرهای زنده، بازیابی و واردکردن تاریخی از یک موتور چندلایه عبور می‌کنند؛
        // OTP/امنیتی/ناموفق پیش از واژه‌های مالی رد و نتیجه تراکنش با استخراج
        // مستقل مبلغ و جهت دوباره اعتبارسنجی می‌شود.
        val decision=ir.kharjyar.app.core.sms.BankSmsDecisionEngine.analyze(sender,body,knownFinancialSender)
        val kind=when {
            decision.type==ir.kharjyar.app.core.sms.BankSmsSemanticType.TRANSACTION->SmsKind.FINANCIAL_LIKELY
            decision.type==ir.kharjyar.app.core.sms.BankSmsSemanticType.UNKNOWN &&
                decision.verdict==ir.kharjyar.app.core.sms.BankSmsVerdict.REVIEW->SmsKind.SUSPICIOUS
            else->SmsKind.NON_FINANCIAL
        }
        val protectedFinancial = decision.shouldIngest
        if(decision.verdict==ir.kharjyar.app.core.sms.BankSmsVerdict.PROMOTION){
            spamSmsDao.insert(ir.kharjyar.app.data.db.SpamSmsEntity(sender=sender,body=body,receivedAt=receivedAt,reason="تشخیص چندلایه تبلیغات: ${decision.reasons.joinToString("، ")}",fingerprint=fp))
            return IngestResult(null,false,SmsKind.NON_FINANCIAL)
        }
        if (blockedSenderDao.isBlocked(sender) && !protectedFinancial) {
            spamSmsDao.insert(ir.kharjyar.app.data.db.SpamSmsEntity(sender=sender,body=body,receivedAt=receivedAt,reason="فرستنده مسدودشده توسط کاربر",fingerprint=fp))
            return IngestResult(null, false, SmsKind.NON_FINANCIAL)
        }
        // اگر یک تراکنش قطعی از فرستنده‌ای که قبلاً اشتباهی تبلیغاتی شده رسید،
        // مسدودی را خودکار برمی‌داریم تا اعلان‌های بعدی نیز از دست نروند.
        if (protectedFinancial) blockedSenderDao.unblock(sender)
        val spam=ir.kharjyar.app.core.sms.SpamSmsClassifier.decide(body)
        if(!protectedFinancial&&!knownFinancialSender&&spam.confident){
            spamSmsDao.insert(ir.kharjyar.app.data.db.SpamSmsEntity(sender=sender,body=body,receivedAt=receivedAt,reason=spam.reason,fingerprint=fp))
            return IngestResult(null,false,SmsKind.NON_FINANCIAL)
        }
        if (decision.type == ir.kharjyar.app.core.sms.BankSmsSemanticType.BALANCE_ONLY && knownFinancialSender) {
            val accounts = accountDao.allOnce().filter { !it.archived && it.accountType == ir.kharjyar.app.data.db.AccountType.BANK }
            val match = ir.kharjyar.app.core.sms.AccountNumberMatcher.match(body, accounts.map {
                ir.kharjyar.app.core.sms.MatchableAccount(it.id, it.maskedNumber, it.accountNumber, it.iban, it.cardNumber)
            }) as? AccountMatch.Single
            val account = accounts.firstOrNull { it.id == match?.accountId }
            val senderMatches = account != null && (mappings.any { it.accountId == account.id && AccountMatcher.normalizeSender(it.sender) == normalizedSender } ||
                decision.bankName?.let { ir.kharjyar.app.core.sms.BankSenderResolver.sameBank(account.bankName, it) } == true)
            val balance = decision.extraction?.balanceRial
            if (senderMatches && balance != null) db.withTransaction {
                recordBalanceSms(account!!.id, balance, receivedAt, receivedAt, null)
            }
        }
        if (kind == SmsKind.NON_FINANCIAL) return IngestResult(null, false, kind)
        val row = SmsCandidateEntity(
            sender = sender,
            body = body,
            receivedAt = receivedAt,
            fingerprint = fp,
            status = SmsStatus.RAW,
            updatedAt = System.currentTimeMillis()
        )
        val id = smsDao.insertIgnore(row)
        return if (id == -1L) IngestResult(null, true, kind) else IngestResult(id, false, kind)
    }

    /**
     * علامت‌گذاری یک فرستنده به‌عنوان تبلیغاتی:
     * پیامک‌های در صفِ همان فرستنده صرف‌نظر می‌شوند و پیام‌های بعدی هم نادیده گرفته می‌شوند.
     */
    suspend fun blockSender(sender: String) {
        blockedSenderDao.insertIgnore(
            BlockedSenderEntity(sender = sender, createdAt = now())
        )
        // صف فعلی را هم از همین فرستنده پاک می‌کنیم
        smsDao.allOnce()
            .filter { it.sender == sender && it.status != SmsStatus.DONE }
            .forEach {
                spamSmsDao.insert(ir.kharjyar.app.data.db.SpamSmsEntity(sender=it.sender,body=it.body,receivedAt=it.receivedAt,reason="علامت‌گذاری دستی کاربر",fingerprint=it.fingerprint))
                dismissSms(it.id)
            }
    }

    /** برداشتن علامت تبلیغاتی از یک فرستنده. */
    suspend fun unblockSender(sender: String) = blockedSenderDao.unblock(sender)

    /** بازگردانی پیام قرنطینه‌شده به صف مالی؛ فرستنده دستی نیز آزاد می‌شود. */
    suspend fun restoreSpamMessage(id:Long):ProcessOutcome? {
        val row=spamSmsDao.byId(id)?:return null
        // Do not delete or change old records, but never re-import a credential.
        if (SmsClassifier.isOtp(row.body)) return ProcessOutcome.OtpIgnored
        blockedSenderDao.unblock(row.sender)
        val existing=smsDao.byFingerprint(row.fingerprint)
        if (existing != null) {
            val tx = txDao.bySmsIdIncludingTrash(existing.id)
            if (tx != null) {
                db.withTransaction {
                    if (tx.deletedAt != null) restoreTransactions(listOf(tx.id))
                    val active = txDao.byId(tx.id)
                    if (active != null) smsDao.update(existing.copy(status=if(active.status==TxStatus.PENDING) SmsStatus.DRAFT_READY else SmsStatus.DONE,updatedAt=now()))
                }
                spamSmsDao.delete(id)
                return if (tx.status == TxStatus.PENDING && txDao.byId(tx.id) != null) ProcessOutcome.DraftReady(existing.id, tx.id) else ProcessOutcome.AlreadyProcessed
            }
        }
        val smsId=if(existing!=null){smsDao.update(existing.copy(status=SmsStatus.RAW,updatedAt=now()));existing.id}else smsDao.insertIgnore(SmsCandidateEntity(sender=row.sender,body=row.body,receivedAt=row.receivedAt,fingerprint=row.fingerprint,status=SmsStatus.RAW,updatedAt=now()))
        spamSmsDao.delete(id)
        return if(smsId>0)processSms(smsId) else null
    }

    /** نتیجه پردازش کامل پیامک (در Worker). */
    sealed class ProcessOutcome {
        data class DraftReady(val smsId: Long, val txId: Long) : ProcessOutcome()
        data class NeedsAccount(val smsId: Long) : ProcessOutcome()
        data class NeedsTemplate(val smsId: Long) : ProcessOutcome()
        data class AmbiguousAccount(val smsId: Long, val accountIds: List<Long>) : ProcessOutcome()
        data class DuplicateFound(val smsId:Long,val existingTxId:Long,val description:String):ProcessOutcome()
        object OtpIgnored : ProcessOutcome()
        object AlreadyProcessed : ProcessOutcome()
        object NotFound : ProcessOutcome()
    }

    /**
     * پردازش پیامک ذخیره‌شده: تشخیص حساب، اعمال قالب، ساخت پیش‌نویس تراکنش.
     * idempotent: پیامک DONE یا دارای تراکنش، دوباره پردازش نمی‌شود.
     */
    suspend fun processSms(smsId: Long): ProcessOutcome {
        val sms = smsDao.byId(smsId) ?: return ProcessOutcome.NotFound
        if (SmsClassifier.isOtp(sms.body)) return ProcessOutcome.OtpIgnored
        if (sms.status == SmsStatus.DONE || sms.status == SmsStatus.DISMISSED || sms.status == SmsStatus.DRAFT_READY) return ProcessOutcome.AlreadyProcessed
        txDao.bySmsId(smsId)?.let { return ProcessOutcome.AlreadyProcessed }

        // ۱) تشخیص حساب
        val mappings = accountDao.allSenders().map {
            SenderMapping(it.id, it.accountId, it.sender, it.identifierHint)
        }
        val senderMatch = AccountMatcher.match(sms.sender, sms.body, mappings)
        // اگر نگاشت فرستنده هنوز ساخته نشده یا چند حساب از یک سرشماره پیام می‌گیرند،
        // شماره کارت/حساب/شبا را مستقیماً از متن با همه حساب‌های ذخیره‌شده تطبیق بده.
        val activeAccounts = accountDao.allOnce().filter { !it.archived }
        val numberMatch = ir.kharjyar.app.core.sms.AccountNumberMatcher.match(
            sms.body,
            activeAccounts.map {
                ir.kharjyar.app.core.sms.MatchableAccount(
                    it.id, it.maskedNumber, it.accountNumber, it.iban, it.cardNumber
                )
            }
        )
        // پیامک سود ممکن است شماره سپرده مبدأ را بنویسد، در حالی‌که وجه به حساب
        // دیگری واریز شده است. مقصد فقط از تنظیم صریح کاربر انتخاب می‌شود؛ حدس نمی‌زنیم.
        val normalizedSms = ir.kharjyar.app.core.text.Digits.normalizeForMatch(sms.body)
        val isInterestSms = ir.kharjyar.app.core.sms.InterestSmsDetector.isInterest(normalizedSms)
        val configuredInterestDestinations = if(isInterestSms) activeAccounts.filter { it.monthlyInterestBearing }.mapNotNull { source ->
            val sourceMentioned = ir.kharjyar.app.core.sms.AccountNumberMatcher.match(sms.body,listOf(ir.kharjyar.app.core.sms.MatchableAccount(source.id,source.maskedNumber,source.accountNumber,source.iban,source.cardNumber))) is AccountMatch.Single
            if(sourceMentioned) (source.interestDestinationAccountId ?: source.id) else null
        }.distinct() else emptyList()
        val interestMatch:AccountMatch=when(configuredInterestDestinations.size){1->AccountMatch.Single(configuredInterestDestinations.single());in 2..Int.MAX_VALUE->AccountMatch.Ambiguous(configuredInterestDestinations);else->AccountMatch.Unknown}
        // سرشماره‌های نام‌دار بانک: فقط وقتی دقیقاً یک حساب از همان بانک وجود دارد
        // به‌صورت خودکار انتخاب می‌شوند؛ با چند حساب هرگز حدس خطرناک نمی‌زنیم.
        val inferredBank = ir.kharjyar.app.core.sms.BankSenderResolver.bankName(sms.sender)
        val bankIds = inferredBank?.let { bank -> activeAccounts.filter { ir.kharjyar.app.core.sms.BankSenderResolver.sameBank(it.bankName, bank) }.map { it.id }.distinct() }.orEmpty()
        val bankMatch: AccountMatch = when(bankIds.size){1->AccountMatch.Single(bankIds.single());in 2..Int.MAX_VALUE->AccountMatch.Ambiguous(bankIds);else->AccountMatch.Unknown}
        val match = when {
            interestMatch is AccountMatch.Single -> interestMatch
            interestMatch is AccountMatch.Ambiguous -> interestMatch
            numberMatch is AccountMatch.Single -> numberMatch
            senderMatch is AccountMatch.Single -> senderMatch
            numberMatch is AccountMatch.Ambiguous -> numberMatch
            senderMatch is AccountMatch.Ambiguous -> senderMatch
            else -> bankMatch
        }
        val accountId = when (match) {
            is AccountMatch.Single -> match.accountId
            is AccountMatch.Ambiguous -> {
                smsDao.update(sms.copy(status = SmsStatus.NEEDS_ACCOUNT, updatedAt = now()))
                return ProcessOutcome.AmbiguousAccount(smsId, match.accountIds)
            }
            AccountMatch.Unknown -> {
                smsDao.update(sms.copy(status = SmsStatus.NEEDS_ACCOUNT, updatedAt = now()))
                return ProcessOutcome.NeedsAccount(smsId)
            }
        }

        // Conflicting account evidence must be reviewed, not applied to a guessed account
        // or learned as a sender mapping that could misroute future messages.
        val balanceMatchSafe = interestMatch is AccountMatch.Single ||
            (numberMatch !is AccountMatch.Ambiguous && !(numberMatch is AccountMatch.Single && senderMatch is AccountMatch.Single && numberMatch.accountId != senderMatch.accountId))
        if (!balanceMatchSafe) {
            val candidates = buildList {
                when (numberMatch) {
                    is AccountMatch.Single -> add(numberMatch.accountId)
                    is AccountMatch.Ambiguous -> addAll(numberMatch.accountIds)
                    else -> Unit
                }
                if (senderMatch is AccountMatch.Single) add(senderMatch.accountId)
            }.distinct()
            smsDao.update(sms.copy(status = SmsStatus.NEEDS_ACCOUNT, updatedAt = now()))
            return ProcessOutcome.AmbiguousAccount(smsId, candidates)
        }
        if (mappings.none { it.accountId == accountId && AccountMatcher.normalizeSender(it.sender) == AccountMatcher.normalizeSender(sms.sender) }) {
            val hint = Extractor.autoExtract(sms.body).accountIdHint?.let { AccountMatcher.shortIdentifier(it) }.orEmpty()
            accountDao.insertSender(ir.kharjyar.app.data.db.AccountSenderEntity(accountId = accountId, sender = sms.sender, identifierHint = hint))
        }
        return processWithAccount(sms, accountId, balanceMatchSafe)
    }

    /** Explicit account selection/training is trusted; automatic matching can withhold balance effects. */
    suspend fun processWithAccount(sms: SmsCandidateEntity, accountId: Long, balanceMatchSafe: Boolean = true): ProcessOutcome {
        if (SmsClassifier.isOtp(sms.body)) return ProcessOutcome.OtpIgnored
        // ۲) اعمال قالب‌های آموزش‌دیده: اول قالب‌های همین فرستنده، و اگر نتیجه
        // نداد، همه قالب‌های آموزش‌دیده. بانک‌ها گاهی از چند سرشماره پیامک
        // می‌فرستند و قالبِ یاد گرفته‌شده نباید فقط به یک سرشماره گره بخورد.
        var best: ExtractionResult? = null
        var bestTemplateId: Long? = null
        fun tryTemplates(list: List<ir.kharjyar.app.data.db.SmsTemplateEntity>) {
            for (t in list) {
                val rules = FieldRule.listFromJson(t.rulesJson)
                if (rules.isEmpty()) continue
                val r = Extractor.applyRules(sms.body, rules, t.amountUnit)
                if (r.amountRial != null && (best == null || rank(r) > rank(best!!))) {
                    best = r; bestTemplateId = t.id
                }
            }
        }
        tryTemplates(templateDao.enabledForSender(sms.sender))
        if (best == null || rank(best!!) < 3) {
            tryTemplates(templateDao.allEnabled().filter { it.sender != sms.sender })
        }
        // ۳) استخراج خودکار به عنوان جایگزین
        val auto = Extractor.autoExtract(sms.body)
        val chosen = when {
            best != null && rank(best!!) >= rank(auto) -> best!!
            else -> auto
        }
        val templateId = if (chosen === best) bestTemplateId else null

        // ۴) اعتبارسنجی: مبلغ یا جهت مبهم => صف بررسی؛ داده اشتباه قطعی ساخته نمی‌شود
        if (chosen.amountRial == null || chosen.amountRial <= 0 ||
            chosen.confidenceEnum() == Confidence.LOW ||
            chosen.directionEnum() == ExtractedDirection.UNKNOWN
        ) {
            smsDao.update(
                sms.copy(
                    status = SmsStatus.NEEDS_TEMPLATE,
                    matchedAccountId = accountId,
                    matchedTemplateId = templateId,
                    extractionJson = chosen.toJson(),
                    updatedAt = now()
                )
            )
            return ProcessOutcome.NeedsTemplate(sms.id)
        }

        // ۵) ساخت پیش‌نویس تراکنش (PENDING) — پیشنهاد است، نه ثبت قطعی
        val direction = if (chosen.directionEnum() == ExtractedDirection.DEPOSIT) TxDirection.DEPOSIT else TxDirection.WITHDRAW
        val interestDeposit = ir.kharjyar.app.core.sms.InterestSmsDetector.isInterest(sms.body) && direction == TxDirection.DEPOSIT
        val suggestedCategory = if(interestDeposit) categoryDao.allOnce().firstOrNull{it.name=="سود و سرمایه‌گذاری"}?.id
            ?: suggestCategory(sms.body, chosen.counterparty ?: "") else suggestCategory(sms.body, chosen.counterparty ?: "")
        val occurredAt = chosen.occurredAtMillis ?: sms.receivedAt
        return db.withTransaction {
            // The duplicate lookup and insert must be serialized, including concurrent SMS workers.
            val fresh = smsDao.byId(sms.id) ?: return@withTransaction ProcessOutcome.NotFound
            if (SmsClassifier.isOtp(fresh.body)) return@withTransaction ProcessOutcome.OtpIgnored
            if (fresh.status == SmsStatus.DONE || fresh.status == SmsStatus.DISMISSED || fresh.status == SmsStatus.DRAFT_READY || txDao.bySmsId(sms.id) != null)
                return@withTransaction ProcessOutcome.AlreadyProcessed
            if (accountDao.byId(accountId)?.archived != false) return@withTransaction ProcessOutcome.NeedsAccount(sms.id)
            val duplicate = if (balanceMatchSafe) txDao.findDuplicate(accountId,chosen.amountRial,direction,occurredAt,ref=chosen.refNumber.orEmpty(),balance=chosen.balanceRial) else null
            if (duplicate != null) {
                if (balanceMatchSafe) chosen.balanceRial?.let { balance -> recordBalanceSms(accountId, balance, occurredAt, sms.receivedAt, null,
                    pendingTxId = duplicate.id.takeIf { duplicate.status == TxStatus.PENDING }) }
                smsDao.update(sms.copy(status=SmsStatus.DONE,matchedAccountId=accountId,extractionJson=chosen.toJson(),updatedAt=now()))
                val reason=duplicate.description.ifBlank{duplicate.categoryId?.let{categoryDao.byId(it)?.name}.orEmpty()}
                return@withTransaction ProcessOutcome.DuplicateFound(sms.id,duplicate.id,reason)
            }
            val id = txDao.insert(
                TransactionEntity(
                    accountId = accountId,
                    amountRial = chosen.amountRial,
                    direction = direction,
                    nature = ir.kharjyar.app.core.transfer.VerifiedSmsTransfer.ordinaryNature(direction),
                    categoryId = suggestedCategory,
                    description = if(interestDeposit) "سود واریزشده سپرده" else "",
                    occurredAt = occurredAt,
                    recordedAt = now(),
                    timeIsApproximate = chosen.occurredAtMillis == null || chosen.dateText == null || chosen.timeText == null,
                    source = TxSource.SMS,
                    smsId = sms.id,
                    status = TxStatus.PENDING,
                    balanceAfterRial = chosen.balanceRial,
                    counterparty = chosen.counterparty ?: "",
                    refNumber = chosen.refNumber ?: "",
                    affectsBalanceWhilePending = balanceMatchSafe
                )
            )
            if (balanceMatchSafe) chosen.balanceRial?.let { balance -> recordBalanceSms(accountId, balance, occurredAt, sms.receivedAt, sms.id) }
            smsDao.update(
                sms.copy(
                    status = SmsStatus.DRAFT_READY,
                    matchedAccountId = accountId,
                    matchedTemplateId = templateId,
                    extractionJson = chosen.toJson(),
                    updatedAt = now()
                )
            )
            suggestVerifiedSmsTransfer(id)
            ProcessOutcome.DraftReady(sms.id, id)
        }
    }

    /** Recheck older pending drafts when opened; never reclassifies confirmed records. */
    suspend fun refreshSmsTransferSuggestion(txId: Long) {
        db.withTransaction { suggestVerifiedSmsTransfer(txId) }
    }

    /** Called inside the SMS write transaction; never rewrites confirmed or edited rows. */
    private suspend fun suggestVerifiedSmsTransfer(newId: Long) {
        val tx = txDao.byId(newId) ?: return
        if (tx.source != TxSource.SMS || tx.status != TxStatus.PENDING || tx.userEdited ||
            tx.transferGroupId != null || !tx.affectsBalanceWhilePending) return
        // Existing unedited drafts get the same default as newly received SMS messages.
        if (tx.nature == TxNature.UNKNOWN) {
            txDao.update(tx.copy(nature = ir.kharjyar.app.core.transfer.VerifiedSmsTransfer.ordinaryNature(tx.direction)))
        }
        val activeAccountIds = accountDao.allOnce().filter { !it.archived }.map { it.id }.toSet()
        val window = ir.kharjyar.app.core.transfer.VerifiedSmsTransfer.WINDOW_MS
        val rows = txDao.findSmsTransferCandidates(tx.amountRial, tx.occurredAt - window, tx.occurredAt + window)
            .filter { it.accountId in activeAccountIds }
        val evidence = rows.mapNotNull { row ->
            val sms = row.smsId?.let { smsDao.byId(it) } ?: return@mapNotNull null
            // Older drafts may mark a date without a time as exact; verify the original extraction.
            val extracted = sms.extractionJson?.let { ExtractionResult.fromJson(it) } ?: return@mapNotNull null
            if (extracted.dateText == null || extracted.timeText == null || extracted.occurredAtMillis != row.occurredAt) return@mapNotNull null
            ir.kharjyar.app.core.transfer.SmsTransferEvidence(row, sms.body)
        }
        val otherId = ir.kharjyar.app.core.transfer.VerifiedSmsTransfer.match(newId, evidence) ?: return
        val other = txDao.byId(otherId) ?: return
        val group = transferDao.insert(TransferGroupEntity(createdAt=now(), incomplete=false,
            note=ir.kharjyar.app.core.transfer.VerifiedSmsTransfer.GROUP_NOTE))
        txDao.update((txDao.byId(newId) ?: return).copy(nature=TxNature.TRANSFER, categoryId=null, transferGroupId=group))
        txDao.update(other.copy(nature=TxNature.TRANSFER, categoryId=null, transferGroupId=group))
    }

    /** تلاش دوباره برای پیامک‌های بی‌حساب پس از اضافه‌شدن نگاشت‌ها یا پشتیبانی بانک جدید. */
    suspend fun reprocessPendingAccounts(): List<ProcessOutcome> {
        val results = mutableListOf<ProcessOutcome>()
        for (sms in smsDao.listByStatus(listOf(SmsStatus.RAW, SmsStatus.NEEDS_ACCOUNT))) {
            results += processSms(sms.id)
        }
        return results
    }

    /**
     * پیامک‌هایی که منتظر قالب مانده‌اند را دوباره پردازش می‌کند.
     *
     * بعد از اینکه کاربر یک قالب را آموزش داد، دیگر نباید برای پیامک‌های
     * هم‌شکلِ در صف، دوباره همان پرسش‌ها تکرار شود.
     */
    suspend fun reprocessPending(): Int {
        var fixed = 0
        for (sms in smsDao.listByStatus(listOf(SmsStatus.NEEDS_TEMPLATE))) {
            val accountId = sms.matchedAccountId ?: continue
            val outcome = processWithAccount(sms, accountId)
            if (outcome is ProcessOutcome.DraftReady) fixed++
        }
        return fixed
    }

    private fun rank(r: ExtractionResult): Int = when (r.confidenceEnum()) {
        Confidence.HIGH -> 3
        Confidence.MEDIUM -> 2
        Confidence.LOW -> 1
    }

    suspend fun suggestCategory(text: String, counterparty: String): Long? {
        val rules = categoryDao.enabledRules().map {
            Rule(it.id, it.keyword, it.categoryId, it.priority, it.createdByUser)
        }
        return CategorySuggester.suggest(text, counterparty, rules)
    }

    /** Explicit opt-in for old or uncertain SMS drafts; normalize an old first-balance anchor. */
    suspend fun includeSmsDraftInBalance(txId: Long): Boolean = db.withTransaction {
        val tx = txDao.byId(txId) ?: return@withTransaction false
        val account = accountDao.byId(tx.accountId) ?: return@withTransaction false
        if (tx.status != TxStatus.PENDING || tx.source != TxSource.SMS) return@withTransaction false
        if (account.programBalanceOffsetRial == null && account.initialBalanceRial != null && tx.occurredAt < (account.initialBalanceAt ?: Long.MIN_VALUE)) return@withTransaction false
        if (!tx.affectsBalanceWhilePending) {
            releasePendingBalanceAnchor(tx)
            txDao.update(tx.copy(affectsBalanceWhilePending = true))
        }
        true
    }

    /** Dismissing an SMS draft also removes its provisional balance effect. */
    suspend fun dismissSms(smsId: Long): Long? = db.withTransaction {
        val sms = smsDao.byId(smsId) ?: return@withTransaction null
        val tx = txDao.bySmsId(smsId)?.takeIf { it.status == TxStatus.PENDING }
        if (tx != null) trashTransactions(listOf(tx.id))
        smsDao.update(sms.copy(status = SmsStatus.DISMISSED, updatedAt = now()))
        tx?.id
    }

    suspend fun undoDismissSms(smsId: Long, previousStatus: Int, draftId: Long?): Boolean = db.withTransaction {
        val sms = smsDao.byId(smsId) ?: return@withTransaction false
        if (sms.status != SmsStatus.DISMISSED) return@withTransaction false
        if (draftId != null) {
            val tx = txDao.byIdIncludingTrash(draftId) ?: return@withTransaction false
            if (tx.status != TxStatus.PENDING || tx.smsId != smsId || tx.deletedAt == null) return@withTransaction false
            if (restoreTransactions(listOf(draftId)) != 1) return@withTransaction false
        }
        smsDao.update(sms.copy(status = previousStatus, updatedAt = now()))
        true
    }

    /** Soft-delete atomically, including legacy drafts embedded in the old first-SMS balance. */
    suspend fun trashTransactions(ids: List<Long>) {
        if (ids.isEmpty()) return
        db.withTransaction {
            val removed = ids.toSet()
            ids.distinct().forEach { id ->
                var tx = txDao.byId(id) ?: return@forEach
                val group = tx.transferGroupId?.let { transferDao.byId(it) }
                if (group?.note == ir.kharjyar.app.core.transfer.VerifiedSmsTransfer.GROUP_NOTE) {
                    val remaining = txDao.allOnce().filter { it.id != id && it.id !in removed && it.transferGroupId == group.id }
                    if (remaining.isNotEmpty()) {
                        remaining.filter { it.status == TxStatus.PENDING && !it.userEdited }
                            .forEach { txDao.update(it.copy(nature=ir.kharjyar.app.core.transfer.VerifiedSmsTransfer.ordinaryNature(it.direction), transferGroupId=null)) }
                        if (tx.status == TxStatus.PENDING && !tx.userEdited) {
                            tx = tx.copy(nature=ir.kharjyar.app.core.transfer.VerifiedSmsTransfer.ordinaryNature(tx.direction), transferGroupId=null)
                            txDao.update(tx)
                        }
                        transferDao.update(group.copy(incomplete=true))
                    }
                }
                val account = accountDao.byId(tx.accountId)
                if (account != null && ir.kharjyar.app.core.balance.AccountBalance.anchorMatchesPending(account.firstBalanceSmsId, tx)) {
                    releasePendingBalanceAnchor(tx)
                    // The old basis contained this draft; after normalization it can be restored normally.
                    txDao.update(tx.copy(affectsBalanceWhilePending = true))
                }
                if (tx.status == TxStatus.PENDING) tx.smsId?.let { smsId ->
                    smsDao.byId(smsId)?.takeIf { it.status == SmsStatus.DRAFT_READY }?.let {
                        smsDao.update(it.copy(status = SmsStatus.DISMISSED, updatedAt = now()))
                    }
                }
            }
            txDao.deleteAll(ids)
        }
    }

    /** Undo/restore by ID, not by replacing a potentially stale snapshot. */
    suspend fun restoreTransactions(ids: List<Long>): Int = db.withTransaction {
        val rows = ids.distinct().mapNotNull { txDao.byIdIncludingTrash(it) }.filter { it.deletedAt != null }
        // A transfer pair must not be restored halfway if either row belongs to an unpaid loan.
        if (rows.any { db.loanDao().unpaidInstallmentLinks(it.id) > 0 }) return@withTransaction 0
        rows.forEach { tx ->
            txDao.restoreFromTrash(tx.id)
            if (tx.status == TxStatus.PENDING) tx.smsId?.let { smsId ->
                smsDao.byId(smsId)?.takeIf { it.status == SmsStatus.DISMISSED }?.let {
                    smsDao.update(it.copy(status = SmsStatus.DRAFT_READY, updatedAt = now()))
                }
            }
        }
        rows.size
    }

    /**
     * اعلان ممکن است بعد از ثبت دستی همان تراکنش هنوز در نوار اعلان مانده باشد.
     * پیش‌نویس پیامکی تکراری را اتمیک حذف و شناسه تراکنش ثبت‌شده را برمی‌گرداند.
     */
    suspend fun resolvePendingDuplicate(txId:Long):Long? {
        var existingId:Long?=null
        db.withTransaction {
            val pending=txDao.byId(txId)?:return@withTransaction
            if(pending.status!=TxStatus.PENDING)return@withTransaction
            val duplicate=txDao.findConfirmedDuplicateExcluding(
                pending.id,pending.accountId,pending.amountRial,pending.direction,pending.occurredAt,
                ref=pending.refNumber,balance=pending.balanceAfterRial
            )?:return@withTransaction
            trashTransactions(listOf(pending.id))
            pending.smsId?.let { sid ->
                smsDao.byId(sid)?.let { smsDao.update(it.copy(status=SmsStatus.DONE,updatedAt=now())) }
            }
            existingId=duplicate.id
        }
        return existingId
    }

    /**
     * تأیید کاربر؛ فقط گروه انتقال دارای شواهد یا ثبت دستی صریح حفظ می‌شود.
     */
    suspend fun confirmTransaction(
        txId: Long,
        accountId: Long,
        amountRial: Long,
        direction: Int,
        nature: Int,
        categoryId: Long?,
        description: String,
        occurredAt: Long,
        counterpartAccountId: Long? = null,
        existingCounterpartId: Long? = null
    ): Long? {
        var groupId: Long? = null
        db.withTransaction {
            val tx = txDao.byId(txId) ?: error("تراکنش پیدا نشد")
            if (db.loanDao().otherPrincipalLinks(txId, 0L) > 0) {
                require(amountRial == tx.amountRial && direction == tx.direction && nature != TxNature.TRANSFER && accountId == tx.accountId) {
                    "این تراکنش به وام متصل است؛ برای تغییر مبلغ یا حساب ابتدا وام را بررسی کنید"
                }
            }
            val opposite = if (direction == TxDirection.DEPOSIT) TxDirection.WITHDRAW else TxDirection.DEPOSIT
            val wantsCounterpart = counterpartAccountId != null || existingCounterpartId != null
            require(!wantsCounterpart || nature == TxNature.TRANSFER) { "نوع تراکنش باید انتقال باشد" }
            require(!(counterpartAccountId != null && existingCounterpartId != null)) { "فقط یک روش برای حساب مقابل انتخاب کنید" }
            val linked = existingCounterpartId?.let { id ->
                val other = txDao.byId(id) ?: error("تراکنش حساب مقابل پیدا نشد")
                require(other.id != tx.id && other.accountId != accountId && other.amountRial == amountRial && other.direction == opposite) { "حساب، مبلغ یا جهت تراکنش مقابل درست نیست" }
                if (other.transferGroupId != null) {
                    val members = txDao.allOnce().filter { it.transferGroupId == other.transferGroupId }
                    require(members.size == 1) { "تراکنش مقابل از قبل به انتقال دیگری متصل است" }
                }
                other
            }
            counterpartAccountId?.let { otherId ->
                require(otherId != accountId && accountDao.byId(otherId)?.archived == false) { "حساب مقابل معتبر نیست" }
                require(txDao.findDuplicate(otherId, amountRial, opposite, occurredAt, ref = "", balance = null) == null) { "تراکنش مشابهی در حساب مقابل وجود دارد؛ آن را انتخاب کنید یا سمت مقابل را ثبت نکنید" }
            }
            if (wantsCounterpart && tx.transferGroupId != null) {
                require(txDao.allOnce().count { it.transferGroupId == tx.transferGroupId } == 1) { "این انتقال از قبل طرف مقابل دارد" }
            }
            val oldGroup = tx.transferGroupId?.let { transferDao.byId(it) }
            val changedTransfer = nature != TxNature.TRANSFER || accountId != tx.accountId ||
                amountRial != tx.amountRial || direction != tx.direction ||
                kotlin.math.abs(occurredAt - tx.occurredAt) >= 60_000L
            if (oldGroup != null && changedTransfer) {
                // Unlink a changed side. Never overwrite a confirmed or explicitly edited counterpart.
                val others = txDao.allOnce().filter { it.id != tx.id && it.transferGroupId == oldGroup.id }
                if (oldGroup.note == ir.kharjyar.app.core.transfer.VerifiedSmsTransfer.GROUP_NOTE) {
                    others.filter { it.status == TxStatus.PENDING && !it.userEdited }.forEach {
                        txDao.update(it.copy(nature=ir.kharjyar.app.core.transfer.VerifiedSmsTransfer.ordinaryNature(it.direction), transferGroupId=null))
                    }
                }
                transferDao.update(oldGroup.copy(incomplete=true))
            }
            releasePendingBalanceAnchor(tx)
            var updated = tx.copy(
                accountId = accountId,
                amountRial = amountRial,
                direction = direction,
                nature = nature,
                categoryId = if (nature == TxNature.TRANSFER) null else categoryId,
                description = description,
                occurredAt = occurredAt,
                transferGroupId = if (changedTransfer) null else tx.transferGroupId,
                status = TxStatus.CONFIRMED,
                userEdited = true
            )
            if (nature == TxNature.TRANSFER) {
                groupId = updated.transferGroupId
                if (groupId == null) {
                    // A manual selection is not evidence that two equal movements are the same transfer.
                    groupId = transferDao.insert(TransferGroupEntity(createdAt=now(), incomplete=true))
                    updated = updated.copy(transferGroupId=groupId)
                }
            }
            if (nature == TxNature.TRANSFER && wantsCounterpart) {
                val gid = requireNotNull(groupId)
                val accountTitle = accountDao.byId(accountId)?.title ?: "حساب دیگر"
                if (linked != null) {
                    txDao.update(linked.copy(nature = TxNature.TRANSFER, categoryId = null, transferGroupId = gid, userEdited = true))
                } else {
                    txDao.insert(TransactionEntity(accountId = requireNotNull(counterpartAccountId), amountRial = amountRial,
                        direction = opposite, nature = TxNature.TRANSFER, description = description,
                        occurredAt = occurredAt, recordedAt = now(), source = TxSource.MANUAL,
                        status = TxStatus.CONFIRMED, transferGroupId = gid, counterparty = accountTitle, userEdited = true))
                }
                transferDao.byId(gid)?.let { transferDao.update(it.copy(incomplete = false)) }
            }
            txDao.update(updated)
            // پیامک منبع => DONE
            tx.smsId?.let { sid ->
                smsDao.byId(sid)?.let { smsDao.update(it.copy(status = SmsStatus.DONE, updatedAt = now())) }
            }
        }
        return groupId
    }

    /**
     * ثبت سمت انتقال بدون حدس‌زدن طرف مقابل بر اساس مبلغ و زمان.
     */
    private suspend fun unpairedTransferGroup(): Long {
        // A single manual transfer has no verifiable counterpart. Do not pair on amount/time alone.
        return transferDao.insert(TransferGroupEntity(createdAt = now(), incomplete = true))
    }

    /**
     * پس از هر ثبت قطعی، آخرین مانده‌ای را که خود بانک در پیامک همان حساب اعلام
     * کرده دوباره می‌خواند. نبود مجوز/پیامک یا خطای خواندن نباید ثبت تراکنش را خراب کند.
     */
    suspend fun refreshAccountBalanceSnapshot(accountId: Long) {
        val appContext = context ?: return
        runCatching {
            val account = accountDao.byId(accountId) ?: return@runCatching
            val accounts = accountDao.allOnce()
            val mappings = accountDao.allSenders()
            val sms = BankBalanceRefreshService.latest(appContext, account, accounts, mappings) ?: return@runCatching
            saveBalanceSnapshotIfNewer(account.id, sms)

        }
    }

    suspend fun saveBalanceSnapshotIfNewer(accountId: Long, sms: ir.kharjyar.app.core.sms.LatestAccountBalanceSms) {
        db.withTransaction {
            val dao = db.bankBalanceSnapshotDao()
            val previous = dao.byAccount(accountId)
            if (previous == null || sms.occurredAt >= previous.messageAt) {
                dao.upsert(BankBalanceSnapshotEntity(accountId, sms.balanceRial, sms.occurredAt, sms.smsId))
            }
        }
    }

    /** ثبت دستی تراکنش. */
    suspend fun addManualTransaction(
        accountId: Long,
        amountRial: Long,
        direction: Int,
        nature: Int,
        categoryId: Long?,
        description: String,
        occurredAt: Long,
        counterparty: String = ""
    ): Long {
        var id = 0L
        db.withTransaction {
            var tx = TransactionEntity(
                accountId = accountId,
                amountRial = amountRial,
                direction = direction,
                nature = nature,
                categoryId = categoryId,
                description = description,
                occurredAt = occurredAt,
                recordedAt = now(),
                source = TxSource.MANUAL,
                status = TxStatus.CONFIRMED,
                counterparty = counterparty,
                userEdited = true
            )
            id = txDao.insert(tx)
            if (nature == TxNature.TRANSFER) {
                val gid = unpairedTransferGroup()
                if (gid != null) {
                    txDao.update(tx.copy(id = id, transferGroupId = gid))
                }
            }
        }
        refreshAccountBalanceSnapshot(accountId)
        return id
    }

    /** Create one manual side and optionally connect/create its counterpart atomically. */
    suspend fun addManualTransferWithCounterpart(accountId: Long, amountRial: Long, direction: Int,
        description: String, occurredAt: Long, counterpartAccountId: Long?, existingCounterpartId: Long?): Long {
        require(amountRial > 0)
        return db.withTransaction {
            require(accountDao.byId(accountId)?.archived == false) { "حساب انتخاب‌شده معتبر نیست" }
            val id = txDao.insert(TransactionEntity(accountId = accountId, amountRial = amountRial,
                direction = direction, nature = TxNature.TRANSFER, description = description,
                occurredAt = occurredAt, recordedAt = now(), source = TxSource.MANUAL,
                status = TxStatus.PENDING, userEdited = true))
            confirmTransaction(id, accountId, amountRial, direction, TxNature.TRANSFER, null,
                description, occurredAt, counterpartAccountId, existingCounterpartId)
            id
        }
    }

    /**
     * انتقال بین دو حساب خود کاربر؛ هر دو سمت در یک تراکنش دیتابیس ساخته می‌شوند.
     * سمت مبدأ برداشت و سمت مقصد واریز است و هر دو یک transferGroupId مشترک دارند.
     */
    suspend fun addInternalTransfer(
        fromAccountId: Long,
        toAccountId: Long,
        amountRial: Long,
        description: String,
        occurredAt: Long
    ): Pair<Long, Long> {
        require(fromAccountId != toAccountId) { "مبدأ و مقصد انتقال یکسان است" }
        require(amountRial > 0) { "مبلغ انتقال باید مثبت باشد" }
        var outgoingId = 0L
        var incomingId = 0L
        db.withTransaction {
            val fromTitle = accountDao.byId(fromAccountId)?.title ?: "مبدأ"
            val toTitle = accountDao.byId(toAccountId)?.title ?: "مقصد"
            val reason = description.trim().takeIf { it.isNotBlank() }?.let { " — بابت $it" } ?: ""
            val outgoingDescription = "انتقال وجه به حساب $toTitle$reason"
            val incomingDescription = "انتقال وجه از حساب $fromTitle$reason"
            val groupId = transferDao.insert(
                TransferGroupEntity(createdAt = now(), incomplete = false, note = "انتقال دستی بین حساب‌های کاربر")
            )
            val common = TransactionEntity(
                accountId = fromAccountId,
                amountRial = amountRial,
                direction = TxDirection.WITHDRAW,
                nature = TxNature.TRANSFER,
                categoryId = null,
                description = outgoingDescription,
                occurredAt = occurredAt,
                recordedAt = now(),
                source = TxSource.MANUAL,
                status = TxStatus.CONFIRMED,
                transferGroupId = groupId,
                userEdited = true
            )
            outgoingId = txDao.insert(common.copy(counterparty = "حساب دیگر من"))
            incomingId = txDao.insert(
                common.copy(
                    id = 0,
                    accountId = toAccountId,
                    direction = TxDirection.DEPOSIT,
                    description = incomingDescription,
                    counterparty = "حساب دیگر من"
                )
            )
        }
        refreshAccountBalanceSnapshot(fromAccountId)
        refreshAccountBalanceSnapshot(toAccountId)
        return outgoingId to incomingId
    }

    /** خلاصه مالی یک بازه: انتقال داخلی در جمع درآمد/هزینه حساب نمی‌شود. */
    data class Summary(
        val incomeRial: Long,
        val expenseRial: Long,
        val pendingCount: Int,
        val pendingIncomeRial: Long,
        val pendingExpenseRial: Long
    ) {
        val netRial: Long get() = incomeRial - expenseRial
    }

    /** @param accountId اگر داده شود، خلاصه فقط برای همان حساب محاسبه می‌شود. */
    suspend fun summary(from: Long, to: Long, accountId: Long? = null): Summary {
        // منطق جمع‌زدن در TxSummarizer است تا صفحه خانه و ویجت دقیقاً یک محاسبه داشته باشند.
        val s = TxSummarizer.summarize(txDao.listRange(from, to), accountId)
        return Summary(s.incomeRial, s.expenseRial, s.pendingCount, s.pendingIncomeRial, s.pendingExpenseRial)
    }

    /** بازه ماه شمسی جاری. */
    fun currentPersianMonthRange(): Pair<Long, Long> {
        val today = PersianDate.today()
        val first = today.firstOfMonth()
        return first.startOfDayMillis() to today.lastOfMonth().endOfDayMillisExclusive()
    }

    private fun now() = System.currentTimeMillis()
}
