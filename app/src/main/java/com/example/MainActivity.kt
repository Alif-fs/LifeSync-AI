package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.BuildConfig
import com.example.core.appcheck.configureAppCheck
import com.example.core.auth.attemptAutoSignIn
import com.example.core.auth.onGoogleSignInClicked
import com.example.core.auth.signOutFromGoogle
import com.example.core.preferences.AppLanguage
import com.example.core.preferences.AppPreferences
import com.example.core.preferences.StudyPreferences
import com.example.data.admin.AppAdminConfigRepository
import com.example.data.admin.AppModuleKey
import com.example.data.ai.CoachDataContextBuilder
import com.example.data.analytics.AnalyticsEngine
import com.example.data.backup.BackupRecoveryManager
import com.example.data.healthconnect.HealthConnectAvailability
import com.example.data.healthconnect.HealthConnectGateway
import com.example.data.healthconnect.HealthConnectMetric
import com.example.data.foodscanner.FoodImageProcessor
import com.example.data.local.LifeSyncDatabase
import com.example.data.remote.FirestoreRepository
import com.example.data.repository.LOCAL_GUEST_UID
import com.example.data.repository.LifeSyncRepository
import com.example.data.repository.UnifiedHealthRepository
import com.example.data.streak.StreakEngine
import com.example.data.study.ActiveExamSession
import com.example.data.study.AdminSyncResult
import com.example.data.study.ExamConfig
import com.example.data.study.ExamResultSummary
import com.example.data.study.SscAdminConfig
import com.example.data.study.SscAdminRepository
import com.example.data.study.SscCurriculumRepository
import com.example.data.study.SscExamEngine
import com.example.data.study.StudyHubTab
import com.example.ui.admin.AdminMaintenanceScreen
import com.example.ui.admin.AdminModulePausedCard
import com.example.ui.admin.AdminPanelScreen
import com.example.data.sync.NetworkMonitor
import com.example.data.sync.SyncScheduler
import com.example.ui.activity.ActivityScreen
import com.example.ui.aicoach.AiCoachScreen
import com.example.ui.analytics.AnalyticsScreen
import com.example.ui.backup.BackupRecoveryScreen
import com.example.ui.components.AdaptiveNavScaffold
import com.example.ui.components.LifeSyncDestination
import com.example.ui.foodscanner.FoodScannerScreen
import com.example.ui.health.HealthScreen
import com.example.data.wearsync.WearSyncCoordinator
import com.example.ui.healthconnect.HealthConnectScreen
import com.example.ui.home.HomeScreen
import com.example.ui.nutrition.NutritionScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.study.StudyExamResultScreen
import com.example.ui.study.StudyExamRunnerScreen
import com.example.ui.study.StudyHubScreen
import com.example.ui.study.StudySubjectDetailScreen
import com.example.ui.theme.LifeSyncTheme
import com.example.viewmodel.ActionFeedback
import com.example.viewmodel.AiCoachViewModel
import com.example.viewmodel.AnalyticsViewModel
import com.example.viewmodel.BackupRecoveryViewModel
import com.example.viewmodel.CoachErrorLabels
import com.example.viewmodel.DataUiState
import com.example.viewmodel.FoodScannerViewModel
import com.example.viewmodel.HealthConnectViewModel
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val preferences = AppPreferences(applicationContext)
        val localDb = LifeSyncDatabase.getInstance(applicationContext)
        val firestoreRepo = FirestoreRepository(applicationContext)
        val syncScheduler = SyncScheduler(applicationContext)
        val networkMonitor = NetworkMonitor(applicationContext)
        val repository = LifeSyncRepository(localDb, firestoreRepo, syncScheduler)
        val backupManager = BackupRecoveryManager(
            context = applicationContext,
            localDb = localDb,
            firestoreRepository = firestoreRepo,
            preferences = preferences,
            syncScheduler = syncScheduler
        )
        val healthConnectGateway = HealthConnectGateway(applicationContext)
        val unifiedHealthRepository = UnifiedHealthRepository(healthConnectGateway)
        val wearSyncCoordinator = WearSyncCoordinator.getOrCreate(
            context = applicationContext,
            localDb = localDb,
            networkMonitor = networkMonitor,
            syncScheduler = syncScheduler
        )
        wearSyncCoordinator.start()
        FoodImageProcessor.cleanupStaleScans(applicationContext)

        setContent {
            val userPrefs by preferences.preferences.collectAsStateWithLifecycle()
            LocalizedContent(language = userPrefs.language) {
                LifeSyncTheme(
                    themeMode = userPrefs.themeMode,
                    isBengali = userPrefs.language == AppLanguage.BENGALI
                ) {
                    LifeSyncAppRoot(
                        preferences = preferences,
                        repository = repository,
                        backupManager = backupManager,
                        networkMonitor = networkMonitor,
                        healthConnectGateway = healthConnectGateway,
                        unifiedHealthRepository = unifiedHealthRepository,
                        wearSyncCoordinator = wearSyncCoordinator
                    )
                }
            }
        }
    }
}

@Composable
internal fun LocalizedContent(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val baseContext = LocalContext.current
    val activityResultRegistryOwner = LocalActivityResultRegistryOwner.current
    val onBackPressedDispatcherOwner = LocalOnBackPressedDispatcherOwner.current
    val localizedContext = remember(baseContext, language) {
        baseContext.withLocale(language.tag)
    }
    val localizedConfig = remember(localizedContext) {
        localizedContext.resources.configuration
    }
    val providedValues = remember(
        localizedContext,
        localizedConfig,
        activityResultRegistryOwner,
        onBackPressedDispatcherOwner
    ) {
        buildList {
            add(LocalContext provides localizedContext)
            add(LocalConfiguration provides localizedConfig)
            if (activityResultRegistryOwner != null) {
                add(LocalActivityResultRegistryOwner provides activityResultRegistryOwner)
            }
            if (onBackPressedDispatcherOwner != null) {
                add(LocalOnBackPressedDispatcherOwner provides onBackPressedDispatcherOwner)
            }
        }.toTypedArray()
    }
    CompositionLocalProvider(*providedValues) {
        content()
    }
}

private fun Context.withLocale(languageTag: String): Context {
    val locale = Locale.forLanguageTag(languageTag)
    Locale.setDefault(locale)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    val localizedConfigContext = createConfigurationContext(config)
    return object : ContextWrapper(this) {
        override fun getResources(): Resources = localizedConfigContext.resources
        override fun getAssets(): AssetManager = localizedConfigContext.assets
    }
}

@Composable
private fun LifeSyncAppRoot(
    preferences: AppPreferences,
    repository: LifeSyncRepository,
    backupManager: BackupRecoveryManager,
    networkMonitor: NetworkMonitor,
    healthConnectGateway: HealthConnectGateway,
    unifiedHealthRepository: UnifiedHealthRepository,
    wearSyncCoordinator: WearSyncCoordinator
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(networkMonitor) {
        networkMonitor.start()
        onDispose { networkMonitor.stop() }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Attempt silent auto sign-in once for returning Google users without blocking app access
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {}
        )
    }

    val isGuest = currentUser == null
    val sessionUid = currentUser?.uid ?: LOCAL_GUEST_UID
    val email = currentUser?.email.orEmpty()
    val isEmailVerified = currentUser?.isEmailVerified == true
    val displayNameFallback = currentUser?.displayName.orEmpty()

    key(sessionUid) {
        LifeSyncSessionApp(
            uid = sessionUid,
            isGuest = isGuest,
            email = email,
            isEmailVerified = isEmailVerified,
            displayNameFallback = displayNameFallback,
            preferences = preferences,
            repository = repository,
            backupManager = backupManager,
            networkMonitor = networkMonitor,
            healthConnectGateway = healthConnectGateway,
            unifiedHealthRepository = unifiedHealthRepository,
            wearSyncCoordinator = wearSyncCoordinator,
            onUserChanged = { currentUser = Firebase.auth.currentUser }
        )
    }
}

@Composable
private fun LifeSyncSessionApp(
    uid: String,
    isGuest: Boolean,
    email: String,
    isEmailVerified: Boolean,
    displayNameFallback: String,
    preferences: AppPreferences,
    repository: LifeSyncRepository,
    backupManager: BackupRecoveryManager,
    networkMonitor: NetworkMonitor,
    healthConnectGateway: HealthConnectGateway,
    unifiedHealthRepository: UnifiedHealthRepository,
    wearSyncCoordinator: WearSyncCoordinator,
    onUserChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val mainViewModel: MainViewModel = viewModel(
        key = "main_$uid",
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    userId = uid,
                    isGuest = isGuest,
                    userDisplayNameFallback = displayNameFallback,
                    repository = repository,
                    preferences = preferences
                )
            }
        }
    )

    val aiCoachViewModel: AiCoachViewModel = viewModel(
        key = "coach_$uid",
        factory = viewModelFactory {
            initializer {
                AiCoachViewModel(
                    userId = uid,
                    repository = repository
                )
            }
        }
    )

    val healthConnectViewModel: HealthConnectViewModel = viewModel(
        key = "hc_$uid",
        factory = viewModelFactory {
            initializer {
                HealthConnectViewModel(
                    unifiedHealthRepository = unifiedHealthRepository
                )
            }
        }
    )

    val foodScannerViewModel: FoodScannerViewModel = viewModel(
        key = "scanner_$uid",
        factory = viewModelFactory {
            initializer {
                FoodScannerViewModel(
                    userId = uid,
                    isGuest = isGuest,
                    repository = repository
                )
            }
        }
    )

    val foodScannerState by foodScannerViewModel.uiState.collectAsStateWithLifecycle()
    val healthConnectState by healthConnectViewModel.uiState.collectAsStateWithLifecycle()

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = HealthConnectGateway.createRequestPermissionContract()
    ) { granted ->
        healthConnectViewModel.onPermissionResult(granted)
    }

    // Refresh Health Connect permissions & records when returning from system Settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, healthConnectViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                healthConnectViewModel.refreshPermissionsAndRecords()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val analyticsViewModel: AnalyticsViewModel = viewModel(key = "analytics_$uid")
    val analyticsControlState by analyticsViewModel.state.collectAsStateWithLifecycle()

    val backupViewModel: BackupRecoveryViewModel = viewModel(
        key = "backup_$uid",
        factory = viewModelFactory {
            initializer {
                BackupRecoveryViewModel(
                    userId = uid,
                    isGuest = isGuest,
                    manager = backupManager,
                    setPhotoConsent = preferences::setUploadPrivatePhotosConsent
                )
            }
        }
    )
    val backupUiState by backupViewModel.uiState.collectAsStateWithLifecycle()

    var showHealthConnectHub by remember { mutableStateOf(false) }
    var showFoodScanner by remember { mutableStateOf(false) }
    var showAnalyticsHub by remember { mutableStateOf(false) }
    var showBackupHub by remember { mutableStateOf(false) }
    var showStudyHub by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }
    var studyInitialTab by remember { mutableStateOf(StudyHubTab.LEARN) }
    var studyOpenToken by remember { mutableStateOf(0) }
    var selectedStudySubjectId by remember { mutableStateOf<String?>(null) }
    var activeExamSession by remember { mutableStateOf<ActiveExamSession?>(null) }
    var lastExamResult by remember { mutableStateOf<ExamResultSummary?>(null) }

    val adminRepository = remember(context) { SscAdminRepository(context) }
    val appAdminConfigRepository = remember(context) { AppAdminConfigRepository(context) }
    val appAdminConfig by appAdminConfigRepository.config.collectAsStateWithLifecycle()
    val adminCustomMcqs by adminRepository.customMcqs.collectAsStateWithLifecycle()
    val adminCustomNews by adminRepository.customNews.collectAsStateWithLifecycle()
    val adminLastSyncMillis by adminRepository.lastSyncMillis.collectAsStateWithLifecycle()
    var adminSyncResult by remember { mutableStateOf<AdminSyncResult>(AdminSyncResult.Idle) }
    var dismissedAnnouncementFp by remember { mutableStateOf<String?>(null) }
    val isAdminAuthorized = remember(isGuest, email, isEmailVerified) {
        SscAdminConfig.isAuthorizedAdmin(isGuest, email, isEmailVerified)
    }

    val openStudyHub: (StudyHubTab) -> Unit = { tab ->
        showFoodScanner = false
        showHealthConnectHub = false
        showAnalyticsHub = false
        showBackupHub = false
        showAdminPanel = false
        selectedStudySubjectId = null
        activeExamSession = null
        lastExamResult = null
        studyInitialTab = tab
        studyOpenToken += 1
        showStudyHub = true
    }

    val studyPreferences = remember(context) { StudyPreferences(context) }
    val studyProgress by studyPreferences.state.collectAsStateWithLifecycle()

    val userPrefs by preferences.preferences.collectAsStateWithLifecycle()
    val profileState by mainViewModel.profileState.collectAsStateWithLifecycle()
    val healthState by mainViewModel.healthMetricsState.collectAsStateWithLifecycle()
    val nutritionState by mainViewModel.nutritionLogsState.collectAsStateWithLifecycle()
    val activityState by mainViewModel.activityLogsState.collectAsStateWithLifecycle()
    val cachedCount by mainViewModel.cachedRecordCount.collectAsStateWithLifecycle()
    val localPendingCount by mainViewModel.localPendingCount.collectAsStateWithLifecycle()
    val isSyncing by mainViewModel.isSyncingGuestData.collectAsStateWithLifecycle()
    val isBackgroundSyncRunning by mainViewModel.isBackgroundSyncRunning.collectAsStateWithLifecycle()
    val syncSummary by mainViewModel.syncSummary.collectAsStateWithLifecycle()
    val healthSyncStatus by mainViewModel.healthSyncStatusMap.collectAsStateWithLifecycle()
    val nutritionSyncStatus by mainViewModel.nutritionSyncStatusMap.collectAsStateWithLifecycle()
    val activitySyncStatus by mainViewModel.activitySyncStatusMap.collectAsStateWithLifecycle()
    val isOnline by networkMonitor.isOnline.collectAsStateWithLifecycle()
    val showSuggestionDialog by mainViewModel.showSignInSuggestionDialog.collectAsStateWithLifecycle()
    val feedback by mainViewModel.feedback.collectAsStateWithLifecycle()

    // Automatically trigger queued cloud sync whenever connectivity returns
    var wasOnline by remember { mutableStateOf(isOnline) }
    LaunchedEffect(isOnline, isGuest) {
        if (!wasOnline && isOnline && !isGuest) {
            mainViewModel.triggerSyncNow(retryFailed = true)
        }
        if (isOnline && !isGuest) {
            adminRepository.pullFromCloudIfSignedIn()
            appAdminConfigRepository.pullFromCloudIfSignedIn()
        }
        wasOnline = isOnline
    }

    val coachMessages by aiCoachViewModel.messages.collectAsStateWithLifecycle()
    val coachGenState by aiCoachViewModel.generationState.collectAsStateWithLifecycle()
    val coachIncludeHc by aiCoachViewModel.includeHealthConnect.collectAsStateWithLifecycle()

    var currentDestination by remember { mutableStateOf(LifeSyncDestination.HOME) }
    var previousDestination by remember { mutableStateOf(LifeSyncDestination.HOME) }

    var showAddHealthDialog by remember { mutableStateOf(false) }
    var showAddNutritionDialog by remember { mutableStateOf(false) }
    var showAddActivityDialog by remember { mutableStateOf(false) }

    var isSigningIn by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

    // Refresh Backup Status Dashboard when opened or when sync/network state changes
    LaunchedEffect(showBackupHub, isOnline, cachedCount, syncSummary, userPrefs.autoBackupEnabled, userPrefs.autoBackupWifiOnly) {
        if (showBackupHub) {
            backupViewModel.refresh(isOnline)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val savedMsg = stringResource(R.string.common_saved_success)
    val savedQueuedMsg = stringResource(R.string.sync_saved_offline_queue)
    val savedLocalMsg = stringResource(R.string.guest_local_saved_success)
    val deletedMsg = stringResource(R.string.common_deleted_success)
    val backupDeletedDoneMsg = stringResource(R.string.backup_delete_done_msg)
    val backupDeletedReauthMsg = stringResource(R.string.backup_delete_reauth_msg)
    val coachErrorLabels = CoachErrorLabels(
        timeout = stringResource(R.string.coach_error_timeout),
        empty = stringResource(R.string.coach_error_empty),
        malformed = stringResource(R.string.coach_error_malformed),
        safetyBlocked = stringResource(R.string.coach_error_safety_blocked),
        hallucinatedData = stringResource(R.string.coach_error_hallucinated_data),
        offline = stringResource(R.string.coach_error_offline),
        generic = stringResource(R.string.coach_error_generic)
    )
    val coachDataScope = remember(
        healthState,
        nutritionState,
        activityState,
        coachIncludeHc,
        healthConnectState
    ) {
        CoachDataContextBuilder.build(
            healthMetrics = (healthState as? DataUiState.Success)?.data.orEmpty(),
            nutritionLogs = (nutritionState as? DataUiState.Success)?.data.orEmpty(),
            activityLogs = (activityState as? DataUiState.Success)?.data.orEmpty(),
            includeHealthConnect = coachIncludeHc,
            healthConnectAvailability = healthConnectState.availability,
            healthConnectGrantedPermissions = healthConnectState.grantedPermissions,
            healthConnectSnapshots = healthConnectState.snapshots,
            healthConnectRecords = healthConnectState.importedRecords
        )
    }
    val migratedMsgTemplate = stringResource(R.string.guest_sync_complete)

    val triggerGoogleSignIn: () -> Unit = {
        if (!isSigningIn) {
            authErrorMessage = null
            isSigningIn = true
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                    isSigningIn = false
                    mainViewModel.dismissSignInSuggestionDialog()
                    onUserChanged()
                },
                onAuthError = { msg ->
                    isSigningIn = false
                    authErrorMessage = msg
                },
                onAuthCancelled = {
                    isSigningIn = false
                }
            )
        }
    }

    LaunchedEffect(authErrorMessage) {
        val err = authErrorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
        }
    }

    LaunchedEffect(feedback) {
        when (val f = feedback) {
            is ActionFeedback.Success -> {
                val msg = when (f.messageKey) {
                    "deleted" -> deletedMsg
                    "saved_local" -> savedLocalMsg
                    "saved_queued" -> savedQueuedMsg
                    "migrated" -> String.format(migratedMsgTemplate, f.count)
                    else -> savedMsg
                }
                snackbarHostState.showSnackbar(msg)
                mainViewModel.clearFeedback()
            }
            is ActionFeedback.Error -> {
                snackbarHostState.showSnackbar(f.message)
                mainViewModel.clearFeedback()
            }
            ActionFeedback.Idle -> Unit
        }
    }

    val navigateTo: (LifeSyncDestination) -> Unit = { dest ->
        if (dest != currentDestination) {
            if (currentDestination != LifeSyncDestination.PROFILE) {
                previousDestination = currentDestination
            }
            currentDestination = dest
        }
    }

    if (showFoodScanner) {
        BackHandler { showFoodScanner = false }
    } else if (showHealthConnectHub) {
        BackHandler { showHealthConnectHub = false }
    } else if (showAnalyticsHub) {
        BackHandler { showAnalyticsHub = false }
    } else if (showBackupHub) {
        BackHandler { showBackupHub = false }
    } else if (showAdminPanel) {
        BackHandler { showAdminPanel = false }
    } else if (activeExamSession != null) {
        BackHandler { activeExamSession = null }
    } else if (lastExamResult != null) {
        BackHandler { lastExamResult = null }
    } else if (selectedStudySubjectId != null) {
        BackHandler { selectedStudySubjectId = null }
    } else if (showStudyHub) {
        BackHandler { showStudyHub = false }
    } else if (currentDestination != LifeSyncDestination.HOME) {
        BackHandler {
            currentDestination = if (currentDestination == LifeSyncDestination.PROFILE) {
                previousDestination
            } else {
                LifeSyncDestination.HOME
            }
        }
    }

    val activeDisplayName = if (isGuest) {
        userPrefs.guestDisplayName
    } else {
        (profileState as? DataUiState.Success)?.data?.displayName
            ?.takeIf { it.isNotBlank() }
            ?: displayNameFallback
    }

    val userInitials = activeDisplayName.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { if (isGuest) "G" else "LS" }

    // Respect dismissal cooldown so the Home banner gently suggests signing in occasionally
    val nowMillis = remember(userPrefs.lastSignInPromptDismissedAt) { System.currentTimeMillis() }
    val showHomeSuggestionBanner = isGuest && (
        userPrefs.lastSignInPromptDismissedAt == 0L ||
            (nowMillis - userPrefs.lastSignInPromptDismissedAt) >= AppPreferences.SIGN_IN_PROMPT_COOLDOWN_MS
        )

    val isBanglaLanguage = userPrefs.language == AppLanguage.BENGALI
    val selectedStudySubject = remember(selectedStudySubjectId) {
        selectedStudySubjectId?.let { SscCurriculumRepository.findSubject(it) }
    }

    AdaptiveNavScaffold(
        currentDestination = currentDestination,
        userInitials = userInitials,
        snackbarHostState = snackbarHostState,
        showBackArrow = showFoodScanner || showHealthConnectHub || showAnalyticsHub || showBackupHub || showAdminPanel || showStudyHub || currentDestination == LifeSyncDestination.PROFILE,
        topBarTitle = when {
            activeExamSession != null -> if (isBanglaLanguage) activeExamSession!!.config.titleBn else activeExamSession!!.config.titleEn
            lastExamResult != null -> stringResource(R.string.study_result_title)
            selectedStudySubject != null -> selectedStudySubject.title(isBanglaLanguage)
            showAdminPanel -> stringResource(R.string.admin_title)
            showStudyHub -> stringResource(R.string.study_title)
            showBackupHub -> stringResource(R.string.backup_title)
            showAnalyticsHub -> stringResource(R.string.analytics_title)
            showHealthConnectHub -> stringResource(R.string.hc_title)
            showFoodScanner -> stringResource(R.string.scanner_title)
            else -> null
        },
        onNavigate = { dest ->
            showHealthConnectHub = false
            showFoodScanner = false
            showAnalyticsHub = false
            showBackupHub = false
            showAdminPanel = false
            showStudyHub = false
            selectedStudySubjectId = null
            activeExamSession = null
            lastExamResult = null
            navigateTo(dest)
        },
        onOpenStatistics = {
            showFoodScanner = false
            showHealthConnectHub = false
            showBackupHub = false
            showAdminPanel = false
            showStudyHub = false
            selectedStudySubjectId = null
            activeExamSession = null
            lastExamResult = null
            showAnalyticsHub = true
        },
        onOpenStudyHub = { openStudyHub(StudyHubTab.LEARN) },
        onNavigateBack = {
            if (showFoodScanner) {
                showFoodScanner = false
            } else if (showHealthConnectHub) {
                showHealthConnectHub = false
            } else if (showAnalyticsHub) {
                showAnalyticsHub = false
            } else if (showBackupHub) {
                showBackupHub = false
            } else if (showAdminPanel) {
                showAdminPanel = false
            } else if (activeExamSession != null) {
                activeExamSession = null
            } else if (lastExamResult != null) {
                lastExamResult = null
            } else if (selectedStudySubjectId != null) {
                selectedStudySubjectId = null
            } else if (showStudyHub) {
                showStudyHub = false
            } else {
                currentDestination = previousDestination
            }
        },
        floatingActionButton = {
            if (showHealthConnectHub || showFoodScanner || showAnalyticsHub || showBackupHub || showAdminPanel || showStudyHub) return@AdaptiveNavScaffold
            when (currentDestination) {
                LifeSyncDestination.HEALTH -> FloatingActionButton(
                    onClick = { showAddHealthDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_health")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.health_add_measurement)
                    )
                }

                LifeSyncDestination.NUTRITION -> FloatingActionButton(
                    onClick = { showAddNutritionDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_nutrition")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.nutrition_add_entry)
                    )
                }

                LifeSyncDestination.ACTIVITY -> FloatingActionButton(
                    onClick = { showAddActivityDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_activity")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.activity_add_entry)
                    )
                }

                else -> Unit
            }
        }
    ) { contentModifier ->
        val openAdminFromPause: () -> Unit = {
            showFoodScanner = false
            showHealthConnectHub = false
            showAnalyticsHub = false
            showBackupHub = false
            showStudyHub = false
            showAdminPanel = true
        }

        if (appAdminConfig.maintenanceMode && !isAdminAuthorized && !showAdminPanel) {
            AdminMaintenanceScreen(
                config = appAdminConfig,
                isBangla = isBanglaLanguage,
                isGuest = isGuest,
                isSigningIn = isSigningIn,
                onSignInClick = triggerGoogleSignIn,
                onRetrySync = {
                    scope.launch {
                        appAdminConfigRepository.pullFromCloudIfSignedIn()
                    }
                },
                modifier = contentModifier
            )
            return@AdaptiveNavScaffold
        }

        if (showFoodScanner) {
            if (!appAdminConfig.isModuleEnabled(AppModuleKey.NUTRITION)) {
                AdminModulePausedCard(
                    module = AppModuleKey.NUTRITION,
                    isBangla = isBanglaLanguage,
                    isAdminAuthorized = isAdminAuthorized,
                    onOpenAdminPanel = openAdminFromPause,
                    modifier = contentModifier
                )
                return@AdaptiveNavScaffold
            }
            FoodScannerScreen(
                uiState = foodScannerState,
                isOnline = isOnline,
                isGuest = isGuest,
                onRegisterTempFile = foodScannerViewModel::registerTempCaptureFile,
                onPhotoReady = foodScannerViewModel::onPhotoCapturedOrPicked,
                onAnalyzeClick = {
                    foodScannerViewModel.analyzeCurrentImage(
                        isOnline = isOnline,
                        appLanguage = userPrefs.language
                    )
                },
                onMealTitleChange = foodScannerViewModel::updateMealTitle,
                onMealTypeChange = foodScannerViewModel::updateMealType,
                onUserNoteChange = foodScannerViewModel::updateUserNote,
                onServingMultiplierChange = foodScannerViewModel::updateServingMultiplier,
                onToggleRejectItem = foodScannerViewModel::toggleItemRejected,
                onSaveEditedItem = foodScannerViewModel::saveEditedItem,
                onConfirmMeal = foodScannerViewModel::confirmAndSaveMeal,
                onResetScanner = foodScannerViewModel::resetToIdle,
                onOpenManualLogging = {
                    showFoodScanner = false
                    currentDestination = LifeSyncDestination.NUTRITION
                    showAddNutritionDialog = true
                },
                onMealSavedDone = { _, savedGuest ->
                    showFoodScanner = false
                    currentDestination = LifeSyncDestination.NUTRITION
                    foodScannerViewModel.resetToIdle()
                    val msg = if (savedGuest) savedLocalMsg else savedQueuedMsg
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(msg)
                    }
                },
                modifier = contentModifier
            )
            return@AdaptiveNavScaffold
        }

        if (showHealthConnectHub) {
            HealthConnectScreen(
                uiState = healthConnectState,
                onRequestSinglePermission = { metric ->
                    healthConnectViewModel.markPermissionRequestStarted(metric)
                    runCatching {
                        hcPermissionLauncher.launch(setOf(metric.permissionName))
                    }.onFailure {
                        healthConnectViewModel.onPermissionResult(emptySet())
                    }
                },
                onOpenRevokeSettings = {
                    runCatching {
                        context.startActivity(healthConnectGateway.buildManagePermissionsIntent())
                    }
                },
                onOpenPlayStore = {
                    runCatching {
                        context.startActivity(healthConnectGateway.buildPlayStoreIntent())
                    }
                },
                onRefresh = { healthConnectViewModel.refreshPermissionsAndRecords() },
                modifier = contentModifier
            )
            return@AdaptiveNavScaffold
        }

        if (showAnalyticsHub) {
            val activeLocale = remember(userPrefs.language) {
                Locale.forLanguageTag(userPrefs.language.tag)
            }
            val analyticsSnapshot = remember(
                healthState,
                nutritionState,
                activityState,
                analyticsControlState.preset,
                analyticsControlState.customStartMillis,
                analyticsControlState.customEndMillis,
                analyticsControlState.calendarMonthOffset,
                userPrefs.sleepGoalHours,
                activeLocale
            ) {
                AnalyticsEngine.buildSnapshot(
                    healthMetrics = (healthState as? DataUiState.Success)?.data.orEmpty(),
                    nutritionLogs = (nutritionState as? DataUiState.Success)?.data.orEmpty(),
                    activityLogs = (activityState as? DataUiState.Success)?.data.orEmpty(),
                    preset = analyticsControlState.preset,
                    locale = activeLocale,
                    customStartMillis = analyticsControlState.customStartMillis,
                    customEndMillis = analyticsControlState.customEndMillis,
                    calendarMonthOffset = analyticsControlState.calendarMonthOffset,
                    sleepGoalHours = userPrefs.sleepGoalHours.toDouble()
                )
            }
            AnalyticsScreen(
                snapshot = analyticsSnapshot,
                controlState = analyticsControlState,
                unitSystem = userPrefs.unitSystem,
                onSelectPreset = analyticsViewModel::selectPreset,
                onSelectCustomRange = analyticsViewModel::setCustomDateRange,
                onShiftCalendarMonth = analyticsViewModel::shiftCalendarMonth,
                onSelectCalendarDay = analyticsViewModel::selectCalendarDay,
                onExportToUri = { uri, format, errFallback ->
                    analyticsViewModel.exportSnapshot(
                        context = context,
                        uri = uri,
                        snapshot = analyticsSnapshot,
                        format = format,
                        writeErrorFallback = errFallback
                    )
                },
                modifier = contentModifier
            )
            return@AdaptiveNavScaffold
        }

        if (showBackupHub) {
            if (!appAdminConfig.isModuleEnabled(AppModuleKey.BACKUP_RECOVERY)) {
                AdminModulePausedCard(
                    module = AppModuleKey.BACKUP_RECOVERY,
                    isBangla = isBanglaLanguage,
                    isAdminAuthorized = isAdminAuthorized,
                    onOpenAdminPanel = openAdminFromPause,
                    modifier = contentModifier
                )
                return@AdaptiveNavScaffold
            }
            BackupRecoveryScreen(
                uiState = backupUiState,
                isSigningIn = isSigningIn,
                onSignInClick = triggerGoogleSignIn,
                onBackUpNow = { backupViewModel.runManualBackup(isOnline = isOnline, retryFailedFirst = true) },
                onRestoreFromCloud = { backupViewModel.restoreFromCloud(isOnline = isOnline) },
                onRetryFailed = { backupViewModel.runManualBackup(isOnline = isOnline, retryFailedFirst = true) },
                onToggleAutoBackup = { enabled -> backupViewModel.toggleAutoBackup(enabled, isOnline) },
                onToggleWifiOnly = { wifiOnly -> backupViewModel.toggleWifiOnly(wifiOnly, isOnline) },
                onTogglePrivatePhotosConsent = { consent -> backupViewModel.togglePrivatePhotosConsent(consent, isOnline) },
                onExportPersonalData = { uri, asCsv -> backupViewModel.exportPersonalData(context, uri, asCsv) },
                onImportBackupFile = { uri -> backupViewModel.importBackupFile(context, uri, isOnline) },
                onConfirmDeleteAccount = {
                    backupViewModel.deleteAccountAndData(isOnline = isOnline) { outcome ->
                        if (outcome.localRecordsCleared) {
                            showBackupHub = false
                            val msg = if (outcome.requiresReauthentication) {
                                backupDeletedReauthMsg
                            } else {
                                backupDeletedDoneMsg
                            }
                            scope.launch {
                                snackbarHostState.showSnackbar(msg)
                            }
                            if (!isGuest) {
                                signOutFromGoogle(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = onUserChanged
                                )
                            } else {
                                currentDestination = LifeSyncDestination.HOME
                            }
                            backupViewModel.clearDeletionResult()
                        }
                    }
                },
                onDismissFeedback = backupViewModel::clearFeedback,
                modifier = contentModifier
            )
            return@AdaptiveNavScaffold
        }

        val activeLocale = remember(userPrefs.language) {
            Locale.forLanguageTag(userPrefs.language.tag)
        }
        val streakSnapshot = remember(healthState, nutritionState, activityState, activeLocale) {
            StreakEngine.compute(
                healthMetrics = (healthState as? DataUiState.Success)?.data.orEmpty(),
                nutritionLogs = (nutritionState as? DataUiState.Success)?.data.orEmpty(),
                activityLogs = (activityState as? DataUiState.Success)?.data.orEmpty(),
                locale = activeLocale
            )
        }

        val adminSavedCloudMsg = stringResource(R.string.admin_saved_cloud)
        val adminSavedLocalMsg = stringResource(R.string.admin_saved_local)

        if (showAdminPanel) {
            AdminPanelScreen(
                isGuest = isGuest,
                userEmail = email,
                isAdminAuthorized = isAdminAuthorized,
                isSigningIn = isSigningIn,
                isOnline = isOnline,
                syncResult = adminSyncResult,
                lastSyncMillis = adminLastSyncMillis,
                appConfig = appAdminConfig,
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME,
                customMcqs = adminCustomMcqs,
                customNews = adminCustomNews,
                isBangla = isBanglaLanguage,
                onSignInClick = triggerGoogleSignIn,
                onSyncCloud = {
                    scope.launch {
                        adminSyncResult = AdminSyncResult.Working
                        val res = adminRepository.pullFromCloudIfSignedIn()
                        val cfgRes = appAdminConfigRepository.pullFromCloudIfSignedIn()
                        adminSyncResult = when {
                            res.isSuccess && cfgRes.isSuccess -> {
                                val (m, n) = res.getOrDefault(0 to 0)
                                AdminSyncResult.Success("Synced app config, $m MCQs & $n news notices.")
                            }
                            else -> AdminSyncResult.Error(
                                cfgRes.exceptionOrNull()?.message
                                    ?: res.exceptionOrNull()?.message
                                    ?: "Cloud sync failed."
                            )
                        }
                    }
                },
                onSaveAppConfig = { nextConfig ->
                    scope.launch {
                        adminSyncResult = AdminSyncResult.Working
                        val res = appAdminConfigRepository.saveConfig(nextConfig, isOnline = isOnline)
                        adminSyncResult = res.fold(
                            onSuccess = { cloud ->
                                AdminSyncResult.Success(if (cloud) adminSavedCloudMsg else adminSavedLocalMsg)
                            },
                            onFailure = { err -> AdminSyncResult.Error(err.message ?: "Save failed.") }
                        )
                    }
                },
                onSaveMcq = { rec ->
                    scope.launch {
                        adminSyncResult = AdminSyncResult.Working
                        val res = adminRepository.upsertMcq(rec, isOnline = isOnline)
                        adminSyncResult = res.fold(
                            onSuccess = { cloud ->
                                AdminSyncResult.Success(if (cloud) adminSavedCloudMsg else adminSavedLocalMsg)
                            },
                            onFailure = { err -> AdminSyncResult.Error(err.message ?: "Save failed.") }
                        )
                    }
                },
                onDeleteMcq = { id ->
                    scope.launch {
                        val res = adminRepository.deleteMcq(id, isOnline = isOnline)
                        res.onFailure { err -> adminSyncResult = AdminSyncResult.Error(err.message ?: "Delete failed.") }
                    }
                },
                onSaveNews = { rec ->
                    scope.launch {
                        adminSyncResult = AdminSyncResult.Working
                        val res = adminRepository.upsertNews(rec, isOnline = isOnline)
                        adminSyncResult = res.fold(
                            onSuccess = { cloud ->
                                AdminSyncResult.Success(if (cloud) adminSavedCloudMsg else adminSavedLocalMsg)
                            },
                            onFailure = { err -> AdminSyncResult.Error(err.message ?: "Save failed.") }
                        )
                    }
                },
                onDeleteNews = { id ->
                    scope.launch {
                        val res = adminRepository.deleteNews(id, isOnline = isOnline)
                        res.onFailure { err -> adminSyncResult = AdminSyncResult.Error(err.message ?: "Delete failed.") }
                    }
                },
                modifier = contentModifier
            )
            return@AdaptiveNavScaffold
        }

        if (showStudyHub) {
            if (!appAdminConfig.isModuleEnabled(AppModuleKey.STUDY_HUB)) {
                AdminModulePausedCard(
                    module = AppModuleKey.STUDY_HUB,
                    isBangla = isBanglaLanguage,
                    isAdminAuthorized = isAdminAuthorized,
                    onOpenAdminPanel = openAdminFromPause,
                    modifier = contentModifier
                )
                return@AdaptiveNavScaffold
            }
            val startExamFromConfig: (ExamConfig) -> Unit = { cfg ->
                val session = SscExamEngine.buildSession(
                    group = studyProgress.selectedGroup,
                    config = cfg,
                    mistakeIds = studyProgress.mistakeLastWrongOption.keys
                )
                if (session.items.isNotEmpty()) {
                    lastExamResult = null
                    activeExamSession = session
                }
            }
            when {
                activeExamSession != null -> StudyExamRunnerScreen(
                    session = activeExamSession!!,
                    isBangla = isBanglaLanguage,
                    onFinishExam = { result ->
                        studyPreferences.recordExamResult(result)
                        activeExamSession = null
                        lastExamResult = result
                    },
                    onExitWithoutSaving = { activeExamSession = null },
                    modifier = contentModifier
                )
                lastExamResult != null -> StudyExamResultScreen(
                    result = lastExamResult!!,
                    isBangla = isBanglaLanguage,
                    onRetryWrongOnly = {
                        val wrongItems = lastExamResult!!.items.filter { item ->
                            val ans = lastExamResult!!.answers[item.mcq.id]
                            ans != null && ans != item.mcq.correctIndex
                        }
                        if (wrongItems.isNotEmpty()) {
                            activeExamSession = ActiveExamSession(
                                id = "retry_${System.currentTimeMillis()}",
                                config = ExamConfig(
                                    titleEn = "Retry Wrong Questions",
                                    titleBn = "ভুল প্রশ্ন পুনরায় অনুশীলন",
                                    questionCount = wrongItems.size,
                                    timerMinutes = 0,
                                    instantFeedback = true
                                ),
                                items = wrongItems,
                                startedAtMillis = System.currentTimeMillis()
                            )
                            lastExamResult = null
                        }
                    },
                    onDone = { lastExamResult = null },
                    modifier = contentModifier
                )
                selectedStudySubject != null -> StudySubjectDetailScreen(
                    subject = selectedStudySubject,
                    progress = studyProgress,
                    isBangla = isBanglaLanguage,
                    onToggleCompleted = studyPreferences::toggleChapterCompleted,
                    onToggleBookmarked = studyPreferences::toggleChapterBookmarked,
                    onRecordMcqScore = studyPreferences::recordMcqScore,
                    onRecordQuestionAttempt = studyPreferences::recordQuestionAttempt,
                    modifier = contentModifier
                )
                else -> StudyHubScreen(
                    progress = studyProgress,
                    isBangla = isBanglaLanguage,
                    onSelectGroup = studyPreferences::selectGroup,
                    onAddStudyMinutes = studyPreferences::addStudyMinutes,
                    onOpenSubject = { subj -> selectedStudySubjectId = subj.id },
                    onStartExam = startExamFromConfig,
                    onDismissMistake = studyPreferences::dismissMistake,
                    onClearMistakes = studyPreferences::clearAllMistakes,
                    onEnsureDefaultRoutine = { studyPreferences.ensureDefaultRoutine(isBanglaLanguage) },
                    onResetDefaultRoutine = { studyPreferences.resetRoutineToGroupDefault(isBanglaLanguage) },
                    onToggleRoutineTask = studyPreferences::toggleRoutineTask,
                    onAddRoutineTask = { title -> studyPreferences.addRoutineTask(title) },
                    onDeleteRoutineTask = studyPreferences::deleteRoutineTask,
                    initialTab = studyInitialTab,
                    openToken = studyOpenToken,
                    customNews = adminCustomNews,
                    modifier = contentModifier
                )
            }
            return@AdaptiveNavScaffold
        }

        val studySummary = remember(studyProgress, adminCustomMcqs) {
            SscCurriculumRepository.computeProgress(
                group = studyProgress.selectedGroup,
                completedChapterIds = studyProgress.completedChapterIds,
                bookmarkedChapterIds = studyProgress.bookmarkedChapterIds,
                progressSnapshot = studyProgress
            )
        }

        val activeAnnouncement = appAdminConfig.announcement.takeIf {
            it.isVisible() && dismissedAnnouncementFp != appAdminConfig.announcementFingerprint()
        }
        val activeUpdateRelease = appAdminConfig.release.takeIf {
            appAdminConfig.hasUpdateAvailable(BuildConfig.VERSION_CODE)
        }

        when (currentDestination) {
            LifeSyncDestination.HOME -> HomeScreen(
                displayName = activeDisplayName,
                isGuest = isGuest,
                isSigningIn = isSigningIn,
                showSignInSuggestionBanner = showHomeSuggestionBanner,
                localPendingCount = localPendingCount,
                healthState = healthState,
                nutritionState = nutritionState,
                activityState = activityState,
                cachedRecordCount = cachedCount,
                onSignInClick = triggerGoogleSignIn,
                onDismissSuggestion = { preferences.markSignInSuggestionDismissed() },
                onNavigate = navigateTo,
                isOnline = isOnline,
                isBackgroundSyncRunning = isBackgroundSyncRunning,
                syncPendingCount = syncSummary.pendingCount,
                syncFailedCount = syncSummary.failedCount,
                streakSnapshot = streakSnapshot,
                noFapStartMillis = userPrefs.noFapStartMillis,
                noFapBestDays = userPrefs.noFapBestDays,
                noFapResetCount = userPrefs.noFapResetCount,
                onStartNoFap = { preferences.startNoFapStreak() },
                onResetNoFap = { preferences.resetNoFapStreak() },
                studyProgressPercent = studySummary.percent,
                studyGroup = studyProgress.selectedGroup,
                studyTotalMcqs = studySummary.totalQuestionsAvailable,
                studyMistakeCount = studySummary.activeMistakeCount,
                studyStreakDays = studyProgress.studyStreakDays,
                onOpenStudyHub = openStudyHub,
                onOpenAnalytics = { showAnalyticsHub = true },
                isBangla = isBanglaLanguage,
                announcementBanner = activeAnnouncement,
                onDismissAnnouncement = { dismissedAnnouncementFp = appAdminConfig.announcementFingerprint() },
                updateBannerRelease = activeUpdateRelease,
                showMaintenanceAdminPreview = appAdminConfig.maintenanceMode && isAdminAuthorized,
                studyHubEnabled = appAdminConfig.isModuleEnabled(AppModuleKey.STUDY_HUB),
                streaksEnabled = appAdminConfig.isModuleEnabled(AppModuleKey.STREAK_SYSTEM),
                modifier = contentModifier
            )

            LifeSyncDestination.HEALTH -> if (!appAdminConfig.isModuleEnabled(AppModuleKey.SLEEP_TRACKER)) {
                AdminModulePausedCard(
                    module = AppModuleKey.SLEEP_TRACKER,
                    isBangla = isBanglaLanguage,
                    isAdminAuthorized = isAdminAuthorized,
                    onOpenAdminPanel = openAdminFromPause,
                    modifier = contentModifier
                )
            } else HealthScreen(
                state = healthState,
                showAddDialog = showAddHealthDialog,
                onOpenAddDialog = { showAddHealthDialog = true },
                onDismissAddDialog = { showAddHealthDialog = false },
                onAddMeasurement = { type, value, secondary, note, recordedAtMillis ->
                    mainViewModel.addHealthMetric(type, value, secondary, note, recordedAtMillis)
                },
                onDeleteMeasurement = mainViewModel::deleteHealthMetric,
                sleepGoalHours = userPrefs.sleepGoalHours.toDouble(),
                activeSleepStartMillis = userPrefs.activeSleepStartMillis,
                onSleepGoalChange = preferences::setSleepGoalHours,
                onStartSleepTimer = { preferences.startSleepSession() },
                onCancelSleepTimer = preferences::clearActiveSleepSession,
                activeLocale = activeLocale,
                syncStatusMap = healthSyncStatus,
                healthConnectState = healthConnectState,
                onOpenHealthConnect = { showHealthConnectHub = true },
                modifier = contentModifier
            )

            LifeSyncDestination.NUTRITION -> if (!appAdminConfig.isModuleEnabled(AppModuleKey.NUTRITION)) {
                AdminModulePausedCard(
                    module = AppModuleKey.NUTRITION,
                    isBangla = isBanglaLanguage,
                    isAdminAuthorized = isAdminAuthorized,
                    onOpenAdminPanel = openAdminFromPause,
                    modifier = contentModifier
                )
            } else NutritionScreen(
                state = nutritionState,
                showAddDialog = showAddNutritionDialog,
                onOpenAddDialog = { showAddNutritionDialog = true },
                onDismissAddDialog = { showAddNutritionDialog = false },
                onAddLog = mainViewModel::addNutritionLog,
                onDeleteLog = mainViewModel::deleteNutritionLog,
                onOpenFoodScanner = { showFoodScanner = true },
                syncStatusMap = nutritionSyncStatus,
                modifier = contentModifier
            )

            LifeSyncDestination.ACTIVITY -> if (!appAdminConfig.isModuleEnabled(AppModuleKey.ACTIVITY)) {
                AdminModulePausedCard(
                    module = AppModuleKey.ACTIVITY,
                    isBangla = isBanglaLanguage,
                    isAdminAuthorized = isAdminAuthorized,
                    onOpenAdminPanel = openAdminFromPause,
                    modifier = contentModifier
                )
            } else ActivityScreen(
                state = activityState,
                showAddDialog = showAddActivityDialog,
                onOpenAddDialog = { showAddActivityDialog = true },
                onDismissAddDialog = { showAddActivityDialog = false },
                onAddActivity = mainViewModel::addActivityLog,
                onDeleteActivity = mainViewModel::deleteActivityLog,
                syncStatusMap = activitySyncStatus,
                modifier = contentModifier
            )

            LifeSyncDestination.AI_COACH -> if (!appAdminConfig.isModuleEnabled(AppModuleKey.AI_COACH)) {
                AdminModulePausedCard(
                    module = AppModuleKey.AI_COACH,
                    isBangla = isBanglaLanguage,
                    isAdminAuthorized = isAdminAuthorized,
                    onOpenAdminPanel = openAdminFromPause,
                    modifier = contentModifier
                )
            } else AiCoachScreen(
                messages = coachMessages,
                generationState = coachGenState,
                dataScope = coachDataScope,
                includeHealthConnect = coachIncludeHc,
                isOnline = isOnline,
                onToggleIncludeHealthConnect = aiCoachViewModel::setIncludeHealthConnect,
                onSendMessage = { text, topic ->
                    aiCoachViewModel.sendMessage(
                        text = text,
                        requestedTopic = topic,
                        appLanguage = userPrefs.language,
                        dataScope = coachDataScope,
                        isOnline = isOnline,
                        errorLabels = coachErrorLabels
                    )
                },
                onClearChat = aiCoachViewModel::clearConversation,
                onDismissError = aiCoachViewModel::dismissError,
                modifier = contentModifier
            )

            LifeSyncDestination.PROFILE -> ProfileScreen(
                displayName = activeDisplayName,
                email = email,
                isGuest = isGuest,
                isSigningIn = isSigningIn,
                isSyncing = isSyncing,
                authErrorMessage = authErrorMessage,
                localPendingCount = localPendingCount,
                themeMode = userPrefs.themeMode,
                language = userPrefs.language,
                unitSystem = userPrefs.unitSystem,
                cachedRecordCount = cachedCount,
                onSignInClick = triggerGoogleSignIn,
                onUpdateDisplayName = mainViewModel::updateDisplayName,
                onThemeModeChange = { mode ->
                    mainViewModel.updateThemeMode(mode)
                    wearSyncCoordinator.pushSettingsAsync(preferences.preferences.value)
                },
                onLanguageChange = { lang ->
                    mainViewModel.updateLanguage(lang)
                    wearSyncCoordinator.pushSettingsAsync(preferences.preferences.value)
                },
                onUnitSystemChange = { units ->
                    mainViewModel.updateUnitSystem(units)
                    wearSyncCoordinator.pushSettingsAsync(preferences.preferences.value)
                },
                onSignOut = {
                    signOutFromGoogle(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = onUserChanged
                    )
                },
                isOnline = isOnline,
                isBackgroundSyncRunning = isBackgroundSyncRunning,
                syncSummary = syncSummary,
                lastSyncSuccessMillis = userPrefs.lastSyncSuccessMillis,
                onSyncNow = { mainViewModel.triggerSyncNow(retryFailed = true) },
                lastBackupSuccessMillis = if (isGuest) 0L else preferences.getLastBackupTimestamp(uid),
                onOpenBackupRecovery = { showBackupHub = true },
                healthConnectGrantedCount = healthConnectState.grantedCount,
                healthConnectTotalCount = HealthConnectMetric.entries.size,
                healthConnectAvailable = healthConnectState.availability == HealthConnectAvailability.AVAILABLE,
                onOpenHealthConnect = { showHealthConnectHub = true },
                watchSyncStatus = wearSyncCoordinator.statusManager.status.collectAsStateWithLifecycle().value,
                onSyncWatchNow = {
                    if (appAdminConfig.isModuleEnabled(AppModuleKey.WEAR_SYNC)) {
                        wearSyncCoordinator.syncNowAsync()
                    }
                },
                isAdminAuthorized = isAdminAuthorized,
                onOpenAdminPanel = openAdminFromPause,
                modifier = contentModifier
            )
        }
    }

    // Occasional gentle Sign-In suggestion dialog triggered on milestone guest saves
    if (isGuest && showSuggestionDialog) {
        AlertDialog(
            onDismissRequest = { mainViewModel.dismissSignInSuggestionDialog() },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CloudUpload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
            },
            title = { Text(stringResource(R.string.guest_suggestion_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.guest_suggestion_body))
                    if (localPendingCount > 0) {
                        Text(
                            text = stringResource(R.string.guest_sync_pending_count, localPendingCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = triggerGoogleSignIn,
                    enabled = !isSigningIn,
                    modifier = Modifier.testTag("dialog_suggestion_sign_in_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(stringResource(R.string.auth_sign_in_google))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mainViewModel.dismissSignInSuggestionDialog() },
                    modifier = Modifier.testTag("dialog_suggestion_later_button")
                ) {
                    Text(stringResource(R.string.guest_suggestion_later))
                }
            }
        )
    }
}
