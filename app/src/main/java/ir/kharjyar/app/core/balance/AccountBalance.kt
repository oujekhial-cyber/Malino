package ir.kharjyar.app.core.balance

import ir.kharjyar.app.data.db.AccountEntity
import ir.kharjyar.app.data.db.TransactionEntity
import ir.kharjyar.app.data.db.TxDirection
import ir.kharjyar.app.data.db.TxStatus

/** منبع محاسبه مانده برآوردی. */
enum class BalanceSource {
    /** موجودی اولیهٔ ثبت‌شده توسط کاربر + تراکنش‌های تأییدشده. */
    INITIAL_PLUS_TX,

    /** آخرین ماندهٔ اعلام‌شده در پیامک بانک + تراکنش‌های تأییدشدهٔ بعد از آن. */
    SMS_BALANCE,

    /** موجودی اولیه ثبت نشده و مانده از خالص تراکنش‌های قطعی برنامه محاسبه شده است. */
    TRANSACTIONS_ONLY,

    /** هیچ مبنایی و هیچ تراکنش قطعی وجود ندارد. */
    NONE
}

/**
 * ماندهٔ برآوردی یک حساب.
 * @param rial مقدار برآوردی به ریال (اگر [source] برابر NONE باشد، null).
 * @param asOf زمان مبنای محاسبه (زمان ثبت موجودی اولیه یا زمان پیامک مانده).
 * @param confirmedOnly آیا مانده فقط از تراکنش‌های قطعی محاسبه شده است.
 * @param includedPendingCount تعداد پیش‌نویس‌های پیامکی که در مانده برآوردی لحاظ شده‌اند.
 */
data class EstimatedBalance(
    val rial: Long?,
    val source: BalanceSource,
    val asOf: Long?,
    val pendingCount: Int = 0,
    val confirmedOnly: Boolean = true,
    val includedPendingCount: Int = 0
) {
    /** برچسب فارسی منبع، برای نمایش شفاف روی کارت داشبورد. */
    fun sourceLabel(): String = when (source) {
        BalanceSource.INITIAL_PLUS_TX -> if (includedPendingCount > 0) "مبنا + تراکنش‌های قطعی و پیامک‌های در انتظار تکمیل" else "مبنای ثبت‌شده + تراکنش‌های تأییدشده"
        BalanceSource.SMS_BALANCE -> "آخرین مانده پیامک بانک + تراکنش‌های بعد"
        BalanceSource.TRANSACTIONS_ONLY -> if (includedPendingCount > 0) "خالص تراکنش‌های قطعی و پیامک‌های در انتظار تکمیل" else "خالص تراکنش‌های تأییدشده برنامه"
        BalanceSource.NONE -> "مبنای محاسبه ثبت نشده"
    }
}

object AccountBalance {

    /** اثر یک تراکنش روی مانده: واریز مثبت، برداشت منفی. */
    private fun signed(tx: TransactionEntity): Long =
        if (tx.direction == TxDirection.DEPOSIT) tx.amountRial else -tx.amountRial

    private fun isBalanceCandidate(tx: TransactionEntity): Boolean =
        tx.status == TxStatus.CONFIRMED || (tx.status == TxStatus.PENDING && tx.affectsBalanceWhilePending)

    /** Shared by the displayed calculation and its explanation; legacy anchors already contain their draft. */
    fun includedInEstimate(account: AccountEntity, tx: TransactionEntity): Boolean =
        tx.accountId == account.id && tx.deletedAt == null && isBalanceCandidate(tx) &&
            !anchorMatchesPending(account.firstBalanceSmsId, tx) &&
            (account.programBalanceOffsetRial != null || account.initialBalanceRial == null ||
                tx.occurredAt >= (account.initialBalanceAt ?: Long.MIN_VALUE))

    /** Confirmed movements and eligible SMS drafts affect the balance exactly once. */
    fun estimate(account: AccountEntity, transactions: List<TransactionEntity>): EstimatedBalance {
        val mine = transactions.filter { it.accountId == account.id && it.deletedAt == null }
        val included = mine.filter { includedInEstimate(account, it) }
        val pendingCount = mine.count { it.status == TxStatus.PENDING }
        val includedPending = included.count { it.status == TxStatus.PENDING }
        val offset = account.programBalanceOffsetRial
        if (offset != null) return EstimatedBalance(
            offset + included.sumOf { signed(it) }, BalanceSource.INITIAL_PLUS_TX,
            account.initialBalanceAt, pendingCount, includedPending == 0, includedPending
        )
        if (account.initialBalanceRial != null) return EstimatedBalance(
            account.initialBalanceRial + included.sumOf { signed(it) }, BalanceSource.INITIAL_PLUS_TX,
            account.initialBalanceAt, pendingCount, includedPending == 0, includedPending
        )
        if (included.isNotEmpty()) return EstimatedBalance(
            included.sumOf { signed(it) }, BalanceSource.TRANSACTIONS_ONLY,
            included.minOfOrNull { it.occurredAt }, pendingCount, includedPending == 0, includedPending
        )
        return EstimatedBalance(null, BalanceSource.NONE, null, pendingCount)
    }

    /** Negative markers below -1 bind an anchor to a pre-existing pending transaction. */
    fun pendingTransactionAnchor(txId: Long): Long = -txId - 1L

    fun anchorMatchesPending(marker: Long, tx: TransactionEntity): Boolean =
        tx.status == TxStatus.PENDING && ((tx.smsId != null && marker == tx.smsId) ||
            (marker < -1L && marker == pendingTransactionAnchor(tx.id)))

    fun releaseAnchorOffset(offset: Long, tx: TransactionEntity): Long = offset - signed(tx)

    /** Adjust just the original basis; all subsequent changes remain reflected in the balance. */
    fun correctedAnchorOffset(offset: Long, original: Long, revised: Long): Long? =
        try { Math.addExact(offset, Math.subtractExact(revised, original)) } catch (_: ArithmeticException) { null }

    /** Fix the bank balance at the message time while retaining later confirmed activity. */
    fun offsetAtSms(accountId: Long, balance: Long, at: Long, transactions: List<TransactionEntity>): Long =
        balance - transactions.asSequence().filter {
            it.accountId == accountId && it.deletedAt == null && isBalanceCandidate(it) && it.occurredAt <= at
        }.sumOf { signed(it) }

    /** Freeze the old displayed balance while preserving the effect of every active transaction. */
    fun legacyOffset(account: AccountEntity, transactions: List<TransactionEntity>): Long? {
        val active = transactions.filter { it.accountId == account.id && it.deletedAt == null }
        val oldBalance = legacyEstimate(account, active).rial ?: return null
        return oldBalance - active.filter { isBalanceCandidate(it) && !anchorMatchesPending(account.firstBalanceSmsId, it) }.sumOf { signed(it) }
    }

    /** Previous algorithm, used only for migrating existing accounts and old backups. */
    private fun legacyEstimate(account: AccountEntity, transactions: List<TransactionEntity>): EstimatedBalance {
        val mine = transactions.filter { it.accountId == account.id }
        val confirmed = mine.filter { it.status == TxStatus.CONFIRMED }
        val pendingCount = mine.count { it.status != TxStatus.CONFIRMED }

        val latestSms = confirmed
            .filter { it.balanceAfterRial != null }
            .maxByOrNull { it.occurredAt }

        val initialAt = account.initialBalanceAt
        val initialRial = account.initialBalanceRial

        val useSms = latestSms != null &&
            (initialRial == null || initialAt == null || latestSms.occurredAt >= initialAt)

        return when {
            useSms -> {
                val base = latestSms!!.balanceAfterRial!!
                val after = confirmed
                    .filter { it.occurredAt > latestSms.occurredAt || (it.occurredAt == latestSms.occurredAt && it.id > latestSms.id) }
                    .sumOf { signed(it) }
                EstimatedBalance(base + after, BalanceSource.SMS_BALANCE, latestSms.occurredAt, pendingCount)
            }

            initialRial != null -> {
                val from = initialAt ?: Long.MIN_VALUE
                val delta = confirmed.filter { it.occurredAt >= from }.sumOf { signed(it) }
                EstimatedBalance(initialRial + delta, BalanceSource.INITIAL_PLUS_TX, initialAt, pendingCount)
            }

            confirmed.isNotEmpty() -> EstimatedBalance(
                confirmed.sumOf { signed(it) },
                BalanceSource.TRANSACTIONS_ONLY,
                confirmed.minOfOrNull { it.occurredAt },
                pendingCount
            )

            else -> EstimatedBalance(null, BalanceSource.NONE, null, pendingCount)
        }
    }
}
