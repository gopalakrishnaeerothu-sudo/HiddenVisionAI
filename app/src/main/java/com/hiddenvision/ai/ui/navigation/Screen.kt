package com.hiddenvision.ai.ui.navigation

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Onboarding : Screen("onboarding")
    data object Home : Screen("home")
    data object Camera : Screen("camera?mode={mode}") {
        fun createRoute(mode: String = "LIVE_CAMERA") = "camera?mode=$mode"
    }
    data object ObjectScanner : Screen("objects")
    data object DiceScanner : Screen("dice")
    data object TransparentAnalysis : Screen("transparent")
    data object ClosedBoxResearch : Screen("closed_box")
    data object Viewer3D : Screen("viewer3d?scanId={scanId}") {
        fun createRoute(scanId: String = "") = "viewer3d?scanId=$scanId"
    }
    data object ScanResults : Screen("results/{scanId}") {
        fun createRoute(scanId: String) = "results/$scanId"
    }
    data object History : Screen("history")
    data object Diagnostics : Screen("diagnostics")
    data object Settings : Screen("settings")
}
