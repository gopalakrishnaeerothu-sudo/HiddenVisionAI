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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hiddenvision.ai.core.model.ImagingMode
import com.hiddenvision.ai.core.model.ScanRecord
import com.hiddenvision.ai.core.theme.CapabilityBadge
import com.hiddenvision.ai.core.theme.GlassCard
import com.hiddenvision.ai.core.theme.HvColors
import com.hiddenvision.ai.core.theme.InfoBanner
import com.hiddenvision.ai.core.theme.ScreenTopBar

@Composable
fun DiceScannerScreen(
    recentScans: List<ScanRecord>,
    onBack: () -> Unit,
    onOpenCamera: () -> Unit,
    onPickImage: (Uri, ImagingMode) -> Unit,
    onOpenResults: (String) -> Unit
) {
    val latestDiceScan = recentScans.firstOrNull { it.mode == ImagingMode.DICE_SCAN || it.diceResults.isNotEmpty() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPickImage(uri, ImagingMode.DICE_SCAN)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Dice Scanner",
            subtitle = "Visible 6-sided dice & pip detection",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                InfoBanner(
                    title = "Visible Faces Only",
                    body = "Supports light and dark 6-sided dice under clear lighting. Hidden opposite faces are never inferred. Obstructed or ambiguous dice report: \"Unable to determine dice value.\"",
                    accent = HvColors.CyanAccent,
                    icon = Icons.Default.Casino
                )
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenCamera,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HvColors.EmeraldOk)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp), tint = HvColors.NavyDeep)
                        Spacer(Modifier.size(6.dp))
                        Text("Scan Dice Live", color = HvColors.NavyDeep, fontWeight = FontWeight.Bold)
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

            if (latestDiceScan != null) {
                item {
                    GlassCard(borderColor = HvColors.EmeraldOk.copy(alpha = 0.5f)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Latest Dice Scan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            CapabilityBadge(latestDiceScan.capabilityState)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(latestDiceScan.summary, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { onOpenResults(latestDiceScan.id) }) {
                            Text("View Annotated Results")
                        }
                    }
                }

                items(latestDiceScan.diceResults) { die ->
                    val accent = if (die.value != null) HvColors.EmeraldOk else HvColors.AmberWarn
                    GlassCard(borderColor = accent.copy(alpha = 0.6f)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Casino, contentDescription = null, tint = accent, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.size(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = die.value?.let { "Value: $it" } ?: "Unable to determine dice value.",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${if (die.isLightDie) "Light die" else "Dark die"} · ${die.pipPoints.size} pip(s) localized",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "${(die.confidence * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                item {
                    GlassCard {
                        Text("No Dice Scanned Yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Place one or more 6-sided dice on a contrasting surface with even lighting and scan them live or from a photo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
