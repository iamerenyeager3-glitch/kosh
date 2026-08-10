package com.kosh.app.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kosh.app.data.Account
import com.kosh.app.data.AccountType
import com.kosh.app.data.MonthlyPlan
import com.kosh.app.ui.components.KoshCard
import com.kosh.app.ui.koshRepository
import com.kosh.app.util.Money
import kotlinx.coroutines.launch

private data class CurrencyOpt(val code: String, val symbol: String, val name: String)

private val CURRENCIES = listOf(
    CurrencyOpt("INR", "₹", "Indian Rupee"),
    CurrencyOpt("USD", "$", "US Dollar"),
    CurrencyOpt("EUR", "€", "Euro"),
    CurrencyOpt("GBP", "£", "British Pound")
)

private const val STEP_COUNT = 6

/**
 * First-run setup: name, currency, monthly targets and a first account,
 * so Kosh starts with useful context. Everything is optional and editable later.
 */
@Composable
fun OnboardingScreen() {
    val repo = koshRepository()
    val scope = rememberCoroutineScope()

    var step by remember { mutableStateOf(0) }
    var name by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("INR") }
    var income by remember { mutableStateOf("") }
    var expense by remember { mutableStateOf("") }
    var savings by remember { mutableStateOf("") }
    var accType by remember { mutableStateOf(AccountType.CHECKING) }
    var accName by remember { mutableStateOf("") }
    var accBalance by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    fun finish() {
        scope.launch {
            saving = true
            repo.setUserName(name.trim())
            repo.setCurrency(currency)

            val inc = Money.fromInput(income)
            val exp = Money.fromInput(expense)
            val sav = Money.fromInput(savings)
            if (inc > 0 || exp > 0 || sav > 0) {
                repo.savePlan(
                    MonthlyPlan(
                        incomeTargetPaise = inc,
                        expenseTargetPaise = exp,
                        savingsTargetPaise = sav
                    )
                )
            }

            if (accName.isNotBlank()) {
                repo.saveAccount(
                    Account(
                        name = accName.trim(),
                        type = accType,
                        balancePaise = Money.fromInput(accBalance),
                        includeInNetWorth = true,
                        iconEmoji = AccountType.emoji(accType)
                    )
                )
            }

            repo.markOnboarded()
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 24.dp)
        ) {
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("💚", fontSize = 24.sp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Kosh",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(STEP_COUNT) { i ->
                        val active = i == step
                        val scale by animateFloatAsState(
                            targetValue = if (active) 1.25f else 1f,
                            animationSpec = tween(250),
                            label = "dotScale"
                        )
                        Box(
                            Modifier
                                .size(8.dp)
                                .graphicsLayer { scaleX = scale; scaleY = scale }
                                .clip(CircleShape)
                                .background(
                                    if (i <= step) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = step,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 28.dp),
                transitionSpec = {
                    (scaleIn(initialScale = 0.94f, animationSpec = tween(280)) + fadeIn(animationSpec = tween(280)))
                        .togetherWith(scaleOut(targetScale = 0.97f, animationSpec = tween(200)) + fadeOut(animationSpec = tween(160)))
                },
                label = "onboardingStep"
            ) { s ->
                when (s) {
                    0 -> WelcomeStep()
                    1 -> NameStep(name) { name = it }
                    2 -> CurrencyStep(currency) { currency = it }
                    3 -> TargetsStep(
                        currency = currency,
                        income = income, onIncome = { income = it },
                        expense = expense, onExpense = { expense = it },
                        savings = savings, onSavings = { savings = it }
                    )
                    4 -> AccountStep(
                        accType = accType, onType = { accType = it },
                        accName = accName, onName = { accName = it },
                        accBalance = accBalance, onBalance = { accBalance = it },
                        currency = currency
                    )
                    else -> ReadyStep(
                        name = name, currency = currency,
                        income = income, expense = expense, savings = savings,
                        accName = accName
                    )
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    TextButton(onClick = { step-- }, enabled = !saving) { Text("Back") }
                }
                Spacer(Modifier.weight(1f))
                if (step < STEP_COUNT - 1) {
                    Button(
                        onClick = { step++ },
                        enabled = !saving,
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text(
                            text = if (step == 0) "Get started" else "Continue",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Button(
                        onClick = { finish() },
                        enabled = !saving,
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text(
                            text = if (saving) "Setting up…" else "Finish",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- steps

@Composable
private fun WelcomeStep() {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text("💚", fontSize = 46.sp)
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Welcome to Kosh",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Your money, one calm place.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        FeatureBullet("🔒", "Everything stays on this device — no account, no cloud, no tracking.")
        FeatureBullet("🧾", "Track spending, pots, subscriptions and your net worth.")
        FeatureBullet("📊", "Charts, insights and a money assistant — all included.")
        FeatureBullet("💱", "Works in your currency. Change it anytime.")
    }
}

@Composable
private fun FeatureBullet(emoji: String, text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(emoji, fontSize = 18.sp)
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NameStep(name: String, onName: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "What's your name?",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Kosh greets you with it. Optional.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = name,
            onValueChange = onName,
            label = { Text("Your name") },
            placeholder = { Text("e.g. Priya") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Optional",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CurrencyStep(selected: String, onSelect: (String) -> Unit) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Pick your currency",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "All amounts are shown in this currency. You can change it later.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CURRENCIES.forEach { opt ->
                val isSelected = selected == opt.code
                Surface(
                    onClick = { onSelect(opt.code) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(opt.symbol, fontSize = 22.sp, modifier = Modifier.width(40.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = opt.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = opt.code,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Text(
                                text = "✓",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TargetsStep(
    currency: String,
    income: String, onIncome: (String) -> Unit,
    expense: String, onExpense: (String) -> Unit,
    savings: String, onSavings: (String) -> Unit
) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Your monthly numbers",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Rough figures are fine — you can edit them anytime.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        TargetField(income, onIncome, "Monthly income", currency, "e.g. 50,000")
        Spacer(Modifier.height(10.dp))
        TargetField(expense, onExpense, "Spending limit", currency, "e.g. 30,000")
        Spacer(Modifier.height(10.dp))
        TargetField(savings, onSavings, "Savings goal", currency, "e.g. 10,000")
    }
}

@Composable
private fun TargetField(
    value: String,
    onValue: (String) -> Unit,
    label: String,
    currency: String,
    placeholder: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onValue(v.filter { it.isDigit() || it == '.' }.take(12)) },
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        prefix = { Text(Money.symbol(currency)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountStep(
    accType: String,
    onType: (String) -> Unit,
    accName: String,
    onName: (String) -> Unit,
    accBalance: String,
    onBalance: (String) -> Unit,
    currency: String
) {
    val types = listOf(
        AccountType.CHECKING,
        AccountType.SAVINGS,
        AccountType.CREDIT_CARD,
        AccountType.CASH
    )
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Where does your money live?",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Add one account to start your net worth. Optional.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            types.forEach { t ->
                FilterChip(
                    selected = accType == t,
                    onClick = { onType(t) },
                    label = { Text("${AccountType.emoji(t)} ${AccountType.label(t)}") }
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = accName,
            onValueChange = onName,
            label = { Text("Account name") },
            placeholder = { Text("e.g. HDFC Savings") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = accBalance,
            onValueChange = { v -> onBalance(v.filter { it.isDigit() || it == '.' }.take(14)) },
            label = { Text("Current balance") },
            prefix = { Text(Money.symbol(currency)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ReadyStep(
    name: String,
    currency: String,
    income: String,
    expense: String,
    savings: String,
    accName: String
) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("🎉", fontSize = 46.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "You're all set",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Here's what Kosh knows about you:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        KoshCard {
            SummaryLine("Name", name.ifBlank { "—" })
            SummaryLine("Currency", "${Money.symbol(currency)} $currency")
            val hasPlan = Money.fromInput(income) > 0 || Money.fromInput(expense) > 0 || Money.fromInput(savings) > 0
            SummaryLine("Monthly plan", if (hasPlan) "Set" else "Skipped")
            SummaryLine("First account", accName.ifBlank { "Skipped" })
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "You can edit all of this later under More → Settings.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
