package com.kosh.app.ui.more

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.kosh.app.BuildConfig
import com.kosh.app.data.Account
import com.kosh.app.data.Categories
import com.kosh.app.data.Frequency
import com.kosh.app.data.KoshRepository
import com.kosh.app.data.RecurringCharge
import com.kosh.app.ui.ANALYTICS_ROUTE
import com.kosh.app.ui.budgets.BudgetsUiState
import com.kosh.app.ui.budgets.BudgetsViewModel
import com.kosh.app.ui.budgets.PlanDialog
import com.kosh.app.ui.components.EmojiBadge
import com.kosh.app.ui.components.EmptyState
import com.kosh.app.ui.components.KoshCard
import com.kosh.app.ui.koshRepository
import com.kosh.app.ui.theme.Accent
import com.kosh.app.ui.theme.Negative
import com.kosh.app.util.Money
import com.kosh.app.util.TimeUtil
import kotlinx.coroutines.launch
import java.time.LocalDate

private val RECURRING_EMOJIS = listOf("🔁", "🎵", "🎬", "📦", "☁️", "🏋️", "📰", "🎮", "🍿", "📱", "💊", "✂️")

@Composable
fun MoreScreen(navController: NavController) {
    val repo: KoshRepository = koshRepository()
    val vm: MoreViewModel = viewModel { MoreViewModel(repo) }
    val state by vm.uiState.collectAsStateWithLifecycle()

    var tab by remember { mutableStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<RecurringCharge?>(null) }
    var showPlan by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp)) {
                Text(
                    text = "More",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(14.dp))
                SegTabs(selected = tab, onSelect = { tab = it })
            }

            when (tab) {
                0 -> SubscriptionsTab(
                    state = state,
                    vm = vm,
                    onEdit = { editing = it },
                    onOpenAnalytics = { navController.navigate(ANALYTICS_ROUTE) }
                )
                1 -> InsightsTab(state = state, onOpenAnalytics = { navController.navigate(ANALYTICS_ROUTE) })
                else -> SettingsTab(
                    state = state,
                    vm = vm,
                    onEditPlan = { showPlan = true }
                )
            }
        }

        if (tab == 0) {
            FloatingActionButton(
                onClick = { showAdd = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(Icons.Filled.Add, contentDescription = "New subscription")
            }
        }
    }

    if (showAdd) {
        RecurringSheet(vm = vm, editing = null, accounts = state.accounts, onClose = { showAdd = false })
    }
    if (editing != null) {
        RecurringSheet(vm = vm, editing = editing, accounts = state.accounts, onClose = { editing = null })
    }
    if (showPlan) {
        PlanDialog(
            vm = BudgetsViewModel(repo),
            state = BudgetsUiState(
                budgets = state.budgets,
                plan = state.plan,
                currency = state.currency,
                monthIncome = state.monthIncome,
                monthExpense = state.monthExpense
            ),
            onClose = { showPlan = false }
        )
    }
}

@Composable
private fun SegTabs(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp)
    ) {
        listOf("Subscriptions", "Insights", "Settings").forEachIndexed { i, label ->
            val isSelected = selected == i
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent
                    )
                    .clickable { onSelect(i) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Subscriptions

@Composable
private fun SubscriptionsTab(
    state: MoreUiState,
    vm: MoreViewModel,
    onEdit: (RecurringCharge) -> Unit,
    onOpenAnalytics: () -> Unit
) {
    val active = state.recurring.filter { it.active }
    val total = active.sumOf { (it.amountPaise * Frequency.monthlyMultiplier(it.frequency)).toLong() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            KoshCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiBadge("🔁", size = 46.dp, background = MaterialTheme.colorScheme.primaryContainer)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Monthly total",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${Money.format(total, state.currency)}/mo",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${Money.format(total * 12, state.currency)}/yr",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            AnalyticsTeaser(onOpenAnalytics)
        }

        if (state.recurring.isEmpty()) {
            item {
                EmptyState(
                    emoji = "🛎️",
                    title = "Nothing on repeat",
                    subtitle = "Add the things that bill you automatically — streaming, gym, cloud storage — and Kosh will total them up."
                )
            }
        } else {
            itemsIndexed(state.recurring) { _, charge ->
                RecurringRow(charge = charge, currency = state.currency, vm = vm, onEdit = { onEdit(charge) })
            }
        }
    }
}

@Composable
private fun AnalyticsTeaser(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Insights,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Analytics dashboard",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Donut, bars, trends — see your money visually.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
            Text(
                text = "Open →",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun RecurringRow(
    charge: RecurringCharge,
    currency: String,
    vm: MoreViewModel?,
    onEdit: () -> Unit
) {
    val monthly = (charge.amountPaise * Frequency.monthlyMultiplier(charge.frequency)).toLong()
    KoshCard(
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.clickable(onClick = onEdit)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(emoji = charge.iconEmoji, size = 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = charge.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(
                        alpha = if (charge.active) 1f else 0.5f
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildString {
                    append(Frequency.label(charge.frequency))
                    append(" · ")
                    append(Categories.label(charge.categoryId))
                    if (charge.autoAdd && charge.nextDueEpochDay != null) {
                        append(" · ⚡ auto-adds ")
                        append(TimeUtil.dayHeader(charge.nextDueEpochDay!!))
                    }
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "${Money.format(monthly, currency)}/mo",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(6.dp))
            if (vm != null) {
                Switch(checked = charge.active, onCheckedChange = { vm.toggleRecurring(charge) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RecurringSheet(
    vm: MoreViewModel,
    editing: RecurringCharge?,
    accounts: List<Account>,
    onClose: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(editing?.title ?: "") }
    var amount by remember { mutableStateOf(if (editing != null) Money.toInput(editing.amountPaise) else "") }
    var frequency by remember { mutableStateOf(editing?.frequency ?: Frequency.MONTHLY) }
    var categoryId by remember { mutableStateOf(editing?.categoryId ?: Categories.SUBSCRIPTIONS) }
    var emoji by remember { mutableStateOf(editing?.iconEmoji ?: "🔁") }
    var active by remember { mutableStateOf(editing?.active ?: true) }
    var autoAdd by remember { mutableStateOf(editing?.autoAdd ?: false) }
    var accountId by remember {
        mutableStateOf(editing?.accountId ?: accounts.firstOrNull()?.id)
    }
    var nextDue by remember {
        mutableStateOf(
            editing?.nextDueEpochDay?.let { TimeUtil.fromEpochDay(it) } ?: TimeUtil.today()
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val canSave = title.isNotBlank() && Money.fromInput(amount) > 0

    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editing == null) "New recurring charge" else "Edit recurring charge",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text("Icon", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RECURRING_EMOJIS.forEach { e ->
                    FilterChip(selected = emoji == e, onClick = { emoji = e }, label = { Text(e) })
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Name") },
                placeholder = { Text("e.g. Spotify Premium") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amount,
                onValueChange = { v -> amount = v.filter { it.isDigit() || it == '.' }.take(12) },
                label = { Text("Amount") },
                prefix = { Text(Money.symbol(vm.currencyNow)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Frequency", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Frequency.ALL.forEach { f ->
                    FilterChip(
                        selected = frequency == f,
                        onClick = { frequency = f },
                        label = { Text(Frequency.label(f)) }
                    )
                }
            }

            Text("Category", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Categories.ALL.filter { !Categories.isIncome(it.id) }.forEach { c ->
                    FilterChip(
                        selected = categoryId == c.id,
                        onClick = { categoryId = c.id },
                        label = { Text("${c.emoji} ${c.label}") }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Active", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        if (active) "Included in totals" else "Paused — not counted",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = active, onCheckedChange = { active = it })
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("⚡ Auto-add when due", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        if (autoAdd) "Kosh posts this charge to your transactions automatically"
                        else "Only track it — Kosh won't create transactions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = autoAdd, onCheckedChange = { autoAdd = it })
            }

            if (autoAdd) {
                Text(
                    text = "Post to account",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (accounts.isEmpty()) {
                    Text(
                        text = "No accounts yet — add one under Net Worth, or leave unassigned.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = accountId == null,
                            onClick = { accountId = null },
                            label = { Text("No account") }
                        )
                        accounts.forEach { acc ->
                            FilterChip(
                                selected = accountId == acc.id,
                                onClick = { accountId = acc.id },
                                label = { Text("${acc.iconEmoji} ${acc.name}") }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable { showDatePicker = true }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Next charge: ${TimeUtil.fullDate(TimeUtil.epochDay(nextDue))}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Button(
                onClick = {
                    vm.saveRecurring(
                        id = editing?.id ?: 0L,
                        title = title,
                        amountPaise = Money.fromInput(amount),
                        frequency = frequency,
                        categoryId = categoryId,
                        emoji = emoji,
                        active = active,
                        autoAdd = autoAdd,
                        accountId = accountId,
                        nextDueEpochDay = if (autoAdd) TimeUtil.epochDay(nextDue) else null
                    )
                    onClose()
                },
                enabled = canSave,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }

            if (editing != null) {
                OutlinedButton(
                    onClick = {
                        vm.deleteRecurring(editing)
                        onClose()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Remove")
                }
            }
        }
    }

    if (showDatePicker) {
        val dpState = rememberDatePickerState(
            initialSelectedDateMillis = TimeUtil.toMillisUtc(nextDue)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { nextDue = TimeUtil.fromMillisUtc(it) }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = dpState)
        }
    }
}

// ------------------------------------------------------------------ Insights

@Composable
private fun InsightsTab(state: MoreUiState, onOpenAnalytics: () -> Unit) {
    val insights = remember(state) {
        Insights.generate(
            txs = state.transactions,
            recurring = state.recurring,
            accounts = state.accounts,
            budgets = state.budgets,
            plan = state.plan,
            netWorth = state.netWorth,
            monthIncome = state.monthIncome,
            monthExpense = state.monthExpense,
            monthStart = TimeUtil.today().withDayOfMonth(1).toEpochDay(),
            monthEnd = TimeUtil.today().plusMonths(1).withDayOfMonth(1).minusDays(1).toEpochDay(),
            currency = state.currency
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AnalyticsTeaser(onOpenAnalytics)
        }
        item {
            Text(
                text = "Small findings, quietly compounding.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (insights.isEmpty()) {
            item {
                EmptyState(
                    emoji = "🔭",
                    title = "Nothing to report yet",
                    subtitle = "Add a few transactions and subscriptions — insights appear automatically from your own data."
                )
            }
        } else {
            itemsIndexed(insights) { _, insight ->
                KoshCard {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(insight.emoji, fontSize = 26.sp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = insight.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = insight.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            item {
                Text(
                    text = "Kosh is not financial advice — just friendly math on your own numbers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                )
            }
        }
    }
}

// ------------------------------------------------------------------ Settings

@Composable
private fun SettingsTab(
    state: MoreUiState,
    vm: MoreViewModel,
    onEditPlan: () -> Unit
) {
    val context = LocalContext.current
    val repo = koshRepository()
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var name by remember(state.userName) { mutableStateOf(state.userName) }
    var showErase by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<String?>(null) }
    var showRestored by remember { mutableStateOf(false) }
    var showRestoreFailed by remember { mutableStateOf(false) }
    val themeMode by repo.themeMode.collectAsStateWithLifecycle()
    val accentKey by repo.accent.collectAsStateWithLifecycle()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = vm.exportBackup()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.bufferedWriter(Charsets.UTF_8).use { it.write(json) }
                    }
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        pendingRestore = input.bufferedReader(Charsets.UTF_8).readText()
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            KoshCard {
                Text(
                    text = "Profile",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { vm.setName(name) },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save")
                }
            }
        }

        item {
            KoshCard {
                Text(
                    text = "Currency",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Used everywhere in Kosh.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("INR", "USD", "EUR", "GBP").forEach { code ->
                        FilterChip(
                            selected = state.currency == code,
                            onClick = { vm.setCurrency(code) },
                            label = { Text("${Money.symbol(code)} $code") }
                        )
                    }
                }
            }
        }

        item {
            KoshCard {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Theme",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("system" to "Auto", "light" to "Light", "dark" to "Dark").forEach { (key, label) ->
                        FilterChip(
                            selected = themeMode == key,
                            onClick = { scope.launch { repo.setThemeMode(key) } },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Accent colour",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Accent.entries.forEach { accent ->
                        FilterChip(
                            selected = accentKey == accent.key,
                            onClick = { scope.launch { repo.setAccent(accent.key) } },
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(accent.dot)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(accent.displayName)
                                }
                            }
                        )
                    }
                }
            }
        }

        item {
            KoshCard {
                Text(
                    text = "Monthly plan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Income ${Money.format(state.plan?.incomeTargetPaise ?: 0, state.currency)} · " +
                        "Expenses ${Money.format(state.plan?.expenseTargetPaise ?: 0, state.currency)} · " +
                        "Savings ${Money.format(state.plan?.savingsTargetPaise ?: 0, state.currency)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = onEditPlan) { Text("Edit targets") }
            }
        }

        item {
            KoshCard {
                Text(
                    text = "Backup & restore",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Your data never leaves this device — but you can back it up to a file, or move it to a new phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        exportLauncher.launch(
                            "kosh-backup-${java.time.LocalDate.now()}.json"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Back up everything (JSON)")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Upload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Restore from backup")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { exportLauncher.launch("kosh-transactions.csv") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Export transactions (CSV)")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showErase = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Negative
                    )
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Erase everything")
                }
            }
        }

        item {
            AboutCard(uriHandler)
        }
    }

    if (showErase) {
        AlertDialog(
            onDismissRequest = { showErase = false },
            title = { Text("Erase everything?") },
            text = { Text("This permanently deletes all accounts, transactions, budgets and subscriptions from this device. There is no undo.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.eraseAll()
                    showErase = false
                }) { Text("Erase", color = Negative) }
            },
            dismissButton = {
                TextButton(onClick = { showErase = false }) { Text("Cancel") }
            }
        )
    }

    if (pendingRestore != null) {
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("Restore this backup?") },
            text = { Text("This replaces all current data on this device with the contents of the backup file. Current data will be lost.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching {
                            vm.importBackup(pendingRestore!!)
                        }.onSuccess {
                            showRestored = true
                        }.onFailure {
                            showRestoreFailed = true
                        }
                    }
                    pendingRestore = null
                }) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text("Cancel") }
            }
        )
    }

    if (showRestored) {
        AlertDialog(
            onDismissRequest = { showRestored = false },
            title = { Text("Backup restored ✅") },
            text = { Text("All your data has been restored on this device.") },
            confirmButton = {
                TextButton(onClick = { showRestored = false }) { Text("Done") }
            }
        )
    }

    if (showRestoreFailed) {
        AlertDialog(
            onDismissRequest = { showRestoreFailed = false },
            title = { Text("Couldn't restore") },
            text = { Text("That file doesn't look like a Kosh backup. Nothing was changed.") },
            confirmButton = {
                TextButton(onClick = { showRestoreFailed = false }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun AboutCard(uriHandler: androidx.compose.ui.platform.UriHandler) {
    KoshCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge("💚", size = 52.dp, background = MaterialTheme.colorScheme.primaryContainer)
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = "Kosh",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Your money, one calm place.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(12.dp))

        AboutLine("Version", BuildConfig.VERSION_NAME)
        AboutLine("Privacy", "Local-first · no account · no cloud")
        AboutLine("Data", "100% on this device · never sold")

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(12.dp))

        Text(
            text = "Built & maintained by iamerenyeager3-glitch",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { uriHandler.openUri("https://github.com/iamerenyeager3-glitch") }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Link,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "github.com/iamerenyeager3-glitch",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable { uriHandler.openUri("https://github.com/iamerenyeager3-glitch/kosh") }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Filled.Link,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Open-source project · github.com/iamerenyeager3-glitch/kosh",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "© 2026 iamerenyeager3-glitch · Kosh is not financial advice.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AboutLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(76.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
