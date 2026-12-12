package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DocumentEntity::class,
        FolderEntity::class,
        BookmarkEntity::class,
        ProcessingJobEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ApexPdfDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun folderDao(): FolderDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun processingJobDao(): ProcessingJobDao

    companion object {
        @Volatile
        private var INSTANCE: ApexPdfDatabase? = null

        fun getInstance(context: Context): ApexPdfDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ApexPdfDatabase::class.java,
                    "apex_pdf_studio.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
