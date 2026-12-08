
package fr.cyring.battman.ai

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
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

enum class XiaoAiCode {
    XIAO_UNKNOWN,
    XIAO_AVAILABLE,
    XIAO_UNAVAILABLE,
    XIAO_NOT_INSTALLED,
    XIAO_NOT_PRESENT
}

class XiaoAiMonitor(context: Context) {

    companion object {
        const val XIAOMI_ASSISTANT_PACKAGE = "com.miui.voiceassist"
        const val XIAOMI_SPEECH_PACKAGE = "com.xiaomi.mibrain.speech"

        const val XIAOMI_ASSISTANT_SERVICE =
            "com.xiaomi.voiceassistant.AssistInteractionService"

        const val XIAOMI_ASR_SERVICE =
            "com.xiaomi.mibrain.speech.asr.AsrService"

        const val XIAOMI_TTS_SERVICE =
            "com.xiaomi.mibrain.speech.tts.TtsService"

        private const val SETTING_ASSISTANT = "assistant"
        private const val SETTING_VOICE_INTERACTION = "voice_interaction_service"
        private const val SETTING_VOICE_RECOGNITION = "voice_recognition_service"
    }

    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager

    var aiAssistant by mutableStateOf(XiaoAiCode.XIAO_UNKNOWN)
        private set

    var aiSpeech by mutableStateOf(XiaoAiCode.XIAO_UNKNOWN)
        private set

    var aiVoiceInteraction by mutableStateOf(XiaoAiCode.XIAO_UNKNOWN)
        private set

    var aiRecognition by mutableStateOf(XiaoAiCode.XIAO_UNKNOWN)
        private set

    var aiTts by mutableStateOf(XiaoAiCode.XIAO_UNKNOWN)
        private set

    var aiAssistantSelected by mutableStateOf(XiaoAiCode.XIAO_UNKNOWN)
        private set

    var aiVoiceInteractionSelected by mutableStateOf(XiaoAiCode.XIAO_UNKNOWN)
        private set

    var aiRecognitionSelected by mutableStateOf(XiaoAiCode.XIAO_UNKNOWN)
        private set

    private fun probePackage(packageName: String): XiaoAiCode {
        return try {
            val info = packageManager.getApplicationInfo(packageName, 0)

            if (info.enabled) {
                XiaoAiCode.XIAO_AVAILABLE
            } else {
                XiaoAiCode.XIAO_UNAVAILABLE
            }
        } catch (_: PackageManager.NameNotFoundException) {
            XiaoAiCode.XIAO_NOT_INSTALLED
        } catch (_: Throwable) {
            XiaoAiCode.XIAO_UNKNOWN
        }
    }

    private fun probeService(packageName: String, className: String): XiaoAiCode {
        val component = ComponentName(packageName, className)

        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getServiceInfo(
                    component,
                    PackageManager.ComponentInfoFlags.of(
                        PackageManager.MATCH_DISABLED_COMPONENTS.toLong()
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getServiceInfo(
                    component,
                    PackageManager.MATCH_DISABLED_COMPONENTS
                )
            }

            if (info.enabled && info.applicationInfo.enabled) {
                XiaoAiCode.XIAO_AVAILABLE
            } else {
                XiaoAiCode.XIAO_UNAVAILABLE
            }
        } catch (_: PackageManager.NameNotFoundException) {
            XiaoAiCode.XIAO_NOT_INSTALLED
        } catch (_: Throwable) {
            XiaoAiCode.XIAO_UNKNOWN
        }
    }

    private fun probeSetting(settingName: String, packageName: String, className: String): XiaoAiCode {
        val value = Settings.Secure.getString(
            appContext.contentResolver,
            settingName
        )
        if (value != null) {
            val selected = ComponentName.unflattenFromString(value)

            return if (selected == ComponentName(packageName, className)) {
                XiaoAiCode.XIAO_AVAILABLE
            } else {
                XiaoAiCode.XIAO_NOT_PRESENT
            }
        } else
            return XiaoAiCode.XIAO_NOT_PRESENT
    }

    fun probeComponents() {
        aiAssistant = probePackage(XIAOMI_ASSISTANT_PACKAGE)
        aiSpeech = probePackage(XIAOMI_SPEECH_PACKAGE)

        aiVoiceInteraction = probeService(
            XIAOMI_ASSISTANT_PACKAGE,
            XIAOMI_ASSISTANT_SERVICE
        )

        aiRecognition = probeService(
            XIAOMI_SPEECH_PACKAGE,
            XIAOMI_ASR_SERVICE
        )

        aiTts = probeService(
            XIAOMI_SPEECH_PACKAGE,
            XIAOMI_TTS_SERVICE
        )

        aiAssistantSelected = probeSetting(
            SETTING_ASSISTANT,
            XIAOMI_ASSISTANT_PACKAGE,
            XIAOMI_ASSISTANT_SERVICE
        )

        aiVoiceInteractionSelected = probeSetting(
            SETTING_VOICE_INTERACTION,
            XIAOMI_ASSISTANT_PACKAGE,
            XIAOMI_ASSISTANT_SERVICE
        )

        aiRecognitionSelected = probeSetting(
            SETTING_VOICE_RECOGNITION,
            XIAOMI_SPEECH_PACKAGE,
            XIAOMI_ASR_SERVICE
        )
    }

    fun buildComponent(
        context: Context,
        capability: AiCapability
    ): AnnotatedString {
        val info = when (capability) {
            AI_SA_CAP -> aiAssistant
            AI_CORE_CAP -> XiaoAiCode.XIAO_NOT_PRESENT
            AI_PROMPT_CAP -> aiVoiceInteraction
            AI_NLP_CAP -> aiRecognition
            AI_VLM_CAP -> XiaoAiCode.XIAO_NOT_PRESENT
            AI_SPEECH_CAP ->
                if (aiSpeech == XiaoAiCode.XIAO_AVAILABLE || aiTts == XiaoAiCode.XIAO_AVAILABLE)
                    XiaoAiCode.XIAO_AVAILABLE
                else
                    aiSpeech
        }

        val label = when (info) {
            XiaoAiCode.XIAO_UNKNOWN -> context.getString(R.string.none)
            XiaoAiCode.XIAO_AVAILABLE -> context.getString(R.string.activated)
            XiaoAiCode.XIAO_UNAVAILABLE -> context.getString(R.string.unavailable)
            XiaoAiCode.XIAO_NOT_INSTALLED -> context.getString(R.string.none)
            XiaoAiCode.XIAO_NOT_PRESENT -> context.getString(R.string.none)
        }

        return buildAnnotatedString { append(label) }
    }
}