package com.hiddenvision.ai.threed

import android.opengl.GLSurfaceView
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.viewinterop.AndroidView
import com.hiddenvision.ai.core.model.Scene3DData

@Composable
fun Interactive3DViewport(
    sceneData: Scene3DData?,
    showPoints: Boolean,
    showObjects: Boolean,
    showGrid: Boolean,
    selectedObjectId: String?,
    panMode: Boolean,
    resetSignal: Int,
    modifier: Modifier = Modifier
) {
    val renderer = remember { Scene3DRenderer() }

    LaunchedEffect(sceneData) { renderer.updateScene(sceneData) }
    LaunchedEffect(showPoints) { renderer.showPoints = showPoints }
    LaunchedEffect(showObjects) { renderer.showObjects = showObjects }
    LaunchedEffect(showGrid) { renderer.showGrid = showGrid }
    LaunchedEffect(selectedObjectId) { renderer.selectedObjectId = selectedObjectId }
    LaunchedEffect(resetSignal) { if (resetSignal > 0) renderer.resetCamera() }

    val surfaceViewRef = remember { mutableStateOf<GLSurfaceView?>(null) }

    AndroidView(
        modifier = modifier.pointerInput(panMode) {
            detectTransformGestures { _, pan, zoom, _ ->
                if (zoom != 1f) {
                    renderer.zoomDistance = (renderer.zoomDistance / zoom).coerceIn(1.4f, 10f)
                }
                if (panMode) {
                    renderer.panX = (renderer.panX - pan.x * 0.004f).coerceIn(-2.5f, 2.5f)
                    renderer.panY = (renderer.panY + pan.y * 0.004f).coerceIn(-2.5f, 2.5f)
                } else {
                    renderer.yawDeg += pan.x * 0.35f
                    renderer.pitchDeg = (renderer.pitchDeg + pan.y * 0.30f).coerceIn(-75f, 75f)
                }
                surfaceViewRef.value?.requestRender()
            }
        },
        factory = { context ->
            GLSurfaceView(context).apply {
                setEGLContextClientVersion(2)
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                preserveEGLContextOnPause = true
                surfaceViewRef.value = this
            }
        },
        update = { view ->
            surfaceViewRef.value = view
        }
    )

    DisposableEffect(Unit) {
        onDispose {
            surfaceViewRef.value?.onPause()
        }
    }
}
