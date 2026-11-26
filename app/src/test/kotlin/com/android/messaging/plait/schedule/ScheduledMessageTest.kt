package com.android.messaging.plait.schedule

import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class ScheduledMessageTest {
    @Test
    fun preservesMessageStateAndSelectedSim() {
        val saved = listOf(
            ScheduledMessage("one", "conversation", "Hello", "", 1234, selfParticipantId = "sim-two"),
            ScheduledMessage("two", "conversation", "", "Subject", 3210, failed = true),
        )

        assertEquals(saved, ScheduledMessageCodec.decode(ScheduledMessageCodec.encode(saved)))
    }

    @Test
    fun legacyEntriesHaveNoExplicitSim() {
        val legacy = """[{"id":"one","conversationId":"thread","text":"Hi","sendAt":1234}]"""

        assertEquals(listOf(ScheduledMessage("one", "thread", "Hi", "", 1234)), ScheduledMessageCodec.decode(legacy))
    }

    @Test
    fun sundayOptionsDoNotRepeatMonday() {
        val sunday = ZonedDateTime.parse("2026-11-22T17:15:00-06:00[America/Chicago]")

        assertEquals(listOf(QuickTimeKind.Tomorrow), quickTimes(sunday).map { it.kind })
    }
}
