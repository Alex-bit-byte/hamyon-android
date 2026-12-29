package com.azizov.hamyon.ui.components

import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import com.azizov.hamyon.ui.format.Glyphs
import androidx.compose.material3.Icon
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.ui.theme.HamyonTheme
import java.time.Instant
import java.time.ZoneOffset

/** Строка формы: значок, подпись и значение; нажатие открывает выбор. */
@Composable
fun PickerRow(title: String, value: String, modifier: Modifier = Modifier, icon: (@Composable () -> Unit)? = null, expanded: Boolean? = null, vertical: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 48.dp).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        icon?.invoke()
        Text(title, Modifier.weight(0.5f))
        Text(
            value, Modifier.weight(0.5f), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
            overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.End,
        )
        // У раскрывающихся строк стрелка поворачивается вниз, когда строка открыта.
        val chevron = when {
            vertical && expanded == true -> Icons.Rounded.ExpandLess
            vertical || expanded == true -> Glyphs.Down
            else -> Glyphs.Right
        }
        Icon(chevron, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Выбор из списка в выпадающем меню. */
@Composable
fun <T> DropdownRow(
    title: String,
    value: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
) {
    var open by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().clickable { open = true }.heightIn(min = 48.dp).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        icon?.invoke()
        Text(title, Modifier.weight(1f))
        // Меню открывается у значения, справа.
        androidx.compose.foundation.layout.Box {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(value, Modifier.widthIn(max = 180.dp), color = HamyonTheme.colors.accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Icons.Rounded.UnfoldMore, contentDescription = null, tint = HamyonTheme.colors.accent, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { (key, label) ->
                    DropdownMenuItem(text = { Text(label) }, onClick = { open = false; onSelect(key) })
                }
            }
        }
    }
}

/** Календарь и время одним куском: два нажатия, дата и время. */
@Composable
fun DateTimeRows(value: Instant, onChange: (Instant) -> Unit, withTime: Boolean = true) {
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }
    PickerRow(stringResource(R.string.date_label), com.azizov.hamyon.ui.format.shortDate(value)) { pickingDate = true }
    if (withTime) PickerRow(stringResource(R.string.time_label), com.azizov.hamyon.ui.format.timeOfDay(value)) { pickingTime = true }
    if (pickingDate) DatePick(value, onChange) { pickingDate = false }
    if (pickingTime) TimePick(value, onChange) { pickingTime = false }
}

/** Дата и время одной строкой, двумя кнопками справа, как `DatePicker` в форме на iPhone. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun DateTimePills(value: Instant, onChange: (Instant) -> Unit) {
    var pickingDate by remember { mutableStateOf(false) }
    var pickingTime by remember { mutableStateOf(false) }
    val fill = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    @Composable
    fun pill(text: String, onClick: () -> Unit) = androidx.compose.foundation.layout.Box(
        Modifier.clip(androidx.compose.foundation.shape.CircleShape).background(fill).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
    ) { Text(text, maxLines = 1) }
    // На узком экране и крупном шрифте кнопки уходят на вторую строку.
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f).heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Glyphs.Calendar, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(stringResource(R.string.date_label), maxLines = 1)
        }
        pill(com.azizov.hamyon.ui.format.shortDate(value)) { pickingDate = true }
        pill(com.azizov.hamyon.ui.format.timeOfDay(value)) { pickingTime = true }
    }
    if (pickingDate) DatePick(value, onChange) { pickingDate = false }
    if (pickingTime) TimePick(value, onChange) { pickingTime = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePick(value: Instant, onChange: (Instant) -> Unit, onDone: () -> Unit) {
    val calendar = AppCalendar.current
    val zoned = calendar.at(value)
    val state = rememberDatePickerState(initialSelectedDateMillis = zoned.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onDone,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { ms ->
                    val day = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                    onChange(day.atTime(zoned.toLocalTime()).atZone(calendar.zone).toInstant())
                }
                onDone()
            }) { Text(stringResource(R.string.done)) }
        },
        dismissButton = { TextButton(onClick = onDone) { Text(stringResource(R.string.cancel)) } },
    ) { DatePicker(state) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePick(value: Instant, onChange: (Instant) -> Unit, onDone: () -> Unit) {
    val zoned = AppCalendar.current.at(value)
    val state = rememberTimePickerState(zoned.hour, zoned.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDone,
        confirmButton = {
            TextButton(onClick = {
                onChange(zoned.withHour(state.hour).withMinute(state.minute).withSecond(0).withNano(0).toInstant())
                onDone()
            }) { Text(stringResource(R.string.done)) }
        },
        dismissButton = { TextButton(onClick = onDone) { Text(stringResource(R.string.cancel)) } },
        text = { TimePicker(state) },
    )
}

/** Только дата. */
@Composable
fun DateRow(title: String, value: Instant, notBefore: Instant? = null, onChange: (Instant) -> Unit) = DateRowImpl(title, value, notBefore, onChange)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateRowImpl(title: String, value: Instant, notBefore: Instant?, onChange: (Instant) -> Unit) {
    val calendar = AppCalendar.current
    var picking by remember { mutableStateOf(false) }
    val zoned = calendar.at(value)
    PickerRow(title, com.azizov.hamyon.ui.format.shortDate(value)) { picking = true }
    if (picking) {
        val earliest = notBefore?.let { calendar.at(it).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() } ?: Long.MIN_VALUE
        val state = rememberDatePickerState(
            initialSelectedDateMillis = zoned.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : androidx.compose.material3.SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= earliest
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        val day = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        onChange(day.atTime(zoned.toLocalTime()).atZone(calendar.zone).toInstant())
                    }
                    picking = false
                }) { Text(stringResource(R.string.done)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state) }
    }
}

@Composable
fun FormSection(modifier: Modifier = Modifier, title: String? = null, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (title != null) SectionHeader(title)
        Card(Modifier.fillMaxWidth(), padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 2.dp)) { DividedColumn(content) }
    }
}

@Composable
fun accent() = HamyonTheme.colors.accent

