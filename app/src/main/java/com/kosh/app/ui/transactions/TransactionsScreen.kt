package com.kosh.app.ui.transactions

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kosh.app.data.Categories
import com.kosh.app.data.KoshRepository
import com.kosh.app.data.Transaction
import com.kosh.app.ui.components.EmptyState
import com.kosh.app.ui.components.TransactionRow
import com.kosh.app.ui.koshRepository
import com.kosh.app.ui.theme.Positive
import com.kosh.app.util.Money
import com.kosh.app.util.TimeUtil

@Composable
fun TransactionsScreen() {
    val repo: KoshRepository = koshRepository()
    val vm: TransactionsViewModel = viewModel { TransactionsViewModel(repo) }
    val state by vm.uiState.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Transaction?>(null) }

    // Flatten into day headers + rows for the lazy list.
    val items = remember(state.transactions) {
        val flat = mutableListOf<Any>()
        state.transactions
            .groupBy { it.epochDay }
            .toSortedMap(compareByDescending { it })
            .forEach { (day, txs) ->
                flat.add(day)
                flat.addAll(txs)
            }
        flat
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Activity",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "This month · ${Money.format(state.monthOut, state.currency)} out · ${Money.format(state.monthIn, state.currency)} in",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = state.query,
                    onValueChange = vm::setQuery,
                    placeholder = { Text("Search transactions") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { vm.setQuery("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = state.categoryFilter == null,
                            onClick = { vm.setFilter(null) },
                            label = { Text("All") }
                        )
                    }
                    itemsIndexed(Categories.ALL) { _, cat ->
                        FilterChip(
                            selected = state.categoryFilter == cat.id,
                            onClick = { vm.setFilter(if (state.categoryFilter == cat.id) null else cat.id) },
                            label = { Text("${cat.emoji} ${cat.label}") }
                        )
                    }
                }
            }

            if (items.isEmpty()) {
                item {
                    EmptyState(
                        emoji = if (state.query.isNotBlank() || state.categoryFilter != null) "🔍" else "🧾",
                        title = if (state.query.isNotBlank() || state.categoryFilter != null) "No matches" else "No transactions yet",
                        subtitle = if (state.query.isNotBlank() || state.categoryFilter != null) {
                            "Try a different search or category."
                        } else {
                            "Tap + to record your first expense or income."
                        }
                    )
                }
            } else {
                itemsIndexed(items) { _, item ->
                    when (item) {
                        is Long -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 18.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = TimeUtil.dayHeader(item),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(10.dp))
                                Box(
                                    Modifier
                                        .height(1.dp)
                                        .weight(1f)
                                        .padding(top = 1.dp)
                                ) {
                                    androidx.compose.material3.HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                            }
                        }
                        is Transaction -> {
                            TransactionRow(
                                tx = item,
                                currency = state.currency,
                                onClick = { editing = item }
                            )
                        }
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
            Icon(Icons.Filled.Add, contentDescription = "Add transaction")
        }
    }

    if (showAdd) {
        TransactionSheet(vm = vm, editing = null, onClose = { showAdd = false })
    }
    if (editing != null) {
        TransactionSheet(vm = vm, editing = editing, onClose = { editing = null })
    }
}
