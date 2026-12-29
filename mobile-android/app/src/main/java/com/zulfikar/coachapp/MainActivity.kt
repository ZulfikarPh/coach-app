package com.zulfikar.coachapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zulfikar.coachapp.data.remote.ActivityListItemDto
import com.zulfikar.coachapp.ui.CoachViewModel
import com.zulfikar.coachapp.ui.screens.CoachScreen
import com.zulfikar.coachapp.ui.screens.GoalsScreen
import com.zulfikar.coachapp.ui.screens.LogScreen
import com.zulfikar.coachapp.ui.screens.LoginScreen
import com.zulfikar.coachapp.ui.screens.PlanScreen
import com.zulfikar.coachapp.ui.screens.ShareStickerScreen
import com.zulfikar.coachapp.ui.screens.TodayScreen
import com.zulfikar.coachapp.ui.theme.CoachAppTheme
import java.time.LocalDate

private enum class MainTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Default.Home),
    PLAN("Plan", Icons.Default.CalendarMonth),
    COACH("Coach", Icons.Default.AutoAwesome),
    LOG("Log", Icons.Default.History)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CoachAppTheme {
                CoachAppRoot()
            }
        }
    }
}

@Composable
private fun CoachAppRoot(viewModel: CoachViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.isInitializing) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (!uiState.isAuthenticated) {
        LoginScreen(
            initialBaseUrl = uiState.baseUrl,
            isLoading = uiState.isLoggingIn,
            errorMessage = uiState.loginError,
            onLogin = viewModel::login
        )
        return
    }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var showGoals by rememberSaveable { mutableStateOf(false) }
    var shareTargetActivity by remember { mutableStateOf<ActivityListItemDto?>(null) }
    var showShareStudio by rememberSaveable { mutableStateOf(false) }
    var pendingCoachMode by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val tabs = MainTab.entries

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

    if (showGoals) {
        GoalsScreen(
            uiState = uiState,
            resolveFileName = viewModel::resolveFileName,
            onBack = { showGoals = false },
            onCreateGoal = { req, gpxUri ->
                viewModel.createGoalWithOptionalGpx(req, gpxUri) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onUpdateGoal = viewModel::updateGoal,
            onUploadGoalGpx = { goalId, uri ->
                viewModel.uploadGoalGpx(goalId, uri) { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                }
            },
            onDeleteGoal = viewModel::deleteGoal,
            onActivateGoal = viewModel::activateGoal,
            onLoadRacePlan = viewModel::fetchRacePlan,
            onDismissRacePlan = viewModel::dismissRacePlan
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selectedTabIndex == index,
                        onClick = { selectedTabIndex = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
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
                    onAskCoach = { selectedTabIndex = MainTab.COACH.ordinal },
                    onGoToPlan = { selectedTabIndex = MainTab.PLAN.ordinal },
                    onOpenGoals = {
                        viewModel.loadGoals()
                        showGoals = true
                    },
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
    }
}
