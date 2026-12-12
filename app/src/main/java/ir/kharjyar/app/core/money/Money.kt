package ir.kharjyar.app.core.money

import ir.kharjyar.app.core.text.Digits

/** واحد نمایش پول. ذخیره‌سازی همیشه به ریال و از نوع Long است. */
enum class MoneyUnit { RIAL, TOMAN }

object Money {

    /** تبدیل تومان به ریال (دقیق). */
    fun tomanToRial(toman: Long): Long = Math.multiplyExact(toman, 10L)

    /** بخش تومانی یک مبلغ ریالی (بدون گردکردن مخفی). */
    fun rialToTomanWhole(rial: Long): Long = rial / 10

    /** باقی‌مانده ریالی هنگام نمایش تومان. */
    fun rialToTomanRemainder(rial: Long): Long = rial % 10

    /**
     * قالب‌بندی مبلغ ریالی برای نمایش.
     *
     * در واحد تومان، رقم آخرِ ریالی نمایش داده نمی‌شود چون برای کاربر معنایی ندارد
     * و فقط عدد را شلوغ می‌کند. مقدار ذخیره‌شده همچنان ریال کامل است و همه
     * محاسبه‌ها (جمع، مانده، گزارش) روی همان عدد دقیق انجام می‌شود؛ یعنی چیزی
     * گرد نمی‌شود، فقط نمایش داده نمی‌شود.
     */
    fun format(rial: Long, unit: MoneyUnit, withUnit: Boolean = true): String {
        return when (unit) {
            MoneyUnit.RIAL -> {
                val body = Digits.group(rial)
                if (withUnit) "$body ریال" else body
            }
            MoneyUnit.TOMAN -> {
                val body = Digits.group(rialToTomanWhole(rial))
                if (withUnit) "$body تومان" else body
            }
        }
    }

    /** Display both compared balances in rials when whole-toman formatting would hide their difference. */
    fun comparisonDisplayUnit(programRial: Long?, smsRial: Long?, unit: MoneyUnit): MoneyUnit =
        if (unit == MoneyUnit.TOMAN && programRial != null && smsRial != null &&
            programRial != smsRial && rialToTomanWhole(programRial) == rialToTomanWhole(smsRial)) MoneyUnit.RIAL
        else unit

    /** Exact absolute difference, without overflow or hiding a nonzero rial remainder. */
    fun formatDifference(firstRial: Long, secondRial: Long, unit: MoneyUnit): String {
        val difference = java.math.BigInteger.valueOf(firstRial).subtract(java.math.BigInteger.valueOf(secondRial)).abs()
        val ten = java.math.BigInteger.TEN
        val showToman = unit == MoneyUnit.TOMAN && difference.remainder(ten) == java.math.BigInteger.ZERO
        val value = if (showToman) difference.divide(ten) else difference
        val grouped = value.toString().reversed().chunked(3).joinToString("،").reversed()
        return Digits.toPersian(grouped) + if (showToman) " تومان" else " ریال"
    }

    /** مبلغ واردشده توسط کاربر (با واحد نمایش فعلی) به ریال. */
    fun inputToRial(input: String, unit: MoneyUnit): Long? {
        val value = Digits.parseAmount(input) ?: return null
        return when (unit) {
            MoneyUnit.RIAL -> value
            MoneyUnit.TOMAN -> tomanToRial(value)
        }
    }
}
