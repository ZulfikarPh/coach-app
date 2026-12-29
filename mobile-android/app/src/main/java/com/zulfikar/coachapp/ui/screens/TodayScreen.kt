package com.zulfikar.coachapp.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import com.zulfikar.coachapp.R
import com.zulfikar.coachapp.data.health.HealthConnectAvailability
import com.zulfikar.coachapp.data.health.HealthConnectManager
import com.zulfikar.coachapp.data.remote.ReadinessDto
import com.zulfikar.coachapp.data.remote.ScheduledSessionDto
import com.zulfikar.coachapp.ui.MainUiState
import com.zulfikar.coachapp.ui.components.CoachCard
import com.zulfikar.coachapp.ui.components.LoadingStateColumn
import com.zulfikar.coachapp.ui.components.SportBadge
import com.zulfikar.coachapp.ui.theme.CoachGreenContainer
import com.zulfikar.coachapp.ui.theme.CoachGreenPrimary
import com.zulfikar.coachapp.ui.theme.CoachOnGreenContainer
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    uiState: MainUiState,
    healthConnectManager: HealthConnectManager,
    onSyncHealthConnect: () -> Unit,
    onHealthSyncError: (String) -> Unit,
    onQuickCheckin: (doms: Int, stairs: Int, energy: Int, painAreas: List<String>) -> Unit,
    onMarkSessionDone: (ScheduledSessionDto) -> Unit,
    onAskCoach: () -> Unit,
    onGoToPlan: () -> Unit,
    onOpenGoals: () -> Unit,
    onLogout: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        if (healthConnectManager.requiredPermissions.any { it in granted }) {
            onSyncHealthConnect()
        } else {
            onHealthSyncError("Izin Health Connect belum diberikan.")
        }
    }

    val todayStr = LocalDate.now().toString()
    val dashboard = uiState.dashboard
    val latestEnergy = uiState.checkinSuccess?.takeIf { it.checkinDate == todayStr }?.energyScore
        ?: dashboard?.latestCheckin?.energyScore
    val checkedInToday = dashboard?.latestCheckin?.checkinDate == todayStr && latestEnergy != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Image(
                        painter = painterResource(id = R.drawable.logo_lasthopes_coach),
                        contentDescription = "lasthopes.coach",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.height(24.dp)
                    )
                },
                actions = {
                    IconButton(
                        enabled = !uiState.isSyncingHealth,
                        onClick = {
                            when (val av = healthConnectManager.checkAvailability()) {
                                is HealthConnectAvailability.Unavailable -> onHealthSyncError(av.message)
                                HealthConnectAvailability.Available -> {
                                    scope.launch {
                                        val hasAny = try { healthConnectManager.hasAnyPermission() } catch (_: Exception) { false }
                                        if (hasAny) onSyncHealthConnect()
                                        else permissionLauncher.launch(healthConnectManager.requiredPermissions)
                                    }
                                }
                            }
                        }
                    ) {
                        if (uiState.isSyncingHealth) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Default.Sync, contentDescription = "Sync Health")
                        }
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout")
                    }
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = uiState.userName.firstOrNull()?.uppercase() ?: "Z",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoadingDashboard && dashboard == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                LoadingStateColumn("Memuat lasthopes.coach...")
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
            if (!uiState.healthSyncError.isNullOrBlank()) {
                item(key = "today_health_err") { ErrorBanner(uiState.healthSyncError) }
            }
            if (!uiState.dashboardError.isNullOrBlank()) {
                item(key = "today_dash_err") { ErrorBanner(uiState.dashboardError) }
            }

            // 1. Compact Hero Readiness Card
            item(key = "today_readiness") {
                TodayReadinessHero(readiness = dashboard?.readiness)
            }

            // 2. Quick Check-in Bar (collapses into green badge once filled today)
            item(key = "today_quick_checkin") {
                if (checkedInToday) {
                    val c = dashboard!!.latestCheckin!!
                    val energyDisplay = uiState.checkinSuccess?.takeIf { it.checkinDate == todayStr }?.energyScore ?: c.energyScore
                    Surface(
                        color = CoachGreenContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CoachOnGreenContainer, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Check-in hari ini selesai · DOMS ${c.domsScore} · Tangga ${c.stairsPain} · Energi ${energyDisplay ?: "-"}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = CoachOnGreenContainer
                            )
                        }
                    }
                } else {
                    QuickCheckinCard(
                        isSubmitting = uiState.isSubmittingCheckin,
                        onSave = onQuickCheckin
                    )
                }
            }

            // 3. Today's Mission Card
            item(key = "today_mission") {
                TodayMissionCard(
                    session = dashboard?.todaySchedule,
                    activeGearName = dashboard?.gears?.firstOrNull { it.status == "active" }?.name,
                    onMarkDone = onMarkSessionDone,
                    onAskCoach = onAskCoach,
                    onGoToPlan = onGoToPlan
                )
            }

            // 4. Compact 2-Column Grid: Active Goal + Streak & 7d Volume
            item(key = "today_bottom_grid") {
                val goal = dashboard?.activeGoal
                val streak = dashboard?.streakDays ?: 0
                val vol7d = dashboard?.stats7d?.totalDistanceKm ?: 0.0

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CoachCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenGoals() }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Rounded.Terrain, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Text("Goal Aktif", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                goal?.trainingPhase?.let { phase ->
                                    Surface(shape = RoundedCornerShape(999.dp), color = CoachGreenContainer) {
                                        Text(
                                            text = phase.uppercase(Locale.getDefault()),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = CoachOnGreenContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(goal?.title ?: "Belum diset", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            val targetSummary = listOfNotNull(
                                goal?.daysRemaining?.let { if (it >= 0) "H-$it hari" else "Selesai" },
                                goal?.targetDistanceKm?.let { String.format(Locale.US, "%.0f km", it) },
                                goal?.targetElevationM?.let { "+${it} m" }
                            ).joinToString(" · ")
                            Text(
                                text = targetSummary.ifBlank { "Ketuk untuk kelola goal" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            goal?.raceReadinessScore?.let { rr ->
                                Text(
                                    text = "Race Readiness: $rr%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CoachOnGreenContainer
                                )
                            }
                        }
                    }
                    CoachCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                                Text("Streak & 7 Hari", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("$streak hari", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = String.format(Locale.US, "Vol: %.1f km", vol7d),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayReadinessHero(readiness: ReadinessDto?) {
    val gradient = when (readiness?.zone) {
        "green" -> Brush.linearGradient(listOf(Color(0xFF004D40), Color(0xFF00897B)))
        "red" -> Brush.linearGradient(listOf(Color(0xFFB91C1C), Color(0xFFEF4444)))
        "yellow" -> Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFFF59E0B)))
        else -> Brush.linearGradient(listOf(Color(0xFF004D40), Color(0xFF00695C)))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(gradient)
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Readiness", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.9f))
                Surface(shape = RoundedCornerShape(999.dp), color = Color.White.copy(alpha = 0.22f)) {
                    Text(
                        text = readiness?.recommendation?.replace('_', ' ')?.uppercase(Locale.getDefault()) ?: "CHECK-IN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = readiness?.score?.toString() ?: "--",
                    fontSize = 44.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text("/ 100", style = MaterialTheme.typography.titleSmall, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.padding(bottom = 8.dp))
            }
            Text(
                text = readiness?.message ?: "Isi check-in singkat di bawah untuk menghitung readiness hari ini.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.95f)
            )
        }
    }
}

private val PAIN_AREAS = listOf("Betis", "Lutut", "Engkel", "Telapak", "Paha", "Pinggang")

@Composable
private fun QuickCheckinCard(isSubmitting: Boolean, onSave: (Int, Int, Int, List<String>) -> Unit) {
    var doms by rememberSaveable { mutableFloatStateOf(3f) }
    var stairs by rememberSaveable { mutableFloatStateOf(2f) }
    var energy by rememberSaveable { mutableFloatStateOf(7f) }
    var selectedAreas by rememberSaveable { mutableStateOf(listOf<String>()) }

    CoachCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Quick Check-in Hari Ini", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            MiniSlider("DOMS", doms) { doms = it }
            MiniSlider("Nyeri Tangga", stairs) { stairs = it }
            MiniSlider("Energi", energy) { energy = it }
            Text("Area Nyeri (opsional)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PAIN_AREAS.forEach { area ->
                    val selected = area.lowercase(Locale.getDefault()) in selectedAreas
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val key = area.lowercase(Locale.getDefault())
                            selectedAreas = if (selected) selectedAreas - key else selectedAreas + key
                        },
                        label = { Text(area, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Button(
                onClick = { onSave(doms.roundToInt(), stairs.roundToInt(), energy.roundToInt(), selectedAreas) },
                enabled = !isSubmitting,
                modifier = Modifier.fillMaxWidth().height(42.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (isSubmitting) "Menyimpan..." else "Simpan Check-in", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun MiniSlider(label: String, value: Float, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(88.dp))
        Slider(value = value, onValueChange = onChange, valueRange = 1f..10f, steps = 8, modifier = Modifier.weight(1f))
        Text("${value.roundToInt()}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp))
    }
}

@Composable
private fun TodayMissionCard(
    session: ScheduledSessionDto?,
    activeGearName: String?,
    onMarkDone: (ScheduledSessionDto) -> Unit,
    onAskCoach: () -> Unit,
    onGoToPlan: () -> Unit
) {
    CoachCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Misi Hari Ini", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(onClick = onAskCoach, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text("Tanya Coach")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
            if (session == null) {
                Text(
                    text = "Belum ada sesi terjadwal hari ini. Susun rencana latihan Anda di tab Plan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onGoToPlan,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Buka Plan", fontWeight = FontWeight.SemiBold)
                }
            } else {
                val isDone = session.status == "completed"
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(todaySportIcon(session.sportType), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(session.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            SportBadge(session.sportType)
                            val target = listOfNotNull(
                                session.targetDistanceKm?.let { String.format(Locale.US, "%.1f km", it) },
                                session.targetDurationMin?.let { "$it mnt" },
                                session.targetHrMax?.let { "≤$it bpm" }
                            ).joinToString(" · ")
                            if (target.isNotBlank()) Text(target, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (!activeGearName.isNullOrBlank()) {
                    Text("Saran gear: $activeGearName", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                Button(
                    onClick = { onMarkDone(session) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isDone) "Sudah Selesai ✓ (Batalkan)" else "Tandai Selesai", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private fun todaySportIcon(type: String): ImageVector = when (type.lowercase(Locale.getDefault())) {
    "trail", "trail_run", "hike" -> Icons.Rounded.Terrain
    "cycling" -> Icons.AutoMirrored.Filled.DirectionsBike
    "walk" -> Icons.AutoMirrored.Filled.DirectionsWalk
    "swim" -> Icons.Default.Pool
    "strength" -> Icons.Default.FitnessCenter
    "rest" -> Icons.Default.SelfImprovement
    else -> Icons.AutoMirrored.Filled.DirectionsRun
}
