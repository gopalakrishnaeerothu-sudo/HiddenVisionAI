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
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.hiddenvision.ai.core.model.ClosedBoxObservation
import com.hiddenvision.ai.core.model.ImagingMode
import com.hiddenvision.ai.core.model.ScanRecord
import com.hiddenvision.ai.core.theme.CapabilityBadge
import com.hiddenvision.ai.core.theme.GlassCard
import com.hiddenvision.ai.core.theme.HvColors
import com.hiddenvision.ai.core.theme.InfoBanner
import com.hiddenvision.ai.core.theme.ScreenTopBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClosedBoxResearchScreen(
    recentScans: List<ScanRecord>,
    onBack: () -> Unit,
    onPickExteriorPhoto: (Uri, ClosedBoxObservation) -> Unit,
    onOpenResults: (String) -> Unit
) {
    val materials = listOf("Cardboard", "Wood", "Opaque Plastic", "Metal")
    var material by remember { mutableStateOf("Cardboard") }
    var thickness by remember { mutableStateOf("3.0") }
    var lighting by remember { mutableStateOf("Indoor LED") }
    var distance by remember { mutableStateOf("25") }
    var contentsKnown by remember { mutableStateOf(false) }
    var knownContentsNote by remember { mutableStateOf("") }
    var observerNotes by remember { mutableStateOf("") }

    val boxLogs = recentScans.filter { it.mode == ImagingMode.CLOSED_BOX_RESEARCH }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            onPickExteriorPhoto(
                uri,
                ClosedBoxObservation(
                    material = material,
                    thicknessMm = thickness.toFloatOrNull() ?: 0f,
                    lightingCondition = lighting,
                    cameraDistanceCm = distance.toFloatOrNull() ?: 0f,
                    contentsIndependentlyKnown = contentsKnown,
                    knownContentsNote = knownContentsNote,
                    observerNotes = observerNotes
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Closed-Box Research",
            subtitle = "Experimental observation logger (not X-ray)",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                InfoBanner(
                    title = "UNSUPPORTED_SCANNING_METHOD",
                    body = "An ordinary smartphone camera cannot image objects through an opaque closed box. This mode records exterior container metadata for future certified CT / terahertz research only.",
                    accent = HvColors.RoseAlert,
                    icon = Icons.Default.ErrorOutline
                )
            }

            item {
                GlassCard(borderColor = HvColors.RoseAlert.copy(alpha = 0.45f)) {
                    Text("Exterior Observation Parameters", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Text("Container Material", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        materials.take(2).forEach { m ->
                            FilterChip(selected = material == m, onClick = { material = m }, label = { Text(m) })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        materials.drop(2).forEach { m ->
                            FilterChip(selected = material == m, onClick = { material = m }, label = { Text(m) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = thickness,
                            onValueChange = { thickness = it },
                            label = { Text("Thickness (mm)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = distance,
                            onValueChange = { distance = it },
                            label = { Text("Distance (cm)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = lighting,
                        onValueChange = { lighting = it },
                        label = { Text("Lighting condition") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Internal contents independently known?", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = contentsKnown, onCheckedChange = { contentsKnown = it })
                    }
                    if (contentsKnown) {
                        OutlinedTextField(
                            value = knownContentsNote,
                            onValueChange = { knownContentsNote = it },
                            label = { Text("Ground-truth note (not inferred)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    OutlinedTextField(
                        value = observerNotes,
                        onValueChange = { observerNotes = it },
                        label = { Text("Research observations") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { picker.launch("image/*") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HvColors.ElectricBlue)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                        Spacer(Modifier.size(8.dp))
                        Text("Attach Exterior Photo & Log Observation", color = Color.White)
                    }
                }
            }

            item {
                Text(
                    "Saved Observations (${boxLogs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (boxLogs.isEmpty()) {
                item {
                    GlassCard {
                        Text(
                            "No closed-box observations recorded yet. Future external CT / THz adapters are isolated behind ImagingDevice interfaces.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val df = SimpleDateFormat("MMM dd, HH:mm", Locale.US)
                items(boxLogs) { log ->
                    val obs = log.closedBoxObservation
                    GlassCard(onClick = { onOpenResults(log.id) }) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Inventory2, contentDescription = null, tint = HvColors.RoseAlert)
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    "${obs?.material ?: "Container"} · ${obs?.thicknessMm ?: 0f} mm",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(df.format(Date(log.timestampMs)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(6.dp))
                        CapabilityBadge(log.capabilityState)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Lighting: ${obs?.lightingCondition.orEmpty()} · Distance: ${obs?.cameraDistanceCm ?: 0f} cm · Known ground truth: ${if (obs?.contentsIndependentlyKnown == true) "Yes" else "No"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(onClick = { onOpenResults(log.id) }) { Text("View Log Entry") }
                    }
                }
            }
        }
    }
}
