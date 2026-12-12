package com.example.feature.create

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.model.DocumentTemplateType
import com.example.core.model.ImageScaleMode
import com.example.core.model.PageSizePreset
import com.example.engine.creation.ImagePageInput
import com.example.ui.theme.ApexMonoLabel
import com.example.ui.theme.LocalApexSemanticColors

@Composable
fun CreateStudioScreen(
    defaultPageSize: PageSizePreset,
    isBusy: Boolean,
    initialTab: Int = 0,
    onCreateTextPdf: (
        title: String,
        body: String,
        author: String,
        pageSize: PageSizePreset,
        headerFooter: Boolean,
        pageNumbers: Boolean
    ) -> Unit,
    onCreateImagesPdf: (
        title: String,
        images: List<ImagePageInput>,
        pageSize: PageSizePreset,
        scaleMode: ImageScaleMode
    ) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    val semantic = LocalApexSemanticColors.current

    // Text PDF state
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var pageSize by remember(defaultPageSize) { mutableStateOf(defaultPageSize) }
    var includeHeaderFooter by remember { mutableStateOf(true) }
    var includePageNumbers by remember { mutableStateOf(true) }

    // Images to PDF state
    var imagePdfTitle by remember { mutableStateOf("Photo_Document") }
    var imageScaleMode by remember { mutableStateOf(ImageScaleMode.FIT) }
    val selectedImages = remember { mutableStateListOf<ImagePageInput>() }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
    ) { uris ->
        uris.forEach { uri ->
            selectedImages.add(ImagePageInput(uri = uri, rotationDegrees = 0))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text("PDF Creation Studio", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Offline authoring with native Unicode shaping & EXIF-free image embedding",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Text / Notes") },
                icon = { Icon(Icons.Filled.Article, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Images → PDF") },
                icon = { Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Templates") },
                icon = { Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
        }

        when (selectedTab) {
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Document Title") },
                        placeholder = { Text("e.g. Quarterly Technical Report") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_text_title_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text("Author (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Document Content (English, हिन्दी, मराठी, ₹ supported)") },
                        placeholder = { Text("Write or paste your document content here...") },
                        minLines = 7,
                        maxLines = 14,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_text_body_input")
                    )
                }
                item {
                    Text("Page Size", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PageSizePreset.entries) { preset ->
                            FilterChip(
                                selected = pageSize == preset,
                                onClick = { pageSize = preset },
                                label = { Text(preset.name) }
                            )
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { includeHeaderFooter = !includeHeaderFooter }
                        ) {
                            Checkbox(checked = includeHeaderFooter, onCheckedChange = { includeHeaderFooter = it })
                            Text("Header & Footer", style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { includePageNumbers = !includePageNumbers }
                        ) {
                            Checkbox(checked = includePageNumbers, onCheckedChange = { includePageNumbers = it })
                            Text("Page Numbers", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                item {
                    Button(
                        onClick = {
                            onCreateTextPdf(
                                title.ifBlank { "New_Document" },
                                body,
                                author,
                                pageSize,
                                includeHeaderFooter,
                                includePageNumbers
                            )
                        },
                        enabled = !isBusy && (title.isNotBlank() || body.isNotBlank()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("create_text_generate_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Generate & Verify PDF")
                        }
                    }
                }
            }

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "Uses Android Photo Picker (zero storage permission). EXIF GPS/camera metadata is never copied into the output PDF.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = imagePdfTitle,
                        onValueChange = { imagePdfTitle = it },
                        label = { Text("Output PDF Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("create_pick_images_button")
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Select Images (${selectedImages.size} selected)")
                    }
                }
                item {
                    Text("Scaling & Page Size", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ImageScaleMode.entries) { mode ->
                            FilterChip(
                                selected = imageScaleMode == mode,
                                onClick = { imageScaleMode = mode },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PageSizePreset.entries) { preset ->
                            FilterChip(
                                selected = pageSize == preset,
                                onClick = { pageSize = preset },
                                label = { Text(preset.name) }
                            )
                        }
                    }
                }
                itemsIndexed(selectedImages) { idx, item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncImage(
                                model = item.uri,
                                contentDescription = "Selected image ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Page ${idx + 1}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Rotation: ${item.rotationDegrees}°",
                                    style = ApexMonoLabel,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                selectedImages[idx] = item.copy(rotationDegrees = (item.rotationDegrees + 90) % 360)
                            }) {
                                Icon(Icons.Filled.RotateRight, contentDescription = "Rotate 90 degrees")
                            }
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val moved = selectedImages.removeAt(idx)
                                        selectedImages.add(idx - 1, moved)
                                    }
                                },
                                enabled = idx > 0
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up")
                            }
                            IconButton(
                                onClick = {
                                    if (idx < selectedImages.lastIndex) {
                                        val moved = selectedImages.removeAt(idx)
                                        selectedImages.add(idx + 1, moved)
                                    }
                                },
                                enabled = idx < selectedImages.lastIndex
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down")
                            }
                            IconButton(onClick = { selectedImages.removeAt(idx) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove image")
                            }
                        }
                    }
                }
                item {
                    Button(
                        onClick = {
                            onCreateImagesPdf(
                                imagePdfTitle.ifBlank { "Image_PDF" },
                                selectedImages.toList(),
                                pageSize,
                                imageScaleMode
                            )
                        },
                        enabled = !isBusy && selectedImages.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("create_images_generate_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text("Convert ${selectedImages.size} Image(s) to PDF")
                        }
                    }
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        "Tap any professional template to pre-fill the editor and customize before generating your PDF.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(DocumentTemplateType.entries) { template ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                title = template.defaultHeading
                                body = template.defaultBody
                                selectedTab = 0
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                Icons.Filled.Description,
                                contentDescription = template.title,
                                tint = semantic.pdfAccent,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(template.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    template.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("Use", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
