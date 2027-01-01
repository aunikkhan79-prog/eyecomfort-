package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.PendingPermissionType
import com.example.ui.theme.EcAmberContainer
import com.example.ui.theme.EcAmberPrimary
import com.example.ui.theme.EcBorder
import com.example.ui.theme.EcCoralAlert
import com.example.ui.theme.EcCoralContainer
import com.example.ui.theme.EcSageSecondary
import com.example.ui.theme.EcSurface
import com.example.ui.theme.EcSurfaceElevated
import com.example.ui.theme.EcTextPrimary
import com.example.ui.theme.EcTextSecondary
import com.example.util.BengaliFormat
import com.example.util.OverlayRenderSpec
import kotlin.math.roundToInt

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    borderColor: Color = EcBorder,
    containerColor: Color = EcSurface,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
fun SectionHeader(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    iconTint: Color = EcAmberPrimary,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconTint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = EcTextPrimary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = EcTextSecondary,
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun BengaliSliderRow(
    label: String,
    value: Int,
    valueRange: IntRange,
    unitSuffix: String = "%",
    enabled: Boolean = true,
    accentColor: Color = EcAmberPrimary,
    testTag: String,
    onValueChange: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) EcTextPrimary else EcTextSecondary.copy(alpha = 0.6f),
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (enabled) accentColor.copy(alpha = 0.18f) else EcSurfaceElevated,
            ) {
                Text(
                    text = "${BengaliFormat.number(value)}$unitSuffix",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (enabled) accentColor else EcTextSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
        Slider(
            value = value.toFloat().coerceIn(valueRange.first.toFloat(), valueRange.last.toFloat()),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = valueRange.first.toFloat()..valueRange.last.toFloat(),
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = EcSurfaceElevated,
            ),
        )
    }
}

@Composable
fun OverlayLivePreview(
    spec: OverlayRenderSpec,
    isMasterEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val combinedPercent = (spec.combinedAlpha * 100f).roundToInt()
    val overlayColor = Color(spec.colorInt)

    SectionCard(
        modifier = modifier,
        borderColor = if (spec.wasCapped) EcAmberPrimary else EcBorder,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "ফিল্টারের লাইভ প্রিভিউ",
                style = MaterialTheme.typography.titleMedium,
                color = EcTextPrimary,
            )
            Surface(
                shape = CircleShape,
                color = if (isMasterEnabled && combinedPercent > 0) EcAmberContainer else EcSurfaceElevated,
            ) {
                Text(
                    text = if (isMasterEnabled) "মোট: ${BengaliFormat.percent(combinedPercent)}" else "বন্ধ আছে",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isMasterEnabled && combinedPercent > 0) EcAmberPrimary else EcTextSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF1D4F7C),
                            Color(0xFF2D6A4F),
                            Color(0xFFE9ECEF),
                        ),
                    ),
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            // Simulated sample Bengali reading line underneath the actual filter color
            Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                Text(
                    text = "নমুনা লেখা — চোখের আরামের পরীক্ষা",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF11151C),
                )
                Text(
                    text = "এই অংশে আপনার নির্বাচিত ডিম ও উষ্ণ ফিল্টারের আসল প্রভাব দেখা যাচ্ছে।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF1E293B),
                )
            }
            if (isMasterEnabled && combinedPercent > 0) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(overlayColor),
                )
            }
        }

        // Combined opacity safety bar (max 75%)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(EcSurfaceElevated),
            ) {
                val fillFraction = (combinedPercent / 75f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fillFraction)
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(if (spec.wasCapped) EcCoralAlert else EcAmberPrimary),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "০% (স্বচ্ছ)",
                    style = MaterialTheme.typography.bodySmall,
                    color = EcTextSecondary,
                )
                Text(
                    text = if (spec.wasCapped) {
                        "নিরাপদ সীমা ৭৫%-এ রাখা হয়েছে"
                    } else {
                        "সর্বোচ্চ নিরাপদ সীমা: ৭৫%"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (spec.wasCapped) EcAmberPrimary else EcTextSecondary,
                )
            }
        }
    }
}

@Composable
fun NoticeStrip(
    text: String,
    icon: ImageVector = Icons.Rounded.Info,
    tint: Color = EcSageSecondary,
    containerColor: Color = tint.copy(alpha = 0.12f),
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = EcTextPrimary,
            )
        }
    }
}

@Composable
fun EmergencyOffCard(
    onEmergencyOff: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        modifier = modifier,
        containerColor = EcCoralContainer,
        borderColor = EcCoralAlert.copy(alpha = 0.65f),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = EcCoralAlert,
                modifier = Modifier.size(30.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "জরুরি: সব কিছু বন্ধ করুন",
                    style = MaterialTheme.typography.titleMedium,
                    color = EcTextPrimary,
                )
                Text(
                    text = "ফিল্টার, অতিরিক্ত ডিম, রিমাইন্ডার ও ক্যামেরা সেশন সাথে সাথে বন্ধ হবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = EcTextSecondary,
                )
            }
        }
        Button(
            onClick = onEmergencyOff,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("emergency_off_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EcCoralAlert,
                contentColor = Color(0xFF230305),
            ),
        ) {
            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "সব কিছু এখনই বন্ধ করুন",
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

@Composable
fun PermissionExplanationDialog(
    permissionType: PendingPermissionType,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val (title, body, buttonText) = when (permissionType) {
        PendingPermissionType.OVERLAY -> Triple(
            "অন্য অ্যাপের উপরে দেখানোর অনুমতি",
            "অতিরিক্ত ডিম ও ব্লু লাইট ফিল্টার যেন সব অ্যাপের উপরে কাজ করতে পারে, সেজন্য ‘অন্য অ্যাপের উপরে দেখানোর’ (Display over other apps) অনুমতি প্রয়োজন। আপনি চাইলে যেকোনো সময় এটি বন্ধ করতে পারবেন।",
            "সেটিংসে যান",
        )

        PendingPermissionType.WRITE_SETTINGS -> Triple(
            "স্ক্রিনের উজ্জ্বলতা পরিবর্তনের অনুমতি",
            "স্লাইডার ও স্বয়ংক্রিয় উজ্জ্বলতা দিয়ে ফোনের আসল উজ্জ্বলতা কমাতে বা বাড়াতে এই অনুমতিটি প্রয়োজন।",
            "অনুমতি দিন",
        )

        PendingPermissionType.USAGE_STATS -> Triple(
            "অ্যাপ ব্যবহারের তথ্য দেখার অনুমতি",
            "দৈনিক ও সাপ্তাহিক স্ক্রিন-টাইম রিপোর্ট এবং নির্দিষ্ট অ্যাপ খুললে স্বয়ংক্রিয় মোড চালু করার জন্য ‘Usage Access’ অনুমতি প্রয়োজন। সব তথ্য কেবল আপনার ফোনেই থাকে।",
            "সেটিংস খুলুন",
        )

        PendingPermissionType.NOTIFICATIONS -> Triple(
            "নোটিফিকেশন পাঠানোর অনুমতি",
            "২০-২০-২০, চোখের পলক, পানি পান ও ঘুমের সময়ের রিমাইন্ডার এবং নোটিফিকেশন বারের দ্রুত চালু/বন্ধ বাটন দেখানোর জন্য এই অনুমতি প্রয়োজন।",
            "অনুমতি দিন",
        )

        PendingPermissionType.CAMERA -> Triple(
            "সামনের ক্যামেরা ব্যবহারের অনুমতি",
            "কেবল আপনি যখন দূরত্ব যাচাই সেশন শুরু করবেন, তখনই ফোনের ভেতরে মুখের দূরত্ব মাপতে ক্যামেরা ব্যবহার হবে। কোনো ছবি সেভ বা কোথাও পাঠানো হয় না।",
            "ক্যামেরা অনুমতি দিন",
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = EcSurface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = EcAmberPrimary,
                modifier = Modifier.size(32.dp),
            )
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = EcTextPrimary,
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = EcTextSecondary,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EcAmberPrimary,
                    contentColor = Color(0xFF1E1200),
                ),
                modifier = Modifier.testTag("permission_dialog_confirm"),
            ) {
                Text(buttonText, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("permission_dialog_cancel"),
            ) {
                Text("পরে দেখব", style = MaterialTheme.typography.labelLarge, color = EcTextSecondary)
            }
        },
    )
}
