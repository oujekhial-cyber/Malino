package ir.kharjyar.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.room.withTransaction
import ir.kharjyar.app.core.balance.balanceDifferenceDirection
import ir.kharjyar.app.core.balance.BalanceComparison
import ir.kharjyar.app.core.balance.compareBalances
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.navigation.NavHostController
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.roundToInt
import ir.kharjyar.app.core.balance.AccountBalance
import ir.kharjyar.app.core.balance.TxSummarizer
import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.money.Money
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.TxStatus
import ir.kharjyar.app.data.db.TransactionEntity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.Role
import ir.kharjyar.app.core.nlp.HomeVoiceSettingsPolicy
import ir.kharjyar.app.core.nlp.SettingsCommand
import ir.kharjyar.app.data.prefs.Palette
import ir.kharjyar.app.data.prefs.VoiceEngine
import ir.kharjyar.app.ui.components.VoiceCaptureDialog
import ir.kharjyar.app.ui.AppViewModel
import ir.kharjyar.app.ui.components.DirectionBadge
import ir.kharjyar.app.ui.components.EmptyState
import ir.kharjyar.app.ui.components.BankCard
import ir.kharjyar.app.ui.components.EnterCard
import ir.kharjyar.app.ui.components.ScreenEnterAnimation
import ir.kharjyar.app.ui.components.GlassSnackbarHost
import ir.kharjyar.app.ui.components.HeroCard
import androidx.compose.material3.SnackbarResult
import ir.kharjyar.app.ui.components.SwipeActionRow
import ir.kharjyar.app.ui.components.SkinCard
import androidx.compose.material.icons.filled.SwapHoriz
import ir.kharjyar.app.ui.components.EmbossedText
import ir.kharjyar.app.ui.theme.LocalAppSkin

@Composable
fun LiveMarketGlass(unit:ir.kharjyar.app.core.money.MoneyUnit,onOpenMarket:()->Unit) {
    val scope=rememberCoroutineScope();val context=LocalContext.current;var expanded by remember{mutableStateOf(false)};var panelVisible by remember{mutableStateOf(false)};var refreshKey by remember{mutableStateOf(0)};var loading by remember{mutableStateOf(false)};var gold by remember{mutableStateOf<Long?>(null)};var dollar by remember{mutableStateOf<Long?>(null)};var previousGold by remember{mutableStateOf<Long?>(null)};var previousDollar by remember{mutableStateOf<Long?>(null)};var failed by remember{mutableStateOf(false)};var stale by remember{mutableStateOf(false)};var updatedAt by remember{mutableStateOf<Long?>(null)}
    val arrowRotation by animateFloatAsState(if(expanded)180f else 0f,animationSpec=tween(550),label="marketArrow")
    val darkMarket=MaterialTheme.colorScheme.background.luminance()<.5f
    val panelBase=if(darkMarket)Color(0xFF0B101B) else Color(0xFFF9FAFF)
    val muted=if(darkMarket)Color(0xFF9196A4) else Color(0xFF626978)
    // فاصله کافی از دکمه تا پنجره؛ خود پنجره دیگر تمام ارتفاع صفحه را نمی‌گیرد
    // تا سیستم‌عامل برای جا دادن آن، پنجره را به بالا و روی دکمه منتقل نکند.
    val marketBarGapPx=with(LocalDensity.current){10.dp.roundToPx()}
    fun closePanel(){scope.launch{panelVisible=false;kotlinx.coroutines.delay(420);expanded=false}}
    LaunchedEffect(expanded,refreshKey){if(!expanded)return@LaunchedEffect;panelVisible=true;loading=true;failed=false;val cachedGold=ir.kharjyar.app.assets.MarketPriceCache.read(context,"GOLD18");val cachedDollar=ir.kharjyar.app.assets.MarketPriceCache.read(context,"USD");if(gold==null)gold=cachedGold?.valueRial;if(dollar==null)dollar=cachedDollar?.valueRial;coroutineScope{val g=async{ir.kharjyar.app.assets.GoldPriceService.gram18Rial()};val d=async{ir.kharjyar.app.assets.GoldPriceService.dollarRial()};val newGold=g.await();val newDollar=d.await();val now=System.currentTimeMillis();if(gold!=null&&newGold!=null)previousGold=gold;if(dollar!=null&&newDollar!=null)previousDollar=dollar;if(newGold!=null){gold=newGold;ir.kharjyar.app.assets.MarketPriceCache.write(context,"GOLD18",newGold,now)};if(newDollar!=null){dollar=newDollar;ir.kharjyar.app.assets.MarketPriceCache.write(context,"USD",newDollar,now)};failed=newGold==null||newDollar==null;stale=failed;updatedAt=if(stale)listOfNotNull(if(newGold==null)cachedGold?.updatedAt else now,if(newDollar==null)cachedDollar?.updatedAt else now).minOrNull() else now};loading=false}
    Surface(modifier=Modifier.clickable{if(expanded)closePanel()else expanded=true},color=MaterialTheme.colorScheme.surface.copy(alpha=.78f),shape=RoundedCornerShape(50),border=BorderStroke(1.dp,MaterialTheme.colorScheme.primary.copy(alpha=.30f)),tonalElevation=5.dp,shadowElevation=5.dp){Row(Modifier.padding(horizontal=10.dp,vertical=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){Icon(Icons.Filled.ShowChart,null,tint=MaterialTheme.colorScheme.primary,modifier=Modifier.size(16.dp));Text("نبض بازار",fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelMedium);Icon(Icons.Filled.ExpandMore,null,modifier=Modifier.size(16.dp).graphicsLayer(rotationZ=arrowRotation))}}
    if(expanded)Popup(popupPositionProvider=object:PopupPositionProvider{override fun calculatePosition(anchorBounds:androidx.compose.ui.unit.IntRect,windowSize:IntSize,layoutDirection:LayoutDirection,popupContentSize:IntSize)=IntOffset(0,anchorBounds.bottom+marketBarGapPx)},onDismissRequest={closePanel()},properties=PopupProperties(focusable=true,dismissOnBackPress=true,dismissOnClickOutside=true)){
      // wrapContentHeight مهم است: fillMaxSize باعث می‌شد Popup برای جا شدن در صفحه
      // به بالای anchor هل داده شود و دکمه «نبض بازار» را بپوشاند.
      Box(Modifier.fillMaxWidth().wrapContentHeight().padding(horizontal=8.dp),contentAlignment=Alignment.TopCenter){
       AnimatedVisibility(panelVisible,enter=expandVertically(expandFrom=Alignment.Top,animationSpec=tween(620))+fadeIn(tween(500)),exit=shrinkVertically(shrinkTowards=Alignment.Top,animationSpec=tween(420))+fadeOut(tween(350))){
        Box(Modifier.fillMaxWidth(.86f).shadow(14.dp,RoundedCornerShape(25.dp),ambientColor=Color(0xFFFF4EA3).copy(.20f),spotColor=Color(0xFF45E4E0).copy(.18f)).clip(RoundedCornerShape(25.dp)).background(panelBase.copy(alpha=if(darkMarket).97f else .98f)).background(Brush.linearGradient(listOf(Color(0x12FF3D91),Color.Transparent,Color(0x124DE8E2)))).border(1.3.dp,Brush.linearGradient(listOf(Color(0xFFFF4EA3),Color(0xFF813C79),Color(0xFF45E4E0))),RoundedCornerShape(25.dp)).clickable{}.padding(horizontal=11.dp,vertical=7.dp)){
          Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
           ModernMarketEntryButton(dark=darkMarket,onClick={expanded=false;onOpenMarket()})

           if(loading)LinearProgressIndicator(Modifier.fillMaxWidth(.72f),color=Color(0xFF55D9D5),trackColor=muted.copy(.10f))
           CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){PremiumMarketTile("دلار آزاد","هر دلار",dollar,previousDollar,unit,Color(0xFF35BDB9),"\$",Modifier.weight(1f),darkMarket);PremiumMarketTile("طلای ۱۸ عیار","هر گرم",gold,previousGold,unit,Color(0xFFD4A526),"Au",Modifier.weight(1f),darkMarket)}}
           if(failed)Text(if(gold!=null||dollar!=null)"دسترسی تازه ممکن نشد؛ آخرین قیمت ذخیره‌شده نمایش داده می‌شود." else "دریافت نرخ‌ها ممکن نشد؛ اینترنت را بررسی کنید.",color=Color(0xFFFF506C),style=MaterialTheme.typography.bodySmall)
           Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){Icon(Icons.Filled.Refresh,"به‌روزرسانی",tint=if(stale)Color(0xFFFF506C)else muted,modifier=Modifier.size(20.dp).clip(CircleShape).clickable(enabled=!loading){refreshKey++}.padding(2.dp));Text("آخرین بروزرسانی: ${updatedAt?.let{PersianDate.formatDateTime(it)}?:"—"}",color=if(stale)Color(0xFFFF506C)else muted,style=MaterialTheme.typography.labelSmall)}
          }
         }
        }
       }
      }
    }

@Composable
private fun ModernMarketEntryButton(dark:Boolean,onClick:()->Unit){
 val shape=RoundedCornerShape(18.dp)
 val deep=if(dark)Color(0xFF111827) else Color(0xFFF5F7FF)
 val title=if(dark)Color.White else Color(0xFF182034)
 Box(
  Modifier.fillMaxWidth().height(58.dp)
   .shadow(9.dp,shape,ambientColor=Color(0xFF4DE4DE).copy(.22f),spotColor=Color(0xFFFF5BA8).copy(.18f))
   .clip(shape)
   .background(Brush.horizontalGradient(listOf(Color(0xFF0E6F78).copy(if(dark).72f else .18f),deep,Color(0xFF8B285F).copy(if(dark).62f else .14f))))
   .border(1.dp,Brush.horizontalGradient(listOf(Color(0xFF55E7DF).copy(.78f),Color.White.copy(.12f),Color(0xFFFF6EAE).copy(.72f))),shape)
   .clickable(onClick=onClick)
   .padding(horizontal=10.dp),
  contentAlignment=Alignment.Center
 ){
  // لکه‌های نور ثابت، بدون انیمیشن دائمی و مصرف باتری اضافه.
  Box(Modifier.align(Alignment.CenterStart).size(72.dp).background(Brush.radialGradient(listOf(Color(0xFF55E7DF).copy(.13f),Color.Transparent)),CircleShape))
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(Color(0xFF42D8D2),Color(0xFF186E86)))).border(1.dp,Color.White.copy(.34f),RoundedCornerShape(13.dp)),contentAlignment=Alignment.Center){
     Icon(Icons.Filled.QueryStats,"ورود به صفحه نبض بازار",tint=Color.White,modifier=Modifier.size(23.dp))
    }
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(1.dp)){
     Text("مشاهده کامل نبض بازار",color=title,fontWeight=FontWeight.Black,style=MaterialTheme.typography.bodyMedium,maxLines=1)
     Text("طلا، سکه و ارز در یک نگاه",color=title.copy(.65f),style=MaterialTheme.typography.labelSmall,maxLines=1)
    }
    Box(Modifier.size(32.dp).clip(CircleShape).background(Color(0xFFFF5EA8).copy(if(dark).20f else .13f)).border(1.dp,Color(0xFFFF77B5).copy(.50f),CircleShape),contentAlignment=Alignment.Center){
     Icon(Icons.Filled.ArrowOutward,null,tint=Color(0xFFFF77B5),modifier=Modifier.size(17.dp))
    }
   }
  }
 }
}

internal fun marketChangePercent(value:Long?,previous:Long?):Double?=if(value!=null&&previous!=null&&previous>0)(value.toDouble()-previous.toDouble())*100.0/previous.toDouble() else null
internal fun marketChangeLabel(change:Double?):String?=when{change==null->null;change==0.0->"بدون تغییر";else->{val decimals=if(kotlin.math.abs(change)<0.01)4 else 2;val number=String.format(java.util.Locale.US,"%.${decimals}f",kotlin.math.abs(change));Digits.toPersian((if(change>0)"↗  +" else "↘  −")+number+"٪")}}
@Composable private fun PremiumMarketTile(title:String,subtitle:String,value:Long?,previous:Long?,unit:ir.kharjyar.app.core.money.MoneyUnit,accent:Color,symbol:String,modifier:Modifier=Modifier,dark:Boolean=true){
 val change=marketChangePercent(value,previous);val positive=change!=null&&change>0;val negative=change!=null&&change<0;val trend=when{positive->Color(0xFF28B965);negative->Color(0xFFE94361);else->Color(0xFF7E8796)};val tile=if(dark)Color(0xFF101722)else Color(0xFFFFFFFF);val main=if(dark)Color(0xFFF6F2F6)else Color(0xFF202633);val secondary=if(dark)Color(0xFF9CA3AF)else Color(0xFF697181)
 Surface(modifier=modifier,shape=RoundedCornerShape(16.dp),color=tile.copy(alpha=if(dark).98f else 1f),border=BorderStroke(1.3.dp,accent.copy(alpha=.58f)),shadowElevation=3.dp){Column(Modifier.background(Brush.verticalGradient(listOf(accent.copy(.08f),Color.Transparent))).padding(7.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)){
  Box(Modifier.size(39.dp).shadow(6.dp,CircleShape,ambientColor=accent.copy(.5f),spotColor=accent.copy(.4f)).background(Brush.radialGradient(listOf(accent.copy(.90f),accent.copy(.38f),if(dark)Color(0xFF18222E)else Color(0xFFE9EEF4))),CircleShape).border(2.dp,accent.copy(.62f),CircleShape),contentAlignment=Alignment.Center){Text(symbol,color=if(symbol=="Au")Color(0xFFFFDF72)else Color(0xFFE5FFFF),fontWeight=FontWeight.Black,style=MaterialTheme.typography.titleSmall)}
  Text(title,color=main,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.bodyMedium,textAlign=TextAlign.Center);Text(subtitle,color=secondary,style=MaterialTheme.typography.labelSmall,maxLines=1)
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){HorizontalDivider(Modifier.weight(1f),color=secondary.copy(.16f));Box(Modifier.padding(horizontal=6.dp).size(6.dp).background(accent,CircleShape));HorizontalDivider(Modifier.weight(1f),color=secondary.copy(.16f))}
  Text(value?.let{Money.format(it,unit)}?:"—",color=accent,fontWeight=FontWeight.Black,style=MaterialTheme.typography.bodyMedium,maxLines=1)
  Surface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(9.dp),color=trend.copy(alpha=.09f),border=BorderStroke(1.dp,trend.copy(alpha=.28f))){Column(Modifier.padding(vertical=4.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(marketChangeLabel(change)?:"نرخ لحظه‌ای",color=trend,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelMedium);Text(if(change==null)"دریافت آنلاین" else "از بروزرسانی قبل",color=trend.copy(.78f),style=MaterialTheme.typography.labelSmall)}}
 }}
}

// A non-null wrapper distinguishes the all-accounts card from the default-account scope.
private data class RecentAccountScope(val accountId: Long?)

internal fun nextDashboardRecentFilter(current: Int, currentAccountId: Long?, pressed: Int, pressedAccountId: Long?): Int =
    if (currentAccountId == pressedAccountId && current == pressed) 0 else pressed

/** The DAO supplies newest-first, non-deleted rows; scope and direction must be applied before the limit. */
internal fun dashboardRecentRows(transactions: List<TransactionEntity>, accountId: Long?, filter: Int): List<TransactionEntity> {
    val accountRecent = if (accountId == null) transactions else transactions.filter { it.accountId == accountId }
    return when (filter) {
        1 -> accountRecent.filter { it.direction == ir.kharjyar.app.data.db.TxDirection.DEPOSIT }
        2 -> accountRecent.filter { it.direction == ir.kharjyar.app.data.db.TxDirection.WITHDRAW }
        else -> accountRecent
    }.take(8)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DashboardScreen(viewModel: AppViewModel, nav: NavHostController) {
    val settings by viewModel.settings.collectAsState()
    val summary by viewModel.monthSummary.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val reviewCount by viewModel.reviewCount.collectAsState()
    val allTx by viewModel.allTransactions.collectAsState()
    val bankBalances by viewModel.bankBalances.collectAsState()
    val scopedTx by viewModel.scopedTransactions.collectAsState()
    val defaultAccount by viewModel.defaultAccount.collectAsState()
    val skin = LocalAppSkin.current
    // از تنظیمات خوانده می‌شود تا با رفتن به صفحه دیگر و برگشتن حفظ شود
    val amountVisible = settings.amountsVisible
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val backupPrefs = remember(context) { context.getSharedPreferences("backup_reminder", android.content.Context.MODE_PRIVATE) }
    var showBackupReminder by remember {
        val now = System.currentTimeMillis()
        val firstSeen = backupPrefs.getLong("first_seen", 0L).takeIf { it > 0 } ?: now.also {
            backupPrefs.edit().putLong("first_seen", it).apply()
        }
        val lastBackup = backupPrefs.getLong("last_backup", 0L).takeIf { it > 0 } ?: firstSeen
        val postponedUntil = backupPrefs.getLong("postponed_until", 0L)
        mutableStateOf(now - lastBackup >= 30L * 24 * 60 * 60 * 1000 && now >= postponedUntil)
    }
    var showHomeVoice by remember { mutableStateOf(false) }
    if (showHomeVoice) VoiceCaptureDialog(
        onResult = { spoken ->
            showHomeVoice = false
            val command = HomeVoiceSettingsPolicy.parse(spoken)
            if (command == null) {
                viewModel.prepareHomeVoiceCommand(spoken)
                nav.navigate("quickAdd")
            } else scope.launch {
                try {
                    when (command) {
                        is SettingsCommand.Theme -> {
                            val current = viewModel.settings.value.palette
                            val minimal = setOf(Palette.MINIMAL_DAY, Palette.MINIMAL_NIGHT)
                            val next = command.palette ?: Palette.entries.filter { it != current && !(current in minimal && it in minimal) }.random()
                            viewModel.settingsRepo.setPalette(next)
                        }
                        is SettingsCommand.Brightness -> viewModel.settingsRepo.setThemeMode(command.mode)
                        is SettingsCommand.AmountsVisibility -> {
                            if (!viewModel.settingsRepo.setAmountsVisible(command.visible))
                                snackbar.showSnackbar("تنظیم ذخیره شد، اما بروزرسانی ویجت ناموفق بود")
                        }
                        is SettingsCommand.Currency -> viewModel.settingsRepo.setMoneyUnit(command.unit)
                        is SettingsCommand.Font -> viewModel.settingsRepo.setAppFontScale(command.exact ?: (viewModel.settings.value.appFontScale + command.delta))
                        else -> Unit // The policy never returns non-settings commands.
                    }
                } catch (cancelled: CancellationException) { throw cancelled }
                  catch (_: Exception) { snackbar.showSnackbar("تغییر تنظیمات انجام نشد؛ دوباره تلاش کنید.") }
            }
        },
        onDismiss = { showHomeVoice = false },
        onError = { error ->
            showHomeVoice = false
            val message = if (error == "گفتار آفلاین شناسایی نشد؛ دوباره تلاش کنید.") "منظورت را متوجه نشدم، دوباره بفرمایید" else error
            scope.launch { snackbar.showSnackbar(message) }
        },
        startEngine = VoiceEngine.VOSK,
        allowEngineSwitch = false
    )
    var pendingBalanceAccount by remember { mutableStateOf<ir.kharjyar.app.data.db.AccountEntity?>(null) }
    var greenBalanceAccounts by remember { mutableStateOf(setOf<Long>()) }
    val greenBalanceTimers = remember { mutableMapOf<Long, Job>() }
    var refreshingBalanceAccounts by remember { mutableStateOf(setOf<Long>()) }
    var timedMessageJob by remember { mutableStateOf<Job?>(null) }
    fun clearGreen(accountId: Long) {
        greenBalanceTimers.remove(accountId)?.cancel()
        greenBalanceAccounts = greenBalanceAccounts - accountId
    }
    fun timedMessage(message:String){
        timedMessageJob?.cancel()
        snackbar.currentSnackbarData?.dismiss()
        timedMessageJob = scope.launch {
            val showing = launch { snackbar.showSnackbar(message, duration=SnackbarDuration.Indefinite) }
            delay(5_000)
            showing.cancel()
        }
    }
    // Never revive a previous green indication after the two values have diverged.
    LaunchedEffect(accounts, allTx, bankBalances) {
        greenBalanceAccounts.toList().forEach { id ->
            val account = accounts.firstOrNull { it.id == id }
            val estimate = account?.let { AccountBalance.estimate(it, allTx).rial }
            val smsBalance = bankBalances.firstOrNull { it.accountId == id }?.balanceRial
            if (compareBalances(estimate, smsBalance) != BalanceComparison.MATCH) clearGreen(id)
        }
    }
    fun refreshBankBalance(account:ir.kharjyar.app.data.db.AccountEntity){
        scope.launch {
            val startedAt = android.os.SystemClock.elapsedRealtime()
            try {
                val sms=ir.kharjyar.app.core.sms.BankBalanceRefreshService.latest(context,account,viewModel.repo.accountDao.allOnce(),viewModel.repo.accountDao.allSenders())
                if(sms==null){timedMessage("پیام بانکی منطبق با شماره این حساب پیدا نشد");return@launch}
                viewModel.repo.saveBalanceSnapshotIfNewer(account.id,sms)
                // Compare the actual stored snapshot (the scanned SMS may be older) to fresh DB data.
                val comparison = viewModel.repo.db.withTransaction {
                    val currentAccount = viewModel.repo.accountDao.byId(account.id)
                    val estimate = currentAccount?.let { AccountBalance.estimate(it, viewModel.repo.txDao.allOnce()).rial }
                    val storedSms = viewModel.repo.db.bankBalanceSnapshotDao().byAccount(account.id)
                    compareBalances(estimate, storedSms?.balanceRial)
                }
                clearGreen(account.id)
                when (comparison) {
                    BalanceComparison.MATCH -> {
                        greenBalanceAccounts = greenBalanceAccounts + account.id
                        greenBalanceTimers[account.id] = launch {
                            delay(30_000)
                            greenBalanceAccounts = greenBalanceAccounts - account.id
                            greenBalanceTimers.remove(account.id)
                        }
                        timedMessage("مانده بروز است")
                    }
                    BalanceComparison.MISMATCH -> timedMessage("مانده برنامه دارای مغایرت است")
                    BalanceComparison.UNKNOWN -> timedMessage("مانده برنامه نامشخص است؛ امکان مقایسه نیست")
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                timedMessage("خواندن موجودی پیامکی انجام نشد؛ دوباره تلاش کنید")
            } finally {
                try {
                    // حتی اسکن سریع نیز فرصتی برای دیده شدن بازخورد کلیک دارد.
                    delay((700L - (android.os.SystemClock.elapsedRealtime() - startedAt)).coerceAtLeast(0L))
                } finally {
                    refreshingBalanceAccounts=refreshingBalanceAccounts-account.id
                }
            }
        }
    }
    val smsPermission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        pendingBalanceAccount?.let { account ->
            if(granted) refreshBankBalance(account)
            else { refreshingBalanceAccounts=refreshingBalanceAccounts-account.id;timedMessage("برای بروزرسانی موجودی، دسترسی پیامک لازم است") }
        }
        pendingBalanceAccount=null
    }
    fun requestBalanceRefresh(account:ir.kharjyar.app.data.db.AccountEntity){
        if(account.id in refreshingBalanceAccounts || pendingBalanceAccount != null) return
        refreshingBalanceAccounts=refreshingBalanceAccounts+account.id
        if(ContextCompat.checkSelfPermission(context,Manifest.permission.READ_SMS)==PackageManager.PERMISSION_GRANTED)refreshBankBalance(account)
        else{pendingBalanceAccount=account;smsPermission.launch(Manifest.permission.READ_SMS)}
    }
    // فیلتر فهرست «تراکنش‌های اخیر» با زدن چیپ واریز/برداشت روی کارت‌ها
    // ۰ = همه، ۱ = فقط واریزها، ۲ = فقط برداشت‌ها
    var recentFilter by remember { mutableStateOf(0) }
    var recentAccountScope by remember { mutableStateOf<RecentAccountScope?>(null) }
    val recentAccountId = recentAccountScope?.let { it.accountId } ?: if (recentAccountScope == null) defaultAccount?.id else null
    LaunchedEffect(defaultAccount?.id) { recentAccountScope = null; recentFilter = 0 }
    LaunchedEffect(accounts, recentAccountScope) {
        val accountId = recentAccountScope?.accountId
        if (accountId != null && accounts.none { it.id == accountId && !it.archived }) {
            recentAccountScope = null
            recentFilter = 0
        }
    }
    fun toggleRecentFilter(accountId: Long?, filter: Int) {
        // Read state at click time so rapid repeated taps also toggle correctly.
        val activeAccountId = if (recentAccountScope == null) defaultAccount?.id else recentAccountScope?.accountId
        recentFilter = nextDashboardRecentFilter(recentFilter, activeAccountId, filter, accountId)
        recentAccountScope = RecentAccountScope(accountId)
    }
    val shownRecent = remember(allTx, recentAccountId, recentFilter) {
        dashboardRecentRows(allTx, recentAccountId, recentFilter)
    }
    var pendingDelete by remember { mutableStateOf<ir.kharjyar.app.data.db.TransactionEntity?>(null) }

    /** حذف تراکنش از فهرست «اخیر» با امکان بازگرداندن. */
    fun deleteWithUndo(items: List<ir.kharjyar.app.data.db.TransactionEntity>) {
        scope.launch {
            viewModel.repo.trashTransactions(items.map { it.id })
            val res = snackbar.showSnackbar(
                message = "تراکنش به سطل زباله منتقل شد",
                actionLabel = "بازگرداندن",
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) viewModel.repo.restoreTransactions(items.map { it.id })
        }
    }

    pendingDelete?.let { tx ->
        TransferDeletionDialog(selected = listOf(tx), all = allTx, onDismiss = { pendingDelete = null }) { items ->
            pendingDelete = null
            deleteWithUndo(items)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        // پیام‌های کوتاه (مثل «شماره کارت کپی شد») بالاتر از دکمه گرد ثبت
        // تراکنش می‌نشینند تا پشت آن پنهان نشوند.
        snackbarHost = {
            Box(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                GlassSnackbarHost(snackbar)
            }
        },
        modifier = Modifier.imePadding(),
        // نوار بالا/پایین سیستم یک‌بار در AppRoot اعمال شده؛ تکرارش اینجا باعث
        // حاشیه مرده در بالای صفحه و بالای دکمه‌های پایین می‌شد.
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { padding ->
        // انیمیشن ورود فقط برای نخستین نمایش صفحه؛ ردیف‌هایی که حین اسکرول
        // ساخته می‌شوند بدون تأخیر ظاهر می‌شوند.
        ScreenEnterAnimation {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                // کلیک روی هر جای صفحه به‌جز خود ردیف‌ها و چیپ‌ها (که کلیک را
                // مصرف می‌کنند)، فیلتر واریز/برداشت را برمی‌دارد
                .pointerInput(recentFilter) {
                    if (recentFilter != 0) {
                        detectTapGestures { recentFilter = 0 }
                    }
                },
            // بدون فاصله مرده: کارت اصلی درست زیر نوار بالایی و فهرست تا خط نوار پایین
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val budgetToday = PersianDate.today()
            val monthLimit = settings.monthlyBudgets[budgetToday.year.toLong() * 100 + budgetToday.month]
            val monthExpense = ir.kharjyar.app.core.report.monthSummary(allTx, budgetToday).expense
            if (monthLimit != null && monthExpense.toDouble() / monthLimit >= 0.8) item {
                SkinCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        val message = when { monthExpense > monthLimit -> "از بودجه ماه عبور کرده‌اید"; monthExpense == monthLimit -> "به سقف بودجه ماه رسیده‌اید"; else -> "هشدار: به سقف بودجه ماه نزدیک شده‌اید" }
                        Text(message, style=MaterialTheme.typography.titleSmall, color=MaterialTheme.colorScheme.error)
                        if (amountVisible) Text("${Money.format(monthExpense,settings.moneyUnit)} از ${Money.format(monthLimit,settings.moneyUnit)}", style=MaterialTheme.typography.bodySmall)
                        TextButton(onClick={nav.navigate("reports")}) { Text("بررسی گزارش بودجه") }
                    }
                }
            }
            if (showBackupReminder) item {
                SkinCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("یادآوری بکاپ", style = MaterialTheme.typography.titleSmall, color = skin.onBackdrop)
                        Text("مدتی از آخرین بکاپ گذشته است. فایل رمزدار را خارج از این گوشی نگه دارید.", style = MaterialTheme.typography.bodySmall, color = skin.onBackdrop)
                        Row {
                            TextButton(onClick = { showBackupReminder = false; nav.navigate("backup") }) { Text("بکاپ و راهنما") }
                            TextButton(onClick = {
                                backupPrefs.edit().putLong("postponed_until", System.currentTimeMillis() + 7L * 24 * 60 * 60 * 1000).apply()
                                showBackupReminder = false
                            }) { Text("هفته بعد") }
                        }
                    }
                }
            }
            // ---------- کیف پول: خلاصه ماه و کارت‌های بانکی در یک نوار ----------
            // قبلاً «کارت خلاصه» و «ردیف حساب‌ها» دو بخش جدا و زیر هم بودند و صفحه
            // را شلوغ می‌کردند. حالا یک نوار افقی است: صفحه نخست خلاصه همه حساب‌ها،
            // و بعد از آن هر حساب یک کارت با خلاصه واریز/برداشت خودش.
            if (settings.showHomeSummaryCard || accounts.any { !it.archived }) item {
                val order=settings.dashboardAccountOrder
                val active = accounts.filter { !it.archived }.sortedBy { a -> order.indexOf(a.id).let { if(it<0) Int.MAX_VALUE else it } }
                // با تغییر خودکار عنوان ماه در نیمه‌شب، بازه کارت‌های حساب نیز نوسازی می‌شود.
                val monthRange = remember(summary.monthTitle) { viewModel.repo.currentPersianMonthRange() }
                val wholeRange = summary.range == AppViewModel.SummaryRange.ALL
                // خلاصه هر حساب (یا همه حساب‌ها) با همان بازه‌ای که کاربر انتخاب کرده
                fun rangeSummary(accountId: Long?) =
                    if (wholeRange) TxSummarizer.summarize(allTx, accountId)
                    else TxSummarizer.summarize(allTx, accountId, monthRange.first, monthRange.second)

                // همه کارت‌ها در Row نگه داشته می‌شوند؛ بنابراین پیمایش خودکار حین
                // نگه‌داشتن کارت، آیتم مبدأ را dispose و gesture را لغو نمی‌کند.
                val rowState = rememberScrollState()
                val peek = 22.dp
                val pageWidth = (LocalConfiguration.current.screenWidthDp.dp - 32.dp - peek * 2)
                    .coerceAtLeast(180.dp)
                // ارتفاع کارت با fontScale رشد می‌کند؛ در نتیجه بزرگ‌کردن فونت، نوارهای
                // مانده/واریز/برداشت را از پایین کارت بیرون نمی‌راند یا clip نمی‌کند.
                val accountFontScale=LocalDensity.current.fontScale
                val compactAccountCardHeight = (330f + (accountFontScale-1f).coerceAtLeast(0f)*190f).dp
                val accountCarouselHeight = compactAccountCardHeight + 10.dp
                val dashboardLayoutDirection = LocalLayoutDirection.current
                // وضعیت جابه‌جایی تا زمان رهاکردن ثابت می‌ماند؛ ترتیب فقط در پایان ذخیره می‌شود.
                var draggingId by remember { mutableStateOf<Long?>(null) }
                var dragOriginIndex by remember { mutableStateOf(-1) }
                var dragTargetIndex by remember { mutableStateOf(-1) }
                var floatingX by remember { mutableStateOf(0f) }
                var floatingY by remember { mutableStateOf(0f) }
                var accountAutoScrollEdge by remember { mutableStateOf(0) }
                var accountAutoScrollJob by remember { mutableStateOf<Job?>(null) }
                // مانند کارت‌های پلاک: مقصد مستقیماً از فاصله تجمعی drag محاسبه می‌شود
                // و کارت‌های بین مبدأ و مقصد زنده و نرم به خانه خالی حرکت می‌کنند.
                // مختصات فیزیکی slot هر کارت؛ محاسبه مقصد بر پایه موقعیت واقعی است،
                // بنابراین در RTL و LTR و با عبور از چند کارت یکسان رفتار می‌کند.
                val accountCardX = remember { mutableMapOf<Long, Float>() }
                val accountCardWidth = remember { mutableMapOf<Long, Float>() }
                // ناحیه فعال‌سازی تقریباً از مرکز آخرین کارت قابل‌دیدن شروع می‌شود؛
                // گام کوچک ۷dp پیمایش را آهسته و قابل‌کنترل نگه می‌دارد.
                val accountAutoScrollEdgePx = with(LocalDensity.current) { 96.dp.toPx() }
                val accountAutoScrollStepPx = with(LocalDensity.current) { 7.dp.toPx() }
                val dashboardWindowWidthPx = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
                // Compose عرض کارت و فاصله را جداگانه به پیکسل صحیح گرد می‌کند. اگر مجموع
                // dp را یک‌جا با toPx تبدیل کنیم، اختلاف نیم/یک پیکسلی در هر صفحه جمع
                // می‌شود و پس از چند رفت‌وبرگشت مرکز کارت به‌تدریج جابه‌جا خواهد شد.
                val accountSnapStepPx = with(LocalDensity.current) {
                    (pageWidth.roundToPx() + 10.dp.roundToPx()).toFloat()
                }
                // بعد از پایان هر fling/drag معمولی، ردیف دقیقاً روی نزدیک‌ترین کارت می‌ایستد؛
                // بنابراین در حالت سکون هیچ‌گاه دو کارت نصفه قاب اصلی را اشغال نمی‌کنند.
                LaunchedEffect(rowState,accountSnapStepPx){
                    coroutineScope {
                        var snapJob: Job? = null
                        snapshotFlow { rowState.isScrollInProgress to draggingId }.distinctUntilChanged().collect { (scrolling, dragging) ->
                            if (dragging != null) snapJob?.cancel()
                            if (!scrolling && dragging == null && accountSnapStepPx > 0f) {
                                val nearest=(kotlin.math.round(rowState.value/accountSnapStepPx)*accountSnapStepPx).toInt().coerceIn(0,rowState.maxValue)
                                if(kotlin.math.abs(rowState.value-nearest)>1) {
                                    // A new gesture may cancel this animation; it must not cancel the observer.
                                    snapJob?.cancel()
                                    snapJob=launch { rowState.animateScrollTo(nearest,animationSpec=tween(420)) }
                                }
                            }
                        }
                    }
                }

                EnterCard(0) {
                    Row(
                        modifier = Modifier
                            .height(accountCarouselHeight)
                            .animateContentSize(animationSpec=tween(320))
                            .horizontalScroll(rowState)
                            .padding(horizontal = peek),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // ----- صفحه نخست: خلاصه همه حساب‌ها -----
                        if (settings.showHomeSummaryCard) {
                            val total = rangeSummary(null)
                            val totalRial = active.sumOf { acc -> AccountBalance.estimate(acc, allTx).rial ?: 0L }
                            HeroCard(
                                modifier = Modifier
                                    .width(pageWidth)
                                    .height(compactAccountCardHeight)
                                    .clickable {
                                        recentAccountScope = null; recentFilter = 0
                                        scope.launch { viewModel.settingsRepo.setDefaultAccount(null) }
                                    },
                                neon = true
                            ) {
                                // بدنه کارت اصلی دقیقاً تمام ابعاد همان قاب ۲۳۰dp کارت‌های حساب را
                                // پر می‌کند؛ HeroCard در حالت wrap-content در بعضی تم‌ها کوتاه‌تر دیده می‌شد.
                                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // عنوان، خودش کلید تغییر بازه است: «این ماه ⇄ همه»
                                        Row(
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { viewModel.toggleSummaryRange() }
                                                .padding(end = 6.dp, top = 2.dp, bottom = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            EmbossedText(
                                                "خلاصه ${summary.monthTitle}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = skin.onHero,
                                                maxLines = 1
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                Icons.Filled.SwapHoriz,
                                                contentDescription = "تغییر بازه",
                                                tint = skin.onHero.copy(alpha = 0.85f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        // نشان «همه حساب‌ها»: با زدنش فیلتر حساب برداشته می‌شود
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(heroChipBg(skin))
                                                .border(1.dp, skin.onHero.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (defaultAccount == null) {
                                                Icon(
                                                    Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = skin.onHero,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                            }
                                            Text(
                                                "همه حساب‌ها",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = skin.onHero,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        // دکمه چشم برای پنهان/نمایش مبلغ
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(heroChipBg(skin))
                                                .border(1.dp, skin.onHero.copy(alpha = 0.28f), CircleShape)
                                                .clickable { scope.launch { viewModel.settingsRepo.setAmountsVisible(!amountVisible) } },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                if (amountVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                                contentDescription = if (amountVisible) "پنهان کردن مبلغ" else "نمایش مبلغ",
                                                tint = skin.onHero,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            EmbossedText(
                                                if (amountVisible) Money.format(total.netRial, settings.moneyUnit) else "••••••••",
                                                style = MaterialTheme.typography.headlineMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = skin.onHero,
                                                maxLines = 1,
                                                depth = 1.25f
                                            )
                                            Text(
                                                if (summary.range == AppViewModel.SummaryRange.MONTH) "خالص این ماه" else "خالص همه تراکنش‌ها",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = skin.onHero.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                    // مجموع مانده حساب‌ها، همان چیزی که پیش‌تر کارت جدا داشت
                                    if (active.isNotEmpty()) {
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            "مجموع مانده برآوردی ${Digits.toPersian(active.size.toString())} حساب: " +
                                                (if (amountVisible) Money.format(totalRial, settings.moneyUnit) else "••••••"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = skin.onHero.copy(alpha = 0.9f),
                                            maxLines = 1
                                        )
                                    }
                                    if (summary.hasDataOutsideRange) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            "در این ماه تراکنشی نیست؛ برای دیدن همه، روی عنوان بزنید.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = skin.onHero.copy(alpha = 0.85f)
                                        )
                                    }
                                    if (total.pendingCount > 0) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            "به‌جز ${Digits.toPersian(total.pendingCount.toString())} مورد تأییدنشده (در جمع بالا حساب نشده)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = skin.onHero.copy(alpha = 0.8f)
                                        )
                                    }
                                    // دقیقاً مانند کارت‌های حساب، دو نوار هم‌اندازه به پایین کارت می‌چسبند.
                                    Spacer(Modifier.weight(1f))
                                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                        CompactAccountFlow("واریز",if(amountVisible)Money.format(total.incomeRial,settings.moneyUnit)else "••••",skin.incomeColor,Icons.Filled.SouthWest,Modifier.weight(1f),selected=recentAccountId==null&&recentFilter==1,onClick={toggleRecentFilter(null,1)})
                                        CompactAccountFlow("برداشت",if(amountVisible)Money.format(total.expenseRial,settings.moneyUnit)else "••••",skin.expenseColor,Icons.Filled.NorthEast,Modifier.weight(1f),selected=recentAccountId==null&&recentFilter==2,onClick={toggleRecentFilter(null,2)})
                                    }
                                }
                            }

                        }
                        // ----- صفحه‌های بعدی: هر حساب یک کارت، با خلاصه خودش -----
                        active.forEachIndexed { idx, account ->
                            val isDragging = draggingId == account.id
                            // پیش‌نمایش زنده ترتیب: کارت درگ‌شده از آرایه برداشته و در مقصد
                            // موقت قرار می‌گیرد؛ هر کارت زیر مسیر فوراً به slot خالی قبلی می‌لغزد.
                            val previewIds = active.map { it.id }.toMutableList().also { ids ->
                                if (draggingId != null && dragOriginIndex in ids.indices && dragTargetIndex in ids.indices) {
                                    ids.removeAt(dragOriginIndex)
                                    ids.add(dragTargetIndex, draggingId!!)
                                }
                            }
                            val previewIndex = previewIds.indexOf(account.id)
                            val targetSlotId = active.getOrNull(previewIndex)?.id
                            val liveShiftPx = if (draggingId == null || isDragging || targetSlotId == null) 0f
                                else (accountCardX[targetSlotId] ?: 0f) - (accountCardX[account.id] ?: 0f)
                            val neighborOffset by animateFloatAsState(
                                targetValue = liveShiftPx,
                                animationSpec = tween(durationMillis = 620),
                                label = "accountNeighborSettleLikeVehicle"
                            )
                            val est = AccountBalance.estimate(account, allTx)
                            val accSum = rangeSummary(account.id)
                            val isCash = account.accountType == ir.kharjyar.app.data.db.AccountType.CASH
                            val bankSnapshot = bankBalances.firstOrNull { it.accountId == account.id }
                            // A stored SMS is a historical snapshot; its date remains visible below.
                            val hasDiscrepancy = !isCash && compareBalances(est.rial, bankSnapshot?.balanceRial) == BalanceComparison.MISMATCH
                            val balanceDisplayUnit = Money.comparisonDisplayUnit(est.rial, bankSnapshot?.balanceRial, settings.moneyUnit)
                            // رنگ متن روی کارت، مثل خود BankCard از روشنایی رنگ حساب می‌آید
                            val onCard = if (account.accountType == ir.kharjyar.app.data.db.AccountType.CASH) Color.White else if (Color(account.colorArgb).luminance() > 0.55f) Color(0xFF14121A) else Color.White
                            BankCard(
                                title = account.title,
                                bankName = account.bankName,
                                colorArgb = account.colorArgb,
                                accountType = account.accountType,
                                ownerName = account.ownerName,
                                cashLocation = account.cashLocation,
                                balanceText = when {
                                    !amountVisible -> "••••••"
                                    est.rial != null -> Money.format(est.rial, settings.moneyUnit)
                                    else -> "—"
                                },
                                balanceHint = if (est.includedPendingCount > 0) "مانده برآوردی • در انتظار تکمیل" else if (isCash) "وجه نقد موجود" else "مانده برآوردی",
                                selected = defaultAccount?.id == account.id,
                                cardNumber = account.cardNumber,
                                accountNumber = account.accountNumber,
                                iban = account.iban,
                                expiry = account.cardExpiry,
                                cvv2 = account.cardCvv2,
                                showSecrets = amountVisible,
                                balanceColor = when { hasDiscrepancy -> Color(0xFFE53935); account.id in greenBalanceAccounts -> Color(0xFF43E08D); else -> null },
                                showDetailsWhenSelected = false,
                                modifier = Modifier
                                    .width(pageWidth)
                                    .height(compactAccountCardHeight)
                                    .zIndex(if (isDragging) 10f else 0f)
                                    .onGloballyPositioned { coordinates ->
                                        val physical = coordinates.positionInWindow()
                                        accountCardX[account.id] = physical.x
                                        accountCardWidth[account.id] = coordinates.size.width.toFloat()
                                    }
                                    .graphicsLayer {
                                        translationX = if (isDragging) floatingX else neighborOffset
                                        scaleX = if (isDragging) 1.018f else 1f
                                        scaleY = if (isDragging) 1.018f else 1f
                                        shadowElevation = if (isDragging) 18f else 0f
                                        alpha = 1f
                                    }
                                    .pointerInput(account.id, active.map { it.id }) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                draggingId = account.id
                                                dragOriginIndex = idx
                                                dragTargetIndex = idx
                                                floatingX = 0f
                                                floatingY = 0f
                                                accountAutoScrollEdge=0;accountAutoScrollJob?.cancel();accountAutoScrollJob=null
                                                // مقصد در شروع همان خانه مبدأ است؛ حرکت جزئی ترتیب را عوض نمی‌کند.
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                floatingX += amount.x
                                                floatingY += amount.y
                                                // دقیقاً مانند پلاک‌ها: نسبت فاصله تجمعی به پهنای متوسط کارت
                                                // می‌تواند در یک لمس از هر تعداد کارت عبور کند و با برگشت انگشت
                                                // مقصد نیز بی‌درنگ در جهت معکوس برمی‌گردد.
                                                val physicalStep=(accountCardWidth[account.id]?:size.width.toFloat())+10.dp.toPx()
                                                val indexDirection=if(dashboardLayoutDirection==LayoutDirection.Rtl)-1f else 1f
                                                val fingerWindowX=(accountCardX[account.id]?:0f)+change.position.x
                                                val physicalEdge=when{fingerWindowX<accountAutoScrollEdgePx->-1;fingerWindowX>dashboardWindowWidthPx-accountAutoScrollEdgePx->1;else->0}
                                                if(physicalEdge!=accountAutoScrollEdge){
                                                    accountAutoScrollEdge=physicalEdge
                                                    accountAutoScrollJob?.cancel();accountAutoScrollJob=null
                                                    if(physicalEdge!=0) accountAutoScrollJob=scope.launch{
                                                        while(draggingId==account.id&&accountAutoScrollEdge==physicalEdge){
                                                            val requested=physicalEdge*accountAutoScrollStepPx*indexDirection
                                                            // dispatchRawDelta عمداً از MutatorMutex متعلق به gesture والد
                                                            // عبور می‌کند؛ گرفتن PreventUserInput خود gesture کارت را لغو می‌کرد.
                                                            val consumed=rowState.dispatchRawDelta(requested)
                                                            if(kotlin.math.abs(consumed)<.5f) break
                                                            floatingX+=consumed*indexDirection
                                                            dragTargetIndex=(dragOriginIndex+kotlin.math.round(floatingX/(physicalStep*indexDirection)).toInt()).coerceIn(active.indices)
                                                            delay(16)
                                                        }
                                                    }
                                                }
                                                dragTargetIndex=(dragOriginIndex+kotlin.math.round(floatingX/(physicalStep*indexDirection)).toInt()).coerceIn(active.indices)
                                            },
                                            onDragEnd = {
                                                if (dragOriginIndex >= 0 && dragTargetIndex >= 0 && dragOriginIndex != dragTargetIndex) {
                                                    val ids = active.map { it.id }.toMutableList()
                                                    ids.removeAt(dragOriginIndex)
                                                    ids.add(dragTargetIndex, account.id)
                                                    scope.launch { viewModel.settingsRepo.setDashboardAccountOrder(ids) }
                                                }
                                                accountAutoScrollJob?.cancel();accountAutoScrollJob=null;accountAutoScrollEdge=0
                                                draggingId = null; floatingX = 0f; floatingY = 0f;dragOriginIndex=-1;dragTargetIndex=-1
                                            },
                                            onDragCancel = { accountAutoScrollJob?.cancel();accountAutoScrollJob=null;accountAutoScrollEdge=0;draggingId = null; floatingX = 0f; floatingY = 0f;dragOriginIndex=-1;dragTargetIndex=-1 }
                                        )
                                    },
                                onClick = {
                                    // انتخاب کارت = تغییر حساب پیش‌فرض داشبورد
                                    // و برداشتن فیلتر واریز/برداشت
                                    recentFilter = 0
                                    recentAccountScope = null
                                    scope.launch {
                                        viewModel.settingsRepo.setDefaultAccount(
                                            if (defaultAccount?.id == account.id) null else account.id
                                        )
                                    }
                                },
                                onCopy = { label, text ->
                                    clipboard.setText(AnnotatedString(text))
                                    scope.launch {
                                        // پیام کوتاه تأیید؛ خودش بعد از چند ثانیه محو می‌شود
                                        snackbar.currentSnackbarData?.dismiss()
                                        snackbar.showSnackbar(
                                            message = "$label کپی شد",
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                }
                            ) {
                                AccountBelowCardPanel(
                                    income = if (amountVisible) Money.format(accSum.incomeRial, settings.moneyUnit) else "••••",
                                    expense = if (amountVisible) Money.format(accSum.expenseRial, settings.moneyUnit) else "••••",
                                    incomeColor = skin.incomeColor,
                                    expenseColor = skin.expenseColor,
                                    appBalance = if(amountVisible&&est.rial!=null) Money.format(est.rial,balanceDisplayUnit) else if(amountVisible) "نامشخص" else "••••••",
                                    smsBalance = bankSnapshot?.let{if(amountVisible)Money.format(it.balanceRial,balanceDisplayUnit)else "••••••"},
                                    smsDate = bankSnapshot?.let { PersianDate.formatDateTime(it.messageAt) },
                                    appBalanceKnown = est.rial != null,
                                    discrepancy = bankSnapshot?.takeIf{hasDiscrepancy&&est.rial!=null}?.let{if (amountVisible) Money.formatDifference(est.rial!!,it.balanceRial,settings.moneyUnit) else "••••••"},
                                    discrepancyDirection = if (amountVisible && hasDiscrepancy) balanceDifferenceDirection(est.rial, bankSnapshot?.balanceRial) else null,
                                    hasDiscrepancy = hasDiscrepancy,
                                    isCash = isCash,
                                    refreshing = account.id in refreshingBalanceAccounts,
                                    incomeSelected = recentAccountId == account.id && recentFilter == 1,
                                    expenseSelected = recentAccountId == account.id && recentFilter == 2,
                                    onIncome = { toggleRecentFilter(account.id, 1) },
                                    onExpense = { toggleRecentFilter(account.id, 2) },
                                    onDiscrepancy = { nav.navigate("reviewImport?accountId=${account.id}") },
                                    onRefresh = { requestBalanceRefresh(account) }
                                )
                            }
                        }


                    }
                }
            }

            // ---------- میان‌بر «ثبت سریع» ----------
            item {
                val sakuraLight = skin.id == ir.kharjyar.app.data.prefs.Palette.SAKURA && !skin.dark
                val quickContent = if (sakuraLight) Color.White else skin.onBackdrop
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(30.dp))
                        .background(
                            Brush.horizontalGradient(
                                if (sakuraLight) listOf(skin.accent, skin.accent) else
                                    listOf(skin.accent.copy(alpha = 0.22f), skin.accent.copy(alpha = 0.06f))
                            )
                        )
                        .border(1.dp, skin.accent.copy(alpha = 0.38f), RoundedCornerShape(30.dp))
                        .clickable { nav.navigate("quickAdd") }
                        .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (sakuraLight) Color.White.copy(alpha = 0.20f) else skin.accent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Mic,
                            contentDescription = null,
                            tint = if (sakuraLight) Color.White else skin.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "فرمان هوشمند",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = quickContent,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = if (sakuraLight) Color.White else skin.accent.copy(alpha = 0.9f),
                        modifier = Modifier.size(16.dp)
                    )
                }

                    HomeVoiceShortcut(accent = skin.accent, onClick = { showHomeVoice = true })
                }
            }

            // ---------- نیازمند بررسی ----------
            if (reviewCount > 0) {
                item {
                    EnterCard(1) {
                        SkinCard(modifier = Modifier.fillMaxWidth().clickable { nav.navigate("review") }) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.RateReview, null, tint = skin.expenseColor)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    "${Digits.toPersian(reviewCount.toString())} مورد نیازمند بررسی",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = skin.onBackdrop
                                )
                            }
                        }
                    }
                }
            }

            // ---------- تراکنش‌های اخیر ----------
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        (when (recentFilter) {
                            1 -> "واریزهای اخیر"
                            2 -> "برداشت‌های اخیر"
                            else -> "تراکنش‌های اخیر"
                        }) + (recentAccountId?.let { id -> accounts.firstOrNull { it.id == id }?.title?.let { " • $it" } } ?: ""),
                        style = MaterialTheme.typography.titleMedium,
                        color = skin.onBackdrop,
                        modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    // با فیلتر فعال، راه برگشت به همه تراکنش‌ها
                    if (recentFilter != 0) {
                        Text(
                            "نمایش همه",
                            style = MaterialTheme.typography.labelLarge,
                            color = skin.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { recentFilter = 0 }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            if (shownRecent.isEmpty()) {
                item {
                    EmptyState(
                        when (recentFilter) {
                            1 -> "واریزی ثبت نشده"
                            2 -> "برداشتی ثبت نشده"
                            else -> "تراکنشی ثبت نشده"
                        },
                        if (recentFilter == 0) "از دکمه «ثبت تراکنش» شروع کنید یا منتظر پیامک بانکی بمانید"
                        else "برای دیدن بقیه تراکنش‌ها «نمایش همه» را بزنید"
                    )
                }
            } else {
                items(shownRecent.size) { idx ->
                    val tx = shownRecent[idx]
                    EnterCard(4 + idx) {
                        SwipeActionRow(
                            onDelete = { pendingDelete = tx },
                            onEdit = { nav.navigate("tx/${tx.id}") }
                        ) {
                        SkinCard(modifier = Modifier.fillMaxWidth().clickable { nav.navigate("tx/${tx.id}") }) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        DirectionBadge(tx.direction, tx.nature)
                                        if (tx.status == TxStatus.PENDING) {
                                            Text(
                                                "در انتظار تأیید",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                    Text(
                                        tx.description.ifBlank { tx.counterparty.ifBlank { "بدون توضیح" } },
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        color = skin.onBackdrop
                                    )
                                    Text(
                                        PersianDate.formatDateTime(tx.occurredAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = skin.onBackdrop.copy(alpha = 0.7f)
                                    )
                                }
                                Text(
                                    Money.format(tx.amountRial, settings.moneyUnit),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = skin.onBackdrop
                                )
                            }
                        }
                        }
                    }
                }
            }
        }
        }
    }
}

/**
 * پس‌زمینه چیپ‌های روی کارت شاخص.
 * روی تم‌های تیره یک لایه مشکی و روی تم روشن یک لایه سفید می‌نشیند تا
 * متن در هر دو حالت کنتراست کافی داشته باشد.
 */
private fun heroChipBg(skin: ir.kharjyar.app.ui.theme.AppSkin): Color =
    if (skin.dark) Color.Black.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.72f)

/** Subtle pulsing halo, with a separate touch target from the quick-entry shortcut. */
@Composable
private fun HomeVoiceShortcut(accent: Color, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "homeVoiceHalo")
    val glow by transition.animateFloat(initialValue = .08f, targetValue = .23f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), repeatMode = androidx.compose.animation.core.RepeatMode.Reverse),
        label = "homeVoiceHaloAlpha")
    Box(Modifier.size(64.dp).background(Brush.radialGradient(listOf(accent.copy(alpha=glow), Color.Transparent)), CircleShape),
        contentAlignment = Alignment.Center) {
        Box(Modifier.size(46.dp).clip(CircleShape).background(accent.copy(alpha=.20f))
            .border(1.dp, accent.copy(alpha=.45f), CircleShape)
            .clickable(role=Role.Button, onClickLabel="فرمان صوتی تنظیمات", onClick=onClick),
            contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Mic, contentDescription="فرمان صوتی تنظیمات", tint=accent, modifier=Modifier.size(22.dp))
        }
    }
}

@Composable
private fun AccountBelowCardPanel(
    income:String, expense:String, incomeColor:Color, expenseColor:Color,
    appBalance:String, smsBalance:String?, smsDate:String?, appBalanceKnown:Boolean, discrepancy:String?, discrepancyDirection:String?, hasDiscrepancy:Boolean,
    isCash:Boolean, refreshing:Boolean, incomeSelected:Boolean, expenseSelected:Boolean,
    onIncome:()->Unit, onExpense:()->Unit, onDiscrepancy:()->Unit, onRefresh:()->Unit
) {
    Column(Modifier.fillMaxWidth().padding(top=7.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
        if (!isCash) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            AccountBalanceTile("مانده برنامه",appBalance,Icons.Filled.AccountBalanceWallet,Color(0xFF8ED8FF),Modifier.weight(1f))
            AccountBalanceTile("مانده پیامکی",smsBalance?:"ثبت نشده",Icons.Filled.Sms,Color(0xFFFFD77A),Modifier.weight(1f))
        }
        Row(
            Modifier.fillMaxWidth().background(if(hasDiscrepancy)Color(0xFF8D2430).copy(.72f)else Color.Black.copy(.28f),RoundedCornerShape(12.dp))
                .border(1.dp,if(hasDiscrepancy)Color(0xFFFF9AA3).copy(.72f)else Color.White.copy(.14f),RoundedCornerShape(12.dp))
                .clickable(enabled=hasDiscrepancy,onClick=onDiscrepancy).padding(start=9.dp,end=4.dp,top=3.dp,bottom=3.dp),
            verticalAlignment=Alignment.CenterVertically
        ) {
            Icon(if(hasDiscrepancy)Icons.Filled.WarningAmber else Icons.Filled.Info,null,tint=if(hasDiscrepancy)Color(0xFFFFB1B8)else Color(0xFFB5DDFC),modifier=Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                (when{hasDiscrepancy->"مغایرت: ${discrepancy?:"نیازمند بررسی"}${discrepancyDirection?.let { "\n$it" } ?: ""}";smsBalance==null->"برای استعلام مانده پیامکی، بروزرسانی کنید";!appBalanceKnown->"مانده برنامه نامشخص است";else->"مانده پیامکی مربوط به زمان دریافت پیام است"}) +
                    (smsDate?.let { "\nمنبع: پیامک بانک، $it" } ?: ""),
                style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Bold,color=Color.White,
                modifier=Modifier.weight(1f),maxLines=4
            )
            TextButton(onClick=onRefresh,enabled=!refreshing,contentPadding=PaddingValues(horizontal=7.dp,vertical=2.dp)){
                val rotation = if (refreshing) {
                    val transition = rememberInfiniteTransition(label="balanceRefresh")
                    val angle by transition.animateFloat(initialValue=0f,targetValue=360f,animationSpec=infiniteRepeatable(tween(700,easing=LinearEasing)),label="balanceRefreshRotation")
                    angle
                } else 0f
                Icon(Icons.Filled.Refresh,if(refreshing) "در حال خواندن پیامک" else null,Modifier.size(17.dp).graphicsLayer { rotationZ=rotation },tint=Color.White)
                Spacer(Modifier.width(3.dp))
                if(refreshing) Text("در حال خواندن",style=MaterialTheme.typography.labelMedium,color=Color.White)
                else Text("بروزرسانی",style=MaterialTheme.typography.labelMedium,color=Color.White)
            }
        }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            CompactAccountFlow("واریز",income,incomeColor,Icons.Filled.SouthWest,Modifier.weight(1f),selected=incomeSelected,onClick=onIncome)
            CompactAccountFlow("برداشت",expense,expenseColor,Icons.Filled.NorthEast,Modifier.weight(1f),selected=expenseSelected,onClick=onExpense)
        }
    }
}

@Composable
private fun AccountBalanceTile(label:String,value:String,icon:ImageVector,tint:Color,modifier:Modifier=Modifier){
    Column(modifier.background(Color.Black.copy(alpha=.34f),RoundedCornerShape(12.dp)).border(1.dp,tint.copy(alpha=.34f),RoundedCornerShape(12.dp)).padding(horizontal=9.dp,vertical=7.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){Icon(icon,null,tint=tint,modifier=Modifier.size(17.dp));Text(label,style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Bold,color=Color.White.copy(.88f),maxLines=1)}
        Text(value,style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.Black,color=Color.White,maxLines=2)
    }
}

@Composable
private fun CompactAccountFlow(label:String,value:String,tint:Color,icon:ImageVector,modifier:Modifier=Modifier,selected:Boolean=false,onClick:()->Unit){
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.clip(shape).background(if(selected)tint.copy(alpha=.30f) else Color.Black.copy(alpha=.34f),shape)
        .border(if(selected) 2.dp else 1.dp,tint.copy(alpha=if(selected) .95f else .30f),shape)
        .semantics { this.selected = selected }.clickable(onClick=onClick).padding(horizontal=9.dp,vertical=7.dp),
        verticalArrangement=Arrangement.spacedBy(3.dp)){
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){Icon(icon,null,tint=tint,modifier=Modifier.size(17.dp));Text(label,style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Bold,color=Color.White.copy(.86f),maxLines=1)}
        Text(value,style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.Black,color=Color.White,maxLines=2)
    }
}

@Composable
private fun SummaryChip(
    label: String,
    value: String,
    tint: Color,
    deposit: Boolean,
    modifier: Modifier = Modifier,
    /** رنگ متن وقتی چیپ روی کارت بانکی (با رنگ خود حساب) می‌نشیند. */
    onColor: Color? = null,
    /** با زدن چیپ، فهرست پایین صفحه فیلتر می‌شود. */
    onClick: (() -> Unit)? = null,
    selected: Boolean = false
) {
    val skin = LocalAppSkin.current
    val shape = RoundedCornerShape(16.dp)
    val fg = onColor ?: skin.onHero
    // روی متن روشن، پس‌زمینه تیره و برعکس؛ تا چیپ روی هر رنگ کارتی خوانا بماند
    val chipBg = if (onColor == null) heroChipBg(skin)
        else if (fg.luminance() > 0.5f) Color.Black.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.72f)
    Row(
        modifier = modifier
            .clip(shape)
            // پس‌زمینه کنتراست‌دار نسبت به کارت: روی تم روشن، روشن؛ روی تم تیره، تیره
            .background(if (selected) tint.copy(alpha = 0.22f) else chipBg)
            // حاشیه نازک هم‌رنگ مقدار؛ در حالت انتخاب‌شده پررنگ‌تر
            .border(if (selected) 2.dp else 1.dp, tint.copy(alpha = if (selected) 0.95f else 0.55f), shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (deposit) Icons.Filled.CallReceived else Icons.Filled.CallMade,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(label,style=MaterialTheme.typography.labelSmall,color=fg.copy(alpha=.92f),maxLines=1)
        Spacer(Modifier.weight(1f))
        EmbossedText(
            value,
            style = MaterialTheme.typography.labelMedium.copy(textAlign = TextAlign.Start),
            fontWeight = FontWeight.Bold,
            color = tint,
            maxLines = 1,
            depth = 0.6f
        )
    }
}



/** سری روزانه درآمد/هزینه برای n روز اخیر (بر اساس روز شمسی/منطقه زمانی تهران). */
internal fun buildDailySeries(
    txs: List<ir.kharjyar.app.data.db.TransactionEntity>,
    days: Int,
    today: PersianDate = PersianDate.today()
): Pair<List<Long>, List<Long>> {
    val income = MutableList(days) { 0L }
    val expense = MutableList(days) { 0L }
    val dayStartList = (0 until days).map { today.plusDays(-(days - 1 - it)) }
    val starts = dayStartList.map { it.startOfDayMillis() }
    val ends = dayStartList.map { it.endOfDayMillisExclusive() }
    for (tx in txs) {
        if (tx.status != TxStatus.CONFIRMED) continue
        if (tx.nature == ir.kharjyar.app.data.db.TxNature.TRANSFER) continue
        for (i in 0 until days) {
            if (tx.occurredAt >= starts[i] && tx.occurredAt < ends[i]) {
                val isIncome = tx.nature == ir.kharjyar.app.data.db.TxNature.INCOME ||
                    (tx.nature == ir.kharjyar.app.data.db.TxNature.UNKNOWN && tx.direction == ir.kharjyar.app.data.db.TxDirection.DEPOSIT)
                if (isIncome) income[i] += tx.amountRial else expense[i] += tx.amountRial
                break
            }
        }
    }
    return income to expense
}
