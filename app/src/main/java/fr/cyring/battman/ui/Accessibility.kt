package fr.cyring.battman.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.ui.text.AnnotatedString
import kotlinx.coroutines.flow.MutableStateFlow
import fr.cyring.battman.R

data class AccessibilityStates(
    val serviceEnabled: Boolean = false,
    val touchExploration: Boolean = false,
    val feedbackSpoken: Boolean = false,
    val feedbackHaptic: Boolean = false,
    val feedbackAudible: Boolean = false,
    val feedbackVisual: Boolean = false,
    val feedbackGeneric: Boolean = false,
    val feedbackBraille: Boolean = false
)

class AccessibilityMonitor(context: Context) {
    private val accessibilityService =
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager

    private fun probeComponents(): AccessibilityStates {
        if (accessibilityService != null) {
            val feedbackSpoken =
                accessibilityService.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_SPOKEN)

            val feedbackHaptic =
                accessibilityService.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_HAPTIC)

            val feedbackAudible =
                accessibilityService.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_AUDIBLE)

            val feedbackVisual =
                accessibilityService.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_VISUAL)

            val feedbackGeneric =
                accessibilityService.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_GENERIC)

            val feedbackBraille =
                accessibilityService.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_BRAILLE)

            return AccessibilityStates(
                serviceEnabled = accessibilityService.isEnabled,
                touchExploration = accessibilityService.isTouchExplorationEnabled,
                feedbackSpoken = feedbackSpoken.isNullOrEmpty() == false,
                feedbackHaptic = feedbackHaptic.isNullOrEmpty() == false,
                feedbackAudible = feedbackAudible.isNullOrEmpty() == false,
                feedbackVisual = feedbackVisual.isNullOrEmpty() == false,
                feedbackGeneric = feedbackGeneric.isNullOrEmpty() == false,
                feedbackBraille = feedbackBraille.isNullOrEmpty() == false
            )
        } else
            return AccessibilityStates()
    }

    private val a11yStateFlow = MutableStateFlow(probeComponents())

    fun listenerCallback(): AccessibilityStates {
        val localAccessibilityStates = probeComponents()
        a11yStateFlow.value = localAccessibilityStates
        return localAccessibilityStates
    }

    private val accessibilityListener =
        AccessibilityManager.AccessibilityStateChangeListener { listenerCallback() }

    private val touchExplorationListener =
        AccessibilityManager.TouchExplorationStateChangeListener { listenerCallback() }

    private var isRegistered: Boolean = false

    fun startListening() {
        if (isRegistered == false && accessibilityService != null) {
            accessibilityService.addAccessibilityStateChangeListener(accessibilityListener)
            accessibilityService.addTouchExplorationStateChangeListener(touchExplorationListener)
            isRegistered = true
            listenerCallback()
        }
    }

    fun stopListening() {
        if (isRegistered == true && accessibilityService != null) {
            accessibilityService.removeAccessibilityStateChangeListener(accessibilityListener)
            accessibilityService.removeTouchExplorationStateChangeListener(touchExplorationListener)
            isRegistered = false
        }
    }

    fun buildServiceEnabled(
        context: Context,
        state: AccessibilityStates = a11yStateFlow.value
    ): AnnotatedString = AnnotatedString(
        context.getString(if (state.serviceEnabled) R.string.activated else R.string.deactivated)
    )

    fun buildTouchExploration(
        context: Context,
        state: AccessibilityStates = a11yStateFlow.value
    ): AnnotatedString = AnnotatedString(
        context.getString(if (state.touchExploration) R.string.activated else R.string.deactivated)
    )

    // SpokenFeedback: Settings > Accessibility > Select to Speak > Quick Settings
    fun buildFeedbackSpoken(
        context: Context,
        state: AccessibilityStates = a11yStateFlow.value
    ): AnnotatedString = AnnotatedString(
        context.getString(if (state.feedbackSpoken) R.string.activated else R.string.deactivated)
    )

    fun buildFeedbackHaptic(
        context: Context,
        state: AccessibilityStates = a11yStateFlow.value
    ): AnnotatedString = AnnotatedString(
        context.getString(if (state.feedbackHaptic) R.string.activated else R.string.deactivated)
    )

    fun buildFeedbackAudible(
        context: Context,
        state: AccessibilityStates = a11yStateFlow.value
    ): AnnotatedString = AnnotatedString(
        context.getString(if (state.feedbackAudible) R.string.activated else R.string.deactivated)
    )

    fun buildFeedbackVisual(
        context: Context,
        state: AccessibilityStates = a11yStateFlow.value
    ): AnnotatedString = AnnotatedString(
        context.getString(if (state.feedbackVisual) R.string.activated else R.string.deactivated)
    )

    fun buildFeedbackGeneric(
        context: Context,
        state: AccessibilityStates = a11yStateFlow.value
    ): AnnotatedString = AnnotatedString(
        context.getString(if (state.feedbackGeneric) R.string.activated else R.string.deactivated)
    )

    fun buildFeedbackBraille(
        context: Context,
        state: AccessibilityStates = a11yStateFlow.value
    ): AnnotatedString = AnnotatedString(
        context.getString(if (state.feedbackBraille) R.string.activated else R.string.deactivated)
    )
}