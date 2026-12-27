package ir.kharjyar.app.ui.screens

import ir.kharjyar.app.ui.components.VoiceCaptureDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.money.Money
import ir.kharjyar.app.core.money.MoneyUnit
import ir.kharjyar.app.data.db.TransactionEntity
import ir.kharjyar.app.data.db.TxDirection
import ir.kharjyar.app.data.db.TxNature
import ir.kharjyar.app.data.db.TxStatus
import ir.kharjyar.app.ui.AppViewModel
import ir.kharjyar.app.ui.components.AmountTextField
import ir.kharjyar.app.ui.components.keepAboveKeyboard
import kotlinx.coroutines.launch

/**
 * جزئیات/ویرایش/تکمیل تراکنش. برای پیش‌نویس پیامکی، همین صفحه پنجره «خرید/واریز بابت چی بوده؟» است:
 * تأیید (ثبت)، اصلاح، یا «بعداً» (اطلاعات حذف نمی‌شود).
 */
@Composable
fun TransactionEditScreen(viewModel: AppViewModel, nav: NavHostController, txId: Long) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val allTransactions by viewModel.allTransactions.collectAsState()
    val scope = rememberCoroutineScope()

    var tx by remember { mutableStateOf<TransactionEntity?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var duplicateResolved by remember { mutableStateOf(false) }
    var financialFieldsEdited by remember { mutableStateOf(false) }
    var autoTransferSuggestion by remember { mutableStateOf(false) }

    var accountId by remember { mutableStateOf<Long?>(null) }
    var amountText by remember { mutableStateOf("") }
    var direction by remember { mutableStateOf(0) }
    var nature by remember { mutableStateOf(0) }
    var categoryId by remember { mutableStateOf<Long?>(null) }
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(PersianDate.today()) }
    var hour by remember { mutableStateOf(12) }
    var minute by remember { mutableStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    var showDelete by remember { mutableStateOf(false) }
    var showApplyToBalance by remember { mutableStateOf(false) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    var showVoice by remember { mutableStateOf(false) }
    var savingTransfer by remember { mutableStateOf(false) }
    var offerLoanAfterSave by remember { mutableStateOf(false) }
    var counterpartChoice by remember(txId) { mutableStateOf(CounterpartChoice.LATER) }
    var counterpartAccount by remember(txId) { mutableStateOf<Long?>(null) }
    var counterpartTx by remember(txId) { mutableStateOf<Long?>(null) }
    if (showVoice) VoiceCaptureDialog(
        onResult = { spoken ->
            val text = sanitizeSpeechText(spoken)
            description = if (description.isBlank()) text else description.trimEnd() + " " + text
            voiceError = null
            showVoice = false
        },
        onDismiss = { showVoice = false },
        onError = { message -> voiceError = message; showVoice = false }
    )

    LaunchedEffect(txId) {
        // پیش از نمایش فرم، بررسی کن آیا کاربر همین برداشت/واریز را از مسیر دستی
        // ثبت کرده است؛ در این حالت کلیک اعلان نباید فرم ثبت دوباره را باز کند.
        val existingId = viewModel.repo.resolvePendingDuplicate(txId)
        duplicateResolved = existingId != null
        if (existingId == null) viewModel.repo.refreshSmsTransferSuggestion(txId)
        val loadedTx = viewModel.repo.txDao.byId(existingId ?: txId)
        tx = loadedTx
        autoTransferSuggestion = loadedTx?.transferGroupId?.let { viewModel.repo.transferDao.byId(it)?.note } ==
            ir.kharjyar.app.core.transfer.VerifiedSmsTransfer.GROUP_NOTE
        loadedTx?.let { t ->
            accountId = t.accountId
            // نمایش مبلغ با واحد نمایش فعلی؛ ذخیره همیشه ریال
            amountText = when (settings.moneyUnit) {
                MoneyUnit.TOMAN -> if (t.amountRial % 10 == 0L) (t.amountRial / 10).toString() else t.amountRial.toString()
                MoneyUnit.RIAL -> t.amountRial.toString()
            }
            direction = t.direction
            nature = t.nature
            categoryId = t.categoryId
            description = t.description
            val pd = PersianDate.fromMillis(t.occurredAt)
            date = pd
            val zdt = java.time.Instant.ofEpochMilli(t.occurredAt).atZone(PersianDate.TEHRAN)
            hour = zdt.hour; minute = zdt.minute
        }
        loaded = true
    }

    // The counterpart SMS can arrive while this form is open. Never replace a choice already edited by the user.
    LaunchedEffect(allTransactions, loaded) {
        val previous = tx ?: return@LaunchedEffect
        val latest = allTransactions.firstOrNull { it.id == previous.id } ?: return@LaunchedEffect
        if (latest.transferGroupId != previous.transferGroupId || latest.nature != previous.nature) {
            val isAuto = latest.transferGroupId?.let { viewModel.repo.transferDao.byId(it)?.note } ==
                ir.kharjyar.app.core.transfer.VerifiedSmsTransfer.GROUP_NOTE
            if (!financialFieldsEdited && previous.status == TxStatus.PENDING) {
                nature = latest.nature
                categoryId = latest.categoryId
            }
            autoTransferSuggestion = isAuto
            tx = latest
        }
    }

    if (!loaded) {
        Column(modifier = Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
            CircularProgressIndicator()
        }
        return
    }
    val t = tx
    if (t == null) {
        Column(modifier = Modifier.fillMaxSize().padding(32.dp)) {
            Text("تراکنش پیدا نشد", style = MaterialTheme.typography.titleMedium)
        }
        return
    }

    val isPending = t.status == TxStatus.PENDING
    val includedInBalance = accounts.firstOrNull { it.id == t.accountId }?.let { ir.kharjyar.app.core.balance.AccountBalance.includedInEstimate(it, t) } == true
    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (isPending) "تکمیل تراکنش — بابت چی بوده؟" else "جزئیات و ویرایش تراکنش",
            style = MaterialTheme.typography.headlineSmall
        )
        if (duplicateResolved) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Text(
                    "این تراکنش قبلاً ثبت شده است؛ همان تراکنش موجود برای مشاهده باز شد.",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        if (isPending) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Text(
                    if (includedInBalance) "این پیامک در مانده برآوردی حساب لحاظ شده، اما هنوز نیاز به بررسی و تکمیل دارد." else if (t.source == ir.kharjyar.app.data.db.TxSource.SMS) "این پیش‌نویس از پیامک بانکی ساخته شده و هنوز قطعی نیست. مقادیر را بررسی و تأیید کنید." else "این تراکنش هنوز قطعی نیست. مقادیر را بررسی و تأیید کنید.",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
        if (isPending && t.source == ir.kharjyar.app.data.db.TxSource.SMS && !t.affectsBalanceWhilePending) {
            TextButton(onClick = { showApplyToBalance = true }) { Text("اعمال در مانده بدون تکمیل تراکنش") }
        }
        if (t.balanceAfterRial != null) {
            Text(
                "مانده اعلام‌شده در پیامک: ${Money.format(t.balanceAfterRial!!, settings.moneyUnit)} (منبع: پیامک بانک، ${PersianDate.formatDateTime(t.occurredAt)})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (autoTransferSuggestion && isPending) {
            Text("پیشنهاد انتقال بین حساب‌های خودم: دو پیامک با مبلغ یکسان، جهت مخالف و زمان یکسان در حساب‌های متفاوت پیدا شد. پیش از تأیید بررسی کنید.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        AccountPicker(accounts.filter { !it.archived || it.id == t.accountId }, accountId) { financialFieldsEdited = true; accountId = it }

        AmountTextField(
            value = amountText,
            onValueChange = { financialFieldsEdited = true; amountText = it },
            label = "مبلغ",
            unit = settings.moneyUnit,
            supportingText = Money.inputToRial(amountText, settings.moneyUnit)
                ?.let { Money.format(it, settings.moneyUnit) },
            modifier = Modifier.fillMaxWidth()
        )

        NaturePicker(nature, direction, onNature = { financialFieldsEdited = true; nature = it }, onDirection = { financialFieldsEdited = true; direction = it })
        val pairedTransfer = t.transferGroupId != null && allTransactions.count { it.transferGroupId == t.transferGroupId } > 1
        if (nature == TxNature.TRANSFER && !pairedTransfer) {
            TransferCounterpartPicker(accounts, allTransactions, accountId, t.id,
                Money.inputToRial(amountText, settings.moneyUnit), direction, counterpartChoice,
                onChoice = { counterpartChoice = it; counterpartAccount = null; counterpartTx = null },
                targetId = counterpartAccount, onTarget = { counterpartAccount = it },
                existingId = counterpartTx, onExisting = { counterpartTx = it })
        }
        CategoryPicker(
            categories = ir.kharjyar.app.core.category.categoriesByUsage(categories, allTransactions),
            selectedId = categoryId,
            nature = nature,
            onCreate = { name ->
                scope.launch {
                    categoryId = viewModel.repo.categoryDao.insert(
                        ir.kharjyar.app.data.db.CategoryEntity(name = name, colorArgb = 0xFF6C8AE4)
                    )
                }
            }
        ) { categoryId = it }
        DatePickerRow(date, hour, minute, onDate = { financialFieldsEdited = true; date = it }, onTime = { h, m -> financialFieldsEdited = true; hour = h; minute = m })
        if (t.timeIsApproximate) {
            Text(
                "زمان از پیامک قابل استخراج نبود؛ زمان دریافت پیامک به‌عنوان پیش‌فرض استفاده شده است.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (isPending && t.source == ir.kharjyar.app.data.db.TxSource.SMS) {
            OutlinedButton(onClick = {
                voiceError = null
                showVoice = true
            }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Mic, contentDescription = null)
                Text("گفتن توضیحات تراکنش")
            }
            voiceError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = {
                Text(
                    when {
                        nature == TxNature.TRANSFER -> "انتقال بابت چه بود؟"
                        nature == TxNature.NEUTRAL && direction == TxDirection.DEPOSIT -> "این واریز غیر‌درآمدی بابت چه بود؟"
                        nature == TxNature.NEUTRAL -> "این برداشت غیرهزینه‌ای بابت چه بود؟"
                        direction == TxDirection.DEPOSIT -> "واریز بابت چه بود؟"
                        else -> "خرید بابت چه بود؟"
                    }
                )
            },
            modifier = Modifier.fillMaxWidth().keepAboveKeyboard()
        )

        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Button(
            onClick = {
                val acc = accountId
                val amount = Money.inputToRial(amountText, settings.moneyUnit)
                when {
                    acc == null -> error = "حساب را انتخاب کنید"
                    amount == null || amount <= 0 -> error = "مبلغ معتبر وارد کنید"
                    nature == 0 -> error = "ماهیت تراکنش را مشخص کنید"
                    nature == TxNature.TRANSFER && !pairedTransfer && counterpartChoice == CounterpartChoice.CREATE && counterpartAccount == null -> error = "حساب مقابل را انتخاب کنید"
                    nature == TxNature.TRANSFER && !pairedTransfer && counterpartChoice == CounterpartChoice.EXISTING && counterpartTx == null -> error = "تراکنش حساب مقابل را انتخاب کنید"
                    else -> {
                        error = null
                        savingTransfer = true
                        scope.launch {
                            try {
                            viewModel.repo.confirmTransaction(
                                txId = t.id,
                                accountId = acc,
                                amountRial = amount,
                                direction = direction,
                                nature = nature,
                                categoryId = categoryId,
                                description = description.trim(),
                                occurredAt = PersianDate.toMillis(date, hour, minute),
                                counterpartAccountId = counterpartAccount.takeIf { !pairedTransfer && nature == TxNature.TRANSFER && counterpartChoice == CounterpartChoice.CREATE },
                                existingCounterpartId = counterpartTx.takeIf { !pairedTransfer && nature == TxNature.TRANSFER && counterpartChoice == CounterpartChoice.EXISTING }
                            )
                            ir.kharjyar.app.widget.WidgetUpdater.requestUpdate(context)
                            // ثبت تراکنش باید بی‌وقفه تمام شود؛ ساخت و مدیریت قانون‌های
                            // خودکار فقط از بخش اختصاصی دسته‌بندی‌ها انجام می‌شود.
                            if (direction == TxDirection.DEPOSIT && nature != TxNature.TRANSFER && categories.firstOrNull { it.id == categoryId }?.name?.trim() == "وام" && viewModel.repo.db.loanDao().otherPrincipalLinks(t.id, 0L) == 0 && viewModel.repo.db.loanDao().installmentLinks(t.id) == 0) offerLoanAfterSave = true
                            else nav.popBackStack()
                            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                            catch (e: Exception) { error = e.message ?: "ثبت انتقال انجام نشد" }
                            finally { savingTransfer = false }
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !savingTransfer && !offerLoanAfterSave
        ) { Text(if (isPending) "تأیید و ثبت" else "ذخیره تغییرات") }

        if (isPending) {
            OutlinedButton(onClick = { nav.popBackStack() }, modifier = Modifier.fillMaxWidth()) {
                Text("بعداً (اطلاعات حفظ می‌شود)")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { showDelete = true }) {
                Text("حذف تراکنش", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (offerLoanAfterSave) AlertDialog(
        onDismissRequest = { offerLoanAfterSave = false; nav.popBackStack() },
        title = { Text("تکمیل وام دریافتی") },
        text = { Text("تراکنش ذخیره شد. اطلاعات وام را تکمیل می‌کنید؟ واریز دوباره ثبت نمی‌شود؛ بعداً نیز از صفحه وام‌ها قابل تکمیل است.") },
        confirmButton = { TextButton(onClick = {
            viewModel.prepareObligationDraft(AppViewModel.PendingObligationDraft("loan_borrowed", Money.inputToRial(amountText,settings.moneyUnit) ?: t.amountRial, t.counterparty, "", "وام دریافتی", t.id))
            offerLoanAfterSave = false; nav.popBackStack(); nav.navigate("loans")
        }) { Text("تکمیل وام") } },
        dismissButton = { TextButton(onClick = { offerLoanAfterSave = false; nav.popBackStack() }) { Text("بعداً") } }
    )

    if (showApplyToBalance) {
        AlertDialog(
            onDismissRequest = { showApplyToBalance = false },
            title = { Text("اعمال پیامک در مانده؟") },
            text = { Text("برای پیامک قدیمی یا حساب نامطمئن، ممکن است مبلغ از قبل در مبنای مانده لحاظ شده باشد. ابتدا حساب و مانده را بررسی کنید تا مبلغ دوبار حساب نشود. جزئیات تراکنش همچنان در انتظار تکمیل می‌ماند.") },
            confirmButton = { TextButton(onClick = {
                showApplyToBalance = false
                scope.launch {
                    if (viewModel.repo.includeSmsDraftInBalance(t.id)) {
                        tx = viewModel.repo.txDao.byId(t.id)
                        ir.kharjyar.app.widget.WidgetUpdater.requestUpdate(context)
                    } else error = "اعمال در مانده انجام نشد؛ حساب و تاریخ مبنای مانده را بررسی کنید."
                }
            }) { Text("اعمال در مانده") } },
            dismissButton = { TextButton(onClick = { showApplyToBalance = false }) { Text("انصراف") } }
        )
    }

    if (showDelete) {
        TransferDeletionDialog(selected = listOf(t), all = allTransactions, onDismiss = { showDelete = false }) { items ->
            scope.launch {
                viewModel.repo.trashTransactions(items.map { it.id })
                showDelete = false
                nav.popBackStack()
            }
        }
    }
}
