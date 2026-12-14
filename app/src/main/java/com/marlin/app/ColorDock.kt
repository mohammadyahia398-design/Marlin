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
    val colorState = fill?.let { hexOf(it) } ?: colorNone
    OnDark {
        Box(if (glassed) Modifier.glass(CircleShape, elevation = Dimens.elevation).padding(Dimens.pad4) else Modifier) {
            Box(
                Modifier
                    .size(Dimens.touch)
                    .semantics {
                        contentDescription = colorName
                        stateDescription = colorState
                    }
                    .clickable(onClickLabel = colorPick, role = Role.Button) { open("color") },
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
                        drawCircle(edge, r, style = Stroke(Dimens.hairline.toPx()))
                    }
                }
            }
        }
    }
}
