package com.example.feature.reader

import android.graphics.Bitmap
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.AppContainer
import com.example.R
import com.example.core.database.DocumentEntity
import com.example.core.model.ReaderScrollMode
import com.example.core.model.ReadingMode
import com.example.ui.theme.ApexMonoLabel
import com.example.ui.theme.LocalApexSemanticColors
import kotlinx.coroutines.launch
import java.util.Locale

private enum class ReaderSheet { NONE, THUMBNAILS, BOOKMARKS, SEARCH, DISPLAY }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    documentId: Long,
    container: AppContainer,
    onBack: () -> Unit,
    onShare: (DocumentEntity) -> Unit,
    onPrint: (DocumentEntity) -> Unit
) {
    val readerVm: PdfReaderViewModel = viewModel(
        key = "reader_$documentId",
        factory = PdfReaderViewModel.Factory(documentId, container)
    )
    val state by readerVm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val semantic = LocalApexSemanticColors.current

    var activeSheet by remember { mutableStateOf(ReaderSheet.NONE) }
    var passwordInput by remember { mutableStateOf("") }
    var showAddBookmarkDialog by remember { mutableStateOf(false) }
    var bookmarkTitleInput by remember { mutableStateOf("") }
    var bookmarkNoteInput by remember { mutableStateOf("") }

    // Zoom & pan state
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (zoomScale * zoomChange).coerceIn(1f, 4f)
        zoomScale = nextScale
        panOffset = if (nextScale > 1f) panOffset + panChange else Offset.Zero
    }

    // Text-to-Speech (Read Aloud)
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsStatusMessage by remember { mutableStateOf<String?>(null) }
    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.getDefault()
                ttsReady = true
            }
        }
        engine
    }
    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    BackHandler {
        if (activeSheet != ReaderSheet.NONE) {
            activeSheet = ReaderSheet.NONE
        } else {
            onBack()
        }
    }

    val listState = rememberLazyListState()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { state.pageCount.coerceAtLeast(1) })

    // Keep LazyColumn / Pager synced when page changes via jump/thumbnail/outline
    LaunchedEffect(state.pageCount) {
        if (state.pageCount > 0 && state.currentPage in 0 until state.pageCount) {
            listState.scrollToItem(state.currentPage)
            pagerState.scrollToPage(state.currentPage)
        }
    }

    LaunchedEffect(listState, state.scrollMode) {
        if (state.scrollMode == ReaderScrollMode.VERTICAL_CONTINUOUS) {
            snapshotFlow { listState.firstVisibleItemIndex }.collect { idx ->
                if (state.pageCount > 0) readerVm.onPageChanged(idx)
            }
        }
    }

    LaunchedEffect(pagerState, state.scrollMode) {
        if (state.scrollMode == ReaderScrollMode.HORIZONTAL_PAGER) {
            snapshotFlow { pagerState.currentPage }.collect { idx ->
                if (state.pageCount > 0) readerVm.onPageChanged(idx)
            }
        }
    }

    fun jumpToPage(target: Int) {
        val clamped = target.coerceIn(0, (state.pageCount - 1).coerceAtLeast(0))
        readerVm.onPageChanged(clamped)
        scope.launch {
            if (state.scrollMode == ReaderScrollMode.VERTICAL_CONTINUOUS) {
                listState.scrollToItem(clamped)
            } else {
                pagerState.scrollToPage(clamped)
            }
        }
    }

    val pageColorFilter = remember(state.readingMode) { colorFilterForReadingMode(state.readingMode) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                when (state.readingMode) {
                    ReadingMode.DARK, ReadingMode.HIGH_CONTRAST -> Color(0xFF05070C)
                    ReadingMode.SEPIA -> Color(0xFF2B241C)
                    ReadingMode.NIGHT -> Color(0xFF14110B)
                    else -> MaterialTheme.colorScheme.background
                }
            )
    ) {
        when {
            state.isLoading -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text("Opening PDF engine…", style = MaterialTheme.typography.bodyMedium)
                }
            }

            state.passwordRequired -> {
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = semantic.warning)
                            Text("Password-Protected PDF", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            "Enter the authorized document password to render this PDF in a private session. Passwords are never logged or saved.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it },
                            label = { Text("Document password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            isError = state.passwordError != null,
                            supportingText = state.passwordError?.let { err -> { Text(err) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reader_password_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TextButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Cancel") }
                            Button(
                                onClick = { readerVm.loadDocument(passwordInput) },
                                enabled = passwordInput.isNotEmpty(),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("reader_unlock_button")
                            ) { Text("Unlock") }
                        }
                    }
                }
            }

            state.errorMessage != null -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(state.errorMessage ?: "Error opening PDF", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onBack) { Text("Back to Library") }
                }
            }

            state.pageCount > 0 -> {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { readerVm.toggleFullScreen() },
                                onDoubleTap = {
                                    if (zoomScale > 1.05f) {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    } else {
                                        zoomScale = 2.1f
                                    }
                                }
                            )
                        }
                        .transformable(state = transformState)
                ) {
                    val density = LocalDensity.current
                    val targetWidthPx = with(density) { (maxWidth.toPx() * 1.35f).toInt().coerceIn(720, 1800) }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = zoomScale,
                                scaleY = zoomScale,
                                translationX = panOffset.x,
                                translationY = panOffset.y
                            )
                    ) {
                        if (state.scrollMode == ReaderScrollMode.VERTICAL_CONTINUOUS) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("reader_vertical_pages"),
                                contentPadding = PaddingValues(
                                    top = if (state.isFullScreen) 16.dp else 96.dp,
                                    bottom = if (state.isFullScreen) 24.dp else 132.dp,
                                    start = 10.dp,
                                    end = 10.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(state.pageCount) { pageIdx ->
                                    LazyPdfPageCard(
                                        pageIndex = pageIdx,
                                        totalPages = state.pageCount,
                                        targetWidthPx = targetWidthPx,
                                        colorFilter = pageColorFilter,
                                        renderPage = { readerVm.renderPageBitmap(pageIdx, targetWidthPx) }
                                    )
                                }
                            }
                        } else {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("reader_horizontal_pager"),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) { pageIdx ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(
                                            top = if (state.isFullScreen) 16.dp else 90.dp,
                                            bottom = if (state.isFullScreen) 16.dp else 128.dp
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    LazyPdfPageCard(
                                        pageIndex = pageIdx,
                                        totalPages = state.pageCount,
                                        targetWidthPx = targetWidthPx,
                                        colorFilter = pageColorFilter,
                                        renderPage = { readerVm.renderPageBitmap(pageIdx, targetWidthPx) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Non-destructive brightness dim overlay
        if (state.brightnessDim > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = state.brightnessDim))
            )
        }

        // Top HUD Bar
        AnimatedVisibility(
            visible = !state.isFullScreen && !state.passwordRequired,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                tonalElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.document?.title ?: "PDF Reader",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (state.pageCount > 0) "Page ${state.currentPage + 1} / ${state.pageCount}" else "",
                                style = ApexMonoLabel,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (state.isPrivateMode) {
                                Text("PRIVATE", style = ApexMonoLabel, color = semantic.warning)
                            }
                        }
                    }
                    IconButton(
                        onClick = { activeSheet = ReaderSheet.SEARCH },
                        modifier = Modifier.testTag("reader_search_button")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.action_search_document))
                    }
                    IconButton(
                        onClick = {
                            if (isSpeaking) {
                                tts.stop()
                                isSpeaking = false
                                ttsStatusMessage = null
                            } else if (ttsReady) {
                                scope.launch {
                                    val text = readerVm.extractCurrentPageTextForSpeech()
                                    if (text.isBlank()) {
                                        ttsStatusMessage = "No selectable text found on page ${state.currentPage + 1} (may be scanned image)."
                                    } else {
                                        ttsStatusMessage = null
                                        isSpeaking = true
                                        tts.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, "apex_tts")
                                    }
                                }
                            }
                        },
                        modifier = Modifier.testTag("reader_tts_button")
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Filled.StopCircle else Icons.Filled.RecordVoiceOver,
                            contentDescription = stringResource(R.string.action_read_aloud),
                            tint = if (isSpeaking) semantic.pdfAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    state.document?.let { doc ->
                        IconButton(onClick = { onPrint(doc) }) {
                            Icon(Icons.Filled.Print, contentDescription = stringResource(R.string.action_print))
                        }
                        IconButton(onClick = { onShare(doc) }) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.action_share))
                        }
                    }
                }
            }
        }

        // TTS feedback toast banner if page had no text
        if (ttsStatusMessage != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 68.dp, start = 16.dp, end = 16.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, semantic.warning)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ttsStatusMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { ttsStatusMessage = null }) { Text("OK") }
                }
            }
        }

        // Bottom HUD Bar (Page slider + Tools)
        AnimatedVisibility(
            visible = !state.isFullScreen && !state.passwordRequired && state.pageCount > 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    if (state.pageCount > 1) {
                        Slider(
                            value = state.currentPage.toFloat(),
                            onValueChange = { jumpToPage(it.toInt()) },
                            valueRange = 0f..(state.pageCount - 1).toFloat(),
                            steps = (state.pageCount - 2).coerceAtLeast(0),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ReaderBottomAction(
                            icon = Icons.Filled.GridView,
                            label = "Pages",
                            onClick = { activeSheet = ReaderSheet.THUMBNAILS }
                        )
                        ReaderBottomAction(
                            icon = Icons.Filled.Bookmarks,
                            label = "Bookmarks (${state.bookmarks.size})",
                            onClick = { activeSheet = ReaderSheet.BOOKMARKS }
                        )
                        ReaderBottomAction(
                            icon = Icons.Filled.BookmarkAdd,
                            label = "Save Page",
                            onClick = {
                                bookmarkTitleInput = "Page ${state.currentPage + 1}"
                                bookmarkNoteInput = ""
                                showAddBookmarkDialog = true
                            }
                        )
                        ReaderBottomAction(
                            icon = Icons.Filled.Tune,
                            label = state.readingMode.label,
                            onClick = { activeSheet = ReaderSheet.DISPLAY }
                        )
                    }
                }
            }
        }
    }

    // Bottom Sheets
    if (activeSheet != ReaderSheet.NONE) {
        ModalBottomSheet(onDismissRequest = { activeSheet = ReaderSheet.NONE }) {
            when (activeSheet) {
                ReaderSheet.THUMBNAILS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .height(420.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Page Thumbnails (${state.pageCount})", style = MaterialTheme.typography.titleLarge)
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 104.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.pageCount) { pageIdx ->
                                val selected = pageIdx == state.currentPage
                                ThumbnailGridItem(
                                    pageIndex = pageIdx,
                                    selected = selected,
                                    renderThumbnail = { readerVm.renderThumbnailBitmap(pageIdx) },
                                    onClick = {
                                        jumpToPage(pageIdx)
                                        activeSheet = ReaderSheet.NONE
                                    }
                                )
                            }
                        }
                    }
                }

                ReaderSheet.BOOKMARKS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .height(420.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Outline & Bookmarks", style = MaterialTheme.typography.titleLarge)
                            TextButton(onClick = {
                                bookmarkTitleInput = "Page ${state.currentPage + 1}"
                                bookmarkNoteInput = ""
                                showAddBookmarkDialog = true
                            }) { Text("+ Add Here") }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (state.outline.isNotEmpty()) {
                                item {
                                    Text("EMBEDDED TABLE OF CONTENTS", style = ApexMonoLabel, color = MaterialTheme.colorScheme.primary)
                                }
                                items(state.outline) { item ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                jumpToPage(item.pageIndex)
                                                activeSheet = ReaderSheet.NONE
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(
                                                start = (12 + item.depth * 14).dp,
                                                end = 12.dp,
                                                top = 10.dp,
                                                bottom = 10.dp
                                            ),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(item.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                            Text("p.${item.pageIndex + 1}", style = ApexMonoLabel, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                            item {
                                Text("PERSONAL BOOKMARKS (${state.bookmarks.size})", style = ApexMonoLabel, color = semantic.pdfAccent)
                            }
                            if (state.bookmarks.isEmpty()) {
                                item {
                                    Text(
                                        "No personal bookmarks yet. Tap Save Page to bookmark important sections.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                items(state.bookmarks, key = { it.id }) { bm ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                jumpToPage(bm.pageIndex)
                                                activeSheet = ReaderSheet.NONE
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Bookmark, contentDescription = null, tint = semantic.pdfAccent)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(bm.title, style = MaterialTheme.typography.titleSmall)
                                                if (bm.note.isNotBlank()) {
                                                    Text(bm.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Text("Page ${bm.pageIndex + 1}", style = ApexMonoLabel, color = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { readerVm.deleteBookmark(bm.id) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete bookmark")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ReaderSheet.SEARCH -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .height(420.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Search Inside PDF", style = MaterialTheme.typography.titleLarge)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = state.searchQuery,
                                onValueChange = readerVm::updateSearchQuery,
                                placeholder = { Text("Search exact text...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(onClick = readerVm::runSearch) { Text("Find") }
                        }
                        if (state.isSearching) {
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                        } else if (state.pageHasNoSelectableText) {
                            Text(
                                "No selectable text layer detected on this page. Image-only scanned PDFs require OCR (Phase 4) before full-text search.",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.warning
                            )
                        } else if (state.searchAttempted && state.searchMatches.isEmpty()) {
                            Text(
                                "No matches found for \"${state.searchQuery}\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.searchMatches) { match ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                jumpToPage(match.pageIndex)
                                                activeSheet = ReaderSheet.NONE
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("Page ${match.pageIndex + 1}", style = ApexMonoLabel, color = MaterialTheme.colorScheme.primary)
                                                Text("${match.matchCountOnPage} hit(s)", style = ApexMonoLabel, color = semantic.success)
                                            }
                                            Text(match.snippet, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ReaderSheet.DISPLAY -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Reading Mode & Display", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Non-destructive filters adjust page rendering only — your original PDF is never modified.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ReadingMode.entries) { mode ->
                                FilterChip(
                                    selected = state.readingMode == mode,
                                    onClick = { readerVm.setReadingMode(mode) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                        Text("Scroll Layout", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ReaderScrollMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = state.scrollMode == mode,
                                    onClick = { readerVm.setScrollMode(mode) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                        Text("Screen Dimming (${(state.brightnessDim * 100).toInt()}%)", style = MaterialTheme.typography.titleSmall)
                        Slider(
                            value = state.brightnessDim,
                            onValueChange = readerVm::setBrightnessDim,
                            valueRange = 0f..0.65f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Zoom: ${(zoomScale * 100).toInt()}%", style = ApexMonoLabel)
                            TextButton(onClick = {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            }) { Text("Reset Zoom") }
                        }
                    }
                }

                ReaderSheet.NONE -> {}
            }
        }
    }

    if (showAddBookmarkDialog) {
        AlertDialog(
            onDismissRequest = { showAddBookmarkDialog = false },
            title = { Text("Add Bookmark (Page ${state.currentPage + 1})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = bookmarkTitleInput,
                        onValueChange = { bookmarkTitleInput = it },
                        label = { Text("Bookmark title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bookmarkNoteInput,
                        onValueChange = { bookmarkNoteInput = it },
                        label = { Text("Optional note") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    readerVm.addBookmark(state.currentPage, bookmarkTitleInput, bookmarkNoteInput)
                    showAddBookmarkDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddBookmarkDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ReaderBottomAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun LazyPdfPageCard(
    pageIndex: Int,
    totalPages: Int,
    targetWidthPx: Int,
    colorFilter: ColorFilter?,
    renderPage: suspend () -> Bitmap?
) {
    var bitmap by remember(pageIndex, targetWidthPx) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(pageIndex, targetWidthPx) {
        bitmap = renderPage()
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = Color.White,
        shadowElevation = 4.dp
    ) {
        val bmp = bitmap
        if (bmp != null) {
            val ratio = (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.4f, 2.5f)
            Box(modifier = Modifier.fillMaxWidth()) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "PDF Page ${pageIndex + 1} of $totalPages",
                    contentScale = ContentScale.FillWidth,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratio)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "${pageIndex + 1} / $totalPages",
                        style = ApexMonoLabel,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.707f)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }
        }
    }
}

@Composable
private fun ThumbnailGridItem(
    pageIndex: Int,
    selected: Boolean,
    renderThumbnail: suspend () -> Bitmap?,
    onClick: () -> Unit
) {
    var bmp by remember(pageIndex) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(pageIndex) { bmp = renderThumbnail() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            val b = bmp
            if (b != null) {
                Image(
                    bitmap = b.asImageBitmap(),
                    contentDescription = "Thumbnail page ${pageIndex + 1}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("Page ${pageIndex + 1}", style = ApexMonoLabel)
    }
}

private fun colorFilterForReadingMode(mode: ReadingMode): ColorFilter? = when (mode) {
    ReadingMode.ORIGINAL -> null
    ReadingMode.DARK -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 238f,
                0f, -1f, 0f, 0f, 240f,
                0f, 0f, -1f, 0f, 246f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    ReadingMode.SEPIA -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.96f, 0.04f, 0f, 0f, 10f,
                0f, 0.90f, 0f, 0f, 4f,
                0f, 0f, 0.75f, 0f, -8f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    ReadingMode.GRAYSCALE -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    ReadingMode.HIGH_CONTRAST -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1.5f, 0f, 0f, 0f, -60f,
                0f, 1.5f, 0f, 0f, -60f,
                0f, 0f, 1.5f, 0f, -60f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    ReadingMode.NIGHT -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                -0.95f, 0f, 0f, 0f, 240f,
                0f, -0.88f, 0f, 0f, 214f,
                0f, 0f, -0.78f, 0f, 170f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
}
