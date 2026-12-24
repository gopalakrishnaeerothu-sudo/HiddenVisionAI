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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hiddenvision.ai.core.model.DashboardMetrics
import com.hiddenvision.ai.core.theme.GlassCard
import com.hiddenvision.ai.core.theme.HvColors
import com.hiddenvision.ai.core.theme.InfoBanner
import com.hiddenvision.ai.core.theme.MetricPill

@Composable
fun HomeDashboardScreen(
    metrics: DashboardMetrics,
    onStartNewScan: () -> Unit,
    onOpenLiveCamera: () -> Unit,
    onOpenDiceScanner: () -> Unit,
    onOpenObjectScanner: () -> Unit,
    onOpenTransparentAnalysis: () -> Unit,
    onOpenClosedBoxResearch: () -> Unit,
    onOpen3DViewer: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            ),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "HIDDENVISION AI",
                        style = MaterialTheme.typography.labelLarge,
                        color = HvColors.CyanAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Vision Control Deck",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onOpenDiagnostics) {
                    Icon(Icons.Default.Memory, contentDescription = "Device Diagnostics", tint = HvColors.CyanAccent)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Real database metrics
        item {
            GlassCard(borderColor = HvColors.CyanAccent.copy(alpha = 0.35f)) {
                Text(
                    text = "LIVE DATABASE TELEMETRY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricPill("Total Scans", metrics.totalScans.toString(), HvColors.CyanAccent, Modifier.weight(1f))
                    MetricPill("Objects", metrics.objectsDetected.toString(), HvColors.ElectricBlue, Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricPill("Dice Read", metrics.diceRecognized.toString(), HvColors.EmeraldOk, Modifier.weight(1f))
                    MetricPill("Successful", metrics.successfulScans.toString(), HvColors.TextPrimary, Modifier.weight(1f))
                }
            }
        }

        // Primary CTA
        item {
            Button(
                onClick = onStartNewScan,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HvColors.ElectricBlue)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                Spacer(Modifier.size(8.dp))
                Text(
                    text = "Start New Scan",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Primary modules grid
        item {
            Text(
                text = "Scanning Modules",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardActionTile(
                    title = "Live Camera",
                    subtitle = "CameraX + overlay",
                    icon = Icons.Default.CameraAlt,
                    accent = HvColors.CyanAccent,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenLiveCamera
                )
                DashboardActionTile(
                    title = "Dice Scanner",
                    subtitle = "Pip recognition",
                    icon = Icons.Default.Casino,
                    accent = HvColors.EmeraldOk,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenDiceScanner
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardActionTile(
                    title = "Object Scanner",
                    subtitle = "AI detection",
                    icon = Icons.Default.CenterFocusStrong,
                    accent = HvColors.ElectricBlue,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenObjectScanner
                )
                DashboardActionTile(
                    title = "3D Viewer",
                    subtitle = "OpenGL ES 2.0",
                    icon = Icons.Default.ViewInAr,
                    accent = HvColors.CyanAccent,
                    modifier = Modifier.weight(1f),
                    onClick = onOpen3DViewer
                )
            }
        }

        // Experimental & Utility modules
        item {
            Text(
                text = "Research & System",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardActionTile(
                    title = "Transparent",
                    subtitle = "Experimental",
                    icon = Icons.Default.Visibility,
                    accent = HvColors.AmberWarn,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenTransparentAnalysis
                )
                DashboardActionTile(
                    title = "Closed-Box Lab",
                    subtitle = "Research log",
                    icon = Icons.Default.Inventory2,
                    accent = HvColors.RoseAlert,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenClosedBoxResearch
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardActionTile(
                    title = "Scan History",
                    subtitle = "Room database",
                    icon = Icons.Default.History,
                    accent = HvColors.ElectricBlue,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenHistory
                )
                DashboardActionTile(
                    title = "Diagnostics",
                    subtitle = "Sensors & RAM",
                    icon = Icons.Default.Memory,
                    accent = HvColors.EmeraldOk,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenDiagnostics
                )
            }
        }

        item {
            InfoBanner(
                title = "Optical Limitation Notice",
                body = "An ordinary smartphone camera cannot image objects through an opaque closed box. All detections come strictly from visible pixels captured by the lens.",
                accent = HvColors.AmberWarn
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DashboardActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier,
        onClick = onClick,
        borderColor = accent.copy(alpha = 0.42f)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accent,
            modifier = Modifier.size(28.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
