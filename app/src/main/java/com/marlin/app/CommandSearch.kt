package com.marlin.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private class Command(val group: String, val entry: MenuEntry)

/** The commands of the buttons now on screen, so the search never offers a stale one. */
private val OnScreen = mutableStateMapOf<Any, List<Command>>()

/** Makes [entries] searchable for as long as the caller stays on screen. */
@Composable
fun Searchable(group: String, entries: List<MenuEntry>) {
    val token = remember { Any() }
    SideEffect { OnScreen[token] = entries.map { Command(group, it) } }
    DisposableEffect(token) { onDispose { OnScreen.remove(token) } }
}

/** Alef and taa marbuta forms count as one letter. */
private fun folded(s: String): String =
    s.lowercase().replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ة', 'ه')

@Composable
fun CommandSearch(onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val wanted = folded(query.trim())
    val found = OnScreen.values.flatten()
        .filter { it.entry.enabled && folded("${it.group} ${it.entry.label}").contains(wanted) }
        .distinctBy { it.group to plainName(it.entry.label) }
        .sortedBy { plainName(it.entry.label) }
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = { TextButton(onClick = onClose) { Text("إغلاق") } },
        title = { Text("بحث الأوامر") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("أوامر الشكل تظهر بعد تحديده", fontSize = 12.sp)
                LazyColumn(Modifier.height(260.dp)) {
                    items(found) { c ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onClose()
                                    c.entry.onClick()
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val icon = iconOf(c.entry.label) ?: c.entry.icon
                            if (icon != null) {
                                Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
                            }
                            val name = plainName(c.entry.label)
                            Text(if (c.group.isEmpty()) name else "${c.group} ← $name", fontSize = 15.sp)
                        }
                    }
                }
            }
        },
    )
}
