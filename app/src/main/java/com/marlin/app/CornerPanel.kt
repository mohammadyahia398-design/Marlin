package com.marlin.app

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val CORNER_STEP = 2f

/** A number typed with Arabic or Latin digits; null when it is not one. */
private fun parseRadius(t: String): Float? {
    val ascii = t.trim().map {
        when (it) {
            in '\u0660'..'\u0669' -> '0' + (it - '\u0660')
            '\u066B', '\u060C', ',' -> '.'
            else -> it
        }
    }.joinToString("")
    return ascii.toFloatOrNull()
}

/** True while the corner panel is on screen; other floating pieces step aside for it. */
fun cornerPanelShown(editor: Editor): Boolean {
    if (editor.tool != Tool.Select || !editor.cornerHandlesShown) return false
    val sel = editor.single ?: return false
    val index = editor.activeCorner ?: return false
    return sel.cornerList.getOrNull(index) != null
}

/** The small panel of the picked corner of the selected shape; it takes no room while none is picked. */
@Composable
fun CornerPanel(editor: Editor, top: Dp = Dimens.touchBig, onHeight: (Int) -> Unit = {}) {
    if (editor.tool != Tool.Select || !editor.cornerHandlesShown) return
    val sel = editor.single ?: return
    val index = editor.activeCorner ?: return
    val corner = sel.cornerList.getOrNull(index) ?: return
    val kind = sel.cornerKinds[index] ?: sel.cornerKind
    val on = index !in sel.cornersOff
    val radius = (sel.corners[index] ?: 0f).coerceAtMost(corner.maxRadius)
    var text by remember(sel.id, index, radius) { mutableStateOf(fmt(radius)) }
    val focus = LocalFocusManager.current
    val group = editor.cornerGroup()
    Box(Modifier.fillMaxSize().padding(top = top), contentAlignment = Alignment.TopCenter) {
        SoftSurface(shape = RoundedCornerShape(Dimens.radiusBar), modifier = Modifier.onSizeChanged { onHeight(it.height) }) {
            Column(Modifier.padding(Dimens.pad8), horizontalAlignment = Alignment.CenterHorizontally) {
                Row {
                    for (k in CornerKind.entries) {
                        IconTap(null, k.label, { editor.setCornerKind(index, k) }, active = on && kind == k, outlined = true)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTap(iconOf("نقص"), "نقص", { editor.nudgeCornerRadius(index, -CORNER_STEP) })
                    BasicTextField(
                        value = text,
                        onValueChange = { text = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = Dimens.textBody, color = Color(0xFF1F2937), textAlign = TextAlign.Center),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            parseRadius(text)?.let { editor.setCornerRadius(index, it) }
                            focus.clearFocus()
                        }),
                        modifier = Modifier
                            .width(Dimens.thumbBig)
                            .border(Dimens.hairline, Color(0xFFD1D5DB), RoundedCornerShape(Dimens.pad8))
                            .padding(horizontal = Dimens.pad8, vertical = Dimens.pad8),
                    )
                    IconTap(iconOf("زيادة"), "زيادة", { editor.nudgeCornerRadius(index, CORNER_STEP) })
                    val toggle = if (on) "تعطيل الزاوية" else "تفعيل الزاوية"
                    IconTap(iconOf(toggle), toggle, { editor.toggleCornerOn(index) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTap(null, if (editor.cornerMulti) "✓ متعدد" else "متعدد", { editor.toggleCornerMulti() }, active = editor.cornerMulti, outlined = true)
                    if (group.size > 1) Text("زوايا محددة: " + group.size, fontSize = Dimens.textBody, color = Color(0xFF1F2937))
                }
                Row {
                    IconTap(iconOf("حادة"), "حادة", { editor.sharpenCornerAt(index) })
                    IconTap(iconOf("تطبيق على الكل"), "تطبيق على الكل", { editor.applyCornerToAll(index) })
                    IconTap(iconOf("إغلاق اللوحة"), "إغلاق اللوحة", { editor.closeCornerPanel() })
                }
            }
        }
    }
}
