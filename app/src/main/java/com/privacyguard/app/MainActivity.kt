package com.privacyguard.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.privacyguard.app.detection.OpticalFindingResult
import com.privacyguard.app.ui.navigation.Routes
import com.privacyguard.app.ui.screens.bluetooth.BluetoothScreen
import com.privacyguard.app.ui.screens.camera.CameraScreen
import com.privacyguard.app.ui.screens.guidedsafety.GuidedSafetyScreen
import com.privacyguard.app.ui.screens.history.HistoryScreen
import com.privacyguard.app.ui.screens.history.HistoryViewModel
import com.privacyguard.app.ui.screens.home.HomeScreen
import com.privacyguard.app.ui.screens.home.HomeViewModel
import com.privacyguard.app.ui.screens.privacyshield.PrivacyShieldScreen
import com.privacyguard.app.ui.screens.reports.ReportsScreen
import com.privacyguard.app.ui.screens.reports.ReportsViewModel
import com.privacyguard.app.ui.screens.results.ResultsScreen
import com.privacyguard.app.ui.screens.results.ResultsViewModel
import com.privacyguard.app.ui.screens.scan.ScanScreen
import com.privacyguard.app.ui.screens.scan.ScanViewModel
import com.privacyguard.app.ui.screens.settings.SettingsScreen
import com.privacyguard.app.ui.screens.settings.SettingsViewModel
import com.privacyguard.app.ui.screens.wifi.WifiScreen
import com.privacyguard.app.ui.theme.PrivacyGuardTheme
import com.privacyguard.app.ui.theme.SurfaceDark
import com.privacyguard.app.ui.theme.AccentCyan
import com.privacyguard.app.ui.theme.TextSecondary
import com.privacyguard.app.util.AppPreferences

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PrivacyGuardTheme {
                PrivacyGuardContent()
            }
        }
    }
}

private data class BottomDestination(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val bottomDestinations = listOf(
    BottomDestination(Routes.HOME, "Home", Icons.Default.Home),
    BottomDestination(Routes.HISTORY, "History", Icons.Default.History),
    BottomDestination(Routes.REPORTS, "Reports", Icons.Default.Description),
    BottomDestination(Routes.PRIVACY_SHIELD, "Shield", Icons.Default.Security),
    BottomDestination(Routes.SETTINGS, "Settings", Icons.Default.Settings)
)

@Composable
private fun PrivacyGuardContent() {
    val navController = rememberNavController()
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { AppPreferences(context) }

    // Shared across the Scan -> Camera -> Results flow so optical findings captured by the
    // camera screen are available when the scan pipeline saves the session.
    val scanViewModel: ScanViewModel = viewModel()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color(0xFF0B0F14),
        bottomBar = {
            val showBottomBar = bottomDestinations.any { dest ->
                currentRoute?.hierarchy?.any { it.route == dest.route } == true
            }
            if (showBottomBar) {
                NavigationBar(containerColor = SurfaceDark) {
                    bottomDestinations.forEach { dest ->
                        val selected = currentRoute?.hierarchy?.any { it.route == dest.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AccentCyan,
                                selectedTextColor = AccentCyan,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = androidx.compose.ui.graphics.Color(0xFF1A2530)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                val vm: HomeViewModel = viewModel()
                HomeScreen(
                    viewModel = vm,
                    onStartScan = {
                        scanViewModel.reset()
                        navController.navigate(Routes.SCAN)
                    },
                    onOpenHistory = { navController.navigate(Routes.HISTORY) },
                    onOpenReports = { navController.navigate(Routes.REPORTS) },
                    onOpenGuidedSafety = { navController.navigate(Routes.GUIDED_SAFETY) },
                    onOpenPrivacyShield = { navController.navigate(Routes.PRIVACY_SHIELD) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                )
            }

            composable(Routes.SCAN) {
                ScanScreen(
                    viewModel = scanViewModel,
                    startDemoMode = prefs.demoModeEnabled,
                    onCancelled = { navController.popBackStack() },
                    onOpenCamera = { navController.navigate(Routes.cameraScan(forPipeline = true)) },
                    onScanComplete = { sessionId ->
                        navController.navigate(Routes.results(sessionId)) {
                            popUpTo(Routes.HOME) { inclusive = false }
                        }
                    }
                )
            }

            composable(
                Routes.CAMERA_SCAN,
                arguments = listOf(navArgument("forPipeline") { type = NavType.BoolType })
            ) { backStackEntry ->
                val forPipeline = backStackEntry.arguments?.getBoolean("forPipeline") ?: false
                CameraScreen(
                    onFinish = { findings: List<OpticalFindingResult> ->
                        if (forPipeline) {
                            scanViewModel.setOpticalFindings(findings)
                            navController.popBackStack()
                            scanViewModel.startScan(
                                demoMode = false,
                                hasBluetoothPermission = true,
                                hasWifiPermission = true,
                                locationLabel = null
                            )
                        } else {
                            navController.popBackStack()
                        }
                    },
                    onCancel = { navController.popBackStack() }
                )
            }

            composable(
                Routes.RESULTS,
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
            ) { backStackEntry ->
                val sessionId = backStackEntry.arguments?.getLong("sessionId") ?: return@composable
                val vm: ResultsViewModel = viewModel()
                ResultsScreen(
                    sessionId = sessionId,
                    viewModel = vm,
                    onViewBluetoothDetails = { navController.navigate(Routes.bluetoothDetail(it)) },
                    onViewWifiDetails = { navController.navigate(Routes.wifiDetail(it)) },
                    onOpenGuidedSafety = { navController.navigate(Routes.GUIDED_SAFETY) },
                    onBackToHome = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.HOME) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                Routes.BLUETOOTH_DETAIL,
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
            ) { backStackEntry ->
                val sessionId = backStackEntry.arguments?.getLong("sessionId") ?: return@composable
                BluetoothScreen(sessionId = sessionId, onBack = { navController.popBackStack() })
            }

            composable(
                Routes.WIFI_DETAIL,
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
            ) { backStackEntry ->
                val sessionId = backStackEntry.arguments?.getLong("sessionId") ?: return@composable
                WifiScreen(sessionId = sessionId, onBack = { navController.popBackStack() })
            }

            composable(Routes.HISTORY) {
                val vm: HistoryViewModel = viewModel()
                HistoryScreen(
                    viewModel = vm,
                    onOpenSession = { navController.navigate(Routes.results(it)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.REPORTS) {
                val vm: ReportsViewModel = viewModel()
                ReportsScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Routes.GUIDED_SAFETY) {
                GuidedSafetyScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.PRIVACY_SHIELD) {
                PrivacyShieldScreen(
                    onOpenCameraScan = { navController.navigate(Routes.cameraScan(forPipeline = false)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SETTINGS) {
                val vm: SettingsViewModel = viewModel()
                SettingsScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }
        }
    }
}
