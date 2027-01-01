package fr.cyring.battman

import android.Manifest.permission
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color.TRANSPARENT
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.core.view.WindowInsetsControllerCompat
import fr.cyring.battman.CentralColor.AlertBattery
import fr.cyring.battman.CentralColor.Attributes
import fr.cyring.battman.CentralColor.UI
import fr.cyring.battman.battery.BatteryEventReceiver
import fr.cyring.battman.battery.BatteryMonitor
import fr.cyring.battman.ui.BootSplash
import fr.cyring.battman.ui.IG
import fr.cyring.battman.ui.appendInlineIcon
import fr.cyring.battman.ui.buildSingleGlyphLabel
import fr.cyring.battman.ui.buildCollapsibleLabel
import fr.cyring.battman.ui.components.BasicDialog
import fr.cyring.battman.ui.components.BatteryHeader
import fr.cyring.battman.ui.components.NavigationDrawer
import fr.cyring.battman.ui.glyphVectorFor
import fr.cyring.battman.ui.rememberInlineGlyphContent
import fr.cyring.battman.ui.theme.BattManTheme
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

const val REPORT_LEFT: Int = 0
const val REPORT_RIGHT: Int = 1

const val LEFT_WEIGHT: Float = 1.5f
const val RIGHT_WEIGHT: Float = 1.0f

object M {
    val waitingStyle: SpanStyle = SpanStyle(
        textDecoration = TextDecoration.None,
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.ExtraLight
    )
    val labelOff: SpanStyle = SpanStyle(color = Color.Gray.copy(alpha = 0.87f))
}

fun String.waitingStyle(): AnnotatedString = buildAnnotatedString {
    withStyle(style = M.waitingStyle) { append(this@waitingStyle) }
}

data class CentralColor (
    val ui: UI,
    val dialog: Dialog,
    val nominal: AlertBattery,
    val issue: AlertBattery,
    val plus: Color,
    val splash: Attributes
) {
    data class UI (
        val primary: Color,
        val secondary: Color,
        val barChart: Color,
        val barMark: Color,
        val action: Color,
        val label: Color,
        val misc: Color,
        val rule: Color,
        val sep: Color
    )
    data class Dialog (
        val surface: Color,
        val action: Color,
        val caption: Color
    )
    data class AlertBattery (
        val level: Color,
        val sign: Color
    )
    data class Attributes (
        val foreground: Color,
        val background: Color
    )
}

@Composable
fun centralColor(): CentralColor {
    return CentralColor(
        ui = UI(
            primary = MaterialTheme.colorScheme.primary,
            secondary = MaterialTheme.colorScheme.outline,
            barChart = MaterialTheme.colorScheme.surfaceVariant,
            barMark = MaterialTheme.colorScheme.onSurface,
            action = MaterialTheme.colorScheme.primary,
            label = MaterialTheme.colorScheme.onSurfaceVariant,
            misc = MaterialTheme.colorScheme.primaryFixedDim,
            rule = MaterialTheme.colorScheme.tertiary,
            sep = MaterialTheme.colorScheme.outlineVariant
        ),
        dialog = CentralColor.Dialog(
            surface = MaterialTheme.colorScheme.surfaceContainerHigh,
            action = MaterialTheme.colorScheme.primary,
            caption = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        nominal = AlertBattery(
            level = MaterialTheme.colorScheme.primary,
            sign = MaterialTheme.colorScheme.tertiary
        ),
        issue = AlertBattery(
            level = MaterialTheme.colorScheme.error,
            sign = MaterialTheme.colorScheme.onErrorContainer
        ),
        plus = MaterialTheme.colorScheme.secondary,
        splash = Attributes(
            foreground = MaterialTheme.colorScheme.onSurfaceVariant,
            background = MaterialTheme.colorScheme.surface
        )
    )
}

@Suppress("ArrayInDataClass")
data class CentralFont (
    val appStyle: AppStyle,
    val levelStyle: TextStyle,
    val reportStyle: TextStyle,
    val minReportFontSize: Array<TextUnit>,
    val expressionStyle: TextStyle,
    val sysInfoStyle: TextStyle,
    val menuStyle: TextStyle,
    val drawerStyle: DrawerStyle,
    val captionStyle: TextStyle,
    val dialogStyle: DialogStyle,
    val splashStyle: TextStyle,
    var lineHeight: Dp = 16.dp,
    val columnWidth: IntArray
) {
    data class AppStyle(
        val title: TextStyle,
        val subTitle: TextStyle
    )
    data class DrawerStyle(
        val header: TextStyle,
        val footer: TextStyle
    )
    data class DialogStyle(
        val title: TextStyle,
        val button: TextStyle,
        val description: TextStyle
    )
}

@Composable
fun centralFont(fontSizeMode: Int = C.FONT_SIZE_SYSTEM, cfg: Configuration): CentralFont {
    val typography = MaterialTheme.typography
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    fun computeWidth(reportStyle: TextStyle, cfg: Configuration): Pair<Int, Int> {
        val paragraph = "ABCDEFGHIJKLMNOPQRSTUVWXYZ1234567890"
        val colPadding = 16.dp + 16.dp
        val leftWeight = LEFT_WEIGHT / (LEFT_WEIGHT + RIGHT_WEIGHT)
        val rightWeight = RIGHT_WEIGHT / (LEFT_WEIGHT + RIGHT_WEIGHT)
        val availableWidthPx = with(density) { (cfg.screenWidthDp.dp - colPadding).coerceAtLeast(0.dp).toPx() }
        val measuredWidth = textMeasurer.measure(paragraph, style = reportStyle).size.width.toFloat()
        val charWidthPx = (measuredWidth / paragraph.length.toFloat()).coerceAtLeast(1f)

        return Pair(
            ((availableWidthPx * leftWeight) / charWidthPx).toInt(),
            ((availableWidthPx * rightWeight) / charWidthPx).toInt()
        )
    }

    return remember(fontSizeMode, typography, density) {

        fun mapStyle(
            options: Array<TextStyle>,
            fontFamily: FontFamily = FontFamily.Default
        ): TextStyle {
            val baseStyle = options.getOrElse(fontSizeMode) { options[1] }
            return baseStyle.copy(fontFamily = fontFamily)
        }

        val reportStyle = mapStyle(
            arrayOf(
                /* FONT_SIZE_SYSTEM */  typography.bodyLarge,
                /* FONT_SIZE_SMALL  */  typography.bodySmall,
                /* FONT_SIZE_MEDIUM */  typography.bodyMedium,
                /* FONT_SIZE_LARGE  */  typography.bodyLarge.copy(fontSize = (typography.bodyLarge.fontSize.value * 1.25f).sp)
            ),
            fontFamily = FontFamily.Monospace
        )

        val menuStyle = mapStyle(
            arrayOf(
                typography.titleMedium,
                typography.titleSmall,
                typography.titleMedium,
                typography.titleLarge
            ),
            fontFamily = FontFamily.Default
        )

        val captionStyle = mapStyle(
            arrayOf(
                typography.titleSmall,
                typography.titleSmall,
                typography.titleMedium,
                typography.titleMedium
            ),
            fontFamily = FontFamily.Default
        )

        val dialogTitleStyle = mapStyle(
            arrayOf(
                typography.titleLarge,
                typography.titleSmall,
                typography.titleMedium,
                typography.titleLarge
            ),
            fontFamily = FontFamily.Default
        )

        val dialogButtonStyle = mapStyle(
            arrayOf(
                typography.bodyLarge,
                typography.bodySmall,
                typography.bodyMedium,
                typography.bodyLarge
            ),
            fontFamily = FontFamily.Default
        )

        val dialogDescStyle = mapStyle(
            arrayOf(
                typography.bodyMedium,
                typography.bodySmall,
                typography.bodySmall,
                typography.bodyMedium
            ),
            fontFamily = FontFamily.Default
        )

        val minReportFontSize = arrayOf(
            (reportStyle.fontSize.value * 0.65f).sp, /* REPORT_LEFT  */
            (reportStyle.fontSize.value * 0.60f).sp  /* REPORT_RIGHT */
        )

        val computedWidth = computeWidth(reportStyle, cfg)

        CentralFont(
            appStyle = CentralFont.AppStyle(
                title = typography.headlineMedium,
                subTitle = typography.headlineSmall
            ),
            levelStyle = typography.displayLarge,
            reportStyle = reportStyle,
            minReportFontSize = minReportFontSize,
            expressionStyle = reportStyle.copy(fontSize = reportStyle.fontSize * 0.75f),
            sysInfoStyle = typography.bodySmall.copy(
                fontFamily = FontFamily.Monospace
            ),
            menuStyle = menuStyle,
            drawerStyle = CentralFont.DrawerStyle(
                header = typography.headlineSmall,
                footer = typography.bodyMedium
            ),
            captionStyle = captionStyle,
            dialogStyle = CentralFont.DialogStyle(
                title = dialogTitleStyle,
                button = dialogButtonStyle,
                description = dialogDescStyle
            ),
            splashStyle = typography.headlineLarge,
            lineHeight = with(density) {
                typography.labelSmall.lineHeight.toDp()
            },
            columnWidth = intArrayOf(computedWidth.first, computedWidth.second)
        )
    }
}

class MainActivity : ComponentActivity() {
    private val controller: Controller by viewModels()
    private val batteryMonitor by lazy { BatteryMonitor(application, controller) }
    private val batteryEventReceiver = BatteryEventReceiver()

    override fun onPause() {
        super.onPause()

        controller.onScreenPaused(this)

        try {
            unregisterReceiver(batteryEventReceiver)
        } catch (_: Exception) {
            /* NOP */
        }

        controller.stopTorchMonitoring()
        controller.stopAudioMonitoring()
        controller.stopGpsMonitoring()
        controller.stopBtMonitoring()
        controller.stopAirplaneMonitoring()
        controller.stopNetworkMonitoring()
        controller.stopNfcMonitoring()
        controller.stopAdaptiveConnectivityMonitoring()
        controller.stopConnectivityListening()
        controller.stopAccessibilityListening()
        controller.stopDoNotDisturbListening()
    }

    override fun onResume() {
        super.onResume()

        controller.onScreenResumed(this)

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(batteryEventReceiver, filter, RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(batteryEventReceiver, filter)
            }
        } catch (_: Exception) { /* NOP */ }

        controller.startTorchMonitoring()
        controller.startAudioMonitoring()
        controller.startGpsMonitoring()
        controller.startBtMonitoring()
        controller.startAirplaneMonitoring()
        controller.startNetworkMonitoring()
        controller.startNfcMonitoring()
        controller.startAdaptiveConnectivityMonitoring()
        controller.startConnectivityListening()
        controller.startAccessibilityListening()
        controller.startDoNotDisturbListening()
    }

    private fun applySystemBarsStyle(darkTheme: Boolean) {
        val barStyle = if (darkTheme) {
            SystemBarStyle.dark(TRANSPARENT)
        } else {
            SystemBarStyle.light(TRANSPARENT, TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)

        val controllerCompat = WindowInsetsControllerCompat(window, window.decorView)
        controllerCompat.isAppearanceLightStatusBars = !darkTheme
        controllerCompat.isAppearanceLightNavigationBars = !darkTheme
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            val savedLang = Preferences.getString(this, "appLanguage")
            if (savedLang.isNullOrEmpty() == false) {
                restoreLocaleFromTag(
                    ctx = this,
                    cfg = resources.configuration,
                    languageTag = savedLang,
                    targetContext = applicationContext
                )
            }
        }

        val initialDarkTheme = when (controller.themeMode) {
            C.THEME_LIGHT -> false
            C.THEME_DARK -> true
            else -> (resources.configuration.uiMode
                    and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
        applySystemBarsStyle(initialDarkTheme)

        controller.init(resources.configuration)

        @Composable
        fun makeScaffold(
            drawerState: DrawerState,
            centralColor: CentralColor,
            fontConfig: CentralFont
        ) {
            val report = controller.report
            val batteryPercent = BatteryMonitor.batteryPercent
            val sysInfo = Diagnostics.buildSystemInfo()
            val coroutineScope = rememberCoroutineScope()

            Scaffold(
                modifier = Modifier.fillMaxSize()
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                ) {
                    BatteryHeader(
                        this@MainActivity,
                        controller = controller,
                        centralColor = centralColor,
                        fontConfig = fontConfig,
                        onOpenDrawer = {
                            coroutineScope.launch { drawerState.open() }
                        }
                    )

                    Spacer(modifier = Modifier.height(fontConfig.lineHeight * 0.25f))

                    // Management rules
                    val levelColor: Color
                    var signColor: Color
                    val signText: AnnotatedString
                    val signDesc: String
                    val signState: String

                    if (batteryPercent > BatteryMonitor.batteryAlertThreshold) {
                        levelColor = centralColor.nominal.level
                        signColor = centralColor.nominal.sign
                    } else {
                        levelColor = centralColor.issue.level
                        signColor = centralColor.issue.sign
                    }
                    if (BatteryMonitor.predictionMs > 0L) {
                        val formattedDuration = BatteryMonitor.predictionMs.milliseconds.toComponents { d, h, m, _, _ -> if (d > 0) stringResource(R.string.duration_d_h_str_format, d, h) else if (h > 0) stringResource(R.string.duration_h_m_str_format, h, m) else stringResource(R.string.duration_m_str_format, m) }
                        signText = buildAnnotatedString {
                            appendInlineIcon(IG.ARROW_DOWN, alternateText = stringResource(R.string._arrow_down_))
                            append(' ')
                            append(formattedDuration)
                        }
                        signDesc = formattedDuration
                        signState = stringResource(R.string.state_discharging)
                    }
                    else if (BatteryMonitor.timeRemainingMs > 0L)
                    {
                        signColor = centralColor.plus
                        val formattedDuration = BatteryMonitor.timeRemainingMs.milliseconds.toComponents { d, h, m, _, _ -> if (d > 0) stringResource(R.string.duration_d_h_str_format, d, h) else if (h > 0) stringResource(R.string.duration_h_m_str_format, h, m) else stringResource(R.string.duration_m_str_format, m) }
                        signText = buildAnnotatedString {
                            appendInlineIcon(IG.ARROW_UP, alternateText = stringResource(R.string._arrow_up_))
                            append(' ')
                            append(formattedDuration)
                        }
                        signDesc = formattedDuration
                        signState = stringResource(R.string.state_charging)
                    } else {
                        signText = AnnotatedString("")
                        signDesc = ""
                        signState = ""
                    }
                    SelectionContainer {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = signText,
                                inlineContent = rememberInlineGlyphContent(tint = signColor),
                                color = signColor,
                                style = TextStyle(fontSize = 24.sp),
                                modifier = Modifier
                                    .padding(start = 16.dp, bottom = 16.dp)
                                    .semantics {
                                        contentDescription = signDesc
                                        stateDescription = signState
                                    },
                            )
                            Text(
                                text = buildAnnotatedString {
                                    append(batteryPercent.toString())
                                    withStyle(style = SpanStyle(fontSize = 24.sp)) {
                                        append("%")
                                    }
                                },
                                style = fontConfig.levelStyle,
                                textAlign = TextAlign.Right,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 16.dp),
                                color = levelColor
                            )
                        }
                    }

                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(fontConfig.lineHeight)
                            .background(
                                color = centralColor.ui.barChart,
                                shape = RoundedCornerShape(8.dp)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(batteryPercent / 100f)
                                .background(
                                    color = levelColor,
                                    shape = RoundedCornerShape(8.dp)
                                )
                        )

                        if (BatteryMonitor.batteryAlertThreshold > 0) {
                            val markerSize = fontConfig.lineHeight * 0.4f
                            val fraction = BatteryMonitor.batteryAlertThreshold / 100f
                            val markerOffset = (maxWidth * fraction) - (markerSize / 2)

                            Box(
                                modifier = Modifier
                                    .size(markerSize)
                                    .align(Alignment.CenterStart)
                                    .offset(x = markerOffset)
                                    .background(
                                        color = centralColor.ui.barMark,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(fontConfig.lineHeight * 0.75f))

                    var isRefreshing by remember { mutableStateOf(false) }

                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = {
                            isRefreshing = true
                            coroutineScope.launch {
                                controller.refreshReport(this@MainActivity)
                                isRefreshing = false
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        DiagnosticsReport(centralColor, fontConfig, rows = report, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(modifier = Modifier.height(fontConfig.lineHeight * 0.5f))

                    // Quarter-width centered separator line
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.fillMaxWidth(0.25f),
                            color = centralColor.ui.sep
                        )
                    }
                    Spacer(modifier = Modifier.height(fontConfig.lineHeight * 0.5f))

                    SelectionContainer {
                        Text(
                            text = sysInfo,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            color = centralColor.ui.secondary,
                            style = fontConfig.sysInfoStyle,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .basicMarquee(
                                    animationMode = MarqueeAnimationMode.Immediately,
                                    iterations = Int.MAX_VALUE,
                                    initialDelayMillis = 3500
                                )
                        )
                    }
                }
            }
        }

        setContent {
            val themeMode = controller.themeMode

            val darkTheme = when (themeMode) {
                C.THEME_LIGHT -> false
                C.THEME_DARK -> true
                else -> isSystemInDarkTheme()
            }

            val dialogStack = remember { mutableStateListOf<BasicDialog>() }

            val bootSplash = BootSplash(stringResource(R.string.boot_splash))

            LaunchedEffect(darkTheme) {
                applySystemBarsStyle(darkTheme)
            }

            BattManTheme(darkTheme = darkTheme) {
                val centralColor = centralColor()
                val fontConfig: CentralFont = centralFont(controller.fontSizeMode, resources.configuration)

                controller.fontConfig = fontConfig

                dialogStack.forEach { dialog ->
                    dialog.Render(
                        centralColor = centralColor,
                        fontConfig = fontConfig,
                        onDismiss = { dialogStack.remove(dialog) }
                    )
                }

                val drawerState: DrawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

                Box(modifier = Modifier.fillMaxSize()) {
                    bootSplash.Run(
                        centralColor,
                        fontConfig,
                        fadeDurationMs = 2200,
                        onFinished = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                if (checkSelfPermission(permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                    requestPermissions(arrayOf(permission.POST_NOTIFICATIONS), 101)
                                }
                            }
                        }
                    ) {
                        NavigationDrawer(
                            mainActivity = this@MainActivity,
                            controller = controller,
                            drawerState = drawerState,
                            batteryMonitor = batteryMonitor,
                            onPushDialog = { dialog -> dialogStack.add(dialog) }
                        ) {
                            makeScaffold(drawerState, centralColor, fontConfig)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsReport(
    centralColor: CentralColor,
    fontConfig: CentralFont,
    rows: List<ReportRow>,
    modifier: Modifier = Modifier
) {
    var indexForSelectedRow by remember { mutableStateOf<Int?>(null) }

    SelectionContainer(modifier = modifier) {
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            itemsIndexed(rows) { index, row ->
                when {
                    // Case 1: ("", "") -> Blank line separator
                    row.label.isEmpty() && row.value.isEmpty() -> {
                        Spacer(modifier = Modifier.height(fontConfig.lineHeight))
                    }
                    // Case 2: ("@", "") -> Unique pictogram only
                    row.value.isEmpty() -> {
                        val glyphLabel = buildSingleGlyphLabel(
                            glyphId = row.label,
                            alt = row.alt?.let { stringResource(it) } ?: " ",
                            icon = glyphVectorFor(row.label)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = glyphLabel.text,
                                inlineContent = glyphLabel.inlineContent,
                                style = fontConfig.reportStyle
                            )
                        }
                    }
                    // Case 3: Standard data row (label & value)
                    else -> {
                        val canExpand = row.expr.isNotEmpty() && (row.edit == false)
                        val isSelected = canExpand && (indexForSelectedRow == index)
                        val collapsibleLabel = buildCollapsibleLabel(
                            label = row.label,
                            hasExpr = canExpand,
                            isExpanded = isSelected
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize()
                                .then(
                                    if (canExpand) {
                                        Modifier.clickable {
                                            indexForSelectedRow = if (isSelected) null else index
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = collapsibleLabel.text,
                                    inlineContent = collapsibleLabel.inlineContent,
                                    modifier = Modifier.weight(LEFT_WEIGHT),
                                    maxLines = 1,
                                    softWrap = false,
                                    lineHeight = 1.75.em,
                                    autoSize = TextAutoSize.StepBased(
                                        minFontSize = fontConfig.minReportFontSize[REPORT_LEFT],
                                        maxFontSize = fontConfig.reportStyle.fontSize
                                    ),
                                    style = fontConfig.reportStyle
                                )

                                Text(
                                    text = row.value,
                                    inlineContent = rememberInlineGlyphContent(),
                                    modifier = Modifier.weight(RIGHT_WEIGHT),
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    softWrap = false,
                                    lineHeight = 1.75.em,
                                    autoSize = TextAutoSize.StepBased(
                                        minFontSize = fontConfig.minReportFontSize[REPORT_RIGHT],
                                        maxFontSize = fontConfig.reportStyle.fontSize
                                    ),
                                    style = fontConfig.reportStyle
                                )
                            }

                            if ((isSelected == true) && row.expr.isNotEmpty()) {
                                if (row.edit == false) {
                                    Text(
                                        text = row.expr,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 24.dp)
                                            .basicMarquee(
                                                animationMode = MarqueeAnimationMode.Immediately,
                                                iterations = Int.MAX_VALUE,
                                                initialDelayMillis = 400
                                            ),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip,
                                        style = fontConfig.expressionStyle,
                                        color = centralColor.ui.rule
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}