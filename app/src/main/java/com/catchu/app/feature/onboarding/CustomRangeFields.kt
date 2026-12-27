package com.catchu.app.feature.onboarding

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.catchu.app.R
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** Which end of the range the time picker is open for. */
private enum class RangeEnd { From, Until }

/** The hours of [Availability.Custom]: two buttons that each open a time picker. */
@Composable
internal fun CustomRangeFields(range: TimeRange, onChange: (TimeRange) -> Unit) {
    var editing by rememberSaveable { mutableStateOf<RangeEnd?>(null) }
    val formatter = rememberTimeFormatter()
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { editing = RangeEnd.From }, modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.availability_from, formatter.format(range.from)))
            }
            OutlinedButton(onClick = { editing = RangeEnd.Until }, modifier = Modifier.weight(1f)) {
                Text(text = stringResource(R.string.availability_until, formatter.format(range.until)))
            }
        }
        if (!range.isValid) StepError(message = stringResource(R.string.availability_same_time))
    }
    when (editing) {
        RangeEnd.From -> TimeDialog(
            title = R.string.availability_from_title,
            initial = range.from,
            onConfirm = {
                onChange(range.copy(from = it))
                editing = null
            },
            onDismiss = { editing = null }
        )
        RangeEnd.Until -> TimeDialog(
            title = R.string.availability_until_title,
            initial = range.until,
            onConfirm = {
                onChange(range.copy(until = it))
                editing = null
            },
            onDismiss = { editing = null }
        )
        null -> Unit
    }
}

/** A clock face in a dialog, in the 12- or 24-hour format the user chose for the phone. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(
    @StringRes title: Int,
    initial: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = is24Hour)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }) {
                Text(text = stringResource(R.string.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.action_cancel)) }
        },
        title = { Text(text = stringResource(title)) },
        text = { TimePicker(state = state) }
    )
}

/** Formats a time as the phone shows it, such as 6:00 PM or 18:00. */
@Composable
private fun rememberTimeFormatter(): DateTimeFormatter {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, is24Hour) {
        val pattern = DateFormat.getBestDateTimePattern(locale, if (is24Hour) "Hm" else "hm")
        DateTimeFormatter.ofPattern(pattern, locale)
    }
}
