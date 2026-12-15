package com.marlin.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties

/** The tab each menu showed last, by menu name; kept while the app is open. */
private val LastTab = mutableStateMapOf<String, String>()

/**
 * The one popup of the app: a dark glass panel above its button, or beside it when [beside] is
 * true. Its icons and text are white; it scrolls when taller than the screen allows.
 */
@Composable
fun PopMenu(open: Boolean, onClose: () -> Unit, beside: Boolean = false, wide: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    if (!open) return
    val direction = LocalLayoutDirection.current
    Popup(
        popupPositionProvider = MenuPlacer(8, beside),
        onDismissRequest = onClose,
        properties = PopupProperties(focusable = true),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            OnDark {
                Box(Modifier.padding(Dimens.pad8)) {
                    val shape = RoundedCornerShape(Dimens.pad16)
                    Column(
                        Modifier
                            .widthIn(max = if (wide) Dimens.popupLibrary else Dimens.popupMax)
                            .heightIn(max = Dimens.popupMaxHeight)
                            .shadow(Dimens.elevation, shape, clip = false, ambientColor = Soft.glow, spotColor = Soft.glow)
                            // A menu is a window of its own with nothing to blur, so it keeps its denser fill.
                            .background(Palette.glassDark.copy(alpha = 0.7f), shape)
                            .clip(shape)
                            .verticalScroll(rememberScrollState())
                            .padding(Dimens.pad8),
                        content = content,
                    )
                }
            }
        }
    }
}

/**
 * The entries as rows, an icon and a name each. With [sections], their titles become a row of
 * tabs on top and only the chosen one's rows show; [menu] names the menu so its tab is remembered.
 */
@Composable
fun PopMenu(
    open: Boolean,
    entries: List<MenuEntry>,
    beside: Boolean = false,
    sections: List<Pair<String, List<String>>> = emptyList(),
    /** The shown name of a section title (a string resource); the title stays the key. */
    sectionNames: Map<String, Int> = emptyMap(),
    /** With sections: a column of category icons on the left and the chosen category's commands on the right, as a library. */
    library: Boolean = false,
    menu: String = "",
    onClose: () -> Unit,
) {
    PopMenu(open, onClose, beside, wide = library && sections.isNotEmpty()) {
        if (sections.isEmpty()) {
            for (e in entries) PopRow(e, onClose)
        } else if (library) {
            val titles = sections.map { it.first }
            val tab = LastTab[menu]?.takeIf { it in titles } ?: titles.first()
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.pad8)) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.pad4)) {
                    for (t in titles) {
                        val shown = sectionNames[t]?.let { stringResource(it) } ?: t
                        IconTap(iconOf(t), shown, onClick = { LastTab[menu] = t }, active = t == tab)
                    }
                }
                Column {
                    PopHeader(sectionNames[tab]?.let { stringResource(it) } ?: tab)
                    for (label in sections.first { it.first == tab }.second) {
                        val e = entries.firstOrNull { plainName(it.label) == label } ?: continue
                        PopRow(e, onClose)
                    }
                }
            }
        } else {
            val titles = sections.map { it.first }
            val tab = LastTab[menu]?.takeIf { it in titles } ?: titles.first()
            PopTabs(titles, tab, sectionNames) { LastTab[menu] = it }
            for (label in sections.first { it.first == tab }.second) {
                val e = entries.firstOrNull { plainName(it.label) == label } ?: continue
                PopRow(e, onClose)
            }
        }
    }
}

/** The tabs of a menu: one icon each in a sideways row; the chosen one wears the disc. */
@Composable
fun PopTabs(titles: List<String>, chosen: String, names: Map<String, Int> = emptyMap(), onPick: (String) -> Unit) {
    ScrollRow(Modifier.width(Dimens.menuWidth), gap = Dimens.pad4) {
        for (t in titles) {
            val shown = names[t]?.let { stringResource(it) } ?: t
            IconTap(iconOf(t), shown, onClick = { onPick(t) }, active = t == chosen)
        }
    }
    Spacer(Modifier.size(Dimens.pad8))
}

/** One command of a menu: its icon (or its empty place) and its name; a switched-on one wears the disc. */
@Composable
fun PopRow(entry: MenuEntry, onClose: () -> Unit) {
    val active = entry.label.startsWith("✓ ")
    val shown = entry.shownText(LocalContext.current.resources)
    if (entry.header) {
        PopHeader(shown)
        return
    }
    val why = entry.why?.let { LocalContext.current.getString(it) }
    val tint = Palette.white.copy(alpha = if (entry.enabled) 1f else 0.5f)
    val shape = RoundedCornerShape(Dimens.radius)
    Row(
        Modifier
            .width(Dimens.menuWidth)
            .heightIn(min = Dimens.touch)
            .clip(shape)
            .then(if (active && !entry.toggle) Modifier.background(Palette.activeDisc(true), shape) else Modifier)
            .clickable(enabled = entry.enabled, role = if (entry.toggle) Role.Switch else Role.Button) {
                onClose()
                entry.onClick()
            }
            .semantics {
                if (entry.toggle) toggleableState = ToggleableState(active) else if (active) selected = true
                if (!entry.enabled && why != null) stateDescription = why
            }
            .padding(horizontal = Dimens.pad8, vertical = Dimens.pad4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
    ) {
        val icon = iconOf(entry.label) ?: entry.icon
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(Dimens.icon))
        } else {
            Spacer(Modifier.size(Dimens.icon))
        }
        Text(shown, color = tint, fontSize = Dimens.textBody, maxLines = 2, modifier = if (entry.toggle) Modifier.weight(1f) else Modifier)
        if (entry.toggle) SoftSwitch(active, Modifier.alpha(if (entry.enabled) 1f else 0.5f))
    }
}

/** A title inside a menu: small, dimmed text with no row, read out as a heading. */
@Composable
fun PopHeader(text: String) {
    Text(
        text,
        color = Palette.white.copy(alpha = 0.7f),
        fontSize = Dimens.textRead,
        maxLines = 1,
        modifier = Modifier
            .width(Dimens.menuWidth)
            .padding(start = Dimens.pad8, end = Dimens.pad8, top = Dimens.pad8, bottom = Dimens.pad4)
            .semantics { heading() },
    )
}

/** A note inside a menu, as what a section needs before its commands can run. */
@Composable
fun PopNote(text: String) {
    Text(
        text,
        color = Palette.white.copy(alpha = 0.6f),
        fontSize = Dimens.textRead,
        modifier = Modifier.width(Dimens.menuWidth).padding(horizontal = Dimens.pad8, vertical = Dimens.pad4),
    )
}
