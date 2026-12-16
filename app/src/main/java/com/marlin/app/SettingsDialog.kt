package com.marlin.app

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role

/** A row with a name and a soft switch; the whole row takes the touch. */
@Composable
private fun SwitchRow(label: String, on: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.touch)
            .clip(RoundedCornerShape(Dimens.radius))
            .toggleable(
                value = on,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onValueChange = { onToggle() },
            )
            .padding(horizontal = Dimens.pad8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), fontSize = Dimens.textBody)
        SoftSwitch(on)
    }
}

/** A line that says how a gesture works today (no switch yet). */
@Composable
private fun NoteRow(res: Int) {
    Text(stringResource(res), Modifier.fillMaxWidth().padding(horizontal = Dimens.pad8, vertical = Dimens.pad4), fontSize = Dimens.textRead)
}

/**
 * The preferences, laid out as Procreate's «Prefs»: interface, stylus and pressure, gestures, advanced.
 * It opens from «إجراءات» ← «تفضيلات». What Marlin has works; the rest is off with «غير متاح بعد» (ideas in `SUGGESTIONS.md`, S-66 to S-77; the gesture groups S-89 to S-98).
 */
@Composable
fun SettingsDialog(editor: Editor, open: (String) -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var gesture by remember { mutableIntStateOf(0) }
    SoftDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.prefs_title), fontSize = Dimens.textTitle) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ScrollRow(Modifier.fillMaxWidth()) {
                    val tabs = listOf(R.string.prefs_tab_ui, R.string.prefs_tab_pen, R.string.prefs_tab_gestures, R.string.prefs_tab_advanced)
                    tabs.forEachIndexed { i, r -> SoftChip(selected = tab == i, onClick = { tab = i }, label = { Text(stringResource(r)) }) }
                }
                when (tab) {
                    0 -> {
                        SwitchRow(stringResource(R.string.dock_fullscreen), UiPrefs.fullOn) { UiPrefs.toggleFull(context) }
                        SwitchRow(stringResource(R.string.window_tools), UiPrefs.railOn) { UiPrefs.toggleRail(context) }
                        SwitchRow(stringResource(R.string.window_sliders), UiPrefs.slidersOn) { UiPrefs.toggleSliders(context) }
                        SwitchRow(stringResource(R.string.window_loupe), UiPrefs.loupeOn) { UiPrefs.toggleLoupe(context) }
                        SoftButton(onClick = { open("layers") }, modifier = Modifier.padding(vertical = Dimens.pad4)) { Text(stringResource(R.string.window_layers)) }
                        SoftButton(onClick = { open("railCustom") }, modifier = Modifier.padding(vertical = Dimens.pad4)) { Text(stringResource(R.string.window_rail_custom)) }
                        SoftButton(onClick = { UiPrefs.reset(context) }, modifier = Modifier.padding(vertical = Dimens.pad4)) { Text(stringResource(R.string.window_reset)) }
                        SoonRow(
                            R.string.prefs_light, R.string.prefs_right_hand, R.string.prefs_brush_cursor,
                            R.string.prefs_project_canvas, R.string.prefs_undo_delay, R.string.prefs_mask_visibility,
                        )
                    }
                    1 -> SoonRow(
                        R.string.prefs_stylus, R.string.prefs_stabilization, R.string.prefs_motion_filter,
                        R.string.prefs_pressure, R.string.prefs_pressure_curve,
                    )
                    2 -> {
                        // Procreate's «Gesture controls»: the groups on top, the switches of the chosen one below.
                        ScrollRow(Modifier.fillMaxWidth()) {
                            val groups = listOf(
                                R.string.gest_eyedropper, R.string.gest_quickshape, R.string.prefs_quickmenu, R.string.gest_fullscreen,
                                R.string.gest_clear, R.string.gest_copy, R.string.gest_layer, R.string.gest_general,
                            )
                            groups.forEachIndexed { i, r -> SoftChip(selected = gesture == i, onClick = { gesture = i }, label = { Text(stringResource(r)) }) }
                        }
                        when (gesture) {
                            0 -> {
                                NoteRow(R.string.gest_note_eyedropper)
                                SoonRow(R.string.gest_switch_touch, R.string.gest_hold_delay)
                            }
                            1 -> {
                                NoteRow(R.string.gest_note_quickshape)
                                SoonRow(R.string.gest_hold_shape)
                            }
                            2 -> SoonRow(R.string.prefs_quickmenu)
                            3 -> SoonRow(R.string.gest_fullscreen_gesture)
                            4 -> SoonRow(R.string.gest_clear_gesture)
                            5 -> SoonRow(R.string.gest_copy_gesture)
                            6 -> SoonRow(R.string.gest_layer_touch)
                            else -> {
                                SwitchRow(stringResource(R.string.view_two_finger), editor.twoFingerRotate) { editor.toggleTwoFingerRotate() }
                                NoteRow(R.string.gest_note_undo)
                                SoonRow(
                                    R.string.prefs_disable_touch, R.string.prefs_disable_undo, R.string.gest_smudge,
                                    R.string.gest_erase, R.string.gest_reset,
                                )
                            }
                        }
                    }
                    else -> SoonRow(R.string.prefs_advanced, R.string.prefs_permissions)
                }
            }
        },
        confirmButton = { SoftButton(onClick = onClose) { Text(stringResource(R.string.common_done)) } },
    )
}
