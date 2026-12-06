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
import ir.kharjyar.app.weather.IranCityCatalog
import ir.kharjyar.app.weather.IranianProvince
import ir.kharjyar.app.weather.IranianCity
import ir.kharjyar.app.weather.WeatherService
import kotlinx.coroutines.launch

private enum class WidgetElement(val label:String) { TITLE("نام برنامه"), CLOCK("ساعت"), DATES("تاریخ‌ها"), WEATHER_ICON("آیکون وضعیت هوا"), VALUES("مبالغ"), LABELS("عنوان مبالغ") }
private data class WidgetPosition(val h:WidgetAlign,val v:WidgetVAlign,val label:String)
private val positions=listOf(
 WidgetPosition(WidgetAlign.START,WidgetVAlign.TOP,"بالا سمت راست"),WidgetPosition(WidgetAlign.CENTER,WidgetVAlign.TOP,"بالا وسط"),WidgetPosition(WidgetAlign.END,WidgetVAlign.TOP,"بالا سمت چپ"),
 WidgetPosition(WidgetAlign.START,WidgetVAlign.CENTER,"وسط سمت راست"),WidgetPosition(WidgetAlign.CENTER,WidgetVAlign.CENTER,"مرکز"),WidgetPosition(WidgetAlign.END,WidgetVAlign.CENTER,"وسط سمت چپ"),
 WidgetPosition(WidgetAlign.START,WidgetVAlign.BOTTOM,"پایین سمت راست"),WidgetPosition(WidgetAlign.CENTER,WidgetVAlign.BOTTOM,"پایین وسط"),WidgetPosition(WidgetAlign.END,WidgetVAlign.BOTTOM,"پایین سمت چپ"))

@Composable fun WidgetSettingsScreen(viewModel:AppViewModel){
 val context=LocalContext.current;val scope=rememberCoroutineScope();val settings by viewModel.settings.collectAsState();var element by remember{mutableStateOf(WidgetElement.TITLE)};var saving by remember{mutableStateOf(false)};var saveMessage by remember{mutableStateOf<String?>(null)}
 val provinces=remember(context){IranCityCatalog.load(context)}
 val initialLocation=remember(context){IranCityCatalog.find(provinces, WeatherService.city(context), WeatherService.province(context))}
 var province by remember { mutableStateOf<IranianProvince?>(initialLocation?.province) }
 var city by remember { mutableStateOf<IranianCity?>(initialLocation?.city) }
 fun apply(block:suspend()->Unit){scope.launch{block();WidgetUpdater.requestUpdate(context)}}
 fun positionOf():WidgetPosition=when(element){WidgetElement.TITLE->positions.first{it.h==settings.widgetTitleAlign&&it.v==settings.widgetTitleVAlign};WidgetElement.VALUES,WidgetElement.LABELS->positions.first{it.h==settings.widgetValuesAlign&&it.v==settings.widgetValuesVAlign};else->positions.first{it.h==settings.widgetClockAlign&&it.v==settings.widgetClockVAlign}}
 fun size():Int=when(element){WidgetElement.TITLE->settings.widgetTitleSize;WidgetElement.CLOCK->settings.widgetClockSize;WidgetElement.DATES->settings.widgetDateSize;WidgetElement.WEATHER_ICON->settings.widgetWeatherIconSize;WidgetElement.VALUES->settings.widgetValueSize;WidgetElement.LABELS->settings.widgetLabelSize}
 fun setSize(v:Int){val selected=element;apply{when(selected){WidgetElement.TITLE->viewModel.settingsRepo.setWidgetTitleSize(v);WidgetElement.CLOCK->viewModel.settingsRepo.setWidgetClockSize(v);WidgetElement.DATES->viewModel.settingsRepo.setWidgetDateSize(v);WidgetElement.WEATHER_ICON->viewModel.settingsRepo.setWidgetWeatherIconSize(v);WidgetElement.VALUES->viewModel.settingsRepo.setWidgetValueSize(v);WidgetElement.LABELS->viewModel.settingsRepo.setWidgetLabelSize(v)}}}
 var draft by remember(settings.widgetFreePlacement) { mutableStateOf(FreeWidgetPlacement.decode(settings.widgetFreePlacement) ?: FreeWidgetPlacement.default) }
 var layoutFits by remember { mutableStateOf(false) }
 var savingLayout by remember { mutableStateOf(false) }; var layoutMessage by remember { mutableStateOf<String?>(null) }
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  WidgetCard("ظاهر ویجت"){
   ComboBox("تم ویجت",Palette.entries.toList(),settings.widgetPalette,{apply{viewModel.settingsRepo.setWidgetPalette(it)}},labelOf={ir.kharjyar.app.ui.theme.skinOf(it).title})
   if(settings.widgetFreePlacement != null) Text("در چیدمان آزاد، موقعیت اجزا از پیش‌نمایش ذخیره‌شده گرفته می‌شود؛ قالب بر ظاهر پس‌زمینه اثر دارد.",style=MaterialTheme.typography.bodySmall)
   ComboBox("قالب",WidgetLayout.entries.toList(),settings.widgetLayout,{apply{viewModel.settingsRepo.setWidgetLayout(it)}},labelOf={widgetLayoutLabel(it)})
   ComboBox("محتوا",WidgetContent.entries.toList(),settings.widgetContent,{apply{viewModel.settingsRepo.setWidgetContent(it)}},labelOf={widgetContentLabel(it)})
   LabeledSlider("شفافیت",settings.widgetOpacity,0..100,{apply{viewModel.settingsRepo.setWidgetOpacity(it)}},"٪")
  }
  WidgetCard("چیدمان لمسی ویجت"){
   Text("هر جزء را نگه دارید و با انگشت بکشید. اگر روی جزء دیگری رها شود، به جای قبلی برمی‌گردد. پس از چیدمان، دکمه ذخیره را بزنید.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   FreeWidgetEditor(draft, settings, onFitChanged={layoutFits=it}) { draft = it; layoutMessage = null }
   Text(if(layoutFits) "هر ردیف مالی جداگانه جابه‌جا می‌شود؛ مبالغ پیش‌نمایش نمونه‌اند. اگر فضای ویجت واقعی کافی نباشد، پیام بزرگ‌تر کردن ویجت نمایش داده می‌شود." else "فضای پیش‌نمایش کافی نیست؛ اندازه متن یا آیکون‌ها را کوچک‌تر کنید.",style=MaterialTheme.typography.bodySmall)
   Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(8.dp)) {
    Button(onClick={ if(!savingLayout) scope.launch { savingLayout=true; layoutMessage=null; try { viewModel.settingsRepo.setWidgetFreePlacement(draft.encode()); layoutMessage=if(WidgetUpdater.updateNow(context)) "چیدمان ذخیره شد." else "چیدمان ذخیره شد؛ بروزرسانی ویجت انجام نشد." } catch (_: Exception) { layoutMessage="ذخیره چیدمان انجام نشد." } finally { savingLayout=false } } }, modifier=Modifier.weight(1f), enabled=!savingLayout && layoutFits) { Text("ذخیره چیدمان") }
    OutlinedButton(onClick={draft=FreeWidgetPlacement.default;layoutMessage=null},enabled=!savingLayout) { Text("چیدمان اولیه") }
   }
   layoutMessage?.let { Text(it,style=MaterialTheme.typography.bodySmall) }
  }
  WidgetCard("تنظیم جزء انتخابی"){
   ComboBox("جزء ویجت",WidgetElement.entries.toList(),element,{element=it},labelOf={it.label})
   if(settings.widgetFreePlacement == null && element!=WidgetElement.WEATHER_ICON) ComboBox("جای قرارگیری",positions,positionOf(),{p->apply{when(element){WidgetElement.TITLE->{viewModel.settingsRepo.setWidgetTitleAlign(p.h);viewModel.settingsRepo.setWidgetTitleVAlign(p.v)};WidgetElement.VALUES,WidgetElement.LABELS->{viewModel.settingsRepo.setWidgetValuesAlign(p.h);viewModel.settingsRepo.setWidgetValuesVAlign(p.v)};else->{viewModel.settingsRepo.setWidgetClockAlign(p.h);viewModel.settingsRepo.setWidgetClockVAlign(p.v)}}}},labelOf={it.label})
   LabeledSlider("اندازه ${element.label}",size(),if(element==WidgetElement.WEATHER_ICON) 12..48 else 8..72,{setSize(it)})
   when(element){
    WidgetElement.TITLE->ToggleRow("نمایش نام برنامه","",settings.widgetShowTitle){apply{viewModel.settingsRepo.setWidgetShowTitle(it)}}
    WidgetElement.CLOCK->ToggleRow("نمایش ساعت","",settings.widgetShowClock){apply{viewModel.settingsRepo.setWidgetShowClock(it)}}
    WidgetElement.WEATHER_ICON->Text("آیکون نمونه در پیش‌نمایش نشان داده می‌شود؛ نمایش هوا همراه تاریخ‌ها است.",style=MaterialTheme.typography.bodySmall)
    WidgetElement.DATES->ToggleRow("نمایش تاریخ‌ها","",settings.widgetShowDates){apply{viewModel.settingsRepo.setWidgetShowDates(it)}}
    else->ToggleRow("نمایش اعداد","",settings.widgetShowNumbers){apply{viewModel.settingsRepo.setWidgetShowNumbers(it)}}
   }
  }
  WidgetCard("هواشناسی") {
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
  }
  OutlinedButton({draft=FreeWidgetPlacement.default;layoutMessage=null;apply{viewModel.settingsRepo.resetWidget()}},Modifier.fillMaxWidth()){Text("بازنشانی تنظیمات ویجت به حالت اولیه")}
  OutlinedButton({val m=AppWidgetManager.getInstance(context);if(m.isRequestPinAppWidgetSupported)m.requestPinAppWidget(ComponentName(context,KharjYarWidgetReceiver::class.java),null,null)},Modifier.fillMaxWidth()){Text("افزودن ویجت به صفحه اصلی")}
 }
}

@Composable private fun WidgetCard(title:String,content:@Composable ColumnScope.()->Unit){SkinCard(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){Text(title,style=MaterialTheme.typography.titleMedium);content()}}}
@Composable private fun ToggleRow(title:String,subtitle:String,checked:Boolean,onChange:(Boolean)->Unit){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text(title);if(subtitle.isNotBlank())Text(subtitle,style=MaterialTheme.typography.bodySmall)};Switch(checked,onChange)}}
fun widgetLayoutLabel(l:WidgetLayout)=when(l){WidgetLayout.ROYAL->"لوکس";WidgetLayout.MINIMAL->"مینیمال";WidgetLayout.PANELS->"پنل‌ها";WidgetLayout.STACKED->"ستونی";WidgetLayout.SPLIT->"دوبخشی";WidgetLayout.GLASS->"شیشه‌ای"}
fun widgetContentLabel(c:WidgetContent)=when(c){WidgetContent.SUMMARY->"خلاصه ماه";WidgetContent.TODAY_EXPENSE->"برداشت امروز";WidgetContent.MONTH_EXPENSE->"برداشت ماه";WidgetContent.RECENT->"تراکنش‌های اخیر"}
