package com.kosh.app.ui.budgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kosh.app.data.Budget
import com.kosh.app.data.KoshRepository
import com.kosh.app.ui.components.ColSpacer
import com.kosh.app.ui.components.EmojiBadge
import com.kosh.app.ui.components.EmptyState
import com.kosh.app.ui.components.KProgress
import com.kosh.app.ui.components.KoshCard
import com.kosh.app.ui.components.RowSpacer
import com.kosh.app.ui.components.SectionHeader
import com.kosh.app.ui.koshRepository
import com.kosh.app.ui.theme.Gold
import com.kosh.app.ui.theme.Negative
import com.kosh.app.ui.theme.Positive
import com.kosh.app.util.Money

private val POT_EMOJIS = listOf(
    "🎯", "💍", "✈️", "🏠", "🎓", "🚗", "💻", "🏖️",
    "👶", "🐕", "🎁", "🛡️", "📈", "🌍", "🎸", "🏋️"
)

@Composable
fun BudgetsScreen() {
    val repo: KoshRepository = koshRepository()
    val vm: BudgetsViewModel = viewModel { BudgetsViewModel(repo) }
    val state by vm.uiState.collectAsStateWithLifecycle()

    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Budget?>(null) }
    var showPlan by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Pots & plan",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Save toward what matters, and keep the month in check.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                MonthlyPlanSummary(
                    state = state,
                    onEdit = { showPlan = true }
                )
            }

            item {
                SectionHeader(title = "Savings pots", actionLabel = null)
            }
            if (state.budgets.isEmpty()) {
                item {
                    EmptyState(
                        emoji = "🌱",
                        title = "No pots yet",
                        subtitle = "A pot is a savings goal — a trip, a wedding, an emergency fund. Tap + to start one."
                    )
                }
            } else {
                itemsIndexed(state.budgets) { _, budget ->
                    PotCard(
                        budget = budget,
                        linked = state.linkedByBudget[budget.id] ?: 0L,
                        currency = state.currency,
                        onClick = { editing = budget }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showAdd = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ) {
            Icon(Icons.Filled.Add, contentDescription = "New pot")
        }
    }

    if (showAdd) {
        PotSheet(vm = vm, editing = null, linked = 0L, onClose = { showAdd = false })
    }
    editing?.let { edit ->
        PotSheet(
            vm = vm,
            editing = edit,
            linked = state.linkedByBudget[edit.id] ?: 0L,
            onClose = { editing = null }
        )
    }
    if (showPlan) {
        PlanDialog(vm = vm, state = state, onClose = { showPlan = false })
    }
}

@Composable
private fun MonthlyPlanSummary(state: BudgetsUiState, onEdit: () -> Unit) {
    val plan = state.plan
    KoshCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Monthly plan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Income, expense and savings targets",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onEdit) { Text("Edit") }
        }
        ColSpacer(8.dp)
        PlanMiniRow("Income", state.monthIncome, plan?.incomeTargetPaise ?: 0, state.currency, Positive)
        ColSpacer(12.dp)
        PlanMiniRow("Expenses", state.monthExpense, plan?.expenseTargetPaise ?: 0, state.currency, MaterialTheme.colorScheme.primary, Negative)
        ColSpacer(12.dp)
        PlanMiniRow("Savings", state.monthIncome - state.monthExpense, plan?.savingsTargetPaise ?: 0, state.currency, Gold)
    }
}

@Composable
private fun PlanMiniRow(
    label: String,
    actual: Long,
    target: Long,
    currency: String,
    color: Color,
    overColor: Color? = null
) {
    val over = target > 0 && actual > target
    val barColor = if (over && overColor != null) overColor else color
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(76.dp)
        )
        Column(Modifier.weight(1f)) {
            KProgress(if (target > 0) actual.toFloat() / target else 0f, color = barColor, height = 6.dp)
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${Money.format(actual, currency)} / ${Money.format(target, currency)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PotCard(budget: Budget, linked: Long, currency: String, onClick: () -> Unit) {
    val total = budget.savedPaise + linked
    val progress = if (budget.targetPaise > 0) total.toFloat() / budget.targetPaise else 0f
    KoshCard(
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(emoji = budget.iconEmoji, size = 46.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = budget.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(7.dp))
                KProgress(progress = progress, color = MaterialTheme.colorScheme.primary, height = 7.dp)
                Spacer(Modifier.height(5.dp))
                Text(
                    text = buildString {
                        append(Money.format(budget.savedPaise, currency))
                        append(" saved")
                        if (linked > 0) append(" · ${Money.format(linked, currency)} linked")
                        append(" of ")
                        append(Money.format(budget.targetPaise, currency))
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = "${(progress * 100).toInt().coerceIn(0, 999)}%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (progress >= 1f) Positive else MaterialTheme.colorScheme.primary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PotSheet(vm: BudgetsViewModel, editing: Budget?, linked: Long, onClose: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var emoji by remember { mutableStateOf(editing?.iconEmoji ?: "🎯") }
    var target by remember { mutableStateOf(if (editing != null) Money.toInput(editing.targetPaise) else "") }
    var saved by remember { mutableStateOf(if (editing != null) Money.toInput(editing.savedPaise) else "0") }

    val canSave = name.isNotBlank() && Money.fromInput(target) > 0

    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editing == null) "New pot" else "Edit pot",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text("Pick an icon", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                POT_EMOJIS.forEach { e ->
                    FilterChip(
                        selected = emoji == e,
                        onClick = { emoji = e },
                        label = { Text(e) }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Pot name") },
                placeholder = { Text("e.g. Trip to Italy") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = target,
                    onValueChange = { v -> target = v.filter { it.isDigit() || it == '.' }.take(12) },
                    label = { Text("Target") },
                    prefix = { Text(Money.symbol(vm.currencyNow)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = saved,
                    onValueChange = { v -> saved = v.filter { it.isDigit() || it == '.' }.take(12) },
                    label = { Text("Saved") },
                    prefix = { Text(Money.symbol(vm.currencyNow)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (editing != null && linked > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🔗 ${Money.format(linked, vm.currencyNow)} already counts toward this pot from linked transactions. Link more when adding a transaction.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Button(
                onClick = {
                    vm.saveBudget(
                        id = editing?.id ?: 0L,
                        name = name,
                        emoji = emoji,
                        targetPaise = Money.fromInput(target),
                        savedPaise = Money.fromInput(saved)
                    )
                    onClose()
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Save pot", fontWeight = FontWeight.SemiBold)
            }

            if (editing != null) {
                OutlinedButton(
                    onClick = {
                        vm.deleteBudget(editing)
                        onClose()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Delete pot")
                }
            }
        }
    }
}

@Composable
fun PlanDialog(vm: BudgetsViewModel, state: BudgetsUiState, onClose: () -> Unit) {
    val plan = state.plan
    var income by remember { mutableStateOf(if (plan != null) Money.toInput(plan.incomeTargetPaise) else "") }
    var expense by remember { mutableStateOf(if (plan != null) Money.toInput(plan.expenseTargetPaise) else "") }
    var savings by remember { mutableStateOf(if (plan != null) Money.toInput(plan.savingsTargetPaise) else "") }
    val currency = state.currency

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Monthly targets") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = income,
                    onValueChange = { income = it },
                    label = { Text("Income target") },
                    prefix = { Text(Money.symbol(currency)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = expense,
                    onValueChange = { expense = it },
                    label = { Text("Expense target") },
                    prefix = { Text(Money.symbol(currency)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = savings,
                    onValueChange = { savings = it },
                    label = { Text("Savings target") },
                    prefix = { Text(Money.symbol(currency)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                vm.savePlan(Money.fromInput(income), Money.fromInput(expense), Money.fromInput(savings))
                onClose()
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text("Cancel") }
        }
    )
}
