package ir.kharjyar.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import ir.kharjyar.app.KharjYarApp
import ir.kharjyar.app.MainActivity
import ir.kharjyar.app.R
import ir.kharjyar.app.core.balance.AccountBalance
import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.money.Money
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.TxDirection
import ir.kharjyar.app.data.prefs.WidgetContent
import ir.kharjyar.app.data.prefs.WidgetLayout
import ir.kharjyar.app.ui.theme.AppSkin
import ir.kharjyar.app.ui.theme.skinOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * ویجت خرج‌یار.
 *
 * با RemoteViews خالص ساخته می‌شود (نه Glance). دلیل: در Glance کلیک روی اجزای
 * داخلی به بیرون نشت می‌کرد و لمس ساعت هم برنامه را باز می‌کرد. اینجا هر ناحیه
 * PendingIntent مستقل دارد: ناحیه ساعت → برنامه ساعت گوشی، بقیه → خرج‌یار.
 *
 * ساعت و تاریخ میلادی TextClock هستند، پس سیستم‌عامل خودش زنده نگهشان می‌دارد.
 */
/**
 * یک ردیف ویجت.
 *
 * @param income واریز بودن ردیف: true واریز، false برداشت، null بدون جهت (مثل مانده).
 * پیش‌تر آیکون ردیف‌ها ثابت بود (ردیف اول واریز، ردیف دوم برداشت) و در حالت
 * «آخرین تراکنش‌ها» اگر هر دو تراکنش برداشت بودند، یکی‌شان با آیکون واریز
 * نشان داده می‌شد. حالا آیکون از خودِ ردیف می‌آید.
 */
data class WidgetLine(val label: String, val value: String, val income: Boolean? = null)

/** RemoteViews cannot resize a TextView's compound drawable independently of its text. */
internal fun weatherIconBitmap(context: Context, drawableId: Int, sizeDp: Int): Bitmap {
    val metrics = context.resources.displayMetrics
    val pixels = (sizeDp.coerceIn(12, 48) * metrics.density).toInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(pixels, pixels, Bitmap.Config.ARGB_8888)
    bitmap.density = metrics.densityDpi
    val drawable = requireNotNull(androidx.core.content.ContextCompat.getDrawable(context, drawableId)).mutate()
    drawable.setBounds(0, 0, pixels, pixels)
    drawable.draw(Canvas(bitmap))
    return bitmap
}

object WidgetRenderer {

    /**
     * نمای اضطراری: اگر ساخت نمای کامل شکست بخورد (خواندن تنظیمات، دیتابیس یا بیت‌مپ)،
     * این نسخه ساده نمایش داده می‌شود تا لانچر خطای «can't load widget» ندهد.
     * فقط ساعت و تاریخ زنده را نشان می‌دهد و با لمس، برنامه باز می‌شود.
     */
    fun buildFallback(context: Context): RemoteViews =
        RemoteViews(context.packageName, R.layout.w_split).apply {
            val tz = PersianDate.TEHRAN.id
            setString(R.id.w_clock, "setTimeZone", tz)
            setString(R.id.w_gregorian, "setTimeZone", tz)
            setTextViewText(R.id.w_title, "خرج‌یار")
            setTextViewText(R.id.w_jalali, runCatching { PersianDate.today().format() }.getOrDefault(""))
            // ردیف‌های مقدار در حالت اضطراری خالی می‌مانند
            setViewVisibility(R.id.w_row_2, android.view.View.GONE)
            setViewVisibility(R.id.w_row_3, android.view.View.GONE)
            setTextViewText(R.id.w_label_1, "")
            setTextViewText(R.id.w_value_1, "")
            applyClickTargets(context, this)
        }

    /** ساخت نمای کامل ویجت بر اساس تنظیمات کاربر. */
    suspend fun build(context: Context, widthDp: Float = 250f, heightDp: Float = 110f): RemoteViews {
        val app = context.applicationContext as KharjYarApp
        val settings = app.settings.current()
        val skin = skinOf(settings.widgetPalette)
        // Weather is refreshed by WeatherWidgetWorker; rendering privacy changes must not wait on network.
        val weather = ir.kharjyar.app.weather.WeatherService.cached(context)

        val hideNumbers = settings.appLockEnabled && !settings.widgetShowNumbersWhenLocked
        val showNumbers = widgetAmountsVisible(settings.amountsVisible, settings.widgetShowNumbers, hideNumbers)

        // ---------- داده‌ها ----------
        val today = PersianDate.today()
        val (monthFrom, monthTo) = app.repository.currentPersianMonthRange()
        val accountId = settings.defaultAccountId
        val monthSummary = app.repository.summary(monthFrom, monthTo, accountId)
        val todaySummary = app.repository.summary(
            today.startOfDayMillis(), today.endOfDayMillisExclusive(), accountId
        )
        val recent = if (settings.widgetContent == WidgetContent.RECENT) {
            app.repository.txDao.listRange(monthFrom, monthTo)
                .filter { accountId == null || it.accountId == accountId }
                .takeLast(3).reversed()
        } else emptyList()

        val defaultAccount = accountId?.let { app.repository.accountDao.byId(it) }
        val balanceLine = defaultAccount?.let { acc ->
            val est = AccountBalance.estimate(acc, app.repository.txDao.allOnce())
            est.rial?.let { WidgetLine("مانده ${acc.title}", Money.format(it, settings.moneyUnit)) }
        }

        val unit = settings.moneyUnit
        val lines: List<WidgetLine> = when (settings.widgetContent) {
            WidgetContent.TODAY_EXPENSE ->
                listOf(WidgetLine("برداشت امروز", Money.format(todaySummary.expenseRial, unit), false))
            WidgetContent.MONTH_EXPENSE ->
                listOf(WidgetLine("برداشت ${today.monthName()}", Money.format(monthSummary.expenseRial, unit), false))
            WidgetContent.SUMMARY -> listOfNotNull(
                WidgetLine("واریز ${today.monthName()}", Money.format(monthSummary.incomeRial, unit), true),
                WidgetLine("برداشت ${today.monthName()}", Money.format(monthSummary.expenseRial, unit), false),
                balanceLine
            )
            // هر ردیف آیکون خودش را می‌گیرد: واریز یا برداشت همان تراکنش
            WidgetContent.RECENT -> recent.map { tx ->
                val deposit = tx.direction == TxDirection.DEPOSIT
                WidgetLine(
                    if (deposit) "واریز" else "برداشت",
                    Money.format(tx.amountRial, unit),
                    deposit
                )
            }.ifEmpty { listOf(WidgetLine("تراکنش اخیر", "—")) }
        }

        // روز هفته از ساعت واقعی گوشی خوانده می‌شود (today از LocalDate.now می‌آید)
        val persianDate =
            "امروز ${today.dayOfWeekName()} ${Digits.toPersian(today.day.toString())} ${today.monthName()}"

        // ---------- ساخت نما ----------
        val freePlacement = FreeWidgetPlacement.decode(settings.widgetFreePlacement)
        val layoutRes = if (freePlacement != null) R.layout.w_free else when (settings.widgetLayout) {
            WidgetLayout.ROYAL -> R.layout.w_royal
            WidgetLayout.MINIMAL -> R.layout.w_minimal
            WidgetLayout.PANELS, WidgetLayout.STACKED -> R.layout.w_panels
            WidgetLayout.SPLIT, WidgetLayout.GLASS -> R.layout.w_split
        }
        val views = RemoteViews(context.packageName, layoutRes)

        applyBackground(context, views, skin, settings.widgetOpacity, settings.widgetLayout)
        applyColors(views, skin, settings.widgetLayout)
        applyRowIcons(views, lines, skin, freePlacement != null)
        applyTexts(views, lines, persianDate, showNumbers, hideNumbers)
        views.setTextViewText(R.id.w_title, "خرج‌یار")
        views.setTextViewText(R.id.w_weather, weather?.let { "${it.city}  ${it.temperature}" } ?: "")
        val weatherIcon = when {
            weather != null && !weather.isDay && weather.code in 0..2 -> R.drawable.weather_moon
            weather != null && weather.code in 0..2 -> R.drawable.weather_sun
            weather != null && (weather.code == 3 || weather.code in 45..48) -> R.drawable.weather_cloud
            weather != null && (weather.code in 51..67 || weather.code in 80..82) -> R.drawable.weather_rain
            weather != null && (weather.code in 71..77 || weather.code in 85..86) -> R.drawable.weather_snow
            weather != null && weather.code in 95..99 -> R.drawable.weather_storm
            else -> R.drawable.weather_cloud
        }
        views.setImageViewBitmap(R.id.w_weather_icon, weatherIconBitmap(context, weatherIcon, settings.widgetWeatherIconSize))
        applyOptions(views, settings)
        applyRowIconSizes(views, settings, freePlacement != null)
        if (freePlacement != null) {
            applyFreePlacement(context, views, freePlacement, widthDp, heightDp)
            applyFreeClickTargets(context, views)
        }
        applyClickTargets(context, views)

        return views
    }

    private val freePartIds = mapOf(FreeWidgetPart.TITLE to R.id.w_app_area, FreeWidgetPart.CLOCK to R.id.w_clock_area,
        FreeWidgetPart.DATES to R.id.w_dates_area, FreeWidgetPart.WEATHER to R.id.w_weather_group,
        FreeWidgetPart.VALUES to R.id.w_row_1, FreeWidgetPart.VALUE2 to R.id.w_row_2,
        FreeWidgetPart.VALUE3 to R.id.w_row_3, FreeWidgetPart.REFRESH to R.id.w_refresh)

    /** Measure the actual RemoteViews content before placing it, including current values and font scale. */
    internal suspend fun applyFreePlacement(context: Context, views: RemoteViews, placement: FreeWidgetPlacement, widthDp: Float, heightDp: Float) {
        val w = widthDp.coerceIn(100f, 1000f); val h = heightDp.coerceIn(60f, 1000f)
        val sizes = kotlinx.coroutines.withContext(Dispatchers.Main) {
            val parent = android.widget.FrameLayout(context)
            val inflated = views.apply(context, parent)
            val density = context.resources.displayMetrics.density
            val widthPx = (w * density).toInt().coerceAtLeast(1)
            val heightPx = (h * density).toInt().coerceAtLeast(1)
            inflated.measure(android.view.View.MeasureSpec.makeMeasureSpec(widthPx, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(heightPx, android.view.View.MeasureSpec.EXACTLY))
            freePartIds.mapNotNull { (part, id) ->
                val view = inflated.findViewById<android.view.View>(id)
                if (view == null || view.visibility == android.view.View.GONE || view.measuredWidth == 0 || view.measuredHeight == 0) null
                else part to FreeSize((view.measuredWidth + 2f) / widthPx, (view.measuredHeight + 2f) / heightPx)
            }.toMap()
        }
        val fitted = placement.fit(sizes)
        if (fitted == null) {
            // Do not draw overlapping financial figures when the launcher is too small.
            freePartIds.values.forEach { views.setViewVisibility(it, android.view.View.GONE) }
            views.setViewVisibility(R.id.w_too_small, android.view.View.VISIBLE)
            return
        }
        views.setViewVisibility(R.id.w_too_small, android.view.View.GONE)
        for ((part, id) in freePartIds) {
            val point = fitted.points.getValue(part)
            views.setViewLayoutMargin(id, RemoteViews.MARGIN_LEFT, w * point.x, TypedValue.COMPLEX_UNIT_DIP)
            views.setViewLayoutMargin(id, RemoteViews.MARGIN_TOP, h * point.y, TypedValue.COMPLEX_UNIT_DIP)
        }
    }

    private fun applyFreeClickTargets(context: Context, views: RemoteViews) {
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(context, REQ_APP, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        listOf(R.id.w_dates_area, R.id.w_row_1, R.id.w_row_2, R.id.w_row_3, R.id.w_weather_group, R.id.w_too_small).forEach { views.setOnClickPendingIntent(it, pending) }
    }

    /** Keep each financial icon in proportion to the larger of its label and amount. */
    private fun applyRowIconSizes(views: RemoteViews, settings: ir.kharjyar.app.data.prefs.AppSettings, free: Boolean) {
        val size = maxOf(settings.widgetLabelSize, settings.widgetValueSize).toFloat()
        val boxes = if (free) listOf(R.id.w_icon_box_1, R.id.w_icon_box_2, R.id.w_icon_box_3) else listOf(R.id.w_icon_box_1, R.id.w_icon_box_2)
        val icons = if (free) listOf(R.id.w_icon_1, R.id.w_icon_2, R.id.w_icon_3) else listOf(R.id.w_icon_1, R.id.w_icon_2)
        boxes.forEach { id ->
            views.setViewLayoutWidth(id, size * 1.5f, TypedValue.COMPLEX_UNIT_SP)
            views.setViewLayoutHeight(id, size * 1.5f, TypedValue.COMPLEX_UNIT_SP)
        }
        icons.forEach { id ->
            views.setViewLayoutWidth(id, size, TypedValue.COMPLEX_UNIT_SP)
            views.setViewLayoutHeight(id, size, TypedValue.COMPLEX_UNIT_SP)
        }
    }

    /**
     * پس‌زمینه: یک بیت‌مپ گرد با رنگ تم و شفافیت انتخابی کاربر.
     * چون بیت‌مپ خودش شفاف است، تصویر زمینه گوشی از پشتش دیده می‌شود.
     */
    private fun applyBackground(
        context: Context,
        views: RemoteViews,
        skin: AppSkin,
        opacity: Int,
        layout: WidgetLayout
    ) {
        val alpha = (opacity / 100f).coerceIn(0f, 1f)
        val bitmap = runCatching {
            // ابعاد عمداً کوچک است: RemoteViews سقف حجم دارد (حدود ۱.۵ تا ۲ مگابایت)
            // و بیت‌مپ بزرگ باعث خطای «can't load widget» در لانچر می‌شد.
            // ۴۸۰×۲۳۰ حدود ۰.۴ مگابایت است و چون فقط پس‌زمینهٔ نرم است، کشیده‌شدنش دیده نمی‌شود.
            val w = 480
            val h = 230
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val radius = 26f
            val rect = RectF(2f, 2f, w - 2f, h - 2f)

            // تصویر تم (فقط در قالب‌های شیشه‌ای) زیر رنگ کشیده می‌شود
            if (layout == WidgetLayout.GLASS || layout == WidgetLayout.ROYAL) {
                // نمونه‌برداری کاهشی تا تصویر منبع هم حافظه زیادی نگیرد
                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                BitmapFactory.decodeResource(context.resources, R.drawable.widget_bg_sakura, opts)
                    ?.let { src ->
                        val saved = canvas.save()
                        canvas.clipRect(rect)
                        canvas.drawBitmap(
                            src,
                            null,
                            RectF(0f, 0f, w.toFloat(), h.toFloat()),
                            Paint().apply {
                                this.alpha = (alpha * 210).toInt().coerceIn(0, 255)
                                isFilterBitmap = true
                            }
                        )
                        canvas.restoreToCount(saved)
                        src.recycle()
                    }
            }

            // بدنه کارت با رنگ تم
            canvas.drawRoundRect(
                rect, radius, radius,
                Paint().apply {
                    isAntiAlias = true
                    color = skin.cardColor.copy(alpha = alpha).toArgb()
                }
            )
            // قاب نازک نورانی به رنگ تم
            canvas.drawRoundRect(
                rect, radius, radius,
                Paint().apply {
                    isAntiAlias = true
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                    color = skin.accent.copy(alpha = 0.45f * alpha + 0.12f).toArgb()
                }
            )
            out
        }.getOrNull()

        if (bitmap != null) {
            views.setImageViewBitmap(R.id.w_bg_img, bitmap)
        }
    }

    /** رنگ‌آمیزی متن‌ها و آیکون‌ها با رنگ‌های تم فعال. */
    private fun applyColors(views: RemoteViews, skin: AppSkin, layout: WidgetLayout) {
        val accent = skin.accent.toArgb()
        val onBg = skin.onBackdrop.toArgb()
        val big = skin.bigNumberColor.toArgb()
        val muted = skin.onBackdrop.copy(alpha = 0.72f).toArgb()

        views.setTextColor(R.id.w_title, accent)
        views.setTextColor(R.id.w_clock, big)
        views.setTextColor(R.id.w_jalali, onBg)
        views.setTextColor(R.id.w_gregorian, muted)
        views.setTextColor(R.id.w_weather, onBg)
        views.setInt(R.id.w_refresh, "setColorFilter", accent)
        // آیکون بروزرسانی کاربردی می‌ماند، اما نباید از محتوای مالی جلو بزند.
        views.setInt(R.id.w_refresh, "setImageAlpha", 190)

        listOf(R.id.w_label_1, R.id.w_label_2, R.id.w_label_3).forEach {
            views.setTextColor(it, onBg)
        }
        listOf(R.id.w_value_1, R.id.w_value_2, R.id.w_value_3).forEach {
            views.setTextColor(it, big)
        }

        // رنگ آیکون‌ها در applyRowIcons و بر اساس جهت خودِ ردیف تنظیم می‌شود.

        // منطقه زمانی ساعت‌ها روی تهران تنظیم می‌شود
        val tz = PersianDate.TEHRAN.id
        views.setString(R.id.w_clock, "setTimeZone", tz)
        views.setString(R.id.w_gregorian, "setTimeZone", tz)
    }

    /** پر کردن متن‌ها و پنهان/آشکار کردن ردیف‌های اضافه. */
    /**
     * آیکون هر ردیف بر اساس واریز/برداشت بودن همان ردیف.
     * قالب‌ها فقط برای دو ردیف اول آیکون دارند.
     */
    private fun applyRowIcons(views: RemoteViews, lines: List<WidgetLine>, skin: AppSkin, free: Boolean) {
        val iconIds = if (free) listOf(R.id.w_icon_1, R.id.w_icon_2, R.id.w_icon_3) else listOf(R.id.w_icon_1, R.id.w_icon_2)
        iconIds.forEachIndexed { i, id ->
            when (lines.getOrNull(i)?.income) {
                true -> {
                    views.setImageViewResource(id, R.drawable.w_ic_up)
                    views.setInt(id, "setColorFilter", skin.incomeColor.toArgb())
                }
                false -> {
                    views.setImageViewResource(id, R.drawable.w_ic_down)
                    views.setInt(id, "setColorFilter", skin.expenseColor.toArgb())
                }
                null -> {
                    views.setImageViewResource(id, R.drawable.w_ic_wallet)
                    views.setInt(id, "setColorFilter", skin.accent.toArgb())
                }
            }
        }
    }

    /**
     * عناصر اختیاری و اندازه فونت‌ها، طبق «تنظیمات ویجت».
     * اگر شناسه‌ای در قالب فعلی نباشد، RemoteViews بی‌صدا از آن می‌گذرد.
     */
    private fun applyOptions(views: RemoteViews, settings: ir.kharjyar.app.data.prefs.AppSettings) {
        val gone = android.view.View.GONE
        val visible = android.view.View.VISIBLE
        views.setViewVisibility(R.id.w_title, if (settings.widgetShowTitle) visible else gone)
        views.setViewVisibility(R.id.w_title_rule, if (settings.widgetShowTitle) visible else gone)
        views.setViewVisibility(R.id.w_clock, if (settings.widgetShowClock) visible else gone)
        views.setViewVisibility(R.id.w_jalali, if (settings.widgetShowDates) visible else gone)
        views.setViewVisibility(R.id.w_gregorian, if (settings.widgetShowDates) visible else gone)
        views.setViewVisibility(R.id.w_weather_group, if (settings.widgetShowDates) visible else gone)

        fun gravity(h: ir.kharjyar.app.data.prefs.WidgetAlign, v: ir.kharjyar.app.data.prefs.WidgetVAlign): Int {
            val horizontal = when (h) { ir.kharjyar.app.data.prefs.WidgetAlign.START -> android.view.Gravity.START; ir.kharjyar.app.data.prefs.WidgetAlign.CENTER -> android.view.Gravity.CENTER_HORIZONTAL; ir.kharjyar.app.data.prefs.WidgetAlign.END -> android.view.Gravity.END }
            val vertical = when (v) { ir.kharjyar.app.data.prefs.WidgetVAlign.TOP -> android.view.Gravity.TOP; ir.kharjyar.app.data.prefs.WidgetVAlign.CENTER -> android.view.Gravity.CENTER_VERTICAL; ir.kharjyar.app.data.prefs.WidgetVAlign.BOTTOM -> android.view.Gravity.BOTTOM }
            return horizontal or vertical
        }
        val titleGravity=gravity(settings.widgetTitleAlign,settings.widgetTitleVAlign)
        val valuesGravity=gravity(settings.widgetValuesAlign,settings.widgetValuesVAlign)
        val clockGravity=gravity(settings.widgetClockAlign,settings.widgetClockVAlign)
        views.setInt(R.id.w_app_area,"setGravity",titleGravity)
        listOf(R.id.w_row_1,R.id.w_row_2,R.id.w_row_3).forEach { views.setInt(it,"setGravity",valuesGravity) }
        views.setInt(R.id.w_clock_area,"setGravity",clockGravity)
        views.setInt(R.id.w_title, "setGravity", titleGravity)
        // خط عنوان داخل w_app_area است و همراه نام/مبالغ به جای انتخابی می‌رود.
        listOf(R.id.w_clock, R.id.w_jalali, R.id.w_gregorian).forEach {
            views.setInt(it, "setGravity", gravity(settings.widgetClockAlign, settings.widgetClockVAlign))
        }
        views.setInt(R.id.w_weather_group, "setGravity", gravity(settings.widgetClockAlign, settings.widgetClockVAlign))
        views.setViewPadding(R.id.w_weather_group, 0, 0, 0, 0)

        val sp = TypedValue.COMPLEX_UNIT_SP
        views.setTextViewTextSize(R.id.w_title, sp, settings.widgetTitleSize.toFloat())
        views.setTextViewTextSize(R.id.w_weather, sp, settings.widgetDateSize.toFloat())
        views.setTextViewTextSize(R.id.w_clock, sp, settings.widgetClockSize.toFloat())
        views.setTextViewTextSize(R.id.w_jalali, sp, settings.widgetDateSize.toFloat())
        views.setTextViewTextSize(R.id.w_gregorian, sp, (settings.widgetDateSize - 1).coerceAtLeast(7).toFloat())
        listOf(R.id.w_value_1, R.id.w_value_2, R.id.w_value_3).forEach {
            views.setTextViewTextSize(it, sp, settings.widgetValueSize.toFloat())
        }
        listOf(R.id.w_label_1, R.id.w_label_2, R.id.w_label_3).forEach {
            views.setTextViewTextSize(it, sp, settings.widgetLabelSize.toFloat())
        }
    }

    private fun applyTexts(
        views: RemoteViews,
        lines: List<WidgetLine>,
        persianDate: String,
        showNumbers: Boolean,
        hideNumbers: Boolean
    ) {
        views.setTextViewText(R.id.w_jalali, persianDate)

        val labelIds = listOf(R.id.w_label_1, R.id.w_label_2, R.id.w_label_3)
        val valueIds = listOf(R.id.w_value_1, R.id.w_value_2, R.id.w_value_3)
        val rowIds = listOf(null, R.id.w_row_2, R.id.w_row_3)

        labelIds.indices.forEach { i ->
            val line = lines.getOrNull(i)
            if (line == null) {
                rowIds[i]?.let { views.setViewVisibility(it, android.view.View.GONE) }
                views.setTextViewText(labelIds[i], "")
                views.setTextViewText(valueIds[i], "")
            } else {
                rowIds[i]?.let { views.setViewVisibility(it, android.view.View.VISIBLE) }
                views.setTextViewText(labelIds[i], line.label)
                views.setTextViewText(
                    valueIds[i],
                    if (showNumbers) line.value else "••••"
                )
            }
        }

        if (hideNumbers) {
            views.setTextViewText(R.id.w_label_1, "اعداد به دلیل قفل مخفی‌اند")
        }
    }

    /**
     * ناحیه‌های کلیک‌پذیر.
     * چون هر ناحیه PendingIntent جداگانه دارد، لمس ساعت واقعاً برنامه ساعت را
     * باز می‌کند و با لمس بقیه ویجت، خرج‌یار باز می‌شود.
     */
    private fun applyClickTargets(context: Context, views: RemoteViews) {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val appPending = PendingIntent.getActivity(
            context,
            REQ_APP,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            flags
        )
        // هر دو ناحیه خرج‌یار را باز می‌کنند. باز کردن برنامه ساعت گوشی روی
        // بعضی دستگاه‌ها کار نمی‌کرد، پس طبق خواست کاربر برداشته شد.
        views.setOnClickPendingIntent(R.id.w_app_area, appPending)
        views.setOnClickPendingIntent(R.id.w_clock_area, appPending)
        val refreshPending = PendingIntent.getBroadcast(
            context,
            REQ_REFRESH,
            Intent(context, KharjYarWidgetReceiver::class.java).setAction(ACTION_REFRESH),
            flags
        )
        views.setOnClickPendingIntent(R.id.w_refresh, refreshPending)
    }

    private const val REQ_APP = 1001
    private const val REQ_REFRESH = 1002
}

/** گیرنده ویجت: رسم اولیه و به‌روزرسانی با تغییر روز/ساعت. */
/** اکشن داخلی زنگ نیمه‌شب. */
internal const val ACTION_MIDNIGHT = "ir.kharjyar.app.widget.MIDNIGHT"
internal const val ACTION_REFRESH = "ir.kharjyar.app.widget.REFRESH"

class KharjYarWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        render(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        render(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    /**
     * ساعت خودش با TextClock زنده است، ولی تاریخ شمسی متن ثابت است؛
     * با تغییر روز/ساعت/منطقه زمانی ویجت دوباره رسم می‌شود.
     */
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                WidgetUpdater.requestUpdate(context)
                WidgetUpdater.scheduleMidnight(context)
            }
            ACTION_MIDNIGHT -> {
                // روز عوض شد: تاریخ تازه رسم و زنگ شب بعد چیده می‌شود
                WidgetUpdater.requestUpdate(context)
                WidgetUpdater.scheduleMidnight(context)
            }
            ACTION_REFRESH -> {
                // با لمس آیکون، داده‌های فعلی Room دوباره خوانده و ویجت فوراً رسم می‌شود.
                WidgetUpdater.requestUpdate(context)
            }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetUpdater.scheduleMidnight(context)
        WidgetUpdater.syncWeatherWork(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetUpdater.cancelBackgroundWork(context)
    }

    private fun render(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray
    ) {
        if (ids.isEmpty()) return
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch { WidgetUpdater.updateNow(appContext) }
    }
}

internal fun widgetAmountsVisible(amountsVisible: Boolean, widgetShowNumbers: Boolean, hideNumbers: Boolean): Boolean =
    amountsVisible && widgetShowNumbers && !hideNumbers

object WidgetUpdater {
    private val renderMutex = kotlinx.coroutines.sync.Mutex()

    private const val REQ_MIDNIGHT = 2001
    private const val WEATHER_WORK = "widget-weather-refresh"

    fun hasWidgets(context: Context): Boolean {
        val app = context.applicationContext
        return AppWidgetManager.getInstance(app)
            .getAppWidgetIds(ComponentName(app, KharjYarWidgetReceiver::class.java)).isNotEmpty()
    }

    /** داده‌های دیتابیس و هوا فقط برای ویجت نصب‌شده، هر شش ساعت بازخوانی می‌شوند. */
    fun syncWeatherWork(context: Context) {
        val work = androidx.work.WorkManager.getInstance(context.applicationContext)
        if (!hasWidgets(context)) {
            work.cancelUniqueWork(WEATHER_WORK)
            return
        }
        val constraints = androidx.work.Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build()
        val request = androidx.work.PeriodicWorkRequestBuilder<ir.kharjyar.app.work.WeatherWidgetWorker>(
            6, java.util.concurrent.TimeUnit.HOURS
        ).setConstraints(constraints).build()
        work.enqueueUniquePeriodicWork(
            WEATHER_WORK,
            androidx.work.ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelBackgroundWork(context: Context) {
        androidx.work.WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WEATHER_WORK)
        val app = context.applicationContext
        val alarm = app.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val pending = PendingIntent.getBroadcast(
            app, REQ_MIDNIGHT,
            Intent(app, KharjYarWidgetReceiver::class.java).setAction(ACTION_MIDNIGHT),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) alarm.cancel(pending)
    }

    /**
     * زنگ نیمه‌شب: تاریخ شمسی متن ثابت است و برخلاف ساعت خودش تیک نمی‌زند.
     * سیستم‌عامل ویجت را حداکثر هر نیم‌ساعت به‌روز می‌کند، پس بدون این زنگ ممکن
     * بود تاریخ تا دقایقی بعد از نیمه‌شب کهنه بماند. اینجا دقیقاً لحظه تغییر روز
     * یک بیدارباش می‌گیریم و بعد از هر اجرا، زنگ روز بعد را دوباره می‌چینیم.
     */
    fun scheduleMidnight(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            val am = appContext.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
            val intent = Intent(appContext, KharjYarWidgetReceiver::class.java)
                .setAction(ACTION_MIDNIGHT)
            val pending = PendingIntent.getBroadcast(
                appContext,
                REQ_MIDNIGHT,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            // اولین ثانیه روز بعد به وقت تهران
            val next = java.time.ZonedDateTime.now(PersianDate.TEHRAN)
                .toLocalDate().plusDays(1).atStartOfDay(PersianDate.TEHRAN)
                .toInstant().toEpochMilli()
            // زنگ غیردقیق کافی است و مصرف باتری کمتری دارد
            am.setWindow(
                android.app.AlarmManager.RTC,
                next,
                60_000L,
                pending
            )
        }
    }

    /** رسم فوری و قابل انتظار؛ دکمه ذخیره تا پایان اعمال واقعی ویجت منتظر می‌ماند. */
    suspend fun updateNow(context: Context): Boolean = kotlinx.coroutines.withContext(Dispatchers.IO) {
        renderMutex.lock()
        try {
        val appContext = context.applicationContext
        runCatching {
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, KharjYarWidgetReceiver::class.java))
            if (ids.isNotEmpty()) {
                ids.forEach { id ->
                    val options = manager.getAppWidgetOptions(id)
                    val landscape = appContext.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                    val widthKey = if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH
                    val heightKey = if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT
                    val width = options.getInt(widthKey, 250).takeIf { it > 0 } ?: 250
                    val height = options.getInt(heightKey, 110).takeIf { it > 0 } ?: 110
                    val views = runCatching { WidgetRenderer.build(appContext, width.toFloat(), height.toFloat()) }
                        .getOrElse { WidgetRenderer.buildFallback(appContext) }
                    manager.updateAppWidget(id, views)
                }
            }
            true
        }.getOrDefault(false)
        } finally { renderMutex.unlock() }
    }

    /** به‌روزرسانی همه نمونه‌های ویجت پس از تغییر داده یا تنظیمات. */
    fun requestUpdate(context: Context) {
        CoroutineScope(Dispatchers.IO).launch { updateNow(context) }
    }
}
