package com.hiddenvision.ai.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hiddenvision.ai.core.model.AppSettings
import com.hiddenvision.ai.core.model.AppThemeMode
import com.hiddenvision.ai.core.model.CameraQualityPreset
import com.hiddenvision.ai.core.model.ClosedBoxObservation
import com.hiddenvision.ai.core.model.DashboardMetrics
import com.hiddenvision.ai.core.model.DeviceDiagnosticsInfo
import com.hiddenvision.ai.core.model.ImagingMode
import com.hiddenvision.ai.core.model.ScanRecord
import com.hiddenvision.ai.core.model.Scene3DData
import com.hiddenvision.ai.cv.BitmapFrameAdapter
import com.hiddenvision.ai.cv.MultiViewReconstructionEngine
import com.hiddenvision.ai.cv.ScanResultProcessor
import com.hiddenvision.ai.data.local.SettingsDataStore
import com.hiddenvision.ai.data.repository.DeviceDiagnosticsProvider
import com.hiddenvision.ai.data.repository.ScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class ProcessingUiState(
    val isProcessing: Boolean = false,
    val lastCompletedScan: ScanRecord? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class AppViewModel @Inject constructor(
    private val scanRepository: ScanRepository,
    private val settingsDataStore: SettingsDataStore,
    private val diagnosticsProvider: DeviceDiagnosticsProvider
) : ViewModel() {

    private val scanProcessor = ScanResultProcessor()
    private val reconstructionEngine = MultiViewReconstructionEngine()

    val settings: StateFlow<AppSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val dashboardMetrics: StateFlow<DashboardMetrics> = scanRepository.observeDashboardMetrics()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    val allScans: StateFlow<List<ScanRecord>> = scanRepository.observeAllScans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _processingState = MutableStateFlow(ProcessingUiState())
    val processingState: StateFlow<ProcessingUiState> = _processingState.asStateFlow()

    private val _diagnostics = MutableStateFlow<DeviceDiagnosticsInfo?>(null)
    val diagnostics: StateFlow<DeviceDiagnosticsInfo?> = _diagnostics.asStateFlow()

    private val _storageUsedBytes = MutableStateFlow(0L)
    val storageUsedBytes: StateFlow<Long> = _storageUsedBytes.asStateFlow()

    private val _activeScene3D = MutableStateFlow<Scene3DData?>(null)
    val activeScene3D: StateFlow<Scene3DData?> = _activeScene3D.asStateFlow()

    init {
        refreshDiagnostics()
        refreshStorageUsage()
    }

    fun refreshDiagnostics() {
        viewModelScope.launch(Dispatchers.IO) {
            _diagnostics.value = diagnosticsProvider.collect()
        }
    }

    fun refreshStorageUsage() {
        viewModelScope.launch(Dispatchers.IO) {
            _storageUsedBytes.value = scanRepository.getStorageUsedBytes()
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch { settingsDataStore.setOnboardingCompleted(true) }
    }

    fun updateTheme(mode: AppThemeMode) {
        viewModelScope.launch { settingsDataStore.updateTheme(mode) }
    }

    fun updateLanguage(code: String) {
        viewModelScope.launch { settingsDataStore.updateLanguage(code) }
    }

    fun updateCameraQuality(preset: CameraQualityPreset) {
        viewModelScope.launch { settingsDataStore.updateCameraQuality(preset) }
    }

    fun updateInferenceThrottle(ms: Long) {
        viewModelScope.launch { settingsDataStore.updateInferenceThrottle(ms) }
    }

    fun updatePreprocessing(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.updatePreprocessing(enabled) }
    }

    fun updateKeepLocalOnly(localOnly: Boolean) {
        viewModelScope.launch { settingsDataStore.updateKeepLocalOnly(localOnly) }
    }

    fun updateAutoSave(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.updateAutoSave(enabled) }
    }

    fun updateIncludeRawInExport(include: Boolean) {
        viewModelScope.launch { settingsDataStore.updateIncludeRawInExport(include) }
    }

    fun clearLastCompletedScan() {
        _processingState.value = _processingState.value.copy(lastCompletedScan = null, errorMessage = null)
    }

    fun processBitmapScan(
        bitmap: Bitmap,
        mode: ImagingMode,
        title: String? = null,
        closedBoxObservation: ClosedBoxObservation? = null,
        onComplete: (ScanRecord) -> Unit = {}
    ) {
        viewModelScope.launch {
            _processingState.value = ProcessingUiState(isProcessing = true)
            runCatching {
                withContext(Dispatchers.Default) {
                    val maxDim = settings.value.cameraQuality.targetMaxDimension
                    val frame = BitmapFrameAdapter.fromBitmap(bitmap, maxDimension = maxDim)
                    val processed = scanProcessor.processScan(
                        mode = mode,
                        frame = frame,
                        bitmapHint = bitmap,
                        title = title,
                        closedBoxObservation = closedBoxObservation
                    )
                    val saved = scanRepository.saveScanWithImage(processed, bitmap)
                    val scene = reconstructionEngine.buildScene(
                        frames = listOf(frame),
                        objects = saved.objects,
                        diceResults = saved.diceResults
                    )
                    _activeScene3D.value = scene
                    saved
                }
            }.onSuccess { saved ->
                _processingState.value = ProcessingUiState(isProcessing = false, lastCompletedScan = saved)
                refreshStorageUsage()
                onComplete(saved)
            }.onFailure { err ->
                _processingState.value = ProcessingUiState(
                    isProcessing = false,
                    errorMessage = err.message ?: "Scan processing failed."
                )
            }
        }
    }

    fun processUriScan(
        context: Context,
        uri: Uri,
        mode: ImagingMode,
        title: String? = null,
        closedBoxObservation: ClosedBoxObservation? = null,
        onComplete: (ScanRecord) -> Unit = {}
    ) {
        viewModelScope.launch {
            _processingState.value = ProcessingUiState(isProcessing = true)
            val bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }.getOrNull()
            }
            if (bitmap == null) {
                _processingState.value = ProcessingUiState(
                    isProcessing = false,
                    errorMessage = "Could not decode the selected image."
                )
                return@launch
            }
            processBitmapScan(bitmap, mode, title, closedBoxObservation, onComplete)
        }
    }

    fun loadSceneForScan(scanId: String) {
        viewModelScope.launch(Dispatchers.Default) {
            val scan = scanRepository.getScanById(scanId)
                ?: allScans.value.firstOrNull { it.has3DData }
                ?: return@launch
            val frames = scan.images.mapNotNull { info ->
                runCatching {
                    val file = File(info.filePath)
                    if (file.exists()) {
                        BitmapFactory.decodeFile(file.absolutePath)?.let { bmp ->
                            BitmapFrameAdapter.fromBitmap(bmp, maxDimension = 160).also { bmp.recycle() }
                        }
                    } else null
                }.getOrNull()
            }
            _activeScene3D.value = reconstructionEngine.buildScene(
                frames = frames,
                objects = scan.objects,
                diceResults = scan.diceResults
            )
        }
    }

    fun deleteScan(scanId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            scanRepository.deleteScan(scanId)
            refreshStorageUsage()
        }
    }

    fun deleteAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            scanRepository.deleteAllData()
            _activeScene3D.value = null
            refreshStorageUsage()
        }
    }

    suspend fun exportScanReport(record: ScanRecord): File =
        scanRepository.exportScanReportFile(record)

    suspend fun exportAllHistory(records: List<ScanRecord>): File =
        scanRepository.exportAllHistoryFile(records)

    fun formatReportText(record: ScanRecord): String =
        scanRepository.formatScanReportText(record)
}
