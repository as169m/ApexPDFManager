package com.example

import com.example.core.model.ToolAvailability
import com.example.core.security.FileSizeFormatter
import com.example.core.security.FilenameSanitizer
import com.example.core.security.PageRangeParseResult
import com.example.core.security.PageRangeParser
import com.example.core.security.PasswordStrength
import com.example.core.security.PasswordStrengthEvaluator
import com.example.engine.registry.PdfCapabilityRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApexSecurityAndParserTest {

    @Test
    fun `filename sanitizer strips path traversal and appends pdf`() {
        val sanitized = FilenameSanitizer.sanitizePdfName("../../etc/passwd")
        assertFalse(sanitized.contains(".."))
        assertFalse(sanitized.contains("/"))
        assertTrue(sanitized.endsWith(".pdf"))
        assertEquals("passwd.pdf", sanitized)
    }

    @Test
    fun `page range parser parses ranges lists odd and even accurately`() {
        val range = PageRangeParser.parse("1-3, 5", totalPages = 6)
        assertEquals(PageRangeParseResult.Valid(listOf(0, 1, 2, 4)), range)

        val odd = PageRangeParser.parse("odd", totalPages = 5)
        assertEquals(PageRangeParseResult.Valid(listOf(0, 2, 4)), odd)

        val even = PageRangeParser.parse("even", totalPages = 5)
        assertEquals(PageRangeParseResult.Valid(listOf(1, 3)), even)

        val all = PageRangeParser.parse("", totalPages = 3)
        assertEquals(PageRangeParseResult.Valid(listOf(0, 1, 2)), all)
    }

    @Test
    fun `page range parser rejects invalid and out of bounds ranges`() {
        assertTrue(PageRangeParser.parse("1-10", totalPages = 5) is PageRangeParseResult.Invalid)
        assertTrue(PageRangeParser.parse("4-2", totalPages = 5) is PageRangeParseResult.Invalid)
        assertTrue(PageRangeParser.parse("abc", totalPages = 5) is PageRangeParseResult.Invalid)
        assertTrue(PageRangeParser.parse("0", totalPages = 5) is PageRangeParseResult.Invalid)
    }

    @Test
    fun `password strength evaluator ranks passwords accurately`() {
        assertEquals(PasswordStrength.EMPTY, PasswordStrengthEvaluator.evaluate(""))
        assertEquals(PasswordStrength.WEAK, PasswordStrengthEvaluator.evaluate("1234"))
        assertEquals(PasswordStrength.VERY_STRONG, PasswordStrengthEvaluator.evaluate("Apex#PDF!2026Studio"))
    }

    @Test
    fun `capability registry separates ready offline engines from roadmap`() {
        assertTrue(PdfCapabilityRegistry.readyTools.isNotEmpty())
        assertTrue(PdfCapabilityRegistry.readyTools.all { it.offlineAvailable && it.availability == ToolAvailability.READY })
        assertTrue(PdfCapabilityRegistry.plannedTools.all { it.availability == ToolAvailability.PLANNED })
    }

    @Test
    fun `file size formatter formats byte ranges`() {
        assertEquals("512 B", FileSizeFormatter.format(512))
        assertEquals("2.0 KB", FileSizeFormatter.format(2048))
    }
}
