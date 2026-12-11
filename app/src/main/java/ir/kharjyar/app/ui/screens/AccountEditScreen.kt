package ir.kharjyar.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import ir.kharjyar.app.core.bank.CustomBanks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import ir.kharjyar.app.core.money.Money
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.AccountEntity
import ir.kharjyar.app.data.db.AccountSenderEntity
import ir.kharjyar.app.data.db.AccountType
import ir.kharjyar.app.ui.AppViewModel
import ir.kharjyar.app.ui.components.showSavedMessage
import ir.kharjyar.app.core.card.CardScan
import ir.kharjyar.app.core.card.CardExpiry
import ir.kharjyar.app.ui.components.AmountTextField
import ir.kharjyar.app.ui.components.CardScannerDialog
import ir.kharjyar.app.ui.components.ColorPicker
import ir.kharjyar.app.ui.components.BankCard
import ir.kharjyar.app.ui.components.BankLogo
import ir.kharjyar.app.ui.components.bankCardColorArgb
import ir.kharjyar.app.ui.components.SearchableComboBox
import ir.kharjyar.app.ui.components.SkinCard
import ir.kharjyar.app.ui.components.NumberTextField
import ir.kharjyar.app.ui.components.ComboBox
import ir.kharjyar.app.ui.components.keepAboveKeyboard
import ir.kharjyar.app.ui.theme.LocalAppSkin
import kotlinx.coroutines.launch

/** رنگ پیش‌فرض حساب جدید. */
private const val DEFAULT_ACCOUNT_COLOR = 0xFF3F51B5

/**
 * فهرست بانک‌ها و مؤسسه‌های اعتباری دارای خدمات بانکی (عضو شتاب).
 * «توسعه تعاون» طبق درخواست کاربر اولین گزینه است. بانک‌های ادغام‌شده (انصار،
 * قوامین، حکمت ایرانیان، مهر اقتصاد) هم مانده‌اند چون هنوز کارت و حساب قدیمی
 * با نام آن‌ها وجود دارد.
 */
private val bankNames = listOf(
    "توسعه تعاون",
    "ملی", "ملت", "صادرات", "تجارت", "سپه", "کشاورزی", "مسکن", "رفاه", "پست بانک",
    "توسعه صادرات", "صنعت و معدن", "پاسارگاد", "پارسیان", "سامان", "اقتصاد نوین",
    "سرمایه", "کارآفرین", "سینا", "شهر", "دی", "آینده", "گردشگری", "ایران زمین",
    "خاورمیانه", "رسالت", "قرض‌الحسنه مهر", "ایران ونزوئلا", "بلو بانک",
    "مؤسسه اعتباری ملل", "مؤسسه اعتباری نور",
    "انصار", "قوامین", "حکمت ایرانیان", "مهر اقتصاد",
    "سایر"
)

private data class BankAccountKindOption(val code:String,val title:String,val subtitle:String,val interestCapable:Boolean=false)
private val bankAccountKinds=listOf(
    BankAccountKindOption("CURRENT","قرض‌الحسنه جاری","مناسب چک و پرداخت‌های روزمره"),
    BankAccountKindOption("GHARZ","قرض‌الحسنه پس‌انداز","پس‌انداز بدون سود قطعی"),
    BankAccountKindOption("SHORT_TERM","کوتاه‌مدت عادی","واریز و برداشت روزانه",true),
    BankAccountKindOption("SHORT_TERM_SPECIAL","کوتاه‌مدت ویژه","سپرده با شرایط زمانی ویژه",true),
    BankAccountKindOption("LONG_TERM","بلندمدت","سپرده مدت‌دار با سود دوره‌ای",true),
    BankAccountKindOption("SALARY","حساب حقوق","دریافت حقوق و مستمری"),
    BankAccountKindOption("PROXY","حساب وکالتی","خرید خودرو، بورس کالا و امور مشابه"),
    BankAccountKindOption("LOAN","حساب تسهیلات","دریافت یا بازپرداخت وام"),
    BankAccountKindOption("POINT","حساب امتیازی","ایجاد میانگین برای تسهیلات"),
    BankAccountKindOption("HOUSING","پس‌انداز مسکن","حساب‌های مسکن و جوانان"),
    BankAccountKindOption("FOREIGN","حساب ارزی","سپرده با ارز خارجی",true),
    BankAccountKindOption("BUSINESS","حساب تجاری","مرتبط با فعالیت اقتصادی"),
    BankAccountKindOption("JOINT","حساب مشترک","دارای بیش از یک صاحب حساب"),
    BankAccountKindOption("DIGITAL","حساب دیجیتال","نئوبانک و افتتاح کاملاً آنلاین"),
    BankAccountKindOption("COLLATERAL","سپرده وثیقه‌ای","وجه توثیق یا مسدودشده",true),
    BankAccountKindOption("OTHER","سایر","سایر حساب‌ها و سپرده‌ها")
)
private fun bankAccountKindOption(code:String)=bankAccountKinds.firstOrNull{it.code==code}?:bankAccountKinds.last()

/** معرفی/ویرایش حساب. id == 0 یعنی حساب جدید. */
@Composable
fun AccountEditScreen(
    viewModel: AppViewModel,
    nav: NavHostController,
    accountId: Long,
    prefillSender: String = "",
    onSaved: ((Long) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val allAccounts by viewModel.accounts.collectAsState()

    var title by remember { mutableStateOf("") }
    var accountType by remember { mutableStateOf(AccountType.BANK) }
    var ownerName by remember { mutableStateOf("") }
    var cashLocation by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var bankAccountKind by remember { mutableStateOf("OTHER") }
    var monthlyInterestBearing by remember { mutableStateOf(false) }
    var monthlyInterestRate by remember { mutableStateOf("") }
    var interestDestinationId by remember { mutableStateOf<Long?>(null) }
    var bankName by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(DEFAULT_ACCOUNT_COLOR) }
    var maskedNumber by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var iban by remember { mutableStateOf("") }
    var cardNumber by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var cardCvv2 by remember { mutableStateOf("") }
    var initialBalance by remember { mutableStateOf("") }
    var archived by remember { mutableStateOf(false) }
    var existing by remember { mutableStateOf<AccountEntity?>(null) }
    val senders = remember { mutableStateListOf<Pair<String, String>>() } // sender to identifierHint
    val senderIds = remember { mutableStateListOf<Long>() }
    var newSender by remember { mutableStateOf(prefillSender) }
    var newHint by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showDelete by remember { mutableStateOf(false) }
    var showScanner by remember { mutableStateOf(false) }
    var scanMessage by remember { mutableStateOf<String?>(null) }
    var txCount by remember { mutableStateOf(0) }
    var sampleSms by remember { mutableStateOf("") }
    val customRevision = CustomBanks.revision.intValue
    val customBanks = remember(context, customRevision) { CustomBanks.names(context) }
    var showCustomBank by remember { mutableStateOf(false) }
    var customBankName by remember { mutableStateOf("") }
    var customBankImage by remember { mutableStateOf<android.net.Uri?>(null) }
    var customBankError by remember { mutableStateOf<String?>(null) }
    var savingCustomBank by remember { mutableStateOf(false) }
    val bankImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) { customBankImage = uri; customBankError = null }
    }

    if (showCustomBank) {
        AlertDialog(
            onDismissRequest = { if (!savingCustomBank) showCustomBank = false },
            title = { Text("افزودن بانک یا قرض‌الحسنه") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(customBankName, { customBankName = it.take(60); customBankError = null },
                    label = { Text("نام بانک یا قرض‌الحسنه") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { bankImagePicker.launch("image/*") }, enabled = !savingCustomBank) {
                    Text(if (customBankImage == null) "انتخاب تصویر آیکون" else "تغییر تصویر آیکون")
                }
                if (customBankImage != null) Text("تصویر انتخاب شد", style = MaterialTheme.typography.bodySmall)
                customBankError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            } },
            confirmButton = { TextButton(enabled = !savingCustomBank, onClick = {
                val name = customBankName.trim()
                val image = customBankImage
                when {
                    name.isBlank() -> customBankError = "نام بانک را وارد کنید"
                    image == null -> customBankError = "تصویر آیکون را انتخاب کنید"
                    bankNames.any { CustomBanks.normalize(it) == CustomBanks.normalize(name) } -> customBankError = "این نام در فهرست بانک‌ها وجود دارد"
                    customBanks.any { CustomBanks.normalize(it) == CustomBanks.normalize(name) } -> customBankError = "این بانک قبلاً اضافه شده است"
                    else -> scope.launch {
                        savingCustomBank = true
                        try {
                            val logo = withContext(Dispatchers.IO) { CustomBanks.encodeLogo(context, image) }
                            CustomBanks.add(context, name, logo)
                            bankName = name
                            showCustomBank = false
                            customBankName = ""; customBankImage = null
                        } catch (e: Exception) { customBankError = e.message ?: "ذخیره بانک انجام نشد" }
                        finally { savingCustomBank = false }
                    }
                }
            }) { Text("افزودن") } },
            dismissButton = { TextButton(enabled = !savingCustomBank, onClick = { showCustomBank = false }) { Text("انصراف") } }
        )
    }

    LaunchedEffect(accountId) {
        if (accountId > 0) {
            viewModel.repo.accountDao.byId(accountId)?.let { a ->
                existing = a
                title = a.title; bankName = a.bankName; color = a.colorArgb
                accountType = a.accountType; ownerName = a.ownerName
                cashLocation = a.cashLocation; note = a.note
                bankAccountKind = a.bankAccountKind; monthlyInterestBearing = a.monthlyInterestBearing
                monthlyInterestRate = a.monthlyInterestRatePercent?.toString().orEmpty()
                interestDestinationId = a.interestDestinationAccountId
                maskedNumber = a.maskedNumber; archived = a.archived
                accountNumber = a.accountNumber; iban = a.iban
                cardNumber = a.cardNumber; cardExpiry = CardExpiry.storageToDisplay(a.cardExpiry); cardCvv2 = a.cardCvv2
                initialBalance = a.initialBalanceRial?.let { if (settings.moneyUnit == ir.kharjyar.app.core.money.MoneyUnit.TOMAN) Money.rialToTomanWhole(it).toString() else it.toString() } ?: ""
            }
            viewModel.repo.accountDao.sendersOf(accountId).forEach {
                senders.add(it.sender to it.identifierHint)
                senderIds.add(it.id)
            }
            txCount = viewModel.repo.accountDao.transactionCount(accountId)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        
        ComboBox(
            label = "نوع حساب",
            options = listOf(AccountType.BANK, AccountType.CASH),
            selected = accountType,
            labelOf = { if (it == AccountType.CASH) "صندوق نقدی" else "حساب بانکی" },
            onSelect = { accountType = it }
        )

        if (accountId == 0L && accountType == AccountType.BANK) {
            FormSection("تکمیل خودکار از آخرین پیامک بانک") {
                Text("متن آخرین پیامک همین حساب را جایگذاری کنید؛ عنوان حساب همچنان انتخاب خودتان است.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(sampleSms, { sampleSms = it }, label = { Text("متن پیامک") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = {
                    val extracted = ir.kharjyar.app.core.sms.Extractor.autoExtract(sampleSms)
                    extracted.accountIdHint?.let { hint ->
                        val normalizedHint = Digits.normalize(hint).trim()
                        // شماره حساب دقیقاً با نقطه/خط تیره ذخیره می‌شود؛ حذف جداکننده باعث
                        // شکست تطبیق قالب بانک‌هایی با شماره سپرده چندبخشی می‌شد.
                        if (!normalizedHint.contains('*') && !normalizedHint.contains('٭') && normalizedHint.count(Char::isDigit) >= 8) {
                            accountNumber = normalizedHint
                        }
                        maskedNumber = normalizedHint
                        // ستاره وارد شناسه تطبیق نمی‌شود؛ شش رقم آخر همراه جداکننده‌های میانشان حفظ می‌شود.
                        newHint = ir.kharjyar.app.core.sms.AccountMatcher.shortIdentifier(normalizedHint)
                    }
                    extracted.balanceRial?.let { initialBalance = if (settings.moneyUnit == ir.kharjyar.app.core.money.MoneyUnit.TOMAN) Money.rialToTomanWhole(it).toString() else it.toString() }
                    bankNames.firstOrNull { it != "سایر" && sampleSms.contains(it) }?.let { bankName = it }
                    scanMessage = "اطلاعات قابل تشخیص از پیامک در فرم قرار گرفت"
                }, enabled = sampleSms.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("تحلیل و تکمیل فرم") }
            }
        }

        // ---------- پیش‌نمایش زنده کارت ----------
        if (accountType == AccountType.BANK) BankCard(
            account = AccountEntity(
                id = accountId,
                title = title.ifBlank { if(accountType==AccountType.CASH) "صندوق نقدی" else "عنوان حساب" },
                bankName = bankName,
                colorArgb = color,
                accountType = accountType,
                ownerName = ownerName,
                cashLocation = cashLocation,
                accountNumber = accountNumber,
                iban = iban,
                cardNumber = cardNumber,
                cardExpiry = CardExpiry.displayToStorage(cardExpiry),
                cardCvv2 = cardCvv2,
                createdAt = 0L
            ),
            balanceText = null,
            balanceCaption = null,
            selected = true,
            masked = false,
            modifier = Modifier.fillMaxWidth()
        ) else SkinCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("💵  ${title.ifBlank { "صندوق نقدی" }}", style = MaterialTheme.typography.titleLarge)
                Text(
                    listOf(ownerName.ifBlank { "بدون تعیین صاحب" }, cashLocation.ifBlank { "محل نگهداری ثبت نشده" }).joinToString(" • "),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // ---------- پایه ----------
        FormSection("اطلاعات پایه") {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان دلخواه (مثل «حساب حقوق»)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            if (accountType == AccountType.BANK) {
             SearchableComboBox(
                label = "نام بانک",
                options = bankNames + customBanks,
                value = bankName,
                // رنگ کارت خودش از روی لوگوی همان بانک انتخاب می‌شود
                onValueChange = { bankName = it; color = bankCardColorArgb(it, color) },
                placeholder = "حروف اول نام بانک را بنویسید",
                // نشان هر بانک کنار نامش، هم در فیلد و هم در فهرست انتخاب
                leadingOf = { BankLogo(bankName = it, size = 26.dp) }
             )
             OutlinedButton(onClick = { showCustomBank = true; customBankError = null }, modifier = Modifier.fillMaxWidth()) {
                 Text("افزودن بانک یا قرض‌الحسنه جدید")
             }
             val selectedKind=bankAccountKindOption(bankAccountKind)
             if (bankAccountKind != "OTHER") Card(Modifier.fillMaxWidth(),shape=androidx.compose.foundation.shape.RoundedCornerShape(18.dp),colors=androidx.compose.material3.CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer.copy(alpha=.38f))){Row(Modifier.padding(13.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(45.dp).background(MaterialTheme.colorScheme.primary.copy(.14f),androidx.compose.foundation.shape.RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){Icon(if(selectedKind.interestCapable)Icons.Filled.Savings else Icons.Filled.AccountBalanceWallet,null,tint=MaterialTheme.colorScheme.primary)};Spacer(Modifier.width(11.dp));Column{Text(selectedKind.title,fontWeight=FontWeight.Bold);Text(selectedKind.subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}
             ComboBox(label="نوع حساب بانکی",options=bankAccountKinds.map{it.code},selected=bankAccountKind,labelOf={bankAccountKindOption(it).title},onSelect={bankAccountKind=it;if(!bankAccountKindOption(it).interestCapable){monthlyInterestBearing=false;monthlyInterestRate="";interestDestinationId=null}})
             if(selectedKind.interestCapable){
              Card(Modifier.fillMaxWidth(),colors=androidx.compose.material3.CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceVariant.copy(alpha=.45f))){Column(Modifier.padding(12.dp)){Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween,modifier=Modifier.fillMaxWidth()){Column(Modifier.weight(1f)){Text("سود ماهانه",fontWeight=FontWeight.Bold);Text("فقط واریز واقعی پیامک بانک ثبت می‌شود",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)};androidx.compose.material3.Switch(monthlyInterestBearing,{monthlyInterestBearing=it})};if(monthlyInterestBearing){OutlinedTextField(monthlyInterestRate,{monthlyInterestRate=Digits.normalize(it).filter{c->c.isDigit()||c=='.'}},label={Text("نرخ سود (اختیاری)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),modifier=Modifier.fillMaxWidth(),singleLine=true);val destinations=allAccounts.filter{!it.archived&&it.accountType==AccountType.BANK&&it.id!=accountId};ComboBox(label="واریز سود به",options=listOf<Long?>(null)+destinations.map{it.id},selected=interestDestinationId,labelOf={id->if(id==null)"همین حساب" else destinations.firstOrNull{it.id==id}?.title?:"انتخاب حساب"},onSelect={interestDestinationId=it})}}}
             }
            } else {
                OutlinedTextField(ownerName, { ownerName = it }, label = { Text("صاحب صندوق (مثلاً خودم، همسر یا فرزند)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(cashLocation, { cashLocation = it }, label = { Text("محل نگهداری (کیف پول، خانه، محل کار و…)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(note, { note = it }, label = { Text("توضیحات اختیاری") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                Text("برداشت وجه از بانک به این صندوق، انتقال است و هزینه محسوب نمی‌شود. خرید نقدی را مستقیماً از همین صندوق ثبت کنید.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // ---------- اسکن کارت و شماره‌ها ----------
        if (accountType == AccountType.BANK) FormSection("اسکن کارت") {
            Text(
                "هر کدام را خالی بگذارید، روی کارت نمایش داده نمی‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // خواندن شماره کارت/شبا/انقضا/CVV2 از روی خود کارت؛ همه چیز روی گوشی
            OutlinedButton(
                onClick = { scanMessage = null; showScanner = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("اسکن کارت با دوربین")
            }
            scanMessage?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            NumberTextField(
                value = cardNumber,
                onValueChange = { cardNumber = it.filter(Char::isDigit).take(16) },
                label = "شماره کارت (۱۶ رقم)",
                maxDigits = 16,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = cardExpiry,
                    onValueChange = { cardExpiry = CardExpiry.formatDisplayInput(it) },
                    label = { Text("انقضا (سال / ماه)") },
                    placeholder = { Text(Digits.ltr("۱۴۰۸/۰۶")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                NumberTextField(
                    value = cardCvv2,
                    onValueChange = { cardCvv2 = it.filter(Char::isDigit).take(4) },
                    label = "CVV2",
                    maxDigits = 4,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = accountNumber,
                onValueChange = { raw ->
                    // شماره حساب بعضی بانک‌ها نقطه یا خط تیره دارد (مثل ۱۲۳۴.۵۶.۷۸۹)
                    accountNumber = Digits.normalize(raw)
                        .filter { it.isDigit() || it == '.' || it == '-' }
                        .take(30)
                },
                label = { Text("شماره حساب") },
                placeholder = { Text("مثلاً ۱۲۳۴.۵۶.۷۸۹۰۱۲۳.۱") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            NumberTextField(
                value = iban,
                onValueChange = { iban = it.filter(Char::isDigit).take(24) },
                label = "شبا (۲۴ رقم، بدون IR)",
                maxDigits = 24,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = maskedNumber,
                onValueChange = { maskedNumber = it },
                label = { Text("شناسه کوتاه برای تطبیق پیامک (مثل ****۱۲۳۴)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }

        AmountTextField(
            value = initialBalance,
            onValueChange = { initialBalance = it },
            label = "موجودی اولیه اختیاری",
            unit = settings.moneyUnit,
            supportingText = Money.inputToRial(initialBalance, settings.moneyUnit)?.let { Money.format(it, settings.moneyUnit) },
            modifier = Modifier.fillMaxWidth()
        )

        if (accountType == AccountType.BANK) Card {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("سرشماره‌های پیامک این حساب", style = MaterialTheme.typography.titleSmall)
                Text(
                    "یک سرشماره می‌تواند برای چند حساب باشد؛ «شناسه داخل متن» (مثل ۴ رقم آخر کارت) حساب درست را مشخص می‌کند.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                senders.forEachIndexed { idx, (s, h) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            Digits.toPersian(s) + if (h.isNotBlank()) " (شناسه: ${Digits.toPersian(h)})" else "",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        IconButton(onClick = {
                            senders.removeAt(idx)
                            if (idx < senderIds.size) {
                                val id = senderIds.removeAt(idx)
                                scope.launch { viewModel.repo.accountDao.deleteSender(id) }
                            }
                        }) { Icon(Icons.Filled.Delete, contentDescription = "حذف سرشماره") }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newSender, onValueChange = { newSender = it }, label = { Text("سرشماره") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = newHint, onValueChange = { newHint = it }, label = { Text("شناسه داخل متن") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedButton(onClick = {
                    if (newSender.isNotBlank()) {
                        senders.add(newSender.trim() to newHint.trim())
                        senderIds.add(0L)
                        newSender = ""; newHint = ""
                    }
                }) { Text("افزودن سرشماره") }
            }
        }

        if (accountId > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("بایگانی حساب", style = MaterialTheme.typography.bodyLarge)
                androidx.compose.material3.Switch(checked = archived, onCheckedChange = { archived = it })
            }
        }

        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Button(
            onClick = {
                if (title.isBlank()) { error = "عنوان حساب را وارد کنید"; return@Button }
                error = null
                scope.launch {
                    val balanceRial = Money.inputToRial(initialBalance, settings.moneyUnit)
                    val now = System.currentTimeMillis()
                    val id: Long
                    if (existing == null) {
                        id = viewModel.repo.accountDao.insert(
                            AccountEntity(
                                title = title.trim(), bankName = if(accountType==AccountType.BANK) bankName.trim() else "", colorArgb = color,
                                accountType = accountType, ownerName = ownerName.trim(), cashLocation = cashLocation.trim(), note = note.trim(),
                                bankAccountKind = bankAccountKind, monthlyInterestBearing = monthlyInterestBearing, monthlyInterestRatePercent = monthlyInterestRate.toDoubleOrNull(), interestDestinationAccountId = if(monthlyInterestBearing) interestDestinationId else null,
                                maskedNumber = if(accountType==AccountType.BANK) maskedNumber.trim() else "",
                                accountNumber = accountNumber.trim(), iban = iban.trim(),
                                cardNumber = cardNumber.trim(), cardExpiry = CardExpiry.displayToStorage(cardExpiry),
                                cardCvv2 = cardCvv2.trim(),
                                initialBalanceRial = balanceRial,
                                initialBalanceAt = if (balanceRial != null) now else null,
                                programBalanceOffsetRial = balanceRial,
                                firstBalanceSmsId = if (accountType == AccountType.BANK) 0 else -1,
                                archived = false, createdAt = now
                            )
                        )
                    } else {
                        id = existing!!.id
                        viewModel.repo.accountDao.update(
                            existing!!.copy(
                                title = title.trim(), bankName = if(accountType==AccountType.BANK) bankName.trim() else "", colorArgb = color,
                                accountType = accountType, ownerName = ownerName.trim(), cashLocation = cashLocation.trim(), note = note.trim(),
                                bankAccountKind = bankAccountKind, monthlyInterestBearing = monthlyInterestBearing, monthlyInterestRatePercent = monthlyInterestRate.toDoubleOrNull(), interestDestinationAccountId = if(monthlyInterestBearing) interestDestinationId else null,
                                maskedNumber = if(accountType==AccountType.BANK) maskedNumber.trim() else "",
                                accountNumber = accountNumber.trim(), iban = iban.trim(),
                                cardNumber = cardNumber.trim(), cardExpiry = CardExpiry.displayToStorage(cardExpiry),
                                cardCvv2 = cardCvv2.trim(),
                                initialBalanceRial = balanceRial,
                                initialBalanceAt = if (balanceRial != null) (existing!!.initialBalanceAt ?: now) else null,
                                anchorReviewBalanceRial = if (balanceRial != existing!!.initialBalanceRial) null else existing!!.anchorReviewBalanceRial,
                                anchorReviewAt = if (balanceRial != existing!!.initialBalanceRial) null else existing!!.anchorReviewAt,
                                firstBalanceSmsId = if (balanceRial != existing!!.initialBalanceRial && existing!!.firstBalanceSmsId != 0L && existing!!.firstBalanceSmsId != -1L) -1 else existing!!.firstBalanceSmsId,
                                programBalanceOffsetRial = if (balanceRial == existing!!.initialBalanceRial) existing!!.programBalanceOffsetRial else balanceRial?.let { initial ->
                                    val cutoff = existing!!.initialBalanceAt ?: now
                                    val earlier = viewModel.repo.txDao.allOnce().filter { it.accountId == id && (it.status == ir.kharjyar.app.data.db.TxStatus.CONFIRMED || (it.status == ir.kharjyar.app.data.db.TxStatus.PENDING && it.affectsBalanceWhilePending)) && !ir.kharjyar.app.core.balance.AccountBalance.anchorMatchesPending(existing!!.firstBalanceSmsId, it) && it.occurredAt < cutoff }
                                    initial - earlier.sumOf { if (it.direction == ir.kharjyar.app.data.db.TxDirection.DEPOSIT) it.amountRial else -it.amountRial }
                                },
                                archived = archived
                            )
                        )
                    }
                    // سرشماره‌های جدید
                    senders.forEachIndexed { idx, (s, h) ->
                        if (idx >= senderIds.size || senderIds[idx] == 0L) {
                            viewModel.repo.accountDao.insertSender(
                                AccountSenderEntity(accountId = id, sender = s, identifierHint = h)
                            )
                        }
                    }
                    showSavedMessage(context, "حساب")
                    if (onSaved != null) onSaved(id) else nav.popBackStack()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("ذخیره حساب") }

        OutlinedButton(
            onClick = { nav.popBackStack() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (accountId > 0) "لغو ویرایش" else "انصراف")
        }

        if (accountId > 0) {
            TextButton(onClick = { showDelete = true }) {
                Text("حذف حساب", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showScanner) {
        CardScannerDialog(
            onDismiss = { showScanner = false },
            onResult = { result: CardScan ->
                showScanner = false
                val filled = mutableListOf<String>()
                if (result.cardNumber.isNotBlank()) { cardNumber = result.cardNumber; filled += "شماره کارت" }
                if (result.expiry.isNotBlank()) { cardExpiry = CardExpiry.storageToDisplay(result.expiry); filled += "تاریخ انقضا" }
                if (result.cvv2.isNotBlank()) { cardCvv2 = result.cvv2; filled += "CVV2" }
                if (result.iban.isNotBlank()) { iban = result.iban; filled += "شبا" }
                if (result.accountNumber.isNotBlank()) { accountNumber = result.accountNumber; filled += "شماره حساب" }
                if (result.bankName.isNotBlank() && bankName.isBlank()) {
                    bankName = result.bankName; filled += "نام بانک"
                    // رنگ کارت هم با لوگوی همان بانک هماهنگ می‌شود
                    color = bankCardColorArgb(bankName, color)
                }
                // شناسه کوتاه تطبیق پیامک را هم از چهار رقم آخر کارت پر می‌کنیم
                if (maskedNumber.isBlank() && cardNumber.length == 16) {
                    maskedNumber = "****" + cardNumber.takeLast(4)
                }
                scanMessage = if (filled.isEmpty()) {
                    "چیزی از کارت خوانده نشد. نور را بیشتر کنید و دوباره امتحان کنید یا دستی وارد کنید."
                } else {
                    val tail = if (result.accountNumber.isBlank())
                        " و شماره حساب را اگر روی کارت نبود دستی وارد کنید."
                    else "."
                    "خوانده شد: " + filled.joinToString("، ") + ". " +
                        "عنوان حساب را خودتان انتخاب کنید" + tail
                }
            }
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("حذف حساب") },
            text = {
                Text(
                    if (txCount > 0)
                        "این حساب ${Digits.toPersian(txCount.toString())} تراکنش دارد. حذف آن پیشنهاد نمی‌شود؛ بایگانی گزینه امن‌تری است. مطمئنید؟"
                    else "حساب حذف شود؟"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        viewModel.repo.accountDao.delete(accountId)
                        showDelete = false
                        nav.popBackStack()
                    }
                }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = {
                    scope.launch {
                        existing?.let { viewModel.repo.accountDao.update(it.copy(archived = true)) }
                        showDelete = false
                        nav.popBackStack()
                    }
                }) { Text("بایگانی (پیشنهادی)") }
            }
        )
    }
}

/** یک بخش از فرم داخل کارت، با عنوان و فاصله‌گذاری یکنواخت. */
@Composable
private fun FormSection(
    title: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    SkinCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}
