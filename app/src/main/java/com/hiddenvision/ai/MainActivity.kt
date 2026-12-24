package com.hiddenvision.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hiddenvision.ai.core.model.ImagingMode
import com.hiddenvision.ai.core.theme.HiddenVisionTheme
import com.hiddenvision.ai.ui.navigation.Screen
import com.hiddenvision.ai.ui.screens.AppViewModel
import com.hiddenvision.ai.ui.screens.ClosedBoxResearchScreen
import com.hiddenvision.ai.ui.screens.DeviceDiagnosticsScreen
import com.hiddenvision.ai.ui.screens.DiceScannerScreen
import com.hiddenvision.ai.ui.screens.HomeDashboardScreen
import com.hiddenvision.ai.ui.screens.LiveCameraScreen
import com.hiddenvision.ai.ui.screens.ObjectScannerScreen
import com.hiddenvision.ai.ui.screens.OnboardingScreen
import com.hiddenvision.ai.ui.screens.ScanHistoryScreen
import com.hiddenvision.ai.ui.screens.ScanResultsScreen
import com.hiddenvision.ai.ui.screens.SettingsScreen
import com.hiddenvision.ai.ui.screens.SplashScreen
import com.hiddenvision.ai.ui.screens.TransparentAnalysisScreen
import com.hiddenvision.ai.ui.screens.Viewer3DScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: AppViewModel = hiltViewModel()
            val settings by viewModel.settings.collectAsState()
            HiddenVisionTheme(themeMode = settings.themeMode) {
                HiddenVisionNavHost(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun HiddenVisionNavHost(viewModel: AppViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val settings by viewModel.settings.collectAsState()
    val metrics by viewModel.dashboardMetrics.collectAsState()
    val allScans by viewModel.allScans.collectAsState()
    val processingState by viewModel.processingState.collectAsState()
    val diagnostics by viewModel.diagnostics.collectAsState()
    val storageUsed by viewModel.storageUsedBytes.collectAsState()
    val scene3D by viewModel.activeScene3D.collectAsState()

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onboardingCompleted = settings.onboardingCompleted,
                onNavigateNext = { done ->
                    val dest = if (done) Screen.Home.route else Screen.Onboarding.route
                    navController.navigate(dest) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onFinished = {
                    viewModel.completeOnboarding()
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeDashboardScreen(
                metrics = metrics,
                onStartNewScan = { navController.navigate(Screen.Camera.createRoute(ImagingMode.LIVE_CAMERA.name)) },
                onOpenLiveCamera = { navController.navigate(Screen.Camera.createRoute(ImagingMode.LIVE_CAMERA.name)) },
                onOpenDiceScanner = { navController.navigate(Screen.DiceScanner.route) },
                onOpenObjectScanner = { navController.navigate(Screen.ObjectScanner.route) },
                onOpenTransparentAnalysis = { navController.navigate(Screen.TransparentAnalysis.route) },
                onOpenClosedBoxResearch = { navController.navigate(Screen.ClosedBoxResearch.route) },
                onOpen3DViewer = { navController.navigate(Screen.Viewer3D.createRoute()) },
                onOpenHistory = { navController.navigate(Screen.History.route) },
                onOpenDiagnostics = {
                    viewModel.refreshDiagnostics()
                    navController.navigate(Screen.Diagnostics.route)
                },
                onOpenSettings = {
                    viewModel.refreshStorageUsage()
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        composable(
            route = Screen.Camera.route,
            arguments = listOf(navArgument("mode") { type = NavType.StringType; defaultValue = ImagingMode.LIVE_CAMERA.name })
        ) { entry ->
            val modeName = entry.arguments?.getString("mode") ?: ImagingMode.LIVE_CAMERA.name
            val mode = runCatching { ImagingMode.valueOf(modeName) }.getOrDefault(ImagingMode.LIVE_CAMERA)
            LiveCameraScreen(
                mode = mode,
                throttleMs = settings.inferenceThrottleMs,
                isProcessing = processingState.isProcessing,
                onBack = { navController.popBackStack() },
                onCapturedBitmap = { bitmap, m ->
                    viewModel.processBitmapScan(bitmap, m) { saved ->
                        navController.navigate(Screen.ScanResults.createRoute(saved.id))
                    }
                },
                onPickedUri = { uri, m ->
                    viewModel.processUriScan(context, uri, m) { saved ->
                        navController.navigate(Screen.ScanResults.createRoute(saved.id))
                    }
                },
                onScanComplete = { saved ->
                    navController.navigate(Screen.ScanResults.createRoute(saved.id))
                }
            )
        }

        composable(Screen.ObjectScanner.route) {
            ObjectScannerScreen(
                recentScans = allScans,
                onBack = { navController.popBackStack() },
                onOpenCamera = { navController.navigate(Screen.Camera.createRoute(ImagingMode.OBJECT_SCAN.name)) },
                onPickImage = { uri, mode ->
                    viewModel.processUriScan(context, uri, mode) { saved ->
                        navController.navigate(Screen.ScanResults.createRoute(saved.id))
                    }
                },
                onOpenResults = { id -> navController.navigate(Screen.ScanResults.createRoute(id)) }
            )
        }

        composable(Screen.DiceScanner.route) {
            DiceScannerScreen(
                recentScans = allScans,
                onBack = { navController.popBackStack() },
                onOpenCamera = { navController.navigate(Screen.Camera.createRoute(ImagingMode.DICE_SCAN.name)) },
                onPickImage = { uri, mode ->
                    viewModel.processUriScan(context, uri, mode) { saved ->
                        navController.navigate(Screen.ScanResults.createRoute(saved.id))
                    }
                },
                onOpenResults = { id -> navController.navigate(Screen.ScanResults.createRoute(id)) }
            )
        }

        composable(Screen.TransparentAnalysis.route) {
            TransparentAnalysisScreen(
                recentScans = allScans,
                onBack = { navController.popBackStack() },
                onOpenCamera = { navController.navigate(Screen.Camera.createRoute(ImagingMode.TRANSPARENT_ANALYSIS.name)) },
                onPickImage = { uri, mode ->
                    viewModel.processUriScan(context, uri, mode) { saved ->
                        navController.navigate(Screen.ScanResults.createRoute(saved.id))
                    }
                },
                onOpenResults = { id -> navController.navigate(Screen.ScanResults.createRoute(id)) }
            )
        }

        composable(Screen.ClosedBoxResearch.route) {
            ClosedBoxResearchScreen(
                recentScans = allScans,
                onBack = { navController.popBackStack() },
                onPickExteriorPhoto = { uri, obs ->
                    viewModel.processUriScan(
                        context = context,
                        uri = uri,
                        mode = ImagingMode.CLOSED_BOX_RESEARCH,
                        title = "Closed-Box: ${obs.material}",
                        closedBoxObservation = obs
                    ) { saved ->
                        navController.navigate(Screen.ScanResults.createRoute(saved.id))
                    }
                },
                onOpenResults = { id -> navController.navigate(Screen.ScanResults.createRoute(id)) }
            )
        }

        composable(
            route = Screen.Viewer3D.route,
            arguments = listOf(navArgument("scanId") { type = NavType.StringType; defaultValue = "" })
        ) { entry ->
            val scanId = entry.arguments?.getString("scanId").orEmpty()
            Viewer3DScreen(
                scanId = scanId,
                sceneData = scene3D,
                onLoadScene = { id -> viewModel.loadSceneForScan(id) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.ScanResults.route,
            arguments = listOf(navArgument("scanId") { type = NavType.StringType })
        ) { entry ->
            val scanId = entry.arguments?.getString("scanId").orEmpty()
            val scan = allScans.firstOrNull { it.id == scanId }
            ScanResultsScreen(
                scan = scan,
                onBack = { navController.popBackStack() },
                onRescan = { mode -> navController.navigate(Screen.Camera.createRoute(mode.name)) },
                onOpen3D = { id -> navController.navigate(Screen.Viewer3D.createRoute(id)) },
                onExportReport = { rec -> viewModel.exportScanReport(rec) },
                onFormatReportText = { rec -> viewModel.formatReportText(rec) }
            )
        }

        composable(Screen.History.route) {
            ScanHistoryScreen(
                scans = allScans,
                onBack = { navController.popBackStack() },
                onOpenScan = { id -> navController.navigate(Screen.ScanResults.createRoute(id)) },
                onDeleteScan = { id -> viewModel.deleteScan(id) },
                onExportAll = { list -> viewModel.exportAllHistory(list) }
            )
        }

        composable(Screen.Diagnostics.route) {
            DeviceDiagnosticsScreen(
                diagnostics = diagnostics,
                onRefresh = { viewModel.refreshDiagnostics() },
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                settings = settings,
                storageUsedBytes = storageUsed,
                onBack = { navController.popBackStack() },
                onThemeChange = viewModel::updateTheme,
                onLanguageChange = viewModel::updateLanguage,
                onCameraQualityChange = viewModel::updateCameraQuality,
                onThrottleChange = viewModel::updateInferenceThrottle,
                onPreprocessingToggle = viewModel::updatePreprocessing,
                onLocalOnlyToggle = viewModel::updateKeepLocalOnly,
                onAutoSaveToggle = viewModel::updateAutoSave,
                onIncludeRawToggle = viewModel::updateIncludeRawInExport,
                onDeleteAllData = viewModel::deleteAllData
            )
        }
    }
}
