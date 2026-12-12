package com.example.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.datastore.UserPreferences
import com.example.core.designsystem.ApexSectionHeader
import com.example.core.designsystem.ApexStatusPill
import com.example.core.model.PageSizePreset
import com.example.core.model.ReaderScrollMode
import com.example.core.model.ReadingMode
import com.example.core.model.ThemePreset
import com.example.core.sdk.ApexCoreSdkAdapter
import com.example.core.security.FileSizeFormatter
import com.example.core.storage.StorageUsageSnapshot
import com.example.ui.theme.ApexMonoLabel
import com.example.ui.theme.LocalApexSemanticColors
import com.example.ui.theme.colorSchemeFor

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    storageSnapshot: StorageUsageSnapshot,
    sdkAdapter: ApexCoreSdkAdapter,
    onSelectTheme: (ThemePreset) -> Unit,
    onSelectReadingMode: (ReadingMode) -> Unit,
    onSelectScrollMode: (ReaderScrollMode) -> Unit,
    onTogglePrivateMode: (Boolean) -> Unit,
    onToggleReadingHistory: (Boolean) -> Unit,
    onSelectDefaultPageSize: (PageSizePreset) -> Unit,
    onClearCache: () -> Unit
) {
    val semantic = LocalApexSemanticColors.current
    val diagnostics = remember { sdkAdapter.collectDiagnostics() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column {
                Text("Workstation Settings", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Themes, privacy controls, storage & engine diagnostics",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Theme Gallery
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ApexSectionHeader(
                    title = "Theme Gallery",
                    subtitle = "8 workstation palettes (separate from PDF page filters)"
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ThemePreset.entries) { preset ->
                        val scheme = colorSchemeFor(preset)
                        val selected = preferences.themePreset == preset
                        Surface(
                            modifier = Modifier
                                .clickable { onSelectTheme(preset) }
                                .testTag("theme_preset_${preset.name}"),
                            shape = RoundedCornerShape(16.dp),
                            color = scheme.surface,
                            border = BorderStroke(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) scheme.primary else scheme.outline
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(scheme.primary))
                                    Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(scheme.tertiary))
                                    Box(modifier = Modifier.size(18.dp).clip(CircleShape).background(scheme.background))
                                    if (selected) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "Active theme",
                                            tint = scheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = preset.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = scheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Privacy & Security Center
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = semantic.success)
                        Text("Privacy & Reader Controls", style = MaterialTheme.typography.titleLarge)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Private Reading Mode", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Suppresses recent-document timestamps and last-page progress",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.privateReadingMode,
                            onCheckedChange = onTogglePrivateMode,
                            modifier = Modifier.testTag("settings_private_mode_switch")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Save Reading History", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Resume PDFs at your last viewed page automatically",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.readingHistoryEnabled,
                            onCheckedChange = onToggleReadingHistory
                        )
                    }
                    Text("Default Reader Filter", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ReadingMode.entries) { mode ->
                            FilterChip(
                                selected = preferences.defaultReadingMode == mode,
                                onClick = { onSelectReadingMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Text("Default Scroll Mode", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReaderScrollMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.defaultScrollMode == mode,
                                onClick = { onSelectScrollMode(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Text("Default Authoring Page Size", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PageSizePreset.entries) { preset ->
                            FilterChip(
                                selected = preferences.defaultPageSize == preset,
                                onClick = { onSelectDefaultPageSize(preset) },
                                label = { Text(preset.name) }
                            )
                        }
                    }
                }
            }
        }

        // Local Storage Management
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Local Storage & Staging Cache", style = MaterialTheme.typography.titleLarge)
                    }
                    DiagnosticRow("Managed Documents", FileSizeFormatter.format(storageSnapshot.documentsBytes))
                    DiagnosticRow("Exported Images", FileSizeFormatter.format(storageSnapshot.exportsBytes))
                    DiagnosticRow("Temporary Staging Cache", FileSizeFormatter.format(storageSnapshot.stagingCacheBytes))
                    DiagnosticRow("Free Device Space", FileSizeFormatter.format(storageSnapshot.availableDeviceBytes))
                    OutlinedButton(
                        onClick = onClearCache,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Clear Render & Staging Cache")
                    }
                }
            }
        }

        // Engine Diagnostics & Apex Ecosystem Status
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Terminal, contentDescription = null, tint = semantic.pdfAccent)
                        Text("Engine Diagnostics & SDK", style = MaterialTheme.typography.titleLarge)
                    }
                    DiagnosticRow("Apex SDK Mode", diagnostics.sdkMode)
                    DiagnosticRow("Renderer", diagnostics.renderingBackend)
                    DiagnosticRow("Manipulation", diagnostics.manipulationBackend)
                    DiagnosticRow("Android Platform", "Android ${diagnostics.androidVersion} (API ${diagnostics.apiLevel})")
                    DiagnosticRow(
                        "INTERNET Permission",
                        if (diagnostics.networkPermissionPresent) "Declared" else "None (Strictly Offline)"
                    )
                    DiagnosticRow("Registered IPC Capabilities", "${diagnostics.registeredCapabilitiesCount} contracts")

                    Spacer(Modifier.height(4.dp))
                    Text("Apex Ecosystem Discovery", style = MaterialTheme.typography.titleSmall)
                    diagnostics.connectedEcosystemApps.forEach { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.displayName, style = MaterialTheme.typography.bodyMedium)
                                Text(app.integrationRole, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            ApexStatusPill(
                                text = if (app.isInstalled) "CONNECTED" else "STANDALONE",
                                color = if (app.isInstalled) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // About & Licenses
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Apex PDF Studio v1.0", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Zero ads • Zero tracking • Offline-first native Android PDF workstation.\nOpen-source engines: Android PdfRenderer & PdfDocument (Apache-2.0), PDFBox-Android 2.0.27.0 (Apache-2.0), Jetpack Compose & Room (Apache-2.0).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = ApexMonoLabel, color = MaterialTheme.colorScheme.onSurface)
    }
}
