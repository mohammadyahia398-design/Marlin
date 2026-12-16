package com.marlin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.Density
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.Backdrop as LibraryBackdrop

/** Hands the library the canvas layer already recorded for [glass], so the canvas is not recorded again. */
private class CanvasSource(private val back: Backdrop) : LibraryBackdrop {
    override val isCoordinatesDependent = true

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        val at = coordinates?.positionOnScreen() ?: Offset.Zero
        back.touch()
        translate(back.origin.x - at.x, back.origin.y - at.y) { drawLayer(back.layer) }
    }
}

/** Blur and glass together: vivid blurred canvas, bent at the edges, under [tint] with a lit rim and no shadow. */
@Composable
fun Modifier.glassSurface(shape: CornerBasedShape, tint: Color = Palette.glassSurface): Modifier {
    val back = LocalBackdrop.current ?: return this.clip(shape).background(tint)
    val source = remember(back) { CanvasSource(back) }
    return this
        .drawBackdrop(
            backdrop = source,
            shape = { shape },
            effects = {
                vibrancy()
                blur(Dimens.blur.toPx())
                lens(Dimens.refractHeight.toPx(), Dimens.refractAmount.toPx())
            },
            highlight = { Highlight.Default },
            shadow = null,
            onDrawSurface = { drawRect(tint) },
        )
        .clip(shape)
}

/**
 * A small button plate on a dark glass parent: the same blur and glass at dialog density with a white wash over it,
 * so it reads as a pane above the pane under it (a flat plate would be neither blur nor glass).
 */
@Composable
fun Modifier.glassPlate(shape: CornerBasedShape): Modifier =
    this.glassSurface(shape, Palette.glassDialog).background(Palette.white12, shape)
