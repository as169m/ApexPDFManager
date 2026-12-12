package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.core.model.ThemePreset

data class ApexSemanticColors(
    val pdfAccent: Color,
    val success: Color,
    val warning: Color,
    val elevatedSurface: Color,
    val subtleBorder: Color
)

// Core Apex Cyber Slate tokens (Spec Section 109)
val ApexBg = Color(0xFF080C14)
val ApexSurface = Color(0xFF0F172A)
val ApexElevated = Color(0xFF111827)
val ApexSecondarySurface = Color(0xFF1E293B)
val ApexCyan = Color(0xFF00D9FF)
val ApexCrimson = Color(0xFFFB7185)
val ApexViolet = Color(0xFF7C3AED)
val ApexSuccess = Color(0xFF22C55E)
val ApexWarning = Color(0xFFF59E0B)
val ApexError = Color(0xFFEF4444)
val ApexTextPrimary = Color(0xFFF8FAFC)
val ApexTextSecondary = Color(0xFF94A3B8)
val ApexBorder = Color(0xFF243244)

fun colorSchemeFor(preset: ThemePreset): ColorScheme = when (preset) {
    ThemePreset.APEX_CYBER_BLUE -> darkColorScheme(
        primary = ApexCyan,
        onPrimary = Color(0xFF04131A),
        primaryContainer = Color(0xFF0A3244),
        onPrimaryContainer = Color(0xFFB3F4FF),
        secondary = ApexViolet,
        onSecondary = Color(0xFFF5F3FF),
        secondaryContainer = Color(0xFF2D1B54),
        onSecondaryContainer = Color(0xFFDDD6FE),
        tertiary = ApexCrimson,
        onTertiary = Color(0xFF2B060D),
        tertiaryContainer = Color(0xFF4C1320),
        onTertiaryContainer = Color(0xFFFFD9DF),
        background = ApexBg,
        onBackground = ApexTextPrimary,
        surface = ApexSurface,
        onSurface = ApexTextPrimary,
        surfaceVariant = ApexSecondarySurface,
        onSurfaceVariant = ApexTextSecondary,
        surfaceContainerLowest = Color(0xFF05080E),
        surfaceContainerLow = Color(0xFF0C1220),
        surfaceContainer = ApexSurface,
        surfaceContainerHigh = ApexElevated,
        surfaceContainerHighest = ApexSecondarySurface,
        outline = ApexBorder,
        outlineVariant = Color(0xFF1B2638),
        error = ApexError,
        onError = Color(0xFF2B0606)
    )

    ThemePreset.APEX_PDF_CRIMSON -> darkColorScheme(
        primary = ApexCrimson,
        onPrimary = Color(0xFF2B060D),
        primaryContainer = Color(0xFF521222),
        onPrimaryContainer = Color(0xFFFFD9DF),
        secondary = ApexCyan,
        onSecondary = Color(0xFF04131A),
        secondaryContainer = Color(0xFF0A3244),
        onSecondaryContainer = Color(0xFFB3F4FF),
        tertiary = ApexViolet,
        onTertiary = Color.White,
        background = Color(0xFF0B090E),
        onBackground = ApexTextPrimary,
        surface = Color(0xFF15101A),
        onSurface = ApexTextPrimary,
        surfaceVariant = Color(0xFF241B2D),
        onSurfaceVariant = Color(0xFFB5A8C2),
        outline = Color(0xFF392B47),
        error = ApexError,
        onError = Color.White
    )

    ThemePreset.MIDNIGHT_AMOLED -> darkColorScheme(
        primary = ApexCyan,
        onPrimary = Color.Black,
        primaryContainer = Color(0xFF062533),
        onPrimaryContainer = Color(0xFFCCF7FF),
        secondary = ApexCrimson,
        onSecondary = Color.Black,
        secondaryContainer = Color(0xFF3A0E19),
        onSecondaryContainer = Color(0xFFFFD9DF),
        tertiary = ApexViolet,
        onTertiary = Color.White,
        background = Color(0xFF000000),
        onBackground = Color(0xFFF8FAFC),
        surface = Color(0xFF090B10),
        onSurface = Color(0xFFF8FAFC),
        surfaceVariant = Color(0xFF141821),
        onSurfaceVariant = Color(0xFF94A3B8),
        outline = Color(0xFF222938),
        error = ApexError,
        onError = Color.White
    )

    ThemePreset.PROFESSIONAL_WHITE -> lightColorScheme(
        primary = Color(0xFF0284C7),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE0F2FE),
        onPrimaryContainer = Color(0xFF0C4A6E),
        secondary = Color(0xFF6D28D9),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFEDE9FE),
        onSecondaryContainer = Color(0xFF4C1D95),
        tertiary = Color(0xFFE11D48),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFE4E6),
        onTertiaryContainer = Color(0xFF881337),
        background = Color(0xFFF4F6FA),
        onBackground = Color(0xFF0F172A),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFE8EEF6),
        onSurfaceVariant = Color(0xFF475569),
        outline = Color(0xFFCBD5E1),
        error = Color(0xFFDC2626),
        onError = Color.White
    )

    ThemePreset.NORD -> darkColorScheme(
        primary = Color(0xFF88C0D0),
        onPrimary = Color(0xFF1E242E),
        primaryContainer = Color(0xFF2E4352),
        onPrimaryContainer = Color(0xFFD8DEE9),
        secondary = Color(0xFF81A1C1),
        onSecondary = Color(0xFF1E242E),
        tertiary = Color(0xFFBF616A),
        onTertiary = Color.White,
        background = Color(0xFF242933),
        onBackground = Color(0xFFECEFF4),
        surface = Color(0xFF2E3440),
        onSurface = Color(0xFFECEFF4),
        surfaceVariant = Color(0xFF3B4252),
        onSurfaceVariant = Color(0xFFD8DEE9),
        outline = Color(0xFF4C566A),
        error = Color(0xFFBF616A),
        onError = Color.White
    )

    ThemePreset.TOKYO_NIGHT -> darkColorScheme(
        primary = Color(0xFF7AA2F7),
        onPrimary = Color(0xFF10131C),
        primaryContainer = Color(0xFF243052),
        onPrimaryContainer = Color(0xFFC0CAF5),
        secondary = Color(0xFFBB9AF7),
        onSecondary = Color(0xFF151226),
        tertiary = Color(0xFFF7768E),
        onTertiary = Color(0xFF2B0B14),
        background = Color(0xFF16161E),
        onBackground = Color(0xFFC0CAF5),
        surface = Color(0xFF1A1B26),
        onSurface = Color(0xFFC0CAF5),
        surfaceVariant = Color(0xFF24283B),
        onSurfaceVariant = Color(0xFF9AA5CE),
        outline = Color(0xFF3B4261),
        error = Color(0xFFF7768E),
        onError = Color.Black
    )

    ThemePreset.EMERALD -> darkColorScheme(
        primary = Color(0xFF10B981),
        onPrimary = Color(0xFF031F15),
        primaryContainer = Color(0xFF093A2B),
        onPrimaryContainer = Color(0xFFA7F3D0),
        secondary = Color(0xFF38BDF8),
        onSecondary = Color(0xFF051C29),
        tertiary = ApexCrimson,
        onTertiary = Color.White,
        background = Color(0xFF06100D),
        onBackground = Color(0xFFECFDF5),
        surface = Color(0xFF0C1A15),
        onSurface = Color(0xFFECFDF5),
        surfaceVariant = Color(0xFF152922),
        onSurfaceVariant = Color(0xFF94B8AA),
        outline = Color(0xFF213F34),
        error = ApexError,
        onError = Color.White
    )

    ThemePreset.ROYAL_GOLD -> darkColorScheme(
        primary = Color(0xFFF59E0B),
        onPrimary = Color(0xFF241502),
        primaryContainer = Color(0xFF472D06),
        onPrimaryContainer = Color(0xFFFEF3C7),
        secondary = Color(0xFF38BDF8),
        onSecondary = Color(0xFF041C29),
        tertiary = ApexCrimson,
        onTertiary = Color.White,
        background = Color(0xFF0C0A07),
        onBackground = Color(0xFFFFFBEB),
        surface = Color(0xFF17130E),
        onSurface = Color(0xFFFFFBEB),
        surfaceVariant = Color(0xFF262017),
        onSurfaceVariant = Color(0xFFC7B89E),
        outline = Color(0xFF3E3424),
        error = ApexError,
        onError = Color.White
    )
}

fun semanticColorsFor(preset: ThemePreset): ApexSemanticColors = if (preset.isDark) {
    ApexSemanticColors(
        pdfAccent = ApexCrimson,
        success = ApexSuccess,
        warning = ApexWarning,
        elevatedSurface = colorSchemeFor(preset).surfaceVariant,
        subtleBorder = colorSchemeFor(preset).outline
    )
} else {
    ApexSemanticColors(
        pdfAccent = Color(0xFFE11D48),
        success = Color(0xFF16A34A),
        warning = Color(0xFFD97706),
        elevatedSurface = Color(0xFFF8FAFC),
        subtleBorder = Color(0xFFE2E8F0)
    )
}
