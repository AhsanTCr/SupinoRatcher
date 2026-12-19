package {{PACKAGE_NAME}}.ui.modes

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import {{PACKAGE_NAME}}.ui.components.ThemedSurfaceCard
import {{PACKAGE_NAME}}.utils.AppFeatureConfig
import {{PACKAGE_NAME}}.utils.LocalStore
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val KEY_EXPENSES = "expense_tracker_entries"
private val EXPENSE_CATEGORIES = listOf("Food", "Travel", "Bills", "Shopping", "Salary", "Other")

data class ExpenseEntry(
    val id: String,
    val title: String,
    val amount: Double,
    val category: String,
    val isIncome: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Mode 9: EXPENSE_TRACKER
 * Daily Budget & Hisab-Kitab manager with Total Balance, Income/Expense summaries,
 * category filter chips, Add/Delete dialog, and local JSON persistence.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseTrackerMode(
    showHistoryOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var entries by remember { mutableStateOf(loadExpenses(context)) }
    var selectedCategory by remember { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(false) }

    val totalIncome = remember(entries) { entries.filter { it.isIncome }.sumOf { it.amount } }
    val totalExpense = remember(entries) { entries.filterNot { it.isIncome }.sumOf { it.amount } }
    val balance = totalIncome - totalExpense

    val visibleEntries = remember(entries, selectedCategory) {
        if (selectedCategory == "All") entries
        else entries.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    fun updateEntries(updated: List<ExpenseEntry>) {
        entries = updated
        saveExpenses(context, updated)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (!showHistoryOnly && AppFeatureConfig.ALLOW_USER_ADD_ITEMS) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add transaction")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!showHistoryOnly) {
                // Balance hero card
                ThemedSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Total Balance",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = formatMoney(balance),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SummaryPill(
                                label = "Income",
                                value = formatMoney(totalIncome),
                                icon = Icons.Rounded.ArrowDownward,
                                accentColor = Color(0xFF2E7D32),
                                modifier = Modifier.weight(1f)
                            )
                            SummaryPill(
                                label = "Expense",
                                value = formatMoney(totalExpense),
                                icon = Icons.Rounded.ArrowUpward,
                                accentColor = Color(0xFFC62828),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Category chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf("All") + EXPENSE_CATEGORIES).forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(text = cat) }
                    )
                }
            }

            if (visibleEntries.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No transactions yet",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (AppFeatureConfig.ALLOW_USER_ADD_ITEMS) {
                            "Tap + to record income or expenses."
                        } else {
                            "No recorded transactions to display."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(visibleEntries, key = { it.id }) { entry ->
                        val dateText = remember(entry.timestamp) {
                            SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(entry.timestamp))
                        }
                        ThemedSurfaceCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (entry.isIncome) {
                                        Color(0xFF2E7D32).copy(alpha = 0.14f)
                                    } else {
                                        Color(0xFFC62828).copy(alpha = 0.14f)
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (entry.isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                        contentDescription = null,
                                        tint = if (entry.isIncome) Color(0xFF2E7D32) else Color(0xFFC62828),
                                        modifier = Modifier.padding(8.dp).size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "${entry.category} · $dateText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${if (entry.isIncome) "+" else "-"}${formatMoney(entry.amount)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (entry.isIncome) Color(0xFF2E7D32) else Color(0xFFC62828)
                                )
                                IconButton(
                                    onClick = { updateEntries(entries.filterNot { it.id == entry.id }) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var isIncome by remember { mutableStateOf(false) }
        var title by remember { mutableStateOf("") }
        var amountStr by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(EXPENSE_CATEGORIES.first()) }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(text = "Add Transaction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            selected = !isIncome,
                            onClick = { isIncome = false },
                            label = { Text(text = "Expense") }
                        )
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            selected = isIncome,
                            onClick = {
                                isIncome = true
                                category = "Salary"
                            },
                            label = { Text(text = "Income") }
                        )
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it; error = null },
                        label = { Text(text = "Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it; error = null },
                        label = { Text(text = "Amount") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EXPENSE_CATEGORIES.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(text = cat) }
                            )
                        }
                    }
                    if (error != null) {
                        Text(
                            text = error.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(text = "Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = amountStr.trim().toDoubleOrNull()
                        if (title.isBlank()) {
                            error = "Please enter a title."
                            return@Button
                        }
                        if (amount == null || amount <= 0.0) {
                            error = "Enter a valid positive amount."
                            return@Button
                        }
                        val newEntry = ExpenseEntry(
                            id = UUID.randomUUID().toString(),
                            title = title.trim(),
                            amount = amount,
                            category = category,
                            isIncome = isIncome
                        )
                        updateEntries(listOf(newEntry) + entries)
                        showAddDialog = false
                    }
                ) {
                    Text(text = "Save")
                }
            }
        )
    }
}

@Composable
private fun SummaryPill(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            Column {
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = value, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
            }
        }
    }
}

private fun formatMoney(value: Double): String = AppFeatureConfig.formatCurrency(value)

private fun loadExpenses(context: Context): List<ExpenseEntry> {
    val array = LocalStore.getJsonArray(context, KEY_EXPENSES)
    val items = mutableListOf<ExpenseEntry>()
    for (i in 0 until array.length()) {
        val o = array.optJSONObject(i) ?: continue
        items.add(
            ExpenseEntry(
                id = o.optString("id").ifBlank { "exp_$i" },
                title = o.optString("title"),
                amount = o.optDouble("amount", 0.0),
                category = o.optString("category").ifBlank { "Other" },
                isIncome = o.optBoolean("isIncome", false),
                timestamp = o.optLong("timestamp", System.currentTimeMillis())
            )
        )
    }
    return items
}

private fun saveExpenses(context: Context, entries: List<ExpenseEntry>) {
    val array = JSONArray()
    entries.forEach { e ->
        array.put(
            JSONObject().apply {
                put("id", e.id)
                put("title", e.title)
                put("amount", e.amount)
                put("category", e.category)
                put("isIncome", e.isIncome)
                put("timestamp", e.timestamp)
            }
        )
    }
    LocalStore.putJsonArray(context, KEY_EXPENSES, array)
}
