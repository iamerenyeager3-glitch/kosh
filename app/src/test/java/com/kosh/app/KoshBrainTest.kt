package com.kosh.app

import com.kosh.app.data.Account
import com.kosh.app.data.AccountType
import com.kosh.app.data.Budget
import com.kosh.app.data.Categories
import com.kosh.app.data.Frequency
import com.kosh.app.data.MonthlyPlan
import com.kosh.app.data.RecurringCharge
import com.kosh.app.data.Transaction
import com.kosh.app.ui.assistant.BrainData
import com.kosh.app.ui.assistant.KoshBrain
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class KoshBrainTest {

    private val today = LocalDate.now()
    private val monthStart = today.withDayOfMonth(1).toEpochDay()
    private val monthEnd = today.plusMonths(1).withDayOfMonth(1).minusDays(1).toEpochDay()

    private fun data(
        txs: List<Transaction> = emptyList(),
        recurring: List<RecurringCharge> = emptyList(),
        accounts: List<Account> = emptyList(),
        budgets: List<Budget> = emptyList(),
        plan: MonthlyPlan? = null
    ): BrainData {
        val monthTxs = txs.filter { it.epochDay in monthStart..monthEnd }
        return BrainData(
            txs = txs,
            accounts = accounts,
            recurring = recurring,
            budgets = budgets,
            plan = plan,
            netWorth = accounts.filter { it.includeInNetWorth }.sumOf { it.balancePaise },
            monthIncome = monthTxs.filter { it.amountPaise > 0 }.sumOf { it.amountPaise },
            monthExpense = monthTxs.filter { it.amountPaise < 0 }.sumOf { -it.amountPaise },
            monthStart = monthStart,
            monthEnd = monthEnd,
            currency = "INR",
            userName = "Test"
        )
    }

    private fun tx(title: String, amount: Long, cat: String = Categories.OTHER, day: Long = monthStart + 1) =
        Transaction(title = title, amountPaise = amount, categoryId = cat, epochDay = day)

    @Test
    fun netWorth_withAccounts() {
        val accounts = listOf(Account(name = "Bank", type = AccountType.CHECKING, balancePaise = 500_000))
        val a = KoshBrain.answer("what's my net worth?", data(accounts = accounts))
        assertTrue(a.text.contains("Net worth"))
        assertTrue(a.suggestions.isNotEmpty())
    }

    @Test
    fun netWorth_withoutAccounts_guidesUser() {
        val a = KoshBrain.answer("net worth", data())
        assertTrue(a.text.contains("No accounts"))
    }

    @Test
    fun doubleCharges_detected() {
        val txs = listOf(
            tx("Netflix", -1299, Categories.SUBSCRIPTIONS),
            tx("Netflix", -1299, Categories.SUBSCRIPTIONS)
        )
        val a = KoshBrain.answer("any double charges?", data(txs = txs))
        assertTrue(a.text.contains("Netflix"))
    }

    @Test
    fun doubleCharges_none_clean() {
        val txs = listOf(tx("Netflix", -1299, Categories.SUBSCRIPTIONS))
        val a = KoshBrain.answer("any double charges?", data(txs = txs))
        assertTrue(a.text.contains("duplicates"))
    }

    @Test
    fun categorySpend_food() {
        val txs = listOf(
            tx("Zomato", -4000, Categories.FOOD),
            tx("Swiggy", -2000, Categories.FOOD),
            tx("Salary", 500_000, Categories.INCOME)
        )
        val a = KoshBrain.answer("how much on food?", data(txs = txs))
        assertTrue(a.text.contains("Food"))
        assertTrue(a.text.contains("60.00"))
    }

    @Test
    fun subscriptions_total() {
        val rec = listOf(
            RecurringCharge(title = "Spotify", amountPaise = 1190, frequency = Frequency.MONTHLY, active = true)
        )
        val a = KoshBrain.answer("show my subscriptions", data(recurring = rec))
        assertTrue(a.text.contains("Spotify"))
        assertTrue(a.text.contains("mo"))
    }

    @Test
    fun forecast_monthEnd() {
        val txs = listOf(tx("a", -1000), tx("b", -2000))
        val a = KoshBrain.answer("forecast my month-end spend", data(txs = txs))
        assertTrue(a.text.contains("month-end"))
    }

    @Test
    fun dailyAverage() {
        val txs = listOf(tx("a", -5000), tx("b", -5000))
        val a = KoshBrain.answer("daily average", data(txs = txs))
        assertTrue(a.text.contains("Daily average"))
    }

    @Test
    fun weekdayPattern() {
        val txs = listOf(tx("a", -5000, day = monthStart)) // 1st of month
        val a = KoshBrain.answer("weekday pattern", data(txs = txs))
        assertTrue(a.text.contains("biggest spending day"))
    }

    @Test
    fun onTrack_usesPlan() {
        val plan = MonthlyPlan(expenseTargetPaise = 500_000, incomeTargetPaise = 0, savingsTargetPaise = 0)
        val txs = listOf(tx("a", -100_000))
        val a = KoshBrain.answer("am I on track with my targets?", data(txs = txs, plan = plan))
        assertTrue(a.text.contains("on pace") || a.text.contains("over"))
    }

    @Test
    fun onTrack_noPlan_guidesUser() {
        val a = KoshBrain.answer("am I on track?", data())
        assertTrue(a.text.contains("No targets"))
    }

    @Test
    fun compareMonths() {
        val lastMonthDay = monthStart - 1 // within previous month
        val txs = listOf(tx("old", -3000, day = lastMonthDay), tx("new", -6000, day = monthStart + 2))
        val a = KoshBrain.answer("compare this month with last month", data(txs = txs))
        assertTrue(a.text.contains("vs last"))
    }

    @Test
    fun savingsRate() {
        val txs = listOf(tx("Salary", 500_000, Categories.INCOME), tx("Rent", -100_000))
        val a = KoshBrain.answer("what's my savings rate?", data(txs = txs))
        assertTrue(a.text.contains("Savings rate"))
    }

    @Test
    fun unknownInput_returnsHelp() {
        val a = KoshBrain.answer("purple monkey dishwasher", data())
        assertTrue(a.text.isNotBlank())
        assertTrue(a.suggestions.isNotEmpty())
    }
}
