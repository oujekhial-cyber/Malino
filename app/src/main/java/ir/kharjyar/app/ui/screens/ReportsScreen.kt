package ir.kharjyar.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.date.persianYearChoices
import ir.kharjyar.app.core.money.Money
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.AccountEntity
import ir.kharjyar.app.data.db.TxDirection
import ir.kharjyar.app.data.db.TxNature
import ir.kharjyar.app.data.db.TxStatus
import ir.kharjyar.app.pdf.PdfExporter
import ir.kharjyar.app.report.ExcelExporter
import ir.kharjyar.app.notify.Notifier
import ir.kharjyar.app.ui.AppViewModel
import ir.kharjyar.app.ui.components.ComboBox
import ir.kharjyar.app.ui.components.EmptyState
import ir.kharjyar.app.ui.components.DateTimeField
import ir.kharjyar.app.ui.components.SkinCard
import ir.kharjyar.app.ui.theme.LocalAppSkin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class RangeKind(val label: String) {
    DAY("امروز"), WEEK("هفته"), MONTH("ماه"), YEAR("سال"), CUSTOM("دلخواه")
}

/** In-memory only: survives navigation and configuration changes, not process exit. */
class ReportFilterSession {
    private val today = PersianDate.today()
    var range by mutableStateOf(RangeKind.MONTH)
    var month by mutableStateOf(today.firstOfMonth())
    var account by mutableStateOf<Long?>(null)
    var category by mutableStateOf<Long?>(null)
    var breakdown by mutableStateOf(TxNature.EXPENSE)
    var customFromDate by mutableStateOf(today.firstOfMonth())
    var customFromHour by mutableStateOf(0)
    var customFromMinute by mutableStateOf(0)
    var customToDate by mutableStateOf(today)
    var customToHour by mutableStateOf(23)
    var customToMinute by mutableStateOf(59)
    var drilldownActive by mutableStateOf(false)
    var drilldownCategory by mutableStateOf<Long?>(null)
}

private data class ReportSlice(val id: Long?, val name: String, val amount: Long, val color: Long)

@Composable
fun ReportsScreen(viewModel: AppViewModel) {
    var selectedTab by remember { mutableStateOf(0) }
    val allTx by viewModel.allTransactions.collectAsState()
    val categories by viewModel.categories.collectAsState()
    Column(Modifier.fillMaxSize()) {
        androidx.compose.material3.ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 0.dp) {
            listOf("گزارش‌های اصلی", "بودجه ماهانه", "مقایسه بازه‌ها").forEachIndexed { index, title ->
                androidx.compose.material3.Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(title) })
            }
        }
        when (selectedTab) {
            0 -> MainReportsScreen(viewModel)
            1 -> BudgetReportScreen(viewModel, allTx, categories)
            else -> ComparisonReportScreen(viewModel, allTx)
        }
    }
}

@Composable
private fun MainReportsScreen(viewModel: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsState()
    val allTx by viewModel.allTransactions.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val skin = LocalAppSkin.current

    val session = viewModel.reportFilterSession
    var range by session::range
    var filterAccount by session::account
    var filterCategory by session::category
    var selectedBreakdown by session::breakdown
    var customFromDate by session::customFromDate
    var customFromHour by session::customFromHour
    var customFromMinute by session::customFromMinute
    var customToDate by session::customToDate
    var customToHour by session::customToHour
    var customToMinute by session::customToMinute
    var exportMessage by remember { mutableStateOf<String?>(null) }
    val today = PersianDate.today()
    val years = remember { persianYearChoices() }
    val (from, to) = when (range) {
        RangeKind.DAY -> today.startOfDayMillis() to today.endOfDayMillisExclusive()
        RangeKind.WEEK -> today.plusDays(-6).startOfDayMillis() to today.endOfDayMillisExclusive()
        RangeKind.MONTH -> session.month.startOfDayMillis() to session.month.lastOfMonth().endOfDayMillisExclusive()
        RangeKind.YEAR -> PersianDate(session.month.year, 1, 1).startOfDayMillis() to
            PersianDate(session.month.year, 12, PersianDate.monthLength(session.month.year, 12)).endOfDayMillisExclusive()
        RangeKind.CUSTOM -> PersianDate.toMillis(customFromDate, customFromHour, customFromMinute) to
            (PersianDate.toMillis(customToDate, customToHour, customToMinute) + 60_000L)
    }

    val reportRangeText = if (range == RangeKind.CUSTOM) {
        "از ${PersianDate.formatDateTime(from)} تا ${PersianDate.formatDateTime(to - 60_000L)}"
    } else {
        "از تاریخ ${PersianDate.fromMillis(from).format()} تا تاریخ ${PersianDate.fromMillis(to - 1L).format()}"
    }

    val filtered = allTx.filter { tx ->
        tx.occurredAt >= from && tx.occurredAt < to &&
            (filterAccount == null || tx.accountId == filterAccount) &&
            (filterCategory == null || tx.categoryId == filterCategory)
    }
    val confirmed = filtered.filter { it.status == TxStatus.CONFIRMED && it.nature != TxNature.TRANSFER }
    val pending = filtered.filter { it.status == TxStatus.PENDING }
    val income = confirmed.filter { it.nature == TxNature.INCOME || (it.nature == TxNature.UNKNOWN && it.direction == TxDirection.DEPOSIT) }.sumOf { it.amountRial }
    val expense = confirmed.filter { it.nature == TxNature.EXPENSE || (it.nature == TxNature.UNKNOWN && it.direction == TxDirection.WITHDRAW) }.sumOf { it.amountRial }

    val days = (java.time.temporal.ChronoUnit.DAYS.between(PersianDate.fromMillis(from).toLocalDate(), PersianDate.fromMillis((to - 1).coerceAtLeast(from)).toLocalDate()) + 1).toInt().coerceIn(1, 366)
    val (incomeSeries, expenseSeries) = buildDailySeries(filtered, days, PersianDate.fromMillis((to - 1).coerceAtLeast(from)))

    val savePdf = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            val rows = filtered.sortedByDescending { it.occurredAt }.map { tx ->
                                PdfExporter.ReportRow(
                                    dateText = PersianDate.formatDateTime(tx.occurredAt),
                                    accountTitle = accounts.firstOrNull { it.id == tx.accountId }?.let(::pdfAccountLabel) ?: "؟",
                                    description = tx.description,
                                    categoryName = categories.firstOrNull { it.id == tx.categoryId }?.name ?: "",
                                    natureText = when (tx.nature) {
                                        TxNature.INCOME -> "واریز"
                                        TxNature.EXPENSE -> "برداشت"
                                        TxNature.TRANSFER -> "انتقال"
                                        TxNature.NEUTRAL -> if(tx.direction==TxDirection.DEPOSIT) "واریز غیر‌درآمدی" else "برداشت غیرهزینه‌ای"
                                        else -> if (tx.direction == TxDirection.DEPOSIT) "واریز (تأییدنشده)" else "برداشت (تأییدنشده)"
                                    } + if (tx.status == TxStatus.PENDING) " *" else "",
                                    amountText = Money.format(tx.amountRial, settings.moneyUnit)
                                )
                            }
                            PdfExporter.export(
                                context,
                                PdfExporter.ReportData(
                                    title = "گزارش خرج‌یار",
                                    rangeText = "بازه گزارش: $reportRangeText",
                                    filtersText = listOfNotNull(
                                        filterAccount?.let { fa -> "حساب: " + (accounts.firstOrNull { it.id == fa }?.title ?: "") },
                                        filterCategory?.let { fc -> "دسته: " + (categories.firstOrNull { it.id == fc }?.name ?: "") }
                                    ).joinToString("، "),
                                    incomeText = Money.format(income, settings.moneyUnit),
                                    expenseText = Money.format(expense, settings.moneyUnit),
                                    netText = Money.format(income - expense, settings.moneyUnit),
                                    pendingNote = if (pending.isNotEmpty())
                                        "* ${Digits.toPersian(pending.size.toString())} مورد تأییدنشده در جمع بالا حساب نشده است." else null,
                                    incomeSeries = incomeSeries,
                                    expenseSeries = expenseSeries,
                                    rows = rows
                                ),
                                out
                            )
                        }
                    }
                    Notifier.notifyExportReady(context, uri, "application/pdf")
                    exportMessage = "فایل PDF ذخیره شد. توجه: این فایل رمزنگاری نشده و حاوی اطلاعات مالی است."
                } catch (e: Exception) {
                    exportMessage = "خطا در ساخت PDF"
                }
            }
        }
    }

    val saveExcel = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val out = requireNotNull(context.contentResolver.openOutputStream(uri)) { "Cannot open Excel destination" }
                    out.use {
                        ExcelExporter.export(ExcelExporter.ReportData(
                            title = "خرج‌یار — گزارش مالی",
                            rangeText = "بازه گزارش: $reportRangeText",
                            filtersText = listOfNotNull(
                                filterAccount?.let { fa -> "حساب: " + (accounts.firstOrNull { it.id == fa }?.title ?: "") },
                                filterCategory?.let { fc -> "دسته: " + (categories.firstOrNull { it.id == fc }?.name ?: "") }
                            ).joinToString("، "),
                            incomeText = Money.format(income, settings.moneyUnit),
                            expenseText = Money.format(expense, settings.moneyUnit),
                            netText = Money.format(income - expense, settings.moneyUnit),
                            rows = filtered.sortedByDescending { it.occurredAt }.map { tx ->
                                val account = accounts.firstOrNull { it.id == tx.accountId }
                                ExcelExporter.Row(
                                    date = PersianDate.formatDateTime(tx.occurredAt),
                                    account = account?.title ?: "؟",
                                    type = when (tx.nature) { TxNature.INCOME -> "واریز"; TxNature.EXPENSE -> "برداشت"; TxNature.TRANSFER -> "انتقال"; TxNature.NEUTRAL -> if(tx.direction==TxDirection.DEPOSIT)"واریز غیر‌درآمدی" else "برداشت غیرهزینه‌ای"; else -> "تأییدنشده" },
                                    category = categories.firstOrNull { it.id == tx.categoryId }?.name ?: "",
                                    description = tx.description,
                                    amount = Money.format(tx.amountRial, settings.moneyUnit),
                                    accountNumber = account?.let(::reportAccountNumber).orEmpty()
                                )
                            }
                        ), it)
                    }
                }
                Notifier.notifyExportReady(context, uri, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                exportMessage = "فایل Excel ذخیره شد."
            } catch (_: Exception) { exportMessage = "خطا در ساخت Excel" }
        }
    }

    // ---------- تفکیک پویا بر اساس دسته ----------
    fun categoryBreakdown(nature:Int,direction:Int)=confirmed
        .filter { it.nature == nature || (it.nature == TxNature.UNKNOWN && it.direction == direction) }
        .groupBy { it.categoryId }
        .map { (catId, list) ->
            val category=categories.firstOrNull { it.id == catId }
            ReportSlice(catId, category?.name ?: "بدون دسته",list.sumOf { it.amountRial },category?.colorArgb ?: 0xFF8A8F98)
        }.sortedByDescending { it.amount }
    val expenseBreakdown=categoryBreakdown(TxNature.EXPENSE,TxDirection.WITHDRAW)
    val incomeBreakdown=categoryBreakdown(TxNature.INCOME,TxDirection.DEPOSIT)
    val selectedSlices=if(selectedBreakdown==TxNature.INCOME)incomeBreakdown else expenseBreakdown
    val selectedTotal=if(selectedBreakdown==TxNature.INCOME)income else expense
    val selectedTransactions=confirmed.filter {
        if(selectedBreakdown==TxNature.INCOME) it.nature==TxNature.INCOME||(it.nature==TxNature.UNKNOWN&&it.direction==TxDirection.DEPOSIT)
        else it.nature==TxNature.EXPENSE||(it.nature==TxNature.UNKNOWN&&it.direction==TxDirection.WITHDRAW)
    }.sortedByDescending{it.occurredAt}

    val detailTransactions = if (session.drilldownActive) selectedTransactions.filter { it.categoryId == session.drilldownCategory } else selectedTransactions
    val detailTotal = detailTransactions.sumOf { it.amountRial }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---------- بازه زمانی: نوار بخش‌بندی‌شده ----------
        SegmentedRange(
            options = RangeKind.entries.toList(),
            selected = range,
            labelOf = { it.label },
            onSelect = { range = it }
        )

        if (range == RangeKind.CUSTOM) {
            SkinCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("شروع بازه", style = MaterialTheme.typography.titleSmall)
                    DateTimeField(customFromDate, customFromHour, customFromMinute,
                        onDate = { customFromDate = it }, onTime = { h, m -> customFromHour = h; customFromMinute = m })
                    Text("پایان بازه", style = MaterialTheme.typography.titleSmall)
                    DateTimeField(customToDate, customToHour, customToMinute,
                        onDate = { customToDate = it }, onTime = { h, m -> customToHour = h; customToMinute = m })
                }
            }
        }

        // ---------- کارت خلاصه ----------
        SkinCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp)) {
                Text(
                    "خالص این بازه",
                    style = MaterialTheme.typography.labelMedium,
                    color = skin.onBackdrop.copy(alpha = 0.7f)
                )
                Text(
                    Money.format(income - expense, settings.moneyUnit),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = skin.bigNumberColor
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = "درآمد",
                        value = Money.format(income, settings.moneyUnit),
                        tint = skin.incomeColor,
                        up = true,
                        selected=selectedBreakdown==TxNature.INCOME,
                        onClick={selectedBreakdown=TxNature.INCOME; session.drilldownActive=false},
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "برداشت",
                        value = Money.format(expense, settings.moneyUnit),
                        tint = skin.expenseColor,
                        up = false,
                        selected=selectedBreakdown==TxNature.EXPENSE,
                        onClick={selectedBreakdown=TxNature.EXPENSE; session.drilldownActive=false},
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pending.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "${Digits.toPersian(pending.size.toString())} مورد تأییدنشده در جمع بالا نیامده " +
                            "(${Money.format(pending.sumOf { it.amountRial }, settings.moneyUnit)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = skin.expenseColor
                    )
                }
            }
        }

        // ---------- فیلترها، جمع‌وجور در کمبوباکس ----------
        SkinCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "فیلترها",
                    style = MaterialTheme.typography.titleSmall,
                    color = skin.onBackdrop
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ComboBox(
                        label = "سال گزارش",
                        options = years,
                        selected = session.month.year,
                        modifier = Modifier.weight(1f),
                        labelOf = { Digits.toPersian(it.toString()) },
                        onSelect = { year ->
                            session.month = PersianDate(year, session.month.month, 1)
                            if (range != RangeKind.YEAR) range = RangeKind.MONTH
                            session.drilldownActive = false
                        }
                    )
                    ComboBox(
                        label = "ماه گزارش",
                        options = (12 downTo 1).toList(),
                        selected = session.month.month,
                        modifier = Modifier.weight(1f),
                        labelOf = { PersianDate.MONTH_NAMES[it - 1] },
                        onSelect = { month -> session.month = PersianDate(session.month.year, month, 1); range = RangeKind.MONTH; session.drilldownActive = false }
                    )
                }
                ComboBox(
                    label = "حساب",
                    options = listOf(0L) + accounts.filter { !it.archived }.map { it.id },
                    selected = filterAccount ?: 0L,
                    labelOf = { id ->
                        if (id == 0L) "همه حساب‌ها"
                        else accounts.firstOrNull { it.id == id }?.title ?: "—"
                    },
                    onSelect = { filterAccount = if (it == 0L) null else it }
                )
                ComboBox(
                    label = "دسته‌بندی",
                    options = listOf(0L) + categories.filter { !it.archived }.map { it.id },
                    selected = filterCategory ?: 0L,
                    labelOf = { id ->
                        if (id == 0L) "همه دسته‌ها"
                        else categories.firstOrNull { it.id == id }?.name ?: "—"
                    },
                    onSelect = { filterCategory = if (it == 0L) null else it }
                )
            }
        }

        // ---------- تحلیل انتخابی درآمد/برداشت ----------
        SkinCard(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text(
                    if(selectedBreakdown==TxNature.INCOME)"درآمدها از چه محل‌هایی بوده؟" else "مخارج صرف چه چیزهایی شده؟",
                    style = MaterialTheme.typography.titleMedium,
                    color = skin.onBackdrop
                )
                Text("برای تغییر نمودار، روی درآمد یا برداشت در کارت خالص بازه بزنید.",style=MaterialTheme.typography.bodySmall,color=skin.onBackdrop.copy(alpha=.65f))
                if(selectedSlices.isEmpty()) EmptyState("داده‌ای برای تحلیل نیست","در این بازه تراکنش تأییدشده‌ای از این نوع ثبت نشده است")
                else {
                    val total=selectedTotal.coerceAtLeast(1L)
                    Canvas(Modifier.size(218.dp).align(Alignment.CenterHorizontally)) {
                        var start=-90f
                        selectedSlices.forEach{slice->val sweep=slice.amount.toFloat()/total*360f;drawArc(Color(slice.color),start,sweep,useCenter=true);start+=sweep}
                        drawCircle(color=skin.cardColor,radius=size.minDimension*.26f)
                    }
                    selectedSlices.forEach{slice->
                        val percent=(slice.amount*100.0/total).coerceIn(0.0,100.0)
                        Row(Modifier.fillMaxWidth().clickable { session.drilldownCategory = slice.id; session.drilldownActive = true }.padding(vertical = 8.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
                            ChartLegend(Color(slice.color),slice.name)
                            Column(horizontalAlignment=Alignment.End){Text(Money.format(slice.amount,settings.moneyUnit),style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.Bold);Text("${Digits.toPersian(String.format("%.1f",percent))}٪",style=MaterialTheme.typography.labelSmall,color=skin.onBackdrop.copy(alpha=.62f))}
                        }
                    }
                }
            }
        }

        // ---------- خلاصه حرفه‌ای و ریز اقلام ----------
        SkinCard(Modifier.fillMaxWidth()){
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                Text(if(selectedBreakdown==TxNature.INCOME)"ریز درآمدهای این بازه" else "ریز مخارج این بازه",style=MaterialTheme.typography.titleMedium)
                if (session.drilldownActive) {
                    val name = categories.firstOrNull { it.id == session.drilldownCategory }?.name ?: "بدون دسته"
                    Text("دسته انتخاب‌شده: $name", fontWeight = FontWeight.Bold)
                    androidx.compose.material3.TextButton(onClick = { session.drilldownActive = false }) { Text("نمایش همه دسته‌ها") }
                }
                val count=detailTransactions.size
                val average=if(count==0)0L else detailTotal/count
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("تعداد تراکنش");Text(Digits.toPersian(count.toString()),fontWeight=FontWeight.Bold)}
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("میانگین هر تراکنش");Text(Money.format(average,settings.moneyUnit),fontWeight=FontWeight.Bold)}
                selectedSlices.firstOrNull()?.let{top->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(if(selectedBreakdown==TxNature.INCOME)"بیشترین منبع" else "بیشترین محل هزینه");Text(top.name,fontWeight=FontWeight.Bold)}}
                Divider(color=MaterialTheme.colorScheme.outlineVariant)
                (if (session.drilldownActive) detailTransactions else detailTransactions.take(20)).forEach{tx->
                    val category=categories.firstOrNull{it.id==tx.categoryId}?.name?:"بدون دسته"
                    val account=accounts.firstOrNull{it.id==tx.accountId}?.title?:"حساب نامشخص"
                    Column(Modifier.fillMaxWidth().padding(vertical=4.dp)){
                        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(tx.description.ifBlank{category},modifier=Modifier.weight(1f),maxLines=1);Text(Money.format(tx.amountRial,settings.moneyUnit),fontWeight=FontWeight.Bold,color=if(selectedBreakdown==TxNature.INCOME)skin.incomeColor else skin.expenseColor)}
                        Text("$category • $account • ${PersianDate.formatDateTime(tx.occurredAt)}",style=MaterialTheme.typography.labelSmall,color=skin.onBackdrop.copy(alpha=.62f))
                    }
                }
                if(!session.drilldownActive && detailTransactions.size>20)Text("۲۰ مورد آخر نمایش داده شده؛ خروجی PDF یا Excel شامل همه موارد است.",style=MaterialTheme.typography.labelSmall,color=skin.accent)
            }
        }

        // ---------- خروجی ----------
        Button(
            onClick = { savePdf.launch("kharjyar-report-${today.format(persianDigits = false).replace("/", "-")}.pdf") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("خروجی PDF")
        }

        Button(
            onClick = { saveExcel.launch("kharjyar-report-${today.format(persianDigits = false).replace("/", "-")}.xlsx") },
            modifier = Modifier.fillMaxWidth()
        ) { Text("خروجی Excel") }

        exportMessage?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = skin.accent)
        }
        Spacer(Modifier.height(90.dp))
    }
}

/** نوار بخش‌بندی‌شده برای انتخاب بازه، به‌جای چیپ‌های پراکنده. */
@Composable
private fun <T> SegmentedRange(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    val skin = LocalAppSkin.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(skin.cardColor.copy(alpha = skin.cardAlpha))
            .padding(4.dp)
    ) {
        options.forEach { option ->
            val active = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (active) skin.accent else Color.Transparent)
                    .clickable { onSelect(option) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    labelOf(option),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    color = if (active) skin.onHero else skin.onBackdrop.copy(alpha = 0.75f),
                    maxLines = 1
                )
            }
        }
    }
}

/** کاشی درآمد/هزینه با آیکون فلش. */
@Composable
private fun StatTile(
    label: String,
    value: String,
    tint: Color,
    up: Boolean,
    selected:Boolean,
    onClick:()->Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(tint.copy(alpha = if(selected)0.22f else 0.10f))
            .border(if(selected) 2.dp else 1.dp, tint.copy(alpha = if(selected) .85f else .38f), shape)
            .clickable(onClick=onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (up) Icons.Filled.CallReceived else Icons.Filled.CallMade,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.width(9.dp))
        Column {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = LocalAppSkin.current.onBackdrop.copy(alpha = 0.8f)
            )
            Text(
                value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1
            )
        }
    }
}

/** نوار افقی سهم هر دسته از کل هزینه. */
@Composable
private fun CategoryBar(
    name: String,
    amountText: String,
    fraction: Float,
    share: Float,
    color: Color
) {
    val skin = LocalAppSkin.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(CircleShape).background(color))
                Spacer(Modifier.width(7.dp))
                Text(
                    name,
                    style = MaterialTheme.typography.bodySmall,
                    color = skin.onBackdrop,
                    maxLines = 1
                )
            }
            Text(
                amountText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = skin.onBackdrop
            )
        }
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(skin.onBackdrop.copy(alpha = 0.10f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(color)
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                Digits.toPersian((share * 100).toInt().toString()) + "٪",
                style = MaterialTheme.typography.labelSmall,
                color = skin.onBackdrop.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun ChartLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalAppSkin.current.onBackdrop.copy(alpha = 0.8f)
        )
    }
}

/**
 * در PDF که خروجی خصوصی و صریح کاربر است، شماره حساب ذخیره‌شده کامل نمایش داده
 * می‌شود تا چند حساب هم‌نام از یک بانک قابل تشخیص باشند. اگر شماره حساب ثبت نشده
 * باشد، شناسه ذخیره‌شده و سپس بخش قابل‌تشخیص کارت/شبا استفاده می‌شود.
 */
private fun reportAccountNumber(account: AccountEntity): String = when {
    account.accountNumber.isNotBlank() -> account.accountNumber.trim()
    account.maskedNumber.isNotBlank() -> account.maskedNumber.trim()
    account.cardNumber.isNotBlank() -> account.cardNumber.filter(Char::isDigit).let { digits ->
        if (digits.length > 10) "${digits.take(6)}…${digits.takeLast(4)}" else digits
    }
    account.iban.isNotBlank() -> account.iban.trim()
    else -> ""
}

private fun pdfAccountLabel(account: AccountEntity): String {
    val identifier = reportAccountNumber(account)
    return if (identifier.isBlank()) account.title else "${account.title}\n$identifier"
}
