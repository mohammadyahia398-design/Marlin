package com.marlin.app

import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * What the glass bars blur: the canvas as last drawn and where it sits in the window.
 * [watch] reads the view state, so a bar redraws when the canvas under it moves.
 */
class Backdrop(val layer: GraphicsLayer, private val watch: () -> Unit) {
    var origin by mutableStateOf(Offset.Zero)

    fun touch() = watch()
}

val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

/** Records the content over [color] into [back], then draws it as usual. */
fun Modifier.backdropSource(back: Backdrop, color: Color): Modifier =
    this.onGloballyPositioned { back.origin = it.positionInWindow() }
        .drawWithContent {
            back.layer.record {
                drawRect(color)
                this@drawWithContent.drawContent()
            }
            drawLayer(back.layer)
        }

/** A frosted capsule: the blurred canvas under a translucent fill, a faint edge and a soft shadow. */
@Composable
fun Modifier.glass(shape: Shape, dark: Boolean = true, elevation: Dp = Dimens.elevation): Modifier {
    val back = LocalBackdrop.current
    val blurred = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    val fill = if (dark) Color(0xB31C1826) else Color(0xB8FFFFFF)
    return this.shadow(elevation, shape, clip = false, ambientColor = Soft.glow, spotColor = Soft.glow)
        .clip(shape)
        .onGloballyPositioned { position = it.positionInWindow() }
        .drawBehind {
            if (back != null) {
                back.touch()
                val radius = Dimens.radiusCard.toPx()
                blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                blurred.record {
                    translate(back.origin.x - position.x, back.origin.y - position.y) { drawLayer(back.layer) }
                }
                drawLayer(blurred)
            }
        }
        .background(fill, shape)
        .border(Dimens.hairline, if (dark) Color(0x33FFFFFF) else Color(0x99FFFFFF), shape)
}

/** A thin divider between groups of buttons inside a glass bar. */
@Composable
fun GlassDivider(dark: Boolean) {
    Box(
        Modifier
            .padding(horizontal = Dimens.pad4)
            .width(Dimens.hairline)
            .height(Dimens.icon)
            .background(if (dark) Color(0x33FFFFFF) else Color(0x241B1730)),
    )
}
