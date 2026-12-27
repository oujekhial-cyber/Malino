package ir.kharjyar.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.room.withTransaction
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import ir.kharjyar.app.ui.components.ModernChoiceDialog
import ir.kharjyar.app.ui.components.ModernChoiceOption
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.CreditCard
import ir.kharjyar.app.ui.components.ModernSummaryHero
import ir.kharjyar.app.ui.components.ManagementBackIcon
import ir.kharjyar.app.ui.components.managementPageBackground
import ir.kharjyar.app.ui.components.SummaryMetric
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.money.Money
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.*
import ir.kharjyar.app.data.loan.LoanPaymentService
import ir.kharjyar.app.ui.AppViewModel
import ir.kharjyar.app.ui.components.AmountTextField
import ir.kharjyar.app.ui.components.ComboBox
import ir.kharjyar.app.ui.components.PersianDateField
import ir.kharjyar.app.ui.components.opaqueCardTint
import ir.kharjyar.app.ui.components.SwipeActionRow
import ir.kharjyar.app.ui.components.showSavedMessage
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlin.math.pow
import kotlin.math.roundToLong

internal data class LoanPlan(val monthlyRial:Long,val totalRial:Long,val interestRial:Long,val installments:List<Long>)
internal fun calculateLoanPlan(principalRial:Long,annualRatePercent:Double,months:Int):LoanPlan{
 require(principalRial>0&&months>0&&annualRatePercent>=0)
 val monthlyRate=annualRatePercent/1200.0
 val rawMonthly=if(monthlyRate==0.0)principalRial.toDouble()/months else principalRial*monthlyRate*(1+monthlyRate).pow(months)/((1+monthlyRate).pow(months)-1)
 val monthly=rawMonthly.roundToLong().coerceAtLeast(1)
 val rawTotal=(rawMonthly*months).roundToLong().coerceAtLeast(principalRial)
 val rows=MutableList(months){monthly};rows[months-1]=(rawTotal-monthly*(months-1)).coerceAtLeast(1)
 return LoanPlan(monthly,rawTotal,(rawTotal-principalRial).coerceAtLeast(0),rows)
}

@Composable
fun LoansScreen(vm:AppViewModel,initialLoanId:Long?=null,initialInstallmentId:Long?=null) {
 val loans by vm.loans.collectAsState()
 val loansIncludingTrash by remember(vm) { vm.repo.db.loanDao().observeAllIncludingTrash() }.collectAsState(initial = emptyList())
 val installments by vm.loanInstallments.collectAsState()
 val accounts by vm.accounts.collectAsState()
 val categories by vm.categories.collectAsState()
 val transactions by vm.allTransactions.collectAsState()
 val trashedTransactions by remember(vm) { vm.repo.txDao.observeTrash() }.collectAsState(initial = emptyList())
 val settings by vm.settings.collectAsState()
 val context=LocalContext.current
 val scope=rememberCoroutineScope()
 val pendingDraft by vm.pendingObligationDraft.collectAsState()
 val pendingEdit by vm.pendingRecordEdit.collectAsState()
 var entryKind by remember(pendingDraft) { mutableStateOf(when(pendingDraft?.action){"loan_borrowed"->LoanKind.BORROWED;"loan_lent"->LoanKind.LENT;else->null}) }
 var selectedLoanId by remember(pendingEdit,initialLoanId) { mutableStateOf(initialLoanId?:pendingEdit?.takeIf{it.type=="loan"}?.id) }
 LaunchedEffect(selectedLoanId){if(selectedLoanId!=null&&pendingEdit?.type=="loan")vm.clearRecordEdit()}
 var showChooser by remember { mutableStateOf(false) }
 var filter by remember { mutableStateOf<Int?>(null) }
 var editingLoan by remember { mutableStateOf<LoanEntity?>(null) }
 var deletingLoan by remember { mutableStateOf<LoanEntity?>(null) }
 val selectedLoan=loans.firstOrNull { it.id==selectedLoanId }

 BackHandler(enabled=entryKind!=null||selectedLoanId!=null) {
  if(entryKind!=null) entryKind=null else selectedLoanId=null
 }
 if(entryKind!=null) {
  LoanEntryPage(vm,entryKind!!,pendingDraft?.takeIf{it.action.startsWith("loan_")},{entryKind=null;vm.clearObligationDraft()},{entryKind=null;vm.clearObligationDraft()})
  return
 }
 if(selectedLoan!=null) {
  LoanDetailsPage(
   vm=vm,
   loan=selectedLoan,
   installments=installments.filter { it.loanId==selectedLoan.id },
   focusInstallmentId=initialInstallmentId,
   onBack={selectedLoanId=null}
  )
  return
 }

 val shown=loans.filter { filter==null||it.kind==filter }
 val unpaidByLoan=installments.filter{!it.paid}.groupBy{it.loanId}.mapValues{(_,rows)->rows.sumOf{it.amountRial}}
 val lentRemaining=loans.filter{it.kind==LoanKind.LENT}.sumOf{unpaidByLoan[it.id]?:0L};val borrowedRemaining=loans.filter{it.kind==LoanKind.BORROWED}.sumOf{unpaidByLoan[it.id]?:0L}
 Box(Modifier.fillMaxSize()) {
  Column(
   Modifier.fillMaxSize().background(managementPageBackground()).verticalScroll(rememberScrollState())
    .padding(start=16.dp,end=16.dp,top=12.dp,bottom=92.dp),
   verticalArrangement=Arrangement.spacedBy(10.dp)
  ) {
   ModernSummaryHero("اقساط و وام‌ها","مانده اقساط پرداخت‌نشده",MaterialTheme.colorScheme.primary,listOf(SummaryMetric("مطالبات وام",Money.format(lentRemaining,settings.moneyUnit),Color(0xFF1B9A61),Icons.Filled.Savings),SummaryMetric("تعهدات وام",Money.format(borrowedRemaining,settings.moneyUnit),Color(0xFFE24B57),Icons.Filled.CreditCard)),Icons.Filled.Payments)
   Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
    FilterChip(filter==null,{filter=null},{Text("همه")})
    FilterChip(filter==LoanKind.LENT,{filter=LoanKind.LENT},{Text("وام‌های پرداختی")})
    FilterChip(filter==LoanKind.BORROWED,{filter=LoanKind.BORROWED},{Text("وام‌های دریافتی")})
   }
   val loanCategoryIds = categories.filter { it.name.trim() == "وام" }.map { it.id }.toSet()
   val linkedIds = loansIncludingTrash.mapNotNull { it.principalTransactionId }.toSet()
   val candidates = transactions.filter { it.status == TxStatus.CONFIRMED && it.direction == TxDirection.DEPOSIT && it.nature != TxNature.TRANSFER && it.transferGroupId == null && it.categoryId in loanCategoryIds && it.id !in linkedIds }
   if (candidates.isNotEmpty()) {
    Text("واریزهای وام برای تکمیل", style=MaterialTheme.typography.titleMedium)
    candidates.forEach { tx ->
     OutlinedButton(onClick = {
      vm.prepareObligationDraft(AppViewModel.PendingObligationDraft("loan_borrowed",tx.amountRial,tx.counterparty,"","وام دریافتی",tx.id))
      entryKind=LoanKind.BORROWED
     }, modifier=Modifier.fillMaxWidth()) {
      Text("تکمیل وام: ${Money.format(tx.amountRial,settings.moneyUnit)} — ${accounts.firstOrNull { it.id == tx.accountId }?.title.orEmpty()} — ${PersianDate.fromMillis(tx.occurredAt).format()}")
     }
    }
   }
   if(shown.isEmpty()) Text("هنوز وام یا برنامه اقساطی ثبت نشده است.",modifier=Modifier.padding(vertical=24.dp))
   shown.forEach { loan ->
    val rows=installments.filter { it.loanId==loan.id }
    val paid=rows.count { it.paid }
    val paidAmount=rows.filter { it.paid }.sumOf { (it.paidAmountRial?:it.amountRial)+it.penaltyRial }
    val remaining=(loan.principalRial-rows.filter{it.paid}.sumOf{it.paidAmountRial?:it.amountRial}).coerceAtLeast(0)
    val nextDue=rows.filterNot { it.paid||it.noInstallment }.minByOrNull { it.number }?.dueAt
    SwipeActionRow(
     onEdit={editingLoan=loan},
     onDelete={deletingLoan=loan},
     removeOnDelete=false
    ) {
     ModernLoanCard(
      loan=loan,
      paidCount=paid,
      paidAmount=paidAmount,
      remaining=remaining,
      nextDueAt=nextDue,
      moneyUnit=settings.moneyUnit,
      onClick={selectedLoanId=loan.id}
     )
    }
   }
  }
  FloatingActionButton(
   {showChooser=true},
   Modifier.align(Alignment.BottomEnd).padding(20.dp),
   containerColor=MaterialTheme.colorScheme.primary
  ) { Icon(Icons.Filled.Add,"افزودن وام") }
 }
 editingLoan?.let { loan ->
  val loanRows=installments.filter{it.loanId==loan.id}
  val principalTx=(transactions+trashedTransactions).firstOrNull{it.id==loan.principalTransactionId}
  val activeAccounts=accounts.filterNot{it.archived}
  var registerPrincipal by remember(loan.id){mutableStateOf(false)}
  var principalAccountId by remember(loan.id){mutableStateOf<Long?>(null)}
  var attachExistingPrincipal by remember(loan.id){mutableStateOf(false)}
  var existingPrincipalId by remember(loan.id){mutableStateOf<Long?>(null)}
  var principalDate by remember(loan.id){mutableStateOf(PersianDate.fromMillis(loan.startAt))}
  var savingLoan by remember(loan.id){mutableStateOf(false)}
  var loanSaveError by remember(loan.id){mutableStateOf<String?>(null)}
  val paidRows=loanRows.filter{it.paid}
  val maxPaidNumber=paidRows.maxOfOrNull{it.number}?:0
  val paidPrincipal=paidRows.sumOf{it.paidAmountRial?:it.amountRial}
  var editTitle by remember(loan.id){mutableStateOf(loan.title)}
  var editParty by remember(loan.id){mutableStateOf(loan.party)}
  var editPrincipal by remember(loan.id,settings.moneyUnit){mutableStateOf(if(settings.moneyUnit==ir.kharjyar.app.core.money.MoneyUnit.TOMAN)(loan.principalRial/10L).toString()else loan.principalRial.toString())}
  var editRate by remember(loan.id){mutableStateOf(loan.annualInterestRatePercent.toString().removeSuffix(".0"))}
  var editCount by remember(loan.id){mutableStateOf(loan.termMonths.coerceAtLeast(loan.installmentCount).toString())}
  var editFirstDue by remember(loan.id){mutableStateOf(loanRows.minByOrNull{it.number}?.dueAt?.let(PersianDate::fromMillis)?:PersianDate.fromMillis(loan.nextDueAt))}
  val principalRial=Money.inputToRial(editPrincipal,settings.moneyUnit)
  val months=editCount.toIntOrNull()
  val principalCandidates=(transactions+trashedTransactions).filter { tx ->
   tx.status==TxStatus.CONFIRMED && tx.transferGroupId==null && tx.nature!=TxNature.TRANSFER &&
    tx.amountRial==principalRial && tx.direction==(if(loan.kind==LoanKind.LENT) TxDirection.WITHDRAW else TxDirection.DEPOSIT)
  }.distinctBy{it.id}
  val rate=editRate.toDoubleOrNull()
  val plan=runCatching{if(principalRial!=null&&months!=null&&rate!=null)calculateLoanPlan(principalRial,rate,months)else null}.getOrNull()
  val valid=editTitle.isNotBlank()&&editParty.isNotBlank()&&principalRial!=null&&principalRial>=paidPrincipal&&months!=null&&months>=maxPaidNumber&&plan!=null
  AlertDialog(
   onDismissRequest={if(!savingLoan)editingLoan=null},
   title={Text("ویرایش وام و برنامه اقساط")},
   text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)){
    OutlinedTextField(editTitle,{editTitle=it},label={Text("عنوان وام")},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(editParty,{editParty=it},label={Text(if(loan.kind==LoanKind.LENT)"نام وام‌گیرنده" else "بانک یا وام‌دهنده")},modifier=Modifier.fillMaxWidth())
    AmountTextField(editPrincipal,{editPrincipal=it},"اصل مبلغ",Modifier.fillMaxWidth(),unit=settings.moneyUnit)
    OutlinedTextField(editRate,{editRate=Digits.normalize(it).filter{c->c.isDigit()||c=='.'}.take(6)},label={Text("درصد سود سالانه")},modifier=Modifier.fillMaxWidth())
    OutlinedTextField(editCount,{editCount=Digits.normalize(it).filter(Char::isDigit).take(3)},label={Text("تعداد ماه/قسط")},modifier=Modifier.fillMaxWidth())
    Text("موعد اولین قسط");PersianDateField(editFirstDue,{editFirstDue=it})
    plan?.let{Text("قسط تقریبی جدید: ${Money.format(it.monthlyRial,settings.moneyUnit)} • جمع بازپرداخت: ${Money.format(it.totalRial,settings.moneyUnit)}",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.primary)}
    if(principalRial!=null&&principalRial<paidPrincipal)Text("اصل وام نمی‌تواند از مجموع مبالغ پرداخت‌شده کمتر باشد.",color=MaterialTheme.colorScheme.error)
    if(months!=null&&months<maxPaidNumber)Text("تعداد اقساط نمی‌تواند از آخرین قسط پرداخت‌شده کمتر باشد.",color=MaterialTheme.colorScheme.error)
    if(paidRows.isNotEmpty())Text("سوابق پرداخت‌شده حفظ می‌شوند و فقط اقساط پرداخت‌نشده دوباره محاسبه خواهند شد.",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    if(principalTx != null && principalTx.deletedAt == null) {
     Text("تراکنش اصل وام قبلاً در حساب ثبت شده است.",style=MaterialTheme.typography.bodySmall)
    } else {
     Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
      Text(if(principalTx != null) "بازیابی تراکنش اصل وام از سطل زباله" else "ثبت دوباره تراکنش اصل وام",modifier=Modifier.weight(1f))
      Switch(checked=registerPrincipal,onCheckedChange={registerPrincipal=it})
     }
     if(registerPrincipal && principalTx == null){
      Text("اگر این وام قدیمی است، ابتدا تراکنش‌های حساب و سطل زباله را بررسی کنید تا تراکنش تکراری ثبت نشود.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)
      Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
       Text("انتخاب تراکنش موجود یا حذف‌شده",modifier=Modifier.weight(1f))
       Switch(checked=attachExistingPrincipal,onCheckedChange={attachExistingPrincipal=it})
      }
      if(attachExistingPrincipal){
       ComboBox("تراکنش اصل وام *",principalCandidates.map{it.id},existingPrincipalId,{existingPrincipalId=it},labelOf={id->
        principalCandidates.firstOrNull{it.id==id}?.let{tx->"${accounts.firstOrNull{it.id==tx.accountId}?.title?:"حساب"} • ${PersianDate.formatDateTime(tx.occurredAt)} • ${tx.description.ifBlank{"بدون توضیح"}}${if(tx.deletedAt!=null)" • سطل زباله" else ""}"}?:"انتخاب تراکنش"
       })
       if(principalCandidates.isEmpty())Text("تراکنش قطعی با مبلغ و جهت این وام پیدا نشد.",style=MaterialTheme.typography.bodySmall)
      }else{
       ComboBox(if(loan.kind==LoanKind.LENT) "حساب پرداخت وام" else "حساب دریافت وام",activeAccounts.map{it.id},principalAccountId,{principalAccountId=it},labelOf={id->activeAccounts.firstOrNull{it.id==id}?.title?:"انتخاب حساب"})
       Text("تاریخ واریز یا پرداخت اصل وام")
       PersianDateField(principalDate,{principalDate=it})
      }
     }
     if(registerPrincipal && principalTx != null) Text("همان تراکنش قبلی با مبلغ و حساب اصلی بازیابی می‌شود؛ تراکنش تازه‌ای ساخته نمی‌شود.",style=MaterialTheme.typography.bodySmall)
    }
    loanSaveError?.let{Text(it,color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)}
   }},
   confirmButton={TextButton(enabled=valid&&!savingLoan&&(!registerPrincipal||principalTx!=null||(if(attachExistingPrincipal) principalCandidates.any{it.id==existingPrincipalId} else activeAccounts.any{it.id==principalAccountId})),onClick={
    if(savingLoan)return@TextButton
    savingLoan=true;loanSaveError=null
    scope.launch {
     try {
      val calculated=plan?:error("برنامه اقساط نامعتبر است");val count=months?:error("تعداد اقساط نامعتبر است");val original=principalRial?:error("مبلغ وام نامعتبر است");val annual=rate?:error("نرخ نامعتبر است")
      vm.repo.db.withTransaction {
       val dao=vm.repo.db.loanDao()
       val current=dao.loanById(loan.id)?:error("وام پیدا نشد")
       val currentRows=dao.installmentsOfLoan(loan.id)
       val paidNumbers=currentRows.filter{it.paid}.map{it.number}.toSet()
       require(count >= (paidNumbers.maxOrNull()?:0) && original >= currentRows.filter{it.paid}.sumOf{it.paidAmountRial?:it.amountRial})
       val oldUnpaidLinks=currentRows.filterNot{it.paid}.associate { it.number to it.paymentTransactionId }
       dao.deleteUnpaidInstallments(loan.id)
       val replacements=(1..count).filterNot{it in paidNumbers}.map{number->LoanInstallmentEntity(loanId=loan.id,number=number,amountRial=calculated.installments[number-1],dueAt=editFirstDue.plusMonths(number-1).startOfDayMillis(),paymentTransactionId=oldUnpaidLinks[number])}
       if(replacements.isNotEmpty())dao.insertInstallments(replacements)
       var principalId=current.principalTransactionId
       if(registerPrincipal){
        val previous=principalId?.let{vm.repo.txDao.byIdIncludingTrash(it)}
        if(previous!=null){
         if(previous.deletedAt!=null)vm.repo.txDao.restoreFromTrash(previous.id)
        }else if(attachExistingPrincipal){
         val existing=vm.repo.txDao.byIdIncludingTrash(existingPrincipalId?:error("تراکنش انتخاب نشده است"))?:error("تراکنش پیدا نشد")
         val direction=if(current.kind==LoanKind.LENT)TxDirection.WITHDRAW else TxDirection.DEPOSIT
         require(existing.status==TxStatus.CONFIRMED&&existing.amountRial==original&&existing.direction==direction&&existing.transferGroupId==null&&existing.nature!=TxNature.TRANSFER)
         require(dao.otherPrincipalLinks(existing.id,current.id)==0&&dao.installmentLinks(existing.id)==0)
         if(existing.deletedAt!=null)vm.repo.txDao.restoreFromTrash(existing.id)
         principalId=existing.id
        }else{
         val aid=principalAccountId?:error("حساب اصل وام انتخاب نشده است")
         require(vm.repo.accountDao.byId(aid)?.archived==false)
         val lent=current.kind==LoanKind.LENT
         principalId=vm.repo.txDao.insert(TransactionEntity(accountId=aid,amountRial=original,direction=if(lent)TxDirection.WITHDRAW else TxDirection.DEPOSIT,nature=TxNature.NEUTRAL,description=(if(lent)"پرداخت اصل وام به " else "دریافت اصل وام از ")+editParty.trim(),occurredAt=principalDate.startOfDayMillis(),recordedAt=System.currentTimeMillis(),source=TxSource.MANUAL,status=TxStatus.CONFIRMED,counterparty=editParty.trim(),userEdited=true))
        }
       }
       val nextDue=replacements.minByOrNull{it.number}?.dueAt?:current.nextDueAt
       dao.updateLoan(current.copy(title=editTitle.trim(),party=editParty.trim(),principalRial=original,installmentAmountRial=calculated.monthlyRial,installmentCount=count,nextDueAt=nextDue,annualInterestRatePercent=annual,termMonths=count,totalRepayableRial=calculated.totalRial,closed=replacements.isEmpty(),principalTransactionId=principalId))
      }
      loanRows.forEach{ir.kharjyar.app.notify.Notifier.cancelInstallmentReminder(context,it.id)}
      editingLoan=null
     } catch(cancelled:CancellationException){throw cancelled} catch(error:Exception){loanSaveError="ذخیره انجام نشد؛ حساب و اطلاعات وام را بررسی کنید."} finally {savingLoan=false}
    }
   }){Text("ذخیره تغییرات")}},
   dismissButton={TextButton(enabled=!savingLoan,onClick={editingLoan=null}){Text("انصراف")}}
  )
 }
 deletingLoan?.let { loan ->
  val loanRows=installments.filter{it.loanId==loan.id}
  val paidCount=loanRows.count{it.paid}
  AlertDialog(
   onDismissRequest={deletingLoan=null},
   title={Text("حذف وام؟")},
   text={Text("وام «${loan.title}» و برنامه ${Digits.toPersian(loanRows.size.toString())} قسطی آن به سطل زباله منتقل می‌شود و تا ۳۰ روز قابل بازگرداندن است.${if(paidCount>0)" سابقه ${Digits.toPersian(paidCount.toString())} پرداخت قسط نیز همراه آن نگهداری می‌شود." else ""} تراکنش‌های مالی که قبلاً در حساب ثبت شده‌اند حذف نمی‌شوند.")},
   confirmButton={TextButton({scope.launch{vm.repo.db.loanDao().trash(loan.id,System.currentTimeMillis());loanRows.forEach{ir.kharjyar.app.notify.Notifier.cancelInstallmentReminder(context,it.id)};deletingLoan=null}}){Text("حذف وام",color=MaterialTheme.colorScheme.error)}},
   dismissButton={TextButton({deletingLoan=null}){Text("انصراف")}}
  )
 }
 if(showChooser)ModernChoiceDialog("نوع وام","جهت پرداخت و بازپرداخت وام را انتخاب کنید",listOf(ModernChoiceOption("وام پرداختی","مبلغی که شما به شخص دیگری وام می‌دهید",Color(0xFF1B8F52),Icons.Filled.NorthEast){showChooser=false;entryKind=LoanKind.LENT},ModernChoiceOption("وام دریافتی","مبلغی که از شخص یا مؤسسه دریافت می‌کنید",Color(0xFFD33B45),Icons.Filled.SouthWest){showChooser=false;entryKind=LoanKind.BORROWED}),{showChooser=false})
}

@Composable
private fun ModernLoanCard(loan:LoanEntity,paidCount:Int,paidAmount:Long,remaining:Long,nextDueAt:Long?,moneyUnit:ir.kharjyar.app.core.money.MoneyUnit,onClick:()->Unit){
 val lent=loan.kind==LoanKind.LENT
 val accent=if(lent)Color(0xFF159B73) else Color(0xFFE0525E)
 val progress=(paidCount.toFloat()/loan.installmentCount.coerceAtLeast(1)).coerceIn(0f,1f)
 Card(modifier=Modifier.fillMaxWidth().border(1.dp,accent.copy(.32f),RoundedCornerShape(24.dp)).clickable(onClick=onClick),shape=RoundedCornerShape(24.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface.copy(alpha=1f)),elevation=CardDefaults.cardElevation(3.dp)){
  Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(opaqueCardTint(accent, MaterialTheme.colorScheme.surface, .17f),MaterialTheme.colorScheme.surface,MaterialTheme.colorScheme.surface))).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
    Box(Modifier.size(50.dp).background(accent.copy(.16f),RoundedCornerShape(16.dp)).border(1.dp,accent.copy(.34f),RoundedCornerShape(16.dp)),contentAlignment=Alignment.Center){Icon(if(lent)Icons.Filled.NorthEast else Icons.Filled.SouthWest,null,tint=accent,modifier=Modifier.size(27.dp))}
    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(loan.title,style=MaterialTheme.typography.titleMedium);Text((if(lent)"وام‌گیرنده: " else "وام‌دهنده: ")+loan.party,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
    Surface(color=accent.copy(.13f),shape=RoundedCornerShape(50),border=BorderStroke(1.dp,accent.copy(.25f))){Text(if(lent)"وام پرداختی" else "وام دریافتی",Modifier.padding(horizontal=10.dp,vertical=5.dp),color=accent,style=MaterialTheme.typography.labelMedium)}
   }
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp)){
    LoanMetricTile("پرداخت‌شده",Money.format(paidAmount,moneyUnit),Color(0xFF159B73),Icons.Filled.CheckCircle,Modifier.weight(1f))
    LoanMetricTile("مانده اقساط",Money.format(remaining,moneyUnit),if(remaining>0)accent else Color(0xFF159B73),Icons.Filled.Payments,Modifier.weight(1f))
   }
   Column(verticalArrangement=Arrangement.spacedBy(6.dp)){Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("پیشرفت بازپرداخت",style=MaterialTheme.typography.labelMedium);Text("${Digits.toPersian(paidCount.toString())} از ${Digits.toPersian(loan.installmentCount.toString())} قسط",style=MaterialTheme.typography.labelMedium,color=accent)};Box(Modifier.fillMaxWidth().height(7.dp).background(accent.copy(.12f),RoundedCornerShape(50))){Box(Modifier.fillMaxWidth(progress).height(7.dp).background(accent,RoundedCornerShape(50)))}}
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Filled.EventAvailable,null,tint=accent,modifier=Modifier.size(18.dp));Spacer(Modifier.width(6.dp));Text(if(nextDueAt!=null)"قسط بعدی: ${PersianDate.fromMillis(nextDueAt).format()}" else "همه اقساط پرداخت شده",Modifier.weight(1f),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant);Text("مشاهده جزئیات",style=MaterialTheme.typography.labelSmall,color=accent);Icon(Icons.Filled.ChevronLeft,null,tint=accent)}
  }
 }
}

@Composable private fun LoanMetricTile(title:String,value:String,accent:Color,icon:androidx.compose.ui.graphics.vector.ImageVector,modifier:Modifier=Modifier){Surface(modifier=modifier,color=accent.copy(.08f),shape=RoundedCornerShape(15.dp),border=BorderStroke(1.dp,accent.copy(.18f))){Column(Modifier.padding(11.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){Icon(icon,null,tint=accent,modifier=Modifier.size(17.dp));Text(title,style=MaterialTheme.typography.labelSmall,color=accent)};Text(value,style=MaterialTheme.typography.titleSmall)}}}

@Composable
private fun LoanDetailsPage(vm:AppViewModel,loan:LoanEntity,installments:List<LoanInstallmentEntity>,focusInstallmentId:Long?=null,onBack:()->Unit) {
 val settings by vm.settings.collectAsState()
 val accounts by vm.accounts.collectAsState()
 val transactions by vm.allTransactions.collectAsState()
 val trashedTransactions by remember(vm) { vm.repo.txDao.observeTrash() }.collectAsState(initial = emptyList())
 val context=LocalContext.current
 val scope=rememberCoroutineScope()
 val paidRows=installments.filter { it.paid }.sortedByDescending { it.paidAt?:it.dueAt }
 val next=installments.filterNot { it.paid||it.noInstallment }.minByOrNull { it.number }
 val principalPaid=paidRows.sumOf { it.paidAmountRial?:it.amountRial }
 val penaltiesPaid=paidRows.sumOf { it.penaltyRial }
 val paidAmount=principalPaid+penaltiesPaid
 val remaining=(loan.principalRial-principalPaid).coerceAtLeast(0)
 var payingInstallment by remember(focusInstallmentId,installments) { mutableStateOf(installments.firstOrNull{it.id==focusInstallmentId&&!it.paid&&!it.noInstallment}) }
 var deletingPayment by remember { mutableStateOf<LoanInstallmentEntity?>(null) }
 var noInstallmentTarget by remember { mutableStateOf<LoanInstallmentEntity?>(null) }
 val lent=loan.kind==LoanKind.LENT
 val accent=if(lent) Color(0xFF20A565) else Color(0xFFE14B55)
 Column(
  Modifier.fillMaxSize().background(managementPageBackground()).verticalScroll(rememberScrollState()).padding(16.dp),
  verticalArrangement=Arrangement.spacedBy(12.dp)
 ) {
  TextButton(onBack) { ManagementBackIcon();Text("بازگشت به فهرست وام‌ها") }
  ModernSummaryHero(loan.title,if(lent)"وام پرداختی به ${loan.party}" else "وام دریافتی از ${loan.party}",accent,listOf(SummaryMetric("پرداخت‌شده",Money.format(paidAmount,settings.moneyUnit),Color(0xFF159B73),Icons.Filled.CheckCircle),SummaryMetric("مانده",Money.format(remaining,settings.moneyUnit),accent,Icons.Filled.Payments)),if(lent)Icons.Filled.NorthEast else Icons.Filled.SouthWest)
  Card(
   colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface.copy(alpha=1f)),
   shape=RoundedCornerShape(24.dp),
   elevation=CardDefaults.cardElevation(5.dp),
   modifier=Modifier.fillMaxWidth().border(1.2.dp,accent.copy(alpha=.55f),RoundedCornerShape(24.dp))
  ) {
   Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(opaqueCardTint(accent, MaterialTheme.colorScheme.surface, .20f),MaterialTheme.colorScheme.surface,MaterialTheme.colorScheme.surface))).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
    Text("مشخصات وام",style=MaterialTheme.typography.titleMedium,color=accent)
    Text("نوع: ${if(lent)"وام پرداختی" else "وام دریافتی"}")
    Text("${if(lent)"وام‌گیرنده" else "بانک یا وام‌دهنده"}: ${loan.party}")
    Text("اصل مبلغ: ${Money.format(loan.principalRial,settings.moneyUnit)}")
    Text("مبلغ تقریبی هر قسط: ${Money.format(loan.installmentAmountRial,settings.moneyUnit)}")
    Text("مدت بازپرداخت: ${Digits.toPersian(loan.termMonths.toString())} ماه")
    Text("نرخ سود سالانه: ${Digits.toPersian(loan.annualInterestRatePercent.toString().removeSuffix(".0"))}٪")
    Text("جمع بازپرداخت: ${Money.format(loan.totalRepayableRial.takeIf{it>0}?:installments.sumOf{it.amountRial},settings.moneyUnit)}")
    Text("جمع پرداخت‌شده: ${Money.format(paidAmount,settings.moneyUnit)}")
    Text("مانده تقریبی: ${Money.format(remaining,settings.moneyUnit)}",color=accent)
    next?.let { Text("موعد قسط بعدی: ${PersianDate.fromMillis(it.dueAt).format()}") }
   }
  }
  val overdue=installments.filter{!it.paid&&!it.noInstallment&&it.dueAt<PersianDate.today().startOfDayMillis()}
  if(overdue.isNotEmpty())Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.errorContainer),border=BorderStroke(1.dp,MaterialTheme.colorScheme.error.copy(.45f))){Column(Modifier.fillMaxWidth().padding(13.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){Text("هشدار اقساط پرداخت‌نشده",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onErrorContainer);Text("${Digits.toPersian(overdue.size.toString())} قسط از ماه‌های گذشته هنوز پرداخت نشده است. اگر در آن ماه قسطی نداشته‌اید، از کارت همان ماه «این ماه قسط نداشتم» را انتخاب کنید.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onErrorContainer)}}
  next?.let { installment ->
   Button(
    {payingInstallment=installment},
    modifier=Modifier.fillMaxWidth(),border=BorderStroke(1.5.dp,accent)
   ) { Text("ثبت مبلغ پرداختی قسط ${Digits.toPersian(installment.number.toString())}") }
  } ?: Text("تمام اقساط پرداخت شده است",color=accent)

  HorizontalDivider()
  Text("برنامه اقساط",style=MaterialTheme.typography.titleMedium)
  installments.sortedBy { it.number }.forEach { installment ->
   val rowAccent=if(installment.paid)Color(0xFF159B73) else accent
   Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface.copy(alpha=1f)),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth().border(1.dp,rowAccent.copy(alpha=.28f),RoundedCornerShape(18.dp))) {
    Column{
    Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(opaqueCardTint(rowAccent, MaterialTheme.colorScheme.surface, .11f),MaterialTheme.colorScheme.surface))).padding(14.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
     Box(Modifier.size(40.dp).background(rowAccent.copy(.14f),RoundedCornerShape(13.dp)),contentAlignment=Alignment.Center){Icon(if(installment.paid)Icons.Filled.CheckCircle else Icons.Filled.Schedule,null,tint=rowAccent)}
     Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
      Text("قسط ${Digits.toPersian(installment.number.toString())}",style=MaterialTheme.typography.titleSmall)
      Text(if(installment.paid)"پرداخت‌شده در ${PersianDate.fromMillis(installment.paidAt?:installment.dueAt).format()}" else if(installment.noInstallment)"این ماه قسط نداشته${installment.noInstallmentReason.takeIf{it.isNotBlank()}?.let{" — $it"}?:""}" else "سررسید ${PersianDate.fromMillis(installment.dueAt).format()}",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
     }
     Column(horizontalAlignment=Alignment.End,verticalArrangement=Arrangement.spacedBy(4.dp)){Text(Money.format(if(installment.paid)(installment.paidAmountRial?:installment.amountRial)+installment.penaltyRial else installment.amountRial,settings.moneyUnit),color=rowAccent);if(installment.paid&&installment.penaltyRial>0)Text("شامل ${Money.format(installment.penaltyRial,settings.moneyUnit)} جریمه",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.error);Surface(color=rowAccent.copy(.13f),shape=RoundedCornerShape(50)){Text(if(installment.paid)"پرداخت‌شده" else if(installment.noInstallment)"بدون قسط" else "در انتظار",Modifier.padding(horizontal=8.dp,vertical=3.dp),style=MaterialTheme.typography.labelSmall,color=rowAccent)}}
    }
    Row(Modifier.fillMaxWidth().padding(horizontal=8.dp,vertical=4.dp),horizontalArrangement=Arrangement.End){if(installment.paid){TextButton({payingInstallment=installment}){Text("ویرایش پرداخت")};TextButton({deletingPayment=installment}){Text("حذف پرداخت",color=MaterialTheme.colorScheme.error)}}else if(!installment.noInstallment){TextButton({noInstallmentTarget=installment}){Text("این ماه قسط نداشتم")}}else TextButton({scope.launch{vm.repo.db.loanDao().updateInstallment(installment.copy(noInstallment=false,noInstallmentReason=""))}}){Text("بازگرداندن به اقساط")}}
    }
   }
  }
 }
 payingInstallment?.let{installment->
  val linkedTx=(transactions+trashedTransactions).firstOrNull{it.id==installment.paymentTransactionId}
  val accountOptions=accounts.filter{!it.archived||it.id==linkedTx?.accountId}
  var paidAmountText by remember(installment.id){val initial=installment.paidAmountRial?:installment.amountRial;mutableStateOf(if(settings.moneyUnit==ir.kharjyar.app.core.money.MoneyUnit.TOMAN)(initial/10L).toString()else initial.toString())}
  var penaltyText by remember(installment.id){mutableStateOf(installment.penaltyRial.takeIf{it>0}?.let{if(settings.moneyUnit==ir.kharjyar.app.core.money.MoneyUnit.TOMAN)(it/10L).toString()else it.toString()}.orEmpty())}
  var paymentNote by remember(installment.id){mutableStateOf(installment.paymentNote)}
  var paymentDate by remember(installment.id){mutableStateOf(installment.paidAt?.let(PersianDate::fromMillis)?:PersianDate.today())}
  var registerPaymentTx by remember(installment.id){mutableStateOf(!installment.paid||(linkedTx!=null&&linkedTx.deletedAt==null))}
  var paymentAccountId by remember(installment.id){mutableStateOf(linkedTx?.accountId)}
  var savingPayment by remember(installment.id){mutableStateOf(false)}
  var paymentError by remember(installment.id){mutableStateOf<String?>(null)}
  LaunchedEffect(linkedTx?.id, linkedTx?.deletedAt){
   if(paymentAccountId==null)paymentAccountId=linkedTx?.accountId
   if(linkedTx!=null&&linkedTx.deletedAt==null)registerPaymentTx=true
  }
  val enteredAmount=runCatching{Money.inputToRial(paidAmountText,settings.moneyUnit)}.getOrNull()
  val enteredPenalty=if(penaltyText.isBlank())0L else runCatching{Money.inputToRial(penaltyText,settings.moneyUnit)}.getOrNull()
  val total=if(enteredAmount!=null&&enteredPenalty!=null)runCatching{Math.addExact(enteredAmount,enteredPenalty)}.getOrNull()else null
  AlertDialog(
   onDismissRequest={if(!savingPayment)payingInstallment=null},
   title={Text("ثبت پرداخت قسط ${Digits.toPersian(installment.number.toString())}")},
   text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
    Text("مبلغ برنامه‌ریزی‌شده: ${Money.format(installment.amountRial,settings.moneyUnit)}",color=MaterialTheme.colorScheme.onSurfaceVariant)
    AmountTextField(paidAmountText,{paidAmountText=it},"مبلغ اصلی پرداخت‌شده",Modifier.fillMaxWidth(),unit=settings.moneyUnit)
    AmountTextField(penaltyText,{penaltyText=it},"جریمه دیرکرد (اختیاری)",Modifier.fillMaxWidth(),unit=settings.moneyUnit)
    Text("تاریخ پرداخت واقعی");PersianDateField(paymentDate,{paymentDate=it})
    OutlinedTextField(paymentNote,{paymentNote=it},label={Text("توضیحات پرداخت (اختیاری)")},modifier=Modifier.fillMaxWidth())
    if(enteredAmount!=null&&enteredAmount!=installment.amountRial)Text(if(enteredAmount<installment.amountRial)"این پرداخت از مبلغ برنامه‌ریزی‌شده کمتر است و اختلاف در مانده وام باقی می‌ماند." else "این پرداخت از مبلغ برنامه‌ریزی‌شده بیشتر است.",style=MaterialTheme.typography.bodySmall,color=if(enteredAmount<installment.amountRial)MaterialTheme.colorScheme.error else accent)
    if((enteredPenalty?:0L)>0 && total!=null)Text("مبلغ نهایی پرداخت: ${Money.format(total,settings.moneyUnit)}",fontWeight=FontWeight.Bold)
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
     Column(Modifier.weight(1f)){Text("ثبت تراکنش قسط در حساب");Text("اگر این گردش قبلاً جداگانه ثبت شده، برای جلوگیری از تکرار خاموش کنید.",style=MaterialTheme.typography.bodySmall)}
     Switch(checked=registerPaymentTx,onCheckedChange={registerPaymentTx=it},enabled=linkedTx==null||linkedTx.deletedAt!=null)
    }
    if(registerPaymentTx){
     ComboBox(if(lent)"حساب دریافت قسط *" else "حساب پرداخت قسط *",accountOptions.map{it.id},paymentAccountId,{paymentAccountId=it},labelOf={id->accountOptions.firstOrNull{it.id==id}?.title?:"انتخاب حساب"})
     Text(if(linkedTx?.deletedAt!=null)"تراکنش قبلی بازیابی و به‌روزرسانی می‌شود." else "مبلغ قسط و جریمه به‌صورت گردش حساب ثبت می‌شود، نه درآمد یا هزینه.",style=MaterialTheme.typography.bodySmall)
     if(accountOptions.isEmpty())Text("ابتدا یک حساب یا صندوق نقدی ثبت کنید.",color=MaterialTheme.colorScheme.error)
    }
    paymentError?.let{Text(it,color=MaterialTheme.colorScheme.error)}
   }},
   confirmButton={TextButton(enabled=!savingPayment&&(enteredAmount?:0)>0&&enteredPenalty!=null&&total!=null&&(!registerPaymentTx||paymentAccountId!=null),onClick={
    if(savingPayment)return@TextButton
    savingPayment=true;paymentError=null
    scope.launch {
     try {
      val value=enteredAmount?:error("مبلغ نامعتبر است")
      val penalty=enteredPenalty?:error("جریمه نامعتبر است")
      LoanPaymentService(vm.repo.db).save(LoanPaymentService.Payment(
       loanId=loan.id, installmentId=installment.id, accountId=paymentAccountId,
       amountRial=value, penaltyRial=penalty, paidAt=paymentDate.startOfDayMillis(),
       note=paymentNote.trim(), registerTransaction=registerPaymentTx
      ))
      ir.kharjyar.app.notify.Notifier.cancelInstallmentReminder(context,installment.id)
      payingInstallment=null
     }catch(cancelled:CancellationException){throw cancelled}catch(error:Exception){paymentError="ثبت پرداخت انجام نشد؛ مبلغ و حساب را بررسی کنید."}finally{savingPayment=false}
    }
   }){Text("ثبت مبلغ پرداخت‌شده")}},
   dismissButton={TextButton(enabled=!savingPayment,onClick={payingInstallment=null}){Text("انصراف")}}
  )
 }
 deletingPayment?.let{installment->
  var deleting by remember(installment.id){mutableStateOf(false)}
  var deleteError by remember(installment.id){mutableStateOf<String?>(null)}
  AlertDialog(
   onDismissRequest={if(!deleting)deletingPayment=null},title={Text("حذف پرداخت قسط؟")},
   text={Column{Text("ثبت پرداخت این قسط حذف می‌شود و ماه ${PersianDate.fromMillis(installment.dueAt).format()} دوباره به‌عنوان پرداخت‌نشده نمایش داده خواهد شد. تراکنش ثبت‌شده توسط این قسط نیز به سطل زباله منتقل می‌شود.");deleteError?.let{Text(it,color=MaterialTheme.colorScheme.error)}}},
   confirmButton={TextButton(enabled=!deleting,onClick={
    if(deleting)return@TextButton
    deleting=true;deleteError=null
    scope.launch {
     try {
      LoanPaymentService(vm.repo.db).remove(loan.id,installment.id)
      deletingPayment=null
     }catch(cancelled:CancellationException){throw cancelled}catch(error:Exception){deleteError="حذف پرداخت انجام نشد؛ دوباره تلاش کنید."}finally{deleting=false}
    }
   }){Text("حذف پرداخت",color=MaterialTheme.colorScheme.error)}},
   dismissButton={TextButton(enabled=!deleting,onClick={deletingPayment=null}){Text("انصراف")}}
  )
 }
 noInstallmentTarget?.let{installment->var reason by remember(installment.id){mutableStateOf("")};AlertDialog(onDismissRequest={noInstallmentTarget=null},title={Text("این ماه قسط نداشته‌اید؟")},text={Column(verticalArrangement=Arrangement.spacedBy(9.dp)){Text("با تأیید، برای ماه ${PersianDate.fromMillis(installment.dueAt).format()} هشدار عدم پرداخت نمایش داده نمی‌شود. مبلغ اصل وام بخشوده نمی‌شود و در مانده نهایی باقی می‌ماند.");OutlinedTextField(reason,{reason=it},label={Text("دلیل یا توضیح (اختیاری)")},modifier=Modifier.fillMaxWidth())}},confirmButton={TextButton({scope.launch{vm.repo.db.loanDao().updateInstallment(installment.copy(noInstallment=true,noInstallmentReason=reason.trim()));ir.kharjyar.app.notify.Notifier.cancelInstallmentReminder(context,installment.id);noInstallmentTarget=null}}){Text("تأیید ماه بدون قسط")}},dismissButton={TextButton({noInstallmentTarget=null}){Text("انصراف")}})}
}

@Composable
private fun LoanEntryPage(vm:AppViewModel,kind:Int,draft:AppViewModel.PendingObligationDraft?,onDone:()->Unit,onCancel:()->Unit) {
 val context=LocalContext.current
 val settings by vm.settings.collectAsState()
 val accounts by vm.accounts.collectAsState()
 val activeAccounts=accounts.filterNot{it.archived}
 val scope=rememberCoroutineScope()
 var title by remember(draft) { mutableStateOf(draft?.let{d->d.title.ifBlank{"وام ${d.party}"}}.orEmpty()) }
 var party by remember(draft) { mutableStateOf(draft?.party.orEmpty()) }
 val principalUnit = if (draft?.principalTransactionId != null && draft.amountRial % 10L != 0L) ir.kharjyar.app.core.money.MoneyUnit.RIAL else settings.moneyUnit
 var principal by remember(draft,principalUnit) { mutableStateOf(draft?.amountRial?.let{if(principalUnit==ir.kharjyar.app.core.money.MoneyUnit.TOMAN)(it/10).toString()else it.toString()}.orEmpty()) }
 var annualRate by remember { mutableStateOf("") }
 var count by remember { mutableStateOf("12") }
 var firstDue by remember { mutableStateOf(PersianDate.today().plusDays(30)) }
 val existingPrincipalId = draft?.principalTransactionId
 var registerAccountTransaction by remember(draft) { mutableStateOf(draft!=null && existingPrincipalId==null) }
 var saving by remember { mutableStateOf(false) }
 var saveError by remember { mutableStateOf<String?>(null) }
 var accountId by remember(draft) { mutableStateOf(activeAccounts.firstOrNull{a->draft?.accountHint?.let{h->h.contains(a.title)||h.contains(a.bankName)}==true}?.id) }
 val lent=kind==LoanKind.LENT
 val accent=if(lent) Color(0xFF1B8F52) else Color(0xFFD33B45)
 val principalRial=Money.inputToRial(principal,principalUnit)
 val months=count.toIntOrNull()
 val rate=annualRate.toDoubleOrNull()?:0.0
 val plan=runCatching{if(principalRial!=null&&months!=null)calculateLoanPlan(principalRial,rate,months)else null}.getOrNull()
 Column(Modifier.fillMaxSize().background(managementPageBackground()).verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
  TextButton(onCancel) { ManagementBackIcon();Text("بازگشت به فهرست") }
  ModernSummaryHero(if(lent)"ثبت وام پرداختی" else "ثبت وام دریافتی","مشخصات و برنامه اقساط",accent,listOf(SummaryMetric("اصل مبلغ",Money.inputToRial(principal,principalUnit)?.let{Money.format(it,settings.moneyUnit)}?:"—",accent,Icons.Filled.Payments),SummaryMetric("تعداد اقساط",Digits.toPersian(count.ifBlank{"—"}),MaterialTheme.colorScheme.primary,Icons.Filled.CalendarMonth)),Icons.Filled.Savings)
  OutlinedTextField(title,{title=it},label={Text("عنوان وام")},modifier=Modifier.fillMaxWidth())
  OutlinedTextField(party,{party=it},label={Text(if(lent)"نام وام‌گیرنده" else "بانک یا وام‌دهنده")},modifier=Modifier.fillMaxWidth())
  if (existingPrincipalId != null) Text("واریز قبلاً ثبت شده است و دوباره ثبت نمی‌شود. مبلغ و حساب باید با تراکنش موجود برابر بماند.")
  AmountTextField(principal,{principal=it},"اصل مبلغ",Modifier.fillMaxWidth(),unit=principalUnit)
  OutlinedTextField(annualRate,{annualRate=Digits.normalize(it).filter{c->c.isDigit()||c=='.'}.take(6)},label={Text("درصد سود سالانه")},supportingText={Text("برای وام بدون سود، صفر وارد کنید")},modifier=Modifier.fillMaxWidth(),singleLine=true)
  OutlinedTextField(count,{count=Digits.normalize(it).filter(Char::isDigit).take(3)},label={Text("مدت بازپرداخت (ماه)")},modifier=Modifier.fillMaxWidth(),singleLine=true)
  plan?.let{Card(colors=CardDefaults.cardColors(containerColor=accent.copy(.09f)),border=BorderStroke(1.dp,accent.copy(.28f))){Column(Modifier.fillMaxWidth().padding(13.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){Text("محاسبه خودکار اقساط",fontWeight=FontWeight.Bold,color=accent);Text("مبلغ تقریبی هر قسط: ${Money.format(it.monthlyRial,settings.moneyUnit)}");Text("سود کل: ${Money.format(it.interestRial,settings.moneyUnit)}");Text("جمع بازپرداخت: ${Money.format(it.totalRial,settings.moneyUnit)}");Text("قسط آخر ممکن است برای اصلاح گرد کردن چند ریال متفاوت باشد.",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}
  Text("موعد اولین قسط")
  PersianDateField(firstDue,{firstDue=it})
  if (existingPrincipalId == null) Card(colors=CardDefaults.cardColors(containerColor=accent.copy(.08f))){Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
   Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("ثبت اصل وام در حساب");Text(if(lent)"مبلغ از حساب کم می‌شود و هزینه نیست" else "مبلغ به حساب اضافه می‌شود و درآمد نیست",style=MaterialTheme.typography.bodySmall)};Switch(registerAccountTransaction,{registerAccountTransaction=it;if(it&&accountId==null)accountId=activeAccounts.firstOrNull()?.id},enabled=activeAccounts.isNotEmpty())}
   if(registerAccountTransaction) ComboBox(if(lent)"حساب پرداخت وام" else "حساب دریافت وام",activeAccounts.map{it.id},accountId,{accountId=it},labelOf={id->activeAccounts.firstOrNull{it.id==id}?.title?:"انتخاب حساب"})
  }}
  saveError?.let{Text(it,color=MaterialTheme.colorScheme.error)}
  Button({
   if(saving)return@Button
   saving=true;saveError=null
   scope.launch {
    try {
     val calculated=plan?:error("برنامه اقساط نامعتبر است")
     val number=months?:error("تعداد اقساط نامعتبر است")
     val original=principalRial?:error("اصل وام نامعتبر است")
     vm.repo.db.withTransaction {
      val dao=vm.repo.db.loanDao()
      val principalTx = existingPrincipalId?.let { id ->
       val tx = vm.repo.txDao.byId(id) ?: error("تراکنش واریز پیدا نشد")
       require(kind == LoanKind.BORROWED && tx.status == TxStatus.CONFIRMED && tx.direction == TxDirection.DEPOSIT && tx.nature != TxNature.TRANSFER && tx.transferGroupId == null && tx.amountRial == original) { "مبلغ واریز با مبلغ وام مطابقت ندارد" }
       require(dao.otherPrincipalLinks(id, 0L) == 0 && dao.installmentLinks(id) == 0) { "تراکنش از قبل به وام یا قسط متصل است" }
       tx
      }
      val loan=LoanEntity(title=title.trim(),party=party.trim(),kind=kind,principalRial=original,installmentAmountRial=calculated.monthlyRial,installmentCount=number,startAt=principalTx?.occurredAt ?: System.currentTimeMillis(),nextDueAt=firstDue.startOfDayMillis(),annualInterestRatePercent=rate,termMonths=number,totalRepayableRial=calculated.totalRial,principalTransactionId=principalTx?.id)
      val loanId=dao.insertLoan(loan)
      dao.insertInstallments(calculated.installments.mapIndexed { index,amountRial -> LoanInstallmentEntity(loanId=loanId,number=index+1,amountRial=amountRial,dueAt=firstDue.plusMonths(index).startOfDayMillis()) })
      if(registerAccountTransaction){
       val selectedAccount=accountId?:error("حساب انتخاب نشده است")
       require(vm.repo.accountDao.byId(selectedAccount)?.archived==false)
       val txId=vm.repo.txDao.insert(TransactionEntity(accountId=selectedAccount,amountRial=original,direction=if(lent)TxDirection.WITHDRAW else TxDirection.DEPOSIT,nature=TxNature.NEUTRAL,description=(if(lent)"پرداخت اصل وام به " else "دریافت اصل وام از ")+party.trim(),occurredAt=loan.startAt,recordedAt=System.currentTimeMillis(),source=TxSource.MANUAL,status=TxStatus.CONFIRMED,counterparty=party.trim(),userEdited=true))
       dao.updateLoan(loan.copy(id=loanId,principalTransactionId=txId))
      }
     }
     if(registerAccountTransaction)accountId?.let{vm.repo.refreshAccountBalanceSnapshot(it)}
     showSavedMessage(context,"وام و برنامه اقساط")
     onDone()
    }catch(cancelled:CancellationException){throw cancelled}catch(error:Exception){saveError=error.message ?: "ثبت وام انجام نشد؛ اطلاعات و حساب انتخاب‌شده را بررسی کنید."}finally{saving=false}
   }
  },enabled=!saving&&title.isNotBlank()&&party.isNotBlank()&&plan!=null&&rate>=0&&(!registerAccountTransaction||accountId!=null),modifier=Modifier.fillMaxWidth(),border=BorderStroke(1.5.dp,accent)) {
   Text("ثبت وام و برنامه اقساط")
  }
 }
}
