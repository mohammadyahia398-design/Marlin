package com.marlin.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

/** Undo and redo as a slim dark glass capsule in the side column under the sliders, as in Procreate. */
@Composable
fun SideHistory(editor: Editor, modifier: Modifier = Modifier) {
    OnDark {
        Column(
            modifier
                .glass(RoundedCornerShape(50))
                .padding(horizontal = Dimens.pad4, vertical = Dimens.pad4),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.pad4),
        ) {
            IconTap(iconOf("تراجع"), stringResource(R.string.topbar_undo), onClick = { editor.undo() }, enabled = editor.canUndo, modifier = Modifier.size(Dimens.touchBar))
            IconTap(iconOf("إعادة"), stringResource(R.string.topbar_redo), onClick = { editor.redo() }, enabled = editor.canRedo, modifier = Modifier.size(Dimens.touchBar))
        }
    }
}
