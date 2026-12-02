package ir.kharjyar.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import ir.kharjyar.app.ui.components.ThemedFloatingActionButton
import ir.kharjyar.app.ui.components.ThemedExtendedFloatingActionButton
import ir.kharjyar.app.ui.components.ModernChoiceDialog
import ir.kharjyar.app.ui.components.ModernChoiceOption
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.DoneAll
import ir.kharjyar.app.ui.components.ModernSummaryHero
import ir.kharjyar.app.ui.components.ManagementBackIcon
import ir.kharjyar.app.ui.components.managementPageBackground
import ir.kharjyar.app.ui.components.SummaryMetric
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.money.Money
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.*
import ir.kharjyar.app.ui.AppViewModel
import ir.kharjyar.app.ui.components.AmountTextField
import ir.kharjyar.app.ui.components.PersianDateField
import ir.kharjyar.app.ui.components.showSavedMessage
import kotlinx.coroutines.launch

private const val ENTRY_PERSON=10
private const val ENTRY_VEHICLE=11
private const val ENTRY_UTILITY_BILL=12
private const val BILL_ALL="همه"
private val utilityBillTypes=listOf("آب","برق","گاز","تلفن","سایر")
private val civicWindowOptions=listOf("همان روز" to 0,"یک هفته" to 7,"یک ماه" to 30,"شش ماه" to 180,"یک سال" to 365)

@Composable
fun CivicCenterScreen(vm:AppViewModel,initialKind:Int?=null){
 val dao=vm.repo.db.civicDao();val messages by dao.observeMessages().collectAsState(initial=emptyList());val utilityBills by dao.observeUtilityBills().collectAsState(initial=emptyList());val people by dao.observePeople().collectAsState(initial=emptyList());val vehicles by dao.observeVehicles().collectAsState(initial=emptyList());val scope=rememberCoroutineScope();val settings by vm.settings.collectAsState()
 // تراکنش‌های قطعیِ برداشت یک سال اخیر برای ثبت خودکار «پرداخت شده» روی اشتراک قبض‌ها.
 val paymentSince=remember{System.currentTimeMillis()-365L*86400000L};val billTxs by vm.repo.db.transactionDao().observeBillCandidates(paymentSince).collectAsState(initial=emptyList())
 // ورود به این بخش پیامک‌های شهروندی خوانده‌نشده (جریمه/قبض/بیمه) را که
 // SmsReceiver هنگام بسته‌بودن برنامه اجرا نشده بازیابی می‌کند.
 val context=LocalContext.current;LaunchedEffect(Unit){runCatching{ir.kharjyar.app.core.sms.CivicSmsRecovery.scan(context)}}
 var selectedKind by remember{mutableStateOf<Int?>(initialKind?.takeIf{it in 0..3})};var entry by remember{mutableStateOf<Int?>(null)};var chooser by remember{mutableStateOf(false)};var utilityFilter by remember{mutableStateOf(BILL_ALL)};var showRationCard by remember{mutableStateOf(false)}
 BackHandler(enabled=entry!=null||selectedKind!=null||showRationCard){if(showRationCard)showRationCard=false else if(entry!=null)entry=null else selectedKind=null}
 if(showRationCard){RationCardHub{showRationCard=false};return}
 if(entry==ENTRY_UTILITY_BILL){CivicBillEntry(vm,{entry=null},{entry=null});return}
 if(entry!=null){CivicProfileEntry(vm,entry!!,{entry=null},{entry=null});return}
 val sections=listOf(CivicMessageKind.TRAFFIC_FINE,CivicMessageKind.UTILITY_BILL,CivicMessageKind.INSURANCE,CivicMessageKind.ADLIRAN)
 Box(Modifier.fillMaxSize()){
  Column(Modifier.fillMaxSize().background(managementPageBackground()).verticalScroll(rememberScrollState()).padding(start=16.dp,end=16.dp,top=12.dp,bottom=92.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
   if(selectedKind==null){
    ModernSummaryHero("قبوض شهروندی","پیامک‌های خدماتی و وضعیت رسیدگی",Color(0xFF397BD5),listOf(SummaryMetric("خوانده‌نشده",Digits.toPersian(messages.count{!it.read}.toString()),Color(0xFFE24B57),Icons.Filled.NotificationsActive),SummaryMetric("خوانده‌شده",Digits.toPersian(messages.count{it.read}.toString()),Color(0xFF1B9A61),Icons.Filled.DoneAll)),Icons.Filled.LocationCity)
    Card(Modifier.fillMaxWidth().clickable{entry=ENTRY_UTILITY_BILL}.border(1.2.dp,civicAccent(CivicMessageKind.UTILITY_BILL).copy(.65f),RoundedCornerShape(18.dp)),shape=RoundedCornerShape(18.dp),colors=CardDefaults.cardColors(containerColor=civicAccent(CivicMessageKind.UTILITY_BILL).copy(alpha=.10f))){Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Filled.ReceiptLong,null,tint=civicAccent(CivicMessageKind.UTILITY_BILL));Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Text("شناسه قبض یا شماره اشتراک",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Text("ابتدا شناسه قبض را ثبت کنید؛ برنامه پیامک‌های همان قبض را تشخیص می‌دهد و پس از پرداخت، «پرداخت شده» را خودکار ثبت می‌کند.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant);if(utilityBills.isNotEmpty())Text("اشتراک‌های ثبت‌شده: ${Digits.toPersian(utilityBills.size.toString())}",style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Bold,color=civicAccent(CivicMessageKind.UTILITY_BILL))};Text("←",color=civicAccent(CivicMessageKind.UTILITY_BILL),style=MaterialTheme.typography.titleLarge)}}
    Text("بازهٔ بارگذاری پیامک‌ها",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
    Text("هنگام ورود، فقط پیامک‌های خوانده‌نشدهٔ همین بازه از صندوق پیامک بازیابی می‌شوند.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){civicWindowOptions.forEach{(label,days)->FilterChip(settings.civicSmsWindowDays==days,{scope.launch{vm.settingsRepo.setCivicSmsWindowDays(days);ir.kharjyar.app.core.sms.CivicSmsRecovery.scan(context,force=true)}},{Text(label)})}}
    Text("بخش‌ها",style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
    sections.forEach{kind->val rows=messages.filter{it.kind==kind};val accent=civicAccent(kind);Card(colors=CardDefaults.cardColors(containerColor=accent.copy(alpha=.10f)),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth().clickable{selectedKind=kind}.border(1.2.dp,accent.copy(.65f),RoundedCornerShape(18.dp))){Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Text(civicSectionTitle(kind),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Text("${Digits.toPersian(rows.size.toString())} مورد • ${Digits.toPersian(rows.count{!it.read}.toString())} جدید",style=MaterialTheme.typography.bodySmall)};Text("←",color=accent,style=MaterialTheme.typography.titleLarge)}}
    }
    val rationAccent=Color(0xFFDA7A18)
    Card(colors=CardDefaults.cardColors(containerColor=rationAccent.copy(alpha=.11f)),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth().clickable{showRationCard=true}.border(1.2.dp,rationAccent.copy(.70f),RoundedCornerShape(18.dp))){Row(Modifier.fillMaxWidth().padding(16.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Filled.ShoppingBasket,null,tint=rationAccent);Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Text("کالابرگ خانواده",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Text("استعلام رسمی، راهنمای شرایط و ثبت مانده",style=MaterialTheme.typography.bodySmall)};Text("←",color=rationAccent,style=MaterialTheme.typography.titleLarge)}}

   }else{
    val kind=selectedKind!!;val sectionMessages=messages.filter{it.kind==kind};val shown=if(kind==CivicMessageKind.UTILITY_BILL&&utilityFilter!=BILL_ALL)sectionMessages.filter{m->ir.kharjyar.app.core.sms.BillPaymentMatcher.matchesTypeFilter(utilityBills.firstOrNull{it.id==m.utilityBillId}?.type,m.body,utilityFilter)}else sectionMessages;val accent=civicAccent(kind)
    TextButton({selectedKind=null}){ManagementBackIcon();Text("بازگشت به قبوض شهروندی")}
    Text(civicSectionTitle(kind),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
    Text(civicSectionSubtitle(kind),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    if(kind==CivicMessageKind.UTILITY_BILL){Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){(listOf(BILL_ALL)+utilityBillTypes).forEach{type->FilterChip(utilityFilter==type,{utilityFilter=type},{Text(type)})}};Text("اشتراک‌های ثبت‌شده",fontWeight=FontWeight.Bold);if(utilityBills.isEmpty())Text("ابتدا شناسه قبض یا شماره اشتراک را ثبت کنید تا پیامک‌ها به محل درست متصل شوند.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant);val ambiguousTypes=utilityBills.filter{it.active}.groupingBy{it.type}.eachCount().filterValues{it>1}.keys;val billPayments=utilityBills.associate{b->b.id to ir.kharjyar.app.core.sms.BillPaymentMatcher.latestPaymentFor(b,billTxs,ambiguousTypes)};utilityBills.filter{utilityFilter==BILL_ALL||it.type==utilityFilter}.forEach{bill->Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=accent.copy(.06f))){Column(Modifier.padding(12.dp)){Text("${bill.title} • ${bill.type}",fontWeight=FontWeight.Bold);Text("شناسه/اشتراک: ${Digits.toPersian(bill.identifier)}",style=MaterialTheme.typography.bodySmall);if(bill.address.isNotBlank())Text(bill.address,style=MaterialTheme.typography.bodySmall);billPayments[bill.id]?.let{p->Row(Modifier.fillMaxWidth().padding(top=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){Icon(Icons.Filled.CheckCircle,null,modifier=Modifier.size(16.dp),tint=Color(0xFF1B9A61));Text("پرداخت شده • ${Money.format(p.amountRial,settings.moneyUnit)} • ${PersianDate.fromMillis(p.occurredAt).format()}",color=Color(0xFF1B9A61),style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Bold)}}}}};Text("پیامک‌های تطبیق‌یافته",fontWeight=FontWeight.Bold)}
    if(shown.isEmpty())Card(Modifier.fillMaxWidth()){Text("هنوز موردی در این بخش ثبت نشده است.",Modifier.padding(24.dp))}
    shown.forEach{m->Card(colors=CardDefaults.cardColors(containerColor=accent.copy(alpha=.10f)),shape=RoundedCornerShape(16.dp),modifier=Modifier.fillMaxWidth().border(1.3.dp,accent,RoundedCornerShape(16.dp))){Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(if(m.kind==CivicMessageKind.UTILITY_BILL)utilityBills.firstOrNull{it.id==m.utilityBillId}?.let{"${it.title} • ${it.type}"}?:ir.kharjyar.app.core.sms.BillPaymentMatcher.serviceTypes(m.body).firstOrNull()?.let{"قبض $it"}?:civicTitle(m.kind) else civicTitle(m.kind),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Text(if(m.read)"خوانده‌شده" else "جدید",color=if(m.read)Color(0xFF1B8F52) else Color(0xFFD33B45),fontWeight=FontWeight.Bold)};Text("${m.sender} • ${PersianDate.formatDateTime(m.receivedAt)}",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant);Text(m.body);Row{if(!m.read)TextButton({scope.launch{dao.updateMessage(m.copy(read=true))}}){Text("خواندم")};TextButton({scope.launch{dao.deleteMessage(m.id)}}){Text("حذف",color=MaterialTheme.colorScheme.error)}}}}}
   }
  }
  if(selectedKind==null)ThemedFloatingActionButton({chooser=true},Modifier.align(Alignment.BottomEnd).padding(20.dp)){Icon(Icons.Filled.Add,"افزودن پروفایل")}
  if(selectedKind==CivicMessageKind.UTILITY_BILL)ThemedExtendedFloatingActionButton(text={Text("ثبت اشتراک قبض")},onClick={entry=ENTRY_UTILITY_BILL},modifier=Modifier.align(Alignment.BottomEnd).padding(20.dp),icon={Icon(Icons.Filled.Add,null)})
  if(chooser)ModernChoiceDialog("افزودن پرونده","اطلاعاتی که می‌خواهید مدیریت کنید را انتخاب کنید",listOf(ModernChoiceOption("فرد تحت پوشش","ثبت مشخصات اعضای خانواده یا افراد مرتبط",Color(0xFF1B8F52),Icons.Filled.PersonAdd){chooser=false;entry=ENTRY_PERSON},ModernChoiceOption("وسیله نقلیه و پلاک","ثبت وسیله، مالک و شماره پلاک",Color(0xFF397BD5),Icons.Filled.DirectionsCar){chooser=false;entry=ENTRY_VEHICLE}),{chooser=false})
 }
}

@Composable private fun RationCardHub(onBack:()->Unit){
 val context=LocalContext.current
 val prefs=remember{context.getSharedPreferences("ration_card_local",android.content.Context.MODE_PRIVATE)}
 var members by remember{mutableStateOf(prefs.getInt("members",1).toString())}
 var balance by remember{mutableStateOf(prefs.getLong("balance",0L).takeIf{it>0}?.toString().orEmpty())}
 var lastChecked by remember{mutableStateOf(prefs.getString("checked","").orEmpty())}
 val memberCount=Digits.normalize(members).filter(Char::isDigit).toIntOrNull()?.coerceIn(1,20)?:1
 val announcedPerPerson=1_000_000L
 val estimated=memberCount*announcedPerPerson
 fun dial(value:String){runCatching{context.startActivity(Intent(Intent.ACTION_DIAL,Uri.parse(value)))} }
 Column(Modifier.fillMaxSize().background(managementPageBackground()).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  TextButton(onBack){ManagementBackIcon();Text("بازگشت به قبوض شهروندی")}
  ModernSummaryHero("کالابرگ خانواده","استعلام امن و مدیریت دستی اعتبار",Color(0xFFDA7A18),listOf(SummaryMetric("اعضای خانوار",Digits.toPersian(memberCount.toString()),Color(0xFFDA7A18),Icons.Filled.Groups),SummaryMetric("برآورد این مرحله","${Digits.group(estimated)} تومان",Color(0xFF1B8F52),Icons.Filled.ShoppingBasket)),Icons.Filled.ShoppingBasket)
  Card(colors=CardDefaults.cardColors(containerColor=Color(0xFFFFF4E7)),shape=RoundedCornerShape(18.dp)){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){Text("ملاک قطعی مشمول‌بودن",fontWeight=FontWeight.Bold,color=Color(0xFF9A5108));Text("فعال‌شدن اعتبار برای سرپرست خانوار در شبکه ملی اعتبار است. پیامک یا جدول دهک‌های قدیمی به‌تنهایی ملاک قطعی نیست.",style=MaterialTheme.typography.bodyMedium);Text("اعتبار نقدشدنی نیست، خرید می‌تواند در چند نوبت انجام شود و مانده استفاده‌نشده طبق اعلام طرح به دوره بعد منتقل می‌شود.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}}
  Text("استعلام رسمی",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
  Button({dial("tel:*500*1463%23")},Modifier.fillMaxWidth()){Icon(Icons.Filled.Dialpad,null);Spacer(Modifier.width(8.dp));Text("شماره‌گیری کد ‎*۵۰۰*۱۴۶۳#")}
  OutlinedButton({dial("tel:0216369")},Modifier.fillMaxWidth()){Icon(Icons.Filled.SupportAgent,null);Spacer(Modifier.width(8.dp));Text("تماس با پشتیبانی ۰۲۱-۶۳۶۹")}
  Text("روش‌های دیگر اعلام‌شده: برنامه شمیم، بخش کالابرگ پیام‌رسان بله و صندوق فروشگاه طرف قرارداد.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.errorContainer.copy(.55f))){Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){Text("هشدار کلاهبرداری",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.error);Text("سرشماره رسمی V.Refah است و پیامک رسمی کالابرگ لینک ندارد. کد ملی، رمز کارت یا رمز پویا را در لینک پیامکی وارد نکنید.",style=MaterialTheme.typography.bodySmall)}}
  Text("دفترچه محلی کالابرگ",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
  Text("این اطلاعات فقط روی همین گوشی ذخیره می‌شود و استعلام دولتی محسوب نمی‌شود.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  OutlinedTextField(members,{members=Digits.normalize(it).filter(Char::isDigit).take(2)},label={Text("تعداد اعضای خانوار")},singleLine=true,modifier=Modifier.fillMaxWidth())
  OutlinedTextField(balance,{balance=Digits.normalize(it).filter(Char::isDigit).take(12)},label={Text("مانده‌ای که از مسیر رسمی دیده‌اید (تومان)")},supportingText={Text(balance.toLongOrNull()?.let{"${Digits.group(it)} تومان"}?:"—")},singleLine=true,modifier=Modifier.fillMaxWidth())
  OutlinedTextField(lastChecked,{lastChecked=it.take(40)},label={Text("تاریخ آخرین استعلام (مثلاً ۲۵ مهر ۱۴۰۵)")},singleLine=true,modifier=Modifier.fillMaxWidth())
  Button({prefs.edit().putInt("members",memberCount).putLong("balance",balance.toLongOrNull()?:0L).putString("checked",lastChecked.trim()).apply();showSavedMessage(context,"اطلاعات کالابرگ")},Modifier.fillMaxWidth()){Text("ذخیره اطلاعات روی دستگاه")}
  Text("اقلام طرح معمولاً سبد کالاهای اساسی مانند لبنیات، گوشت، مرغ، تخم‌مرغ، حبوبات، برنج، روغن، ماکارونی، قند و شکر را پوشش می‌دهد؛ فهرست قطعی و مهلت هر مرحله را هنگام استعلام رسمی بررسی کنید.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
 }
}

private fun civicSectionTitle(kind:Int)=when(kind){CivicMessageKind.TRAFFIC_FINE->"جرائم راهنمایی و رانندگی";CivicMessageKind.UTILITY_BILL->"قبوض خدماتی";CivicMessageKind.INSURANCE->"بیمه و خدمات پوشش";else->"ابلاغیه‌ها و عدل‌ایران"}
private fun civicSectionSubtitle(kind:Int)=when(kind){CivicMessageKind.TRAFFIC_FINE->"جریمه‌ها و پیامک‌های مرتبط با پلاک‌های ثبت‌شده";CivicMessageKind.UTILITY_BILL->"قبوض آب، برق، گاز و سایر خدمات";CivicMessageKind.INSURANCE->"اطلاعیه‌های بیمه افراد تحت پوشش";else->"متن کامل پیامک‌های قضایی و ابلاغ الکترونیک"}

@Composable private fun CivicSummary(label:String,count:Int,color:Color,modifier:Modifier){Card(modifier,colors=CardDefaults.cardColors(containerColor=color.copy(.10f))){Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(Digits.toPersian(count.toString()),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,color=color);Text(label)}}}
private fun civicAccent(kind:Int)=when(kind){CivicMessageKind.TRAFFIC_FINE->Color(0xFFD33B45);CivicMessageKind.UTILITY_BILL->Color(0xFF1B8F52);CivicMessageKind.INSURANCE->Color(0xFF367BD6);else->Color(0xFF8254B8)}
private fun civicTitle(kind:Int)=when(kind){CivicMessageKind.TRAFFIC_FINE->"جریمه راهنمایی و رانندگی";CivicMessageKind.UTILITY_BILL->"قبض خدماتی";CivicMessageKind.INSURANCE->"بیمه";else->"اطلاع‌رسانی عدل‌ایران"}
private fun utilityBillType(message:CivicMessageEntity):String{val text="${message.sender} ${message.body}";return when{listOf("آب","آبفا").any{text.contains(it,true)}->"آب";listOf("برق","توانیر").any{text.contains(it,true)}->"برق";listOf("گاز").any{text.contains(it,true)}->"گاز";listOf("تلفن","مخابرات").any{text.contains(it,true)}->"تلفن";else->"سایر"}}

@Composable private fun CivicBillEntry(vm:AppViewModel,onDone:()->Unit,onCancel:()->Unit){
 val context=LocalContext.current;val scope=rememberCoroutineScope();var type by remember{mutableStateOf("آب")};var title by remember{mutableStateOf("")};var billId by remember{mutableStateOf("")};var address by remember{mutableStateOf("")};var note by remember{mutableStateOf("")}
 Column(Modifier.fillMaxSize().background(managementPageBackground()).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  TextButton(onCancel){ManagementBackIcon();Text("بازگشت به قبوض خدماتی")}
  Text("ثبت اشتراک قبض",style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
  Text("شناسه قبض یا شماره اشتراک را یک‌بار ثبت کنید. از این پس فقط پیامکی که همین شناسه را داشته باشد به این قبض متصل می‌شود.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  Text("نوع خدمت");Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){utilityBillTypes.forEach{item->FilterChip(type==item,{type=item},{Text(item)})}}
  OutlinedTextField(title,{title=it},label={Text("عنوان محل (مثلاً برق خانه)")},modifier=Modifier.fillMaxWidth(),singleLine=true)
  OutlinedTextField(billId,{billId=Digits.normalize(it).filter(Char::isDigit)},label={Text("شناسه قبض یا شماره اشتراک")},modifier=Modifier.fillMaxWidth(),singleLine=true)
  OutlinedTextField(address,{address=it},label={Text("آدرس یا محل مصرف (اختیاری)")},modifier=Modifier.fillMaxWidth())
  OutlinedTextField(note,{note=it},label={Text("توضیحات (اختیاری)")},modifier=Modifier.fillMaxWidth(),minLines=2)
  Button({scope.launch{val id=ir.kharjyar.app.core.sms.UtilityBillMatcher.normalizeIdentifier(billId);val result=vm.repo.db.civicDao().insertUtilityBill(UtilityBillProfileEntity(title=title.trim(),type=type,identifier=id,address=address.trim(),note=note.trim()));if(result>0){showSavedMessage(context,"اشتراک قبض");onDone()}}},enabled=title.isNotBlank()&&ir.kharjyar.app.core.sms.UtilityBillMatcher.normalizeIdentifier(billId).length>=4,modifier=Modifier.fillMaxWidth()){Text("ثبت شناسه و فعال‌کردن تشخیص پیامک")}
 }
}

@Composable private fun CivicProfileEntry(vm:AppViewModel,kind:Int,onDone:()->Unit,onCancel:()->Unit){val context=LocalContext.current;val dao=vm.repo.db.civicDao();val people by dao.observePeople().collectAsState(initial=emptyList());val scope=rememberCoroutineScope();var name by remember{mutableStateOf("")};var relation by remember{mutableStateOf("")};var insurer by remember{mutableStateOf("")};var policy by remember{mutableStateOf("")};var vehicleTitle by remember{mutableStateOf("")};var plate by remember{mutableStateOf("")};var owner by remember{mutableStateOf<Long?>(null)};val person=kind==ENTRY_PERSON;val accent=if(person)Color(0xFF1B8F52) else Color(0xFFD33B45)
 Column(Modifier.fillMaxSize().background(managementPageBackground()).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){TextButton(onCancel){ManagementBackIcon();Text("بازگشت به فهرست")};ModernSummaryHero(if(person)"ثبت فرد تحت پوشش" else "ثبت وسیله نقلیه و پلاک",if(person)"اتصال پیامک‌های بیمه و خدمات به اعضای خانواده" else "دسته‌بندی جرائم و پیامک‌های مرتبط با خودرو",accent,listOf(SummaryMetric(if(person)"نام فرد" else "عنوان وسیله",if(person)name.ifBlank{"—"} else vehicleTitle.ifBlank{"—"},accent,if(person)Icons.Filled.Person else Icons.Filled.DirectionsCar),SummaryMetric(if(person)"نسبت" else "پلاک",if(person)relation.ifBlank{"—"} else plate.ifBlank{"—"},MaterialTheme.colorScheme.primary,if(person)Icons.Filled.Groups else Icons.Filled.FactCheck)),if(person)Icons.Filled.PersonAdd else Icons.Filled.DirectionsCar);if(person){OutlinedTextField(name,{name=it},label={Text("نام")},modifier=Modifier.fillMaxWidth());OutlinedTextField(relation,{relation=it},label={Text("نسبت")},modifier=Modifier.fillMaxWidth());OutlinedTextField(insurer,{insurer=it},label={Text("شرکت یا سازمان بیمه")},modifier=Modifier.fillMaxWidth());OutlinedTextField(policy,{policy=it},label={Text("شماره بیمه‌نامه")},modifier=Modifier.fillMaxWidth())}else{OutlinedTextField(vehicleTitle,{vehicleTitle=it},label={Text("عنوان خودرو")},modifier=Modifier.fillMaxWidth());OutlinedTextField(plate,{plate=it},label={Text("شماره پلاک")},modifier=Modifier.fillMaxWidth());if(people.isNotEmpty()){Text("مالک");Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){people.forEach{p->FilterChip(owner==p.id,{owner=p.id},{Text(p.name)})}}}else Text("در صورت نیاز، ابتدا یک فرد تحت پوشش ثبت کنید.",style=MaterialTheme.typography.bodySmall)};Button({scope.launch{if(person)dao.insertPerson(CoveredPersonEntity(name=name.trim(),relation=relation.trim(),insuranceProvider=insurer.trim(),policyNumber=policy.trim()))else dao.insertVehicle(VehicleEntity(ownerId=owner,title=vehicleTitle.trim(),plate=plate.trim()));showSavedMessage(context,"اطلاعات");onDone()}},enabled=if(person)name.isNotBlank()else vehicleTitle.isNotBlank()&&plate.isNotBlank(),modifier=Modifier.fillMaxWidth(),border=BorderStroke(1.5.dp,accent)){Text(if(person)"ثبت فرد" else "ثبت وسیله نقلیه")}}
}
