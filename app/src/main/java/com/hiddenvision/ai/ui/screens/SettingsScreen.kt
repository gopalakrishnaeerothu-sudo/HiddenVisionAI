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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.hiddenvision.ai.BuildConfig
import com.hiddenvision.ai.core.model.AppSettings
import com.hiddenvision.ai.core.model.AppThemeMode
import com.hiddenvision.ai.core.model.CameraQualityPreset
import com.hiddenvision.ai.core.theme.GlassCard
import com.hiddenvision.ai.core.theme.HvColors
import com.hiddenvision.ai.core.theme.ScreenTopBar

@Composable
fun SettingsScreen(
    settings: AppSettings,
    storageUsedBytes: Long,
    onBack: () -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onLanguageChange: (String) -> Unit,
    onCameraQualityChange: (CameraQualityPreset) -> Unit,
    onThrottleChange: (Long) -> Unit,
    onPreprocessingToggle: (Boolean) -> Unit,
    onLocalOnlyToggle: (Boolean) -> Unit,
    onAutoSaveToggle: (Boolean) -> Unit,
    onIncludeRawToggle: (Boolean) -> Unit,
    onDeleteAllData: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }
    val storageMb = storageUsedBytes / (1024f * 1024f)

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete all local data?") },
            text = { Text("This permanently deletes all saved scans, detected objects, dice results, and locally stored images.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDeleteAllData()
                    }
                ) { Text("Delete Everything", color = HvColors.RoseAlert) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Settings",
            subtitle = "Preferences, privacy & storage",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard {
                    Text("APPEARANCE & LANGUAGE", style = MaterialTheme.typography.labelSmall, color = HvColors.CyanAccent)
                    Spacer(Modifier.height(8.dp))
                    Text("Theme", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Language", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("en" to "English", "hi" to "Hindi", "te" to "Telugu").forEach { (code, name) ->
                            FilterChip(
                                selected = settings.languageCode == code,
                                onClick = { onLanguageChange(code) },
                                label = { Text(name) }
                            )
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Text("CAMERA & PROCESSING", style = MaterialTheme.typography.labelSmall, color = HvColors.CyanAccent)
                    Spacer(Modifier.height(8.dp))
                    Text("Image Quality Preset", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CameraQualityPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = settings.cameraQuality == preset,
                                onClick = { onCameraQualityChange(preset) },
                                label = { Text(preset.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Live Frame Interval: ${settings.inferenceThrottleMs} ms",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Slider(
                        value = settings.inferenceThrottleMs.toFloat(),
                        onValueChange = { onThrottleChange(it.toLong()) },
                        valueRange = 250f..2000f
                    )
                    SettingSwitchRow("Enable preprocessing pipeline", settings.enablePreprocessing, onPreprocessingToggle)
                    SettingSwitchRow("Auto-save scans to Room DB", settings.autoSaveScans, onAutoSaveToggle)
                }
            }

            item {
                GlassCard {
                    Text("PRIVACY & EXPORT", style = MaterialTheme.typography.labelSmall, color = HvColors.CyanAccent)
                    Spacer(Modifier.height(8.dp))
                    SettingSwitchRow("Keep all images local only", settings.keepLocalOnly, onLocalOnlyToggle)
                    SettingSwitchRow("Include raw image references in export", settings.includeRawImagesInExport, onIncludeRawToggle)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Local scan storage used: ${"%.2f".format(storageMb)} MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HvColors.RoseAlert)
                    ) {
                        Text("Delete All Local Scan Data", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                GlassCard {
                    Text("ABOUT HIDDENVISION AI", style = MaterialTheme.typography.labelSmall, color = HvColors.CyanAccent)
                    Spacer(Modifier.height(8.dp))
                    Text("Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Offline-first Android computer-vision scanner. Core detection, dice recognition, and 3D projection operate strictly on visible camera data. Experimental closed-box logging never fabricates hidden objects.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
