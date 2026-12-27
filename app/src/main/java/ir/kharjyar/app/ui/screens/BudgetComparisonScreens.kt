package ir.kharjyar.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.date.persianYearChoices
import ir.kharjyar.app.core.money.Money
import ir.kharjyar.app.core.report.monthSummary
import ir.kharjyar.app.data.db.*
import ir.kharjyar.app.ui.AppViewModel
import ir.kharjyar.app.ui.components.AmountTextField
import ir.kharjyar.app.ui.components.ComboBox
import kotlinx.coroutines.launch

@Composable
fun BudgetReportScreen(vm: AppViewModel, transactions: List<TransactionEntity>, categories: List<CategoryEntity>) {
    val settings by vm.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val today = PersianDate.today()
    var month by remember { mutableStateOf(today.firstOfMonth()) }
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val limit = settings.monthlyBudgets[month.year.toLong() * 100 + month.month]
    val spent = monthSummary(transactions, month).expense
    fun display(value: Long) = if (settings.amountsVisible) Money.format(value, settings.moneyUnit) else "••••••"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("بودجه کل هر ماه", style = MaterialTheme.typography.titleLarge)
        Text("فقط هزینه‌های قطعی همه حساب‌ها محاسبه می‌شوند؛ انتقال و جریان‌های غیرهزینه‌ای لحاظ نمی‌شوند.")
        MonthChoice(month) { month = it }
        if (limit != null) {
            val status = when { spent > limit -> "از بودجه تعیین‌شده عبور کرده‌اید"; spent == limit -> "به سقف بودجه رسیده‌اید"; spent.toDouble() / limit >= .8 -> "هشدار: نزدیک سقف بودجه هستید"; else -> "در محدوده بودجه" }
            Text("هزینه ${display(spent)} از ${display(limit)} — $status", color = if (spent.toDouble() / limit >= .8) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            TextButton(onClick = { scope.launch { vm.settingsRepo.setMonthlyBudget(month.year, month.month, null) } }) { Text("حذف بودجه این ماه") }
        }
        AmountTextField(value=amount, onValueChange={ amount=it; error=null }, label="سقف بودجه این ماه", unit=settings.moneyUnit, modifier=Modifier.fillMaxWidth())
        error?.let { Text(it, color=MaterialTheme.colorScheme.error) }
        Button(onClick = {
            val value = runCatching { Money.inputToRial(amount, settings.moneyUnit) }.getOrNull()
            if (value == null || value <= 0) error="مبلغ معتبر وارد کنید" else scope.launch { vm.settingsRepo.setMonthlyBudget(month.year,month.month,value); amount="" }
        }) { Text("ذخیره بودجه ماه") }
        MonthlyInsightsSection(vm, transactions, categories)
    }
}

@Composable
private fun MonthChoice(value: PersianDate, onChange: (PersianDate) -> Unit) {
    val years = remember { persianYearChoices() }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f)) { ComboBox(label="سال", options=years, selected=value.year, onSelect={ onChange(PersianDate(it,value.month,1)) }, labelOf={ it.toString() }) }
        Box(Modifier.weight(1f)) { ComboBox(label="ماه", options=(1..12).toList(), selected=value.month, onSelect={ onChange(PersianDate(value.year,it,1)) }, labelOf={ PersianDate.MONTH_NAMES[it-1] }) }
    }
}

private enum class ComparisonPeriod(val label: String) { WEEK("هفتگی"), MONTH("ماهانه"), HALF_YEAR("شش‌ماهه"), YEAR("سالیانه") }

@Composable
fun ComparisonReportScreen(vm: AppViewModel, transactions: List<TransactionEntity>) {
    val settings by vm.settings.collectAsState()
    val today = PersianDate.today()
    var period by remember { mutableStateOf(ComparisonPeriod.MONTH) }
    var first by remember { mutableStateOf(today.firstOfMonth()) }
    var second by remember { mutableStateOf(today.firstOfMonth().plusMonths(-1)) }
    var firstDay by remember { mutableIntStateOf(today.day) }
    var secondDay by remember { mutableIntStateOf(1) }
    fun interval(month: PersianDate, day: Int): Pair<Long,Long> {
        val start = when(period) {
            ComparisonPeriod.WEEK -> PersianDate(month.year,month.month,day.coerceIn(1,month.monthLength()))
            ComparisonPeriod.MONTH -> month.firstOfMonth()
            ComparisonPeriod.HALF_YEAR -> PersianDate(month.year, if(month.month <= 6) 1 else 7, 1)
            ComparisonPeriod.YEAR -> PersianDate(month.year,1,1)
        }
        val end = when(period) {
            ComparisonPeriod.WEEK -> start.plusDays(7)
            ComparisonPeriod.MONTH -> start.plusMonths(1)
            ComparisonPeriod.HALF_YEAR -> start.plusMonths(6)
            ComparisonPeriod.YEAR -> start.plusMonths(12)
        }
        return start.startOfDayMillis() to end.startOfDayMillis()
    }
    fun sum(range: Pair<Long,Long>) = transactions.filter { it.deletedAt == null && it.status == TxStatus.CONFIRMED && it.occurredAt >= range.first && it.occurredAt < range.second && (it.nature == TxNature.EXPENSE || (it.nature == TxNature.UNKNOWN && it.direction == TxDirection.WITHDRAW)) }.sumOf { it.amountRial }
    fun display(value:Long)=if(settings.amountsVisible) Money.format(value,settings.moneyUnit) else "••••••"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text("مقایسه هزینه‌ها", style=MaterialTheme.typography.titleLarge)
        ComboBox(label="نوع بازه",options=ComparisonPeriod.entries.toList(),selected=period,onSelect={period=it},labelOf={it.label})
        Text("بازه اول"); MonthChoice(first) { first=it }; if(period==ComparisonPeriod.WEEK) ComboBox(label="روز شروع",options=(1..first.monthLength()).toList(),selected=firstDay.coerceAtMost(first.monthLength()),onSelect={firstDay=it},labelOf={it.toString()})
        Text("بازه دوم"); MonthChoice(second) { second=it }; if(period==ComparisonPeriod.WEEK) ComboBox(label="روز شروع",options=(1..second.monthLength()).toList(),selected=secondDay.coerceAtMost(second.monthLength()),onSelect={secondDay=it},labelOf={it.toString()})
        val a=interval(first,firstDay); val b=interval(second,secondDay)
        Text("بازه اول: ${PersianDate.fromMillis(a.first).format()} تا ${PersianDate.fromMillis(a.second-1).format()} — ${display(sum(a))}")
        Text("بازه دوم: ${PersianDate.fromMillis(b.first).format()} تا ${PersianDate.fromMillis(b.second-1).format()} — ${display(sum(b))}")
        Text("فقط هزینه‌های قطعی همه حساب‌ها، بدون انتقال و جریان غیرهزینه‌ای؛ بازه جاری ممکن است کامل نشده باشد.", style=MaterialTheme.typography.bodySmall)
    }
}
