package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppModeRuleEntity
import com.example.data.EyeComfortSettings
import com.example.data.EyeMode
import com.example.data.ScheduleType
import com.example.system.DeviceCapabilities
import com.example.system.InstalledAppItem
import com.example.ui.PendingPermissionType
import com.example.ui.components.BengaliSliderRow
import com.example.ui.components.NoticeStrip
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EcAmberContainer
import com.example.ui.theme.EcAmberPrimary
import com.example.ui.theme.EcBorder
import com.example.ui.theme.EcCoralAlert
import com.example.ui.theme.EcSageSecondary
import com.example.ui.theme.EcSurface
import com.example.ui.theme.EcSurfaceElevated
import com.example.ui.theme.EcTextPrimary
import com.example.ui.theme.EcTextSecondary
import com.example.util.BengaliFormat
import com.example.util.SolarCalculator
import com.example.util.SolarTimes

private fun modeIcon(mode: EyeMode): ImageVector = when (mode) {
    EyeMode.READING -> Icons.Rounded.MenuBook
    EyeMode.NIGHT -> Icons.Rounded.Bedtime
    EyeMode.OUTDOOR -> Icons.Rounded.WbSunny
    EyeMode.VIDEO -> Icons.Rounded.Movie
    EyeMode.GAMING -> Icons.Rounded.SportsEsports
    EyeMode.CUSTOM -> Icons.Rounded.Tune
}

@Composable
fun ModesScreen(
    settings: EyeComfortSettings,
    capabilities: DeviceCapabilities,
    solarTimes: SolarTimes,
    appRules: List<AppModeRuleEntity>,
    installedApps: List<InstalledAppItem>,
    isLoadingApps: Boolean,
    onApplyMode: (EyeMode) -> Unit,
    onScheduleTypeChange: (ScheduleType) -> Unit,
    onScheduleCityChange: (String) -> Unit,
    onManualTimesChange: (Int, Int) -> Unit,
    onTransitionDurationChange: (Int) -> Unit,
    onScheduledModeChange: (EyeMode) -> Unit,
    onTogglePerAppAutoMode: (Boolean) -> Unit,
    onLoadInstalledApps: () -> Unit,
    onSaveAppRule: (InstalledAppItem, EyeMode) -> Unit,
    onDeleteAppRule: (String) -> Unit,
    onRequestPermission: (PendingPermissionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddAppDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1-Tap Modes Header + 2-column grid
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Rounded.Tune,
                    title = "এক ট্যাপে মোড",
                    subtitle = "কাজের ধরন অনুযায়ী তাৎক্ষণিক আরামদায়ক সেটিংস",
                )
                val rows = EyeMode.entries.chunked(2)
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { mode ->
                            val selected = settings.activeMode == mode && settings.masterEnabled
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onApplyMode(mode) }
                                    .testTag("mode_card_${mode.id}"),
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) EcAmberContainer else EcSurfaceElevated,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) EcAmberPrimary else EcBorder,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = modeIcon(mode),
                                            contentDescription = null,
                                            tint = if (selected) EcAmberPrimary else EcTextSecondary,
                                            modifier = Modifier.size(26.dp),
                                        )
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "সক্রিয় মোড",
                                                tint = EcAmberPrimary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = mode.titleBn,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = EcTextPrimary,
                                    )
                                    Text(
                                        text = mode.subtitleBn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EcTextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Schedule Card (Sunset-to-Sunrise / Manual + Smooth transition)
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Rounded.Schedule,
                    title = "স্বয়ংক্রিয় সময়সূচি",
                    subtitle = "সূর্যাস্ত থেকে সূর্যোদয় বা নির্দিষ্ট সময়",
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ScheduleType.entries.forEach { type ->
                        val selected = settings.scheduleType == type
                        FilterChip(
                            selected = selected,
                            onClick = { onScheduleTypeChange(type) },
                            label = {
                                Text(
                                    text = type.labelBn,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            modifier = Modifier.testTag("schedule_chip_${type.id}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EcAmberContainer,
                                selectedLabelColor = EcAmberPrimary,
                            ),
                        )
                    }
                }

                when (settings.scheduleType) {
                    ScheduleType.SUNSET_TO_SUNRISE -> {
                        Text(
                            text = "অফলাইন শহর নির্বাচন করুন (লোকেশন অনুমতি লাগে না)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EcTextSecondary,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SolarCalculator.defaultCities.forEach { city ->
                                FilterChip(
                                    selected = settings.scheduleCityId == city.id,
                                    onClick = { onScheduleCityChange(city.id) },
                                    label = { Text(city.nameBn, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EcSageSecondary.copy(alpha = 0.2f),
                                        selectedLabelColor = EcSageSecondary,
                                    ),
                                )
                            }
                        }
                        NoticeStrip(
                            text = "আজকের আনুমানিক সময়: সূর্যাস্ত ${BengaliFormat.minutesOfDayToTime12h(solarTimes.sunsetMinutes)} → সূর্যোদয় ${BengaliFormat.minutesOfDayToTime12h(solarTimes.sunriseMinutes)}",
                            icon = Icons.Rounded.Bedtime,
                            tint = EcAmberPrimary,
                        )
                    }

                    ScheduleType.MANUAL -> {
                        TimeAdjustRow(
                            label = "শুরু হওয়ার সময়",
                            minutesOfDay = settings.manualStartMinutes,
                            onAdjust = { delta ->
                                onManualTimesChange(settings.manualStartMinutes + delta, settings.manualEndMinutes)
                            },
                        )
                        TimeAdjustRow(
                            label = "শেষ হওয়ার সময়",
                            minutesOfDay = settings.manualEndMinutes,
                            onAdjust = { delta ->
                                onManualTimesChange(settings.manualStartMinutes, settings.manualEndMinutes + delta)
                            },
                        )
                    }

                    ScheduleType.OFF -> {
                        Text(
                            text = "সময়সূচি বন্ধ আছে। চালু করলে নির্ধারিত সময়ে ফিল্টার ধীরে ধীরে চালু ও বন্ধ হবে।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EcTextSecondary,
                        )
                    }
                }

                if (settings.scheduleType != ScheduleType.OFF) {
                    BengaliSliderRow(
                        label = "মসৃণ পরিবর্তনের সময়",
                        value = settings.transitionDurationMinutes,
                        valueRange = 0..60,
                        unitSuffix = " মি.",
                        accentColor = EcSageSecondary,
                        testTag = "transition_duration_slider",
                        onValueChange = onTransitionDurationChange,
                    )
                    Text(
                        text = "সময়সূচিতে যে মোড চালু হবে",
                        style = MaterialTheme.typography.titleSmall,
                        color = EcTextPrimary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(EyeMode.NIGHT, EyeMode.READING, EyeMode.CUSTOM).forEach { mode ->
                            FilterChip(
                                selected = settings.scheduledMode == mode,
                                onClick = { onScheduledModeChange(mode) },
                                label = { Text(mode.titleBn, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EcAmberContainer,
                                    selectedLabelColor = EcAmberPrimary,
                                ),
                            )
                        }
                    }
                }
            }
        }

        // Per-App Automatic Mode
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Rounded.Apps,
                    title = "অ্যাপ অনুযায়ী স্বয়ংক্রিয় মোড",
                    subtitle = "নির্দিষ্ট অ্যাপ খুললে নিজে থেকেই মোড বদলাবে",
                    trailing = {
                        Switch(
                            checked = settings.perAppAutoModeEnabled,
                            onCheckedChange = onTogglePerAppAutoMode,
                            modifier = Modifier.testTag("per_app_auto_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF1E1200),
                                checkedTrackColor = EcAmberPrimary,
                            ),
                        )
                    },
                )

                if (!capabilities.hasUsageStats) {
                    NoticeStrip(
                        text = "কোন অ্যাপ খোলা আছে তা জানার জন্য ‘Usage Access’ অনুমতি প্রয়োজন।",
                        tint = EcAmberPrimary,
                    )
                    OutlinedButton(
                        onClick = { onRequestPermission(PendingPermissionType.USAGE_STATS) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EcAmberPrimary),
                    ) {
                        Text("অনুমতি দিন", color = EcAmberPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (appRules.isEmpty()) {
                    Text(
                        text = "এখনো কোনো অ্যাপ নিয়ম যোগ করা হয়নি। নিচের বাটনে ট্যাপ করে অ্যাপ বেছে নিন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EcTextSecondary,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        appRules.forEach { rule ->
                            val mode = EyeMode.fromId(rule.modeId)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = EcSurfaceElevated,
                                border = BorderStroke(1.dp, EcBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rule.appLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = EcTextPrimary,
                                        )
                                        Text(
                                            text = "মোড: ${mode.titleBn}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EcAmberPrimary,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteAppRule(rule.packageName) },
                                        modifier = Modifier.testTag("delete_rule_${rule.packageName}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "নিয়ম মুছুন",
                                            tint = EcCoralAlert,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onLoadInstalledApps()
                        showAddAppDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("add_app_rule_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EcAmberPrimary,
                        contentColor = Color(0xFF1E1200),
                    ),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("নতুন অ্যাপ নিয়ম যোগ করুন", style = MaterialTheme.typography.titleSmall)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showAddAppDialog) {
        AddAppRuleDialog(
            apps = installedApps,
            isLoading = isLoadingApps,
            onSave = { app, mode ->
                onSaveAppRule(app, mode)
                showAddAppDialog = false
            },
            onDismiss = { showAddAppDialog = false },
        )
    }
}

@Composable
private fun TimeAdjustRow(
    label: String,
    minutesOfDay: Int,
    onAdjust: (Int) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = EcSurfaceElevated,
        border = BorderStroke(1.dp, EcBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(label, style = MaterialTheme.typography.bodySmall, color = EcTextSecondary)
                Text(
                    BengaliFormat.minutesOfDayToTime12h(minutesOfDay),
                    style = MaterialTheme.typography.titleMedium,
                    color = EcAmberPrimary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onAdjust(-30) },
                    modifier = Modifier.height(48.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                ) {
                    Text("-৩০ মি.", style = MaterialTheme.typography.labelLarge, color = EcTextPrimary)
                }
                OutlinedButton(
                    onClick = { onAdjust(30) },
                    modifier = Modifier.height(48.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                ) {
                    Text("+৩০ মি.", style = MaterialTheme.typography.labelLarge, color = EcTextPrimary)
                }
            }
        }
    }
}

@Composable
private fun AddAppRuleDialog(
    apps: List<InstalledAppItem>,
    isLoading: Boolean,
    onSave: (InstalledAppItem, EyeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedMode by remember { mutableStateOf(EyeMode.READING) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EcSurface,
        title = {
            Text(
                text = "অ্যাপ ও মোড বেছে নিন",
                style = MaterialTheme.typography.titleLarge,
                color = EcTextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EyeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(mode.titleBn, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EcAmberContainer,
                                selectedLabelColor = EcAmberPrimary,
                            ),
                        )
                    }
                }
                if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = EcAmberPrimary)
                    }
                } else if (apps.isEmpty()) {
                    Text(
                        text = "কোনো লঞ্চার অ্যাপ তালিকা পাওয়া যায়নি।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EcTextSecondary,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(apps, key = { it.packageName }) { app ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSave(app, selectedMode) },
                                color = EcSurfaceElevated,
                                border = BorderStroke(1.dp, EcBorder),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = app.appLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = EcTextPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = selectedMode.titleBn,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EcAmberPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল", color = EcTextSecondary, style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}
