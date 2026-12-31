package com.zulfikar.coachapp.ui.screens

import com.zulfikar.coachapp.ui.theme.AthleticBackground
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.AthleticOutline
import com.zulfikar.coachapp.ui.theme.AthleticSurface
import com.zulfikar.coachapp.ui.theme.AthleticSurfaceElevated
import com.zulfikar.coachapp.ui.theme.AthleticTextPrimary
import com.zulfikar.coachapp.ui.theme.AthleticTextSecondary
import androidx.compose.material3.TopAppBarDefaults

import android.net.Uri
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zulfikar.coachapp.data.remote.ActivityListItemDto
import com.zulfikar.coachapp.data.remote.ActivityUpdateRequest
import com.zulfikar.coachapp.data.remote.GearDto
import com.zulfikar.coachapp.ui.MainUiState
import com.zulfikar.coachapp.ui.components.CoachCard
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(
    uiState: MainUiState,
    resolveFileName: (Uri) -> String,
    onRefreshActivities: () -> Unit,
    onUpdateActivity: (Int, ActivityUpdateRequest) -> Unit,
    onDebriefActivity: (Int, Int?, String) -> Unit = { _, _, _ -> },
    onShareActivity: (ActivityListItemDto) -> Unit = {},
    onShareWeeklyRecap: () -> Unit = {},
    onImportActivity: (Uri, String, Int?, String?, String?) -> Unit,
    onRefreshGears: () -> Unit,
    onToggleGearStatus: (GearDto) -> Unit,
    onCreateGear: (String, String?, String, Double, String?) -> Unit
) {
    var showImport by rememberSaveable { mutableStateOf(false) }
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0=Riwayat, 1=Stats, 2=Gear

    if (showImport) {
        Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
                TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, titleContentColor = MaterialTheme.colorScheme.onSurface, navigationIconContentColor = MaterialTheme.colorScheme.onSurface, actionIconContentColor = MaterialTheme.colorScheme.onSurface),
                
                    title = { Text("Import Aktivitas", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = { showImport = false }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(Modifier.fillMaxSize().padding(top = innerPadding.calculateTopPadding())) {
                ImportScreen(
                    uiState = uiState,
                    resolveFileName = resolveFileName,
                    onImportActivity = onImportActivity
                )
            }
        }
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, titleContentColor = MaterialTheme.colorScheme.onSurface, navigationIconContentColor = MaterialTheme.colorScheme.onSurface, actionIconContentColor = MaterialTheme.colorScheme.onSurface),
                
                title = { Text("Log", fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(onClick = { showImport = true }) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import", fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Riwayat", "Stats", "Gear").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = subTab == idx,
                        onClick = { subTab = idx },
                        label = { Text(label) }
                    )
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (subTab) {
                    0 -> HistoryScreen(
                        uiState = uiState,
                        onRefresh = onRefreshActivities,
                        onUpdateActivity = onUpdateActivity,
                        onDebriefActivity = onDebriefActivity,
                        onShareActivity = onShareActivity
                    )
                    1 -> StatsSubTab(uiState = uiState, onShareWeeklyRecap = onShareWeeklyRecap)
                    else -> GearScreen(
                        uiState = uiState,
                        onRefresh = onRefreshGears,
                        onToggleStatus = onToggleGearStatus,
                        onCreateGear = onCreateGear
                    )
                }
            }
        }
    }
}

@Composable
private fun StatsSubTab(uiState: MainUiState, onShareWeeklyRecap: () -> Unit) {
    val dashboard = uiState.dashboard
    val acwr = dashboard?.analytics?.acwr
    val drift = dashboard?.analytics?.cardiacDrift?.firstOrNull()
    val pb = dashboard?.analytics?.personalBests

    val today = LocalDate.now()
    val days = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val dailyTotals = days.map { day ->
        val d = day.toString()
        day to uiState.activities.filter { it.activityDate?.startsWith(d) == true }.sumOf { it.distanceKm }
    }
    val maxKm = (dailyTotals.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
    val barColor = AthleticLime
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "stats_chart") {
            CoachCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Volume 7 Hari", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(String.format(Locale.US, "%.2f km", dailyTotals.sumOf { it.second }), color = AthleticLime, fontWeight = FontWeight.Bold)
                    }
                    Canvas(Modifier.fillMaxWidth().height(90.dp)) {
                        val slot = size.width / dailyTotals.size
                        val w = slot * 0.52f
                        dailyTotals.forEachIndexed { idx, (_, km) ->
                            val x = idx * slot + (slot - w) / 2f
                            drawRoundRect(trackColor, Offset(x, 0f), Size(w, size.height), CornerRadius(12f, 12f))
                            val ratio = (km / maxKm).toFloat().coerceIn(0f, 1f)
                            if (ratio > 0f) {
                                val h = (size.height * ratio).coerceAtLeast(8f)
                                drawRoundRect(barColor, Offset(x, size.height - h), Size(w, h), CornerRadius(12f, 12f))
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        dailyTotals.forEach { (d, _) ->
                            Text(
                                d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("id-ID")).take(3),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        item(key = "stats_grid_1") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LogMetricCard("ACWR", acwr?.ratio?.let { String.format(Locale.US, "%.2f", it) } ?: "-", acwr?.status?.uppercase(Locale.getDefault()) ?: "-", Icons.AutoMirrored.Filled.TrendingUp, Modifier.weight(1f))
                LogMetricCard("Cardiac Drift", drift?.let { "${if (it.driftBpm >= 0) "+" else ""}${it.driftBpm} bpm" } ?: "-", drift?.let { String.format(Locale.US, "%.1f%%", it.driftPct) } ?: "-", Icons.Default.Favorite, Modifier.weight(1f))
            }
        }
        item(key = "stats_grid_2") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LogMetricCard("PB 5K", pb?.best5k?.avgPaceSecPerKm?.let { formatLogPace(it) } ?: "-", pb?.best5k?.activityDate ?: "-", Icons.Default.Speed, Modifier.weight(1f))
                LogMetricCard("PB 10K", pb?.best10k?.avgPaceSecPerKm?.let { formatLogPace(it) } ?: "-", pb?.best10k?.activityDate ?: "-", Icons.Default.Speed, Modifier.weight(1f))
            }
        }
        item(key = "stats_long_run") {
            LogMetricCard("Long Run PB", pb?.longestRun?.let { String.format(Locale.US, "%.2f km", it.distanceKm) } ?: "-", pb?.longestRun?.title ?: "-", Icons.Default.EmojiEvents, Modifier.fillMaxWidth())
        }
        item(key = "stats_share_recap") {
            Button(
                onClick = onShareWeeklyRecap,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share Rekap Mingguan", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun LogMetricCard(title: String, value: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    CoachCard(modifier = modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, null, Modifier.size(16.dp), tint = AthleticLime)
                Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun formatLogPace(sec: Int): String = if (sec <= 0) "-" else String.format(Locale.US, "%d:%02d/km", sec / 60, sec % 60)
