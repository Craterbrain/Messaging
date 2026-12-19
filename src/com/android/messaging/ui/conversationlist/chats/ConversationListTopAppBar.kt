package com.android.messaging.ui.conversationlist.chats

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.plait.design.PlaitVector
import app.plait.design.m3.TileIconButton
import com.android.messaging.R
import com.android.messaging.ui.conversationlist.chats.model.ConversationListAction as Action
import com.android.messaging.ui.core.MessagingPreviewTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ConversationListTopAppBar(
    hasBlockedParticipants: Boolean,
    isDebugEnabled: Boolean,
    onAction: (Action) -> Unit,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        modifier = modifier,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        title = {
            Text(
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    onAction(Action.ScrollToTopClicked)
                },
                // PlaitOS: the app's name with its installed version after it, smaller and muted, as on every
                // PlaitOS app's root screen
                text = appTitleWithVersion(stringResource(R.string.app_name)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        actions = {
            IconButton(onClick = { onAction(Action.SearchClicked) }) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.conversation_list_search),
                )
            }

            ConversationListOverflowMenu(
                hasBlockedParticipants = hasBlockedParticipants,
                isDebugEnabled = isDebugEnabled,
                onAction = onAction,
            )
            TileIconButton(onClick = { onAction(Action.SettingsClicked) }) {
                Icon(PlaitVector.Settings, stringResource(R.string.action_settings))
            }
        },
    )
}

@Composable
private fun ConversationListOverflowMenu(
    hasBlockedParticipants: Boolean,
    isDebugEnabled: Boolean,
    onAction: (Action) -> Unit,
) {
    OverflowMenu { dismiss ->
        OverflowMenuItem(
            labelResId = R.string.action_menu_show_archived,
            onClick = {
                onAction(Action.ArchivedConversationsClicked)
                dismiss()
            },
        )

        if (hasBlockedParticipants) {
            OverflowMenuItem(
                labelResId = R.string.blocked_contacts_title,
                onClick = {
                    onAction(Action.BlockedParticipantsClicked)
                    dismiss()
                },
            )
        }

        if (isDebugEnabled) {
            OverflowMenuItem(
                labelResId = R.string.action_debug_options,
                onClick = {
                    onAction(Action.DebugOptionsClicked)
                    dismiss()
                },
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ConversationListTopAppBarPreview() {
    MessagingPreviewTheme {
        ConversationListTopAppBar(
            hasBlockedParticipants = true,
            isDebugEnabled = true,
            onAction = {},
        )
    }
}

@Composable
private fun appTitleWithVersion(name: String): androidx.compose.ui.text.AnnotatedString {
    val context = androidx.compose.ui.platform.LocalContext.current
    val version = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
    }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val small = MaterialTheme.typography.labelMedium.fontSize
    return androidx.compose.ui.text.buildAnnotatedString {
        append(name)
        if (!version.isNullOrBlank()) {
            append("  ")
            withStyle(androidx.compose.ui.text.SpanStyle(color = muted, fontSize = small)) { append(version) }
        }
    }
}
