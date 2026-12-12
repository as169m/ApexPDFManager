# Apex PDF Studio – Persistent Implementation Checklist

## Phase 0 – Architecture & Engine Foundation
- [x] System architecture, library comparison, licensing & threat model documented
- [x] `PdfCapabilityRegistry` with compatibility matrix and honest status flags
- [x] Provider-agnostic engine interfaces (`PdfRenderingEngine`, `PdfDocumentEngine`, `PdfCreationEngine`, `PdfManipulationEngine`, `PdfOutputVerifier`)
- [x] `ApexCoreSdkAdapter` standalone compatibility layer
- [x] Room SQLite schema (`documents`, `folders`, `bookmarks`, `processing_jobs`) + DataStore preferences
- [x] Safe staging storage lifecycle & filename sanitizer

## Phase 1 – PDF Reader & Document Library
- [x] First-launch skippable onboarding (privacy, theme, reader defaults)
- [x] Adaptive bottom navigation (`NavigationBar` / `NavigationRail`)
- [x] Home Dashboard with real Room stats, quick actions, continue reading, recent documents & jobs
- [x] Document Library (All/Recent/Favorites/Protected/Folders/Trash, search, list/grid, duplicate SHA-256 detection, share via FileProvider, Print via PrintManager)
- [x] Advanced Lazy PDF Reader (vertical/horizontal modes, pinch & double-tap zoom, 6 non-destructive reading filters, thumbnails, embedded outline + personal bookmarks, text search, TTS read aloud, private reading mode, password-protected PDF prompt)
- [x] 8 Workstation Themes (Apex Cyber Blue, Apex PDF Crimson, Midnight AMOLED, Professional White, Nord, Tokyo Night, Emerald, Royal Gold)

## Phase 2 & 3 (Core Native Toolkit Included)
- [x] Create PDF from Text / Markdown & Business Templates (`PdfDocument`)
- [x] Images to PDF (Android Photo Picker, aspect-ratio safe, no EXIF leakage)
- [x] Vector-preserving Merge PDFs (`PDFMergerUtility`)
- [x] Split / Extract / Remove Pages with page-range parser (`1-3, 5, 8`)
- [x] Visual Page Organizer (thumbnail grid: reorder, rotate, duplicate, delete)
- [x] Text Watermark Studio (presets, opacity, rotation, live config)
- [x] Direct PDF Text Extraction (honest scanned-page detection)
- [x] PDF to Images incremental export (PNG/JPEG, DPI presets)
- [x] AES-256 Password Protection & Authorized Password Unlock
- [x] PDF Metadata Inspector & Sanitizer

## Future Phases (Roadmap — Transparently Marked in Capability Matrix)
- [ ] Phase 4: On-device ML Kit OCR, Document Scanner & Searchable PDF text layer
- [ ] Phase 5: Native PDF Annotation Editor & Electronic Signature Canvas
- [ ] Phase 6: Permanent Content-Stream Redaction & Redaction Verifier
- [ ] Phase 8–11: AcroForm Builder, Visual PDF Comparison, Batch Workflows, Certificate Digital Signatures, Apex Ecosystem IPC
