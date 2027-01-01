package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CameraFront
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EyeComfortSettings
import com.example.data.RelaxSessionLogEntity
import com.example.system.DeviceCapabilities
import com.example.ui.components.NoticeStrip
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EcAmberPrimary
import com.example.ui.theme.EcBorder
import com.example.ui.theme.EcCoralAlert
import com.example.ui.theme.EcSageContainer
import com.example.ui.theme.EcSageSecondary
import com.example.ui.theme.EcSkyInfo
import com.example.ui.theme.EcSurface
import com.example.ui.theme.EcSurfaceElevated
import com.example.ui.theme.EcTextPrimary
import com.example.ui.theme.EcTextSecondary
import com.example.util.BengaliFormat

@Composable
fun EyeCareScreen(
    settings: EyeComfortSettings,
    capabilities: DeviceCapabilities,
    recentSessions: List<RelaxSessionLogEntity>,
    onStartRelaxBreak: () -> Unit,
    onStartDistanceSession: () -> Unit,
    onUpdateReminders: ((EyeComfortSettings) -> EyeComfortSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Guided Relaxation Break Hero Banner Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = EcSurface,
                border = BorderStroke(1.dp, EcSageSecondary.copy(alpha = 0.5f)),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.bg_eye_care_banner),
                        contentDescription = stringResource(R.string.cd_eye_care_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x550B0D10),
                                        Color(0xCC0B0D10),
                                        Color(0xF50B0D10),
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SelfImprovement,
                                contentDescription = null,
                                tint = EcSageSecondary,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = "গাইডেড চোখের বিশ্রাম",
                                style = MaterialTheme.typography.headlineSmall,
                                color = EcTextPrimary,
                            )
                        }
                        Text(
                            text = "শ্বাস-প্রশ্বাস, দূরের দিকে তাকানো ও চোখের পলকের সহজ অনুশীলনসহ টাইমার বিরতি নিন।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EcTextSecondary,
                        )
                        Button(
                            onClick = onStartRelaxBreak,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("start_relax_break_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EcSageSecondary,
                                contentColor = Color(0xFF032118),
                            ),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "বিশ্রাম বিরতি শুরু করুন",
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                }
            }
        }

        // Reminders section
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Rounded.Timer,
                    title = "চোখের যত্নের রিমাইন্ডার",
                    subtitle = "নীরব ও কোমল নোটিফিকেশন, সব অফলাইনে",
                    iconTint = EcSageSecondary,
                )

                ReminderToggleCard(
                    icon = Icons.Rounded.Timer,
                    iconTint = EcAmberPrimary,
                    title = "২০-২০-২০ রিমাইন্ডার",
                    subtitle = "প্রতি ২০ মিনিটে ২০ ফুট দূরে ২০ সেকেন্ড তাকান",
                    checked = settings.reminder2020Enabled,
                    testTag = "reminder_2020_switch",
                    onCheckedChange = { enabled ->
                        onUpdateReminders { it.copy(reminder2020Enabled = enabled) }
                    },
                )

                ReminderToggleCard(
                    icon = Icons.Rounded.Visibility,
                    iconTint = EcSageSecondary,
                    title = "চোখের পলক রিমাইন্ডার",
                    subtitle = "প্রতি ${BengaliFormat.number(settings.reminderBlinkIntervalMin)} মিনিটে মনে করিয়ে দেবে",
                    checked = settings.reminderBlinkEnabled,
                    testTag = "reminder_blink_switch",
                    onCheckedChange = { enabled ->
                        onUpdateReminders { it.copy(reminderBlinkEnabled = enabled) }
                    },
                    extraControls = if (settings.reminderBlinkEnabled) {
                        {
                            StepperRow(
                                valueLabel = "প্রতি ${BengaliFormat.number(settings.reminderBlinkIntervalMin)} মিনিট",
                                onMinus = {
                                    onUpdateReminders {
                                        it.copy(reminderBlinkIntervalMin = (it.reminderBlinkIntervalMin - 5).coerceAtLeast(5))
                                    }
                                },
                                onPlus = {
                                    onUpdateReminders {
                                        it.copy(reminderBlinkIntervalMin = (it.reminderBlinkIntervalMin + 5).coerceAtMost(60))
                                    }
                                },
                            )
                        }
                    } else null,
                )

                ReminderToggleCard(
                    icon = Icons.Rounded.LocalDrink,
                    iconTint = EcSkyInfo,
                    title = "পানি পানের রিমাইন্ডার",
                    subtitle = "প্রতি ${BengaliFormat.number(settings.reminderWaterIntervalMin)} মিনিটে এক গ্লাস পানি",
                    checked = settings.reminderWaterEnabled,
                    testTag = "reminder_water_switch",
                    onCheckedChange = { enabled ->
                        onUpdateReminders { it.copy(reminderWaterEnabled = enabled) }
                    },
                    extraControls = if (settings.reminderWaterEnabled) {
                        {
                            StepperRow(
                                valueLabel = "প্রতি ${BengaliFormat.number(settings.reminderWaterIntervalMin)} মিনিট",
                                onMinus = {
                                    onUpdateReminders {
                                        it.copy(reminderWaterIntervalMin = (it.reminderWaterIntervalMin - 15).coerceAtLeast(15))
                                    }
                                },
                                onPlus = {
                                    onUpdateReminders {
                                        it.copy(reminderWaterIntervalMin = (it.reminderWaterIntervalMin + 15).coerceAtMost(180))
                                    }
                                },
                            )
                        }
                    } else null,
                )

                ReminderToggleCard(
                    icon = Icons.Rounded.Bedtime,
                    iconTint = EcAmberPrimary,
                    title = "ঘুমের সময়ের রিমাইন্ডার",
                    subtitle = "সময়: ${BengaliFormat.minutesOfDayToTime12h(settings.bedtimeMinutes)}",
                    checked = settings.reminderBedtimeEnabled,
                    testTag = "reminder_bedtime_switch",
                    onCheckedChange = { enabled ->
                        onUpdateReminders { it.copy(reminderBedtimeEnabled = enabled) }
                    },
                    extraControls = if (settings.reminderBedtimeEnabled) {
                        {
                            StepperRow(
                                valueLabel = BengaliFormat.minutesOfDayToTime12h(settings.bedtimeMinutes),
                                onMinus = {
                                    onUpdateReminders {
                                        it.copy(bedtimeMinutes = ((it.bedtimeMinutes - 30) + 1440) % 1440)
                                    }
                                },
                                onPlus = {
                                    onUpdateReminders {
                                        it.copy(bedtimeMinutes = (it.bedtimeMinutes + 30) % 1440)
                                    }
                                },
                            )
                        }
                    } else null,
                )
            }
        }

        // Optional Front Camera Face Distance Warning
        item {
            SectionCard(borderColor = EcAmberPrimary.copy(alpha = 0.4f)) {
                SectionHeader(
                    icon = Icons.Rounded.CameraFront,
                    title = "মুখের দূরত্ব সতর্কতা",
                    subtitle = "ঐচ্ছিক • কেবল আপনার শুরু করা সেশনে",
                    iconTint = EcAmberPrimary,
                )
                Text(
                    text = "সামনের ক্যামেরা দিয়ে ফোনের ভেতরেই মুখ ও স্ক্রিনের আনুমানিক দূরত্ব যাচাই করে। খুব কাছে হলে সতর্ক করে। কোনো ছবি সেভ বা কোথাও পাঠানো হয় না।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EcTextSecondary,
                )

                NoticeStrip(
                    text = "ব্যাটারি খরচ: মাঝারি–বেশি (চলমান অবস্থায় আনুমানিক ঘণ্টায় ৬–১০%)। তাই ব্যাকগ্রাউন্ডে নয়, কেবল আপনি সেশন চালু করলে এটি কাজ করবে।",
                    icon = Icons.Rounded.BatteryAlert,
                    tint = EcAmberPrimary,
                )

                if (!capabilities.hasFrontCamera) {
                    NoticeStrip(
                        text = "এই ফোনে সামনের ক্যামেরা পাওয়া যায়নি, তাই এই সুবিধা ব্যবহার করা যাবে না।",
                        icon = Icons.Rounded.CameraFront,
                        tint = EcCoralAlert,
                    )
                }

                Button(
                    onClick = onStartDistanceSession,
                    enabled = capabilities.hasFrontCamera,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("start_distance_session_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EcAmberPrimary,
                        contentColor = Color(0xFF1E1200),
                    ),
                ) {
                    Icon(Icons.Rounded.CameraFront, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("দূরত্ব যাচাই সেশন শুরু করুন", style = MaterialTheme.typography.titleSmall)
                }
            }
        }

        // Recent completed sessions summary if any
        if (recentSessions.isNotEmpty()) {
            item {
                SectionCard {
                    SectionHeader(
                        icon = Icons.Rounded.RemoveRedEye,
                        title = "সম্পন্ন বিশ্রাম সেশন",
                        subtitle = "মোট ${BengaliFormat.number(recentSessions.size)}টি সংরক্ষিত সেশন",
                        iconTint = EcSageSecondary,
                    )
                    recentSessions.take(3).forEach { log ->
                        val name = when (log.sessionType) {
                            "distance_check" -> "দূরত্ব যাচাই সেশন"
                            "rule_2020" -> "২০-২০-২০ বিশ্রাম"
                            else -> "গাইডেড চোখের বিশ্রাম"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(name, style = MaterialTheme.typography.bodyMedium, color = EcTextPrimary)
                            Text(
                                "${BengaliFormat.number(log.durationSeconds)} সে.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EcSageSecondary,
                            )
                        }
                    }
                }
            }
        }

        // Mandatory Honest Medical Disclaimer
        item {
            SectionCard(
                containerColor = EcSurfaceElevated,
                borderColor = EcBorder,
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MedicalInformation,
                        contentDescription = null,
                        tint = EcAmberPrimary,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(24.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.medical_disclaimer_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = EcTextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.medical_disclaimer_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = EcTextSecondary,
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ReminderToggleCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
    extraControls: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = EcSurfaceElevated,
        border = BorderStroke(1.dp, if (checked) iconTint.copy(alpha = 0.55f) else EcBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconTint.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = EcTextPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = EcTextSecondary)
                }
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    modifier = Modifier.testTag(testTag),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF032118),
                        checkedTrackColor = iconTint,
                    ),
                )
            }
            if (extraControls != null) extraControls()
        }
    }
}

@Composable
private fun StepperRow(
    valueLabel: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        OutlinedButton(
            onClick = onMinus,
            modifier = Modifier.height(48.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            Text("কমান", style = MaterialTheme.typography.labelLarge, color = EcTextPrimary)
        }
        Text(valueLabel, style = MaterialTheme.typography.titleSmall, color = EcSageSecondary)
        OutlinedButton(
            onClick = onPlus,
            modifier = Modifier.height(48.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            Text("বাড়ান", style = MaterialTheme.typography.labelLarge, color = EcTextPrimary)
        }
    }
}
