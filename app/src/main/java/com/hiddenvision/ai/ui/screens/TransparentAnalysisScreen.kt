package com.hiddenvision.ai.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hiddenvision.ai.core.model.ImagingMode
import com.hiddenvision.ai.core.model.ScanRecord
import com.hiddenvision.ai.core.theme.GlassCard
import com.hiddenvision.ai.core.theme.HvColors
import com.hiddenvision.ai.core.theme.InfoBanner
import com.hiddenvision.ai.core.theme.MetricPill
import com.hiddenvision.ai.core.theme.ScreenTopBar

@Composable
fun TransparentAnalysisScreen(
    recentScans: List<ScanRecord>,
    onBack: () -> Unit,
    onOpenCamera: () -> Unit,
    onPickImage: (Uri, ImagingMode) -> Unit,
    onOpenResults: (String) -> Unit
) {
    val latest = recentScans.firstOrNull { it.mode == ImagingMode.TRANSPARENT_ANALYSIS }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPickImage(uri, ImagingMode.TRANSPARENT_ANALYSIS)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Transparent Analysis",
            subtitle = "Experimental clear-container mode",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                InfoBanner(
                    title = "Experimental Optical Mode",
                    body = "Analyzes visible objects, specular reflections, edge distortion, and transparency cues. Curved, frosted, or strongly reflective containers can cause unreliable readings.",
                    accent = HvColors.CyanAccent,
                    icon = Icons.Default.Visibility
                )
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenCamera,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HvColors.ElectricBlue)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Live Scan")
                    }
                    OutlinedButton(
                        onClick = { picker.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Pick Photo")
                    }
                }
            }

            val tm = latest?.transparentMetrics
            if (latest != null && tm != null) {
                item {
                    GlassCard(borderColor = HvColors.CyanAccent.copy(alpha = 0.5f)) {
                        Text("SURFACE & REFRACTION TELEMETRY", style = MaterialTheme.typography.labelSmall, color = HvColors.CyanAccent)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricPill("Glare / Specular", "${(tm.specularHighlightRatio * 100).toInt()}%", HvColors.AmberWarn, Modifier.weight(1f))
                            MetricPill("Distortion", "${(tm.edgeDistortionScore * 100).toInt()}%", HvColors.ElectricBlue, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricPill("Confirmed", tm.confirmedDetections.toString(), HvColors.EmeraldOk, Modifier.weight(1f))
                            MetricPill("Uncertain", tm.uncertainDetections.toString(), HvColors.RoseAlert, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        tm.notes.forEach { note ->
                            Text("• $note", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = { onOpenResults(latest.id) }) {
                            Text("Inspect Scan Results")
                        }
                    }
                }
            } else {
                item {
                    GlassCard {
                        Text("No Transparent Container Scans Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Capture a clear glass or acrylic container to evaluate surface reflections, distortion, and confirmed vs uncertain object detections.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
