package com.example.feature.reader

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.core.database.BookmarkEntity
import com.example.core.database.DocumentEntity
import com.example.core.model.PdfOutlineItem
import com.example.core.model.PdfSearchMatch
import com.example.core.model.ReaderScrollMode
import com.example.core.model.ReadingMode
import com.example.engine.rendering.PdfRenderSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class PdfReaderUiState(
    val isLoading: Boolean = true,
    val document: DocumentEntity? = null,
    val pageCount: Int = 0,
    val currentPage: Int = 0,
    val readingMode: ReadingMode = ReadingMode.ORIGINAL,
    val scrollMode: ReaderScrollMode = ReaderScrollMode.VERTICAL_CONTINUOUS,
    val brightnessDim: Float = 0f,
    val isFullScreen: Boolean = false,
    val isPrivateMode: Boolean = false,
    val passwordRequired: Boolean = false,
    val passwordError: String? = null,
    val errorMessage: String? = null,
    val outline: List<PdfOutlineItem> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val searchMatches: List<PdfSearchMatch> = emptyList(),
    val searchAttempted: Boolean = false,
    val pageHasNoSelectableText: Boolean = false
)

class PdfReaderViewModel(
    private val documentId: Long,
    private val container: AppContainer
) : ViewModel() {

    private val _uiState = MutableStateFlow(PdfReaderUiState())
    val uiState: StateFlow<PdfReaderUiState> = _uiState.asStateFlow()

    private var session: PdfRenderSession? = null
    private var activePassword: String? = null
    private var sessionStartedAtMs: Long = System.currentTimeMillis()
    private var recordHistoryAllowed: Boolean = true

    init {
        loadDocument(password = null)
        observeBookmarks()
    }

    private fun observeBookmarks() {
        viewModelScope.launch {
            container.repository.observeBookmarks(documentId).collect { list ->
                _uiState.update { it.copy(bookmarks = list) }
            }
        }
    }

    fun loadDocument(password: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, passwordError = null) }
            try {
                val prefs = container.preferencesRepository.preferences.first()
                recordHistoryAllowed = !prefs.privateReadingMode && prefs.readingHistoryEnabled

                val doc = container.repository.getDocument(documentId)
                if (doc == null) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Document record not found.") }
                    return@launch
                }
                val file = File(doc.localPath)
                if (!file.exists()) {
                    _uiState.update { it.copy(isLoading = false, document = doc, errorMessage = "Local PDF file is missing.") }
                    return@launch
                }

                val inspection = container.documentEngine.inspect(file, password)
                if (inspection.isEncrypted && password == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            document = doc,
                            passwordRequired = true,
                            isPrivateMode = prefs.privateReadingMode,
                            readingMode = prefs.defaultReadingMode,
                            scrollMode = prefs.defaultScrollMode
                        )
                    }
                    return@launch
                }
                if (!inspection.isValidPdf || (inspection.isEncrypted && inspection.pageCount == 0)) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            document = doc,
                            passwordRequired = inspection.isEncrypted,
                            passwordError = if (inspection.isEncrypted) "Incorrect password. Please try again." else null,
                            errorMessage = if (!inspection.isEncrypted) inspection.errorMessage else null
                        )
                    }
                    return@launch
                }

                session?.close()
                session = container.renderingEngine.openSession(file, password)
                activePassword = password
                sessionStartedAtMs = System.currentTimeMillis()

                val count = session?.pageCount ?: inspection.pageCount
                val resumePage = if (recordHistoryAllowed) doc.lastReadPage.coerceIn(0, (count - 1).coerceAtLeast(0)) else 0

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        document = doc,
                        pageCount = count,
                        currentPage = resumePage,
                        readingMode = prefs.defaultReadingMode,
                        scrollMode = prefs.defaultScrollMode,
                        isPrivateMode = prefs.privateReadingMode,
                        passwordRequired = false,
                        passwordError = null,
                        outline = inspection.outline
                    )
                }

                container.repository.recordReadingProgress(
                    documentId = doc.id,
                    pageIndex = resumePage,
                    pageCount = count,
                    recordHistory = recordHistoryAllowed
                )
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        passwordError = if (password != null) "Unable to unlock with provided password." else null,
                        errorMessage = if (password == null) e.message ?: "Failed to open PDF." else null
                    )
                }
            }
        }
    }

    suspend fun renderPageBitmap(pageIndex: Int, widthPx: Int): Bitmap? {
        return session?.renderPage(pageIndex, widthPx)
    }

    suspend fun renderThumbnailBitmap(pageIndex: Int): Bitmap? {
        return session?.renderThumbnail(pageIndex, 220)
    }

    fun onPageChanged(pageIndex: Int) {
        val total = _uiState.value.pageCount
        if (total <= 0) return
        val clamped = pageIndex.coerceIn(0, total - 1)
        if (_uiState.value.currentPage == clamped) return
        _uiState.update { it.copy(currentPage = clamped) }
        val docId = _uiState.value.document?.id ?: return
        viewModelScope.launch {
            container.repository.recordReadingProgress(
                documentId = docId,
                pageIndex = clamped,
                pageCount = total,
                recordHistory = recordHistoryAllowed
            )
        }
    }

    fun setReadingMode(mode: ReadingMode) {
        _uiState.update { it.copy(readingMode = mode) }
    }

    fun setScrollMode(mode: ReaderScrollMode) {
        _uiState.update { it.copy(scrollMode = mode) }
    }

    fun setBrightnessDim(dim: Float) {
        _uiState.update { it.copy(brightnessDim = dim.coerceIn(0f, 0.65f)) }
    }

    fun toggleFullScreen() {
        _uiState.update { it.copy(isFullScreen = !it.isFullScreen) }
    }

    fun addBookmark(pageIndex: Int, title: String, note: String) {
        val docId = _uiState.value.document?.id ?: return
        viewModelScope.launch {
            container.repository.addBookmark(docId, pageIndex, title, note, "Personal")
        }
    }

    fun deleteBookmark(bookmarkId: Long) {
        viewModelScope.launch {
            container.repository.deleteBookmark(bookmarkId)
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun runSearch() {
        val doc = _uiState.value.document ?: return
        val query = _uiState.value.searchQuery.trim()
        if (query.isEmpty()) {
            _uiState.update { it.copy(searchMatches = emptyList(), searchAttempted = false) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, searchAttempted = true) }
            try {
                val file = File(doc.localPath)
                val matches = container.documentEngine.searchText(file, query, false, activePassword)
                val samplePageText = container.documentEngine.extractPageText(file, _uiState.value.currentPage, activePassword)
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        searchMatches = matches,
                        pageHasNoSelectableText = matches.isEmpty() && samplePageText.isBlank()
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSearching = false, searchMatches = emptyList()) }
            }
        }
    }

    suspend fun extractCurrentPageTextForSpeech(): String {
        val doc = _uiState.value.document ?: return ""
        return runCatching {
            container.documentEngine.extractPageText(
                file = File(doc.localPath),
                pageIndex = _uiState.value.currentPage,
                password = activePassword
            )
        }.getOrDefault("")
    }

    override fun onCleared() {
        super.onCleared()
        val elapsed = (System.currentTimeMillis() - sessionStartedAtMs).coerceAtLeast(0L)
        val state = _uiState.value
        val docId = state.document?.id
        if (docId != null && recordHistoryAllowed && state.pageCount > 0) {
            // Best-effort close; session cleanup is synchronous
        }
        session?.close()
        session = null
    }

    class Factory(
        private val documentId: Long,
        private val container: AppContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PdfReaderViewModel(documentId, container) as T
        }
    }
}
