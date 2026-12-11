package com.android.messaging.ui.common.components.participant

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParticipantAvatarColorTest {

    @Test
    fun participantColorSeed_ignoresWhitespaceForSameDestination() {
        assertEquals(
            participantColorSeed(normalizedDestination = "+31612345678"),
            participantColorSeed(normalizedDestination = "+31 6 1234 5678"),
        )
    }

    @Test
    fun participantColorSeed_returnsNullForBlankDestination() {
        assertNull(participantColorSeed(normalizedDestination = null))
        assertNull(participantColorSeed(normalizedDestination = "   "))
    }

    @Test
    fun participantAvatarToneColors_areThoseOfTheSchemeAndStableForSeed() {
        val scheme = lightColorScheme()
        val seeds = (0 until 200).map { "+1555010${it.toString().padStart(4, '0')}" }
        val colors = seeds.map { participantAvatarToneColors(it, scheme) }

        assertEquals(colors, seeds.map { participantAvatarToneColors(it, scheme) })
        assertEquals(
            setOf(scheme.primaryContainer, scheme.secondaryContainer, scheme.tertiaryContainer),
            colors.map { it.background }.toSet(),
        )
    }

    @Test
    fun participantAvatarToneColors_followTheTheme() {
        val seed = "dest:+31612345678"
        val light = participantAvatarToneColors(seed, lightColorScheme())
        val dark = participantAvatarToneColors(seed, darkColorScheme())

        assertNotEquals(light.background, dark.background)
        assertNotEquals(light.content, dark.content)
    }

    @Test
    fun participantAvatarToneIndex_isStableAndOneOfThree() {
        val seeds = (0 until 200).map { "+1555010${it.toString().padStart(4, '0')}" }
        val tones = seeds.map(::participantAvatarToneIndex)
        org.junit.Assert.assertTrue(tones.all { it in 0..2 })
        org.junit.Assert.assertEquals(tones, seeds.map(::participantAvatarToneIndex))
        org.junit.Assert.assertEquals("all three tones are used", setOf(0, 1, 2), tones.toSet())
    }
}
