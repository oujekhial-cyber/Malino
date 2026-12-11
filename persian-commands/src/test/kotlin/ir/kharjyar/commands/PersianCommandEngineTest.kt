package ir.kharjyar.commands

import org.junit.Assert.*
import org.junit.Test

class PersianCommandEngineTest {
    private val engine = PersianCommandEngine()
    private fun id(text: String) = (engine.interpret(text) as? CommandResult.Matched)?.intent?.id

    @Test fun navigationVariantsAreSupported() {
        val requests = listOf("باز کن", "بازش کن", "باز کنید", "بازش کنید", "برو", "بریم", "ببر", "ببرم", "برو به", "بریم به", "ببر منو به", "ببرم به", "منو ببر", "نشون بده", "نشان بده", "نمایش بده", "نمایش دهید", "نشان دهید", "لیست کن", "فهرست کن", "بیار", "بیارش", "بیاور", "بیاورید", "میخوام ببینم", "می خوام ببینم", "میخواهم ببینم", "دیدن")
        requests.forEach { assertEquals(it, "navigate.checks", id("چک ها $it")) }
    }
    @Test fun registerVariantsAreRecognizedAsDraftsNotExecution() {
        listOf("ثبت کن", "ثبتش کن", "ثبت کنید", "ثبت کردم", "ثبت بشه", "ثبت شود", "اضافه کن", "اضافه اش کن", "اضافه کنید", "وارد کن", "وارد کنید", "ذخیره کن", "ذخیره اش کن", "ذخیره کنید", "ایجاد کن", "ایجاد کنید", "بساز", "درج کن", "بنویس").forEach {
            val result = engine.interpret("چک $it") as CommandResult.Matched
            assertEquals(it, "check.create", result.intent.id)
            assertEquals(CommandKind.CREATE_DRAFT, result.intent.kind)
        }
    }
    @Test fun financialAndSettingsCoverage() {
        mapOf("دلار خریدم" to "asset.create", "یورو ثبت کن" to "asset.create", "تتر خریدم" to "asset.create", "چک ثبت کن" to "check.create", "وام ثبت کن" to "loan.create", "طلب اضافه کن" to "debt.create", "هزینه ثبت کن" to "transaction.expense", "واریز ثبت کن" to "transaction.income", "انتقال ثبت کن" to "transaction.transfer", "قبض برق ثبت کن" to "bill.create", "جریمه ثبت کن" to "fine.create", "فونت بزرگ تر کن" to "font.increase", "نوشته ریزتر کن" to "font.decrease", "واحد پول تومان کن" to "money.toman", "اندازه متن عادی کن" to "font.reset").forEach { (text, expected) -> assertEquals(text,expected,id(text)) }
    }
    @Test fun loanDebtAndInstallmentDirectionRequiresExplicitWords() {
        assertEquals("loan.borrowed", id("وام گرفتم"))
        assertEquals("loan.lent", id("وام دادم"))
        assertEquals("debt.receivable", id("قرض دادم"))
        assertEquals("debt.payable", id("قرض گرفتم"))
        assertEquals("installment.payment", id("قسط پرداخت کردم"))
    }
    @Test fun checkDirectionRequiresAnExplicitPhrase() {
        assertEquals("check.issued", id("چک به علی دادم"))
        assertEquals("check.received", id("چک گرفتم"))
        assertEquals("check.create", id("چک ثبت کن"))
    }
    @Test fun destructiveCommandsAreOnlyClassified() {
        val result = engine.interpret("چک را حذف کن") as CommandResult.Matched
        assertEquals("check.delete", result.intent.id)
        assertEquals(CommandKind.DELETE, result.intent.kind)
        assertEquals("transaction.edit", id("تراکنش رو ویرایش کن"))
    }
    @Test fun ambiguousSeparateTopicsNeverPickOneSilently() {
        assertTrue(engine.interpret("چک و وام رو باز کن") is CommandResult.Ambiguous)
        assertTrue(engine.interpret("فونت را بزرگ کن و کوچک کن") is CommandResult.Ambiguous)
        assertEquals("navigate.widget", id("تنظیمات ویجت رو باز کن"))
        assertEquals("navigate.calendar", id("تقویم مالی رو نشون بده"))
    }
    @Test fun negationsQuestionsAndWordSubstringsAreRejected() {
        assertTrue(engine.isExplicitlyNegated("فونت را بزرگ نکن"))
        listOf("چک رو باز نکن", "چک رو ثبت نکن", "نمیخوام چک رو باز کن", "چطور چک رو باز کنم؟", "چکمه باز کن", "چک", "", "الف".repeat(2001)).forEach { assertTrue(it, engine.interpret(it) is CommandResult.Unsupported) }
    }
    @Test fun normalizationAndCustomCatalogAreIndependentOfAndroid() {
        assertEquals("کیف پول 123",normalizePersian("كِيف‌پول ۱۲٣"))
        val custom = PersianCommandEngine(listOf(CommandRule(CommandIntent("hello",CommandKind.QUERY),listOf("سلام"),listOf("بگو"))))
        assertEquals("hello", (custom.interpret("سلام بگو") as CommandResult.Matched).intent.id)
        assertTrue(custom.interpret("چک باز کن") is CommandResult.Unsupported)
    }
    @Test fun rejectsNegativeVerbFormsWithoutBlockingTheNumberNine() {
        listOf("وام نگرفتم", "چک ندادم", "دلار نخریدم", "قسط نپرداختم", "چک ثبت نکردم", "چک را ثبت نکنید", "فونت رو بزرگ نمی کنم", "چک رو نزار ثبت بشه").forEach {
            assertTrue(it, engine.isExplicitlyNegated(it))
            assertTrue(it, engine.interpret(it) is CommandResult.Unsupported)
        }
        assertFalse(engine.isExplicitlyNegated("نه میلیون تومان خرج کردم"))
    }
    @Test fun privacyExemptionDoesNotOverrideOtherNegation() {
        assertTrue(engine.isOnlyPrivacyHideNegation("مبالغ رو نشون نده"))
        assertFalse(engine.isOnlyPrivacyHideNegation("مبالغ رو نشون نده ولی مخفی نکن"))
        assertFalse(engine.isOnlyPrivacyHideNegation("اگه میشه مبالغ رو نشون نده"))
        assertFalse(engine.isOnlyPrivacyHideNegation("مبالغ رو مخفی نکن"))
        assertFalse(engine.isOnlyPrivacyHideNegation("مبالغ رو نشون نده؟"))
    }
    @Test fun rejectsHypotheticalQuestionsAndMultipleActions() {
        listOf("اگر چک گرفتم ثبت کن", "مثلا چک را باز کن", "کاش چک رو ثبت کن", "آیا چک رو باز کنم", "چطور چک ثبت کن").forEach {
            assertTrue(it, engine.interpret(it) is CommandResult.Unsupported)
        }
        listOf("چک رو باز کن بعدش چک رو بیار", "چک ثبت کن و اضافه کن", "چک و وام رو باز کن", "فونت بزرگ کن و کوچیک کن").forEach {
            assertTrue(it, engine.interpret(it) is CommandResult.Ambiguous)
        }
    }
    @Test fun adversarialFinanceAndCommandPairs() {
        mapOf("چک به علی دادم" to "check.issued", "چک از علی گرفتم" to "check.received", "وام گرفتم" to "loan.borrowed", "وام دادم" to "loan.lent", "قرض گرفتم" to "debt.payable", "قرض دادم" to "debt.receivable", "قسط وام پرداخت کردم" to "installment.payment").forEach { (text, expected) -> assertEquals(text, expected, id(text)) }
        listOf("چک دادم و چک گرفتم", "وام گرفتم و وام دادم", "قرض دادم و قرض گرفتم").forEach { assertTrue(it, engine.interpret(it) is CommandResult.Ambiguous) }
    }
    @Test fun resultContainsExplainableEvidence() {
        val result = engine.interpret("لطفا چک ها رو نشونم بده") as CommandResult.Matched
        assertEquals("navigate.checks", result.intent.id)
        assertEquals("چک ها", result.evidence.subject)
        assertEquals("نشونم بده", result.evidence.action)
    }
    @Test fun generatedNegatedCatalogPhrasesNeverMatch() {
        for (rule in PersianCommandCatalog.rules) {
            for (subject in rule.subjects.take(2)) for (action in rule.actions.take(3)) {
                val text = "$subject $action نکن"
                assertTrue(text, engine.interpret(text) is CommandResult.Unsupported)
            }
        }
    }
    @Test fun formalAndColloquialNearDuplicates() {
        mapOf("چک هام رو نشونم بده" to "navigate.checks", "حساب هام رو برام بیار" to "navigate.accounts", "فونت رو درشتش کن" to "font.increase", "متن رو کوچیکش کن" to "font.decrease", "چک از علی تحویل گرفتم" to "check.received").forEach { (text, expected) -> assertEquals(text, expected, id(text)) }
    }
}
