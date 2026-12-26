package de.haushaltsplaner.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.height
import de.haushaltsplaner.app.data.db.CategoryEntity
import de.haushaltsplaner.app.data.db.TransactionWithCategory
import de.haushaltsplaner.app.data.model.TransactionType
import de.haushaltsplaner.app.domain.DateFormatter
import de.haushaltsplaner.app.domain.FuelCalculator
import de.haushaltsplaner.app.domain.MoneyFormatter
import de.haushaltsplaner.app.ui.theme.LocalAppSemanticColors
import java.time.YearMonth

/**
 * Consumes leftover upward scroll/fling deltas at the bottom of a ModalBottomSheet's scrollable
 * content so they don't escape into the sheet's anchoredDraggable / stretch overscroll handler.
 */
fun Modifier.consumeBottomSheetUpwardOverscroll(): Modifier = this.nestedScroll(
    object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset = if (available.y < 0f) Offset(0f, available.y) else Offset.Zero

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
            if (available.y < 0f) Velocity(0f, available.y) else Velocity.Zero
    }
)

@Composable
fun MonthSelector(
    selectedMonth: YearMonth,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToCurrentMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCurrentMonth = selectedMonth == YearMonth.now()
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPreviousMonth) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Vorheriger Monat"
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = DateFormatter.formatMonthLabel(selectedMonth),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (!isCurrentMonth) {
                    TextButton(
                        onClick = onJumpToCurrentMonth,
                        modifier = Modifier.padding(top = 0.dp)
                    ) {
                        Text(
                            text = "Zum aktuellen Monat",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
            IconButton(onClick = onNextMonth) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Nächster Monat"
                )
            }
        }
    }
}

@Composable
fun CategoryIconBadge(
    category: CategoryEntity,
    modifier: Modifier = Modifier,
    sizeDp: Int = 42
) {
    val tint = CategoryIcons.colorFromArgb(category.colorArgb)
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = CategoryIcons.iconFor(category.iconKey),
            contentDescription = category.name,
            tint = tint,
            modifier = Modifier.size((sizeDp * 0.52f).dp)
        )
    }
}

@Composable
fun TransactionRow(
    item: TransactionWithCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDate: Boolean = false,
    compact: Boolean = false,
    onDelete: (() -> Unit)? = null
) {
    val tx = item.transaction
    val cat = item.category
    val isIncome = tx.type == TransactionType.INCOME
    val semantic = LocalAppSemanticColors.current
    val amountColor = if (isIncome) semantic.income else semantic.expense
    val displayTitle = tx.title.ifBlank { cat.name }
    val amountText = if (isIncome) {
        MoneyFormatter.formatCents(tx.amountCents, showPlusSign = true)
    } else {
        "-${MoneyFormatter.formatCents(tx.amountCents)}"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = if (compact) 7.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIconBadge(category = cat, sizeDp = if (compact) 34 else 42)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (tx.recurringRuleId != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = "Wiederkehrend",
                                modifier = Modifier.size(11.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "Fix",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
            val metaParts = buildList {
                add(cat.name)
                if (showDate) add(DateFormatter.formatDate(tx.dateEpochDay))
                if (tx.fuelQuantityHundredths != null) {
                    val unit = tx.fuelType?.unit ?: "L"
                    val qty = FuelCalculator.formatQuantityHundredths(tx.fuelQuantityHundredths, unit)
                    val typeLabel = tx.fuelType?.label?.let { " $it" }.orEmpty()
                    add("$qty$typeLabel")
                }
                if (tx.tripDistanceTenthsKm != null) {
                    add(FuelCalculator.formatTripKmTenths(tx.tripDistanceTenthsKm))
                }
                val hasFuelData = tx.fuelQuantityHundredths != null || tx.tripDistanceTenthsKm != null
                if (hasFuelData && !tx.isFullTank) {
                    add("Teiltank")
                }
                if (tx.note.isNotBlank()) add(tx.note)
            }
            Text(
                text = metaParts.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = amountText,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = amountColor
        )
        if (onDelete != null) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Löschen",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
fun DashboardCardHeader(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    trailingText: String? = null,
    trailingTextColor: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onClick)
                        .padding(vertical = 2.dp)
                } else {
                    Modifier
                }
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!trailingText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelLarge,
                color = trailingTextColor,
                fontWeight = FontWeight.Bold
            )
        }
        if (onClick != null) {
            Spacer(modifier = Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun OverallBudgetDialog(
    currentBudgetCents: Long?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (Long?) -> Unit
) {
    var input by remember {
        mutableStateOf(
            currentBudgetCents?.takeIf { it > 0L }?.let { MoneyFormatter.formatInputCents(it) } ?: ""
        )
    }
    var showError by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gesamt-Monatsbudget") },
        text = {
            Column {
                Text(
                    text = "Optionales Ausgabenlimit pro Monat. Leer lassen, um das Limit zu entfernen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                        showError = false
                    },
                    label = { Text("Monatsbudget ($currencySymbol)") },
                    placeholder = { Text("z. B. 1800") },
                    singleLine = true,
                    isError = showError,
                    supportingText = if (showError) {
                        { Text("Bitte einen gültigen Betrag größer als 0 eingeben oder leer lassen.") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    suffix = { Text(currencySymbol) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (input.isBlank()) {
                    onSave(null)
                } else {
                    val parsed = MoneyFormatter.parseEuroToCents(input)
                    if (parsed == null) {
                        showError = true
                    } else {
                        onSave(parsed)
                    }
                }
            }) {
                Text("Speichern")
            }
        },
        dismissButton = {
            Row {
                if (currentBudgetCents != null) {
                    TextButton(onClick = { onSave(null) }) {
                        Text("Entfernen", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Abbrechen")
                }
            }
        }
    )
}
