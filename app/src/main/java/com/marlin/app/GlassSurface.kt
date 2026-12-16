package com.marlin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/** The canvas the glass surfaces blur (Haze); null where there is none, and the surface is its tint alone. */
val LocalHaze = staticCompositionLocalOf<HazeState?> { null }

/** Frosted glass: a strong smooth blur (Haze) under [tint], with a thin lit rim and no shadow. */
@Composable
fun Modifier.glassSurface(shape: Shape, tint: Color = Palette.glassSurface): Modifier {
    val haze = LocalHaze.current
    val style = HazeStyle(
        backgroundColor = Palette.canvasBack,
        tint = HazeTint(tint),
        blurRadius = Dimens.blurStrong,
        noiseFactor = 0f,
    )
    val rim = Brush.verticalGradient(listOf(Palette.white40, Palette.white12, Palette.white20))
    val base = this.clip(shape)
    val filled = if (haze != null) base.hazeEffect(state = haze, style = style) else base.background(tint)
    return filled.border(Dimens.hairline, rim, shape)
}
