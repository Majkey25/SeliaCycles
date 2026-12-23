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
import androidx.compose.material.icons.outlined.SentimentSatisfied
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate

/** The user's most frequent recent symptoms first, then the default order. */
internal fun quickSymptoms(logs: List<DayLog>, today: LocalDate, count: Int = 4): List<Symptom> {
    val since = today.minusDays(180)
    val used = logs.filter { it.day in since..today }.flatMap(DayLog::symptoms).groupingBy { it }.eachCount()
    return Symptom.entries.sortedByDescending { used[it] ?: 0 }.take(count)
}

@Composable
internal fun DailyCheckIn(state: AppState, onQuickLog: ((DayLog) -> DayLog) -> Unit, onMore: () -> Unit) {
    val today = state.referenceDate
    val saved = state.logsByDay[today]
    // Show the tap at once. A failed save raises a message, which drops this draft for the stored entry.
    var log by remember(today, saved, state.message) { mutableStateOf(saved ?: DayLog(today)) }
    fun change(edit: (DayLog) -> DayLog) {
        log = edit(log)
        onQuickLog(edit)
    }
    val symptoms = remember(state.content, today) { quickSymptoms(state.backup.logs, today) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionLabel(Icons.Outlined.SentimentSatisfied, R.string.check_in_title)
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
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (log.bleeding) flowLabels.forEach { choice ->
                FilterChip(
                    selected = log.flow == choice.value,
                    onClick = {
                        val flow = if (log.flow == choice.value) Flow.UNKNOWN else choice.value
                        change { if (it.bleeding) it.copy(flow = flow) else it }
                    },
                    label = { Text(stringResource(choice.label)) },
                    leadingIcon = choice.icon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(18.dp)) } },
                )
            }
            symptomLabels.filter { it.value in symptoms || it.value in log.symptoms }.forEach { choice ->
                val selected = choice.value in log.symptoms
                FilterChip(
                    selected = selected,
                    onClick = {
                        change { it.copy(symptoms = if (selected) it.symptoms - choice.value else it.symptoms + choice.value) }
                    },
                    label = { Text(stringResource(choice.label)) },
                    leadingIcon = choice.icon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(18.dp)) } },
                )
            }
        }
        TextButton(onClick = onMore) {
            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.more_details))
        }
    }
}
