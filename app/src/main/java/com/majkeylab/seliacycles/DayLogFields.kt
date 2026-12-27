package com.majkeylab.seliacycles

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.ImportExport
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.PregnantWoman
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** The overview, shortcut menu and editor share the same targets, independent of translated text. */
internal enum class DayField(@param:StringRes val label: Int, val extended: Boolean = false) {
    CONTRACEPTION(R.string.contraception_tracker),
    FLOW(R.string.flow),
    MOOD(R.string.mood),
    SYMPTOMS(R.string.symptoms),
    TAGS(R.string.own_symptoms),
    NOTE(R.string.note),
    SPOTTING(R.string.spotting, true),
    MUCUS(R.string.cervical_mucus, true),
    OVULATION(R.string.ovulation_test, true),
    PREGNANCY(R.string.pregnancy_test, true),
    PAIN(R.string.pain_level, true),
    ENERGY(R.string.energy, true),
    STRESS(R.string.stress, true),
    ACTIVITY(R.string.activity, true),
    MEDICATION(R.string.medication, true),
    WEIGHT(R.string.weight_kg, true),
    TEMPERATURE(R.string.temperature_c, true),
    SLEEP(R.string.sleep_hours, true),
    INTIMACY(R.string.intimacy, true),
    IMPORTED(R.string.imported_details, true),
}

internal val DayField.icon: ImageVector
    get() = when (this) {
        DayField.CONTRACEPTION -> Icons.Outlined.Medication
        DayField.FLOW -> Icons.Outlined.WaterDrop
        DayField.MOOD -> Icons.Outlined.SentimentSatisfied
        DayField.SYMPTOMS -> Icons.Outlined.MonitorHeart
        DayField.TAGS -> Icons.Outlined.Label
        DayField.NOTE -> Icons.AutoMirrored.Outlined.Notes
        DayField.SPOTTING -> Icons.Outlined.WaterDrop
        DayField.MUCUS -> Icons.Outlined.Spa
        DayField.OVULATION -> Icons.Outlined.WbSunny
        DayField.PREGNANCY -> Icons.Outlined.PregnantWoman
        DayField.PAIN -> Icons.Outlined.Healing
        DayField.ENERGY -> Icons.Outlined.Bolt
        DayField.STRESS -> Icons.Outlined.Psychology
        DayField.ACTIVITY -> Icons.AutoMirrored.Outlined.DirectionsWalk
        DayField.MEDICATION -> Icons.Outlined.Medication
        DayField.WEIGHT -> Icons.Outlined.MonitorWeight
        DayField.TEMPERATURE -> Icons.Outlined.Thermostat
        DayField.SLEEP -> Icons.Outlined.Bedtime
        DayField.INTIMACY -> Icons.Outlined.Favorite
        DayField.IMPORTED -> Icons.Outlined.ImportExport
    }

internal data class DayRecord(val field: DayField, val text: String)

internal fun editableDayFields(mode: UiMode, showFertility: Boolean, flow: Boolean, contraception: Boolean): List<DayField> =
    DayField.entries.filter { field ->
        !(field.extended && mode == UiMode.SIMPLE) && when (field) {
            DayField.IMPORTED -> false
            DayField.FLOW -> flow
            DayField.CONTRACEPTION -> contraception
            DayField.MUCUS, DayField.OVULATION, DayField.PREGNANCY -> showFertility
            else -> true
        }
    }

@Composable
internal fun DayLogHeader(
    date: String,
    title: String,
    fields: List<DayField>,
    enabled: Boolean,
    onJump: (DayField) -> Unit,
    onDismiss: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().semantics { paneTitle = title }.padding(start = 24.dp, end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(date, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        Box(Modifier.widthIn(max = 144.dp)) {
            if (LocalDensity.current.fontScale > 1.3f) {
                IconButton(onClick = { expanded = true }, enabled = enabled) {
                    Icon(Icons.Default.ArrowDropDown, contentDescription = stringResource(R.string.log_jump_to))
                }
            } else {
                TextButton(onClick = { expanded = true }, enabled = enabled) {
                    Text(stringResource(R.string.log_jump_to), Modifier.weight(1f, fill = false))
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                fields.forEach { field ->
                    DropdownMenuItem(
                        text = { Text(stringResource(field.label)) },
                        leadingIcon = { Icon(field.icon, contentDescription = null) },
                        onClick = { expanded = false; onJump(field) },
                    )
                }
            }
        }
        IconButton(onClick = onDismiss, enabled = enabled) {
            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.close))
        }
    }
}
