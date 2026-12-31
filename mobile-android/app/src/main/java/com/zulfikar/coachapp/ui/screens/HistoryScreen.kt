package com.zulfikar.coachapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zulfikar.coachapp.data.remote.ActivityListItemDto
import com.zulfikar.coachapp.data.remote.ActivityUpdateRequest
import com.zulfikar.coachapp.data.remote.GearDto
import com.zulfikar.coachapp.ui.MainUiState
import com.zulfikar.coachapp.ui.components.CoachCard
import com.zulfikar.coachapp.ui.components.EmptyStateCard
import com.zulfikar.coachapp.ui.components.LoadingStateColumn
import com.zulfikar.coachapp.ui.components.PillChip
import com.zulfikar.coachapp.ui.components.SportBadge
import com.zulfikar.coachapp.ui.theme.AthleticBackground
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.AthleticLimeContainer
import com.zulfikar.coachapp.ui.theme.AthleticOnLime
import com.zulfikar.coachapp.ui.theme.AthleticOutline
import com.zulfikar.coachapp.ui.theme.AthleticSurface
import com.zulfikar.coachapp.ui.theme.AthleticSurfaceElevated
import com.zulfikar.coachapp.ui.theme.AthleticTextPrimary
import com.zulfikar.coachapp.ui.theme.AthleticTextSecondary
import com.zulfikar.coachapp.ui.theme.StatusHighRisk
import com.zulfikar.coachapp.ui.theme.StatusHighRiskContainer
import java.util.Locale
import kotlin.math.roundToInt

private val HISTORY_FILTERS = listOf(
    "Semua" to null,
    "Lari" to "run",
    "Trail" to "trail_run",
    "Mendaki" to "hike",
    "Bersepeda" to "cycling",
    "Jalan" to "walk",
    "Berenang" to "swim",
    "Kekuatan" to "strength"
)

private val EDIT_SPORT_TYPES = listOf("run", "trail_run", "hike", "cycling", "walk", "swim", "strength", "futsal")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    uiState: MainUiState,
    onRefresh: () -> Unit,
    onUpdateActivity: (Int, ActivityUpdateRequest) -> Unit,
    onDebriefActivity: (Int, Int?, String) -> Unit = { _, _, _ -> },
    onShareActivity: (ActivityListItemDto) -> Unit = {}
) {
    var editingActivity by remember { mutableStateOf<ActivityListItemDto?>(null) }
    var debriefActivity by remember { mutableStateOf<ActivityListItemDto?>(null) }
    val gears = uiState.gears.ifEmpty { uiState.dashboard?.gears.orEmpty() }
    var selectedFilterLabel by rememberSaveable { mutableStateOf("Semua") }
    val selectedSportType = HISTORY_FILTERS.firstOrNull { it.first == selectedFilterLabel }?.second
    val filteredActivities = if (selectedSportType == null) {
        uiState.activities
    } else {
        uiState.activities.filter { it.sportType == selectedSportType }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = {
                    Column {
                        Text("Riwayat Aktivitas", fontWeight = FontWeight.Bold)
                        Text(
                            text = "${filteredActivities.size} aktivitas${if (selectedFilterLabel != "Semua") " · $selectedFilterLabel" else " terbaru"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !uiState.isLoadingActivities,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(40.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", modifier = Modifier.size(20.dp))
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoadingActivities && uiState.activities.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                LoadingStateColumn("Memuat riwayat aktivitas...")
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
            item(key = "history_filter_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HISTORY_FILTERS.forEach { (label, _) ->
                        PillChip(
                            label = label,
                            selected = selectedFilterLabel == label,
                            onClick = { selectedFilterLabel = label }
                        )
                    }
                }
            }

            if (!uiState.activitiesError.isNullOrBlank()) {
                item(key = "history_error") {
                    ErrorBanner(message = uiState.activitiesError)
                }
            }

            if (filteredActivities.isEmpty() && uiState.activitiesError.isNullOrBlank()) {
                item(key = "history_empty") {
                    EmptyStateCard(
                        title = if (selectedFilterLabel == "Semua") "Belum ada aktivitas" else "Tidak ada aktivitas $selectedFilterLabel",
                        subtitle = "Coba impor file .gpx, .tcx, atau .csv di tab Import."
                    )
                }
            } else {
                items(filteredActivities, key = { "activity_${it.id}" }) { activity ->
                    HistoryActivityCard(
                        activity = activity,
                        onEdit = { editingActivity = activity },
                        onDebrief = { debriefActivity = activity },
                        onShare = { onShareActivity(activity) }
                    )
                }
            }
        }
    }

    debriefActivity?.let { target ->
        DebriefActivityDialog(
            activity = target,
            isSubmitting = uiState.isSubmittingDebrief,
            onDismiss = { debriefActivity = null },
            onSave = { rpe, notes ->
                onDebriefActivity(target.id, rpe, notes)
                debriefActivity = null
            }
        )
    }

    editingActivity?.let { target ->
        EditActivityDialog(
            activity = target,
            gears = gears,
            onDismiss = { editingActivity = null },
            onSave = { req ->
                onUpdateActivity(target.id, req)
                editingActivity = null
            }
        )
    }
}

@Composable
private fun HistoryActivityCard(
    activity: ActivityListItemDto,
    onEdit: () -> Unit,
    onDebrief: () -> Unit,
    onShare: () -> Unit
) {
    CoachCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SportBadge(sportType = activity.sportType)
                        if (activity.fastStartWarning) {
                            Surface(
                                color = StatusHighRiskContainer,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, StatusHighRisk.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = StatusHighRisk,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Fast Start",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusHighRisk
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = activity.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = formatActivityDate(activity.activityDate),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.size(40.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = AthleticLime
                        )
                    ) {
                        Icon(
                            Icons.Default.Share,
                            contentDescription = "Share aktivitas",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(40.dp),
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit aktivitas",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 3x2 Metrics Grid (tnum)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        HistoryMetric("Jarak", String.format(Locale.US, "%.2f km", activity.distanceKm), Modifier.weight(1f))
                        HistoryMetric("Durasi", formatDuration(activity.durationSec), Modifier.weight(1f))
                        HistoryMetric("Pace", formatPace(activity.avgPaceSecPerKm), Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        HistoryMetric(
                            "Elevasi",
                            activity.elevationGainM?.let { String.format(Locale.US, "%.0f m", it) } ?: "-",
                            Modifier.weight(1f)
                        )
                        HistoryMetric(
                            "Avg / Max HR",
                            when {
                                activity.avgHr != null && activity.maxHr != null -> "${activity.avgHr}/${activity.maxHr}"
                                activity.avgHr != null -> "${activity.avgHr}"
                                else -> "-"
                            },
                            Modifier.weight(1f)
                        )
                        HistoryMetric(
                            "2 km HR",
                            activity.first2kmAvgHr?.let { "$it bpm" } ?: "-",
                            Modifier.weight(1f)
                        )
                    }
                }
            }

            activity.gear?.let { gear ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = AthleticLime
                    )
                    Text(
                        text = gear.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = AthleticLime,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            activity.targetVsActual?.let { tva ->
                val parts = listOfNotNull(
                    tva.targetDistanceKm?.let { "Target %.1f→%.1f km".format(Locale.US, it, tva.actualDistanceKm ?: activity.distanceKm) },
                    tva.targetHrMax?.let { maxHr -> "HR ≤$maxHr vs ${tva.actualAvgHr ?: "-"}" }
                ).joinToString(" · ")
                if (parts.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Target vs Realisasi: $parts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (!activity.debriefAiSummary.isNullOrBlank()) {
                Surface(
                    color = AthleticLimeContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AthleticLime.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Coach Debrief: ${activity.debriefAiSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AthleticLime,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(
                    onClick = onDebrief,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, AthleticLime.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AthleticLime)
                ) {
                    Icon(Icons.Default.RateReview, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (activity.debriefAiSummary.isNullOrBlank()) "Debrief" else "Update Debrief",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun DebriefActivityDialog(
    activity: ActivityListItemDto,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (Int, String) -> Unit
) {
    var rpe by remember { mutableFloatStateOf((activity.rpe ?: 6).toFloat()) }
    var notes by remember { mutableStateOf(activity.debriefNotes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text("Debrief · ${activity.title}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "RPE: ${rpe.roundToInt()} / 10",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AthleticLime
                )
                Slider(
                    value = rpe,
                    onValueChange = { rpe = it },
                    valueRange = 1f..10f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = AthleticLime,
                        activeTrackColor = AthleticLime,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan singkat sesi") },
                    placeholder = { Text("Misal: napas enak, betis kanan agak tegang di km 8") },
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AthleticLime,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedLabelColor = AthleticLime,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = notes.isNotBlank() && !isSubmitting,
                onClick = { onSave(rpe.roundToInt(), notes.trim()) },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AthleticLime,
                    contentColor = AthleticOnLime
                )
            ) {
                Text(if (isSubmitting) "Menganalisis..." else "Kirim Debrief", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}

@Composable
private fun HistoryMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatDuration(totalSeconds: Int): String {
    if (totalSeconds <= 0) return "-"
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

private fun formatPace(paceSecPerKm: Int?): String {
    if (paceSecPerKm == null || paceSecPerKm <= 0) return "-"
    val min = paceSecPerKm / 60
    val sec = paceSecPerKm % 60
    return String.format(Locale.US, "%d:%02d/km", min, sec)
}

private fun formatActivityDate(isoDate: String?): String {
    if (isoDate.isNullOrBlank()) return "-"
    return isoDate.replace('T', ' ').removeSuffix("Z").take(16)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditActivityDialog(
    activity: ActivityListItemDto,
    gears: List<GearDto>,
    onDismiss: () -> Unit,
    onSave: (ActivityUpdateRequest) -> Unit
) {
    var title by remember { mutableStateOf(activity.title) }
    var sportType by remember { mutableStateOf(activity.sportType) }
    var sportExpanded by remember { mutableStateOf(false) }
    var distanceKm by remember { mutableStateOf(activity.distanceKm.toString()) }
    var durationSec by remember { mutableStateOf(activity.durationSec.toString()) }
    var elevationM by remember { mutableStateOf(activity.elevationGainM?.toString() ?: "") }
    var avgHr by remember { mutableStateOf(activity.avgHr?.toString() ?: "") }
    var selectedGearId by remember { mutableStateOf(activity.gear?.id) }
    var gearExpanded by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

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
        title = { Text("Edit Aktivitas", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors)
                ExposedDropdownMenuBox(expanded = sportExpanded, onExpandedChange = { sportExpanded = !sportExpanded }) {
                    OutlinedTextField(
                        value = sportType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori") },
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sportExpanded) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = sportExpanded, onDismissRequest = { sportExpanded = false }, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                        EDIT_SPORT_TYPES.forEach { t ->
                            DropdownMenuItem(text = { Text(t, color = MaterialTheme.colorScheme.onSurface) }, onClick = { sportType = t; sportExpanded = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = distanceKm, onValueChange = { distanceKm = it }, label = { Text("Jarak km") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = durationSec, onValueChange = { durationSec = it }, label = { Text("Durasi dtk") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = elevationM, onValueChange = { elevationM = it }, label = { Text("Elev m") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = avgHr, onValueChange = { avgHr = it }, label = { Text("Avg HR") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors, modifier = Modifier.weight(1f))
                }
                val gearLabel = gears.firstOrNull { it.id == selectedGearId }?.name ?: "Tanpa gear"
                ExposedDropdownMenuBox(expanded = gearExpanded, onExpandedChange = { gearExpanded = !gearExpanded }) {
                    OutlinedTextField(
                        value = gearLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Gear") },
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = gearExpanded) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = gearExpanded, onDismissRequest = { gearExpanded = false }, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                        DropdownMenuItem(text = { Text("Tanpa gear", color = MaterialTheme.colorScheme.onSurface) }, onClick = { selectedGearId = null; gearExpanded = false })
                        gears.forEach { g ->
                            DropdownMenuItem(text = { Text(g.name, color = MaterialTheme.colorScheme.onSurface) }, onClick = { selectedGearId = g.id; gearExpanded = false })
                        }
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Catatan (opsional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ActivityUpdateRequest(
                            title = title.trim().ifBlank { activity.title },
                            sportType = sportType,
                            distanceKm = distanceKm.replace(',', '.').toDoubleOrNull(),
                            durationSec = durationSec.toIntOrNull(),
                            elevationGainM = elevationM.replace(',', '.').toDoubleOrNull(),
                            avgHr = avgHr.toIntOrNull(),
                            gearId = selectedGearId,
                            notes = notes.ifBlank { null }
                        )
                    )
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AthleticLime, contentColor = AthleticOnLime)
            ) {
                Text("Simpan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}