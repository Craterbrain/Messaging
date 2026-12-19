package com.android.messaging.ui.common.components.participant

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private const val FNV_OFFSET_BASIS = -0x7ee3623b
private const val FNV_PRIME = 0x01000193

internal data class ParticipantAvatarFallbackColors(
    val background: Color,
    val content: Color,
)

@Composable
internal fun resolvedFallbackColors(
    colorSeedCode: String?,
    isSelected: Boolean,
): ParticipantAvatarFallbackColors {
    val colorScheme = MaterialTheme.colorScheme

    return when {
        isSelected -> ParticipantAvatarFallbackColors(
            background = colorScheme.primary,
            content = colorScheme.onPrimary,
        )

        colorSeedCode.isNullOrBlank() -> ParticipantAvatarFallbackColors(
            background = colorScheme.primaryContainer,
            content = colorScheme.onPrimaryContainer,
        )

        else -> participantAvatarToneColors(
            colorSeedCode = colorSeedCode,
            colorScheme = colorScheme,
        )
    }
}

/**
 * PlaitOS: people get one of the three avatar tones every PlaitOS app uses (plait-design PlaitAvatar): primary, secondary
 * or tertiary container, chosen by the stable seed, never a random hue. On screen and in notifications alike.
 */
internal fun participantAvatarToneColors(
    colorSeedCode: String,
    colorScheme: ColorScheme,
): ParticipantAvatarFallbackColors {
    return when (participantAvatarToneIndex(colorSeedCode = colorSeedCode)) {
        0 -> ParticipantAvatarFallbackColors(colorScheme.primaryContainer, colorScheme.onPrimaryContainer)
        1 -> ParticipantAvatarFallbackColors(colorScheme.secondaryContainer, colorScheme.onSecondaryContainer)
        else -> ParticipantAvatarFallbackColors(colorScheme.tertiaryContainer, colorScheme.onTertiaryContainer)
    }
}

/** PlaitOS: which of the three avatar tones a seed gets (0, 1 or 2); the same person always the same one. */
internal fun participantAvatarToneIndex(colorSeedCode: String): Int =
    (colorSeedCode.stableHashCode() and Int.MAX_VALUE) % AVATAR_TONE_COUNT

private const val AVATAR_TONE_COUNT = 3

private fun String.stableHashCode(): Int {
    var hash = FNV_OFFSET_BASIS

    forEach { character ->
        hash = hash xor character.code
        hash *= FNV_PRIME
    }

    return hash
}
