package com.example.engine.document

import com.example.core.model.DocumentMetadata
import com.example.core.model.PdfInspectionResult
import com.example.core.model.PdfOutlineItem
import com.example.core.model.PdfSearchMatch
import com.example.core.model.TextExtractionResult
import com.example.core.security.Sha256Hasher
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.pdmodel.interactive.documentnavigation.outline.PDOutlineItem
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

interface PdfDocumentEngine {
    suspend fun inspect(file: File, password: String? = null): PdfInspectionResult
    suspend fun extractAllText(file: File, password: String? = null): TextExtractionResult
    suspend fun extractPageText(file: File, pageIndex: Int, password: String? = null): String
    suspend fun searchText(
        file: File,
        query: String,
        caseSensitive: Boolean = false,
        password: String? = null
    ): List<PdfSearchMatch>
}

class PdfBoxDocumentEngine : PdfDocumentEngine {

    override suspend fun inspect(file: File, password: String?): PdfInspectionResult =
        withContext(Dispatchers.IO) {
            if (!file.exists() || !file.isFile || file.length() < 8L) {
                return@withContext PdfInspectionResult(
                    isValidPdf = false,
                    isEncrypted = false,
                    pageCount = 0,
                    pdfVersion = "",
                    metadata = DocumentMetadata(),
                    sha256 = "",
                    fileSizeBytes = 0L,
                    errorMessage = "File not found or empty."
                )
            }

            // Fast header validation to guard against non-PDF payloads
            val header = ByteArray(5)
            file.inputStream().use { it.read(header) }
            if (String(header, Charsets.US_ASCII) != "%PDF-") {
                return@withContext PdfInspectionResult(
                    isValidPdf = false,
                    isEncrypted = false,
                    pageCount = 0,
                    pdfVersion = "",
                    metadata = DocumentMetadata(),
                    sha256 = Sha256Hasher.hashFile(file),
                    fileSizeBytes = file.length(),
                    errorMessage = "File is not a valid PDF document."
                )
            }

            val sha = Sha256Hasher.hashFile(file)
            val size = file.length()

            try {
                val doc = if (password != null) PDDocument.load(file, password) else PDDocument.load(file)
                doc.use { pd ->
                    val info = pd.documentInformation
                    val meta = DocumentMetadata(
                        title = info?.title.orEmpty(),
                        author = info?.author.orEmpty(),
                        subject = info?.subject.orEmpty(),
                        keywords = info?.keywords.orEmpty(),
                        creator = info?.creator.orEmpty(),
                        producer = info?.producer.orEmpty()
                    )
                    val outline = extractOutline(pd)
                    PdfInspectionResult(
                        isValidPdf = true,
                        isEncrypted = pd.isEncrypted,
                        pageCount = pd.numberOfPages,
                        pdfVersion = pd.version.toString(),
                        metadata = meta,
                        sha256 = sha,
                        fileSizeBytes = size,
                        outline = outline
                    )
                }
            } catch (_: InvalidPasswordException) {
                PdfInspectionResult(
                    isValidPdf = true,
                    isEncrypted = true,
                    pageCount = 0,
                    pdfVersion = "Encrypted",
                    metadata = DocumentMetadata(),
                    sha256 = sha,
                    fileSizeBytes = size,
                    errorMessage = "Password required to open this encrypted PDF."
                )
            } catch (e: Exception) {
                PdfInspectionResult(
                    isValidPdf = false,
                    isEncrypted = false,
                    pageCount = 0,
                    pdfVersion = "",
                    metadata = DocumentMetadata(),
                    sha256 = sha,
                    fileSizeBytes = size,
                    errorMessage = e.message ?: "Unable to parse PDF."
                )
            }
        }

    override suspend fun extractAllText(file: File, password: String?): TextExtractionResult =
        withContext(Dispatchers.IO) {
            val doc = if (password != null) PDDocument.load(file, password) else PDDocument.load(file)
            doc.use { pd ->
                val count = pd.numberOfPages
                val stripper = PDFTextStripper()
                val sb = StringBuilder()
                var pagesWithText = 0
                val scannedPages = mutableListOf<Int>()

                for (pageIndex in 0 until count) {
                    stripper.startPage = pageIndex + 1
                    stripper.endPage = pageIndex + 1
                    val pageText = stripper.getText(pd).trim()
                    if (pageText.isNotEmpty()) {
                        pagesWithText++
                        if (sb.isNotEmpty()) sb.append("\n\n--- Page ${pageIndex + 1} ---\n\n")
                        else sb.append("--- Page ${pageIndex + 1} ---\n\n")
                        sb.append(pageText)
                    } else {
                        scannedPages.add(pageIndex + 1)
                    }
                }
                TextExtractionResult(
                    fullText = sb.toString(),
                    pageCount = count,
                    pagesWithText = pagesWithText,
                    likelyScannedPages = scannedPages
                )
            }
        }

    override suspend fun extractPageText(file: File, pageIndex: Int, password: String?): String =
        withContext(Dispatchers.IO) {
            val doc = if (password != null) PDDocument.load(file, password) else PDDocument.load(file)
            doc.use { pd ->
                if (pageIndex !in 0 until pd.numberOfPages) return@withContext ""
                val stripper = PDFTextStripper().apply {
                    startPage = pageIndex + 1
                    endPage = pageIndex + 1
                }
                stripper.getText(pd).trim()
            }
        }

    override suspend fun searchText(
        file: File,
        query: String,
        caseSensitive: Boolean,
        password: String?
    ): List<PdfSearchMatch> = withContext(Dispatchers.IO) {
        val needle = query.trim()
        if (needle.isEmpty()) return@withContext emptyList()
        val matches = mutableListOf<PdfSearchMatch>()
        val doc = if (password != null) PDDocument.load(file, password) else PDDocument.load(file)
        doc.use { pd ->
            val stripper = PDFTextStripper()
            for (pageIdx in 0 until pd.numberOfPages) {
                stripper.startPage = pageIdx + 1
                stripper.endPage = pageIdx + 1
                val raw = stripper.getText(pd)
                val normalized = raw.replace(Regex("\\s+"), " ").trim()
                if (normalized.isEmpty()) continue

                var count = 0
                var firstPos = -1
                var searchFrom = 0
                while (true) {
                    val idx = normalized.indexOf(needle, startIndex = searchFrom, ignoreCase = !caseSensitive)
                    if (idx < 0) break
                    if (firstPos < 0) firstPos = idx
                    count++
                    searchFrom = idx + needle.length
                }
                if (count > 0 && firstPos >= 0) {
                    val start = (firstPos - 36).coerceAtLeast(0)
                    val end = (firstPos + needle.length + 56).coerceAtMost(normalized.length)
                    val prefix = if (start > 0) "…" else ""
                    val suffix = if (end < normalized.length) "…" else ""
                    matches.add(
                        PdfSearchMatch(
                            pageIndex = pageIdx,
                            snippet = "$prefix${normalized.substring(start, end)}$suffix",
                            matchCountOnPage = count
                        )
                    )
                }
            }
        }
        matches
    }

    private fun extractOutline(doc: PDDocument): List<PdfOutlineItem> {
        val root = doc.documentCatalog?.documentOutline ?: return emptyList()
        val items = mutableListOf<PdfOutlineItem>()
        fun traverse(node: PDOutlineItem?, depth: Int) {
            var current = node
            while (current != null && items.size < 200) {
                val destPage = runCatching { current.findDestinationPage(doc) }.getOrNull()
                val pageIdx = if (destPage != null) doc.pages.indexOf(destPage).coerceAtLeast(0) else 0
                val title = current.title?.trim().orEmpty()
                if (title.isNotEmpty()) {
                    items.add(PdfOutlineItem(title = title, pageIndex = pageIdx, depth = depth))
                }
                if (depth < 4) {
                    traverse(current.firstChild, depth + 1)
                }
                current = current.nextSibling
            }
        }
        traverse(root.firstChild, 0)
        return items
    }
}
