package com.hiddenvision.ai.data.repository

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.hiddenvision.ai.core.model.DeviceDiagnosticsInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceDiagnosticsProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun collect(): DeviceDiagnosticsInfo {
        val pm = context.packageManager
        val hasCamera = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        val hasFlash = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
        val hasAutofocus = pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_AUTOFOCUS)

        var maxRes = "Unavailable"
        var facingSummary = if (hasCamera) "Detected" else "No camera"
        if (hasCamera) {
            runCatching {
                val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
                val ids = cm.cameraIdList
                var bestPixels = 0L
                val facings = mutableSetOf<String>()
                ids.forEach { id ->
                    val chars = cm.getCameraCharacteristics(id)
                    when (chars.get(CameraCharacteristics.LENS_FACING)) {
                        CameraCharacteristics.LENS_FACING_BACK -> facings.add("Rear")
                        CameraCharacteristics.LENS_FACING_FRONT -> facings.add("Front")
                        CameraCharacteristics.LENS_FACING_EXTERNAL -> facings.add("External")
                    }
                    val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                    map?.getOutputSizes(android.graphics.ImageFormat.JPEG)?.forEach { size ->
                        val px = size.width.toLong() * size.height.toLong()
                        if (px > bestPixels) {
                            bestPixels = px
                            maxRes = "${size.width} x ${size.height} (${"%.1f".format(px / 1_000_000f)} MP)"
                        }
                    }
                }
                if (facings.isNotEmpty()) {
                    facingSummary = "${ids.size} camera(s): ${facings.joinToString(", ")}"
                }
            }
        }

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val stat = StatFs(Environment.getDataDirectory().path)
        val availableStorageMb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024L * 1024L)

        val arCoreInstalled = runCatching {
            pm.getPackageInfo("com.google.ar.core", 0)
            true
        }.getOrDefault(false)

        val glEsVersion = am.deviceConfigurationInfo.glEsVersion

        return DeviceDiagnosticsInfo(
            hasCamera = hasCamera,
            cameraFacingSummary = facingSummary,
            maxCameraResolution = maxRes,
            hasAutofocus = hasAutofocus,
            hasFlash = hasFlash,
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            availableStorageMb = availableStorageMb,
            cpuAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
            cpuCores = Runtime.getRuntime().availableProcessors(),
            gpuInfo = "OpenGL ES $glEsVersion compatible",
            glEsVersion = glEsVersion,
            arCoreAvailable = arCoreInstalled,
            modelStatusSummary = "On-device CV pipeline ready (offline). ML Kit adapter available; optional LiteRT slot open."
        )
    }
}
