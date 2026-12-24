package com.hiddenvision.ai.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hiddenvision.ai.core.model.AppSettings
import com.hiddenvision.ai.core.model.AppThemeMode
import com.hiddenvision.ai.core.model.CameraQualityPreset
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hiddenvision_settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language_code")
        val CAMERA_QUALITY = stringPreferencesKey("camera_quality")
        val INFERENCE_THROTTLE_MS = longPreferencesKey("inference_throttle_ms")
        val ENABLE_PREPROCESSING = booleanPreferencesKey("enable_preprocessing")
        val KEEP_LOCAL_ONLY = booleanPreferencesKey("keep_local_only")
        val AUTO_SAVE_SCANS = booleanPreferencesKey("auto_save_scans")
        val INCLUDE_RAW_IN_EXPORT = booleanPreferencesKey("include_raw_in_export")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { AppThemeMode.valueOf(it) }.getOrNull()
            } ?: AppThemeMode.DARK,
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            cameraQuality = prefs[Keys.CAMERA_QUALITY]?.let {
                runCatching { CameraQualityPreset.valueOf(it) }.getOrNull()
            } ?: CameraQualityPreset.BALANCED,
            inferenceThrottleMs = prefs[Keys.INFERENCE_THROTTLE_MS] ?: 650L,
            enablePreprocessing = prefs[Keys.ENABLE_PREPROCESSING] ?: true,
            keepLocalOnly = prefs[Keys.KEEP_LOCAL_ONLY] ?: true,
            autoSaveScans = prefs[Keys.AUTO_SAVE_SCANS] ?: true,
            includeRawImagesInExport = prefs[Keys.INCLUDE_RAW_IN_EXPORT] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false
        )
    }

    suspend fun updateTheme(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateLanguage(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun updateCameraQuality(preset: CameraQualityPreset) {
        context.dataStore.edit { it[Keys.CAMERA_QUALITY] = preset.name }
    }

    suspend fun updateInferenceThrottle(ms: Long) {
        context.dataStore.edit { it[Keys.INFERENCE_THROTTLE_MS] = ms.coerceIn(250L, 2000L) }
    }

    suspend fun updatePreprocessing(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ENABLE_PREPROCESSING] = enabled }
    }

    suspend fun updateKeepLocalOnly(localOnly: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_LOCAL_ONLY] = localOnly }
    }

    suspend fun updateAutoSave(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SAVE_SCANS] = enabled }
    }

    suspend fun updateIncludeRawInExport(include: Boolean) {
        context.dataStore.edit { it[Keys.INCLUDE_RAW_IN_EXPORT] = include }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun clearAllPreferences() {
        context.dataStore.edit { it.clear() }
    }
}
