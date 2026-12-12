package com.example.feature

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.core.database.DocumentEntity
import com.example.core.database.FolderEntity
import com.example.core.database.ProcessingJobEntity
import com.example.core.datastore.UserPreferences
import com.example.core.model.DocumentMetadata
import com.example.core.model.ImageScaleMode
import com.example.core.model.JobStatus
import com.example.core.model.PageEditItem
import com.example.core.model.PageSizePreset
import com.example.core.model.PdfProtectionConfig
import com.example.core.model.ReaderScrollMode
import com.example.core.model.ReadingMode
import com.example.core.model.TextExtractionResult
import com.example.core.model.ThemePreset
import com.example.core.model.WatermarkConfig
import com.example.core.security.FileSizeFormatter
import com.example.core.storage.StorageUsageSnapshot
import com.example.engine.creation.ImagePageInput
import com.example.engine.print.PdfPrintHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class WorkstationBannerEvent(
    val message: String,
    val isError: Boolean = false,
    val createdDocumentId: Long? = null
)

class WorkstationViewModel(
    val container: AppContainer
) : ViewModel() {

    private val repository = container.repository
    private val prefsRepo = container.preferencesRepository

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserPreferences()
    )

    val activeDocuments: StateFlow<List<DocumentEntity>> = repository.activeDocuments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val recentDocuments: StateFlow<List<DocumentEntity>> = repository.recentDocuments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val favoriteDocuments: StateFlow<List<DocumentEntity>> = repository.favoriteDocuments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val trashedDocuments: StateFlow<List<DocumentEntity>> = repository.trashedDocuments.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val exactDuplicates: StateFlow<List<DocumentEntity>> = repository.exactDuplicates.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val folders: StateFlow<List<FolderEntity>> = repository.folders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val recentJobs: StateFlow<List<ProcessingJobEntity>> = repository.recentJobs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _storageSnapshot = MutableStateFlow(container.storageManager.getStorageUsage())
    val storageSnapshot: StateFlow<StorageUsageSnapshot> = _storageSnapshot.asStateFlow()

    private val _events = MutableSharedFlow<WorkstationBannerEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<WorkstationBannerEvent> = _events.asSharedFlow()

    private val _extractedTextResult = MutableStateFlow<Pair<String, TextExtractionResult>?>(null)
    val extractedTextResult: StateFlow<Pair<String, TextExtractionResult>?> = _extractedTextResult.asStateFlow()

    init {
        ensureStarterGuideDocument()
    }

    private fun ensureStarterGuideDocument() {
        viewModelScope.launch {
            try {
                if (repository.getActiveDocumentCount() == 0) {
                    val created = container.creationEngine.createWelcomeGuidePdf()
                    val inspection = container.documentEngine.inspect(created.file)
                    repository.addDocument(
                        DocumentEntity(
                            title = created.title,
                            fileName = created.file.name,
                            localPath = created.file.absolutePath,
                            fileSizeBytes = created.verification.fileSizeBytes,
                            pageCount = created.verification.pageCount,
                            sha256 = created.verification.sha256,
                            pdfVersion = inspection.pdfVersion.ifBlank { "1.4" },
                            category = "TECHNICAL",
                            isFavorite = true,
                            isSample = true,
                            author = "Apex PDF Studio Engineering",
                            subject = "Offline Workstation Guide & Unicode Verification",
                            keywords = "offline, pdf, security, unicode, aes-256"
                        )
                    )
                    refreshStorageUsage()
                }
            } catch (_: Exception) {
                // Non-fatal starter generation
            }
        }
    }

    fun refreshStorageUsage() {
        _storageSnapshot.value = container.storageManager.getStorageUsage()
    }

    // Preferences actions
    fun completeOnboarding() = viewModelScope.launch { prefsRepo.setOnboardingCompleted(true) }
    fun setThemePreset(preset: ThemePreset) = viewModelScope.launch { prefsRepo.setThemePreset(preset) }
    fun setDefaultReadingMode(mode: ReadingMode) = viewModelScope.launch { prefsRepo.setDefaultReadingMode(mode) }
    fun setDefaultScrollMode(mode: ReaderScrollMode) = viewModelScope.launch { prefsRepo.setDefaultScrollMode(mode) }
    fun setPrivateReadingMode(enabled: Boolean) = viewModelScope.launch { prefsRepo.setPrivateReadingMode(enabled) }
    fun setReadingHistoryEnabled(enabled: Boolean) = viewModelScope.launch { prefsRepo.setReadingHistoryEnabled(enabled) }
    fun setDefaultPageSize(size: PageSizePreset) = viewModelScope.launch { prefsRepo.setDefaultPageSize(size) }

    // Library actions
    fun toggleFavorite(doc: DocumentEntity) = viewModelScope.launch { repository.toggleFavorite(doc) }
    fun createFolder(name: String, colorHex: Long) = viewModelScope.launch {
        if (name.isNotBlank()) repository.createFolder(name, colorHex)
    }
    fun deleteFolder(folderId: Long) = viewModelScope.launch { repository.deleteFolder(folderId) }
    fun assignFolder(docId: Long, folderId: Long?) = viewModelScope.launch { repository.assignFolder(docId, folderId) }
    fun moveToTrash(docId: Long) = viewModelScope.launch {
        repository.moveToTrash(docId)
        _events.emit(WorkstationBannerEvent("Moved to Trash"))
    }
    fun restoreFromTrash(docId: Long) = viewModelScope.launch {
        repository.restoreFromTrash(docId)
        _events.emit(WorkstationBannerEvent("Restored to Document Library"))
    }
    fun deletePermanently(doc: DocumentEntity) = viewModelScope.launch {
        repository.deletePermanently(doc)
        refreshStorageUsage()
        _events.emit(WorkstationBannerEvent("Deleted permanently"))
    }
    fun emptyTrash() = viewModelScope.launch {
        repository.emptyTrash()
        refreshStorageUsage()
        _events.emit(WorkstationBannerEvent("Trash emptied"))
    }

    fun clearCache() = viewModelScope.launch {
        container.renderingEngine.clearMemoryCache()
        val freed = container.storageManager.clearTemporaryFiles()
        refreshStorageUsage()
        _events.emit(WorkstationBannerEvent("Cleared temporary staging (${FileSizeFormatter.format(freed)})"))
    }

    fun clearJobHistory() = viewModelScope.launch {
        repository.clearJobHistory()
        _events.emit(WorkstationBannerEvent("Processing history cleared"))
    }

    fun importPdfUri(uri: Uri, onImported: (Long) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val (file, displayTitle) = container.storageManager.importUriToManagedFile(uri)
                val inspection = container.documentEngine.inspect(file)
                if (!inspection.isValidPdf) {
                    file.delete()
                    _events.emit(
                        WorkstationBannerEvent(
                            inspection.errorMessage ?: "Selected file is not a valid PDF.",
                            isError = true
                        )
                    )
                    return@launch
                }
                val docId = repository.addDocument(
                    DocumentEntity(
                        title = inspection.metadata.title.ifBlank { displayTitle },
                        fileName = file.name,
                        localPath = file.absolutePath,
                        sourceUri = uri.toString(),
                        fileSizeBytes = inspection.fileSizeBytes,
                        pageCount = inspection.pageCount.coerceAtLeast(1),
                        sha256 = inspection.sha256,
                        pdfVersion = inspection.pdfVersion.ifBlank { "1.7" },
                        isProtected = inspection.isEncrypted,
                        author = inspection.metadata.author,
                        subject = inspection.metadata.subject,
                        keywords = inspection.metadata.keywords
                    )
                )
                refreshStorageUsage()
                _events.emit(WorkstationBannerEvent("Imported \"$displayTitle\"", createdDocumentId = docId))
                onImported(docId)
            } catch (e: Exception) {
                _events.emit(WorkstationBannerEvent("Import failed: ${e.message}", isError = true))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun createPdfFromText(
        title: String,
        body: String,
        author: String,
        pageSize: PageSizePreset,
        includeHeaderFooter: Boolean,
        includePageNumbers: Boolean,
        onCreated: (Long) -> Unit = {}
    ) {
        runTrackedJob(
            operationType = "Create PDF (Text)",
            inputSummary = title.ifBlank { "Untitled Document" },
            inputBytes = body.toByteArray().size.toLong()
        ) {
            val out = container.creationEngine.createFromText(
                title = title,
                body = body,
                author = author,
                pageSize = pageSize,
                includeHeaderFooter = includeHeaderFooter,
                includePageNumbers = includePageNumbers
            )
            registerCreatedPdf(out.file, out.title, out.verification.pageCount, out.verification.sha256, false, author)
        }?.invokeOnCompletion { }
        // Let's keep callback cleanly inside a helper below
    }

    fun createPdfFromTextWithCallback(
        title: String,
        body: String,
        author: String,
        pageSize: PageSizePreset,
        includeHeaderFooter: Boolean,
        includePageNumbers: Boolean,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            executeTrackedDocumentJob(
                operationType = "Create PDF (Text)",
                inputSummary = title.ifBlank { "Untitled Document" },
                inputBytes = body.toByteArray().size.toLong(),
                onCreated = onCreated
            ) {
                val out = container.creationEngine.createFromText(
                    title = title,
                    body = body,
                    author = author,
                    pageSize = pageSize,
                    includeHeaderFooter = includeHeaderFooter,
                    includePageNumbers = includePageNumbers
                )
                registerCreatedPdf(out.file, out.title, out.verification.pageCount, out.verification.sha256, false, author)
            }
        }
    }

    fun createPdfFromImages(
        title: String,
        images: List<ImagePageInput>,
        pageSize: PageSizePreset,
        scaleMode: ImageScaleMode,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            executeTrackedDocumentJob(
                operationType = "Images to PDF",
                inputSummary = "${images.size} image(s)",
                inputBytes = 0L,
                onCreated = onCreated
            ) {
                val out = container.creationEngine.createFromImages(
                    title = title,
                    images = images,
                    pageSize = pageSize,
                    scaleMode = scaleMode
                )
                registerCreatedPdf(out.file, out.title, out.verification.pageCount, out.verification.sha256, false)
            }
        }
    }

    fun mergeDocuments(docs: List<DocumentEntity>, outputTitle: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            executeTrackedDocumentJob(
                operationType = "Merge PDFs",
                inputSummary = "${docs.size} PDFs",
                inputBytes = docs.sumOf { it.fileSizeBytes },
                onCreated = onCreated
            ) {
                val out = container.manipulationEngine.mergePdfs(
                    sourceFiles = docs.map { File(it.localPath) },
                    outputTitle = outputTitle
                )
                registerCreatedPdf(out.file, out.title, out.verification.pageCount, out.verification.sha256, false)
            }
        }
    }

    fun splitDocument(
        doc: DocumentEntity,
        rangeExpression: String,
        removeMode: Boolean,
        outputTitle: String,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            executeTrackedDocumentJob(
                operationType = if (removeMode) "Remove Pages" else "Split / Extract Pages",
                inputSummary = "${doc.title} ($rangeExpression)",
                inputBytes = doc.fileSizeBytes,
                onCreated = onCreated
            ) {
                val out = container.manipulationEngine.splitExtractPages(
                    sourceFile = File(doc.localPath),
                    pageRangeExpression = rangeExpression,
                    removeMode = removeMode,
                    outputTitle = outputTitle
                )
                registerCreatedPdf(out.file, out.title, out.verification.pageCount, out.verification.sha256, false)
            }
        }
    }

    fun organizeDocumentPages(
        doc: DocumentEntity,
        edits: List<PageEditItem>,
        outputTitle: String,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            executeTrackedDocumentJob(
                operationType = "Organize Pages",
                inputSummary = "${doc.title} -> ${edits.size} pg",
                inputBytes = doc.fileSizeBytes,
                onCreated = onCreated
            ) {
                val out = container.manipulationEngine.organizePages(
                    sourceFile = File(doc.localPath),
                    pageEdits = edits,
                    outputTitle = outputTitle
                )
                registerCreatedPdf(out.file, out.title, out.verification.pageCount, out.verification.sha256, false)
            }
        }
    }

    fun applyWatermark(
        doc: DocumentEntity,
        config: WatermarkConfig,
        outputTitle: String,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            executeTrackedDocumentJob(
                operationType = "Watermark PDF",
                inputSummary = "${doc.title} (\"${config.text}\")",
                inputBytes = doc.fileSizeBytes,
                onCreated = onCreated
            ) {
                val out = container.manipulationEngine.applyWatermark(
                    sourceFile = File(doc.localPath),
                    config = config,
                    outputTitle = outputTitle
                )
                registerCreatedPdf(out.file, out.title, out.verification.pageCount, out.verification.sha256, false)
            }
        }
    }

    fun protectDocument(
        doc: DocumentEntity,
        config: PdfProtectionConfig,
        outputTitle: String,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            executeTrackedDocumentJob(
                operationType = "Protect PDF (AES-256)",
                inputSummary = doc.title,
                inputBytes = doc.fileSizeBytes,
                onCreated = onCreated
            ) {
                val out = container.manipulationEngine.protectPdf(
                    sourceFile = File(doc.localPath),
                    config = config,
                    outputTitle = outputTitle
                )
                registerCreatedPdf(out.file, out.title, out.verification.pageCount, out.verification.sha256, true)
            }
        }
    }

    fun unlockDocument(
        doc: DocumentEntity,
        password: String,
        outputTitle: String,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            executeTrackedDocumentJob(
                operationType = "Unlock Authorized PDF",
                inputSummary = doc.title,
                inputBytes = doc.fileSizeBytes,
                onCreated = onCreated
            ) {
                val out = container.manipulationEngine.unlockPdf(
                    sourceFile = File(doc.localPath),
                    currentPassword = password,
                    outputTitle = outputTitle
                )
                registerCreatedPdf(out.file, out.title, out.verification.pageCount, out.verification.sha256, false)
            }
        }
    }

    fun updateDocumentMetadata(
        doc: DocumentEntity,
        metadata: DocumentMetadata,
        sanitizeAll: Boolean,
        outputTitle: String,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            executeTrackedDocumentJob(
                operationType = if (sanitizeAll) "Sanitize Metadata" else "Edit Metadata",
                inputSummary = doc.title,
                inputBytes = doc.fileSizeBytes,
                onCreated = onCreated
            ) {
                val out = container.manipulationEngine.updateMetadata(
                    sourceFile = File(doc.localPath),
                    metadata = metadata,
                    sanitizeAll = sanitizeAll,
                    outputTitle = outputTitle
                )
                registerCreatedPdf(
                    file = out.file,
                    title = if (sanitizeAll) out.title else metadata.title.ifBlank { out.title },
                    pageCount = out.verification.pageCount,
                    sha256 = out.verification.sha256,
                    isProtected = false,
                    author = if (sanitizeAll) "" else metadata.author,
                    subject = if (sanitizeAll) "" else metadata.subject,
                    keywords = if (sanitizeAll) "" else metadata.keywords
                )
            }
        }
    }

    fun extractTextFromDocument(doc: DocumentEntity) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                if (doc.isProtected) {
                    _events.emit(WorkstationBannerEvent("Unlock encrypted PDF before extracting text.", isError = true))
                    return@launch
                }
                val result = container.documentEngine.extractAllText(File(doc.localPath))
                _extractedTextResult.value = doc.title to result
            } catch (e: Exception) {
                _events.emit(WorkstationBannerEvent("Text extraction failed: ${e.message}", isError = true))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun clearExtractedTextResult() {
        _extractedTextResult.value = null
    }

    fun exportPdfToImages(
        doc: DocumentEntity,
        pageRange: String,
        dpi: Int,
        asPng: Boolean,
        onExported: (List<File>) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val jobId = repository.insertJob(
                ProcessingJobEntity(
                    operationType = "PDF to Images (${if (asPng) "PNG" else "JPEG"} ${dpi}DPI)",
                    status = JobStatus.PROCESSING.name,
                    inputSummary = doc.title,
                    inputBytes = doc.fileSizeBytes
                )
            )
            try {
                if (doc.isProtected) {
                    throw IllegalStateException("Unlock encrypted PDF before exporting to images.")
                }
                val out = container.manipulationEngine.exportPagesToImages(
                    sourceFile = File(doc.localPath),
                    pageRangeExpression = pageRange,
                    dpi = dpi,
                    asPng = asPng,
                    baseName = doc.fileName.removeSuffix(".pdf")
                )
                repository.updateJob(
                    ProcessingJobEntity(
                        id = jobId,
                        operationType = "PDF to Images (${if (asPng) "PNG" else "JPEG"})",
                        status = JobStatus.COMPLETED.name,
                        inputSummary = doc.title,
                        outputFileName = "${out.exportedFiles.size} image(s)",
                        inputBytes = doc.fileSizeBytes,
                        outputBytes = out.totalBytes,
                        completedAt = System.currentTimeMillis(),
                        verificationPassed = true
                    )
                )
                refreshStorageUsage()
                _events.emit(WorkstationBannerEvent("Exported ${out.exportedFiles.size} page image(s) to Exports"))
                onExported(out.exportedFiles)
            } catch (e: Exception) {
                repository.updateJob(
                    ProcessingJobEntity(
                        id = jobId,
                        operationType = "PDF to Images",
                        status = JobStatus.FAILED.name,
                        inputSummary = doc.title,
                        inputBytes = doc.fileSizeBytes,
                        completedAt = System.currentTimeMillis(),
                        verificationPassed = false,
                        errorMessage = e.message
                    )
                )
                _events.emit(WorkstationBannerEvent("Image export failed: ${e.message}", isError = true))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun shareDocument(context: Context, doc: DocumentEntity) {
        try {
            val uri = container.storageManager.getShareableUri(File(doc.localPath))
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, doc.title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share PDF"))
        } catch (e: Exception) {
            viewModelScope.launch {
                _events.emit(WorkstationBannerEvent("Unable to share file: ${e.message}", isError = true))
            }
        }
    }

    fun shareImageFile(context: Context, file: File) {
        try {
            val uri = container.storageManager.getShareableUri(file)
            val mime = if (file.name.endsWith(".png", ignoreCase = true)) "image/png" else "image/jpeg"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Exported Page"))
        } catch (e: Exception) {
            viewModelScope.launch {
                _events.emit(WorkstationBannerEvent("Share failed: ${e.message}", isError = true))
            }
        }
    }

    fun printDocument(context: Context, doc: DocumentEntity) {
        if (doc.isProtected) {
            viewModelScope.launch {
                _events.emit(WorkstationBannerEvent("Unlock encrypted PDF before printing.", isError = true))
            }
            return
        }
        PdfPrintHelper.printPdf(context, File(doc.localPath), doc.title)
    }

    private fun runTrackedJob(
        operationType: String,
        inputSummary: String,
        inputBytes: Long,
        block: suspend () -> Pair<Long, File>
    ) = viewModelScope.launch {
        executeTrackedDocumentJob(operationType, inputSummary, inputBytes, {}, block)
    }

    private suspend fun executeTrackedDocumentJob(
        operationType: String,
        inputSummary: String,
        inputBytes: Long,
        onCreated: (Long) -> Unit,
        block: suspend () -> Pair<Long, File>
    ) {
        _isBusy.value = true
        val start = System.currentTimeMillis()
        val jobId = repository.insertJob(
            ProcessingJobEntity(
                operationType = operationType,
                status = JobStatus.PROCESSING.name,
                inputSummary = inputSummary,
                inputBytes = inputBytes,
                startedAt = start
            )
        )
        try {
            val (docId, file) = block()
            repository.updateJob(
                ProcessingJobEntity(
                    id = jobId,
                    operationType = operationType,
                    status = JobStatus.COMPLETED.name,
                    inputSummary = inputSummary,
                    outputDocumentId = docId,
                    outputFileName = file.name,
                    inputBytes = inputBytes,
                    outputBytes = file.length(),
                    startedAt = start,
                    completedAt = System.currentTimeMillis(),
                    verificationPassed = true
                )
            )
            refreshStorageUsage()
            _events.emit(
                WorkstationBannerEvent(
                    message = "$operationType completed & verified (${file.name})",
                    createdDocumentId = docId
                )
            )
            onCreated(docId)
        } catch (e: Exception) {
            repository.updateJob(
                ProcessingJobEntity(
                    id = jobId,
                    operationType = operationType,
                    status = JobStatus.FAILED.name,
                    inputSummary = inputSummary,
                    inputBytes = inputBytes,
                    startedAt = start,
                    completedAt = System.currentTimeMillis(),
                    verificationPassed = false,
                    errorMessage = e.message ?: "Operation failed"
                )
            )
            _events.emit(
                WorkstationBannerEvent(
                    message = "$operationType failed: ${e.message ?: "Unknown error"}",
                    isError = true
                )
            )
        } finally {
            _isBusy.value = false
        }
    }

    private suspend fun registerCreatedPdf(
        file: File,
        title: String,
        pageCount: Int,
        sha256: String,
        isProtected: Boolean,
        author: String = "",
        subject: String = "",
        keywords: String = ""
    ): Pair<Long, File> {
        val docId = repository.addDocument(
            DocumentEntity(
                title = title,
                fileName = file.name,
                localPath = file.absolutePath,
                fileSizeBytes = file.length(),
                pageCount = pageCount,
                sha256 = sha256,
                isProtected = isProtected,
                author = author,
                subject = subject,
                keywords = keywords
            )
        )
        return docId to file
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WorkstationViewModel(container) as T
        }
    }
}
