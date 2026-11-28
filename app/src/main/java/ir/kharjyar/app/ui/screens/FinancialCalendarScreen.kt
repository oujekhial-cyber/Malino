package ir.kharjyar.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.money.Money
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.ui.AppViewModel
import java.time.temporal.ChronoUnit

// Pointer deltas use physical screen coordinates, independent of RTL layout.
internal fun financialCalendarSwipeDelta(distancePx: Float, thresholdPx: Float): Int = when {
    distancePx >= thresholdPx -> 1
    distancePx <= -thresholdPx -> -1
    else -> 0
}

private data class CalendarItem(val time: Long, val title: String, val sub: String, val route: String, val type: String, val status: String? = null)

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
    var day by remember { mutableStateOf(PersianDate.today()) }
    val month = day.firstOfMonth()
    val monthKey = month.year * 12 + month.month - 1
    val today = PersianDate.today()
    fun display(amount: Long) = if (settings.amountsVisible) Money.format(amount, settings.moneyUnit) else "••••••"
    val events = buildList {
        checks.forEach { add(CalendarItem(it.dueAt, it.counterparty, "چک • ${display(it.amountRial)}", "checks/${it.id}", "check")) }
        debts.forEach { debt -> debt.dueAt?.let { add(CalendarItem(it, debt.title, "طلب/بدهی • ${display(debt.amountRial)}", "debts/${debt.id}", "debt", if (debt.settled) "تسویه‌شده" else null)) } }
        installments.filterNot { it.noInstallment }.forEach { installment ->
            val loan = loans.firstOrNull { it.id == installment.loanId } ?: return@forEach
            add(CalendarItem(installment.dueAt, "قسط ${loan.title}", "قسط ${Digits.toPersian(installment.number.toString())} • ${display(installment.amountRial)}", "loans/${loan.id}/${installment.id}", "installment", if (installment.paid) "پرداخت‌شده" else null))
        }
        reminders.filter { it.enabled }.forEach { add(CalendarItem(it.nextAt, it.title, "یادآور • ${it.category}", "reminders/${it.id}", "reminder")) }
    }
    val dayEvents = events.filter { PersianDate.fromMillis(it.time).day == day.day && PersianDate.fromMillis(it.time).let { p -> p.year == month.year && p.month == month.month } }.sortedBy { it.time }
    fun shiftMonth(delta: Int) {
        val target = month.plusMonths(delta)
        day = PersianDate(target.year, target.month, minOf(day.day, target.monthLength()))
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.primary.copy(alpha = 0.06f), MaterialTheme.colorScheme.background)))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // سرتیتر: عنوان در سمت راست، نام ماه وسط، دکمه‌های گرد ناوبری سمت چپ (ماه بعد ‹ ، ماه قبل ›)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("تقویم مالی", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            Spacer(Modifier.weight(1f))
            Text("${month.monthName()} ${Digits.toPersian(month.year.toString())}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircleMonthButton(Icons.Filled.ChevronRight, "ماه قبل") { shiftMonth(-1) }
                CircleMonthButton(Icons.Filled.ChevronLeft, "ماه بعد") { shiftMonth(1) }
            }
        }
        // کشیدن از چپ به راست: ماه بعد؛ از راست به چپ: ماه قبل.
        Card(
            Modifier.fillMaxWidth().pointerInput(monthKey) {
                var total = 0f
                val threshold = 56.dp.toPx()
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        val delta = financialCalendarSwipeDelta(total, threshold)
                        if (delta != 0) shiftMonth(delta)
                        total = 0f
                    },
                    onDragCancel = { total = 0f },
                    onHorizontalDrag = { change, amount -> change.consume(); total += amount }
                )
            },
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 7.dp)
        ) {
            AnimatedContent(
                targetState = monthKey,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(animationSpec = tween(650, easing = FastOutSlowInEasing)) { if (forward) -it / 4 else it / 4 } +
                        fadeIn(animationSpec = tween(650, easing = FastOutSlowInEasing))) togetherWith
                        (slideOutHorizontally(animationSpec = tween(650, easing = FastOutSlowInEasing)) { if (forward) it / 4 else -it / 4 } +
                            fadeOut(animationSpec = tween(450)))
                }
            ) { key ->
                val vy = key / 12
                val vm = key % 12 + 1
                val displayMonth = PersianDate(vy, vm, 1)
                val monthEvents = events.filter { e -> PersianDate.fromMillis(e.time).let { p -> p.year == vy && p.month == vm } }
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
                    Row(Modifier.fillMaxWidth()) {
                        listOf("ش", "ی", "د", "س", "چ", "پ", "ج").forEach {
                            Text(it, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                        }
                    }
                    val offset = (displayMonth.toLocalDate().dayOfWeek.value + 1) % 7
                    val monthLength = displayMonth.monthLength()
                    val cells = ((offset + monthLength + 6) / 7) * 7
                    for (week in 0 until cells / 7) {
                        Row(Modifier.fillMaxWidth()) {
                            for (column in 0..6) {
                                val n = week * 7 + column - offset + 1
                                if (n !in 1..monthLength) {
                                    if (n > monthLength) Box(Modifier.weight(1f).height(54.dp).padding(4.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)))
                                    else Spacer(Modifier.weight(1f).height(54.dp))
                                } else {
                                    val selected = n == day.day && vy == month.year && vm == month.month
                                    val isToday = n == today.day && vy == today.year && vm == today.month
                                    val dotTypes = monthEvents.filter { PersianDate.fromMillis(it.time).day == n }.map { it.type }.distinct().take(3)
                                    Column(
                                        Modifier.weight(1f).fillMaxWidth().clickable { day = PersianDate(vy, vm, n) }.padding(vertical = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Box(
                                            Modifier
                                                .size(38.dp)
                                                .shadow(
                                                    if (selected) 6.dp else if (isToday) 4.dp else 2.dp,
                                                    CircleShape,
                                                    ambientColor = if (selected || isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.40f) else Color.Black.copy(alpha = 0.30f),
                                                    spotColor = if (selected || isToday) MaterialTheme.colorScheme.primary.copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.25f)
                                                )
                                                .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface, CircleShape)
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            Color.White.copy(alpha = if (selected) 0.30f else 0.45f),
                                                            Color.White.copy(alpha = 0.02f),
                                                            Color.Black.copy(alpha = if (selected) 0.18f else 0.12f)
                                                        )
                                                    ),
                                                    CircleShape
                                                )
                                                .border(
                                                    1.dp,
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            Color.White.copy(alpha = if (selected) 0.55f else 0.65f),
                                                            Color.White.copy(alpha = 0.04f),
                                                            Color.Black.copy(alpha = 0.18f)
                                                        )
                                                    ),
                                                    CircleShape
                                                )
                                                .then(if (isToday && !selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier),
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
        }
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
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun CircleMonthButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).shadow(2.dp, CircleShape).clip(CircleShape).border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
