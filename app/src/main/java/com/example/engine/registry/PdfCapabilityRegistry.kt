package com.example.engine.registry

import com.example.core.model.ToolAvailability
import com.example.core.model.ToolCategory

data class PdfToolDescriptor(
    val toolId: String,
    val displayName: String,
    val shortName: String,
    val description: String,
    val category: ToolCategory,
    val supportedInputs: List<String>,
    val supportedOutputs: List<String>,
    val requiredEngine: String,
    val minApiLevel: Int,
    val offlineAvailable: Boolean,
    val securityClass: String,
    val supportsCancellation: Boolean,
    val availability: ToolAvailability
)

object PdfCapabilityRegistry {

    const val TOOL_MERGE = "pdf.merge"
    const val TOOL_SPLIT = "pdf.split"
    const val TOOL_ORGANIZE = "pdf.pages.organize"
    const val TOOL_IMAGES_TO_PDF = "pdf.images.to_pdf"
    const val TOOL_TEXT_TO_PDF = "pdf.text.to_pdf"
    const val TOOL_PDF_TO_IMAGES = "pdf.to_images"
    const val TOOL_WATERMARK = "pdf.watermark"
    const val TOOL_EXTRACT_TEXT = "pdf.text.extract"
    const val TOOL_PROTECT = "pdf.security.protect"
    const val TOOL_UNLOCK = "pdf.security.unlock"
    const val TOOL_METADATA = "pdf.metadata"

    // Transparently declared roadmap tools (never fake-executed)
    const val TOOL_OCR_ROADMAP = "pdf.ocr.extract"
    const val TOOL_ANNOTATE_ROADMAP = "pdf.annotate"
    const val TOOL_SIGN_ROADMAP = "pdf.signature.digital"
    const val TOOL_REDACT_ROADMAP = "pdf.redact.permanent"
    const val TOOL_COMPARE_ROADMAP = "pdf.compare"

    val allTools: List<PdfToolDescriptor> = listOf(
        PdfToolDescriptor(
            toolId = TOOL_MERGE,
            displayName = "Merge PDFs",
            shortName = "Merge",
            description = "Combine multiple PDFs into one vector-preserving document with custom ordering.",
            category = ToolCategory.ORGANIZE,
            supportedInputs = listOf("application/pdf"),
            supportedOutputs = listOf("application/pdf"),
            requiredEngine = "PdfBoxManipulationEngine",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "Non-Destructive Staging",
            supportsCancellation = true,
            availability = ToolAvailability.READY
        ),
        PdfToolDescriptor(
            toolId = TOOL_SPLIT,
            displayName = "Split & Extract Pages",
            shortName = "Split",
            description = "Extract page ranges (e.g. 1-3, 5), odd/even pages, or remove unwanted pages.",
            category = ToolCategory.ORGANIZE,
            supportedInputs = listOf("application/pdf"),
            supportedOutputs = listOf("application/pdf"),
            requiredEngine = "PdfBoxManipulationEngine",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "Non-Destructive Staging",
            supportsCancellation = true,
            availability = ToolAvailability.READY
        ),
        PdfToolDescriptor(
            toolId = TOOL_ORGANIZE,
            displayName = "Page Organizer",
            shortName = "Organize",
            description = "Visually reorder, rotate 90°/180°, duplicate, or delete pages with live thumbnails.",
            category = ToolCategory.ORGANIZE,
            supportedInputs = listOf("application/pdf"),
            supportedOutputs = listOf("application/pdf"),
            requiredEngine = "PdfBoxManipulationEngine + PdfRenderer",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "Non-Destructive Staging",
            supportsCancellation = true,
            availability = ToolAvailability.READY
        ),
        PdfToolDescriptor(
            toolId = TOOL_IMAGES_TO_PDF,
            displayName = "Images to PDF",
            shortName = "Img → PDF",
            description = "Convert photos via Android Photo Picker into A4/Letter PDFs without EXIF leakage.",
            category = ToolCategory.CREATE_CONVERT,
            supportedInputs = listOf("image/jpeg", "image/png", "image/webp"),
            supportedOutputs = listOf("application/pdf"),
            requiredEngine = "NativePdfCreationEngine",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "Zero-Permission Photo Picker",
            supportsCancellation = true,
            availability = ToolAvailability.READY
        ),
        PdfToolDescriptor(
            toolId = TOOL_TEXT_TO_PDF,
            displayName = "Text & Templates to PDF",
            shortName = "Text → PDF",
            description = "Author multi-page Unicode PDFs (English, Hindi, Marathi, ₹) with headers & numbering.",
            category = ToolCategory.CREATE_CONVERT,
            supportedInputs = listOf("text/plain", "text/markdown"),
            supportedOutputs = listOf("application/pdf"),
            requiredEngine = "NativePdfCreationEngine",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "Offline Local Authoring",
            supportsCancellation = true,
            availability = ToolAvailability.READY
        ),
        PdfToolDescriptor(
            toolId = TOOL_PDF_TO_IMAGES,
            displayName = "PDF to Images",
            shortName = "PDF → Img",
            description = "Render selected pages incrementally to PNG or JPEG at 72–300 DPI.",
            category = ToolCategory.CREATE_CONVERT,
            supportedInputs = listOf("application/pdf"),
            supportedOutputs = listOf("image/png", "image/jpeg"),
            requiredEngine = "AndroidPdfRendererEngine",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "Bounded Memory Rendering",
            supportsCancellation = true,
            availability = ToolAvailability.READY
        ),
        PdfToolDescriptor(
            toolId = TOOL_WATERMARK,
            displayName = "Watermark Studio",
            shortName = "Watermark",
            description = "Stamp translucent diagonal text watermarks (Confidential, Draft, Approved, Custom).",
            category = ToolCategory.CONTENT,
            supportedInputs = listOf("application/pdf"),
            supportedOutputs = listOf("application/pdf"),
            requiredEngine = "PdfBoxManipulationEngine",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "Non-Destructive Staging",
            supportsCancellation = true,
            availability = ToolAvailability.READY
        ),
        PdfToolDescriptor(
            toolId = TOOL_EXTRACT_TEXT,
            displayName = "Extract Text",
            shortName = "Extract Text",
            description = "Extract selectable text directly from PDFs and detect scanned image-only pages.",
            category = ToolCategory.CONTENT,
            supportedInputs = listOf("application/pdf"),
            supportedOutputs = listOf("text/plain"),
            requiredEngine = "PdfBoxDocumentEngine",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "Read-Only Inspection",
            supportsCancellation = true,
            availability = ToolAvailability.READY
        ),
        PdfToolDescriptor(
            toolId = TOOL_PROTECT,
            displayName = "Protect PDF (AES-256)",
            shortName = "Protect",
            description = "Encrypt PDF copies with AES-256 open/owner passwords and permission flags.",
            category = ToolCategory.SECURITY,
            supportedInputs = listOf("application/pdf"),
            supportedOutputs = listOf("application/pdf"),
            requiredEngine = "PdfBoxManipulationEngine",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "Zero-Log AES-256 Encryption",
            supportsCancellation = false,
            availability = ToolAvailability.READY
        ),
        PdfToolDescriptor(
            toolId = TOOL_UNLOCK,
            displayName = "Unlock Authorized PDF",
            shortName = "Unlock",
            description = "Remove password protection from an authorized PDF by supplying its valid password.",
            category = ToolCategory.SECURITY,
            supportedInputs = listOf("application/pdf"),
            supportedOutputs = listOf("application/pdf"),
            requiredEngine = "PdfBoxManipulationEngine",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "Authorized Credential Required",
            supportsCancellation = false,
            availability = ToolAvailability.READY
        ),
        PdfToolDescriptor(
            toolId = TOOL_METADATA,
            displayName = "Metadata & Sanitizer",
            shortName = "Metadata",
            description = "Inspect, edit, or strip PDF Title, Author, Subject, Keywords & Producer metadata.",
            category = ToolCategory.SECURITY,
            supportedInputs = listOf("application/pdf"),
            supportedOutputs = listOf("application/pdf"),
            requiredEngine = "PdfBoxManipulationEngine",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "Privacy Sanitization",
            supportsCancellation = false,
            availability = ToolAvailability.READY
        ),
        // Roadmap items clearly separated and labeled
        PdfToolDescriptor(
            toolId = TOOL_OCR_ROADMAP,
            displayName = "On-Device OCR & Searchable PDF",
            shortName = "OCR",
            description = "Scheduled for Phase 4 — ML Kit Devanagari/Latin text recognition & aligned text layers.",
            category = ToolCategory.ROADMAP,
            supportedInputs = listOf("application/pdf", "image/*"),
            supportedOutputs = listOf("application/pdf", "text/plain"),
            requiredEngine = "ML Kit Text Recognition (Phase 4)",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "On-Device Vision",
            supportsCancellation = true,
            availability = ToolAvailability.PLANNED
        ),
        PdfToolDescriptor(
            toolId = TOOL_ANNOTATE_ROADMAP,
            displayName = "Annotation & Ink Studio",
            shortName = "Annotate",
            description = "Scheduled for Phase 5 — Native highlight, ink pen, shapes & XFDF annotation objects.",
            category = ToolCategory.ROADMAP,
            supportedInputs = listOf("application/pdf"),
            supportedOutputs = listOf("application/pdf"),
            requiredEngine = "PdfAnnotationEngine (Phase 5)",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "Document-Relative Coordinates",
            supportsCancellation = true,
            availability = ToolAvailability.PLANNED
        ),
        PdfToolDescriptor(
            toolId = TOOL_REDACT_ROADMAP,
            displayName = "Permanent Redaction Studio",
            shortName = "Redact",
            description = "Scheduled for Phase 6 — Content-stream object scrubbing with post-export verification.",
            category = ToolCategory.ROADMAP,
            supportedInputs = listOf("application/pdf"),
            supportedOutputs = listOf("application/pdf"),
            requiredEngine = "PdfRedactionEngine (Phase 6)",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "Verified Permanent Removal",
            supportsCancellation = false,
            availability = ToolAvailability.PLANNED
        ),
        PdfToolDescriptor(
            toolId = TOOL_SIGN_ROADMAP,
            displayName = "Certificate Digital Signatures",
            shortName = "Sign",
            description = "Scheduled for Phase 11 — PKCS#12 / PAdES cryptographic signing & verification.",
            category = ToolCategory.ROADMAP,
            supportedInputs = listOf("application/pdf"),
            supportedOutputs = listOf("application/pdf"),
            requiredEngine = "PdfSignatureEngine (Phase 11)",
            minApiLevel = 24,
            offlineAvailable = true,
            securityClass = "Cryptographic Integrity",
            supportsCancellation = false,
            availability = ToolAvailability.PLANNED
        )
    )

    val readyTools: List<PdfToolDescriptor>
        get() = allTools.filter { it.availability == ToolAvailability.READY }

    val plannedTools: List<PdfToolDescriptor>
        get() = allTools.filter { it.availability == ToolAvailability.PLANNED }
}
