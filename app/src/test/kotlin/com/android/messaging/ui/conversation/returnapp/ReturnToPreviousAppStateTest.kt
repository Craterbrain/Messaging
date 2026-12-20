package com.android.messaging.ui.conversation.returnapp

import com.android.messaging.data.conversation.model.ConversationId
import com.android.messaging.ui.conversation.returnapp.ReturnToPreviousAppState.Armed
import com.android.messaging.ui.conversation.returnapp.ReturnToPreviousAppState.Idle
import com.android.messaging.ui.conversation.returnapp.ReturnToPreviousAppState.Offered
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReturnToPreviousAppStateTest {

    private val conversation = ConversationId("conversation-1")
    private val other = ConversationId("conversation-2")

    @Test
    fun forLaunch_trustedNotificationOverAnotherTask_arms() {
        assertEquals(
            Armed(conversation),
            ReturnToPreviousAppState.forLaunch(conversation, true, true),
        )
    }

    @Test
    fun forLaunch_ordinaryEntry_staysIdle() {
        assertEquals(
            Idle,
            ReturnToPreviousAppState.forLaunch(conversation, false, true),
        )
    }

    @Test
    fun forLaunch_notificationTappedInsideApp_staysIdle() {
        assertEquals(
            Idle,
            ReturnToPreviousAppState.forLaunch(conversation, true, false),
        )
    }

    @Test
    fun forLaunch_withoutConversation_staysIdle() {
        assertEquals(Idle, ReturnToPreviousAppState.forLaunch(null, true, true))
    }

    @Test
    fun onDraftSent_firstSend_offers() {
        val state = Armed(conversation).onDraftSent(conversation)

        assertTrue(state.isOffered(conversation))
    }

    @Test
    fun onDraftSent_secondSend_hidesOfferForGood() {
        val state = Armed(conversation)
            .onDraftSent(conversation)
            .onDraftSent(conversation)

        assertEquals(Idle, state)
        assertEquals(Idle, state.onDraftSent(conversation))
    }

    @Test
    fun onDraftSent_withoutArming_neverOffers() {
        assertEquals(Idle, Idle.onDraftSent(conversation))
    }

    @Test
    fun onDraftSent_fromAnotherConversation_discardsOffer() {
        assertEquals(Idle, Armed(conversation).onDraftSent(other))
    }

    @Test
    fun onConversationLeft_armedOrOffered_goesIdle() {
        assertEquals(Idle, Armed(conversation).onConversationLeft(conversation))
        assertEquals(Idle, Offered(conversation).onConversationLeft(conversation))
    }

    @Test
    fun onConversationLeft_otherConversation_keepsState() {
        assertEquals(Armed(conversation), Armed(conversation).onConversationLeft(other))
    }

    @Test
    fun isOffered_onlyForOfferedConversation() {
        assertTrue(Offered(conversation).isOffered(conversation))
        assertFalse(Offered(conversation).isOffered(other))
        assertFalse(Armed(conversation).isOffered(conversation))
    }
}
