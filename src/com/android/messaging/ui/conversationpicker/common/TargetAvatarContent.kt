package com.android.messaging.ui.conversationpicker.common

import androidx.compose.ui.graphics.vector.ImageVector
import app.plait.design.PlaitVector
import com.android.messaging.ui.common.components.participant.participantAvatarLabel
import com.android.messaging.ui.common.components.participant.participantColorSeed
import com.android.messaging.ui.conversationpicker.model.TargetUiState

internal data class TargetAvatarContent(
    val fallbackIcon: ImageVector,
    val fallbackLabel: String?,
    val colorSeedCode: String?,
)

internal fun TargetUiState.avatarContent(): TargetAvatarContent {
    val isGroup = this is TargetUiState.Conversation && this.isGroup

    return TargetAvatarContent(
        fallbackIcon = when {
            isGroup -> PlaitVector.People
            else -> PlaitVector.Person
        },
        fallbackLabel = when {
            isGroup -> null
            else -> participantAvatarLabel(source = displayName)
        },
        colorSeedCode = participantColorSeed(normalizedDestination = normalizedDestination),
    )
}
