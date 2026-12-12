package com.example

import android.app.Application
import android.content.Context
import com.example.core.database.ApexPdfDatabase
import com.example.core.database.DocumentRepository
import com.example.core.datastore.UserPreferencesRepository
import com.example.core.sdk.ApexCoreSdkAdapter
import com.example.core.storage.SafeStagingStorageManager
import com.example.engine.creation.NativePdfCreationEngine
import com.example.engine.creation.PdfCreationEngine
import com.example.engine.document.PdfBoxDocumentEngine
import com.example.engine.document.PdfDocumentEngine
import com.example.engine.manipulation.PdfBoxManipulationEngine
import com.example.engine.manipulation.PdfManipulationEngine
import com.example.engine.rendering.AndroidPdfRendererEngine
import com.example.engine.rendering.PdfRenderingEngine
import com.example.engine.verification.PdfOutputVerifier
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: ApexPdfDatabase by lazy { ApexPdfDatabase.getInstance(appContext) }
    val repository: DocumentRepository by lazy {
        DocumentRepository(
            documentDao = database.documentDao(),
            folderDao = database.folderDao(),
            bookmarkDao = database.bookmarkDao(),
            jobDao = database.processingJobDao()
        )
    }
    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(appContext)
    }
    val storageManager: SafeStagingStorageManager by lazy {
        SafeStagingStorageManager(appContext)
    }
    val sdkAdapter: ApexCoreSdkAdapter by lazy {
        ApexCoreSdkAdapter(appContext)
    }
    val outputVerifier: PdfOutputVerifier by lazy { PdfOutputVerifier() }
    val documentEngine: PdfDocumentEngine by lazy { PdfBoxDocumentEngine() }
    val renderingEngine: PdfRenderingEngine by lazy { AndroidPdfRendererEngine(storageManager) }
    val creationEngine: PdfCreationEngine by lazy {
        NativePdfCreationEngine(appContext, storageManager, outputVerifier)
    }
    val manipulationEngine: PdfManipulationEngine by lazy {
        PdfBoxManipulationEngine(storageManager, outputVerifier)
    }
}

class ApexPdfApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
        container = AppContainer(this)
    }
}
