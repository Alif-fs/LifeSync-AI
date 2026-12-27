package com.example.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.example.wear.ui.navigation.WearRoutes
import com.example.wear.ui.screens.ActivityScreen
import com.example.wear.ui.screens.DeviceSyncScreen
import com.example.wear.ui.screens.HomeScreen
import com.example.wear.ui.screens.HydrationScreen
import com.example.wear.ui.screens.SleepSummaryScreen
import com.example.wear.ui.screens.StepsScreen
import com.example.wear.ui.theme.LifeSyncWearTheme
import com.example.wear.viewmodel.WearMainViewModel

@Composable
fun LifeSyncWearRoot(viewModel: WearMainViewModel = viewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val capabilities by viewModel.capabilities.collectAsStateWithLifecycle()
    val todaySteps by viewModel.todaySteps.collectAsStateWithLifecycle()
    val stepHistory by viewModel.stepHistory.collectAsStateWithLifecycle()
    val activeExercise by viewModel.activeExercise.collectAsStateWithLifecycle()
    val timerSeconds by viewModel.activeTimerTickSeconds.collectAsStateWithLifecycle()
    val workoutMessage by viewModel.workoutMessage.collectAsStateWithLifecycle()
    val recentExercises by viewModel.recentExercises.collectAsStateWithLifecycle()
    val latestSleep by viewModel.latestSleep.collectAsStateWithLifecycle()
    val todayHydrationMl by viewModel.todayHydrationMl.collectAsStateWithLifecycle()
    val todayHydrationEntries by viewModel.todayHydrationEntries.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val failedCount by viewModel.failedSyncCount.collectAsStateWithLifecycle()
    val lastSyncError by viewModel.lastSyncError.collectAsStateWithLifecycle()
    val connectionState by viewModel.connectionState.collectAsStateWithLifecycle()

    LifeSyncWearTheme(darkTheme = settings.darkThemeEnabled) {
        val navController = rememberSwipeDismissableNavController()
        AppScaffold {
            SwipeDismissableNavHost(
                navController = navController,
                startDestination = WearRoutes.HOME
            ) {
                composable(WearRoutes.HOME) {
                    HomeScreen(
                        settings = settings,
                        todaySteps = todaySteps,
                        todayHydrationMl = todayHydrationMl,
                        latestSleep = latestSleep,
                        pendingSyncCount = pendingCount + failedCount,
                        connectionState = connectionState,
                        onOpenSteps = { navController.navigate(WearRoutes.STEPS) },
                        onOpenActivity = { navController.navigate(WearRoutes.ACTIVITY) },
                        onOpenSleep = { navController.navigate(WearRoutes.SLEEP) },
                        onOpenHydration = { navController.navigate(WearRoutes.HYDRATION) },
                        onOpenDeviceSync = { navController.navigate(WearRoutes.DEVICE_SYNC) }
                    )
                }
                composable(WearRoutes.STEPS) {
                    StepsScreen(
                        capabilities = capabilities,
                        settings = settings,
                        todaySteps = todaySteps,
                        history = stepHistory,
                        onTogglePassiveTracking = viewModel::togglePassiveTracking,
                        onPermissionResult = viewModel::onPermissionsChanged
                    )
                }
                composable(WearRoutes.ACTIVITY) {
                    ActivityScreen(
                        capabilities = capabilities,
                        activeExercise = activeExercise,
                        timerSeconds = timerSeconds,
                        workoutMessage = workoutMessage,
                        recentSessions = recentExercises,
                        onStartWorkout = viewModel::startWorkout,
                        onPauseWorkout = viewModel::pauseWorkout,
                        onResumeWorkout = viewModel::resumeWorkout,
                        onEndWorkout = viewModel::endWorkout,
                        onPermissionResult = viewModel::onPermissionsChanged
                    )
                }
                composable(WearRoutes.SLEEP) {
                    SleepSummaryScreen(latestSleep = latestSleep)
                }
                composable(WearRoutes.HYDRATION) {
                    HydrationScreen(
                        settings = settings,
                        todayTotalMl = todayHydrationMl,
                        todayEntries = todayHydrationEntries,
                        onAddWater = viewModel::addHydration,
                        onUndoEntry = viewModel::undoHydrationEntry
                    )
                }
                composable(WearRoutes.DEVICE_SYNC) {
                    DeviceSyncScreen(
                        settings = settings,
                        capabilities = capabilities,
                        connectionState = connectionState,
                        pendingCount = pendingCount,
                        failedCount = failedCount,
                        lastError = lastSyncError,
                        onSyncNow = viewModel::triggerManualSync,
                        onRetryFailed = viewModel::retryFailedSync,
                        onToggleTheme = viewModel::toggleDarkTheme,
                        onRefreshCapabilities = viewModel::refreshCapabilitiesAndConnection
                    )
                }
            }
        }
    }
}
