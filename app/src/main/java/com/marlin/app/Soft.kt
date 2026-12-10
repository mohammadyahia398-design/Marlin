package com.marlin.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.background
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/** Marlin's own look: soft, floating and rounded. Not Material. */
object Soft {
    val ink = Color(0xFF1B1730)
    val mist = Color(0xFFEEECF6)
    val surface = Color(0xF7FFFFFF)
    val cream = Color(0xFFF5F4E8)
    val tint = Color(0x121B1730)
    val glow = Color(0x401B1730)
    val danger = Color(0xFFD64557)
    val accentA = Color(0xFF334155)
    val accentB = Color(0xFF64748B)
    val accent = Brush.linearGradient(listOf(accentA, accentB))
}

/** A superellipse: smoother than a rounded rectangle, with no point where the curve starts. */
class SquircleShape(private val power: Double = 4.0) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val a = size.width / 2.0
        val b = size.height / 2.0
        val path = Path()
        val steps = 96
        for (i in 0..steps) {
            val t = 2.0 * PI * i / steps
            val c = cos(t)
            val s = sin(t)
            val x = a + a * Math.signum(c) * abs(c).pow(2.0 / power)
            val y = b + b * Math.signum(s) * abs(s).pow(2.0 / power)
            if (i == 0) path.moveTo(x.toFloat(), y.toFloat()) else path.lineTo(x.toFloat(), y.toFloat())
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** A floating soft surface: a light fill and a wide, faint shadow. */
fun Modifier.floating(shape: Shape, elevation: Dp = Dimens.elevation): Modifier =
    this.shadow(elevation, shape, clip = false, ambientColor = Soft.glow, spotColor = Soft.glow)
        .background(Soft.surface, shape)

private class MenuPlacer(private val gap: Int, private val beside: Boolean) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        val maxY = (windowSize.height - popupContentSize.height).coerceAtLeast(0)
        return if (beside) {
            IntOffset((anchorBounds.right + gap).coerceIn(0, maxX), anchorBounds.top.coerceIn(0, maxY))
        } else {
            val up = anchorBounds.top - popupContentSize.height - gap
            IntOffset(anchorBounds.left.coerceIn(0, maxX), (if (up >= 0) up else anchorBounds.bottom + gap).coerceIn(0, maxY))
        }
    }
}

/** A soft panel that opens above its button, or beside it when [beside] is true. */
@Composable
fun SoftMenu(open: Boolean, onClose: () -> Unit, beside: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    if (!open) return
    Popup(
        popupPositionProvider = MenuPlacer(8, beside),
        onDismissRequest = onClose,
        properties = PopupProperties(focusable = true),
    ) {
        // The menu is a light surface even when its button sits on a dark bar.
        CompositionLocalProvider(LocalOnDark provides false) {
            Box(Modifier.padding(Dimens.pad12)) {
                val shape = RoundedCornerShape(Dimens.pad24)
                Column(
                    Modifier
                        .widthIn(max = Dimens.popupMax)
                        .heightIn(max = Dimens.popupMaxHeight)
                        .floating(shape, Dimens.elevationMenu)
                        .clip(shape)
                        .verticalScroll(rememberScrollState())
                        .padding(Dimens.pad8),
                    content = content,
                )
            }
        }
    }
}
