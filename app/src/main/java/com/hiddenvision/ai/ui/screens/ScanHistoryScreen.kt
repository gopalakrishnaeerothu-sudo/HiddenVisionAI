package com.hiddenvision.ai.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.hiddenvision.ai.core.model.ImagingMode
import com.hiddenvision.ai.core.model.ScanRecord
import com.hiddenvision.ai.core.theme.CapabilityBadge
import com.hiddenvision.ai.core.theme.GlassCard
import com.hiddenvision.ai.core.theme.HvColors
import com.hiddenvision.ai.core.theme.ScreenTopBar
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ScanHistoryScreen(
    scans: List<ScanRecord>,
    onBack: () -> Unit,
    onOpenScan: (String) -> Unit,
    onDeleteScan: (String) -> Unit,
    onExportAll: suspend (List<ScanRecord>) -> File
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf<ImagingMode?>(null) }
    var sortByQuality by remember { mutableStateOf(false) }

    val filtered = remember(scans, query, selectedMode, sortByQuality) {
        scans.filter { rec ->
            val modeOk = selectedMode == null || rec.mode == selectedMode
            val queryOk = query.isBlank() ||
                rec.title.contains(query, ignoreCase = true) ||
                rec.summary.contains(query, ignoreCase = true) ||
                rec.capabilityState.name.contains(query, ignoreCase = true)
            modeOk && queryOk
        }.let { list ->
            if (sortByQuality) list.sortedByDescending { it.quality.overallScore }
            else list.sortedByDescending { it.timestampMs }
        }
    }

    val df = remember { SimpleDateFormat("MMM dd, yyyy · HH:mm", Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Scan History",
            subtitle = "${filtered.size} of ${scans.size} record(s)",
            onBack = onBack,
            trailing = {
                if (scans.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                val file = onExportAll(filtered)
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    file
                                )
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(share, "Export History"))
                            }
                        }
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Export all", tint = HvColors.CyanAccent)
                    }
                }
            }
        )

        Column(Modifier.padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search title, summary, or status...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = selectedMode == null, onClick = { selectedMode = null }, label = { Text("All") })
                ImagingMode.entries.forEach { m ->
                    FilterChip(
                        selected = selectedMode == m,
                        onClick = { selectedMode = if (selectedMode == m) null else m },
                        label = { Text(m.title) }
                    )
                }
                FilterChip(
                    selected = sortByQuality,
                    onClick = { sortByQuality = !sortByQuality },
                    label = { Text(if (sortByQuality) "Sort: Quality" else "Sort: Newest") }
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    GlassCard {
                        Text("No matching scans found", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Run a camera scan, dice scan, or closed-box research entry to populate local Room history.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { rec ->
                    GlassCard(onClick = { onOpenScan(rec.id) }) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(rec.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${rec.mode.title} · ${df.format(Date(rec.timestampMs))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeleteScan(rec.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = HvColors.RoseAlert)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        CapabilityBadge(rec.capabilityState)
                        Spacer(Modifier.height(6.dp))
                        Text(rec.summary, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Quality ${(rec.quality.overallScore * 100).toInt()}% · Obj ${rec.objects.size} · Dice ${rec.diceResults.count { it.value != null }} · ${rec.processingTimeMs}ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = HvColors.CyanAccent
                        )
                    }
                }
            }
        }
    }
}
