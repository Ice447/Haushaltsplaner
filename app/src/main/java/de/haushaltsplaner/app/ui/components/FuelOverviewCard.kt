package de.haushaltsplaner.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.haushaltsplaner.app.domain.DateFormatter
import de.haushaltsplaner.app.domain.FuelAnalytics
import de.haushaltsplaner.app.domain.FuelCalculator
import de.haushaltsplaner.app.domain.MoneyFormatter
import java.util.Locale

@Composable
fun FuelOverviewCard(
    analytics: FuelAnalytics,
    vehicleName: String = "",
    showConsumption: Boolean = true,
    showCostPer100Km: Boolean = true,
    showOdometerGraph: Boolean = true,
    modifier: Modifier = Modifier
) {
    var chartMode by remember { mutableIntStateOf(0) } // 0 = km, 1 = Verbrauch, 2 = €/100 km

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalGasStation,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = vehicleName.ifBlank { "Tanken & Verbrauch" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (analytics.latestOdometerKm != null) {
                        Text(
                            text = buildString {
                                append("Stand: ${FuelCalculator.formatKm(analytics.latestOdometerKm)}")
                                analytics.averagePricePerUnitCents?.let {
                                    append(" · Ø ${MoneyFormatter.formatCents(it)}/${analytics.primaryUnit}")
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (analytics.entryCount == 0) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Noch keine Tankbuchungen vorhanden. Wähle beim Eintragen die Kategorie „Tanken“, um Verbrauch, Kosten/100 km und Kilometerstand automatisch zu verfolgen.",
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

                if (analytics.detectedGapCount > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    val gapWord = if (analytics.detectedGapCount == 1) "Lücke" else "Lücken"
                    Text(
                        text = "${analytics.detectedGapCount} $gapWord im Kilometerstand automatisch erkannt & für Ø ignoriert.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (analytics.averageConsumptionPer100Km == null && (showConsumption || showCostPer100Km)) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Trage die gefahrene Strecke oder mindestens 2 Tankvorgänge mit Kilometerstand ein (auch Teilbetankungen).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (showOdometerGraph && (analytics.odometerPoints.isNotEmpty() || analytics.intervalPoints.isNotEmpty())) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = chartMode == 0,
                            onClick = { chartMode = 0 },
                            label = { Text("Kilometer") }
                        )
                        FilterChip(
                            selected = chartMode == 1,
                            onClick = { chartMode = 1 },
                            enabled = analytics.intervalPoints.isNotEmpty(),
                            label = { Text("Verbrauch") }
                        )
                        FilterChip(
                            selected = chartMode == 2,
                            onClick = { chartMode = 2 },
                            enabled = analytics.intervalPoints.isNotEmpty(),
                            label = { Text("€/100 km") }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    when (chartMode) {
                        0 -> if (analytics.odometerPoints.isNotEmpty()) {
                            MetricLineChart(
                                points = analytics.odometerPoints.mapIndexed { idx, pt ->
                                    val prevOdo = analytics.odometerPoints.getOrNull(idx - 1)?.odometerKm
                                    val deltaText = if (prevOdo != null && pt.odometerKm > prevOdo) {
                                        "+${FuelCalculator.formatKm(pt.odometerKm - prevOdo)}"
                                    } else null
                                    val detail = listOfNotNull(deltaText, pt.fuelType?.label)
                                        .joinToString(" · ")
                                        .ifBlank { null }
                                    LineChartPoint(
                                        value = pt.odometerKm.toFloat(),
                                        label = DateFormatter.formatDate(pt.dateEpochDay),
                                        detail = detail
                                    )
                                },
                                lineColor = MaterialTheme.colorScheme.primary,
                                valueFormatter = { v -> FuelCalculator.formatKm(v.toInt()) }
                            )
                        }
                        1 -> if (analytics.intervalPoints.isNotEmpty()) {
                            MetricLineChart(
                                points = analytics.intervalPoints.map { pt ->
                                    val detail = buildList {
                                        add(FuelCalculator.formatKm(pt.distanceKm))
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
                                        add(FuelCalculator.formatKm(pt.distanceKm))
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
