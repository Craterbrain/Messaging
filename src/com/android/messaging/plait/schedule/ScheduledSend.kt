package com.android.messaging.plait.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import java.util.UUID

/**
 * PlaitOS: scheduled messages. Kept in this app's own storage and sent by an exact alarm (set again after a reboot or
 * an app update, see BootAndPackageReplacedReceiver), through the same send path as tapping Send. The phone has to be
 * on at the time.
 */
internal object ScheduledSend {
    /** How late a scheduled message may still go out on its own. */
    const val LATE_LIMIT_MILLIS = 60 * 60 * 1000L

    private const val PREFS = "plait_scheduled_messages"
    private const val KEY = "messages"
    const val ACTION_SEND = "com.android.messaging.plait.SEND_SCHEDULED"
    const val EXTRA_ID = "id"

    private val lock = Any()
    private val dispatching = mutableSetOf<String>()

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun all(context: Context): List<ScheduledMessage> = ScheduledMessageCodec.decode(prefs(context).getString(KEY, null))

    fun forConversation(context: Context, conversationId: String): List<ScheduledMessage> =
        all(context).filter { it.conversationId == conversationId }.sortedBy { it.sendAtMillis }

    fun find(context: Context, id: String): ScheduledMessage? = all(context).firstOrNull { it.id == id }

    /** Schedules [text] (and [subject]) for [conversationId] at [sendAtMillis]; returns the new message. */
    fun add(context: Context, conversationId: String, text: String, subject: String, sendAtMillis: Long, self: String?) {
        require(sendAtMillis > System.currentTimeMillis())
        val message = ScheduledMessage(UUID.randomUUID().toString(), conversationId, text, subject, sendAtMillis,
            selfParticipantId = self)
        check(update(context) { it + message })
        try {
            arm(context, message)
        } catch (e: RuntimeException) {
            cancel(context, message.id)
            throw e
        }
    }

    fun claim(context: Context, id: String): ScheduledMessage? = synchronized(lock) {
        val now = System.currentTimeMillis()
        val message = find(context, id)?.takeIf { !it.failed && it.sendAtMillis <= now }
            ?: return@synchronized null
        // Missed by more than LATE_LIMIT (the phone was off, or Android held the alarm back): not sent on its own
        // hours later ("I'm 5 minutes away" at the wrong time). It stays, marked not sent, for Retry or Cancel.
        if (now - message.sendAtMillis > LATE_LIMIT_MILLIS) {
            markFailed(context, id)
            return@synchronized null
        }
        if (id in dispatching || !markFailed(context, id)) return@synchronized null
        dispatching.add(id)
        message
    }

    fun cancel(context: Context, id: String) = synchronized(lock) {
        disarm(context, id)
        update(context) { list -> list.filterNot { it.id == id } }
    }

    fun finish(context: Context, id: String, queued: Boolean) = synchronized(lock) {
        if (dispatching.remove(id) && queued) {
            update(context) { list -> list.filterNot { it.id == id } }
        }
    }

    fun markFailed(context: Context, id: String) =
        update(context) { list -> list.map { if (it.id == id) it.copy(failed = true) else it } }

    /** Tries a failed one again in a few seconds. */
    fun retry(context: Context, id: String) = synchronized(lock) {
        check(id !in dispatching)
        val retried = find(context, id)?.takeIf { it.failed }?.copy(failed = false, sendAtMillis = System.currentTimeMillis() + 3_000) ?: return@synchronized
        if (update(context) { list -> list.map { if (it.id == id) retried else it } }) {
            try {
                arm(context, retried)
            } catch (e: RuntimeException) {
                markFailed(context, id)
                throw e
            }
        }
    }

    /**
     * After a reboot or an app update alarms are gone: set every waiting one again. Overdue ones fire at once and go
     * out if they are less than [LATE_LIMIT_MILLIS] late; later ones are kept as not sent (see [claim]).
     */
    fun rearmAll(context: Context) = synchronized(lock) {
        all(context).filterNot { it.failed }.forEach { message ->
            try {
                arm(context, message)
            } catch (e: RuntimeException) {
                markFailed(context, message.id)
            }
        }
    }

    private fun update(context: Context, change: (List<ScheduledMessage>) -> List<ScheduledMessage>) = synchronized(lock) {
        val p = prefs(context)
        val next = change(ScheduledMessageCodec.decode(p.getString(KEY, null)))
        p.edit().putString(KEY, ScheduledMessageCodec.encode(next)).commit()
    }

    private fun arm(context: Context, message: ScheduledMessage) {
        val alarms = checkNotNull(context.getSystemService(AlarmManager::class.java))
        val at = maxOf(message.sendAtMillis, System.currentTimeMillis() + 1_000)
        val operation = checkNotNull(operation(context, message.id, PendingIntent.FLAG_UPDATE_CURRENT))
        // USE_EXACT_ALARM is declared, so exact alarms are allowed; fall back to an inexact one if not
        if (alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
        }
    }

    private fun disarm(context: Context, id: String) {
        val operation = operation(context, id, PendingIntent.FLAG_NO_CREATE) ?: return
        context.getSystemService(AlarmManager::class.java)?.cancel(operation)
        operation.cancel()
    }

    private fun operation(context: Context, id: String, flags: Int): PendingIntent? {
        val intent = Intent(context, ScheduledSendReceiver::class.java).setAction(ACTION_SEND).putExtra(EXTRA_ID, id)
            .setData(android.net.Uri.parse("plait-scheduled:$id"))   // one PendingIntent per message
        return PendingIntent.getBroadcast(context, 0, intent, flags or PendingIntent.FLAG_IMMUTABLE)
    }
}
