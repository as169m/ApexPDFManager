package com.example.core.model

enum class ThemePreset(val displayName: String, val subtitle: String, val isDark: Boolean) {
    APEX_CYBER_BLUE("Apex Cyber Blue", "Obsidian slate with electric cyan", true),
    APEX_PDF_CRIMSON("Apex PDF Crimson", "Deep slate with PDF crimson accent", true),
    MIDNIGHT_AMOLED("Midnight AMOLED", "True black OLED battery saver", true),
    PROFESSIONAL_WHITE("Professional White", "Crisp editorial paper workstation", false),
    NORD("Nord", "Arctic slate & polar frost", true),
    TOKYO_NIGHT("Tokyo Night", "Indigo midnight & neon violet", true),
    EMERALD("Emerald Studio", "Deep forest slate & emerald", true),
    ROYAL_GOLD("Royal Gold", "Charcoal obsidian & warm amber", true)
}

enum class ReadingMode(val label: String) {
    ORIGINAL("Original"),
    DARK("Dark"),
    SEPIA("Sepia"),
    GRAYSCALE("Grayscale"),
    HIGH_CONTRAST("Contrast"),
    NIGHT("Night Warm")
}

enum class ReaderScrollMode(val label: String) {
    VERTICAL_CONTINUOUS("Vertical"),
    HORIZONTAL_PAGER("Single Page")
}

enum class PageSizePreset(val label: String, val widthPt: Int, val heightPt: Int) {
    A4("A4 (210 × 297 mm)", 595, 842),
    LETTER("US Letter (8.5 × 11 in)", 612, 792),
    A5("A5 (148 × 210 mm)", 420, 595),
    LEGAL("US Legal (8.5 × 14 in)", 612, 1008),
    A3("A3 (297 × 420 mm)", 842, 1191)
}

enum class ImageScaleMode(val label: String) {
    FIT("Fit (Preserve Ratio)"),
    FILL("Fill Page"),
    CENTER("Center")
}

enum class DocumentCategory(val label: String) {
    GENERAL("General"),
    REPORT("Report"),
    INVOICE("Invoice"),
    CONTRACT("Contract"),
    TECHNICAL("Technical"),
    NOTES("Notes"),
    SCAN("Scan"),
    ARCHIVE("Archive")
}

enum class JobStatus(val label: String) {
    QUEUED("Queued"),
    PROCESSING("Processing"),
    VERIFYING("Verifying"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    CANCELLED("Cancelled")
}

enum class ToolAvailability(val label: String) {
    READY("Ready Offline"),
    PLANNED("Roadmap")
}

enum class ToolCategory(val label: String) {
    ORGANIZE("Organize & Merge"),
    CREATE_CONVERT("Create & Convert"),
    SECURITY("Security & Privacy"),
    CONTENT("Text & Watermark"),
    ROADMAP("Upcoming Modules")
}

data class DocumentMetadata(
    val title: String = "",
    val author: String = "",
    val subject: String = "",
    val keywords: String = "",
    val creator: String = "",
    val producer: String = ""
)

data class PdfOutlineItem(
    val title: String,
    val pageIndex: Int,
    val depth: Int
)

data class PdfInspectionResult(
    val isValidPdf: Boolean,
    val isEncrypted: Boolean,
    val pageCount: Int,
    val pdfVersion: String,
    val metadata: DocumentMetadata,
    val sha256: String,
    val fileSizeBytes: Long,
    val outline: List<PdfOutlineItem> = emptyList(),
    val errorMessage: String? = null
)

data class PdfVerificationResult(
    val passed: Boolean,
    val pageCount: Int,
    val fileSizeBytes: Long,
    val isEncrypted: Boolean,
    val sha256: String,
    val summary: String
)

data class PdfSearchMatch(
    val pageIndex: Int,
    val snippet: String,
    val matchCountOnPage: Int
)

data class TextExtractionResult(
    val fullText: String,
    val pageCount: Int,
    val pagesWithText: Int,
    val likelyScannedPages: List<Int>
)

data class WatermarkConfig(
    val text: String = "CONFIDENTIAL",
    val fontSize: Float = 44f,
    val opacity: Float = 0.28f,
    val rotationDegrees: Float = 45f,
    val colorArgb: Int = 0xFFFB7185.toInt(),
    val pageRange: String = ""
)

data class PdfProtectionConfig(
    val userPassword: String,
    val ownerPassword: String,
    val allowPrint: Boolean = true,
    val allowCopy: Boolean = false,
    val allowModify: Boolean = false,
    val allowAnnotations: Boolean = true
)

data class PageEditItem(
    val id: String,
    val sourcePageIndex: Int,
    val rotationDegrees: Int = 0
)

enum class DocumentTemplateType(
    val title: String,
    val subtitle: String,
    val defaultHeading: String,
    val defaultBody: String
) {
    MEETING_MINUTES(
        title = "Meeting Minutes",
        subtitle = "Agenda, attendees & action items",
        defaultHeading = "Project Sync — Meeting Minutes",
        defaultBody = """
            Date: 12 December 2026
            Attendees: Product, Engineering, Architecture

            1. Executive Summary
            Reviewed offline-first document pipeline milestones and verified local rendering throughput across multi-page PDF fixtures.

            2. Key Decisions
            • Keep all core PDF manipulation strictly offline with zero mandatory cloud dependencies.
            • Enforce staging + structural output verification prior to committing any generated file.

            3. Action Items
            [ ] Complete Phase 2 vector merge verification — Owner: Core Engine Team
            [ ] Validate Unicode Devanagari & ₹ formatting — Owner: QA Team
        """.trimIndent()
    ),
    SITE_REPORT(
        title = "Site Inspection Report",
        subtitle = "Field observations & compliance summary",
        defaultHeading = "Field Site Inspection Report",
        defaultBody = """
            Site Reference: APEX-SITE-042
            Prepared By: Senior Field Engineer
            Status: Inspection Completed

            Observations:
            1. Structural integrity and safety signage verified against specification checklist.
            2. Electrical enclosure clearances meet code guidelines.
            3. Recommended follow-up review scheduled in 14 days.

            Estimated Maintenance Budget: ₹ 45,000.00
        """.trimIndent()
    ),
    PROJECT_PROPOSAL(
        title = "Project Proposal",
        subtitle = "Scope, timeline & deliverables",
        defaultHeading = "Client Solution Proposal",
        defaultBody = """
            Prepared For: Enterprise Client Partner
            Prepared By: Apex Solutions Studio

            1. Objective
            Deliver a secure, high-performance mobile document management workflow tailored for offline field operations.

            2. Scope & Deliverables
            • Phase 1: Document Library, Lazy PDF Reader & Bookmarks
            • Phase 2: Merge, Split, Organize & Watermark Suite
            • Phase 3: AES-256 Protection & Metadata Sanitization

            3. Investment Summary
            Total Estimated Fee: ₹ 1,25,000.00 (Exclusive of applicable taxes)
        """.trimIndent()
    ),
    TECHNICAL_SPEC(
        title = "Technical Specification",
        subtitle = "Architecture & API handover",
        defaultHeading = "System Architecture Specification",
        defaultBody = """
            Component: Apex PDF Processing Core
            Version: 1.0.0

            Overview:
            Defines provider-agnostic interfaces for PDF rendering, structural verification, and safe temporary staging.

            Security Guarantees:
            - No embedded PDF JavaScript execution.
            - Bounded rendering resolution (max 2200 px per axis).
            - Original source documents preserved untouched on all operations.
        """.trimIndent()
    )
}
