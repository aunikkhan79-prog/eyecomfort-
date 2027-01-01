package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.EcAmberPrimary
import com.example.ui.theme.EcBackground
import com.example.ui.theme.EcSageContainer
import com.example.ui.theme.EcSageSecondary
import com.example.ui.theme.EcTextPrimary
import com.example.ui.theme.EcTextSecondary
import com.example.util.BengaliFormat
import kotlinx.coroutines.delay

@Composable
fun RelaxBreakScreen(
    onComplete: (sessionType: String, durationSeconds: Int) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler { onClose() }

    val presets = listOf(
        20 to "২০ সে.",
        120 to "২ মি.",
        300 to "৫ মি.",
    )
    var selectedDuration by remember { mutableIntStateOf(20) }
    var remainingSeconds by remember { mutableIntStateOf(20) }
    var isRunning by remember { mutableStateOf(true) }
    var isFinished by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, selectedDuration) {
        if (!isRunning || isFinished) return@LaunchedEffect
        while (remainingSeconds > 0 && isRunning) {
            delay(1000L)
            remainingSeconds -= 1
        }
        if (remainingSeconds <= 0 && !isFinished) {
            isFinished = true
            isRunning = false
            val sessionType = if (selectedDuration == 20) "rule_2020" else "relax_break"
            onComplete(sessionType, selectedDuration)
        }
    }

    val elapsed = selectedDuration - remainingSeconds
    val breathPhase = (elapsed % 8) // 0..3 inhale, 4..7 exhale
    val isInhale = breathPhase < 4
    val targetScale by animateFloatAsState(
        targetValue = if (isFinished) 0.85f else if (isInhale) 1.0f else 0.62f,
        animationSpec = tween(durationMillis = 900),
        label = "breathing_scale",
    )

    val guidanceText = when {
        isFinished -> "দারুণ! আপনার চোখ এখন কিছুটা বিশ্রাম পেয়েছে।"
        selectedDuration == 20 -> "২০ ফুট দূরের কোনো কিছুর দিকে শান্তভাবে তাকিয়ে থাকুন এবং ধীরে পলক ফেলুন।"
        elapsed % 20 < 8 -> if (isInhale) "নাক দিয়ে ধীরে শ্বাস নিন..." else "মুখ দিয়ে শান্তভাবে শ্বাস ছাড়ুন..."
        elapsed % 20 < 14 -> "দুই হাতের তালু ঘষে হালকা গরম করে বন্ধ চোখের উপর রাখুন।"
        else -> "ধীরে ধীরে ৫ বার চোখের পলক ফেলুন।"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A1412), EcBackground, EcBackground),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("relax_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = EcTextPrimary,
                )
            }
            Text(
                text = "গাইডেড চোখের বিশ্রাম",
                style = MaterialTheme.typography.titleLarge,
                color = EcTextPrimary,
                modifier = Modifier.padding(start = 6.dp),
            )
        }

        // Duration preset chips
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            presets.forEach { (seconds, label) ->
                FilterChip(
                    selected = selectedDuration == seconds,
                    onClick = {
                        selectedDuration = seconds
                        remainingSeconds = seconds
                        isFinished = false
                        isRunning = true
                    },
                    label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EcSageContainer,
                        selectedLabelColor = EcSageSecondary,
                    ),
                )
            }
        }

        // Animated Breathing Ring + Countdown
        Box(
            modifier = Modifier.size(260.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val maxR = size.minDimension / 2f
                drawCircle(
                    color = EcSageSecondary.copy(alpha = 0.14f),
                    radius = maxR * targetScale,
                )
                drawCircle(
                    color = EcSageSecondary.copy(alpha = 0.28f),
                    radius = maxR * (targetScale * 0.78f),
                )
                drawCircle(
                    color = if (isFinished) EcAmberPrimary else EcSageSecondary,
                    radius = maxR * 0.88f,
                    style = Stroke(width = 6.dp.toPx()),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isFinished) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EcSageSecondary,
                        modifier = Modifier.size(56.dp),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "সম্পন্ন!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = EcSageSecondary,
                    )
                } else {
                    Text(
                        text = BengaliFormat.secondsToClock(remainingSeconds),
                        style = MaterialTheme.typography.displaySmall,
                        color = EcTextPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isInhale) "শ্বাস নিন" else "শ্বাস ছাড়ুন",
                        style = MaterialTheme.typography.titleMedium,
                        color = EcSageSecondary,
                    )
                }
            }
        }

        // Guided Bengali instruction
        Text(
            text = guidanceText,
            style = MaterialTheme.typography.titleMedium,
            color = EcTextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )

        // Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isFinished) {
                Button(
                    onClick = onClose,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("relax_done_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EcSageSecondary,
                        contentColor = Color(0xFF032118),
                    ),
                ) {
                    Text("ফিরে যান", style = MaterialTheme.typography.titleMedium)
                }
            } else {
                OutlinedButton(
                    onClick = {
                        remainingSeconds = selectedDuration
                        isFinished = false
                        isRunning = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("relax_reset_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null, tint = EcTextPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("নতুন করে", style = MaterialTheme.typography.titleSmall, color = EcTextPrimary)
                }
                Button(
                    onClick = { isRunning = !isRunning },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("relax_play_pause_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EcSageSecondary,
                        contentColor = Color(0xFF032118),
                    ),
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isRunning) "থামান" else "চালু করুন",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
        }
    }
}
