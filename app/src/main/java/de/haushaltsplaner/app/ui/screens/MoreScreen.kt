package de.haushaltsplaner.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.haushaltsplaner.app.BuildConfig
import de.haushaltsplaner.app.data.UserPreferences
import de.haushaltsplaner.app.data.model.DashboardWidget
import de.haushaltsplaner.app.domain.MoneyFormatter

@Composable
fun MoreScreen(
    overallBudgetCents: Long?,
    preferences: UserPreferences,
    onOpenThemeSettings: () -> Unit,
    onOpenDashboardCustomize: () -> Unit,
    onSetOverallBudget: (Long?) -> Unit,
    onOpenCategories: () -> Unit,
    onOpenFuelSettings: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showBudgetDialog by remember { mutableStateOf(false) }

    if (showBudgetDialog) {
        OverallBudgetDialog(
            currentBudgetCents = overallBudgetCents,
            currencySymbol = preferences.currency.symbol,
            onDismiss = { showBudgetDialog = false },
            onSave = {
                onSetOverallBudget(it)
                showBudgetDialog = false
            }
        )
    }

    val visibleCount = preferences.dashboardConfig.visibleWidgets().size
    val totalCount = DashboardWidget.entries.size
    val themeSummary = buildString {
        append(preferences.themeMode.label)
        append(" · ")
        if (preferences.dynamicColor) append("Material You") else append(preferences.colorPalette.label)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Mehr",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                MenuRow(
                    icon = Icons.Rounded.Palette,
                    title = "Design & Themes",
                    subtitle = themeSummary,
                    onClick = onOpenThemeSettings
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
                MenuRow(
                    icon = Icons.Rounded.Tune,
                    title = "Übersicht anpassen",
                    subtitle = "$visibleCount von $totalCount Karten aktiv",
                    onClick = onOpenDashboardCustomize
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                MenuRow(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "Gesamt-Monatsbudget",
                    subtitle = overallBudgetCents?.let { MoneyFormatter.formatCents(it) }
                        ?: "Nicht festgelegt",
                    onClick = { showBudgetDialog = true }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
                MenuRow(
                    icon = Icons.Rounded.Category,
                    title = "Kategorien & Budgets",
                    subtitle = "Eigene Kategorien, Icons und Limits verwalten",
                    onClick = onOpenCategories
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
                MenuRow(
                    icon = Icons.Rounded.LocalGasStation,
                    title = "Tanken & Fahrzeug",
                    subtitle = if (preferences.fuelTrackingEnabled) {
                        preferences.vehicleName.ifBlank { "Kraftstoff, Verbrauch & Kilometer-Graph" }
                    } else {
                        "Deaktiviert"
                    },
                    onClick = onOpenFuelSettings
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
                MenuRow(
                    icon = Icons.Rounded.BarChart,
                    title = "Statistiken",
                    subtitle = "6-Monats-Verlauf, Jahr & Fahrzeug",
                    onClick = onOpenStatistics
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                MenuRow(
                    icon = Icons.Rounded.Settings,
                    title = "App-Einstellungen",
                    subtitle = "Gesten, Tastatur, Währung, Animationen & mehr",
                    onClick = onOpenAppSettings
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
                MenuRow(
                    icon = Icons.Rounded.CloudDone,
                    title = "Backup, WebDAV & Export",
                    subtitle = "Lokales JSON, OpenCloud/WebDAV & CSV-Export",
                    onClick = onOpenBackup
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Haushaltsplaner v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Lokal gespeichert · optionales Self-Hosted WebDAV-Backup",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun OverallBudgetDialog(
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
                    onValueChange = { input = it },
                    label = { Text("Monatsbudget ($currencySymbol)") },
                    placeholder = { Text("z. B. 1800") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    suffix = { Text(currencySymbol) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = if (input.isBlank()) null else MoneyFormatter.parseEuroToCents(input)
                onSave(value)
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
