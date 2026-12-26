package de.haushaltsplaner.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.haushaltsplaner.app.data.db.CategoryEntity
import de.haushaltsplaner.app.data.db.TransactionWithCategory
import de.haushaltsplaner.app.data.model.TransactionType
import de.haushaltsplaner.app.domain.DateFormatter
import de.haushaltsplaner.app.domain.MoneyFormatter
import de.haushaltsplaner.app.ui.components.MonthSelector
import de.haushaltsplaner.app.ui.components.TransactionRow
import de.haushaltsplaner.app.ui.theme.LocalAppSemanticColors
import java.time.YearMonth

@Composable
fun TransactionsScreen(
    selectedMonth: YearMonth,
    transactions: List<TransactionWithCategory>,
    categories: List<CategoryEntity>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToCurrentMonth: () -> Unit,
    onTransactionClick: (TransactionWithCategory) -> Unit,
    onDeleteTransaction: (TransactionWithCategory) -> Unit,
    compactListMode: Boolean = false,
    showDailyTotals: Boolean = true,
    confirmBeforeDelete: Boolean = false,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var categoryFilterId by remember { mutableStateOf<Long?>(null) }
    var pendingDelete by remember { mutableStateOf<TransactionWithCategory?>(null) }

    if (pendingDelete != null) {
        val target = pendingDelete!!
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Buchung löschen?") },
            text = {
                Text("„${target.transaction.title.ifBlank { target.category.name }}“ (${MoneyFormatter.formatCents(target.transaction.amountCents)}) wird entfernt.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        onDeleteTransaction(target)
                    }
                ) {
                    Text("Löschen", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    val filtered = remember(transactions, searchQuery, typeFilter, categoryFilterId) {
        val q = searchQuery.trim().lowercase()
        transactions.filter { item ->
            val tx = item.transaction
            val matchesType = typeFilter == null || tx.type == typeFilter
            val matchesCat = categoryFilterId == null || tx.categoryId == categoryFilterId
            val matchesSearch = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                tx.note.lowercase().contains(q) ||
                item.category.name.lowercase().contains(q)
            matchesType && matchesCat && matchesSearch
        }
    }

    val grouped = remember(filtered) {
        filtered.groupBy { it.transaction.dateEpochDay }
            .toSortedMap(compareByDescending { it })
    }

    val activeFilterCategories = remember(categories, typeFilter) {
        categories.filter { !it.isArchived && (typeFilter == null || it.type == typeFilter) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp, top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            MonthSelector(
                selectedMonth = selectedMonth,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onJumpToCurrentMonth = onJumpToCurrentMonth,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Buchungen durchsuchen…") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Suche leeren")
                            }
                        }
                    },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = typeFilter == null && categoryFilterId == null,
                        onClick = {
                            typeFilter = null
                            categoryFilterId = null
                        },
                        label = { Text("Alle") }
                    )
                }
                item {
                    FilterChip(
                        selected = typeFilter == TransactionType.EXPENSE,
                        onClick = {
                            typeFilter = if (typeFilter == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                            categoryFilterId = null
                        },
                        label = { Text("Ausgaben") }
                    )
                }
                item {
                    FilterChip(
                        selected = typeFilter == TransactionType.INCOME,
                        onClick = {
                            typeFilter = if (typeFilter == TransactionType.INCOME) null else TransactionType.INCOME
                            categoryFilterId = null
                        },
                        label = { Text("Einnahmen") }
                    )
                }
                items(activeFilterCategories, key = { "cat-${it.id}" }) { cat ->
                    FilterChip(
                        selected = categoryFilterId == cat.id,
                        onClick = {
                            categoryFilterId = if (categoryFilterId == cat.id) null else cat.id
                        },
                        label = { Text(cat.name) }
                    )
                }
            }
        }

        if (grouped.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (transactions.isEmpty()) {
                            "Keine Buchungen in diesem Monat."
                        } else {
                            "Keine Buchungen passen zum Filter."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            grouped.forEach { (epochDay, dayItems) ->
                val dayNet = dayItems.sumOf { item ->
                    if (item.transaction.type == TransactionType.INCOME) {
                        item.transaction.amountCents
                    } else {
                        -item.transaction.amountCents
                    }
                }
                item(key = "day-$epochDay") {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = DateFormatter.formatDaySectionHeader(epochDay),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (showDailyTotals) {
                                Text(
                                    text = MoneyFormatter.formatSignedCents(dayNet),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (dayNet >= 0) LocalAppSemanticColors.current.income else LocalAppSemanticColors.current.expense
                                )
                            }
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            dayItems.forEachIndexed { index, item ->
                                TransactionRow(
                                    item = item,
                                    compact = compactListMode,
                                    onClick = { onTransactionClick(item) },
                                    onDelete = {
                                        if (confirmBeforeDelete) {
                                            pendingDelete = item
                                        } else {
                                            onDeleteTransaction(item)
                                        }
                                    }
                                )
                                if (index < dayItems.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}
