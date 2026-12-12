# Apex PDF Studio – System Architecture & Engineering Specification

This document fulfills the Phase 0 architecture planning deliverables before implementation.

## 1. Complete System Architecture
Apex PDF Studio follows **Clean Architecture + MVVM + Unidirectional Data Flow (UDF)** with strict separation between:
- **Presentation Layer (`feature/*`, `core/designsystem`)**: Jetpack Compose Material 3 UI, adaptive layouts (`NavigationBar` on Compact, `NavigationRail` on Medium/Expanded), `ViewModel` + `StateFlow` state holders.
- **Domain & Engine Layer (`engine/*`)**: Provider-agnostic interfaces (`PdfRenderingEngine`, `PdfDocumentEngine`, `PdfCreationEngine`, `PdfManipulationEngine`, `PdfOutputVerifier`, `PdfCapabilityRegistry`) decoupling business workflows from concrete PDF libraries.
- **Data & Infrastructure Layer (`core/database`, `core/datastore`, `core/storage`, `core/security`, `core/sdk`)**: Room SQLite database, Jetpack DataStore preferences, staging-and-commit file manager, SHA-256 verification, and Apex Core SDK compatibility adapters.

## 2. Apex Core SDK Dependency Assessment
- **Inspected workspace**: Standalone Android repository; external `ApexCoreSDK` artifacts are not present in this workspace.
- **Adapter Strategy**: Implemented `core/sdk/ApexCoreSdkAdapter.kt` providing compatible contracts for `ApexResult<T>`, `ApexCapabilityContract`, `ApexEventBus`, `ApexAppDiscovery`, and `ApexDiagnostics`.
- **Independence**: Apex PDF Studio operates 100% standalone when no other Apex apps are installed.

## 3. Module & Package Dependency Graph
```
app/MainActivity + AppContainer (DI Graph)
 ├── feature/* (onboarding, dashboard, documents, reader, create, tools, settings)
 │    ├── core/designsystem (Theme, Typography, ColorScheme)
 │    ├── core/model (Domain entities, Tool descriptors, ReadingMode)
 │    └── engine/* (Rendering, Document, Creation, Manipulation, Verification, Registry)
 ├── core/database (Room Entities, DAOs, Repositories)
 ├── core/datastore (UserPreferencesRepository)
 ├── core/storage (SafeStagingStorageManager, FileProvider helper)
 ├── core/security (Sha256Hasher, PasswordStrengthEvaluator, FilenameSanitizer)
 └── core/sdk (ApexCoreSdkAdapter, CapabilityRegistry contracts)
```

## 4–6. PDF Library Comparison & Licensing Assessment
| Engine Role | Selected Library | License | Android Support | Notes |
|---|---|---|---|---|
| Page Rendering | Android `PdfRenderer` (SDK) | Apache-2.0 (AOSP) | API 21+ (Zero APK bloat) | Native PDFium-backed renderer built into Android; lazy page rendering; bounded bitmap cache. |
| PDF Generation | Android `PdfDocument` (SDK) | Apache-2.0 (AOSP) | API 19+ | Native vector/text/image PDF authoring with full Android Canvas Unicode shaping (English, Hindi, Marathi, ₹). |
| PDF Manipulation & Inspection | `com.tom-roush:pdfbox-android:2.0.27.0` | Apache-2.0 | API 21+ | Vector-preserving merge, split, page reorder/rotate, watermark, direct text extraction, AES-256 encryption/decryption, metadata editing, outline inspection. |
| Rejected Alternatives | iText 7 / AGPL libs | AGPL-3.0 / Commercial | High licensing risk | Excluded per policy (no AGPL/commercial-only obligations). |

## 7. Android Version Compatibility Matrix
- **Minimum Supported**: API 24+ (targeting Android 10 / API 29+ workstations through Android 16 / API 36).
- **Zero-Permission Media**: Android Photo Picker (`PickMultipleVisualMedia`) + Storage Access Framework (`OpenDocument` / `CreateDocument`).
- **Offline Variant**: Zero `INTERNET` permission declared in `AndroidManifest.xml`.

## 8. PDF Engine Capability Registry Specification
`PdfCapabilityRegistry` catalogs every tool with `toolId`, `displayName`, `description`, `category`, `supportedInputs`, `supportedOutputs`, `requiredEngine`, `minApiLevel`, `offlineAvailable`, `securityClass`, `supportsCancellation`, and `availabilityStatus` (`READY`, `PLANNED`, `UNAVAILABLE`). Unsupported tools are transparently marked and never return fake success.

## 9–10. PDF Reading & Page Coordinate Transformation Architecture
- **Lazy Rendering**: `AndroidPdfRendererEngine` opens one `PdfRenderer` session per document with a `Mutex` lock (Android `PdfRenderer` is single-threaded per document) and caches rendered page bitmaps in a bounded `LruCache<String, Bitmap>` sized to 1/8th of max JVM heap.
- **Bounded Resources**: Render dimensions are capped (`MAX_RENDER_DIM = 2400px`) to mitigate malicious oversized MediaBox bombs.
- **Coordinate System**: Document-relative normalized coordinates `(0f..1f)` mapped against page `MediaBox`/`CropBox`, rotation (`0/90/180/270`), scale factor, and viewport offset.
- **Reading Modes**: Non-destructive `ColorMatrixColorFilter` transformations (Original, Dark, Sepia, Grayscale, High-Contrast, Night) — never mutating source PDFs.

## 11–20. Core Engines Architecture
- **Merge & Split (`PdfBoxManipulationEngine`)**: Vector-preserving `PDFMergerUtility` and page-import splitting; validates page-range expressions (`1-5, 8, 10-12`); blocks empty PDF output.
- **Compression Strategy**: Progressive roadmap (Phase 3) — lossless stream optimization vs lossy image downsampling always sourced from original input with honest before/after delta reporting.
- **Image Conversion**: `ImagesToPdf` via native `PdfDocument` preserving aspect ratios without EXIF leakage; `PdfToImages` via incremental `PdfRenderer` export at 72/150/200/300 DPI.
- **OCR & Searchable PDF (Phase 4)**: On-device ML Kit Text Recognition + aligned invisible PDF text layer verified via post-export extraction.
- **Annotations & Signatures (Phase 5 & 11)**: Document-relative vector annotations; clear distinction between visible electronic signatures and cryptographic CMS/PKCS#7 PAdES digital signatures.
- **Encryption (`PdfBoxManipulationEngine`)**: Standard AES-256 (`StandardProtectionPolicy`, 256-bit key length) with explicit permission flags; authorized password unlock requires valid existing password; passwords are NEVER logged or stored in plaintext Room columns.
- **Permanent Redaction (Phase 6)**: Content-stream removal or explicitly labeled sanitized rasterization + post-redaction text/metadata verification (black box overlays are prohibited).

## 21. PDF Output Verification Strategy
`PdfOutputVerifier` validates every output in staging BEFORE committing:
1. File exists and byte length > 0.
2. Starts with valid `%PDF-` header.
3. Opens cleanly in PDFBox (or verified encrypted when encryption was requested).
4. Matches expected page count (`>= 1`).
5. Computes SHA-256 digest and updates Room job verification record.

## 22–25. Document Library, Batch State Machine, Staging & Search
- **Safe Staging Lifecycle**: `Validate Input -> Check Free Storage -> Create Private Staging File -> Execute -> Close Streams -> PdfOutputVerifier -> Atomic Commit -> Cleanup Temp`. Original source documents are NEVER overwritten.
- **Batch State Machine**: `QUEUED -> PREPARING -> PROCESSING -> VERIFYING -> COMPLETED | PARTIALLY_COMPLETED | FAILED | CANCELLED`.
- **Search**: Indexed Room SQLite queries across filename, title, author, subject, keywords, category, and extracted text previews (locked documents excluded from indexing).

## 26–29. Apex IPC, Android Permissions, Optional Desktop & Backend
- **Permissions**: Zero dangerous permissions required for Phase 0–3 (no `MANAGE_EXTERNAL_STORAGE`, no `READ_EXTERNAL_STORAGE`, no `INTERNET`). Uses SAF (`ACTION_OPEN_DOCUMENT`), Photo Picker, and `FileProvider` with temporary URI grants.
- **Apex IPC Contracts**: Versioned explicit capability contracts (`pdf.document.inspect`, `pdf.merge`, `pdf.split`, etc.) requiring caller UID/signature validation when ecosystem apps are connected.
- **Optional Desktop/Backend**: Strictly opt-in in Phase 11 with explicit user transfer consent.

## 30. Database ER Diagram (Room SQLite v1)
```
folders (id PK, name, colorHex, createdAt)
   │ 1:N
documents (id PK, title, fileName, uriString, localPath, fileSizeBytes, pageCount,
           sha256, folderId FK, category, isFavorite, isTrashed, isProtected,
           lastOpenedAt, lastReadPage, readingProgress, author, subject, keywords, pdfVersion)
   │ 1:N
bookmarks (id PK, documentId FK CASCADE, pageIndex, title, note, category, createdAt)

processing_jobs (id PK, operationType, status, inputSummary, outputDocumentId,
                 outputFileName, inputBytes, outputBytes, startedAt, completedAt,
                 verificationPassed, errorMessage)
```

## 31–32. Navigation Graph & Screen Responsibility Matrix
- `onboarding` -> First-launch offline privacy & theme/reader setup (skippable).
- `home` -> Real-time workstation stats, continue reading, quick actions, recent docs, recent jobs.
- `documents` -> Full library with All/Recent/Favorites/Protected/Folders/Trash filters, search, duplicate detection, metadata inspector, share & print.
- `create` -> Text/Markdown-to-PDF builder, Images-to-PDF (Photo Picker), Business Templates.
- `tools` -> Capability-driven hub launching Merge, Split, Page Organizer, Watermark, Extract Text, PDF-to-Images, Protect/Unlock PDF, Metadata Sanitizer, Processing History & Diagnostics.
- `settings` -> 8 Workstation Themes, Reader defaults, Private Reading Mode, Storage & Cache manager, Capability Matrix & About.
- `reader/{documentId}` -> High-performance lazy PDF Reader with zoom, reading filters, thumbnails, outline/bookmarks, text search, TTS read aloud, print & share.

## 33–37. Security Threat Model, Test Corpus, Benchmarks & Roadmap
- Detailed Threat Model: See `docs/SECURITY_THREAT_MODEL.md`.
- Persistent Implementation Checklist & Phase Acceptance Criteria: See `docs/CHECKLIST.md`.
