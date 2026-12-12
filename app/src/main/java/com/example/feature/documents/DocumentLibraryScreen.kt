package com.example.feature.documents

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.database.DocumentEntity
import com.example.core.database.FolderEntity
import com.example.core.designsystem.ApexDocumentGridCard
import com.example.core.designsystem.ApexDocumentRowCard
import com.example.core.designsystem.ApexEmptyStateCard
import com.example.core.designsystem.ApexStatusPill
import com.example.core.security.FileSizeFormatter
import com.example.engine.rendering.PdfRenderingEngine
import com.example.ui.theme.ApexMonoLabel
import com.example.ui.theme.LocalApexSemanticColors

private enum class LibraryFilter(val label: String) {
    ALL("All"),
    RECENT("Recent"),
    FAVORITES("Favorites"),
    PROTECTED("Protected"),
    FOLDERS("Folders"),
    DUPLICATES("Duplicates"),
    TRASH("Trash")
}

@Composable
fun DocumentLibraryScreen(
    activeDocuments: List<DocumentEntity>,
    recentDocuments: List<DocumentEntity>,
    favoriteDocuments: List<DocumentEntity>,
    trashedDocuments: List<DocumentEntity>,
    exactDuplicates: List<DocumentEntity>,
    folders: List<FolderEntity>,
    renderingEngine: PdfRenderingEngine,
    onImportPdf: () -> Unit,
    onOpenDocument: (Long) -> Unit,
    onToggleFavorite: (DocumentEntity) -> Unit,
    onDocumentOptions: (DocumentEntity) -> Unit,
    onCreateFolder: (String, Long) -> Unit,
    onDeleteFolder: (Long) -> Unit,
    onRestoreDocument: (Long) -> Unit,
    onDeletePermanently: (DocumentEntity) -> Unit,
    onEmptyTrash: () -> Unit
) {
    var selectedFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var selectedFolderId by remember { mutableStateOf<Long?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var isGridView by remember { mutableStateOf(false) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    val semantic = LocalApexSemanticColors.current

    val baseList = when (selectedFilter) {
        LibraryFilter.ALL -> activeDocuments
        LibraryFilter.RECENT -> recentDocuments
        LibraryFilter.FAVORITES -> favoriteDocuments
        LibraryFilter.PROTECTED -> activeDocuments.filter { it.isProtected }
        LibraryFilter.FOLDERS -> if (selectedFolderId != null) {
            activeDocuments.filter { it.folderId == selectedFolderId }
        } else activeDocuments
        LibraryFilter.DUPLICATES -> exactDuplicates
        LibraryFilter.TRASH -> trashedDocuments
    }

    val filteredDocs = remember(baseList, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) baseList
        else baseList.filter { doc ->
            doc.title.lowercase().contains(q) ||
                doc.fileName.lowercase().contains(q) ||
                doc.author.lowercase().contains(q) ||
                doc.keywords.lowercase().contains(q) ||
                doc.category.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Document Library", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "${activeDocuments.size} active • ${trashedDocuments.size} in trash",
                    style = ApexMonoLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = { showCreateFolderDialog = true },
                    modifier = Modifier.testTag("library_create_folder_button")
                ) {
                    Icon(Icons.Filled.CreateNewFolder, contentDescription = stringResource(R.string.cd_add_folder))
                }
                IconButton(
                    onClick = { isGridView = !isGridView },
                    modifier = Modifier.testTag("library_toggle_view_button")
                ) {
                    Icon(
                        imageVector = if (isGridView) Icons.Filled.ViewList else Icons.Filled.GridView,
                        contentDescription = stringResource(R.string.cd_toggle_view)
                    )
                }
                IconButton(
                    onClick = onImportPdf,
                    modifier = Modifier.testTag("library_import_pdf_button")
                ) {
                    Icon(
                        Icons.Filled.FolderOpen,
                        contentDescription = stringResource(R.string.action_open_pdf),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Search box
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("library_search_input"),
            placeholder = { Text("Search filename, title, author, tags...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_search)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )

        // Filter Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LibraryFilter.entries) { filter ->
                val countBadge = when (filter) {
                    LibraryFilter.DUPLICATES -> if (exactDuplicates.isNotEmpty()) " (${exactDuplicates.size})" else ""
                    LibraryFilter.TRASH -> if (trashedDocuments.isNotEmpty()) " (${trashedDocuments.size})" else ""
                    else -> ""
                }
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = {
                        selectedFilter = filter
                        if (filter != LibraryFilter.FOLDERS) selectedFolderId = null
                    },
                    label = { Text("${filter.label}$countBadge") }
                )
            }
        }

        // Folder bar when Folders filter selected
        if (selectedFilter == LibraryFilter.FOLDERS) {
            if (folders.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("No folders yet", style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { showCreateFolderDialog = true }) {
                            Text("Create Folder")
                        }
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedFolderId == null,
                            onClick = { selectedFolderId = null },
                            label = { Text("All Folders") }
                        )
                    }
                    items(folders, key = { it.id }) { folder ->
                        FilterChip(
                            selected = selectedFolderId == folder.id,
                            onClick = { selectedFolderId = folder.id },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Folder,
                                    contentDescription = null,
                                    tint = Color(folder.colorHex),
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(folder.name) }
                        )
                    }
                }
            }
        }

        // Duplicate info banner
        if (selectedFilter == LibraryFilter.DUPLICATES) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Exact duplicate detection uses cryptographic SHA-256 content hashes — never filename guesses.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Trash action bar
        if (selectedFilter == LibraryFilter.TRASH && trashedDocuments.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Deleted items stay recoverable until permanently removed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onEmptyTrash) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(4.dp))
                    Text("Empty Trash", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // Document List or Grid
        if (filteredDocs.isEmpty()) {
            ApexEmptyStateCard(
                icon = when (selectedFilter) {
                    LibraryFilter.TRASH -> Icons.Filled.Delete
                    LibraryFilter.PROTECTED -> Icons.Filled.Lock
                    LibraryFilter.DUPLICATES -> Icons.Filled.ContentCopy
                    else -> Icons.Filled.Description
                },
                title = when (selectedFilter) {
                    LibraryFilter.TRASH -> "Trash is Empty"
                    LibraryFilter.DUPLICATES -> "No Exact Duplicates Found"
                    LibraryFilter.PROTECTED -> "No Encrypted PDFs"
                    else -> "No Matching Documents"
                },
                subtitle = when (selectedFilter) {
                    LibraryFilter.DUPLICATES -> "All active PDFs have unique SHA-256 content fingerprints."
                    LibraryFilter.TRASH -> "Items moved to trash will appear here for safe recovery."
                    else -> "Import a local PDF via SAF or create a new document in the Create tab."
                }
            )
        } else if (selectedFilter == LibraryFilter.TRASH) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredDocs, key = { it.id }) { doc ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${doc.pageCount} pg • ${FileSizeFormatter.format(doc.fileSizeBytes)}",
                                    style = ApexMonoLabel,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = { onRestoreDocument(doc.id) }) {
                                Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Restore")
                            }
                            IconButton(onClick = { onDeletePermanently(doc) }) {
                                Icon(Icons.Filled.DeleteForever, contentDescription = "Delete permanently", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        } else if (isGridView) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 152.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredDocs, key = { it.id }) { doc ->
                    ApexDocumentGridCard(
                        document = doc,
                        renderingEngine = renderingEngine,
                        onClick = { onOpenDocument(doc.id) },
                        onMoreClick = { onDocumentOptions(doc) }
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredDocs, key = { it.id }) { doc ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (selectedFilter == LibraryFilter.DUPLICATES) {
                            ApexStatusPill(
                                text = "SHA-256: ${doc.sha256.take(14)}...",
                                color = semantic.warning
                            )
                        }
                        ApexDocumentRowCard(
                            document = doc,
                            renderingEngine = renderingEngine,
                            onClick = { onOpenDocument(doc.id) },
                            onToggleFavorite = { onToggleFavorite(doc) },
                            onMoreClick = { onDocumentOptions(doc) }
                        )
                    }
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("Create Folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newFolderName.isNotBlank()) {
                            onCreateFolder(newFolderName.trim(), 0xFF00D9FF)
                            newFolderName = ""
                            showCreateFolderDialog = false
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") }
            }
        )
    }
}
