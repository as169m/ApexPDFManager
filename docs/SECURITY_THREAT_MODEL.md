# Apex PDF Studio – Security Threat Model

| # | Threat | Protected Asset | Trust Boundary | Mitigation | Verification |
|---|---|---|---|---|---|
| 1 | Malicious PDF / Oversized MediaBox | App heap & process stability | Untrusted external PDF -> Rendering Engine | Cap max render dimensions (2400px), bounded LruCache, validate `%PDF-` header before parsing. | Unit test oversized dimension clamping & malformed header rejection. |
| 2 | Embedded PDF JavaScript / Launch Actions | Device security & user data | PDF content -> Reader | JavaScript execution & launch actions are completely disabled; `PdfRenderer` renders static visual geometry only. | Static audit of rendering & PDFBox paths. |
| 3 | Path Traversal via Imported Filenames | App private storage | SAF display name -> Local staging/documents | `FilenameSanitizer` strips path separators (`..`, `/`, `\`), control chars, and enforces `.pdf` extension. | Unit test malicious filename sanitization (`../../etc/passwd`). |
| 4 | Password Logging / Leakage | User PDF encryption passwords | UI Input -> Encryption Engine | Passwords passed only in memory (`CharArray`/`String` local scope), never logged, never stored in Room DB. | Code audit + unit test verifying DB entities store no password fields. |
| 5 | Source Document Corruption / Overwrite | User's original PDF | Manipulation Engine -> Storage | All operations write to private `staging/` files, pass `PdfOutputVerifier`, then commit to new output files. Source is never overwritten. | Unit test verifying source file SHA-256 unchanged after merge/split/watermark. |
| 6 | Unauthorized File Exposure (`file://`) | App private directory | App -> External share targets | All sharing uses `androidx.core.content.FileProvider` with `FLAG_GRANT_READ_URI_PERMISSION`. | Manifest & `file_paths.xml` verification. |
| 7 | Private Reading History Leakage | Sensitive document titles/progress | Reader -> Room History | Private Reading Mode toggle suppresses `lastOpenedAt`, `lastReadPage`, and `readingProgress` writes. | Unit test private mode suppression. |
| 8 | Network Data Exfiltration | Confidential documents | Offline App -> Network | Zero `INTERNET` permission in `AndroidManifest.xml`; 100% local processing. | Merged manifest inspection. |
