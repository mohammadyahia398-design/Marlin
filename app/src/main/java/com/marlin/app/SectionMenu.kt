package com.marlin.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.R as LucideR

/** The sections the user folded, by menu and title; kept while the app is open. */
private val Folded = mutableStateMapOf<String, Boolean>()

private val PanelWidth = Dimens.sectionMenuWidth

/** A side panel beside its button: titled sections that fold, each option with its icon and name. */
@Composable
fun SectionMenu(
    open: Boolean,
    menu: String,
    sections: List<Pair<String, List<String>>>,
    entries: List<MenuEntry>,
    onClose: () -> Unit,
) {
    SoftMenu(open, onClose, beside = true) {
        for ((title, labels) in sections) {
            val key = "$menu/$title"
            val folded = Folded[key] == true
            Row(
                Modifier
                    .width(PanelWidth)
                    .height(Dimens.touch)
                    .clip(RoundedCornerShape(Dimens.radiusThumb))
                    .clickable { Folded[key] = !folded }
                    .padding(horizontal = Dimens.pad8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(title, color = Soft.ink.copy(alpha = 0.6f), fontSize = Dimens.textRead)
                Icon(
                    painterResource(if (folded) LucideR.drawable.lucide_ic_chevron_left else LucideR.drawable.lucide_ic_chevron_down),
                    contentDescription = if (folded) "مطوي" else "مفتوح",
                    tint = Soft.ink.copy(alpha = 0.5f),
                    modifier = Modifier.size(Dimens.iconSmall),
                )
            }
            if (folded) continue
            for (label in labels) {
                val e = entries.firstOrNull { plainName(it.label) == label } ?: continue
                val active = e.label.startsWith("✓ ")
                val tint = if (active) Color.White else Soft.ink.copy(alpha = if (e.enabled) 1f else 0.35f)
                val shape = RoundedCornerShape(Dimens.radiusTile)
                Row(
                    Modifier
                        .width(PanelWidth)
                        .height(Dimens.touch)
                        .clip(shape)
                        .then(if (active) Modifier.background(Soft.accent, shape) else Modifier)
                        .clickable(enabled = e.enabled) {
                            onClose()
                            e.onClick()
                        }
                        .padding(horizontal = Dimens.pad8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.pad8),
                ) {
                    val icon = iconOf(e.label) ?: e.icon
                    if (icon != null) {
                        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(Dimens.icon))
                    }
                    Text(label, color = tint, fontSize = Dimens.textBody, maxLines = 1)
                }
            }
        }
    }
}
