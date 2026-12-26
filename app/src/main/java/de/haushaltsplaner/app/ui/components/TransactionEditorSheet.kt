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
import androidx.compose.material3.Switch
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
import de.haushaltsplaner.app.data.model.FuelType
import de.haushaltsplaner.app.data.model.TransactionType
import de.haushaltsplaner.app.domain.DateFormatter
import de.haushaltsplaner.app.domain.FuelCalculator
import de.haushaltsplaner.app.domain.MoneyFormatter
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    existing: TransactionEntity?,
    defaultMonth: YearMonth,
    categories: List<CategoryEntity>,
    autoFocusAmount: Boolean = true,
    defaultTransactionType: TransactionType = TransactionType.EXPENSE,
    fuelTrackingEnabled: Boolean = true,
    defaultFuelType: FuelType = FuelType.SUPER_E10,
    lastOdometerKm: Int? = null,
    currencySymbol: String = "€",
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

    var fuelType by remember(existing, defaultFuelType) {
        mutableStateOf(existing?.fuelType ?: defaultFuelType)
    }
    var fuelQuantityText by remember(existing) {
        mutableStateOf(existing?.fuelQuantityHundredths?.let { FuelCalculator.formatInputHundredths(it) } ?: "")
    }
    var odometerText by remember(existing) {
        mutableStateOf(existing?.odometerKm?.toString() ?: "")
    }
    var tripDistanceText by remember(existing) {
        mutableStateOf(existing?.tripDistanceTenthsKm?.let { FuelCalculator.formatTripInputTenths(it) } ?: "")
    }
    var isFullTank by remember(existing) {
        mutableStateOf(existing?.isFullTank ?: true)
    }
    var missedPreviousRefuel by remember(existing) {
        mutableStateOf(existing?.missedPreviousRefuel ?: false)
    }

    val availableCategories = remember(categories, type, existing) {
        categories.filter { cat ->
            cat.type == type && (!cat.isArchived || cat.id == existing?.categoryId)
        }
    }

    val selectedCategory = remember(availableCategories, selectedCategoryId) {
        availableCategories.firstOrNull { it.id == selectedCategoryId }
    }
    val hasExistingFuelData = existing != null && (
        existing.fuelType != null || existing.fuelQuantityHundredths != null ||
            existing.odometerKm != null || existing.tripDistanceTenthsKm != null
        )
    val showFuelSection = (fuelTrackingEnabled && selectedCategory?.isFuelCategory == true) || hasExistingFuelData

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
                    suffix = { Text(currencySymbol) },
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

            if (showFuelSection) {
                item(key = "fuel-section") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Tankdaten",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FuelType.entries.forEach { option ->
                                    FilterChip(
                                        selected = fuelType == option,
                                        onClick = { fuelType = option },
                                        label = { Text(option.label) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = fuelQuantityText,
                                    onValueChange = { fuelQuantityText = it },
                                    label = { Text("Menge") },
                                    placeholder = { Text("z. B. 42,5") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Next
                                    ),
                                    suffix = { Text(fuelType.unit) },
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = odometerText,
                                    onValueChange = { raw ->
                                        odometerText = raw.filter { it.isDigit() }.take(7)
                                    },
                                    label = { Text("Kilometerstand") },
                                    placeholder = {
                                        Text(lastOdometerKm?.let { "Zuletzt $it" } ?: "z. B. 124500")
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    ),
                                    suffix = { Text("km") },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            val parsedAmount = MoneyFormatter.parseEuroToCents(amountText)
                            val parsedQty = FuelCalculator.parseDecimalToHundredths(fuelQuantityText)
                            val parsedOdo = odometerText.toIntOrNull()
                            val parsedTripTenths = FuelCalculator.parseTripKmToTenths(tripDistanceText)
                            val autoDeltaKm = if (!missedPreviousRefuel && parsedOdo != null && lastOdometerKm != null && parsedOdo > lastOdometerKm) {
                                parsedOdo - lastOdometerKm
                            } else null

                            OutlinedTextField(
                                value = tripDistanceText,
                                onValueChange = { tripDistanceText = it },
                                label = { Text("Gefahrene km (Trip)") },
                                placeholder = {
                                    Text(
                                        when {
                                            autoDeltaKm != null -> "Auto: ${FuelCalculator.formatKm(autoDeltaKm)}"
                                            else -> "z. B. 500"
                                        }
                                    )
                                },
                                supportingText = {
                                    Text("Tageskilometer mit diesem Tank – genau auch bei Lücken")
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Next
                                ),
                                suffix = { Text("km") },
                                modifier = Modifier.fillMaxWidth()
                            )

                            val effectiveDistanceKm = parsedTripTenths?.let { it / 10.0 } ?: autoDeltaKm?.toDouble()
                            val infoParts = buildList {
                                if (parsedAmount != null && parsedQty != null && parsedQty > 0L) {
                                    val unitPriceCents = (parsedAmount.toDouble() / (parsedQty / 100.0)).roundToLong()
                                    add("${MoneyFormatter.formatCents(unitPriceCents)}/${fuelType.unit}")
                                }
                                if (effectiveDistanceKm != null && effectiveDistanceKm > 0.0 && parsedQty != null && parsedQty > 0L) {
                                    val cons = ((parsedQty / 100.0) / effectiveDistanceKm) * 100.0
                                    if (cons in FuelCalculator.plausibleConsumptionRange(fuelType)) {
                                        add("≈ ${FuelCalculator.formatConsumption(cons, fuelType.unit)}")
                                    }
                                } else if (autoDeltaKm != null) {
                                    add("+${FuelCalculator.formatKm(autoDeltaKm)} seit letztem Tanken")
                                }
                                if (parsedOdo == null && parsedTripTenths != null && lastOdometerKm != null && !missedPreviousRefuel) {
                                    add("→ ca. ${FuelCalculator.formatKm(lastOdometerKm + (parsedTripTenths / 10))}")
                                }
                            }
                            if (infoParts.isNotEmpty()) {
                                Text(
                                    text = infoParts.joinToString(" · "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Voll getankt",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Switch(
                                    checked = isFullTank,
                                    onCheckedChange = { isFullTank = it }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Tankvorgang davor vergessen (Lücke)",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "Startet Verbrauchsberechnung ab hier neu",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = missedPreviousRefuel,
                                    onCheckedChange = { missedPreviousRefuel = it }
                                )
                            }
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
                            val savedFuelQty = if (showFuelSection) {
                                FuelCalculator.parseDecimalToHundredths(fuelQuantityText)
                            } else null
                            val savedOdometer = if (showFuelSection) {
                                odometerText.toIntOrNull()?.takeIf { it > 0 }
                            } else null
                            val savedTripTenths = if (showFuelSection) {
                                FuelCalculator.parseTripKmToTenths(tripDistanceText)
                            } else null
                            val savedFuelType = if (showFuelSection && (savedFuelQty != null || savedOdometer != null || savedTripTenths != null)) {
                                fuelType
                            } else null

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
                                    (existing.recurringRuleId != null || existing.isManuallyEdited),
                                fuelType = savedFuelType,
                                fuelQuantityHundredths = savedFuelQty,
                                odometerKm = savedOdometer,
                                isFullTank = if (showFuelSection) isFullTank else true,
                                tripDistanceTenthsKm = savedTripTenths,
                                missedPreviousRefuel = if (showFuelSection) missedPreviousRefuel else false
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
