package com.example.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

/**
 * User-created custom Material 3 Expressive UI theme definition.
 * Generates harmonious Light, Dark, Dusk, and OLED color schemes from
 * user-selected Primary, Secondary, and Tertiary seed colors plus surface tint strength.
 */
@Immutable
data class CustomUiTheme(
    val id: String = "custom_${UUID.randomUUID().toString().take(8)}",
    val name: String = "My Theme",
    val primaryHex: String = "#4C4ECD",
    val secondaryHex: String = "#7478F8",
    val tertiaryHex: String = "#00897B",
    val surfaceTintStrength: Float = 0.08f,
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val primaryColor: Color
        get() = parseHexColor(primaryHex, Color(0xFF4C4ECD))

    val secondaryColor: Color
        get() = parseHexColor(secondaryHex, Color(0xFF7478F8))

    val tertiaryColor: Color
        get() = parseHexColor(tertiaryHex, Color(0xFF00897B))

    val cleanName: String
        get() = name.replace('\n', ' ').trim().take(MAX_NAME_LENGTH).ifBlank { "Custom Theme" }

    companion object {
        const val MAX_NAME_LENGTH = 24
        const val MAX_SAVED_THEMES = 24

        /**
         * Derives harmonious Secondary (analogous +28°) and Tertiary (split-complementary +150°)
         * hex accents from a chosen primary seed color.
         */
        fun harmonizeFromPrimary(primaryHex: String): Pair<String, String> {
            val primary = parseHexColor(primaryHex, Color(0xFF4C4ECD))
            val hsv = FloatArray(3)
            AndroidColor.colorToHSV(primary.toArgb(), hsv)
            val baseH = hsv[0]
            val baseS = hsv[1].coerceIn(0.28f, 0.88f)
            val baseV = hsv[2].coerceIn(0.45f, 0.88f)

            val secHsv = floatArrayOf((baseH + 30f) % 360f, (baseS * 0.72f).coerceIn(0.22f, 0.75f), (baseV * 0.96f).coerceIn(0.42f, 0.86f))
            val terHsv = floatArrayOf((baseH + 150f) % 360f, (baseS * 0.85f).coerceIn(0.30f, 0.82f), (baseV * 0.92f).coerceIn(0.42f, 0.84f))

            val secColor = Color(AndroidColor.HSVToColor(secHsv))
            val terColor = Color(AndroidColor.HSVToColor(terHsv))
            return colorToHexRgb(secColor) to colorToHexRgb(terColor)
        }

        fun normalizeHex(raw: String, fallback: String = "#4C4ECD"): String {
            val clean = raw.trim().removePrefix("#").uppercase(Locale.US)
            return when {
                clean.length == 6 && clean.all { it in '0'..'9' || it in 'A'..'F' } -> "#$clean"
                clean.length == 8 && clean.all { it in '0'..'9' || it in 'A'..'F' } -> "#${clean.takeLast(6)}"
                else -> fallback
            }
        }

        fun colorToHexRgb(color: Color): String {
            val rgb = color.toArgb() and 0xFFFFFF
            return String.format(Locale.US, "#%06X", rgb)
        }
    }
}

object CustomUiThemeCodec {
    fun encodeList(themes: List<CustomUiTheme>): String {
        val arr = JSONArray()
        themes.take(CustomUiTheme.MAX_SAVED_THEMES).forEach { theme ->
            arr.put(encodeOne(theme))
        }
        return arr.toString()
    }

    fun decodeList(raw: String?): List<CustomUiTheme> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    decodeOne(obj)?.let { add(it) }
                }
            }.distinctBy { it.id }.take(CustomUiTheme.MAX_SAVED_THEMES)
        }.getOrDefault(emptyList())
    }

    fun encodeOne(theme: CustomUiTheme): JSONObject = JSONObject().apply {
        put("id", theme.id.take(48))
        put("name", theme.cleanName)
        put("primaryHex", CustomUiTheme.normalizeHex(theme.primaryHex, "#4C4ECD"))
        put("secondaryHex", CustomUiTheme.normalizeHex(theme.secondaryHex, "#7478F8"))
        put("tertiaryHex", CustomUiTheme.normalizeHex(theme.tertiaryHex, "#00897B"))
        put("surfaceTintStrength", theme.surfaceTintStrength.coerceIn(0f, 0.22f).toDouble())
        put("createdAtMs", theme.createdAtMs)
    }

    fun decodeOne(obj: JSONObject?): CustomUiTheme? {
        if (obj == null) return null
        val id = obj.optString("id").trim().take(48)
        if (id.isBlank()) return null
        return CustomUiTheme(
            id = id,
            name = obj.optString("name", "Custom Theme").trim().take(CustomUiTheme.MAX_NAME_LENGTH).ifBlank { "Custom Theme" },
            primaryHex = CustomUiTheme.normalizeHex(obj.optString("primaryHex", "#4C4ECD"), "#4C4ECD"),
            secondaryHex = CustomUiTheme.normalizeHex(obj.optString("secondaryHex", "#7478F8"), "#7478F8"),
            tertiaryHex = CustomUiTheme.normalizeHex(obj.optString("tertiaryHex", "#00897B"), "#00897B"),
            surfaceTintStrength = obj.optDouble("surfaceTintStrength", 0.08).toFloat().coerceIn(0f, 0.22f),
            createdAtMs = obj.optLong("createdAtMs", 0L)
        )
    }
}

/**
 * Generates a complete, high-contrast Material 3 Expressive [ColorScheme]
 * for any user-created [CustomUiTheme] across Light, Dark, Dusk, and OLED modes.
 */
fun buildCustomColorScheme(
    customTheme: CustomUiTheme,
    effectiveMode: AppThemeMode
): ColorScheme {
    val pSeed = customTheme.primaryColor
    val sSeed = customTheme.secondaryColor
    val tSeed = customTheme.tertiaryColor
    val tint = customTheme.surfaceTintStrength.coerceIn(0f, 0.22f)

    if (effectiveMode == AppThemeMode.LIGHT) {
        val primary = ensureLightAccentContrast(pSeed)
        val onPrimary = contrastingOnColor(primary)
        val primaryContainer = lerp(Color.White, pSeed, 0.24f)
        val onPrimaryContainer = lerp(Color(0xFF0E0E14), pSeed, 0.28f)

        val secondary = ensureLightAccentContrast(lerp(sSeed, Color(0xFF4B4D5C), 0.16f))
        val onSecondary = contrastingOnColor(secondary)
        val secondaryContainer = lerp(Color.White, sSeed, 0.22f)
        val onSecondaryContainer = lerp(Color(0xFF101218), sSeed, 0.25f)

        val tertiary = ensureLightAccentContrast(tSeed)
        val onTertiary = contrastingOnColor(tertiary)
        val tertiaryContainer = lerp(Color.White, tSeed, 0.26f)
        val onTertiaryContainer = lerp(Color(0xFF101315), tSeed, 0.26f)

        val bg = lerp(Color(0xFFFCFBFD), pSeed, tint * 0.22f)
        val surfaceLow = lerp(Color(0xFFF6F5FA), pSeed, tint * 0.35f)
        val surfaceMid = lerp(Color(0xFFF0EFF5), pSeed, tint * 0.44f)
        val surfaceHigh = lerp(Color(0xFFEAE8F0), pSeed, tint * 0.52f)
        val surfaceHighest = lerp(Color(0xFFE3E1EA), pSeed, tint * 0.58f)
        val surfaceDim = lerp(Color(0xFFDCD9E3), pSeed, tint * 0.45f)
        val onSurface = lerp(Color(0xFF1A1B22), pSeed, tint * 0.18f)
        val onSurfaceVariant = lerp(Color(0xFF494A56), pSeed, tint * 0.22f)
        val outline = lerp(Color(0xFF797987), pSeed, tint * 0.26f)
        val outlineVariant = lerp(Color(0xFFC6C5D2), pSeed, tint * 0.34f)

        return lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = bg,
            onBackground = onSurface,
            surface = bg,
            onSurface = onSurface,
            surfaceVariant = surfaceHighest,
            onSurfaceVariant = onSurfaceVariant,
            surfaceDim = surfaceDim,
            surfaceBright = bg,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = surfaceLow,
            surfaceContainer = surfaceMid,
            surfaceContainerHigh = surfaceHigh,
            surfaceContainerHighest = surfaceHighest,
            outline = outline,
            outlineVariant = outlineVariant,
            error = Color(0xFFBA1A1A),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002)
        )
    }

    // Dark family base (DARK, DUSK, OLED)
    val darkPrimary = ensureDarkAccentContrast(pSeed)
    val darkOnPrimary = contrastingOnColor(darkPrimary, preferDark = lerp(Color(0xFF0A0A10), pSeed, 0.24f))
    val darkPrimaryContainer = lerp(Color(0xFF14141C), pSeed, 0.52f)
    val darkOnPrimaryContainer = lerp(Color.White, pSeed, 0.16f)

    val darkSecondary = ensureDarkAccentContrast(lerp(sSeed, Color(0xFFC6C7D8), 0.15f))
    val darkOnSecondary = contrastingOnColor(darkSecondary, preferDark = lerp(Color(0xFF0E1016), sSeed, 0.22f))
    val darkSecondaryContainer = lerp(Color(0xFF181922), sSeed, 0.42f)
    val darkOnSecondaryContainer = lerp(Color.White, sSeed, 0.18f)

    val darkTertiary = ensureDarkAccentContrast(tSeed)
    val darkOnTertiary = contrastingOnColor(darkTertiary, preferDark = lerp(Color(0xFF0A1012), tSeed, 0.24f))
    val darkTertiaryContainer = lerp(Color(0xFF14191D), tSeed, 0.46f)
    val darkOnTertiaryContainer = lerp(Color.White, tSeed, 0.18f)

    val darkBg = lerp(Color(0xFF0F1015), pSeed, tint * 0.36f)
    val darkLowest = lerp(Color(0xFF08080B), pSeed, tint * 0.24f)
    val darkLow = lerp(Color(0xFF15161D), pSeed, tint * 0.44f)
    val darkMid = lerp(Color(0xFF1B1C25), pSeed, tint * 0.50f)
    val darkHigh = lerp(Color(0xFF23242F), pSeed, tint * 0.56f)
    val darkHighest = lerp(Color(0xFF2C2D3A), pSeed, tint * 0.62f)
    val darkBright = lerp(Color(0xFF363746), pSeed, tint * 0.58f)
    val darkOnSurface = lerp(Color(0xFFE9E8F2), pSeed, tint * 0.16f)
    val darkOnSurfaceVariant = lerp(Color(0xFFB8B6C8), pSeed, tint * 0.22f)
    val darkOutline = lerp(Color(0xFF888698), pSeed, tint * 0.28f)
    val darkOutlineVariant = lerp(Color(0xFF474656), pSeed, tint * 0.36f)

    val darkBase = darkColorScheme(
        primary = darkPrimary,
        onPrimary = darkOnPrimary,
        primaryContainer = darkPrimaryContainer,
        onPrimaryContainer = darkOnPrimaryContainer,
        secondary = darkSecondary,
        onSecondary = darkOnSecondary,
        secondaryContainer = darkSecondaryContainer,
        onSecondaryContainer = darkOnSecondaryContainer,
        tertiary = darkTertiary,
        onTertiary = darkOnTertiary,
        tertiaryContainer = darkTertiaryContainer,
        onTertiaryContainer = darkOnTertiaryContainer,
        background = darkBg,
        onBackground = darkOnSurface,
        surface = darkBg,
        onSurface = darkOnSurface,
        surfaceVariant = darkHighest,
        onSurfaceVariant = darkOnSurfaceVariant,
        surfaceDim = darkBg,
        surfaceBright = darkBright,
        surfaceContainerLowest = darkLowest,
        surfaceContainerLow = darkLow,
        surfaceContainer = darkMid,
        surfaceContainerHigh = darkHigh,
        surfaceContainerHighest = darkHighest,
        outline = darkOutline,
        outlineVariant = darkOutlineVariant,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6)
    )

    return when (effectiveMode) {
        AppThemeMode.DUSK -> applyDuskRamp(darkBase)
        AppThemeMode.OLED -> applyOledRamp(darkBase)
        else -> darkBase
    }
}

private fun ensureLightAccentContrast(seed: Color): Color {
    val lum = seed.luminance()
    return when {
        lum > 0.42f -> lerp(seed, Color(0xFF141418), ((lum - 0.36f) * 0.95f).coerceIn(0.18f, 0.58f))
        else -> seed
    }
}

private fun ensureDarkAccentContrast(seed: Color): Color {
    val lum = seed.luminance()
    return when {
        lum < 0.34f -> lerp(seed, Color.White, ((0.44f - lum) * 1.15f).coerceIn(0.28f, 0.62f))
        else -> lerp(seed, Color.White, 0.20f)
    }
}

private fun contrastingOnColor(
    bg: Color,
    preferDark: Color = Color(0xFF121218)
): Color = if (bg.luminance() > 0.44f) preferDark else Color.White
