package com.azizov.hamyon.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.azizov.hamyon.R
import com.azizov.hamyon.logic.AppCalendar
import com.azizov.hamyon.logic.Period
import com.azizov.hamyon.logic.PeriodMode
import com.azizov.hamyon.ui.format.periodTitle
import com.azizov.hamyon.ui.theme.HamyonTheme
import java.time.Instant
import java.time.ZoneOffset

@Composable
fun periodModeTitle(mode: PeriodMode): String = stringResource(
    when (mode) {
        PeriodMode.Week -> R.string.period_week
        PeriodMode.Month -> R.string.period_month
        PeriodMode.Year -> R.string.period_year
        PeriodMode.All -> R.string.period_all
        PeriodMode.Custom -> R.string.period_custom
    },
)

/** Переключатель периода: стрелки по бокам, период посередине, меню недели, месяца, года и всего времени. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodBar(
    period: Period,
    onChange: (Period) -> Unit,
    modifier: Modifier = Modifier,
    /** Дата последней записи на экране: стрелка ведёт дальше сегодняшнего дня до неё. */
    latest: Instant? = null,
) {
    val context = LocalContext.current
    val c = HamyonTheme.colors
    val calendar = AppCalendar.current
    var menu by remember { mutableStateOf(false) }
    var choosingDates by remember { mutableStateOf(false) }
    val end = period.range(calendar).end
    val atNow = period.mode == PeriodMode.All || (end > Instant.now() && (latest == null || latest < end))

    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        CircleButton(com.azizov.hamyon.ui.format.Glyphs.Left, stringResource(R.string.period_previous), enabled = period.mode != PeriodMode.All) {
            onChange(period.shifted(-1, calendar))
        }
        Row(
            Modifier
                .clip(CircleShape)
                .background(c.card)
                .border(BorderStroke(1.dp, c.stroke), CircleShape)
                .clickable { menu = true }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(periodTitle(context, period), fontWeight = FontWeight.SemiBold)
            androidx.compose.material3.Icon(com.azizov.hamyon.ui.format.Glyphs.Down, contentDescription = null, tint = c.note, modifier = Modifier.padding(start = 6.dp).size(16.dp))
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                PeriodMode.entries.filter { it != PeriodMode.Custom }.forEach { mode ->
                    DropdownMenuItem(
                        text = { Text(periodModeTitle(mode)) },
                        onClick = { menu = false; onChange(Period(mode, Instant.now())) },
                    )
                }
                DropdownMenuItem(text = { Text(stringResource(R.string.period_custom)) }, onClick = { menu = false; choosingDates = true })
                if (!period.isCurrent(Instant.now(), calendar) && period.mode != PeriodMode.All && period.mode != PeriodMode.Custom) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.period_back_to_current)) },
                        onClick = { menu = false; onChange(Period(period.mode, Instant.now())) },
                    )
                }
            }
        }
        CircleButton(com.azizov.hamyon.ui.format.Glyphs.Right, stringResource(R.string.period_next), enabled = !atNow) {
            onChange(period.shifted(1, calendar))
        }
    }

    if (choosingDates) {
        val state = rememberDateRangePickerState()
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = { choosingDates = false },
            confirmButton = {
                TextButton(
                    enabled = state.selectedStartDateMillis != null,
                    onClick = {
                        val start = state.selectedStartDateMillis
                        val end = state.selectedEndDateMillis ?: start
                        if (start != null && end != null) {
                            // Выбор возвращает полночь по UTC; переводим в дни по календарю приложения.
                            fun day(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay(calendar.zone).toInstant()
                            onChange(Period.custom(day(start), day(end), calendar))
                        }
                        choosingDates = false
                    },
                ) { Text(stringResource(R.string.show)) }
            },
            dismissButton = { TextButton(onClick = { choosingDates = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DateRangePicker(state = state, modifier = Modifier.padding(bottom = 8.dp)) }
    }
}

/** Круглая кнопка со значком, как `CircleIconButton` на iPhone. Выключенная бледнеет. */
@Composable
fun CircleButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val c = HamyonTheme.colors
    androidx.compose.foundation.layout.Box(
        Modifier.size(44.dp)
            .alpha(if (enabled) 1f else 0.3f)
            .clip(CircleShape)
            .background(c.card)
            .border(BorderStroke(1.dp, c.stroke), CircleShape)
            .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { androidx.compose.material3.Icon(icon, contentDescription = label) }
}
