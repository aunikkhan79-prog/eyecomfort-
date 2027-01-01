package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.EyeComfortSettings
import com.example.system.ChartBarPoint
import com.example.system.UsageReportSnapshot
import com.example.ui.PendingPermissionType
import com.example.ui.components.BengaliSliderRow
import com.example.ui.components.EmergencyOffCard
import com.example.ui.components.NoticeStrip
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EcAmberPrimary
import com.example.ui.theme.EcBorder
import com.example.ui.theme.EcCoralAlert
import com.example.ui.theme.EcSageSecondary
import com.example.ui.theme.EcSkyInfo
import com.example.ui.theme.EcSurfaceElevated
import com.example.ui.theme.EcTextPrimary
import com.example.ui.theme.EcTextSecondary
import com.example.util.BengaliFormat

@Composable
fun ReportsScreen(
    settings: EyeComfortSettings,
    report: UsageReportSnapshot,
    onRefresh: () -> Unit,
    onRequestUsagePermission: () -> Unit,
    onUpdateUsageLimit: (Boolean, Int) -> Unit,
    onEmergencyOff: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("reports_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (!report.hasPermission) {
            item {
                SectionCard(borderColor = EcAmberPrimary.copy(alpha = 0.6f)) {
                    SectionHeader(
                        icon = Icons.Rounded.Security,
                        title = "স্ক্রিন-টাইম দেখতে অনুমতি প্রয়োজন",
                        subtitle = "কোনো নকল হিসাব দেখানো হয় না",
                        iconTint = EcAmberPrimary,
                    )
                    Text(
                        text = "আপনার ফোনের আসল দৈনিক ও সাপ্তাহিক স্ক্রিন-টাইম চার্ট দেখানোর জন্য ‘Usage Access’ অনুমতি চালু করুন। সব ডেটা কেবল আপনার ফোনেই থাকে।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EcTextSecondary,
                    )
                    Button(
                        onClick = onRequestUsagePermission,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("grant_usage_access_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EcAmberPrimary,
                            contentColor = Color(0xFF1E1200),
                        ),
                    ) {
                        Text("অনুমতি সেটিংস খুলুন", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        } else {
            // KPI Summary cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SummaryStatCard(
                        label = "আজকের ব্যবহার",
                        value = BengaliFormat.minutesToDuration(report.todayTotalMinutes),
                        accent = if (settings.usageLimitEnabled && report.todayTotalMinutes >= settings.dailyUsageLimitMinutes) {
                            EcCoralAlert
                        } else {
                            EcAmberPrimary
                        },
                        modifier = Modifier.weight(1f),
                    )
                    SummaryStatCard(
                        label = "গত ৭ দিনে মোট",
                        value = BengaliFormat.minutesToDuration(report.weekTotalMinutes),
                        accent = EcSageSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Daily 4-hour block chart
            item {
                SectionCard {
                    SectionHeader(
                        icon = Icons.Rounded.BarChart,
                        title = "আজকের ব্যবহার চার্ট",
                        subtitle = "৪ ঘণ্টার সময়ভাগ অনুযায়ী",
                        iconTint = EcAmberPrimary,
                        trailing = {
                            IconButton(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("refresh_reports_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "রিপোর্ট রিফ্রেশ করুন",
                                    tint = EcAmberPrimary,
                                )
                            }
                        },
                    )
                    ScreenTimeBarChart(
                        points = report.dailyBlockBars,
                        barColor = EcAmberPrimary,
                        emptyText = "আজকের ব্যবহারের কোনো তথ্য এখনো পাওয়া যায়নি।",
                    )
                }
            }

            // Weekly 7-day chart
            item {
                SectionCard {
                    SectionHeader(
                        icon = Icons.Rounded.BarChart,
                        title = "সাপ্তাহিক স্ক্রিন-টাইম",
                        subtitle = "গত ৭ দিনের তুলনা",
                        iconTint = EcSageSecondary,
                    )
                    ScreenTimeBarChart(
                        points = report.weeklyBars,
                        barColor = EcSageSecondary,
                        emptyText = "সাপ্তাহিক তথ্য এখনো তৈরি হয়নি।",
                    )
                }
            }

            // Top apps today
            if (report.topAppsToday.isNotEmpty()) {
                item {
                    SectionCard {
                        Text(
                            text = "আজ সবচেয়ে বেশি ব্যবহৃত অ্যাপ",
                            style = MaterialTheme.typography.titleLarge,
                            color = EcTextPrimary,
                        )
                        val maxMin = report.topAppsToday.maxOfOrNull { it.totalMinutes }?.coerceAtLeast(1L) ?: 1L
                        report.topAppsToday.forEach { app ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = app.appLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = EcTextPrimary,
                                    )
                                    Text(
                                        text = BengaliFormat.minutesToDuration(app.totalMinutes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = EcAmberPrimary,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(EcSurfaceElevated),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((app.totalMinutes.toFloat() / maxMin.toFloat()).coerceIn(0.04f, 1f))
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(EcSkyInfo),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Usage Limit with Gentle Warnings
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Rounded.WarningAmber,
                    title = "দৈনিক ব্যবহারের সীমা",
                    subtitle = "সীমা পেরোলে কোমল সতর্কতা দেখাবে",
                    iconTint = EcCoralAlert,
                    trailing = {
                        Switch(
                            checked = settings.usageLimitEnabled,
                            onCheckedChange = { onUpdateUsageLimit(it, settings.dailyUsageLimitMinutes) },
                            modifier = Modifier.testTag("usage_limit_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF230305),
                                checkedTrackColor = EcCoralAlert,
                            ),
                        )
                    },
                )
                BengaliSliderRow(
                    label = "দৈনিক সীমা",
                    value = settings.dailyUsageLimitMinutes,
                    valueRange = 30..600,
                    unitSuffix = " মি.",
                    enabled = settings.usageLimitEnabled,
                    accentColor = EcCoralAlert,
                    testTag = "usage_limit_slider",
                    onValueChange = { onUpdateUsageLimit(settings.usageLimitEnabled, it) },
                )
                if (report.hasPermission && settings.usageLimitEnabled) {
                    val ratio = (report.todayTotalMinutes.toFloat() / settings.dailyUsageLimitMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(EcSurfaceElevated),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(ratio)
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(if (ratio >= 1f) EcCoralAlert else EcSageSecondary),
                        )
                    }
                    if (ratio >= 1f) {
                        NoticeStrip(
                            text = "আজকের নির্ধারিত সময় পূর্ণ হয়েছে। চোখের আরামের জন্য এখন কিছুক্ষণ বিরতি নিন।",
                            icon = Icons.Rounded.WarningAmber,
                            tint = EcCoralAlert,
                        )
                    }
                }
            }
        }

        // Quick Controls Info Card (Widget, Tile, Notification)
        item {
            SectionCard {
                SectionHeader(
                    icon = Icons.Rounded.Widgets,
                    title = "দ্রুত নিয়ন্ত্রণ",
                    subtitle = "অ্যাপ না খুলেই চালু বা বন্ধ করুন",
                    iconTint = EcSageSecondary,
                )
                QuickGuideRow(
                    icon = Icons.Rounded.Widgets,
                    title = "হোম স্ক্রিন উইজেট",
                    desc = "হোম স্ক্রিনে চেপে ধরে ‘Widgets’ থেকে ‘আই কমফোর্ট’ যোগ করুন।",
                )
                QuickGuideRow(
                    icon = Icons.Rounded.TouchApp,
                    title = "কুইক সেটিংস টাইল",
                    desc = "ওপর থেকে নোটিফিকেশন প্যানেল নামিয়ে ‘আই কমফোর্ট’ টাইল যোগ করুন।",
                )
                QuickGuideRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "নোটিফিকেশন বাটন",
                    desc = "সেবা চালু থাকলে নোটিফিকেশন বারেই ‘চালু/বন্ধ’ ও ‘জরুরি বন্ধ’ বাটন পাবেন।",
                )
            }
        }

        item {
            EmergencyOffCard(onEmergencyOff = onEmergencyOff)
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = EcSurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = EcTextSecondary)
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
        }
    }
}

@Composable
private fun ScreenTimeBarChart(
    points: List<ChartBarPoint>,
    barColor: Color,
    emptyText: String,
) {
    val maxMinutes = points.maxOfOrNull { it.minutes } ?: 0L
    if (points.isEmpty() || maxMinutes == 0L) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(EcSurfaceElevated),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = EcTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp),
            )
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
        ) {
            val count = points.size
            val gap = 14.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(8f)
            val usableHeight = size.height - 8.dp.toPx()

            // Subtle baseline
            drawLine(
                color = EcBorder,
                start = Offset(0f, usableHeight),
                end = Offset(size.width, usableHeight),
                strokeWidth = 2f,
            )

            points.forEachIndexed { idx, pt ->
                val frac = (pt.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.03f, 1f)
                val barH = if (pt.minutes > 0L) usableHeight * frac else 4f
                val left = idx * (barWidth + gap)
                val top = usableHeight - barH
                drawRoundRect(
                    color = if (pt.minutes > 0L) barColor else EcBorder,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(10f, 10f),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEach { pt ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = BengaliFormat.number(pt.minutes),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pt.minutes > 0L) barColor else EcTextSecondary,
                    )
                    Text(
                        text = pt.labelBn,
                        style = MaterialTheme.typography.labelSmall,
                        color = EcTextSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickGuideRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = EcSageSecondary, modifier = Modifier.size(22.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = EcTextPrimary)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = EcTextSecondary)
        }
    }
}
