package com.example.core.sdk

import android.content.Context
import android.os.Build

/**
 * Standalone Apex Core SDK compatibility layer.
 * Provides typed result handling, capability contracts, diagnostics, and ecosystem app discovery
 * without requiring external Apex SDK binaries to be installed.
 */
sealed class ApexResult<out T> {
    data class Success<T>(val data: T) : ApexResult<T>()
    data class Error(val message: String, val cause: Throwable? = null) : ApexResult<Nothing>()
}

data class ApexCapabilityContract(
    val capabilityId: String,
    val protocolVersion: String,
    val requiresExplicitConsent: Boolean,
    val description: String
)

data class ApexEcosystemApp(
    val packageName: String,
    val displayName: String,
    val integrationRole: String,
    val isInstalled: Boolean
)

data class ApexDiagnosticReport(
    val sdkMode: String,
    val androidVersion: String,
    val apiLevel: Int,
    val renderingBackend: String,
    val manipulationBackend: String,
    val networkPermissionPresent: Boolean,
    val registeredCapabilitiesCount: Int,
    val connectedEcosystemApps: List<ApexEcosystemApp>
)

class ApexCoreSdkAdapter(private val context: Context) {

    val exposedCapabilities: List<ApexCapabilityContract> = listOf(
        ApexCapabilityContract("pdf.document.inspect", "1.0", false, "Inspect PDF metadata, page count & encryption status"),
        ApexCapabilityContract("pdf.merge", "1.0", false, "Vector-preserving merge of authorized PDF documents"),
        ApexCapabilityContract("pdf.split", "1.0", false, "Split or extract page ranges into verified PDFs"),
        ApexCapabilityContract("pdf.pages.reorder", "1.0", false, "Reorder, rotate, duplicate, or remove pages"),
        ApexCapabilityContract("pdf.images.convert", "1.0", false, "Convert authorized images to PDF without EXIF"),
        ApexCapabilityContract("pdf.pages.render", "1.0", false, "Render PDF pages incrementally to PNG/JPEG"),
        ApexCapabilityContract("pdf.text.extract", "1.0", false, "Direct PDF text extraction with scanned-page detection"),
        ApexCapabilityContract("pdf.watermark.apply", "1.0", false, "Apply translucent text watermarks"),
        ApexCapabilityContract("pdf.metadata.sanitize", "1.0", false, "Inspect and strip PDF metadata fields"),
        ApexCapabilityContract("pdf.security.protect", "1.0", true, "AES-256 PDF password encryption (consent required)")
    )

    fun discoverEcosystemApps(): List<ApexEcosystemApp> {
        val candidates = listOf(
            Triple("space.apexvision.scanner", "Apex Scanner", "Multi-page edge-corrected scan import"),
            Triple("space.apexvision.vault", "Apex Vault", "Encrypted confidential document workspace"),
            Triple("space.apexvision.explorer", "Apex File Explorer", "Authorized file selection & organization"),
            Triple("space.apexvision.automate", "Apex Automate", "Scheduled & event-driven PDF workflows"),
            Triple("space.apexvision.connect", "Apex Connect", "Encrypted desktop transfer bridge")
        )
        val pm = context.packageManager
        return candidates.map { (pkg, name, role) ->
            val installed = try {
                pm.getPackageInfo(pkg, 0)
                true
            } catch (_: Exception) {
                false
            }
            ApexEcosystemApp(pkg, name, role, installed)
        }
    }

    fun collectDiagnostics(): ApexDiagnosticReport {
        val hasInternet = try {
            val info = context.packageManager.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.GET_PERMISSIONS
            )
            info.requestedPermissions?.contains(android.Manifest.permission.INTERNET) == true
        } catch (_: Exception) {
            false
        }
        return ApexDiagnosticReport(
            sdkMode = "Standalone Adapter v1.0 (Offline-First)",
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            apiLevel = Build.VERSION.SDK_INT,
            renderingBackend = "Android Native PdfRenderer (Bounded LRU Cache)",
            manipulationBackend = "PDFBox-Android 2.0.27.0 (Apache 2.0)",
            networkPermissionPresent = hasInternet,
            registeredCapabilitiesCount = exposedCapabilities.size,
            connectedEcosystemApps = discoverEcosystemApps()
        )
    }
}
