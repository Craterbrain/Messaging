package com.android.messaging.ui.conversationsettings.common

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.plait.design.PlaitVector
import app.plait.design.m3.TileIconButton
import com.android.messaging.R
import com.android.messaging.ui.common.components.participant.ParticipantAvatar
import com.android.messaging.ui.common.components.participant.participantAvatarLabel
import com.android.messaging.ui.common.components.participant.participantColorSeed
import com.android.messaging.ui.conversationsettings.screen.model.ParticipantUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ConversationSettingsTopAppBar(
    title: String,
    participant: ParticipantUiState?,
    onNavigateBack: () -> Unit,
    collapseProgress: () -> Float = { 1f },
) {
    TopAppBar(
        title = {
            Row(
                modifier = Modifier.padding(end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val isBlocked = participant?.isBlocked == true

                ParticipantAvatar(
                    avatarUri = participant?.avatarUri.takeUnless { isBlocked },
                    modifier = Modifier
                        .size(32.dp)
                        .graphicsLayer {
                            val scale = collapseProgress()
                            scaleX = scale
                            scaleY = scale
                        },
                    fallbackIcon = when {
                        isBlocked -> PlaitVector.Block
                        participant == null -> PlaitVector.People
                        else -> PlaitVector.Person
                    },
                    fallbackSize = 20.dp,
                    fallbackLabel = participantAvatarLabel(
                        source = participant?.displayName,
                    ).takeUnless { isBlocked },
                    colorSeedCode = participantColorSeed(
                        normalizedDestination = participant?.normalizedDestination,
                    ),
                )

                Spacer(modifier = Modifier.width(12.dp))

                CollapsedTitle(
                    title = title,
                    collapseProgress = collapseProgress,
                )
            }
        },
        navigationIcon = {
            TileIconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = PlaitVector.Back,
                    contentDescription = stringResource(R.string.back),
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
        ),
    )
}

@Composable
private fun CollapsedTitle(
    title: String,
    collapseProgress: () -> Float,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.alpha(alpha = collapseProgress()),
    )
}
