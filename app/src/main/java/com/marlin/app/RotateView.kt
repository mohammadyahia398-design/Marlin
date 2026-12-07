package com.marlin.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Shows while the view is turned (vectorcraft's Rotate View compass); a tap turns it straight again. */
@Composable
fun ViewAngleChip(editor: Editor) {
    val angle = editor.viewAngle
    if (angle == 0f) return
    Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.TopStart) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier.clickable { editor.rotateViewTo(0f) },
        ) {
            Text(
                "العرض " + angle.roundToInt() + "° ✕",
                fontSize = 14.sp,
                color = Color(0xFF1F2937),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }
    }
}
