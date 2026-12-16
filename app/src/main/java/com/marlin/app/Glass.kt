package com.marlin.app

import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * What the glass bars blur: the canvas as last drawn and where it sits on the screen (a dialog is a window of its own).
 * [watch] reads the view state, so a bar redraws when the canvas under it moves.
 */
class Backdrop(val layer: GraphicsLayer, private val watch: () -> Unit) {
    var origin by mutableStateOf(Offset.Zero)

    fun touch() = watch()
}

val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Records the content over [color] into [back], then draws it as usual. */
fun Modifier.backdropSource(back: Backdrop, color: Color): Modifier =
    this.onGloballyPositioned { back.origin = it.positionOnScreen() }
        .drawWithContent {
            back.layer.record {
                drawRect(color)
                this@drawWithContent.drawContent()
            }
            drawLayer(back.layer)
        }

/** The one glass of bars and panels: blur and refraction together, see [glassSurface]. */
@Composable
fun Modifier.glass(shape: CornerBasedShape, tint: Color = Palette.glassSurface): Modifier = glassSurface(shape, tint)

/** A thin divider between groups of buttons inside a glass bar. */
@Composable
fun GlassDivider(dark: Boolean) {
    Box(
        Modifier
            .padding(horizontal = Dimens.pad4)
            .width(Dimens.hairline)
            .height(Dimens.icon)
            .background(if (dark) Palette.white20 else Palette.inkTrack),
    )
}
