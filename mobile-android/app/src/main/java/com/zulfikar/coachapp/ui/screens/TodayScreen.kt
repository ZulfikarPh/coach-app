package com.zulfikar.coachapp.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.health.connect.client.PermissionController
import com.zulfikar.coachapp.data.health.HealthConnectAvailability
import com.zulfikar.coachapp.data.health.HealthConnectManager
import com.zulfikar.coachapp.data.remote.ReadinessDto
import com.zulfikar.coachapp.data.remote.ScheduledSessionDto
import com.zulfikar.coachapp.ui.MainUiState
import com.zulfikar.coachapp.ui.components.BrandWordmark
import com.zulfikar.coachapp.ui.components.CoachCard
import com.zulfikar.coachapp.ui.components.NutritionSummaryCard
import com.zulfikar.coachapp.ui.components.LoadingStateColumn
import com.zulfikar.coachapp.ui.components.SportBadge
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.LocalCoachDarkTheme
import com.zulfikar.coachapp.ui.theme.CoachGreenContainer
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
    onOpenProfile: () -> Unit = {},
    isDarkTheme: Boolean = true,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onRefresh: () -> Unit = {},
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandWordmark(isDarkTheme = LocalCoachDarkTheme.current, height = 24.dp)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(38.dp)
                    ) {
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
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = AthleticLime,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    Icons.Default.Sync,
                                    contentDescription = "Sync Health",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                                        Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(38.dp)
                    ) {
                        IconButton(onClick = { onToggleDarkTheme(!isDarkTheme) }) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = if (isDarkTheme) "Ganti ke Mode Terang" else "Ganti ke Mode Gelap",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(38.dp)
                    ) {
                        IconButton(onClick = onLogout) {
                            Icon(
                                Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Logout",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(AthleticLime)
                            .clickable(onClick = onOpenProfile),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = uiState.userName.firstOrNull()?.uppercase() ?: "Z",
                            color = MaterialTheme.colorScheme.background,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (uiState.isLoadingDashboard && dashboard == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                LoadingStateColumn("Memuat lasthopes.coach...")
            }
            return@Scaffold
        }

        PullToRefreshBox(
            isRefreshing = uiState.isLoadingDashboard,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!uiState.healthSyncError.isNullOrBlank()) {
                item(key = "today_health_err") { ErrorBanner(uiState.healthSyncError) }
            }
            if (!uiState.dashboardError.isNullOrBlank()) {
                item(key = "today_dash_err") { ErrorBanner(uiState.dashboardError) }
            }

            // 1. Hero Readiness Card
            item(key = "today_readiness") {
                TodayReadinessHero(readiness = dashboard?.readiness)
            }

            // 2. Quick Check-in Bar
            item(key = "today_quick_checkin") {
                if (checkedInToday) {
                    val c = dashboard!!.latestCheckin!!
                    val energyDisplay = uiState.checkinSuccess?.takeIf { it.checkinDate == todayStr }?.energyScore ?: c.energyScore
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AthleticLime.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = AthleticLime,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Check-in selesai · DOMS ${c.domsScore} · Tangga ${c.stairsPain} · Energi ${energyDisplay ?: "-"}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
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
            item(key = "today_nutrition") {
                NutritionSummaryCard(
                    profile = uiState.athleteProfile,
                    hasSessionToday = dashboard?.todaySchedule?.let { !it.sportType.equals("rest", true) && !it.title.contains("rest", true) } ?: false,
                    onOpenProfile = onOpenProfile
                )
            }
            item(key = "today_bottom_grid") {
                val goal = dashboard?.activeGoal
                val streak = dashboard?.streakDays ?: 0
                val vol7d = dashboard?.stats7d?.totalDistanceKm ?: 0.0

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CoachCard(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenGoals() }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Terrain,
                                        contentDescription = null,
                                        tint = AthleticLime,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "Goal Aktif",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                goal?.trainingPhase?.let { phase ->
                                    Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                        Text(
                                            text = phase.uppercase(Locale.getDefault()),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AthleticLime,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = goal?.title ?: "Belum diset",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val targetSummary = listOfNotNull(
                                goal?.daysRemaining?.let { if (it >= 0) "H-$it hari" else "Selesai" },
                                goal?.targetDistanceKm?.let { String.format(Locale.US, "%.0f km", it) },
                                goal?.targetElevationM?.let { "+${it} m" }
                            ).joinToString(" · ")
                            Text(
                                text = targetSummary.ifBlank { "Ketuk untuk kelola goal" },
                                style = MaterialTheme.typography.labelSmall,
                                color = AthleticLime
                            )
                            goal?.raceReadinessScore?.let { rr ->
                                Text(
                                    text = "Race Readiness: $rr%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    CoachCard(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "Streak & 7 Hari",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "$streak hari",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = String.format(Locale.US, "Vol: %.1f km", vol7d),
                                style = MaterialTheme.typography.labelSmall,
                                color = AthleticLime,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

}

@Composable
private fun TodayReadinessHero(readiness: ReadinessDto?) {
    val isGreen = readiness?.zone == "green"
    val gradient = when (readiness?.zone) {
        "green" -> Brush.linearGradient(listOf(AthleticLime, Color(0xFF8CD62B)))
        "red" -> Brush.linearGradient(listOf(Color(0xFF991B1B), Color(0xFFDC2626)))
        "yellow" -> Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFFF59E0B)))
        else -> Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface))
    }
    val contentColor = if (isGreen) MaterialTheme.colorScheme.background else Color.White
    val pillBg = if (isGreen) MaterialTheme.colorScheme.background else Color.Black.copy(alpha = 0.25f)
    val pillText = if (isGreen) AthleticLime else Color.White

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Readiness Hari Ini",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = contentColor.copy(alpha = 0.85f)
                )
                Surface(shape = RoundedCornerShape(999.dp), color = pillBg) {
                    Text(
                        text = readiness?.recommendation?.replace('_', ' ')?.uppercase(Locale.getDefault()) ?: "CHECK-IN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = pillText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = readiness?.score?.toString() ?: "--",
                    fontSize = 48.sp,
                    lineHeight = 50.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = contentColor
                )
                Text(
                    "/ 100",
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor.copy(alpha = 0.78f),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Text(
                text = readiness?.message ?: "Isi check-in singkat di bawah untuk menghitung readiness hari ini.",
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.92f)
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
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Quick Check-in Hari Ini",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            MiniSlider("DOMS", doms, isInverse = true) { doms = it }
            MiniSlider("Nyeri Tangga", stairs, isInverse = true) { stairs = it }
            MiniSlider("Energi", energy, isInverse = false) { energy = it }
            Text(
                "Area Nyeri (opsional)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PAIN_AREAS.forEach { area ->
                    val key = area.lowercase(Locale.getDefault())
                    val selected = key in selectedAreas
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedAreas = if (selected) selectedAreas - key else selectedAreas + key
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = AthleticLime,
                            selectedLabelColor = MaterialTheme.colorScheme.background
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = MaterialTheme.colorScheme.outline,
                            selectedBorderColor = AthleticLime
                        ),
                        label = { Text(area, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold) }
                    )
                }
            }
            Button(
                onClick = { onSave(doms.roundToInt(), stairs.roundToInt(), energy.roundToInt(), selectedAreas) },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AthleticLime,
                    contentColor = MaterialTheme.colorScheme.background
                )
            ) {
                Text(
                    if (isSubmitting) "Menyimpan..." else "Simpan Check-in",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun MiniSlider(label: String, value: Float, isInverse: Boolean, onChange: (Float) -> Unit) {
    val activeColor = if (isInverse) {
        when {
            value <= 3f -> AthleticLime
            value <= 6f -> Color(0xFFF59E0B)
            else -> Color(0xFFEF4444)
        }
    } else {
        when {
            value >= 7f -> AthleticLime
            value >= 4f -> Color(0xFFF59E0B)
            else -> Color(0xFFEF4444)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(92.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 1f..10f,
            steps = 8,
            colors = SliderDefaults.colors(
                thumbColor = activeColor,
                activeTrackColor = activeColor,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            "${value.roundToInt()}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = activeColor,
            modifier = Modifier.width(24.dp)
        )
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
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Misi Hari Ini",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onAskCoach,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = AthleticLime)
                ) {
                    Text("Tanya Coach", fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AthleticLime,
                        contentColor = MaterialTheme.colorScheme.background
                    )
                ) {
                    Text("Buka Plan", fontWeight = FontWeight.Bold)
                }
            } else {
                val isDone = session.status == "completed"
                val isRest = session.sportType.equals("rest", ignoreCase = true)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            todaySportIcon(session.sportType),
                            contentDescription = null,
                            tint = AthleticLime,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            session.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SportBadge(session.sportType)
                            val target = listOfNotNull(
                                session.targetDistanceKm?.let { String.format(Locale.US, "%.1f km", it) },
                                session.targetDurationMin?.let { "$it mnt" },
                                session.targetHrMax?.let { "≤$it bpm" }
                            ).joinToString(" · ")
                            if (target.isNotBlank()) {
                                Text(
                                    target,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (!isRest && !activeGearName.isNullOrBlank()) {
                    Text(
                        "Saran gear: $activeGearName",
                        style = MaterialTheme.typography.labelSmall,
                        color = AthleticLime
                    )
                }
                Button(
                    onClick = { onMarkDone(session) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDone) MaterialTheme.colorScheme.surfaceVariant else AthleticLime,
                        contentColor = if (isDone) AthleticLime else MaterialTheme.colorScheme.background
                    ),
                    border = if (isDone) BorderStroke(1.dp, AthleticLime.copy(alpha = 0.5f)) else null
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (isDone) "Sudah Selesai ✓ (Batalkan)" else "Tandai Selesai",
                        fontWeight = FontWeight.Bold
                    )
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
