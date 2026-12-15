package ir.kharjyar.app.core.nlp

import ir.kharjyar.app.core.text.Digits

/** مسیریاب قطعی و آفلاین فرمان‌ها؛ عبارت‌های مسیریابی هیچ‌گاه به سرویس آنلاین فرستاده نمی‌شوند. */
object AppCommandRouter {
    private val commands = listOf(
        listOf("درباره ما", "درباره برنامه", "درباره خرج یار") to "settings/about",
        listOf("دستیار هوشمند آزمایشی", "دستیار آزمایشی", "تنظیمات هوش مصنوعی") to "settings/experimentalAi",
        listOf("حریم خصوصی", "تنظیمات حریم خصوصی") to "settings/privacy",
        listOf("امنیت", "تنظیمات امنیت") to "settings/security",
        listOf("مدیریت فرستنده ها", "تنظیمات فرستنده ها") to "settings/senders",
        listOf("مجوزها و اعلان ها", "مجوزها", "دسترسی ها") to "settings/permissions",
        listOf("نمایش اعداد و واحد پول", "نمایش اعداد", "تنظیمات اعداد", "تنظیمات واحد پول", "کارمزد بانکی") to "settings/numbers",
        listOf("مدیریت حساب", "تنظیمات حساب") to "settings/account",
        listOf("قالب ها", "تنظیمات قالب", "تنظیمات ظاهر", "قالب برنامه") to "settings/appearance",
        listOf("پیامک های تبلیغاتی", "فرستنده های مسدود", "فرستنده مسدود") to "blockedSenders",
        listOf("اعلان ها", "اعلان های برنامه", "مرکز اعلان ها") to "notifications",
        listOf("ثبت هوشمند", "مرکز فرمان هوشمند") to "quickAdd",
        listOf("ثبت دستی", "ثبت تراکنش") to "manual",
        listOf("تنظیمات ویجت", "تنظیم ویجت", "ویجت") to "widgetSettings",
        listOf("تقویم مالی", "تقویم") to "financialCalendar",
        listOf("جستجو", "جست و جو", "جست و جوی سراسری", "جست وجو") to "globalSearch",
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

    /** Ambiguous destinations are returned separately; callers must ask instead of guessing. */
    fun navigationOptions(text: String): List<String> {
        val normalized = Digits.normalizeForMatch(text).replace('‌',' ').replace(Regex("\\s+"), " ").trim()
        val navigationIntent = listOf("باز کن", "بازش کن", "برو", "نشان بده", "نشون بده", "نمایش بده", "لیست کن", "فهرست").any(normalized::contains)
        if (!navigationIntent) return emptyList()
        // A mixed command must not be partially executed as navigation.
        if (listOf("ثبت کن", "حذف کن", "ویرایش کن", "خریدم", "فروختم", "انتقال بده", "پرداخت کن", "پاک کن", "تغییر بده", "ثبت کردم", "انتقال دادم").any(normalized::contains)) return emptyList()
        data class Hit(val route: String, val start: Int, val end: Int)
        val hits = commands.flatMap { (words, route) -> words.flatMap { word ->
            val phrase = Digits.normalizeForMatch(word).replace('‌',' ')
            Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(phrase) + "(?![\\p{L}\\p{N}])")
                .findAll(normalized).map { Hit(route, it.range.first, it.range.last + 1) }.toList()
        } }
        val specific = hits.filter { hit -> hits.none { other ->
            other.start <= hit.start && other.end >= hit.end && (other.start < hit.start || other.end > hit.end)
        } }.map { it.route }.distinct()
        // "تنظیمات امنیت" is a single destination, not both the settings root and security.
        return if (specific.any { it.startsWith("settings/") || it == "widgetSettings" }) specific.filterNot { it == "settings" } else specific
    }

    fun route(text: String): String? = navigationOptions(text).singleOrNull()

    fun routeLabel(route: String): String = when (route) {
        "checks" -> "چک‌ها"; "debts" -> "بدهی و طلب"; "loans" -> "وام و اقساط"
        "settings/appearance" -> "قالب‌ها"; "settings/account" -> "مدیریت حساب"
        "settings/numbers" -> "نمایش اعداد و واحد پول"; "settings/permissions" -> "مجوزها و اعلان‌ها"
        "settings/security" -> "امنیت"; "settings/senders" -> "فرستنده‌ها"; "settings/privacy" -> "حریم خصوصی"
        "settings/experimentalAi" -> "دستیار هوشمند آزمایشی"; "settings/about" -> "درباره ما"
        "widgetSettings" -> "تنظیمات ویجت"; "settings" -> "تنظیمات"
        else -> commands.firstOrNull { it.second == route }?.first?.firstOrNull() ?: route
    }
}
