package com.marlin.app

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R as LucideR
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop

/**
 * Zoom and view angle with a lock for each. It appears while the view is moved, zoomed or turned
 * and leaves by itself. Touching the zoom fits the board; touching the angle straightens the view.
 */
@Composable
fun ViewBar(editor: Editor, shown: Boolean, onShown: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    var touches by remember { mutableIntStateOf(0) }
    LaunchedEffect(editor) {
        snapshotFlow { Triple(editor.scale, editor.offset, editor.viewAngle) }
            .drop(1)
            .collectLatest {
                onShown(true)
                delay(2500)
                onShown(false)
            }
    }
    // A touch on the bar itself keeps it a little longer.
    LaunchedEffect(touches) {
        if (touches > 0) {
            onShown(true)
            delay(2500)
            onShown(false)
        }
    }
    if (!shown) return
    Row(
        modifier.glass(CircleShape).padding(horizontal = Dimens.pad4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTap(null, "${(editor.scale * 100f).roundToInt()}%", dark = true, modifier = Modifier.height(Dimens.touchSlim), state = stringResource(R.string.rotate_fit_hint), onClick = {
            editor.fit()
            touches++
        })
        IconTap(
            if (editor.zoomLocked) LucideR.drawable.lucide_ic_lock else LucideR.drawable.lucide_ic_lock_open,
            stringResource(R.string.rotate_lock_zoom),
            dark = true,
            modifier = Modifier.size(Dimens.touchSlim),
            active = editor.zoomLocked,
            onClick = {
                editor.zoomLocked = !editor.zoomLocked
                touches++
            },
        )
        GlassDivider(true)
        IconTap(null, "${editor.viewAngle.roundToInt()}°", dark = true, modifier = Modifier.height(Dimens.touchSlim), onClick = {
            editor.rotateViewTo(0f)
            touches++
        })
        IconTap(
            if (editor.twoFingerRotate) LucideR.drawable.lucide_ic_lock_open else LucideR.drawable.lucide_ic_lock,
            stringResource(R.string.rotate_lock_angle),
            dark = true,
            modifier = Modifier.size(Dimens.touchSlim),
            active = !editor.twoFingerRotate,
            onClick = {
                editor.toggleTwoFingerRotate()
                touches++
            },
        )
    }
}
