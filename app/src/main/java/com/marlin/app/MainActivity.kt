package com.marlin.app

import android.os.Bundle
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                MarlinScreen()
            }
        }
        Prediction.attach(window.decorView)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        Prediction.feed(ev)
        return super.dispatchTouchEvent(ev)
    }
}

@Composable
fun MarlinScreen() {
    val editor = remember { Editor() }

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.White)
            .systemBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Image(
                painterResource(R.drawable.logo),
                contentDescription = null,
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)),
            )
            Text("مارلين", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        ActionRow {
            ActionButton("ملاءمة", enabled = true) { editor.fit() }
            ActionButton(
                if (editor.guidesOn) "✓ محاذاة" else "محاذاة",
                enabled = true,
            ) { editor.toggleGuides() }
            ActionButton("تراجع", enabled = editor.canUndo) { editor.undo() }
            ActionButton(
                if (editor.multiSelect) "✓ تحديد متعدد" else "تحديد متعدد",
                enabled = true,
            ) { editor.toggleMultiSelect() }
            ActionButton("تكرار", enabled = editor.selectedIds.isNotEmpty()) { editor.duplicateSelected() }
            ActionButton("حذف", enabled = editor.selectedIds.isNotEmpty()) { editor.deleteSelected() }
        }
        if (editor.tool == Tool.Corner) {
            ActionRow {
                ActionButton(
                    if (editor.allCorners) "✓ كل الزوايا" else "كل الزوايا",
                    enabled = true,
                ) { editor.toggleAllCorners() }
                ActionButton("زوايا حادة", enabled = editor.single?.corners?.isNotEmpty() == true) {
                    editor.sharpenCorners()
                }
            }
        } else {
            val many = editor.selectedIds.size >= 2
            ActionRow {
                ActionButton("دمج", enabled = many) { editor.combine(BoolOp.Union) }
                ActionButton("طرح", enabled = many) { editor.combine(BoolOp.Difference) }
                ActionButton("تقاطع", enabled = many) { editor.combine(BoolOp.Intersect) }
                ActionButton("تقسيم", enabled = many) { editor.combine(BoolOp.Split) }
                val styled = editor.selectedShapes.firstOrNull { it.kind != ShapeKind.Line }
                ActionButton(styled?.style?.label ?: "تعبئة", enabled = styled != null) { editor.cycleStyle() }
            }
        }
        Text(
            editor.message ?: when {
                editor.tool == Tool.Corner -> when {
                    editor.single == null -> "المس شكلًا لإظهار زواياه"
                    editor.single?.cornerList.isNullOrEmpty() -> "هذا الشكل لا يحتوي زوايا"
                    else -> "اسحب نقطة الزاوية نحو الداخل لتدويرها"
                }
                editor.multiSelect -> "المس الأشكال لتحديدها، والأول (البرتقالي) هو الأساس في الطرح"
                editor.tool != Tool.Select -> "اسحب على اللوحة للرسم"
                else -> "للدمج أو القص: فعّل «تحديد متعدد»"
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            fontSize = 12.sp,
        )

        CanvasArea(editor, Modifier.weight(1f).fillMaxWidth())

        Row(
            Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ToolButton("تحديد", editor.tool == Tool.Select) { editor.tool = Tool.Select }
            ToolButton("دائرة", editor.tool == Tool.Circle) { editor.tool = Tool.Circle }
            ToolButton("مربع", editor.tool == Tool.Square) { editor.tool = Tool.Square }
            ToolButton("خط", editor.tool == Tool.Line) { editor.tool = Tool.Line }
            ToolButton("زوايا", editor.tool == Tool.Corner) { editor.useCornerTool() }
        }
    }
}

@Composable
private fun RowScope.ToolButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val m = Modifier.weight(1f)
    val pad = PaddingValues(horizontal = 4.dp)
    if (selected) {
        Button(onClick = onClick, modifier = m, contentPadding = pad) {
            Text(label, fontSize = 14.sp, maxLines = 1)
        }
    } else {
        OutlinedButton(onClick = onClick, modifier = m, contentPadding = pad) {
            Text(label, fontSize = 14.sp, maxLines = 1)
        }
    }
}

@Composable
private fun ActionRow(content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        content = content,
    )
}

@Composable
private fun ActionButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Text(label, fontSize = 14.sp, maxLines = 1)
    }
}
