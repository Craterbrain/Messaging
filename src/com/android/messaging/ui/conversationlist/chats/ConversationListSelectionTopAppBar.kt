package com.android.messaging.ui.conversationlist.chats

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.plait.design.PlaitVector
import app.plait.design.m3.TileIconButton
import com.android.messaging.R
import com.android.messaging.ui.conversationlist.chats.model.ConversationListAction as Action
import com.android.messaging.ui.conversationlist.chats.model.SelectionActionsUiState
import com.android.messaging.ui.core.MessagingPreviewTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ConversationListSelectionTopAppBar(
    selectedCount: Int,
    actions: SelectionActionsUiState,
    onAction: (Action) -> Unit,
    onDeleteClick: () -> Unit,
    onSnoozeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TopAppBar(
        modifier = modifier,
        colors = selectionTopAppBarColors(),
        title = {
            ConversationListSelectionTitle(selectedCount)
        },
        navigationIcon = {
            TileIconButton(onClick = { onAction(Action.SelectionCleared) }) {
                Icon(
                    imageVector = PlaitVector.Close,
                    contentDescription = stringResource(R.string.close_selection),
                )
            }
        },
        actions = {
            ConversationListSelectionActions(
                actions = actions,
                onAction = onAction,
                onDeleteClick = onDeleteClick,
                onSnoozeClick = onSnoozeClick,
            )
        },
    )
}

@Composable
private fun ConversationListSelectionTitle(selectedCount: Int) {
    Text(
        text = stringResource(
            R.string.conversation_message_selection_title,
            selectedCount,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun ConversationListSelectionActions(
    actions: SelectionActionsUiState,
    onAction: (Action) -> Unit,
    onDeleteClick: () -> Unit,
    onSnoozeClick: () -> Unit,
) {
    actions.allSelectedAreSnoozed?.let { areSnoozed ->
        when {
            areSnoozed -> SelectionActionButton(
                imageVector = PlaitVector.NotificationsActive,
                labelResId = R.string.unsnooze_chat_setting_title,
                onClick = { onAction(Action.UnsnoozeClicked) },
            )

            else -> SelectionActionButton(
                imageVector = PlaitVector.Snooze,
                labelResId = R.string.snooze_chat_setting_title,
                onClick = onSnoozeClick,
            )
        }
    }

    actions.allSelectedArePinned?.let { arePinned ->
        when {
            arePinned -> SelectionActionButton(
                imageVector = PlaitVector.PinMessage,
                labelResId = R.string.action_unpin,
                onClick = { onAction(Action.UnpinClicked) },
            )

            else -> SelectionActionButton(
                imageVector = PlaitVector.PinMessageFill,
                labelResId = R.string.action_pin,
                onClick = { onAction(Action.PinClicked) },
            )
        }
    }

    SelectionActionButton(
        imageVector = PlaitVector.Archive,
        labelResId = R.string.action_archive,
        onClick = { onAction(Action.ArchiveClicked) },
    )

    SelectionActionButton(
        imageVector = PlaitVector.Delete,
        labelResId = R.string.action_delete,
        onClick = onDeleteClick,
    )

    SelectionOverflowMenu(
        actions = actions,
        onAction = onAction,
    )
}

@Composable
private fun SelectionOverflowMenu(
    actions: SelectionActionsUiState,
    onAction: (Action) -> Unit,
) {
    OverflowMenu { dismiss ->
        OverflowMenuItem(
            labelResId = android.R.string.selectAll,
            onClick = {
                onAction(Action.SelectAllClicked)
                dismiss()
            },
        )

        actions.allSelectedAreRead?.let { areRead ->
            OverflowMenuItem(
                labelResId = when {
                    areRead -> R.string.mark_as_unread
                    else -> R.string.mark_as_read
                },
                onClick = {
                    val action = when {
                        areRead -> Action.MarkUnreadClicked
                        else -> Action.MarkReadClicked
                    }
                    onAction(action)
                    dismiss()
                },
            )
        }

        if (actions.canAddContact) {
            OverflowMenuItem(
                labelResId = R.string.action_add_contact,
                onClick = {
                    onAction(Action.AddContactClicked)
                    dismiss()
                },
            )
        }

        if (actions.canBlock) {
            OverflowMenuItem(
                labelResId = R.string.action_block,
                onClick = {
                    onAction(Action.BlockClicked)
                    dismiss()
                },
            )
        }
    }
}

@Composable
private fun SelectionActionButton(
    imageVector: ImageVector,
    labelResId: Int,
    onClick: () -> Unit,
) {
    TileIconButton(onClick = onClick) {
        Icon(
            imageVector = imageVector,
            contentDescription = stringResource(labelResId),
        )
    }
}

@Composable
private fun selectionTopAppBarColors(): TopAppBarColors {
    return TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        navigationIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        titleContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        actionIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    )
}

@PreviewLightDark
@Composable
private fun ConversationListSelectionTopAppBarPreview() {
    MessagingPreviewTheme {
        ConversationListSelectionTopAppBar(
            selectedCount = 2,
            actions = SelectionActionsUiState(
                canAddContact = true,
                canBlock = true,
                allSelectedArePinned = false,
                allSelectedAreSnoozed = false,
                allSelectedAreRead = false,
            ),
            onAction = {},
            onDeleteClick = {},
            onSnoozeClick = {},
        )
    }
}
