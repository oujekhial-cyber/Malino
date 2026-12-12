package ir.kharjyar.app.core.nlp

import ir.kharjyar.app.core.money.MoneyUnit
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.TxDirection
import ir.kharjyar.app.data.db.TxNature
import ir.kharjyar.commands.PersianCommandEngine

/** One missing slot at a time; answers update only the draft and never persist a transaction. */
enum class MissingVoiceField { AMOUNT, DIRECTION, ACCOUNT, DESTINATION, CATEGORY, DATE }
object SmartVoiceFollowUp {
    private val guards = PersianCommandEngine()
    fun next(p: ParsedTransaction): MissingVoiceField? = when {
        p.amountRial == null || p.amountRial <= 0 -> MissingVoiceField.AMOUNT
        p.warnings.any { it.contains("نوع تراکنش") } -> MissingVoiceField.DIRECTION
        p.accountId == null -> MissingVoiceField.ACCOUNT
        p.nature == TxNature.TRANSFER && (p.warnings.any { it.contains("مقصد انتقال مشخص نشد") } || (p.transferToOwn && (p.targetAccountId == null || p.targetAccountId == p.accountId))) -> MissingVoiceField.DESTINATION
        p.nature != TxNature.TRANSFER && p.categoryId == null -> MissingVoiceField.CATEGORY
        !p.dateExplicit && !p.dateAssumedToday -> MissingVoiceField.DATE
        else -> null
    }
    fun question(field: MissingVoiceField): String = when (field) {
        MissingVoiceField.AMOUNT -> "مبلغ تراکنش چقدر بود؟"
        MissingVoiceField.DIRECTION -> "این تراکنش واریز بود یا برداشت؟"
        MissingVoiceField.ACCOUNT -> "با کدام حساب پرداخت کردید یا مبلغ را دریافت کردید؟"
        MissingVoiceField.DESTINATION -> "مقصد کدام حساب است؟ حساب خودتان یا شخص دیگر؟"
        MissingVoiceField.CATEGORY -> "این تراکنش مربوط به کدام دسته‌بندی است؟"
        MissingVoiceField.DATE -> "تاریخ دقیق تراکنش چه روزی بود؟"
    }
    fun apply(p: ParsedTransaction, field: MissingVoiceField, response: String, accounts: List<ParserAccount>, categories: List<ParserCategory>, defaultUnit: MoneyUnit): ParsedTransaction? {
        if (response.isBlank() || guards.isExplicitlyNegated(response) || guards.hasHypotheticalContext(response) || guards.hasQuestionContext(response)) return null
        val text = Digits.normalizeForMatch(response).trim()
        return when (field) {
            MissingVoiceField.ACCOUNT, MissingVoiceField.DESTINATION -> {
                if (field == MissingVoiceField.DESTINATION && listOf("شخص دیگر", "حساب دیگران", "حساب دوستم").any { text.contains(it) }) {
                    p.copy(transferToOwn=false, targetAccountId=null, targetAccountTitle=null, warnings=p.warnings.filterNot { it.contains("مقصد انتقال مشخص نشد") })
                } else {
                    val account = AccountNameResolver.candidates(text, accounts).singleOrNull() ?: return null
                    if (field == MissingVoiceField.ACCOUNT) p.copy(accountId=account.id, accountTitle=account.title, warnings=p.warnings.filterNot { it.contains("حساب مشخص نشد") || it.contains("هنوز حسابی") })
                    else if (account.id != p.accountId) p.copy(targetAccountId=account.id, targetAccountTitle=account.title, transferToOwn=true, warnings=p.warnings.filterNot { it.contains("مقصد انتقال مشخص نشد") }) else null
                }
            }
            MissingVoiceField.AMOUNT -> {
                val amount = PersianNumbers.parseFirst(text)?.takeIf { it > 0 } ?: return null
                val unit = when { text.contains("تومان") || text.contains("تومن") -> MoneyUnit.TOMAN; text.contains("ریال") -> MoneyUnit.RIAL; else -> defaultUnit }
                val rial = try { if (unit == MoneyUnit.TOMAN) Math.multiplyExact(amount, 10L) else amount } catch (_: ArithmeticException) { return null }
                p.copy(amountRial=rial, warnings=p.warnings.filterNot { it.contains("مبلغ پیدا نشد") })
            }
            MissingVoiceField.DIRECTION -> {
                val deposit = listOf("واریز", "دریافت").any { text.contains(it) }
                val withdrawal = listOf("برداشت", "پرداخت", "خرید").any { text.contains(it) }
                when {
                    deposit && !withdrawal -> p.copy(direction=TxDirection.DEPOSIT,nature=TxNature.INCOME,warnings=p.warnings.filterNot { it.contains("نوع تراکنش") })
                    withdrawal && !deposit -> p.copy(direction=TxDirection.WITHDRAW,nature=TxNature.EXPENSE,warnings=p.warnings.filterNot { it.contains("نوع تراکنش") })
                    else -> null
                }
            }
            MissingVoiceField.CATEGORY -> {
                val name = text.removePrefix("دسته بندی ").trim()
                val cat = categories.filter { Digits.normalizeForMatch(it.name).trim() == name }.singleOrNull() ?: return null
                p.copy(categoryId=cat.id, categoryName=cat.name, warnings=p.warnings.filterNot { it.contains("دسته") })
            }
            MissingVoiceField.DATE -> {
                val answer = TransactionParser.parse(response, emptyList(), emptyList(), defaultUnit)
                if (!answer.dateExplicit) null else p.copy(date=answer.date,dateExplicit=true,dateAssumedToday=false)
            }
        }
    }
}
