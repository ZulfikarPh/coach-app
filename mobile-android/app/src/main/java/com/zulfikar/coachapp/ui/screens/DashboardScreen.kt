package com.zulfikar.coachapp.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfikar.coachapp.data.remote.ActiveGoalDto
import com.zulfikar.coachapp.data.remote.ActivityListItemDto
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
import com.zulfikar.coachapp.ui.theme.CoachAmberContainer
import com.zulfikar.coachapp.ui.theme.CoachGreenContainer
import com.zulfikar.coachapp.ui.theme.CoachGreenPrimary
import com.zulfikar.coachapp.ui.theme.CoachOnAmberContainer
import com.zulfikar.coachapp.ui.theme.CoachOnGreenContainer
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
    val todayFormatted = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.forLanguageTag("id-ID")))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = uiState.userName.firstOrNull()?.uppercase() ?: "Z",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Column {
                            Text("Dashboard", fontWeight = FontWeight.Bold)
                            Text(
                                text = todayFormatted,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh, enabled = !uiState.isLoadingDashboard) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout")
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

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!uiState.dashboardError.isNullOrBlank()) {
                item(key = "dash_error") { ErrorBanner(message = uiState.dashboardError) }
            }

            if (!uiState.coachApplyMessage.isNullOrBlank()) {
                item(key = "dash_apply_msg") {
                    Surface(
                        color = CoachGreenContainer,
                        shape = RoundedCornerShape(14.dp),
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
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CoachOnGreenContainer, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(uiState.coachApplyMessage, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = CoachOnGreenContainer)
                            }
                            TextButton(onClick = onDismissApplyMessage) { Text("OK") }
                        }
                    }
                }
            }

            // Hero Readiness Card (Gradient)
            dashboard?.readiness?.let { readiness ->
                item(key = "readiness_hero") {
                    ReadinessHeroCard(readiness = readiness)
                }
            }

            // Active Goal Card with Terrain Icon
            dashboard?.activeGoal?.let { goal ->
                item(key = "active_goal_card") { ActiveGoalCard(goal = goal) }
            }

            // Modern 2-column Analytics Grid
            item(key = "analytics_grid") {
                val stats = dashboard?.stats7d
                val acwr = dashboard?.analytics?.acwr
                val drift = dashboard?.analytics?.cardiacDrift?.firstOrNull()
                val pb = dashboard?.analytics?.personalBests

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricGridCard(
                            title = "Volume 7 Hari",
                            value = stats?.let { String.format(Locale.US, "%.2f km", it.totalDistanceKm) } ?: "-",
                            subtitle = stats?.let { "${it.runCount}x lari · Z2 ≤${it.maxHrCapZone2}" } ?: "-",
                            icon = Icons.AutoMirrored.Filled.DirectionsRun,
                            modifier = Modifier.weight(1f)
                        )
                        MetricGridCard(
                            title = "ACWR",
                            value = acwr?.ratio?.let { String.format(Locale.US, "%.2f", it) } ?: "-",
                            subtitle = when (acwr?.status) {
                                "optimal" -> "OPTIMAL"
                                "high_risk" -> "RISIKO TINGGI"
                                else -> "RENDAH"
                            },
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricGridCard(
                            title = "Cardiac Drift",
                            value = drift?.let { "${if (it.driftBpm >= 0) "+" else ""}${it.driftBpm} bpm" } ?: "-",
                            subtitle = drift?.let { String.format(Locale.US, "%s%.1f%% · %d→%d", if (it.driftPct >= 0) "+" else "", it.driftPct, it.first2kmAvgHr, it.avgHr) } ?: "Belum ada data HR",
                            icon = Icons.Default.Favorite,
                            modifier = Modifier.weight(1f)
                        )
                        MetricGridCard(
                            title = "Long Run PB",
                            value = pb?.longestRun?.let { String.format(Locale.US, "%.2f km", it.distanceKm) } ?: "-",
                            subtitle = pb?.longestRun?.avgPaceSecPerKm?.let { formatPaceShort(it) } ?: "-",
                            icon = Icons.Default.EmojiEvents,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricGridCard(
                            title = "PB 5K",
                            value = pb?.best5k?.avgPaceSecPerKm?.let { formatPaceShort(it) } ?: "-",
                            subtitle = pb?.best5k?.activityDate ?: "Belum tercapai",
                            icon = Icons.Default.Speed,
                            modifier = Modifier.weight(1f)
                        )
                        MetricGridCard(
                            title = "PB 10K",
                            value = pb?.best10k?.avgPaceSecPerKm?.let { formatPaceShort(it) } ?: "-",
                            subtitle = pb?.best10k?.activityDate ?: "Belum tercapai",
                            icon = Icons.Default.Speed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Mini 7-Day Volume Bar Chart (Compose Canvas)
            item(key = "volume_7d_chart") {
                Volume7dBarChartCard(activities = uiState.activities)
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

            // Upcoming Sessions Header + Add Button
            item(key = "schedule_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Jadwal Terdekat", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = { showAddSchedule = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah Jadwal")
                    }
                }
            }

            if (dashboard?.upcomingSessions.isNullOrEmpty()) {
                item(key = "schedule_empty") {
                    EmptyStateCard(
                        title = "Belum ada jadwal latihan",
                        subtitle = "Tekan \"Generate 7 Hari\" di atas atau \"+ Tambah Jadwal\" untuk mulai."
                    )
                }
            } else {
                items(dashboard!!.upcomingSessions, key = { "session_${it.id}" }) { session ->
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
                Text("Ringkasan Gear", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
    val gradient = when (readiness.zone) {
        "green" -> Brush.linearGradient(listOf(Color(0xFF004D40), Color(0xFF00897B)))
        "red" -> Brush.linearGradient(listOf(Color(0xFFB91C1C), Color(0xFFEF4444)))
        else -> Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFFF59E0B)))
    }
    val zoneLabel = when (readiness.zone) {
        "green" -> "HIJAU"
        "red" -> "MERAH"
        else -> "KUNING"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(gradient)
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Readiness Hari Ini", style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.SemiBold)
                Surface(shape = RoundedCornerShape(999.dp), color = Color.White.copy(alpha = 0.22f)) {
                    Text(
                        text = "$zoneLabel · ${readiness.recommendation.replace('_', ' ').uppercase(Locale.getDefault())}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${readiness.score}",
                    fontSize = 46.sp,
                    lineHeight = 48.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "/ 100",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Text(
                text = readiness.message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.95f)
            )
        }
    }
}

@Composable
private fun ActiveGoalCard(goal: ActiveGoalDto) {
    CoachCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Goal Aktif", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Text(goal.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SportBadge(sportType = goal.sportType)
                    Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)) {
                        Text(
                            text = goal.priority.uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.Rounded.Terrain,
                contentDescription = "Trail Goal",
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                modifier = Modifier.size(56.dp)
            )
        }
    }
}

@Composable
private fun Volume7dBarChartCard(activities: List<ActivityListItemDto>) {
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
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val totalWeekKm = dailyTotals.sumOf { it.second }

    CoachCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Grafik Volume 7 Hari", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = String.format(Locale.US, "%.2f km", totalWeekKm),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
            ) {
                val count = dailyTotals.size
                val slotWidth = size.width / count
                val barWidth = slotWidth * 0.52f
                dailyTotals.forEachIndexed { idx, (_, km) ->
                    val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                    // Track
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    // Fill bar
                    val ratio = (km / maxKm).toFloat().coerceIn(0f, 1f)
                    if (ratio > 0f) {
                        val barHeight = (size.height * ratio).coerceAtLeast(8f)
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, size.height - barHeight),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(12f, 12f)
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
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricGridCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    CoachCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Gemini AI Coach", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = contextNote,
                onValueChange = onContextNoteChange,
                label = { Text("Catatan kondisi (opsional)") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            if (!errorMessage.isNullOrBlank()) {
                ErrorBanner(message = errorMessage)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onEvaluate,
                    enabled = !isEvaluating && !isGeneratingPlan,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isEvaluating) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text("Evaluasi", fontWeight = FontWeight.SemiBold)
                    }
                }
                OutlinedButton(
                    onClick = onGenerateWeekly,
                    enabled = !isEvaluating && !isGeneratingPlan,
                    modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isGeneratingPlan) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text("Generate 7 Hari", fontWeight = FontWeight.SemiBold)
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
        isCompleted -> Triple("SELESAI", CoachGreenContainer, CoachOnGreenContainer)
        isSkipped -> Triple("DILEWATI", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        else -> Triple("TERJADWAL", CoachGreenPrimary.copy(alpha = 0.12f), CoachGreenPrimary)
    }

    CoachCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Circular sport icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = sportIcon(session.sportType),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(session.scheduledDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(shape = RoundedCornerShape(999.dp), color = statusBg) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusFg,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onMarkDone, modifier = Modifier.size(28.dp)) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Tandai selesai",
                                modifier = Modifier.size(18.dp),
                                tint = if (isCompleted) CoachGreenPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit jadwal", modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Hapus jadwal", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                Text(session.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    session.targetDistanceKm?.let { Text(String.format(Locale.US, "%.1f km", it), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium) }
                    session.targetDurationMin?.let { Text("$it mnt", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium) }
                    session.targetHrMax?.let { Text("HR ≤ $it bpm", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium) }
                }
                if (!session.coachNote.isNullOrBlank()) {
                    Text(session.coachNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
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
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = sportIcon(gear.category),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(gear.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = String.format(Locale.US, "%.1f / %.0f km", km, maxKm),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Jadwal" else "Edit Jadwal", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Tanggal (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul") }, singleLine = true)
                ExposedDropdownMenuBox(expanded = sportExpanded, onExpandedChange = { sportExpanded = !sportExpanded }) {
                    OutlinedTextField(
                        value = sportType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Jenis Olahraga") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sportExpanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = sportExpanded, onDismissRequest = { sportExpanded = false }) {
                        SCHEDULE_SPORT_TYPES.forEach { s ->
                            DropdownMenuItem(text = { Text(s) }, onClick = { sportType = s; sportExpanded = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = distance, onValueChange = { distance = it }, label = { Text("Km") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Menit") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = hrMax, onValueChange = { hrMax = it }, label = { Text("HR Max") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = intensity, onValueChange = { intensity = it }, label = { Text("Intensitas (opsional)") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Catatan") }, maxLines = 2)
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
                enabled = title.isNotBlank() && date.isNotBlank()
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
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
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Evaluasi Gemini Coach", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(evaluation.summary, style = MaterialTheme.typography.bodyMedium)
                if (evaluation.warnings.isNotEmpty()) {
                    Surface(color = CoachAmberContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = CoachOnAmberContainer, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Peringatan", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = CoachOnAmberContainer)
                            }
                            evaluation.warnings.forEach { w ->
                                Text("• $w", style = MaterialTheme.typography.bodySmall, color = CoachOnAmberContainer)
                            }
                        }
                    }
                }
                if (evaluation.scheduleAdjustments.isNotEmpty()) {
                    HorizontalDivider()
                    Text("Penyesuaian Jadwal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    evaluation.scheduleAdjustments.forEach { adj ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("${adj.action.uppercase(Locale.getDefault())} · ${adj.newTitle ?: "Sesi #${adj.sessionId ?: "-"}"}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(adj.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (evaluation.scheduleAdjustments.isNotEmpty()) {
                Button(onClick = onApply, enabled = !isApplying) { Text(if (isApplying) "Menerapkan..." else "Terapkan Jadwal") }
            } else if (evaluation.shouldGeneratePlan) {
                Button(onClick = onGenerateWeekly) { Text("Generate 7 Hari") }
            } else {
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isApplying) { Text("Tutup") } }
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
