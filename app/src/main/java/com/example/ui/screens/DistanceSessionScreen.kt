package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.camera.DistanceZone
import com.example.camera.FaceDistanceAnalyzer
import com.example.camera.FaceDistanceReading
import com.example.ui.components.NoticeStrip
import com.example.ui.theme.EcAmberPrimary
import com.example.ui.theme.EcBackground
import com.example.ui.theme.EcCoralAlert
import com.example.ui.theme.EcSageSecondary
import com.example.ui.theme.EcSurface
import com.example.ui.theme.EcTextPrimary
import com.example.ui.theme.EcTextSecondary
import com.example.util.BengaliFormat
import java.util.concurrent.Executors

@Composable
fun DistanceSessionScreen(
    onSessionFinished: (durationSeconds: Int) -> Unit,
    onClose: () -> Unit,
) {
    val startTimeMs = remember { System.currentTimeMillis() }
    val finishAndExit = {
        val elapsedSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(1)
        if (elapsedSec >= 5) onSessionFinished(elapsedSec)
        onClose()
    }

    BackHandler { finishAndExit() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var reading by remember { mutableStateOf(FaceDistanceReading()) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var lastReadingUpdate by remember { mutableLongStateOf(0L) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            try {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            } catch (_: Exception) {
                // Safe ignore on teardown
            }
            analysisExecutor.shutdown()
        }
    }

    val statusColor = when (reading.zone) {
        DistanceZone.TOO_CLOSE -> EcCoralAlert
        DistanceZone.GOOD -> EcSageSecondary
        DistanceZone.FAR -> EcAmberPrimary
        DistanceZone.NO_FACE -> EcTextSecondary
    }
    val statusTitle = when (reading.zone) {
        DistanceZone.TOO_CLOSE -> "ফোন মুখের খুব কাছে!"
        DistanceZone.GOOD -> "চমৎকার দূরত্ব"
        DistanceZone.FAR -> "দূরত্ব কিছুটা বেশি"
        DistanceZone.NO_FACE -> "মুখ খুঁজছি..."
    }
    val statusBody = when (reading.zone) {
        DistanceZone.TOO_CLOSE -> "চোখের আরামের জন্য ফোনটি মুখ থেকে কমপক্ষে ৩০ সেন্টিমিটার দূরে ধরুন।"
        DistanceZone.GOOD -> "আপনি এখন চোখের জন্য আরামদায়ক দূরত্বে আছেন।"
        DistanceZone.FAR -> "লেখা পড়তে কষ্ট হলে সামান্য কাছে আনতে পারেন।"
        DistanceZone.NO_FACE -> "পর্যাপ্ত আলোতে মুখটি সামনের ক্যামেরার সামনে রাখুন।"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(EcBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = finishAndExit,
                modifier = Modifier.testTag("distance_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = EcTextPrimary,
                )
            }
            Text(
                text = "মুখের দূরত্ব যাচাই সেশন",
                style = MaterialTheme.typography.titleLarge,
                color = EcTextPrimary,
            )
        }

        // Camera preview with colored status border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .border(3.dp, statusColor, RoundedCornerShape(24.dp))
                .background(EcSurface),
            contentAlignment = Alignment.Center,
        ) {
            if (cameraError != null) {
                Text(
                    text = cameraError ?: "ক্যামেরা চালু করা যায়নি।",
                    style = MaterialTheme.typography.titleMedium,
                    color = EcCoralAlert,
                    modifier = Modifier.padding(24.dp),
                )
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        val providerFuture = ProcessCameraProvider.getInstance(ctx)
                        providerFuture.addListener(
                            {
                                try {
                                    val cameraProvider = providerFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val analyzer = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                        .also { analysis ->
                                            analysis.setAnalyzer(
                                                analysisExecutor,
                                                FaceDistanceAnalyzer { newReading ->
                                                    val now = System.currentTimeMillis()
                                                    if (now - lastReadingUpdate > 250L) {
                                                        lastReadingUpdate = now
                                                        reading = newReading
                                                    }
                                                },
                                            )
                                        }
                                    cameraProvider.unbindAll()
                                    cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_FRONT_CAMERA,
                                        preview,
                                        analyzer,
                                    )
                                } catch (_: Exception) {
                                    cameraError = "এই ফোনে সামনের ক্যামেরা শুরু করা যায়নি।"
                                }
                            },
                            ContextCompat.getMainExecutor(ctx),
                        )
                        previewView
                    },
                )
            }
        }

        // Live distance status card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = EcSurface,
            border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.7f)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (reading.zone == DistanceZone.TOO_CLOSE) {
                            Icons.Rounded.WarningAmber
                        } else {
                            Icons.Rounded.CheckCircle
                        },
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = statusColor,
                        modifier = Modifier.weight(1f),
                    )
                    reading.estimatedCm?.let { cm ->
                        Text(
                            text = "≈ ${BengaliFormat.number(cm)} সেমি",
                            style = MaterialTheme.typography.titleMedium,
                            color = EcTextPrimary,
                        )
                    }
                }
                Text(statusBody, style = MaterialTheme.typography.bodyMedium, color = EcTextSecondary)
            }
        }

        NoticeStrip(
            text = "গোপনীয়তা: সব বিশ্লেষণ কেবল ফোনের ভেতরে হয়, কোনো ছবি সেভ হয় না। ব্যাটারি খরচ মাঝারি–বেশি।",
            icon = Icons.Rounded.Lock,
            tint = EcSageSecondary,
        )

        Button(
            onClick = finishAndExit,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("stop_distance_session_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EcCoralAlert,
                contentColor = Color(0xFF230305),
            ),
        ) {
            Icon(Icons.Rounded.Stop, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("সেশন শেষ করুন ও ক্যামেরা বন্ধ করুন", style = MaterialTheme.typography.titleSmall)
        }
    }
}
