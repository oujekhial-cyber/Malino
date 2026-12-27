package ir.kharjyar.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import ir.kharjyar.app.core.money.MoneyUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class VoiceEngine { VOSK, SYSTEM }
/** تم بصری برنامه. */
enum class Palette {
    SAKURA, VIOLET, LOTUS, OCEAN, GOLD,
    /** دو عضو یک خانواده تطبیقی؛ در حالت SYSTEM بر اساس شب/روز گوشی جابه‌جا می‌شوند. */
    MINIMAL_DAY, MINIMAL_NIGHT
}
enum class WidgetContent { TODAY_EXPENSE, MONTH_EXPENSE, SUMMARY, RECENT }

/** سبک نمایش ارقام در کل برنامه و ویجت. */
enum class DigitStyle { PERSIAN, LATIN }

/** تراز افقی متن‌ها در ویجت. */
/**
 * قالب آماده ویجت، بر پایه شش طرحی که کاربر انتخاب کرده است.
 * هر قالب چیدمان و اندازه‌های خودش را دارد و نیازی به تنظیم دستی نیست.
 */
enum class WidgetLayout {
    /** ۱ — لوکس: قاب طلایی، ساعت خیلی بزرگ، ردیف‌های جداشده با خط. */
    ROYAL,
    /** ۲ — مینیمال: عنوان بالا-راست، ساعت بزرگ سمت چپ. */
    MINIMAL,
    /** ۳ — کارتی: عنوان و ساعت در یک ردیف، مقادیر در دو نوار جدا. */
    PANELS,
    /** ۴ — ستونی: سربرگ کامل بالا، مقادیر در دو کارت بزرگ زیر آن. */
    STACKED,
    /** ۵ — دوبخشی: خط عمودی وسط، مقادیر راست و ساعت چپ. */
    SPLIT,
    /** ۶ — شیشه‌ای: مثل دوبخشی با قاب نورانی و تاکید بیشتر روی شفافیت. */
    GLASS
}

enum class WidgetAlign { START, CENTER, END }

/** جای عمودی متن‌های ویجت: بالا، وسط یا پایین. */
enum class WidgetVAlign { TOP, CENTER, BOTTOM }

/** بازه‌های مجاز بارگذاری پیامک‌های شهروندی بر حسب روز؛ صفر = فقط روز جاری. */
val CIVIC_SMS_WINDOWS = listOf(0, 7, 30, 180, 365)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val palette: Palette = Palette.SAKURA,
    val moneyUnit: MoneyUnit = MoneyUnit.RIAL,
    val appLockEnabled: Boolean = false,
    val lockTimeoutSeconds: Int = 60,
    val onboardingDone: Boolean = false,
    val widgetContent: WidgetContent = WidgetContent.SUMMARY,
    /** قالب ظاهری ویجت. */
    val widgetLayout: WidgetLayout = WidgetLayout.SPLIT,
    val widgetShowNumbers: Boolean = true,
    /** اگر قفل فعال است، نمایش اعداد در ویجت باید صریحاً مجاز شود. */
    val widgetShowNumbersWhenLocked: Boolean = false,
    /** حساب پیش‌فرض داشبورد و ویجت. null یعنی «همه حساب‌ها». */
    val defaultAccountId: Long? = null,
    /** نمایش ساعت و تاریخ در سمت راست ویجت. */
    val widgetShowClock: Boolean = true,
    /** میزان شیشه‌ای/شفاف بودن پس‌زمینه ویجت: ۰ کاملاً شفاف تا ۱۰۰ کاملاً مات. */
    val widgetOpacity: Int = 50,
    /** اندازه فونت ساعت ویجت بر حسب sp. */
    val widgetClockSize: Int = 40,
    /** اندازه فونت تاریخ‌های ویجت بر حسب sp. */
    val widgetDateSize: Int = 13,
    /** اندازه فونت اعداد مالی ویجت بر حسب sp. */
    val widgetValueSize: Int = 14,
    /** اندازه فونت برچسب‌های ویجت بر حسب sp. */
    val widgetLabelSize: Int = 10,
    /** نمایش تاریخ شمسی و میلادی زیر ساعت ویجت. */
    val widgetShowDates: Boolean = true,
    /** نمایش نام «خرج‌یار» روی ویجت. */
    val widgetShowTitle: Boolean = true,
    val widgetShowWeather: Boolean = true,
    val widgetPalette: Palette = Palette.SAKURA,
    val widgetTitleSize: Int = 15,
    val widgetWeatherSize: Int = 12,
    /** اندازه مستقل آیکون وضعیت هوا بر حسب dp. */
    val widgetWeatherIconSize: Int = 24,
    /** چیدمان آزاد ذخیره‌شده؛ null یعنی قالب استاندارد قدیمی. */
    val widgetFreePlacement: String? = null,
    val widgetWeatherAlign: WidgetAlign = WidgetAlign.CENTER,
    val widgetWeatherVAlign: WidgetVAlign = WidgetVAlign.TOP,
    /** آیا یک‌بار به‌صورت خودکار پیشنهاد افزودن ویجت داده شده است؟ */
    val widgetAutoPinned: Boolean = false,
    /** جلوگیری از اسکرین‌شات و ضبط صفحه (FLAG_SECURE). */
    val secureScreen: Boolean = false,
    /** ارقام فارسی یا لاتین در کل برنامه و ویجت. */
    val digitStyle: DigitStyle = DigitStyle.PERSIAN,
    /** حرکت آرام هاله نور شیشه‌ای روی کارت‌های صفحه خانه. */
    val cardShine: Boolean = true,
    /** مقیاس متن و اعداد کل برنامه؛ ۱۰۰ اندازه استاندارد است. */
    val appFontScale: Int = 100,
    /** نمایش مبالغ در کارت خانه (با دکمه چشم عوض می‌شود و ماندگار است). */
    val amountsVisible: Boolean = true,
    val showHomeSummaryCard: Boolean = true,
    /** سقف ماهانه ریالی برای هر دسته، تکرارشونده در همه ماه‌ها. */
    val categoryBudgets: Map<Long, Long> = emptyMap(),
    val monthlyBudgets: Map<Long, Long> = emptyMap(),
    val homeShortcuts: List<String> = DEFAULT_HOME_SHORTCUTS,
    val bankFeePercent: Float = 1f,
    val dashboardAccountOrder: List<Long> = emptyList(),
    /** ترتیب دلخواه پلاک‌ها در صفحه وسایل نقلیه. */
    val vehicleOrder: List<Long> = emptyList(),
    /** چیدمان متن‌های ویجت. */
    val widgetTitleAlign: WidgetAlign = WidgetAlign.START,
    /** جای مستقل قیمت‌ها و برچسب‌های مالی. */
    val widgetValuesAlign: WidgetAlign = WidgetAlign.START,
    val widgetClockAlign: WidgetAlign = WidgetAlign.CENTER,
    /** جای عمودی مستقل نام برنامه و خط زیر آن. */
    val widgetTitleVAlign: WidgetVAlign = WidgetVAlign.TOP,
    val widgetValuesVAlign: WidgetVAlign = WidgetVAlign.CENTER,
    /** جای عمودی ستون ساعت و تاریخ. */
    val widgetClockVAlign: WidgetVAlign = WidgetVAlign.CENTER,
    /** ترتیب عمودی پنل ساعت نسبت به تاریخ‌ها. */
    val widgetDatesBelowClock: Boolean = true,
    /** فاصله عمودی پنل ساعت از بالای ویجت (۰=وسط، منفی=بالاتر، مثبت=پایین‌تر) بر حسب dp. */
    val widgetClockOffsetY: Int = 0,
    /** فاصله عمودی متن‌های خرج‌یار بر حسب dp. */
    val widgetTitleOffsetY: Int = 0,
    /** قابلیت آنلاین آزمایشی؛ پیش‌فرض خاموش است و کلید آن جداگانه در Keystore می‌ماند. */
    val experimentalAiEnabled: Boolean = false,
    /** ثبت خودکار فقط پس از تکمیل همه فیلدهای اجباری؛ پیش‌فرض خاموش. */
    val aiAutoRegisterEnabled: Boolean = false,
    /** Default speech engine for the smart command center; home remains independently configured. */
    val commandVoiceEngine: VoiceEngine = VoiceEngine.VOSK,
    /** بازهٔ بارگذاری پیامک‌های خوانده‌نشدهٔ شهروندی از صندوق پیامک؛ پیش‌فرض یک سال. */
    val civicSmsWindowDays: Int = 365
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val PALETTE = stringPreferencesKey("palette")
        val MONEY_UNIT = stringPreferencesKey("money_unit")
        val APP_LOCK = booleanPreferencesKey("app_lock")
        val LOCK_TIMEOUT = intPreferencesKey("lock_timeout")
        val ONBOARDING = booleanPreferencesKey("onboarding_done")
        val WIDGET_CONTENT = stringPreferencesKey("widget_content")
        val WIDGET_NUMBERS = booleanPreferencesKey("widget_numbers")
        val WIDGET_NUMBERS_LOCKED = booleanPreferencesKey("widget_numbers_locked")
        val DEFAULT_ACCOUNT = longPreferencesKey("default_account_id")
        val WIDGET_CLOCK = booleanPreferencesKey("widget_clock")
        val WIDGET_OPACITY = intPreferencesKey("widget_opacity")
        val WIDGET_CLOCK_SIZE = intPreferencesKey("widget_clock_size")
        val WIDGET_DATE_SIZE = intPreferencesKey("widget_date_size")
        val WIDGET_VALUE_SIZE = intPreferencesKey("widget_value_size")
        val WIDGET_LABEL_SIZE = intPreferencesKey("widget_label_size")
        val WIDGET_DATES = booleanPreferencesKey("widget_dates")
        val WIDGET_TITLE = booleanPreferencesKey("widget_title")
        val WIDGET_WEATHER = booleanPreferencesKey("widget_weather")
        val WIDGET_PALETTE = stringPreferencesKey("widget_palette")
        val WIDGET_TITLE_SIZE = intPreferencesKey("widget_title_size")
        val WIDGET_WEATHER_SIZE = intPreferencesKey("widget_weather_size")
        val WIDGET_WEATHER_ICON_SIZE = intPreferencesKey("widget_weather_icon_size")
        val WIDGET_FREE_PLACEMENT = stringPreferencesKey("widget_free_placement")
        val W_WEATHER_ALIGN = stringPreferencesKey("w_weather_align")
        val W_WEATHER_VALIGN = stringPreferencesKey("w_weather_valign")
        val WIDGET_AUTO_PIN = booleanPreferencesKey("widget_auto_pin")
        // نسخه‌های قدیمی هنگام auto-pin به‌اشتباه ROYAL را تحمیل می‌کردند.
        val WIDGET_SPLIT_DEFAULT_MIGRATED = booleanPreferencesKey("widget_split_default_migrated")
        val SECURE_SCREEN = booleanPreferencesKey("secure_screen")
        val DIGIT_STYLE = stringPreferencesKey("digit_style")
        val CARD_SHINE = booleanPreferencesKey("card_shine")
        val APP_FONT_SCALE = intPreferencesKey("app_font_scale")
        val AMOUNTS_VISIBLE = booleanPreferencesKey("amounts_visible")
        val SHOW_HOME_SUMMARY_CARD = booleanPreferencesKey("show_home_summary_card")
        val HOME_SHORTCUTS = stringPreferencesKey("home_shortcuts")
        val CATEGORY_BUDGETS = stringPreferencesKey("category_budgets")
        val MONTHLY_BUDGETS = stringPreferencesKey("monthly_budgets")
        val BANK_FEE_PERCENT = floatPreferencesKey("bank_fee_percent_decimal")
        val BANK_FEE_PERCENT_LEGACY = intPreferencesKey("bank_fee_percent")
        val DASHBOARD_ACCOUNT_ORDER = stringPreferencesKey("dashboard_account_order")
        val VEHICLE_ORDER = stringPreferencesKey("vehicle_order")
        val W_TITLE_ALIGN = stringPreferencesKey("w_title_align")
        val W_VALUES_ALIGN = stringPreferencesKey("w_values_align")
        val W_VALUES_VALIGN = stringPreferencesKey("w_values_valign")
        val W_CLOCK_ALIGN = stringPreferencesKey("w_clock_align")
        val W_LAYOUT = stringPreferencesKey("w_layout")
        val W_TITLE_VALIGN = stringPreferencesKey("w_title_valign")
        val W_CLOCK_VALIGN = stringPreferencesKey("w_clock_valign")
        val W_DATES_BELOW = booleanPreferencesKey("w_dates_below")
        val W_CLOCK_OFFSET_Y = intPreferencesKey("w_clock_offset_y")
        val W_TITLE_OFFSET_Y = intPreferencesKey("w_title_offset_y")
        val EXPERIMENTAL_AI_ENABLED = booleanPreferencesKey("experimental_ai_enabled")
        val AI_AUTO_REGISTER_ENABLED = booleanPreferencesKey("ai_auto_register_enabled")
        // Reset the ambiguous first-version selection once; subsequent choices persist normally.
        val COMMAND_VOICE_ENGINE = stringPreferencesKey("command_voice_engine_v2")
        val CIVIC_SMS_WINDOW_DAYS = intPreferencesKey("civic_sms_window_days")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            themeMode = enumOf(p[Keys.THEME], ThemeMode.LIGHT),
            palette = enumOf(p[Keys.PALETTE], Palette.SAKURA),
            moneyUnit = enumOf(p[Keys.MONEY_UNIT], MoneyUnit.RIAL),
            appLockEnabled = p[Keys.APP_LOCK] ?: false,
            lockTimeoutSeconds = p[Keys.LOCK_TIMEOUT] ?: 60,
            onboardingDone = p[Keys.ONBOARDING] ?: false,
            widgetContent = enumOf(p[Keys.WIDGET_CONTENT], WidgetContent.SUMMARY),
            widgetLayout = WidgetLayout.SPLIT, // Legacy and restored templates always use the split skin.
            widgetShowNumbers = p[Keys.WIDGET_NUMBERS] ?: true,
            widgetShowNumbersWhenLocked = p[Keys.WIDGET_NUMBERS_LOCKED] ?: false,
            defaultAccountId = p[Keys.DEFAULT_ACCOUNT]?.takeIf { it > 0 },
            widgetShowClock = p[Keys.WIDGET_CLOCK] ?: true,
            widgetOpacity = (p[Keys.WIDGET_OPACITY] ?: 50).coerceIn(0, 100),
            widgetClockSize = (p[Keys.WIDGET_CLOCK_SIZE] ?: 40).coerceIn(18, 72),
            widgetDateSize = (p[Keys.WIDGET_DATE_SIZE] ?: 13).coerceIn(8, 28),
            widgetValueSize = (p[Keys.WIDGET_VALUE_SIZE] ?: 14).coerceIn(9, 30),
            widgetLabelSize = (p[Keys.WIDGET_LABEL_SIZE] ?: 10).coerceIn(7, 22),
            widgetShowDates = p[Keys.WIDGET_DATES] ?: true,
            widgetShowTitle = p[Keys.WIDGET_TITLE] ?: true,
            widgetShowWeather = p[Keys.WIDGET_WEATHER] ?: true,
            widgetPalette = enumOf(p[Keys.WIDGET_PALETTE], Palette.SAKURA),
            widgetTitleSize = (p[Keys.WIDGET_TITLE_SIZE] ?: 15).coerceIn(9, 30),
            widgetWeatherSize = (p[Keys.WIDGET_WEATHER_SIZE] ?: 12).coerceIn(8, 28),
            widgetWeatherIconSize = (p[Keys.WIDGET_WEATHER_ICON_SIZE] ?: 24).coerceIn(12, 48),
            widgetFreePlacement = p[Keys.WIDGET_FREE_PLACEMENT],
            widgetWeatherAlign = enumOf(p[Keys.W_WEATHER_ALIGN], WidgetAlign.CENTER),
            widgetWeatherVAlign = enumOf(p[Keys.W_WEATHER_VALIGN], WidgetVAlign.TOP),
            widgetAutoPinned = p[Keys.WIDGET_AUTO_PIN] ?: false,
            secureScreen = p[Keys.SECURE_SCREEN] ?: false,
            digitStyle = enumOf(p[Keys.DIGIT_STYLE], DigitStyle.PERSIAN).also {
                // پرچم سراسری ارقام همگام با تنظیم کاربر نگه داشته می‌شود
                ir.kharjyar.app.core.text.Digits.usePersianDigits = it == DigitStyle.PERSIAN
            },
            cardShine = true, // Old preferences/backups cannot turn the permanent frame off.
            appFontScale = (p[Keys.APP_FONT_SCALE] ?: 100).coerceIn(85, 130),
            amountsVisible = p[Keys.AMOUNTS_VISIBLE] ?: true,
            showHomeSummaryCard = p[Keys.SHOW_HOME_SUMMARY_CARD] ?: true,
            categoryBudgets = parseCategoryBudgets(p[Keys.CATEGORY_BUDGETS].orEmpty()),
            monthlyBudgets = parseCategoryBudgets(p[Keys.MONTHLY_BUDGETS].orEmpty()),
            homeShortcuts = p[Keys.HOME_SHORTCUTS]?.let(::parseHomeShortcuts) ?: DEFAULT_HOME_SHORTCUTS,
            bankFeePercent = (p[Keys.BANK_FEE_PERCENT] ?: p[Keys.BANK_FEE_PERCENT_LEGACY]?.toFloat() ?: 1f).coerceIn(0f, 100f),
            dashboardAccountOrder = p[Keys.DASHBOARD_ACCOUNT_ORDER]?.split(',')?.mapNotNull { it.toLongOrNull() } ?: emptyList(),
            vehicleOrder = p[Keys.VEHICLE_ORDER]?.split(',')?.mapNotNull { it.toLongOrNull() } ?: emptyList(),
            widgetTitleAlign = enumOf(p[Keys.W_TITLE_ALIGN], WidgetAlign.START),
            widgetValuesAlign = enumOf(p[Keys.W_VALUES_ALIGN], WidgetAlign.START),
            widgetClockAlign = enumOf(p[Keys.W_CLOCK_ALIGN], WidgetAlign.CENTER),
            widgetTitleVAlign = enumOf(p[Keys.W_TITLE_VALIGN], WidgetVAlign.TOP),
            widgetValuesVAlign = enumOf(p[Keys.W_VALUES_VALIGN], WidgetVAlign.CENTER),
            widgetClockVAlign = enumOf(p[Keys.W_CLOCK_VALIGN], WidgetVAlign.CENTER),
            widgetDatesBelowClock = p[Keys.W_DATES_BELOW] ?: true,
            widgetClockOffsetY = (p[Keys.W_CLOCK_OFFSET_Y] ?: 0).coerceIn(-40, 40),
            widgetTitleOffsetY = (p[Keys.W_TITLE_OFFSET_Y] ?: 0).coerceIn(-40, 40),
            experimentalAiEnabled = p[Keys.EXPERIMENTAL_AI_ENABLED] ?: false,
            aiAutoRegisterEnabled = p[Keys.AI_AUTO_REGISTER_ENABLED] ?: false,
            commandVoiceEngine = enumOf(p[Keys.COMMAND_VOICE_ENGINE], VoiceEngine.VOSK),
            civicSmsWindowDays = (p[Keys.CIVIC_SMS_WINDOW_DAYS] ?: 365).let { v -> if (v in CIVIC_SMS_WINDOWS) v else 365 }
        )
    }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setThemeMode(v: ThemeMode) = edit { it[Keys.THEME] = v.name }
    suspend fun setPalette(v: Palette) = edit { it[Keys.PALETTE] = v.name }
    suspend fun setMoneyUnit(v: MoneyUnit) = edit { it[Keys.MONEY_UNIT] = v.name }
    suspend fun setAppLock(v: Boolean) = edit { it[Keys.APP_LOCK] = v }
    suspend fun setLockTimeout(v: Int) = edit { it[Keys.LOCK_TIMEOUT] = v }
    suspend fun setOnboardingDone(v: Boolean) = edit { it[Keys.ONBOARDING] = v }
    suspend fun setWidgetContent(v: WidgetContent) = edit { it[Keys.WIDGET_CONTENT] = v.name }
    suspend fun setWidgetLayout(v: WidgetLayout) = edit {
        it[Keys.W_LAYOUT] = v.name
        // انتخاب بعدی کاربر (حتی لوکس) باید محترم بماند و دیگر مهاجرت نشود.
        it[Keys.WIDGET_SPLIT_DEFAULT_MIGRATED] = true
    }
    suspend fun setHomeShortcuts(routes: List<String>) = edit { it[Keys.HOME_SHORTCUTS] = parseHomeShortcuts(routes.joinToString(",")).joinToString(",") }

    suspend fun setCategoryBudget(categoryId: Long, amountRial: Long?) = edit { p ->
        val values = parseCategoryBudgets(p[Keys.CATEGORY_BUDGETS].orEmpty()).toMutableMap()
        if (amountRial == null || amountRial <= 0) values.remove(categoryId) else values[categoryId] = amountRial
        p[Keys.CATEGORY_BUDGETS] = encodeCategoryBudgets(values)
    }

    suspend fun setMonthlyBudget(year: Int, month: Int, amountRial: Long?) = edit { p ->
        require(year in 1..3177 && month in 1..12)
        val key = year.toLong() * 100 + month
        val values = parseCategoryBudgets(p[Keys.MONTHLY_BUDGETS].orEmpty()).toMutableMap()
        if (amountRial == null || amountRial <= 0) values.remove(key) else values[key] = amountRial
        p[Keys.MONTHLY_BUDGETS] = encodeCategoryBudgets(values)
    }

    suspend fun setWidgetShowNumbers(v: Boolean) = edit { it[Keys.WIDGET_NUMBERS] = v }
    suspend fun setWidgetShowNumbersWhenLocked(v: Boolean) = edit { it[Keys.WIDGET_NUMBERS_LOCKED] = v }
    suspend fun setDefaultAccount(v: Long?) = edit { it[Keys.DEFAULT_ACCOUNT] = v ?: 0L }
    suspend fun setWidgetShowClock(v: Boolean) = edit { it[Keys.WIDGET_CLOCK] = v }
    suspend fun setWidgetOpacity(v: Int) = edit { it[Keys.WIDGET_OPACITY] = v.coerceIn(0, 100) }
    suspend fun setWidgetClockSize(v: Int) = edit { it[Keys.WIDGET_CLOCK_SIZE] = v.coerceIn(18, 72) }
    suspend fun setWidgetDateSize(v: Int) = edit { it[Keys.WIDGET_DATE_SIZE] = v.coerceIn(8, 28) }
    suspend fun setWidgetValueSize(v: Int) = edit { it[Keys.WIDGET_VALUE_SIZE] = v.coerceIn(9, 30) }
    suspend fun setWidgetLabelSize(v: Int) = edit { it[Keys.WIDGET_LABEL_SIZE] = v.coerceIn(7, 22) }
    suspend fun setWidgetShowDates(v: Boolean) = edit { it[Keys.WIDGET_DATES] = v }
    suspend fun setWidgetShowTitle(v: Boolean) = edit { it[Keys.WIDGET_TITLE] = v }
    suspend fun setWidgetShowWeather(v: Boolean) = edit { it[Keys.WIDGET_WEATHER] = v }
    suspend fun setWidgetPalette(v: Palette) = edit { it[Keys.WIDGET_PALETTE] = v.name }
    suspend fun setWidgetTitleSize(v: Int) = edit { it[Keys.WIDGET_TITLE_SIZE] = v.coerceIn(9, 30) }
    suspend fun setWidgetWeatherSize(v: Int) = edit { it[Keys.WIDGET_WEATHER_SIZE] = v.coerceIn(8, 28) }
    suspend fun setWidgetFreePlacement(v: String) = edit { p ->
        ir.kharjyar.app.widget.FreeWidgetPlacement.decode(v)?.let { p[Keys.WIDGET_FREE_PLACEMENT] = it.encode() }
    }
    /** Restore the same split positions used by a full widget reset, without changing its content or sizes. */
    suspend fun resetWidgetPlacement() = edit { p ->
        p.remove(Keys.WIDGET_FREE_PLACEMENT)
        p.remove(Keys.W_TITLE_ALIGN); p.remove(Keys.W_VALUES_ALIGN); p.remove(Keys.W_VALUES_VALIGN)
        p.remove(Keys.W_CLOCK_ALIGN); p.remove(Keys.W_TITLE_VALIGN); p.remove(Keys.W_CLOCK_VALIGN)
        p.remove(Keys.W_WEATHER_ALIGN); p.remove(Keys.W_WEATHER_VALIGN)
    }
    suspend fun setWidgetWeatherIconSize(v: Int) = edit { it[Keys.WIDGET_WEATHER_ICON_SIZE] = v.coerceIn(12, 48) }
    suspend fun setWidgetWeatherAlign(v: WidgetAlign) = edit { it[Keys.W_WEATHER_ALIGN] = v.name }
    suspend fun setWidgetWeatherVAlign(v: WidgetVAlign) = edit { it[Keys.W_WEATHER_VALIGN] = v.name }
    suspend fun resetWidget() = edit { p ->
        p.remove(Keys.W_LAYOUT); p.remove(Keys.WIDGET_CONTENT); p.remove(Keys.WIDGET_PALETTE)
        p.remove(Keys.W_TITLE_ALIGN); p.remove(Keys.W_VALUES_ALIGN); p.remove(Keys.W_VALUES_VALIGN); p.remove(Keys.W_CLOCK_ALIGN); p.remove(Keys.W_TITLE_VALIGN); p.remove(Keys.W_CLOCK_VALIGN)
        p.remove(Keys.W_WEATHER_ALIGN); p.remove(Keys.W_WEATHER_VALIGN)
        p.remove(Keys.WIDGET_CLOCK); p.remove(Keys.WIDGET_DATES); p.remove(Keys.WIDGET_TITLE); p.remove(Keys.WIDGET_WEATHER); p.remove(Keys.WIDGET_NUMBERS)
        p.remove(Keys.WIDGET_OPACITY); p.remove(Keys.WIDGET_CLOCK_SIZE); p.remove(Keys.WIDGET_DATE_SIZE); p.remove(Keys.WIDGET_VALUE_SIZE); p.remove(Keys.WIDGET_LABEL_SIZE); p.remove(Keys.WIDGET_TITLE_SIZE); p.remove(Keys.WIDGET_WEATHER_SIZE); p.remove(Keys.WIDGET_WEATHER_ICON_SIZE); p.remove(Keys.WIDGET_FREE_PLACEMENT)
    }
    suspend fun setWidgetAutoPinned(v: Boolean) = edit { it[Keys.WIDGET_AUTO_PIN] = v }
    suspend fun setSecureScreen(v: Boolean) = edit { it[Keys.SECURE_SCREEN] = v }
    suspend fun setDigitStyle(v: DigitStyle) = edit { it[Keys.DIGIT_STYLE] = v.name }
    suspend fun setCardShine(v: Boolean) = edit { it[Keys.CARD_SHINE] = v }
    suspend fun setAppFontScale(v: Int) = edit { it[Keys.APP_FONT_SCALE] = v.coerceIn(85, 130) }
    suspend fun setAmountsVisible(v: Boolean): Boolean {
        edit { it[Keys.AMOUNTS_VISIBLE] = v }
        return ir.kharjyar.app.widget.WidgetUpdater.updateNow(context)
    }
    suspend fun setShowHomeSummaryCard(v: Boolean) = edit { it[Keys.SHOW_HOME_SUMMARY_CARD] = v }
    suspend fun setBankFeePercent(v: Float) = edit { it[Keys.BANK_FEE_PERCENT] = v.coerceIn(0f,100f) }
    suspend fun setDashboardAccountOrder(ids: List<Long>) = edit { it[Keys.DASHBOARD_ACCOUNT_ORDER] = ids.joinToString(",") }
    suspend fun setVehicleOrder(ids: List<Long>) = edit { it[Keys.VEHICLE_ORDER] = ids.joinToString(",") }
    suspend fun setWidgetTitleAlign(v: WidgetAlign) = edit { it[Keys.W_TITLE_ALIGN] = v.name }
    suspend fun setWidgetValuesAlign(v: WidgetAlign) = edit { it[Keys.W_VALUES_ALIGN] = v.name }
    suspend fun setWidgetValuesVAlign(v: WidgetVAlign) = edit { it[Keys.W_VALUES_VALIGN] = v.name }
    suspend fun setWidgetClockAlign(v: WidgetAlign) = edit { it[Keys.W_CLOCK_ALIGN] = v.name }
    suspend fun setWidgetTitleVAlign(v: WidgetVAlign) = edit { it[Keys.W_TITLE_VALIGN] = v.name }
    suspend fun setWidgetClockVAlign(v: WidgetVAlign) = edit { it[Keys.W_CLOCK_VALIGN] = v.name }
    suspend fun setWidgetDatesBelowClock(v: Boolean) = edit { it[Keys.W_DATES_BELOW] = v }
    suspend fun setWidgetClockOffsetY(v: Int) = edit { it[Keys.W_CLOCK_OFFSET_Y] = v.coerceIn(-40, 40) }
    suspend fun setWidgetTitleOffsetY(v: Int) = edit { it[Keys.W_TITLE_OFFSET_Y] = v.coerceIn(-40, 40) }
    suspend fun setExperimentalAiEnabled(v: Boolean) = edit { it[Keys.EXPERIMENTAL_AI_ENABLED] = v }
    suspend fun setAiAutoRegisterEnabled(v: Boolean) = edit { it[Keys.AI_AUTO_REGISTER_ENABLED] = v }
    suspend fun setCommandVoiceEngine(v: VoiceEngine) = edit { it[Keys.COMMAND_VOICE_ENGINE] = v.name }
    suspend fun setCivicSmsWindowDays(v: Int) = edit { it[Keys.CIVIC_SMS_WINDOW_DAYS] = if (v in CIVIC_SMS_WINDOWS) v else 365 }

    /** تمام انتخاب‌های کاربر برای بازیابی کامل پس از نصب مجدد. */
    suspend fun exportForBackup(): Map<String, String> {
        val s = current()
        return mapOf(
            "theme_mode" to s.themeMode.name, "palette" to s.palette.name, "money_unit" to s.moneyUnit.name,
            "command_voice_engine" to s.commandVoiceEngine.name,
            "app_lock" to s.appLockEnabled.toString(), "lock_timeout" to s.lockTimeoutSeconds.toString(), "onboarding_done" to s.onboardingDone.toString(),
            "widget_content" to s.widgetContent.name, "w_layout" to s.widgetLayout.name,
            "widget_numbers" to s.widgetShowNumbers.toString(), "widget_numbers_locked" to s.widgetShowNumbersWhenLocked.toString(),
            "default_account_id" to (s.defaultAccountId?.toString() ?: ""), "widget_clock" to s.widgetShowClock.toString(),
            "widget_opacity" to s.widgetOpacity.toString(), "widget_clock_size" to s.widgetClockSize.toString(), "widget_date_size" to s.widgetDateSize.toString(),
            "widget_value_size" to s.widgetValueSize.toString(), "widget_label_size" to s.widgetLabelSize.toString(), "widget_dates" to s.widgetShowDates.toString(),
            "widget_title" to s.widgetShowTitle.toString(), "widget_weather" to s.widgetShowWeather.toString(), "widget_palette" to s.widgetPalette.name,
            "widget_title_size" to s.widgetTitleSize.toString(), "widget_weather_size" to s.widgetWeatherSize.toString(), "widget_weather_icon_size" to s.widgetWeatherIconSize.toString(), "widget_free_placement" to (s.widgetFreePlacement ?: ""),
            "w_weather_align" to s.widgetWeatherAlign.name, "w_weather_valign" to s.widgetWeatherVAlign.name, "widget_auto_pin" to s.widgetAutoPinned.toString(),
            "secure_screen" to s.secureScreen.toString(), "digit_style" to s.digitStyle.name, "card_shine" to s.cardShine.toString(),
            "app_font_scale" to s.appFontScale.toString(), "amounts_visible" to s.amountsVisible.toString(), "show_home_summary_card" to s.showHomeSummaryCard.toString(), "bank_fee_percent" to s.bankFeePercent.toString(),
            "dashboard_account_order" to s.dashboardAccountOrder.joinToString(","), "vehicle_order" to s.vehicleOrder.joinToString(","), "w_title_align" to s.widgetTitleAlign.name, "w_values_align" to s.widgetValuesAlign.name, "w_values_valign" to s.widgetValuesVAlign.name, "w_clock_align" to s.widgetClockAlign.name,
            "w_title_valign" to s.widgetTitleVAlign.name, "w_clock_valign" to s.widgetClockVAlign.name, "w_dates_below" to s.widgetDatesBelowClock.toString(),
            "w_clock_offset_y" to s.widgetClockOffsetY.toString(), "w_title_offset_y" to s.widgetTitleOffsetY.toString(),
            "category_budgets" to encodeCategoryBudgets(s.categoryBudgets), "monthly_budgets" to encodeCategoryBudgets(s.monthlyBudgets), "home_shortcuts" to s.homeShortcuts.joinToString(","),
            "weather_city" to ir.kharjyar.app.weather.WeatherService.city(context), "weather_province" to (ir.kharjyar.app.weather.WeatherService.province(context) ?: ""), "civic_sms_window_days" to s.civicSmsWindowDays.toString()
        )
    }

    suspend fun importFromBackup(map: Map<String, String>) {
        context.dataStore.edit { p ->
            fun bool(name: String, key: Preferences.Key<Boolean>) { map[name]?.let { p[key] = it.toBoolean() } }
            fun int(name: String, key: Preferences.Key<Int>, range: IntRange) { map[name]?.toIntOrNull()?.let { p[key] = it.coerceIn(range) } }
            fun float(name:String,key:Preferences.Key<Float>,range:ClosedFloatingPointRange<Float>){map[name]?.toFloatOrNull()?.let{p[key]=it.coerceIn(range)}}
            fun <T : Enum<T>> enum(name: String, key: Preferences.Key<String>, values: Array<T>) { map[name]?.let { raw -> values.firstOrNull { it.name == raw }?.let { p[key] = it.name } } }
            enum("theme_mode",Keys.THEME,ThemeMode.entries.toTypedArray()); enum("palette",Keys.PALETTE,Palette.entries.toTypedArray()); enum("money_unit",Keys.MONEY_UNIT,MoneyUnit.entries.toTypedArray())
            enum("command_voice_engine",Keys.COMMAND_VOICE_ENGINE,VoiceEngine.entries.toTypedArray())
            bool("app_lock",Keys.APP_LOCK); int("lock_timeout",Keys.LOCK_TIMEOUT,0..86400); bool("onboarding_done",Keys.ONBOARDING)
            enum("widget_content",Keys.WIDGET_CONTENT,WidgetContent.entries.toTypedArray()); enum("w_layout",Keys.W_LAYOUT,WidgetLayout.entries.toTypedArray())
            bool("widget_numbers",Keys.WIDGET_NUMBERS); bool("widget_numbers_locked",Keys.WIDGET_NUMBERS_LOCKED)
            val restoredDefaultAccount = map["default_account_id"]?.toLongOrNull()?.takeIf { it > 0 }
            if (restoredDefaultAccount != null) p[Keys.DEFAULT_ACCOUNT] = restoredDefaultAccount
            else if (map.containsKey("default_account_id")) p.remove(Keys.DEFAULT_ACCOUNT)
            bool("widget_clock",Keys.WIDGET_CLOCK); int("widget_opacity",Keys.WIDGET_OPACITY,0..100); int("widget_clock_size",Keys.WIDGET_CLOCK_SIZE,18..72)
            int("widget_date_size",Keys.WIDGET_DATE_SIZE,8..28); int("widget_value_size",Keys.WIDGET_VALUE_SIZE,9..30); int("widget_label_size",Keys.WIDGET_LABEL_SIZE,7..22)
            map["widget_free_placement"]?.let { raw ->
                val placement = ir.kharjyar.app.widget.FreeWidgetPlacement.decode(raw)
                if (placement == null) p.remove(Keys.WIDGET_FREE_PLACEMENT) else p[Keys.WIDGET_FREE_PLACEMENT] = placement.encode()
            }
            bool("widget_dates",Keys.WIDGET_DATES); bool("widget_title",Keys.WIDGET_TITLE); bool("widget_weather",Keys.WIDGET_WEATHER)
            enum("widget_palette",Keys.WIDGET_PALETTE,Palette.entries.toTypedArray()); int("widget_title_size",Keys.WIDGET_TITLE_SIZE,9..30); int("widget_weather_size",Keys.WIDGET_WEATHER_SIZE,8..28); int("widget_weather_icon_size",Keys.WIDGET_WEATHER_ICON_SIZE,12..48)
            enum("w_weather_align",Keys.W_WEATHER_ALIGN,WidgetAlign.entries.toTypedArray()); enum("w_weather_valign",Keys.W_WEATHER_VALIGN,WidgetVAlign.entries.toTypedArray())
            bool("widget_auto_pin",Keys.WIDGET_AUTO_PIN); bool("secure_screen",Keys.SECURE_SCREEN); enum("digit_style",Keys.DIGIT_STYLE,DigitStyle.entries.toTypedArray())
            map["home_shortcuts"]?.let { p[Keys.HOME_SHORTCUTS] = parseHomeShortcuts(it).joinToString(",") }
            map["category_budgets"]?.let { p[Keys.CATEGORY_BUDGETS] = encodeCategoryBudgets(parseCategoryBudgets(it)) }
            map["monthly_budgets"]?.let { p[Keys.MONTHLY_BUDGETS] = encodeCategoryBudgets(parseCategoryBudgets(it)) }
            bool("card_shine",Keys.CARD_SHINE); int("app_font_scale",Keys.APP_FONT_SCALE,85..130); bool("amounts_visible",Keys.AMOUNTS_VISIBLE); bool("show_home_summary_card",Keys.SHOW_HOME_SUMMARY_CARD); float("bank_fee_percent",Keys.BANK_FEE_PERCENT,0f..100f)
            map["dashboard_account_order"]?.let { p[Keys.DASHBOARD_ACCOUNT_ORDER]=it }; map["vehicle_order"]?.let { p[Keys.VEHICLE_ORDER]=it }; enum("w_title_align",Keys.W_TITLE_ALIGN,WidgetAlign.entries.toTypedArray()); enum("w_values_align",Keys.W_VALUES_ALIGN,WidgetAlign.entries.toTypedArray()); enum("w_values_valign",Keys.W_VALUES_VALIGN,WidgetVAlign.entries.toTypedArray()); enum("w_clock_align",Keys.W_CLOCK_ALIGN,WidgetAlign.entries.toTypedArray())
            enum("w_title_valign",Keys.W_TITLE_VALIGN,WidgetVAlign.entries.toTypedArray()); enum("w_clock_valign",Keys.W_CLOCK_VALIGN,WidgetVAlign.entries.toTypedArray()); bool("w_dates_below",Keys.W_DATES_BELOW)
            int("w_clock_offset_y",Keys.W_CLOCK_OFFSET_Y,-40..40); int("w_title_offset_y",Keys.W_TITLE_OFFSET_Y,-40..40)
            int("civic_sms_window_days",Keys.CIVIC_SMS_WINDOW_DAYS,0..365)
        }
        map["weather_city"]?.takeIf { it.isNotBlank() }?.let { ir.kharjyar.app.weather.WeatherService.setCity(context, it, map["weather_province"]?.takeIf { province -> province.isNotBlank() }) }
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }

    /** نگاشت پالت‌های قدیمی (اقیانوس/جنگل/…) به تم‌های جدید. */
    private fun paletteOf(name: String?): Palette =
        name?.let { runCatching { Palette.valueOf(it) }.getOrNull() } ?: Palette.SAKURA

    private inline fun <reified T : Enum<T>> enumOf(name: String?, default: T): T =
        name?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default
}

internal fun parseCategoryBudgets(value: String): Map<Long, Long> = value.split(',').mapNotNull { entry ->
    val parts = entry.split(':')
    if (parts.size != 2) null else {
        val id = parts[0].toLongOrNull()
        val amount = parts[1].toLongOrNull()
        if (id != null && id > 0 && amount != null && amount > 0) id to amount else null
    }
}.toMap()

internal fun encodeCategoryBudgets(value: Map<Long, Long>): String = value.entries
    .filter { it.key > 0 && it.value > 0 }.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }

val DEFAULT_HOME_SHORTCUTS = listOf("manual", "manual/transfer", "checks", "review")
    internal val HOME_SHORTCUT_OPTIONS = listOf("manual", "manual/transfer", "checks", "review", "financialCalendar", "globalSearch", "reports")
internal fun parseHomeShortcuts(value: String): List<String> = value.split(',').filter { it in HOME_SHORTCUT_OPTIONS }.distinct()
