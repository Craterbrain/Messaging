package com.android.messaging.plait.schedule

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.SharedPreferences
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.android.messaging.R
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ScheduleDialog(
    conversationId: String,
    canSchedule: Boolean,
    onSchedule: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pending = rememberScheduledMessages(conversationId)

    fun submit(at: ZonedDateTime) {
        val millis = at.toInstant().toEpochMilli()
        if (millis <= System.currentTimeMillis()) {
            Toast.makeText(context, R.string.plait_schedule_future, Toast.LENGTH_SHORT).show()
            return
        }
        onSchedule(millis)
        onDismiss()
    }

    val now = ZonedDateTime.now()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.plait_schedule_title)) },
        text = {
            Column(Modifier.heightIn(max = 350.dp).verticalScroll(rememberScrollState())) {
                if (canSchedule) {
                    quickTimes(now).forEach { option ->
                        TextButton(onClick = { submit(option.at) }) {
                            Text(option.at.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)))
                        }
                    }
                    TextButton(onClick = {
                        DatePickerDialog(context, { _, year, month, day ->
                            val date = LocalDate.of(year, month + 1, day)
                            TimePickerDialog(context, { _, hour, minute ->
                                submit(date.atTime(hour, minute).atZone(ZoneId.systemDefault()))
                            }, now.hour, now.minute, DateFormat.is24HourFormat(context)).show()
                        }, now.year, now.monthValue - 1, now.dayOfMonth).apply {
                            datePicker.minDate = System.currentTimeMillis()
                        }.show()
                    }) { Text(stringResource(R.string.plait_schedule_choose)) }
                } else {
                    Text(stringResource(R.string.plait_schedule_text_only))
                }
                if (pending.isNotEmpty()) {
                    Text(stringResource(R.string.plait_schedule_pending), style = MaterialTheme.typography.titleSmall)
                }
                pending.forEach { message ->
                    Text(message.text.ifBlank { message.subject }, maxLines = 2)
                    Text(java.text.DateFormat.getDateTimeInstance().format(Date(message.sendAtMillis)),
                        style = MaterialTheme.typography.bodySmall)
                    if (message.failed) Text(stringResource(R.string.plait_schedule_retry_status))
                    Row {
                        if (message.failed) {
                            TextButton(onClick = {
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        runCatching { ScheduledSend.retry(context, message.id) }
                                    }
                                    if (result.isFailure) {
                                        Toast.makeText(context, R.string.plait_schedule_failed, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }) { Text(stringResource(R.string.plait_schedule_retry)) }
                        }
                        TextButton(onClick = {
                            scope.launch(Dispatchers.IO) { ScheduledSend.cancel(context, message.id) }
                        }) { Text(stringResource(R.string.plait_schedule_remove)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
    )
}


@Composable
internal fun ScheduledMessagesSummary(conversationId: String, onOpen: () -> Unit) {
    val messages = rememberScheduledMessages(conversationId)
    val next = messages.firstOrNull() ?: return
    val time = java.text.DateFormat.getDateTimeInstance(
        java.text.DateFormat.SHORT, java.text.DateFormat.SHORT,
    ).format(Date(next.sendAtMillis))
    val label = when {
        messages.any { it.failed } -> stringResource(R.string.plait_schedule_retry_status)
        messages.size == 1 -> stringResource(R.string.plait_schedule_next, time)
        else -> stringResource(R.string.plait_schedule_pending)
    }
    TextButton(onClick = onOpen, modifier = Modifier.fillMaxWidth()) { Text(label, maxLines = 2) }
}

@Composable
private fun rememberScheduledMessages(conversationId: String): List<ScheduledMessage> {
    val context = LocalContext.current
    var pending by remember(conversationId) {
        mutableStateOf(ScheduledSend.forConversation(context, conversationId))
    }
    DisposableEffect(context, conversationId) {
        val prefs = ScheduledSend.prefs(context)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            pending = ScheduledSend.forConversation(context, conversationId)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        pending = ScheduledSend.forConversation(context, conversationId)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    return pending
}
