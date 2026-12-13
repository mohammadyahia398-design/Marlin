package com.marlin.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val PreviewSizes = listOf(96, 48, 24)

/** The logo at icon sizes, on light and dark, to check that it stays readable. */
@Composable
fun PreviewDialog(shapes: List<Shape>, onClose: () -> Unit) {
    val density = LocalDensity.current.density
    val images = remember(shapes, density) {
        PreviewSizes.map { dp ->
            val r = exportRect(shapes, true)
            if (r == null) {
                null
            } else {
                val longest = dp * density
                val width = (longest * r.width() / maxOf(r.width(), r.height())).roundToInt().coerceAtLeast(1)
                renderPng(shapes, width, crop = true, transparent = true)?.asImageBitmap()
            }
        }
    }
    SoftDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.preview_title), fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                for (back in listOf(Palette.white, Palette.gray900)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = Dimens.pad8)
                            .clip(RoundedCornerShape(Dimens.radius))
                            .background(back)
                            .padding(Dimens.pad8),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PreviewSizes.forEachIndexed { i, dp ->
                            Box(Modifier.size(dp.dp), contentAlignment = Alignment.Center) {
                                images[i]?.let {
                                    Image(it, contentDescription = stringResource(R.string.preview_image_desc, dp), contentScale = ContentScale.Fit, modifier = Modifier.size(dp.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { SoftButton(onClick = onClose) { Text(stringResource(R.string.common_close)) } },
    )
}
