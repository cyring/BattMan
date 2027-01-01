package fr.cyring.battman

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import fr.cyring.battman.Controller.TimeTracker
import fr.cyring.battman.ai.AiMonitor
import fr.cyring.battman.ai.BixbyMonitor
import fr.cyring.battman.ai.XiaoAiMonitor
import fr.cyring.battman.airplane.AirplaneMonitor
import fr.cyring.battman.audio.AudioMonitor
import fr.cyring.battman.battery.BatteryMonitor
import fr.cyring.battman.battery.BatteryMonitor.Companion.predictionMs
import fr.cyring.battman.battery.BatteryMonitor.Companion.timeRemainingMs
import fr.cyring.battman.battery.BatteryMonitor.Companion.updateBatteryLevel
import fr.cyring.battman.bluetooth.BluetoothMonitor
import fr.cyring.battman.camera.FlashlightMonitor
import fr.cyring.battman.display.DisplayInfo
import fr.cyring.battman.display.Display
import fr.cyring.battman.display.ScreenCasting
import fr.cyring.battman.location.LocationMonitor
import fr.cyring.battman.network.AdaptiveConnectivityMonitor
import fr.cyring.battman.network.ConnectivityMonitor
import fr.cyring.battman.network.NetworkMonitor
import fr.cyring.battman.network.NfcMonitor
import fr.cyring.battman.ui.AccessibilityMonitor
import fr.cyring.battman.ui.DoNotDisturbMonitor
import fr.cyring.battman.ui.IG
import java.time.Duration
import kotlin.Int
import kotlin.time.toKotlinDuration

data class ReportRow(
    val label: String,
    val store: AnnotatedString,
    val rule: String,
    val alt: Int? = null,
    var edit: Boolean? = false,
    val key: Int = 0
) {
    var value by mutableStateOf(store)
    var expr by mutableStateOf(rule)

    fun setRule(pair: Pair<String, Boolean>) {
        expr = pair.first
        edit = pair.second
    }
}

lateinit var deepRow: Array<ReportRow>

fun isDeepRowInitialized(): Boolean = ::deepRow.isInitialized

object Diagnostics {
    fun buildSystemInfo(): String = buildString {
        append ("${Build.MANUFACTURER} ${Build.MODEL} - Android ${Build.VERSION.RELEASE} - API ${Build.VERSION.SDK_INT}")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) append (" - SoC ${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}")
        append(" - ${Runtime.getRuntime().availableProcessors()} CPU")
    }

    fun updateReport(
        context: Context,
        intent: Intent,
        fontConfig: CentralFont?,
        powerManager: PowerManager?,
        timeTracker: TimeTracker,
        batteryMonitor: BatteryMonitor,
        flashLight: FlashlightMonitor,
        audioMonitor: AudioMonitor,
        locationMonitor: LocationMonitor,
        bluetoothMonitor: BluetoothMonitor,
        airplaneMonitor: AirplaneMonitor,
        networkMonitor: NetworkMonitor,
        nfcMonitor: NfcMonitor,
        adaptiveConnectivity: AdaptiveConnectivityMonitor,
        connectivityMonitor: ConnectivityMonitor,
        aiMonitor: AiMonitor,
        xiaoAiMonitor: XiaoAiMonitor,
        bixbyMonitor: BixbyMonitor,
        accessibility: AccessibilityMonitor,
        doNotDisturb: DoNotDisturbMonitor
    ) {
        val batteryManager = context.getSystemService(
            Context.BATTERY_SERVICE
        ) as BatteryManager

        updateBatteryLevel(intent)

        val status = batteryMonitor.buildStatus(context)

        predictionMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val duration: Duration? = powerManager?.batteryDischargePrediction
                duration?.toKotlinDuration()?.inWholeMilliseconds ?: -3L
            } catch (_: Exception) {
                -2L
            }
        } else {
            -1L
        }

        timeRemainingMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            batteryManager.computeChargeTimeRemaining()
        } else {
            -1L
        }

        val (timeRemaining, fullyChargedAt) = batteryMonitor.buildRemaining(context, timeRemainingMs)
        val (prediction, totallyEmptyAt) = batteryMonitor.buildPrediction(context, predictionMs, status)

        val display: DisplayInfo = Display.collect(context)

        val aiAS = aiMonitor.buildComponent(context, AiCapability.AI_SA_CAP, showVersion = true)
        val aiCore = aiMonitor.buildComponent(context, AiCapability.AI_CORE_CAP, showVersion = true)
        val aiPrompt = aiMonitor.buildComponent(context, AiCapability.AI_PROMPT_CAP)
        val aiNLP = aiMonitor.buildComponent(context, AiCapability.AI_NLP_CAP)
        val aiVLM = aiMonitor.buildComponent(context, AiCapability.AI_VLM_CAP)
        val aiSpeech = aiMonitor.buildComponent(context, AiCapability.AI_SPEECH_CAP)

        val xiaoAS = xiaoAiMonitor.buildComponent(context, AiCapability.AI_SA_CAP)
        val xiaoInput = xiaoAiMonitor.buildComponent(context, AiCapability.AI_PROMPT_CAP)
        val xiaoNLP = xiaoAiMonitor.buildComponent(context, AiCapability.AI_NLP_CAP)
        val xiaoSpeech = xiaoAiMonitor.buildComponent(context, AiCapability.AI_SPEECH_CAP)

        val bixbyAS = bixbyMonitor.buildComponent(context, AiCapability.AI_SA_CAP)
        val bixbyPrompt = bixbyMonitor.buildComponent(context, AiCapability.AI_PROMPT_CAP)
        val bixbyNLP = bixbyMonitor.buildComponent(context, AiCapability.AI_NLP_CAP)
        val bixbyVLM = bixbyMonitor.buildComponent(context, AiCapability.AI_VLM_CAP)
        val bixbySpeech = bixbyMonitor.buildComponent(context, AiCapability.AI_SPEECH_CAP)

        deepRow[C.LEVEL].value = batteryMonitor.buildLevel(); deepRow[C.LEVEL].setRule(batteryMonitor.ruleForLevel(context))
        deepRow[C.CYCLE].value = batteryMonitor.buildCycle(context, intent)
        deepRow[C.STATUS].value = status
        deepRow[C.HEALTH].value = batteryMonitor.buildHealth(context, intent)
        deepRow[C.TECH].value = batteryMonitor.buildTechnology(intent)
        deepRow[C.VOLTAGE].value = batteryMonitor.buildVoltage(context, intent)
        deepRow[C.TEMP].value = batteryMonitor.buildTemperature(context, intent)
        deepRow[C.ENERGY].value = batteryMonitor.buildEnergyCounter(context, batteryManager)
        deepRow[C.CHARGE].value = batteryMonitor.buildChargeCounter(context, batteryManager)
        deepRow[C.CURRENT].value = batteryMonitor.buildCurrentNow(context, batteryManager)
        deepRow[C.AVG].value = batteryMonitor.buildCurrentAverage(context, batteryManager)
        deepRow[C.FACTORY].value = batteryMonitor.buildFactoryCapacity(context)
        deepRow[C.EST_CAP].value = batteryMonitor.buildEstimatedCapacity(context, batteryManager)
        deepRow[C.PLUG].value = batteryMonitor.buildBatteryPlug(context, intent)
        deepRow[C.REMAIN].value = timeRemaining
        deepRow[C.FULL].value = fullyChargedAt
        deepRow[C.BAT_SAV].value = batteryMonitor.buildBatterySaver(context)
        deepRow[C.HEADROOM].value = batteryMonitor.buildThermalHeadroom(context, fontConfig?.columnWidth?.get(REPORT_RIGHT) ?: 12)
        deepRow[C.THERMAL].value = batteryMonitor.buildThermal(context)
        deepRow[C.PRESENT].value = batteryMonitor.buildBatteryPresent(context, intent)
        deepRow[C.BAT_LOW].value = batteryMonitor.buildLowBattery(context, intent)
        deepRow[C.PREDICT].value = prediction
        deepRow[C.EMPTY].value = totallyEmptyAt
        deepRow[C.ADAPT_CN].value = adaptiveConnectivity.buildAdaptiveConnectivityStatus(context)
        deepRow[C.DAT_SAVER].value = connectivityMonitor.buildDataSaver(context)
        deepRow[C.BRIGHT].value = Display.buildBrightness(context, display)
        deepRow[C.ADAPTIVE].value = Display.buildAdaptiveMode(context, display)
        deepRow[C.DARK_MOD].value = Display.buildDarkTheme(context, display)
        deepRow[C.NIGHT_LT].value = Display.buildNightLight(context, display)
        deepRow[C.INVERSION].value = Display.buildInversion(context, display)
        deepRow[C.EXTRA_DIM].value = Display.buildExtraDIM(context, display)
        deepRow[C.TOUCH].value = Display.buildTouchScreen(context, display)
        deepRow[C.UI_MODE].value = Display.buildUiMode(context, display)
        deepRow[C.SMOOTH].value = Display.buildSmoothDisplay(context, display)
        deepRow[C.DISP_RES].value = Display.buildResolutionMetrics(display)
        deepRow[C.DENSITY].value = Display.buildDensityMetrics(context, display)
        deepRow[C.HDR].value = Display.buildHDR(context, display)
        deepRow[C.ARR].value = Display.buildArr(context, display)
        deepRow[C.TIMEOUT].value = Display.buildScreenTimeout(context, display)
        deepRow[C.SCR_SAV].value = Display.buildScreenSaver(context, display)
        deepRow[C.SCR_OFF].value = Display.buildLastScreenOffDuration(context, timeTracker.lastScreenOffDurationMs)
        deepRow[C.AWAKE].value = Display.buildStayAwake(context, display)
        deepRow[C.SCR_CAST].value = ScreenCasting.buildScreenCasting(context)
        deepRow[C.DND].value = doNotDisturb.buildDndStatus(context)
        deepRow[C.TORCH].value = flashLight.buildTorchStatus(context)
        deepRow[C.AUDIO].value = audioMonitor.buildAudioStatus(context)
        deepRow[C.RINGER].value = audioMonitor.buildRingerStatus(context)
        deepRow[C.LOCATION].value = locationMonitor.buildLocationStatus(context)
        deepRow[C.BT_MOD].value = bluetoothMonitor.buildBluetoothStatus(context)
        deepRow[C.NFC].value = nfcMonitor.buildNfcStatus(context)
        deepRow[C.WIFI].value = networkMonitor.buildWiFiStatus(context)
        deepRow[C.CELLULAR].value = networkMonitor.buildCellularStatus(context)
        deepRow[C.INTERNET].value = networkMonitor.buildInternetStatus(context)
        deepRow[C.AIRPLANE].value = airplaneMonitor.buildAirplaneStatus(context)
        deepRow[C.A11Y_SVC].value = accessibility.buildServiceEnabled(context)
        deepRow[C.A11Y_TOUCH].value = accessibility.buildTouchExploration(context)
        deepRow[C.A11Y_SPK].value = accessibility.buildFeedbackSpoken(context)
        deepRow[C.A11Y_HAPTIC].value = accessibility.buildFeedbackHaptic(context)
        deepRow[C.A11Y_AUD].value = accessibility.buildFeedbackAudible(context)
        deepRow[C.A11Y_VIS].value = accessibility.buildFeedbackVisual(context)
        deepRow[C.A11Y_GEN].value = accessibility.buildFeedbackGeneric(context)
        deepRow[C.A11Y_BRA].value = accessibility.buildFeedbackBraille(context)
        deepRow[C.AI_AS].value = aiAS
        deepRow[C.AI_NPU].value = aiCore
        deepRow[C.AI_INPUT].value = aiPrompt
        deepRow[C.AI_NLP].value = aiNLP
        deepRow[C.AI_VLM].value = aiVLM
        deepRow[C.AI_VOICE].value = aiSpeech
        deepRow[C.XIAO_AS].value = xiaoAS
        deepRow[C.XIAO_INPUT].value = xiaoInput
        deepRow[C.XIAO_NLP].value = xiaoNLP
        deepRow[C.XIAO_VOICE].value = xiaoSpeech
        deepRow[C.BIXBY_AS].value = bixbyAS
        deepRow[C.BIXBY_INPUT].value = bixbyPrompt
        deepRow[C.BIXBY_NLP].value = bixbyNLP
        deepRow[C.BIXBY_VLM].value = bixbyVLM
        deepRow[C.BIXBY_VOICE].value = bixbySpeech
    }

    fun buildReport(
        context: Context,
        intent: Intent?,
        fontConfig: CentralFont?,
        powerManager: PowerManager?,
        timeTracker: TimeTracker,
        batteryMonitor: BatteryMonitor,
        flashLight: FlashlightMonitor,
        audioMonitor: AudioMonitor,
        locationMonitor: LocationMonitor,
        bluetoothMonitor: BluetoothMonitor,
        airplaneMonitor: AirplaneMonitor,
        networkMonitor: NetworkMonitor,
        nfcMonitor: NfcMonitor,
        adaptiveConnectivity: AdaptiveConnectivityMonitor,
        connectivityMonitor: ConnectivityMonitor,
        aiMonitor: AiMonitor,
        xiaoAiMonitor: XiaoAiMonitor,
        bixbyMonitor: BixbyMonitor,
        accessibility: AccessibilityMonitor,
        doNotDisturb: DoNotDisturbMonitor
    ): List<ReportRow> {

        if (intent == null) {
            deepRow = Array(C.DEEP_ROW_TAIL) {
                ReportRow("", AnnotatedString(""), "")
            }
            deepRow[C.DEEP_ROW_HEAD] = ReportRow(context.getString(R.string.unavailable), AnnotatedString(""), "")
            return deepRow.toList()
        }

        val batteryManager = context.getSystemService(
            Context.BATTERY_SERVICE
        ) as BatteryManager

        updateBatteryLevel(intent)

        val status = batteryMonitor.buildStatus(context)

        predictionMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val duration: Duration? = powerManager?.batteryDischargePrediction
                duration?.toKotlinDuration()?.inWholeMilliseconds ?: -3L
            } catch (_: Exception) {
                -2L
            }
        } else {
            -1L
        }

        timeRemainingMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            batteryManager.computeChargeTimeRemaining()
        } else {
            -1L
        }

        val (timeRemaining, fullyChargedAt) = batteryMonitor.buildRemaining(context, timeRemainingMs)
        val (prediction, totallyEmptyAt) = batteryMonitor.buildPrediction(context, predictionMs, status)

        val display: DisplayInfo = Display.collect(context)

        val aiAS = aiMonitor.buildComponent(context, AiCapability.AI_SA_CAP, showVersion = true)
        val aiCore = aiMonitor.buildComponent(context, AiCapability.AI_CORE_CAP, showVersion = true)
        val aiPrompt = aiMonitor.buildComponent(context, AiCapability.AI_PROMPT_CAP)
        val aiNLP = aiMonitor.buildComponent(context, AiCapability.AI_NLP_CAP)
        val aiVLM = aiMonitor.buildComponent(context, AiCapability.AI_VLM_CAP)
        val aiSpeech = aiMonitor.buildComponent(context, AiCapability.AI_SPEECH_CAP)

        val xiaoAS = xiaoAiMonitor.buildComponent(context, AiCapability.AI_SA_CAP)
        val xiaoPrompt = xiaoAiMonitor.buildComponent(context, AiCapability.AI_PROMPT_CAP)
        val xiaoNLP = xiaoAiMonitor.buildComponent(context, AiCapability.AI_NLP_CAP)
        val xiaoSpeech = xiaoAiMonitor.buildComponent(context, AiCapability.AI_SPEECH_CAP)

        val bixbyAS = bixbyMonitor.buildComponent(context, AiCapability.AI_SA_CAP)
        val bixbyPrompt = bixbyMonitor.buildComponent(context, AiCapability.AI_PROMPT_CAP)
        val bixbyNLP = bixbyMonitor.buildComponent(context, AiCapability.AI_NLP_CAP)
        val bixbyVLM = bixbyMonitor.buildComponent(context, AiCapability.AI_VLM_CAP)
        val bixbySpeech = bixbyMonitor.buildComponent(context, AiCapability.AI_SPEECH_CAP)

        fun row(labelId: Int, value: AnnotatedString, altId: Int? = null, rule: Pair<String, Boolean?> = "" to null): ReportRow {
            val (expr, edit) = rule
            return ReportRow(context.getString(labelId), value, expr, altId, edit, labelId).apply {
                this.expr = RuleStore.resolve(context, labelId, expr)
            }
        }

        deepRow = arrayOf(
            /* LEVEL    */  row(R.string.level, batteryMonitor.buildLevel(), rule = batteryMonitor.ruleForLevel(context)),
            /* CYCLE    */  row(R.string.cycle, batteryMonitor.buildCycle(context, intent)),
            /* STATUS   */  row(R.string.state, status),
            /* HEALTH   */  row(R.string.health, batteryMonitor.buildHealth(context, intent)),
            /* TECH     */  row(R.string.technology, batteryMonitor.buildTechnology(intent)),
            /* VOLTAGE  */  row(R.string.voltage, batteryMonitor.buildVoltage(context, intent)),
            /* TEMP     */  row(R.string.temperature, batteryMonitor.buildTemperature(context, intent)),
            /* ENERGY   */  row(R.string.energy_counter, batteryMonitor.buildEnergyCounter(context, batteryManager)),
            /* CHARGE   */  row(R.string.charge_counter, batteryMonitor.buildChargeCounter(context, batteryManager)),
            /* CURRENT  */  row(R.string.current_now, batteryMonitor.buildCurrentNow(context, batteryManager)),
            /* AVG      */  row(R.string.current_average, batteryMonitor.buildCurrentAverage(context, batteryManager)),
            /* FACTORY  */  row(R.string.factory_capacity, batteryMonitor.buildFactoryCapacity(context)),
            /* EST_CAP  */  row(R.string.estimation, batteryMonitor.buildEstimatedCapacity(context, batteryManager)),
            /* PLUG     */  row(R.string.battery_plugged, batteryMonitor.buildBatteryPlug(context, intent)),
            /* REMAIN   */  row(R.string.time_remaining, timeRemaining),
            /* FULL     */  row(R.string.fully_charged, fullyChargedAt),
            /* BAT_SAV  */  row(R.string.battery_saver, batteryMonitor.buildBatterySaver(context)),
            /* HEADROOM */  row(R.string.thermal_headroom, batteryMonitor.buildThermalHeadroom(context, fontConfig?.columnWidth?.get(REPORT_RIGHT) ?: 12)),
            /* THERMAL  */  row(R.string.thermal_status, batteryMonitor.buildThermal(context)),
            /* PRESENT  */  row(R.string.battery_present, batteryMonitor.buildBatteryPresent(context, intent)),
            /* BAT_LOW  */  row(R.string.battery_low, batteryMonitor.buildLowBattery(context, intent)),
            /* PREDICT  */  row(R.string.prediction, prediction),
            /* EMPTY    */  row(R.string.totally_empty, totallyEmptyAt),
            /* ADAPT_CN */  row(R.string.adaptive_cn, adaptiveConnectivity.buildAdaptiveConnectivityStatus(context)),
            /* DAT_SAVER*/  row(R.string.data_saver, connectivityMonitor.buildDataSaver(context)),
            /* BRIGHT   */  row(R.string.brightness, Display.buildBrightness(context, display)),
            /* ADAPTIVE */  row(R.string.adaptive, Display.buildAdaptiveMode(context, display)),
            /* DARK_MOD */  row(R.string.mode_dark, Display.buildDarkTheme(context, display)),
            /* NIGHT_LT */  row(R.string.night_light, Display.buildNightLight(context, display)),
            /* INVERSION*/  row(R.string.inversion, Display.buildInversion(context, display)),
            /* EXTRA_DIM*/  row(R.string.extra_dim, Display.buildExtraDIM(context, display)),
            /* TOUCH    */  row(R.string.touchscreen, Display.buildTouchScreen(context, display)),
            /* UI_MODE  */  row(R.string.ui, Display.buildUiMode(context, display)),
            /* SMOOTH   */  row(R.string.refresh_rate, Display.buildSmoothDisplay(context, display)),
            /* DISP_RES */  row(R.string.resolution, Display.buildResolutionMetrics(display)),
            /* DENSITY  */  row(R.string.density, Display.buildDensityMetrics(context, display)),
            /* HDR      */  row(R.string.hdr, Display.buildHDR(context, display)),
            /* ARR      */  row(R.string.arr, Display.buildArr(context, display)),
            /* TIMEOUT  */  row(R.string.screen_timeout, Display.buildScreenTimeout(context, display)),
            /* SCR_SAV  */  row(R.string.screen_saver, Display.buildScreenSaver(context, display)),
            /* SCR_OFF  */  row(R.string.screen_off, Display.buildLastScreenOffDuration(context, timeTracker.lastScreenOffDurationMs)),
            /* AWAKE    */  row(R.string.stay_awake, Display.buildStayAwake(context, display)),
            /* SCR_CAST */  row(R.string.screen_cast, ScreenCasting.buildScreenCasting(context)),
            /* DND      */  row(R.string.dnd, doNotDisturb.buildDndStatus(context)),
            /* TORCH    */  row(R.string.torch, flashLight.buildTorchStatus(context)),
            /* AUDIO    */  row(R.string.microphone, audioMonitor.buildAudioStatus(context)),
            /* RINGER   */  row(R.string.ringer, audioMonitor.buildRingerStatus(context)),
            /* LOCATION */  row(R.string.location, locationMonitor.buildLocationStatus(context)),
            /* BT_MOD   */  row(R.string.bluetooth, bluetoothMonitor.buildBluetoothStatus(context)),
            /* NFC      */  row(R.string.nfc, nfcMonitor.buildNfcStatus(context)),
            /* WIFI     */  row(R.string.wifi, networkMonitor.buildWiFiStatus(context)),
            /* CELLULAR */  row(R.string.cellular, networkMonitor.buildCellularStatus(context)),
            /* INTERNET */  row(R.string.internet, networkMonitor.buildInternetStatus(context)),
            /* AIRPLANE */  row(R.string.airplane, airplaneMonitor.buildAirplaneStatus(context)),
            /* A11Y_SVC */  row(R.string.accessibility, accessibility.buildServiceEnabled(context)),
            /* A11Y_TOUCH*/ row(R.string.touchExploration, accessibility.buildTouchExploration(context)),
            /* A11Y_SPK */  row(R.string.feedbackSpoken, accessibility.buildFeedbackSpoken(context)),
            /* A11Y_HAPTIC*/row(R.string.feedbackHaptic, accessibility.buildFeedbackHaptic(context)),
            /* A11Y_AUD */  row(R.string.feedbackAudible, accessibility.buildFeedbackAudible(context)),
            /* A11Y_VIS */  row(R.string.feedbackVisual, accessibility.buildFeedbackVisual(context)),
            /* A11Y_GEN */  row(R.string.feedbackGeneric, accessibility.buildFeedbackGeneric(context)),
            /* A11Y_BRA */  row(R.string.feedbackBraille, accessibility.buildFeedbackBraille(context)),
            /* AI_AS    */  row(R.string.ai_as, aiAS),
            /* AI_NPU   */  row(R.string.ai_core, aiCore),
            /* AI_INPUT */  row(R.string.ai_prompt, aiPrompt),
            /* AI_NLP   */  row(R.string.ai_nlp, aiNLP),
            /* AI_VLM   */  row(R.string.ai_vlm, aiVLM),
            /* AI_VOICE */  row(R.string.ai_speech, aiSpeech),
            /* XIAO_AS  */  row(R.string.xiao_as, xiaoAS),
            /* XIAO_INPUT*/ row(R.string.xiao_prompt, xiaoPrompt),
            /* XIAO_NLP */  row(R.string.xiao_nlp, xiaoNLP),
            /* XIAO_VOICE*/ row(R.string.xiao_speech, xiaoSpeech),
            /* BIXBY_AS */  row(R.string.bixby_as, bixbyAS),
            /* BIXBY_INPUT*/row(R.string.bixby_prompt, bixbyPrompt),
            /* BIXBY_NLP*/  row(R.string.bixby_nlp, bixbyNLP),
            /* BIXBY_VLM*/  row(R.string.bixby_vlm, bixbyVLM),
            /* BIXBY_VOICE*/row(R.string.bixby_speech, bixbySpeech)
        )
        return listOf(
            deepRow[C.LEVEL],
            deepRow[C.CYCLE],
            deepRow[C.STATUS],
            deepRow[C.HEALTH],
            deepRow[C.TECH],

            ReportRow(IG.ZAP, AnnotatedString(""), "", R.string._zap_),    /* ⚡ */

            deepRow[C.VOLTAGE],
            deepRow[C.TEMP],
            deepRow[C.ENERGY],
            deepRow[C.CHARGE],
            deepRow[C.CURRENT],
            deepRow[C.AVG],
            deepRow[C.FACTORY],
            deepRow[C.EST_CAP],

            ReportRow(IG.ELECTRIC_PLUG, AnnotatedString(""), "", R.string._electric_plug_),

            deepRow[C.PLUG],
            deepRow[C.REMAIN],
            deepRow[C.FULL],
            deepRow[C.BAT_SAV],

            ReportRow(IG.BATTERY, AnnotatedString(""), "", R.string._battery_),

            deepRow[C.HEADROOM],
            deepRow[C.THERMAL],
            deepRow[C.PRESENT],
            deepRow[C.BAT_LOW],
            deepRow[C.PREDICT],
            deepRow[C.EMPTY],
            deepRow[C.ADAPT_CN],
            deepRow[C.DAT_SAVER],

            ReportRow(IG.DISPLAY, AnnotatedString(""), "", R.string._display_),

            deepRow[C.BRIGHT],
            deepRow[C.ADAPTIVE],
            deepRow[C.DARK_MOD],
            deepRow[C.NIGHT_LT],
            deepRow[C.INVERSION],
            deepRow[C.EXTRA_DIM],
            deepRow[C.TOUCH],
            deepRow[C.UI_MODE],
            deepRow[C.SMOOTH],
            deepRow[C.DISP_RES],
            deepRow[C.DENSITY],
            deepRow[C.HDR],
            deepRow[C.ARR],

            ReportRow(IG.ALARM_CLOCK, AnnotatedString(""), "", R.string._alarm_clock_), /* ⏰ */

            deepRow[C.TIMEOUT],
            deepRow[C.SCR_SAV],
            deepRow[C.SCR_OFF],
            deepRow[C.AWAKE],
            deepRow[C.SCR_CAST],
            deepRow[C.DND],

            ReportRow(IG.GEAR, AnnotatedString(""), "", R.string._gear_),

            deepRow[C.TORCH],
            deepRow[C.AUDIO],
            deepRow[C.RINGER],
            deepRow[C.LOCATION],
            deepRow[C.BT_MOD],
            deepRow[C.NFC],
            deepRow[C.WIFI],
            deepRow[C.CELLULAR],
            deepRow[C.INTERNET],
            deepRow[C.AIRPLANE],

            ReportRow(IG.ACCESSIBILITY, AnnotatedString(""), "", R.string._ai_),

            deepRow[C.A11Y_SVC],
            deepRow[C.A11Y_TOUCH],
            deepRow[C.A11Y_SPK],
            deepRow[C.A11Y_HAPTIC],
            deepRow[C.A11Y_AUD],
            deepRow[C.A11Y_VIS],
            deepRow[C.A11Y_GEN],
            deepRow[C.A11Y_BRA],

            ReportRow(IG.AI, AnnotatedString(""), "", R.string._ai_),

            deepRow[C.AI_AS],
            deepRow[C.AI_NPU],
            deepRow[C.AI_INPUT],
            deepRow[C.AI_NLP],
            deepRow[C.AI_VLM],
            deepRow[C.AI_VOICE],

            ReportRow(IG.XIAO, AnnotatedString(""), "", R.string._ai_),

            deepRow[C.XIAO_AS],
            deepRow[C.XIAO_INPUT],
            deepRow[C.XIAO_NLP],
            deepRow[C.XIAO_VOICE],

            ReportRow(IG.BIXBY, AnnotatedString(""), "", R.string._ai_),

            deepRow[C.BIXBY_AS],
            deepRow[C.BIXBY_INPUT],
            deepRow[C.BIXBY_NLP],
            deepRow[C.BIXBY_VLM],
            deepRow[C.BIXBY_VOICE]
        )
    }
}