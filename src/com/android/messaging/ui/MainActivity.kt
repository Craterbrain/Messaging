package com.android.messaging.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import com.android.messaging.data.conversation.model.ConversationId
import com.android.messaging.domain.onboarding.usecase.SelfPhoneNumberPermissionPrompt
import com.android.messaging.domain.onboarding.usecase.ShouldShowOnboarding
import com.android.messaging.ui.appsettings.navigation.SettingsNavKey
import com.android.messaging.ui.appsettings.navigation.goToSettings
import com.android.messaging.ui.conversation.entry.ConversationLaunchStore
import com.android.messaging.ui.conversation.entry.submitIntent
import com.android.messaging.ui.conversation.navigation.conversationRoute
import com.android.messaging.ui.conversation.navigation.rememberConversationListDetailLayout
import com.android.messaging.ui.conversation.returnapp.LocalReturnToPreviousApp
import com.android.messaging.ui.conversation.returnapp.ReturnToPreviousAppController
import com.android.messaging.ui.conversation.returnapp.ReturnToPreviousAppState
import com.android.messaging.ui.conversationlist.navigation.ConversationListNavKey
import com.android.messaging.ui.conversationlist.navigation.goToConversationList
import com.android.messaging.ui.core.AppTheme
import com.android.messaging.ui.host.AppNavGraph
import com.android.messaging.ui.onboarding.navigation.OnboardingNavKey
import com.android.messaging.util.BugleActivityUtil
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

@AndroidEntryPoint
internal class MainActivity : ComponentActivity() {

    @Inject
    lateinit var shouldShowOnboarding: ShouldShowOnboarding

    @Inject
    lateinit var selfPhoneNumberPermissionPrompt: SelfPhoneNumberPermissionPrompt

    @Inject
    lateinit var launchStore: ConversationLaunchStore

    private val returnToPreviousApp = ReturnToPreviousAppController(
        moveTaskToBack = {
            if (isTaskRoot && hasWindowFocus() && !isInMultiWindowMode) moveTaskToBack(false)
        },
    )

    private val launchDestinations = Channel<List<NavKey>>(Channel.BUFFERED)
    private val launchDestinationFlow: Flow<List<NavKey>> = launchDestinations.receiveAsFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val startDestinations = startDestinations(intent = intent)

        if (savedInstanceState == null) {
            submitInitialLaunch(intent = intent)
            // A recreated activity never re-arms: the offer is lost rather than guessed.
            armReturnToPreviousApp(intent = intent)
        }

        setContent {
            AppTheme {
                val listDetailLayout = rememberConversationListDetailLayout()

                CompositionLocalProvider(LocalReturnToPreviousApp provides returnToPreviousApp) {
                    AppNavGraph(
                        startDestinations = startDestinations,
                        isLaunchedFromBubble = false,
                        additionalSceneStrategies = listOf(listDetailLayout.sceneStrategy),
                        showsTwoPanes = listDetailLayout.showsTwoPanes,
                        launchDestinations = launchDestinationFlow,
                        shouldShowOnboarding = shouldShowOnboarding::invoke,
                        selfPhoneNumberPermissionPrompt = selfPhoneNumberPermissionPrompt,
                        onAppResumed = ::resumeDataModel,
                        onFinish = ::finish,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()

        returnToPreviousApp.reset()
    }

    /**
     * The extra is only honored on intents addressed to this non-exported component, so another
     * app cannot claim a notification origin. It is consumed so a redelivery cannot re-arm.
     */
    private fun armReturnToPreviousApp(intent: Intent) {
        val isNotificationLaunch = intent.isSentByThisApp() &&
            intent.action == UIIntents.ACTION_NOTIFICATION_REPLY &&
            intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0
        // Only PlaitOS confirms that it kept a standard app beneath this task.
        val available = isNotificationLaunch &&
            intent.getBooleanExtra(UIIntents.EXTRA_RETURN_AVAILABLE, false) &&
            intent.flags and Intent.FLAG_ACTIVITY_TASK_ON_HOME == 0 &&
            isTaskRoot && !isInMultiWindowMode
        intent.removeExtra(UIIntents.EXTRA_RETURN_AVAILABLE)

        returnToPreviousApp.arm(
            ReturnToPreviousAppState.forLaunch(
                conversationId = if (available) {
                    ConversationId.fromOrNull(intent.getStringExtra(UIIntents.UI_INTENT_EXTRA_CONVERSATION_ID))
                } else {
                    null
                },
                isTrustedNotificationLaunch = isNotificationLaunch &&
                    !shouldShowOnboarding() &&
                    !intent.goToConversationList(),
                wasOverAnotherTask = available,
            ),
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        this.intent = intent

        armReturnToPreviousApp(intent = intent)

        when {
            shouldShowOnboarding() || !intent.isSentByThisApp() -> Unit

            intent.goToConversationList() -> {
                launchDestinations.trySend(rootDestinations())
            }

            intent.goToSettings() -> {
                launchDestinations.trySend(rootDestinations() + SettingsNavKey)
            }

            else -> {
                val route = conversationRoute(intent) ?: return
                launchStore.submitIntent(intent = intent)
                launchDestinations.trySend(rootDestinations() + route)
            }
        }
    }

    private fun submitInitialLaunch(intent: Intent) {
        val hasLaunchPayload = !shouldShowOnboarding() &&
            intent.isSentByThisApp() &&
            !intent.goToConversationList() &&
            conversationRoute(intent) != null

        if (hasLaunchPayload) {
            launchStore.submitIntent(intent = intent)
        }
    }

    private fun resumeDataModel() {
        BugleActivityUtil.onActivityResume(this, this)
    }

    private fun startDestinations(intent: Intent): List<NavKey> {
        return when {
            shouldShowOnboarding() -> listOf(OnboardingNavKey)
            !intent.isSentByThisApp() -> rootDestinations()
            intent.goToConversationList() -> rootDestinations()
            intent.goToSettings() -> rootDestinations() + SettingsNavKey
            else -> rootDestinations() + conversationRoute(intent).orEmpty()
        }
    }

    private fun rootDestinations(): List<NavKey> {
        return listOf(ConversationListNavKey)
    }

    /**
     * Only the app can address this non-exported activity directly. An intent from another app
     * comes through the launcher alias and keeps the alias as its component: its extras are
     * untrusted and never read.
     */
    private fun Intent.isSentByThisApp(): Boolean {
        return component?.className == MainActivity::class.java.name
    }
}
