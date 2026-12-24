package com.hiddenvision.ai.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hiddenvision.ai.core.model.DetectedObject
import com.hiddenvision.ai.core.model.ImagingMode
import com.hiddenvision.ai.core.model.ScanRecord
import com.hiddenvision.ai.core.theme.CapabilityBadge
import com.hiddenvision.ai.core.theme.GlassCard
import com.hiddenvision.ai.core.theme.HvColors
import com.hiddenvision.ai.core.theme.ScreenTopBar

@Composable
fun ObjectScannerScreen(
    recentScans: List<ScanRecord>,
    onBack: () -> Unit,
    onOpenCamera: () -> Unit,
    onPickImage: (Uri, ImagingMode) -> Unit,
    onOpenResults: (String) -> Unit
) {
    val latestObjectScan = recentScans.firstOrNull { it.objects.isNotEmpty() || it.mode == ImagingMode.OBJECT_SCAN }
    var selectedObject by remember(latestObjectScan) { mutableStateOf<DetectedObject?>(latestObjectScan?.objects?.firstOrNull()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPickImage(uri, ImagingMode.OBJECT_SCAN)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "AI Object Scanner",
            subtitle = "Replaceable on-device detection pipeline",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenCamera,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HvColors.ElectricBlue)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                        Spacer(Modifier.size(6.dp))
                        Text("Scan Live", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = { picker.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("From Gallery")
                    }
                }
            }

            if (latestObjectScan != null) {
                item {
                    GlassCard(borderColor = HvColors.ElectricBlue.copy(alpha = 0.5f)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Latest Object Scan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            CapabilityBadge(latestObjectScan.capabilityState)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(latestObjectScan.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { onOpenResults(latestObjectScan.id) }) {
                            Text("Open Full Results")
                        }
                    }
                }

                if (selectedObject != null) {
                    val obj = selectedObject!!
                    item {
                        GlassCard(borderColor = HvColors.CyanAccent.copy(alpha = 0.7f)) {
                            Text("SELECTED OBJECT DETAILS", style = MaterialTheme.typography.labelSmall, color = HvColors.CyanAccent)
                            Spacer(Modifier.height(6.dp))
                            Text(obj.label, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text("Confidence: ${(obj.confidence * 100).toInt()}% · Source: ${obj.source}")
                            Text("Position: ${obj.positionDescription}")
                            Text(
                                "Bounds: (${"%.2f".format(obj.box.left)}, ${"%.2f".format(obj.box.top)}) → (${"%.2f".format(obj.box.right)}, ${"%.2f".format(obj.box.bottom)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Dimensions: ${
                                    if (obj.estimatedWidthMm != null && obj.estimatedHeightMm != null)
                                        "${obj.estimatedWidthMm} x ${obj.estimatedHeightMm} mm"
                                    else "Uncalibrated (requires reference scale)"
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(latestObjectScan.objects) { obj ->
                    GlassCard(
                        modifier = Modifier.clickable { selectedObject = obj },
                        borderColor = if (selectedObject?.id == obj.id) HvColors.CyanAccent else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CenterFocusStrong, contentDescription = null, tint = HvColors.ElectricBlue)
                            Spacer(Modifier.size(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(obj.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${obj.positionDescription} · ${if (obj.isUncertain) "Low certainty" else "Confirmed visible"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (obj.isUncertain) HvColors.AmberWarn else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "${(obj.confidence * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = HvColors.CyanAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                item {
                    GlassCard {
                        Text("No Object Scans Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Capture a visible object with the camera or import a photo to inspect bounding boxes, confidence scores, and positions.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
