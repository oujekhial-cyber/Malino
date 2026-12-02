package ir.kharjyar.app.ui.screens

import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.CheckEntity
import ir.kharjyar.app.data.db.DebtEntity
import ir.kharjyar.app.data.db.LoanEntity
import ir.kharjyar.app.data.db.LoanInstallmentEntity
import ir.kharjyar.app.data.db.ReminderEntity

internal data class CalendarItem(val time: Long, val title: String, val sub: String, val route: String, val type: String, val status: String? = null)

/** The input lists are the live, non-trashed records exposed by the DAOs. */
internal fun buildFinancialCalendarEvents(
    checks: List<CheckEntity>,
    debts: List<DebtEntity>,
    loans: List<LoanEntity>,
    installments: List<LoanInstallmentEntity>,
    reminders: List<ReminderEntity>,
    display: (Long) -> String
): List<CalendarItem> = buildList {
    checks.forEach { add(CalendarItem(it.dueAt, it.counterparty, "چک • ${display(it.amountRial)}", "checks/${it.id}", "check")) }
    debts.forEach { debt -> debt.dueAt?.let { add(CalendarItem(it, debt.title, "طلب/بدهی • ${display(debt.amountRial)}", "debts/${debt.id}", "debt", if (debt.settled) "تسویه‌شده" else null)) } }
    val loansById = loans.associateBy { it.id }
    installments.filterNot { it.noInstallment }.forEach { installment ->
        val loan = loansById[installment.loanId] ?: return@forEach
        add(CalendarItem(installment.dueAt, "قسط ${loan.title}", "قسط ${Digits.toPersian(installment.number.toString())} • ${display(installment.amountRial)}", "loans/${loan.id}/${installment.id}", "installment", if (installment.paid) "پرداخت‌شده" else null))
    }
    reminders.filter { it.enabled }.forEach { add(CalendarItem(it.nextAt, it.title, "یادآور • ${it.category}", "reminders/${it.id}", "reminder")) }
}

internal fun calendarEventsInMonth(events: List<CalendarItem>, month: PersianDate): List<CalendarItem> =
    events.filter { PersianDate.fromMillis(it.time).let { date -> date.year == month.year && date.month == month.month } }

internal fun calendarEventsOnDay(events: List<CalendarItem>, day: PersianDate): List<CalendarItem> =
    events.filter { PersianDate.fromMillis(it.time) == day }.sortedBy { it.time }

internal fun calendarEventTypesOnDay(monthEvents: List<CalendarItem>, day: PersianDate): List<String> =
    monthEvents.filter { PersianDate.fromMillis(it.time) == day }.map { it.type }.distinct().take(3)
