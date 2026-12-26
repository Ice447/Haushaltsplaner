package de.haushaltsplaner.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.haushaltsplaner.app.data.db.CategoryEntity
import de.haushaltsplaner.app.data.db.TransactionEntity
import de.haushaltsplaner.app.data.model.TransactionType
import de.haushaltsplaner.app.domain.DateFormatter
import de.haushaltsplaner.app.domain.MoneyFormatter
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    existing: TransactionEntity?,
    defaultMonth: YearMonth,
    categories: List<CategoryEntity>,
    autoFocusAmount: Boolean = true,
    defaultTransactionType: TransactionType = TransactionType.EXPENSE,
    onDismiss: () -> Unit,
    onSave: (TransactionEntity) -> Unit,
    onDelete: (TransactionEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val amountFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val initialDate = remember(existing, defaultMonth) {
        if (existing != null) {
            LocalDate.ofEpochDay(existing.dateEpochDay)
        } else {
            val today = LocalDate.now()
            if (YearMonth.from(today) == defaultMonth) today else defaultMonth.atDay(1)
        }
    }

    var type by remember(existing, defaultTransactionType) {
        mutableStateOf(existing?.type ?: defaultTransactionType)
    }
    var amountText by remember(existing) {
        mutableStateOf(existing?.let { MoneyFormatter.formatInputCents(it.amountCents) } ?: "")
    }
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var selectedDate by remember(existing, defaultMonth) { mutableStateOf(initialDate) }
    var selectedCategoryId by remember(existing) { mutableStateOf(existing?.categoryId) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showAmountError by remember { mutableStateOf(false) }

    val availableCategories = remember(categories, type, existing) {
        categories.filter { cat ->
            cat.type == type && (!cat.isArchived || cat.id == existing?.categoryId)
        }
    }

    LaunchedEffect(availableCategories) {
        if (availableCategories.isNotEmpty() && availableCategories.none { it.id == selectedCategoryId }) {
            selectedCategoryId = availableCategories.first().id
        }
    }

    LaunchedEffect(existing, autoFocusAmount) {
        if (existing == null && autoFocusAmount) {
            delay(120)
            runCatching { amountFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    if (showDatePicker) {
        val initialMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Übernehmen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Abbrechen")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .consumeBottomSheetUpwardOverscroll()
                .imePadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            overscrollEffect = null
        ) {
            item(key = "header") {
                Text(
                    text = if (existing == null) "Neue Buchung" else "Buchung bearbeiten",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (existing?.recurringRuleId != null) {
                item(key = "recurring-info") {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Änderungen gelten nur für diese einzelne Monatsbuchung.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            item(key = "type") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TransactionType.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = type == option,
                            onClick = { type = option },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = TransactionType.entries.size
                            )
                        ) {
                            Text(option.label)
                        }
                    }
                }
            }

            item(key = "amount") {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        showAmountError = false
                    },
                    label = { Text("Betrag (€)") },
                    placeholder = { Text("z. B. 49,90") },
                    singleLine = true,
                    isError = showAmountError,
                    supportingText = if (showAmountError) {
                        { Text("Bitte einen gültigen Betrag größer als 0 eingeben.") }
                    } else null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    suffix = { Text("€") },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(amountFocusRequester)
                )
            }

            item(key = "categories") {
                Column {
                    Text(
                        text = "Kategorie",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableCategories.forEach { category ->
                            val isSelected = category.id == selectedCategoryId
                            val catColor = CategoryIcons.colorFromArgb(category.colorArgb)
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedCategoryId = category.id },
                                label = { Text(category.name) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = CategoryIcons.iconFor(category.iconKey),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (isSelected) catColor else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = catColor.copy(alpha = 0.16f),
                                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                    }
                }
            }

            item(key = "title") {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Beschreibung (optional)") },
                    placeholder = { Text("z. B. Wocheneinkauf Rewe") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item(key = "date") {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Datum: ${DateFormatter.formatDate(selectedDate)}")
                }
            }

            item(key = "note") {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notiz (optional)") },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item(key = "actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (existing != null) {
                        OutlinedButton(
                            onClick = { onDelete(existing) },
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Löschen"
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val cents = MoneyFormatter.parseEuroToCents(amountText)
                            val catId = selectedCategoryId
                            if (cents == null || catId == null) {
                                showAmountError = cents == null
                                return@Button
                            }
                            val ymKey = DateFormatter.formatYearMonthKey(YearMonth.from(selectedDate))
                            val saved = TransactionEntity(
                                id = existing?.id ?: 0L,
                                title = title.trim(),
                                amountCents = cents,
                                type = type,
                                categoryId = catId,
                                dateEpochDay = selectedDate.toEpochDay(),
                                yearMonth = ymKey,
                                note = note.trim(),
                                recurringRuleId = existing?.recurringRuleId,
                                occurrenceKey = existing?.occurrenceKey,
                                isSkipped = false,
                                isManuallyEdited = existing != null &&
                                    (existing.recurringRuleId != null || existing.isManuallyEdited)
                            )
                            onSave(saved)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(
                            text = "Speichern",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
