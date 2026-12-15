package ir.kharjyar.app.ui.screens

import ir.kharjyar.app.core.nlp.SmartVoiceFollowUp
import ir.kharjyar.app.core.nlp.MissingVoiceField
import ir.kharjyar.app.ui.components.VoiceCaptureDialog
import ir.kharjyar.app.ui.components.PulsingVoiceButton
import ir.kharjyar.app.ui.components.rememberVoiceAnswerSpeaker
import ir.kharjyar.app.ui.components.VoiceResultDialog
import ir.kharjyar.app.ui.components.VoiceResultContent
import ir.kharjyar.app.ui.components.VoiceResultRow
import ir.kharjyar.app.core.nlp.VoiceAccountMatch
import ir.kharjyar.app.core.nlp.VoiceAccountQuery
import ir.kharjyar.app.core.nlp.VoiceQuery
import ir.kharjyar.app.core.nlp.VoiceQueryParser
import ir.kharjyar.app.core.nlp.VoiceFineQuery
import ir.kharjyar.app.core.nlp.VoiceFineResult
import ir.kharjyar.app.assets.GoldPriceService
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.kharjyar.app.ai.ExperimentalPersianAi
import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.money.Money
import ir.kharjyar.app.core.nlp.AppCommandRouter
import ir.kharjyar.app.core.nlp.AssetCommandTaxonomy
import ir.kharjyar.app.core.nlp.ParseConfidence
import ir.kharjyar.app.core.nlp.ParsedTransaction
import ir.kharjyar.app.core.nlp.ParserAccount
import ir.kharjyar.app.core.nlp.ParserCategory
import ir.kharjyar.app.core.nlp.TransactionParser
import ir.kharjyar.app.core.nlp.SmartMutationTarget
import ir.kharjyar.app.core.nlp.SmartRecordMutationResolver
import ir.kharjyar.app.core.nlp.SettingsCommand
import ir.kharjyar.app.core.nlp.SettingsCommandParser
import ir.kharjyar.app.data.prefs.Palette
import ir.kharjyar.app.data.prefs.VoiceEngine
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.TxDirection
import ir.kharjyar.app.ui.AppViewModel
import ir.kharjyar.app.ui.components.ComboBox
import ir.kharjyar.app.ui.components.PersianDateField
import ir.kharjyar.app.ui.components.SkinCard
import ir.kharjyar.app.ui.theme.LocalAppSkin
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.delay

/**
 * ثبت سریع تراکنش با یک جمله فارسی.
 *
 * کاربر می‌نویسد «۲۵۰ هزار تومن کیک از سوپرمارکت خریدم با حساب روزمره» و
 * برنامه مبلغ، حساب، دسته و تاریخ را درمی‌آورد. نتیجه همیشه اول نمایش داده
 * می‌شود و بدون تأیید کاربر چیزی ثبت نمی‌شود.
 *
 * تحلیل محلی است مگر اینکه دستیار آنلاین فعال باشد؛ تبدیل گفتار ممکن است توسط سرویس گوشی انجام شود.
 */
private sealed interface FinancialDraftReview {
    data class Feature(val draft: AppViewModel.PendingFeatureCommand, val route: String, val original: String) : FinancialDraftReview
    data class Obligation(val draft: AppViewModel.PendingObligationDraft, val route: String, val original: String) : FinancialDraftReview
}

private fun financialActionLabel(action: String): String = when (action) {
    "check_issued" -> "چک صادرشده"; "check_received" -> "چک دریافتی"
    "loan_borrowed" -> "وام دریافتی"; "loan_lent" -> "وام پرداختی"
    "debt_receivable" -> "طلب"; "debt_payable" -> "بدهی"
    "asset_record" -> "دارایی یا معامله"; "vehicle_record" -> "خودرو یا معامله خودرو"
    "installment_payment" -> "پرداخت قسط"; "civic_record" -> "قبض یا جریمه"
    else -> "فرمان مالی"
}

internal fun transactionReady(p: ParsedTransaction): Boolean = p.isComplete && (p.dateExplicit || p.dateAssumedToday) &&
    (p.nature == ir.kharjyar.app.data.db.TxNature.TRANSFER || p.categoryId != null) &&
    p.warnings.none { it.contains("نوع تراکنش") || it.contains("مقصد انتقال مشخص نشد") } &&
    (p.nature != ir.kharjyar.app.data.db.TxNature.TRANSFER || p.direction == TxDirection.WITHDRAW) &&
    (!p.transferToOwn || (p.targetAccountId != null && p.targetAccountId != p.accountId))

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun QuickAddScreen(viewModel: AppViewModel, nav: NavHostController) {
    val skin = LocalAppSkin.current
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val transactions by viewModel.allTransactions.collectAsState()
    val loans by viewModel.loans.collectAsState()
    val debts by viewModel.debts.collectAsState()
    val debtPeople by viewModel.debtPeople.collectAsState()
    val assets by viewModel.assets.collectAsState()

    var input by remember { mutableStateOf("") }
    var parsed by remember { mutableStateOf<ParsedTransaction?>(null) }
    var showTransactionReview by remember { mutableStateOf(false) }
    var parsedOriginal by remember { mutableStateOf("") }
    var draftReview by remember { mutableStateOf<FinancialDraftReview?>(null) }
    var savingTransaction by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    var aiLoading by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf<String?>(null) }
    var analyzeSpokenCommand by remember { mutableStateOf(false) }
    var missingAmountInput by remember { mutableStateOf("") }
    var showAccountPicker by remember { mutableStateOf(false) }
    var showTargetAccountPicker by remember { mutableStateOf(false) }
    var autoRegisterPending by remember { mutableStateOf(false) }
    var mutationTarget by remember { mutableStateOf<SmartMutationTarget?>(null) }
    var mutationAction by remember { mutableStateOf<String?>(null) }
    var mutationError by remember { mutableStateOf<String?>(null) }
    var settingsCommand by remember { mutableStateOf<SettingsCommand?>(null) }
    var settingsResult by remember { mutableStateOf<String?>(null) }
    var voiceAnswer by remember { mutableStateOf<String?>(null) }
    var resultDialog by remember { mutableStateOf<VoiceResultContent?>(null) }
    var resultDialogOpen by remember { mutableStateOf(false) }
    var speechNotice by remember { mutableStateOf<String?>(null) }
    var queryLoading by remember { mutableStateOf(false) }
    var showVoiceGuide by remember { mutableStateOf(false) }
    var showVoiceTooltip by remember { mutableStateOf(false) }
    LaunchedEffect(showVoiceTooltip) {
        if (showVoiceTooltip) { delay(3_000); showVoiceTooltip = false }
    }
    val answerSpeaker = rememberVoiceAnswerSpeaker { speechNotice = "گویندهٔ فارسی آفلاین در دسترس نیست؛ پاسخ به‌صورت متنی نمایش داده شد." }

    val activeAccounts = accounts.filter { !it.archived }
    val context = LocalContext.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    var followUpField by remember { mutableStateOf<MissingVoiceField?>(null) }
    var followUpPrompt by remember { mutableStateOf<String?>(null) }
    var followUpSequence by remember { mutableIntStateOf(0) }
    var showVoice by remember { mutableStateOf(false) }
    LaunchedEffect(followUpSequence) {
        val field = followUpField ?: return@LaunchedEffect
        val sequence = followUpSequence
        followUpPrompt = SmartVoiceFollowUp.question(field)
        answerSpeaker.speak(followUpPrompt.orEmpty()) {
            if (followUpField == field && followUpSequence == sequence) showVoice = true
        }
    }
    fun startFollowUp(p: ParsedTransaction): Boolean {
        val field = SmartVoiceFollowUp.next(p) ?: return false
        followUpField = field
        showTransactionReview = false
        showAccountPicker = false
        followUpSequence++
        return true
    }
    val homeVoiceCommand = remember { viewModel.takeHomeVoiceCommand() }
    var commandFromHome by remember { mutableStateOf(homeVoiceCommand != null) }
    var navigationChoices by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedVoiceEngine by remember { mutableStateOf<VoiceEngine?>(null) }
    var voiceEngineSaving by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        try {
            // Read DataStore, not StateFlow's initial defaults, before the automatic start.
            selectedVoiceEngine = viewModel.settingsRepo.current().commandVoiceEngine
            if (homeVoiceCommand == null) showVoice = true
            else {
                // Wait for the shared eagerly loaded account/category state, including a genuinely empty database.
                withTimeout(5_000) {
                    val loadedAccounts = viewModel.repo.accountDao.allOnce()
                    val loadedCategories = viewModel.repo.categoryDao.allOnce()
                    val loadedSettings = viewModel.settingsRepo.current()
                    viewModel.accounts.first { it.toSet() == loadedAccounts.toSet() }
                    viewModel.categories.first { it.toSet() == loadedCategories.toSet() }
                    viewModel.settings.first { it == loadedSettings }
                    androidx.compose.runtime.withFrameNanos { }
                }
                input = sanitizeSpeechText(homeVoiceCommand)
                analyzeSpokenCommand = true
            }
        } catch (_: kotlinx.coroutines.TimeoutCancellationException) { voiceError = "آماده‌سازی اطلاعات فرمان انجام نشد؛ دوباره تلاش کنید." }
          catch (cancelled: CancellationException) { throw cancelled }
          catch (_: Exception) { voiceError = "خواندن تنظیم موتور گفتار انجام نشد." }
    }
    fun startVoice() {
        if (selectedVoiceEngine != null && !voiceEngineSaving) { voiceError = null; showVoice = true }
    }
    fun selectVoiceEngine(engine: VoiceEngine) {
        if (voiceEngineSaving || selectedVoiceEngine == engine) return
        voiceEngineSaving = true
        scope.launch {
            try {
                viewModel.settingsRepo.setCommandVoiceEngine(engine)
                selectedVoiceEngine = engine
                voiceError = null
            } catch (cancelled: CancellationException) { throw cancelled }
              catch (_: Exception) { voiceError = "ذخیره تنظیم موتور گفتار انجام نشد." }
            finally { voiceEngineSaving = false }
        }
    }
    if (showVoice && selectedVoiceEngine != null) VoiceCaptureDialog(
        onResult = { spoken ->
            showVoice = false
            val field = followUpField
            val draft = parsed
            if (field != null && draft != null) {
                val updated = SmartVoiceFollowUp.apply(draft, field, sanitizeSpeechText(spoken),
                    activeAccounts.map { ParserAccount(it.id, it.title, it.bankName) },
                    categories.filterNot { it.archived }.map { ParserCategory(it.id, it.name) }, settings.moneyUnit)
                if (updated == null) { followUpSequence++ }
                else {
                    parsed = updated
                    followUpField = null
                    followUpPrompt = null
                    if (!startFollowUp(updated)) showTransactionReview = true
                }
            } else {
                commandFromHome = false
                input = sanitizeSpeechText(spoken)
                parsed = null; showAccountPicker = false; showTransactionReview = false
                voiceError = null
                analyzeSpokenCommand = true
            }
        },
        onDismiss = { showVoice = false; followUpField = null; followUpPrompt = null },
        onError = { message -> showVoice = false; followUpField = null; followUpPrompt = null; voiceError = message },
        startEngine = selectedVoiceEngine,
        allowEngineSwitch = false
    )

    fun differentPalette(current:Palette):Palette {
        val minimal = setOf(Palette.MINIMAL_DAY, Palette.MINIMAL_NIGHT)
        return Palette.entries.filter { candidate -> candidate != current && !(current in minimal && candidate in minimal) }.random()
    }

    fun handleSettingsCommand(command:SettingsCommand, spoken:Boolean):Boolean {
        settingsResult=null
        when(command) {
            SettingsCommand.Backup->{nav.navigate("backup");return true}
            SettingsCommand.ManageCategories->{nav.navigate("categories");return true}
            is SettingsCommand.AddCategory->{viewModel.prepareFeatureCommand(AppViewModel.PendingFeatureCommand("category_create",null,command.name,input));nav.navigate("categories");return true}
            is SettingsCommand.Brightness -> if(spoken) { scope.launch { viewModel.settingsRepo.setThemeMode(command.mode);settingsResult="حالت نمایش تغییر کرد.";input="" } } else settingsCommand=command
            is SettingsCommand.Theme -> if(spoken) { scope.launch { val selected=command.palette?:differentPalette(settings.palette);viewModel.settingsRepo.setPalette(selected);settingsResult="قالب برنامه تغییر کرد.";input="" } } else settingsCommand=command
            is SettingsCommand.AmountsVisibility -> if(spoken) {
                scope.launch {
                    try {
                        val widgetUpdated=viewModel.settingsRepo.setAmountsVisible(command.visible)
                        val result=when {
                            !widgetUpdated -> "تنظیم مبالغ ذخیره شد، اما بروزرسانی ویجت ناموفق بود؛ نمایش ویجت را بررسی کنید."
                            command.visible -> "نمایش مبالغ خانه و ویجت فعال شد."
                            else -> "مبالغ خانه و ویجت پنهان شدند."
                        }
                        settingsResult=result
                        input=""
                        answerSpeaker.speak(result)
                    } catch (cancelled:CancellationException) { throw cancelled }
                      catch (_:Exception) { settingsResult="تغییر نمایش مبالغ انجام نشد؛ دوباره تلاش کنید." }
                }
            } else settingsCommand=command
            else->settingsCommand=command
        }
        return true
    }

    if(resultDialogOpen) resultDialog?.let { content ->
        VoiceResultDialog(content, speechNotice) { resultDialogOpen=false }
    }

    fun handleVoiceQuery(spoken:Boolean):Boolean {
        val query=VoiceQueryParser.parse(input) ?: return false
        if(query == VoiceQuery.Help) { showVoiceGuide=true; return true }
        if(queryLoading) return true
        val commandText=input
        val usesDialog=query==VoiceQuery.Gold18 || query==VoiceQuery.AccountBalance || query==VoiceQuery.AccountMonthly
        val title=when(query){VoiceQuery.Gold18->"نرخ طلا";VoiceQuery.AccountBalance->"موجودی حساب";VoiceQuery.AccountMonthly->"گزارش این ماه";else->"پاسخ فرمان"}
        if(usesDialog) { resultDialog=VoiceResultContent(title,loading=true);resultDialogOpen=true }
        autoRegisterPending=false
        queryLoading=true; voiceAnswer=null; speechNotice=null
        scope.launch {
            var dialogContent:VoiceResultContent?=null
            val result = try {
                when(query) {
                    VoiceQuery.Gold18 -> {
                        val codes=listOf("GOLD18","GOLD24","MESGHAL","MELTED")
                        val rates=coroutineScope { codes.associateWith { code -> async { GoldPriceService.voiceMarketRial(code) } }.mapValues { it.value.await() } }
                        val rows=listOf(
                            VoiceResultRow("طلای ۱۸ عیار",rates["GOLD18"]?.let{Money.format(it,settings.moneyUnit)}?:"دریافت نشد","هر گرم",true),
                            VoiceResultRow("طلای ۲۴ عیار",rates["GOLD24"]?.let{Money.format(it,settings.moneyUnit)}?:"دریافت نشد","هر گرم"),
                            VoiceResultRow("مثقال طلا",rates["MESGHAL"]?.let{Money.format(it,settings.moneyUnit)}?:"دریافت نشد","هر مثقال"),
                            VoiceResultRow("آبشده نقدی",rates["MELTED"]?.let{Money.format(it,settings.moneyUnit)}?:"دریافت نشد","هر مثقال")
                        )
                        val fetchedAt=PersianDate.formatDateTime(System.currentTimeMillis())
                        dialogContent=VoiceResultContent(title, rows=rows, footnote="منبع: TGJU؛ زمان تلاش برای دریافت: $fetchedAt. نرخ ناموجود حدس زده نمی‌شود؛ زمان آخرین معامله بازار ممکن است متفاوت باشد.")
                        val phrase=Digits.normalizeForMatch(commandText)
                        val (selectedCode,selectedLabel,selectedUnit)=when {
                            "24" in phrase || "بیست و چهار" in phrase -> Triple("GOLD24","طلای ۲۴ عیار","گرم")
                            "ابشده" in phrase || "اب شده" in phrase -> Triple("MELTED","آبشده نقدی","مثقال")
                            "مثقال" in phrase -> Triple("MESGHAL","مثقال طلا","مثقال")
                            else -> Triple("GOLD18","طلای ۱۸ عیار","گرم")
                        }
                        rates[selectedCode]?.let { "قیمت هر $selectedUnit $selectedLabel از TGJU: ${Money.format(it,settings.moneyUnit)}." }
                            ?: "نرخ $selectedLabel دریافت نشد؛ اتصال اینترنت یا منبع نرخ را بررسی کنید."
                    }
                    VoiceQuery.VehicleFines -> {
                        val dao=viewModel.repo.db.civicDao()
                        when(val fine=VoiceFineQuery.summarize(commandText,dao.allVehiclesOnce(),dao.allMessagesOnce())) {
                            VoiceFineResult.NoVehicle -> "وسیله نقلیه مطابق فرمان پیدا نشد؛ ابتدا خودرو را ثبت یا نام آن را مشخص کنید."
                            is VoiceFineResult.Ambiguous -> "چند خودرو پیدا شد؛ لطفاً نام یا پلاک را دقیق‌تر بگویید: " + fine.vehicles.joinToString("، "){it.title+" ("+it.plate+")"}
                            is VoiceFineResult.Summary -> if(fine.messageCount==0) "برای ${fine.vehicle.title} پیامک جریمه ثبت‌شده‌ای پیدا نشد؛ این استعلام رسمی خلافی نیست."
                            else {
                                val amountText=when {
                                    fine.knownAmountRial==null -> "جمع مبالغ قابل محاسبه نیست."
                                    fine.missingAmounts==fine.messageCount -> "مبلغ هیچ‌یک از پیامک‌ها قابل‌خواندن نیست."
                                    else -> "جمع مبالغ قابل‌خواندن: ${Money.format(fine.knownAmountRial,settings.moneyUnit)}."
                                }
                                "برای ${fine.vehicle.title}، ${Digits.toPersian(fine.messageCount.toString())} پیامک جریمه ثبت شده است. $amountText" +
                                    (if(fine.missingAmounts>0) " مبلغ ${Digits.toPersian(fine.missingAmounts.toString())} پیامک نامشخص است." else "") +
                                    " این مجموع پیامک‌هاست، نه استعلام رسمی خلافی یا مبلغ پرداخت‌نشده."
                            }
                        }
                    }
                    VoiceQuery.AccountBalance, VoiceQuery.AccountMonthly -> {
                        val message = if(!settings.amountsVisible) "نمایش مبالغ خاموش است؛ ابتدا نمایش مبالغ را روشن کنید."
                        else when(val match=VoiceAccountQuery.resolve(commandText, activeAccounts)) {
                            VoiceAccountMatch.NotFound -> "حساب مطابق فرمان پیدا نشد؛ نام حساب را دقیق‌تر بگویید."
                            is VoiceAccountMatch.Ambiguous -> "چند حساب پیدا شد؛ نام دقیق‌تر را بگویید: " + match.accounts.joinToString("، "){it.title}
                            is VoiceAccountMatch.Selected -> {
                                val account=match.account
                                if(query==VoiceQuery.AccountBalance) {
                                    val estimate=ir.kharjyar.app.core.balance.AccountBalance.estimate(account,transactions)
                                    val value=estimate.rial?.let{Money.format(it,settings.moneyUnit)}?:"نامشخص"
                                    val detail=estimate.sourceLabel()
                                    dialogContent=VoiceResultContent(title, message=account.title, rows=listOf(VoiceResultRow("مانده برآوردی",value,detail,true)),
                                        footnote="مانده برآوردی برنامه است، نه استعلام آنلاین بانک.")
                                    if(estimate.rial==null) "مبنای محاسبه مانده ${account.title} ثبت نشده است."
                                    else "مانده برآوردی ${account.title}: $value؛ $detail."
                                } else {
                                    val (from,to)=viewModel.repo.currentPersianMonthRange()
                                    val totals=VoiceAccountQuery.monthly(transactions,account.id,from,to)
                                    val today=PersianDate.today()
                                    val month="${today.monthName()} ${Digits.toPersian(today.year.toString())}"
                                    val income=Money.format(totals.incomeRial,settings.moneyUnit)
                                    val expense=Money.format(totals.expenseRial,settings.moneyUnit)
                                    dialogContent=VoiceResultContent(title,message="${account.title} • $month",
                                        rows=listOf(VoiceResultRow("درآمد قطعی",income),VoiceResultRow("هزینه قطعی",expense)),
                                        footnote="فقط تراکنش‌های قطعی درآمد و هزینه؛ انتقال بین حساب‌ها، موارد خنثی و پیش‌نویس‌ها حساب نشده‌اند." +
                                            (if(totals.pendingCount>0) " ${Digits.toPersian(totals.pendingCount.toString())} تراکنش در انتظار بررسی است." else ""))
                                    "در ${month}، درآمد قطعی ${account.title} $income و هزینه قطعی $expense بوده است. انتقال‌ها و پیش‌نویس‌ها محاسبه نشده‌اند."
                                }
                            }
                        }
                        if(dialogContent==null) dialogContent=VoiceResultContent(title,message=message)
                        message
                    }
                    VoiceQuery.Help -> ""
                }
            } catch (e:CancellationException) { throw e }
              catch (_:Exception) { "دریافت پاسخ انجام نشد؛ دوباره تلاش کنید." }
            if(usesDialog) resultDialog=dialogContent?:VoiceResultContent(title,message=result)
            else voiceAnswer=result
            queryLoading=false
            if(spoken) answerSpeaker.speak(result)
        }
        return true
    }

    fun queueFeatureDraft(draft: AppViewModel.PendingFeatureCommand, route: String) {
        if (draft.action in setOf("check_issued", "check_received", "asset_record", "vehicle_record", "installment_payment", "civic_record")) {
            draftReview = FinancialDraftReview.Feature(draft, route, input)
        } else {
            viewModel.prepareFeatureCommand(draft); nav.navigate(route)
        }
    }
    fun queueObligationDraft(draft: AppViewModel.PendingObligationDraft, route: String) {
        draftReview = FinancialDraftReview.Obligation(draft, route, input)
    }
    val offlineCommands = remember { ir.kharjyar.commands.PersianCommandEngine() }
    fun handleNavigation(): Boolean {
        val choices = AppCommandRouter.navigationOptions(input)
        if (choices.isEmpty()) return false
        if (choices.size == 1) nav.navigate(choices.single()) else navigationChoices = choices
        return true
    }
    // Dispatch to existing settings and supported draft flows; never commit financial data here.
    fun handleOfflineCatalog(spoken: Boolean): Boolean {
        val result = offlineCommands.interpret(input)
        if (result is ir.kharjyar.commands.CommandResult.Ambiguous) {
            voiceError = "فرمان چند معنی دارد؛ لطفاً دقیق‌تر بگویید."
            return true
        }
        val intent = (result as? ir.kharjyar.commands.CommandResult.Matched)?.intent ?: return false
        if (intent.kind == ir.kharjyar.commands.CommandKind.NAVIGATION) {
            intent.destination?.let { nav.navigate(it); return true }
        }
        val setting = when (intent.id) {
            "font.increase" -> ir.kharjyar.app.core.nlp.SettingsCommand.Font(delta = 10)
            "font.decrease" -> ir.kharjyar.app.core.nlp.SettingsCommand.Font(delta = -10)
            "font.reset" -> ir.kharjyar.app.core.nlp.SettingsCommand.Font(exact = 100)
            "theme.dark" -> ir.kharjyar.app.core.nlp.SettingsCommand.Brightness(ir.kharjyar.app.data.prefs.ThemeMode.DARK)
            "theme.light" -> ir.kharjyar.app.core.nlp.SettingsCommand.Brightness(ir.kharjyar.app.data.prefs.ThemeMode.LIGHT)
            "money.toman" -> ir.kharjyar.app.core.nlp.SettingsCommand.Currency(ir.kharjyar.app.core.money.MoneyUnit.TOMAN)
            "money.rial" -> ir.kharjyar.app.core.nlp.SettingsCommand.Currency(ir.kharjyar.app.core.money.MoneyUnit.RIAL)
            else -> null
        }
        if (setting != null) { handleSettingsCommand(setting, false); return true }
        val obligationAction = when (intent.id) {
            "loan.borrowed" -> "loan_borrowed"
            "loan.lent" -> "loan_lent"
            "debt.receivable" -> "debt_receivable"
            "debt.payable" -> "debt_payable"
            else -> null
        }
        if (obligationAction != null) {
            val obligation = TransactionParser.parse(input, activeAccounts.map { ParserAccount(it.id,it.title,it.bankName) }, categories.map { ParserCategory(it.id,it.name) }, settings.moneyUnit)
            val amount = obligation.amountRial
            if (amount == null || amount <= 0) { voiceError = "برای ثبت پیش‌نویس، مبلغ را مشخص کنید."; return true }
            queueObligationDraft(AppViewModel.PendingObligationDraft(obligationAction, amount, "", input, input), if (obligationAction.startsWith("loan_")) "loans" else "debts")
            return true
        }
        val draftAction = when (intent.id) {
            "installment.payment" -> "installment_payment"
            "check.issued" -> "check_issued"
            "check.received" -> "check_received"
            "asset.create" -> "asset_record"
            "vehicle.create" -> "vehicle_record"
            "reminder.create" -> "reminder_create"
            "note.create" -> "note_create"
            "bill.create", "fine.create" -> "civic_record"
            else -> null
        }
        val destination = intent.destination
        if (draftAction != null && destination != null) {
            val featureParsed = TransactionParser.parse(input, activeAccounts.map { ParserAccount(it.id,it.title,it.bankName) }, categories.map { ParserCategory(it.id,it.name) }, settings.moneyUnit)
            queueFeatureDraft(AppViewModel.PendingFeatureCommand(draftAction, featureParsed.amountRial, input, input, accountHint = input, quantity = AssetCommandTaxonomy.quantity(input), occurredAt = featureParsed.takeIf { it.dateExplicit }?.let { p -> PersianDate.toMillis(p.date,p.hour,p.minute) }), destination)
            return true
        }
        if (intent.kind == ir.kharjyar.commands.CommandKind.EDIT || intent.kind == ir.kharjyar.commands.CommandKind.DELETE) {
            voiceError = "برای ویرایش یا حذف، ابتدا مورد دقیق را در بخش مربوط انتخاب و تأیید کنید."
            return true
        }
        return false
    }

    fun analyze(spoken:Boolean=false) {
        parsed = null; showAccountPicker = false; showTransactionReview = false; saved = false; aiError = null
        autoRegisterPending = false
        voiceError = null
        if (input.length > 2000) { voiceError = "متن فرمان طولانی است؛ لطفاً کوتاه‌تر بگویید."; return }
        // نتیجه بلافاصله دیده شود، نه اینکه پشت صفحه‌کلید بماند
        keyboard?.hide()
        focusManager.clearFocus(force = true)
        if (offlineCommands.hasHypotheticalContext(input)) {
            autoRegisterPending = false
            voiceError = "جملهٔ فرضی اجرا نشد؛ لطفاً دستور موردنظر را روشن بیان کنید."
            return
        }
        if (offlineCommands.isExplicitlyNegated(input)) {
            val privacy = SettingsCommandParser.parse(input)
            if (privacy !is SettingsCommand.AmountsVisibility || privacy.visible || !offlineCommands.isOnlyPrivacyHideNegation(input)) {
                autoRegisterPending = false
                voiceError = "فرمان منفی اجرا نشد؛ لطفاً درخواست را واضح‌تر بیان کنید."
                return
            }
        }
        if (!offlineCommands.hasQuestionContext(input) && handleNavigation()) return
        if (offlineCommands.interpret(input) is ir.kharjyar.commands.CommandResult.Ambiguous) {
            autoRegisterPending = false
            voiceError = "فرمان چند معنی دارد؛ لطفاً دقیق‌تر بگویید."
            return
        }
        if(handleVoiceQuery(spoken)) return
        if (offlineCommands.hasQuestionContext(input)) {
            autoRegisterPending = false
            voiceError = "پرسش اجرا نشد؛ برای انجام کار، دستور را واضح بیان کنید."
            return
        }
        SettingsCommandParser.parse(input)?.let { handleSettingsCommand(it,false);return }
        AppCommandRouter.obligationAction(input)?.let { action ->
            val obligation = TransactionParser.parse(
                text=input,
                accounts=activeAccounts.map { ParserAccount(it.id,it.title,it.bankName) },
                categories=categories.map { ParserCategory(it.id,it.name) },
                defaultUnit=settings.moneyUnit
            )
            obligation.amountRial?.let { amount ->
                queueObligationDraft(AppViewModel.PendingObligationDraft(action,amount,"",input,input), if(action.startsWith("loan_"))"loans" else "debts")
                return
            }
        }
        AppCommandRouter.featureAction(input)?.let { (action,route) ->
            val featureParsed=TransactionParser.parse(input,activeAccounts.map{ParserAccount(it.id,it.title,it.bankName)},categories.map{ParserCategory(it.id,it.name)},settings.moneyUnit)
            queueFeatureDraft(AppViewModel.PendingFeatureCommand(action,featureParsed.amountRial,input,input,accountHint=input,quantity=AssetCommandTaxonomy.quantity(input),occurredAt=featureParsed.takeIf{it.dateExplicit}?.let{p->PersianDate.toMillis(p.date,p.hour,p.minute)}), route)
            return
        }
        AppCommandRouter.route(input)?.let { route -> nav.navigate(route); return }
        if (handleOfflineCatalog(spoken)) return
        val result = TransactionParser.parse(
            text = input,
            accounts = activeAccounts.map { ParserAccount(it.id, it.title, it.bankName) },
            categories = categories.map { ParserCategory(it.id, it.name) },
            defaultUnit = settings.moneyUnit
        )
        if (commandFromHome && result.amountRial == null && result.warnings.any { it.contains("نوع تراکنش مشخص نبود") }) {
            commandFromHome = false
            voiceError = "فرمان شناخته نشد؛ دوباره واضح‌تر بگویید."
            return
        }
        commandFromHome = false
        parsed = result
        parsedOriginal = input
        if (!spoken || !startFollowUp(result)) showTransactionReview = true
        showAccountPicker = !spoken && result.accountId == null && activeAccounts.isNotEmpty()
        saved = false
    }

    fun analyzeWithAi(spoken:Boolean=false) {
        // Discard stale drafts before the optional auto-registration flag can observe them.
        parsed = null; showAccountPicker = false; showTransactionReview = false; saved = false; aiError = null
        voiceError = null
        if (input.length > 2000) { autoRegisterPending = false; voiceError = "متن فرمان طولانی است؛ لطفاً کوتاه‌تر بگویید."; return }
        keyboard?.hide(); focusManager.clearFocus(force = true)
        if (offlineCommands.hasHypotheticalContext(input)) {
            autoRegisterPending = false
            voiceError = "جملهٔ فرضی اجرا نشد؛ لطفاً دستور موردنظر را روشن بیان کنید."
            return
        }
        if (offlineCommands.isExplicitlyNegated(input)) {
            val privacy = SettingsCommandParser.parse(input)
            if (privacy !is SettingsCommand.AmountsVisibility || privacy.visible || !offlineCommands.isOnlyPrivacyHideNegation(input)) {
                autoRegisterPending = false
                voiceError = "فرمان منفی اجرا نشد؛ لطفاً درخواست را واضح‌تر بیان کنید."
                return
            }
        }
        if (!offlineCommands.hasQuestionContext(input) && handleNavigation()) return
        if (offlineCommands.interpret(input) is ir.kharjyar.commands.CommandResult.Ambiguous) {
            autoRegisterPending = false
            voiceError = "فرمان چند معنی دارد؛ لطفاً دقیق‌تر بگویید."
            return
        }
        if(handleVoiceQuery(spoken)) return
        if (offlineCommands.hasQuestionContext(input)) {
            autoRegisterPending = false
            voiceError = "پرسش اجرا نشد؛ برای انجام کار، دستور را واضح بیان کنید."
            return
        }
        SettingsCommandParser.parse(input)?.let { autoRegisterPending = false; handleSettingsCommand(it,false);return }
        AppCommandRouter.route(input)?.let { route -> autoRegisterPending = false; nav.navigate(route);return }
        if (handleOfflineCatalog(spoken)) { autoRegisterPending = false; return }
        aiLoading = true; aiError = null; mutationError=null; saved = false; parsed=null
        val requestText = input
        scope.launch {
            ExperimentalPersianAi.interpretCommand(context, input, categories.filterNot { it.archived }.map { it.name })
                .onSuccess { command ->
                    if (input != requestText) { aiError = "متن تغییر کرده است؛ دوباره تشخیص را اجرا کنید."; autoRegisterPending = false; return@onSuccess }
                    // واژه‌های قطعی نوع دارایی بر تصمیم مدل اولویت دارند تا خانه/زمین به ملک
                    // و هر نوع وسیله نقلیه به بخش مستقل خودروها هدایت شود.
                    val deterministicFeature=AppCommandRouter.featureAction(input)
                    val resolvedAction=deterministicFeature?.first?:command.action
                    val resolvedRoute=deterministicFeature?.second?:command.route
                    if(command.action=="record_delete"||command.action=="record_edit") {
                        val target=SmartRecordMutationResolver.resolve(command.entityType,input,command.amountRial,command.quantity,command.accountHint,command.title,command.party,transactions,activeAccounts,loans,debts,debtPeople,assets)
                        if(target==null) mutationError="مورد یکتایی با این مشخصات پیدا نشد؛ نام، مبلغ، حساب یا تاریخ را دقیق‌تر بگویید."
                        else { mutationTarget=target;mutationAction=command.action;mutationError=null }
                        aiLoading=false
                        return@onSuccess
                    }
                    if (command.action in setOf("loan_borrowed","loan_lent","debt_receivable","debt_payable") && command.amountRial != null && command.route != null) {
                        queueObligationDraft(
                            AppViewModel.PendingObligationDraft(command.action,command.amountRial,command.party,command.accountHint,command.title), command.route
                        )
                        aiLoading=false
                        return@onSuccess
                    }
                    if (resolvedAction in setOf("asset_record","reminder_create","check_issued","check_received","note_create","vehicle_record","installment_payment","civic_record") && resolvedRoute != null) {
                        val specializedDate=TransactionParser.parse(input,activeAccounts.map{ParserAccount(it.id,it.title,it.bankName)},categories.map{ParserCategory(it.id,it.name)},settings.moneyUnit)
                        queueFeatureDraft(
                            AppViewModel.PendingFeatureCommand(
                                resolvedAction,command.amountRial,command.title,input,command.party,command.accountHint,command.quantity?:AssetCommandTaxonomy.quantity(input),
                                command.dueDate,command.sayadId,command.serialNumber,command.bankName,command.nationalId,command.chequeAccountNumber,command.chequeIban,
                                specializedDate.takeIf{it.dateExplicit}?.let{p->PersianDate.toMillis(p.date,p.hour,p.minute)}
                            ), resolvedRoute
                        )
                        aiLoading=false
                        return@onSuccess
                    }
                    if (command.action == "navigate" && command.route != null) {
                        nav.navigate(command.route)
                        aiLoading=false
                        return@onSuccess
                    }
                    val draft = command.transaction ?: return@onSuccess
                    val local = TransactionParser.parse(
                        text=input,
                        accounts=activeAccounts.map { ParserAccount(it.id,it.title,it.bankName) },
                        categories=categories.map { ParserCategory(it.id,it.name) },
                        defaultUnit=settings.moneyUnit
                    )
                    val target = Digits.normalizeForMatch(draft.category)
                    val category = categories.firstOrNull { Digits.normalizeForMatch(it.name) == target }
                    val completed = local.copy(
                        // Keep locally verified financial slots; the online draft is not evidence
                        // that an omitted amount or direction was actually spoken.
                        categoryId=category?.id ?: local.categoryId,
                        categoryName=category?.name ?: local.categoryName,
                        description=local.description.ifBlank { draft.description }
                    )
                    parsed=completed
                    parsedOriginal = requestText
                    if (!spoken || !startFollowUp(completed)) showTransactionReview = true
                    autoRegisterPending = false
                    showAccountPicker=!spoken && completed.accountId==null&&activeAccounts.isNotEmpty()
                }.onFailure { aiError=it.message ?: "فرمان توسط سرویس هوش مصنوعی تشخیص داده نشد.";autoRegisterPending=false }
            aiLoading=false
        }
    }

    fun persistCompletedTransaction(p:ParsedTransaction) {
        if (savingTransaction || !transactionReady(p)) return
        val accId=p.accountId?:return
        val amount=p.amountRial?.takeIf { it > 0 }?:return
        savingTransaction = true
        scope.launch {
          try {
            val sourceAccount=accounts.firstOrNull{it.id==accId}
            if (sourceAccount == null || sourceAccount.archived) { aiError="حساب انتخاب‌شده در دسترس نیست؛ دوباره انتخاب کنید."; return@launch }
            if (p.nature != ir.kharjyar.app.data.db.TxNature.TRANSFER && categories.none { it.id == p.categoryId && !it.archived }) { aiError="دسته‌بندی انتخاب‌شده در دسترس نیست؛ دوباره انتخاب کنید."; return@launch }
            if (p.transferToOwn && accounts.none { it.id == p.targetAccountId && !it.archived }) { aiError="حساب مقصد در دسترس نیست؛ دوباره انتخاب کنید."; return@launch }
            val isWithdrawal=p.direction==TxDirection.WITHDRAW||p.nature==ir.kharjyar.app.data.db.TxNature.TRANSFER
            val available=sourceAccount?.let{ir.kharjyar.app.core.balance.AccountBalance.estimate(it,transactions).rial}
            if(isWithdrawal&&available!=null&&amount>available){
                aiError="مانده حساب «${sourceAccount.title}» کمتر از مبلغ برداشت است؛ مانده فعلی ${Money.format(available,settings.moneyUnit)} است"
                autoRegisterPending=false
                return@launch
            }
            val occurredAt=PersianDate.toMillis(p.date,p.hour,p.minute)
            if(p.nature==ir.kharjyar.app.data.db.TxNature.TRANSFER&&p.transferToOwn&&p.targetAccountId!=null) {
                viewModel.repo.addInternalTransfer(accId,p.targetAccountId,amount,p.description,occurredAt)
            } else {
                viewModel.repo.addManualTransaction(accId,amount,p.direction,p.nature,if(p.nature==ir.kharjyar.app.data.db.TxNature.TRANSFER)null else p.categoryId,p.description,occurredAt,if(p.nature==ir.kharjyar.app.data.db.TxNature.TRANSFER)"حساب شخص دیگر" else p.counterparty)
            }
            saved=true;input="";parsed=null;autoRegisterPending=false
          } catch (e: CancellationException) { throw e }
            catch (_: Exception) { aiError="ثبت انجام نشد؛ اطلاعات را بررسی و دوباره تلاش کنید." }
            finally { savingTransaction = false }
        }
    }

    LaunchedEffect(analyzeSpokenCommand) {
        if (analyzeSpokenCommand) {
            analyzeSpokenCommand = false
            // وقتی دستیار آنلاین عمداً فعال شده و کلید سرویس منتخب وجود دارد،
            // متن حاصل از گفتار مستقیماً برای تبدیل به فرمان ساختاریافته فرستاده می‌شود.
            // در حالت خاموش، همان موتور محلی و آفلاین اجرا می‌شود.
            if (settings.experimentalAiEnabled && ExperimentalPersianAi.hasToken(context)) {
                analyzeWithAi(spoken=true)
            } else {
                analyze(spoken=true)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // هدر کوتاه و تصویری؛ جزئیات فنی از مسیر اصلی کاربر حذف شده‌اند.
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(skin.accent, skin.accent.copy(alpha=.62f))))
                .padding(20.dp)
        ) {
            Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Color.White.copy(alpha=.18f)),contentAlignment=Alignment.Center) {
                        Icon(Icons.Filled.AutoAwesome,null,tint=androidx.compose.ui.graphics.Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("مرکز فرمان هوشمند",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,color=androidx.compose.ui.graphics.Color.White)
                        Text("بگویید چه کاری برایتان انجام دهم",style=MaterialTheme.typography.bodyMedium,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.86f))
                    }
                }
            }
        }

        SkinCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.SpaceBetween, verticalAlignment=Alignment.CenterVertically) {
                    Text("فرمان شما",style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.Bold,color=skin.onBackdrop)
                    Box {
                        Box(Modifier.size(48.dp).clip(CircleShape).background(skin.accent.copy(alpha=.12f))
                            .combinedClickable(role=Role.Button, onClickLabel="باز کردن راهنمای فرمان های صوتی",
                                onLongClickLabel="نمایش راهنمای دکمه", onClick={showVoiceTooltip=false;showVoiceGuide=true},
                                onLongClick={showVoiceTooltip=true}), contentAlignment=Alignment.Center) {
                            Icon(Icons.Filled.HelpOutline,contentDescription="راهنمای فرمان های صوتی",tint=skin.accent,modifier=Modifier.size(24.dp))
                        }
                        if (showVoiceTooltip) {
                            val offset = with(LocalDensity.current) { 52.dp.roundToPx() }
                            Popup(alignment=Alignment.TopEnd, offset=IntOffset(0, offset), onDismissRequest={showVoiceTooltip=false}) {
                                Surface(shape=RoundedCornerShape(10.dp), color=MaterialTheme.colorScheme.inverseSurface, shadowElevation=6.dp) {
                                    Text("راهنمای فرمان های صوتی",modifier=Modifier.padding(horizontal=12.dp,vertical=8.dp),
                                        color=MaterialTheme.colorScheme.inverseOnSurface,style=MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value=input,
                    onValueChange={ value ->
                        if (value != input) { parsed=null; showAccountPicker=false; showTransactionReview=false; draftReview=null }
                        input=value; saved=false
                    },
                    placeholder={Text("مثلاً: ۱۰ گرم طلا به قیمت ۵۰ میلیون خریدم")},
                    modifier=Modifier.fillMaxWidth(),minLines=3
                )
                Text("موتور پیش‌فرض تشخیص گفتار", style=MaterialTheme.typography.titleSmall, color=skin.onBackdrop)
                Column(Modifier.fillMaxWidth().selectableGroup()) {
                    listOf(VoiceEngine.VOSK to "Vosk آفلاین", VoiceEngine.SYSTEM to "موتور گوشی").forEach { (engine, label) ->
                        Row(Modifier.fillMaxWidth().selectable(selected=selectedVoiceEngine == engine,
                            enabled=selectedVoiceEngine != null && !voiceEngineSaving, role=Role.RadioButton,
                            onClick={selectVoiceEngine(engine)}), verticalAlignment=Alignment.CenterVertically) {
                            RadioButton(selected=selectedVoiceEngine == engine, onClick=null,
                                enabled=selectedVoiceEngine != null && !voiceEngineSaving)
                            Spacer(Modifier.width(6.dp))
                            Text(label, color=skin.onBackdrop, style=MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Text("تیک کنار هر نام، موتور فعال را مشخص می‌کند. موتور گوشی ممکن است به اینترنت نیاز داشته باشد.",
                    style=MaterialTheme.typography.labelSmall,color=skin.onBackdrop.copy(alpha=.68f))
                PulsingVoiceButton(enabled=selectedVoiceEngine != null && !voiceEngineSaving) { startVoice() }
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(skin.incomeColor))
                    Spacer(Modifier.width(6.dp))
                    Text("برای گفتن فرمان، میکروفون را لمس کنید",style=MaterialTheme.typography.labelSmall,color=skin.onBackdrop.copy(alpha=.62f))
                }
                voiceError?.let{Text(it,style=MaterialTheme.typography.bodySmall,color=skin.expenseColor)}
            }
        }

        // فقط یک تصمیم اصلی در هر ردیف: تحلیل هوشمند، سپس گزینه‌های جایگزین.
        Button(
            onClick={analyzeWithAi()},
            enabled=settings.experimentalAiEnabled&&ExperimentalPersianAi.hasToken(context)&&input.isNotBlank()&&!aiLoading,
            modifier=Modifier.fillMaxWidth().height(52.dp),
            shape=RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Filled.AutoAwesome,null,Modifier.size(19.dp));Spacer(Modifier.width(8.dp))
            Text(if(aiLoading)"در حال بررسی فرمان…" else "تشخیص هوش مصنوعی",fontWeight=FontWeight.Bold)
        }
        if(!settings.experimentalAiEnabled||!ExperimentalPersianAi.hasToken(context)) {
            Text("برای تشخیص هوش مصنوعی، سرویس را از تنظیمات هوش مصنوعی فعال کنید.",style=MaterialTheme.typography.labelSmall,color=skin.onBackdrop.copy(alpha=.62f))
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            OutlinedButton({analyze()},enabled=input.isNotBlank()&&!aiLoading,modifier=Modifier.weight(1f),shape=RoundedCornerShape(14.dp)) { Text("تشخیص محلی ( آفلاین )") }
            OutlinedButton({nav.navigate("smsPaste")},modifier=Modifier.weight(1f),shape=RoundedCornerShape(14.dp)) { Text("تحلیل پیامک بانکی") }
        }
        Button(onClick={showTransactionReview=true},
            enabled=parsed != null && parsedOriginal == input && !savingTransaction && !aiLoading,
            modifier=Modifier.fillMaxWidth().height(52.dp), shape=RoundedCornerShape(14.dp)) {
            Icon(Icons.Filled.Check,null,Modifier.size(18.dp)); Spacer(Modifier.width(7.dp)); Text("تأیید و ثبت فرمان")
        }
        if(queryLoading) Text("در حال دریافت پاسخ…",style=MaterialTheme.typography.bodyMedium,color=skin.accent)
        voiceAnswer?.let{Text(it,color=skin.onBackdrop,style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.Medium)}
        speechNotice?.let{Text(it,color=skin.onBackdrop,style=MaterialTheme.typography.bodySmall)}
        aiError?.let{Text(it,color=skin.expenseColor,style=MaterialTheme.typography.bodySmall)}
        mutationError?.let{Text(it,color=skin.expenseColor,style=MaterialTheme.typography.bodySmall)}
        settingsResult?.let{Text(it,color=skin.incomeColor,style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.Bold)}


        followUpPrompt?.let {
            Text(it, style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { followUpField = null; followUpPrompt = null; showVoice = false }) { Text("انصراف از پرسش صوتی") }
        }
        if(input.isBlank()&&parsed==null) {
            Text("برای شروع، یکی از نمونه‌ها را انتخاب کنید",style=MaterialTheme.typography.labelMedium,color=skin.onBackdrop.copy(alpha=.68f))
            listOf(
                "امروز ۲۵۰ هزار تومن کیک از سوپرمارکت با حساب بانک ملی خریدم",
                "۱۰ گرم طلا به قیمت ۵۰ میلیون خریدم"
            ).forEach { sample ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(skin.accent.copy(alpha=.08f))
                    .clickable{input=sample}.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome,null,tint=skin.accent,modifier=Modifier.size(17.dp));Spacer(Modifier.width(8.dp))
                    Text(sample,style=MaterialTheme.typography.bodySmall,color=skin.onBackdrop)
                }
            }
        }

        // ---------- نتیجه ----------
        parsed?.let { p ->
            val hasMissing = p.amountRial==null || p.accountId==null || (!p.dateExplicit && !p.dateAssumedToday) ||
                (p.nature!=ir.kharjyar.app.data.db.TxNature.TRANSFER && p.categoryId==null) ||
                p.warnings.any{it.contains("نوع تراکنش")}
            if(hasMissing) Text("برای تکمیل ثبت به چند پاسخ نیاز دارم",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=skin.accent)
            if (p.amountRial == null) {
                Text("مبلغ تراکنش چقدر بود؟",style=MaterialTheme.typography.titleSmall)
                OutlinedTextField(missingAmountInput,{missingAmountInput=it},Modifier.fillMaxWidth(),label={Text("مبلغ با واحد ${if(settings.moneyUnit==ir.kharjyar.app.core.money.MoneyUnit.TOMAN)"تومان" else "ریال"}")},singleLine=true)
                OutlinedButton({
                    Money.inputToRial(missingAmountInput,settings.moneyUnit)?.takeIf{it>0}?.let{amount->parsed=p.copy(amountRial=amount,warnings=p.warnings.filterNot{it.contains("مبلغ")});missingAmountInput=""}
                },enabled=(Money.inputToRial(missingAmountInput,settings.moneyUnit)?:0)>0,modifier=Modifier.fillMaxWidth()){Text("ثبت مبلغ در پیش‌نویس")}
            }
            if (p.warnings.any { it.contains("نوع تراکنش مشخص نبود") }) {
                Text("این مبلغ واریز بوده یا برداشت؟",style=MaterialTheme.typography.titleSmall)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({parsed=p.copy(direction=TxDirection.DEPOSIT,nature=ir.kharjyar.app.data.db.TxNature.INCOME,warnings=p.warnings.filterNot{it.contains("نوع تراکنش")})},Modifier.weight(1f)){Text("واریز")}
                    OutlinedButton({parsed=p.copy(direction=TxDirection.WITHDRAW,nature=ir.kharjyar.app.data.db.TxNature.EXPENSE,warnings=p.warnings.filterNot{it.contains("نوع تراکنش")})},Modifier.weight(1f)){Text("برداشت")}
                }
            }
            if (p.accountId == null) {
                Text(
                    if (p.direction == TxDirection.DEPOSIT) "مبلغ به کدام حساب واریز شده؟" else "از کدام حساب پرداخت کردید؟",
                    style = MaterialTheme.typography.titleSmall,
                    color = skin.accent
                )
                OutlinedButton(
                    onClick={showAccountPicker=true},
                    enabled=activeAccounts.isNotEmpty(),
                    modifier=Modifier.fillMaxWidth()
                ){Text(if(activeAccounts.isEmpty())"ابتدا یک حساب بسازید" else "انتخاب حساب از فهرست") }
            }
            if (p.nature == ir.kharjyar.app.data.db.TxNature.TRANSFER) {
                Text("مقصد انتقال را مشخص کنید", style = MaterialTheme.typography.titleSmall, color = skin.accent)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(onClick = { parsed = p.copy(transferToOwn = true, warnings = p.warnings.filterNot { it.contains("مقصد انتقال مشخص نشد") }) }, modifier = Modifier.weight(1f)) { Text("حساب خودم") }
                    OutlinedButton(onClick = { parsed = p.copy(transferToOwn = false, targetAccountId = null, targetAccountTitle = null, warnings = p.warnings.filterNot { it.contains("مقصد انتقال مشخص نشد") }) }, modifier = Modifier.weight(1f)) { Text("حساب شخص دیگر") }
                }
            }
            if (p.nature == ir.kharjyar.app.data.db.TxNature.TRANSFER && p.transferToOwn) {
                Text("حساب مقابل: ${p.targetAccountTitle ?: "انتخاب نشده"}", style = MaterialTheme.typography.titleSmall, color = skin.accent)
                OutlinedButton(onClick = { showTargetAccountPicker = true }, enabled = activeAccounts.any { it.id != p.accountId }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (p.targetAccountId == null) "انتخاب حساب مقابل" else "تغییر حساب مقابل")
                }
            }
            if (p.nature != ir.kharjyar.app.data.db.TxNature.TRANSFER && p.categoryId == null) {
                Text("این تراکنش مربوط به کدام دسته‌بندی است؟",style=MaterialTheme.typography.titleSmall,color=skin.accent)
                ComboBox("دسته‌بندی",ir.kharjyar.app.core.category.categoriesByUsage(categories.filterNot{it.archived},transactions),null,{category->parsed=p.copy(categoryId=category.id,categoryName=category.name,warnings=p.warnings.filterNot{it.contains("دسته")})},labelOf={it.name})
            }
            if (!p.dateExplicit && !p.dateAssumedToday) {
                Text("تراکنش در چه تاریخی انجام شد؟",style=MaterialTheme.typography.titleSmall,color=skin.accent)
                PersianDateField(p.date,{date->parsed=p.copy(date=date,dateExplicit=true)})
                TextButton({parsed=p.copy(date=PersianDate.today(),dateExplicit=true)}){Text("امروز بود")}
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { parsed = p.copy(amountRial = null) }, modifier = Modifier.weight(1f)) { Text("اصلاح مبلغ") }
                TextButton(onClick = { parsed = p.copy(accountId = null, accountTitle = null); showAccountPicker = true }, modifier = Modifier.weight(1f)) { Text("تغییر حساب") }
                TextButton(onClick = { parsed = p.copy(dateExplicit = false, dateAssumedToday = false) }, modifier = Modifier.weight(1f)) { Text("تغییر تاریخ") }
            }
            if (p.nature != ir.kharjyar.app.data.db.TxNature.TRANSFER) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { parsed = p.copy(categoryId = null, categoryName = null) }, modifier = Modifier.weight(1f)) { Text("تغییر دسته") }
                    TextButton(onClick = { parsed = p.copy(warnings = p.warnings + "نوع تراکنش مشخص نبود") }, modifier = Modifier.weight(1f)) { Text("تغییر نوع") }
                }
            }
            ResultCard(
                parsed = p,
                unit = settings.moneyUnit,
                onEdit = {
                    // انتقال به فرم کامل برای اصلاح دستی
                    nav.navigate("manual")
                }
            )
        }

        if (saved) {
            Text(
                "✓ تراکنش ثبت شد",
                style = MaterialTheme.typography.bodyLarge,
                color = skin.incomeColor,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(90.dp))
    }

    if (navigationChoices.isNotEmpty()) AlertDialog(
        onDismissRequest = { navigationChoices = emptyList() },
        title = { Text("کدام صفحه باز شود؟") },
        text = { Column { navigationChoices.forEach { route ->
            TextButton(onClick = { navigationChoices = emptyList(); nav.navigate(route) }) { Text(AppCommandRouter.routeLabel(route)) }
        } } },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { navigationChoices = emptyList() }) { Text("انصراف") } }
    )

    if (showTransactionReview) parsed?.let { p ->
        val ready = transactionReady(p)
        AlertDialog(
            onDismissRequest = { showTransactionReview = false; autoRegisterPending = false; parsed = null },
            title = { Text("بررسی فرمان مالی") },
            text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("متن تشخیص‌داده‌شده: $parsedOriginal")
                val type = if (p.warnings.any { it.contains("نوع تراکنش") }) "مشخص نشده" else when (p.nature) {
                    ir.kharjyar.app.data.db.TxNature.TRANSFER -> "انتقال وجه"
                    else -> if (p.direction == TxDirection.DEPOSIT) "واریز" else "برداشت"
                }
                Text("نوع: $type", fontWeight = FontWeight.Bold)
                Text("مبلغ: ${p.amountRial?.let { Money.format(it, settings.moneyUnit) } ?: "مشخص نشده"}")
                Text("${if (p.nature == ir.kharjyar.app.data.db.TxNature.TRANSFER) "حساب مبدأ" else "حساب"}: ${p.accountTitle ?: "انتخاب نشده"}")
                activeAccounts.firstOrNull { it.id == p.accountId }?.bankName?.takeIf { it.isNotBlank() }?.let { Text("بانک حساب: $it") }
                if (p.nature == ir.kharjyar.app.data.db.TxNature.TRANSFER) {
                    Text("حساب مقابل: ${if (p.transferToOwn) p.targetAccountTitle ?: "انتخاب نشده" else "حساب شخص دیگر"}")
                    if (p.transferToOwn) activeAccounts.firstOrNull { it.id == p.targetAccountId }?.bankName?.takeIf { it.isNotBlank() }?.let { Text("بانک حساب مقابل: $it") }
                }
                if (p.nature != ir.kharjyar.app.data.db.TxNature.TRANSFER) Text("دسته‌بندی: ${p.categoryName ?: "انتخاب نشده"}")
                else Text("دسته‌بندی خودکار: ${if (p.direction == TxDirection.DEPOSIT) "انتقال از حساب دیگر" else "انتقال به حساب دیگر"}")
                Text("تاریخ: ${if (p.dateExplicit || p.dateAssumedToday) "${p.date.year}/${p.date.month}/${p.date.day}${if (p.dateAssumedToday) " (امروز، پیش‌فرض)" else ""}" else "مشخص نشده"}")
                if (p.description.isNotBlank()) Text("شرح: ${p.description}")
                if (p.counterparty.isNotBlank()) Text("فروشگاه: ${p.counterparty}")
                p.warnings.forEach { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                if (!ready) Text("اطلاعات ناقص است؛ پس از بستن پنجره آن را تکمیل کنید.", style = MaterialTheme.typography.bodySmall)
            } },
            confirmButton = { TextButton(onClick = {
                showTransactionReview = false; autoRegisterPending = false
                if (ready) persistCompletedTransaction(p)
            }, enabled = !savingTransaction) { Text(if (ready) "تأیید و ثبت" else "تکمیل اطلاعات") } },
            dismissButton = { Row {
                TextButton(onClick = { showTransactionReview = false; autoRegisterPending = false }) { Text("اصلاح") }
                TextButton(onClick = { showTransactionReview = false; autoRegisterPending = false; parsed = null }) { Text("انصراف") }
            } }
        )
    }

    draftReview?.let { review ->
        val action = when (review) { is FinancialDraftReview.Feature -> review.draft.action; is FinancialDraftReview.Obligation -> review.draft.action }
        val amount = when (review) { is FinancialDraftReview.Feature -> review.draft.amountRial; is FinancialDraftReview.Obligation -> review.draft.amountRial }
        val details = when (review) { is FinancialDraftReview.Feature -> review.draft.details; is FinancialDraftReview.Obligation -> review.draft.title }
        val party = when (review) { is FinancialDraftReview.Feature -> review.draft.party; is FinancialDraftReview.Obligation -> review.draft.party }
        val original = when (review) { is FinancialDraftReview.Feature -> review.original; is FinancialDraftReview.Obligation -> review.original }
        AlertDialog(onDismissRequest = { draftReview = null; autoRegisterPending = false },
            title = { Text("بررسی فرمان مالی") },
            text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("کار تشخیص‌داده‌شده: ${financialActionLabel(action)}", fontWeight = FontWeight.Bold)
                Text("گفتهٔ شما: $original")
                Text("مبلغ: ${amount?.let { Money.format(it, settings.moneyUnit) } ?: "مشخص نشده"}")
                if (party.isNotBlank()) Text("طرف مقابل: $party")
                if (details.isNotBlank() && details != original) Text("شرح: $details")
                if (review is FinancialDraftReview.Feature) {
                    val d = review.draft
                    if (d.quantity != null) Text("تعداد یا مقدار: ${d.quantity}")
                    if (d.bankName.isNotBlank()) Text("بانک: ${d.bankName}")
                    if (d.dueDate.isNotBlank()) Text("تاریخ سررسید: ${d.dueDate}")
                    if (d.sayadId.isNotBlank()) Text("شناسه صیادی: ${d.sayadId}")
                    if (d.serialNumber.isNotBlank()) Text("شماره چک: ${d.serialNumber}")
                    d.occurredAt?.let { val date = PersianDate.fromMillis(it); Text("تاریخ: ${date.year}/${date.month}/${date.day}") }
                }
                Text("هنوز چیزی ثبت نشده است؛ در مرحلهٔ بعد اطلاعات فرم را بررسی و ثبت کنید.", style = MaterialTheme.typography.bodySmall)
            } },
            confirmButton = { TextButton({
                draftReview = null; autoRegisterPending = false
                when (review) {
                    is FinancialDraftReview.Feature -> { viewModel.prepareFeatureCommand(review.draft); nav.navigate(review.route) }
                    is FinancialDraftReview.Obligation -> { viewModel.prepareObligationDraft(review.draft); nav.navigate(review.route) }
                }
            }) { Text("تأیید و تکمیل فرم") } },
            dismissButton = { TextButton({ draftReview = null; autoRegisterPending = false }) { Text("اصلاح یا انصراف") } })
    }

    mutationTarget?.let { target ->
        val deleting=mutationAction=="record_delete"
        AlertDialog(
            onDismissRequest={mutationTarget=null;mutationAction=null},
            title={Text(if(deleting)"تأیید حذف" else "تأیید ویرایش")},
            text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)){Text(if(deleting)"آیا مورد زیر حذف شود؟" else "آیا فرم ویرایش مورد زیر باز شود؟");Text(target.label,fontWeight=FontWeight.Bold);Text(target.detail,style=MaterialTheme.typography.bodySmall);if(deleting)Text("این عملیات فقط پس از تأیید شما اجرا می‌شود.",color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)}},
            confirmButton={TextButton({
                mutationTarget=null;mutationAction=null
                if(deleting) scope.launch {
                    when(target.type){
                        "transaction"->viewModel.repo.trashTransactions(listOf(target.id))
                        "asset"->{viewModel.repo.db.assetDao().deleteTrades(target.id);viewModel.repo.db.assetDao().delete(target.id)}
                        "debt"->{viewModel.repo.db.debtDao().trashDebt(target.id,System.currentTimeMillis());ir.kharjyar.app.notify.Notifier.cancelDebtReminder(context,target.id)}
                        "loan"->{viewModel.repo.db.loanDao().trash(target.id,System.currentTimeMillis());viewModel.repo.db.loanDao().allInstallmentsOnce().filter{it.loanId==target.id}.forEach{ir.kharjyar.app.notify.Notifier.cancelInstallmentReminder(context,it.id)}}
                    }
                    saved=true;input=""
                } else {
                    when(target.type){
                        "transaction"->nav.navigate("tx/${target.id}")
                        "asset"->{viewModel.prepareRecordEdit("asset",target.id);nav.navigate("assets")}
                        "debt"->{viewModel.prepareRecordEdit("debt",target.id);nav.navigate("debts")}
                        "loan"->{viewModel.prepareRecordEdit("loan",target.id);nav.navigate("loans")}
                    }
                }
            }){Text(if(deleting)"بله، حذف شود" else "بازکردن فرم ویرایش",color=if(deleting)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)}},
            dismissButton={TextButton({mutationTarget=null;mutationAction=null}){Text("انصراف")}}
        )
    }

    if(showVoiceGuide) AlertDialog(
        onDismissRequest={showVoiceGuide=false},title={Text("راهنمای دستورات صوتی")},
        text={Column(Modifier.heightIn(max=420.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text("نمونه‌ها را بگویید یا بنویسید:",fontWeight=FontWeight.Bold)
            Text("• «قیمت طلا امروز چنده؟» — دریافت نرخ ۱۸ و ۲۴ عیار، مثقال و آبشده از منبع آنلاین")
            Text("• «مانده حساب بانک ملی چقدره؟» یا «هزینه و درآمد این ماه حساب ملی چقدره؟»")
            Text("• «جریمه پارس تیوفایو پلاک ۵۶ سین ۶۷۳ ایران ۷۳ چقدره؟» — جمع پیامک‌های ثبت‌شده، نه خلافی رسمی")
            Text("• «قالب برنامه را اقیانوس کن»، «قالب را عوض کن»، «تیره» یا «روشن»")
            Text("• «اعداد را پنهان کن» یا «اعداد را نشان بده» — نمایش مبالغ خانه و ویجت")
            Text("• «گزارش‌ها را باز کن»، «برو حساب‌ها»، «چک‌ها را نشان بده»، «تقویم مالی را باز کن»")
            Text("• صفحات: تراکنش‌ها، دسته‌بندی، بدهی، وام، چک، دارایی، خودرو، یادداشت، یادآوری، پیامک‌ها، خدمات شهروندی، بازار، پشتیبان، تنظیمات، ویجت و جست‌وجو")
            Text("• «امروز ۲۵۰ هزار تومان خوراک خریدم» یا «یک چک دریافت کردم» — بازکردن پیش‌نویس و تکمیل اطلاعات")
            Text("• «دسته‌بندی تفریح را اضافه کن»، «واحد پول را تومان کن» یا «فونت را بزرگ کن»")
            Text("فرمان‌های حذف و تغییر اطلاعات مالی همچنان به بررسی یا تأیید نیاز دارند. تشخیص همه عبارت‌ها و عملیات برنامه تضمین نمی‌شود.",style=MaterialTheme.typography.bodySmall)
        }},
        confirmButton={TextButton({showVoiceGuide=false}){Text("بستن")}}
    )

    settingsCommand?.let { command ->
        val description=when(command){
            is SettingsCommand.Brightness->"حالت نمایش برنامه به ${when(command.mode){ir.kharjyar.app.data.prefs.ThemeMode.DARK->"تیره";ir.kharjyar.app.data.prefs.ThemeMode.LIGHT->"روشن";else->"خودکار مطابق سیستم"}} تغییر کند؟"
            is SettingsCommand.Theme->if(command.random)"یک قالب متفاوت به‌صورت تصادفی انتخاب و اعمال شود؟" else "قالب انتخاب‌شده روی برنامه اعمال شود؟"
            is SettingsCommand.AmountsVisibility->if(command.visible) "نمایش مبالغ خانه و ویجت فعال شود؟" else "مبالغ خانه و ویجت پنهان شوند؟"
            is SettingsCommand.Currency->"واحد نمایش مبلغ‌ها به ${if(command.unit==ir.kharjyar.app.core.money.MoneyUnit.TOMAN)"تومان" else "ریال"} تغییر کند؟"
            is SettingsCommand.Font->"اندازه فونت برنامه ${if(command.exact==100)"به حالت استاندارد برگردد" else if(command.delta>0)"بزرگ‌تر شود" else "کوچک‌تر شود"}؟"
            is SettingsCommand.RenameCategory->"نام دسته‌بندی «${command.oldName}» به «${command.newName}» تغییر کند؟"
            is SettingsCommand.ToggleCategory->"دسته‌بندی «${command.name}» ${if(command.enabled)"فعال" else "غیرفعال"} شود؟"
            is SettingsCommand.DeleteCategory->"دسته‌بندی «${command.name}» حذف شود؟ تراکنش‌ها حذف نمی‌شوند و فقط اتصال دسته از آن‌ها برداشته می‌شود."
            else->"این تغییر اعمال شود؟"
        }
        AlertDialog(onDismissRequest={settingsCommand=null},title={Text("تأیید تغییر تنظیمات")},text={Text(description)},confirmButton={TextButton({
            settingsCommand=null
            scope.launch {
                when(command){
                    is SettingsCommand.Brightness->viewModel.settingsRepo.setThemeMode(command.mode)
                    is SettingsCommand.Theme->{val selected=command.palette?:differentPalette(settings.palette);viewModel.settingsRepo.setPalette(selected)}
                    is SettingsCommand.AmountsVisibility->{if(!viewModel.settingsRepo.setAmountsVisible(command.visible)) settingsResult="تنظیم مبالغ ذخیره شد، اما بروزرسانی ویجت ناموفق بود؛ نمایش ویجت را بررسی کنید."}
                    is SettingsCommand.Currency->viewModel.settingsRepo.setMoneyUnit(command.unit)
                    is SettingsCommand.Font->viewModel.settingsRepo.setAppFontScale(command.exact?:settings.appFontScale.plus(command.delta))
                    is SettingsCommand.RenameCategory->{
                        val target=categories.firstOrNull{Digits.normalizeForMatch(it.name)==Digits.normalizeForMatch(command.oldName)}
                        if(target==null)settingsResult="دسته‌بندی «${command.oldName}» پیدا نشد" else if(categories.any{it.id!=target.id&&Digits.normalizeForMatch(it.name)==Digits.normalizeForMatch(command.newName)})settingsResult="دسته‌بندی «${command.newName}» از قبل وجود دارد" else {viewModel.repo.categoryDao.update(target.copy(name=command.newName));settingsResult="نام دسته‌بندی تغییر کرد"}
                    }
                    is SettingsCommand.ToggleCategory->{val target=categories.firstOrNull{Digits.normalizeForMatch(it.name)==Digits.normalizeForMatch(command.name)};if(target==null)settingsResult="دسته‌بندی «${command.name}» پیدا نشد" else {viewModel.repo.categoryDao.update(target.copy(archived=!command.enabled));settingsResult="وضعیت دسته‌بندی تغییر کرد"}}
                    is SettingsCommand.DeleteCategory->{val target=categories.firstOrNull{Digits.normalizeForMatch(it.name)==Digits.normalizeForMatch(command.name)};if(target==null)settingsResult="دسته‌بندی «${command.name}» پیدا نشد" else {viewModel.repo.categoryDao.detachTransactions(target.id);viewModel.repo.categoryDao.deleteRulesOfCategory(target.id);viewModel.repo.categoryDao.delete(target.id);settingsResult="دسته‌بندی حذف شد"}}
                    else->Unit
                }
                if(settingsResult==null)settingsResult="تنظیم درخواستی با موفقیت اعمال شد";input=""
            }
        }){Text("اعمال تغییر")}},dismissButton={TextButton({settingsCommand=null}){Text("انصراف")}})
    }

    if (showTargetAccountPicker && !showTransactionReview) {
        val current = parsed
        AlertDialog(onDismissRequest = { showTargetAccountPicker = false },
            title = { Text("حساب مقابل را انتخاب کنید") },
            text = { Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                activeAccounts.filter { it.id != current?.accountId }.forEach { account ->
                    OutlinedButton(onClick = {
                        current?.let { parsed = it.copy(targetAccountId = account.id, targetAccountTitle = account.title) }
                        showTargetAccountPicker = false
                    }, modifier = Modifier.fillMaxWidth()) { Text(account.title) }
                }
            } }, confirmButton = {}, dismissButton = { TextButton({ showTargetAccountPicker = false }) { Text("انصراف") } })
    }

    if(showAccountPicker && !showTransactionReview && parsed?.accountId==null) {
        val current=parsed
        AlertDialog(
            onDismissRequest={showAccountPicker=false},
            title={Text(if(current?.direction==TxDirection.DEPOSIT)"واریز به کدام حساب؟" else "برداشت از کدام حساب؟")},
            text={
                Column(Modifier.fillMaxWidth().heightIn(max=420.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text("حساب را انتخاب کنید تا خودکار در پیش‌نویس تراکنش قرار بگیرد.",style=MaterialTheme.typography.bodySmall)
                    activeAccounts.forEach { account ->
                        OutlinedButton(
                            onClick={
                                current?.let { p -> parsed=p.copy(accountId=account.id,accountTitle=account.title,warnings=p.warnings.filterNot{it.contains("حساب")}) }
                                showAccountPicker=false
                            },
                            modifier=Modifier.fillMaxWidth()
                        ) { Column(Modifier.fillMaxWidth()) { Text(account.title);if(account.bankName.isNotBlank())Text(account.bankName,style=MaterialTheme.typography.labelSmall) } }
                    }
                }
            },
            confirmButton={},
            dismissButton={TextButton({showAccountPicker=false}){Text("بعداً انتخاب می‌کنم")}}
        )
    }
}

/** کارت پیش‌نمایش نتیجه تحلیل، پیش از ثبت. */
@Composable
private fun ResultCard(
    parsed: ParsedTransaction,
    unit: ir.kharjyar.app.core.money.MoneyUnit,
    onEdit: () -> Unit
) {
    val skin = LocalAppSkin.current
    val isDeposit = parsed.direction == TxDirection.DEPOSIT
    val tint = if (isDeposit) skin.incomeColor else skin.expenseColor

    SkinCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            when (parsed.confidence) {
                                ParseConfidence.HIGH -> skin.incomeColor
                                ParseConfidence.MEDIUM -> skin.accent
                                ParseConfidence.LOW -> skin.expenseColor
                            }
                        )
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "برداشت من از جمله شما",
                    style = MaterialTheme.typography.titleSmall,
                    color = skin.onBackdrop
                )
            }
            Spacer(Modifier.height(12.dp))

            InfoRow("مبلغ", parsed.amountRial?.let { Money.format(it, unit) } ?: "— مشخص نشد", tint)
            InfoRow(
                "نوع",
                when (parsed.nature) {
                    ir.kharjyar.app.data.db.TxNature.TRANSFER -> "انتقال وجه"
                    else -> if (isDeposit) "واریز" else "برداشت"
                },
                skin.onBackdrop
            )
            InfoRow("از حساب", parsed.accountTitle ?: "— انتخاب نشده", skin.onBackdrop)
            if (parsed.nature == ir.kharjyar.app.data.db.TxNature.TRANSFER) {
                InfoRow(
                    "به حساب",
                    if (parsed.transferToOwn) parsed.targetAccountTitle ?: "— انتخاب نشده" else "حساب شخص دیگر",
                    skin.onBackdrop
                )
            }
            InfoRow("دسته", parsed.categoryName ?: "بدون دسته", skin.onBackdrop)
            InfoRow(
                "تاریخ",
                "${parsed.date.dayOfWeekName()} ${Digits.toPersian(parsed.date.day.toString())} ${parsed.date.monthName()}" +
                    if (!parsed.dateExplicit) " (امروز)" else "",
                skin.onBackdrop
            )
            if (parsed.description.isNotBlank()) {
                InfoRow("شرح", parsed.description, skin.onBackdrop)
            }

            // هشدارها
            if (parsed.warnings.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                parsed.warnings.forEach { w ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = skin.expenseColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            w,
                            style = MaterialTheme.typography.bodySmall,
                            color = skin.expenseColor
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("فرم کامل")
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    val skin = LocalAppSkin.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = skin.onBackdrop.copy(alpha = 0.65f))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = valueColor
        )
    }
}


/** اصلاح خروجی‌های سانسورشده/اشتباه رایج موتور گفتار، بدون تغییر متن‌های دیگر. */
internal fun sanitizeSpeechText(text: String): String = text
    .replace(Regex("س\\s*[\\*＊٭•·_\\-]{2,}\\s*مارکت", RegexOption.IGNORE_CASE), "سوپرمارکت")
    .replace(Regex("سوپر\\s+مارکت"), "سوپرمارکت")
