package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents WHERE isTrashed = 0 ORDER BY updatedAt DESC")
    fun observeAllActiveDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isTrashed = 0 AND lastOpenedAt > 0 ORDER BY lastOpenedAt DESC LIMIT 12")
    fun observeRecentDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isTrashed = 0 AND isFavorite = 1 ORDER BY updatedAt DESC")
    fun observeFavoriteDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isTrashed = 1 ORDER BY updatedAt DESC")
    fun observeTrashedDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id")
    fun observeDocumentById(id: Long): Flow<DocumentEntity?>

    @Query("SELECT * FROM documents WHERE id = :id")
    suspend fun getDocumentById(id: Long): DocumentEntity?

    @Query("SELECT COUNT(*) FROM documents WHERE isTrashed = 0")
    suspend fun getActiveCount(): Int

    @Query("SELECT * FROM documents WHERE isTrashed = 0 AND sha256 != '' AND sha256 IN (SELECT sha256 FROM documents WHERE isTrashed = 0 AND sha256 != '' GROUP BY sha256 HAVING COUNT(*) > 1) ORDER BY sha256, updatedAt DESC")
    fun observeExactDuplicates(): Flow<List<DocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(document: DocumentEntity): Long

    @Update
    suspend fun update(document: DocumentEntity)

    @Query("UPDATE documents SET isFavorite = :favorite, updatedAt = :timestamp WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET folderId = :folderId, updatedAt = :timestamp WHERE id = :id")
    suspend fun assignFolder(id: Long, folderId: Long?, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET isTrashed = :trashed, updatedAt = :timestamp WHERE id = :id")
    suspend fun setTrashed(id: Long, trashed: Boolean, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET lastOpenedAt = :openedAt, lastReadPage = :pageIndex, readingProgress = :progress, readingDurationMs = readingDurationMs + :deltaDurationMs WHERE id = :id")
    suspend fun updateReadingState(
        id: Long,
        openedAt: Long,
        pageIndex: Int,
        progress: Float,
        deltaDurationMs: Long
    )

    @Query("UPDATE documents SET title = :title, author = :author, subject = :subject, keywords = :keywords, updatedAt = :timestamp WHERE id = :id")
    suspend fun updateMetadataFields(
        id: Long,
        title: String,
        author: String,
        subject: String,
        keywords: String,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deletePermanently(id: Long)

    @Query("SELECT * FROM documents WHERE isTrashed = 1")
    suspend fun getTrashedSnapshot(): List<DocumentEntity>
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY name ASC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(folder: FolderEntity): Long

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE documentId = :documentId ORDER BY pageIndex ASC, createdAt DESC")
    fun observeForDocument(documentId: Long): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Update
    suspend fun update(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ProcessingJobDao {
    @Query("SELECT * FROM processing_jobs ORDER BY startedAt DESC LIMIT 50")
    fun observeRecentJobs(): Flow<List<ProcessingJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(job: ProcessingJobEntity): Long

    @Update
    suspend fun update(job: ProcessingJobEntity)

    @Query("DELETE FROM processing_jobs")
    suspend fun clearHistory()
}
