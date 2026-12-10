package ir.kharjyar.app.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ir.kharjyar.app.data.prefs.*
import ir.kharjyar.app.ui.AppViewModel
import ir.kharjyar.app.ui.components.*
import ir.kharjyar.app.widget.KharjYarWidgetReceiver
import ir.kharjyar.app.widget.WidgetUpdater
import ir.kharjyar.app.widget.FreeWidgetPlacement
import ir.kharjyar.app.widget.FreeWidgetPart
import ir.kharjyar.app.weather.IranCityCatalog
import ir.kharjyar.app.weather.IranianProvince
import ir.kharjyar.app.weather.IranianCity
import ir.kharjyar.app.weather.WeatherService
import kotlinx.coroutines.launch
import ir.kharjyar.app.core.text.Digits
import kotlin.math.roundToInt

private enum class WidgetElement(val label:String) { TITLE("نام برنامه"), CLOCK("ساعت"), DATES("تاریخ‌ها"), WEATHER_ICON("آیکون وضعیت هوا"), VALUES("مبالغ"), LABELS("عنوان مبالغ") }
@Composable fun WidgetSettingsScreen(viewModel:AppViewModel){
 val context=LocalContext.current;val scope=rememberCoroutineScope();val settings by viewModel.settings.collectAsState();var element by remember{mutableStateOf(WidgetElement.TITLE)};var saving by remember{mutableStateOf(false)};var saveMessage by remember{mutableStateOf<String?>(null)}
 val provinces=remember(context){IranCityCatalog.load(context)}
 val initialLocation=remember(context){IranCityCatalog.find(provinces, WeatherService.city(context), WeatherService.province(context))}
 var province by remember { mutableStateOf<IranianProvince?>(initialLocation?.province) }
 var city by remember { mutableStateOf<IranianCity?>(initialLocation?.city) }
 fun apply(block:suspend()->Unit){scope.launch{block();WidgetUpdater.requestUpdate(context)}}
 fun size():Int=when(element){WidgetElement.TITLE->settings.widgetTitleSize;WidgetElement.CLOCK->settings.widgetClockSize;WidgetElement.DATES->settings.widgetDateSize;WidgetElement.WEATHER_ICON->settings.widgetWeatherIconSize;WidgetElement.VALUES->settings.widgetValueSize;WidgetElement.LABELS->settings.widgetLabelSize}
 fun setSize(v:Int){val selected=element;apply{when(selected){WidgetElement.TITLE->viewModel.settingsRepo.setWidgetTitleSize(v);WidgetElement.CLOCK->viewModel.settingsRepo.setWidgetClockSize(v);WidgetElement.DATES->viewModel.settingsRepo.setWidgetDateSize(v);WidgetElement.WEATHER_ICON->viewModel.settingsRepo.setWidgetWeatherIconSize(v);WidgetElement.VALUES->viewModel.settingsRepo.setWidgetValueSize(v);WidgetElement.LABELS->viewModel.settingsRepo.setWidgetLabelSize(v)}}}
 var draft by remember(settings.widgetFreePlacement) { mutableStateOf(FreeWidgetPlacement.decode(settings.widgetFreePlacement) ?: FreeWidgetPlacement.default) }
 var draftChanged by remember(settings.widgetFreePlacement) { mutableStateOf(false) }
 var selectedPart by remember { mutableStateOf(FreeWidgetPart.TITLE) }
 var weatherOpen by remember { mutableStateOf(false) }
 fun sizeRange():IntRange=when(element){WidgetElement.TITLE->9..30;WidgetElement.CLOCK->18..72;WidgetElement.DATES->8..28;WidgetElement.WEATHER_ICON->12..48;WidgetElement.VALUES->9..30;WidgetElement.LABELS->7..22}
 var opacityDraft by remember(settings.widgetOpacity) { mutableFloatStateOf(settings.widgetOpacity.toFloat()) }
 var layoutFits by remember { mutableStateOf(false) }
 var savingLayout by remember { mutableStateOf(false) }; var layoutMessage by remember { mutableStateOf<String?>(null) }
 val layoutSnackbar=remember { SnackbarHostState() }
 LaunchedEffect(layoutMessage) {
  val shown=layoutMessage ?: return@LaunchedEffect
  layoutSnackbar.currentSnackbarData?.dismiss()
  layoutSnackbar.showSnackbar(shown, duration=SnackbarDuration.Short)
  if(layoutMessage==shown) layoutMessage=null
 }
 Box(Modifier.fillMaxSize()) {
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  WidgetCard("ظاهر ویجت"){
   ComboBox("قالب رنگی ویجت",Palette.entries.toList(),settings.widgetPalette,{apply{viewModel.settingsRepo.setWidgetPalette(it)}},labelOf={ir.kharjyar.app.ui.theme.skinOf(it).title})
   ComboBox("محتوا",WidgetContent.entries.toList(),settings.widgetContent,{apply{viewModel.settingsRepo.setWidgetContent(it)}},labelOf={widgetContentLabel(it)})
   WidgetOpacitySlider(opacityDraft, onChange={opacityDraft=it}, onFinished={
    val value=opacityDraft.roundToInt(); apply{viewModel.settingsRepo.setWidgetOpacity(value)}
   })
  }
  WidgetCard("چیدمان لمسی ویجت"){
   Text("با لمس هر جزء اندازه آن را تنظیم کنید؛ برای جابه‌جایی آن را نگه دارید و بکشید. سپس چیدمان را ذخیره کنید.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   FreeWidgetEditor(draft, settings.copy(widgetOpacity=opacityDraft.roundToInt()), onFitChanged={layoutFits=it}, selected=selectedPart,
    onSelect={part, label ->
     selectedPart=part
     element=when(part){FreeWidgetPart.TITLE->WidgetElement.TITLE;FreeWidgetPart.CLOCK->WidgetElement.CLOCK;FreeWidgetPart.DATES->WidgetElement.DATES;FreeWidgetPart.WEATHER->WidgetElement.WEATHER_ICON;FreeWidgetPart.VALUES,FreeWidgetPart.VALUE2,FreeWidgetPart.VALUE3->if(label) WidgetElement.LABELS else WidgetElement.VALUES;FreeWidgetPart.REFRESH->element}
    }, onReflow={draft=it}) { draft = it; draftChanged=true; layoutMessage = null }
   if(selectedPart==FreeWidgetPart.REFRESH) Text("دکمه بروزرسانی قابل جابه‌جایی است و اندازه ثابتی دارد.",style=MaterialTheme.typography.bodySmall)
   else {
    Text("اندازه ${element.label}",style=MaterialTheme.typography.bodySmall)
    ZoomSlider(value=size().toFloat(), onValueChange={setSize(it.roundToInt())},
     valueRange=sizeRange().let { it.first.toFloat()..it.last.toFloat() },
     valueLabel=Digits.toPersian(size().toString()), accessibilityLabel="اندازه ${element.label}", compact=true)
   }
   if(settings.widgetFreePlacement==null && !draftChanged) Text("ویجت از چیدمان دوبخشی اولیه استفاده می‌کند؛ پیش‌نمایش لمسی تقریبی است. با جابه‌جایی و ذخیره، چیدمان آزاد اعمال می‌شود.",style=MaterialTheme.typography.bodySmall)
   Text(if(layoutFits) "هر ردیف مالی جداگانه جابه‌جا می‌شود؛ مبالغ پیش‌نمایش نمونه‌اند. اگر فضای ویجت واقعی کافی نباشد، پیام بزرگ‌تر کردن ویجت نمایش داده می‌شود." else "فضای پیش‌نمایش کافی نیست؛ اندازه متن یا آیکون‌ها را کوچک‌تر کنید.",style=MaterialTheme.typography.bodySmall)
   Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(8.dp)) {
    Button(onClick={ if(!savingLayout) scope.launch { savingLayout=true; layoutMessage=null; try { if(draftChanged || settings.widgetFreePlacement!=null) viewModel.settingsRepo.setWidgetFreePlacement(draft.encode()) else viewModel.settingsRepo.resetWidgetPlacement(); layoutMessage=if(WidgetUpdater.updateNow(context)) "چیدمان ذخیره شد." else "چیدمان ذخیره شد؛ بروزرسانی ویجت انجام نشد." } catch (_: Exception) { layoutMessage="ذخیره چیدمان انجام نشد." } finally { savingLayout=false } } }, modifier=Modifier.weight(1f), enabled=!savingLayout && layoutFits) { Text("ذخیره چیدمان") }
    OutlinedButton(onClick={ if(!savingLayout) scope.launch {
     savingLayout=true; layoutMessage=null
     try { viewModel.settingsRepo.resetWidgetPlacement(); draft=FreeWidgetPlacement.default; draftChanged=false
      layoutMessage=if(WidgetUpdater.updateNow(context)) "چیدمان دوبخشی اولیه بازگردانده شد." else "چیدمان بازگردانده شد؛ بروزرسانی ویجت انجام نشد."
     } catch (_:Exception) { layoutMessage="بازنشانی چیدمان انجام نشد." } finally { savingLayout=false }
    } },enabled=!savingLayout) { Text("چیدمان اولیه") }
   }
  }
  OutlinedButton(onClick={weatherOpen=true},modifier=Modifier.fillMaxWidth()){Text("تنظیمات هواشناسی")}
  if(weatherOpen) AlertDialog(
   onDismissRequest={if(!saving) weatherOpen=false},
   title={Text("هواشناسی")},
   text={ Column(Modifier.fillMaxWidth().heightIn(max=480.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
   WeatherLocationPicker(provinces, province, city,
    onProvinceSelected={ selected -> if (selected != province) { province=selected; city=null }; saveMessage=null },
    onCitySelected={ selected -> city=selected; saveMessage=null }, enabled=!saving)
   Text("فهرست شهرها آفلاین است و ممکن است شهرهای تازه‌تأسیس هنوز در آن نباشند.",style=MaterialTheme.typography.bodySmall)
   if(initialLocation==null && province==null) Text("شهر قبلی: ${WeatherService.city(context)}. برای تغییر، استان و شهر را انتخاب کنید.",style=MaterialTheme.typography.bodySmall)
   Button(onClick={
    val selectedProvince=province; val selectedCity=city
    if(!saving && selectedProvince!=null && selectedCity!=null) scope.launch {
     saving=true;saveMessage=null
     try {
      WeatherService.setCity(context,selectedCity.name,selectedProvince.name)
      val weather=WeatherService.refresh(context,force=true)
      val updated=WidgetUpdater.updateNow(context)
      saveMessage=when{weather==null->"شهر ذخیره شد، اما اطلاعات هواشناسی دریافت نشد؛ اتصال اینترنت را بررسی کنید.";!updated->"هواشناسی دریافت شد، اما بروزرسانی ویجت انجام نشد.";else->"تنظیمات و هواشناسی فوراً روی ویجت بروزرسانی شد."}
     } catch (_:Exception) { saveMessage="ذخیره یا بروزرسانی انجام نشد؛ دوباره تلاش کنید." } finally { saving=false }
    }
   },modifier=Modifier.fillMaxWidth(),enabled=!saving&&province!=null&&city!=null) {
    if(saving) CircularProgressIndicator(Modifier.size(20.dp),strokeWidth=2.dp) else Text("ذخیره و بروزرسانی فوری")
   }
   saveMessage?.let{Text(it,style=MaterialTheme.typography.bodySmall,color=if(it.startsWith("تنظیمات"))MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)}
   } }, confirmButton={TextButton(onClick={weatherOpen=false},enabled=!saving){Text("بستن")}})

  OutlinedButton({draft=FreeWidgetPlacement.default;draftChanged=false;layoutMessage=null;apply{viewModel.settingsRepo.resetWidget()}},Modifier.fillMaxWidth()){Text("بازنشانی تنظیمات ویجت به حالت اولیه")}
  OutlinedButton({val m=AppWidgetManager.getInstance(context);if(m.isRequestPinAppWidgetSupported)m.requestPinAppWidget(ComponentName(context,KharjYarWidgetReceiver::class.java),null,null)},Modifier.fillMaxWidth()){Text("افزودن ویجت به صفحه اصلی")}
 }
 GlassSnackbarHost(layoutSnackbar, modifier=Modifier.align(Alignment.BottomCenter).padding(bottom=12.dp))
 }
}

@Composable private fun WidgetCard(title:String,content:@Composable ColumnScope.()->Unit){SkinCard(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){Text(title,style=MaterialTheme.typography.titleMedium);content()}}}
fun widgetLayoutLabel(l:WidgetLayout)=when(l){WidgetLayout.ROYAL->"لوکس";WidgetLayout.MINIMAL->"مینیمال";WidgetLayout.PANELS->"پنل‌ها";WidgetLayout.STACKED->"ستونی";WidgetLayout.SPLIT->"دوبخشی";WidgetLayout.GLASS->"شیشه‌ای"}
fun widgetContentLabel(c:WidgetContent)=when(c){WidgetContent.SUMMARY->"خلاصه ماه";WidgetContent.TODAY_EXPENSE->"برداشت امروز";WidgetContent.MONTH_EXPENSE->"برداشت ماه";WidgetContent.RECENT->"تراکنش‌های اخیر"}

@Composable
internal fun WidgetOpacitySlider(value: Float, onChange: (Float) -> Unit, onFinished: () -> Unit) {
 Text("شفافیت", style=MaterialTheme.typography.bodySmall)
 Text("۰٪ شفاف، ۱۰۰٪ مات", style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
 ZoomSlider(value=value, onValueChange=onChange, valueRange=0f..100f,
  valueLabel="${Digits.toPersian(value.roundToInt().toString())}٪", accessibilityLabel="شفافیت ویجت",
  compact=true, startLabel="۰", endLabel="۱۰۰", onValueChangeFinished=onFinished)
}
