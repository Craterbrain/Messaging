package com.android.messaging.plait.schedule

import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

/**
 * PlaitOS: a message waiting to be sent at [sendAtMillis]. Text only for now (a subject counts as text): the draft's
 * attachments live in scratch space the draft may clean up, so scheduling one with attachments is refused.
 * [failed] marks one whose send did not go through; it stays until the person retries or cancels it.
 */
internal data class ScheduledMessage(
    val id: String,
    val conversationId: String,
    val text: String,
    val subject: String,
    val sendAtMillis: Long,
    val failed: Boolean = false,
    val selfParticipantId: String? = null,
)

/** How scheduled messages are stored (one JSON array); anything unreadable is dropped rather than crashing. */
internal object ScheduledMessageCodec {
    fun encode(messages: List<ScheduledMessage>): String =
        JSONArray().apply {
            messages.forEach { m ->
                put(
                    JSONObject()
                        .put("id", m.id)
                        .put("conversationId", m.conversationId)
                        .put("text", m.text)
                        .put("subject", m.subject)
                        .put("sendAt", m.sendAtMillis)
                        .put("failed", m.failed)
                        .put("self", m.selfParticipantId),
                )
            }
        }.toString()

    fun decode(json: String?): List<ScheduledMessage> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            (0 until array.length()).mapNotNull { i ->
                val o = array.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id")
                val conversationId = o.optString("conversationId")
                if (id.isEmpty() || conversationId.isEmpty() || !o.has("sendAt")) return@mapNotNull null
                ScheduledMessage(
                    id = id,
                    conversationId = conversationId,
                    text = o.optString("text"),
                    subject = o.optString("subject"),
                    sendAtMillis = o.getLong("sendAt"),
                    failed = o.optBoolean("failed"),
                    selfParticipantId = o.optString("self").takeIf(String::isNotEmpty),
                )
            }
        }.getOrDefault(emptyList())
    }
}

/** A quick choice in the schedule sheet. */
internal enum class QuickTimeKind { LaterToday, Tomorrow, NextMonday }

internal data class QuickTime(val kind: QuickTimeKind, val at: ZonedDateTime)

/**
 * The quick choices for [now]: later today at 6 PM (only while that is at least an hour away), tomorrow at 8 AM, and
 * Monday at 8 AM (left out when tomorrow already is Monday). Times are in [now]'s zone.
 */
internal fun quickTimes(now: ZonedDateTime): List<QuickTime> {
    val evening = LocalTime.of(18, 0)
    val morning = LocalTime.of(8, 0)
    val result = mutableListOf<QuickTime>()
    val today6pm = now.with(evening).withSecond(0).withNano(0)
    if (!today6pm.isBefore(now.plusHours(1))) result += QuickTime(QuickTimeKind.LaterToday, today6pm)
    val tomorrow = now.toLocalDate().plusDays(1)
    result += QuickTime(QuickTimeKind.Tomorrow, tomorrow.atTime(morning).atZone(now.zone))
    if (tomorrow.dayOfWeek != DayOfWeek.MONDAY) {
        val monday = now.toLocalDate().with(TemporalAdjusters.next(DayOfWeek.MONDAY))
        result += QuickTime(QuickTimeKind.NextMonday, monday.atTime(morning).atZone(now.zone))
    }
    return result
}
