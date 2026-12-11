package ir.kharjyar.commands

/** Explicit phrases are combinable, not a statistical model. Applications own execution and validation. */
object PersianCommandCatalog {
    private val navigate = listOf("باز کن", "بازش کن", "باز کنید", "بازش کنید", "برو", "بریم", "ببر", "ببرم", "برو به", "بریم به", "ببر منو به", "ببرم به", "منو ببر", "نشون بده", "نشان بده", "نمایش بده", "نمایش دهید", "نشان دهید", "لیست کن", "فهرست کن", "بیار", "بیارش", "بیاور", "بیاورید", "میخوام ببینم", "می خوام ببینم", "میخواهم ببینم", "دیدن", "نشونم بده", "نشانم بده", "نمایشش بده", "نمایش بدهید", "بده ببینم", "برام باز کن", "برام بیار", "ببر به", "ببرین", "بریم سراغ")
    private val record = listOf("ثبت کن", "ثبتش کن", "ثبت کنید", "ثبت کردم", "ثبت بشه", "ثبت شود", "اضافه کن", "اضافه اش کن", "اضافه کنید", "وارد کن", "وارد کنید", "ذخیره کن", "ذخیره اش کن", "ذخیره کنید", "ایجاد کن", "ایجاد کنید", "بساز", "درج کن", "بنویس", "ثبت نام کن", "ثبتش کنید", "ثبتش بکن", "درج کنید", "واردش کن", "ثبت بکن", "بسازید", "ایجادش کن", "ذخیره بکن", "ثبتش بفرما")
    private fun nav(id: String, dest: String, vararg subjects: String) =
        CommandRule(CommandIntent("navigate.$id", CommandKind.NAVIGATION, dest), subjects.toList(), navigate)
    private fun draft(id: String, dest: String, subjects: List<String>, extra: List<String> = emptyList()) =
        CommandRule(CommandIntent(id, CommandKind.CREATE_DRAFT, dest), subjects, record + extra)
    private fun setting(id: String, subjects: List<String>, actions: List<String>) =
        CommandRule(CommandIntent(id, CommandKind.SETTING, "settings"), subjects, actions)

    private val edit = listOf("ویرایش کن", "ویرایشش کن", "اصلاح کن", "تغییر بده", "عوض کن", "درست کن", "ویرایش کنید", "اصلاح کنید")
    private val delete = listOf("حذف کن", "حذفش کن", "پاک کن", "پاکش کن", "بردار", "حذف کنید", "پاک کنید", "از بین ببر")
    private fun mutations(id: String, destination: String, vararg subjects: String): List<CommandRule> = listOf(
        CommandRule(CommandIntent("$id.edit", CommandKind.EDIT, destination), subjects.toList(), edit),
        CommandRule(CommandIntent("$id.delete", CommandKind.DELETE, destination), subjects.toList(), delete)
    )

    val rules: List<CommandRule> = listOf(
        nav("home", "home", "خانه", "صفحه اصلی", "داشبورد"),
        nav("accounts", "accounts", "حساب ها", "حساب بانکی", "حساب های بانکی", "کیف پول", "حسابام", "حساب هام"),
        nav("transactions", "transactions", "تراکنش ها", "تراکنش", "گردش حساب", "لیست پرداخت ها", "واریزی ها", "برداشت ها"),
        nav("checks", "checks", "چک", "چک ها", "چک هام", "چکهای من"),
        nav("loans", "loans", "وام", "وام ها", "وام هام", "اقساط", "قسط ها"),
        nav("debts", "debts", "بدهی", "بدهی ها", "طلب ها", "طلبکارها", "بدهکارها", "قرض ها"),
        nav("assets", "assets", "دارایی", "دارایی ها", "دارایی هام", "سرمایه ها", "سکه ها", "ارزها"),
        nav("market", "marketPulse", "بازار", "قیمت طلا", "قیمت دلار", "نرخ ارز", "قیمت سکه"),
        nav("vehicles", "vehicles", "ماشین", "خودرو", "خودروها", "ماشین ها", "وسیله نقلیه", "موتورسیکلت"),
        nav("reports", "reports", "گزارش", "گزارش ها", "آمار", "تحلیل مالی", "گزارش مالی"),
        nav("reminders", "reminders", "یادآوری ها", "یادآوری", "یاداورها", "یاداور", "یادآوری هام"),
        nav("notes", "notes", "یادداشت", "یادداشت ها", "یادداشت هام", "نوشته هام"),
        nav("backup", "backup", "بکاپ", "پشتیبان", "نسخه پشتیبان", "پشتیبان گیری"),
        nav("profile", "profile", "پروفایل", "حساب کاربری", "مشخصات من"),
        nav("settings", "settings", "تنظیمات برنامه", "تنظیمات", "تنظیمات عمومی"),
        nav("widget", "widgetSettings", "تنظیمات ویجت", "ویجت", "ابزارک", "تنظیمات ابزارک"),
        nav("calendar", "financialCalendar", "تقویم مالی", "تقویم"),
        nav("search", "globalSearch", "جستجو", "جست و جو", "جست و جوگر"),
        nav("trash", "trash", "سطل زباله", "زباله دان", "حذف شده ها", "سطل بازیافت"),
        nav("messages", "review", "پیامک بانکی", "پیامک ها", "پیامک", "اس ام اس"),
        nav("blocked", "blockedSenders", "فرستنده های مسدود", "فرستنده مسدود", "فرستنده های مسدود شده"),
        nav("civic", "civicCenter", "مرکز شهروندی", "خدمات شهروندی", "قبض ها", "جریمه ها"),
        nav("categories", "categories", "دسته بندی ها", "دسته بندی", "دسته ها"),

        draft("check.create", "checks", listOf("چک", "چک جدید", "چک دریافتی", "چک صادره", "چک صیادی")),
        CommandRule(CommandIntent("check.issued", CommandKind.CREATE_DRAFT, "checks"), listOf("چک", "چک صیادی"), listOf("صادر کردم", "صادر شد", "دادم", "کشیدم", "نوشتم", "صادر کردم برای", "بهش دادم", "به او دادم")),
        CommandRule(CommandIntent("check.received", CommandKind.CREATE_DRAFT, "checks"), listOf("چک", "چک صیادی"), listOf("دریافت کردم", "دریافت شد", "گرفتم", "بهم داد", "به من داد", "تحویل گرفتم", "ازش گرفتم", "از او گرفتم")),
        draft("loan.create", "loans", listOf("وام", "تسهیلات", "وام جدید")),
        CommandRule(CommandIntent("loan.borrowed", CommandKind.CREATE_DRAFT, "loans"), listOf("وام", "تسهیلات"), listOf("گرفتم", "دریافت کردم", "به من دادند", "به من دادن")),
        CommandRule(CommandIntent("loan.lent", CommandKind.CREATE_DRAFT, "loans"), listOf("وام", "تسهیلات"), listOf("دادم", "پرداخت کردم", "پرداخت شد")),
        CommandRule(CommandIntent("debt.receivable", CommandKind.CREATE_DRAFT, "debts"), listOf("قرض"), listOf("دادم", "پرداختم", "قرض دادم")),
        CommandRule(CommandIntent("debt.payable", CommandKind.CREATE_DRAFT, "debts"), listOf("قرض"), listOf("گرفتم", "دریافت کردم", "قرض گرفتم")),
        CommandRule(CommandIntent("installment.payment", CommandKind.CREATE_DRAFT, "loans"), listOf("قسط", "قسط وام"), listOf("پرداخت کردم", "پرداختم", "دادم", "واریز کردم")),
        draft("debt.create", "debts", listOf("بدهی", "طلب", "قرض", "بدهی جدید")),
        draft("asset.create", "assets", listOf("دارایی", "طلای جدید", "خرید طلا", "خرید سکه", "خرید ارز", "ارز دیجیتال", "دلار", "یورو", "تتر", "بیت کوین", "سهام", "ملک", "طلا", "سکه"), listOf("خریدم", "خرید کردم", "فروختم", "فروش کردم")),
        draft("vehicle.create", "vehicles", listOf("خودرو", "ماشین", "وسیله نقلیه", "موتورسیکلت"), listOf("خریدم", "فروختم")),
        draft("reminder.create", "reminders", listOf("یادآوری", "یاداور", "یادآوری جدید"), listOf("یادم بنداز", "یادم بیار", "یادآوری کن", "یاداور شو")),
        draft("note.create", "notes", listOf("یادداشت", "یادداشت جدید", "یادداشت من")),
        draft("bill.create", "civicCenter", listOf("قبض", "قبض برق", "قبض آب", "قبض گاز", "قبض تلفن")),
        draft("fine.create", "civicCenter", listOf("جریمه", "خلافی", "جریمه رانندگی")),
        draft("transaction.expense", "quickAdd", listOf("هزینه", "خرج", "برداشت"), listOf("کردم", "پرداختم", "شد")),
        draft("transaction.income", "quickAdd", listOf("درآمد", "واریز", "دریافتی"), listOf("گرفتم", "شد", "دریافت کردم")),
        draft("transaction.transfer", "quickAdd", listOf("انتقال", "انتقال وجه", "کارت به کارت"), listOf("کردم", "انجام دادم")),
        setting("font.increase", listOf("فونت", "متن", "نوشته", "اندازه متن", "اندازه نوشته", "اندازه فونت"), listOf("بزرگ کن", "بزرگتر کن", "بزرگ تر کن", "درشت کن", "درشت تر کن", "افزایش بده", "بیشتر کن", "ببر بالا", "بزرگ بشه", "زیاد کن", "بزرگش کن", "درشتش کن", "درشت ترش کن", "بزرگترش کن")),
        setting("font.decrease", listOf("فونت", "متن", "نوشته", "اندازه متن", "اندازه نوشته", "اندازه فونت"), listOf("کوچک کن", "کوچیک کن", "کوچکتر کن", "کوچیک تر کن", "ریز کن", "ریزتر کن", "کاهش بده", "کمتر کن", "ببر پایین", "کوچیک بشه", "کم کن", "کوچیکش کن", "کوچکش کن", "ریزترش کن", "کوچکترش کن")),
        setting("font.reset", listOf("فونت", "متن", "نوشته", "اندازه متن", "اندازه فونت"), listOf("استاندارد کن", "پیش فرض کن", "عادی کن", "به حالت اول برگردون", "بازنشانی کن")),
        setting("theme.dark", listOf("تم", "ظاهر", "حالت برنامه"), listOf("تیره کن", "تاریک کن", "دارک کن", "حالت شب بذار", "شب کن")),
        setting("theme.light", listOf("تم", "ظاهر", "حالت برنامه"), listOf("روشن کن", "حالت روز بذار", "روشن بذار", "لایت کن")),
        setting("money.toman", listOf("واحد پول", "واحد مبلغ", "واحد مبالغ"), listOf("تومان کن", "تومن کن", "تومان بذار", "تومن بذار", "به تومان تغییر بده")),
        setting("money.rial", listOf("واحد پول", "واحد مبلغ", "واحد مبالغ"), listOf("ریال کن", "ریال بذار", "به ریال تغییر بده"))
    ) + listOf(
        mutations("check", "checks", "چک", "چک من"),
        mutations("transaction", "transactions", "تراکنش", "تراکنش من"),
        mutations("account", "accounts", "حساب", "حساب بانکی"),
        mutations("loan", "loans", "وام", "تسهیلات"),
        mutations("debt", "debts", "بدهی", "طلب", "قرض"),
        mutations("asset", "assets", "دارایی", "طلا", "ارز دیجیتال", "سکه"),
        mutations("vehicle", "vehicles", "ماشین", "خودرو", "موتورسیکلت"),
        mutations("reminder", "reminders", "یادآوری", "یاداور"),
        mutations("note", "notes", "یادداشت"),
        mutations("bill", "civicCenter", "قبض"),
        mutations("fine", "civicCenter", "جریمه", "خلافی"),
        mutations("category", "categories", "دسته بندی")
    ).flatten()
}
