package de.haushaltsplaner.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import de.haushaltsplaner.app.data.backup.AutoBackupInterval
import de.haushaltsplaner.app.data.backup.BackupManager
import de.haushaltsplaner.app.data.backup.RemoteBackupFile
import de.haushaltsplaner.app.data.backup.WebDavAutoBackupRetention
import de.haushaltsplaner.app.data.backup.WebDavAutoBackupScheduler
import de.haushaltsplaner.app.data.backup.WebDavClient
import de.haushaltsplaner.app.data.backup.WebDavConfig
import de.haushaltsplaner.app.data.backup.WebDavPreferencesStore
import de.haushaltsplaner.app.domain.DateFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BackupExportScreen(
    selectedMonth: YearMonth,
    backupManager: BackupManager,
    onDataRestored: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    // WebDAV state
    val webDavStore = remember(context) { WebDavPreferencesStore(context) }
    val webDavClient = remember { WebDavClient() }
    val initialWebDav = remember { webDavStore.load() }

    var serverUrl by remember { mutableStateOf(initialWebDav.serverUrl) }
    var remoteFolder by remember { mutableStateOf(initialWebDav.remoteFolder) }
    var username by remember { mutableStateOf(initialWebDav.username) }
    var password by remember { mutableStateOf(initialWebDav.password) }
    var lastBackupMillis by remember { mutableStateOf(initialWebDav.lastBackupEpochMillis) }
    var lastBackupFileName by remember { mutableStateOf(initialWebDav.lastBackupFileName) }
    var autoBackupInterval by remember { mutableStateOf(initialWebDav.autoBackupInterval) }
    var autoBackupWifiOnly by remember { mutableStateOf(initialWebDav.autoBackupWifiOnly) }
    var autoBackupRetentionCount by remember { mutableStateOf(initialWebDav.autoBackupRetentionCount) }
    var lastAutoBackupMillis by remember { mutableStateOf(initialWebDav.lastAutoBackupEpochMillis) }
    var lastAutoBackupStatus by remember { mutableStateOf(initialWebDav.lastAutoBackupStatus) }

    var passwordVisible by remember { mutableStateOf(false) }
    var showWebDavGuide by remember { mutableStateOf(false) }
    var isWebDavBusy by remember { mutableStateOf(false) }
    var remoteFilesDialogList by remember { mutableStateOf<List<RemoteBackupFile>?>(null) }
    var pendingRemoteRestoreFile by remember { mutableStateOf<RemoteBackupFile?>(null) }

    val buildAndSaveConfig: () -> WebDavConfig = {
        val cfg = WebDavConfig(
            serverUrl = serverUrl.trim(),
            remoteFolder = remoteFolder.trim(),
            username = username.trim(),
            password = password,
            lastBackupEpochMillis = lastBackupMillis,
            lastBackupFileName = lastBackupFileName,
            autoBackupInterval = autoBackupInterval,
            autoBackupWifiOnly = autoBackupWifiOnly,
            autoBackupRetentionCount = autoBackupRetentionCount,
            lastAutoBackupEpochMillis = lastAutoBackupMillis,
            lastAutoBackupStatus = lastAutoBackupStatus
        )
        webDavStore.save(cfg)
        WebDavAutoBackupScheduler.sync(context, cfg)
        cfg
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = backupManager.exportJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Datei konnte nicht geschrieben werden.")
                }
            }.onSuccess {
                snackbarHostState.showSnackbar("JSON-Backup erfolgreich gespeichert.")
            }.onFailure { err ->
                snackbarHostState.showSnackbar("Backup fehlgeschlagen: ${err.message}")
            }
        }
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    val createMonthCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val csv = backupManager.exportMonthCsv(selectedMonth)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Datei konnte nicht geschrieben werden.")
                }
            }.onSuccess {
                snackbarHostState.showSnackbar("Monats-CSV exportiert.")
            }.onFailure { err ->
                snackbarHostState.showSnackbar("Export fehlgeschlagen: ${err.message}")
            }
        }
    }

    val createYearCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val csv = backupManager.exportYearCsv(selectedMonth.year)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("Datei konnte nicht geschrieben werden.")
                }
            }.onSuccess {
                snackbarHostState.showSnackbar("Jahres-CSV exportiert.")
            }.onFailure { err ->
                snackbarHostState.showSnackbar("Export fehlgeschlagen: ${err.message}")
            }
        }
    }

    if (pendingRestoreUri != null) {
        val uriToRestore = pendingRestoreUri!!
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("Backup wiederherstellen?") },
            text = {
                Text("Alle aktuell gespeicherten Buchungen, Fixkosten und Kategorien werden durch das ausgewählte Backup ersetzt.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestoreUri = null
                        scope.launch {
                            runCatching {
                                val raw = withContext(Dispatchers.IO) {
                                    context.contentResolver.openInputStream(uriToRestore)
                                        ?.bufferedReader(Charsets.UTF_8)
                                        ?.use { it.readText() }
                                        ?: error("Datei konnte nicht gelesen werden.")
                                }
                                backupManager.importJson(raw)
                            }.onSuccess {
                                onDataRestored()
                                snackbarHostState.showSnackbar("Backup erfolgreich wiederhergestellt.")
                            }.onFailure { err ->
                                snackbarHostState.showSnackbar("Wiederherstellung fehlgeschlagen: ${err.message}")
                            }
                        }
                    }
                ) {
                    Text("Ersetzen", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    if (remoteFilesDialogList != null) {
        val files = remoteFilesDialogList!!
        AlertDialog(
            onDismissRequest = { remoteFilesDialogList = null },
            title = { Text("Backup auf Server wählen") },
            text = {
                if (files.isEmpty()) {
                    Text("Im Zielordner wurden keine JSON-Backups gefunden.")
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        items(files, key = { it.fileName }) { file ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        remoteFilesDialogList = null
                                        pendingRemoteRestoreFile = file
                                    }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(
                                    text = file.fileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium
                                )
                                val meta = buildList {
                                    file.sizeBytes?.let { add(formatFileSize(it)) }
                                    file.lastModified?.let { add(it) }
                                }.joinToString(" · ")
                                if (meta.isNotEmpty()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { remoteFilesDialogList = null }) {
                    Text("Schließen")
                }
            }
        )
    }

    if (pendingRemoteRestoreFile != null) {
        val fileToRestore = pendingRemoteRestoreFile!!
        AlertDialog(
            onDismissRequest = { pendingRemoteRestoreFile = null },
            title = { Text("Server-Backup wiederherstellen?") },
            text = {
                Text("Alle lokalen Buchungen, Fixkosten und Kategorien werden durch „${fileToRestore.fileName}“ ersetzt.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRemoteRestoreFile = null
                        val cfg = buildAndSaveConfig()
                        scope.launch {
                            isWebDavBusy = true
                            val result = webDavClient.downloadBackup(cfg, fileToRestore.fileName)
                            result.fold(
                                onSuccess = { raw ->
                                    runCatching {
                                        backupManager.importJson(raw)
                                    }.onSuccess {
                                        onDataRestored()
                                        snackbarHostState.showSnackbar("Backup von Server wiederhergestellt.")
                                    }.onFailure { err ->
                                        snackbarHostState.showSnackbar("Import fehlgeschlagen: ${err.message}")
                                    }
                                },
                                onFailure = { err ->
                                    snackbarHostState.showSnackbar("Download fehlgeschlagen: ${err.message}")
                                }
                            )
                            isWebDavBusy = false
                        }
                    }
                ) {
                    Text("Ersetzen", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoteRestoreFile = null }) {
                    Text("Abbrechen")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Backup, WebDAV & Export") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "webdav") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "WebDAV-Backup",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Sichere und stelle deine Backups auf einem eigenen WebDAV-Server oder Cloud-Speicher wieder her.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isWebDavBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp
                                )
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showWebDavGuide = !showWebDavGuide }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Einrichtung & Hinweise",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = if (showWebDavGuide) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                AnimatedVisibility(visible = showWebDavGuide) {
                                    Column(
                                        modifier = Modifier.padding(top = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "1. Kopiere die WebDAV-URL deines Servers oder Cloud-Speichers (z. B. https://cloud.example.com/dav/...).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = "2. Trage Benutzername und Passwort ein – viele Cloud-Dienste nutzen dafür ein separates App-Passwort oder App-Token.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Text(
                                            text = "3. Wähle optional einen Zielordner (wird bei Bedarf automatisch angelegt). Zugangsdaten werden verschlüsselt gespeichert und nicht in Backups exportiert.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = serverUrl,
                            onValueChange = { serverUrl = it },
                            label = { Text("WebDAV-URL") },
                            placeholder = { Text("https://cloud.example.com/dav/...") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = remoteFolder,
                            onValueChange = { remoteFolder = it },
                            label = { Text("Zielordner") },
                            placeholder = { Text("Haushaltsplaner") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Benutzername") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Passwort / App-Token") },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        imageVector = if (passwordVisible) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = "Passwort anzeigen"
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (lastBackupMillis != null) {
                            val formattedTime = remember(lastBackupMillis) {
                                val dt = LocalDateTime.ofInstant(
                                    Instant.ofEpochMilli(lastBackupMillis!!),
                                    ZoneId.systemDefault()
                                )
                                dt.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
                            }
                            Text(
                                text = "Letztes WebDAV-Backup: $formattedTime${lastBackupFileName?.let { " ($it)" }.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val cfg = buildAndSaveConfig()
                                scope.launch {
                                    isWebDavBusy = true
                                    val res = webDavClient.testConnection(cfg)
                                    isWebDavBusy = false
                                    snackbarHostState.showSnackbar(
                                        res.getOrElse { it.message ?: "Verbindung fehlgeschlagen." }
                                    )
                                }
                            },
                            enabled = !isWebDavBusy && serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Verbindung testen")
                        }

                        Button(
                            onClick = {
                                val cfg = buildAndSaveConfig()
                                scope.launch {
                                    isWebDavBusy = true
                                    runCatching {
                                        val exported = backupManager.exportJsonWithMeta()
                                        val timestamp = LocalDateTime.now()
                                            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm"))
                                        val fileName = "haushaltsplaner-backup-$timestamp.json"
                                        val uploadResult = webDavClient.uploadBackup(cfg, fileName, exported.json)
                                        Triple(uploadResult.getOrThrow(), fileName, exported.contentHash)
                                    }.onSuccess { (msg, fileName, contentHash) ->
                                        val now = System.currentTimeMillis()
                                        webDavStore.markBackupSuccess(fileName, contentHash, now)
                                        lastBackupMillis = now
                                        lastBackupFileName = fileName
                                        WebDavAutoBackupScheduler.sync(context, cfg)
                                        snackbarHostState.showSnackbar(msg)
                                    }.onFailure { err ->
                                        snackbarHostState.showSnackbar("Upload fehlgeschlagen: ${err.message}")
                                    }
                                    isWebDavBusy = false
                                }
                            },
                            enabled = !isWebDavBusy && serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Auf Server sichern")
                        }

                        OutlinedButton(
                            onClick = {
                                val cfg = buildAndSaveConfig()
                                scope.launch {
                                    isWebDavBusy = true
                                    val res = webDavClient.listBackups(cfg)
                                    isWebDavBusy = false
                                    res.fold(
                                        onSuccess = { files -> remoteFilesDialogList = files },
                                        onFailure = { err ->
                                            snackbarHostState.showSnackbar(
                                                "Backup-Liste konnte nicht geladen werden: ${err.message}"
                                            )
                                        }
                                    )
                                }
                            },
                            enabled = !isWebDavBusy && serverUrl.isNotBlank() && username.isNotBlank() && password.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Vom Server wiederherstellen")
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )

                        Text(
                            text = "Automatisches Backup",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Sichert automatisch im Hintergrund, sobald sich Daten geändert haben. Manuelle Backups werden nie gelöscht.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = "Intervall",
                            style = MaterialTheme.typography.labelLarge
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AutoBackupInterval.entries.forEach { interval ->
                                FilterChip(
                                    selected = autoBackupInterval == interval,
                                    onClick = {
                                        autoBackupInterval = interval
                                        buildAndSaveConfig()
                                    },
                                    label = { Text(interval.label) }
                                )
                            }
                        }

                        AnimatedVisibility(visible = autoBackupInterval != AutoBackupInterval.OFF) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Nur im WLAN",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Spart mobiles Datenvolumen",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = autoBackupWifiOnly,
                                        onCheckedChange = { checked ->
                                            autoBackupWifiOnly = checked
                                            buildAndSaveConfig()
                                        }
                                    )
                                }

                                Text(
                                    text = "Auto-Backups behalten",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    WebDavAutoBackupRetention.RETENTION_OPTIONS.forEach { count ->
                                        val label = if (count == 0) "Alle" else "$count"
                                        FilterChip(
                                            selected = autoBackupRetentionCount == count,
                                            onClick = {
                                                autoBackupRetentionCount = count
                                                buildAndSaveConfig()
                                            },
                                            label = { Text(label) }
                                        )
                                    }
                                }

                                if (serverUrl.isBlank() || username.isBlank() || password.isBlank()) {
                                    Text(
                                        text = "Bitte oben zuerst WebDAV-URL, Benutzername und Passwort eintragen, damit der Zeitplan aktiv wird.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }

                        if (lastAutoBackupMillis != null || !lastAutoBackupStatus.isNullOrBlank()) {
                            val formattedAutoTime = remember(lastAutoBackupMillis) {
                                lastAutoBackupMillis?.let { millis ->
                                    val dt = LocalDateTime.ofInstant(
                                        Instant.ofEpochMilli(millis),
                                        ZoneId.systemDefault()
                                    )
                                    dt.format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
                                }
                            }
                            val statusText = listOfNotNull(
                                formattedAutoTime?.let { "Letzter Lauf: $it" },
                                lastAutoBackupStatus
                            ).joinToString(" · ")
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item(key = "local-json") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Vollständiges Backup (JSON)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Sichert alle Kategorien, Fixkosten, Buchungen, Tankdaten und Einstellungen lokal in einer Datei. Ideal für Handywechsel.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                createBackupLauncher.launch("haushaltsplaner-backup-${LocalDate.now()}.json")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("JSON-Backup erstellen")
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                openBackupLauncher.launch(arrayOf("application/json", "text/plain"))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("JSON-Backup wiederherstellen")
                        }
                    }
                }
            }

            item(key = "csv") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "CSV-Export (Excel / LibreOffice)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "UTF-8 mit Semikolon und deutschem Kommaformat.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                val ymKey = DateFormatter.formatYearMonthKey(selectedMonth)
                                createMonthCsvLauncher.launch("haushaltsplaner-$ymKey.csv")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Export: ${DateFormatter.formatMonthLabel(selectedMonth)}")
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                createYearCsvLauncher.launch("haushaltsplaner-${selectedMonth.year}.csv")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.TableChart, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Export: Gesamtes Jahr ${selectedMonth.year}")
                        }
                    }
                }
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(Locale.GERMANY, "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}
