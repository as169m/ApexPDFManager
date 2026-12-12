package com.example.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: Long = 0xFF00D9FF,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "documents",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["folderId"]),
        Index(value = ["sha256"]),
        Index(value = ["lastOpenedAt"]),
        Index(value = ["isTrashed"])
    ]
)
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val fileName: String,
    val localPath: String,
    val sourceUri: String? = null,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val sha256: String,
    val pdfVersion: String = "1.7",
    val folderId: Long? = null,
    val category: String = "GENERAL",
    val isFavorite: Boolean = false,
    val isTrashed: Boolean = false,
    val isProtected: Boolean = false,
    val isSample: Boolean = false,
    val author: String = "",
    val subject: String = "",
    val keywords: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = 0L,
    val lastReadPage: Int = 0,
    val readingProgress: Float = 0f,
    val readingDurationMs: Long = 0L
)

@Entity(
    tableName = "bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["documentId"])]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: Long,
    val pageIndex: Int,
    val title: String,
    val note: String = "",
    val category: String = "General",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "processing_jobs",
    indices = [Index(value = ["startedAt"]), Index(value = ["status"])]
)
data class ProcessingJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val operationType: String,
    val status: String,
    val inputSummary: String,
    val outputDocumentId: Long? = null,
    val outputFileName: String = "",
    val inputBytes: Long = 0L,
    val outputBytes: Long = 0L,
    val startedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val verificationPassed: Boolean = false,
    val errorMessage: String? = null
)
