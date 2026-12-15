package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Orion Material 3 Expressive (M3E) four-mode brightness system + System auto mode.
 */
enum class AppThemeMode(val label: String, val shortLabel: String = label) {
    SYSTEM("System", "Auto"),
    LIGHT("Light", "Light"),
    DARK("Dark", "Dark"),
    DUSK("Dusk", "Dusk"),
    OLED("OLED", "OLED");

    val isDarkFamily: Boolean
        get() = this == DARK || this == DUSK || this == OLED

    companion object {
        fun fromStorageKey(key: String?): AppThemeMode = when (key?.uppercase()) {
            "SYSTEM" -> SYSTEM
            "LIGHT" -> LIGHT
            "DARK" -> DARK
            "DUSK" -> DUSK
            "OLED" -> OLED
            else -> DARK
        }
    }
}

/**
 * Curated Material 3 Expressive Theme Platters — each generates harmonious Light, Dark, Dusk,
 * and OLED color schemes with distinct primary/secondary/tertiary accent personalities.
 */
enum class AppThemePalette(
    val label: String,
    val subtitle: String,
    val previewPrimary: Color,
    val previewSecondary: Color,
    val previewTertiary: Color
) {
    KOLAM_STUDIO(
        label = "Kolam Studio",
        subtitle = "Warm charcoal, amber & emerald",
        previewPrimary = Color(0xFFE8A062),
        previewSecondary = Color(0xFF5A3620),
        previewTertiary = Color(0xFF22C55E)
    ),
    ORION_INDIGO(
        label = "Orion Indigo",
        subtitle = "Expressive electric indigo & lime",
        previewPrimary = Color(0xFF4C4ECD),
        previewSecondary = Color(0xFF7478F8),
        previewTertiary = Color(0xFF456900)
    ),
    TEMPLE_TERRACOTTA(
        label = "Terracotta",
        subtitle = "Courtyard clay & marigold",
        previewPrimary = Color(0xFFB34124),
        previewSecondary = Color(0xFFE07A5F),
        previewTertiary = Color(0xFF8A5E00)
    ),
    PEACOCK_TEAL(
        label = "Peacock",
        subtitle = "Sanctuary teal & royal cobalt",
        previewPrimary = Color(0xFF006874),
        previewSecondary = Color(0xFF3E8E9B),
        previewTertiary = Color(0xFF485E92)
    ),
    SAFFRON_GOLD(
        label = "Saffron",
        subtitle = "Haldi gold & warm vermilion",
        previewPrimary = Color(0xFF8C5A00),
        previewSecondary = Color(0xFFD6942A),
        previewTertiary = Color(0xFF9C4227)
    ),
    LOTUS_ROSE(
        label = "Lotus",
        subtitle = "Festival kumkum rose & plum",
        previewPrimary = Color(0xFF9C2C5E),
        previewSecondary = Color(0xFFD66A97),
        previewTertiary = Color(0xFF6B4E8E)
    ),
    EMERALD_GROVE(
        label = "Emerald",
        subtitle = "Fresh banana-leaf & ochre",
        previewPrimary = Color(0xFF136D4B),
        previewSecondary = Color(0xFF4DA37E),
        previewTertiary = Color(0xFF7B5800)
    ),
    ROYAL_AMETHYST(
        label = "Amethyst",
        subtitle = "Twilight violet & magenta",
        previewPrimary = Color(0xFF6B3EC4),
        previewSecondary = Color(0xFF9B74EB),
        previewTertiary = Color(0xFF973E6E)
    );

    companion object {
        fun fromStorageKey(key: String?): AppThemePalette =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: KOLAM_STUDIO
    }
}

@Immutable
data class OrionSemanticColors(
    val safe: Color = Color(0xFF22C55E),
    val caution: Color = Color(0xFFF5C451)
)

val LocalOrionSemanticColors = staticCompositionLocalOf { OrionSemanticColors() }

// Semantic status & studio accent colors (Google Stitch Kolam Studio)
val OrionSafe = Color(0xFF22C55E)
val OrionCaution = Color(0xFFF5C451)
val StatusSafe = OrionSafe
val StatusCaution = OrionCaution
val EmeraldAligned = OrionSafe
val EmeraldAlignedDark = Color(0xFF047857)
val RoseAccent = Color(0xFFE8A062)
val StageCharcoal = Color(0xFF141214)

// Kolam Studio (Google Stitch) Light Color Scheme — Warm Sand Courtyard
val KolamStudioLightColorScheme = lightColorScheme(
    primary = Color(0xFF9E551C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDCC2),
    onPrimaryContainer = Color(0xFF3D1D00),
    secondary = Color(0xFF755846),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDCC2),
    onSecondaryContainer = Color(0xFF2B170A),
    tertiary = Color(0xFF15803D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDCFCE7),
    onTertiaryContainer = Color(0xFF052E16),
    background = Color(0xFFFFF8F5),
    onBackground = Color(0xFF221A16),
    surface = Color(0xFFFFF8F5),
    onSurface = Color(0xFF221A16),
    surfaceVariant = Color(0xFFF3DFD3),
    onSurfaceVariant = Color(0xFF52443C),
    surfaceDim = Color(0xFFE7D7CE),
    surfaceBright = Color(0xFFFFF8F5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF1EB),
    surfaceContainer = Color(0xFFF7EAE3),
    surfaceContainerHigh = Color(0xFFF1E4DC),
    surfaceContainerHighest = Color(0xFFECDDD5),
    outline = Color(0xFF84746B),
    outlineVariant = Color(0xFFD7C3B8),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

// Kolam Studio (Google Stitch) Dark Color Scheme — Warm Studio Charcoal, Amber & Emerald
val KolamStudioDarkColorScheme = darkColorScheme(
    primary = Color(0xFFE8A062),
    onPrimary = Color(0xFF3D1D00),
    primaryContainer = Color(0xFF5A3620),
    onPrimaryContainer = Color(0xFFFFDCC2),
    secondary = Color(0xFFD7A98C),
    onSecondary = Color(0xFF3B2212),
    secondaryContainer = Color(0xFF5A3620),
    onSecondaryContainer = Color(0xFFFFDCC2),
    tertiary = Color(0xFF22C55E),
    onTertiary = Color(0xFF002E10),
    tertiaryContainer = Color(0xFF0F3D20),
    onTertiaryContainer = Color(0xFF86EFAC),
    background = Color(0xFF141214),
    onBackground = Color(0xFFF2ECEE),
    surface = Color(0xFF141214),
    onSurface = Color(0xFFF2ECEE),
    surfaceVariant = Color(0xFF302B2F),
    onSurfaceVariant = Color(0xFFC7BDBF),
    surfaceDim = Color(0xFF0F0D0F),
    surfaceBright = Color(0xFF3B3539),
    surfaceContainerLowest = Color(0xFF0F0D0F),
    surfaceContainerLow = Color(0xFF1E1B1E),
    surfaceContainer = Color(0xFF262225),
    surfaceContainerHigh = Color(0xFF302B2F),
    surfaceContainerHighest = Color(0xFF3B3539),
    outline = Color(0xFF8E8386),
    outlineVariant = Color(0xFF3A3337),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

// Orion Material 3 Expressive Light Color Scheme (Default Orion Indigo)
val OrionLightColorScheme = lightColorScheme(
    primary = Color(0xFF4C4ECD),
    onPrimary = Color(0xFFFBF7FF),
    primaryContainer = Color(0xFF7478F8),
    onPrimaryContainer = Color(0xFF000000),
    secondary = Color(0xFF5C5D78),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE1E0FF),
    onSecondaryContainer = Color(0xFF191A32),
    tertiary = Color(0xFF456900),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCFE82),
    onTertiaryContainer = Color(0xFF121F00),
    background = Color(0xFFFCF8FE),
    onBackground = Color(0xFF32323B),
    surface = Color(0xFFFCF8FE),
    onSurface = Color(0xFF32323B),
    surfaceVariant = Color(0xFFE4E1ED),
    onSurfaceVariant = Color(0xFF5F5E68),
    surfaceDim = Color(0xFFFCF8FE),
    surfaceBright = Color(0xFFFCF8FE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F2FB),
    surfaceContainer = Color(0xFFF0ECF6),
    surfaceContainerHigh = Color(0xFFEAE7F1),
    surfaceContainerHighest = Color(0xFFE4E1ED),
    outline = Color(0xFF7B7984),
    outlineVariant = Color(0xFFB3B0BC),
    error = Color(0xFFA8364B),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF97386),
    onErrorContainer = Color(0xFF3F0010)
)

// Orion Material 3 Expressive Dark Color Scheme (Default Orion Indigo)
val OrionDarkColorScheme = darkColorScheme(
    primary = Color(0xFFC0C1FF),
    onPrimary = Color(0xFF2A29AD),
    primaryContainer = Color(0xFF3F40C0),
    onPrimaryContainer = Color(0xFFE2E0FF),
    secondary = Color(0xFFC5C4E3),
    onSecondary = Color(0xFF2E2F47),
    secondaryContainer = Color(0xFF393953),
    onSecondaryContainer = Color(0xFFE1E0FF),
    tertiary = Color(0xFFF1FFD4),
    onTertiary = Color(0xFF223600),
    tertiaryContainer = Color(0xFFCAFB80),
    onTertiaryContainer = Color(0xFF142100),
    background = Color(0xFF0E0E12),
    onBackground = Color(0xFFE7E4F0),
    surface = Color(0xFF0E0E12),
    onSurface = Color(0xFFE7E4F0),
    surfaceVariant = Color(0xFF25252E),
    onSurfaceVariant = Color(0xFFACAAB5),
    surfaceDim = Color(0xFF0E0E12),
    surfaceBright = Color(0xFF2C2B34),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF131318),
    surfaceContainer = Color(0xFF191920),
    surfaceContainerHigh = Color(0xFF1F1F26),
    surfaceContainerHighest = Color(0xFF25252E),
    outline = Color(0xFF76747F),
    outlineVariant = Color(0xFF484750),
    error = Color(0xFFF97386),
    onError = Color(0xFF490012),
    errorContainer = Color(0xFF871C34),
    onErrorContainer = Color(0xFFFFD9DE)
)

// Orion Material 3 Expressive Dusk Color Scheme (lifted slate-indigo surface ramp over Dark)
val OrionDuskColorScheme = OrionDarkColorScheme.copy(
    background = Color(0xFF1E1E2E),
    surface = Color(0xFF1E1E2E),
    surfaceDim = Color(0xFF1E1E2E),
    surfaceContainerLowest = Color(0xFF161625),
    surfaceContainerLow = Color(0xFF242434),
    surfaceContainer = Color(0xFF2A2B3B),
    surfaceContainerHigh = Color(0xFF333344),
    surfaceContainerHighest = Color(0xFF3C3C4D),
    surfaceVariant = Color(0xFF3C3C4D),
    surfaceBright = Color(0xFF4A4A5B),
    onSurfaceVariant = Color(0xFFBAB9D5),
    outlineVariant = Color(0xFF4E4E66)
)

// Orion Material 3 Expressive OLED Color Scheme (true pitch black over Dark)
val OrionOledColorScheme = OrionDarkColorScheme.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0E0E12),
    surfaceContainer = Color(0xFF151519),
    surfaceContainerHigh = Color(0xFF1B1B20),
    surfaceContainerHighest = Color(0xFF242328),
    surfaceVariant = Color(0xFF242328),
    surfaceBright = Color(0xFF303035)
)

/**
 * Resolves a complete Material 3 Expressive [ColorScheme] for any [AppThemePalette]
 * and effective brightness mode ([AppThemeMode.LIGHT], [DARK], [DUSK], [OLED]).
 */
fun buildPaletteColorScheme(
    palette: AppThemePalette,
    effectiveMode: AppThemeMode
): ColorScheme {
    if (palette == AppThemePalette.KOLAM_STUDIO) {
        return when (effectiveMode) {
            AppThemeMode.LIGHT -> KolamStudioLightColorScheme
            AppThemeMode.DARK, AppThemeMode.SYSTEM -> KolamStudioDarkColorScheme
            AppThemeMode.DUSK -> applyDuskRamp(KolamStudioDarkColorScheme)
            AppThemeMode.OLED -> applyOledRamp(KolamStudioDarkColorScheme)
        }
    }
    if (palette == AppThemePalette.ORION_INDIGO) {
        return when (effectiveMode) {
            AppThemeMode.LIGHT -> OrionLightColorScheme
            AppThemeMode.DARK, AppThemeMode.SYSTEM -> OrionDarkColorScheme
            AppThemeMode.DUSK -> OrionDuskColorScheme
            AppThemeMode.OLED -> OrionOledColorScheme
        }
    }

    val lightScheme = when (palette) {
        AppThemePalette.KOLAM_STUDIO -> KolamStudioLightColorScheme
        AppThemePalette.ORION_INDIGO -> OrionLightColorScheme
        AppThemePalette.TEMPLE_TERRACOTTA -> lightColorScheme(
            primary = Color(0xFFB34124),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFDBD0),
            onPrimaryContainer = Color(0xFF3B0900),
            secondary = Color(0xFF77574D),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFFDBD0),
            onSecondaryContainer = Color(0xFF2C150E),
            tertiary = Color(0xFF8A5E00),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFFDFA0),
            onTertiaryContainer = Color(0xFF2A1800),
            background = Color(0xFFFFF8F6),
            onBackground = Color(0xFF231917),
            surface = Color(0xFFFFF8F6),
            onSurface = Color(0xFF231917),
            surfaceVariant = Color(0xFFF5DDD6),
            onSurfaceVariant = Color(0xFF53433F),
            surfaceDim = Color(0xFFE8D6D1),
            surfaceBright = Color(0xFFFFF8F6),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFFF1EC),
            surfaceContainer = Color(0xFFFCEAE4),
            surfaceContainerHigh = Color(0xFFF6E4DE),
            surfaceContainerHighest = Color(0xFFF0DED9),
            outline = Color(0xFF85736E),
            outlineVariant = Color(0xFFD8C2BC),
            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002)
        )
        AppThemePalette.PEACOCK_TEAL -> lightColorScheme(
            primary = Color(0xFF006874),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFF9EEFFD),
            onPrimaryContainer = Color(0xFF001F24),
            secondary = Color(0xFF4A6267),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFCDE7EC),
            onSecondaryContainer = Color(0xFF051F23),
            tertiary = Color(0xFF485E92),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFD9E2FF),
            onTertiaryContainer = Color(0xFF001944),
            background = Color(0xFFF5FAFB),
            onBackground = Color(0xFF171D1E),
            surface = Color(0xFFF5FAFB),
            onSurface = Color(0xFF171D1E),
            surfaceVariant = Color(0xFFDBE4E6),
            onSurfaceVariant = Color(0xFF3F484A),
            surfaceDim = Color(0xFFD5DBDC),
            surfaceBright = Color(0xFFF5FAFB),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFEFF5F6),
            surfaceContainer = Color(0xFFE9EFF0),
            surfaceContainerHigh = Color(0xFFE3E9EA),
            surfaceContainerHighest = Color(0xFFDEE3E5),
            outline = Color(0xFF6F797B),
            outlineVariant = Color(0xFFBFC8CA),
            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002)
        )
        AppThemePalette.SAFFRON_GOLD -> lightColorScheme(
            primary = Color(0xFF8C5A00),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFDEAA),
            onPrimaryContainer = Color(0xFF2C1900),
            secondary = Color(0xFF715B41),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFCDDBC),
            onSecondaryContainer = Color(0xFF281805),
            tertiary = Color(0xFF9C4227),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFFDBD0),
            onTertiaryContainer = Color(0xFF390B00),
            background = Color(0xFFFFF8F2),
            onBackground = Color(0xFF211B13),
            surface = Color(0xFFFFF8F2),
            onSurface = Color(0xFF211B13),
            surfaceVariant = Color(0xFFF0E0CE),
            onSurfaceVariant = Color(0xFF504538),
            surfaceDim = Color(0xFFE6D8C9),
            surfaceBright = Color(0xFFFFF8F2),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFFF2E4),
            surfaceContainer = Color(0xFFF9ECDD),
            surfaceContainerHigh = Color(0xFFF3E6D7),
            surfaceContainerHighest = Color(0xFFEDE0D1),
            outline = Color(0xFF827566),
            outlineVariant = Color(0xFFD4C4B3),
            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002)
        )
        AppThemePalette.LOTUS_ROSE -> lightColorScheme(
            primary = Color(0xFF9C2C5E),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFFFD9E3),
            onPrimaryContainer = Color(0xFF3D001F),
            secondary = Color(0xFF74565F),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFFFD9E3),
            onSecondaryContainer = Color(0xFF2B151C),
            tertiary = Color(0xFF6B4E8E),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFEDDCFF),
            onTertiaryContainer = Color(0xFF250946),
            background = Color(0xFFFFF8F8),
            onBackground = Color(0xFF22191C),
            surface = Color(0xFFFFF8F8),
            onSurface = Color(0xFF22191C),
            surfaceVariant = Color(0xFFF2DDE2),
            onSurfaceVariant = Color(0xFF514347),
            surfaceDim = Color(0xFFE7D6DA),
            surfaceBright = Color(0xFFFFF8F8),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFFFF0F3),
            surfaceContainer = Color(0xFFFAEAEF),
            surfaceContainerHigh = Color(0xFFF4E4E9),
            surfaceContainerHighest = Color(0xFFEFDFE4),
            outline = Color(0xFF837377),
            outlineVariant = Color(0xFFD5C2C6),
            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002)
        )
        AppThemePalette.EMERALD_GROVE -> lightColorScheme(
            primary = Color(0xFF136D4B),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFA4F4CB),
            onPrimaryContainer = Color(0xFF002114),
            secondary = Color(0xFF4D6357),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFCFE9D9),
            onSecondaryContainer = Color(0xFF0A1F16),
            tertiary = Color(0xFF7B5800),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFFDEA0),
            onTertiaryContainer = Color(0xFF261900),
            background = Color(0xFFF5FBF6),
            onBackground = Color(0xFF171D19),
            surface = Color(0xFFF5FBF6),
            onSurface = Color(0xFF171D19),
            surfaceVariant = Color(0xFFDBE5DD),
            onSurfaceVariant = Color(0xFF404943),
            surfaceDim = Color(0xFFD6DCD7),
            surfaceBright = Color(0xFFF5FBF6),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFEFF5F0),
            surfaceContainer = Color(0xFFEAEFEA),
            surfaceContainerHigh = Color(0xFFE4EAE5),
            surfaceContainerHighest = Color(0xFFDEE4DF),
            outline = Color(0xFF707973),
            outlineVariant = Color(0xFFBFC9C1),
            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002)
        )
        AppThemePalette.ROYAL_AMETHYST -> lightColorScheme(
            primary = Color(0xFF6B3EC4),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFE9DDFF),
            onPrimaryContainer = Color(0xFF22005D),
            secondary = Color(0xFF625B71),
            onSecondary = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFE8DEF8),
            onSecondaryContainer = Color(0xFF1E192B),
            tertiary = Color(0xFF973E6E),
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = Color(0xFFFFD8E7),
            onTertiaryContainer = Color(0xFF3D0024),
            background = Color(0xFFFEF7FF),
            onBackground = Color(0xFF1D1B20),
            surface = Color(0xFFFEF7FF),
            onSurface = Color(0xFF1D1B20),
            surfaceVariant = Color(0xFFE7E0EC),
            onSurfaceVariant = Color(0xFF49454E),
            surfaceDim = Color(0xFFDED8E1),
            surfaceBright = Color(0xFFFEF7FF),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF7F2FA),
            surfaceContainer = Color(0xFFF3EDF7),
            surfaceContainerHigh = Color(0xFFECE6F0),
            surfaceContainerHighest = Color(0xFFE6E0E9),
            outline = Color(0xFF7A757F),
            outlineVariant = Color(0xFFCAC4CF),
            error = Color(0xFFBA1A1A),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002)
        )
    }

    if (effectiveMode == AppThemeMode.LIGHT) return lightScheme

    val darkBase = when (palette) {
        AppThemePalette.KOLAM_STUDIO -> KolamStudioDarkColorScheme
        AppThemePalette.ORION_INDIGO -> OrionDarkColorScheme
        AppThemePalette.TEMPLE_TERRACOTTA -> darkColorScheme(
            primary = Color(0xFFFFB59D),
            onPrimary = Color(0xFF601400),
            primaryContainer = Color(0xFF8A2B12),
            onPrimaryContainer = Color(0xFFFFDBD0),
            secondary = Color(0xFFE7BDB1),
            onSecondary = Color(0xFF442A22),
            secondaryContainer = Color(0xFF5D4037),
            onSecondaryContainer = Color(0xFFFFDBD0),
            tertiary = Color(0xFFFFC156),
            onTertiary = Color(0xFF492F00),
            tertiaryContainer = Color(0xFF694500),
            onTertiaryContainer = Color(0xFFFFDFA0),
            background = Color(0xFF14100F),
            onBackground = Color(0xFFF0DFDA),
            surface = Color(0xFF14100F),
            onSurface = Color(0xFFF0DFDA),
            surfaceVariant = Color(0xFF2D2422),
            onSurfaceVariant = Color(0xFFD8C2BC),
            surfaceDim = Color(0xFF14100F),
            surfaceBright = Color(0xFF392F2D),
            surfaceContainerLowest = Color(0xFF0A0706),
            surfaceContainerLow = Color(0xFF1C1615),
            surfaceContainer = Color(0xFF221C1A),
            surfaceContainerHigh = Color(0xFF2B2422),
            surfaceContainerHighest = Color(0xFF342C29),
            outline = Color(0xFFA08C87),
            outlineVariant = Color(0xFF53433F),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6)
        )
        AppThemePalette.PEACOCK_TEAL -> darkColorScheme(
            primary = Color(0xFF82D3E0),
            onPrimary = Color(0xFF00363D),
            primaryContainer = Color(0xFF004F58),
            onPrimaryContainer = Color(0xFF9EEFFD),
            secondary = Color(0xFFB1CBD0),
            onSecondary = Color(0xFF1C3438),
            secondaryContainer = Color(0xFF334B4F),
            onSecondaryContainer = Color(0xFFCDE7EC),
            tertiary = Color(0xFFB0C6FF),
            onTertiary = Color(0xFF152E60),
            tertiaryContainer = Color(0xFF2F4578),
            onTertiaryContainer = Color(0xFFD9E2FF),
            background = Color(0xFF0D1314),
            onBackground = Color(0xFFDEE3E5),
            surface = Color(0xFF0D1314),
            onSurface = Color(0xFFDEE3E5),
            surfaceVariant = Color(0xFF222A2C),
            onSurfaceVariant = Color(0xFFBFC8CA),
            surfaceDim = Color(0xFF0D1314),
            surfaceBright = Color(0xFF2E3638),
            surfaceContainerLowest = Color(0xFF070C0D),
            surfaceContainerLow = Color(0xFF141B1C),
            surfaceContainer = Color(0xFF192123),
            surfaceContainerHigh = Color(0xFF222B2D),
            surfaceContainerHighest = Color(0xFF2B3437),
            outline = Color(0xFF899294),
            outlineVariant = Color(0xFF3F484A),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6)
        )
        AppThemePalette.SAFFRON_GOLD -> darkColorScheme(
            primary = Color(0xFFFFBC58),
            onPrimary = Color(0xFF4A2E00),
            primaryContainer = Color(0xFF6B4300),
            onPrimaryContainer = Color(0xFFFFDEAA),
            secondary = Color(0xFFDFC1A2),
            onSecondary = Color(0xFF402D17),
            secondaryContainer = Color(0xFF58432C),
            onSecondaryContainer = Color(0xFFFCDDBC),
            tertiary = Color(0xFFFFB59D),
            onTertiary = Color(0xFF5E1600),
            tertiaryContainer = Color(0xFF7D2C13),
            onTertiaryContainer = Color(0xFFFFDBD0),
            background = Color(0xFF14110C),
            onBackground = Color(0xFFEDE0D1),
            surface = Color(0xFF14110C),
            onSurface = Color(0xFFEDE0D1),
            surfaceVariant = Color(0xFF2C251D),
            onSurfaceVariant = Color(0xFFD4C4B3),
            surfaceDim = Color(0xFF14110C),
            surfaceBright = Color(0xFF383026),
            surfaceContainerLowest = Color(0xFF0A0805),
            surfaceContainerLow = Color(0xFF1C1711),
            surfaceContainer = Color(0xFF221D16),
            surfaceContainerHigh = Color(0xFF2B251E),
            surfaceContainerHighest = Color(0xFF352E25),
            outline = Color(0xFF9C8F7F),
            outlineVariant = Color(0xFF504538),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6)
        )
        AppThemePalette.LOTUS_ROSE -> darkColorScheme(
            primary = Color(0xFFFFB0C9),
            onPrimary = Color(0xFF610034),
            primaryContainer = Color(0xFF7E1147),
            onPrimaryContainer = Color(0xFFFFD9E3),
            secondary = Color(0xFFE3BDC7),
            onSecondary = Color(0xFF422931),
            secondaryContainer = Color(0xFF5A3F47),
            onSecondaryContainer = Color(0xFFFFD9E3),
            tertiary = Color(0xFFD7BAFF),
            onTertiary = Color(0xFF3B1F5D),
            tertiaryContainer = Color(0xFF533675),
            onTertiaryContainer = Color(0xFFEDDCFF),
            background = Color(0xFF140F11),
            onBackground = Color(0xFFEFDFE4),
            surface = Color(0xFF140F11),
            onSurface = Color(0xFFEFDFE4),
            surfaceVariant = Color(0xFF2C2226),
            onSurfaceVariant = Color(0xFFD5C2C6),
            surfaceDim = Color(0xFF140F11),
            surfaceBright = Color(0xFF382D31),
            surfaceContainerLowest = Color(0xFF0A0708),
            surfaceContainerLow = Color(0xFF1C1518),
            surfaceContainer = Color(0xFF221B1E),
            surfaceContainerHigh = Color(0xFF2B2326),
            surfaceContainerHighest = Color(0xFF352C2F),
            outline = Color(0xFF9E8C90),
            outlineVariant = Color(0xFF514347),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6)
        )
        AppThemePalette.EMERALD_GROVE -> darkColorScheme(
            primary = Color(0xFF88D7B0),
            onPrimary = Color(0xFF003824),
            primaryContainer = Color(0xFF005236),
            onPrimaryContainer = Color(0xFFA4F4CB),
            secondary = Color(0xFFB3CCBE),
            onSecondary = Color(0xFF1F352A),
            secondaryContainer = Color(0xFF354B40),
            onSecondaryContainer = Color(0xFFCFE9D9),
            tertiary = Color(0xFFF3C051),
            onTertiary = Color(0xFF412D00),
            tertiaryContainer = Color(0xFF5D4200),
            onTertiaryContainer = Color(0xFFFFDEA0),
            background = Color(0xFF0E1410),
            onBackground = Color(0xFFDEE4DF),
            surface = Color(0xFF0E1410),
            onSurface = Color(0xFFDEE4DF),
            surfaceVariant = Color(0xFF222B25),
            onSurfaceVariant = Color(0xFFBFC9C1),
            surfaceDim = Color(0xFF0E1410),
            surfaceBright = Color(0xFF2E3831),
            surfaceContainerLowest = Color(0xFF070C09),
            surfaceContainerLow = Color(0xFF141C17),
            surfaceContainer = Color(0xFF1A221D),
            surfaceContainerHigh = Color(0xFF232C26),
            surfaceContainerHighest = Color(0xFF2C3630),
            outline = Color(0xFF89938C),
            outlineVariant = Color(0xFF404943),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6)
        )
        AppThemePalette.ROYAL_AMETHYST -> darkColorScheme(
            primary = Color(0xFFD0BCFF),
            onPrimary = Color(0xFF380982),
            primaryContainer = Color(0xFF5223A8),
            onPrimaryContainer = Color(0xFFE9DDFF),
            secondary = Color(0xFFCCC2DC),
            onSecondary = Color(0xFF332D41),
            secondaryContainer = Color(0xFF4A4458),
            onSecondaryContainer = Color(0xFFE8DEF8),
            tertiary = Color(0xFFFFB0D0),
            onTertiary = Color(0xFF5D0D3B),
            tertiaryContainer = Color(0xFF7B2555),
            onTertiaryContainer = Color(0xFFFFD8E7),
            background = Color(0xFF110F16),
            onBackground = Color(0xFFE6E0E9),
            surface = Color(0xFF110F16),
            onSurface = Color(0xFFE6E0E9),
            surfaceVariant = Color(0xFF282431),
            onSurfaceVariant = Color(0xFFCAC4CF),
            surfaceDim = Color(0xFF110F16),
            surfaceBright = Color(0xFF34303E),
            surfaceContainerLowest = Color(0xFF09070D),
            surfaceContainerLow = Color(0xFF191620),
            surfaceContainer = Color(0xFF1F1B27),
            surfaceContainerHigh = Color(0xFF282432),
            surfaceContainerHighest = Color(0xFF322D3C),
            outline = Color(0xFF938F99),
            outlineVariant = Color(0xFF49454E),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6)
        )
    }

    return when (effectiveMode) {
        AppThemeMode.DUSK -> applyDuskRamp(darkBase)
        AppThemeMode.OLED -> applyOledRamp(darkBase)
        else -> darkBase
    }
}

fun applyDuskRamp(base: ColorScheme): ColorScheme = base.copy(
    background = lerp(base.background, base.onSurface, 0.07f),
    surface = lerp(base.surface, base.onSurface, 0.07f),
    surfaceDim = lerp(base.surfaceDim, base.onSurface, 0.07f),
    surfaceContainerLow = lerp(base.surfaceContainerLow, base.onSurface, 0.08f),
    surfaceContainer = lerp(base.surfaceContainer, base.onSurface, 0.08f),
    surfaceContainerHigh = lerp(base.surfaceContainerHigh, base.onSurface, 0.09f),
    surfaceContainerHighest = lerp(base.surfaceContainerHighest, base.onSurface, 0.10f),
    surfaceVariant = lerp(base.surfaceVariant, base.onSurface, 0.10f)
)

fun applyOledRamp(base: ColorScheme): ColorScheme = base.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black
)

// Backwards-compatible aliases
val KolamLightColorScheme = KolamStudioLightColorScheme
val KolamDarkColorScheme = KolamStudioDarkColorScheme

fun parseHexColor(hex: String, fallback: Color = Color(0xFFF8FAFC)): Color {
    val clean = hex.trim().removePrefix("#")
    val parsed = when (clean.length) {
        6 -> clean.toLongOrNull(16)?.or(0xFF000000L)
        8 -> clean.toLongOrNull(16)
        else -> null
    }
    return if (parsed != null) Color(parsed) else fallback
}

/**
 * Returns true if the given surface color has light luminance (> 0.5).
 */
fun isLightSurfaceColor(surface: Color): Boolean = surface.luminance() > 0.5f

/**
 * Computes a high-contrast drawing color directly opposite to the active theme surface luminance.
 * Light surfaces receive deep ink; dark surfaces receive bright crisp chalk.
 */
fun resolveOppositeStrokeColor(surface: Color): Color {
    return if (isLightSurfaceColor(surface)) Color(0xFF14151F) else Color(0xFFF8FAFC)
}

/**
 * Computes a high-contrast Pulli dot color directly opposite to the active theme surface luminance.
 */
fun resolveOppositeDotColor(surface: Color): Color {
    return if (isLightSurfaceColor(surface)) Color(0xFF374151) else Color(0xFFE2E8F0)
}
