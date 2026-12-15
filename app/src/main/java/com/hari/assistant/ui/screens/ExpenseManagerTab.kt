package com.hari.assistant.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hari.assistant.domain.ExpenseEngine
import com.hari.assistant.model.ExpenseCategory
import com.hari.assistant.model.ExpenseEntryType
import com.hari.assistant.model.INCOME_SOURCE_PRESETS
import com.hari.assistant.ui.FollowUpUiState
import com.hari.assistant.ui.components.GlassDialog
import com.hari.assistant.ui.components.LocalDawnBottomInset
import com.hari.assistant.ui.components.SectionCard
import com.hari.assistant.ui.components.SectionHeader
import com.hari.assistant.ui.components.StatusPill
import com.hari.assistant.ui.theme.DawnGlassColors
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToLong

private data class SpendPreset(val label: String, val category: ExpenseCategory)

private val SPEND_PRESETS = listOf(
    SpendPreset("Movie Ticket", ExpenseCategory.MOVIES_FUN),
    SpendPreset("Food / Meal", ExpenseCategory.FOOD),
    SpendPreset("Snacks / Tea", ExpenseCategory.FOOD),
    SpendPreset("Bus / Auto", ExpenseCategory.TRAVEL_BUS),
    SpendPreset("Books / Printout", ExpenseCategory.COLLEGE_SUPPLIES),
    SpendPreset("Mobile Recharge", ExpenseCategory.BILLS_RECHARGE),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpenseManagerTab(
    uiState: FollowUpUiState,
    onAddExpense: (Double, String, ExpenseCategory, String, String, String) -> Unit,
    onAddIncome: (Double, String, String, String, String) -> Unit,
    onUpdateExpenseConfig: (Double?, Boolean?) -> Unit,
    onDeleteExpenseEntry: (String) -> Unit,
) {
    val todayIso = LocalDate.now().toString()
    val monthKey = todayIso.take(7)
    val entries = uiState.data.expenseEntries
    val cfg = uiState.data.expenseConfig
    val summary = remember(entries, monthKey, todayIso) {
        ExpenseEngine.computeExpenseSummary(entries, monthKey, todayIso)
    }

    var scopeMonthOnly by remember { mutableStateOf(true) }
    var filterType by remember { mutableStateOf<ExpenseEntryType?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    var showSpendDialog by remember { mutableStateOf(false) }
    var showIncomeDialog by remember { mutableStateOf(false) }
    var showBalanceDialog by remember { mutableStateOf(false) }

    var dadDraft by remember(cfg.monthlyDadAllowance) {
        mutableStateOf(
            if (cfg.monthlyDadAllowance % 1.0 == 0.0) cfg.monthlyDadAllowance.toInt().toString()
            else cfg.monthlyDadAllowance.toString(),
        )
    }

    val filteredEntries = remember(entries, scopeMonthOnly, filterType, searchQuery, monthKey) {
        entries.filter { e ->
            val inScope = !scopeMonthOnly || e.monthKey.ifBlank { e.dateIso.take(7) } == monthKey
            val matchType = filterType == null || e.type == filterType
            val q = searchQuery.trim()
            val matchSearch = q.isBlank() ||
                e.title.contains(q, ignoreCase = true) ||
                e.moneySource.contains(q, ignoreCase = true) ||
                e.note.contains(q, ignoreCase = true) ||
                e.category.label.contains(q, ignoreCase = true)
            inScope && matchType && matchSearch
        }.sortedWith(compareByDescending<com.hari.assistant.model.ExpenseEntry> { it.dateIso }.thenByDescending { it.createdAtEpochMillis })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 10.dp,
            bottom = LocalDawnBottomInset.current,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Wallet Overview Hero
        item {
            SectionCard(elevated = true) {
                SectionHeader(
                    title = "Expense & Wallet Manager",
                    subtitle = "$monthKey • Constant Dad Allowance ${ExpenseEngine.formatRupees(cfg.monthlyDadAllowance)}/mo",
                    trailing = {
                        StatusPill(
                            text = "Have ${ExpenseEngine.formatRupees(summary.availableBalance)}",
                            containerColor = if (summary.availableBalance >= 0.0) DawnGlassColors.MintGlass else DawnGlassColors.CoralGlass,
                            contentColor = if (summary.availableBalance >= 0.0) DawnGlassColors.Mint else DawnGlassColors.Coral,
                        )
                    },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExpenseStatChip(
                        modifier = Modifier.weight(1f),
                        label = "How Much I Have",
                        value = ExpenseEngine.formatRupees(summary.availableBalance),
                        subtext = "In ${ExpenseEngine.formatRupees(summary.totalReceivedAllTime)}",
                        valueColor = if (summary.availableBalance >= 0.0) DawnGlassColors.Mint else DawnGlassColors.Coral,
                    )
                    ExpenseStatChip(
                        modifier = Modifier.weight(1f),
                        label = "Spent ($monthKey)",
                        value = ExpenseEngine.formatRupees(summary.monthSpent),
                        subtext = "Today ${ExpenseEngine.formatRupees(summary.todaySpent)}",
                        valueColor = DawnGlassColors.Coral,
                    )
                    ExpenseStatChip(
                        modifier = Modifier.weight(1f),
                        label = "Got ($monthKey)",
                        value = ExpenseEngine.formatRupees(summary.monthReceived),
                        subtext = "Dad ${ExpenseEngine.formatRupees(summary.dadAllowanceThisMonth)}",
                        valueColor = MaterialTheme.colorScheme.primary,
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(onClick = { showSpendDialog = true }) {
                        Icon(Icons.Outlined.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Log Spend (-₹)")
                    }
                    OutlinedButton(onClick = { showIncomeDialog = true }) {
                        Icon(Icons.Outlined.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Got Money (+₹)")
                    }
                    OutlinedButton(onClick = { showBalanceDialog = true }) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Set What I Have")
                    }
                }
            }
        }

        // 2. Constant Monthly Allowance from Dad
        item {
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Constant Monthly Money from Dad",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "Auto-credited on the 1st every month (${cfg.creditedMonths.size} mo recorded)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = cfg.dadAllowanceEnabled,
                        onCheckedChange = { enabled -> onUpdateExpenseConfig(null, enabled) },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = dadDraft,
                        onValueChange = { dadDraft = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Monthly ₹ from Dad") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            val parsed = dadDraft.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 1000.0
                            onUpdateExpenseConfig(parsed, null)
                        },
                    ) {
                        Text("Save ₹/Mo")
                    }
                }
            }
        }

        // 3. What I Spent On & Where Money Came From
        item {
            SectionCard {
                Text(
                    text = "What I Spent On ($monthKey)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                if (summary.categorySpend.isEmpty()) {
                    Text(
                        text = "No spending logged this month yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    summary.categorySpend.forEach { row ->
                        val frac = if (summary.monthSpent > 0.0) (row.amount / summary.monthSpent).toFloat().coerceIn(0f, 1f) else 0f
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("${row.category.emoji} ${row.category.label}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "${ExpenseEngine.formatRupees(row.amount)} (${(frac * 100).toInt()}%)",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.12f),
                            )
                        }
                    }
                }

                if (summary.sourceIncome.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Where I Got Money ($monthKey)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        summary.sourceIncome.forEach { src ->
                            StatusPill(
                                text = "${src.source}: +${ExpenseEngine.formatRupees(src.amount)}",
                                containerColor = DawnGlassColors.MintGlass,
                                contentColor = DawnGlassColors.Mint,
                            )
                        }
                    }
                }
            }
        }

        // 4. Filter & Search Header
        item {
            SectionCard {
                SectionHeader(
                    title = "Money & Expense Ledger",
                    subtitle = "${filteredEntries.size} entry(s)",
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = scopeMonthOnly,
                        onClick = { scopeMonthOnly = true },
                        label = { Text(monthKey) },
                    )
                    FilterChip(
                        selected = !scopeMonthOnly,
                        onClick = { scopeMonthOnly = false },
                        label = { Text("All Time") },
                    )
                    FilterChip(
                        selected = filterType == null,
                        onClick = { filterType = null },
                        label = { Text("All") },
                    )
                    FilterChip(
                        selected = filterType == ExpenseEntryType.EXPENSE,
                        onClick = { filterType = ExpenseEntryType.EXPENSE },
                        label = { Text("Spent") },
                    )
                    FilterChip(
                        selected = filterType == ExpenseEntryType.INCOME,
                        onClick = { filterType = ExpenseEntryType.INCOME },
                        label = { Text("Got Money") },
                    )
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search movies, food, Dad, friend...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        items(filteredEntries, key = { it.id }) { entry ->
            val isIncome = entry.type == ExpenseEntryType.INCOME
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${if (isIncome) "💰" else entry.category.emoji} ${entry.title}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            )
                            if (entry.isConstantMonthly) {
                                StatusPill(
                                    text = "Constant/Mo",
                                    containerColor = DawnGlassColors.MintGlass,
                                    contentColor = DawnGlassColors.Mint,
                                )
                            }
                        }
                        Text(
                            text = buildString {
                                append(if (isIncome) "From: ${entry.moneySource}" else "Paid from: ${entry.moneySource}")
                                if (!isIncome) append(" • ${entry.category.label}")
                                append(" • ${entry.dateIso}")
                                if (entry.note.isNotBlank()) append(" • ${entry.note}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${if (isIncome) "+" else "-"}${ExpenseEngine.formatRupees(entry.amount)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isIncome) DawnGlassColors.Mint else DawnGlassColors.Coral,
                        )
                        IconButton(onClick = { onDeleteExpenseEntry(entry.id) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete entry")
                        }
                    }
                }
            }
        }
    }

    if (showSpendDialog) {
        LogSpendDialog(
            availableBalance = summary.availableBalance,
            availableSources = summary.availableMoneySources,
            todayIso = todayIso,
            onDismiss = { showSpendDialog = false },
            onConfirm = { amt, title, cat, src, date, note ->
                onAddExpense(amt, title, cat, src, date, note)
                showSpendDialog = false
            },
        )
    }

    if (showIncomeDialog) {
        AddIncomeDialog(
            todayIso = todayIso,
            onDismiss = { showIncomeDialog = false },
            onConfirm = { amt, src, title, date, note ->
                onAddIncome(amt, src, title, date, note)
                showIncomeDialog = false
            },
        )
    }

    if (showBalanceDialog) {
        SetBalanceDialog(
            currentBalance = summary.availableBalance,
            defaultSpendSource = summary.availableMoneySources.firstOrNull() ?: "Cash in Hand",
            todayIso = todayIso,
            onDismiss = { showBalanceDialog = false },
            onAddIncome = onAddIncome,
            onAddExpense = onAddExpense,
        )
    }
}

@Composable
private fun ExpenseStatChip(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    subtext: String,
    valueColor: Color,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.05f),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = valueColor)
            Text(subtext, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LogSpendDialog(
    availableBalance: Double,
    availableSources: List<String>,
    todayIso: String,
    onDismiss: () -> Unit,
    onConfirm: (Double, String, ExpenseCategory, String, String, String) -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    var titleText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ExpenseCategory.FOOD) }
    var moneySourceText by remember { mutableStateOf(availableSources.firstOrNull() ?: "Dad (Monthly ₹1,000)") }
    var dateText by remember { mutableStateOf(todayIso) }
    var noteText by remember { mutableStateOf("") }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val canSubmit = parsedAmount > 0.0 && titleText.isNotBlank() && moneySourceText.isNotBlank()

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Spending") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Available balance: ${ExpenseEngine.formatRupees(availableBalance)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("How much did you spend? (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Quick presets", style = MaterialTheme.typography.labelSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SPEND_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = titleText == preset.label,
                            onClick = {
                                titleText = preset.label
                                selectedCategory = preset.category
                            },
                            label = { Text(preset.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("What did you spend it on?") },
                    placeholder = { Text("Movies, food, auto...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text("${cat.emoji} ${cat.label}") },
                        )
                    }
                }
                Text("Where did this money come from?", style = MaterialTheme.typography.labelSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableSources.forEach { src ->
                        FilterChip(
                            selected = moneySourceText == src,
                            onClick = { moneySourceText = src },
                            label = { Text(src) },
                        )
                    }
                }
                OutlinedTextField(
                    value = moneySourceText,
                    onValueChange = { moneySourceText = it },
                    label = { Text("Money source") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = canSubmit,
                onClick = {
                    onConfirm(
                        parsedAmount,
                        titleText.trim(),
                        selectedCategory,
                        moneySourceText.trim(),
                        dateText.ifBlank { todayIso },
                        noteText.trim(),
                    )
                },
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Save Spend")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddIncomeDialog(
    todayIso: String,
    onDismiss: () -> Unit,
    onConfirm: (Double, String, String, String, String) -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    var sourceText by remember { mutableStateOf("") }
    var titleText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(todayIso) }
    var noteText by remember { mutableStateOf("") }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val canSubmit = parsedAmount > 0.0 && sourceText.isNotBlank()

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Got Money (+₹)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Since income is irregular, always specify where you got this money from.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("How much money did you get? (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Where did you get it from? (Required)", style = MaterialTheme.typography.labelSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    INCOME_SOURCE_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = sourceText == preset,
                            onClick = { sourceText = preset },
                            label = { Text(preset) },
                        )
                    }
                }
                OutlinedTextField(
                    value = sourceText,
                    onValueChange = { sourceText = it },
                    label = { Text("Who / Where did you get money from?") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("Title / Context (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = canSubmit,
                onClick = {
                    onConfirm(
                        parsedAmount,
                        sourceText.trim(),
                        titleText.trim().ifBlank { "Money from ${sourceText.trim()}" },
                        dateText.ifBlank { todayIso },
                        noteText.trim(),
                    )
                },
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Money")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SetBalanceDialog(
    currentBalance: Double,
    defaultSpendSource: String,
    todayIso: String,
    onDismiss: () -> Unit,
    onAddIncome: (Double, String, String, String, String) -> Unit,
    onAddExpense: (Double, String, ExpenseCategory, String, String, String) -> Unit,
) {
    var actualBalanceText by remember {
        mutableStateOf(
            if (currentBalance % 1.0 == 0.0) currentBalance.toInt().toString()
            else currentBalance.toString(),
        )
    }
    var extraSourceText by remember { mutableStateOf("") }
    var spendTitleText by remember { mutableStateOf("") }
    var spendCategory by remember { mutableStateOf(ExpenseCategory.OTHER) }

    val target = actualBalanceText.toDoubleOrNull()
    val delta = if (target != null && target >= 0.0) ((target - currentBalance) * 100.0).roundToLong() / 100.0 else 0.0
    val canConfirm = target != null && target >= 0.0 && (
        delta == 0.0 ||
            (delta > 0.0 && extraSourceText.isNotBlank()) ||
            (delta < 0.0 && spendTitleText.isNotBlank())
        )

    GlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("Specify How Much I Have") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Tracked balance: ${ExpenseEngine.formatRupees(currentBalance)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = actualBalanceText,
                    onValueChange = { actualBalanceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("How much do you have right now? (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (delta > 0.0) {
                    StatusPill(
                        text = "+${ExpenseEngine.formatRupees(delta)} more than tracked",
                        containerColor = DawnGlassColors.MintGlass,
                        contentColor = DawnGlassColors.Mint,
                    )
                    Text(
                        text = "Where did you get this extra ${ExpenseEngine.formatRupees(delta)} from?",
                        style = MaterialTheme.typography.labelSmall,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        INCOME_SOURCE_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = extraSourceText == preset,
                                onClick = { extraSourceText = preset },
                                label = { Text(preset) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = extraSourceText,
                        onValueChange = { extraSourceText = it },
                        label = { Text("Source of extra money (Required)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else if (delta < 0.0) {
                    StatusPill(
                        text = "-${ExpenseEngine.formatRupees(abs(delta))} less than tracked",
                        containerColor = DawnGlassColors.CoralGlass,
                        contentColor = DawnGlassColors.Coral,
                    )
                    Text(
                        text = "What did you spend this ${ExpenseEngine.formatRupees(abs(delta))} on?",
                        style = MaterialTheme.typography.labelSmall,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExpenseCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = spendCategory == cat,
                                onClick = { spendCategory = cat },
                                label = { Text("${cat.emoji} ${cat.label}") },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = spendTitleText,
                        onValueChange = { spendTitleText = it },
                        label = { Text("What did you spend it on? (Required)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canConfirm,
                onClick = {
                    if (delta > 0.0 && target != null) {
                        onAddIncome(
                            delta,
                            extraSourceText.trim(),
                            "Wallet Top-Up from ${extraSourceText.trim()}",
                            todayIso,
                            "Balance set to ${ExpenseEngine.formatRupees(target)}",
                        )
                    } else if (delta < 0.0 && target != null) {
                        onAddExpense(
                            abs(delta),
                            spendTitleText.trim(),
                            spendCategory,
                            defaultSpendSource,
                            todayIso,
                            "Balance set to ${ExpenseEngine.formatRupees(target)}",
                        )
                    }
                    onDismiss()
                },
            ) {
                Text("Save Balance")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
