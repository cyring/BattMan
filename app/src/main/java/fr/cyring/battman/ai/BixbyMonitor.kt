package fr.cyring.battman.ai

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import fr.cyring.battman.AiCapability
import fr.cyring.battman.AiCapability.AI_CORE_CAP
import fr.cyring.battman.AiCapability.AI_NLP_CAP
import fr.cyring.battman.AiCapability.AI_PROMPT_CAP
import fr.cyring.battman.AiCapability.AI_SA_CAP
import fr.cyring.battman.AiCapability.AI_SPEECH_CAP
import fr.cyring.battman.AiCapability.AI_VLM_CAP
import fr.cyring.battman.R

enum class BixbyCode {
    BIXBY_UNKNOWN,
    BIXBY_AVAILABLE,
    BIXBY_UNAVAILABLE,
    BIXBY_NOT_INSTALLED,
    BIXBY_NOT_PRESENT
}

class BixbyMonitor(context: Context) {

    companion object {
        const val SAMSUNG_BIXBY_AGENT_PACKAGE = "com.samsung.android.bixby.agent"
        const val SAMSUNG_BIXBY_SERVICE_PACKAGE = "com.samsung.android.bixby.service"
        const val SAMSUNG_BIXBY_WAKEUP_PACKAGE = "com.samsung.android.bixby.wakeup"
        const val SAMSUNG_VISION_PACKAGE = "com.samsung.android.visionintelligence"
        const val SAMSUNG_TTS_PACKAGE = "com.samsung.SMT"
        private const val SETTING_ASSISTANT = "assistant"
        private const val SETTING_VOICE_INTERACTION = "voice_interaction_service"
        private const val SETTING_VOICE_RECOGNITION = "voice_recognition_service"
    }

    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager

    var aiAssistant by mutableStateOf(BixbyCode.BIXBY_UNKNOWN)
        private set

    var aiService by mutableStateOf(BixbyCode.BIXBY_UNKNOWN)
        private set

    var aiWakeup by mutableStateOf(BixbyCode.BIXBY_UNKNOWN)
        private set

    var aiVision by mutableStateOf(BixbyCode.BIXBY_UNKNOWN)
        private set

    var aiTts by mutableStateOf(BixbyCode.BIXBY_UNKNOWN)
        private set

    var aiAssistantSelected by mutableStateOf(BixbyCode.BIXBY_UNKNOWN)
        private set

    var aiVoiceInteractionSelected by mutableStateOf(BixbyCode.BIXBY_UNKNOWN)
        private set

    var aiRecognitionSelected by mutableStateOf(BixbyCode.BIXBY_UNKNOWN)
        private set

    private fun probePackage(packageName: String): BixbyCode {
        return try {
            val info = packageManager.getApplicationInfo(packageName, 0)
            if (info.enabled) {
                BixbyCode.BIXBY_AVAILABLE
            } else {
                BixbyCode.BIXBY_UNAVAILABLE
            }
        } catch (_: PackageManager.NameNotFoundException) {
            BixbyCode.BIXBY_NOT_INSTALLED
        } catch (_: Throwable) {
            BixbyCode.BIXBY_UNKNOWN
        }
    }

    private fun probeSettingByPackage(settingName: String): BixbyCode {
        val value = Settings.Secure.getString(appContext.contentResolver, settingName)
        return if (value != null) {
            val selected = ComponentName.unflattenFromString(value)
            if (selected?.packageName == SAMSUNG_BIXBY_AGENT_PACKAGE) {
                BixbyCode.BIXBY_AVAILABLE
            } else {
                BixbyCode.BIXBY_NOT_PRESENT
            }
        } else {
            BixbyCode.BIXBY_NOT_PRESENT
        }
    }

    fun probeComponents() {
        aiAssistant = probePackage(SAMSUNG_BIXBY_AGENT_PACKAGE)
        aiService = probePackage(SAMSUNG_BIXBY_SERVICE_PACKAGE)
        aiWakeup = probePackage(SAMSUNG_BIXBY_WAKEUP_PACKAGE)
        aiVision = probePackage(SAMSUNG_VISION_PACKAGE)
        aiTts = probePackage(SAMSUNG_TTS_PACKAGE)

        aiAssistantSelected = probeSettingByPackage(SETTING_ASSISTANT)

        aiVoiceInteractionSelected = probeSettingByPackage(SETTING_VOICE_INTERACTION)

        aiRecognitionSelected = probeSettingByPackage(SETTING_VOICE_RECOGNITION)
    }

    fun buildComponent(
        context: Context,
        capability: AiCapability
    ): AnnotatedString {
        val info = when (capability) {
            AI_SA_CAP -> aiAssistant
            AI_CORE_CAP -> BixbyCode.BIXBY_NOT_PRESENT
            AI_PROMPT_CAP -> aiService
            AI_NLP_CAP -> aiWakeup
            AI_VLM_CAP -> aiVision
            AI_SPEECH_CAP -> aiTts
        }

        val label = when (info) {
            BixbyCode.BIXBY_UNKNOWN -> context.getString(R.string.none)
            BixbyCode.BIXBY_AVAILABLE -> context.getString(R.string.activated)
            BixbyCode.BIXBY_UNAVAILABLE -> context.getString(R.string.unavailable)
            BixbyCode.BIXBY_NOT_INSTALLED -> context.getString(R.string.none)
            BixbyCode.BIXBY_NOT_PRESENT -> context.getString(R.string.none)
        }

        return buildAnnotatedString { append(label) }
    }
}