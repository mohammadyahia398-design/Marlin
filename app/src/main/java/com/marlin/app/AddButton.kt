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
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The shapes the «+» buttons can put on the canvas: the same dialogs the tool rail opens. */
fun addShapeOnlyEntries(open: (String) -> Unit): List<MenuEntry> = listOf(
    MenuEntry("مستطيل") { open("rect") }.shownAs(R.string.shape_rect),
    MenuEntry("قطع ناقص") { open("ellipse") }.shownAs(R.string.shape_ellipse),
    MenuEntry("مضلع") { open("polygon") }.shownAs(R.string.shape_polygon),
    MenuEntry("نجمة") { open("star") }.shownAs(R.string.shape_star),
    MenuEntry("حلزون") { open("spiral") }.shownAs(R.string.shape_spiral),
    MenuEntry("ترس") { open("gear") }.shownAs(R.string.shape_gear),
    MenuEntry("هلال") { open("crescent") }.shownAs(R.string.shape_crescent),
    MenuEntry("سكويركل") { open("squircle") }.shownAs(R.string.shape_squircle),
    MenuEntry("وردة") { open("flower") }.shownAs(R.string.shape_flower),
    MenuEntry("سهم") { open("arrow") }.shownAs(R.string.shape_arrow),
    MenuEntry("صليب") { open("plus") }.shownAs(R.string.shape_plus),
)

/** The text, then the shapes: what the «+» buttons put on the canvas. */
fun addTextEntry(open: (String) -> Unit): MenuEntry = MenuEntry("نص") { open("text") }.shownAs(R.string.text_title)

fun addShapeEntries(open: (String) -> Unit): List<MenuEntry> = addShapeOnlyEntries(open) + addTextEntry(open)

/** The round floating «+» above the tool columns. */
@Composable
fun AddButton(open: (String) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        OnDark {
            Box(Modifier.glass(CircleShape)) {
                IconTap(R.drawable.ph_ic_plus, stringResource(R.string.add_button), onClick = { menu = true }, modifier = Modifier.size(Dimens.touchSlim))
            }
        }
        PopMenu(menu, addShapeEntries(open)) { menu = false }
    }
}
