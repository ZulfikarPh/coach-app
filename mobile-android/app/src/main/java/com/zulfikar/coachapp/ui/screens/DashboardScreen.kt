package com.zulfikar.coachapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfikar.coachapp.data.remote.ActiveGoalDto
import com.zulfikar.coachapp.data.remote.ActivityListItemDto
import com.zulfikar.coachapp.data.remote.CardiacDriftItemDto
import com.zulfikar.coachapp.data.remote.CoachEvaluateResponse
import com.zulfikar.coachapp.data.remote.GearDto
import com.zulfikar.coachapp.data.remote.ReadinessDto
import com.zulfikar.coachapp.data.remote.ScheduleAdjustmentDto
import com.zulfikar.coachapp.data.remote.ScheduleUpsertRequest
import com.zulfikar.coachapp.data.remote.ScheduledSessionDto
import com.zulfikar.coachapp.ui.MainUiState
import com.zulfikar.coachapp.ui.components.CoachCard
import com.zulfikar.coachapp.ui.components.EmptyStateCard
import com.zulfikar.coachapp.ui.components.LoadingStateColumn
import com.zulfikar.coachapp.ui.components.SportBadge
import com.zulfikar.coachapp.ui.components.StatusBannerError
import com.zulfikar.coachapp.ui.theme.AthleticBackground
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.AthleticLimeContainer
import com.zulfikar.coachapp.ui.theme.AthleticOnLime
import com.zulfikar.coachapp.ui.theme.AthleticOutline
import com.zulfikar.coachapp.ui.theme.AthleticSurface
import com.zulfikar.coachapp.ui.theme.AthleticSurfaceElevated
import com.zulfikar.coachapp.ui.theme.AthleticTextPrimary
import com.zulfikar.coachapp.ui.theme.AthleticTextSecondary
import com.zulfikar.coachapp.ui.theme.MetricTextStyle
import com.zulfikar.coachapp.ui.theme.StatusCaution
import com.zulfikar.coachapp.ui.theme.StatusCautionContainer
import com.zulfikar.coachapp.ui.theme.StatusHighRisk
import com.zulfikar.coachapp.ui.theme.StatusHighRiskContainer
import com.zulfikar.coachapp.ui.theme.StatusOptimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val SCHEDULE_SPORT_TYPES = listOf("run", "trail_run", "hike", "cycling", "walk", "swim", "strength", "rest")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    onEvaluateCoach: (String?) -> Unit,
    onGenerateWeeklyPlan: (String?) -> Unit,
    onCreateSchedule: (ScheduleUpsertRequest) -> Unit,
    onUpdateSchedule: (Int, ScheduleUpsertRequest) -> Unit,
    onUpdateScheduleStatus: (Int, String) -> Unit,
    onDeleteSchedule: (Int) -> Unit,
    onApplyCoachAdjustments: (List<ScheduleAdjustmentDto>) -> Unit,
    onDismissCoachResult: () -> Unit,
    onDismissApplyMessage: () -> Unit
) {
    var contextNote by rememberSaveable { mutableStateOf("") }
    var showAddSchedule by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<ScheduledSessionDto?>(null) }
    var selectedDateIso by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val todayFormatted = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.forLanguageTag("id-ID")))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = uiState.userName.firstOrNull()?.uppercase() ?: "Z",
                                color = AthleticLime,
                                fontWeight = FontWeight.ExtraBold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Column {
                            Text(
                                text = "Halo, ${uiState.userName}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = todayFormatted,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !uiState.isLoadingDashboard,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = onLogout,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(40.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout", modifier = Modifier.size(18.dp))
                    }
                }
            )
        }
    ) { innerPadding ->
        val dashboard = uiState.dashboard

        if (uiState.isLoadingDashboard && dashboard == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                LoadingStateColumn("Memuat dashboard...")
            }
            return@Scaffold
        }

        val upcomingSessions = dashboard?.upcomingSessions.orEmpty()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!uiState.dashboardError.isNullOrBlank()) {
                item(key = "dash_error") { ErrorBanner(message = uiState.dashboardError) }
            }

            if (!uiState.coachApplyMessage.isNullOrBlank()) {
                item(key = "dash_apply_msg") {
                    Surface(
                        color = AthleticLimeContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AthleticLime.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AthleticLime, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    uiState.coachApplyMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AthleticLime
                                )
                            }
                            TextButton(onClick = onDismissApplyMessage) {
                                Text("OK", color = AthleticLime, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Hero Readiness Card (Solid Lime #A4EB3F)
            dashboard?.readiness?.let { readiness ->
                item(key = "readiness_hero") {
                    ReadinessHeroCard(readiness = readiness)
                }
            }

            // 7-Day Horizontal Calendar Strip
            item(key = "calendar_strip") {
                val scheduledDates = upcomingSessions.map { it.scheduledDate.take(10) }.toSet()
                WeekCalendarStrip(
                    selectedDateIso = selectedDateIso,
                    scheduledDates = scheduledDates,
                    onSelectDate = { selectedDateIso = it }
                )
            }

            // Rounded Bar Chart Volume 7 Hari (Compose Canvas)
            item(key = "volume_7d_chart") {
                Volume7dBarChartCard(
                    activities = uiState.activities,
                    fallbackTotalKm = dashboard?.stats7d?.totalDistanceKm
                )
            }

            // Bento Metric Grid + PB Row
            item(key = "bento_metrics") {
                val stats = dashboard?.stats7d
                val acwr = dashboard?.analytics?.acwr
                val driftList = dashboard?.analytics?.cardiacDrift.orEmpty()
                val pb = dashboard?.analytics?.personalBests

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Left tall card: Sparkline chart
                        SparklineMetricCard(
                            driftList = driftList,
                            activities = uiState.activities,
                            modifier = Modifier
                                .weight(1.08f)
                                .fillMaxHeight()
                        )

                        // Right stacked cards: ACWR & Volume 7 Hari
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val acwrColor = when (acwr?.status) {
                                "optimal" -> StatusOptimal
                                "high_risk" -> StatusHighRisk
                                else -> StatusCaution
                            }
                            val acwrLabel = when (acwr?.status) {
                                "optimal" -> "OPTIMAL"
                                "high_risk" -> "HIGH RISK"
                                else -> "CAUTION"
                            }
                            CoachCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, modifier = Modifier.size(14.dp), tint = acwrColor)
                                            Text("ACWR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = acwrColor.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = acwrLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = acwrColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = acwr?.ratio?.let { String.format(Locale.US, "%.2f", it) } ?: "-",
                                        style = MetricTextStyle.copy(fontSize = 24.sp, lineHeight = 28.sp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            CoachCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.AutoMirrored.Filled.DirectionsRun, contentDescription = null, modifier = Modifier.size(14.dp), tint = AthleticLime)
                                        Text("Volume 7 Hari", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = stats?.let { String.format(Locale.US, "%.1f km", it.totalDistanceKm) } ?: "-",
                                        style = MetricTextStyle.copy(fontSize = 22.sp, lineHeight = 26.sp),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stats?.let { "${it.runCount}x lari · Z2 ≤${it.maxHrCapZone2}" } ?: "-",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Personal Best Row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PbMiniCard(
                            title = "Long Run PB",
                            value = pb?.longestRun?.let { String.format(Locale.US, "%.1f km", it.distanceKm) } ?: "-",
                            subtitle = pb?.longestRun?.avgPaceSecPerKm?.let { formatPaceShort(it) } ?: "-",
                            icon = Icons.Default.EmojiEvents,
                            modifier = Modifier.weight(1f)
                        )
                        PbMiniCard(
                            title = "PB 5K",
                            value = pb?.best5k?.avgPaceSecPerKm?.let { formatPaceShort(it) } ?: "-",
                            subtitle = pb?.best5k?.activityDate?.take(10) ?: "Belum ada",
                            icon = Icons.Default.Speed,
                            modifier = Modifier.weight(1f)
                        )
                        PbMiniCard(
                            title = "PB 10K",
                            value = pb?.best10k?.avgPaceSecPerKm?.let { formatPaceShort(it) } ?: "-",
                            subtitle = pb?.best10k?.activityDate?.take(10) ?: "Belum ada",
                            icon = Icons.Default.Speed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Active Goal Card
            dashboard?.activeGoal?.let { goal ->
                item(key = "active_goal_card") { ActiveGoalCard(goal = goal) }
            }

            // Gemini Coach Card
            item(key = "coach_card") {
                CoachActionCard(
                    contextNote = contextNote,
                    onContextNoteChange = { contextNote = it },
                    isEvaluating = uiState.isEvaluatingCoach,
                    isGeneratingPlan = uiState.isGeneratingPlan,
                    errorMessage = uiState.coachError,
                    onEvaluate = { onEvaluateCoach(contextNote) },
                    onGenerateWeekly = { onGenerateWeeklyPlan(contextNote) }
                )
            }

            // Upcoming Sessions Header + Pill Add Button
            item(key = "schedule_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Jadwal Terdekat",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedButton(
                        onClick = { showAddSchedule = true },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, AthleticLime.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AthleticLime),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah Jadwal", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (upcomingSessions.isEmpty()) {
                item(key = "schedule_empty") {
                    EmptyStateCard(
                        title = "Belum ada jadwal latihan",
                        subtitle = "Tekan \"Generate 7 Hari\" di atas atau \"+ Tambah Jadwal\" untuk mulai."
                    )
                }
            } else {
                items(upcomingSessions, key = { "session_${it.id}" }) { session ->
                    SessionCard(
                        session = session,
                        onMarkDone = {
                            val next = if (session.status == "completed") "planned" else "completed"
                            onUpdateScheduleStatus(session.id, next)
                        },
                        onEdit = { editingSession = session },
                        onDelete = { onDeleteSchedule(session.id) }
                    )
                }
            }

            // Gears Summary
            item(key = "gear_header") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Ringkasan Gear",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (dashboard?.gears.isNullOrEmpty()) {
                item(key = "gear_empty") {
                    EmptyStateCard(title = "Belum ada gear", subtitle = "Tambahkan gear di tab Gear.")
                }
            } else {
                items(dashboard!!.gears, key = { "gear_${it.id}" }) { gear ->
                    GearSummaryRow(gear = gear)
                }
            }

            item(key = "dash_bottom_spacer") { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showAddSchedule) {
        ScheduleFormDialog(
            initial = null,
            onDismiss = { showAddSchedule = false },
            onSave = { req ->
                onCreateSchedule(req)
                showAddSchedule = false
            }
        )
    }

    editingSession?.let { target ->
        ScheduleFormDialog(
            initial = target,
            onDismiss = { editingSession = null },
            onSave = { req ->
                onUpdateSchedule(target.id, req)
                editingSession = null
            }
        )
    }

    uiState.coachEvaluation?.let { evaluation ->
        CoachResultDialog(
            evaluation = evaluation,
            isApplying = uiState.isApplyingCoach,
            onApply = { onApplyCoachAdjustments(evaluation.scheduleAdjustments) },
            onGenerateWeekly = {
                onDismissCoachResult()
                onGenerateWeeklyPlan(contextNote)
            },
            onDismiss = onDismissCoachResult
        )
    }
}

@Composable
private fun ReadinessHeroCard(readiness: ReadinessDto) {
    val pillLabel = when {
        readiness.recommendation.contains("rest", ignoreCase = true) || readiness.zone == "red" -> "REST"
        readiness.recommendation.contains("easy", ignoreCase = true) || readiness.zone == "yellow" -> "EASY"
        else -> "OPTIMAL"
    }
    val pillTextColor = when (readiness.zone) {
        "red" -> StatusHighRisk
        "yellow" -> StatusCaution
        else -> AthleticLime
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = AthleticLime,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Readiness Hari Ini",
                    style = MaterialTheme.typography.titleSmall,
                    color = AthleticOnLime.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Text(
                        text = pillLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = pillTextColor,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${readiness.score}",
                    style = MetricTextStyle.copy(fontSize = 48.sp, lineHeight = 50.sp),
                    color = AthleticOnLime
                )
                Text(
                    text = "/ 100",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AthleticOnLime.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Text(
                text = readiness.message,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = AthleticOnLime.copy(alpha = 0.9f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WeekCalendarStrip(
    selectedDateIso: String,
    scheduledDates: Set<String>,
    onSelectDate: (String) -> Unit
) {
    val today = remember { LocalDate.now() }
    val days = remember(today) { (0..6).map { today.plusDays(it.toLong()) } }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        days.forEach { day ->
            val iso = day.toString()
            val isSelected = iso == selectedDateIso
            val hasSchedule = scheduledDates.contains(iso)
            val dayName = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("id-ID"))
                .take(3)
                .uppercase(Locale.getDefault())

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isSelected) AthleticLime else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isSelected) AthleticLime else MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectDate(iso) }
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) AthleticOnLime.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = day.dayOfMonth.toString(),
                        style = MetricTextStyle.copy(fontSize = 15.sp, lineHeight = 18.sp),
                        color = if (isSelected) AthleticOnLime else MaterialTheme.colorScheme.onSurface
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isSelected && hasSchedule -> AthleticOnLime
                                    hasSchedule -> AthleticLime
                                    else -> Color.Transparent
                                }
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun Volume7dBarChartCard(
    activities: List<ActivityListItemDto>,
    fallbackTotalKm: Double?
) {
    val today = LocalDate.now()
    val days = (6 downTo 0).map { offset -> today.minusDays(offset.toLong()) }
    val dailyTotals = days.map { day ->
        val dayStr = day.toString()
        val km = activities
            .filter { it.activityDate?.startsWith(dayStr) == true }
            .sumOf { it.distanceKm }
        day to km
    }
    val maxKm = (dailyTotals.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
    val totalWeekKm = dailyTotals.sumOf { it.second }.takeIf { it > 0.0 } ?: (fallbackTotalKm ?: 0.0)

    CoachCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Volume 7 Hari Terakhir",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = String.format(Locale.US, "%.2f km", totalWeekKm),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AthleticLime
                )
            }
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                val count = dailyTotals.size
                val slotWidth = size.width / count
                val barWidth = slotWidth * 0.42f
                val pillRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                dailyTotals.forEachIndexed { idx, (_, km) ->
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    // Dark track
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = pillRadius
                    )
                    // Lime pill bar
                    val ratio = (km / maxKm).toFloat().coerceIn(0f, 1f)
                    if (ratio > 0f) {
                        val barHeight = (size.height * ratio).coerceAtLeast(barWidth)
                        drawRoundRect(
                            color = AthleticLime,
                            topLeft = Offset(left, size.height - barHeight),
                            size = Size(barWidth, barHeight),
                            cornerRadius = pillRadius
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                dailyTotals.forEach { (day, km) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("id-ID")).take(3),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (km > 0.0) {
                            Text(
                                text = String.format(Locale.US, "%.1f", km),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AthleticLime
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SparklineMetricCard(
    driftList: List<CardiacDriftItemDto>,
    activities: List<ActivityListItemDto>,
    modifier: Modifier = Modifier
) {
    val hrPoints = driftList.reversed().map { it.avgHr.toFloat() }
        .ifEmpty { activities.mapNotNull { it.avgHr?.toFloat() }.take(7).reversed() }
    val latestDrift = driftList.firstOrNull()
    val displayTitle = if (latestDrift != null) "Cardiac Drift" else "Tren Avg HR"
    val displayValue = latestDrift?.let { "${if (it.driftBpm >= 0) "+" else ""}${it.driftBpm} bpm" }
        ?: hrPoints.lastOrNull()?.let { "${it.toInt()} bpm" }
        ?: "-"
    val displaySubtitle = latestDrift?.let {
        String.format(Locale.US, "%s%.1f%% · %d→%d", if (it.driftPct >= 0) "+" else "", it.driftPct, it.first2kmAvgHr, it.avgHr)
    } ?: if (hrPoints.isNotEmpty()) "${hrPoints.size} sesi terakhir" else "Belum ada data HR"

    CoachCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Favorite, contentDescription = null, modifier = Modifier.size(14.dp), tint = AthleticLime)
                    Text(displayTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = displayValue,
                    style = MetricTextStyle.copy(fontSize = 24.sp, lineHeight = 28.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Sparkline Canvas
            val sparkBgColor = MaterialTheme.colorScheme.background
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(vertical = 6.dp)
            ) {
                val points = if (hrPoints.size >= 2) hrPoints else listOf(128f, 132f, 130f, 136f, 133f)
                val minV = points.minOrNull() ?: 0f
                val maxV = (points.maxOrNull() ?: 1f).let { if (it - minV < 1f) minV + 1f else it }
                val stepX = size.width / (points.size - 1).coerceAtLeast(1)
                val coords = points.mapIndexed { idx, v ->
                    val x = idx * stepX
                    val y = size.height - ((v - minV) / (maxV - minV)) * (size.height * 0.8f) - size.height * 0.1f
                    Offset(x, y)
                }

                val strokePath = Path().apply {
                    coords.forEachIndexed { idx, pt ->
                        if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(coords.last().x, size.height)
                    lineTo(coords.first().x, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(AthleticLime.copy(alpha = 0.25f), Color.Transparent)
                    )
                )
                drawPath(
                    path = strokePath,
                    color = AthleticLime,
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                val peak = coords.maxByOrNull { -it.y } ?: coords.last()
                drawCircle(color = sparkBgColor, radius = 6f, center = peak)
                drawCircle(color = AthleticLime, radius = 4f, center = peak)
            }

            Text(
                text = displaySubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PbMiniCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    CoachCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(13.dp), tint = AthleticLime)
                Text(
                    title,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MetricTextStyle.copy(fontSize = 15.sp, lineHeight = 19.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActiveGoalCard(goal: ActiveGoalDto) {
    CoachCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AthleticLimeContainer)
                    .border(1.dp, AthleticLime.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Terrain,
                    contentDescription = "Goal Aktif",
                    tint = AthleticLime,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Flag, contentDescription = null, tint = AthleticLime, modifier = Modifier.size(13.dp))
                    Text("Goal Aktif", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    goal.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SportBadge(sportType = goal.sportType)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            text = "PRIORITY ${goal.priority.uppercase(Locale.getDefault())}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = AthleticLime,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachActionCard(
    contextNote: String,
    onContextNoteChange: (String) -> Unit,
    isEvaluating: Boolean,
    isGeneratingPlan: Boolean,
    errorMessage: String?,
    onEvaluate: () -> Unit,
    onGenerateWeekly: () -> Unit
) {
    CoachCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(AthleticLimeContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AthleticLime, modifier = Modifier.size(18.dp))
                }
                Text(
                    "Gemini AI Coach",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            OutlinedTextField(
                value = contextNote,
                onValueChange = onContextNoteChange,
                label = { Text("Catatan kondisi (opsional)") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AthleticLime,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedLabelColor = AthleticLime,
                    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    cursorColor = AthleticLime
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (!errorMessage.isNullOrBlank()) {
                ErrorBanner(message = errorMessage)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onEvaluate,
                    enabled = !isEvaluating && !isGeneratingPlan,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AthleticLime,
                        contentColor = AthleticOnLime
                    )
                ) {
                    if (isEvaluating) {
                        CircularProgressIndicator(color = AthleticOnLime, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text("Evaluasi", fontWeight = FontWeight.Bold)
                    }
                }
                OutlinedButton(
                    onClick = onGenerateWeekly,
                    enabled = !isEvaluating && !isGeneratingPlan,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, AthleticLime),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AthleticLime)
                ) {
                    if (isGeneratingPlan) {
                        CircularProgressIndicator(color = AthleticLime, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text("Generate 7 Hari", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCard(
    session: ScheduledSessionDto,
    onMarkDone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isCompleted = session.status == "completed"
    val isSkipped = session.status == "skipped"
    val (statusLabel, statusBg, statusFg) = when {
        isCompleted -> Triple("SELESAI", AthleticLimeContainer, AthleticLime)
        isSkipped -> Triple("DILEWATI", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        else -> Triple("TERJADWAL", AthleticLime.copy(alpha = 0.14f), AthleticLime)
    }

    CoachCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(AthleticLimeContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = sportIcon(session.sportType),
                    contentDescription = null,
                    tint = AthleticLime,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(session.scheduledDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(shape = RoundedCornerShape(999.dp), color = statusBg) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                fontWeight = FontWeight.Bold,
                                color = statusFg,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                SportBadge(sportType = session.sportType)

                Text(
                    session.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    session.targetDistanceKm?.let { SessionMetricChip(String.format(Locale.US, "%.1f km", it)) }
                    session.targetDurationMin?.let { SessionMetricChip("$it mnt") }
                    session.targetHrMax?.let { SessionMetricChip("HR ≤ $it") }
                }

                if (!session.coachNote.isNullOrBlank()) {
                    Text(
                        session.coachNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onMarkDone,
                        modifier = Modifier.size(40.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = if (isCompleted) AthleticLimeContainer else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isCompleted) AthleticLime else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Tandai selesai", modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(40.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit jadwal", modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(40.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = StatusHighRiskContainer,
                            contentColor = StatusHighRisk
                        )
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus jadwal", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionMetricChip(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun GearSummaryRow(gear: GearDto) {
    val km = gear.totalKm ?: gear.totalDistanceKm
    val maxKm = (gear.maxDistanceKm ?: 600.0).coerceAtLeast(1.0)
    val progress = (km / maxKm).toFloat().coerceIn(0f, 1f)

    CoachCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(AthleticLimeContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = sportIcon(gear.category),
                    contentDescription = null,
                    tint = AthleticLime,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        gear.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f / %.0f km", km, maxKm),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AthleticLime
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = AthleticLime,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }
    }
}

private fun sportIcon(type: String): ImageVector = when (type.lowercase(Locale.getDefault())) {
    "trail", "trail_run", "hike" -> Icons.Rounded.Terrain
    "cycling" -> Icons.AutoMirrored.Filled.DirectionsBike
    "walk" -> Icons.AutoMirrored.Filled.DirectionsWalk
    "swim" -> Icons.Default.Pool
    "strength" -> Icons.Default.FitnessCenter
    "rest" -> Icons.Default.SelfImprovement
    else -> Icons.AutoMirrored.Filled.DirectionsRun
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleFormDialog(
    initial: ScheduledSessionDto?,
    onDismiss: () -> Unit,
    onSave: (ScheduleUpsertRequest) -> Unit
) {
    var date by remember { mutableStateOf(initial?.scheduledDate ?: LocalDate.now().toString()) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var sportType by remember { mutableStateOf(initial?.sportType ?: "run") }
    var sportExpanded by remember { mutableStateOf(false) }
    var distance by remember { mutableStateOf(initial?.targetDistanceKm?.toString() ?: "") }
    var duration by remember { mutableStateOf(initial?.targetDurationMin?.toString() ?: "") }
    var hrMax by remember { mutableStateOf(initial?.targetHrMax?.toString() ?: "") }
    var intensity by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf(initial?.coachNote ?: "") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AthleticLime,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = AthleticLime,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text(if (initial == null) "Tambah Jadwal" else "Edit Jadwal", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Tanggal (YYYY-MM-DD)") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors)
                ExposedDropdownMenuBox(expanded = sportExpanded, onExpandedChange = { sportExpanded = !sportExpanded }) {
                    OutlinedTextField(
                        value = sportType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Jenis Olahraga") },
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sportExpanded) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = sportExpanded, onDismissRequest = { sportExpanded = false }, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                        SCHEDULE_SPORT_TYPES.forEach { s ->
                            DropdownMenuItem(text = { Text(s, color = MaterialTheme.colorScheme.onSurface) }, onClick = { sportType = s; sportExpanded = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = distance, onValueChange = { distance = it }, label = { Text("Km") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Menit") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = hrMax, onValueChange = { hrMax = it }, label = { Text("HR Max") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = intensity, onValueChange = { intensity = it }, label = { Text("Intensitas (opsional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Catatan") }, maxLines = 2, shape = RoundedCornerShape(12.dp), colors = fieldColors)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ScheduleUpsertRequest(
                            scheduledDate = date.trim(),
                            title = title.trim(),
                            sportType = sportType,
                            targetDistanceKm = distance.replace(',', '.').toDoubleOrNull(),
                            targetDurationMin = duration.toIntOrNull(),
                            targetHrMax = hrMax.toIntOrNull(),
                            intensity = intensity.ifBlank { null },
                            notes = notes.ifBlank { null }
                        )
                    )
                },
                enabled = title.isNotBlank() && date.isNotBlank(),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AthleticLime, contentColor = AthleticOnLime)
            ) { Text("Simpan", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

@Composable
private fun CoachResultDialog(
    evaluation: CoachEvaluateResponse,
    isApplying: Boolean,
    onApply: () -> Unit,
    onGenerateWeekly: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AthleticLime)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Evaluasi Gemini Coach", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(evaluation.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                if (evaluation.warnings.isNotEmpty()) {
                    Surface(
                        color = StatusCautionContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusCaution.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = StatusCaution, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Peringatan", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = StatusCaution)
                            }
                            evaluation.warnings.forEach { w ->
                                Text("• $w", style = MaterialTheme.typography.bodySmall, color = StatusCaution)
                            }
                        }
                    }
                }
                if (evaluation.scheduleAdjustments.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Text("Penyesuaian Jadwal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    evaluation.scheduleAdjustments.forEach { adj ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    "${adj.action.uppercase(Locale.getDefault())} · ${adj.newTitle ?: "Sesi #${adj.sessionId ?: "-"}"}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = AthleticLime
                                )
                                Text(adj.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (evaluation.scheduleAdjustments.isNotEmpty()) {
                Button(
                    onClick = onApply,
                    enabled = !isApplying,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AthleticLime, contentColor = AthleticOnLime)
                ) { Text(if (isApplying) "Menerapkan..." else "Terapkan Jadwal", fontWeight = FontWeight.Bold) }
            } else if (evaluation.shouldGeneratePlan) {
                Button(
                    onClick = onGenerateWeekly,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AthleticLime, contentColor = AthleticOnLime)
                ) { Text("Generate 7 Hari", fontWeight = FontWeight.Bold) }
            } else {
                TextButton(onClick = onDismiss) { Text("Tutup", color = AthleticLime) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isApplying) { Text("Tutup", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
    )
}

private fun formatPaceShort(sec: Int): String {
    if (sec <= 0) return "-"
    return String.format(Locale.US, "%d:%02d/km", sec / 60, sec % 60)
}

@Composable
internal fun ErrorBanner(message: String) {
    StatusBannerError(message = message)
}