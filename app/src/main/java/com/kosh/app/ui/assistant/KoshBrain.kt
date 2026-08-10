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

/** Snapshot of everything Kosh knows, fed to the assistant. */
data class BrainData(
    val txs: List<Transaction> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val recurring: List<RecurringCharge> = emptyList(),
    val budgets: List<Budget> = emptyList(),
    val netWorth: Long = 0,
    val monthIncome: Long = 0,
    val monthExpense: Long = 0,
    val monthStart: Long = 0,
    val monthEnd: Long = 0,
    val currency: String = "INR",
    val userName: String = ""
)

/**
 * Kosh's local "brain". No AI APIs, no cloud — a deterministic engine that
 * answers plain-English questions about the user's own data.
 */
object KoshBrain {

    fun answer(raw: String, data: BrainData): String {
        val q = raw.lowercase().trim()
        return when {
            q.isBlank() -> helpText()

            q.matches(Regex("^(hi|hello|hey|yo|namaste|hola|hiya)\\b.*")) -> greeting(data)

            q.contains("thank") -> "Anytime! 🙌 Ask me anything about your money, any time."

            q.contains("net worth") || (q.contains("worth") && (q.contains("net") || q.contains("my"))) ->
                netWorth(data)

            q.contains("subscription") || q.contains("recurring") || q.contains("on repeat") ||
                (q.contains("monthly") && (q.contains("pay") || q.contains("billing"))) ->
                subscriptions(data)

            q.contains("double") || q.contains("duplicate") || q.contains("twice") ||
                q.contains("mistake") || q.contains("wrong") || q.contains("error") ->
                doubleCharges(data)

            q.contains("pot") || (q.contains("budget") || q.contains("goal") || q.contains("target")) ->
                budgets(data)

            q.contains("largest") || q.contains("biggest") || q.contains("most expensive") ->
                biggestExpense(data)

            q.contains("where did my money go") || q.contains("top categor") || q.contains("top spend") ||
                (q.contains("top") && q.contains("categor")) ->
                topCategories(data)

            q.contains("spent") || q.contains("spend") || q.contains("spending") ||
                q.contains("on ") || q.contains("paid for") ->
                categorySpend(q, data)

            q.contains("income") || q.contains("earn") || q.contains("salary") || q.contains("made this month") ->
                income(data)

            q.contains("this month") || q.contains("how am i doing") || q.contains("overview") ->
                thisMonth(data)

            q.contains("help") || q.contains("what can you") || q.contains("examples") || q.contains("?") ->
                helpText()

            else -> fallback(data)
        }
    }

    private fun greeting(data: BrainData): String {
        val name = data.userName.ifBlank { "there" }
        return buildString {
            appendLine("Hey $name! 👋")
            append("I can answer questions about what's on this device — ")
            append("your spending, net worth, pots and subscriptions. What shall we look at?")
        }
    }

    private fun netWorth(data: BrainData): String {
        if (data.accounts.isEmpty()) {
            return "You haven't added any accounts yet. Head to the Net Worth tab and add your accounts — then I can tell you exactly where you stand."
        }
        val assets = data.accounts.filter { it.type in AccountType.ASSETS && it.includeInNetWorth }
            .sumOf { it.balancePaise }
        val debts = data.accounts.filter { it.type !in AccountType.ASSETS && it.includeInNetWorth }
            .sumOf { it.balancePaise }
        return buildString {
            appendLine("Your net worth is ${Money.format(data.netWorth, data.currency)}.")
            appendLine("• Assets: ${Money.format(assets, data.currency)}")
            appendLine("• Liabilities: ${Money.format(-debts, data.currency)}")
            if (data.monthIncome > 0 || data.monthExpense > 0) {
                appendLine(
                    "This month: ${Money.format(data.monthIncome, data.currency)} in, " +
                        "${Money.format(data.monthExpense, data.currency)} out."
                )
            }
        }.trimEnd()
    }

    private fun subscriptions(data: BrainData): String {
        val active = data.recurring.filter { it.active }
        if (active.isEmpty()) {
            return "Nothing on repeat yet. If something bills you automatically — streaming, gym, cloud — add it under More → Subscriptions and I'll keep tabs on the total."
        }
        val total = active.sumOf { (it.amountPaise * Frequency.monthlyMultiplier(it.frequency)).toLong() }
        return buildString {
            appendLine("You have ${active.size} active recurring charge${if (active.size == 1) "" else "s"} — ${Money.format(total, data.currency)}/month:")
            active.sortedByDescending { it.amountPaise }.forEach {
                val monthly = (it.amountPaise * Frequency.monthlyMultiplier(it.frequency)).toLong()
                appendLine("• ${it.iconEmoji} ${it.title} — ${Money.format(monthly, data.currency)}/mo")
            }
            append("That's ${Money.format(total * 12, data.currency)} a year. Worth a review?")
        }
    }

    private fun budgets(data: BrainData): String {
        if (data.budgets.isEmpty()) {
            return "You don't have any pots yet. A pot is a savings goal — create one under Pots and give it a target."
        }
        return buildString {
            appendLine("Here's how your pots are doing:")
            data.budgets.forEach { b ->
                val pct = if (b.targetPaise > 0) (b.savedPaise.toFloat() / b.targetPaise * 100).toInt() else 0
                appendLine("• ${b.iconEmoji} ${b.name} — ${Money.format(b.savedPaise, data.currency)} of ${Money.format(b.targetPaise, data.currency)} ($pct%)")
            }
            append("Progress, one pot at a time. 💪")
        }
    }

    private fun doubleCharges(data: BrainData): String {
        val monthTxs = data.txs.filter { it.epochDay in data.monthStart..data.monthEnd }
        val dups = monthTxs
            .filter { it.amountPaise < 0 }
            .groupBy { Triple(it.title.lowercase(), it.amountPaise, it.epochDay) }
            .filter { it.value.size > 1 }
        if (dups.isEmpty()) {
            return "I checked this month's transactions — no same-day duplicates of the same amount. Looks clean. ✅"
        }
        return buildString {
            appendLine("I found ${dups.size} possible double charge${if (dups.size == 1) "" else "s"}:")
            dups.values.forEach { items ->
                val first = items.first()
                appendLine("• \"${first.title}\" — ${Money.format(-first.amountPaise, data.currency)} × ${items.size} on ${TimeUtil.fullDate(first.epochDay)}")
            }
            append("If one is a mistake, tap it in Activity and delete the extra entry.")
        }
    }

    private fun biggestExpense(data: BrainData): String {
        val monthTxs = data.txs.filter { it.epochDay in data.monthStart..data.monthEnd }
        val biggest = monthTxs.filter { it.amountPaise < 0 }.minByOrNull { it.amountPaise }
            ?: return "No expenses recorded this month yet. Add a transaction and I'll find the biggest one."
        return "Your biggest expense this month was ${Money.format(-biggest.amountPaise, data.currency)} on " +
            "\"${biggest.title}\" (${Categories.label(biggest.categoryId)}) on ${TimeUtil.dayHeader(biggest.epochDay)}."
    }

    private fun topCategories(data: BrainData): String {
        val monthTxs = data.txs.filter { it.epochDay in data.monthStart..data.monthEnd }
        val expenses = monthTxs.filter { it.amountPaise < 0 }
        if (expenses.isEmpty()) {
            return "No spending recorded this month yet. Once you add transactions, I'll show you where the money goes."
        }
        val byCat = expenses.groupBy { it.categoryId }
            .mapValues { (_, list) -> -list.sumOf { it.amountPaise } }
            .toList()
            .sortedByDescending { it.second }
            .take(3)
        return buildString {
            appendLine("This month's biggest categories:")
            byCat.forEachIndexed { i, (cat, amt) ->
                val share = amt.toDouble() / data.monthExpense * 100.0
                appendLine("${i + 1}. ${Categories.emoji(cat)} ${Categories.label(cat)} — ${Money.format(amt, data.currency)} (${"%.0f".format(share)}%)")
            }
            append("You can ask about any category by name, like \"how much on food?\"")
        }
    }

    private fun categorySpend(q: String, data: BrainData): String {
        val matched = Categories.ALL.firstOrNull { c ->
            q.contains(c.label.lowercase()) || q.contains(c.id) ||
                (c.id == "food" && q.contains("food")) || (c.id == "groceries" && q.contains("grocery"))
        }
        if (matched == null) {
            return "Which category? I track: groceries, food, transport, shopping, bills, subscriptions, entertainment, health, travel, education, income. Try \"how much did I spend on food?\""
        }
        val monthTxs = data.txs.filter {
            it.epochDay in data.monthStart..data.monthEnd && it.categoryId == matched.id
        }
        if (monthTxs.isEmpty()) {
            return "Nothing in ${matched.label} this month — nice one. 🎉"
        }
        val spent = monthTxs.filter { it.amountPaise < 0 }.sumOf { -it.amountPaise }
        val earned = monthTxs.filter { it.amountPaise > 0 }.sumOf { it.amountPaise }
        val top = monthTxs.sortedBy { it.amountPaise }.take(3)
        return buildString {
            appendLine("${matched.emoji} ${matched.label} this month:")
            appendLine("• Spent: ${Money.format(spent, data.currency)} across ${monthTxs.count { it.amountPaise < 0 }} transactions")
            if (earned > 0) appendLine("• Received: ${Money.format(earned, data.currency)}")
            if (top.isNotEmpty()) {
                appendLine("Top spends:")
                top.forEach { appendLine("  — ${Money.format(-it.amountPaise, data.currency)} · ${it.title}") }
            }
        }.trimEnd()
    }

    private fun income(data: BrainData): String {
        if (data.monthIncome <= 0) {
            return "No income recorded this month. Log your salary or payments (mark them as Income) and I'll track it."
        }
        val sources = data.txs
            .filter { it.epochDay in data.monthStart..data.monthEnd && it.amountPaise > 0 }
            .groupBy { it.title }
        return buildString {
            appendLine("You've received ${Money.format(data.monthIncome, data.currency)} this month:")
            sources.forEach { (title, list) ->
                appendLine("• $title — ${Money.format(list.sumOf { it.amountPaise }, data.currency)}")
            }
            append("Your savings rate is ${"%.0f".format(((data.monthIncome - data.monthExpense).toDouble() / data.monthIncome * 100).coerceIn(-999.0, 100.0))}%.")
        }
    }

    private fun thisMonth(data: BrainData): String {
        return buildString {
            appendLine("This month so far:")
            appendLine("• In: ${Money.format(data.monthIncome, data.currency)}")
            appendLine("• Out: ${Money.format(data.monthExpense, data.currency)}")
            val net = data.monthIncome - data.monthExpense
            appendLine("• Net: ${if (net >= 0) "+" else "-"}${Money.format(kotlin.math.abs(net), data.currency)}")
            appendLine("• Net worth: ${Money.format(data.netWorth, data.currency)}")
            append("Ask me \"where did my money go?\" for the breakdown by category.")
        }
    }

    private fun fallback(data: BrainData): String = helpText()

    private fun helpText(): String = buildString {
        appendLine("I can answer questions about your own data, like:")
        appendLine("• \"What's my net worth?\"")
        appendLine("• \"How much did I spend on food this month?\"")
        appendLine("• \"Show my subscriptions\"")
        appendLine("• \"Where did my money go?\"")
        appendLine("• \"Any double charges?\"")
        appendLine("• \"How are my pots doing?\"")
        appendLine("• \"What's my biggest expense?\"")
        append("Everything I know comes from this device — nothing leaves it.")
    }
}
