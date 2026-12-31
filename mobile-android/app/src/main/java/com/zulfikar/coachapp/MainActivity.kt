package com.zulfikar.coachapp

import androidx.compose.material3.MaterialTheme

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zulfikar.coachapp.data.remote.ActivityListItemDto
import com.zulfikar.coachapp.ui.CoachViewModel
import com.zulfikar.coachapp.ui.components.FloatingNavItem
import com.zulfikar.coachapp.ui.components.FloatingPillBottomBar
import com.zulfikar.coachapp.ui.screens.CoachScreen
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.LaunchedEffect
import com.zulfikar.coachapp.data.gpx.GpxCacheManager
import com.zulfikar.coachapp.data.gpx.GpxParser
import com.zulfikar.coachapp.data.gpx.GpxRouteData
import com.zulfikar.coachapp.data.remote.GoalUpsertRequest
import com.zulfikar.coachapp.ui.screens.GoalsScreen
import com.zulfikar.coachapp.ui.screens.GpxViewerScreen
import com.zulfikar.coachapp.ui.screens.GuideHubScreen
import com.zulfikar.coachapp.ui.screens.LiveGuideScreen
import com.zulfikar.coachapp.ui.screens.LogScreen
import com.zulfikar.coachapp.ui.screens.LoginScreen
import com.zulfikar.coachapp.ui.screens.OnboardingScreen
import com.zulfikar.coachapp.ui.screens.ProfileScreen
import com.zulfikar.coachapp.ui.screens.PlanScreen
import com.zulfikar.coachapp.ui.screens.ShareStickerScreen
import com.zulfikar.coachapp.ui.screens.TodayScreen
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.CoachAppTheme
import com.zulfikar.coachapp.ui.theme.ThemePreferences
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class MainTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Default.Home),
    PLAN("Plan", Icons.Default.CalendarMonth),
    GUIDE("Guide", Icons.Default.Explore),
    COACH("Coach", Icons.Default.AutoAwesome),
    LOG("Log", Icons.Default.History)
}

class MainActivity : ComponentActivity() {
    private val pendingGpxIntentUri = mutableStateOf<Uri?>(null)
    private val pendingOpenTab = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingGpxIntentUri.value = extractGpxUri(intent)
        pendingOpenTab.value = intent?.getStringExtra("open_tab")
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            var isDarkTheme by remember { mutableStateOf(ThemePreferences.isDarkTheme(this@MainActivity)) }
            CoachAppTheme(darkTheme = isDarkTheme, dynamicColor = false) {
                CoachAppRoot(
                    externalGpxUri = pendingGpxIntentUri.value,
                    onExternalGpxConsumed = { pendingGpxIntentUri.value = null },
                    externalOpenTab = pendingOpenTab.value,
                    onExternalOpenTabConsumed = { pendingOpenTab.value = null },
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = { enabled ->
                        isDarkTheme = enabled
                        ThemePreferences.setDarkTheme(this@MainActivity, enabled)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractGpxUri(intent)?.let { pendingGpxIntentUri.value = it }
        intent.getStringExtra("open_tab")?.let { pendingOpenTab.value = it }
    }

    private fun extractGpxUri(intent: Intent?): Uri? {
        if (intent?.action != Intent.ACTION_VIEW) return null
        return intent.data
    }
}

@Composable
private fun CoachAppRoot(externalGpxUri: Uri? = null, onExternalGpxConsumed: () -> Unit = {}, externalOpenTab: String? = null, onExternalOpenTabConsumed: () -> Unit = {}, isDarkTheme: Boolean = true, onToggleDarkTheme: (Boolean) -> Unit = {}, viewModel: CoachViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.isInitializing) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                color = AthleticLime,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
        return
    }

    if (!uiState.isAuthenticated) {
        LoginScreen(
            initialBaseUrl = uiState.baseUrl,
            isLoading = uiState.isLoggingIn,
            errorMessage = uiState.loginError,
            onLogin = viewModel::login,
            onRegister = viewModel::register
        )
        return
    }

    if (uiState.needsOnboarding) {
        OnboardingScreen(
            isSaving = uiState.isSavingProfile,
            onComplete = { req ->
                viewModel.saveProfile(req, finishOnboarding = true)
            },
            onSkip = viewModel::skipOnboarding
        )
        return
    }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showProfile by rememberSaveable { mutableStateOf(false) }
    var showGoals by rememberSaveable { mutableStateOf(false) }
    var shareTargetActivity by remember { mutableStateOf<ActivityListItemDto?>(null) }
    var showShareStudio by rememberSaveable { mutableStateOf(false) }
    var pendingCoachMode by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val tabs = MainTab.entries
    val navItems = remember {
        tabs.map { FloatingNavItem(label = it.label, icon = it.icon) }
    }
    val isImeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    if (showShareStudio) {
        ShareStickerScreen(
            activity = shareTargetActivity,
            weeklyRecap = uiState.weeklyRecap,
            initialTemplate = if (shareTargetActivity != null) 2 else 3,
            onLoadWeeklyRecap = { viewModel.fetchWeeklyRecap() },
            onBack = {
                showShareStudio = false
                shareTargetActivity = null
            }
        )
        return
    }

    if (showProfile) {
        ProfileScreen(
            userName = uiState.userName,
            profile = uiState.athleteProfile,
            isSaving = uiState.isSavingProfile,
            onBack = { showProfile = false },
            isDarkTheme = isDarkTheme,
            onToggleDarkTheme = onToggleDarkTheme,
            onSave = { req ->
                viewModel.saveProfile(req) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onLogout = {
                showProfile = false
                viewModel.logout()
            }
        )
        return
    }

    var openedGpxRoute by remember { mutableStateOf<GpxRouteData?>(null) }
    var liveGuideRoute by remember { mutableStateOf<GpxRouteData?>(null) }
    var activeGpxRoute by remember { mutableStateOf<GpxRouteData?>(null) }
    var goalGpxRoute by remember { mutableStateOf<GpxRouteData?>(null) }

    LaunchedEffect(Unit) {
        if (activeGpxRoute == null) {
            activeGpxRoute = GpxCacheManager.loadActiveGpx(viewModel.getApplication())
        }
        if (goalGpxRoute == null) {
            goalGpxRoute = GpxCacheManager.loadGoalGpx(viewModel.getApplication())
        }
    }

    LaunchedEffect(uiState.goals, goalGpxRoute) {
        if (goalGpxRoute == null) {
            val primaryGoal = uiState.goals.firstOrNull { it.isPrimary } ?: uiState.goals.firstOrNull()
            if (primaryGoal != null && !primaryGoal.gpxFilename.isNullOrBlank()) {
                viewModel.downloadGoalGpx(primaryGoal.id, primaryGoal.gpxFilename, onError = {}) { route ->
                    if (route != null) { goalGpxRoute = route }
                }
            }
        }
    }

        LaunchedEffect(externalOpenTab) {
        when (externalOpenTab) {
            "guide" -> {
                showGoals = false
                selectedTabIndex = MainTab.GUIDE.ordinal
                onExternalOpenTabConsumed()
            }
            "coach" -> {
                showGoals = false
                selectedTabIndex = MainTab.COACH.ordinal
                onExternalOpenTabConsumed()
            }
            "today" -> {
                showGoals = false
                selectedTabIndex = MainTab.TODAY.ordinal
                onExternalOpenTabConsumed()
            }
        }
    }

    LaunchedEffect(externalGpxUri) {
        externalGpxUri?.let { uri ->
            val fileName = viewModel.resolveFileName(uri)
            GpxParser.parseFromUri(viewModel.getApplication(), uri, fileName)
                .onSuccess { route -> GpxCacheManager.saveActiveGpx(viewModel.getApplication(), uri, fileName); activeGpxRoute = route; openedGpxRoute = route }
                .onFailure { err ->
                    snackbarHostState.showSnackbar(err.message ?: "Gagal membaca file GPX.")
                }
            onExternalGpxConsumed()
        }
    }

    liveGuideRoute?.let { route ->
        LiveGuideScreen(
            route = route,
            nutritionNote = uiState.goals.firstOrNull { it.isPrimary }?.nutritionNotes,
            onBack = { liveGuideRoute = null }
        )
        return
    }

    openedGpxRoute?.let { route ->
        GpxViewerScreen(
            route = route,
            onBack = { openedGpxRoute = null },
            onStartLiveGuide = { gpx -> liveGuideRoute = gpx },
            onAskCoachStrategy = { gpx ->
                viewModel.sendCoachChat(gpx.toCoachSummaryPrompt())
                openedGpxRoute = null
                showGoals = false
                selectedTabIndex = MainTab.COACH.ordinal
            },
            onCreateGoalFromGpx = { gpx ->
                val req = GoalUpsertRequest(
                    title = gpx.name,
                    category = "trail_run",
                    eventDate = null,
                    targetDistanceKm = gpx.totalDistanceKm,
                    targetElevationM = gpx.elevationGainM,
                    elevationLossM = gpx.elevationLossM,
                    maxElevationM = gpx.maxElevationM,
                    minElevationM = gpx.minElevationM,
                    maxGradientPct = gpx.maxGradientPct,
                    targetDurationMin = null,
                    cutOffTimeMin = null,
                    targetPace = null,
                    terrainType = "Campuran",
                    location = null,
                    priority = "A",
                    status = "active",
                    isPrimary = false,
                    notes = "Dibuat dari GPX Viewer ()",
                    checkpointsNotes = null,
                    nutritionNotes = null,
                    targetGearId = null
                )
                viewModel.createGoalWithOptionalGpx(req, gpx.sourceUri) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
                openedGpxRoute = null
                viewModel.loadGoals()
                showGoals = true
            }
        )
        return
    }

    if (showGoals) {
        GoalsScreen(
            uiState = uiState,
            resolveFileName = viewModel::resolveFileName,
            onBack = { showGoals = false },
            onOpenLocalGpx = { uri ->
                val fileName = viewModel.resolveFileName(uri)
                GpxParser.parseFromUri(viewModel.getApplication(), uri, fileName)
                    .onSuccess { route -> GpxCacheManager.saveActiveGpx(viewModel.getApplication(), uri, fileName); activeGpxRoute = route; openedGpxRoute = route }
                    .onFailure { err ->
                        scope.launch { snackbarHostState.showSnackbar(err.message ?: "Gagal membaca file GPX.") }
                    }
            },
            onCreateGoal = { req, gpxUri ->
                if (gpxUri != null) {
                    val fileName = viewModel.resolveFileName(gpxUri)
                    GpxParser.parseFromUri(viewModel.getApplication(), gpxUri, fileName)
                        .onSuccess { route ->
                            GpxCacheManager.saveGoalGpx(viewModel.getApplication(), gpxUri, fileName)
                            goalGpxRoute = route
                        }
                }
                viewModel.createGoalWithOptionalGpx(req, gpxUri) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onUpdateGoal = viewModel::updateGoal,
            onUploadGoalGpx = { goalId, uri ->
                val fileName = viewModel.resolveFileName(uri)
                GpxParser.parseFromUri(viewModel.getApplication(), uri, fileName)
                    .onSuccess { route ->
                        GpxCacheManager.saveGoalGpx(viewModel.getApplication(), uri, fileName)
                        goalGpxRoute = route
                    }
                viewModel.uploadGoalGpx(goalId, uri) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onDeleteGoal = viewModel::deleteGoal,
            onActivateGoal = viewModel::activateGoal,
            onLoadRacePlan = viewModel::fetchRacePlan,
            onDismissRacePlan = viewModel::dismissRacePlan,
            onAskCoachGoal = { goal ->
                val dist = goal.targetDistanceKm?.let { String.format(java.util.Locale.US, "%.1f km", it) } ?: "-"
                val eg = goal.targetElevationM?.let { "+$it m" } ?: "-"
                val dateStr = goal.eventDate ?: "belum ditentukan"
                val prompt = "Tolong buatkan strategi latihan, pacing, dan nutrisi untuk goal saya \"${goal.title}\" (jarak $dist, elevasi $eg, target tanggal $dateStr)."
                viewModel.sendCoachChat(prompt)
                showGoals = false
                selectedTabIndex = MainTab.COACH.ordinal
            }
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = if (isImeOpen) 8.dp else 88.dp)
            )
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (isImeOpen) 0.dp else 88.dp)
            ) {
                when (tabs[selectedTabIndex]) {
                    MainTab.TODAY -> TodayScreen(
                        uiState = uiState,
                        healthConnectManager = viewModel.healthConnectManager,
                        onSyncHealthConnect = viewModel::syncHealthConnect,
                        onHealthSyncError = viewModel::setHealthSyncError,
                        onQuickCheckin = { doms, stairs, energy, painAreas ->
                            viewModel.submitCheckin(
                                checkinDate = LocalDate.now().toString(),
                                domsScore = doms,
                                stairsPain = stairs,
                                sleepHours = uiState.dashboard?.latestCheckin?.sleepHours,
                                energyScore = energy,
                                restingHr = null,
                                notes = "Quick check-in dari Today",
                                painAreas = painAreas
                            )
                        },
                        onMarkSessionDone = { session ->
                            val markingDone = session.status != "completed"
                            val next = if (markingDone) "completed" else "planned"
                            viewModel.updateScheduleStatus(session.id, next)
                            if (markingDone) {
                                scope.launch {
                                    val res = snackbarHostState.showSnackbar(
                                        message = "Misi selesai! Debrief ke Coach?",
                                        actionLabel = "Debrief",
                                        duration = SnackbarDuration.Long
                                    )
                                    if (res == SnackbarResult.ActionPerformed) {
                                        pendingCoachMode = "debrief"
                                        selectedTabIndex = MainTab.COACH.ordinal
                                    }
                                }
                            }
                        },
                        onAskCoach = {
                            val primaryGoal = uiState.goals.firstOrNull { it.isPrimary } ?: uiState.goals.firstOrNull()
                            if (primaryGoal != null) {
                                val dist = primaryGoal.targetDistanceKm?.let { String.format(java.util.Locale.US, "%.1f km", it) } ?: "-"
                                val eg = primaryGoal.targetElevationM?.let { "+$it m" } ?: "-"
                                val dateStr = primaryGoal.eventDate ?: "belum ditentukan"
                                val prompt = "Tolong buatkan strategi pacing, nutrisi, dan persiapan menuju goal saya \"${primaryGoal.title}\" (jarak $dist, elevasi $eg, target tanggal $dateStr)."
                                viewModel.sendCoachChat(prompt)
                            }
                            selectedTabIndex = MainTab.COACH.ordinal
                        },
                        onGoToPlan = { selectedTabIndex = MainTab.PLAN.ordinal },
                        onOpenGoals = {
                            viewModel.loadGoals()
                            showGoals = true
                        },
                        onOpenProfile = {
                            viewModel.loadProfile()
                            showProfile = true
                        },
                        isDarkTheme = isDarkTheme,
                        onToggleDarkTheme = onToggleDarkTheme,
                        onLogout = viewModel::logout
                    )
                    MainTab.PLAN -> PlanScreen(
                        uiState = uiState,
                        resolveFileName = viewModel::resolveFileName,
                        onRefresh = viewModel::loadDashboard,
                        onLoadMonth = viewModel::fetchMonthlySchedules,
                        onGenerateWeekly = { viewModel.generateWeeklyPlan(null) },
                        onCreateSchedule = viewModel::createSchedule,
                        onUpdateSchedule = viewModel::updateSchedule,
                        onUpdateScheduleStatus = viewModel::updateScheduleStatus,
                        onUploadScheduleGpx = { scheduleId, uri ->
                            viewModel.uploadScheduleGpx(scheduleId, uri) { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        },
                        onDeleteSchedule = viewModel::deleteSchedule
                    )
                    MainTab.GUIDE -> GuideHubScreen(
                        uiState = uiState,
                        activeRoute = activeGpxRoute,
                        goalRoute = goalGpxRoute,
                        onPickGoalGpxFile = { uri ->
                            val fileName = viewModel.resolveFileName(uri)
                            GpxParser.parseFromUri(viewModel.getApplication(), uri, fileName)
                                .onSuccess { route ->
                                    GpxCacheManager.saveGoalGpx(viewModel.getApplication(), uri, fileName)
                                    goalGpxRoute = route
                                    liveGuideRoute = route
                                }
                                .onFailure { err ->
                                    scope.launch { snackbarHostState.showSnackbar(err.message ?: "Gagal membaca file GPX.") }
                                }
                        },
                        onPickGpxFile = { uri ->
                            val fileName = viewModel.resolveFileName(uri)
                            GpxParser.parseFromUri(viewModel.getApplication(), uri, fileName)
                                .onSuccess { route ->
                                    GpxCacheManager.saveActiveGpx(viewModel.getApplication(), uri, fileName)
                                    activeGpxRoute = route
                                    liveGuideRoute = route
                                }
                                .onFailure { err ->
                                    scope.launch { snackbarHostState.showSnackbar(err.message ?: "Gagal membaca file GPX.") }
                                }
                        },
                        onOpenViewer = { route -> openedGpxRoute = route },
                        onStartLiveGuide = { route -> liveGuideRoute = route },
                        onClearRoute = {
                            GpxCacheManager.clearActiveGpx(viewModel.getApplication())
                            activeGpxRoute = null
                        },
                        onOpenGoals = {
                            viewModel.loadGoals()
                            showGoals = true
                        },
                        onAskCoach = {
                            val primaryGoal = uiState.goals.firstOrNull { it.isPrimary } ?: uiState.goals.firstOrNull()
                            if (primaryGoal != null) {
                                val dist = primaryGoal.targetDistanceKm?.let { String.format(java.util.Locale.US, "%.1f km", it) } ?: "-"
                                val eg = primaryGoal.targetElevationM?.let { "+$it m" } ?: "-"
                                val dateStr = primaryGoal.eventDate ?: "belum ditentukan"
                                val prompt = "Tolong buatkan strategi pacing, nutrisi, dan persiapan menuju goal saya \"${primaryGoal.title}\" (jarak $dist, elevasi $eg, target tanggal $dateStr)."
                                viewModel.sendCoachChat(prompt)
                            }
                            selectedTabIndex = MainTab.COACH.ordinal
                        }
                    )
                    MainTab.COACH -> CoachScreen(
                        uiState = uiState,
                        initialMode = pendingCoachMode,
                        onInitialModeConsumed = { pendingCoachMode = null },
                        onSendMessage = viewModel::sendCoachChat,
                        onApplyActionSchedule = { action ->
                            viewModel.applyCoachSchedule(action) { msg ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(msg)
                                }
                            }
                        },
                        onResetChat = viewModel::resetCoachChat
                    )
                    MainTab.LOG -> LogScreen(
                        uiState = uiState,
                        resolveFileName = viewModel::resolveFileName,
                        onRefreshActivities = viewModel::loadActivities,
                        onUpdateActivity = viewModel::updateActivity,
                        onDebriefActivity = { id, rpe, notes ->
                            viewModel.submitDebrief(id, rpe, notes) {
                                scope.launch { snackbarHostState.showSnackbar("Debrief AI tersimpan.") }
                            }
                        },
                        onShareActivity = { activity ->
                            shareTargetActivity = activity
                            showShareStudio = true
                        },
                        onShareWeeklyRecap = {
                            shareTargetActivity = null
                            viewModel.fetchWeeklyRecap {
                                showShareStudio = true
                            }
                        },
                        onImportActivity = viewModel::importActivity,
                        onRefreshGears = viewModel::loadGears,
                        onToggleGearStatus = viewModel::toggleGearStatus,
                        onCreateGear = viewModel::createGear
                    )
                }
            }

            if (!isImeOpen) {
                FloatingPillBottomBar(
                    items = navItems,
                    selectedIndex = selectedTabIndex,
                    onSelect = { selectedTabIndex = it },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}












