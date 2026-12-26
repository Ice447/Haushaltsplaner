package de.haushaltsplaner.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.haushaltsplaner.app.data.DashboardConfig
import de.haushaltsplaner.app.data.UserPreferences
import de.haushaltsplaner.app.data.db.CategoryEntity
import de.haushaltsplaner.app.data.model.DashboardWidget
import de.haushaltsplaner.app.data.model.FuelType
import de.haushaltsplaner.app.data.model.TransactionType
import de.haushaltsplaner.app.domain.FuelAnalytics
import de.haushaltsplaner.app.domain.FuelCalculator
import de.haushaltsplaner.app.domain.MoneyFormatter
import de.haushaltsplaner.app.ui.components.CategoryIconBadge

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FuelSettingsScreen(
    preferences: UserPreferences,
    categories: List<CategoryEntity>,
    fuelAnalytics: FuelAnalytics,
    onSetFuelTrackingEnabled: (Boolean) -> Unit,
    onSetDefaultFuelType: (FuelType) -> Unit,
    onSetVehicleName: (String) -> Unit,
    onUpdateDashboardConfig: ((DashboardConfig) -> DashboardConfig) -> Unit,
    onSetCategoryFuelFlag: (Long, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val config = preferences.dashboardConfig
    val expenseCategories = remember(categories) {
        categories.filter { it.type == TransactionType.EXPENSE && !it.isArchived }
    }
    var vehicleNameInput by remember(preferences.vehicleName) {
        mutableStateOf(preferences.vehicleName)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tanken & Fahrzeug") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "stats") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = preferences.vehicleName.ifBlank { "Fahrzeug-Auswertung" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (fuelAnalytics.entryCount == 0) {
                                "Noch keine Tankbuchungen erfasst. Wähle beim Eintragen die Kategorie „Tanken“."
                            } else {
                                buildString {
                                    append("${fuelAnalytics.entryCount} Tankvorgänge")
                                    if (fuelAnalytics.totalTrackedKm > 0) {
                                        append(" · ${FuelCalculator.formatKm(fuelAnalytics.totalTrackedKm)}")
                                    }
                                    fuelAnalytics.averageConsumptionPer100Km?.let {
                                        append(" · Ø ${FuelCalculator.formatConsumption(it, fuelAnalytics.primaryUnit)}")
                                    }
                                    fuelAnalytics.averageCostPer100KmCents?.let {
                                        append(" · ${MoneyFormatter.formatCents(it)}/100 km")
                                    }
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "general") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tank-Tracking aktiv",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Zusatzfelder bei Tank-Kategorien anzeigen",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.fuelTrackingEnabled,
                                onCheckedChange = onSetFuelTrackingEnabled
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                        OutlinedTextField(
                            value = vehicleNameInput,
                            onValueChange = {
                                vehicleNameInput = it
                                onSetVehicleName(it)
                            },
                            label = { Text("Fahrzeugname (optional)") },
                            placeholder = { Text("z. B. VW Golf 8") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Column {
                            Text(
                                text = "Standard-Kraftstofftyp",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FuelType.entries.forEach { ft ->
                                    FilterChip(
                                        selected = preferences.defaultFuelType == ft,
                                        onClick = { onSetDefaultFuelType(ft) },
                                        label = { Text(ft.label) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "overview-options") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    val isCardVisible = DashboardWidget.FUEL_OVERVIEW !in config.hiddenWidgets
                    FuelToggleRow(
                        title = "Tank-Karte in der Übersicht",
                        subtitle = "Zeigt Verbrauch, Kosten und Graph auf der Startseite",
                        checked = isCardVisible,
                        onCheckedChange = {
                            onUpdateDashboardConfig { current -> current.toggleWidget(DashboardWidget.FUEL_OVERVIEW) }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    FuelToggleRow(
                        title = "Ø Verbrauch auf 100 km",
                        subtitle = "Durchschnittsverbrauch aus Volltankungen",
                        checked = config.showFuelConsumption,
                        onCheckedChange = { checked ->
                            onUpdateDashboardConfig { it.copy(showFuelConsumption = checked) }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    FuelToggleRow(
                        title = "Kosten pro 100 km",
                        subtitle = "Berechnete Kraftstoffkosten je 100 km",
                        checked = config.showFuelCostPer100Km,
                        onCheckedChange = { checked ->
                            onUpdateDashboardConfig { it.copy(showFuelCostPer100Km = checked) }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    FuelToggleRow(
                        title = "Strecke- & Verbrauchs-Graph",
                        subtitle = "Verlauf von Strecke, Verbrauch & Kosten/100 km",
                        checked = config.showOdometerGraph,
                        onCheckedChange = { checked ->
                            onUpdateDashboardConfig { it.copy(showOdometerGraph = checked) }
                        }
                    )
                }
            }

            item(key = "categories") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)) {
                        Text(
                            text = "Tank-Kategorien",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Text(
                            text = "Bei diesen Kategorien erscheinen die Tank-Zusatzfelder beim Eintragen.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        expenseCategories.forEachIndexed { index, cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryIconBadge(category = cat, sizeDp = 36)
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 12.dp)
                                )
                                Switch(
                                    checked = cat.isFuelCategory,
                                    onCheckedChange = { onSetCategoryFuelFlag(cat.id, it) }
                                )
                            }
                            if (index < expenseCategories.lastIndex) {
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
}

@Composable
private fun FuelToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
