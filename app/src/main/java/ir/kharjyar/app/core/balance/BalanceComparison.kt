package ir.kharjyar.app.core.balance

/** Compares the displayed program estimate to the last reported SMS snapshot, not the live bank balance. */
enum class BalanceComparison { MATCH, MISMATCH, UNKNOWN }

fun compareBalances(programRial: Long?, smsRial: Long?): BalanceComparison = when {
    programRial == null || smsRial == null -> BalanceComparison.UNKNOWN
    programRial == smsRial -> BalanceComparison.MATCH
    else -> BalanceComparison.MISMATCH
}
