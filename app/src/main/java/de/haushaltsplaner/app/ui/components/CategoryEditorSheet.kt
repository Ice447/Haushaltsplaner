package de.haushaltsplaner.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.haushaltsplaner.app.data.db.CategoryEntity
import de.haushaltsplaner.app.data.model.TransactionType
import de.haushaltsplaner.app.domain.MoneyFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoryEditorSheet(
    existing: CategoryEntity?,
    defaultType: TransactionType,
    currencySymbol: String = "€",
    onDismiss: () -> Unit,
    onSave: (CategoryEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var type by remember(existing, defaultType) { mutableStateOf(existing?.type ?: defaultType) }
    var iconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: "category") }
    var colorArgb by remember(existing) {
        mutableLongStateOf(existing?.colorArgb ?: CategoryIcons.colorSwatches.first())
    }
    var budgetText by remember(existing) {
        mutableStateOf(
            existing?.monthlyBudgetCents?.takeIf { it > 0L }?.let { MoneyFormatter.formatInputCents(it) } ?: ""
        )
    }
    var nameError by remember { mutableStateOf(false) }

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
                    text = if (existing == null) "Neue Kategorie" else "Kategorie bearbeiten",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (existing == null) {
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
            }

            item(key = "name") {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = false
                    },
                    label = { Text("Name") },
                    placeholder = { Text("z. B. Haustier") },
                    singleLine = true,
                    isError = nameError,
                    supportingText = if (nameError) { { Text("Bitte einen Namen eingeben.") } } else null,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (type == TransactionType.EXPENSE) {
                item(key = "budget") {
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it },
                        label = { Text("Monatslimit (optional)") },
                        placeholder = { Text("z. B. 400") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        suffix = { Text(currencySymbol) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item(key = "color") {
                Column {
                    Text(
                        text = "Farbe",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryIcons.colorSwatches.forEach { swatch ->
                            val isSelected = swatch == colorArgb
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(CategoryIcons.colorFromArgb(swatch))
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        } else Modifier
                                    )
                                    .clickable { colorArgb = swatch },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Ausgewählt",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "icon") {
                Column {
                    Text(
                        text = "Icon",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val activeColor = CategoryIcons.colorFromArgb(colorArgb)
                        CategoryIcons.all.forEach { option ->
                            val isSelected = option.key == iconKey
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) activeColor.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(1.5.dp, activeColor, RoundedCornerShape(12.dp))
                                        } else Modifier
                                    )
                                    .clickable { iconKey = option.key },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = option.label,
                                    tint = if (isSelected) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "save") {
                Button(
                    onClick = {
                        val trimmed = name.trim()
                        if (trimmed.isEmpty()) {
                            nameError = true
                            return@Button
                        }
                        val budgetCents = if (type == TransactionType.EXPENSE && budgetText.isNotBlank()) {
                            MoneyFormatter.parseEuroToCents(budgetText)
                        } else null

                        onSave(
                            CategoryEntity(
                                id = existing?.id ?: 0L,
                                name = trimmed,
                                type = type,
                                iconKey = iconKey,
                                colorArgb = colorArgb,
                                monthlyBudgetCents = budgetCents,
                                isArchived = existing?.isArchived ?: false,
                                sortOrder = existing?.sortOrder ?: 99
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Speichern", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
