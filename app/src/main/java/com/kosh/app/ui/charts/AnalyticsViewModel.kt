package com.kosh.app.ui.charts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosh.app.data.Categories
import com.kosh.app.data.Category
import com.kosh.app.data.KoshRepository
import com.kosh.app.util.TimeUtil
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs

data class CategoryAmount(val category: Category, val amountPaise: Long, val pct: Float)
data class MonthBar(val label: String, val income: Float, val expense: Float)
data class DailyBar(val label: String, val value: Float)
data class MerchantStat(val name: String, val spentPaise: Long, val count: Int, val pct: Float)

data class AnalyticsUiState(
    val currency: String = "INR",
    val monthTotalSpend: Long = 0,
    val categories: List<CategoryAmount> = emptyList(),
    val sixMonth: List<MonthBar> = emptyList(),
    val daily: List<DailyBar> = emptyList(),
    val netWorthTrend: List<Pair<String, Long>> = emptyList(),
    val merchants: List<MerchantStat> = emptyList(),
    val avgPerDay: Long = 0,
    val biggestDay: Pair<Int, Long>? = null
)

class AnalyticsViewModel(private val repo: KoshRepository) : ViewModel() {

    private val today: LocalDate = TimeUtil.today()
    private val monthStart = today.withDayOfMonth(1).toEpochDay()
    private val monthEnd = today.plusMonths(1).withDayOfMonth(1).minusDays(1).toEpochDay()

    val uiState: StateFlow<AnalyticsUiState> = combine(
        repo.observeTransactions(),
        repo.observeSnapshots(),
        repo.currency
    ) { txs, snaps, currency ->
        val monthTxs = txs.filter { it.epochDay in monthStart..monthEnd }
        val expenses = monthTxs.filter { it.amountPaise < 0 }

        val totalSpend = expenses.sumOf { -it.amountPaise }

        // --- category donut (lump small slices into "Other") ---
        val byCat = expenses.groupBy { it.categoryId }
            .mapValues { (_, list) -> -list.sumOf { it.amountPaise } }
            .toList()
            .sortedByDescending { it.second }
        val catList: List<CategoryAmount> = if (totalSpend > 0) {
            val top = byCat.take(5)
            val rest = byCat.drop(5)
            val rows = top.map { (id, amt) ->
                CategoryAmount(
                    category = Categories.ALL.first { it.id == id },
                    amountPaise = amt,
                    pct = amt.toFloat() / totalSpend * 100f
                )
            }.toMutableList()
            if (rest.isNotEmpty()) {
                val restSum = rest.sumOf { it.second }
                rows += CategoryAmount(
                    category = Category("other", "Other", "📦", "#7A8699"),
                    amountPaise = restSum,
                    pct = restSum.toFloat() / totalSpend * 100f
                )
            }
            rows
        } else emptyList()

        // --- 6-month income vs expense ---
        val six = (5 downTo 0).map { i ->
            val m = today.minusMonths(i.toLong())
            val s = m.withDayOfMonth(1).toEpochDay()
            val e = m.plusMonths(1).withDayOfMonth(1).minusDays(1).toEpochDay()
            val mt = txs.filter { it.epochDay in s..e }
            MonthBar(
                label = m.format(DateTimeFormatter.ofPattern("MMM")),
                income = mt.filter { it.amountPaise > 0 }.sumOf { it.amountPaise }.toFloat(),
                expense = mt.filter { it.amountPaise < 0 }.sumOf { -it.amountPaise }.toFloat()
            )
        }

        // --- daily spending this month ---
        val daysInMonth = today.lengthOfMonth()
        val perDay = (1..daysInMonth).map { d ->
            val day = today.withDayOfMonth(d)
            val spent = txs.filter { it.epochDay == day.toEpochDay() && it.amountPaise < 0 }
                .sumOf { -it.amountPaise }
            DailyBar(label = d.toString(), value = spent.toFloat())
        }
        val biggest = perDay.withIndex().maxByOrNull { it.value.value }?.let {
            if (it.value.value > 0f) it.index + 1 to it.value.value.toLong() else null
        }

        // --- net worth trend ---
        val nwTrend = snaps.takeLast(6).map { snap ->
            val label = runCatching {
                LocalDate.parse(snap.monthKey + "-01")
                    .format(DateTimeFormatter.ofPattern("MMM"))
            }.getOrDefault(snap.monthKey)
            label to snap.valuePaise
        }

        // --- top merchants ---
        val merchants = expenses.groupBy { it.title }
            .mapValues { (_, list) -> -list.sumOf { it.amountPaise } }
            .toList()
            .sortedByDescending { it.second }
            .take(5)
            .map { (name, amt) ->
                MerchantStat(
                    name = name,
                    spentPaise = amt,
                    count = expenses.count { it.title == name },
                    pct = if (totalSpend > 0) amt.toFloat() / totalSpend * 100f else 0f
                )
            }

        AnalyticsUiState(
            currency = currency,
            monthTotalSpend = totalSpend,
            categories = catList,
            sixMonth = six,
            daily = perDay,
            netWorthTrend = nwTrend,
            merchants = merchants,
            avgPerDay = if (today.dayOfMonth > 0) totalSpend / today.dayOfMonth else 0,
            biggestDay = biggest
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AnalyticsUiState())
}
