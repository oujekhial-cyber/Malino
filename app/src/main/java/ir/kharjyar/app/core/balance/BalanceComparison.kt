package ir.kharjyar.app.core.balance

/** Compares the displayed program estimate to the last reported SMS snapshot, not the live bank balance. */
enum class BalanceComparison { MATCH, MISMATCH, UNKNOWN }

fun compareBalances(programRial: Long?, smsRial: Long?): BalanceComparison = when {
    programRial == null || smsRial == null -> BalanceComparison.UNKNOWN
    programRial == smsRial -> BalanceComparison.MATCH
    else -> BalanceComparison.MISMATCH
}

/** Direction is based on comparison, not subtraction, so even extreme values cannot overflow. */
fun balanceDifferenceDirection(programRial: Long?, smsRial: Long?): String? = when {
    programRial == null || smsRial == null || programRial == smsRial -> null
    programRial > smsRial -> "مانده برآوردی برنامه بیشتر از مانده پیامکی است"
    else -> "مانده برآوردی برنامه کمتر از مانده پیامکی است"
}
