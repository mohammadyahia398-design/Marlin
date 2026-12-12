package com.marlin.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp

/** How a shape's colors mix with what lies under it (the 16 modes of Illustrator's Transparency panel). */
enum class MixMode(
    val labelRes: Int,
    val css: String,
    val compose: androidx.compose.ui.graphics.BlendMode,
    val platform: android.graphics.BlendMode,
) {
    Normal(R.string.mix_normal, "normal", androidx.compose.ui.graphics.BlendMode.SrcOver, android.graphics.BlendMode.SRC_OVER),
    Darken(R.string.mix_darken, "darken", androidx.compose.ui.graphics.BlendMode.Darken, android.graphics.BlendMode.DARKEN),
    Multiply(R.string.mix_multiply, "multiply", androidx.compose.ui.graphics.BlendMode.Multiply, android.graphics.BlendMode.MULTIPLY),
    ColorBurn(R.string.mix_color_burn, "color-burn", androidx.compose.ui.graphics.BlendMode.ColorBurn, android.graphics.BlendMode.COLOR_BURN),
    Lighten(R.string.mix_lighten, "lighten", androidx.compose.ui.graphics.BlendMode.Lighten, android.graphics.BlendMode.LIGHTEN),
    Screen(R.string.mix_screen, "screen", androidx.compose.ui.graphics.BlendMode.Screen, android.graphics.BlendMode.SCREEN),
    ColorDodge(R.string.mix_color_dodge, "color-dodge", androidx.compose.ui.graphics.BlendMode.ColorDodge, android.graphics.BlendMode.COLOR_DODGE),
    Overlay(R.string.mix_overlay, "overlay", androidx.compose.ui.graphics.BlendMode.Overlay, android.graphics.BlendMode.OVERLAY),
    SoftLight(R.string.mix_soft_light, "soft-light", androidx.compose.ui.graphics.BlendMode.Softlight, android.graphics.BlendMode.SOFT_LIGHT),
    HardLight(R.string.mix_hard_light, "hard-light", androidx.compose.ui.graphics.BlendMode.Hardlight, android.graphics.BlendMode.HARD_LIGHT),
    Difference(R.string.mix_difference, "difference", androidx.compose.ui.graphics.BlendMode.Difference, android.graphics.BlendMode.DIFFERENCE),
    Exclusion(R.string.mix_exclusion, "exclusion", androidx.compose.ui.graphics.BlendMode.Exclusion, android.graphics.BlendMode.EXCLUSION),
    Hue(R.string.mix_hue, "hue", androidx.compose.ui.graphics.BlendMode.Hue, android.graphics.BlendMode.HUE),
    Saturation(R.string.mix_saturation, "saturation", androidx.compose.ui.graphics.BlendMode.Saturation, android.graphics.BlendMode.SATURATION),
    Color(R.string.mix_color, "color", androidx.compose.ui.graphics.BlendMode.Color, android.graphics.BlendMode.COLOR),
    Luminosity(R.string.mix_luminosity, "luminosity", androidx.compose.ui.graphics.BlendMode.Luminosity, android.graphics.BlendMode.LUMINOSITY),
    ;

    companion object {
        fun named(name: String?): MixMode = entries.firstOrNull { it.name == name } ?: Normal
    }
}

/** Picks the mix mode of the selected shapes; a tap applies it. */
@Composable
fun MixDialog(editor: Editor, onClose: () -> Unit) {
    val current = editor.selectedShapes.firstOrNull()?.mix ?: MixMode.Normal
    SoftDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.mix_title), fontSize = Dimens.textTitle) },
        text = {
            Column(androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
                for (m in MixMode.entries) {
                    SoftButton(
                        onClick = {
                            onClose()
                            editor.applyMix(m)
                        },
                    ) {
                        val name = stringResource(m.labelRes)
                        Text(if (m == current) "✓ $name" else name, fontSize = Dimens.textBody)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { SoftButton(onClick = onClose) { Text(stringResource(R.string.common_cancel)) } },
    )
}
