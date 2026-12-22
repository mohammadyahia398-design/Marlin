package com.marlin.app

import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlin.concurrent.thread

/** The «+» circle under the tool capsule: brings files into the drawing. */
@Composable
fun ImportButton(editor: Editor, files: FileActions) {
    var menu by remember { mutableStateOf(false) }
    val app = LocalContext.current.applicationContext
    val main = remember { Handler(Looper.getMainLooper()) }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            editor.message = app.getString(R.string.text_fonts_adding)
            thread {
                val made = uris.flatMap { importFont(app, it) }
                main.post {
                    editor.message = if (made.isEmpty()) {
                        app.getString(R.string.text_font_invalid)
                    } else {
                        app.getString(R.string.text_fonts_added, made.size)
                    }
                }
            }
        }
    }
    val entries = listOf(
        MenuEntry("استيراد صورة", onClick = files.onPlaceImage).withIcon(R.drawable.ph_ic_image).shownAs(R.string.imp_image),
        MenuEntry("استيراد SVG", onClick = files.onSvg).withIcon(R.drawable.ph_ic_file_input).shownAs(R.string.imp_svg),
        MenuEntry("استيراد PDF", onClick = files.onPdfShapes).withIcon(R.drawable.ph_ic_file_plus).shownAs(R.string.imp_pdf),
        MenuEntry("استيراد خط") { fontPicker.launch(arrayOf("*/*")) }.withIcon(R.drawable.ph_ic_type).shownAs(R.string.imp_font),
        MenuEntry("استيراد فرشاة", onClick = files.onBrushSvg).withIcon(R.drawable.ph_ic_paintbrush).shownAs(R.string.imp_brush),
    )
    Box {
        Box(Modifier.whitePane(CircleShape)) {
            IconTap(R.drawable.ph_ic_plus, stringResource(R.string.import_button), onClick = { menu = true }, modifier = Modifier.size(Dimens.touchSlim), tint = Soft.ink)
        }
        PopMenu(menu, entries, beside = true) { menu = false }
    }
}
