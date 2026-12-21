package fr.cyring.battman.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.AudioManager.RINGER_MODE_NORMAL
import android.media.AudioManager.RINGER_MODE_VIBRATE
import android.media.AudioManager.RINGER_MODE_SILENT
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import fr.cyring.battman.R
import fr.cyring.battman.ui.IG
import fr.cyring.battman.ui.appendInlineIcon

class AudioMonitor(context: Context) {
    private val appContext = context
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    var isRecordingActive by mutableStateOf(false)
        private set

    var ringerMode by mutableIntStateOf(audioManager.ringerMode)
        private set

    private val recordingCallback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: List<android.media.AudioRecordingConfiguration>) {
            isRecordingActive = configs.isNotEmpty()
        }
    }

    private val ringerModeReceiver = object : BroadcastReceiver() {
        override fun onReceive(onContext: Context?, onIntent: Intent?) {
            if (onIntent?.action == AudioManager.RINGER_MODE_CHANGED_ACTION) {
                ringerMode = onIntent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, audioManager.ringerMode)
            }
        }
    }

    private var isRingerReceiverRegistered = false

    fun startListening() {
        try {
            audioManager.registerAudioRecordingCallback(recordingCallback, Handler(Looper.getMainLooper()))
            val activeConfigs = audioManager.activeRecordingConfigurations
            isRecordingActive = activeConfigs.isNotEmpty()
        } catch (_: Exception) {
            isRecordingActive = false
        }
        if (isRingerReceiverRegistered == false) {
            try {
                val filter = IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    appContext.registerReceiver(ringerModeReceiver, filter, Context.RECEIVER_EXPORTED)
                } else {
                    appContext.registerReceiver(ringerModeReceiver, filter)
                }
                isRingerReceiverRegistered = true
                ringerMode = audioManager.ringerMode
            } catch (_: Exception) {
                /* NOP */
            }
        }
    }

    fun stopListening() {
        try {
            audioManager.unregisterAudioRecordingCallback(recordingCallback)
        } catch (_: Exception) {
            /* NOP */
        }
        if (isRingerReceiverRegistered == true) {
            try {
                appContext.unregisterReceiver(ringerModeReceiver)
            } catch (_: Exception) {
                /* NOP */
            } finally {
                isRingerReceiverRegistered = false
            }
        }
    }

    fun buildAudioStatus(context: Context): AnnotatedString {
        val microphone = if (isRecordingActive) {
            buildAnnotatedString {
                appendInlineIcon(IG.MIC, context.getString(R.string._mic_))
                append(' ')
                append(context.getString(R.string.activated))
            }
        } else {
            AnnotatedString(context.getString(R.string.deactivated))
        }
        return microphone
    }

    fun buildRingerStatus(context: Context): AnnotatedString {
        val ringer = buildAnnotatedString {
            when (ringerMode) {
                RINGER_MODE_NORMAL -> {
                    appendInlineIcon(IG.RNG_NORMAL, context.getString(R.string._rng_normal_))
                    append(' ')
                    append(context.getString(R.string.ringer_normal))
                }
                RINGER_MODE_VIBRATE -> {
                    appendInlineIcon(IG.RNG_VIBRATE, context.getString(R.string._rng_vibrate_))
                    append(' ')
                    append(context.getString(R.string.ringer_vibrate))
                }
                RINGER_MODE_SILENT -> {
                    appendInlineIcon(IG.RNG_SILENT, context.getString(R.string._rng_silent_))
                    append(' ')
                    append(context.getString(R.string.ringer_silent))
                }
                else -> append(context.getString(R.string.unknown))
            }
        }
        return ringer
    }
}