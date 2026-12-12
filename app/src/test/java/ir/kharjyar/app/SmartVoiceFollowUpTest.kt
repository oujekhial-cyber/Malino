package ir.kharjyar.app

import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.money.MoneyUnit
import ir.kharjyar.app.core.nlp.*
import org.junit.Assert.*
import org.junit.Test

class SmartVoiceFollowUpTest {
    private val accounts = listOf(ParserAccount(1, "روزمره", "بانک ملی"), ParserAccount(2, "پس انداز", "بانک ملی"))
    private val categories = listOf(ParserCategory(10, "مواد غذایی و سوپرمارکت"))
    private val today = PersianDate(1405, 7, 2)
    private fun parse(text: String, a: List<ParserAccount> = accounts) = TransactionParser.parse(text, a, categories, MoneyUnit.TOMAN, today)
    @Test fun purchaseWithExplicitBankKeepsSubjectAndStore() {
        val draft = parse("امروز ۲۵۰ هزار تومن کیک از سوپرمارکت با حساب بانک ملی خریدم", accounts.take(1))
        assertEquals(1L, draft.accountId)
        assertEquals("کیک از سوپرمارکت", draft.description)
        assertEquals("سوپرمارکت", draft.counterparty)
        assertEquals(2500000L, draft.amountRial)
    }
    @Test fun missingAndAmbiguousAccountsAreAskedAgain() {
        val draft = parse("۲۵۰ هزار تومن کیک از سوپرمارکت خریدم")
        assertEquals(today, draft.date)
        assertTrue(draft.dateAssumedToday)
        assertEquals(MissingVoiceField.ACCOUNT, SmartVoiceFollowUp.next(draft))
        assertNull(SmartVoiceFollowUp.apply(draft, MissingVoiceField.ACCOUNT, "بانک ملی", accounts, categories, MoneyUnit.TOMAN))
        assertNull(SmartVoiceFollowUp.apply(draft, MissingVoiceField.ACCOUNT, "نمیدانم", accounts, categories, MoneyUnit.TOMAN))
        val resolved = SmartVoiceFollowUp.apply(draft, MissingVoiceField.ACCOUNT, "روزمره", accounts, categories, MoneyUnit.TOMAN)!!
        assertEquals(1L, resolved.accountId)
        assertNull(SmartVoiceFollowUp.next(resolved))
        val ambiguous = parse("۲۵۰ هزار تومن کیک از سوپرمارکت با حساب بانک ملی خریدم")
        assertNull(ambiguous.accountId)
        assertFalse(ambiguous.description.contains("ملی"))
    }
    @Test fun unresolvedDateIsNotTreatedAsToday() {
        val draft = parse("۲۵۰ هزار تومن کیک از سوپرمارکت هفته گذشته با حساب روزمره خریدم")
        assertFalse(draft.dateExplicit)
        assertFalse(draft.dateAssumedToday)
        assertEquals(MissingVoiceField.DATE, SmartVoiceFollowUp.next(draft))
    }
}
