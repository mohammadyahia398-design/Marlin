package com.marlin.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp

/** How a shape's colors mix with what lies under it (the 16 modes of Illustrator's Transparency panel). */
enum class MixMode(
    val label: String,
    val css: String,
    val compose: androidx.compose.ui.graphics.BlendMode,
    val platform: android.graphics.BlendMode,
) {
    Normal("عادي", "normal", androidx.compose.ui.graphics.BlendMode.SrcOver, android.graphics.BlendMode.SRC_OVER),
    Darken("تغميق", "darken", androidx.compose.ui.graphics.BlendMode.Darken, android.graphics.BlendMode.DARKEN),
    Multiply("ضرب", "multiply", androidx.compose.ui.graphics.BlendMode.Multiply, android.graphics.BlendMode.MULTIPLY),
    ColorBurn("حرق اللون", "color-burn", androidx.compose.ui.graphics.BlendMode.ColorBurn, android.graphics.BlendMode.COLOR_BURN),
    Lighten("تفتيح", "lighten", androidx.compose.ui.graphics.BlendMode.Lighten, android.graphics.BlendMode.LIGHTEN),
    Screen("شاشة", "screen", androidx.compose.ui.graphics.BlendMode.Screen, android.graphics.BlendMode.SCREEN),
    ColorDodge("تجنّب اللون", "color-dodge", androidx.compose.ui.graphics.BlendMode.ColorDodge, android.graphics.BlendMode.COLOR_DODGE),
    Overlay("تراكب", "overlay", androidx.compose.ui.graphics.BlendMode.Overlay, android.graphics.BlendMode.OVERLAY),
    SoftLight("ضوء ناعم", "soft-light", androidx.compose.ui.graphics.BlendMode.Softlight, android.graphics.BlendMode.SOFT_LIGHT),
    HardLight("ضوء حاد", "hard-light", androidx.compose.ui.graphics.BlendMode.Hardlight, android.graphics.BlendMode.HARD_LIGHT),
    Difference("فرق", "difference", androidx.compose.ui.graphics.BlendMode.Difference, android.graphics.BlendMode.DIFFERENCE),
    Exclusion("استبعاد", "exclusion", androidx.compose.ui.graphics.BlendMode.Exclusion, android.graphics.BlendMode.EXCLUSION),
    Hue("صبغة", "hue", androidx.compose.ui.graphics.BlendMode.Hue, android.graphics.BlendMode.HUE),
    Saturation("تشبّع", "saturation", androidx.compose.ui.graphics.BlendMode.Saturation, android.graphics.BlendMode.SATURATION),
    Color("لون", "color", androidx.compose.ui.graphics.BlendMode.Color, android.graphics.BlendMode.COLOR),
    Luminosity("سطوع", "luminosity", androidx.compose.ui.graphics.BlendMode.Luminosity, android.graphics.BlendMode.LUMINOSITY),
    ;

    companion object {
        fun named(name: String?): MixMode = entries.firstOrNull { it.name == name } ?: Normal
    }
}

/** Picks the mix mode of the selected shapes; a tap applies it. */
@Composable
fun MixDialog(editor: Editor, onClose: () -> Unit) {
    val current = editor.selectedShapes.firstOrNull()?.mix ?: MixMode.Normal
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("أسلوب المزج", fontSize = 18.sp) },
        text = {
            Column(androidx.compose.ui.Modifier.verticalScroll(rememberScrollState())) {
                for (m in MixMode.entries) {
                    TextButton(
                        onClick = {
                            onClose()
                            editor.applyMix(m)
                        },
                    ) { Text(if (m == current) "✓ ${m.label}" else m.label, fontSize = 14.sp) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onClose) { Text("إلغاء") } },
    )
}
