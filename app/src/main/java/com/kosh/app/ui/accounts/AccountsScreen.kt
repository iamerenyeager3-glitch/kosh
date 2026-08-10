package com.kosh.app.ui.accounts

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kosh.app.data.Account
import com.kosh.app.data.AccountType
import com.kosh.app.data.KoshRepository
import com.kosh.app.ui.components.EmojiBadge
import com.kosh.app.ui.components.AnimatedMoney
import com.kosh.app.ui.components.EmptyState
import com.kosh.app.ui.components.ScaleIn
import com.kosh.app.ui.components.KoshCard
import com.kosh.app.ui.components.TrendChart
import com.kosh.app.ui.koshRepository
import com.kosh.app.ui.theme.Negative
import com.kosh.app.util.Money
import com.kosh.app.util.TimeUtil
import kotlin.math.abs

@Composable
fun AccountsScreen() {
    val repo: KoshRepository = koshRepository()
    val vm: AccountsViewModel = viewModel { AccountsViewModel(repo) }
    val state by vm.uiState.collectAsStateWithLifecycle()

    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Account?>(null) }

    val assets = state.accounts.filter { it.type in AccountType.ASSETS && it.includeInNetWorth }
    val liabilities = state.accounts.filter { it.type !in AccountType.ASSETS && it.includeInNetWorth }
    val excluded = state.accounts.filter { !it.includeInNetWorth }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Net worth",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item { NetWorthHero(state) }

            if (state.accounts.isEmpty()) {
                item {
                    EmptyState(
                        emoji = "🏦",
                        title = "No accounts yet",
                        subtitle = "Add accounts to see your net worth."
                    )
                }
            } else {
                if (assets.isNotEmpty()) {
                    item { GroupHeader("Assets", assets.sumOf { it.balancePaise }, state.currency, false) }
                    items(assets, key = { it.id }) { acc ->
                        AccountRow(acc, state.currency, onClick = { editing = acc })
                    }
                }
                if (liabilities.isNotEmpty()) {
                    item { GroupHeader("Liabilities", liabilities.sumOf { it.balancePaise }, state.currency, true) }
                    items(liabilities, key = { it.id }) { acc ->
                        AccountRow(acc, state.currency, onClick = { editing = acc })
                    }
                }
                if (excluded.isNotEmpty()) {
                    item {
                        Text(
                            text = "Hidden from net worth",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(excluded, key = { it.id }) { acc ->
                        AccountRow(acc, state.currency, dimmed = true, onClick = { editing = acc })
                    }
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
            Icon(Icons.Filled.Add, contentDescription = "Add account")
        }
    }

    if (showAdd) {
        AccountSheet(vm = vm, editing = null, onClose = { showAdd = false })
    }
    if (editing != null) {
        AccountSheet(vm = vm, editing = editing, onClose = { editing = null })
    }
}

@Composable
private fun NetWorthHero(state: AccountsUiState) {
    val delta = state.netWorth - state.prevMonthPaise
    val up = delta >= 0
    val chartValues = state.snapshots.takeLast(6).map { it.valuePaise.toFloat() }
    val labels = state.snapshots.takeLast(6).map { s ->
        runCatching {
            java.time.LocalDate.parse(s.monthKey + "-01")
                .format(java.time.format.DateTimeFormatter.ofPattern("MMM"))
        }.getOrDefault(s.monthKey)
    }

    ScaleIn {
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
                    text = "TOTAL",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.4.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )
                AnimatedMoney(
                    paise = state.netWorth,
                    currency = state.currency,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (state.prevMonthPaise > 0) {
                        val pct = delta.toDouble() / state.prevMonthPaise * 100.0
                        val sign = if (up) "+" else ""
                        "${if (up) "▲" else "▼"} ${sign}${Money.compact(abs(delta), state.currency)} · ${sign}${"%.1f".format(abs(pct))}%"
                    } else {
                        "${if (up) "▲" else "▼"} ${Money.compact(abs(delta), state.currency)} this month"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (up) Color.White else Color(0xFFFFD2A8)
                )
                if (chartValues.size >= 2) {
                    Spacer(Modifier.height(18.dp))
                    TrendChart(
                        values = chartValues,
                        modifier = Modifier.fillMaxWidth().height(110.dp),
                        color = Color.White.copy(alpha = 0.9f),
                        labels = labels
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun GroupHeader(label: String, total: Long, currency: String, isLiability: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = Money.formatSigned(if (isLiability) -total else total, currency),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (isLiability) Negative else MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun AccountRow(account: Account, currency: String, dimmed: Boolean = false, onClick: () -> Unit) {
    val isLiability = account.type !in AccountType.ASSETS
    val alpha = if (dimmed) 0.5f else 1f
    KoshCard(
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (dimmed) Modifier else Modifier.clickable(onClick = onClick))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(emoji = account.iconEmoji, size = 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = account.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = AccountType.label(account.type) + if (dimmed) " · hidden" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (isLiability) "-${Money.format(account.balancePaise, currency)}"
                else Money.format(account.balancePaise, currency),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = if (isLiability) Negative else MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AccountSheet(vm: AccountsViewModel, editing: Account?, onClose: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(editing?.name ?: "") }
    var type by remember { mutableStateOf(editing?.type ?: AccountType.CHECKING) }
    var balance by remember { mutableStateOf(if (editing != null) Money.toInput(editing.balancePaise) else "") }
    var include by remember { mutableStateOf(editing?.includeInNetWorth ?: true) }

    val canSave = name.isNotBlank()

    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editing == null) "New account" else "Edit account",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text("Type", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountType.ALL.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text("${AccountType.emoji(t)} ${AccountType.label(t)}") }
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Account name") },
                placeholder = { Text("e.g. HDFC Savings") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = balance,
                    onValueChange = { v -> balance = v.filter { it.isDigit() || it == '.' }.take(14) },
                    label = { Text("Balance") },
                    prefix = { Text(Money.symbol(vm.currencyNow)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Include in net worth",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (include) "Counted in your total" else "Hidden from your total",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = include, onCheckedChange = { include = it })
            }

            Button(
                onClick = {
                    vm.saveAccount(
                        id = editing?.id ?: 0L,
                        name = name,
                        type = type,
                        balancePaise = Money.fromInput(balance),
                        include = include,
                        emoji = AccountType.emoji(type)
                    )
                    onClose()
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Save account", fontWeight = FontWeight.SemiBold)
            }

            if (editing != null) {
                OutlinedButton(
                    onClick = {
                        vm.deleteAccount(editing)
                        onClose()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Delete account")
                }
            }
        }
    }
}
