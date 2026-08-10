package com.kosh.app.ui.home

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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.kosh.app.data.Budget
import com.kosh.app.data.Frequency
import com.kosh.app.data.KoshRepository
import com.kosh.app.data.RecurringCharge
import com.kosh.app.ui.ANALYTICS_ROUTE
import com.kosh.app.ui.Dest
import com.kosh.app.ui.components.AmbientGlow
import com.kosh.app.ui.components.AnimatedMoney
import com.kosh.app.ui.components.EmojiBadge
import com.kosh.app.ui.components.ScaleIn
import com.kosh.app.ui.components.EmptyState
import com.kosh.app.ui.components.KProgress
import com.kosh.app.ui.components.SectionHeader
import com.kosh.app.ui.components.Sparkline
import com.kosh.app.ui.components.TransactionRow
import com.kosh.app.ui.koshRepository
import com.kosh.app.ui.theme.Gold
import com.kosh.app.ui.theme.Negative
import com.kosh.app.ui.theme.Positive
import com.kosh.app.util.Money
import kotlin.math.abs

@Composable
fun HomeScreen(navController: NavController) {
    val repo: KoshRepository = koshRepository()
    val vm: HomeViewModel = viewModel { HomeViewModel(repo) }
    val state by vm.uiState.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {
        AmbientGlow()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { GreetingHeader(state) }

            item { NetWorthCard(state) }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ScaleIn(delayMs = 60, modifier = Modifier.weight(1f)) {
                        GlanceTile(
                            label = "Spent",
                            value = Money.compact(state.monthExpense, state.currency)
                        )
                    }
                    ScaleIn(delayMs = 120, modifier = Modifier.weight(1f)) {
                        GlanceTile(
                            label = "Saved",
                            value = Money.compact(
                                (state.monthIncome - state.monthExpense).coerceAtLeast(0),
                                state.currency
                            )
                        )
                    }
                    ScaleIn(delayMs = 180, modifier = Modifier.weight(1f)) {
                        GlanceTile(
                            label = "Rate",
                            value = if (state.monthIncome > 0) {
                                "${(((state.monthIncome - state.monthExpense).toDouble() / state.monthIncome) * 100).toInt().coerceIn(-99, 99)}%"
                            } else "—"
                        )
                    }
                }
            }

            item { AskCard { navController.navigate(Dest.Ask.route) } }

            if (state.plan.hasAnyTarget()) {
                item { MonthlyPlanCard(state) }
            }

            item {
                SectionHeader(title = "Pots", actionLabel = "View all") {
                    navController.navigate(Dest.Budgets.route)
                }
            }
            if (state.budgets.isEmpty()) {
                item {
                    EmptyState("🌱", "No pots yet", "Start a savings goal in Pots.")
                }
            } else {
                itemsIndexed(state.budgets.take(3)) { _, budget ->
                    PotRow(
                        budget = budget,
                        linked = state.linkedByBudget[budget.id] ?: 0L,
                        currency = state.currency
                    )
                }
            }

            item {
                SectionHeader(title = "Recent", actionLabel = "See all") {
                    navController.navigate(Dest.Transactions.route)
                }
            }
            if (state.recent.isEmpty()) {
                item {
                    EmptyState("🧾", "Nothing here yet", "Add your first transaction.")
                }
            } else {
                itemsIndexed(state.recent) { _, tx ->
                    TransactionRow(tx = tx, currency = state.currency)
                }
            }

            if (state.recurring.isNotEmpty()) {
                item {
                    SectionHeader(title = "On repeat", actionLabel = "Manage") {
                        navController.navigate(Dest.More.route)
                    }
                }
                itemsIndexed(state.recurring) { _, charge ->
                    RecurringRow(charge, state.currency)
                }
            }

            item {
                Text(
                    text = "🔒 100% on-device · no account · no data sales",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                )
            }
        }

        ExtendedFloatingActionButton(
            onClick = { navController.navigate(Dest.Ask.route) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            shape = RoundedCornerShape(22.dp)
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Ask", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun GlanceTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Column(Modifier.padding(vertical = 14.dp, horizontal = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GreetingHeader(state: HomeUiState) {
    val dateLine = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMM"))
    Column {
        Text(
            text = if (state.userName.isBlank()) state.greeting else "${state.greeting}, ${state.userName}",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = dateLine,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NetWorthCard(state: HomeUiState) {
    val delta = state.netWorthPaise - state.prevMonthPaise
    val pct = if (state.prevMonthPaise > 0) delta.toDouble() / state.prevMonthPaise * 100.0 else null
    val up = delta >= 0

    ScaleIn {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = Color.Transparent,
            shadowElevation = 4.dp
        ) {
        val heroFrom = MaterialTheme.colorScheme.primary
        val heroTo = lerp(heroFrom, Color.Black, 0.3f)
        Box(
            Modifier
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(heroFrom, heroTo)))
                .padding(20.dp)
        ) {
            Column {
                Text(
                    text = "NET WORTH",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.6.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )
                Spacer(Modifier.height(6.dp))
                AnimatedMoney(
                    paise = state.netWorthPaise,
                    currency = state.currency,
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = if (up) "▲ ${Money.compact(abs(delta), state.currency)}"
                            else "▼ ${Money.compact(abs(delta), state.currency)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (pct != null) {
                            val sign = if (up) "+" else ""
                            "$sign${"%.1f".format(abs(pct))}% this month"
                        } else {
                            "this month"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                if (state.trend.size >= 2) {
                    Spacer(Modifier.height(14.dp))
                    Sparkline(
                        values = state.trend,
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun AskCard(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.padding(10.dp).size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Ask Kosh",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Questions → instant answers",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                )
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
private fun MonthlyPlanCard(state: HomeUiState) {
    val plan = state.plan ?: return
    Column {
        SectionHeader(title = "Monthly plan")
        Spacer(Modifier.height(10.dp))
        PlanRow("Income", state.monthIncome, plan.incomeTargetPaise, state.currency, Positive)
        Spacer(Modifier.height(12.dp))
        PlanRow("Expenses", state.monthExpense, plan.expenseTargetPaise, state.currency, MaterialTheme.colorScheme.primary, Negative)
        Spacer(Modifier.height(12.dp))
        PlanRow("Savings", state.monthIncome - state.monthExpense, plan.savingsTargetPaise, state.currency, Gold)
    }
}

@Composable
private fun PlanRow(
    label: String,
    actual: Long,
    target: Long,
    currency: String,
    color: Color,
    overTargetColor: Color? = null
) {
    val over = target > 0 && actual > target
    val barColor = if (over && overTargetColor != null) overTargetColor else color
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(80.dp)
        )
        Column(Modifier.weight(1f)) {
            KProgress(
                progress = if (target > 0) actual.toFloat() / target else 0f,
                color = barColor,
                height = 6.dp
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${Money.format(actual, currency)} / ${Money.format(target, currency)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = if (target > 0) "${((actual.toFloat() / target) * 100).toInt().coerceAtLeast(0)}%" else "—",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = barColor
        )
    }
}

@Composable
private fun PotRow(budget: Budget, linked: Long, currency: String) {
    val total = budget.savedPaise + linked
    val progress = if (budget.targetPaise > 0) total.toFloat() / budget.targetPaise else 0f
    Row(verticalAlignment = Alignment.CenterVertically) {
        EmojiBadge(emoji = budget.iconEmoji, size = 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = budget.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(5.dp))
            KProgress(progress = progress, color = MaterialTheme.colorScheme.primary, height = 5.dp)
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${Money.format(budget.savedPaise, currency)} · ${Money.format(budget.targetPaise, currency)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = "${(progress * 100).toInt().coerceIn(0, 999)}%",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun RecurringRow(charge: RecurringCharge, currency: String) {
    val monthly = (charge.amountPaise * Frequency.monthlyMultiplier(charge.frequency)).toLong()
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EmojiBadge(emoji = charge.iconEmoji, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = charge.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        Text(
            text = "${Money.format(monthly, currency)}/mo",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun com.kosh.app.data.MonthlyPlan?.hasAnyTarget(): Boolean =
    this != null && (incomeTargetPaise > 0 || expenseTargetPaise > 0 || savingsTargetPaise > 0)
