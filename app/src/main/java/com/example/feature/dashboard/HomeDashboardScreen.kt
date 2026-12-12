package com.example.feature.dashboard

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.database.DocumentEntity
import com.example.core.database.ProcessingJobEntity
import com.example.core.datastore.UserPreferences
import com.example.core.designsystem.ApexDocumentRowCard
import com.example.core.designsystem.ApexEmptyStateCard
import com.example.core.designsystem.ApexMetricCard
import com.example.core.designsystem.ApexSectionHeader
import com.example.core.designsystem.ApexStatusPill
import com.example.core.designsystem.PdfThumbnailPreview
import com.example.core.security.FileSizeFormatter
import com.example.core.storage.StorageUsageSnapshot
import com.example.engine.registry.PdfCapabilityRegistry
import com.example.engine.rendering.PdfRenderingEngine
import com.example.ui.theme.ApexMonoLabel
import com.example.ui.theme.LocalApexSemanticColors

private data class QuickActionItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun HomeDashboardScreen(
    documents: List<DocumentEntity>,
    recentDocuments: List<DocumentEntity>,
    favoriteDocuments: List<DocumentEntity>,
    recentJobs: List<ProcessingJobEntity>,
    storageSnapshot: StorageUsageSnapshot,
    preferences: UserPreferences,
    renderingEngine: PdfRenderingEngine,
    onOpenPdfPicker: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onToggleFavorite: (DocumentEntity) -> Unit,
    onDocumentOptions: (DocumentEntity) -> Unit,
    onNavigateToCreate: () -> Unit,
    onNavigateToDocuments: () -> Unit,
    onNavigateToTool: (String) -> Unit
) {
    val semantic = LocalApexSemanticColors.current
    val quickActions = listOf(
        QuickActionItem("open", "Open PDF", Icons.Filled.FolderOpen, MaterialTheme.colorScheme.primary),
        QuickActionItem("create", "Create PDF", Icons.Filled.AddCircle, semantic.pdfAccent),
        QuickActionItem(PdfCapabilityRegistry.TOOL_IMAGES_TO_PDF, "Img → PDF", Icons.Filled.Image, MaterialTheme.colorScheme.secondary),
        QuickActionItem(PdfCapabilityRegistry.TOOL_MERGE, "Merge", Icons.Filled.CallMerge, MaterialTheme.colorScheme.primary),
        QuickActionItem(PdfCapabilityRegistry.TOOL_SPLIT, "Split", Icons.Filled.ContentCut, semantic.pdfAccent),
        QuickActionItem(PdfCapabilityRegistry.TOOL_ORGANIZE, "Organize", Icons.Filled.GridView, semantic.success),
        QuickActionItem(PdfCapabilityRegistry.TOOL_WATERMARK, "Watermark", Icons.Filled.WaterDrop, semantic.warning),
        QuickActionItem(PdfCapabilityRegistry.TOOL_EXTRACT_TEXT, "Extract Text", Icons.Filled.TextFields, MaterialTheme.colorScheme.primary),
        QuickActionItem(PdfCapabilityRegistry.TOOL_PROTECT, "Protect", Icons.Filled.Lock, semantic.warning)
    )

    val completedJobsCount = recentJobs.count { it.status == "COMPLETED" }
    val continueReading = recentDocuments.firstOrNull() ?: documents.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_dashboard_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Atmospheric workstation header
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    semantic.pdfAccent.copy(alpha = 0.10f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Apex PDF Studio",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Offline Document Workstation",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (preferences.privateReadingMode) {
                                    ApexStatusPill(text = "PRIVATE", color = semantic.warning)
                                }
                                ApexStatusPill(text = "OFFLINE", color = semantic.success)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenPdfPicker,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dashboard_open_pdf_button")
                            ) {
                                Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Open Local PDF")
                            }
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clickable(onClick = onNavigateToCreate)
                                    .testTag("dashboard_create_pdf_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.AddCircle,
                                        contentDescription = "Create PDF",
                                        tint = semantic.pdfAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("New PDF", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Real-time storage & library metrics
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ApexMetricCard(
                        label = "Documents",
                        value = documents.size.toString(),
                        icon = Icons.Filled.Description,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    ApexMetricCard(
                        label = "Storage Used",
                        value = FileSizeFormatter.format(storageSnapshot.totalAppBytes),
                        icon = Icons.Filled.Storage,
                        accentColor = semantic.pdfAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ApexMetricCard(
                        label = "Verified Jobs",
                        value = completedJobsCount.toString(),
                        icon = Icons.Filled.Verified,
                        accentColor = semantic.success,
                        modifier = Modifier.weight(1f)
                    )
                    ApexMetricCard(
                        label = "Favorites",
                        value = favoriteDocuments.size.toString(),
                        icon = Icons.Filled.Star,
                        accentColor = semantic.warning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Actions Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ApexSectionHeader(
                    title = "Quick Tools",
                    subtitle = "100% local native PDF engines"
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(quickActions, key = { it.id }) { action ->
                        Surface(
                            modifier = Modifier
                                .width(92.dp)
                                .testTag("quick_action_${action.id}")
                                .clickable {
                                    when (action.id) {
                                        "open" -> onOpenPdfPicker()
                                        "create" -> onNavigateToCreate()
                                        else -> onNavigateToTool(action.id)
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(action.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = action.icon,
                                        contentDescription = action.label,
                                        tint = action.accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Text(
                                    text = action.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Continue Reading Hero Card
        if (continueReading != null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ApexSectionHeader(
                        title = if (continueReading.lastOpenedAt > 0L) "Continue Reading" else "Featured Starter PDF",
                        subtitle = if (preferences.privateReadingMode) "Private reading enabled — progress paused" else null
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("continue_reading_card")
                            .clickable { onOpenDocument(continueReading.id) },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            PdfThumbnailPreview(
                                document = continueReading,
                                renderingEngine = renderingEngine,
                                modifier = Modifier
                                    .width(62.dp)
                                    .height(82.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = continueReading.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Page ${continueReading.lastReadPage + 1} of ${continueReading.pageCount}  •  ${FileSizeFormatter.format(continueReading.fileSizeBytes)}",
                                    style = ApexMonoLabel,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LinearProgressIndicator(
                                    progress = { continueReading.readingProgress.coerceIn(0.05f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Resume reading",
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent / Active Documents
        item {
            ApexSectionHeader(
                title = "Library Documents",
                subtitle = "${documents.size} local document(s)",
                actionLabel = "View All",
                onActionClick = onNavigateToDocuments
            )
        }

        if (documents.isEmpty()) {
            item {
                ApexEmptyStateCard(
                    icon = Icons.Filled.Description,
                    title = "No Documents Yet",
                    subtitle = "Tap Open Local PDF to import a file via Android SAF, or create a fresh PDF offline."
                )
            }
        } else {
            items(documents.take(5), key = { it.id }) { doc ->
                ApexDocumentRowCard(
                    document = doc,
                    renderingEngine = renderingEngine,
                    onClick = { onOpenDocument(doc.id) },
                    onToggleFavorite = { onToggleFavorite(doc) },
                    onMoreClick = { onDocumentOptions(doc) }
                )
            }
        }

        // Recent Processing Jobs
        if (recentJobs.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ApexSectionHeader(
                        title = "Recent Verified Operations",
                        subtitle = "Staging + structural validation audit log"
                    )
                    recentJobs.take(3).forEach { job ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = job.operationType,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = job.outputFileName.ifBlank { job.inputSummary },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                ApexStatusPill(
                                    text = if (job.verificationPassed) "VERIFIED" else job.status,
                                    color = if (job.verificationPassed) semantic.success else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        // Privacy guarantee footer
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (preferences.privateReadingMode) Icons.Filled.VisibilityOff else Icons.Filled.Shield,
                        contentDescription = null,
                        tint = semantic.success,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Original PDFs are preserved untouched. Zero network permissions active.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
