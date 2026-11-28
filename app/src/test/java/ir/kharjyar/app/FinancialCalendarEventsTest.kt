package ir.kharjyar.app

import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.data.db.*
import ir.kharjyar.app.ui.screens.buildFinancialCalendarEvents
import ir.kharjyar.app.ui.screens.calendarEventTypesOnDay
import ir.kharjyar.app.ui.screens.calendarEventsInMonth
import ir.kharjyar.app.ui.screens.calendarEventsOnDay
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class FinancialCalendarEventsTest {
    @Test fun `calendar shows events and markers on their actual dates`() {
        val date = PersianDate(1404, 1, 10)
        val time = date.startOfDayMillis()
        val nextDay = date.plusDays(1)
        val check = CheckEntity(id=1, direction=0, amountRial=100, counterparty="چک", issuedAt=time, dueAt=time + 3000, reminderAt=null)
        val debt = DebtEntity(id=2, personId=1, kind=0, amountRial=200, title="بدهی", createdAt=time, dueAt=time + 2000, reminderAt=null, settled=true)
        val loan = LoanEntity(id=3, title="وام", party="بانک", kind=0, principalRial=300, installmentAmountRial=300, installmentCount=1, startAt=time, nextDueAt=time)
        val installment = LoanInstallmentEntity(id=4, loanId=3, number=1, amountRial=300, dueAt=time + 1000, paid=true)
        val reminder = ReminderEntity(id=5, title="یادآور", category="قبض", nextAt=time + 4000)
        val next = reminder.copy(id=6, nextAt=nextDay.startOfDayMillis())
        val events = buildFinancialCalendarEvents(listOf(check), listOf(debt), listOf(loan), listOf(installment), listOf(reminder, next)) { it.toString() }
        val monthEvents = calendarEventsInMonth(events, date.firstOfMonth())
        val selected = calendarEventsOnDay(monthEvents, date)
        assertEquals(listOf("installment", "debt", "check", "reminder"), selected.map { it.type })
        assertEquals(listOf("loans/3/4", "debts/2", "checks/1", "reminders/5"), selected.map { it.route })
        assertEquals("پرداخت‌شده", selected[0].status)
        assertEquals("تسویه‌شده", selected[1].status)
        assertEquals(listOf("check", "debt", "installment"), calendarEventTypesOnDay(monthEvents, date))
        assertEquals(listOf("reminders/6"), calendarEventsOnDay(monthEvents, nextDay).map { it.route })
        assertTrue(calendarEventsInMonth(events, PersianDate(1404, 2, 1)).isEmpty())
    }

    @Test fun `disabled or undated entries and nonexistent loan installments are not shown`() {
        val date = PersianDate(1404, 2, 1)
        val time = date.startOfDayMillis()
        val debt = DebtEntity(id=1, personId=1, kind=0, amountRial=1, title="بدون سررسید", createdAt=time, dueAt=null, reminderAt=null)
        val reminder = ReminderEntity(id=2, title="غیرفعال", category="سایر", nextAt=time, enabled=false)
        val installment = LoanInstallmentEntity(id=3, loanId=99, number=1, amountRial=1, dueAt=time)
        val noInstallment = installment.copy(id=4, noInstallment=true)
        val events = buildFinancialCalendarEvents(emptyList(), listOf(debt), emptyList(), listOf(installment, noInstallment), listOf(reminder)) { it.toString() }
        assertTrue(events.isEmpty())
    }

    @Test fun `ui draws a circular press effect and observes live event sources`() {
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/FinancialCalendarScreen.kt").readText()
        val root = File("src/main/java/ir/kharjyar/app/ui/AppRoot.kt").readText()
        listOf("vm.checks.collectAsState()", "vm.debts.collectAsState()", "vm.loans.collectAsState()", "vm.loanInstallments.collectAsState()", "reminderDao().observeAll()", "calendarEventsInMonth(events, displayMonth)", "calendarEventsOnDay(events, day)", "calendarEventTypesOnDay(monthEvents", "dayEvents.forEach", "interactionSource = interaction", "indication = null", ".clip(CircleShape)", ".indication(interaction, ripple(bounded = false, radius = 19.dp))").forEach { assertTrue(it, screen.contains(it)) }
        listOf("checks/{checkId}", "debts/{debtId}", "loans/{loanId}/{installmentId}", "reminders/{focusId}").forEach { assertTrue(it, root.contains(it)) }
    }
}
