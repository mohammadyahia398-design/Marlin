package com.marlin.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val BuilderColors = longArrayOf(
    0xFF1F2937, 0xFFFFFFFF, 0xFFDC2626, 0xFFF59E0B, 0xFF16A34A, 0xFF0D9488, 0xFF2563EB, 0xFF7C3AED,
)

/** The builder's colors: the fixed ones, then the saved ones. */
fun builderPalette(ctx: Context): List<Long> = BuilderColors.toList() + Swatches.load(ctx).filter { it !in BuilderColors }

/** Color circles of the builder (the saved colors follow the fixed ones); tapping the chosen one again goes back to automatic. */
@Composable
fun BuilderSwatches(editor: Editor) {
    val ctx = LocalContext.current.applicationContext
    for (c in builderPalette(ctx)) {
        val chosen = editor.buildColor == c
        Box(
            Modifier
                .size(Dimens.touch)
                .background(Color(c), CircleShape)
                .border(
                    if (chosen) Dimens.ringBold else Dimens.hairline,
                    if (chosen) Palette.pink else Palette.gray400,
                    CircleShape,
                )
                .clickable { editor.chooseBuildColor(if (chosen) null else c) },
        )
    }
}
