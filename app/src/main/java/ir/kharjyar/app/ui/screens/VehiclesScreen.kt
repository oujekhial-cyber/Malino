package ir.kharjyar.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import ir.kharjyar.app.ui.components.ThemedFloatingActionButton
import ir.kharjyar.app.ui.components.ModernChoiceDialog
import ir.kharjyar.app.ui.components.ModernChoiceOption
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import ir.kharjyar.app.R
import ir.kharjyar.app.ui.theme.LocalAppSkin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.money.Money
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.*
import ir.kharjyar.app.ui.AppViewModel
import ir.kharjyar.app.ui.components.showSavedMessage
import ir.kharjyar.app.ui.components.PersianDateField
import ir.kharjyar.app.ui.components.ComboBox
import ir.kharjyar.app.ui.components.opaqueCardTint
import ir.kharjyar.app.ui.components.SwipeActionRow
import ir.kharjyar.app.ui.components.VehicleGraphic
import ir.kharjyar.app.ui.components.ManagementBackIcon
import ir.kharjyar.app.ui.components.normalizeVehicleTitle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val VEHICLE_ENTRY=1
private const val SERVICE_ENTRY=2

@Composable fun VehiclesScreen(vm:AppViewModel){val dao=vm.repo.db.civicDao();val vehicles by dao.observeVehicles().collectAsState(initial=emptyList());val people by dao.observePeople().collectAsState(initial=emptyList());val messages by dao.observeMessages().collectAsState(initial=emptyList());val services by dao.observeOilServices().collectAsState(initial=emptyList());val settings by vm.settings.collectAsState();val pending by vm.pendingFeatureCommand.collectAsState();val vehicleDraft=pending?.takeIf{it.action=="vehicle_record"};val scope=rememberCoroutineScope();var entry by remember(vehicleDraft){mutableStateOf<Int?>(if(vehicleDraft!=null)VEHICLE_ENTRY else null)};var chooser by remember{mutableStateOf(false)};var filter by remember{mutableStateOf<Int?>(null)};var selectedVehicleId by remember{mutableStateOf<Long?>(null)};var editingVehicleId by remember{mutableStateOf<Long?>(null)};var editingServiceId by remember{mutableStateOf<Long?>(null)};var pendingDelete by remember{mutableStateOf<VehicleEntity?>(null)};var vehicleOrder by remember{mutableStateOf<List<Long>>(emptyList())};var draggingPlateId by remember{mutableStateOf<Long?>(null)};var plateDragY by remember{mutableFloatStateOf(0f)};var dragStartIndex by remember{mutableIntStateOf(-1)};var dragTargetIndex by remember{mutableIntStateOf(-1)};var vehicleAutoScrollEdge by remember{mutableIntStateOf(0)};var vehicleAutoScrollJob by remember{mutableStateOf<Job?>(null)};var settlingVehicleIds by remember{mutableStateOf<Set<Long>>(emptySet())};val displacedCardY=remember{Animatable(0f)};val cardHeights=remember{mutableStateMapOf<Long,Float>()};val cardWindowY=remember{mutableStateMapOf<Long,Float>()};val vehicleEdgePx=with(LocalDensity.current){96.dp.toPx()};val vehicleScrollStepPx=with(LocalDensity.current){7.dp.toPx()};val vehicleWindowHeightPx=with(LocalDensity.current){LocalConfiguration.current.screenHeightDp.dp.toPx()}
 var detailTab by rememberSaveable(selectedVehicleId){mutableIntStateOf(0)}
 LaunchedEffect(vehicles.map{it.id},settings.vehicleOrder){if(draggingPlateId==null){val valid=settings.vehicleOrder.filter{id->vehicles.any{it.id==id}};vehicleOrder=valid+vehicles.map{it.id}.filterNot{it in valid}}}
 BackHandler(enabled=entry!=null||selectedVehicleId!=null){if(entry!=null){entry=null;editingVehicleId=null;editingServiceId=null}else selectedVehicleId=null}
 if(entry!=null){VehicleEntryPage(vm,entry!!,vehicles.firstOrNull{it.id==editingVehicleId},vehicleDraft,{entry=null;editingVehicleId=null;editingServiceId=null;vm.clearFeatureCommand()},{entry=null;editingVehicleId=null;editingServiceId=null;vm.clearFeatureCommand()},serviceVehicleId=selectedVehicleId,existingService=services.firstOrNull{it.id==editingServiceId});return}
 selectedVehicleId?.let{id->vehicles.firstOrNull{it.id==id}?.let{vehicle->VehiclePlateDetail(vehicle,people,services,messages,settings.moneyUnit,dao,vm.repo.db,detailTab,{detailTab=it},{selectedVehicleId=null},{editingServiceId=null;entry=SERVICE_ENTRY},{editingServiceId=it.id;entry=SERVICE_ENTRY});return}}
 fun allFines(v:VehicleEntity):List<CivicMessageEntity> = messages.filter { message ->
  message.kind==CivicMessageKind.TRAFFIC_FINE &&
   (message.vehicleId==v.id || (message.vehicleId==null && ir.kharjyar.app.core.sms.IranianPlateMatcher.matches(message.body,v.plate)))
 }
 fun unreadFines(v:VehicleEntity):List<CivicMessageEntity> = allFines(v).filter{!it.read}
 val orderedVehicles=(vehicleOrder.mapNotNull{id->vehicles.firstOrNull{it.id==id}}+vehicles.filterNot{it.id in vehicleOrder});val shown=orderedVehicles.filter{filter==null||(filter==1&&unreadFines(it).isNotEmpty())||(filter==0&&unreadFines(it).isEmpty())};val vehicleListScroll=rememberScrollState();Box(Modifier.fillMaxSize().background(vehiclePageBackground())){Column(Modifier.fillMaxSize().verticalScroll(vehicleListScroll).padding(start=16.dp,end=16.dp,top=12.dp,bottom=92.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){VehicleSectionHero("وسایل نقلیه", "وضعیت جرائم پلاک‌های ثبت‌شده", Icons.Filled.DirectionsCar,
 listOf("بدون جریمه جدید" to Digits.toPersian(vehicles.count{unreadFines(it).isEmpty()}.toString()), "دارای جریمه جدید" to Digits.toPersian(vehicles.count{unreadFines(it).isNotEmpty()}.toString())));Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){FilterChip(filter==null,{filter=null},{Text("همه")});FilterChip(filter==0,{filter=0},{Text("عادی")});FilterChip(filter==1,{filter=1},{Text("جریمه جدید")})};Text("برای تغییر ترتیب، هر جای کارت را نگه دارید و آزادانه بالا یا پایین بکشید.",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant);if(shown.isEmpty())Card(Modifier.fillMaxWidth()){Text(if(vehicles.isEmpty())"برای شروع، وسیله نقلیه خود را ثبت کنید." else "وسیله نقلیه‌ای در این فیلتر نیست.",Modifier.padding(24.dp))};shown.forEachIndexed{cardIndex,vehicle->
 val fines=unreadFines(vehicle);val totalFineRial=allFines(vehicle).mapNotNull{ir.kharjyar.app.core.sms.TrafficFineParser.amountRial(it.body)}.sum();val accent=if(fines.isEmpty())Color(0xFF20A565) else Color(0xFFE14B55);val ownerName=vehicle.ownerName.ifBlank{vehicle.ownerId?.let{id->people.firstOrNull{it.id==id}?.name}?:"خودم"};val vehicleServices=services.filter{it.vehicleId==vehicle.id};val latest=vehicleServices.maxByOrNull{it.servicedAt}
 val liveStep=(cardHeights.values.average().takeIf{!it.isNaN()&&it>0}?:220.0).toFloat()+10f
 val liveDisplacement=when{draggingPlateId==null||vehicle.id==draggingPlateId->0f;dragStartIndex<dragTargetIndex&&cardIndex in (dragStartIndex+1)..dragTargetIndex->-liveStep;dragTargetIndex<dragStartIndex&&cardIndex in dragTargetIndex until dragStartIndex->liveStep;else->0f}
 val liveCardY by animateFloatAsState(liveDisplacement,tween(620),label="vehicleNeighborSettle")
 SwipeActionRow(onDelete={pendingDelete=vehicle},onEdit={editingVehicleId=vehicle.id;entry=VEHICLE_ENTRY},enabled=draggingPlateId==null,modifier=Modifier.onGloballyPositioned{coordinates->cardHeights[vehicle.id]=coordinates.size.height.toFloat();cardWindowY[vehicle.id]=coordinates.positionInWindow().y}.zIndex(if(draggingPlateId==vehicle.id)10f else 0f).graphicsLayer{translationY=when{draggingPlateId==vehicle.id->plateDragY;vehicle.id in settlingVehicleIds->displacedCardY.value;else->liveCardY};scaleX=if(draggingPlateId==vehicle.id)1.018f else 1f;scaleY=if(draggingPlateId==vehicle.id)1.018f else 1f;shadowElevation=if(draggingPlateId==vehicle.id)18f else 0f}.pointerInput(vehicle.id,shown.map{it.id}){detectDragGesturesAfterLongPress(
  onDragStart={draggingPlateId=vehicle.id;plateDragY=0f;dragStartIndex=shown.indexOfFirst{it.id==vehicle.id};dragTargetIndex=dragStartIndex;vehicleAutoScrollEdge=0;vehicleAutoScrollJob?.cancel();vehicleAutoScrollJob=null},
  onDragCancel={vehicleAutoScrollJob?.cancel();vehicleAutoScrollJob=null;vehicleAutoScrollEdge=0;draggingPlateId=null;plateDragY=0f;dragStartIndex=-1;dragTargetIndex=-1},
  onDragEnd={
   val visibleIds=shown.map{it.id};val startIndex=dragStartIndex.coerceIn(0,(visibleIds.lastIndex).coerceAtLeast(0));val averageHeight=(cardHeights.values.average().takeIf{!it.isNaN()&&it>0}?:220.0).toFloat()+10f;val targetIndex=dragTargetIndex.coerceIn(0,visibleIds.lastIndex.coerceAtLeast(0))
   if(visibleIds.isNotEmpty()&&targetIndex!=startIndex){val reordered=visibleIds.toMutableList();reordered.removeAt(startIndex);reordered.add(targetIndex,vehicle.id);val iterator=reordered.iterator();vehicleOrder=vehicleOrder.map{id->if(id in visibleIds)iterator.next()else id};val affected=if(targetIndex>startIndex)visibleIds.subList(startIndex+1,targetIndex+1).toSet()else visibleIds.subList(targetIndex,startIndex).toSet();scope.launch{settlingVehicleIds=affected;displacedCardY.snapTo(if(targetIndex>startIndex)averageHeight else -averageHeight);displacedCardY.animateTo(0f,tween(760));settlingVehicleIds=emptySet()}}
   scope.launch{vm.settingsRepo.setVehicleOrder(vehicleOrder)};vehicleAutoScrollJob?.cancel();vehicleAutoScrollJob=null;vehicleAutoScrollEdge=0;draggingPlateId=null;plateDragY=0f;dragStartIndex=-1;dragTargetIndex=-1
  }
 ){change,drag->change.consume();plateDragY+=drag.y;val fingerWindowY=(cardWindowY[vehicle.id]?:0f)+change.position.y;val edge=when{fingerWindowY<vehicleEdgePx->-1;fingerWindowY>vehicleWindowHeightPx-vehicleEdgePx->1;else->0};if(edge!=vehicleAutoScrollEdge){vehicleAutoScrollEdge=edge;vehicleAutoScrollJob?.cancel();vehicleAutoScrollJob=null;if(edge!=0)vehicleAutoScrollJob=scope.launch{while(draggingPlateId==vehicle.id&&vehicleAutoScrollEdge==edge){val consumed=vehicleListScroll.dispatchRawDelta(edge*vehicleScrollStepPx);if(kotlin.math.abs(consumed)<.5f)break;plateDragY+=consumed;val autoStep=(cardHeights.values.average().takeIf{!it.isNaN()&&it>0}?:220.0).toFloat()+10f;dragTargetIndex=(dragStartIndex+kotlin.math.round(plateDragY/autoStep).toInt()).coerceIn(0,shown.lastIndex.coerceAtLeast(0));delay(16)}}};val step=(cardHeights.values.average().takeIf{!it.isNaN()&&it>0}?:220.0).toFloat()+10f;dragTargetIndex=(dragStartIndex+kotlin.math.round(plateDragY/step).toInt()).coerceIn(0,shown.lastIndex.coerceAtLeast(0))}}){Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface.copy(alpha=1f)),shape=RoundedCornerShape(22.dp),elevation=CardDefaults.cardElevation(3.dp),modifier=Modifier.fillMaxWidth().border(1.dp,MaterialTheme.colorScheme.outlineVariant.copy(.6f),RoundedCornerShape(22.dp))){
  Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(opaqueCardTint(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.surface, .07f),MaterialTheme.colorScheme.surface,MaterialTheme.colorScheme.surface))).clickable{selectedVehicleId=vehicle.id}.padding(15.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){VehicleGraphic(vehicle.title,vehicle.vehicleType,accent,size=50.dp);Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)){Text(vehicle.title,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Text("${vehicle.vehicleType} • مالک: $ownerName",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)};Surface(color=accent.copy(.14f),shape=RoundedCornerShape(50)){Text(if(fines.isEmpty())"عادی" else "${Digits.toPersian(fines.size.toString())} جریمه جدید",Modifier.padding(horizontal=10.dp,vertical=5.dp),color=accent,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelMedium)}}
   VehiclePlateBadge(vehicle.plate)
   if(totalFineRial>0)Text("جمع جرائم: ${Money.format(totalFineRial,settings.moneyUnit)}",color=Color(0xFFE14B55),fontWeight=FontWeight.Bold)
   if(latest!=null){HorizontalDivider();Text("آخرین سرویس در کیلومتر ${Digits.toPersian(latest.currentKm.toString())}");Text("${latest.serviceType} بعدی: "+(if(latest.nextKm!=NO_SERVICE_MILEAGE) "${Digits.toPersian(latest.nextKm.toString())} کیلومتر" else "کیلومتر تعیین نشده")+(if(latest.nextDueAt!=Long.MAX_VALUE)" • ${PersianDate.fromMillis(latest.nextDueAt).format()}" else ""),color=accent)}else Text("سرویس تعویض روغن ثبت نشده است.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
   Text("برای ویرایش به راست و برای حذف به چپ بکشید",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  }
 }
 }
}
 }
 ThemedFloatingActionButton({chooser=true},Modifier.align(Alignment.BottomEnd).padding(20.dp)){Icon(Icons.Filled.Add,"افزودن")}
 if(chooser)ModernChoiceDialog("ثبت در پرونده خودرو","وسیله یا سرویس موردنظر را انتخاب کنید",listOf(ModernChoiceOption("وسیله نقلیه و پلاک","ثبت خودرو، موتور، وانت یا وسیله سنگین",Color(0xFF1B8F52),Icons.Filled.DirectionsCar){chooser=false;editingVehicleId=null;entry=VEHICLE_ENTRY},ModernChoiceOption("سرویس و تعویض روغن",if(vehicles.isEmpty())"ابتدا یک وسیله نقلیه ثبت کنید" else "ثبت کیلومتر، قطعات و موعد سرویس بعدی",Color(0xFFD9822B),Icons.Filled.Build,vehicles.isNotEmpty()){chooser=false;entry=SERVICE_ENTRY}),{chooser=false})
 pendingDelete?.let{vehicle->AlertDialog(onDismissRequest={pendingDelete=null},title={Text("حذف وسیله نقلیه؟")},text={Text("«${vehicle.title}» و سوابق سرویس آن حذف می‌شوند. پیامک‌ها و جرائم اصلی حذف نخواهند شد.")},confirmButton={Button({scope.launch{dao.detachVehicleMessages(vehicle.id);dao.deleteVehicleServices(vehicle.id);dao.deleteVehicle(vehicle.id);pendingDelete=null}}){Text("تأیید")}},dismissButton={TextButton({pendingDelete=null}){Text("انصراف")}})}
}
}

@Composable
private fun VehiclePlateDetail(
    vehicle: VehicleEntity,
    people: List<CoveredPersonEntity>,
    services: List<VehicleOilServiceEntity>,
    messages: List<CivicMessageEntity>,
    unit: ir.kharjyar.app.core.money.MoneyUnit,
    dao: CivicDao,
    vmDb: KharjYarDatabase,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onBack: () -> Unit,
    onAddService: () -> Unit,
    onEditService: (VehicleOilServiceEntity) -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var pendingDeleteService by remember { mutableStateOf<VehicleOilServiceEntity?>(null) }
    val ownerName = vehicle.ownerName.ifBlank { vehicle.ownerId?.let { id -> people.firstOrNull { it.id == id }?.name } ?: "خودم" }
    val records = remember(vehicle, services, messages) { vehicleDetailRecords(vehicle, services, messages) }
    VehicleDetailContent(vehicle, ownerName, records, unit, selectedTab, onTabSelected, onBack, onAddService,
        onEditService = onEditService, onDeleteService = { pendingDeleteService = it }) { message ->
        scope.launch { dao.updateMessage(message.copy(read = true, vehicleId = vehicle.id)) }
    }
    pendingDeleteService?.let { service ->
        AlertDialog(onDismissRequest = { pendingDeleteService = null }, title = { Text("حذف سابقه سرویس؟") },
            text = { Text("این سرویس و یادآور مربوط به آن حذف می‌شوند.") },
            confirmButton = { TextButton(onClick = { scope.launch { deleteVehicleService(vmDb, context, service); pendingDeleteService = null } }) { Text("حذف") } },
            dismissButton = { TextButton(onClick = { pendingDeleteService = null }) { Text("انصراف") } })
    }
}

/** The two tabs keep the existing records and actions, but never display both lists at once. */
@Composable
internal fun VehicleDetailContent(
    vehicle: VehicleEntity,
    ownerName: String,
    records: VehicleDetailRecords,
    unit: ir.kharjyar.app.core.money.MoneyUnit,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onBack: () -> Unit,
    onAddService: () -> Unit,
    onEditService: (VehicleOilServiceEntity) -> Unit = {},
    onDeleteService: (VehicleOilServiceEntity) -> Unit = {},
    onMarkRead: (CivicMessageEntity) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    var selectedMessage by remember { mutableStateOf<CivicMessageEntity?>(null) }
    var expandedServiceType by rememberSaveable(vehicle.id) { mutableStateOf<String?>(null) }
    val serviceGroups = remember(records.services) { vehicleServiceGroups(records.services) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(vehiclePageBackground()).testTag("vehicle-detail"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "hero") { VehicleDetailHero(vehicle, accent, onBack) }
        item(key = "summary") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VehiclePlateBadge(vehicle.plate)
                VehicleDetailSummary(vehicle, ownerName, records, unit)
            }
        }
        item(key = "tabs") {
            TabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).testTag("vehicle-detail-tabs"),
                containerColor = opaqueCardTint(accent, surface, .09f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                indicator = {}, divider = {}
            ) {
                VehicleDetailTab(selectedTab == 0, { onTabSelected(0) }, "جرائم و پیامک‌ها", Icons.Filled.MailOutline, "vehicle-tab-messages")
                VehicleDetailTab(selectedTab == 1, { onTabSelected(1) }, "سوابق سرویس", Icons.Filled.Build, "vehicle-tab-services")
            }
        }
        if (selectedTab == 0) {
            item(key = "message-heading") { Text("جرائم و پیامک‌های این پلاک", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (records.messages.isEmpty()) item(key = "no-messages") { EmptyDetailCard("هنوز پیامکی برای این پلاک ثبت نشده است.") }
            items(records.messages, key = { "message-${it.id}" }) { message ->
                VehicleMessageCard(message, unit, accent) { selectedMessage = message }
            }
        } else {
            item(key = "service-heading") {
                Row(Modifier.fillMaxWidth().testTag("vehicle-service-heading"), verticalAlignment = Alignment.CenterVertically) {
                    Text("سوابق سرویس", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onAddService) { Icon(Icons.Filled.Add, null); Text("ثبت سرویس") }
                }
            }
            if (records.services.isEmpty()) item(key = "no-services") { EmptyDetailCard("هنوز سابقه سرویسی ثبت نشده است.") }
            serviceGroups.forEach { group ->
                item(key = "service-summary-${group.serviceType}") {
                    VehicleServiceSummary(group, accent, expandedServiceType == group.serviceType) {
                        expandedServiceType = if (expandedServiceType == group.serviceType) null else group.serviceType
                    }
                }
                if (expandedServiceType == group.serviceType) {
                    item(key = "service-history-heading-${group.serviceType}") {
                        Text("همه سوابق این سرویس؛ برای ویرایش یا حذف کارت را بکشید", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    items(group.history, key = { "service-${it.id}" }) { service ->
                        SwipeActionRow(onEdit = { onEditService(service) }, onDelete = { onDeleteService(service) }) {
                            VehicleServiceCard(service, accent)
                        }
                    }
                }
            }
        }
    }
    selectedMessage?.let { message ->
        AlertDialog(onDismissRequest = { selectedMessage = null }, title = { Text("متن کامل پیامک") },
            text = { Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                Text(PersianDate.formatDateTime(message.receivedAt), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp)); Text(message.body)
            } },
            confirmButton = { TextButton(onClick = { selectedMessage = null }) { Text("بستن") } },
            dismissButton = { if (!message.read) TextButton(onClick = { onMarkRead(message); selectedMessage = null }) { Text("علامت‌گذاری به‌عنوان خوانده‌شده") } })
    }
}

/** A shared, theme-aware backdrop keeps all vehicle pages in the same visual family. */
@Composable
private fun vehiclePageBackground(): Brush {
    val surface = MaterialTheme.colorScheme.surface
    val accent = MaterialTheme.colorScheme.primary
    return if (LocalAppSkin.current.dark) Brush.verticalGradient(listOf(opaqueCardTint(accent, surface, .12f), surface, surface))
    else Brush.verticalGradient(listOf(opaqueCardTint(accent, surface, .10f), surface, opaqueCardTint(accent, surface, .06f)))
}

@Composable
private fun VehicleSectionHero(title: String, subtitle: String, icon: ImageVector, metrics: List<Pair<String, String>>) {
    val accent = MaterialTheme.colorScheme.primary
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(4.dp)) {
        Box(Modifier.fillMaxWidth().background(Color(0xFF102044))) {
            Image(painterResource(R.drawable.vehicle_detail_road), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color(0xFF0A1636).copy(.92f), accent.copy(.68f), Color(0xFF0A1636).copy(.89f)))))
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(15.dp), color = Color.White.copy(.16f)) {
                        Icon(icon, null, Modifier.padding(10.dp).size(26.dp), tint = Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(subtitle, color = Color.White.copy(.88f), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    metrics.forEach { (label, value) ->
                        Surface(Modifier.weight(1f), color = Color.White.copy(.15f), shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(label, color = Color.White.copy(.90f), style = MaterialTheme.typography.labelSmall)
                                Text(value, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun VehicleDetailHero(vehicle: VehicleEntity, accent: Color, onBack: () -> Unit) {
    val hero = when (vehicleHeroForDisplay(vehicle.title, vehicle.vehicleType)) {
        VehicleHeroModel.PARS -> R.drawable.vehicle_hero_pars
        VehicleHeroModel.PEUGEOT_405 -> R.drawable.vehicle_hero_405
        VehicleHeroModel.PEUGEOT_206 -> R.drawable.vehicle_hero_206
        VehicleHeroModel.SAMAND -> R.drawable.vehicle_hero_samand
        VehicleHeroModel.PRIDE_131 -> R.drawable.vehicle_hero_pride
        VehicleHeroModel.DENA_PLUS -> R.drawable.vehicle_hero_dena
        VehicleHeroModel.SHAHIN -> R.drawable.vehicle_hero_shahin
        VehicleHeroModel.PEUGEOT_207 -> R.drawable.vehicle_hero_207
        VehicleHeroModel.QUICK -> R.drawable.vehicle_hero_quick
        VehicleHeroModel.TARA -> R.drawable.vehicle_hero_tara
        VehicleHeroModel.SAINA_S -> R.drawable.vehicle_hero_saina
        VehicleHeroModel.X55_PRO -> R.drawable.vehicle_hero_x55pro
        VehicleHeroModel.JAC_S5 -> R.drawable.vehicle_hero_jacs5
        VehicleHeroModel.TIGGO_7_PRO -> R.drawable.vehicle_hero_tiggo7pro
        VehicleHeroModel.ARRIZO_6_PRO -> R.drawable.vehicle_hero_arrizo6pro
        VehicleHeroModel.FIDELITY_PRIME -> R.drawable.vehicle_hero_fidelityprime
        VehicleHeroModel.PEUGEOT_206_SD -> R.drawable.vehicle_hero_206sd
        VehicleHeroModel.SOREN_PLUS -> R.drawable.vehicle_hero_sorenplus
        VehicleHeroModel.TIBA_2 -> R.drawable.vehicle_hero_tiba2
        VehicleHeroModel.TONDAR_90 -> R.drawable.vehicle_hero_tondar90
        VehicleHeroModel.DENA_BASE -> R.drawable.vehicle_hero_denabase
        VehicleHeroModel.TIGGO_8_PRO_MAX -> R.drawable.vehicle_hero_tiggo8promax
        VehicleHeroModel.DIGNITY_PRIME -> R.drawable.vehicle_hero_dignityprime
        VehicleHeroModel.LAMARI_EAMA -> R.drawable.vehicle_hero_lamarieama
        VehicleHeroModel.JAC_J4 -> R.drawable.vehicle_hero_jacj4
        VehicleHeroModel.HONDA_CG125 -> R.drawable.vehicle_hero_cg125
        VehicleHeroModel.BAJAJ_NS200 -> R.drawable.vehicle_hero_ns200
        VehicleHeroModel.YAMAHA_NMAX155 -> R.drawable.vehicle_hero_nmax155
        VehicleHeroModel.HONDA_CLICK150 -> R.drawable.vehicle_hero_click150
        VehicleHeroModel.TAXI_SAMAND -> R.drawable.vehicle_hero_taxi_samand
        VehicleHeroModel.TAXI_PRIDE_131 -> R.drawable.vehicle_hero_taxi_pride
        VehicleHeroModel.TAXI_PEUGEOT_405 -> R.drawable.vehicle_hero_taxi_405
        null -> null
    }
    val genericCar = hero == null && useGenericCarHero(vehicle.vehicleType)
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(5.dp)) {
        Column(Modifier.background(Color(0xFF101B2D))) {
            Box(Modifier.fillMaxWidth().height(260.dp)) {
                Image(painterResource(hero ?: if (genericCar) R.drawable.vehicle_hero_generic_car else R.drawable.vehicle_detail_road), contentDescription = null,
                    modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color(0xFF101D48).copy(.42f), Color.Transparent, Color(0xFF101D48).copy(.45f)))))
                if (hero == null && !genericCar) Box(Modifier.align(Alignment.Center), contentAlignment = Alignment.Center) {
                    VehicleGraphic(vehicle.title,vehicle.vehicleType,Color(0xFFE6EEF7),size=160.dp,showBrandLogo=false,showTile=false)
                } else {
                    Text("تصویر نمونه", Modifier.align(Alignment.BottomStart).padding(12.dp)
                        .background(Color(0xFF101B2D), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 5.dp),
                        color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Row(Modifier.fillMaxWidth().background(Color(0xFF101B2D)).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onBack, colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) {
                        Icon(if (LocalLayoutDirection.current == LayoutDirection.Rtl) Icons.Filled.ArrowForward else Icons.Filled.ArrowBack, "بازگشت به فهرست پلاک‌ها")
                    }
                    Text("وسایل نقلیه", Modifier.weight(1f), color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Spacer(Modifier.width(48.dp))
                }
            }
            Row(Modifier.fillMaxWidth().background(Color(0xFF101B2D)).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(vehicle.title, Modifier.weight(1f).testTag("vehicle-hero-title"), color = Color.White,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(10.dp))
                VehicleGraphic(vehicle.title, vehicle.vehicleType, accent, size = 42.dp)
            }
        }
    }
}

@Composable
private fun VehicleDetailSummary(vehicle: VehicleEntity, ownerName: String, records: VehicleDetailRecords, unit: ir.kharjyar.app.core.money.MoneyUnit) {
    val accent = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val warning = MaterialTheme.colorScheme.secondary
    val error = MaterialTheme.colorScheme.error
    val metrics = listOf(
        Triple("مالک", ownerName, Icons.Filled.Person) to accent,
        Triple("نوع", vehicle.vehicleType, Icons.Filled.DirectionsCar) to secondary,
        Triple("تعداد جرائم", Digits.toPersian(records.fineCount.toString()), Icons.Filled.WarningAmber) to warning,
        Triple("مجموع جرائم", Money.format(records.fineTotalRial, unit), Icons.Filled.Payments) to error
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth >= 310.dp && LocalDensity.current.fontScale <= 1.1f) 4 else 2
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            metrics.chunked(columns).forEach { group ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    group.forEach { (metric, color) ->
                        VehicleDetailMetric(metric.first, metric.second, metric.third, color, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleDetailMetric(label: String, value: String, icon: ImageVector, accent: Color, modifier: Modifier = Modifier) {
    val surface = MaterialTheme.colorScheme.surface
    Surface(modifier.heightIn(min = 108.dp), shape = RoundedCornerShape(17.dp), color = surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .55f)), shadowElevation = 2.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Surface(shape = RoundedCornerShape(50), color = opaqueCardTint(accent, surface, .16f)) {
                Icon(icon, contentDescription = null, modifier = Modifier.padding(8.dp).size(19.dp), tint = accent)
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun VehicleDetailTab(selected: Boolean, onClick: () -> Unit, label: String, icon: ImageVector, tag: String) {
    val active = MaterialTheme.colorScheme.primary
    Tab(
        selected = selected, onClick = onClick,
        modifier = Modifier.padding(4.dp).clip(RoundedCornerShape(14.dp))
            .background(if (selected) active else Color.Transparent).testTag(tag),
        selectedContentColor = MaterialTheme.colorScheme.onPrimary,
        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        text = { Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } }
    )
}

@Composable
private fun VehicleMessageCard(message: CivicMessageEntity, unit: ir.kharjyar.app.core.money.MoneyUnit, accent: Color, onOpen: () -> Unit) {
    val isFine = message.kind == CivicMessageKind.TRAFFIC_FINE
    val color = if (isFine) MaterialTheme.colorScheme.error else accent
    val details = remember(message.body) { ir.kharjyar.app.core.sms.TrafficFineDetailsParser.parse(message.body) }
    Card(Modifier.fillMaxWidth().testTag("vehicle-message-${message.id}").clickable(onClick = onOpen), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .55f)), elevation = CardDefaults.cardElevation(3.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(15.dp), color = opaqueCardTint(color, MaterialTheme.colorScheme.surface, .14f)) {
                    Icon(if (isFine) Icons.Filled.ReceiptLong else Icons.Filled.MailOutline, null, Modifier.padding(10.dp).size(22.dp), tint = color)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (isFine) details.title ?: "جریمه رانندگی" else "پیامک وسیله نقلیه", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text("برای مشاهده متن کامل لمس کنید", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(if (LocalLayoutDirection.current == LayoutDirection.Rtl) Icons.Filled.ChevronLeft else Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .4f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text(if (!isFine) "تاریخ دریافت" else if (details.offenceDate != null) "تاریخ تخلف" else "تاریخ تخلف نامشخص", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (isFine) details.offenceDate?.format() ?: "—" else PersianDate.formatDateTime(message.receivedAt), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
                if (isFine) Column(Modifier.weight(1f)) {
                    Text("مبلغ جریمه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(details.amountRial?.let { Money.format(it, unit) } ?: "نامشخص", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = color)
                }
                if (!message.read) Surface(color = opaqueCardTint(color, MaterialTheme.colorScheme.surface, .13f), shape = RoundedCornerShape(50)) {
                    Text("جدید", Modifier.padding(horizontal = 8.dp, vertical = 4.dp), color = color, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun VehicleServiceSummary(group: VehicleServiceGroup, accent: Color, expanded: Boolean, onClick: () -> Unit) {
    val latest = group.latest
    Card(Modifier.fillMaxWidth().testTag("vehicle-service-summary-${latest.id}").clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = .28f)), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Build, null, tint = accent)
                Spacer(Modifier.width(8.dp))
                Text(group.serviceType, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = accent)
            }
            Text("آخرین تعویض: ${PersianDate.fromMillis(latest.servicedAt).format()} • کیلومتر ${Digits.toPersian(latest.currentKm.toString())}", style = MaterialTheme.typography.bodyMedium)
            if (latest.nextKm != NO_SERVICE_MILEAGE) Text("تعویض بعدی در کیلومتر ${Digits.toPersian(latest.nextKm.toString())}", color = accent, style = MaterialTheme.typography.bodySmall)
            if (latest.nextDueAt != Long.MAX_VALUE) Text("موعد بعدی: ${PersianDate.fromMillis(latest.nextDueAt).format()}", color = accent, style = MaterialTheme.typography.bodySmall)
            Text(if (expanded) "بستن سوابق" else "نمایش ${Digits.toPersian(group.history.size.toString())} سابقه", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun VehicleServiceCard(service: VehicleOilServiceEntity, accent: Color) {
    Card(Modifier.fillMaxWidth().testTag("vehicle-service-${service.id}"), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, accent.copy(alpha = .28f)), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Build, null, tint = accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(7.dp))
                Text(service.serviceType, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text(PersianDate.fromMillis(service.servicedAt).format(), color = accent, style = MaterialTheme.typography.labelMedium)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VehicleInfoPill("کیلومتر ثبت", Digits.toPersian(service.currentKm.toString()), accent, Modifier.weight(1f))
                VehicleInfoPill("سرویس بعدی", if (service.nextKm == NO_SERVICE_MILEAGE) "تعیین نشده" else Digits.toPersian(service.nextKm.toString()), accent, Modifier.weight(1f))
            }
            if (service.nextDueAt != Long.MAX_VALUE) Text("موعد پیشنهادی: ${PersianDate.fromMillis(service.nextDueAt).format()}", style = MaterialTheme.typography.bodySmall)
            if (service.oilType.isNotBlank()) Text("روغن مصرفی: ${service.oilType}", fontWeight = FontWeight.Medium)
            if (service.partsStatus.isNotBlank()) { HorizontalDivider(color = accent.copy(alpha = .2f)); Text(service.partsStatus, style = MaterialTheme.typography.bodySmall, lineHeight = 22.sp) }
            if (service.note.isNotBlank()) Text(service.note, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
@Composable private fun VehicleInfoPill(label:String,value:String,color:Color,modifier:Modifier=Modifier){Surface(modifier,shape=RoundedCornerShape(14.dp),color=color.copy(.10f),border=BorderStroke(1.dp,color.copy(.25f))){Column(Modifier.padding(horizontal=11.dp,vertical=8.dp)){Text(label,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant);Text(value,fontWeight=FontWeight.Bold,maxLines=1)}}}
@Composable private fun EmptyDetailCard(text:String){Surface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.surfaceVariant.copy(.45f),border=BorderStroke(1.dp,MaterialTheme.colorScheme.outline.copy(.2f))){Text(text,Modifier.padding(18.dp),color=MaterialTheme.colorScheme.onSurfaceVariant)}}

private enum class PlateKind(val label:String,val prefix:String,val letter:String,val background:Color,val foreground:Color=Color.Black){
 PERSONAL("شخصی","", "",Color(0xFFF8F8F8)),TAXI("تاکسی","تاکسی|","ت",Color(0xFFFFC928)),PUBLIC("عمومی/باربری","عمومی|","ع",Color(0xFFFFC928)),AGRICULTURAL("کشاورزی","کشاورزی|","ک",Color(0xFFFFC928)),TEMPORARY("گذر موقت","گذر موقت|","گ",Color.White),FREE_ZONE("منطقه آزاد","آزاد-","",Color.White),DISABLED("معلولین","معلولین|","♿",Color.White),GOVERNMENT("دولتی","دولتی|","الف",Color(0xFFD12E35),Color.White),HISTORIC("تاریخی","تاریخی|","",Color(0xFFC7A77A))
}
private fun plateKindOf(plate:String)=when{plate.startsWith("تاکسی|")->PlateKind.TAXI;plate.startsWith("عمومی|")->PlateKind.PUBLIC;plate.startsWith("کشاورزی|")->PlateKind.AGRICULTURAL;plate.startsWith("گذر موقت|")->PlateKind.TEMPORARY;plate.startsWith("آزاد-")->PlateKind.FREE_ZONE;plate.startsWith("معلولین|")->PlateKind.DISABLED;plate.startsWith("دولتی|")->PlateKind.GOVERNMENT;plate.startsWith("تاریخی|")->PlateKind.HISTORIC;else->PlateKind.PERSONAL}
private fun platePayload(plate:String)=when(plateKindOf(plate)){PlateKind.FREE_ZONE->plate.substringAfter('|',"");PlateKind.PERSONAL->plate;else->plate.substringAfter('|',plate)}

@Composable private fun VehiclePlateBadge(plate:String,modifier:Modifier=Modifier){
 val kind=plateKindOf(plate);val payload=platePayload(plate);val car=remember(payload){ir.kharjyar.app.core.sms.IranianPlateMatcher.extract(payload)}
 val motorcycle=remember(plate){Regex("موتور(\\d{3})/(\\d{5})").find(Digits.normalize(plate))};val region=if(kind==PlateKind.FREE_ZONE)plate.substringAfter("آزاد-").substringBefore('|') else ""
 CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){Surface(color=kind.background,shape=RoundedCornerShape(10.dp),border=BorderStroke(1.dp,Color(0xFF8A8A8A)),modifier=modifier.fillMaxWidth()){Row(Modifier.height(if(motorcycle!=null)76.dp else 58.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.width(if(kind==PlateKind.FREE_ZONE)58.dp else 38.dp).fillMaxHeight().background(Color(0xFF17458A),RoundedCornerShape(topStart=10.dp,bottomStart=10.dp)),contentAlignment=Alignment.Center){Text(if(region.isNotBlank())region else "IR",color=Color.White,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelSmall,textAlign=androidx.compose.ui.text.style.TextAlign.Center)};if(car!=null&&kind==PlateKind.PERSONAL){Row(Modifier.weight(1f).padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceEvenly){Text(Digits.toPersian(car.leftTwo),color=kind.foreground,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge);Text(car.letter,color=kind.foreground,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge);Text(Digits.toPersian(car.serialThree),color=kind.foreground,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge);Column(horizontalAlignment=Alignment.CenterHorizontally){Text("ایران",color=kind.foreground,style=MaterialTheme.typography.labelSmall);Text(Digits.toPersian(car.iranCode),color=kind.foreground,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)}}}else if(motorcycle!=null){Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){Text(Digits.toPersian(motorcycle.groupValues[1]),color=kind.foreground,fontWeight=FontWeight.Bold);HorizontalDivider(Modifier.width(110.dp),color=Color.Gray);Text(Digits.toPersian(motorcycle.groupValues[2]),color=kind.foreground,fontWeight=FontWeight.Bold)}}else Row(Modifier.weight(1f).padding(horizontal=10.dp),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){if(kind==PlateKind.FREE_ZONE||kind==PlateKind.HISTORIC)Text(Digits.toPersian(payload),color=kind.foreground,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge)else{Text(Digits.toPersian(payload.take(2)),color=kind.foreground,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge);Column(horizontalAlignment=Alignment.CenterHorizontally){if(kind==PlateKind.TAXI)Text("TAXI",color=kind.foreground,style=MaterialTheme.typography.labelSmall);Text(kind.letter,color=kind.foreground,fontWeight=FontWeight.Black,style=MaterialTheme.typography.titleLarge)};Text(Digits.toPersian(payload.drop(2).take(3)),color=kind.foreground,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleLarge);Column(horizontalAlignment=Alignment.CenterHorizontally){Text(if(kind==PlateKind.TEMPORARY)"خروج" else "ایران",color=kind.foreground,style=MaterialTheme.typography.labelSmall);Text(Digits.toPersian(payload.drop(5).take(2)),color=kind.foreground,fontWeight=FontWeight.Bold)}}}}}}
}
@Composable private fun VehicleSummary(label:String,count:Int,color:Color,modifier:Modifier){Card(modifier,colors=CardDefaults.cardColors(containerColor=color.copy(.10f))){Column(Modifier.fillMaxWidth().padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(Digits.toPersian(count.toString()),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold,color=color);Text(label,style=MaterialTheme.typography.labelMedium)}}}

@Composable
private fun PlateNumberBox(value:String,placeholder:String,maxLength:Int,width:androidx.compose.ui.unit.Dp,modifier:Modifier=Modifier,onValueChange:(String)->Unit,onComplete:()->Unit={}) {
 BasicTextField(
  value=value,
  onValueChange={raw->val clean=Digits.normalize(raw).filter(Char::isDigit).take(maxLength);onValueChange(clean);if(clean.length==maxLength)onComplete()},
  modifier=modifier.width(width).height(58.dp).background(Color.White,RoundedCornerShape(7.dp)).border(1.dp,Color(0xFF777777),RoundedCornerShape(7.dp)).padding(horizontal=5.dp),
  singleLine=true,
  keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),
  textStyle=LocalTextStyle.current.copy(color=Color.Black,fontWeight=FontWeight.Bold,textAlign=androidx.compose.ui.text.style.TextAlign.Center,fontSize=18.sp),
  cursorBrush=androidx.compose.ui.graphics.SolidColor(Color.Black),
  decorationBox={inner->Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){if(value.isEmpty())Text(placeholder,color=Color.Gray,style=MaterialTheme.typography.titleMedium);inner()}}
 )
}

@Composable private fun IranianPlateInput(value:String,onValueChange:(String)->Unit){
 val initial=remember{ir.kharjyar.app.core.sms.IranianPlateMatcher.extract(value)}
 var left by remember{mutableStateOf(initial?.leftTwo.orEmpty())};var letter by remember{mutableStateOf(initial?.letter.orEmpty())};var serial by remember{mutableStateOf(initial?.serialThree.orEmpty())};var iran by remember{mutableStateOf(initial?.iranCode.orEmpty())};var showLetters by remember{mutableStateOf(false)}
 val leftFocus=remember{FocusRequester()};val serialFocus=remember{FocusRequester()};val iranFocus=remember{FocusRequester()};val defaultPlate=remember{value=="12س345ایران11"};var leftTouched by remember{mutableStateOf(false)};var serialTouched by remember{mutableStateOf(false)};var iranTouched by remember{mutableStateOf(false)}
 val letters=listOf("الف","ب","پ","ت","ث","ج","د","س","ص","ط","ق","ل","م","ن","و","ه","ی","♿")
 fun emit(){onValueChange("$left$letter${serial}ایران$iran")}
 Column(verticalArrangement=Arrangement.spacedBy(7.dp)){
  Text("شماره پلاک ایران",style=MaterialTheme.typography.labelLarge)
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){
   Card(shape=RoundedCornerShape(12.dp),modifier=Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=Color(0xFFF1F1F1))){
    Row(Modifier.fillMaxWidth().padding(7.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
     Box(Modifier.width(28.dp).height(58.dp).background(Color(0xFF17458A),RoundedCornerShape(6.dp)),contentAlignment=Alignment.Center){Text("IR",color=Color.White,fontWeight=FontWeight.Bold)}
     PlateNumberBox(left,"۱۲",2,58.dp,Modifier.focusRequester(leftFocus).onFocusChanged{if(it.isFocused&&!leftTouched){leftTouched=true;if(defaultPlate){left="";emit()}}},{left=it;emit()},{showLetters=true})
     Surface(Modifier.width(52.dp).height(58.dp).clickable{showLetters=true},shape=RoundedCornerShape(7.dp),color=Color.White,border=BorderStroke(1.dp,Color(0xFF777777))){Box(contentAlignment=Alignment.Center){Text(letter.ifBlank{"س"},color=Color.Black,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)}}
     PlateNumberBox(serial,"۳۴۵",3,78.dp,Modifier.focusRequester(serialFocus).onFocusChanged{if(it.isFocused&&!serialTouched){serialTouched=true;if(defaultPlate){serial="";emit()}}},{serial=it;emit()},{iranFocus.requestFocus()})
     Box(Modifier.width(78.dp).height(58.dp)){PlateNumberBox(iran,"۱۱",2,78.dp,Modifier.focusRequester(iranFocus).onFocusChanged{if(it.isFocused&&!iranTouched){iranTouched=true;if(defaultPlate){iran="";emit()}}},{iran=it;emit()});Text("ایران",Modifier.align(Alignment.TopCenter).padding(top=2.dp),color=Color.Black,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelSmall)}
    }
   }
  }
 }
 if(showLetters){val listState=rememberLazyListState(initialFirstVisibleItemIndex=(letters.indexOf(letter).coerceAtLeast(0)-2).coerceAtLeast(0));AlertDialog(onDismissRequest={showLetters=false},title={Text("حرف پلاک را بچرخانید")},text={Box(Modifier.fillMaxWidth().height(220.dp),contentAlignment=Alignment.Center){LazyColumn(state=listState,flingBehavior=rememberSnapFlingBehavior(listState),horizontalAlignment=Alignment.CenterHorizontally,contentPadding=PaddingValues(vertical=82.dp)){items(letters){item->val selected=item==letter;Text(item,Modifier.fillMaxWidth().clickable{letter=item;emit();showLetters=false;serialFocus.requestFocus()}.padding(vertical=10.dp),textAlign=androidx.compose.ui.text.style.TextAlign.Center,color=if(selected)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(.55f),fontWeight=if(selected)FontWeight.Bold else FontWeight.Normal,style=if(selected)MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium)}}}},confirmButton={TextButton({val index=(listState.firstVisibleItemIndex+2).coerceAtMost(letters.lastIndex);letter=letters[index];emit();showLetters=false;serialFocus.requestFocus()}){Text("انتخاب")}},dismissButton={TextButton({showLetters=false}){Text("انصراف")}})}
}

@Composable private fun SpecialPlateInput(kind:PlateKind,value:String,region:String,onRegionChange:(String)->Unit,onValueChange:(String)->Unit){
 val payload=platePayload(value);val regions=listOf("کیش","قشم","اروند","انزلی","ارس","ماکو","چابهار")
 Column(verticalArrangement=Arrangement.spacedBy(8.dp)){
  if(kind==PlateKind.FREE_ZONE)ComboBox("منطقه آزاد",regions,region,onRegionChange)
  OutlinedTextField(payload,{raw->val clean=Digits.normalize(raw).filter(Char::isDigit).take(if(kind==PlateKind.FREE_ZONE)5 else 7);onValueChange(if(kind==PlateKind.FREE_ZONE)"آزاد-$region|$clean" else kind.prefix+clean)},label={Text(when(kind){PlateKind.FREE_ZONE->"شماره پنج‌رقمی پلاک";PlateKind.TEMPORARY->"شماره پلاک گذر موقت";else->"اعداد پلاک ${kind.label}"})},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true,modifier=Modifier.fillMaxWidth())
  VehiclePlateBadge(if(kind==PlateKind.FREE_ZONE)"آزاد-$region|$payload" else kind.prefix+payload)
 }
}

@Composable private fun MotorcyclePlateInput(value:String,onValueChange:(String)->Unit){
 val normalized=Digits.normalize(value).filter(Char::isDigit).take(8);var top by remember{mutableStateOf(normalized.take(3))};var bottom by remember{mutableStateOf(normalized.drop(3).take(5))}
 fun emit(t:String=top,b:String=bottom){top=t;bottom=b;onValueChange("موتور$t/$b")}
 val colors=OutlinedTextFieldDefaults.colors(focusedTextColor=Color.Black,unfocusedTextColor=Color.Black,focusedContainerColor=Color.White,unfocusedContainerColor=Color.White,cursorColor=Color.Black,focusedBorderColor=Color(0xFF17458A),unfocusedBorderColor=Color(0xFF777777))
 Column(verticalArrangement=Arrangement.spacedBy(6.dp)){Text("پلاک موتورسیکلت",style=MaterialTheme.typography.labelLarge);CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr){Card(shape=RoundedCornerShape(12.dp),colors=CardDefaults.cardColors(containerColor=Color(0xFFF4F4F4))){Row(Modifier.padding(8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)){Box(Modifier.width(30.dp).height(112.dp).background(Color(0xFF17458A),RoundedCornerShape(6.dp)),contentAlignment=Alignment.Center){Text("IR",color=Color.White,fontWeight=FontWeight.Bold)};Column(Modifier.width(160.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){OutlinedTextField(top,{emit(t=Digits.normalize(it).filter(Char::isDigit).take(3))},placeholder={Text("۱۲۳",color=Color.Gray)},singleLine=true,textStyle=LocalTextStyle.current.copy(color=Color.Black,textAlign=androidx.compose.ui.text.style.TextAlign.Center),colors=colors,modifier=Modifier.fillMaxWidth().height(52.dp));OutlinedTextField(bottom,{emit(b=Digits.normalize(it).filter(Char::isDigit).take(5))},placeholder={Text("۱۲۳۴۵",color=Color.Gray)},singleLine=true,textStyle=LocalTextStyle.current.copy(color=Color.Black,textAlign=androidx.compose.ui.text.style.TextAlign.Center),colors=colors,modifier=Modifier.fillMaxWidth().height(52.dp))}}}};Text("سه رقم در ردیف بالا و پنج رقم در ردیف پایین",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
}
@Composable private fun VehicleEntryPage(vm:AppViewModel,kind:Int,existing:VehicleEntity?=null,draft:AppViewModel.PendingFeatureCommand?=null,onDone:()->Unit,onCancel:()->Unit,serviceVehicleId:Long?=null,existingService:VehicleOilServiceEntity?=null){val dao=vm.repo.db.civicDao();val vehicles by dao.observeVehicles().collectAsState(initial=emptyList());val people by dao.observePeople().collectAsState(initial=emptyList());val context=LocalContext.current;val scope=rememberCoroutineScope();var title by remember(existing?.id,draft){mutableStateOf(existing?.title?:draft?.let{it.title.ifBlank{it.details}}.orEmpty())};var plate by remember(existing?.id){mutableStateOf(existing?.plate?:"12س345ایران11")};var owner by remember(existing?.id){mutableStateOf(existing?.ownerId)};var ownerName by remember(existing?.id){mutableStateOf(existing?.ownerName.orEmpty())};var customOwner by remember(existing?.id){mutableStateOf(existing?.ownerName?.isNotBlank()==true)};var vehicleType by remember(existing?.id){mutableStateOf(existing?.vehicleType?:"خودرو سواری")};var plateKind by remember(existing?.id){mutableStateOf(existing?.plate?.let(::plateKindOf)?:PlateKind.PERSONAL)};var freeZone by remember(existing?.id){mutableStateOf(existing?.plate?.takeIf{it.startsWith("آزاد-")}?.substringAfter("آزاد-")?.substringBefore('|')?:"کیش")};var vehicleId by remember(serviceVehicleId,existingService?.id){mutableStateOf(existingService?.vehicleId?:serviceVehicleId?:vehicles.firstOrNull()?.id)};var currentKm by remember(existingService?.id){mutableStateOf(existingService?.currentKm?.toString().orEmpty())};var intervalKm by remember(existingService?.id){mutableStateOf(existingService?.takeIf{it.nextKm!=NO_SERVICE_MILEAGE}?.let{(it.nextKm.toLong()-it.currentKm.toLong()).coerceAtLeast(0).toString()}.orEmpty())};var oilType by remember(existingService?.id){mutableStateOf(existingService?.oilType.orEmpty())};var note by remember(existingService?.id){mutableStateOf(existingService?.note.orEmpty())};var due by remember(existingService?.id){mutableStateOf(existingService?.nextDueAt?.takeIf{it!=Long.MAX_VALUE}?.let{PersianDate.fromMillis(it)}?:PersianDate.today().plusMonths(6))};var hasDueDate by remember(existingService?.id){mutableStateOf(existingService?.nextDueAt?.let{it!=Long.MAX_VALUE}?:false)};var serviceDate by remember(existingService?.id){mutableStateOf(existingService?.servicedAt?.let{PersianDate.fromMillis(it)}?:PersianDate.today())};var serviceType by remember(existingService?.id){mutableStateOf(existingService?.serviceType?:"تعویض روغن")};val partStates=remember(existingService?.id){mutableStateMapOf<String,String>().apply{existingService?.partsStatus.orEmpty().split("؛").forEach{part->val pos=part.indexOf(':');if(pos>0)put(part.substring(0,pos).trim(),part.substring(pos+1).trim())}}};val isVehicle=kind==VEHICLE_ENTRY;val accent=if(isVehicle)Color(0xFF1B8F52) else Color(0xFFD33B45);val vehicleTypes=listOf("خودرو سواری","تاکسی","موتورسیکلت","وانت","کامیون","تریلر","اتوبوس","مینی‌بوس","ماشین‌آلات","سایر");val isMotorcycle=vehicleType=="موتورسیکلت";val motorcycleDigits=Digits.normalize(plate).filter(Char::isDigit);val specialPayload=platePayload(plate);val canonicalPlate=when{isMotorcycle->motorcycleDigits.takeIf{it.length==8}?.let{"موتور${it.take(3)}/${it.drop(3)}"};plateKind==PlateKind.PERSONAL->ir.kharjyar.app.core.sms.IranianPlateMatcher.canonical(plate);plateKind==PlateKind.FREE_ZONE&&specialPayload.length==5->"آزاد-$freeZone|$specialPayload";specialPayload.length==7->plateKind.prefix+specialPayload;else->null}
 LaunchedEffect(vehicles, serviceVehicleId) { if (vehicleId == null && !isVehicle) vehicleId = serviceVehicleId?.takeIf { id -> vehicles.any { it.id == id } } ?: vehicles.firstOrNull()?.id }
 Column(Modifier.fillMaxSize().background(vehiclePageBackground()).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){TextButton(onCancel){ManagementBackIcon();Text("بازگشت به فهرست")};VehicleSectionHero(if(isVehicle&&existing!=null)"ویرایش وسیله نقلیه" else if(isVehicle)"ثبت وسیله نقلیه و پلاک" else if(existingService!=null)"ویرایش سرویس" else "ثبت سرویس و تعویض روغن",if(isVehicle)"مشخصات وسیله، مالک و قالب پلاک" else "کیلومتر، قطعات و موعد سرویس بعدی",if(isVehicle)Icons.Filled.DirectionsCar else Icons.Filled.Build,listOf((if(isVehicle)"نوع وسیله" else "کیلومتر فعلی") to (if(isVehicle)vehicleType else currentKm.ifBlank{"—"}), (if(isVehicle)"نوع پلاک" else "سرویس") to (if(isVehicle)plateKind.label else serviceType)));if(isVehicle){
 Text("نوع وسیله نقلیه",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){vehicleTypes.forEach{type->FilterChip(vehicleType==type,{if(vehicleType!=type){vehicleType=type;plate="";plateKind=when(type){"تاکسی"->PlateKind.TAXI;"کامیون","تریلر","اتوبوس","مینی‌بوس"->PlateKind.PUBLIC;"ماشین‌آلات"->PlateKind.AGRICULTURAL;else->PlateKind.PERSONAL}}},{Text(type)})}}
 OutlinedTextField(title,{title=it},label={Text(if(isMotorcycle)"نام یا مدل موتورسیکلت" else "نام یا مدل وسیله نقلیه")},modifier=Modifier.fillMaxWidth())
 Surface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),color=accent.copy(.08f),border=BorderStroke(1.dp,accent.copy(.25f))){Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){VehicleGraphic(title,vehicleType,accent,size=68.dp);Spacer(Modifier.width(12.dp));Column{Text("نمای گرافیکی وسیله",fontWeight=FontWeight.Bold);Text(if(title.isBlank())"با نوشتن مدل، تصویر متناسب انتخاب می‌شود" else title,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}
 if(isMotorcycle)MotorcyclePlateInput(plate,{plate=it})else{Text("نوع پلاک",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){PlateKind.entries.forEach{k->FilterChip(plateKind==k,{plateKind=k;plate=if(k==PlateKind.PERSONAL)"" else k.prefix},{Text(k.label)})}};if(plateKind==PlateKind.PERSONAL)IranianPlateInput(plate,{plate=it})else SpecialPlateInput(plateKind,plate,freeZone,{freeZone=it;plate="آزاد-$it|${platePayload(plate)}"},{plate=it})}
 Text(canonicalPlate?.let{"پلاک استاندارد: ${Digits.toPersian(it)}"}?:if(isMotorcycle)"سه رقم بالا و پنج رقم پایین را کامل کنید." else "قالب پلاک انتخاب‌شده را کامل کنید.",color=if(plate.isNotBlank()&&canonicalPlate==null)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,style=MaterialTheme.typography.bodySmall)
 Text("مالک",style=MaterialTheme.typography.titleMedium);Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){FilterChip(owner==null&&!customOwner,{owner=null;customOwner=false;ownerName=""},{Text("خودم")});people.forEach{person->FilterChip(owner==person.id&&!customOwner,{owner=person.id;customOwner=false;ownerName=""},{Text(person.name)})};FilterChip(customOwner,{owner=null;customOwner=true},{Text("شخص دیگر")})}
 if(customOwner)OutlinedTextField(ownerName,{ownerName=it},label={Text("نام مالک (همسر، فرزند یا شخص دیگر)")},singleLine=true,modifier=Modifier.fillMaxWidth())
}else{
 val serviceVehicle = vehicles.firstOrNull { it.id == vehicleId }
 val unchangedLegacyDates = existingService != null && existingService.nextDueAt != Long.MAX_VALUE &&
  PersianDate.fromMillis(existingService.servicedAt) == serviceDate && PersianDate.fromMillis(existingService.nextDueAt) == due
 ComboBox("انتخاب وسیله نقلیه",vehicles.map{it.id},vehicleId?:vehicles.firstOrNull()?.id,{ id ->
  vehicleId = id
  val selected = vehicles.firstOrNull { it.id == id }
  val editingOriginal = existingService?.vehicleId == id && existingService.serviceType == serviceType
  if (selected != null) {
   val nextType = serviceTypeForVehicle(selected.vehicleType, serviceType, editingOriginal)
   if (nextType != serviceType) serviceType = nextType
  }
 },labelOf={id->vehicles.firstOrNull{it.id==id}?.let{"${it.title} • ${Digits.toPersian(it.plate)}"}?:"انتخاب کنید"})
 if (serviceVehicle != null) {
  val allowedTypes = serviceTypesFor(serviceVehicle.vehicleType)
  val legacyType = existingService?.vehicleId == serviceVehicle.id && serviceType == existingService.serviceType && serviceType !in allowedTypes
  ComboBox("نوع سرویس یا قطعه", allowedTypes + if (legacyType) listOf(serviceType) else emptyList(), serviceType, { serviceType = it })
  if (legacyType) Text("این سرویس از سابقه قبلی حفظ شده است.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  Text("فقط موارد موجود در وسیله خود را انتخاب کنید؛ نوع قطعه و فاصله تعویض را از دفترچه همان مدل بررسی کنید.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
 }
 Text("تاریخ انجام سرویس", style=MaterialTheme.typography.titleSmall)
 PersianDateField(serviceDate,{serviceDate=it})
 OutlinedTextField(currentKm,{currentKm=Digits.normalize(it).filter(Char::isDigit)},label={Text("کیلومتر هنگام سرویس")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=Modifier.fillMaxWidth())
 OutlinedTextField(intervalKm,{intervalKm=Digits.normalize(it).filter(Char::isDigit)},label={Text("فاصله تعویض بعدی به کیلومتر (اختیاری)")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=Modifier.fillMaxWidth())
 if (currentKm.isNotBlank() && nextServiceMileage(currentKm, intervalKm, existingService != null) == null) Text("کیلومتر یا فاصله واردشده معتبر نیست.",color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
 Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
  Checkbox(checked=hasDueDate,onCheckedChange={hasDueDate=it})
  Text("تعیین تاریخ تعویض بعدی و فعال‌سازی یادآور")
 }
 if (hasDueDate) {
  PersianDateField(due,{due=it})
  if (due < serviceDate && !unchangedLegacyDates) Text("تاریخ تعویض بعدی نباید پیش از تاریخ سرویس باشد.",color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
 }
 Text("موعد کیلومتری فقط نمایش داده می‌شود و پایش خودکار کیلومتر ندارد؛ هر سابقه با تاریخ انتخاب‌شده یادآور مستقل دارد. یادآورهای قدیمی را در ویرایش همان سابقه یا بخش یادآورها مدیریت کنید.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
 if(serviceType=="تعویض روغن"){
  OutlinedTextField(oilType,{oilType=it},label={Text("نوع یا برند روغن")},modifier=Modifier.fillMaxWidth())
  Text("وضعیت قطعات مصرفی",style=MaterialTheme.typography.titleMedium)
  Text("برای هر قطعه یکی از حالت‌های بررسی شد یا تعویض شد را انتخاب کنید.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  if (serviceVehicle != null && isMotorcycleService(serviceVehicle.vehicleType)) Text("فقط قطعات موجود در موتورسیکلت خود را انتخاب کنید؛ برای فاصله سرویس به دفترچه وسیله مراجعه کنید.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  if (existingService != null && serviceVehicle != null && existingService.partsStatus.split('؛').any { entry ->
    entry.contains(':') && entry.substringBefore(':').trim() !in servicePartsFor(serviceVehicle.vehicleType)
   }) Text("اطلاعات قطعات ثبت‌شده قبلی که در این فهرست نیستند، هنگام ذخیره حفظ می‌شوند.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  (serviceVehicle?.let { servicePartsFor(it.vehicleType) } ?: emptyList()).forEach{part->
   val state=partStates[part].orEmpty()
   Card(Modifier.fillMaxWidth()){Row(Modifier.fillMaxWidth().padding(8.dp),verticalAlignment=Alignment.CenterVertically){Text(part,Modifier.weight(1f));FilterChip(state=="بررسی شد",{partStates[part]=if(state=="بررسی شد")"" else "بررسی شد"},{Text("بررسی شد")});Spacer(Modifier.width(5.dp));FilterChip(state=="تعویض شد",{partStates[part]=if(state=="تعویض شد")"" else "تعویض شد"},{Text("تعویض شد")})}}
  }
 }
 Text("فاصله تعویض در هر مدل متفاوت است؛ هرکدام که زودتر فرا برسد (زمان یا کیلومتر)، مطابق دفترچه وسیله اقدام کنید.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.primary)
 OutlinedTextField(note,{note=it},label={Text("توضیحات")},modifier=Modifier.fillMaxWidth())
};Button({scope.launch{if(isVehicle){val value=VehicleEntity(id=existing?.id?:0,ownerId=if(customOwner)null else owner,title=normalizeVehicleTitle(title),plate=canonicalPlate?:return@launch,vehicleType=vehicleType,ownerName=if(customOwner)ownerName.trim()else "");if(existing==null)dao.insertVehicle(value)else dao.updateVehicle(value)}else{val selected=vehicles.firstOrNull{it.id==vehicleId}?:return@launch;val nowKm=currentKm.toIntOrNull()?:return@launch;val nextKm=nextServiceMileage(currentKm,intervalKm,existingService!=null)?:return@launch;val oldServicedAt=existingService?.servicedAt;val servicedAt=if(oldServicedAt!=null&&PersianDate.fromMillis(oldServicedAt)==serviceDate)oldServicedAt else if(serviceDate==PersianDate.today())System.currentTimeMillis() else serviceDate.startOfDayMillis()+9*60*60*1000L;val at=if(hasDueDate){val oldAt=existingService?.nextDueAt?.takeIf{it!=Long.MAX_VALUE};if(oldAt!=null&&PersianDate.fromMillis(oldAt)==due)oldAt else due.startOfDayMillis()+9*60*60*1000L}else Long.MAX_VALUE;val statuses=servicePartsForSave(partStates, existingService?.partsStatus.orEmpty(), servicePartsFor(selected.vehicleType));val row=VehicleOilServiceEntity(id=existingService?.id?:0,vehicleId=selected.id,servicedAt=servicedAt,currentKm=nowKm,nextKm=nextKm,nextDueAt=at,oilType=oilType.trim(),note=note.trim(),reminderId=existingService?.reminderId,serviceType=serviceType,partsStatus=statuses);saveVehicleService(vm.repo.db,context,selected,row,existingService)};showSavedMessage(context,"اطلاعات وسیله نقلیه");onDone()}},enabled=if(isVehicle)title.isNotBlank()&&canonicalPlate!=null&&(!customOwner||ownerName.isNotBlank()) else vehicles.any{it.id==vehicleId}&&nextServiceMileage(currentKm,intervalKm,existingService!=null)!=null&&(!hasDueDate||due>=serviceDate||(existingService!=null&&existingService.nextDueAt!=Long.MAX_VALUE&&PersianDate.fromMillis(existingService.servicedAt)==serviceDate&&PersianDate.fromMillis(existingService.nextDueAt)==due)),modifier=Modifier.fillMaxWidth(),border=BorderStroke(1.5.dp,accent)){Text(if(isVehicle&&existing!=null || !isVehicle&&existingService!=null)"ذخیره تغییرات" else if(isVehicle)"ثبت وسیله نقلیه" else if(hasDueDate)"ثبت سرویس و فعال‌سازی یادآور" else "ثبت سرویس")}}
}
