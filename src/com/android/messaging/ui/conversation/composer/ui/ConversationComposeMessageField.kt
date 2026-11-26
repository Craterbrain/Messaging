package com.android.messaging.ui.conversation.composer.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.dp
import com.android.messaging.R
import com.android.messaging.domain.conversation.usecase.draft.model.ConversationDraftSendProtocol
import com.android.messaging.ui.conversation.CONVERSATION_MMS_INDICATOR_TEST_TAG

internal fun conversationComposeMmsSlot(
    sendProtocol: ConversationDraftSendProtocol,
): (@Composable () -> Unit)? {
    return when (sendProtocol) {
        ConversationDraftSendProtocol.MMS -> {
            {
                MmsIndicator()
            }
        }

        ConversationDraftSendProtocol.SMS -> null
    }
}

@Composable
internal fun MmsIndicator() {
    Text(
        modifier = Modifier
            .padding(end = 12.dp)
            .clearAndSetSemantics {
                testTag = CONVERSATION_MMS_INDICATOR_TEST_TAG
            },
        text = stringResource(id = R.string.mms_text),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.tertiary,
    )
}

@Composable
internal fun ConversationComposeAttachmentMenu(
    modifier: Modifier = Modifier,
    enabled: Boolean,
    isAudioRecordActionEnabled: Boolean,
    onContactAttachClick: () -> Unit,
    onMediaPickerClick: () -> Unit,
    onAudioAttachClick: () -> Unit,
    onAttachContentUris: (List<String>) -> Unit = {},
    onAppendMessageText: (String) -> Unit = {},
    onScheduleClick: (() -> Unit)? = null,
) {
    val hapticFeedback = LocalHapticFeedback.current
    var isExpanded by rememberSaveable {
        mutableStateOf(value = false)
    }
    // PlaitOS: the pickers' launchers live here, with the button, so their results arrive after the sheet closed
    val launchers = rememberAttachLaunchers(
        onAttachContentUris = onAttachContentUris,
        onAppendMessageText = onAppendMessageText,
    )

    Box(
        modifier = modifier,
    ) {
        IconButton(
            onClick = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                isExpanded = true
            },
            enabled = enabled,
        ) {
            Icon(
                imageVector = Icons.Rounded.AddCircleOutline,
                contentDescription = stringResource(
                    id = R.string.attachMediaButtonContentDescription,
                ),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // PlaitOS: the attach sheet (the unified look's attach grid) in place of the small dropdown menu; inside the box,
        // so it anchors to the button
        if (isExpanded) {
            ConversationAttachSheet(
                showSchedule = onScheduleClick != null,
                isAudioRecordActionEnabled = isAudioRecordActionEnabled,
                onDismiss = { isExpanded = false },
                onAction = { action ->
                    when (action) {
                        AttachAction.Gallery -> onMediaPickerClick()
                        AttachAction.Camera -> launchers.takePhoto()
                        AttachAction.Voice -> onAudioAttachClick()
                        AttachAction.Contact -> onContactAttachClick()
                        AttachAction.Files -> launchers.pickMedia(arrayOf("image/*", "video/*"))
                        AttachAction.Gifs -> launchers.selectGif()
                        AttachAction.Stickers -> launchers.selectSticker()
                        AttachAction.Location -> launchers.shareLocation()
                        AttachAction.Notes -> launchers.pickNote()
                        AttachAction.Schedule -> onScheduleClick?.invoke()
                        AttachAction.SelfieGif -> launchers.selfieGif()
                    }
                },
            )
        }
    }
}
