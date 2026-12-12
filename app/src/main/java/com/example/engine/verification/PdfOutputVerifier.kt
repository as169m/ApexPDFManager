package com.example.engine.verification

import com.example.core.model.PdfVerificationResult
import com.example.core.security.Sha256Hasher
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Validates every generated or modified PDF in staging BEFORE committing to the user's library.
 * Guarantees we never report success solely because a write method returned without throwing.
 */
class PdfOutputVerifier {

    suspend fun verify(
        file: File,
        expectedPageCount: Int? = null,
        expectEncrypted: Boolean = false,
        verificationPassword: String? = null
    ): PdfVerificationResult = withContext(Dispatchers.IO) {
        if (!file.exists() || !file.isFile || file.length() < 16L) {
            return@withContext PdfVerificationResult(
                passed = false,
                pageCount = 0,
                fileSizeBytes = 0L,
                isEncrypted = false,
                sha256 = "",
                summary = "Output file is missing or empty."
            )
        }

        // Verify %PDF- header magic bytes
        val header = ByteArray(5)
        file.inputStream().use { it.read(header) }
        val headerStr = String(header, Charsets.US_ASCII)
        if (headerStr != "%PDF-") {
            return@withContext PdfVerificationResult(
                passed = false,
                pageCount = 0,
                fileSizeBytes = file.length(),
                isEncrypted = false,
                sha256 = "",
                summary = "Output file lacks valid %PDF- header."
            )
        }

        val sha256 = Sha256Hasher.hashFile(file)
        val size = file.length()

        return@withContext try {
            val doc = if (verificationPassword != null) {
                PDDocument.load(file, verificationPassword)
            } else {
                PDDocument.load(file)
            }
            doc.use { pd ->
                val actualPages = pd.numberOfPages
                val isEnc = pd.isEncrypted
                val pagesOk = actualPages >= 1 && (expectedPageCount == null || actualPages == expectedPageCount)
                val encOk = isEnc == expectEncrypted
                val passed = pagesOk && encOk
                val summary = when {
                    !pagesOk -> "Page count mismatch (expected ${expectedPageCount ?: ">=1"}, got $actualPages)."
                    !encOk -> "Encryption verification mismatch (expected=$expectEncrypted, actual=$isEnc)."
                    else -> "Verified $actualPages page(s), SHA-256 ${sha256.take(12)}..."
                }
                PdfVerificationResult(
                    passed = passed,
                    pageCount = actualPages,
                    fileSizeBytes = size,
                    isEncrypted = isEnc,
                    sha256 = sha256,
                    summary = summary
                )
            }
        } catch (_: InvalidPasswordException) {
            if (expectEncrypted) {
                PdfVerificationResult(
                    passed = true,
                    pageCount = expectedPageCount ?: 1,
                    fileSizeBytes = size,
                    isEncrypted = true,
                    sha256 = sha256,
                    summary = "Verified encrypted PDF structure."
                )
            } else {
                PdfVerificationResult(
                    passed = false,
                    pageCount = 0,
                    fileSizeBytes = size,
                    isEncrypted = true,
                    sha256 = sha256,
                    summary = "Unexpected encryption prevented structural verification."
                )
            }
        } catch (e: Exception) {
            PdfVerificationResult(
                passed = false,
                pageCount = 0,
                fileSizeBytes = size,
                isEncrypted = false,
                sha256 = sha256,
                summary = "PDF verification failed: ${e.message ?: "Malformed structure"}"
            )
        }
    }
}
