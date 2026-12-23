package com.example

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.AlarmService
import com.example.data.AlarmEntity
import com.example.data.ChallengeType
import com.example.ui.MainViewModel
import com.example.ui.components.DeleteReasonDialog
import com.example.ui.components.DeleteReasonScope
import com.example.ui.screens.AlarmEditorScreen
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.PermissionsOnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.WeatherScreen
import com.example.ui.theme.UygonTheme

enum class AppTab(
    val labelUz: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    ALARMS("Budilnik", Icons.Rounded.Alarm, Icons.Outlined.Alarm, "nav_tab_alarms"),
    WEATHER("Ob-havo", Icons.Rounded.Cloud, Icons.Outlined.Cloud, "nav_tab_weather"),
    STATS("Natija", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_tab_stats"),
    SETTINGS("Sozlama", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_tab_settings")
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val openUninstallFeedbackState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.action == ACTION_UNINSTALL_FEEDBACK) {
            openUninstallFeedbackState.value = true
        }
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            UygonTheme(darkTheme = settings.darkMode) {
                UygonMainApp(
                    viewModel = viewModel,
                    initialUninstallFeedback = openUninstallFeedbackState.value,
                    onConsumeUninstallFeedback = { openUninstallFeedbackState.value = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_UNINSTALL_FEEDBACK) {
            openUninstallFeedbackState.value = true
        }
    }

    companion object {
        const val ACTION_UNINSTALL_FEEDBACK = "com.example.ACTION_UNINSTALL_FEEDBACK"
    }
}

@Composable
private fun UygonMainApp(
    viewModel: MainViewModel,
    initialUninstallFeedback: Boolean,
    onConsumeUninstallFeedback: () -> Unit
) {
    val context = LocalContext.current
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val savedBarcodes by viewModel.savedBarcodes.collectAsStateWithLifecycle()
    val wakeLogs by viewModel.wakeLogs.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val weatherUi by viewModel.weatherUi.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(AppTab.ALARMS) }
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showPermissionsWizard by remember { mutableStateOf(false) }
    var pendingDeleteAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var showAppUninstallSurvey by remember { mutableStateOf(false) }

    LaunchedEffect(initialUninstallFeedback) {
        if (initialUninstallFeedback) {
            showAppUninstallSurvey = true
            onConsumeUninstallFeedback()
        }
    }

    LaunchedEffect(snackbarMsg) {
        if (snackbarMsg != null) {
            snackbarHostState.showSnackbar(snackbarMsg!!)
            viewModel.clearSnackbar()
        }
    }

    // 1. Complete first-launch permissions setup wizard (or revisit from Settings)
    if (!settings.onboardingCompleted || showPermissionsWizard) {
        PermissionsOnboardingScreen(
            isRevisit = settings.onboardingCompleted,
            onContinue = {
                viewModel.setOnboardingCompleted(true)
                showPermissionsWizard = false
            }
        )
        return
    }

    // 2. Alarm editor full screen
    if (showEditor) {
        AlarmEditorScreen(
            initialAlarm = editingAlarm,
            use24Hour = settings.use24HourFormat,
            savedBarcodes = savedBarcodes,
            onSave = { updated ->
                viewModel.saveAlarm(updated)
                showEditor = false
                editingAlarm = null
            },
            onDeleteBarcode = { viewModel.deleteBarcode(it) },
            onRegisterBarcode = { name, value, format, onSaved ->
                viewModel.saveBarcode(name, value, format, onSaved)
            },
            onCancel = {
                showEditor = false
                editingAlarm = null
            }
        )
        return
    }

    // Pressing Back on home screen asks 'Nima uchun o'chiryapsiz?' or exits cleanly
    BackHandler {
        if (currentTab != AppTab.ALARMS) {
            currentTab = AppTab.ALARMS
        } else {
            showAppUninstallSurvey = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (currentTab == AppTab.ALARMS) {
                    FloatingActionButton(
                        onClick = {
                            editingAlarm = null
                            showEditor = true
                        },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_alarm_fab")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Yangi budilnik")
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 0.dp
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelUz
                                    )
                                },
                                label = { Text(tab.labelUz) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelUz
                                    )
                                },
                                label = { Text(tab.labelUz) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = currentTab,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "tab_content",
                    modifier = Modifier.weight(1f)
                ) { tab ->
                    when (tab) {
                        AppTab.ALARMS -> AlarmsScreen(
                            alarms = alarms,
                            settings = settings,
                            weather = weatherUi.snapshot,
                            onAddAlarm = {
                                editingAlarm = null
                                showEditor = true
                            },
                            onEditAlarm = { alarm ->
                                editingAlarm = alarm
                                showEditor = true
                            },
                            onToggleAlarm = { alarm, enabled ->
                                viewModel.toggleAlarm(alarm, enabled)
                            },
                            onDeleteAlarm = { alarm ->
                                pendingDeleteAlarm = alarm
                            },
                            onOpenWeather = { currentTab = AppTab.WEATHER },
                            onTestChallenge = { type: ChallengeType ->
                                val linkedBarcodeAlarm = if (type == ChallengeType.BARCODE) {
                                    alarms.firstOrNull {
                                        it.parsedChallengeType == ChallengeType.BARCODE &&
                                            it.barcodeValue.isNotBlank()
                                    }
                                } else {
                                    null
                                }
                                AlarmService.startTestAlarm(
                                    context = context,
                                    challengeType = type,
                                    alarmId = linkedBarcodeAlarm?.id ?: -1L
                                )
                            },
                            contentPadding = innerPadding
                        )

                        AppTab.WEATHER -> WeatherScreen(
                            state = weatherUi,
                            settings = settings,
                            onRefresh = { viewModel.refreshWeather() },
                            onSearchQueryChange = { viewModel.searchCities(it) },
                            onSelectCity = { viewModel.selectCity(it) },
                            onRequestGps = { viewModel.enableGpsAndRefresh() },
                            contentPadding = innerPadding
                        )

                        AppTab.STATS -> StatsScreen(
                            logs = wakeLogs,
                            onClearHistory = { viewModel.clearWakeLogs() },
                            contentPadding = innerPadding
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            settings = settings,
                            savedBarcodes = savedBarcodes,
                            onDarkModeChange = { viewModel.setDarkMode(it) },
                            on24HourChange = { viewModel.setUse24HourFormat(it) },
                            onCelsiusChange = { viewModel.setTempUnitCelsius(it) },
                            onVolumeChange = { viewModel.setDefaultVolumePercent(it) },
                            onAutoTtsChange = { viewModel.setAutoReadWeatherOnDismiss(it) },
                            onRegisterBarcode = { name, value, format ->
                                viewModel.saveBarcode(name, value, format)
                            },
                            onDeleteBarcode = { viewModel.deleteBarcode(it) },
                            onOpenPermissionsWizard = { showPermissionsWizard = true },
                            onOpenUninstallFeedback = { showAppUninstallSurvey = true },
                            contentPadding = innerPadding
                        )
                    }
                }
            }
        }
    }

    // Alarm deletion multi-choice reason survey
    pendingDeleteAlarm?.let { alarm ->
        DeleteReasonDialog(
            scope = DeleteReasonScope.ALARM,
            targetTitle = "${alarm.formattedTime(settings.use24HourFormat)} · ${alarm.label}",
            onDismiss = { pendingDeleteAlarm = null },
            onConfirm = { reasons, note ->
                viewModel.saveDeleteFeedback(
                    scope = "ALARM",
                    targetLabel = alarm.label,
                    reasons = reasons,
                    note = note
                )
                viewModel.deleteAlarm(alarm)
                pendingDeleteAlarm = null
            }
        )
    }

    // App uninstall/exit multi-choice reason survey
    if (showAppUninstallSurvey) {
        DeleteReasonDialog(
            scope = DeleteReasonScope.APP,
            targetTitle = "Uyg'on",
            onDismiss = { showAppUninstallSurvey = false },
            onFixPermissionsClick = {
                showAppUninstallSurvey = false
                showPermissionsWizard = true
            },
            onSecondaryExitClick = {
                showAppUninstallSurvey = false
                (context as? Activity)?.finish()
            },
            onConfirm = { reasons, note ->
                viewModel.saveDeleteFeedback(
                    scope = "APP",
                    targetLabel = "Uyg'on ilovasi",
                    reasons = reasons,
                    note = note
                )
                showAppUninstallSurvey = false
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                    )
                }
            }
        )
    }
}
