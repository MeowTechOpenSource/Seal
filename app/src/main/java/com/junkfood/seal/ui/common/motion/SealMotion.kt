package com.junkfood.seal.ui.common.motion

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/** Unified Material 3 Expressive motion tokens for Seal. */
object SealMotion {
    fun <T> spatialFast(): SpringSpec<T> =
        spring(dampingRatio = 0.8f, stiffness = 800f)

    fun <T> spatialDefault(): SpringSpec<T> =
        spring(dampingRatio = 0.82f, stiffness = 420f)

    fun <T> spatialSlow(): SpringSpec<T> =
        spring(dampingRatio = 0.85f, stiffness = 240f)

    fun <T> effectsFast(): SpringSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1200f)

    fun <T> effectsDefault(): SpringSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 600f)

    fun expressiveFadeScaleEnter(initialScale: Float = 0.94f): EnterTransition =
        fadeIn(effectsDefault()) + scaleIn(spatialDefault(), initialScale = initialScale)

    fun expressiveFadeScaleExit(targetScale: Float = 0.94f): ExitTransition =
        fadeOut(effectsFast()) + scaleOut(spatialFast(), targetScale = targetScale)

    fun expressiveExpandEnter(): EnterTransition =
        expandVertically(spatialDefault()) + fadeIn(effectsDefault())

    fun expressiveShrinkExit(): ExitTransition =
        shrinkVertically(spatialFast()) + fadeOut(effectsFast())

    fun expressiveBottomBarEnter(): EnterTransition =
        slideInVertically(spatialDefault()) { it } + fadeIn(effectsDefault())

    fun expressiveBottomBarExit(): ExitTransition =
        slideOutVertically(spatialFast()) { it } + fadeOut(effectsFast())

    fun expressiveIconTransform(): ContentTransform =
        (fadeIn(effectsFast()) + scaleIn(spatialFast(), initialScale = 0.82f)) togetherWith
            (fadeOut(effectsFast()) + scaleOut(spatialFast(), targetScale = 0.82f))
}

@Composable
fun Modifier.expressivePressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.96f,
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            targetValue = if (isPressed) pressedScale else 1f,
            animationSpec = SealMotion.spatialFast(),
            label = "expressivePressScale",
        )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
