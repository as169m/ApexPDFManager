package com.example.engine.rendering

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import com.example.core.storage.SafeStagingStorageManager
import com.tom_roush.pdfbox.pdmodel.PDDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File

interface PdfRenderSession : Closeable {
    val pageCount: Int
    suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Bitmap?
    suspend fun renderThumbnail(pageIndex: Int, targetWidthPx: Int = 220): Bitmap?
}

interface PdfRenderingEngine {
    suspend fun openSession(file: File, password: String? = null): PdfRenderSession
    suspend fun renderFirstPageThumbnail(file: File, targetWidthPx: Int = 200): Bitmap?
    fun clearMemoryCache()
}

/**
 * Native Android PdfRenderer engine with:
 * - Lazy single-page rendering guarded by per-session Mutex
 * - Bounded LruCache sized to 1/8th of max JVM heap
 * - Hard maximum pixel dimension guard (2200px) to protect against oversized MediaBox DoS
 * - Authorized encrypted PDF fallback via ephemeral decrypted staging file deleted on close()
 */
class AndroidPdfRendererEngine(
    private val storageManager: SafeStagingStorageManager
) : PdfRenderingEngine {

    companion object {
        private const val MAX_RENDER_DIMENSION_PX = 2200
        private const val MIN_RENDER_DIMENSION_PX = 80
    }

    private val maxCacheKb = ((Runtime.getRuntime().maxMemory() / 1024L) / 8L).toInt().coerceIn(8192, 65536)

    private val bitmapCache = object : LruCache<String, Bitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    override suspend fun openSession(file: File, password: String?): PdfRenderSession =
        withContext(Dispatchers.IO) {
            var tempDecryptedFile: File? = null
            val renderFile = if (!password.isNullOrEmpty()) {
                val staging = storageManager.createStagingFile("unlocked_view")
                PDDocument.load(file, password).use { pd ->
                    pd.isAllSecurityToBeRemoved = true
                    pd.save(staging)
                }
                tempDecryptedFile = staging
                staging
            } else {
                file
            }

            val pfd = ParcelFileDescriptor.open(renderFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = try {
                PdfRenderer(pfd)
            } catch (e: Exception) {
                pfd.close()
                tempDecryptedFile?.delete()
                throw e
            }

            NativePdfRenderSession(
                cacheKeyPrefix = "${file.absolutePath}_${file.lastModified()}",
                pfd = pfd,
                renderer = renderer,
                bitmapCache = bitmapCache,
                tempDecryptedFile = tempDecryptedFile
            )
        }

    override suspend fun renderFirstPageThumbnail(file: File, targetWidthPx: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            val cacheKey = "cover_${file.absolutePath}_${file.lastModified()}_$targetWidthPx"
            bitmapCache.get(cacheKey)?.let { return@withContext it }
            if (!file.exists() || !file.isFile) return@withContext null

            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            try {
                pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(pfd)
                if (renderer.pageCount <= 0) return@withContext null
                val bitmap = renderPageInternal(renderer, 0, targetWidthPx)
                if (bitmap != null) {
                    bitmapCache.put(cacheKey, bitmap)
                }
                bitmap
            } catch (_: Exception) {
                null
            } finally {
                runCatching { renderer?.close() }
                runCatching { pfd?.close() }
            }
        }

    override fun clearMemoryCache() {
        bitmapCache.evictAll()
    }

    internal fun renderPageInternal(renderer: PdfRenderer, pageIndex: Int, requestedWidthPx: Int): Bitmap? {
        if (pageIndex !in 0 until renderer.pageCount) return null
        val page = renderer.openPage(pageIndex)
        return try {
            val safeWidth = requestedWidthPx.coerceIn(MIN_RENDER_DIMENSION_PX, MAX_RENDER_DIMENSION_PX)
            val aspect = if (page.width > 0) page.height.toFloat() / page.width.toFloat() else 1.414f
            var targetWidth = safeWidth
            var targetHeight = (safeWidth * aspect).toInt().coerceAtLeast(MIN_RENDER_DIMENSION_PX)
            if (targetHeight > MAX_RENDER_DIMENSION_PX) {
                targetHeight = MAX_RENDER_DIMENSION_PX
                targetWidth = (targetHeight / aspect).toInt().coerceIn(MIN_RENDER_DIMENSION_PX, MAX_RENDER_DIMENSION_PX)
            }
            val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        } finally {
            page.close()
        }
    }

    private inner class NativePdfRenderSession(
        private val cacheKeyPrefix: String,
        private val pfd: ParcelFileDescriptor,
        private val renderer: PdfRenderer,
        private val bitmapCache: LruCache<String, Bitmap>,
        private val tempDecryptedFile: File?
    ) : PdfRenderSession {

        private val mutex = Mutex()
        @Volatile
        private var closed = false

        override val pageCount: Int = renderer.pageCount

        override suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Bitmap? =
            withContext(Dispatchers.IO) {
                if (closed) return@withContext null
                val clampedW = targetWidthPx.coerceIn(MIN_RENDER_DIMENSION_PX, MAX_RENDER_DIMENSION_PX)
                val key = "${cacheKeyPrefix}_p${pageIndex}_w$clampedW"
                bitmapCache.get(key)?.let { return@withContext it }

                mutex.withLock {
                    if (closed) return@withLock null
                    bitmapCache.get(key)?.let { return@withLock it }
                    val bmp = renderPageInternal(renderer, pageIndex, clampedW)
                    if (bmp != null) {
                        bitmapCache.put(key, bmp)
                    }
                    bmp
                }
            }

        override suspend fun renderThumbnail(pageIndex: Int, targetWidthPx: Int): Bitmap? =
            renderPage(pageIndex, targetWidthPx.coerceAtMost(320))

        override fun close() {
            if (closed) return
            closed = true
            runCatching { renderer.close() }
            runCatching { pfd.close() }
            tempDecryptedFile?.delete()
        }
    }
}
