package ir.kharjyar.app.core.nlp

import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.money.MoneyUnit
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.TxDirection
import ir.kharjyar.app.data.db.TxNature

/** یک حساب، آن‌قدر که پارسر لازم دارد. */
data class ParserAccount(val id: Long, val title: String, val bankName: String)

/** یک دسته، آن‌قدر که پارسر لازم دارد. */
data class ParserCategory(val id: Long, val name: String)

/** میزان اطمینان پارسر به نتیجه. */
enum class ParseConfidence { HIGH, MEDIUM, LOW }

/**
 * نتیجه تحلیل جمله کاربر.
 *
 * هیچ‌وقت مستقیم ثبت نمی‌شود؛ همیشه اول به کاربر نشان داده می‌شود تا تأیید کند.
 */
data class ParsedTransaction(
    val amountRial: Long?,
    val direction: Int,
    val nature: Int,
    val accountId: Long?,
    val accountTitle: String?,
    val categoryId: Long?,
    val categoryName: String?,
    val description: String,
    val date: PersianDate,
    val hour: Int,
    val minute: Int,
    /** آیا کاربر تاریخ را صریح گفته یا پیش‌فرض «امروز» گذاشته‌ایم. */
    val dateExplicit: Boolean,
    val confidence: ParseConfidence,
    /** مواردی که پارسر مطمئن نیست و بهتر است کاربر بررسی کند. */
    val warnings: List<String>,
    /** حساب مقصد، فقط برای انتقال بین حساب‌های خود کاربر. */
    val targetAccountId: Long? = null,
    val targetAccountTitle: String? = null,
    val transferToOwn: Boolean = false,
    /** Today is a visible default only when the user did not mention any date. */
    val dateAssumedToday: Boolean = false,
    val counterparty: String = ""
) {
    /** بدون مبلغ یا بدون حساب نمی‌توان ثبت کرد. */
    val isComplete: Boolean get() = amountRial != null && amountRial > 0 && accountId != null
}

/**
 * تحلیل‌گر جمله فارسی برای ثبت سریع تراکنش.
 *
 * تماماً روی خود گوشی اجرا می‌شود؛ هیچ داده‌ای به بیرون نمی‌رود و برنامه
 * همچنان بدون مجوز اینترنت کار می‌کند.
 *
 * نمونه ورودی:
 *   «۲۵۰ هزار تومن کیک از سوپرمارکت خریدم با حساب روزمره»
 */
object TransactionParser {

    // ---------- واژگان ----------

    /** فعل‌ها و کلماتی که یعنی پول از حساب خارج شده. */
    private val withdrawalWords = listOf(
        "خریدم", "خرید کردم", "خرید", "دادم", "پول دادم", "پرداخت کردم", "پرداخت شد",
        "پرداخت", "پرداختم", "هزینه کردم", "هزینه شد", "هزینه", "خرج کردم", "خرج شد", "خرج",
        "برداشت کردم", "برداشت شد", "برداشتم", "برداشت", "کشیدم", "کارت کشیدم",
        "حساب کردم", "تسویه کردم", "رد کردم", "فرستادم", "ارسال کردم", "ارسال",
        "واریز کردم به", "قبض دادم", "کرایه دادم", "قسط دادم", "کارمزد کم شد"
    )

    /** فعل‌ها و کلماتی که یعنی پول وارد حساب شده. */
    private val depositWords = listOf(
        "گرفتم", "پول گرفتم", "دریافت کردم", "دریافت شد", "دریافت", "دریافتی",
        "واریز شد", "واریز کردند", "واریز کردن", "به حسابم آمد", "به حسابم اومد",
        "ریختن", "ریخت", "ریختند", "نشست به حساب", "بستانکار شد",
        "حقوق گرفتم", "حقوق", "درآمد داشتم", "درآمد", "فروختم", "فروش داشتم",
        "پس گرفتم", "برگشت خورد", "عودت شد", "بهم دادن", "بهم داد", "عیدی", "پاداش", "سود"
    )

    /** انتقال بین حساب‌های خود کاربر. */
    private val transferWords = listOf(
        "انتقال", "انتقال دادم", "انتقال زدم", "منتقل", "منتقل کردم",
        "جابجا", "جابجا کردم", "جابه جا", "جابه‌جا", "جابه‌جا کردم",
        "کارت به کارت", "کارت‌به‌کارت", "کارت به کارت کردم", "بین حساب",
        "واریز کردم به", "حواله کردم"
    )

    /**
     * فرهنگ عبارت‌های انتقال؛ ترکیب این فهرست‌ها در تست corpus صدها جمله
     * طبیعی می‌سازد تا تفاوت لحن، فعل و پیشوند نام حساب پوشش داده شود.
     */
    private val transferSourceMarkers = listOf(
        "از حساب", "از کارت", "از توی حساب", "از داخل حساب", "از سپرده", "مبدا", "مبدأ", "از "
    )
    private val transferTargetMarkers = listOf(
        "به حساب", "به کارت", "به حساب خودم", "به حساب دیگه خودم", "به سپرده", "مقصد", "به "
    )
    private val otherPeopleWords = listOf(
        "دیگران", "شخص دیگر", "حساب دیگری", "حساب فرد دیگر", "حساب دوستم",
        "برای کسی", "به کسی", "برای دوستم", "به دوستم", "به فروشنده"
    )

    /** واحد پول در متن. */
    private val tomanWords = listOf("تومان", "تومن", "توما")
    private val rialWords = listOf("ریال")

    /** کلیدواژه هر دسته پیش‌فرض، برای حدس زدن دسته‌بندی. */
    private val categoryHints: Map<String, List<String>> = mapOf(
        "مواد غذایی و سوپرمارکت" to listOf(
            "سوپرمارکت", "سوپر", "خواربار", "نان", "نانوایی", "میوه", "تره‌بار",
            "گوشت", "مرغ", "لبنیات", "شیر", "کیک", "شیرینی", "قنادی", "خوراک", "بقالی"
        ),
        "رستوران و کافه" to listOf("رستوران", "کافه", "کافی‌شاپ", "فست‌فود", "پیتزا", "ساندویچ", "قهوه", "چایخانه", "غذا"),
        "حمل و نقل و خودرو" to listOf("تاکسی", "اسنپ", "تپسی", "مترو", "اتوبوس", "بنزین", "سوخت", "گازوئیل", "کرایه", "بلیت", "پارکینگ", "تعمیر خودرو", "تعویض روغن"),
        "مسکن و اجاره" to listOf("اجاره", "رهن", "ودیعه", "شارژ ساختمان", "مسکن"),
        "قبوض" to listOf("قبض", "برق", "آب", "گاز", "عوارض", "جریمه"),
        "اینترنت و تلفن" to listOf("اینترنت", "شارژ", "بسته", "همراه اول", "ایرانسل", "رایتل", "مخابرات", "تلفن", "سیم‌کارت"),
        "درمان و سلامت" to listOf("دکتر", "پزشک", "دارو", "داروخانه", "بیمارستان", "آزمایش", "دندان", "درمان", "ویزیت"),
        "پوشاک" to listOf("لباس", "کفش", "پوشاک", "مانتو", "شلوار", "پیراهن"),
        "آموزش" to listOf("کلاس", "آموزش", "دانشگاه", "مدرسه", "کتاب", "شهریه", "دوره"),
        "تفریح" to listOf("سینما", "تفریح", "سفر", "بازی", "کنسرت", "استخر", "باشگاه"),
        "خرید آنلاین" to listOf("دیجی‌کالا", "دیجیکالا", "اینترنتی", "آنلاین", "باسلام", "ترب"),
        "هدیه و کمک" to listOf("هدیه", "کادو", "کمک", "صدقه", "خیریه", "عیدی"),
        "کارمزد بانکی" to listOf("کارمزد", "کارمزد بانکی", "هزینه تراکنش"),
        "حقوق" to listOf("حقوق", "دستمزد", "مواجب", "پاداش")
    )

    /** روزهای هفته برای تاریخ نسبی. ایندکس صفر = شنبه. */
    private val weekDays = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "سه شنبه", "چهارشنبه", "پنجشنبه", "پنج‌شنبه", "جمعه")

    // ---------- ورودی اصلی ----------

    /**
     * جمله کاربر را تحلیل می‌کند.
     *
     * @param text جمله فارسی، تایپی یا حاصل تبدیل گفتار به متن.
     * @param accounts حساب‌های کاربر، برای تطبیق نام.
     * @param categories دسته‌های موجود.
     * @param defaultUnit واحدی که اگر کاربر نگفت فرض شود.
     * @param today امروز؛ برای تست‌پذیری قابل تزریق است.
     */
    fun parse(
        text: String,
        accounts: List<ParserAccount>,
        categories: List<ParserCategory>,
        defaultUnit: MoneyUnit,
        today: PersianDate = PersianDate.today()
    ): ParsedTransaction {
        val warnings = mutableListOf<String>()
        val normalized = normalize(text)

        // ---------- مبلغ ----------
        val rawAmount = PersianNumbers.parseFirst(normalized)
        val unit = detectUnit(normalized, defaultUnit)
        val amountRial = rawAmount?.let {
            if (unit == MoneyUnit.TOMAN) it * 10 else it
        }
        if (amountRial == null) warnings.add("مبلغ پیدا نشد")

        // ---------- جهت و ماهیت ----------
        val hasTransferPath = transferSourceMarkers.any { normalized.contains(it) } &&
            transferTargetMarkers.any { normalized.contains(it) }
        val isTransfer = transferWords.any { normalized.contains(it) } || hasTransferPath
        val depositHit = depositWords.any { normalized.contains(it) }
        val withdrawalHit = withdrawalWords.any { normalized.contains(it) }

        val direction = when {
            isTransfer -> TxDirection.WITHDRAW
            depositHit && !withdrawalHit -> TxDirection.DEPOSIT
            withdrawalHit -> TxDirection.WITHDRAW
            else -> TxDirection.WITHDRAW   // حالت رایج‌تر
        }
        val nature = when {
            isTransfer -> TxNature.TRANSFER
            direction == TxDirection.DEPOSIT -> TxNature.INCOME
            else -> TxNature.EXPENSE
        }
        if (!depositHit && !withdrawalHit && !isTransfer) {
            warnings.add("نوع تراکنش مشخص نبود؛ «برداشت» در نظر گرفته شد")
        }

        // ---------- حساب ----------
        val sourceAccount = if (isTransfer) {
            val hasSourceMarker = transferSourceMarkers.any { normalized.contains(it) }
            if (hasSourceMarker) matchAccountNear(normalized, accounts, transferSourceMarkers)
            else matchAccount(normalized, accounts)
        } else matchAccount(normalized, accounts)
        val targetAccount = if (isTransfer) {
            matchAccountNear(normalized, accounts, transferTargetMarkers, excludeId = sourceAccount?.id)
        } else null
        val transferToOwn = isTransfer && targetAccount != null
        val account = sourceAccount
        if (account == null) {
            warnings.add(
                if (accounts.isEmpty()) "هنوز حسابی ثبت نکرده‌اید"
                else "حساب مشخص نشد؛ انتخابش کنید"
            )
        }

        if (isTransfer && targetAccount == null &&
            !otherPeopleWords.any { normalized.contains(it) }
        ) {
            warnings.add("مقصد انتقال مشخص نشد؛ انتقال به حساب دیگران در نظر گرفته شد")
        }

        // ---------- تاریخ ----------
        val (date, explicit) = matchDate(normalized, today)

        // ---------- دسته ----------
        val category = matchCategory(normalized, categories, nature)

        // ---------- شرح ----------
        val description = buildDescription(
            original = text,
            normalized = normalized,
            account = account,
            targetAccount = targetAccount,
            category = category,
            accounts = accounts
        )

        val confidence = when {
            amountRial != null && account != null && warnings.isEmpty() -> ParseConfidence.HIGH
            amountRial != null && account != null -> ParseConfidence.MEDIUM
            else -> ParseConfidence.LOW
        }

        return ParsedTransaction(
            amountRial = amountRial,
            direction = direction,
            nature = nature,
            accountId = account?.id,
            accountTitle = account?.title,
            categoryId = category?.id,
            categoryName = category?.name,
            description = description,
            date = date,
            hour = PersianDate.nowHourMinute().first,
            minute = PersianDate.nowHourMinute().second,
            dateExplicit = explicit,
            confidence = confidence,
            warnings = warnings,
            targetAccountId = targetAccount?.id,
            targetAccountTitle = targetAccount?.title,
            transferToOwn = transferToOwn,
            dateAssumedToday = !explicit && !containsDateHint(normalized),
            counterparty = if (nature == TxNature.TRANSFER) "" else findStore(normalized)
        )
    }

    // ---------- بخش‌های کمکی ----------

    private fun normalize(text: String): String =
        Digits.normalize(text)
            .replace('\u200c', ' ')
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace(Regex("[,،٬]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun detectUnit(text: String, default: MoneyUnit): MoneyUnit = when {
        tomanWords.any { text.contains(it) } -> MoneyUnit.TOMAN
        rialWords.any { text.contains(it) } -> MoneyUnit.RIAL
        else -> default
    }

    /** Select only a unique explicit title or bank name. */
    private fun matchAccount(text: String, accounts: List<ParserAccount>): ParserAccount? =
        AccountNameResolver.candidates(text, accounts).singleOrNull()

    /** Limit each transfer side to its own phrase; never resolve ambiguity by excluding the other side. */
    private fun matchAccountNear(
        text: String,
        accounts: List<ParserAccount>,
        markers: List<String>,
        excludeId: Long? = null
    ): ParserAccount? {
        val opposite = if (markers === transferSourceMarkers) transferTargetMarkers else transferSourceMarkers
        val markerPattern = Regex("(?<![\\p{L}\\p{N}])(?:" + markers.map { Regex.escape(it.trim()) }
            .sortedByDescending { it.length }.joinToString("|") + ")(?![\\p{L}\\p{N}])")
        val oppositePattern = Regex("(?<![\\p{L}\\p{N}])(?:" + opposite.map { Regex.escape(it.trim()) }
            .sortedByDescending { it.length }.joinToString("|") + ")(?![\\p{L}\\p{N}])")
        for (marker in markerPattern.findAll(text)) {
            val start = marker.range.last + 1
            val end = oppositePattern.find(text, start)?.range?.first ?: text.length
            val segment = text.substring(start, end).take(70)
            val candidates = AccountNameResolver.candidates(segment, accounts)
            if (candidates.isNotEmpty()) return candidates.singleOrNull()?.takeIf { it.id != excludeId }
        }
        return null
    }

    /**
     * تاریخ نسبی. خروجی دوم می‌گوید کاربر صریح گفته یا پیش‌فرض گذاشته‌ایم.
     */
    private fun matchDate(text: String, today: PersianDate): Pair<PersianDate, Boolean> {
        when {
            text.contains("پریروز") -> return today.plusDays(-2) to true
            text.contains("دیروز") -> return today.plusDays(-1) to true
            text.contains("پس فردا") || text.contains("پس‌فردا") -> return today.plusDays(2) to true
            text.contains("فردا") -> return today.plusDays(1) to true
            text.contains("امروز") -> return today to true
        }
        // «سه روز قبل»، «۱۰ روز پیش» و عبارت‌های مشابه.
        val dayWords=mapOf("یک" to 1,"دو" to 2,"سه" to 3,"چهار" to 4,"پنج" to 5,"شش" to 6,"هفت" to 7,"هشت" to 8,"نه" to 9,"ده" to 10,"یازده" to 11,"دوازده" to 12)
        Regex("(?:^|\\s)([0-9]{1,3}|یک|دو|سه|چهار|پنج|شش|هفت|هشت|نه|ده|یازده|دوازده) روز (?:قبل|پیش|گذشته)").find(text)?.groupValues?.getOrNull(1)?.let { raw ->
            val days=raw.toIntOrNull()?:dayWords[raw]
            if(days!=null)return today.plusDays(-days) to true
        }
        // تاریخ شمسی صریح مانند ۱۴۰۵/۰۷/۲۹ یا ۱۴۰۵-۷-۲۹.
        Regex("(?:^|\\D)(1[34][0-9]{2})[/-]([0-9]{1,2})[/-]([0-9]{1,2})(?:$|\\D)").find(text)?.let { m ->
            val y=m.groupValues[1].toInt();val month=m.groupValues[2].toInt();val day=m.groupValues[3].toInt()
            if(month in 1..12&&day in 1..PersianDate.monthLength(y,month))return PersianDate(y,month,day) to true
        }
        // تاریخ گفتاری مانند «۲۹ مهر ۱۴۰۵»؛ در نبود سال، سال جاری منظور است.
        PersianDate.MONTH_NAMES.forEachIndexed { index,name ->
            Regex("([0-9]{1,2})\\s*$name(?:\\s+(1[34][0-9]{2}))?").find(text)?.let { m ->
                val day=m.groupValues[1].toInt();val year=m.groupValues.getOrNull(2)?.toIntOrNull()?:today.year;val month=index+1
                if(day in 1..PersianDate.monthLength(year,month))return PersianDate(year,month,day) to true
            }
        }
        // «سه‌شنبه» یا «سه‌شنبه گذشته» → نزدیک‌ترین روز گذشته با آن نام
        weekDays.forEachIndexed { _, name ->
            if (text.contains(name)) {
                for (back in 1..7) {
                    val d = today.plusDays(-back)
                    if (d.dayOfWeekName() == name.replace(" ", "\u200c")) return d to true
                }
            }
        }
        return today to false
    }

    private fun containsDateHint(text: String): Boolean {
        val markers = listOf("تاریخ", "گذشته", "هفته", "ماه", "سال", "فردا", "دیروز", "پریروز", "امروز", "روز", "پیش", "قبل", "بعد") +
            PersianDate.MONTH_NAMES + weekDays
        return markers.any { marker -> Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(marker) + "(?![\\p{L}\\p{N}])").containsMatchIn(text) } ||
            Regex("\\d{1,4}[/\\-]\\d{1,2}(?:[/\\-]\\d{1,4})?").containsMatchIn(text)
    }

    /** Store category explicitly mentioned by the user; never infer an unnamed business. */
    private fun findStore(text: String): String {
        val match = Regex("(?:^|\\s)(?:از|در)\\s+(سوپر\\s*مارکت)(?:\\s+([\\p{L}]{2,})(?=\\s+(?:خریدم|خرید|با|پرداخت|پرداختم|بود)))?").find(text)
            ?: return ""
        val name = match.groupValues[2].takeUnless { it in setOf("خریدم", "خرید", "پرداخت", "پرداختم", "با", "بود") }.orEmpty()
        return listOf("سوپرمارکت", name).filter { it.isNotBlank() }.joinToString(" ")
    }

    /** حدس دسته از روی کلیدواژه‌ها، محدود به دسته‌های موجود کاربر. */
    private fun matchCategory(
        text: String,
        categories: List<ParserCategory>,
        nature: Int
    ): ParserCategory? {
        if (categories.isEmpty()) return null
        // دسته‌ای که نامش مستقیم در جمله آمده
        categories.sortedByDescending { it.name.length }.forEach { c ->
            if (text.contains(normalize(c.name))) return c
        }
        // از روی کلیدواژه‌ها
        categoryHints.forEach { (catName, hints) ->
            if (hints.any { text.contains(it) }) {
                categories.firstOrNull {
                    val existing = normalize(it.name)
                    val expected = normalize(catName)
                    existing == expected || existing.substringBefore(" (") == expected.substringBefore(" (")
                }?.let { return it }
            }
        }
        // انتقال دسته ندارد
        if (nature == TxNature.TRANSFER) return null
        return null
    }

    /**
     * شرح: جمله کاربر با حذف بخش‌های ساختاری (مبلغ، واحد، نام حساب).
     * اگر چیز معناداری نماند، خود جمله اصلی برمی‌گردد.
     */
    private fun buildDescription(
        original: String,
        normalized: String,
        account: ParserAccount?,
        targetAccount: ParserAccount?,
        category: ParserCategory?,
        accounts: List<ParserAccount>
    ): String {
        // اگر کاربر «بابت ...» گفته باشد، شرح دقیقاً از متن بعد از «بابت» ساخته می‌شود؛
        // در نتیجه مبلغ و مشخصات مبدأ/مقصد که پیش از آن آمده‌اند وارد دلیل انتقال نمی‌شوند.
        var s = if (normalized.contains("بابت")) normalized.substringAfter("بابت") else normalized
        // Remove an explicitly spoken account phrase, even if several accounts at that bank are ambiguous.
        val nameVariants = accounts.flatMap { listOf(it.title, it.bankName) }.map(::normalize)
            .flatMap { listOf(it, it.removePrefix("حساب ").removePrefix("بانک ").trim()) }
            .filter { it.length >= 2 }.distinct().sortedByDescending { it.length }
        nameVariants.forEach { name ->
            val phrase = Regex("(?<![\\p{L}\\p{N}])(?:با|از|به)\\s+(?:حساب|کارت)\\s+(?:بانک\\s+)?" + Regex.escape(name) + "(?![\\p{L}\\p{N}])")
            s = s.replace(phrase, " ")
        }
        // An unregistered bank name must not become part of the purchase description either.
        s = s.replace(Regex("(?<![\\p{L}\\p{N}])(?:با|از|به)\\s+(?:حساب|کارت)\\s+بانک\\s+[\\p{L}]+"), " ")
        // حذف مبلغ و واحد
        s = s.replace(Regex("\\d+(?:[.,]\\d+)*"), " ")
        (tomanWords + rialWords + listOf("هزار", "میلیون", "میلیارد", "نیم")).forEach {
            s = s.replace(it, " ")
        }
        // عنوان و نام بانک حساب، و نام دسته نباید وارد شرح شوند
        listOfNotNull(
            account?.title, account?.bankName,
            targetAccount?.title, targetAccount?.bankName
        ).map(::normalize)
            .filter { it.isNotBlank() }
            .sortedByDescending { it.length }
            .forEach { s = s.replace(it, " ") }
        // اجزای دستوری جمله؛ فقط موضوع واقعی خرید/واریز باقی بماند
        val structural = listOf(
            "با حساب", "از حساب", "به حساب", "حساب", "کارت", "بانک",
            "خریدم", "خرید کردم", "خرید", "پرداختم", "پرداخت کردم", "پرداخت",
            "دادم", "گرفتم", "دریافت کردم", "واریز شد", "واریز کردم", "واریز",
            "انتقال وجه دادم", "انتقال وجه کردم", "انتقال دادم", "منتقل کردم", "انتقال وجه", "انتقال",
            "بابت", "امروز", "دیروز", "پریروز", "فردا", "این ماه", "این هفته"
        )
        structural.sortedByDescending { it.length }.forEach { s = s.replace(it, " ") }
        s = s.replace(Regex("\\s+"), " ").trim(' ', '،', ',', '-', '_')
        // شرح کوتاه و معنادار؛ اگر چیزی نماند، شرح را خالی می‌گذاریم نه اینکه
        // جمله ساختاری و بی‌معنی اولیه را دوباره نمایش دهیم.
        return if (s.length >= 2) s else ""
    }
}
