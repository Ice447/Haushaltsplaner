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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.haushaltsplaner.app.data.db.CategoryEntity
import de.haushaltsplaner.app.data.db.RecurringRuleEntity
import de.haushaltsplaner.app.data.model.CustomIntervalUnit
import de.haushaltsplaner.app.data.model.RecurrenceFrequency
import de.haushaltsplaner.app.data.model.TransactionType
import de.haushaltsplaner.app.domain.DateFormatter
import de.haushaltsplaner.app.domain.MoneyFormatter
import de.haushaltsplaner.app.domain.RecurringSchedule
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecurringEditorSheet(
    existing: RecurringRuleEntity?,
    categories: List<CategoryEntity>,
    currencySymbol: String = "€",
    onDismiss: () -> Unit,
    onSave: (RecurringRuleEntity) -> Unit,
    onDelete: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember(existing) { mutableStateOf(existing?.type ?: TransactionType.EXPENSE) }
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var amountText by remember(existing) {
        mutableStateOf(existing?.let { MoneyFormatter.formatInputCents(it.amountCents) } ?: "")
    }
    var selectedCategoryId by remember(existing) { mutableStateOf(existing?.categoryId) }
    var frequency by remember(existing) {
        mutableStateOf(existing?.frequency ?: RecurrenceFrequency.MONTHLY)
    }
    var customCountText by remember(existing) {
        mutableStateOf(
            if (existing != null && existing.frequency == RecurrenceFrequency.CUSTOM) {
                existing.customIntervalCount.coerceAtLeast(1).toString()
            } else {
                "2"
            }
        )
    }
    var customUnit by remember(existing) {
        mutableStateOf(existing?.customIntervalUnit ?: CustomIntervalUnit.MONTHS)
    }
    var customCountError by remember { mutableStateOf(false) }
    var dayOfMonth by remember(existing) {
        mutableIntStateOf(existing?.dayOfMonth ?: LocalDate.now().dayOfMonth)
    }
    var dayText by remember(existing) {
        mutableStateOf((existing?.dayOfMonth ?: LocalDate.now().dayOfMonth).toString())
    }
    var startDate by remember(existing) {
        mutableStateOf(existing?.let { LocalDate.ofEpochDay(it.startDateEpochDay) } ?: LocalDate.now())
    }
    var hasEndDate by remember(existing) { mutableStateOf(existing?.endDateEpochDay != null) }
    var endDate by remember(existing) {
        mutableStateOf(
            existing?.endDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now().plusYears(1)
        )
    }
    var isActive by remember(existing) { mutableStateOf(existing?.isActive ?: true) }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }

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

    if (showDeleteConfirm && existing != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Vorlage löschen?") },
            text = {
                Text("Die wiederkehrende Regel „${existing.title}“ wird entfernt. Bereits gebuchte vergangene Monate bleiben erhalten.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(existing.id)
                    }
                ) {
                    Text("Löschen", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    if (showStartDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        val picked = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        startDate = picked
                        if (existing == null) {
                            dayOfMonth = picked.dayOfMonth
                            dayText = picked.dayOfMonth.toString()
                        }
                    }
                    showStartDatePicker = false
                }) { Text("Übernehmen") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Abbrechen") }
            }
        ) { DatePicker(state = state) }
    }

    if (showEndDatePicker) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = endDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        endDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showEndDatePicker = false
                }) { Text("Übernehmen") }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) { Text("Abbrechen") }
            }
        ) { DatePicker(state = state) }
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
                    text = if (existing == null) "Neuer Dauerposten" else "Dauerposten bearbeiten",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (existing != null) {
                item(key = "edit-info") {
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
                                text = "Änderungen aktualisieren alle automatisch erstellten Buchungen dieser Regel (manuell bearbeitete Monate bleiben erhalten).",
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

            item(key = "title") {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        titleError = false
                    },
                    label = { Text("Bezeichnung") },
                    placeholder = { Text("z. B. Miete, Internet, Gehalt") },
                    singleLine = true,
                    isError = titleError,
                    supportingText = if (titleError) { { Text("Bitte eine Bezeichnung eingeben.") } } else null,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item(key = "amount") {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        amountError = false
                    },
                    label = { Text("Betrag ($currencySymbol)") },
                    singleLine = true,
                    isError = amountError,
                    supportingText = if (amountError) { { Text("Bitte einen gültigen Betrag eingeben.") } } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    suffix = { Text(currencySymbol) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item(key = "category") {
                Column {
                    Text(
                        text = "Kategorie",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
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
                                    selectedContainerColor = catColor.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }
            }

            item(key = "frequency") {
                Column {
                    Text(
                        text = "Rhythmus",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RecurrenceFrequency.entries.forEach { option ->
                            FilterChip(
                                selected = frequency == option,
                                onClick = { frequency = option },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }
            }

            if (frequency == RecurrenceFrequency.CUSTOM) {
                item(key = "custom-interval") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = customCountText,
                                onValueChange = { raw ->
                                    customCountText = raw.filter { it.isDigit() }.take(3)
                                    customCountError = false
                                },
                                label = { Text("Alle …") },
                                placeholder = { Text("z. B. 2") },
                                singleLine = true,
                                isError = customCountError,
                                supportingText = if (customCountError) {
                                    { Text("Bitte eine Zahl zwischen 1 und 365 eingeben.") }
                                } else null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CustomIntervalUnit.entries.forEach { unit ->
                                    FilterChip(
                                        selected = customUnit == unit,
                                        onClick = { customUnit = unit },
                                        label = { Text(unit.pluralLabel) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (RecurringSchedule.usesDayOfMonth(frequency, customUnit)) {
                item(key = "day-of-month") {
                    OutlinedTextField(
                        value = dayText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(2)
                            dayText = digits
                            digits.toIntOrNull()?.let { d ->
                                dayOfMonth = d.coerceIn(1, 31)
                            }
                        },
                        label = { Text("Buchungstag im Monat (1–31)") },
                        supportingText = { Text("In kürzeren Monaten automatisch am letzten Tag.") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "start-date") {
                OutlinedButton(
                    onClick = { showStartDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Startdatum: ${DateFormatter.formatDate(startDate)}")
                }
            }

            item(key = "has-end-date") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enddatum festlegen", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = hasEndDate, onCheckedChange = { hasEndDate = it })
                }
            }

            if (hasEndDate) {
                item(key = "end-date") {
                    OutlinedButton(
                        onClick = { showEndDatePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enddatum: ${DateFormatter.formatDate(endDate)}")
                    }
                }
            }

            item(key = "active") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Aktiv", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }

            item(key = "note") {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notiz (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item(key = "actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (existing != null) {
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Löschen")
                        }
                    }
                    Button(
                        onClick = {
                            val trimmedTitle = title.trim()
                            val cents = MoneyFormatter.parseEuroToCents(amountText)
                            val catId = selectedCategoryId
                            val parsedCustomCount = customCountText.toIntOrNull()
                            val isCustomInvalid = frequency == RecurrenceFrequency.CUSTOM &&
                                (parsedCustomCount == null || parsedCustomCount !in 1..365)
                            if (trimmedTitle.isEmpty() || cents == null || catId == null || isCustomInvalid) {
                                titleError = trimmedTitle.isEmpty()
                                amountError = cents == null
                                customCountError = isCustomInvalid
                                return@Button
                            }
                            val validDay = (dayText.toIntOrNull() ?: dayOfMonth).coerceIn(1, 31)
                            val finalEndDay = if (hasEndDate && !endDate.isBefore(startDate)) {
                                endDate.toEpochDay()
                            } else {
                                null
                            }
                            onSave(
                                RecurringRuleEntity(
                                    id = existing?.id ?: 0L,
                                    title = trimmedTitle,
                                    amountCents = cents,
                                    type = type,
                                    categoryId = catId,
                                    frequency = frequency,
                                    dayOfMonth = validDay,
                                    startDateEpochDay = startDate.toEpochDay(),
                                    endDateEpochDay = finalEndDay,
                                    isActive = isActive,
                                    note = note.trim(),
                                    customIntervalCount = if (frequency == RecurrenceFrequency.CUSTOM) {
                                        parsedCustomCount!!.coerceIn(1, 365)
                                    } else {
                                        1
                                    },
                                    customIntervalUnit = if (frequency == RecurrenceFrequency.CUSTOM) {
                                        customUnit
                                    } else {
                                        CustomIntervalUnit.MONTHS
                                    }
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Speichern", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
