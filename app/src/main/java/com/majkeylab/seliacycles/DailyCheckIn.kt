package com.majkeylab.seliacycles

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate

private val MENOPAUSE_SYMPTOMS = listOf(Symptom.HOT_FLASHES, Symptom.NIGHT_SWEATS, Symptom.INSOMNIA, Symptom.BRAIN_FOG)

/** The user's most frequent recent symptoms first, then the ones that fit the life situation. */
internal fun quickSymptoms(
    logs: List<DayLog>,
    today: LocalDate,
    situation: LifeSituation = LifeSituation.REGULAR_CYCLES,
    count: Int = 4,
): List<Symptom> {
    val used = recent(logs, today).flatMap(DayLog::symptoms).groupingBy { it }.eachCount()
    val usual = if (situation == LifeSituation.PERIMENOPAUSE || situation == LifeSituation.MENOPAUSE) MENOPAUSE_SYMPTOMS else emptyList()
    return (usual + Symptom.entries).distinct().sortedByDescending { used[it] ?: 0 }.take(count)
}

/** The user's own symptoms, most frequent first. */
internal fun knownTags(logs: List<DayLog>, today: LocalDate, count: Int): List<String> =
    recent(logs, today).flatMap(DayLog::tags).groupingBy { it }.eachCount().entries
        .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).take(count).map { it.key }

private fun recent(logs: List<DayLog>, today: LocalDate): List<DayLog> {
    val since = today.minusDays(180)
    return logs.filter { it.day in since..today }
}

/** One-tap entries for [day]. The rows follow the life situation and the goal chosen in Settings. */
@Composable
internal fun DailyCheckIn(state: AppState, day: LocalDate, onQuickLog: ((DayLog) -> DayLog) -> Unit, onMore: () -> Unit) {
    val saved = state.logsByDay[day]
    val profile = state.backup.settings.profile
    // Show the tap at once. A failed save raises a message, which drops this draft for the stored entry.
    var log by remember(day, saved, state.message) { mutableStateOf(saved ?: DayLog(day)) }
    fun change(edit: (DayLog) -> DayLog) {
        log = edit(log)
        onQuickLog(edit)
    }
    var expanded by rememberSaveable(day) { mutableStateOf(false) }
    val symptoms = state.content.suggestedSymptoms
    val tags = state.content.suggestedTags.take(if (expanded) 8 else 3)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SectionLabel(Icons.Outlined.SentimentSatisfied, if (day == state.referenceDate) R.string.check_in_title else R.string.check_in_past)
            }
            TextButton(onClick = onMore, modifier = Modifier.weight(0.9f, fill = false)) {
                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.more_details))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            moodLabels.forEach { choice ->
                val selected = log.mood == choice.value
                Column(
                    Modifier.weight(1f).heightIn(min = 64.dp).clip(RoundedCornerShape(16.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
                        .toggleable(selected, role = Role.Checkbox) { chosen ->
                            change { it.copy(mood = choice.value.takeIf { chosen }) }
                        }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                    choice.icon?.let { Icon(it, contentDescription = null, tint = color, modifier = Modifier.size(28.dp)) }
                    Text(stringResource(choice.label), color = color, style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (profile.lifeSituation == LifeSituation.HORMONAL_CONTRACEPTION || log.contraception != null) {
            ChoiceRow(R.string.contraception_tracker, contraceptionStatusLabels, log.contraception, Icons.Outlined.Medication) { status ->
                val value = status.takeUnless { it == log.contraception }
                change { it.copy(contraception = value) }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (log.bleeding) flowLabels.forEach { choice ->
                QuickChip(stringResource(choice.label), choice.icon, log.flow == choice.value) { selected ->
                    val flow = if (selected) Flow.UNKNOWN else choice.value
                    change { if (it.bleeding) it.copy(flow = flow) else it }
                }
            }
            symptomLabels.filter { expanded || it.value in symptoms || it.value in log.symptoms }.forEach { choice ->
                QuickChip(stringResource(choice.label), choice.icon, choice.value in log.symptoms) { selected ->
                    change { it.copy(symptoms = if (selected) it.symptoms - choice.value else it.symptoms + choice.value) }
                }
            }
            (tags + log.tags).distinct().forEach { tag ->
                QuickChip(tag, Icons.Outlined.Label, tag in log.tags, enabled = tag in log.tags || log.tags.size < DayLog.MAX_TAGS) { selected ->
                    change { if (selected) it.copy(tags = it.tags - tag) else if (it.tags.size < DayLog.MAX_TAGS) it.copy(tags = it.tags + tag) else it }
                }
            }
        }
        if (state.showFertility && profile.goal == TrackingGoal.TRYING_TO_CONCEIVE) {
            ChoiceRow(R.string.ovulation_test, testResultLabels, log.ovulationTest, Icons.Outlined.WbSunny) { result ->
                val value = result.takeUnless { it == log.ovulationTest }
                change { it.copy(ovulationTest = value) }
            }
        }
        if (log.tags.size == DayLog.MAX_TAGS) Text(stringResource(R.string.quick_symptom_limit),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = { expanded = !expanded }) {
            Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(if (expanded) R.string.quick_show_less else R.string.quick_show_all))
        }
    }
}

@Composable
private fun QuickChip(label: String, icon: ImageVector?, selected: Boolean, enabled: Boolean = true, onToggle: (Boolean) -> Unit) {
    FilterChip(
        selected = selected,
        enabled = enabled,
        onClick = { onToggle(selected) },
        label = { Text(label) },
        leadingIcon = icon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(18.dp)) } },
    )
}
