package com.example.ui.theme

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Orion Material 3 Expressive physics spring motion helpers pulling exclusively from MaterialTheme.motionScheme.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object M3Motion {

    @Composable
    fun <T> fastSpatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastSpatialSpec()

    @Composable
    fun <T> defaultSpatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultSpatialSpec()

    @Composable
    fun <T> slowSpatial(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.slowSpatialSpec()

    @Composable
    fun <T> defaultEffects(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.defaultEffectsSpec()

    @Composable
    fun <T> fastEffects(): FiniteAnimationSpec<T> = MaterialTheme.motionScheme.fastEffectsSpec()

    fun screenEnter(motionScheme: MotionScheme): EnterTransition {
        return fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) +
            scaleIn(initialScale = 0.98f, animationSpec = motionScheme.defaultEffectsSpec())
    }

    fun screenExit(motionScheme: MotionScheme): ExitTransition {
        return fadeOut(animationSpec = motionScheme.fastEffectsSpec())
    }

    fun panelEnter(
        motionScheme: MotionScheme,
        expandFrom: Alignment.Vertical = Alignment.Bottom
    ): EnterTransition {
        return fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) +
            expandVertically(
                expandFrom = expandFrom,
                animationSpec = motionScheme.defaultSpatialSpec()
            )
    }

    fun panelExit(
        motionScheme: MotionScheme,
        shrinkTowards: Alignment.Vertical = Alignment.Bottom
    ): ExitTransition {
        return fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
            shrinkVertically(
                shrinkTowards = shrinkTowards,
                animationSpec = motionScheme.fastSpatialSpec()
            )
    }

    fun expressiveScreenTransform(motionScheme: MotionScheme): ContentTransform {
        return (fadeIn(motionScheme.defaultEffectsSpec()) +
            scaleIn(motionScheme.defaultEffectsSpec(), initialScale = 0.98f)) togetherWith
            fadeOut(motionScheme.fastEffectsSpec())
    }

    fun tabContentTransform(
        motionScheme: MotionScheme
    ): AnimatedContentTransitionScope<Int>.() -> ContentTransform = {
        expressiveScreenTransform(motionScheme)
    }

    // Backwards-compatible helper overload using expressive scheme defaults
    fun standardScreenTransform(smooth: Boolean = true): ContentTransform {
        val scheme = MotionScheme.expressive()
        return if (!smooth) {
            EnterTransition.None togetherWith ExitTransition.None
        } else {
            expressiveScreenTransform(scheme)
        }
    }

    fun panelEnter(smooth: Boolean, expandFrom: Alignment.Vertical = Alignment.Bottom): EnterTransition {
        return if (!smooth) EnterTransition.None else panelEnter(MotionScheme.expressive(), expandFrom)
    }

    fun panelExit(smooth: Boolean, shrinkTowards: Alignment.Vertical = Alignment.Bottom): ExitTransition {
        return if (!smooth) ExitTransition.None else panelExit(MotionScheme.expressive(), shrinkTowards)
    }
}

/**
 * Expressive tactile press & focus spring scale using MaterialTheme.motionScheme.fastSpatialSpec().
 * Spec: 0.94f pressed, 1.04f focused, 1f rest.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.m3SpringPress(
    pressedScale: Float = 0.94f,
    focusedScale: Float = 1.04f,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null
): Modifier = composed {
    if (!enabled) return@composed this
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()
    val isFocused by source.collectIsFocusedAsState()
    val targetScale = when {
        isPressed -> pressedScale
        isFocused -> focusedScale
        else -> 1f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "m3e_press_focus_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Expressive staggered entrance animation using MaterialTheme.motionScheme.slowSpatialSpec().
 * Spec: index.coerceIn(0, 8) * 45L ms delay, alpha 0f -> 1f, translationY 28.dp -> 0.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.m3StaggeredEntrance(
    index: Int,
    stepDelayMs: Long = 45L
): Modifier = composed {
    val smooth = LocalSmoothMotionEnabled.current
    if (!smooth) return@composed this
    val motionScheme = MaterialTheme.motionScheme
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(28f) }
    LaunchedEffect(Unit) {
        val waitMs = index.coerceIn(0, 8) * stepDelayMs
        if (waitMs > 0L) delay(waitMs)
        launch {
            alpha.animateTo(1f, animationSpec = motionScheme.defaultEffectsSpec())
        }
        launch {
            offsetY.animateTo(0f, animationSpec = motionScheme.slowSpatialSpec())
        }
    }
    this.graphicsLayer {
        this.alpha = alpha.value
        translationY = offsetY.value.dp.toPx()
    }
}

/**
 * Expressive layout bounds morphing using MaterialTheme.motionScheme.defaultSpatialSpec().
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.m3SpringBounds(): Modifier = composed {
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    this.animateContentSize(animationSpec = spec)
}
