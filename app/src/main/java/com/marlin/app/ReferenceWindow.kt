package com.marlin.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.composables.icons.lucide.R as LucideR

/**
 * The reference window, laid out as Procreate's: a floating glass window with its name and a close button,
 * the picture in a preview, and the tabs under it. It opens from «إجراءات» ← «لوحة» ← «المرجع…».
 * «صورة» works (import, adjust, remove); «لوحة» and moving or resizing the window are off with «غير متاح بعد»
 * (S-78, S-79 in `SUGGESTIONS.md`).
 */
@Composable
fun ReferenceWindow(reference: Reference, files: FileActions, open: (String) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val image = reference.image
    OnDark {
        Column(
            modifier.width(Dimens.panelWidthPhone).glass(RoundedCornerShape(Dimens.radius)).padding(Dimens.pad8),
            verticalArrangement = Arrangement.spacedBy(Dimens.pad8),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.ref_title),
                    Modifier.weight(1f).padding(start = Dimens.pad8).semantics { heading() },
                    color = Palette.white,
                    fontSize = Dimens.textTitle,
                )
                IconTap(LucideR.drawable.lucide_ic_x, stringResource(R.string.common_close), onClick = onClose)
            }
            Box(
                Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(Dimens.radius)),
                contentAlignment = Alignment.Center,
            ) {
                if (image != null) {
                    Image(image, stringResource(R.string.ref_title), Modifier.fillMaxWidth(), contentScale = ContentScale.Fit)
                } else {
                    Text(stringResource(R.string.ref_empty), color = Palette.white80, fontSize = Dimens.textRead)
                }
            }
            // The tabs: «صورة» is the one that works.
            ScrollRow(Modifier.fillMaxWidth()) {
                SoftChip(selected = true, onClick = {}, label = { Text(stringResource(R.string.ref_tab_image)) })
                SoftButton(onClick = {}, enabled = false) { Text(stringResource(R.string.ref_tab_canvas) + ": " + stringResource(R.string.adjust_soon), fontSize = Dimens.textRead) }
            }
            ScrollRow(Modifier.fillMaxWidth()) {
                SoftButton(onClick = files.onImage) { Text(stringResource(R.string.ref_import)) }
                SoftButton(onClick = files.onPdf) { Text(stringResource(R.string.ref_pdf)) }
                if (image != null) {
                    SoftButton(onClick = { open("image") }) { Text(stringResource(R.string.file_image_adjust)) }
                    SoftButton(onClick = files.onRemoveImage) { Text(stringResource(R.string.file_image_remove)) }
                }
            }
            SoonRow(R.string.ref_move)
        }
    }
}
