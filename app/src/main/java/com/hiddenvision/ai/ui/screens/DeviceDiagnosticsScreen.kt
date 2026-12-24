package com.hiddenvision.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hiddenvision.ai.core.model.DeviceDiagnosticsInfo
import com.hiddenvision.ai.core.theme.GlassCard
import com.hiddenvision.ai.core.theme.HvColors
import com.hiddenvision.ai.core.theme.InfoBanner
import com.hiddenvision.ai.core.theme.ScreenTopBar

@Composable
fun DeviceDiagnosticsScreen(
    diagnostics: DeviceDiagnosticsInfo?,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Device Diagnostics",
            subtitle = "Hardware, sensors & model status",
            onBack = onBack,
            trailing = {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = HvColors.CyanAccent)
                }
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                InfoBanner(
                    title = "Hardware Reality Check",
                    body = "No smartphone camera, flash, CPU, GPU, or ARCore sensor provides X-ray or terahertz penetration imaging through opaque containers.",
                    accent = HvColors.AmberWarn,
                    icon = Icons.Default.Info
                )
            }

            if (diagnostics != null) {
                item {
                    GlassCard {
                        Text("CAMERA SUBSYSTEM", style = MaterialTheme.typography.labelSmall, color = HvColors.CyanAccent)
                        Spacer(Modifier.height(8.dp))
                        DiagRow("Camera Available", if (diagnostics.hasCamera) "Yes" else "No")
                        DiagRow("Configuration", diagnostics.cameraFacingSummary)
                        DiagRow("Max Resolution", diagnostics.maxCameraResolution)
                        DiagRow("Autofocus", if (diagnostics.hasAutofocus) "Supported" else "Not reported")
                        DiagRow("Flash / Torch", if (diagnostics.hasFlash) "Available" else "Unavailable")
                    }
                }
                item {
                    GlassCard {
                        Text("COMPUTE & MEMORY", style = MaterialTheme.typography.labelSmall, color = HvColors.CyanAccent)
                        Spacer(Modifier.height(8.dp))
                        DiagRow("CPU Architecture", diagnostics.cpuAbi)
                        DiagRow("CPU Cores", diagnostics.cpuCores.toString())
                        DiagRow("RAM (Available / Total)", "${diagnostics.availableRamMb} MB / ${diagnostics.totalRamMb} MB")
                        DiagRow("Internal Storage Free", "${diagnostics.availableStorageMb} MB")
                        DiagRow("GPU / Graphics", diagnostics.gpuInfo)
                        DiagRow("OpenGL ES Version", diagnostics.glEsVersion)
                    }
                }
                item {
                    GlassCard {
                        Text("VISION & AR CAPABILITIES", style = MaterialTheme.typography.labelSmall, color = HvColors.CyanAccent)
                        Spacer(Modifier.height(8.dp))
                        DiagRow("ARCore Installed", if (diagnostics.arCoreAvailable) "Yes" else "No")
                        Spacer(Modifier.height(6.dp))
                        Text(diagnostics.modelStatusSummary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.SemiBold)
    }
}
