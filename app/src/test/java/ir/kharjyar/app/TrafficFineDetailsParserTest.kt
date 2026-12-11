package ir.kharjyar.app

import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.sms.TrafficFineDetailsParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrafficFineDetailsParserTest {
    @Test fun readsExplicitFieldsAndNormalizesPersianDigits() {
        val d = TrafficFineDetailsParser.parse("نوع تخلف: توقف ممنوع\nتاریخ تخلف: ۱۴۰۴/۰۲/۱۰\nمبلغ جریمه: ۱،۵۰۰،۰۰۰ ریال")
        assertEquals("توقف ممنوع", d.title)
        assertEquals(PersianDate(1404, 2, 10), d.offenceDate)
        assertEquals(1_500_000L, d.amountRial)
    }
    @Test fun parsesCommonRahvarSingleLineMessage() {
        val d = TrafficFineDetailsParser.parse("مالک محترم، تخلف سرعت غيرمجاز برای خودرو ايران 83 ــ 519ي69 توسط دوربين درتاريخ 1405/07/02 14:42به مبلغ 1000000ريال ثبت گرديده است. مجموع تخلفات پرداخت نشده مبلغ 15400000 ريال")
        assertEquals("تخلف سرعت غیرمجاز", d.title)
        assertEquals(PersianDate(1405, 7, 2), d.offenceDate)
        assertEquals(1_000_000L, d.amountRial)
    }
    @Test fun neverInventsDateOrAmount() {
        val d = TrafficFineDetailsParser.parse("تخلف سرعت غیرمجاز\nتاریخ پیامک: ۱۴۰۴/۰۱/۰۱")
        assertEquals("تخلف سرعت غیرمجاز", d.title)
        assertNull(d.offenceDate)
        assertNull(d.amountRial)
        assertNull(TrafficFineDetailsParser.parse("تاریخ تخلف: ۱۴۰۴/۱۳/۹۹").offenceDate)
        assertEquals(PersianDate(1403, 12, 10), TrafficFineDetailsParser.parse("تاریخ: ۱۴۰۳/۱۲/۱۰").offenceDate)
        assertNull(TrafficFineDetailsParser.parse("تاریخ ارسال: ۱۴۰۴/۰۱/۰۱").offenceDate)
    }
}
