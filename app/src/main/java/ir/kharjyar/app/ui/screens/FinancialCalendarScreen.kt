package ir.kharjyar.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.money.Money
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.ui.AppViewModel
import java.time.temporal.ChronoUnit
import java.time.ZonedDateTime
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

// The Jalali conversion supports years through 3177. Each page is one full month.
internal const val FINANCIAL_CALENDAR_PAGE_COUNT = 3177 * 12
internal fun financialCalendarPage(year: Int, month: Int): Int = (year - 1) * 12 + month - 1
internal fun financialCalendarMonth(page: Int): PersianDate = PersianDate(page / 12 + 1, page % 12 + 1, 1)
// Saturday is column zero; the grid is explicitly RTL so the first column is on the right.
internal fun financialCalendarStartColumn(month: PersianDate): Int =
    (month.firstOfMonth().toLocalDate().dayOfWeek.value + 1) % 7

internal fun financialCalendarSelectionForPage(selected: PersianDate?, page: Int): PersianDate? =
    selected?.takeIf { financialCalendarPage(it.year, it.month) == page }

/** One continuous scroll visits the intervening pages, without easing to a stop at each month. */
internal fun financialCalendarTravelDuration(distanceInPages: Float): Int =
    (abs(distanceInPages) * 350f).roundToInt().coerceIn(350, 15_000)

internal suspend fun animateFinancialCalendarToPage(state: PagerState, target: Int) {
    require(target in 0 until state.pageCount)
    state.scroll {
        val pageStride = state.layoutInfo.pageSize + state.layoutInfo.pageSpacing
        if (pageStride > 0) {
            val pages = target - state.currentPage - state.currentPageOffsetFraction
            var lastPosition = 0f
            animate(
                initialValue = 0f,
                targetValue = pages * pageStride,
                animationSpec = tween(financialCalendarTravelDuration(pages), easing = LinearEasing)
            ) { position, _ ->
                scrollBy(position - lastPosition)
                lastPosition = position
            }
        }
    }
    // Correct sub-pixel rounding (and the unlikely case where the pager has no width yet).
    if (state.currentPage != target || abs(state.currentPageOffsetFraction) > 0.001f) {
        state.scrollToPage(target)
    }
}

/** Full-width pages track the finger and snap to a single month when released. */
@Composable
internal fun FinancialMonthPager(state: PagerState, modifier: Modifier = Modifier, pageContent: @Composable (Int) -> Unit) {
    val reverse = LocalLayoutDirection.current == LayoutDirection.Ltr
    HorizontalPager(
        state = state,
        modifier = modifier,
        pageSize = PageSize.Fill,
        reverseLayout = reverse,
        verticalAlignment = Alignment.Top,
        flingBehavior = PagerDefaults.flingBehavior(
            state = state,
            snapAnimationSpec = tween(650, easing = FastOutSlowInEasing),
            snapPositionalThreshold = 0.25f
        )
    ) { page -> pageContent(page) }
}

private fun eventAccent(type: String) = when (type) {
    "check" -> Color(0xFFD33B45)
    "debt" -> Color(0xFF367BD6)
    "installment" -> Color(0xFF8254B8)
    else -> Color(0xFF1B8F52)
}

private fun eventIcon(type: String): ImageVector = when (type) {
    "check" -> Icons.Filled.CreditCard
    "debt" -> Icons.Filled.AccountBalance
    "installment" -> Icons.Filled.AccountBalanceWallet
    else -> Icons.Filled.NotificationsActive
}

@Composable
fun FinancialCalendarScreen(vm: AppViewModel, nav: NavHostController) {
    val checks by vm.checks.collectAsState()
    val debts by vm.debts.collectAsState()
    val loans by vm.loans.collectAsState()
    val installments by vm.loanInstallments.collectAsState()
    val reminders by vm.repo.db.reminderDao().observeAll().collectAsState(initial = emptyList())
    val settings by vm.settings.collectAsState()
    val today by produceState(initialValue = PersianDate.today()) {
        while (true) {
            val now = ZonedDateTime.now(PersianDate.TEHRAN)
            val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(PersianDate.TEHRAN)
            delay(ChronoUnit.MILLIS.between(now, nextMidnight).coerceAtLeast(1_000L) + 500L)
            value = PersianDate.today()
        }
    }
    var selectedDay by remember { mutableStateOf<PersianDate?>(null) }
    val pagerState = rememberPagerState(initialPage = financialCalendarPage(today.year, today.month)) { FINANCIAL_CALENDAR_PAGE_COUNT }
    val month = financialCalendarMonth(pagerState.currentPage)
    val day = financialCalendarSelectionForPage(selectedDay, pagerState.settledPage)
    val scope = rememberCoroutineScope()
    var monthNavigationJob by remember { mutableStateOf<Job?>(null) }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            selectedDay = financialCalendarSelectionForPage(selectedDay, page)
        }
    }
    fun display(amount: Long) = if (settings.amountsVisible) Money.format(amount, settings.moneyUnit) else "••••••"
    val events = buildFinancialCalendarEvents(checks, debts, loans, installments, reminders, ::display)
    val dayEvents = day?.let { calendarEventsOnDay(events, it) }.orEmpty()
    fun shiftMonth(delta: Int) {
        monthNavigationJob?.cancel()
        val target = (pagerState.currentPage + delta).coerceIn(0, FINANCIAL_CALENDAR_PAGE_COUNT - 1)
        monthNavigationJob = scope.launch { pagerState.animateScrollToPage(target, animationSpec = tween(650, easing = FastOutSlowInEasing)) }
    }
    fun returnToToday() {
        monthNavigationJob?.cancel()
        val actualToday = PersianDate.today()
        val target = financialCalendarPage(actualToday.year, actualToday.month)
        monthNavigationJob = scope.launch {
            animateFinancialCalendarToPage(pagerState, target)
            // A user gesture cancels the animation; selection occurs only after successful arrival.
            selectedDay = actualToday
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.primary.copy(alpha = 0.06f), MaterialTheme.colorScheme.background)))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        FinancialCalendarHeader(
            month = month,
            showToday = month.year != today.year || month.month != today.month,
            onPrevious = { shiftMonth(-1) },
            onNext = { shiftMonth(1) },
            onToday = { returnToToday() }
        )
        // کشیدن به راست ماه بعد و کشیدن به چپ ماه قبل را همراه انگشت حرکت می‌دهد.
        Card(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 7.dp)
        ) {
            FinancialMonthPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
                val displayMonth = financialCalendarMonth(page)
                val monthEvents = calendarEventsInMonth(events, displayMonth)
                Column(
                    Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.16f),
                                    Color.White.copy(alpha = 0.02f),
                                    Color.Black.copy(alpha = 0.10f)
                                )
                            ),
                            RoundedCornerShape(24.dp)
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.40f),
                                    Color.White.copy(alpha = 0.05f),
                                    Color.Black.copy(alpha = 0.12f)
                                )
                            ),
                            RoundedCornerShape(24.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FinancialCalendarGrid(
                        displayMonth = displayMonth, day = day, today = today, monthEvents = monthEvents,
                        enabled = !pagerState.isScrollInProgress && page == pagerState.settledPage,
                        onSelectDay = { selectedDay = it }
                    )
                }
            }
        }
        if (day == null) {
            Text("برای مشاهده رویدادها، یک روز را انتخاب کنید.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text(
                if (day.year == today.year && day.month == today.month && day.day == today.day) "رویدادهای امروز" else "رویدادهای ${day.format()}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black
            )
            Text("برای یادآورها فقط نوبت بعدی نمایش داده می‌شود.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (dayEvents.isEmpty()) Text("برای این روز موردی ثبت نشده است.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            dayEvents.forEach { event ->
                val accent = eventAccent(event.type)
                val daysLeft = ChronoUnit.DAYS.between(today.toLocalDate(), PersianDate.fromMillis(event.time).toLocalDate()).toInt()
                val status = event.status
                val pillText: String
                val pillColor: Color
                when {
                    status != null -> { pillText = status; pillColor = Color(0xFF1B8F52) }
                    daysLeft < 0 -> { pillText = "${Digits.toPersian((-daysLeft).toString())} روز گذشته"; pillColor = Color(0xFFD33B45) }
                    daysLeft == 0 -> { pillText = "امروز"; pillColor = Color(0xFF1B8F52) }
                    else -> { pillText = "${Digits.toPersian(daysLeft.toString())} روز مانده"; pillColor = Color(0xFF8254B8) }
                }
                Card(
                    Modifier.fillMaxWidth().clickable { nav.navigate(event.route) },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.padding(start = 14.dp)) {
                            Box(Modifier.size(42.dp).clip(CircleShape).background(accent.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                                Icon(eventIcon(event.type), null, tint = accent, modifier = Modifier.size(22.dp))
                            }
                        }
                        Column(
                            Modifier.weight(1f).padding(start = 10.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(event.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    Modifier.clip(RoundedCornerShape(50)).background(pillColor.copy(alpha = 0.08f)).border(1.dp, pillColor.copy(alpha = 0.45f), RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 1.dp)
                                ) {
                                    Text(pillText, color = pillColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                Text(event.sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            }
                        }
                        Box(Modifier.width(5.dp).fillMaxHeight().background(accent, RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp)))
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** The today control has a reserved slot, so appearing or disappearing never moves the grid. */
@Composable
internal fun FinancialCalendarHeader(
    month: PersianDate, showToday: Boolean, onPrevious: () -> Unit, onNext: () -> Unit, onToday: () -> Unit
) {
    Row(Modifier.fillMaxWidth().testTag("calendar-header"), verticalAlignment = Alignment.CenterVertically) {
        Text("تقویم مالی", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            if (showToday) CircleMonthButton(Icons.Filled.Today, "امروز", onToday)
        }
        Text("${month.monthName()} ${Digits.toPersian(month.year.toString())}",
            modifier = Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold, maxLines = 1)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircleMonthButton(Icons.Filled.ChevronRight, "ماه قبل", onPrevious)
            CircleMonthButton(Icons.Filled.ChevronLeft, "ماه بعد", onNext)
        }
    }
}

@Composable
internal fun FinancialCalendarGrid(
    displayMonth: PersianDate, day: PersianDate?, today: PersianDate,
    monthEvents: List<CalendarItem>, enabled: Boolean, onSelectDay: (PersianDate) -> Unit
) {
    val vy = displayMonth.year
    val vm = displayMonth.month
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(Modifier.fillMaxWidth()) {
            listOf("ش", "ی", "د", "س", "چ", "پ", "ج").forEachIndexed { column, weekday ->
                Box(Modifier.weight(1f).testTag("calendar-weekday-$column"), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(38.dp).calendarDaySurface(), contentAlignment = Alignment.Center) {
                        Text(weekday, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        val offset = financialCalendarStartColumn(displayMonth)
        val monthLength = displayMonth.monthLength()
        val cells = ((offset + monthLength + 6) / 7) * 7
        for (week in 0 until cells / 7) {
            Row(Modifier.fillMaxWidth()) {
                for (column in 0..6) {
                    val n = week * 7 + column - offset + 1
                    if (n !in 1..monthLength) {
                        Spacer(Modifier.weight(1f).height(54.dp))
                    } else {
                        val selected = day != null && n == day.day && vy == day.year && vm == day.month
                        val isToday = n == today.day && vy == today.year && vm == today.month
                        val dotTypes = calendarEventTypesOnDay(monthEvents, PersianDate(vy, vm, n))
                        val interaction = remember { MutableInteractionSource() }
                        Column(
                            Modifier.weight(1f).fillMaxWidth().testTag("calendar-day-$n").semantics { this.selected = selected }.clickable(
                                interactionSource = interaction,
                                indication = null,
                                enabled = enabled
                            ) { onSelectDay(PersianDate(vy, vm, n)) }.padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(38.dp)
                                    .calendarDaySurface(selected = selected, isToday = isToday)
                                    // The cell stays easy to tap, but its press ripple is centered and clipped to the day circle.
                                    .clip(CircleShape)
                                    .indication(interaction, ripple(bounded = false, radius = 19.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    Digits.toPersian(n.toString()),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        selected -> MaterialTheme.colorScheme.onPrimary
                                        isToday -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                            Row(Modifier.height(5.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                dotTypes.forEach { Box(Modifier.size(5.dp).clip(CircleShape).background(eventAccent(it))) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Shared raised circular surface for dates, weekday labels and month controls. */
@Composable
private fun Modifier.calendarDaySurface(selected: Boolean = false, isToday: Boolean = false): Modifier =
    this.shadow(
        if (selected) 6.dp else if (isToday) 4.dp else 2.dp,
        CircleShape,
        ambientColor = if (selected || isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.40f) else Color.Black.copy(alpha = 0.30f),
        spotColor = if (selected || isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.25f)
    )
        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface, CircleShape)
        .background(
            Brush.verticalGradient(listOf(
                Color.White.copy(alpha = if (selected) 0.30f else 0.45f),
                Color.White.copy(alpha = 0.02f),
                Color.Black.copy(alpha = if (selected) 0.18f else 0.12f)
            )), CircleShape
        )
        .border(
            1.dp, Brush.verticalGradient(listOf(
                Color.White.copy(alpha = if (selected) 0.55f else 0.65f),
                Color.White.copy(alpha = 0.04f),
                Color.Black.copy(alpha = 0.18f)
            )), CircleShape
        )
        .then(if (isToday && !selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)

@Composable
private fun CircleMonthButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).calendarDaySurface().clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
