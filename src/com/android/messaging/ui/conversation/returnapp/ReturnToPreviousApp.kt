package com.android.messaging.ui.conversation.returnapp

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.res.stringResource
import com.android.messaging.R
import com.android.messaging.data.conversation.model.ConversationId
import com.android.messaging.ui.common.components.snackbar.showActionSnackbar

/**
 * Offer to go back to the app the user was in before a notification opened a conversation.
 *
 * The offer is shown once, after the first outgoing reply from that conversation, and is never
 * acted on automatically. Every transition other than the first send ends it for good.
 */
internal sealed interface ReturnToPreviousAppState {

    data object Idle : ReturnToPreviousAppState

    /** A notification opened this conversation over another task; no reply has been sent yet. */
    data class Armed(val conversationId: ConversationId) : ReturnToPreviousAppState

    /** The first reply was sent; the action is visible. */
    data class Offered(val conversationId: ConversationId) : ReturnToPreviousAppState

    fun onDraftSent(conversationId: ConversationId): ReturnToPreviousAppState {
        return when {
            this is Armed && this.conversationId == conversationId -> Offered(conversationId)
            // A second send, or a send from another conversation, ends the offer.
            else -> Idle
        }
    }

    /** The conversation left composition: navigation away, or a different conversation. */
    fun onConversationLeft(conversationId: ConversationId): ReturnToPreviousAppState {
        return when (this) {
            is Armed -> if (this.conversationId == conversationId) Idle else this
            is Offered -> if (this.conversationId == conversationId) Idle else this
            Idle -> Idle
        }
    }

    fun isOffered(conversationId: ConversationId): Boolean {
        return this is Offered && this.conversationId == conversationId
    }

    companion object {
        /** Arms only when the launch is trusted, from a notification, and over another task. */
        fun forLaunch(
            conversationId: ConversationId?,
            isTrustedNotificationLaunch: Boolean,
            wasOverAnotherTask: Boolean,
        ): ReturnToPreviousAppState {
            return when {
                conversationId != null && isTrustedNotificationLaunch && wasOverAnotherTask -> {
                    Armed(conversationId)
                }

                else -> Idle
            }
        }
    }
}

internal class ReturnToPreviousAppController(
    private val moveTaskToBack: () -> Unit,
) {
    var state: ReturnToPreviousAppState by mutableStateOf(ReturnToPreviousAppState.Idle)
        private set

    fun arm(newState: ReturnToPreviousAppState) {
        state = newState
    }

    fun onDraftSent(conversationId: ConversationId) {
        state = state.onDraftSent(conversationId)
    }

    fun onConversationLeft(conversationId: ConversationId) {
        state = state.onConversationLeft(conversationId)
    }

    /** Backgrounding, or a new launch intent, discards any pending or visible offer. */
    fun reset() {
        state = ReturnToPreviousAppState.Idle
    }

    fun returnToPreviousApp() {
        reset()
        // Plain task semantics: shows whatever task was beneath this one. No permission needed.
        moveTaskToBack()
    }
}

internal val LocalReturnToPreviousApp = staticCompositionLocalOf<ReturnToPreviousAppController?> {
    null
}

@Composable
internal fun ReturnToPreviousAppOffer(
    conversationId: ConversationId,
    snackbarHostState: SnackbarHostState,
) {
    val controller = LocalReturnToPreviousApp.current ?: return

    DisposableEffect(controller, conversationId) {
        onDispose { controller.onConversationLeft(conversationId) }
    }

    if (!controller.state.isOffered(conversationId)) {
        return
    }

    val message = stringResource(R.string.plait_return_reply_sent)
    val actionLabel = stringResource(R.string.plait_return_to_previous_app)

    // Leaving the offered state cancels this effect, which removes the snackbar immediately.
    LaunchedEffect(controller, conversationId) {
        val actionClicked = snackbarHostState.showActionSnackbar(
            message = message,
            actionLabel = actionLabel,
            duration = SnackbarDuration.Long,
        )

        when {
            actionClicked -> controller.returnToPreviousApp()
            else -> controller.reset()
        }
    }
}
