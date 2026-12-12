package com.example.engine.manipulation

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.core.model.DocumentMetadata
import com.example.core.model.PageEditItem
import com.example.core.model.PdfProtectionConfig
import com.example.core.model.PdfVerificationResult
import com.example.core.model.WatermarkConfig
import com.example.core.security.PageRangeParseResult
import com.example.core.security.PageRangeParser
import com.example.core.storage.SafeStagingStorageManager
import com.example.engine.verification.PdfOutputVerifier
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.util.Matrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ManipulationOutput(
    val file: File,
    val title: String,
    val verification: PdfVerificationResult
)

data class PdfToImagesOutput(
    val exportedFiles: List<File>,
    val totalBytes: Long
)

interface PdfManipulationEngine {
    suspend fun mergePdfs(sourceFiles: List<File>, outputTitle: String): ManipulationOutput
    suspend fun splitExtractPages(
        sourceFile: File,
        pageRangeExpression: String,
        removeMode: Boolean,
        outputTitle: String
    ): ManipulationOutput

    suspend fun organizePages(
        sourceFile: File,
        pageEdits: List<PageEditItem>,
        outputTitle: String
    ): ManipulationOutput

    suspend fun applyWatermark(
        sourceFile: File,
        config: WatermarkConfig,
        outputTitle: String
    ): ManipulationOutput

    suspend fun protectPdf(
        sourceFile: File,
        config: PdfProtectionConfig,
        outputTitle: String
    ): ManipulationOutput

    suspend fun unlockPdf(
        sourceFile: File,
        currentPassword: String,
        outputTitle: String
    ): ManipulationOutput

    suspend fun updateMetadata(
        sourceFile: File,
        metadata: DocumentMetadata,
        sanitizeAll: Boolean,
        outputTitle: String
    ): ManipulationOutput

    suspend fun exportPagesToImages(
        sourceFile: File,
        pageRangeExpression: String,
        dpi: Int,
        asPng: Boolean,
        baseName: String
    ): PdfToImagesOutput
}

/**
 * Vector-preserving native PDF manipulation engine powered by PDFBox-Android (Apache 2.0).
 * Every operation writes to private staging, validates output with PdfOutputVerifier,
 * and preserves the original source file untouched.
 */
class PdfBoxManipulationEngine(
    private val storageManager: SafeStagingStorageManager,
    private val verifier: PdfOutputVerifier
) : PdfManipulationEngine {

    override suspend fun mergePdfs(
        sourceFiles: List<File>,
        outputTitle: String
    ): ManipulationOutput = withContext(Dispatchers.IO) {
        require(sourceFiles.size >= 2) { "Select at least 2 PDF files to merge." }
        var expectedPages = 0
        sourceFiles.forEach { file ->
            PDDocument.load(file).use { pd ->
                if (pd.isEncrypted) {
                    throw IllegalStateException("'${file.name}' is password-protected. Unlock it before merging.")
                }
                expectedPages += pd.numberOfPages
            }
        }

        val staging = storageManager.createStagingFile("merge")
        try {
            val merger = PDFMergerUtility()
            sourceFiles.forEach { merger.addSource(it) }
            merger.destinationFileName = staging.absolutePath
            merger.mergeDocuments(MemoryUsageSetting.setupTempFileOnly())

            val verification = verifier.verify(staging, expectedPageCount = expectedPages)
            if (!verification.passed) {
                throw IllegalStateException(verification.summary)
            }
            val cleanTitle = outputTitle.trim().ifBlank { "Merged_PDF" }
            val committed = storageManager.commitStagingToDocuments(staging, cleanTitle)
            ManipulationOutput(committed, cleanTitle, verification)
        } catch (e: Exception) {
            staging.delete()
            throw e
        }
    }

    override suspend fun splitExtractPages(
        sourceFile: File,
        pageRangeExpression: String,
        removeMode: Boolean,
        outputTitle: String
    ): ManipulationOutput = withContext(Dispatchers.IO) {
        val staging = storageManager.createStagingFile("split")
        try {
            var expectedCount = 0
            PDDocument.load(sourceFile).use { src ->
                if (src.isEncrypted) throw IllegalStateException("Unlock encrypted PDF before splitting.")
                val total = src.numberOfPages
                val parsed = when (val res = PageRangeParser.parse(pageRangeExpression, total)) {
                    is PageRangeParseResult.Valid -> res.zeroBasedPages
                    is PageRangeParseResult.Invalid -> throw IllegalArgumentException(res.reason)
                }
                val targetPages = if (removeMode) {
                    val toRemove = parsed.toSet()
                    (0 until total).filter { it !in toRemove }
                } else {
                    parsed
                }
                if (targetPages.isEmpty()) {
                    throw IllegalArgumentException("Resulting document would have 0 pages. Keep at least 1 page.")
                }
                expectedCount = targetPages.size

                PDDocument().use { dst ->
                    targetPages.forEach { idx ->
                        dst.importPage(src.getPage(idx))
                    }
                    dst.save(staging)
                }
            }

            val verification = verifier.verify(staging, expectedPageCount = expectedCount)
            if (!verification.passed) throw IllegalStateException(verification.summary)

            val cleanTitle = outputTitle.trim().ifBlank { "Extracted_Pages" }
            val committed = storageManager.commitStagingToDocuments(staging, cleanTitle)
            ManipulationOutput(committed, cleanTitle, verification)
        } catch (e: Exception) {
            staging.delete()
            throw e
        }
    }

    override suspend fun organizePages(
        sourceFile: File,
        pageEdits: List<PageEditItem>,
        outputTitle: String
    ): ManipulationOutput = withContext(Dispatchers.IO) {
        require(pageEdits.isNotEmpty()) { "Document must contain at least one page." }
        val staging = storageManager.createStagingFile("organize")
        try {
            PDDocument.load(sourceFile).use { src ->
                if (src.isEncrypted) throw IllegalStateException("Unlock encrypted PDF before organizing pages.")
                PDDocument().use { dst ->
                    pageEdits.forEach { edit ->
                        val imported = dst.importPage(src.getPage(edit.sourcePageIndex))
                        if (edit.rotationDegrees != 0) {
                            val newRot = ((imported.rotation + edit.rotationDegrees) % 360 + 360) % 360
                            imported.rotation = newRot
                        }
                    }
                    dst.save(staging)
                }
            }

            val verification = verifier.verify(staging, expectedPageCount = pageEdits.size)
            if (!verification.passed) throw IllegalStateException(verification.summary)

            val cleanTitle = outputTitle.trim().ifBlank { "Organized_PDF" }
            val committed = storageManager.commitStagingToDocuments(staging, cleanTitle)
            ManipulationOutput(committed, cleanTitle, verification)
        } catch (e: Exception) {
            staging.delete()
            throw e
        }
    }

    override suspend fun applyWatermark(
        sourceFile: File,
        config: WatermarkConfig,
        outputTitle: String
    ): ManipulationOutput = withContext(Dispatchers.IO) {
        val text = config.text.trim().ifBlank { "CONFIDENTIAL" }
        // Type1 Helvetica supports WinAnsi ASCII cleanly; replace unsupported glyphs safely
        val safeAsciiText = text.map { if (it.code in 32..126) it else ' ' }.joinToString("").trim()
            .ifBlank { "CONFIDENTIAL" }
        val staging = storageManager.createStagingFile("watermark")

        try {
            var totalPages = 0
            PDDocument.load(sourceFile).use { doc ->
                if (doc.isEncrypted) throw IllegalStateException("Unlock encrypted PDF before watermarking.")
                totalPages = doc.numberOfPages
                val targetIndices = when (val res = PageRangeParser.parse(config.pageRange, totalPages)) {
                    is PageRangeParseResult.Valid -> res.zeroBasedPages.toSet()
                    is PageRangeParseResult.Invalid -> throw IllegalArgumentException(res.reason)
                }

                val font = PDType1Font.HELVETICA_BOLD
                val r = Color.red(config.colorArgb)
                val g = Color.green(config.colorArgb)
                val b = Color.blue(config.colorArgb)

                for (idx in 0 until totalPages) {
                    if (idx !in targetIndices) continue
                    val page = doc.getPage(idx)
                    val box = page.mediaBox
                    val centerX = box.width / 2f
                    val centerY = box.height / 2f
                    val textWidth = (font.getStringWidth(safeAsciiText) / 1000f) * config.fontSize

                    val gs = PDExtendedGraphicsState().apply {
                        nonStrokingAlphaConstant = config.opacity.coerceIn(0.08f, 0.9f)
                    }

                    PDPageContentStream(
                        doc,
                        page,
                        PDPageContentStream.AppendMode.APPEND,
                        true,
                        true
                    ).use { cs ->
                        cs.saveGraphicsState()
                        cs.setGraphicsStateParameters(gs)
                        cs.setNonStrokingColor(r, g, b)
                        cs.beginText()
                        cs.setFont(font, config.fontSize)
                        val radians = Math.toRadians(config.rotationDegrees.toDouble())
                        val tx = centerX - (textWidth / 2f) * kotlin.math.cos(radians).toFloat()
                        val ty = centerY - (textWidth / 2f) * kotlin.math.sin(radians).toFloat()
                        cs.setTextMatrix(Matrix.getRotateInstance(radians, tx, ty))
                        cs.showText(safeAsciiText)
                        cs.endText()
                        cs.restoreGraphicsState()
                    }
                }
                doc.save(staging)
            }

            val verification = verifier.verify(staging, expectedPageCount = totalPages)
            if (!verification.passed) throw IllegalStateException(verification.summary)

            val cleanTitle = outputTitle.trim().ifBlank { "Watermarked_PDF" }
            val committed = storageManager.commitStagingToDocuments(staging, cleanTitle)
            ManipulationOutput(committed, cleanTitle, verification)
        } catch (e: Exception) {
            staging.delete()
            throw e
        }
    }

    override suspend fun protectPdf(
        sourceFile: File,
        config: PdfProtectionConfig,
        outputTitle: String
    ): ManipulationOutput = withContext(Dispatchers.IO) {
        require(config.userPassword.isNotBlank()) { "Document open password cannot be empty." }
        val ownerPass = config.ownerPassword.ifBlank { config.userPassword }
        val staging = storageManager.createStagingFile("protect")

        try {
            var expectedPages = 0
            PDDocument.load(sourceFile).use { doc ->
                if (doc.isEncrypted) throw IllegalStateException("Document is already encrypted.")
                expectedPages = doc.numberOfPages
                val permissions = AccessPermission().apply {
                    setCanPrint(config.allowPrint)
                    setCanExtractContent(config.allowCopy)
                    setCanModify(config.allowModify)
                    setCanModifyAnnotations(config.allowAnnotations)
                }
                val policy = StandardProtectionPolicy(ownerPass, config.userPassword, permissions).apply {
                    encryptionKeyLength = 256
                }
                doc.protect(policy)
                doc.save(staging)
            }

            val verification = verifier.verify(
                file = staging,
                expectedPageCount = expectedPages,
                expectEncrypted = true,
                verificationPassword = config.userPassword
            )
            if (!verification.passed) throw IllegalStateException(verification.summary)

            val cleanTitle = outputTitle.trim().ifBlank { "Protected_PDF" }
            val committed = storageManager.commitStagingToDocuments(staging, cleanTitle)
            ManipulationOutput(committed, cleanTitle, verification)
        } catch (e: Exception) {
            staging.delete()
            throw e
        }
    }

    override suspend fun unlockPdf(
        sourceFile: File,
        currentPassword: String,
        outputTitle: String
    ): ManipulationOutput = withContext(Dispatchers.IO) {
        require(currentPassword.isNotEmpty()) { "Enter the authorized password for this document." }
        val staging = storageManager.createStagingFile("unlock")

        try {
            var expectedPages = 0
            PDDocument.load(sourceFile, currentPassword).use { doc ->
                expectedPages = doc.numberOfPages
                doc.isAllSecurityToBeRemoved = true
                doc.save(staging)
            }

            val verification = verifier.verify(
                file = staging,
                expectedPageCount = expectedPages,
                expectEncrypted = false
            )
            if (!verification.passed) throw IllegalStateException(verification.summary)

            val cleanTitle = outputTitle.trim().ifBlank { "Unlocked_PDF" }
            val committed = storageManager.commitStagingToDocuments(staging, cleanTitle)
            ManipulationOutput(committed, cleanTitle, verification)
        } catch (e: Exception) {
            staging.delete()
            throw e
        }
    }

    override suspend fun updateMetadata(
        sourceFile: File,
        metadata: DocumentMetadata,
        sanitizeAll: Boolean,
        outputTitle: String
    ): ManipulationOutput = withContext(Dispatchers.IO) {
        val staging = storageManager.createStagingFile("metadata")
        try {
            var expectedPages = 0
            PDDocument.load(sourceFile).use { doc ->
                if (doc.isEncrypted) throw IllegalStateException("Unlock encrypted PDF before editing metadata.")
                expectedPages = doc.numberOfPages
                val info = doc.documentInformation
                if (sanitizeAll) {
                    info.title = ""
                    info.author = ""
                    info.subject = ""
                    info.keywords = ""
                    info.creator = ""
                    info.producer = ""
                } else {
                    info.title = metadata.title
                    info.author = metadata.author
                    info.subject = metadata.subject
                    info.keywords = metadata.keywords
                }
                doc.documentInformation = info
                doc.save(staging)
            }

            val verification = verifier.verify(staging, expectedPageCount = expectedPages)
            if (!verification.passed) throw IllegalStateException(verification.summary)

            val cleanTitle = outputTitle.trim().ifBlank { "Updated_Metadata_PDF" }
            val committed = storageManager.commitStagingToDocuments(staging, cleanTitle)
            ManipulationOutput(committed, cleanTitle, verification)
        } catch (e: Exception) {
            staging.delete()
            throw e
        }
    }

    override suspend fun exportPagesToImages(
        sourceFile: File,
        pageRangeExpression: String,
        dpi: Int,
        asPng: Boolean,
        baseName: String
    ): PdfToImagesOutput = withContext(Dispatchers.IO) {
        val safeDpi = dpi.coerceIn(72, 300)
        val scale = safeDpi / 72f
        val exported = mutableListOf<File>()
        var totalBytes = 0L

        val pfd = ParcelFileDescriptor.open(sourceFile, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)
        try {
            val totalPages = renderer.pageCount
            val targetIndices = when (val res = PageRangeParser.parse(pageRangeExpression, totalPages)) {
                is PageRangeParseResult.Valid -> res.zeroBasedPages
                is PageRangeParseResult.Invalid -> throw IllegalArgumentException(res.reason)
            }

            val ext = if (asPng) "png" else "jpg"
            val format = if (asPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            val quality = if (asPng) 100 else 90

            targetIndices.forEach { pageIdx ->
                val page = renderer.openPage(pageIdx)
                try {
                    val w = (page.width * scale).toInt().coerceIn(100, 2200)
                    val h = (page.height * scale).toInt().coerceIn(100, 2200)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    try {
                        val canvas = android.graphics.Canvas(bmp)
                        canvas.drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                        val outFile = storageManager.createExportFile("${baseName}_p${pageIdx + 1}.$ext")
                        outFile.outputStream().use { bmp.compress(format, quality, it) }
                        exported.add(outFile)
                        totalBytes += outFile.length()
                    } finally {
                        bmp.recycle()
                    }
                } finally {
                    page.close()
                }
            }
        } finally {
            renderer.close()
            pfd.close()
        }

        PdfToImagesOutput(exported, totalBytes)
    }
}
