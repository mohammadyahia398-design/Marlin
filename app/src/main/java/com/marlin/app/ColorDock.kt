package com.marlin.app

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** The color button of the bottom row: a dot in the fill color of the first selected shape, or in the color new shapes get when nothing is selected. */
@Composable
fun ColorDockButton(editor: Editor, open: (String) -> Unit, glassed: Boolean = true) {
    val colorName = stringResource(R.string.color_dock_name)
    val colorPick = stringResource(R.string.color_dock_pick)
    val colorNone = stringResource(R.string.color_dock_none)
    val first = editor.selectedShapes.firstOrNull()
    val ap = first?.appearance
    val fill: Long? = when {
        first == null -> NewShapeColor.value
        ap != null -> ap.fills.firstOrNull()?.color
        first.style == PaintStyle.Fill -> first.color
        else -> first.color
    }
    // A selected shape has two layers, each picked by its own circle: the fill, and the border ring over it.
    if (editor.selectedShapes.any { it.kind != ShapeKind.Line }) {
        LayerColorPair(editor, open, glassed)
        return
    }
    val colorState = fill?.let { hexOf(it) } ?: colorNone
    OnDark {
        Box(if (glassed) Modifier.glass(CircleShape) else Modifier) {
            Box(
                Modifier
                    .size(if (glassed) Dimens.touch else Dimens.touchBar)
                    .semantics {
                        contentDescription = colorName
                        stateDescription = colorState
                    }
                    .clickable(onClickLabel = colorPick, role = Role.Button) { open("color") }
                    .colorDrop(editor, fill),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(Dimens.iconLarge)) {
                    val r = size.minDimension / 2f
                    val edge = Palette.white60
                    if (fill == null) {
                        drawCircle(edge, r, style = Stroke(Dimens.rim.toPx()))
                        drawLine(
                            Palette.coral,
                            Offset(size.width * 0.2f, size.height * 0.8f),
                            Offset(size.width * 0.8f, size.height * 0.2f),
                            Dimens.pad4.toPx(),
                        )
                    } else {
                        drawCircle(Color(fill), r)
                    }
                }
            }
        }
    }
}

@Composable
private fun LayerColorPair(editor: Editor, open: (String) -> Unit, glassed: Boolean) {
    OnDark {
        Box(
            (if (glassed) Modifier.glass(CircleShape) else Modifier)
                .size(width = Dimens.touchBig + Dimens.pad16, height = Dimens.touchBar),
        ) {
            LayerDot(editor.layerColor(false), false, stringResource(R.string.selm_fill_color), Modifier.align(Alignment.TopStart).colorDrop(editor, editor.layerColor(false) ?: NewShapeColor.value)) { open("fillcolor") }
            LayerDot(editor.layerColor(true), true, stringResource(R.string.selm_border_color), Modifier.align(Alignment.BottomEnd)) { open("bordercolor") }
        }
    }
}

/** One circle of the pair: a disc for the fill, a thick ring for the border; a slash when the layer is absent. */
@Composable
private fun LayerDot(color: Long?, ring: Boolean, name: String, modifier: Modifier, onClick: () -> Unit) {
    val state = color?.let { hexOf(it) } ?: stringResource(R.string.color_dock_none)
    Canvas(
        modifier
            .size(Dimens.iconLarge)
            .semantics {
                contentDescription = name
                stateDescription = state
            }
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        val r = size.minDimension / 2f
        val band = r * 0.45f
        if (color == null) {
            drawCircle(Palette.white60, r, style = Stroke(Dimens.rim.toPx()))
            drawLine(Palette.coral, Offset(size.width * 0.2f, size.height * 0.8f), Offset(size.width * 0.8f, size.height * 0.2f), Dimens.pad4.toPx())
        } else if (ring) {
            drawCircle(Color(color), r - band / 2f, style = Stroke(band))
            drawCircle(Palette.white60, r, style = Stroke(Dimens.hairline.toPx()))
        } else {
            drawCircle(Color(color), r)
            drawCircle(Palette.white60, r, style = Stroke(Dimens.hairline.toPx()))
        }
    }
}
