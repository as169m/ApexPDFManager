package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.model.DocumentMetadata
import com.example.core.model.PageEditItem
import com.example.core.model.PdfProtectionConfig
import com.example.core.model.WatermarkConfig
import com.example.core.security.Sha256Hasher
import com.example.core.storage.SafeStagingStorageManager
import com.example.engine.document.PdfBoxDocumentEngine
import com.example.engine.manipulation.PdfBoxManipulationEngine
import com.example.engine.verification.PdfOutputVerifier
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ApexPdfEngineRobolectricTest {

    private lateinit var context: Context
    private lateinit var storage: SafeStagingStorageManager
    private lateinit var verifier: PdfOutputVerifier
    private lateinit var docEngine: PdfBoxDocumentEngine
    private lateinit var manipEngine: PdfBoxManipulationEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PDFBoxResourceLoader.init(context)
        storage = SafeStagingStorageManager(context)
        verifier = PdfOutputVerifier()
        docEngine = PdfBoxDocumentEngine()
        manipEngine = PdfBoxManipulationEngine(storage, verifier)
    }

    private fun createSyntheticPdf(name: String, pageTexts: List<String>): File {
        val file = File(context.cacheDir, name)
        PDDocument().use { doc ->
            pageTexts.forEach { text ->
                val page = PDPage()
                doc.addPage(page)
                PDPageContentStream(doc, page).use { cs ->
                    cs.beginText()
                    cs.setFont(PDType1Font.HELVETICA, 12f)
                    cs.newLineAtOffset(50f, 700f)
                    cs.showText(text)
                    cs.endText()
                }
            }
            doc.save(file)
        }
        return file
    }

    @Test
    fun `app name matches Apex PDF Studio`() {
        assertEquals("Apex PDF Studio", context.getString(R.string.app_name))
    }

    @Test
    fun `verifier rejects malformed non-pdf file`() = runTest {
        val bogus = File(context.cacheDir, "malicious.pdf").apply {
            writeText("NOT_A_REAL_PDF_HEADER")
        }
        val result = verifier.verify(bogus)
        assertFalse(result.passed)
        val inspection = docEngine.inspect(bogus)
        assertFalse(inspection.isValidPdf)
    }

    @Test
    fun `merge split organize and watermark preserve originals and pass verification`() = runTest {
        val pdfA = createSyntheticPdf("a.pdf", listOf("Alpha Page One", "Alpha Page Two"))
        val pdfB = createSyntheticPdf("b.pdf", listOf("Beta Page One"))
        val origHashA = Sha256Hasher.hashFile(pdfA)

        // Merge
        val merged = manipEngine.mergePdfs(listOf(pdfA, pdfB), "MergedTest")
        assertTrue(merged.verification.passed)
        assertEquals(3, merged.verification.pageCount)
        assertEquals(origHashA, Sha256Hasher.hashFile(pdfA)) // Source preserved untouched

        // Search & Extract Text
        val matches = docEngine.searchText(merged.file, "Beta")
        assertEquals(1, matches.size)
        assertEquals(2, matches.first().pageIndex)

        // Split extract pages 1 and 3
        val split = manipEngine.splitExtractPages(merged.file, "1, 3", removeMode = false, "SplitTest")
        assertTrue(split.verification.passed)
        assertEquals(2, split.verification.pageCount)

        // Organize (reverse & rotate)
        val organized = manipEngine.organizePages(
            split.file,
            listOf(
                PageEditItem("1", sourcePageIndex = 1, rotationDegrees = 90),
                PageEditItem("2", sourcePageIndex = 0, rotationDegrees = 0)
            ),
            "OrgTest"
        )
        assertTrue(organized.verification.passed)
        assertEquals(2, organized.verification.pageCount)

        // Watermark
        val watermarked = manipEngine.applyWatermark(
            organized.file,
            WatermarkConfig(text = "CONFIDENTIAL", opacity = 0.3f),
            "WatermarkTest"
        )
        assertTrue(watermarked.verification.passed)
        assertEquals(2, watermarked.verification.pageCount)
    }

    @Test
    fun `aes256 protection rejects wrong password and allows authorized unlock`() = runTest {
        val src = createSyntheticPdf("secret.pdf", listOf("Confidential Blueprint"))

        val protectedOut = manipEngine.protectPdf(
            sourceFile = src,
            config = PdfProtectionConfig(userPassword = "Apex#2026", ownerPassword = "Owner#2026"),
            outputTitle = "LockedDoc"
        )
        assertTrue(protectedOut.verification.passed)
        assertTrue(protectedOut.verification.isEncrypted)

        // Wrong password must fail inspection
        val wrongInspect = docEngine.inspect(protectedOut.file, password = "WrongPassword")
        assertTrue(wrongInspect.isEncrypted)
        assertEquals(0, wrongInspect.pageCount)

        // Authorized unlock produces verified unencrypted copy
        val unlockedOut = manipEngine.unlockPdf(protectedOut.file, "Apex#2026", "UnlockedDoc")
        assertTrue(unlockedOut.verification.passed)
        assertFalse(unlockedOut.verification.isEncrypted)
        assertEquals(1, unlockedOut.verification.pageCount)
    }

    @Test
    fun `metadata update and sanitization verify cleanly`() = runTest {
        val src = createSyntheticPdf("meta.pdf", listOf("Metadata Sample"))
        val updated = manipEngine.updateMetadata(
            sourceFile = src,
            metadata = DocumentMetadata(title = "Spec v1", author = "Apex Team", subject = "PDF", keywords = "offline"),
            sanitizeAll = false,
            outputTitle = "MetaUpdated"
        )
        val inspectUpdated = docEngine.inspect(updated.file)
        assertEquals("Apex Team", inspectUpdated.metadata.author)

        val sanitized = manipEngine.updateMetadata(
            sourceFile = updated.file,
            metadata = DocumentMetadata(),
            sanitizeAll = true,
            outputTitle = "MetaClean"
        )
        val inspectClean = docEngine.inspect(sanitized.file)
        assertEquals("", inspectClean.metadata.author)
        assertEquals("", inspectClean.metadata.title)
    }
}
