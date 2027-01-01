package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.system.DeviceCapabilityHelper
import com.example.ui.EyeComfortViewModel
import com.example.ui.MainTab
import com.example.ui.PendingPermissionType
import com.example.ui.components.PermissionExplanationDialog
import com.example.ui.screens.ControlScreen
import com.example.ui.screens.DistanceSessionScreen
import com.example.ui.screens.EyeCareScreen
import com.example.ui.screens.ModesScreen
import com.example.ui.screens.RelaxBreakScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.theme.EcAmberContainer
import com.example.ui.theme.EcAmberPrimary
import com.example.ui.theme.EcBackground
import com.example.ui.theme.EcCoralAlert
import com.example.ui.theme.EcCoralContainer
import com.example.ui.theme.EcSurface
import com.example.ui.theme.EcTextPrimary
import com.example.ui.theme.EcTextSecondary
import com.example.ui.theme.EyeComfortTheme

class MainActivity : ComponentActivity() {

    private val viewModel: EyeComfortViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (intent?.getBooleanExtra(EXTRA_OPEN_RELAX_BREAK, false) == true) {
            viewModel.openRelaxBreak()
        }
        setContent {
            EyeComfortTheme {
                EyeComfortRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_RELAX_BREAK, false)) {
            viewModel.openRelaxBreak()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemState()
    }

    companion object {
        const val EXTRA_OPEN_RELAX_BREAK = "extra_open_relax_break"
    }
}

@Composable
private fun EyeComfortRoot(viewModel: EyeComfortViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val appRules by viewModel.appRules.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
    val recentSessions by viewModel.recentSessions.collectAsStateWithLifecycle()
    val usageReport by viewModel.usageReport.collectAsStateWithLifecycle()
    val showRelaxBreak by viewModel.showRelaxBreakScreen.collectAsStateWithLifecycle()
    val showDistanceSession by viewModel.showDistanceSessionScreen.collectAsStateWithLifecycle()
    val pendingPermission by viewModel.pendingPermissionDialog.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        bannerMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBannerMessage()
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { viewModel.refreshSystemState() }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.openDistanceSessionAfterPermission()
        else viewModel.refreshSystemState()
    }

    if (showRelaxBreak) {
        RelaxBreakScreen(
            onComplete = { type, sec -> viewModel.logCompletedSession(type, sec) },
            onClose = viewModel::closeRelaxBreak,
        )
        return
    }

    if (showDistanceSession) {
        DistanceSessionScreen(
            onSessionFinished = { sec -> viewModel.logCompletedSession("distance_check", sec) },
            onClose = viewModel::closeDistanceSession,
        )
        return
    }

    val previewSpec = remember(
        settings.extraDimEnabled,
        settings.extraDimPercent,
        settings.blueFilterEnabled,
        settings.blueFilterStrength,
        settings.blueFilterWarmth,
    ) {
        viewModel.currentOverlayPreview(settings)
    }

    val solarTimes = remember(settings.scheduleCityId) {
        viewModel.solarTimesForCity(settings.scheduleCityId)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(EcBackground),
        containerColor = EcBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(
                color = EcSurface,
                tonalElevation = 2.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name_bn),
                            style = MaterialTheme.typography.headlineSmall,
                            color = EcTextPrimary,
                        )
                        Text(
                            text = if (settings.masterEnabled) {
                                "চালু • ${settings.activeMode.titleBn}"
                            } else {
                                stringResource(R.string.app_tagline)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (settings.masterEnabled) EcAmberPrimary else EcTextSecondary,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EcCoralContainer,
                    ) {
                        IconButton(
                            onClick = viewModel::emergencyTurnEverythingOff,
                            colors = IconButtonDefaults.iconButtonColors(contentColor = EcCoralAlert),
                            modifier = Modifier.testTag("topbar_emergency_off_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = stringResource(R.string.cd_emergency_off),
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = EcSurface,
                tonalElevation = 4.dp,
            ) {
                val navItems = listOf(
                    Triple(MainTab.CONTROL, stringResource(R.string.nav_control), Icons.Rounded.DisplaySettings to Icons.Outlined.DisplaySettings),
                    Triple(MainTab.MODES, stringResource(R.string.nav_modes), Icons.Rounded.AutoAwesomeMosaic to Icons.Outlined.AutoAwesomeMosaic),
                    Triple(MainTab.EYE_CARE, stringResource(R.string.nav_eye_care), Icons.Rounded.Visibility to Icons.Outlined.Visibility),
                    Triple(MainTab.REPORTS, stringResource(R.string.nav_reports), Icons.Rounded.Assessment to Icons.Outlined.Assessment),
                )
                navItems.forEach { (tab, label, icons) ->
                    val selected = selectedTab == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { viewModel.selectTab(tab) },
                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                        icon = {
                            Icon(
                                imageVector = if (selected) icons.first else icons.second,
                                contentDescription = label,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EcAmberPrimary,
                            selectedTextColor = EcAmberPrimary,
                            indicatorColor = EcAmberContainer,
                            unselectedIconColor = EcTextSecondary,
                            unselectedTextColor = EcTextSecondary,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (selectedTab) {
                MainTab.CONTROL -> ControlScreen(
                    settings = settings,
                    capabilities = capabilities,
                    previewSpec = previewSpec,
                    onToggleMaster = viewModel::setMasterEnabled,
                    onSystemBrightnessChange = viewModel::setSystemBrightness,
                    onToggleAutoBrightness = viewModel::setAutoBrightnessEnabled,
                    onAutoBrightnessPrefsChange = viewModel::setAutoBrightnessPrefs,
                    onToggleExtraDim = viewModel::setExtraDimEnabled,
                    onExtraDimPercentChange = viewModel::setExtraDimPercent,
                    onToggleBlueFilter = viewModel::setBlueFilterEnabled,
                    onBlueWarmthChange = viewModel::setBlueFilterWarmth,
                    onBlueStrengthChange = viewModel::setBlueFilterStrength,
                    onRequestPermission = viewModel::showPermissionExplanation,
                    onEmergencyOff = viewModel::emergencyTurnEverythingOff,
                )

                MainTab.MODES -> ModesScreen(
                    settings = settings,
                    capabilities = capabilities,
                    solarTimes = solarTimes,
                    appRules = appRules,
                    installedApps = installedApps,
                    isLoadingApps = isLoadingApps,
                    onApplyMode = viewModel::applyMode,
                    onScheduleTypeChange = viewModel::setScheduleType,
                    onScheduleCityChange = viewModel::setScheduleCity,
                    onManualTimesChange = viewModel::setManualScheduleTimes,
                    onTransitionDurationChange = viewModel::setTransitionDuration,
                    onScheduledModeChange = viewModel::setScheduledMode,
                    onTogglePerAppAutoMode = viewModel::setPerAppAutoModeEnabled,
                    onLoadInstalledApps = viewModel::loadInstalledApps,
                    onSaveAppRule = viewModel::saveAppRule,
                    onDeleteAppRule = viewModel::deleteAppRule,
                    onRequestPermission = viewModel::showPermissionExplanation,
                )

                MainTab.EYE_CARE -> EyeCareScreen(
                    settings = settings,
                    capabilities = capabilities,
                    recentSessions = recentSessions,
                    onStartRelaxBreak = viewModel::openRelaxBreak,
                    onStartDistanceSession = viewModel::openDistanceSession,
                    onUpdateReminders = viewModel::updateReminderSettings,
                )

                MainTab.REPORTS -> ReportsScreen(
                    settings = settings,
                    report = usageReport,
                    onRefresh = viewModel::refreshUsageReport,
                    onRequestUsagePermission = {
                        viewModel.showPermissionExplanation(PendingPermissionType.USAGE_STATS)
                    },
                    onUpdateUsageLimit = viewModel::setUsageLimit,
                    onEmergencyOff = viewModel::emergencyTurnEverythingOff,
                )
            }
        }
    }

    pendingPermission?.let { permType ->
        PermissionExplanationDialog(
            permissionType = permType,
            onDismiss = viewModel::dismissPermissionExplanation,
            onConfirm = {
                viewModel.dismissPermissionExplanation()
                when (permType) {
                    PendingPermissionType.OVERLAY ->
                        context.startActivity(DeviceCapabilityHelper.getOverlayPermissionIntent(context))

                    PendingPermissionType.WRITE_SETTINGS ->
                        context.startActivity(DeviceCapabilityHelper.getWriteSettingsIntent(context))

                    PendingPermissionType.USAGE_STATS ->
                        context.startActivity(DeviceCapabilityHelper.getUsageAccessIntent())

                    PendingPermissionType.NOTIFICATIONS -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }

                    PendingPermissionType.CAMERA ->
                        cameraLauncher.launch(Manifest.permission.CAMERA)
                }
            },
        )
    }
}
