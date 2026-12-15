package ir.kharjyar.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import ir.kharjyar.app.MainActivity
import ir.kharjyar.app.core.money.MoneyUnit
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.prefs.DigitStyle
import ir.kharjyar.app.data.prefs.ThemeMode
import ir.kharjyar.app.ui.AppViewModel
import ir.kharjyar.app.ui.components.ZoomSlider
import ir.kharjyar.app.ui.components.SkinCard
import ir.kharjyar.app.ui.components.BankLogo
import ir.kharjyar.app.ui.components.bankCardColor
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material.icons.filled.Email
import ir.kharjyar.app.ui.components.ComboBox
import ir.kharjyar.app.data.db.AccountType
import ir.kharjyar.app.ui.theme.AllSkins
import ir.kharjyar.app.ui.theme.AppSkin
import ir.kharjyar.app.ui.theme.LocalUnscaledDensity
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private fun formatFeePercent(value:Float):String=value.toString().trimEnd('0').trimEnd('.').let{if(it.startsWith("0."))it.removePrefix("0") else it}

@Composable
fun SettingsScreen(viewModel: AppViewModel, nav: NavHostController, section: String? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.settings.collectAsState()
    val fontScalePreview by viewModel.appFontScalePreview.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val blockedSenders by viewModel.blockedSenders.collectAsState()

    var smsGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED)
    }
    var showAbout by remember(section) { mutableStateOf(section == "about") }
    var notifGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
    }
    val notifEnabled = remember { NotificationManagerCompat.from(context).areNotificationsEnabled() }

    val smsPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { smsGranted = it }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifGranted = it }
    fun openPermissionSettings() {
        context.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
    }

    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        
        if (section == null) {
            SettingsMenuRow("جست‌وجوی سراسری") { nav.navigate("globalSearch") }
            SettingsMenuRow("قالب‌ها") { nav.navigate("settings/appearance") }
            SettingsMenuRow("مدیریت حساب") { nav.navigate("settings/account") }
            SettingsMenuRow("نمایش اعداد و واحد پول") { nav.navigate("settings/numbers") }
            SettingsMenuRow("دسته‌بندی‌ها") { nav.navigate("categories") }
            SettingsMenuRow("سطل زباله") { nav.navigate("trash") }
            SettingsMenuRow("مجوزها و اعلان‌ها") { nav.navigate("settings/permissions") }
            SettingsMenuRow("امنیت") { nav.navigate("settings/security") }
            SettingsMenuRow("پشتیبان‌گیری و بازیابی") { nav.navigate("backup") }
            SettingsMenuRow("پیامک‌های تبلیغاتی") { nav.navigate("blockedSenders") }
            SettingsMenuRow("حریم خصوصی") { nav.navigate("settings/privacy") }
            SettingsMenuRow("دستیار هوشمند آزمایشی") { nav.navigate("settings/experimentalAi") }
            SettingsMenuRow("درباره ما") { showAbout = true }
        }

        if (section == "experimentalAi") {
            ExperimentalAiSettingsSection(viewModel, settings.experimentalAiEnabled)
        }

        // ---------- تم ----------
        if (section == "appearance") {
        SectionCard("قالب‌ها") {
            Text("حالت روشنایی", style = MaterialTheme.typography.labelLarge)
            BrightnessModeSelector(settings.themeMode) { mode ->
                scope.launch { viewModel.settingsRepo.setThemeMode(mode) }
            }
            Text("حالت خودکار از تنظیمات روشنایی سیستم گوشی پیروی می‌کند.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // انتخاب قالب رنگی از کمبوباکس
            ComboBox(
                label = "قالب",
                options = AllSkins.map { it.id },
                selected = settings.palette,
                labelOf = { id -> AllSkins.first { it.id == id }.title },
                onSelect = { id -> scope.launch { viewModel.settingsRepo.setPalette(id) } },
                leadingOf = { id ->
                    val s = AllSkins.first { it.id == id }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.size(12.dp).background(s.heroGradient.first(), CircleShape))
                        Box(Modifier.size(12.dp).background(s.accent, CircleShape))
                    }
                }
            )
            val fontScaleDraft = fontScalePreview ?: settings.appFontScale
            HorizontalDivider()
            Text("اندازه متن و اعداد", style = MaterialTheme.typography.titleMedium)
            Text(
                "اندازه نوشته‌ها و همه اعداد برنامه را متناسب با دید خود تنظیم کنید.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text("نمونه ۱۲۳٬۴۵۶", style = MaterialTheme.typography.titleMedium)
            LiveFontScaleSlider(
                value = fontScaleDraft,
                onPreview = { viewModel.previewAppFontScale(it) },
                onFinished = { viewModel.commitAppFontScale() }
            )
            TextButton(onClick = { viewModel.previewAppFontScale(100); viewModel.commitAppFontScale() }) { Text("اندازه استاندارد") }
            HorizontalDivider()
            NavRow("تنظیمات ویجت") { nav.navigate("widgetSettings") }
        }
        }

        // ---------- حساب پیش‌فرض ----------
        if (section == "account") {
        SectionCard("مدیریت حساب") {
            Text(
                "با انتخاب حساب پیش‌فرض، داشبورد و ویجت به‌صورت پیش‌فرض اطلاعات همان حساب را نشان می‌دهند.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val accountOptions: List<Long> = listOf(0L) + accounts.filter { !it.archived }.map { it.id }
            ComboBox(
                label = "حساب پیش‌فرض داشبورد و ویجت",
                options = accountOptions,
                selected = settings.defaultAccountId ?: 0L,
                labelOf = { id ->
                    if (id == 0L) "همه حساب‌ها"
                    else accounts.firstOrNull { it.id == id }?.title ?: "—"
                },
                onSelect = { id ->
                    scope.launch {
                        viewModel.settingsRepo.setDefaultAccount(if (id == 0L) null else id)
                        ir.kharjyar.app.widget.WidgetUpdater.requestUpdate(context)
                    }
                }
            )
            HorizontalDivider()
            Text("حساب‌های معرفی‌شده",style=MaterialTheme.typography.titleMedium)
            if(accounts.isEmpty()){
                Text("هنوز حسابی معرفی نشده است.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }else accounts.forEach { account ->
                SkinCard(Modifier.fillMaxWidth().clickable{nav.navigate("accountEdit/${account.id}")}){
                    Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(11.dp)){
                        if(account.accountType==AccountType.CASH)Box(Modifier.size(38.dp).background(MaterialTheme.colorScheme.primaryContainer,CircleShape),contentAlignment=Alignment.Center){Text("💵")}else BankLogo(bankName=account.bankName,size=38.dp,ringColor=bankCardColor(account.bankName,account.colorArgb))
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){Text(account.title,style=MaterialTheme.typography.titleSmall);if(account.archived)Text("بایگانی",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
                            Text(if(account.accountType==AccountType.CASH)listOf(account.ownerName.ifBlank{"بدون صاحب"},account.cashLocation.ifBlank{"محل ثبت نشده"}).joinToString(" — ") else listOfNotNull(account.bankName.ifBlank{null},account.maskedNumber.ifBlank{null}?.let{Digits.toPersian(it)}).joinToString(" — ").ifBlank{"بدون مشخصات بانکی"},style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Filled.ChevronLeft,contentDescription="باز کردن",tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(24.dp))
                    }
                }
            }
            // فراخوان افزودن حساب، هم‌رنگ پوسته فعال و هم‌خانواده کارت‌های برنامه است.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = .96f),
                                MaterialTheme.colorScheme.tertiary.copy(alpha = .88f)
                            )
                        )
                    )
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = .22f),
                        RoundedCornerShape(20.dp)
                    )
                    .clickable { nav.navigate("accountEdit/0") }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = .18f),
                            CircleShape
                        )
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = .26f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(25.dp)
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "افزودن حساب جدید",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        "حساب بانکی یا صندوق نقدی",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .78f)
                    )
                }
                Icon(
                    Icons.Filled.ChevronLeft,
                    contentDescription = "افزودن حساب جدید",
                    tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = .9f),
                    modifier = Modifier.size(23.dp)
                )
            }
            Text("برای ویرایش هر حساب، کارت آن را لمس کنید.",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        }

        // ---------- پول ----------
        if (section == "numbers") {
        SectionCard("نمایش اعداد و واحد پول") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("نمایش کارت اصلی صفحه خانه")
                    Text("کارت‌های حساب مستقل از این گزینه نمایش داده می‌شوند.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = settings.showHomeSummaryCard, onCheckedChange = { scope.launch { viewModel.settingsRepo.setShowHomeSummaryCard(it) } })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("نمایش مبالغ در خانه و ویجت")
                    Text("با خاموش کردن، مبالغ ویجت هم مخفی می‌شوند.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = settings.amountsVisible, onCheckedChange = { scope.launch { viewModel.settingsRepo.setAmountsVisible(it) } })
            }
            ComboBox(
                label = "واحد نمایش پول",
                options = listOf(MoneyUnit.RIAL, MoneyUnit.TOMAN),
                selected = settings.moneyUnit,
                labelOf = { if (it == MoneyUnit.RIAL) "ریال" else "تومان" },
                onSelect = { scope.launch { viewModel.settingsRepo.setMoneyUnit(it) } }
            )
            ComboBox(
                label = "شکل ارقام",
                options = listOf(DigitStyle.PERSIAN, DigitStyle.LATIN),
                selected = settings.digitStyle,
                labelOf = { if (it == DigitStyle.PERSIAN) "فارسی (۱۲۳)" else "انگلیسی (123)" },
                onSelect = { style ->
                    scope.launch {
                        viewModel.settingsRepo.setDigitStyle(style)
                        ir.kharjyar.app.widget.WidgetUpdater.requestUpdate(context)
                    }
                }
            )
            Text(
                "شکل ارقام روی کل برنامه و ویجت اعمال می‌شود. مبالغ همیشه به ریال ذخیره می‌شوند؛ " +
                    "تغییر واحد نمایش، مقادیر ذخیره‌شده را تغییر نمی‌دهد.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        var feeInput by remember(settings.bankFeePercent) { mutableStateOf(formatFeePercent(settings.bankFeePercent)) }
        var feeSaved by remember { mutableStateOf(false) }
        SectionCard("درصد کارمزد بانکی") {
            Text(
                "کارمزد بانکی مبلغی است که بانک برای انجام خدماتی مانند انتقال وجه، کارت‌به‌کارت یا بعضی پرداخت‌ها از حساب کسر می‌کند. گاهی این مبلغ با تأخیر در پیامک بانکی دیده می‌شود و باعث اختلاف جزئی بین مانده واقعی بانک و مانده محاسبه‌شده برنامه می‌شود.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "این درصد ذخیره می‌شود اما در حال حاضر در محاسبه مانده یا ثبت خودکار کارمزد استفاده نمی‌شود. مغایرت به‌تنهایی اثبات کارمزد نیست؛ کارمزد واقعی را پس از بررسی پیامک یا صورتحساب ثبت کنید. تراکنش‌های قبلی با شرح «کارمزد بانکی خودکار» را هم بررسی کنید؛ هیچ تراکنشی خودکار حذف نشده است.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = feeInput,
                    onValueChange = { value ->
                        val raw=Digits.normalize(value).replace('٫','.').filter { it.isDigit() || it=='.' }
                        val whole=raw.substringBefore('.').take(3)
                        val decimal=if(raw.contains('.'))"."+raw.substringAfter('.').filter(Char::isDigit).take(4) else ""
                        feeInput=whole+decimal
                        feeSaved = false
                    },
                    label = { Text("درصد کارمزد") },
                    suffix = { Text("٪") },
                    textStyle=LocalTextStyle.current.copy(textAlign=TextAlign.Left),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Button(
                onClick = {
                    val value = feeInput.toFloatOrNull()?.coerceIn(0f, 100f) ?: 0f
                    feeInput = formatFeePercent(value)
                    scope.launch { viewModel.settingsRepo.setBankFeePercent(value) }
                    feeSaved = true
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("ذخیره درصد کارمزد") }
            if (feeSaved) Text("درصد کارمزد ذخیره شد.", color = MaterialTheme.colorScheme.primary)
        }
        }

        // ---------- مجوزها ----------
        if (section == "permissions") {
        SectionCard("مجوزها و اعلان‌ها") {
            PermissionRow("دریافت پیامک", smsGranted, { smsPermission.launch(Manifest.permission.RECEIVE_SMS) }, ::openPermissionSettings)
            PermissionRow("ارسال اعلان", notifGranted && notifEnabled, { notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }, ::openPermissionSettings)
            if (!notifEnabled) {
                Text("اعلان‌های برنامه در تنظیمات دستگاه خاموش است.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
            Text(
                "توجه: اندروید تحویل بی‌استثنای پیامک در پس‌زمینه را تضمین نمی‌کند (مثلاً پس از Force Stop یا در برخی دستگاه‌ها با بهینه‌سازی باتری تهاجمی).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        }

        // ---------- امنیت ----------
        if (section == "security") {
        SectionCard("امنیت") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("جلوگیری از اسکرین‌شات", style = MaterialTheme.typography.bodyLarge)
                }
                Switch(
                    checked = settings.secureScreen,
                    onCheckedChange = { scope.launch { viewModel.settingsRepo.setSecureScreen(it) } }
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("قفل برنامه", style = MaterialTheme.typography.bodyLarge)
                    Text("اثر انگشت، چهره یا رمز دستگاه", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = settings.appLockEnabled,
                    onCheckedChange = { on ->
                        val activity = context as? MainActivity
                        if (on) {
                            // فعال‌سازی قفل نیازمند تأیید هویت است
                            if (activity != null && activity.canUseBiometric()) {
                                activity.authenticate {
                                    scope.launch {
                                        viewModel.settingsRepo.setAppLock(true)
                                        if (!ir.kharjyar.app.widget.WidgetUpdater.updateNow(context)) {
                                            Toast.makeText(context, "قفل فعال شد، اما به‌روزرسانی ویجت انجام نشد.", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                }
                            } else {
                                Toast.makeText(context, "ابتدا قفل صفحه یا اثر انگشت را در تنظیمات گوشی فعال کنید.", Toast.LENGTH_LONG).show()
                            }
                        } else {
                            scope.launch {
                                viewModel.settingsRepo.setAppLock(false)
                                if (!ir.kharjyar.app.widget.WidgetUpdater.updateNow(context)) {
                                    Toast.makeText(context, "قفل غیرفعال شد، اما به‌روزرسانی ویجت انجام نشد.", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                )
            }
            if (settings.appLockEnabled) {
                WidgetNumbersLockSetting(
                    checked = settings.widgetShowNumbersWhenLocked,
                    onCheckedChange = { show ->
                        scope.launch {
                            viewModel.settingsRepo.setWidgetShowNumbersWhenLocked(show)
                            if (!ir.kharjyar.app.widget.WidgetUpdater.updateNow(context)) {
                                Toast.makeText(context, "تنظیم ذخیره شد، اما به‌روزرسانی ویجت انجام نشد.", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                )
                Text("زمان قفل پس از خروج", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "فوری", 60 to "۱ دقیقه", 300 to "۵ دقیقه").forEach { (sec, label) ->
                        FilterChip(
                            selected = settings.lockTimeoutSeconds == sec,
                            onClick = { scope.launch { viewModel.settingsRepo.setLockTimeout(sec) } },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
        }



        if (section == "senders") {
        SectionCard("پیامک‌ها") { NavRow("فرستنده‌های تبلیغاتی") { nav.navigate("blockedSenders") } }
        }

        if (section == "privacy") {
        SectionCard("حریم خصوصی") {
            Text(
                "خرج‌یار فقط با اجازه شما پیامک‌های مالی را بررسی می‌کند؛ رمزهای یک‌بارمصرف و پیامک‌های شخصی ذخیره نمی‌شوند. اطلاعات مالی، تصاویر چک و دفتر بدهی روی همین گوشی می‌مانند و برای سازنده ارسال نمی‌شوند. تشخیص گفتار با اجازه میکروفون و توسط سرویس گوشی انجام می‌شود و ممکن است از اینترنت استفاده کند؛ هواشناسی و خدمات اختیاری نیز از اینترنت استفاده می‌کنند.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        }

    }
    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false; if (section == "about") nav.popBackStack() },
            title = { Text("درباره خرج‌یار") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ContactRow(Icons.Filled.Email, "ایمیل", "fasasoftrrr@gmail.com") {
                    runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:fasasoftrrr@gmail.com"))) }
                }
                Text("واتساپ — لینک به‌زودی", style = MaterialTheme.typography.bodyMedium)
                Text("روبیکا — لینک به‌زودی", style = MaterialTheme.typography.bodyMedium)
                HorizontalDivider()
                Text("نسخه ۱.۰.۰")
                Text("حریم خصوصی: اطلاعات مالی، پیامک‌ها، تصاویر چک و دفتر بدهی در فضای خصوصی و رمزنگاری‌شده برنامه نگهداری می‌شوند. هیچ داده مالی برای سازنده ارسال نمی‌شود. تشخیص گفتار با اجازه میکروفون توسط سرویس گوشی انجام می‌شود و ممکن است اینترنت لازم داشته باشد.", style = MaterialTheme.typography.bodySmall)
            } },
            confirmButton = { TextButton({ showAbout = false; if (section == "about") nav.popBackStack() }) { Text("بستن") } }
        )
    }
}


/** Applies whenever app lock is enabled, including while the app is temporarily unlocked. */
@Composable
internal fun WidgetNumbersLockSetting(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("نمایش مبالغ ویجت با قفل برنامه", style = MaterialTheme.typography.bodyLarge)
            Text(
                "با خاموش بودن این گزینه، تا وقتی قفل برنامه فعال است مبالغ در ویجت پنهان می‌مانند. تنظیم نمایش مبالغ هم رعایت می‌شود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag("widget-numbers-with-lock"))
    }
}

/** Keep the touch handler at system density while the rest of the app rescales live.
 * Changing a pointer node's density cancels an active gesture in Compose. */
@Composable
internal fun LiveFontScaleSlider(value: Int, onPreview: (Int) -> Unit, onFinished: () -> Unit) {
    val systemDensity = LocalUnscaledDensity.current ?: LocalDensity.current
    CompositionLocalProvider(LocalDensity provides systemDensity) {
        ZoomSlider(
            value = value.toFloat(),
            onValueChange = { onPreview(it.roundToInt()) },
            valueRange = 85f..130f,
            valueLabel = "${Digits.toPersian(value.toString())}٪",
            accessibilityLabel = "اندازه متن و اعداد",
            onValueChangeFinished = onFinished
        )
    }
}

/** Three explicit choices; system mode follows Android's current day/night configuration. */
@Composable
internal fun BrightnessModeSelector(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val options = listOf(
        Triple(ThemeMode.LIGHT, "روشن", Icons.Filled.LightMode),
        Triple(ThemeMode.DARK, "شب", Icons.Filled.DarkMode),
        Triple(ThemeMode.SYSTEM, "خودکار", Icons.Filled.Brightness6)
    )
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (mode, label, icon) ->
            val active = selected == mode
            val color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            Column(
                modifier = Modifier.weight(1f).testTag("brightness-${mode.name}")
                    .clip(RoundedCornerShape(14.dp))
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(mode) })
                    .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .35f))
                    .border(1.dp, if (active) MaterialTheme.colorScheme.primary.copy(alpha = .7f) else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                    .padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
                Text(label, color = color, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
internal fun SectionCard(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    SkinCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onEnable: () -> Unit, onDisable: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column { Text(label, style = MaterialTheme.typography.bodyLarge); Text(if (granted) "فعال" else "غیرفعال", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Switch(checked = granted, onCheckedChange = { enabled -> if (enabled) onEnable() else onDisable() })
    }
}

/** یک ردیف تماس قابل لمس (ایمیل/تلفن) با آیکون. */
@Composable
private fun ContactRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
        Icon(Icons.Filled.ChevronLeft, contentDescription = "باز کردن", tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NavRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Icon(Icons.Filled.ChevronLeft, contentDescription = "باز کردن", tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsMenuRow(label: String, onClick: () -> Unit) {
    SkinCard(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Icon(Icons.Filled.ChevronLeft, contentDescription = "باز کردن", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        }
    }
}
