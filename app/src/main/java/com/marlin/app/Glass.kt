package com.marlin.app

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

/** A glass-like capsule: a translucent fill with a faint light edge and a soft shadow. Dark or light. */
fun Modifier.glass(shape: Shape, dark: Boolean = false, elevation: Dp = 10.dp): Modifier =
    this.shadow(elevation, shape, clip = false, ambientColor = Soft.glow, spotColor = Soft.glow)
        .clip(shape)
        .background(if (dark) Color(0xC7231E3A) else Color(0xCCFFFFFF), shape)
        .border(1.dp, if (dark) Color(0x33FFFFFF) else Color(0x99FFFFFF), shape)

/** A thin divider between groups of buttons inside a glass bar. */
@Composable
fun GlassDivider(dark: Boolean) {
    Box(
        Modifier
            .padding(horizontal = 3.dp)
            .width(1.dp)
            .height(20.dp)
            .background(if (dark) Color(0x33FFFFFF) else Color(0x241B1730)),
    )
}
