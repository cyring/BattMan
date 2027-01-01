package fr.cyring.battman

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.PowerManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.cyring.battman.ai.AiMonitor
import fr.cyring.battman.ai.BixbyMonitor
import fr.cyring.battman.ai.XiaoAiMonitor
import fr.cyring.battman.airplane.AirplaneMonitor
import fr.cyring.battman.audio.AudioMonitor
import fr.cyring.battman.battery.BatteryAlertWorker
import fr.cyring.battman.battery.BatteryMonitor
import fr.cyring.battman.battery.BatteryMonitor.Companion.batteryAlertThreshold
import fr.cyring.battman.battery.BatteryMonitor.Companion.updateBatteryLevel
import fr.cyring.battman.bluetooth.BluetoothMonitor
import fr.cyring.battman.camera.FlashlightMonitor
import fr.cyring.battman.location.LocationMonitor
import fr.cyring.battman.network.AdaptiveConnectivityMonitor
import fr.cyring.battman.network.ConnectivityMonitor
import fr.cyring.battman.network.NetworkMonitor
import fr.cyring.battman.network.NfcMonitor
import fr.cyring.battman.ui.AccessibilityMonitor
import fr.cyring.battman.ui.DoNotDisturbMonitor
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

enum class RefreshCase(
    val prefKey: String,
    val prefTimeKey: String,
    val minTimeMs: Long,
    val maxTimeMs: Long,
    val defaultTimeMs: Long,
    val defaultAuto: Boolean = true
) {
    FOCUS(C.PREF_FOCUS, C.PREF_TIME_FOCUS, C.MIN_TIME_FOCUS, C.MAX_TIME_FOCUS, C.DEFAULT_TIME_FOCUS, C.DEFAULT_AUTO_FOCUS),
    AWAY(C.PREF_AWAY, C.PREF_TIME_AWAY, C.MIN_TIME_AWAY * 60_000L, C.MAX_TIME_AWAY * 60_000L, C.DEFAULT_TIME_AWAY * 60_000L, C.DEFAULT_AUTO_AWAY)
}

class Controller(application: Application) : AndroidViewModel(application) {
    private val appContext: Context = application.applicationContext
    var fontConfig: CentralFont? = null

    private val powerManager: PowerManager? = try {
        application.getSystemService(Context.POWER_SERVICE) as? PowerManager
    } catch (_: Exception) {
        null
    }
    private lateinit var batteryMonitor: BatteryMonitor
    private val locationMonitor = LocationMonitor(application)
    private val bluetoothMonitor = BluetoothMonitor(application)
    private val airplaneMonitor = AirplaneMonitor(application)
    private val networkMonitor = NetworkMonitor(application)
    private val nfcMonitor = NfcMonitor(application)
    private val adaptiveConnectivity = AdaptiveConnectivityMonitor(application)
    private val connectivityMonitor = ConnectivityMonitor(application)
    private val aiMonitor = AiMonitor(application)
    private val xiaoAiMonitor = XiaoAiMonitor(application)
    private val bixbyMonitor = BixbyMonitor(application)
    private val accessibility = AccessibilityMonitor(application)
    private val doNotDisturb = DoNotDisturbMonitor(application)

    private var tongue: Array<Locale> = arrayOf(Locale.ENGLISH, Locale.ENGLISH)

    fun getTongue(case: Int): Locale = tongue[case]

    companion object {
        var userShutdown = false
    }
    data class TimeTracker(
        var screenOffStartedAt: Long = 0L,
        var lastScreenOffDurationMs: Long = -1L
    )

    val timeTracker = TimeTracker()

    val flashlightMonitor = FlashlightMonitor(application)

    val audioMonitor = AudioMonitor(application)

    val autoRefresh = mutableStateListOf(
        Preferences.getBoolean(appContext, RefreshCase.FOCUS.prefKey, RefreshCase.FOCUS.defaultAuto),
        Preferences.getBoolean(appContext, RefreshCase.AWAY.prefKey, RefreshCase.AWAY.defaultAuto)
    )

    val refreshTime = mutableStateListOf(
        Preferences.getLongInBounds(appContext, RefreshCase.FOCUS.prefTimeKey, RefreshCase.FOCUS.minTimeMs, RefreshCase.FOCUS.maxTimeMs, Preferences.getLong(appContext, "refreshTime", RefreshCase.FOCUS.defaultTimeMs)),
        Preferences.getLongInBounds(appContext, RefreshCase.AWAY.prefTimeKey, RefreshCase.AWAY.minTimeMs, RefreshCase.AWAY.maxTimeMs, RefreshCase.AWAY.defaultTimeMs)
    )

    var report by mutableStateOf<List<ReportRow>>(emptyList())

    private var refreshJob: Job? = null

    fun init(configuration: Configuration) {
        // Initialize tongue from System query
        tongue[C.CASE_FOCUS] = currentLocale(configuration)
        // Initialize the store of default rule expressions
        RuleStore.init(appContext)
        // Initialize the Battery monitoring
        batteryMonitor = BatteryMonitor(appContext, this)
        // Launch coroutines to probe AI implementations
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                aiMonitor.probeComponents()
            }
        }
        viewModelScope.launch {
            withContext(Dispatchers.Main) {
                xiaoAiMonitor.probeComponents()
                bixbyMonitor.probeComponents()
            }
        }
        // Reactive observer: automatically manages the foreground loop when CASE_FOCUS settings change
        viewModelScope.launch {
            snapshotFlow { autoRefresh[C.CASE_FOCUS] to refreshTime[C.CASE_FOCUS] }
                .collect { (enabled, time) ->
                    refreshJob?.cancel()
                    if (enabled) {
                        refreshJob = viewModelScope.launch {
                            while (true) {
                                delay(time.milliseconds)
                                refreshReport(appContext)
                            }
                        }
                    }
                }
        }
    }

    private fun buildReportData(context: Context = appContext, fontConfig: CentralFont?) {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val intent: Intent? = context.registerReceiver(null, filter)

        report = Diagnostics.buildReport(
            context,
            intent,
            fontConfig = fontConfig,
            powerManager,
            timeTracker,
            batteryMonitor,
            flashlightMonitor,
            audioMonitor,
            locationMonitor,
            bluetoothMonitor,
            airplaneMonitor,
            networkMonitor,
            nfcMonitor,
            adaptiveConnectivity,
            connectivityMonitor,
            aiMonitor,
            xiaoAiMonitor,
            bixbyMonitor,
            accessibility,
            doNotDisturb
        )
    }

    private fun updateReportData(context: Context = appContext, fontConfig: CentralFont?) {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val intent: Intent? = context.registerReceiver(null, filter)
        if (intent != null) {
            Diagnostics.updateReport(
                context,
                intent,
                fontConfig = fontConfig,
                powerManager,
                timeTracker,
                batteryMonitor,
                flashlightMonitor,
                audioMonitor,
                locationMonitor,
                bluetoothMonitor,
                airplaneMonitor,
                networkMonitor,
                nfcMonitor,
                adaptiveConnectivity,
                connectivityMonitor,
                aiMonitor,
                xiaoAiMonitor,
                bixbyMonitor,
                accessibility,
                doNotDisturb
            )
        }
    }

    fun refreshReport(context: Context = appContext, rebuild: Boolean = false) {
        if (rebuild == true) {
            report = emptyList()
        }
        if (isDeepRowInitialized() == false || report.isEmpty() == true) {
            buildReportData(context, fontConfig = this.fontConfig)
        } else {
            updateReportData(context, fontConfig = this.fontConfig)
        }
    }

    fun updateAutoRefresh(idx: Int, enabled: Boolean, time: Long) {
        val config = RefreshCase.entries[idx]
        autoRefresh[idx] = enabled
        refreshTime[idx] = time
        Preferences.putBoolean(appContext, config.prefKey, enabled)
        Preferences.putLong(appContext, config.prefTimeKey, time)
    }

    // Function pointer callbacks table (C-style function pointer array)
    val updateAutoRefreshHandlers: Array<(Boolean, Long) -> Unit> = arrayOf(
        { enabled, time -> updateAutoRefresh(C.CASE_FOCUS, enabled, time) },
        { enabled, time -> updateAutoRefresh(C.CASE_AWAY, enabled, time) }
    )

    var themeMode by mutableIntStateOf(Preferences.getInt(appContext, "themeMode", C.THEME_SYSTEM))

    fun updateThemeMode(mode: Int) {
        themeMode = mode
        Preferences.putInt(appContext, "themeMode", mode)
    }

    var fontSizeMode by mutableIntStateOf(Preferences.getInt(appContext, "fontSizeMode", C.FONT_SIZE_SYSTEM))

    fun updateFontSizeMode(mode: Int) {
        fontSizeMode = mode
        Preferences.putInt(appContext, "fontSizeMode", mode)
    }

    fun onScreenPaused(context: Context) {
        tongue[C.CASE_AWAY] = currentLocale(context.resources.configuration)

        if (powerManager?.isInteractive == false && timeTracker.screenOffStartedAt == 0L) {
            timeTracker.screenOffStartedAt = System.currentTimeMillis()
        }
        val awayMinutes = refreshTime[C.CASE_AWAY] / 60_000L
        if ((autoRefresh[C.CASE_AWAY] && awayMinutes > 0 && batteryAlertThreshold > 0)
            && (userShutdown == false))
        {
            BatteryAlertWorker.schedule(context, awayMinutes)
        } else {
            BatteryAlertWorker.cancel(context)
        }
    }

    fun onScreenResumed(context: Context) {
        tongue[C.CASE_FOCUS] = currentLocale(context.resources.configuration)

        BatteryAlertWorker.cancel(context)

        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (intent != null) {
            updateBatteryLevel(intent, isResumedEvent = true)
        }
        if (powerManager?.isInteractive == true && timeTracker.screenOffStartedAt > 0L) {
            timeTracker.lastScreenOffDurationMs =
                System.currentTimeMillis() - timeTracker.screenOffStartedAt
            timeTracker.screenOffStartedAt = 0L
        }

        refreshReport(context, tongue[C.CASE_AWAY].language != tongue[C.CASE_FOCUS].language)

        tongue[C.CASE_AWAY] = tongue[C.CASE_FOCUS]
    }

    fun startTorchMonitoring() {
        flashlightMonitor.startListening()
    }

    fun stopTorchMonitoring() {
        flashlightMonitor.stopListening()
    }

    fun startAudioMonitoring() {
        audioMonitor.startListening()
    }

    fun stopAudioMonitoring() {
        audioMonitor.stopListening()
    }

    fun startGpsMonitoring() {
        locationMonitor.startListening()
    }

    fun stopGpsMonitoring() {
        locationMonitor.stopListening()
    }

    fun startBtMonitoring() {
        bluetoothMonitor.startListening()
    }

    fun stopBtMonitoring() {
        bluetoothMonitor.stopListening()
    }

    fun startAirplaneMonitoring() {
        airplaneMonitor.startListening()
    }

    fun stopAirplaneMonitoring() {
        airplaneMonitor.stopListening()
    }

    fun startNetworkMonitoring() {
        networkMonitor.startListening()
    }

    fun stopNetworkMonitoring() {
        networkMonitor.stopListening()
    }

    fun startNfcMonitoring() {
        nfcMonitor.startListening()
    }

    fun stopNfcMonitoring() {
        nfcMonitor.stopListening()
    }

    fun startAdaptiveConnectivityMonitoring() {
        adaptiveConnectivity.startListening()
    }

    fun stopAdaptiveConnectivityMonitoring() {
        adaptiveConnectivity.stopListening()
    }

    fun startConnectivityListening() {
        connectivityMonitor.startListening()
    }

    fun stopConnectivityListening() {
        connectivityMonitor.stopListening()
    }

    fun startAccessibilityListening() {
        accessibility.startListening()
    }

    fun stopAccessibilityListening() {
        accessibility.stopListening()
    }

    fun startDoNotDisturbListening() {
        doNotDisturb.startListening()
    }

    fun stopDoNotDisturbListening() {
        doNotDisturb.stopListening()
    }
}