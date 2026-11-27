package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalIsDarkTheme = compositionLocalOf { false }
val LocalThemeMode = compositionLocalOf { AppThemeMode.SYSTEM }
val LocalThemePalette = compositionLocalOf { AppThemePalette.ORION_INDIGO }
val LocalActiveCustomTheme = compositionLocalOf<CustomUiTheme?> { null }
val LocalSmoothMotionEnabled = compositionLocalOf { true }
val LocalTransparentTheme = compositionLocalOf { false }

@Immutable
data class SemanticStatusColors(
    val safe: Color = OrionSafe,
    val caution: Color = OrionCaution
)

val LocalSemanticStatusColors = staticCompositionLocalOf { SemanticStatusColors() }

/**
 * InstantMotion fallback MotionScheme returning snap() for all 6 motion tokens
 * when reduced / instant motion is enabled.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private object InstantMotion : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = snap()
}

val KolamShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun glassPanelColor(transparentTheme: Boolean, solidAlpha: Float = 0.96f): Color {
    val cs = MaterialTheme.colorScheme
    return if (transparentTheme) {
        cs.surfaceContainerLow.copy(alpha = 0.78f)
    } else {
        cs.surfaceContainerLow.copy(alpha = solidAlpha)
    }
}

@Composable
fun glassChipColor(transparentTheme: Boolean): Color {
    val cs = MaterialTheme.colorScheme
    return if (transparentTheme) {
        cs.surfaceContainerHigh.copy(alpha = 0.72f)
    } else {
        cs.surfaceContainerHigh
    }
}

@Composable
fun glassBorderColor(transparentTheme: Boolean): Color {
    val cs = MaterialTheme.colorScheme
    return if (transparentTheme) {
        cs.outlineVariant.copy(alpha = 0.65f)
    } else {
        cs.outlineVariant.copy(alpha = 0.75f)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KolamStudioTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    themePalette: AppThemePalette = AppThemePalette.ORION_INDIGO,
    activeCustomTheme: CustomUiTheme? = null,
    materialYouEnabled: Boolean = true,
    transparentThemeEnabled: Boolean = false,
    smoothMotionEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveMode = when (themeMode) {
        AppThemeMode.SYSTEM -> if (systemDark) AppThemeMode.DARK else AppThemeMode.LIGHT
        else -> themeMode
    }
    val useDarkTheme = effectiveMode != AppThemeMode.LIGHT

    val context = LocalContext.current
    val colorScheme: ColorScheme = when {
        activeCustomTheme != null -> buildCustomColorScheme(
            customTheme = activeCustomTheme,
            effectiveMode = effectiveMode
        )
        materialYouEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            when (effectiveMode) {
                AppThemeMode.LIGHT -> dynamicLightColorScheme(context)
                AppThemeMode.DARK, AppThemeMode.SYSTEM -> dynamicDarkColorScheme(context)
                AppThemeMode.DUSK -> applyDuskRamp(dynamicDarkColorScheme(context))
                AppThemeMode.OLED -> applyOledRamp(dynamicDarkColorScheme(context))
            }
        }
        else -> buildPaletteColorScheme(palette = themePalette, effectiveMode = effectiveMode)
    }

    val motionScheme: MotionScheme = if (smoothMotionEnabled) {
        MotionScheme.expressive()
    } else {
        InstantMotion
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
        }
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides useDarkTheme,
        LocalThemeMode provides effectiveMode,
        LocalThemePalette provides themePalette,
        LocalActiveCustomTheme provides activeCustomTheme,
        LocalSmoothMotionEnabled provides smoothMotionEnabled,
        LocalTransparentTheme provides transparentThemeEnabled,
        LocalOrionSemanticColors provides OrionSemanticColors(),
        LocalSemanticStatusColors provides SemanticStatusColors()
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            typography = Typography,
            shapes = KolamShapes,
            content = content
        )
    }
}
