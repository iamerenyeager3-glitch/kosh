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
import com.kosh.app.ui.components.ColSpacer
import com.kosh.app.ui.components.EmojiBadge
import com.kosh.app.ui.components.EmptyState
import com.kosh.app.ui.components.KProgress
import com.kosh.app.ui.components.RowSpacer
import com.kosh.app.ui.components.SectionHeader
import com.kosh.app.ui.components.Sparkline
import com.kosh.app.ui.components.TransactionRow
import com.kosh.app.ui.theme.Gold
import com.kosh.app.ui.theme.Negative
import com.kosh.app.ui.theme.Positive
import com.kosh.app.ui.koshRepository
import com.kosh.app.util.Money
import com.kosh.app.util.TimeUtil
import kotlin.math.abs

@Composable
fun HomeScreen(navController: NavController) {
    val repo: KoshRepository = koshRepository()
    val vm: HomeViewModel = viewModel { HomeViewModel(repo) }
    val state by vm.uiState.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item { GreetingHeader(state) }

            item { NetWorthCard(state) }

            item { AskCard { navController.navigate(Dest.Ask.route) } }

            item { AnalyticsCard { navController.navigate(ANALYTICS_ROUTE) } }

            if (state.plan.hasAnyTarget()) {
                item { MonthlyPlanCard(state) }
            } else {
                item { PlanCta { navController.navigate(Dest.Budgets.route) } }
            }

            item {
                SectionHeader(title = "Savings pots", actionLabel = "View all") {
                    navController.navigate(Dest.Budgets.route)
                }
            }
            if (state.budgets.isEmpty()) {
                item {
                    EmptyState(
                        emoji = "🌱",
                        title = "No pots yet",
                        subtitle = "Create a pot for your next goal — a trip, a wedding, an emergency fund."
                    )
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
                SectionHeader(title = "Recent activity", actionLabel = "See all") {
                    navController.navigate(Dest.Transactions.route)
                }
            }
            if (state.recent.isEmpty()) {
                item {
                    EmptyState(
                        emoji = "🧾",
                        title = "Nothing here yet",
                        subtitle = "Add your first transaction and Kosh will start spotting patterns."
                    )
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
                    text = "🔒 Kosh stores everything on this device. No account, no cloud, no data sales.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                )
            }
        }

        ExtendedFloatingActionButton(
            onClick = { navController.navigate(Dest.Ask.route) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ) {
            Icon(Icons.Filled.ChatBubble, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Ask Kosh", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun GreetingHeader(state: HomeUiState) {
    val dateLine = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM"))
    Column {
        Text(
            text = if (state.userName.isBlank()) state.greeting else "${state.greeting}, ${state.userName}",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = dateLine,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NetWorthCard(state: HomeUiState) {
    val delta = state.netWorthPaise - state.prevMonthPaise
    val pct = if (state.prevMonthPaise > 0) delta.toDouble() / state.prevMonthPaise * 100.0 else null
    val up = delta >= 0

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        shadowElevation = 3.dp
    ) {
        val heroFrom = MaterialTheme.colorScheme.primary
        val heroTo = androidx.compose.ui.graphics.lerp(heroFrom, Color.Black, 0.28f)
        Box(
            Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(heroFrom, heroTo)))
                .padding(20.dp)
        ) {
            Column {
                Text(
                    text = "NET WORTH",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.4.sp,
                    color = Color.White.copy(alpha = 0.72f)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = Money.format(state.netWorthPaise, state.currency),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = if (up) "▲ +${Money.compact(abs(delta), state.currency)}"
                            else "▼ -${Money.compact(abs(delta), state.currency)}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (up) Color.White else Color(0xFFFFD2A8),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (pct != null) {
                            val sign = if (up) "+" else ""
                            "$sign${"%.1f".format(abs(pct))}% vs last month"
                        } else {
                            "vs last month"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                if (state.trend.size >= 2) {
                    Spacer(Modifier.height(16.dp))
                    Sparkline(
                        values = state.trend,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        color = Color.White.copy(alpha = 0.85f)
                    )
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
        shape = RoundedCornerShape(20.dp),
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
                    text = "Ask your money anything — spend, budgets, subscriptions…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun AnalyticsCard(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("📊", fontSize = 22.sp, modifier = Modifier.padding(9.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Analytics",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Charts & dashboards — where it goes, what it does.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MonthlyPlanCard(state: HomeUiState) {
    val plan = state.plan ?: return
    androidx.compose.foundation.layout.Column {
        SectionHeader(title = "Monthly plan")
        Spacer(Modifier.height(10.dp))
        PlanRow(
            label = "Income",
            actual = state.monthIncome,
            target = plan.incomeTargetPaise,
            currency = state.currency,
            color = Positive
        )
        Spacer(Modifier.height(14.dp))
        PlanRow(
            label = "Expenses",
            actual = state.monthExpense,
            target = plan.expenseTargetPaise,
            currency = state.currency,
            color = MaterialTheme.colorScheme.primary,
            overTargetColor = Negative
        )
        Spacer(Modifier.height(14.dp))
        PlanRow(
            label = "Savings",
            actual = state.monthIncome - state.monthExpense,
            target = plan.savingsTargetPaise,
            currency = state.currency,
            color = Gold
        )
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
            modifier = Modifier.width(84.dp)
        )
        Column(Modifier.weight(1f)) {
            KProgress(
                progress = if (target > 0) actual.toFloat() / target else 0f,
                color = barColor,
                height = 7.dp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${Money.format(actual, currency)} / ${Money.format(target, currency)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = if (target > 0) "${((actual.toFloat() / target) * 100).toInt().coerceAtLeast(0)}%" else "—",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = barColor
        )
    }
}

@Composable
private fun PlanCta(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("📅", fontSize = 26.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Set a monthly plan",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Give yourself income, expense and savings targets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PotRow(budget: Budget, linked: Long, currency: String) {
    val total = budget.savedPaise + linked
    val progress = if (budget.targetPaise > 0) total.toFloat() / budget.targetPaise else 0f
    Row(verticalAlignment = Alignment.CenterVertically) {
        EmojiBadge(emoji = budget.iconEmoji, size = 44.dp)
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
            Spacer(Modifier.height(6.dp))
            KProgress(progress = progress, color = MaterialTheme.colorScheme.primary, height = 6.dp)
            Spacer(Modifier.height(4.dp))
            Text(
                text = buildString {
                    append(Money.format(budget.savedPaise, currency))
                    append(" saved")
                    if (linked > 0) append(" · ${Money.format(linked, currency)} linked")
                    append(" / ")
                    append(Money.format(budget.targetPaise, currency))
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(12.dp))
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EmojiBadge(emoji = charge.iconEmoji, size = 42.dp)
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
            Text(
                text = Frequency.label(charge.frequency),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = "${Money.format(monthly, currency)}/mo",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun com.kosh.app.data.MonthlyPlan?.hasAnyTarget(): Boolean =
    this != null && (incomeTargetPaise > 0 || expenseTargetPaise > 0 || savingsTargetPaise > 0)
