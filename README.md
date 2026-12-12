# Apex PDF Studio – Complete PDF & Document Workstation

An offline-first, privacy-focused native Android PDF workstation built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Room SQLite**, **Android PdfRenderer/PdfDocument**, and **PDFBox-Android (Apache 2.0)**.

## Key Principles
- **100% Offline Core Processing**: Zero `INTERNET` permission, zero ads, zero mandatory accounts.
- **Non-Destructive by Design**: Every PDF manipulation writes to private staging, validates output integrity (`PdfOutputVerifier`), and preserves original files.
- **Play-Policy Compliant**: Uses Storage Access Framework (SAF), Android Photo Picker, and `FileProvider` with zero broad storage permissions.

## Documentation
- [System Architecture](docs/ARCHITECTURE.md)
- [Security Threat Model](docs/SECURITY_THREAT_MODEL.md)
- [Implementation Checklist](docs/CHECKLIST.md)
