package com.hiddenvision.ai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.hiddenvision.ai.core.model.DashboardMetrics
import com.hiddenvision.ai.core.theme.HiddenVisionTheme
import com.hiddenvision.ai.ui.screens.HomeDashboardScreen
import org.junit.Rule
import org.junit.Test

class HomeDashboardUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dashboardDisplaysRealMetricsAndOpticalLimitation() {
        composeRule.setContent {
            HiddenVisionTheme {
                HomeDashboardScreen(
                    metrics = DashboardMetrics(totalScans = 7, objectsDetected = 12, diceRecognized = 5, successfulScans = 6),
                    onStartNewScan = {},
                    onOpenLiveCamera = {},
                    onOpenDiceScanner = {},
                    onOpenObjectScanner = {},
                    onOpenTransparentAnalysis = {},
                    onOpenClosedBoxResearch = {},
                    onOpen3DViewer = {},
                    onOpenHistory = {},
                    onOpenDiagnostics = {},
                    onOpenSettings = {}
                )
            }
        }

        composeRule.onNodeWithText("HIDDENVISION AI").assertIsDisplayed()
        composeRule.onNodeWithText("Start New Scan").assertIsDisplayed()
        composeRule.onNodeWithText("7").assertIsDisplayed()
        composeRule.onNodeWithText("Optical Limitation Notice").assertIsDisplayed()
    }
}
