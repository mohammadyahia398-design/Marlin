package com.marlin.app

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import kotlinx.coroutines.delay

/**
 * A button that shows only its icon; a long press shows [name]. [value] stays readable under the
 * icon (a size or a distance). Without an icon the name is written instead.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IconTap(
    icon: Int?,
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    value: String? = null,
    outlined: Boolean = false,
) {
    var tip by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val back = if (active) MaterialTheme.colorScheme.primary else Color.Transparent
    val base = if (active) MaterialTheme.colorScheme.onPrimary else Color(0xFF1F2937)
    val ink = if (enabled) base else base.copy(alpha = 0.35f)
    Box(
        modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .clip(shape)
            .background(back)
            .then(if (outlined) Modifier.border(1.dp, Color(0xFFD1D5DB), shape) else Modifier)
            // Always clickable, so a disabled button can still tell its name.
            .combinedClickable(onLongClick = { tip = true }) { if (enabled) onClick() }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon != null) {
                Icon(painterResource(icon), contentDescription = name, tint = ink, modifier = Modifier.size(22.dp))
            } else {
                Text(name, color = ink, fontSize = 13.sp, maxLines = 1)
            }
            if (value != null) Text(value, color = ink, fontSize = 10.sp, maxLines = 1)
        }
        if (tip) {
            val lift = with(LocalDensity.current) { 40.dp.roundToPx() }
            Popup(alignment = Alignment.TopCenter, offset = IntOffset(0, -lift)) {
                Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF111827)) {
                    Text(name, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
            LaunchedEffect(Unit) {
                delay(1500)
                tip = false
            }
        }
    }
}
