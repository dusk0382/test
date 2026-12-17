package com.dusk0382.cecosesolaprecios.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/** Curvas espaciales y de efectos equivalentes al scheme expresivo de Material3. */
object Movimiento {
    private val CurvaEfectos = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> =
        spring<T>(dampingRatio = 0.8f, stiffness = 380f)

    fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> =
        spring<T>(dampingRatio = 0.65f, stiffness = 900f)

    fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> =
        tween<T>(durationMillis = 220, easing = CurvaEfectos)

    fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> =
        tween<T>(durationMillis = 140, easing = CurvaEfectos)
}
