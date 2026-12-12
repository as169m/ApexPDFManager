package com.example.feature.tools

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.database.DocumentEntity
import com.example.core.database.FolderEntity
import com.example.core.database.ProcessingJobEntity
import com.example.core.designsystem.ApexStatusPill
import com.example.core.model.DocumentMetadata
import com.example.core.model.PageEditItem
import com.example.core.model.PdfProtectionConfig
import com.example.core.model.TextExtractionResult
import com.example.core.model.WatermarkConfig
import com.example.core.security.FileSizeFormatter
import com.example.core.security.PageRangeParseResult
import com.example.core.security.PageRangeParser
import com.example.core.security.PasswordStrengthEvaluator
import com.example.engine.registry.PdfCapabilityRegistry
import com.example.engine.rendering.PdfRenderSession
import com.example.engine.rendering.PdfRenderingEngine
import com.example.ui.theme.ApexMonoLabel
import com.example.ui.theme.LocalApexSemanticColors
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentDetailsSheet(
    document: DocumentEntity,
    folders: List<FolderEntity>,
    onDismiss: () -> Unit,
    onOpenReader: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
    onAssignFolder: (Long?) -> Unit,
    onLaunchToolForDoc: (String) -> Unit,
    onMoveToTrash: () -> Unit
) {
    val semantic = LocalApexSemanticColors.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(document.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                "${document.fileName} • ${document.pageCount} pg • ${FileSizeFormatter.format(document.fileSizeBytes)}",
                style = ApexMonoLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("PDF Version: ${document.pdfVersion}", style = ApexMonoLabel)
                    Text("SHA-256: ${document.sha256.take(28)}…", style = ApexMonoLabel)
                    if (document.author.isNotBlank()) {
                        Text("Author: ${document.author}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        "Protection: ${if (document.isProtected) "AES-256 Encrypted" else "Standard Unencrypted"}",
                        style = ApexMonoLabel,
                        color = if (document.isProtected) semantic.warning else semantic.success
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onOpenReader, modifier = Modifier.weight(1.4f)) {
                    Text("Open Reader")
                }
                OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share")
                }
                OutlinedButton(onClick = onPrint, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Print")
                }
            }

            if (folders.isNotEmpty()) {
                Text("Folder Assignment", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = document.folderId == null,
                            onClick = { onAssignFolder(null) },
                            label = { Text("None") }
                        )
                    }
                    items(folders, key = { it.id }) { folder ->
                        FilterChip(
                            selected = document.folderId == folder.id,
                            onClick = { onAssignFolder(folder.id) },
                            leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(folder.name) }
                        )
                    }
                }
            }

            HorizontalDivider()
            Text("Run Native Tool on This Document", style = MaterialTheme.typography.titleSmall)
            val quickTools = if (document.isProtected) {
                listOf(PdfCapabilityRegistry.TOOL_UNLOCK to "Unlock Authorized PDF")
            } else {
                listOf(
                    PdfCapabilityRegistry.TOOL_SPLIT to "Split / Extract Pages",
                    PdfCapabilityRegistry.TOOL_ORGANIZE to "Organize & Rotate Pages",
                    PdfCapabilityRegistry.TOOL_WATERMARK to "Add Watermark",
                    PdfCapabilityRegistry.TOOL_EXTRACT_TEXT to "Extract Text",
                    PdfCapabilityRegistry.TOOL_PDF_TO_IMAGES to "Export to Images",
                    PdfCapabilityRegistry.TOOL_PROTECT to "Protect (AES-256)",
                    PdfCapabilityRegistry.TOOL_METADATA to "Edit / Sanitize Metadata"
                )
            }
            quickTools.forEach { (id, label) ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLaunchToolForDoc(id) },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }

            TextButton(
                onClick = onMoveToTrash,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(6.dp))
                Text("Move to Trash", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun ToolExecutionDialog(
    toolId: String,
    documents: List<DocumentEntity>,
    preselectedDocument: DocumentEntity?,
    renderingEngine: PdfRenderingEngine,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onMerge: (List<DocumentEntity>, String) -> Unit,
    onSplit: (DocumentEntity, String, Boolean, String) -> Unit,
    onOrganize: (DocumentEntity, List<PageEditItem>, String) -> Unit,
    onWatermark: (DocumentEntity, WatermarkConfig, String) -> Unit,
    onExtractText: (DocumentEntity) -> Unit,
    onExportImages: (DocumentEntity, String, Int, Boolean) -> Unit,
    onProtect: (DocumentEntity, PdfProtectionConfig, String) -> Unit,
    onUnlock: (DocumentEntity, String, String) -> Unit,
    onUpdateMetadata: (DocumentEntity, DocumentMetadata, Boolean, String) -> Unit
) {
    val unencryptedDocs = remember(documents) { documents.filter { !it.isProtected } }
    val encryptedDocs = remember(documents) { documents.filter { it.isProtected } }

    when (toolId) {
        PdfCapabilityRegistry.TOOL_MERGE -> MergeToolDialog(
            documents = unencryptedDocs,
            isBusy = isBusy,
            onDismiss = onDismiss,
            onMerge = onMerge
        )

        PdfCapabilityRegistry.TOOL_SPLIT -> SplitToolDialog(
            documents = unencryptedDocs,
            preselected = preselectedDocument?.takeIf { !it.isProtected },
            isBusy = isBusy,
            onDismiss = onDismiss,
            onSplit = onSplit
        )

        PdfCapabilityRegistry.TOOL_ORGANIZE -> PageOrganizerDialog(
            documents = unencryptedDocs,
            preselected = preselectedDocument?.takeIf { !it.isProtected },
            renderingEngine = renderingEngine,
            isBusy = isBusy,
            onDismiss = onDismiss,
            onSave = onOrganize
        )

        PdfCapabilityRegistry.TOOL_WATERMARK -> WatermarkToolDialog(
            documents = unencryptedDocs,
            preselected = preselectedDocument?.takeIf { !it.isProtected },
            isBusy = isBusy,
            onDismiss = onDismiss,
            onApply = onWatermark
        )

        PdfCapabilityRegistry.TOOL_EXTRACT_TEXT -> SingleDocPickerDialog(
            title = "Extract Direct PDF Text",
            subtitle = "Select a local PDF to extract selectable text and detect scanned image-only pages.",
            documents = unencryptedDocs,
            preselected = preselectedDocument?.takeIf { !it.isProtected },
            confirmLabel = "Extract Text",
            onDismiss = onDismiss,
            onConfirm = { doc ->
                onExtractText(doc)
                onDismiss()
            }
        )

        PdfCapabilityRegistry.TOOL_PDF_TO_IMAGES -> PdfToImagesDialog(
            documents = unencryptedDocs,
            preselected = preselectedDocument?.takeIf { !it.isProtected },
            isBusy = isBusy,
            onDismiss = onDismiss,
            onExport = onExportImages
        )

        PdfCapabilityRegistry.TOOL_PROTECT -> ProtectPdfDialog(
            documents = unencryptedDocs,
            preselected = preselectedDocument?.takeIf { !it.isProtected },
            isBusy = isBusy,
            onDismiss = onDismiss,
            onProtect = onProtect
        )

        PdfCapabilityRegistry.TOOL_UNLOCK -> UnlockPdfDialog(
            documents = encryptedDocs,
            preselected = preselectedDocument?.takeIf { it.isProtected },
            isBusy = isBusy,
            onDismiss = onDismiss,
            onUnlock = onUnlock
        )

        PdfCapabilityRegistry.TOOL_METADATA -> MetadataToolDialog(
            documents = unencryptedDocs,
            preselected = preselectedDocument?.takeIf { !it.isProtected },
            isBusy = isBusy,
            onDismiss = onDismiss,
            onSave = onUpdateMetadata
        )
    }
}

@Composable
private fun DocumentSelectorChips(
    documents: List<DocumentEntity>,
    selected: DocumentEntity?,
    onSelect: (DocumentEntity) -> Unit
) {
    if (documents.isEmpty()) {
        Text(
            "No eligible PDF documents available in your library.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(documents, key = { it.id }) { doc ->
                FilterChip(
                    selected = selected?.id == doc.id,
                    onClick = { onSelect(doc) },
                    label = { Text("${doc.title.take(22)} (${doc.pageCount}p)", maxLines = 1) }
                )
            }
        }
    }
}

@Composable
private fun MergeToolDialog(
    documents: List<DocumentEntity>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onMerge: (List<DocumentEntity>, String) -> Unit
) {
    val selectedList = remember { mutableStateListOf<DocumentEntity>() }
    var outputTitle by remember { mutableStateOf("Merged_Document") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Merge PDFs (Vector Preserving)") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Select 2 or more PDFs and adjust their merge order. Original files remain untouched.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = outputTitle,
                    onValueChange = { outputTitle = it },
                    label = { Text("Output filename") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Available PDFs", style = MaterialTheme.typography.titleSmall)
                documents.forEach { doc ->
                    val isSelected = selectedList.any { it.id == doc.id }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                if (isSelected) selectedList.removeAll { it.id == doc.id }
                                else selectedList.add(doc)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = isSelected, onCheckedChange = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${doc.title} (${doc.pageCount}p)",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (selectedList.size >= 2) {
                    HorizontalDivider()
                    Text("Merge Order (${selectedList.sumOf { it.pageCount }} total pages)", style = MaterialTheme.typography.titleSmall)
                    selectedList.forEachIndexed { idx, doc ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${idx + 1}. ${doc.title}", modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val item = selectedList.removeAt(idx)
                                        selectedList.add(idx - 1, item)
                                    }
                                },
                                enabled = idx > 0
                            ) { Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp)) }
                            IconButton(
                                onClick = {
                                    if (idx < selectedList.lastIndex) {
                                        val item = selectedList.removeAt(idx)
                                        selectedList.add(idx + 1, item)
                                    }
                                },
                                enabled = idx < selectedList.lastIndex
                            ) { Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onMerge(selectedList.toList(), outputTitle) },
                enabled = !isBusy && selectedList.size >= 2
            ) { Text("Merge (${selectedList.size})") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SplitToolDialog(
    documents: List<DocumentEntity>,
    preselected: DocumentEntity?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSplit: (DocumentEntity, String, Boolean, String) -> Unit
) {
    var selectedDoc by remember { mutableStateOf(preselected ?: documents.firstOrNull()) }
    var removeMode by remember { mutableStateOf(false) }
    var rangeExpr by remember { mutableStateOf("1") }
    var outputTitle by remember { mutableStateOf("Split_Output") }

    val parseResult = remember(selectedDoc, rangeExpr) {
        selectedDoc?.let { PageRangeParser.parse(rangeExpr, it.pageCount) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Split / Extract / Remove Pages") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Source PDF", style = MaterialTheme.typography.titleSmall)
                DocumentSelectorChips(documents, selectedDoc) {
                    selectedDoc = it
                    outputTitle = "${it.title.take(24)}_${if (removeMode) "Trimmed" else "Extracted"}"
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !removeMode, onClick = { removeMode = false }, label = { Text("Extract Pages") })
                    FilterChip(selected = removeMode, onClick = { removeMode = true }, label = { Text("Remove Pages") })
                }
                OutlinedTextField(
                    value = rangeExpr,
                    onValueChange = { rangeExpr = it },
                    label = { Text("Page range (e.g. 1-2, 4, odd, even)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                selectedDoc?.let { doc ->
                    when (parseResult) {
                        is PageRangeParseResult.Valid -> {
                            val resultCount = if (removeMode) doc.pageCount - parseResult.zeroBasedPages.size else parseResult.zeroBasedPages.size
                            Text(
                                text = if (resultCount <= 0) "Cannot produce an empty 0-page PDF."
                                else "Resulting PDF will contain $resultCount of ${doc.pageCount} page(s).",
                                style = ApexMonoLabel,
                                color = if (resultCount <= 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                        is PageRangeParseResult.Invalid -> {
                            Text(parseResult.reason, style = ApexMonoLabel, color = MaterialTheme.colorScheme.error)
                        }
                        null -> {}
                    }
                }
                OutlinedTextField(
                    value = outputTitle,
                    onValueChange = { outputTitle = it },
                    label = { Text("Output title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val validResult = parseResult is PageRangeParseResult.Valid && selectedDoc != null &&
                (if (removeMode) selectedDoc!!.pageCount - parseResult.zeroBasedPages.size > 0 else parseResult.zeroBasedPages.isNotEmpty())
            Button(
                onClick = { selectedDoc?.let { onSplit(it, rangeExpr, removeMode, outputTitle) } },
                enabled = !isBusy && validResult
            ) { Text(if (removeMode) "Save Trimmed PDF" else "Extract PDF") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PageOrganizerDialog(
    documents: List<DocumentEntity>,
    preselected: DocumentEntity?,
    renderingEngine: PdfRenderingEngine,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (DocumentEntity, List<PageEditItem>, String) -> Unit
) {
    var selectedDoc by remember { mutableStateOf(preselected ?: documents.firstOrNull()) }
    var outputTitle by remember { mutableStateOf("${selectedDoc?.title?.take(22) ?: "Document"}_Organized") }
    val edits = remember { mutableStateListOf<PageEditItem>() }
    var session by remember { mutableStateOf<PdfRenderSession?>(null) }

    LaunchedEffect(selectedDoc?.id) {
        session?.close()
        session = null
        edits.clear()
        val doc = selectedDoc ?: return@LaunchedEffect
        outputTitle = "${doc.title.take(22)}_Organized"
        for (i in 0 until doc.pageCount) {
            edits.add(PageEditItem(id = UUID.randomUUID().toString(), sourcePageIndex = i, rotationDegrees = 0))
        }
        session = runCatching { renderingEngine.openSession(File(doc.localPath)) }.getOrNull()
    }

    DisposableEffect(Unit) {
        onDispose { session?.close() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Visual Page Organizer") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DocumentSelectorChips(documents, selectedDoc) { selectedDoc = it }
                OutlinedTextField(
                    value = outputTitle,
                    onValueChange = { outputTitle = it },
                    label = { Text("Output title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("${edits.size} page(s) — Rotate, Duplicate, Reorder, or Remove", style = ApexMonoLabel)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    itemsIndexed(edits, key = { _, item -> item.id }) { idx, item ->
                        OrganizerPageTile(
                            position = idx,
                            total = edits.size,
                            edit = item,
                            session = session,
                            onMoveLeft = {
                                if (idx > 0) {
                                    val m = edits.removeAt(idx)
                                    edits.add(idx - 1, m)
                                }
                            },
                            onMoveRight = {
                                if (idx < edits.lastIndex) {
                                    val m = edits.removeAt(idx)
                                    edits.add(idx + 1, m)
                                }
                            },
                            onRotate = {
                                edits[idx] = item.copy(rotationDegrees = (item.rotationDegrees + 90) % 360)
                            },
                            onDuplicate = {
                                edits.add(idx + 1, item.copy(id = UUID.randomUUID().toString()))
                            },
                            onDelete = {
                                if (edits.size > 1) edits.removeAt(idx)
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { selectedDoc?.let { onSave(it, edits.toList(), outputTitle) } },
                enabled = !isBusy && selectedDoc != null && edits.isNotEmpty()
            ) { Text("Save (${edits.size}p)") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun OrganizerPageTile(
    position: Int,
    total: Int,
    edit: PageEditItem,
    session: PdfRenderSession?,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onRotate: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    var bmp by remember(session, edit.sourcePageIndex) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(session, edit.sourcePageIndex) {
        bmp = session?.renderThumbnail(edit.sourcePageIndex, 180)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.75f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                val b = bmp
                if (b != null) {
                    Image(
                        bitmap = b.asImageBitmap(),
                        contentDescription = "Page ${position + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(rotationZ = edit.rotationDegrees.toFloat())
                    )
                } else {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }
            Text(
                "#${position + 1} (src p.${edit.sourcePageIndex + 1}) ${edit.rotationDegrees}°",
                style = ApexMonoLabel,
                maxLines = 1
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = onMoveLeft, enabled = position > 0, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Move left", modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onRotate, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.RotateRight, contentDescription = "Rotate", modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onDuplicate, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = onDelete, enabled = total > 1, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onMoveRight, enabled = position < total - 1, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.ArrowForward, contentDescription = "Move right", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun WatermarkToolDialog(
    documents: List<DocumentEntity>,
    preselected: DocumentEntity?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onApply: (DocumentEntity, WatermarkConfig, String) -> Unit
) {
    var selectedDoc by remember { mutableStateOf(preselected ?: documents.firstOrNull()) }
    var text by remember { mutableStateOf("CONFIDENTIAL") }
    var opacity by remember { mutableFloatStateOf(0.28f) }
    var angle by remember { mutableFloatStateOf(45f) }
    var colorArgb by remember { mutableIntStateOf(0xFFFB7185.toInt()) }
    var pageRange by remember { mutableStateOf("") }
    var outputTitle by remember { mutableStateOf("${selectedDoc?.title?.take(22) ?: "Document"}_Watermarked") }

    val presets = listOf("CONFIDENTIAL", "DRAFT", "APPROVED", "COPY", "INTERNAL USE ONLY")
    val colors = listOf(0xFFFB7185.toInt(), 0xFF00D9FF.toInt(), 0xFF475569.toInt(), 0xFF22C55E.toInt(), 0xFFF59E0B.toInt())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Watermark Studio") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DocumentSelectorChips(documents, selectedDoc) {
                    selectedDoc = it
                    outputTitle = "${it.title.take(22)}_Watermarked"
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets) { preset ->
                        FilterChip(selected = text == preset, onClick = { text = preset }, label = { Text(preset) })
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Watermark text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Opacity: ${(opacity * 100).toInt()}%", style = ApexMonoLabel)
                Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.1f..0.75f)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0f, 30f, 45f, -45f).forEach { deg ->
                        FilterChip(selected = angle == deg, onClick = { angle = deg }, label = { Text("${deg.toInt()}°") })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colors.forEach { argb ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (colorArgb == argb) 3.dp else 1.dp,
                                    color = if (colorArgb == argb) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { colorArgb = argb }
                        )
                    }
                }
                OutlinedTextField(
                    value = pageRange,
                    onValueChange = { pageRange = it },
                    label = { Text("Pages (blank = all, e.g. 1-3)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = outputTitle,
                    onValueChange = { outputTitle = it },
                    label = { Text("Output title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    selectedDoc?.let {
                        onApply(
                            it,
                            WatermarkConfig(
                                text = text,
                                opacity = opacity,
                                rotationDegrees = angle,
                                colorArgb = colorArgb,
                                pageRange = pageRange
                            ),
                            outputTitle
                        )
                    }
                },
                enabled = !isBusy && selectedDoc != null && text.isNotBlank()
            ) { Text("Apply Watermark") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PdfToImagesDialog(
    documents: List<DocumentEntity>,
    preselected: DocumentEntity?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onExport: (DocumentEntity, String, Int, Boolean) -> Unit
) {
    var selectedDoc by remember { mutableStateOf(preselected ?: documents.firstOrNull()) }
    var pageRange by remember { mutableStateOf("") }
    var dpi by remember { mutableIntStateOf(150) }
    var asPng by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("PDF to Images") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DocumentSelectorChips(documents, selectedDoc) { selectedDoc = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = asPng, onClick = { asPng = true }, label = { Text("PNG (Lossless)") })
                    FilterChip(selected = !asPng, onClick = { asPng = false }, label = { Text("JPEG (Compact)") })
                }
                Text("Render Resolution", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(72, 150, 200, 300).forEach { preset ->
                        FilterChip(selected = dpi == preset, onClick = { dpi = preset }, label = { Text("$preset DPI") })
                    }
                }
                OutlinedTextField(
                    value = pageRange,
                    onValueChange = { pageRange = it },
                    label = { Text("Page range (blank = all pages)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { selectedDoc?.let { onExport(it, pageRange, dpi, asPng) } },
                enabled = !isBusy && selectedDoc != null
            ) { Text("Render & Export") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ProtectPdfDialog(
    documents: List<DocumentEntity>,
    preselected: DocumentEntity?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onProtect: (DocumentEntity, PdfProtectionConfig, String) -> Unit
) {
    var selectedDoc by remember { mutableStateOf(preselected ?: documents.firstOrNull()) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var allowPrint by remember { mutableStateOf(true) }
    var allowCopy by remember { mutableStateOf(false) }
    var allowAnnotate by remember { mutableStateOf(true) }
    var outputTitle by remember { mutableStateOf("${selectedDoc?.title?.take(22) ?: "Document"}_Protected") }

    val strength = remember(password) { PasswordStrengthEvaluator.evaluate(password) }
    val passwordsMatch = password.isNotEmpty() && password == confirmPassword

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Protect PDF (AES-256)") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DocumentSelectorChips(documents, selectedDoc) {
                    selectedDoc = it
                    outputTitle = "${it.title.take(22)}_Protected"
                }
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Document open password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LinearProgressIndicator(
                    progress = { strength.score },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Strength: ${strength.label} (passwords are never logged)", style = ApexMonoLabel)
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirm password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    isError = confirmPassword.isNotEmpty() && !passwordsMatch,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowPrint, onCheckedChange = { allowPrint = it })
                    Text("Allow Printing")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowCopy, onCheckedChange = { allowCopy = it })
                    Text("Allow Copying Text")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowAnnotate, onCheckedChange = { allowAnnotate = it })
                    Text("Allow Annotations")
                }
                Text(
                    "Note: PDF permission flags depend on reader enforcement and are not equivalent to DRM.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = outputTitle,
                    onValueChange = { outputTitle = it },
                    label = { Text("Output title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    selectedDoc?.let {
                        onProtect(
                            it,
                            PdfProtectionConfig(
                                userPassword = password,
                                ownerPassword = password,
                                allowPrint = allowPrint,
                                allowCopy = allowCopy,
                                allowModify = false,
                                allowAnnotations = allowAnnotate
                            ),
                            outputTitle
                        )
                    }
                },
                enabled = !isBusy && selectedDoc != null && passwordsMatch
            ) { Text("Encrypt Copy") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun UnlockPdfDialog(
    documents: List<DocumentEntity>,
    preselected: DocumentEntity?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onUnlock: (DocumentEntity, String, String) -> Unit
) {
    var selectedDoc by remember { mutableStateOf(preselected ?: documents.firstOrNull()) }
    var currentPassword by remember { mutableStateOf("") }
    var outputTitle by remember { mutableStateOf("${selectedDoc?.title?.take(22) ?: "Document"}_Unlocked") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Unlock Authorized PDF") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Requires the valid existing password. The decrypted output is saved as a separate copy and will no longer be password-protected.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DocumentSelectorChips(documents, selectedDoc) {
                    selectedDoc = it
                    outputTitle = "${it.title.take(22)}_Unlocked"
                }
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it },
                    label = { Text("Current PDF password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = outputTitle,
                    onValueChange = { outputTitle = it },
                    label = { Text("Output title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { selectedDoc?.let { onUnlock(it, currentPassword, outputTitle) } },
                enabled = !isBusy && selectedDoc != null && currentPassword.isNotEmpty()
            ) { Text("Save Decrypted Copy") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun MetadataToolDialog(
    documents: List<DocumentEntity>,
    preselected: DocumentEntity?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (DocumentEntity, DocumentMetadata, Boolean, String) -> Unit
) {
    var selectedDoc by remember { mutableStateOf(preselected ?: documents.firstOrNull()) }
    var title by remember(selectedDoc?.id) { mutableStateOf(selectedDoc?.title.orEmpty()) }
    var author by remember(selectedDoc?.id) { mutableStateOf(selectedDoc?.author.orEmpty()) }
    var subject by remember(selectedDoc?.id) { mutableStateOf(selectedDoc?.subject.orEmpty()) }
    var keywords by remember(selectedDoc?.id) { mutableStateOf(selectedDoc?.keywords.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Metadata Editor & Sanitizer") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DocumentSelectorChips(documents, selectedDoc) { selectedDoc = it }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = keywords, onValueChange = { keywords = it }, label = { Text("Keywords") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(
                    "Warning: Stripping metadata alone does not redact visible text inside document pages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = {
                        selectedDoc?.let {
                            onSave(it, DocumentMetadata(), true, "${it.title.take(22)}_Sanitized")
                        }
                    },
                    enabled = !isBusy && selectedDoc != null,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Strip All Metadata to New Copy") }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    selectedDoc?.let {
                        onSave(
                            it,
                            DocumentMetadata(title = title, author = author, subject = subject, keywords = keywords),
                            false,
                            "${title.ifBlank { it.title }.take(24)}_Meta"
                        )
                    }
                },
                enabled = !isBusy && selectedDoc != null
            ) { Text("Save Metadata Copy") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SingleDocPickerDialog(
    title: String,
    subtitle: String,
    documents: List<DocumentEntity>,
    preselected: DocumentEntity?,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (DocumentEntity) -> Unit
) {
    var selected by remember { mutableStateOf(preselected ?: documents.firstOrNull()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                DocumentSelectorChips(documents, selected) { selected = it }
            }
        },
        confirmButton = {
            Button(onClick = { selected?.let(onConfirm) }, enabled = selected != null) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ExtractedTextResultDialog(
    documentTitle: String,
    result: TextExtractionResult,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val semantic = LocalApexSemanticColors.current
    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Extracted Text — $documentTitle", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ApexStatusPill("${result.pagesWithText}/${result.pageCount} text pages", semantic.success)
                    if (result.likelyScannedPages.isNotEmpty()) {
                        ApexStatusPill("${result.likelyScannedPages.size} image-only", semantic.warning)
                    }
                }
                if (result.likelyScannedPages.isNotEmpty()) {
                    Text(
                        "Page(s) ${result.likelyScannedPages.joinToString(", ")} contain no embedded text layer and require OCR (Phase 4).",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.warning
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) {
                    Text(
                        text = result.fullText.ifBlank { "(No selectable text found in this document.)" },
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(result.fullText))
                    copied = true
                },
                enabled = result.fullText.isNotBlank()
            ) {
                Icon(if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (copied) "Copied" else "Copy All")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ExportedImagesResultDialog(
    files: List<File>,
    onShareFile: (File) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Exported ${files.size} Page Image(s)") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(files, key = { it.absolutePath }) { file ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(FileSizeFormatter.format(file.length()), style = ApexMonoLabel)
                            }
                            IconButton(onClick = { onShareFile(file) }) {
                                Icon(Icons.Filled.Share, contentDescription = "Share image")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
fun ProcessingHistoryDialog(
    jobs: List<ProcessingJobEntity>,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = LocalApexSemanticColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Processing Queue & Audit Log") },
        text = {
            if (jobs.isEmpty()) {
                Text("No PDF operations recorded yet.", style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(jobs, key = { it.id }) { job ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(job.operationType, style = MaterialTheme.typography.titleSmall)
                                    ApexStatusPill(
                                        text = if (job.verificationPassed) "VERIFIED" else job.status,
                                        color = if (job.verificationPassed) semantic.success else MaterialTheme.colorScheme.error
                                    )
                                }
                                Text(
                                    job.outputFileName.ifBlank { job.inputSummary },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!job.errorMessage.isNullOrBlank()) {
                                    Text(job.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = onDismiss) { Text("Close") } },
        dismissButton = {
            if (jobs.isNotEmpty()) {
                TextButton(onClick = onClearHistory) { Text("Clear Log") }
            }
        }
    )
}
