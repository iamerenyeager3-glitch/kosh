package com.kosh.app.ui.charts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.kosh.app.data.KoshRepository
import com.kosh.app.ui.components.DailyBars
import com.kosh.app.ui.components.DonutChart
import com.kosh.app.ui.components.EmptyState
import com.kosh.app.ui.components.GroupedBarChart
import com.kosh.app.ui.components.KProgress
import com.kosh.app.ui.components.KoshCard
import com.kosh.app.ui.components.TrendChart
import com.kosh.app.ui.koshRepository
import com.kosh.app.ui.theme.Gold
import com.kosh.app.ui.theme.Positive
import com.kosh.app.util.Money

@Composable
fun AnalyticsScreen(navController: NavController) {
    val repo: KoshRepository = koshRepository()
    val vm: AnalyticsViewModel = viewModel { AnalyticsViewModel(repo) }
    val state by vm.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column {
                    Text(
                        text = "Analytics",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Your money, visualised — from data on this device only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (state.monthTotalSpend <= 0 && state.sixMonth.all { it.income == 0f && it.expense == 0f }) {
            item {
                EmptyState(
                    emoji = "📊",
                    title = "Nothing to chart yet",
                    subtitle = "Add a few transactions and these dashboards light up automatically."
                )
            }
        } else {
            item { SummaryStrip(state) }

            item {
                ChartCard(title = "Where it went", subtitle = "Spending by category · this month") {
                    if (state.categories.isEmpty()) {
                        Text(
                            text = "No spending recorded this month.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            DonutChart(
                                segments = state.categories.map { cat ->
                                    parseColor(cat.category.hexColor) to cat.amountPaise.toFloat()
                                },
                                modifier = Modifier.fillMaxWidth().height(190.dp),
                                strokeWidth = 38f
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Spent",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = Money.format(state.monthTotalSpend, state.currency),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        state.categories.forEach { cat ->
                            LegendRow(cat, state.currency)
                        }
                    }
                }
            }

            item {
                ChartCard(title = "Income vs expenses", subtitle = "Last 6 months") {
                    GroupedBarChart(
                        labels = state.sixMonth.map { it.label },
                        valuesA = state.sixMonth.map { it.income },
                        valuesB = state.sixMonth.map { it.expense },
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        colorA = Positive,
                        colorB = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LegendDot(Positive)
                        Spacer(Modifier.width(6.dp))
                        Text("Income", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(16.dp))
                        LegendDot(MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text("Expenses", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                ChartCard(title = "Daily spending", subtitle = "This month, day by day") {
                    DailyBars(
                        values = state.daily.map { it.value },
                        modifier = Modifier.fillMaxWidth().height(130.dp),
                        color = MaterialTheme.colorScheme.primary,
                        highlight = (state.biggestDay?.first ?: -1) - 1
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text("1", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = (state.daily.size / 2).toString(),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = state.daily.size.toString(),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                ChartCard(title = "Top merchants", subtitle = "Where the money went this month") {
                    if (state.merchants.isEmpty()) {
                        Text(
                            text = "No merchants yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        state.merchants.forEachIndexed { i, m ->
                            if (i > 0) Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = m.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = Money.format(m.spentPaise, state.currency),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(Modifier.height(5.dp))
                            KProgress(progress = m.pct / 100f, color = MaterialTheme.colorScheme.primary, height = 6.dp)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "${m.count} transaction${if (m.count == 1) "" else "s"} · ${"%.0f".format(m.pct)}% of spend",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (state.netWorthTrend.size >= 2) {
                item {
                    ChartCard(title = "Net worth trend", subtitle = "Monthly snapshots") {
                        TrendChart(
                            values = state.netWorthTrend.map { it.second.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(150.dp),
                            color = Gold,
                            labels = state.netWorthTrend.map { it.first }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStrip(state: AnalyticsUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatTile(
            label = "Spent",
            value = Money.format(state.monthTotalSpend, state.currency),
            modifier = Modifier.weight(1f)
        )
        StatTile(
            label = "Avg / day",
            value = Money.format(state.avgPerDay, state.currency),
            modifier = Modifier.weight(1f)
        )
        StatTile(
            label = "Biggest day",
            value = state.biggestDay?.let { Money.format(it.second, state.currency) } ?: "—",
            sub = state.biggestDay?.let { "day ${it.first}" } ?: "no spend",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier, sub: String? = null) {
    KoshCard(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (sub != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChartCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    KoshCard {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun LegendRow(cat: CategoryAmount, currency: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendDot(parseColor(cat.category.hexColor))
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${cat.category.emoji} ${cat.category.label}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = Money.format(cat.amountPaise, currency),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${"%.0f".format(cat.pct)}%",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(38.dp)
        )
    }
}

@Composable
private fun LegendDot(color: Color) {
    Box(
        Modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(color)
    )
}

private fun parseColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Color.Gray)
