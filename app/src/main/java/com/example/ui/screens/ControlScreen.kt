package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.WbTwilight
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.EyeComfortSettings
import com.example.system.DeviceCapabilities
import com.example.ui.PendingPermissionType
import com.example.ui.components.BengaliSliderRow
import com.example.ui.components.EmergencyOffCard
import com.example.ui.components.NoticeStrip
import com.example.ui.components.OverlayLivePreview
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EcAmberContainer
import com.example.ui.theme.EcAmberPrimary
import com.example.ui.theme.EcBorder
import com.example.ui.theme.EcSageSecondary
import com.example.ui.theme.EcSurface
import com.example.ui.theme.EcSurfaceElevated
import com.example.ui.theme.EcTextPrimary
import com.example.ui.theme.EcTextSecondary
import com.example.util.BengaliFormat
import com.example.util.OverlayRenderSpec

@Composable
fun ControlScreen(
    settings: EyeComfortSettings,
    capabilities: DeviceCapabilities,
    previewSpec: OverlayRenderSpec,
    onToggleMaster: (Boolean) -> Unit,
    onSystemBrightnessChange: (Int) -> Unit,
    onToggleAutoBrightness: (Boolean) -> Unit,
    onAutoBrightnessPrefsChange: (Int, Int, Int) -> Unit,
    onToggleExtraDim: (Boolean) -> Unit,
    onExtraDimPercentChange: (Int) -> Unit,
    onToggleBlueFilter: (Boolean) -> Unit,
    onBlueWarmthChange: (Int) -> Unit,
    onBlueStrengthChange: (Int) -> Unit,
    onRequestPermission: (PendingPermissionType) -> Unit,
    onEmergencyOff: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Master Hero Control Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = EcSurface,
                border = androidx.compose.foundation.BorderStroke(
                    width = if (settings.masterEnabled) 1.5.dp else 1.dp,
                    color = if (settings.masterEnabled) EcAmberPrimary else EcBorder,
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (settings.masterEnabled) {
                                Brush.linearGradient(
                                    listOf(EcAmberContainer.copy(alpha = 0.85f), EcSurface),
                                )
                            } else {
                                Brush.linearGradient(listOf(EcSurfaceElevated.copy(alpha = 0.6f), EcSurface))
                            },
                        )
                        .padding(20.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (settings.masterEnabled) EcAmberPrimary else EcSurfaceElevated,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RemoveRedEye,
                                    contentDescription = null,
                                    tint = if (settings.masterEnabled) Color(0xFF1E1200) else EcTextSecondary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (settings.masterEnabled) "আই কমফোর্ট চালু" else "আই কমফোর্ট বন্ধ",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = EcTextPrimary,
                                )
                                Text(
                                    text = "বর্তমান মোড: ${settings.activeMode.titleBn}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (settings.masterEnabled) EcAmberPrimary else EcTextSecondary,
                                )
                            }
                            Switch(
                                checked = settings.masterEnabled,
                                onCheckedChange = onToggleMaster,
                                modifier = Modifier.testTag("master_toggle_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF1E1200),
                                    checkedTrackColor = EcAmberPrimary,
                                ),
                            )
                        }

                        if (!capabilities.canDrawOverlays) {
                            OutlinedButton(
                                onClick = { onRequestPermission(PendingPermissionType.OVERLAY) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("grant_overlay_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, EcAmberPrimary),
                            ) {
                                Text(
                                    text = "ফিল্টারের জন্য ওভারলে অনুমতি দিন",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EcAmberPrimary,
                                )
                            }
                        } else if (settings.lastActiveAppLabel.isNotBlank() && settings.perAppAutoModeEnabled) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = EcSageSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "সর্বশেষ অ্যাপ অনুযায়ী: ${settings.lastActiveAppLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EcSageSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live combined preview (<= 75% opacity cap)
        item {
            OverlayLivePreview(
                spec = previewSpec,
                isMasterEnabled = settings.masterEnabled,
            )
        }

        // System Brightness & Auto Brightness (honest sensor check!)
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Rounded.Brightness6,
                    title = "স্ক্রিনের উজ্জ্বলতা",
                    subtitle = if (capabilities.canWriteSettings) {
                        "সরাসরি সিস্টেম উজ্জ্বলতা নিয়ন্ত্রণ হচ্ছে"
                    } else {
                        "সিস্টেম উজ্জ্বলতা পরিবর্তনের অনুমতি প্রয়োজন"
                    },
                )

                BengaliSliderRow(
                    label = "সিস্টেম উজ্জ্বলতা",
                    value = settings.systemBrightnessPercent,
                    valueRange = 1..100,
                    testTag = "system_brightness_slider",
                    onValueChange = onSystemBrightnessChange,
                )

                if (!capabilities.canWriteSettings) {
                    Button(
                        onClick = { onRequestPermission(PendingPermissionType.WRITE_SETTINGS) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("grant_write_settings_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EcSurfaceElevated,
                            contentColor = EcAmberPrimary,
                        ),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("উজ্জ্বলতা পরিবর্তনের অনুমতি দিন", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Auto Brightness section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoMode,
                            contentDescription = null,
                            tint = EcSageSecondary,
                        )
                        Column {
                            Text(
                                text = "স্বয়ংক্রিয় উজ্জ্বলতা",
                                style = MaterialTheme.typography.titleMedium,
                                color = EcTextPrimary,
                            )
                            Text(
                                text = if (capabilities.hasLightSensor) {
                                    "আলো সেন্সর সক্রিয় আছে"
                                } else {
                                    "সময় ও আপনার পছন্দের ভিত্তিতে"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = EcTextSecondary,
                            )
                        }
                    }
                    Switch(
                        checked = settings.autoBrightnessEnabled,
                        onCheckedChange = onToggleAutoBrightness,
                        modifier = Modifier.testTag("auto_brightness_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF032118),
                            checkedTrackColor = EcSageSecondary,
                        ),
                    )
                }

                if (capabilities.hasLightSensor) {
                    NoticeStrip(
                        text = "এই ফোনে হার্ডওয়্যার লাইট সেন্সর (${capabilities.lightSensorName ?: "Light Sensor"}) পাওয়া গেছে। আশপাশের আলো অনুযায়ী উজ্জ্বলতা বদলাবে।",
                        icon = Icons.Rounded.LightMode,
                        tint = EcSageSecondary,
                    )
                } else {
                    NoticeStrip(
                        text = "এই ফোনে আলাদা হার্ডওয়্যার লাইট সেন্সর পাওয়া যায়নি (যেমন Samsung Galaxy A12)। তাই নকল সেন্সর ব্যবহার না করে দিনের সময় ও আপনার নিচের পছন্দ অনুযায়ী উজ্জ্বলতা ঠিক করা হবে।",
                        icon = Icons.Rounded.Info,
                        tint = EcAmberPrimary,
                    )
                    BengaliSliderRow(
                        label = "দিনে (সকাল ৯টা – বিকাল ৪টা)",
                        value = settings.dayAutoBrightness,
                        valueRange = 10..100,
                        accentColor = EcSageSecondary,
                        testTag = "auto_day_slider",
                        onValueChange = {
                            onAutoBrightnessPrefsChange(it, settings.eveningAutoBrightness, settings.nightAutoBrightness)
                        },
                    )
                    BengaliSliderRow(
                        label = "সন্ধ্যায় (বিকাল ৫টা – রাত ৮টা)",
                        value = settings.eveningAutoBrightness,
                        valueRange = 10..100,
                        accentColor = EcAmberPrimary,
                        testTag = "auto_evening_slider",
                        onValueChange = {
                            onAutoBrightnessPrefsChange(settings.dayAutoBrightness, it, settings.nightAutoBrightness)
                        },
                    )
                    BengaliSliderRow(
                        label = "রাতে (রাত ৯টা – ভোর ৫টা)",
                        value = settings.nightAutoBrightness,
                        valueRange = 5..80,
                        accentColor = EcAmberPrimary,
                        testTag = "auto_night_slider",
                        onValueChange = {
                            onAutoBrightnessPrefsChange(settings.dayAutoBrightness, settings.eveningAutoBrightness, it)
                        },
                    )
                }
            }
        }

        // Extra Dim Overlay
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Rounded.BrightnessLow,
                    title = "অতিরিক্ত ডিম ওভারলে",
                    subtitle = "সর্বনিম্ন উজ্জ্বলতার চেয়েও কম আলো (সর্বোচ্চ ৭৫%)",
                    trailing = {
                        Switch(
                            checked = settings.extraDimEnabled,
                            onCheckedChange = onToggleExtraDim,
                            modifier = Modifier.testTag("extra_dim_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF1E1200),
                                checkedTrackColor = EcAmberPrimary,
                            ),
                        )
                    },
                )
                BengaliSliderRow(
                    label = "অতিরিক্ত ডিম মাত্রা",
                    value = settings.extraDimPercent,
                    valueRange = 0..75,
                    enabled = settings.extraDimEnabled,
                    testTag = "extra_dim_slider",
                    onValueChange = onExtraDimPercentChange,
                )
            }
        }

        // Blue Light Filter with separate Warmth and Strength sliders
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Rounded.WbTwilight,
                    title = "ব্লু লাইট ফিল্টার",
                    subtitle = "উষ্ণতা ও মাত্রা আলাদাভাবে নিয়ন্ত্রণ করুন",
                    trailing = {
                        Switch(
                            checked = settings.blueFilterEnabled,
                            onCheckedChange = onToggleBlueFilter,
                            modifier = Modifier.testTag("blue_filter_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF1E1200),
                                checkedTrackColor = EcAmberPrimary,
                            ),
                        )
                    },
                )
                BengaliSliderRow(
                    label = "রঙের উষ্ণতা (Warmth)",
                    value = settings.blueFilterWarmth,
                    valueRange = 0..100,
                    enabled = settings.blueFilterEnabled,
                    testTag = "blue_warmth_slider",
                    onValueChange = onBlueWarmthChange,
                )
                BengaliSliderRow(
                    label = "ফিল্টারের মাত্রা (Strength)",
                    value = settings.blueFilterStrength,
                    valueRange = 0..75,
                    enabled = settings.blueFilterEnabled,
                    testTag = "blue_strength_slider",
                    onValueChange = onBlueStrengthChange,
                )
                Text(
                    text = "নিরাপত্তার জন্য অতিরিক্ত ডিম ও ব্লু লাইট ফিল্টার মিলিয়ে মোট অস্বচ্ছতা সবসময় ৭৫% বা তার কম রাখা হয়।",
                    style = MaterialTheme.typography.bodySmall,
                    color = EcTextSecondary,
                )
            }
        }

        // Emergency Turn Everything Off
        item {
            EmergencyOffCard(onEmergencyOff = onEmergencyOff)
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
