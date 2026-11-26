package com.android.messaging.plait.schedule

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.android.messaging.data.conversation.model.ConversationId
import com.android.messaging.data.conversation.model.ParticipantId
import com.android.messaging.data.conversation.model.draft.ConversationDraft
import com.android.messaging.domain.conversation.usecase.draft.SendConversationDraft
import com.android.messaging.util.LogUtil
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/**
 * PlaitOS: sends a scheduled message when its alarm fires, through SendConversationDraft (the same validation and
 * send as tapping Send). A failed send is kept and marked, so the conversation shows it with Retry instead of losing it.
 */
class ScheduledSendReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    internal interface Dependencies {
        fun sendConversationDraft(): SendConversationDraft
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ScheduledSend.ACTION_SEND) return
        val id = intent.getStringExtra(ScheduledSend.EXTRA_ID) ?: return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            var claimed = false
            var queued = false
            try {
                val message = ScheduledSend.claim(app, id) ?: return@launch
                claimed = true
                if (app.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_SMS) != true) {
                    return@launch
                }
                val send = EntryPointAccessors.fromApplication(app, Dependencies::class.java).sendConversationDraft()
                withTimeout(SEND_TIMEOUT_MILLIS) {
                    send(
                        conversationId = ConversationId(message.conversationId),
                        draft = ConversationDraft(
                            messageText = message.text,
                            subjectText = message.subject,
                            selfParticipantId = message.selfParticipantId?.let(::ParticipantId),
                        ),
                    ).collect()
                }
                queued = true
            } catch (e: Exception) {
                LogUtil.w(TAG, "Scheduled message could not be sent", e)
            } finally {
                if (claimed) ScheduledSend.finish(app, id, queued)
                pending.finish()
            }
        }
    }

    private companion object {
        const val TAG = "PlaitScheduledSend"
        // goAsync gives about 10 s before the broadcast is considered stuck; sending is queued well before that
        const val SEND_TIMEOUT_MILLIS = 8_000L
    }
}
