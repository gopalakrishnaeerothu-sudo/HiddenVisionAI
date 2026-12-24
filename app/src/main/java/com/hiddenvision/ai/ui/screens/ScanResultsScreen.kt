package com.hiddenvision.ai.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.hiddenvision.ai.core.model.ImagingMode
import com.hiddenvision.ai.core.model.ScanRecord
import com.hiddenvision.ai.core.theme.CapabilityBadge
import com.hiddenvision.ai.core.theme.GlassCard
import com.hiddenvision.ai.core.theme.HvColors
import com.hiddenvision.ai.core.theme.InfoBanner
import com.hiddenvision.ai.core.theme.MetricPill
import com.hiddenvision.ai.core.theme.ScreenTopBar
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ScanResultsScreen(
    scan: ScanRecord?,
    onBack: () -> Unit,
    onRescan: (ImagingMode) -> Unit,
    onOpen3D: (String) -> Unit,
    onExportReport: suspend (ScanRecord) -> File,
    onFormatReportText: (ScanRecord) -> String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "Scan Results",
            subtitle = scan?.title ?: "Record not found",
            onBack = onBack
        )

        if (scan == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Scan record was not found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return
        }

        val bitmap = remember(scan.images) {
            scan.images.firstOrNull()?.filePath?.let { path ->
                val f = File(path)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
            }
        }
        val df = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US) }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CapabilityBadge(scan.capabilityState)
                Spacer(Modifier.height(6.dp))
                Text(scan.summary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${scan.mode.title} · ${df.format(Date(scan.timestampMs))} · ${scan.processingTimeMs} ms",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (bitmap != null) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(
                                (bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1).toFloat())
                                    .coerceIn(0.65f, 1.8f)
                            )
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Captured scan image",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.FillBounds
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            scan.objects.forEach { obj ->
                                drawRect(
                                    color = HvColors.ElectricBlue,
                                    topLeft = Offset(obj.box.left * size.width, obj.box.top * size.height),
                                    size = Size(obj.box.width * size.width, obj.box.height * size.height),
                                    style = Stroke(width = 4f)
                                )
                            }
                            scan.diceResults.forEach { die ->
                                val c = if (die.value != null) HvColors.EmeraldOk else HvColors.AmberWarn
                                drawRect(
                                    color = c,
                                    topLeft = Offset(die.box.left * size.width, die.box.top * size.height),
                                    size = Size(die.box.width * size.width, die.box.height * size.height),
                                    style = Stroke(width = 5f)
                                )
                                die.pipPoints.forEach { p ->
                                    drawCircle(
                                        color = HvColors.CyanAccent,
                                        radius = 6f,
                                        center = Offset(p.x * size.width, p.y * size.height)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MetricPill("Quality", "${(scan.quality.overallScore * 100).toInt()}%", HvColors.CyanAccent, Modifier.weight(1f))
                    MetricPill("Sharpness", "${(scan.quality.sharpnessScore * 100).toInt()}%", HvColors.ElectricBlue, Modifier.weight(1f))
                    MetricPill("3D Model", if (scan.has3DData) "Est." else "None", HvColors.EmeraldOk, Modifier.weight(1f))
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onRescan(scan.mode) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HvColors.ElectricBlue)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(Modifier.size(4.dp))
                        Text("Rescan", color = Color.White)
                    }
                    if (scan.has3DData) {
                        OutlinedButton(
                            onClick = { onOpen3D(scan.id) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("3D View")
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val file = onExportReport(scan)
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
                                context.startActivity(Intent.createChooser(share, "Export Scan Report"))
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Export")
                    }
                    OutlinedButton(
                        onClick = {
                            val text = onFormatReportText(scan)
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            context.startActivity(Intent.createChooser(share, "Share Scan Results"))
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Share")
                    }
                }
            }

            if (scan.diceResults.isNotEmpty()) {
                item { Text("Dice Results (${scan.diceResults.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                items(scan.diceResults) { die ->
                    val accent = if (die.value != null) HvColors.EmeraldOk else HvColors.AmberWarn
                    GlassCard(borderColor = accent.copy(alpha = 0.55f)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Casino, contentDescription = null, tint = accent)
                            Spacer(Modifier.size(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(die.value?.let { "Die Value: $it" } ?: "Unable to determine dice value.", fontWeight = FontWeight.Bold, color = accent)
                                Text(die.statusMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${(die.confidence * 100).toInt()}%", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (scan.objects.isNotEmpty()) {
                item { Text("Detected Objects (${scan.objects.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                items(scan.objects) { obj ->
                    GlassCard {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(obj.label, fontWeight = FontWeight.Bold)
                                Text("${obj.positionDescription} · ${obj.source}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${(obj.confidence * 100).toInt()}%", color = HvColors.CyanAccent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (scan.warnings.isNotEmpty()) {
                item {
                    InfoBanner(
                        title = "Warnings & Limitations",
                        body = scan.warnings.joinToString("\n• ", prefix = "• "),
                        accent = HvColors.AmberWarn
                    )
                }
            }
        }
    }
}
