package ir.kharjyar.app.core.nlp

import ir.kharjyar.app.core.text.Digits

/** مسیریاب قطعی و آفلاین فرمان‌ها؛ عبارت‌های مسیریابی هیچ‌گاه به سرویس آنلاین فرستاده نمی‌شوند. */
object AppCommandRouter {
    private val commands = listOf(
        listOf("تنظیمات ویجت", "تنظیم ویجت", "ویجت") to "widgetSettings",
        listOf("تقویم مالی", "تقویم") to "financialCalendar",
        listOf("جستجو", "جست و جو", "جست وجو") to "globalSearch",
        listOf("سطل زباله", "زباله دان", "حذف شده ها") to "trash",
        listOf("پیامک بانکی", "پیامک ها", "پیامک") to "review",
        listOf("فرستنده مسدود", "فرستنده های مسدود") to "blockedSenders",
        listOf("مرکز شهروندی", "خدمات شهروندی", "قبض ها", "جریمه ها") to "civicCenter",
        listOf("قیمت طلا", "قیمت دلار", "بازار") to "marketPulse",
        listOf("تراکنش", "برداشت ها", "واریز ها") to "transactions",
        listOf("گزارش", "آمار", "تحلیل مالی") to "reports",
        listOf("حساب ها", "حساب بانکی", "کیف پول") to "accounts",
        listOf("دسته بندی") to "categories",
        listOf("بدهی", "طلب") to "debts",
        listOf("وام", "قسط", "اقساط") to "loans",
        listOf("چک") to "checks",
        listOf("دارایی", "طلا", "ارز", "سکه") to "assets",
        listOf("خودرو", "ماشین", "وسیله نقلیه", "موتور") to "vehicles",
        listOf("یادآوری", "یاداور") to "reminders",
        listOf("یادداشت") to "notes",
        listOf("پشتیبان", "بکاپ") to "backup",
        listOf("پروفایل", "حساب کاربری") to "profile",
        listOf("تنظیمات") to "settings",
        listOf("خانه", "صفحه اصلی", "داشبورد") to "home"
    )

    fun featureAction(text: String): Pair<String,String>? {
        val value=Digits.normalizeForMatch(text).replace('‌',' ')
        val registration=listOf("ثبت کن","ثبت کردم","خریدم","فروختم","یادآوری کن","یادم بنداز","صادر کردم","دریافت کردم","پرداخت کردم").any { value.contains(Digits.normalizeForMatch(it)) }
        if(!registration)return null
        val assetMatch=AssetCommandTaxonomy.classify(text)
        return when {
            // واژه‌نامه قطعی پیش از مدل، مقصد و نوع دارایی را مشخص می‌کند.
            assetMatch?.destination==AssetCommandTaxonomy.Destination.VEHICLE->"vehicle_record" to "vehicles"
            assetMatch?.destination==AssetCommandTaxonomy.Destination.ASSET->"asset_record" to "assets"
            value.contains("یاداور")||value.contains("یادم بنداز")->"reminder_create" to "reminders"
            value.contains("چک")&&listOf("صادر","دادم").any(value::contains)->"check_issued" to "checks"
            value.contains("چک")->"check_received" to "checks"
            value.contains("یادداشت")->"note_create" to "notes"
            value.contains("قسط")&&value.contains("پرداخت")->"installment_payment" to "loans"
            listOf("قبض","جریمه").any(value::contains)->"civic_record" to "civicCenter"
            else->null
        }
    }

    fun obligationAction(text: String): String? {
        val value = Digits.normalizeForMatch(text).replace('‌',' ')
        return when {
            (value.contains("وام") && listOf("گرفتم","دریافتی","دریافت کردم").any(value::contains)) -> "loan_borrowed"
            (value.contains("وام") && listOf("دادم","پرداختی","وام دادم").any(value::contains)) -> "loan_lent"
            (value.contains("قرض") && listOf("دادم","قرض دادم").any(value::contains)) -> "debt_receivable"
            (value.contains("قرض") && listOf("گرفتم","قرض گرفتم").any(value::contains)) -> "debt_payable"
            else -> null
        }
    }

    fun route(text: String): String? {
        val normalized = Digits.normalizeForMatch(text).replace('‌',' ')
        val navigationIntent = listOf("باز کن", "بازش کن", "برو", "نشان بده", "نشون بده", "نمایش بده", "لیست کن", "فهرست").any(normalized::contains)
        if (!navigationIntent) return null
        return commands.firstOrNull { (words, _) -> words.any { normalized.contains(Digits.normalizeForMatch(it)) } }?.second
    }
}
