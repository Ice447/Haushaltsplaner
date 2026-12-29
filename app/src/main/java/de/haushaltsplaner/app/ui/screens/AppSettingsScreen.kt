package de.haushaltsplaner.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.haushaltsplaner.app.data.UserPreferences
import de.haushaltsplaner.app.data.model.AnimationSpeed
import de.haushaltsplaner.app.data.model.AppCurrency
import de.haushaltsplaner.app.data.model.StartTab
import de.haushaltsplaner.app.data.model.TransactionType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AppSettingsScreen(
    preferences: UserPreferences,
    onUpdatePreferences: ((UserPreferences) -> UserPreferences) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("App settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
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
            item(key = "input-header") {
                Text(
                    text = "Input & gestures",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item(key = "input") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    SettingsSwitchRow(
                        title = "Swipe up for new transaction",
                        subtitle = "Swipe up from the bottom bar or the + button",
                        checked = preferences.swipeUpToAddEnabled,
                        onCheckedChange = { checked ->
                            onUpdatePreferences { it.copy(swipeUpToAddEnabled = checked) }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    SettingsSwitchRow(
                        title = "Focus amount & open keyboard",
                        subtitle = "Automatically focuses the amount field for new entries",
                        checked = preferences.autoFocusAmountEnabled,
                        onCheckedChange = { checked ->
                            onUpdatePreferences { it.copy(autoFocusAmountEnabled = checked) }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Default type for new transactions",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            TransactionType.entries.forEachIndexed { idx, type ->
                                SegmentedButton(
                                    selected = preferences.defaultTransactionType == type,
                                    onClick = {
                                        onUpdatePreferences { it.copy(defaultTransactionType = type) }
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = TransactionType.entries.size
                                    )
                                ) {
                                    Text(type.label)
                                }
                            }
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    SettingsSwitchRow(
                        title = "Confirm before deleting",
                        subtitle = "Ask before removing a transaction",
                        checked = preferences.confirmBeforeDelete,
                        onCheckedChange = { checked ->
                            onUpdatePreferences { it.copy(confirmBeforeDelete = checked) }
                        }
                    )
                }
            }

            item(key = "display-header") {
                Text(
                    text = "Display & behavior",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item(key = "display") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Start screen",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            StartTab.entries.forEachIndexed { idx, tab ->
                                SegmentedButton(
                                    selected = preferences.startTab == tab,
                                    onClick = { onUpdatePreferences { it.copy(startTab = tab) } },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = StartTab.entries.size
                                    )
                                ) {
                                    Text(tab.label)
                                }
                            }
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Currency",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AppCurrency.entries.forEach { curr ->
                                FilterChip(
                                    selected = preferences.currency == curr,
                                    onClick = { onUpdatePreferences { it.copy(currency = curr) } },
                                    label = { Text(curr.label) }
                                )
                            }
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Page transition animation",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            AnimationSpeed.entries.forEachIndexed { idx, speed ->
                                SegmentedButton(
                                    selected = preferences.animationSpeed == speed,
                                    onClick = {
                                        onUpdatePreferences { it.copy(animationSpeed = speed) }
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = AnimationSpeed.entries.size
                                    )
                                ) {
                                    Text(speed.label)
                                }
                            }
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    SettingsSwitchRow(
                        title = "Show daily totals",
                        subtitle = "Display the balance per day in the transaction list",
                        checked = preferences.showDailyTotals,
                        onCheckedChange = { checked ->
                            onUpdatePreferences { it.copy(showDailyTotals = checked) }
                        }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    )
                    SettingsSwitchRow(
                        title = "Haptic feedback",
                        subtitle = "Subtle vibration for gestures and actions",
                        checked = preferences.hapticFeedbackEnabled,
                        onCheckedChange = { checked ->
                            onUpdatePreferences { it.copy(hapticFeedbackEnabled = checked) }
                        }
                    )
                }
            }
        }
    }
}
