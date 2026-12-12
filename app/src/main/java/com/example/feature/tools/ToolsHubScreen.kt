package com.example.feature.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.ToolAvailability
import com.example.core.model.ToolCategory
import com.example.core.designsystem.ApexSectionHeader
import com.example.core.designsystem.ApexStatusPill
import com.example.engine.registry.PdfCapabilityRegistry
import com.example.engine.registry.PdfToolDescriptor
import com.example.ui.theme.ApexMonoLabel
import com.example.ui.theme.LocalApexSemanticColors

@Composable
fun ToolsHubScreen(
    completedJobsCount: Int,
    onSelectTool: (String) -> Unit,
    onOpenHistory: () -> Unit
) {
    val semantic = LocalApexSemanticColors.current
    val readyGrouped = PdfCapabilityRegistry.readyTools.groupBy { it.category }
    val planned = PdfCapabilityRegistry.plannedTools

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("tools_hub_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("PDF Tools Registry", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${PdfCapabilityRegistry.readyTools.size} native offline engines ready",
                        style = ApexMonoLabel,
                        color = semantic.success
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.clickable(onClick = onOpenHistory)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.History, contentDescription = "History", modifier = Modifier.size(18.dp))
                        Text("Jobs ($completedJobsCount)", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        readyGrouped.forEach { (category, tools) ->
            item {
                ApexSectionHeader(title = category.label)
            }
            items(tools, key = { it.toolId }) { tool ->
                ToolRegistryCard(
                    tool = tool,
                    accentColor = accentForCategory(category, MaterialTheme.colorScheme.primary, semantic.pdfAccent, semantic.warning, semantic.success),
                    onClick = { onSelectTool(tool.toolId) }
                )
            }
        }

        item {
            ApexSectionHeader(
                title = "Engine Compatibility Matrix (Roadmap)",
                subtitle = "Upcoming modules transparently declared — never simulated"
            )
        }

        items(planned, key = { it.toolId }) { tool ->
            ToolRegistryCard(
                tool = tool,
                accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                onClick = null
            )
        }
    }
}

@Composable
private fun ToolRegistryCard(
    tool: PdfToolDescriptor,
    accentColor: Color,
    onClick: (() -> Unit)?
) {
    val semantic = LocalApexSemanticColors.current
    val isReady = tool.availability == ToolAvailability.READY

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tool_card_${tool.toolId}")
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isReady) 1f else 0.6f),
        border = BorderStroke(
            1.dp,
            if (isReady) MaterialTheme.colorScheme.outline.copy(alpha = 0.75f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconForTool(tool.toolId),
                    contentDescription = tool.displayName,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = tool.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    ApexStatusPill(
                        text = if (isReady) "OFFLINE" else "PHASE ROADMAP",
                        color = if (isReady) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = tool.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${tool.requiredEngine} • ${tool.securityClass}",
                    style = ApexMonoLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }
}

private fun iconForTool(toolId: String): ImageVector = when (toolId) {
    PdfCapabilityRegistry.TOOL_MERGE -> Icons.Filled.CallMerge
    PdfCapabilityRegistry.TOOL_SPLIT -> Icons.Filled.ContentCut
    PdfCapabilityRegistry.TOOL_ORGANIZE -> Icons.Filled.GridView
    PdfCapabilityRegistry.TOOL_IMAGES_TO_PDF -> Icons.Filled.Image
    PdfCapabilityRegistry.TOOL_TEXT_TO_PDF -> Icons.Filled.Article
    PdfCapabilityRegistry.TOOL_PDF_TO_IMAGES -> Icons.Filled.PhotoLibrary
    PdfCapabilityRegistry.TOOL_WATERMARK -> Icons.Filled.WaterDrop
    PdfCapabilityRegistry.TOOL_EXTRACT_TEXT -> Icons.Filled.TextFields
    PdfCapabilityRegistry.TOOL_PROTECT -> Icons.Filled.Lock
    PdfCapabilityRegistry.TOOL_UNLOCK -> Icons.Filled.LockOpen
    PdfCapabilityRegistry.TOOL_METADATA -> Icons.Filled.Info
    PdfCapabilityRegistry.TOOL_ANNOTATE_ROADMAP -> Icons.Filled.EditNote
    PdfCapabilityRegistry.TOOL_REDACT_ROADMAP -> Icons.Filled.PrivacyTip
    PdfCapabilityRegistry.TOOL_SIGN_ROADMAP -> Icons.Filled.VerifiedUser
    else -> Icons.Filled.Article
}

private fun accentForCategory(
    category: ToolCategory,
    primary: Color,
    pdfAccent: Color,
    warning: Color,
    success: Color
): Color = when (category) {
    ToolCategory.ORGANIZE -> primary
    ToolCategory.CREATE_CONVERT -> pdfAccent
    ToolCategory.SECURITY -> warning
    ToolCategory.CONTENT -> success
    ToolCategory.ROADMAP -> Color.Gray
}
