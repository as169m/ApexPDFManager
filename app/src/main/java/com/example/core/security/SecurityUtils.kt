package com.example.core.security

import java.io.File
import java.io.InputStream
import java.security.MessageDigest

object FilenameSanitizer {
    private val INVALID_CHARS = Regex("[^a-zA-Z0-9._\\- ]")

    fun sanitizePdfName(rawName: String, fallback: String = "Document"): String {
        val base = rawName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace("..", "")
            .replace(INVALID_CHARS, "_")
            .trim()
            .take(80)
            .ifBlank { fallback }
        val withoutExt = if (base.lowercase().endsWith(".pdf")) {
            base.dropLast(4)
        } else {
            base
        }.trim().ifBlank { fallback }
        return "$withoutExt.pdf"
    }

    fun sanitizeDisplayTitle(rawName: String, fallback: String = "Untitled PDF"): String {
        return rawName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .replace("..", "")
            .trim()
            .take(100)
            .ifBlank { fallback }
    }
}

object Sha256Hasher {
    fun hashFile(file: File): String {
        if (!file.exists() || !file.isFile) return ""
        return file.inputStream().use { hashStream(it) }
    }

    fun hashStream(inputStream: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(8192)
        var read = inputStream.read(buffer)
        while (read > 0) {
            digest.update(buffer, 0, read)
            read = inputStream.read(buffer)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

enum class PasswordStrength(val label: String, val score: Float) {
    EMPTY("Enter password", 0f),
    WEAK("Weak", 0.25f),
    FAIR("Fair", 0.55f),
    STRONG("Strong", 0.8f),
    VERY_STRONG("Very Strong", 1.0f)
}

object PasswordStrengthEvaluator {
    fun evaluate(password: String): PasswordStrength {
        if (password.isEmpty()) return PasswordStrength.EMPTY
        var points = 0
        if (password.length >= 8) points++
        if (password.length >= 12) points++
        if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) points++
        if (password.any { it.isDigit() }) points++
        if (password.any { !it.isLetterOrDigit() }) points++
        return when {
            password.length < 6 -> PasswordStrength.WEAK
            points <= 1 -> PasswordStrength.WEAK
            points == 2 -> PasswordStrength.FAIR
            points <= 4 -> PasswordStrength.STRONG
            else -> PasswordStrength.VERY_STRONG
        }
    }
}

sealed class PageRangeParseResult {
    data class Valid(val zeroBasedPages: List<Int>) : PageRangeParseResult()
    data class Invalid(val reason: String) : PageRangeParseResult()
}

object PageRangeParser {
    /**
     * Parses user expressions like "1-3, 5, 7-9", "odd", "even", or blank (all pages)
     * into distinct sorted or ordered 0-based page indices validated against [totalPages].
     */
    fun parse(expression: String, totalPages: Int): PageRangeParseResult {
        if (totalPages <= 0) return PageRangeParseResult.Invalid("Document has no pages.")
        val trimmed = expression.trim().lowercase()
        if (trimmed.isEmpty() || trimmed == "all") {
            return PageRangeParseResult.Valid((0 until totalPages).toList())
        }
        if (trimmed == "odd") {
            val pages = (0 until totalPages).filter { it % 2 == 0 }
            return if (pages.isEmpty()) PageRangeParseResult.Invalid("No odd pages found.")
            else PageRangeParseResult.Valid(pages)
        }
        if (trimmed == "even") {
            val pages = (0 until totalPages).filter { it % 2 == 1 }
            return if (pages.isEmpty()) PageRangeParseResult.Invalid("No even pages found.")
            else PageRangeParseResult.Valid(pages)
        }

        val result = linkedSetOf<Int>()
        val tokens = trimmed.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.isEmpty()) {
            return PageRangeParseResult.Invalid("Enter valid page numbers (e.g. 1-3, 5).")
        }
        for (token in tokens) {
            if ("-" in token) {
                val parts = token.split("-")
                if (parts.size != 2) {
                    return PageRangeParseResult.Invalid("Invalid range '$token'.")
                }
                val start = parts[0].trim().toIntOrNull()
                val end = parts[1].trim().toIntOrNull()
                if (start == null || end == null) {
                    return PageRangeParseResult.Invalid("Non-numeric range '$token'.")
                }
                if (start < 1 || end < 1 || start > totalPages || end > totalPages) {
                    return PageRangeParseResult.Invalid("Range $start-$end exceeds $totalPages pages.")
                }
                if (start > end) {
                    return PageRangeParseResult.Invalid("Range start ($start) cannot exceed end ($end).")
                }
                for (p in start..end) {
                    result.add(p - 1)
                }
            } else {
                val page = token.toIntOrNull()
                    ?: return PageRangeParseResult.Invalid("Invalid page '$token'.")
                if (page < 1 || page > totalPages) {
                    return PageRangeParseResult.Invalid("Page $page is out of bounds (1-$totalPages).")
                }
                result.add(page - 1)
            }
        }
        if (result.isEmpty()) {
            return PageRangeParseResult.Invalid("Select at least one valid page.")
        }
        return PageRangeParseResult.Valid(result.toList())
    }
}

object FileSizeFormatter {
    fun format(bytes: Long): String {
        if (bytes < 0) return "0 B"
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> "%.1f KB".format(bytes / 1024.0)
            bytes < 1024L * 1024L * 1024L -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
            else -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
        }
    }
}
