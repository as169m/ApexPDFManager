package com.example.engine.creation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.core.model.ImageScaleMode
import com.example.core.model.PageSizePreset
import com.example.core.model.PdfVerificationResult
import com.example.core.storage.SafeStagingStorageManager
import com.example.engine.verification.PdfOutputVerifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CreatedPdfOutput(
    val file: File,
    val title: String,
    val verification: PdfVerificationResult
)

data class ImagePageInput(
    val uri: Uri,
    val rotationDegrees: Int = 0
)

interface PdfCreationEngine {
    suspend fun createFromText(
        title: String,
        body: String,
        author: String = "",
        pageSize: PageSizePreset = PageSizePreset.A4,
        includeHeaderFooter: Boolean = true,
        includePageNumbers: Boolean = true
    ): CreatedPdfOutput

    suspend fun createFromImages(
        title: String,
        images: List<ImagePageInput>,
        pageSize: PageSizePreset = PageSizePreset.A4,
        scaleMode: ImageScaleMode = ImageScaleMode.FIT,
        marginPt: Float = 28f
    ): CreatedPdfOutput

    suspend fun createWelcomeGuidePdf(): CreatedPdfOutput
}

/**
 * Genuine offline PDF authoring engine powered by native Android PdfDocument.
 * Supports full Unicode text shaping (English, Hindi, Marathi, ₹), multi-page pagination,
 * headers/footers, page numbering, and aspect-ratio-safe image embedding without EXIF leakage.
 */
class NativePdfCreationEngine(
    private val context: Context,
    private val storageManager: SafeStagingStorageManager,
    private val verifier: PdfOutputVerifier
) : PdfCreationEngine {

    override suspend fun createFromText(
        title: String,
        body: String,
        author: String,
        pageSize: PageSizePreset,
        includeHeaderFooter: Boolean,
        includePageNumbers: Boolean
    ): CreatedPdfOutput = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim().ifBlank { "Untitled Document" }
        val cleanBody = body.ifBlank { " " }
        val stagingFile = storageManager.createStagingFile("create_text")

        val marginH = 44f
        val topMargin = if (includeHeaderFooter) 68f else 48f
        val bottomMargin = if (includeHeaderFooter || includePageNumbers) 56f else 44f
        val contentWidth = (pageSize.widthPt - (marginH * 2)).toInt().coerceAtLeast(100)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 9f
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(251, 113, 133)
        }

        val fullLayout = StaticLayout.Builder.obtain(
            cleanBody, 0, cleanBody.length, bodyPaint, contentWidth
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.2f)
            .setIncludePad(false)
            .build()

        // Paginate lines cleanly across pages
        val pageLineRanges = mutableListOf<IntRange>()
        var currentLine = 0
        val totalLines = fullLayout.lineCount
        var pageIndexCounter = 0

        while (currentLine < totalLines || pageLineRanges.isEmpty()) {
            val firstPageHeaderExtra = if (pageIndexCounter == 0) 64f else 0f
            val availableHeight = pageSize.heightPt - topMargin - bottomMargin - firstPageHeaderExtra
            val startLine = currentLine
            val startTop = if (startLine < totalLines) fullLayout.getLineTop(startLine) else 0
            while (currentLine < totalLines) {
                val lineBottom = fullLayout.getLineBottom(currentLine)
                if (lineBottom - startTop > availableHeight && currentLine > startLine) {
                    break
                }
                currentLine++
            }
            pageLineRanges.add(startLine until currentLine)
            pageIndexCounter++
            if (currentLine >= totalLines) break
        }

        val totalPages = pageLineRanges.size
        val dateStamp = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

        val pdf = PdfDocument()
        try {
            pageLineRanges.forEachIndexed { idx, lineRange ->
                val pageInfo = PdfDocument.PageInfo.Builder(
                    pageSize.widthPt, pageSize.heightPt, idx + 1
                ).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                if (includeHeaderFooter) {
                    canvas.drawText(cleanTitle.take(60), marginH, 34f, headerPaint)
                    canvas.drawText(dateStamp, pageSize.widthPt - marginH - headerPaint.measureText(dateStamp), 34f, headerPaint)
                    canvas.drawLine(marginH, 42f, pageSize.widthPt - marginH, 42f, dividerPaint)
                }

                var yCursor = topMargin
                if (idx == 0) {
                    canvas.drawRect(marginH, yCursor - 2f, marginH + 4f, yCursor + 36f, accentPaint)
                    canvas.drawText(cleanTitle.take(54), marginH + 12f, yCursor + 16f, titlePaint)
                    val metaLine = buildString {
                        if (author.isNotBlank()) append("Author: ${author.trim()}  •  ")
                        append("Generated offline by Apex PDF Studio")
                    }
                    canvas.drawText(metaLine, marginH + 12f, yCursor + 34f, subtitlePaint)
                    canvas.drawLine(marginH, yCursor + 48f, pageSize.widthPt - marginH, yCursor + 48f, dividerPaint)
                    yCursor += 64f
                }

                if (lineRange.first < totalLines) {
                    val clipTop = fullLayout.getLineTop(lineRange.first).toFloat()
                    val clipBottom = fullLayout.getLineBottom((lineRange.last).coerceAtMost(totalLines - 1)).toFloat()
                    canvas.save()
                    canvas.translate(marginH, yCursor - clipTop)
                    canvas.clipRect(0f, clipTop, contentWidth.toFloat(), clipBottom)
                    fullLayout.draw(canvas)
                    canvas.restore()
                }

                if (includeHeaderFooter || includePageNumbers) {
                    val footerY = pageSize.heightPt - 26f
                    canvas.drawLine(marginH, footerY - 14f, pageSize.widthPt - marginH, footerY - 14f, dividerPaint)
                    if (includeHeaderFooter) {
                        canvas.drawText("Apex PDF Studio", marginH, footerY, headerPaint)
                    }
                    if (includePageNumbers) {
                        val pageLabel = "Page ${idx + 1} of $totalPages"
                        canvas.drawText(
                            pageLabel,
                            pageSize.widthPt - marginH - headerPaint.measureText(pageLabel),
                            footerY,
                            headerPaint
                        )
                    }
                }
                pdf.finishPage(page)
            }

            stagingFile.outputStream().use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }

        val verification = verifier.verify(stagingFile, expectedPageCount = totalPages)
        if (!verification.passed) {
            stagingFile.delete()
            throw IllegalStateException(verification.summary)
        }

        val committed = storageManager.commitStagingToDocuments(stagingFile, cleanTitle)
        CreatedPdfOutput(committed, cleanTitle, verification)
    }

    override suspend fun createFromImages(
        title: String,
        images: List<ImagePageInput>,
        pageSize: PageSizePreset,
        scaleMode: ImageScaleMode,
        marginPt: Float
    ): CreatedPdfOutput = withContext(Dispatchers.IO) {
        require(images.isNotEmpty()) { "Select at least one image to create a PDF." }
        val cleanTitle = title.trim().ifBlank { "Image_Collection_${System.currentTimeMillis() % 10000}" }
        val stagingFile = storageManager.createStagingFile("images_to_pdf")

        val pdf = PdfDocument()
        try {
            images.forEachIndexed { idx, input ->
                val decoded = decodeSampledBitmap(input.uri, maxDim = 1650)
                    ?: throw IllegalArgumentException("Could not decode image #${idx + 1}.")
                val bitmap = if (input.rotationDegrees % 360 != 0) {
                    val matrix = Matrix().apply { postRotate(input.rotationDegrees.toFloat()) }
                    val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                    if (rotated != decoded) decoded.recycle()
                    rotated
                } else {
                    decoded
                }

                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(
                        pageSize.widthPt, pageSize.heightPt, idx + 1
                    ).create()
                    val page = pdf.startPage(pageInfo)
                    val canvas = page.canvas
                    canvas.drawColor(Color.WHITE)

                    val contentRect = RectF(
                        marginPt,
                        marginPt,
                        pageSize.widthPt - marginPt,
                        pageSize.heightPt - marginPt
                    )
                    drawBitmapWithScaleMode(canvas, bitmap, contentRect, scaleMode)
                    pdf.finishPage(page)
                } finally {
                    bitmap.recycle()
                }
            }
            stagingFile.outputStream().use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }

        val verification = verifier.verify(stagingFile, expectedPageCount = images.size)
        if (!verification.passed) {
            stagingFile.delete()
            throw IllegalStateException(verification.summary)
        }
        val committed = storageManager.commitStagingToDocuments(stagingFile, cleanTitle)
        CreatedPdfOutput(committed, cleanTitle, verification)
    }

    override suspend fun createWelcomeGuidePdf(): CreatedPdfOutput = withContext(Dispatchers.IO) {
        val body = """
            Welcome to Apex PDF Studio — your offline-first, privacy-respecting PDF & Document Workstation.

            1. Core Engineering Principles
            • 100% Local Processing: Every PDF you open, create, merge, split, watermark, or encrypt stays strictly on your device. Zero network permissions are required.
            • Non-Destructive Pipeline: All manipulations execute in private staging storage, undergo structural verification (magic bytes, page count, encryption & SHA-256 checks), and never overwrite your original files.
            • Zero-Permission Media Access: Uses Android Storage Access Framework (SAF) and the Android Photo Picker without broad storage permissions.

            2. What You Can Test Right Now
            • Advanced Lazy PDF Reader: Pinch to zoom, double-tap to zoom, switch between Vertical Continuous and Single Page reading modes, or apply non-destructive Dark, Sepia, Grayscale, High-Contrast, and Night reading filters.
            • Bookmarks & Text Search: Tap the Search icon to search for "AES-256", "Unicode", or "Staging" inside this PDF, or add a personal bookmark with notes.
            • Read Aloud (TTS): Listen to any page via Android Text-to-Speech directly from the reader toolbar.
            • Native PDF Toolkit: Head to the Tools tab to Merge multiple PDFs, Split by page ranges (e.g. 1-2), visually Reorder & Rotate pages, apply diagonal Watermarks, Extract Text, export PDF pages to PNG/JPEG images, Protect PDFs with AES-256 passwords, or inspect/sanitize Metadata.

            3. Unicode & Multilingual Rendering Verification
            Apex PDF Studio uses Android's native text shaping engine during PDF authoring, supporting multilingual scripts and currency symbols:
            • English: Apex PDF Studio Workstation v1.0
            • Hindi (हिन्दी): एपेक्स पीडीएफ स्टूडियो — पूर्णतः ऑफलाइन दस्तावेज़ कार्यस्थान
            • Marathi (मराठी): एपेक्स पीडीएफ स्टुडिओ — सुरक्षित आणि खाजगी दस्तऐवज व्यवस्थापन
            • Currency Sample: Project Estimate — ₹ 1,25,000.00

            4. Security & Privacy Architecture
            • Embedded PDF JavaScript and external launch actions are disabled by default.
            • Page rendering dimensions are capped to prevent oversized MediaBox memory exhaustion attacks.
            • Private Reading Mode (toggleable in Settings) suppresses reading history, timestamps, and last-page progress tracking for sensitive documents.
            • Passwords entered for AES-256 encryption or authorized unlock are never logged or stored in the local database.

            5. Verification Footer
            You can safely use this starter document to experiment with Split, Watermark, Page Organizer, Text Extraction, and Print Preview. Your original copy remains preserved in the Document Library.
        """.trimIndent()

        createFromText(
            title = "Apex PDF Studio — Workstation Guide",
            body = body,
            author = "Apex PDF Studio Engineering",
            pageSize = PageSizePreset.A4,
            includeHeaderFooter = true,
            includePageNumbers = true
        )
    }

    private fun drawBitmapWithScaleMode(
        canvas: Canvas,
        bitmap: Bitmap,
        target: RectF,
        scaleMode: ImageScaleMode
    ) {
        val bw = bitmap.width.toFloat().coerceAtLeast(1f)
        val bh = bitmap.height.toFloat().coerceAtLeast(1f)
        val tw = target.width().coerceAtLeast(1f)
        val th = target.height().coerceAtLeast(1f)

        val scale = when (scaleMode) {
            ImageScaleMode.FIT -> minOf(tw / bw, th / bh)
            ImageScaleMode.FILL -> maxOf(tw / bw, th / bh)
            ImageScaleMode.CENTER -> minOf(1f, minOf(tw / bw, th / bh))
        }
        val drawW = bw * scale
        val drawH = bh * scale
        val left = target.left + (tw - drawW) / 2f
        val top = target.top + (th - drawH) / 2f
        val dst = RectF(left, top, left + drawW, top + drawH)

        canvas.save()
        canvas.clipRect(target)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(bitmap, Rect(0, 0, bitmap.width, bitmap.height), dst, paint)
        canvas.restore()
    }

    private fun decodeSampledBitmap(uri: Uri, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }
}
