package com.kosh.app.ui.assistant

import com.kosh.app.data.Account
import com.kosh.app.data.AccountType
import com.kosh.app.data.Budget
import com.kosh.app.data.Categories
import com.kosh.app.data.Frequency
import com.kosh.app.data.RecurringCharge
import com.kosh.app.data.Transaction
import com.kosh.app.util.Money
import com.kosh.app.util.TimeUtil
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.abs

/** Snapshot of everything Kosh knows, fed to the assistant. */
data class BrainData(
    val txs: List<Transaction> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val recurring: List<RecurringCharge> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val plan: com.kosh.app.data.MonthlyPlan? = null,
    val netWorth: Long = 0,
    val monthIncome: Long = 0,
    val monthExpense: Long = 0,
    val monthStart: Long = 0,
    val monthEnd: Long = 0,
    val currency: String = "INR",
    val userName: String = ""
)

/** An answer plus the follow-up questions the user can tap next. */
data class Answer(
    val text: String,
    val suggestions: List<String> = emptyList()
)

/** A quick-select option shown in the Ask panel. */
data class QuickOption(val label: String, val question: String)

object QuickOptions {
    val groups: List<Pair<String, List<QuickOption>>> = listOf(
        "Overview" to listOf(
            QuickOption("Net worth", "What's my net worth?"),
            QuickOption("This month", "How am I doing this month?"),
            QuickOption("Cash flow", "Income vs expenses this month"),
            QuickOption("Savings rate", "What's my savings rate?")
        ),
        "Spending" to listOf(
            QuickOption("Where did it go?", "Where did my money go?"),
            QuickOption("Top categories", "Top spending categories"),
            QuickOption("Food & dining", "How much on food?"),
            QuickOption("Transport", "How much on transport?"),
            QuickOption("Shopping", "How much on shopping?"),
            QuickOption("Biggest expense", "What's my biggest expense?"),
            QuickOption("Daily average", "What's my daily average spend?"),
            QuickOption("Top merchants", "Who are my top merchants?"),
            QuickOption("Weekday pattern", "How do I spend across weekdays?")
        ),
        "Subscriptions" to listOf(
            QuickOption("Subscriptions", "Show my subscriptions"),
            QuickOption("Double charges", "Any double charges?")
        ),
        "Pots & plan" to listOf(
            QuickOption("Pots progress", "How are my pots doing?"),
            QuickOption("On track?", "Am I on track with my targets?")
        ),
        "Compare" to listOf(
            QuickOption("vs last month", "Compare this month with last month"),
            QuickOption("Forecast", "Forecast my month-end spend")
        )
    )
}

/**
 * Kosh's local "brain". No AI APIs, no cloud — a deterministic engine that
 * answers plain-English questions about the user's own data.
 */
object KoshBrain {

    fun answer(raw: String, data: BrainData): Answer {
        val q = raw.lowercase().trim()
        return when {
            q.isBlank() -> Answer(helpText(), topSuggestions())

            q.matches(Regex("^(hi|hello|hey|yo|namaste|hola|hiya)\\b.*")) ->
                Answer(greeting(data), topSuggestions())

            q.contains("thank") -> Answer("Anytime! 🙌 Try one of the options below.", topSuggestions())

            // --- specific topics first, generic fallbacks last ---
            q.contains("net worth") || (q.contains("worth") && (q.contains("net") || q.contains("my"))) ->
                withSuggestions(netWorth(data)) { listOf("Where did my money go?", "Show my subscriptions", "Compare this month with last month") }

            q.contains("subscription") || q.contains("recurring") || q.contains("on repeat") ||
                (q.contains("monthly") && (q.contains("pay") || q.contains("billing"))) ->
                withSuggestions(subscriptions(data)) { listOf("Any double charges?", "Forecast my month-end spend", "What's my savings rate?") }

            q.contains("double") || q.contains("duplicate") || q.contains("twice") ||
                q.contains("mistake") || q.contains("wrong") || q.contains("error") ->
                withSuggestions(doubleCharges(data)) { listOf("Show my subscriptions", "Top spending categories", "Who are my top merchants?") }

            q.contains("forecast") || q.contains("predict") || q.contains("project") ->
                withSuggestions(forecast(data)) { listOf("Am I on track with my targets?", "Compare this month with last month", "What's my savings rate?") }

            q.contains("last month") || q.contains("compare") || (q.contains("vs") && q.contains("month")) ->
                withSuggestions(compareMonths(data)) { listOf("Forecast my month-end spend", "Where did my money go?", "What's my savings rate?") }

            q.contains("track") || (q.contains("target") && (q.contains("on") || q.contains("status"))) ->
                withSuggestions(onTrack(data)) { listOf("Pots progress", "Show my subscriptions", "Net worth") }

            q.contains("daily") || q.contains("per day") || q.contains("average") ->
                withSuggestions(dailyAverage(data)) { listOf("Where did my money go?", "How do I spend across weekdays?", "Top spending categories") }

            q.contains("weekday") || q.contains("day of week") || q.contains("monday") ||
                q.contains("sunday") || q.contains("saturday") ->
                withSuggestions(weekdayPattern(data)) { listOf("Daily average", "Top spending categories", "Who are my top merchants?") }

            q.contains("merchant") || q.contains("store") || q.contains("shops") ->
                withSuggestions(topMerchants(data)) { listOf("Where did my money go?", "Biggest expense", "Top spending categories") }

            q.contains("largest") || q.contains("biggest") || q.contains("most expensive") ->
                withSuggestions(biggestExpense(data)) { listOf("Where did my money go?", "Top spending categories", "Daily average") }

            q.contains("pot") || (q.contains("budget") && !q.contains("status") && !q.contains("track")) ->
                withSuggestions(budgets(data)) { listOf("Am I on track with my targets?", "What's my net worth?", "Forecast my month-end spend") }

            q.contains("where did my money go") || q.contains("top categor") || q.contains("top spend") ||
                (q.contains("top") && q.contains("categor")) ->
                withSuggestions(topCategories(data)) { listOf("How much on food?", "Biggest expense", "Who are my top merchants?") }

            q.contains("saving rate") || q.contains("savings rate") || q.contains("rate") ->
                withSuggestions(savingsRate(data)) { listOf("Income vs expenses this month", "Am I on track with my targets?", "Show my subscriptions") }

            q.contains("cash flow") || (q.contains("income") && q.contains("expense")) ->
                withSuggestions(cashFlow(data)) { listOf("What's my savings rate?", "Forecast my month-end spend", "Am I on track with my targets?") }

            q.contains("income") || q.contains("earn") || q.contains("salary") || q.contains("made this month") ->
                withSuggestions(income(data)) { listOf("What's my savings rate?", "Compare this month with last month", "Forecast my month-end spend") }

            q.contains("spent") || q.contains("spend") || q.contains("spending") ||
                q.contains("paid for") || q.contains("much") ->
                withSuggestions(categorySpend(q, data)) { listOf("Where did my money go?", "Daily average", "Compare this month with last month") }

            q.contains("this month") || q.contains("how am i doing") || q.contains("overview") ->
                withSuggestions(thisMonth(data)) { listOf("Where did my money go?", "What's my savings rate?", "Compare this month with last month") }

            q.contains("help") || q.contains("what can you") || q.contains("examples") || q.contains("?") ->
                Answer(helpText(), topSuggestions())

            else -> Answer(helpText(), topSuggestions())
        }
    }

    private fun withSuggestions(text: String, make: () -> List<String>): Answer =
        Answer(text, make())

    private fun topSuggestions(): List<String> = QuickOptions.groups
        .flatMap { it.second }
        .take(6)
        .map { it.question }

    // ------------------------------------------------------------ answers

    private fun greeting(data: BrainData): String {
        val name = data.userName.ifBlank { "there" }
        return "Hey $name! 👋 Ask me about your spending, net worth, pots or subscriptions — or pick an option below."
    }

    private fun netWorth(data: BrainData): String {
        if (data.accounts.isEmpty()) {
            return "No accounts yet — add them under Net Worth, then I can tell you where you stand."
        }
        val assets = data.accounts.filter { it.type in AccountType.ASSETS && it.includeInNetWorth }
            .sumOf { it.balancePaise }
        val debts = data.accounts.filter { it.type !in AccountType.ASSETS && it.includeInNetWorth }
            .sumOf { it.balancePaise }
        return buildString {
            appendLine("Net worth: ${Money.format(data.netWorth, data.currency)}")
            appendLine("Assets ${Money.format(assets, data.currency)} · Debts ${Money.format(-debts, data.currency)}")
            append("This month: ${Money.format(data.monthIncome, data.currency)} in · ${Money.format(data.monthExpense, data.currency)} out")
        }
    }

    private fun subscriptions(data: BrainData): String {
        val active = data.recurring.filter { it.active }
        if (active.isEmpty()) {
            return "Nothing on repeat. Add subscriptions under More → Subs and I'll track the total."
        }
        val total = active.sumOf { (it.amountPaise * Frequency.monthlyMultiplier(it.frequency)).toLong() }
        return buildString {
            appendLine("${active.size} active — ${Money.format(total, data.currency)}/mo (${Money.format(total * 12, data.currency)}/yr):")
            active.sortedByDescending { it.amountPaise }.forEach {
                val monthly = (it.amountPaise * Frequency.monthlyMultiplier(it.frequency)).toLong()
                appendLine("• ${it.iconEmoji} ${it.title} — ${Money.format(monthly, data.currency)}")
            }
            append("Worth a review?")
        }
    }

    private fun budgets(data: BrainData): String {
        if (data.budgets.isEmpty()) {
            return "No pots yet. Create one under Pots & plan to start saving toward something."
        }
        return buildString {
            appendLine("Pots:")
            data.budgets.forEach { b ->
                val pct = if (b.targetPaise > 0) (b.savedPaise.toFloat() / b.targetPaise * 100).toInt() else 0
                appendLine("• ${b.iconEmoji} ${b.name} — ${Money.format(b.savedPaise, data.currency)} / ${Money.format(b.targetPaise, data.currency)} ($pct%)")
            }
        }.trimEnd()
    }

    private fun doubleCharges(data: BrainData): String {
        val monthTxs = data.txs.filter { it.epochDay in data.monthStart..data.monthEnd }
        val dups = monthTxs
            .filter { it.amountPaise < 0 }
            .groupBy { Triple(it.title.lowercase(), it.amountPaise, it.epochDay) }
            .filter { it.value.size > 1 }
        if (dups.isEmpty()) {
            return "No same-day duplicates this month. Looks clean ✅"
        }
        return buildString {
            appendLine("${dups.size} possible double charge${if (dups.size == 1) "" else "s"}:")
            dups.values.forEach { items ->
                val first = items.first()
                appendLine("• ${first.title} — ${Money.format(-first.amountPaise, data.currency)} × ${items.size} on ${TimeUtil.fullDate(first.epochDay)}")
            }
            append("Delete the extra one in Activity.")
        }
    }

    private fun biggestExpense(data: BrainData): String {
        val monthTxs = data.txs.filter { it.epochDay in data.monthStart..data.monthEnd }
        val biggest = monthTxs.filter { it.amountPaise < 0 }.minByOrNull { it.amountPaise }
            ?: return "No expenses this month yet."
        return "Biggest expense: ${Money.format(-biggest.amountPaise, data.currency)} on \"${biggest.title}\" (${TimeUtil.dayHeader(biggest.epochDay)})."
    }

    private fun topMerchants(data: BrainData): String {
        val monthTxs = data.txs.filter { it.epochDay in data.monthStart..data.monthEnd }
        val expenses = monthTxs.filter { it.amountPaise < 0 }
        if (expenses.isEmpty()) return "No spending this month yet."
        val top = expenses.groupBy { it.title }
            .mapValues { (_, list) -> -list.sumOf { it.amountPaise } }
            .toList().sortedByDescending { it.second }.take(5)
        return buildString {
            appendLine("Top merchants:")
            top.forEachIndexed { i, (name, amt) ->
                appendLine("${i + 1}. $name — ${Money.format(amt, data.currency)}")
            }
        }.trimEnd()
    }

    private fun topCategories(data: BrainData): String {
        val monthTxs = data.txs.filter { it.epochDay in data.monthStart..data.monthEnd }
        val expenses = monthTxs.filter { it.amountPaise < 0 }
        if (expenses.isEmpty()) return "No spending recorded this month yet."
        val byCat = expenses.groupBy { it.categoryId }
            .mapValues { (_, list) -> -list.sumOf { it.amountPaise } }
            .toList().sortedByDescending { it.second }.take(3)
        return buildString {
            appendLine("This month:")
            byCat.forEachIndexed { i, (cat, amt) ->
                val share = amt.toDouble() / data.monthExpense * 100.0
                appendLine("${i + 1}. ${Categories.emoji(cat)} ${Categories.label(cat)} — ${Money.format(amt, data.currency)} (${"%.0f".format(share)}%)")
            }
            append("Ask \"how much on food?\" for any category.")
        }
    }

    private fun categorySpend(q: String, data: BrainData): String {
        val matched = Categories.ALL.firstOrNull { c ->
            q.contains(c.label.lowercase()) || q.contains(c.id) ||
                (c.id == "food" && q.contains("food")) || (c.id == "groceries" && q.contains("grocery"))
        }
        if (matched == null) {
            return "Which one? I track groceries, food, transport, shopping, bills, subscriptions, entertainment, health, travel, education, income."
        }
        val monthTxs = data.txs.filter {
            it.epochDay in data.monthStart..data.monthEnd && it.categoryId == matched.id
        }
        if (monthTxs.isEmpty()) return "Nothing in ${matched.label} this month 🎉"
        val spent = monthTxs.filter { it.amountPaise < 0 }.sumOf { -it.amountPaise }
        val count = monthTxs.count { it.amountPaise < 0 }
        val top = monthTxs.sortedBy { it.amountPaise }.take(2)
        return buildString {
            appendLine("${matched.emoji} ${matched.label}: ${Money.format(spent, data.currency)} · $count txns")
            top.forEach { appendLine("— ${Money.format(-it.amountPaise, data.currency)} · ${it.title}") }
        }.trimEnd()
    }

    private fun income(data: BrainData): String {
        if (data.monthIncome <= 0) return "No income recorded this month yet."
        return "You've received ${Money.format(data.monthIncome, data.currency)} this month. Savings rate: ${savingsRatePct(data)}%."
    }

    private fun savingsRate(data: BrainData): String {
        if (data.monthIncome <= 0) return "No income recorded — add income to see your savings rate."
        val rate = savingsRatePct(data)
        val emoji = when {
            rate >= 20 -> "🎉"
            rate >= 0 -> "🙂"
            else -> "🚨"
        }
        val net = data.monthIncome - data.monthExpense
        return "Savings rate: $rate% $emoji\nYou kept ${Money.format(net, data.currency)} of ${Money.format(data.monthIncome, data.currency)} this month."
    }

    private fun savingsRatePct(data: BrainData): Int {
        if (data.monthIncome <= 0) return 0
        return ((data.monthIncome - data.monthExpense).toDouble() / data.monthIncome * 100).toInt()
            .coerceIn(-999, 99)
    }

    private fun thisMonth(data: BrainData): String {
        val net = data.monthIncome - data.monthExpense
        return buildString {
            appendLine("This month:")
            appendLine("In ${Money.format(data.monthIncome, data.currency)} · Out ${Money.format(data.monthExpense, data.currency)}")
            appendLine("Net ${if (net >= 0) "+" else "-"}${Money.format(abs(net), data.currency)}")
            append("Net worth ${Money.format(data.netWorth, data.currency)}")
        }
    }

    private fun cashFlow(data: BrainData): String = thisMonth(data)

    private fun forecast(data: BrainData): String {
        val day = TimeUtil.today().dayOfMonth
        if (day == 0 || data.monthExpense <= 0) return "Not enough data to forecast yet."
        val avg = data.monthExpense / day
        val daysInMonth = TimeUtil.today().lengthOfMonth()
        val projected = avg * daysInMonth
        return buildString {
            appendLine("You're spending ${Money.format(avg, data.currency)}/day on average.")
            append("At this pace, month-end ≈ ${Money.format(projected, data.currency)} (${Money.format(avg * (daysInMonth - day), data.currency)} left to go).")
        }
    }

    private fun dailyAverage(data: BrainData): String {
        val day = TimeUtil.today().dayOfMonth
        if (day == 0 || data.monthExpense <= 0) return "No spending yet this month."
        val avg = data.monthExpense / day
        val best = if (day > 0) avg else 0
        return "Daily average so far: ${Money.format(best, data.currency)}/day (${Money.format(data.monthExpense, data.currency)} over $day day${if (day == 1) "" else "s"})."
    }

    private fun weekdayPattern(data: BrainData): String {
        val monthTxs = data.txs.filter { it.epochDay in data.monthStart..data.monthEnd && it.amountPaise < 0 }
        if (monthTxs.isEmpty()) return "No spending this month yet."
        val byDay = monthTxs.groupBy { TimeUtil.fromEpochDay(it.epochDay).dayOfWeek }
            .mapValues { (_, list) -> -list.sumOf { it.amountPaise } }
        val sorted = byDay.entries.sortedByDescending { it.value }
        val top = sorted.first()
        val names = mapOf(
            DayOfWeek.MONDAY to "Mon", DayOfWeek.TUESDAY to "Tue", DayOfWeek.WEDNESDAY to "Wed",
            DayOfWeek.THURSDAY to "Thu", DayOfWeek.FRIDAY to "Fri", DayOfWeek.SATURDAY to "Sat",
            DayOfWeek.SUNDAY to "Sun"
        )
        return "Your biggest spending day is ${names[top.key]} (${Money.format(top.value, data.currency)} this month). " +
            sorted.drop(1).take(2).joinToString(" · ") { "${names[it.key]} ${Money.format(it.value, data.currency)}" }
    }

    private fun compareMonths(data: BrainData): String {
        val today = TimeUtil.today()
        val lastStart = today.minusMonths(1).withDayOfMonth(1).toEpochDay()
        val lastEnd = today.withDayOfMonth(1).minusDays(1).toEpochDay()
        val lastTxs = data.txs.filter { it.epochDay in lastStart..lastEnd }
        val lastIn = lastTxs.filter { it.amountPaise > 0 }.sumOf { it.amountPaise }
        val lastOut = lastTxs.filter { it.amountPaise < 0 }.sumOf { -it.amountPaise }
        val dIn = data.monthIncome - lastIn
        val dOut = data.monthExpense - lastOut
        fun fmtDelta(d: Long) = if (d >= 0) "▲ ${Money.format(d, data.currency)}" else "▼ ${Money.format(-d, data.currency)}"
        return buildString {
            appendLine("This month vs last:")
            appendLine("Income ${fmtDelta(dIn)} (now ${Money.format(data.monthIncome, data.currency)} vs ${Money.format(lastIn, data.currency)})")
            appendLine("Spend ${fmtDelta(dOut)} (now ${Money.format(data.monthExpense, data.currency)} vs ${Money.format(lastOut, data.currency)})")
        }.trimEnd()
    }

    private fun onTrack(data: BrainData): String {
        val plan = data.plan
        if (plan == null || (plan.incomeTargetPaise == 0L && plan.expenseTargetPaise == 0L && plan.savingsTargetPaise == 0L)) {
            return "No targets set yet — add them under More → Settings → Monthly plan."
        }
        return buildString {
            appendLine("This month so far:")
            if (plan.expenseTargetPaise > 0) {
                val pct = (data.monthExpense.toDouble() / plan.expenseTargetPaise * 100).toInt()
                val status = if (pct <= 100) "✅ on pace" else "⚠️ over"
                appendLine("• Spend ${Money.format(data.monthExpense, data.currency)} / ${Money.format(plan.expenseTargetPaise, data.currency)} ($pct%) — $status")
            }
            if (plan.incomeTargetPaise > 0) {
                val pct = (data.monthIncome.toDouble() / plan.incomeTargetPaise * 100).toInt()
                appendLine("• Income ${Money.format(data.monthIncome, data.currency)} / ${Money.format(plan.incomeTargetPaise, data.currency)} ($pct%)")
            }
            if (plan.savingsTargetPaise > 0) {
                val saved = (data.monthIncome - data.monthExpense).coerceAtLeast(0)
                val pct = (saved.toDouble() / plan.savingsTargetPaise * 100).toInt()
                appendLine("• Savings ${Money.format(saved, data.currency)} / ${Money.format(plan.savingsTargetPaise, data.currency)} ($pct%)")
            }
        }.trimEnd()
    }

    private fun helpText(): String = buildString {
        appendLine("I answer from your data. Try:")
        appendLine("• \"What's my net worth?\"")
        appendLine("• \"How much on food?\"")
        appendLine("• \"Show subscriptions\"")
        appendLine("• \"Forecast my month-end spend\"")
        append("Or tap an option below 👇")
    }
}
