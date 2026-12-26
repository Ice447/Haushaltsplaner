package de.haushaltsplaner.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.haushaltsplaner.app.domain.DateFormatter
import de.haushaltsplaner.app.domain.FuelAnalytics
import de.haushaltsplaner.app.domain.FuelCalculator
import de.haushaltsplaner.app.domain.MoneyFormatter
import de.haushaltsplaner.app.ui.theme.LocalAppCurrency
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FuelOverviewCard(
    analytics: FuelAnalytics,
    vehicleName: String = "",
    showConsumption: Boolean = true,
    showCostPer100Km: Boolean = true,
    showOdometerGraph: Boolean = true,
    onHeaderClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val currencySymbol = LocalAppCurrency.current.symbol
    var chartMode by remember { mutableIntStateOf(0) } // 0 = Strecke, 1 = Verbrauch, 2 = Kosten/100 km
    // Fall back gracefully if the selected chart mode has no data points after an edit/deletion.
    val effectiveMode = when {
        chartMode == 0 && analytics.tripPoints.isNotEmpty() -> 0
        chartMode in 1..2 && analytics.intervalPoints.isNotEmpty() -> chartMode
        analytics.tripPoints.isNotEmpty() -> 0
        else -> 1
    }
    val cumulativePoints = remember(analytics.tripPoints, analytics.primaryUnit) {
        var cumulativeKm = 0.0
        analytics.tripPoints.map { pt ->
            cumulativeKm += pt.tripKm
            val detail = buildList {
                add("+${FuelCalculator.formatTripKmTenths((pt.tripKm * 10.0).roundToInt())}")
                pt.quantityLiters?.let {
                    add(String.format(Locale.GERMANY, "%.2f %s", it, pt.fuelType?.unit ?: analytics.primaryUnit))
                }
                pt.consumptionPer100Km?.let {
                    add(FuelCalculator.formatConsumption(it, pt.fuelType?.unit ?: analytics.primaryUnit))
                }
                pt.fuelType?.label?.let { add(it) }
            }.joinToString(" · ")
            LineChartPoint(
                value = cumulativeKm.toFloat(),
                label = DateFormatter.formatDate(pt.dateEpochDay),
                detail = detail
            )
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            val subtitle = if (analytics.entryCount > 0) {
                buildList {
                    if (analytics.totalTrackedKm > 0) add("Erfasst: ${FuelCalculator.formatKm(analytics.totalTrackedKm)}")
                    analytics.averageTripKm?.let { add("Ø ${FuelCalculator.formatKm(it)}/Tank") }
                    analytics.averagePricePerUnitCents?.let { add("Ø ${MoneyFormatter.formatCents(it)}/${analytics.primaryUnit}") }
                }.joinToString(" · ").ifBlank { null }
            } else null

            DashboardCardHeader(
                title = vehicleName.ifBlank { "Tanken & Verbrauch" },
                subtitle = subtitle,
                leadingIcon = Icons.Rounded.LocalGasStation,
                onClick = onHeaderClick
            )

            if (analytics.entryCount == 0) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Noch keine Tankbuchungen vorhanden. Wähle beim Eintragen die Kategorie „Tanken“, um Verbrauch, Kosten/100 km und gefahrene Strecke automatisch zu verfolgen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (showConsumption || showCostPer100Km) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (showConsumption) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Ø Verbrauch",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val prefix = if (analytics.isEstimatedFromPartialRefuels) "≈ " else ""
                                    Text(
                                        text = analytics.averageConsumptionPer100Km?.let {
                                            "$prefix${FuelCalculator.formatConsumption(it, analytics.primaryUnit)}"
                                        } ?: "–",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (showCostPer100Km) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Kosten / 100 km",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val prefix = if (analytics.isEstimatedFromPartialRefuels) "≈ " else ""
                                    Text(
                                        text = analytics.averageCostPer100KmCents?.let {
                                            "$prefix${MoneyFormatter.formatCents(it)}"
                                        } ?: "–",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (analytics.isEstimatedFromPartialRefuels) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Schätzwert aus Teilbetankungen (genauere Werte bei Volltankung).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (analytics.averageConsumptionPer100Km == null && (showConsumption || showCostPer100Km)) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Trage Menge und gefahrene Kilometer ein, um Verbrauch & Kosten/100 km zu berechnen.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (showOdometerGraph && (analytics.tripPoints.isNotEmpty() || analytics.intervalPoints.isNotEmpty())) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = effectiveMode == 0,
                            onClick = { chartMode = 0 },
                            enabled = analytics.tripPoints.isNotEmpty(),
                            label = { Text("Strecke (km)") }
                        )
                        FilterChip(
                            selected = effectiveMode == 1,
                            onClick = { chartMode = 1 },
                            enabled = analytics.intervalPoints.isNotEmpty(),
                            label = { Text("Verbrauch") }
                        )
                        FilterChip(
                            selected = effectiveMode == 2,
                            onClick = { chartMode = 2 },
                            enabled = analytics.intervalPoints.isNotEmpty(),
                            label = { Text("$currencySymbol/100 km") }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    when (effectiveMode) {
                        0 -> if (cumulativePoints.isNotEmpty()) {
                            MetricLineChart(
                                points = cumulativePoints,
                                lineColor = MaterialTheme.colorScheme.primary,
                                valueFormatter = { v -> FuelCalculator.formatKm(v.roundToInt()) }
                            )
                        }
                        1 -> if (analytics.intervalPoints.isNotEmpty()) {
                            MetricLineChart(
                                points = analytics.intervalPoints.map { pt ->
                                    val detail = buildList {
                                        add(FuelCalculator.formatKm(pt.distanceKm.roundToInt()))
                                        add("${MoneyFormatter.formatCents(pt.costPer100KmCents)}/100 km")
                                        pt.pricePerUnitCents?.let {
                                            add("${MoneyFormatter.formatCents(it)}/${pt.unit}")
                                        }
                                    }.joinToString(" · ")
                                    LineChartPoint(
                                        value = pt.consumptionPer100Km.toFloat(),
                                        label = DateFormatter.formatDate(pt.dateEpochDay),
                                        detail = detail
                                    )
                                },
                                lineColor = MaterialTheme.colorScheme.tertiary,
                                valueFormatter = { v ->
                                    "${String.format(Locale.GERMANY, "%.2f", v)} ${analytics.primaryUnit}/100 km"
                                }
                            )
                        }
                        2 -> if (analytics.intervalPoints.isNotEmpty()) {
                            MetricLineChart(
                                points = analytics.intervalPoints.map { pt ->
                                    val detail = buildList {
                                        add(FuelCalculator.formatKm(pt.distanceKm.roundToInt()))
                                        add(FuelCalculator.formatConsumption(pt.consumptionPer100Km, pt.unit))
                                        pt.pricePerUnitCents?.let {
                                            add("${MoneyFormatter.formatCents(it)}/${pt.unit}")
                                        }
                                    }.joinToString(" · ")
                                    LineChartPoint(
                                        value = pt.costPer100KmCents / 100f,
                                        label = DateFormatter.formatDate(pt.dateEpochDay),
                                        detail = detail
                                    )
                                },
                                lineColor = MaterialTheme.colorScheme.secondary,
                                valueFormatter = { v ->
                                    "${MoneyFormatter.formatCents((v * 100f).toLong())}/100 km"
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
