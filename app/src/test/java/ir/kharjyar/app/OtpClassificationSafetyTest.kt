package ir.kharjyar.app

import ir.kharjyar.app.core.sms.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** All sample messages are synthetic, and no real credentials are used. */
class OtpClassificationSafetyTest {
    @Test fun credentialFormatsAreRecognizedBeforeFinancialWords() {
        val samples = listOf(
            "رمز دوم: ۶۴۸۱۹۲\nمبلغ خرید: ۳,۵۰۰,۰۰۰ ریال\nمانده ۱۰,۰۰۰,۰۰۰",
            "رمز دوم کارت شما: 735901؛ برای پرداخت مبلغ 2,000,000 ریال",
            "رمزدوم: 482931 - اعتبار: 120 ثانیه",
            "رمز: 123456\nاعتبار رمز ۲ دقیقه\nمبلغ خرید: 600,000 ریال",
            "رمز 841925 تا دو دقیقه معتبر است؛ خرید اینترنتی 1,200,000 ریال",
            "رمز عبور یکبار مصرف: 654123 برای تراکنش 1,500,000 ریال",
            "رَمز پویا", // not a valid credential without a code
            "OTP: 524631\nPayment 4,000,000 RIAL",
            "One-Time Password: 778899 for online payment",
            "کد تأیید خرید اینترنتی: 228844 مبلغ 2,300,000 ریال",
            "رمز پویای کارت 6037****1234: ۷۵۹۳۴۱ برای خرید مبلغ ۱,۰۰۰,۰۰۰ ریال",
            "رمز پویا: ۵۴۳۲۱۰. جهت خرید ۲,۵۰۰,۰۰۰ ریال"
        )
        samples.forEachIndexed { index, body ->
            if(index==6) { assertFalse(SmsClassifier.isOtp(body)); return@forEachIndexed }
            assertTrue("sample $index", SmsClassifier.isOtp(body))
            assertEquals("sample $index",SmsKind.NON_FINANCIAL,SmsClassifier.classify(body))
            assertEquals("sample $index",BankSmsSemanticType.OTP,BankSmsDecisionEngine.analyze("bank",body,true).type)
        }
    }
    @Test fun genuineReceiptsAndWarningsRemainFinancial() {
        val samples=listOf(
            "خرید: 350,000 ریال\nحساب: ****1234\nمانده: 5,000,000\nرمز پویا را در اختیار دیگران قرار ندهید",
            "برداشت: 1,250,000 ریال\nحساب ****1234\nمانده 9,870,000\nرمز دوم کارت خود را به کسی ندهید",
            "پرداخت با رمز پویا: مبلغ 500000 ریال\nمانده: 2000000\nحساب ****1234",
            "خرید با رمز دوم کارت\nشماره پیگیری: 12345678\nمبلغ: 500,000 ریال\nمانده: 2,000,000",
            "واریز: 2,500,000 ریال\nموجودی: 5,000,000\nرمز: مبلغ 500000 تومان نیست",
            "خرید: 100,000 ریال\nمانده: 4,000,000\nفروشگاه: NONSTOP"
        )
        samples.forEachIndexed { index, body ->
            assertFalse("sample $index",SmsClassifier.isOtp(body))
            assertEquals("sample $index",SmsKind.FINANCIAL_LIKELY,SmsClassifier.classify(body))
            assertEquals("sample $index",BankSmsSemanticType.TRANSACTION,BankSmsDecisionEngine.analyze("bank",body,true).type)
        }
    }
    @Test fun everyEntryPointRechecksAndNoAutomaticCleanupIsIntroduced() {
        val repo=File("src/main/java/ir/kharjyar/app/data/Repository.kt").readText()
        val receiver=File("src/main/java/ir/kharjyar/app/receiver/SmsReceiver.kt").readText()
        val paste=File("src/main/java/ir/kharjyar/app/ui/screens/SmsPasteScreen.kt").readText()
        val balance=File("src/main/java/ir/kharjyar/app/core/sms/BankBalanceRefreshService.kt").readText()
        assertTrue(receiver.indexOf("SmsClassifier.isOtp(body)") < receiver.indexOf("CivicSmsClassifier.classify"))
        assertTrue(repo.contains("if (SmsClassifier.isOtp(sms.body)) return ProcessOutcome.OtpIgnored"))
        assertTrue(repo.contains("if (SmsClassifier.isOtp(fresh.body)) return@withTransaction ProcessOutcome.OtpIgnored"))
        assertTrue(paste.contains("body = it; result = null; error = null"))
        assertTrue(paste.indexOf("if (SmsClassifier.isOtp(body))") < paste.indexOf("Extractor.autoExtract(body)"))
        assertTrue(balance.contains("if(SmsClassifier.isOtp(body))continue"))
    }
}
