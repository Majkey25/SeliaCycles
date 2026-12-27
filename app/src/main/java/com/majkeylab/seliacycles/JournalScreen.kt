package com.majkeylab.seliacycles

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

@Composable
internal fun JournalButton(
    state: AppState,
    onOpenDay: (LocalDate) -> Unit,
    month: YearMonth? = null,
    filters: Set<TrackerFilter> = emptySet(),
) {
    var open by remember { mutableStateOf(false) }
    val count = remember(state.content, month, filters) {
        month?.let { journalCount(state.logsByDay, it, filters) }
    }
    TextButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null)
        Text(if (count == null) stringResource(R.string.journal_search_action) else stringResource(R.string.journal_month, count),
            Modifier.padding(horizontal = 10.dp), style = MaterialTheme.typography.titleSmall)
        Icon(Icons.Outlined.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
    }
    if (open) Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Box(Modifier.safeDrawingPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
                JournalScreen(state, month, filters, onOpenDay) { open = false }
            }
        }
    }
}

@Composable
private fun JournalScreen(
    state: AppState,
    initialMonth: YearMonth?,
    initialFilters: Set<TrackerFilter>,
    onOpenDay: (LocalDate) -> Unit,
    close: () -> Unit,
) {
    val locale = currentLocale()
    val dates = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
    val labels = symptomLabels.associate { it.value to stringResource(it.label) }
    val available = state.content.trackerFilters
    // Keep searches in the open window only. They can include private notes.
    var query by remember { mutableStateOf("") }
    var month by remember { mutableStateOf(initialMonth) }
    var selected by remember { mutableStateOf(initialFilters) }
    val filters = selected.intersect(available.toSet())
    var choosing by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val list = rememberLazyListState()
    var results by remember(state.content, query, filters, month, locale) { mutableStateOf<List<DayLog>?>(null) }
    LaunchedEffect(query, filters, month) { list.scrollToItem(0) }
    LaunchedEffect(state.content, query, filters, month, locale) {
        val search = query
        val period = month
        results = withContext(Dispatchers.Default) {
            journalEntries(state.content.backup.logs, period, filters, search, labels) { ensureActive() }
        }
    }
    Column(Modifier.widthIn(max = 600.dp).fillMaxSize().padding(horizontal = 16.dp)) {
        SheetHeader(R.string.journal, close)
        OutlinedTextField(
            value = query, onValueChange = { query = it.take(128) }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.journal_search), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.journal_clear))
                }
            },
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
        )
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { focus.clearFocus(); choosing = true }, enabled = available.isNotEmpty()) {
                Icon(Icons.Outlined.FilterAlt, stringResource(R.string.calendar_filter))
            }
            initialMonth?.let {
                FilterChip(selected = month != null, onClick = { month = if (month == null) it else null },
                    leadingIcon = { Icon(Icons.Outlined.CalendarMonth, null, Modifier.size(18.dp)) },
                    label = { Text(it.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))) })
            }
            filters.forEach { filter ->
                FilterChip(selected = true, onClick = { selected = filters - filter },
                    trailingIcon = { Icon(Icons.Outlined.Close, null, Modifier.size(16.dp)) },
                    label = { Text(stringResource(trackerFilterLabel(filter))) })
            }
            if (filters.isEmpty() && month == null) Text(stringResource(R.string.journal_all),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val matches = results
        when {
            matches == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
            matches.isEmpty() -> Text(stringResource(R.string.journal_empty), Modifier.padding(vertical = 16.dp))
            else -> {
                Text(stringResource(R.string.journal_count, matches.size), style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 6.dp))
                LazyColumn(state = list) {
                    items(matches, key = { it.day.toEpochDay() }) { log ->
                        JournalRow(log, log.day.format(dates)) { focus.clearFocus(); onOpenDay(log.day) }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
    if (choosing) TrackerFilterSheet(available, filters, { selected = it }, { choosing = false })
}

@Composable
private fun JournalRow(log: DayLog, date: String, onOpen: () -> Unit) {
    val entries = dayRecordLabels(log)
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        val icon = if (log.confirmedBleeding) Icons.Outlined.WaterDrop else entries.firstOrNull()?.field?.icon ?: Icons.AutoMirrored.Outlined.MenuBook
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(date.replaceFirstChar { it.titlecase() }, fontWeight = FontWeight.SemiBold)
            Text(entries.joinToString(" · ") { it.text }, maxLines = 3, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
