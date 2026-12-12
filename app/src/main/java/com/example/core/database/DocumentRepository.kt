package com.example.core.database

import kotlinx.coroutines.flow.Flow
import java.io.File

class DocumentRepository(
    private val documentDao: DocumentDao,
    private val folderDao: FolderDao,
    private val bookmarkDao: BookmarkDao,
    private val jobDao: ProcessingJobDao
) {
    val activeDocuments: Flow<List<DocumentEntity>> = documentDao.observeAllActiveDocuments()
    val recentDocuments: Flow<List<DocumentEntity>> = documentDao.observeRecentDocuments()
    val favoriteDocuments: Flow<List<DocumentEntity>> = documentDao.observeFavoriteDocuments()
    val trashedDocuments: Flow<List<DocumentEntity>> = documentDao.observeTrashedDocuments()
    val exactDuplicates: Flow<List<DocumentEntity>> = documentDao.observeExactDuplicates()
    val folders: Flow<List<FolderEntity>> = folderDao.observeAllFolders()
    val recentJobs: Flow<List<ProcessingJobEntity>> = jobDao.observeRecentJobs()

    fun observeDocument(id: Long): Flow<DocumentEntity?> = documentDao.observeDocumentById(id)

    suspend fun getDocument(id: Long): DocumentEntity? = documentDao.getDocumentById(id)

    suspend fun getActiveDocumentCount(): Int = documentDao.getActiveCount()

    suspend fun addDocument(entity: DocumentEntity): Long = documentDao.insert(entity)

    suspend fun updateDocument(entity: DocumentEntity) = documentDao.update(entity)

    suspend fun toggleFavorite(document: DocumentEntity) {
        documentDao.setFavorite(document.id, !document.isFavorite)
    }

    suspend fun assignFolder(documentId: Long, folderId: Long?) {
        documentDao.assignFolder(documentId, folderId)
    }

    suspend fun moveToTrash(documentId: Long) {
        documentDao.setTrashed(documentId, true)
    }

    suspend fun restoreFromTrash(documentId: Long) {
        documentDao.setTrashed(documentId, false)
    }

    suspend fun deletePermanently(document: DocumentEntity) {
        val file = File(document.localPath)
        if (file.exists()) {
            file.delete()
        }
        documentDao.deletePermanently(document.id)
    }

    suspend fun emptyTrash() {
        val trashed = documentDao.getTrashedSnapshot()
        trashed.forEach { doc ->
            val file = File(doc.localPath)
            if (file.exists()) file.delete()
            documentDao.deletePermanently(doc.id)
        }
    }

    suspend fun recordReadingProgress(
        documentId: Long,
        pageIndex: Int,
        pageCount: Int,
        deltaDurationMs: Long = 0L,
        recordHistory: Boolean
    ) {
        if (!recordHistory) return
        val progress = if (pageCount <= 1) 1f else ((pageIndex + 1).toFloat() / pageCount.toFloat()).coerceIn(0f, 1f)
        documentDao.updateReadingState(
            id = documentId,
            openedAt = System.currentTimeMillis(),
            pageIndex = pageIndex,
            progress = progress,
            deltaDurationMs = deltaDurationMs
        )
    }

    suspend fun updateMetadata(
        documentId: Long,
        title: String,
        author: String,
        subject: String,
        keywords: String
    ) {
        documentDao.updateMetadataFields(documentId, title, author, subject, keywords)
    }

    // Folders
    suspend fun createFolder(name: String, colorHex: Long): Long {
        return folderDao.insert(FolderEntity(name = name.trim(), colorHex = colorHex))
    }

    suspend fun deleteFolder(folderId: Long) = folderDao.deleteById(folderId)

    // Bookmarks
    fun observeBookmarks(documentId: Long): Flow<List<BookmarkEntity>> =
        bookmarkDao.observeForDocument(documentId)

    suspend fun addBookmark(documentId: Long, pageIndex: Int, title: String, note: String, category: String): Long {
        return bookmarkDao.insert(
            BookmarkEntity(
                documentId = documentId,
                pageIndex = pageIndex,
                title = title.trim().ifBlank { "Page ${pageIndex + 1}" },
                note = note.trim(),
                category = category
            )
        )
    }

    suspend fun updateBookmark(bookmark: BookmarkEntity) = bookmarkDao.update(bookmark)

    suspend fun deleteBookmark(bookmarkId: Long) = bookmarkDao.deleteById(bookmarkId)

    // Processing Jobs
    suspend fun insertJob(job: ProcessingJobEntity): Long = jobDao.insert(job)

    suspend fun updateJob(job: ProcessingJobEntity) = jobDao.update(job)

    suspend fun clearJobHistory() = jobDao.clearHistory()
}
