package com.hiddenvision.ai.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.hiddenvision.ai.core.theme.HvColors
import com.hiddenvision.ai.core.theme.ScanningLineOverlay
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onboardingCompleted: Boolean,
    onNavigateNext: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var initMessage by remember { mutableStateOf("Initializing vision pipeline...") }

    val pulse by rememberInfiniteTransition(label = "splash_pulse").animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    LaunchedEffect(Unit) {
        val hasCamera = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        val camPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        delay(550)
        initMessage = if (hasCamera) {
            "Camera hardware detected · Permission ${if (camPerm) "granted" else "pending"}"
        } else {
            "No camera detected · Gallery & research modes ready"
        }
        delay(950)
        initMessage = "Ready — offline CV engines loaded"
        delay(500)
        onNavigateNext(onboardingCompleted)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(HvColors.NavyDeep, HvColors.NavySurface, HvColors.NavyDeep)
                )
            )
    ) {
        ScanningLineOverlay(lineColor = HvColors.CyanAccent.copy(alpha = 0.5f))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .alpha(pulse)
                    .clip(CircleShape)
                    .background(HvColors.CyanAccent.copy(alpha = 0.12f))
                    .border(2.dp, HvColors.CyanAccent.copy(alpha = 0.8f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CenterFocusStrong,
                    contentDescription = "HiddenVision AI Logo",
                    tint = HvColors.CyanAccent,
                    modifier = Modifier.size(58.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "HIDDENVISION AI",
                style = MaterialTheme.typography.displaySmall,
                color = HvColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Computer Vision · Object & Dice Recognition",
                style = MaterialTheme.typography.labelLarge,
                color = HvColors.CyanAccent
            )
            Spacer(Modifier.height(36.dp))
            LinearProgressIndicator(
                modifier = Modifier
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = HvColors.CyanAccent,
                trackColor = HvColors.NavyCardElevated
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = initMessage,
                style = MaterialTheme.typography.labelSmall,
                color = HvColors.TextSecondary
            )
        }
    }
}
