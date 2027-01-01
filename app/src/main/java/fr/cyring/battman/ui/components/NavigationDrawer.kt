package fr.cyring.battman.ui.components

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import fr.cyring.battman.AppConfig
import fr.cyring.battman.C
import fr.cyring.battman.CentralColor
import fr.cyring.battman.CentralFont
import fr.cyring.battman.Controller
import fr.cyring.battman.MainActivity
import fr.cyring.battman.Preferences
import fr.cyring.battman.R
import fr.cyring.battman.battery.BatteryMonitor
import fr.cyring.battman.centralColor
import fr.cyring.battman.centralFont
import fr.cyring.battman.currentLocale
import fr.cyring.battman.languageList
import fr.cyring.battman.restoreLocaleFromTag
import fr.cyring.battman.ui.IG
import fr.cyring.battman.ui.glyphVectorFor
import kotlinx.coroutines.launch
import kotlin.collections.indexOf
import kotlin.collections.indexOfLast
import kotlin.collections.lastIndex
import kotlin.math.roundToInt

private val TIME_FORMATTERS: Array<(Int) -> String> = arrayOf(
    { sec -> "$sec s" },
    { min ->
        val h = min / 60
        val m = min % 60
        when {
            h > 0 && m > 0 -> "$h h $m min"
            h > 0 -> "$h h"
            else -> "$m min"
        }
    }
)

private val icons = listOf(
    glyphVectorFor(IG.RENEW),
    glyphVectorFor(IG.SCHEDULE)
)

private val maxValue = intArrayOf(
    C.MAX_TIME_FOCUS.toInt() / 1000,
    C.MAX_TIME_AWAY.toInt()
)

private val median = 10 + (maxValue[C.CASE_FOCUS] - 10) / 2

private val stepValuesList = arrayOf(
    intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, median, maxValue[C.CASE_FOCUS]),
    intArrayOf(0, 15, 30, 60, 90, 120, 240, maxValue[C.CASE_AWAY])
)

private val unitMultipliers = longArrayOf(1000L, 60_000L)

fun openThemeDialog(
    themeMode: Int,
    onItemSelected: (Int) -> Unit
): SelectionDialog<Int> {
    return SelectionDialog(
        titleRes = R.string.theme,
        cells = listOf(
            SelectionCell.Resource(R.string.theme_light, C.THEME_LIGHT),
            SelectionCell.Resource(R.string.theme_dark, C.THEME_DARK),
            SelectionCell.Resource(R.string.theme_system, C.THEME_SYSTEM)
        ),
        selectedVal = themeMode,
        descriptionRes = R.string.theme_desc,
        onDismissRequest = { },
        onItemSelected = onItemSelected,
        icon = glyphVectorFor(IG.THEME)
    )
}

fun openFontDialog(
    fontSizeMode: Int,
    onItemSelected: (Int) -> Unit
): SelectionDialog<Int> {
    return SelectionDialog(
        titleRes = R.string.accessibility,
        cells = listOf(
            SelectionCell.Resource(R.string.accessibility_small, C.FONT_SIZE_SMALL),
            SelectionCell.Resource(R.string.accessibility_medium, C.FONT_SIZE_MEDIUM),
            SelectionCell.Resource(R.string.accessibility_large, C.FONT_SIZE_LARGE),
            SelectionCell.Resource(R.string.theme_system, C.FONT_SIZE_SYSTEM)
        ),
        selectedVal = fontSizeMode,
        descriptionRes = R.string.accessibility_desc,
        onDismissRequest = { },
        onItemSelected = onItemSelected,
        icon = glyphVectorFor(IG.ACCESSIBILITY)
    )
}

fun openLangDialog(
    langList: List<String>,
    selectedLang: String,
    onItemSelected: (String) -> Unit
): SelectionDialog<String> {
    val cells = langList.map { code ->
        val loc = java.util.Locale.forLanguageTag(code)
        val display = loc.getDisplayLanguage(loc)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(loc) else it.toString() }
            .ifEmpty { code }
        SelectionCell.Label(
            label = display,
            value = code
        )
    }
    return SelectionDialog(
        titleRes = R.string.menu_lang,
        cells = cells,
        selectedVal = selectedLang,
        onDismissRequest = { },
        onItemSelected = onItemSelected,
        icon = glyphVectorFor(IG.LANGUAGE)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationDrawer(
    mainActivity: MainActivity,
    controller: Controller,
    drawerState: DrawerState,
    batteryMonitor: BatteryMonitor,
    onPushDialog: (BasicDialog) -> Unit,
    content: @Composable () -> Unit
) {
    val isDebuggable = AppConfig.DEBUG
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val centralColor: CentralColor = centralColor()
    val fontConfig: CentralFont = centralFont(controller.fontSizeMode, mainActivity.resources.configuration)
    val refreshTime = controller.refreshTime
    val autoRefresh = controller.autoRefresh
    val themeMode = controller.themeMode

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(320.dp)
            ) {
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = maxHeight)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = {
                                                coroutineScope.launch { drawerState.close() }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = glyphVectorFor(IG.MENU),
                                                contentDescription = stringResource(R.string.cd_close_menu),
                                                tint = centralColor.ui.action
                                            )
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = stringResource(R.string.app_name),
                                                style = fontConfig.drawerStyle.header,
                                                color = centralColor.ui.primary,
                                                letterSpacing = 0.15.em
                                            )
                                        }
                                    }
                                    // Monitoring settings
                                    val titles = listOf(
                                        stringResource(R.string.auto_refresh_settings),
                                        stringResource(R.string.agent_scheduler_settings)
                                    )
                                    val helpTexts = listOf(
                                        stringResource(R.string.auto_refresh_help_text),
                                        stringResource(R.string.agent_scheduler_help_text)
                                    )

                                    listOf(C.CASE_FOCUS, C.CASE_AWAY).forEach { caseIdx ->
                                        val steps = stepValuesList[caseIdx]
                                        val multiplier = unitMultipliers[caseIdx]
                                        val currentMs = refreshTime[caseIdx]
                                        val isAuto = autoRefresh[caseIdx]

                                        val currentUnitValue = if (!isAuto) 0 else (currentMs / multiplier).toInt()
                                        val currentIndex = remember(currentUnitValue) {
                                            val idx = steps.indexOf(currentUnitValue)
                                            if (idx >= 0) idx else steps.indexOfLast { it <= currentUnitValue }.coerceAtLeast(0)
                                        }

                                        val sliderTitle = titles[caseIdx]
                                        val sliderValue = if (!isAuto || steps[currentIndex] == 0) {
                                            stringResource(R.string.off)
                                        } else {
                                            steps[currentIndex].toString()
                                        }
                                        val valueText = if (!isAuto || steps[currentIndex] == 0) {
                                            stringResource(R.string.off)
                                        } else {
                                            TIME_FORMATTERS[caseIdx](steps[currentIndex])
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(
                                                    start = 24.dp,
                                                    end = 24.dp,
                                                    top = 16.dp,
                                                    bottom = 4.dp
                                                )
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = icons[caseIdx],
                                                    contentDescription = null,
                                                    tint = centralColor.ui.primary,
                                                    modifier = Modifier.padding(end = 16.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = sliderTitle,
                                                        style = fontConfig.menuStyle,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = helpTexts[caseIdx],
                                                        style = fontConfig.captionStyle,
                                                        color = centralColor.ui.label,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Text(
                                                text = valueText,
                                                style = fontConfig.menuStyle
                                            )
                                        }
                                        Slider(
                                            value = currentIndex.toFloat(),
                                            valueRange = 0f..(steps.size - 1).toFloat(),
                                            steps = if (steps.size > 2) steps.size - 2 else 0,
                                            onValueChange = { newValue ->
                                                val index = newValue.roundToInt().coerceIn(0, steps.lastIndex)
                                                val units = steps[index]
                                                if (units == 0) {
                                                    controller.updateAutoRefreshHandlers[caseIdx](false, currentMs)
                                                } else {
                                                    controller.updateAutoRefreshHandlers[caseIdx](true, units * multiplier)
                                                }
                                            },
                                            modifier = Modifier
                                                .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 8.dp)
                                                .semantics {
                                                    contentDescription = sliderTitle
                                                    stateDescription = sliderValue
                                                }
                                        )
                                        HorizontalDivider()
                                    }

                                    val thresholdTitle = stringResource(R.string.battery_alert_threshold)
                                    val thresholdState = if (BatteryMonitor.batteryAlertThreshold == 0) {
                                        stringResource(R.string.off)
                                    } else {
                                        BatteryMonitor.batteryAlertThreshold.toString() + " %"
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                start = 24.dp,
                                                end = 24.dp,
                                                top = 16.dp,
                                                bottom = 4.dp
                                            )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = glyphVectorFor(IG.THRESHOLD),
                                                contentDescription = null,
                                                tint = centralColor.ui.action,
                                                modifier = Modifier.padding(end = 16.dp)
                                            )
                                            Text(
                                                text = thresholdTitle,
                                                style = fontConfig.menuStyle,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = thresholdState,
                                            style = fontConfig.menuStyle
                                        )
                                    }
                                    Slider(
                                        value = BatteryMonitor.batteryAlertThreshold.toFloat(),
                                        valueRange = C.MIN_ALERT_THRESHOLD.toFloat()..C.MAX_ALERT_THRESHOLD.toFloat(),
                                        onValueChange = { newValue ->
                                            batteryMonitor.updateBatteryAlertThreshold(context, newValue.roundToInt())
                                        },
                                        track = { sliderState ->
                                            SliderDefaults.Track(
                                                sliderState = sliderState,
                                                drawStopIndicator = null
                                            )
                                        },
                                        modifier = Modifier
                                            .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 8.dp)
                                            .semantics {
                                                contentDescription = thresholdTitle
                                                stateDescription = thresholdState
                                            }
                                    )
                                    HorizontalDivider()

                                    val maxAlertsTitle = stringResource(R.string.max_alerts)
                                    val maxAlertsState = if (BatteryMonitor.maxAlerts == 0) {
                                        "∞"
                                    } else {
                                        BatteryMonitor.maxAlerts.toString()
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(
                                                start = 24.dp,
                                                end = 24.dp,
                                                top = 16.dp,
                                                bottom = 4.dp
                                            )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = glyphVectorFor(IG.NOTIFICATIONS),
                                                contentDescription = null,
                                                tint = centralColor.ui.action,
                                                modifier = Modifier.padding(end = 16.dp)
                                            )
                                            Text(
                                                text = maxAlertsTitle,
                                                style = fontConfig.menuStyle,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = maxAlertsState,
                                            style = fontConfig.menuStyle
                                        )
                                    }
                                    Slider(
                                        value = BatteryMonitor.maxAlerts.toFloat(),
                                        valueRange = C.MIN_MAX_ALERTS.toFloat()..C.MAX_MAX_ALERTS.toFloat(),
                                        steps = 9,
                                        onValueChange = { newValue ->
                                            batteryMonitor.updateMaxAlerts(context, newValue.roundToInt())
                                        },
                                        track = { sliderState ->
                                            SliderDefaults.Track(
                                                sliderState = sliderState,
                                                drawStopIndicator = null
                                            )
                                        },
                                        modifier = Modifier
                                            .padding(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 8.dp)
                                            .semantics {
                                                contentDescription = maxAlertsTitle
                                                stateDescription = maxAlertsState
                                            }
                                    )
                                    HorizontalDivider()

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .toggleable(
                                                value = BatteryMonitor.batteryStatusBar,
                                                role = Role.Switch,
                                                onValueChange = {
                                                    batteryMonitor.toggleBatteryStatusBar(context)
                                                }
                                            )
                                            .padding(
                                                horizontal = 24.dp,
                                                vertical = fontConfig.lineHeight
                                            )
                                    ) {
                                        Icon(
                                            imageVector = glyphVectorFor(IG.STATUS_BAR),
                                            contentDescription = null,
                                            tint = centralColor.ui.action,
                                            modifier = Modifier.padding(end = 16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.status_bar),
                                            style = fontConfig.menuStyle,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Switch(
                                            checked = BatteryMonitor.batteryStatusBar,
                                            onCheckedChange = null
                                        )
                                    }
                                    HorizontalDivider()

                                    val currentLocale = currentLocale(LocalConfiguration.current)
                                    val currentLanguageName = currentLocale.getDisplayLanguage(currentLocale).replaceFirstChar { it.uppercase() }

                                    val configuration = LocalConfiguration.current

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                fun showFallbackLangDialogOrToast() {
                                                    val langList = languageList(context)
                                                    if (langList.isNotEmpty()) {
                                                        val currentTag = currentLocale(configuration).language.ifEmpty { "en" }
                                                        onPushDialog(
                                                            openLangDialog(
                                                                langList = langList,
                                                                selectedLang = currentTag,
                                                                onItemSelected = { newLanguageTag ->
                                                                    Preferences.putString(context, "appLanguage", newLanguageTag)

                                                                    restoreLocaleFromTag(
                                                                        ctx = mainActivity,
                                                                        cfg = configuration,
                                                                        languageTag = newLanguageTag,
                                                                        targetContext = mainActivity.applicationContext,
                                                                        langList = langList
                                                                    )

                                                                    controller.refreshReport(mainActivity, rebuild = true)
                                                                    mainActivity.recreate()
                                                                }
                                                            )
                                                        )
                                                    } else {
                                                        Toast.makeText(context, R.string.unsupported, Toast.LENGTH_SHORT).show()
                                                    }
                                                }

                                                var launchedSystemSettings = false
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    val intent = Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                                                        data = Uri.fromParts("package", context.packageName, null)
                                                    }
                                                    try {
                                                        context.startActivity(intent)
                                                        launchedSystemSettings = true
                                                    } catch (_: Exception) {
                                                        launchedSystemSettings = false
                                                    }
                                                }

                                                if (launchedSystemSettings == false) {
                                                    showFallbackLangDialogOrToast()
                                                }
                                            }
                                            .padding(
                                                horizontal = 24.dp,
                                                vertical = fontConfig.lineHeight
                                            )
                                    ) {
                                        Icon(
                                            imageVector = glyphVectorFor(IG.LANGUAGE),
                                            contentDescription = null,
                                            tint = centralColor.ui.action,
                                            modifier = Modifier.padding(end = 16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.menu_lang),
                                            style = fontConfig.menuStyle,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = currentLanguageName,
                                            style = fontConfig.menuStyle
                                        )
                                    }
                                    HorizontalDivider()

                                    val themeText = when (themeMode) {
                                        C.THEME_LIGHT -> stringResource(R.string.theme_light)
                                        C.THEME_DARK -> stringResource(R.string.theme_dark)
                                        else -> stringResource(R.string.theme_system)
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onPushDialog(
                                                    openThemeDialog(
                                                        themeMode = themeMode,
                                                        onItemSelected = { newValue ->
                                                            controller.updateThemeMode(newValue)
                                                        }
                                                    )
                                                )
                                            }
                                            .padding(
                                                horizontal = 24.dp,
                                                vertical = fontConfig.lineHeight
                                            )
                                    ) {
                                        Icon(
                                            imageVector = glyphVectorFor(IG.THEME),
                                            contentDescription = null,
                                            tint = centralColor.ui.action,
                                            modifier = Modifier.padding(end = 16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.theme),
                                            style = fontConfig.menuStyle,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = themeText,
                                            style = fontConfig.menuStyle
                                        )
                                    }
                                    HorizontalDivider()

                                    val fontSizeMode = controller.fontSizeMode
                                    val accessibilityText = when (fontSizeMode) {
                                        C.FONT_SIZE_SMALL -> stringResource(R.string.accessibility_small)
                                        C.FONT_SIZE_MEDIUM -> stringResource(R.string.accessibility_medium)
                                        C.FONT_SIZE_LARGE -> stringResource(R.string.accessibility_large)
                                        else -> stringResource(R.string.theme_system)
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onPushDialog(
                                                    openFontDialog(
                                                        fontSizeMode = controller.fontSizeMode,
                                                        onItemSelected = { newValue ->
                                                            controller.updateFontSizeMode(newValue)
                                                        }
                                                    )
                                                )
                                            }
                                            .padding(
                                                horizontal = 24.dp,
                                                vertical = fontConfig.lineHeight
                                            )
                                    ) {
                                        Icon(
                                            imageVector = glyphVectorFor(IG.ACCESSIBILITY),
                                            contentDescription = null,
                                            tint = centralColor.ui.action,
                                            modifier = Modifier.padding(end = 16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.accessibility),
                                            style = fontConfig.menuStyle,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = accessibilityText,
                                            style = fontConfig.menuStyle
                                        )
                                    }
                                    //TODO:HorizontalDivider()
                                }

                                Column {
                                    HorizontalDivider()
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.copyright, AppConfig.VERSION_NAME, 2026),
                                            style = fontConfig.drawerStyle.footer,
                                            color = centralColor.ui.label
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    controller.updateAutoRefresh(
                                                        C.CASE_FOCUS,
                                                        C.DEFAULT_AUTO_FOCUS,
                                                        C.DEFAULT_TIME_FOCUS
                                                    )
                                                    controller.updateAutoRefresh(
                                                        C.CASE_AWAY,
                                                        C.DEFAULT_AUTO_AWAY,
                                                        C.DEFAULT_TIME_AWAY
                                                    )
                                                    batteryMonitor.updateBatteryAlertThreshold(
                                                        context,
                                                        C.BATTERY_ALERT_THRESHOLD
                                                    )
                                                    batteryMonitor.updateMaxAlerts(context, C.DEFAULT_MAX_ALERTS)
                                                    Toast.makeText(context, R.string.reset, Toast.LENGTH_SHORT).show()
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = glyphVectorFor(IG.RESET),
                                                    contentDescription = stringResource(R.string.cd_reset_settings),
                                                    tint = centralColor.ui.action
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    onPushDialog(
                                                        QuitDialog(
                                                            titleRes = R.string.quit_title,
                                                            messageRes = R.string.quit_desc,
                                                            activity = mainActivity,
                                                            icon = glyphVectorFor(IG.QUIT)
                                                        )
                                                    )
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = glyphVectorFor(IG.QUIT),
                                                    contentDescription = stringResource(R.string.cd_quit_app),
                                                    tint = centralColor.ui.action
                                                )
                                            }
                                            // BEGIN(Firebase:Crashlytics)
                                            if (isDebuggable && AppConfig.ENABLE_FIREBASE) {
                                                IconButton(
                                                    onClick = {
                                                        onPushDialog(
                                                            object : QuitDialog(
                                                                titleRes = R.string.quit_title,
                                                                messageRes = R.string.quit_crash,
                                                                activity = mainActivity,
                                                                icon = glyphVectorFor(IG.BUG)
                                                            ) {
                                                                @Composable
                                                                override fun QuitButton(
                                                                    fontConfig: CentralFont,
                                                                    onDismiss: () -> Unit,
                                                                    label: String,
                                                                    onQuitDismiss: () -> Unit
                                                                ) = super.QuitButton(
                                                                    fontConfig,
                                                                    onDismiss,
                                                                    label = "Crash",
                                                                ) {
                                                                    throw RuntimeException("Test Crash")
                                                                }
                                                                @Composable
                                                                override fun ExtraButton(
                                                                    fontConfig: CentralFont,
                                                                    onDismiss: () -> Unit,
                                                                    label: String,
                                                                    onExtraDismiss: () -> Unit) {}
                                                            }
                                                        )
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = glyphVectorFor(IG.BUG),
                                                        contentDescription = "Crash",
                                                        tint = centralColor.ui.misc
                                                    )
                                                }
                                            }
                                            // END(Firebase:Crashlytics)
                                        }
                                    }
                                }
                            }
                        }
                    }
        },
        content = content
    )
}