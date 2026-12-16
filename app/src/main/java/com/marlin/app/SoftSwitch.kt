package com.marlin.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset

/** A soft switch for a menu row: a capsule track that fills with the accent, and a white knob that springs across. It only draws; the row takes the touch. */
@Composable
fun SoftSwitch(on: Boolean, modifier: Modifier = Modifier) {
    val t by animateFloatAsState(if (on) 1f else 0f, pressSpring(), label = "soft-switch")
    // The off track is a glass plate (blur and glass); the accent fades in over it.
    Box(modifier.size(Dimens.switchW, Dimens.switchH).glassPlate(CircleShape)) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.height / 2f
            drawRoundRect(Palette.orange.copy(alpha = t.coerceIn(0f, 1f)), cornerRadius = CornerRadius(r, r))
            val knob = r - Dimens.pad4.toPx()
            drawCircle(Palette.white, knob + Dimens.pad4.toPx() / 2f, Offset(r + (size.width - 2f * r) * t, r))
        }
    }
}
