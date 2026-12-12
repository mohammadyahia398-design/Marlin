package com.marlin.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR

/** What the «+» buttons can put on the canvas: the same dialogs the tool rail opens. */
fun addShapeEntries(open: (String) -> Unit): List<MenuEntry> = listOf(
    MenuEntry("مستطيل") { open("rect") },
    MenuEntry("قطع ناقص") { open("ellipse") },
    MenuEntry("مضلع") { open("polygon") },
    MenuEntry("نجمة") { open("star") },
    MenuEntry("حلزون") { open("spiral") },
    MenuEntry("ترس") { open("gear") },
    MenuEntry("هلال") { open("crescent") },
    MenuEntry("سكويركل") { open("squircle") },
    MenuEntry("وردة") { open("flower") },
    MenuEntry("سهم") { open("arrow") },
    MenuEntry("صليب") { open("plus") },
    MenuEntry("نص") { open("text") },
)

/** The round floating «+» above the tool columns. */
@Composable
fun AddButton(open: (String) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        OnDark {
            Box(Modifier.glass(CircleShape, elevation = Dimens.elevation).padding(Dimens.pad4)) {
                IconTap(LucideR.drawable.lucide_ic_plus, stringResource(R.string.add_button), onClick = { menu = true })
            }
        }
        PopMenu(menu, addShapeEntries(open)) { menu = false }
    }
}
