package com.hiddenvision.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hiddenvision.ai.core.model.ReconstructionType
import com.hiddenvision.ai.core.model.Scene3DData
import com.hiddenvision.ai.core.theme.GlassCard
import com.hiddenvision.ai.core.theme.HvColors
import com.hiddenvision.ai.core.theme.InfoBanner
import com.hiddenvision.ai.core.theme.ScreenTopBar
import com.hiddenvision.ai.threed.Interactive3DViewport

@Composable
fun Viewer3DScreen(
    scanId: String,
    sceneData: Scene3DData?,
    onLoadScene: (String) -> Unit,
    onBack: () -> Unit
) {
    var showPoints by remember { mutableStateOf(true) }
    var showObjects by remember { mutableStateOf(true) }
    var showGrid by remember { mutableStateOf(true) }
    var panMode by remember { mutableStateOf(false) }
    var selectedObjectId by remember { mutableStateOf<String?>(null) }
    var resetSignal by remember { mutableIntStateOf(0) }

    LaunchedEffect(scanId) {
        onLoadScene(scanId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScreenTopBar(
            title = "3D Visualization",
            subtitle = sceneData?.type?.label ?: "OpenGL ES 2.0 viewport",
            onBack = onBack,
            trailing = {
                IconButton(onClick = { resetSignal++ }) {
                    Icon(Icons.Default.RestartAlt, contentDescription = "Reset Camera", tint = HvColors.CyanAccent)
                }
            }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, HvColors.CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
        ) {
            Interactive3DViewport(
                sceneData = sceneData,
                showPoints = showPoints,
                showObjects = showObjects,
                showGrid = showGrid,
                selectedObjectId = selectedObjectId,
                panMode = panMode,
                resetSignal = resetSignal,
                modifier = Modifier.fillMaxSize()
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                color = HvColors.NavyDeep.copy(alpha = 0.78f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = if (panMode) "Gesture: Drag to Pan · Pinch to Zoom" else "Gesture: Drag to Rotate · Pinch to Zoom",
                    style = MaterialTheme.typography.labelSmall,
                    color = HvColors.CyanAccent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            if (sceneData == null || sceneData.points.isEmpty()) {
                Surface(
                    modifier = Modifier.align(Alignment.Center),
                    color = HvColors.NavySurface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Capture a scan first to view real visual point data.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HvColors.TextPrimary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = !panMode, onClick = { panMode = false }, label = { Text("Rotate") })
                FilterChip(selected = panMode, onClick = { panMode = true }, label = { Text("Pan") })
                FilterChip(selected = showPoints, onClick = { showPoints = !showPoints }, label = { Text("Points") })
                FilterChip(selected = showObjects, onClick = { showObjects = !showObjects }, label = { Text("Boxes") })
                FilterChip(selected = showGrid, onClick = { showGrid = !showGrid }, label = { Text("Grid") })
            }

            val objects = sceneData?.objects.orEmpty()
            if (objects.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    objects.forEach { obj ->
                        FilterChip(
                            selected = selectedObjectId == obj.id,
                            onClick = { selectedObjectId = if (selectedObjectId == obj.id) null else obj.id },
                            label = { Text(obj.label) }
                        )
                    }
                }
            }

            if (sceneData?.type == ReconstructionType.ESTIMATED_SINGLE_VIEW || sceneData == null) {
                InfoBanner(
                    title = "Estimated Geometry Label",
                    body = sceneData?.note
                        ?: "Single-view photographs cannot reconstruct complete hidden 3D geometry.",
                    accent = HvColors.AmberWarn
                )
            } else {
                GlassCard {
                    Text(sceneData.type.label, fontWeight = FontWeight.Bold, color = HvColors.CyanAccent)
                    Spacer(Modifier.height(2.dp))
                    Text(sceneData.note, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
