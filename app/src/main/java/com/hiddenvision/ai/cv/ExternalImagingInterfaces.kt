package com.hiddenvision.ai.cv

/**
 * Experimental hardware interfaces preserved for future certified, externally
 * manufactured imaging systems (e.g., validated CT or terahertz research hardware).
 *
 * These interfaces are NOT backed by smartphone camera hardware.
 */
enum class ExternalConnectionState {
    DISCONNECTED, CONNECTING, CONNECTED, ERROR
}

data class ExternalDeviceCapabilities(
    val sensorType: String,
    val supportsVolumetricScan: Boolean,
    val calibrationRequired: Boolean,
    val certificationId: String
)

data class ExternalScanPayload(
    val scanId: String,
    val sensorType: String,
    val calibrationId: String,
    val capturedAtMs: Long,
    val dimensions: Triple<Int, Int, Int>,
    val encoding: String,
    val sha256Checksum: String
)

data class ExternalReconstructionResult(
    val scanId: String,
    val coordinateFrame: String,
    val volumeQualityScore: Float,
    val notes: String
)

interface ImagingDevice {
    val connectionState: ExternalConnectionState
    suspend fun discoverCapabilities(): ExternalDeviceCapabilities?
    suspend fun startAcquisition(): Result<ExternalScanPayload>
    suspend fun stopAcquisition()
}
