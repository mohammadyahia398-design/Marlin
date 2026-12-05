package com.marlin.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ActionButton("ملاءمة", enabled = true) { editor.fit() }
            ActionButton("حذف", enabled = editor.selectedId != null) { editor.deleteSelected() }
        }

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
private fun ActionButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Text(label, fontSize = 14.sp, maxLines = 1)
    }
}
