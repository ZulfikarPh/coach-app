package com.zulfikar.coachapp.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zulfikar.coachapp.data.remote.ActiveGoalDto
import com.zulfikar.coachapp.data.remote.ElevationPointDto
import com.zulfikar.coachapp.data.remote.GearDto
import com.zulfikar.coachapp.data.remote.GoalUpsertRequest
import com.zulfikar.coachapp.data.remote.RacePlanResponse
import com.zulfikar.coachapp.ui.MainUiState
import com.zulfikar.coachapp.ui.components.CoachCard
import com.zulfikar.coachapp.ui.components.EmptyStateCard
import com.zulfikar.coachapp.ui.components.LoadingStateColumn
import com.zulfikar.coachapp.ui.components.SportBadge
import com.zulfikar.coachapp.ui.theme.AthleticBackground
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.AthleticOutline
import com.zulfikar.coachapp.ui.theme.AthleticSurface
import com.zulfikar.coachapp.ui.theme.AthleticSurfaceElevated
import com.zulfikar.coachapp.ui.theme.AthleticTextPrimary
import com.zulfikar.coachapp.ui.theme.AthleticTextSecondary
import com.zulfikar.coachapp.ui.theme.CoachGreenContainer
import com.zulfikar.coachapp.ui.theme.CoachOnGreenContainer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val GOAL_CATEGORY_OPTIONS = listOf(
    "trail_run" to "Trail Run",
    "run" to "Road Run",
    "hike" to "Hiking",
    "cycling" to "Sepeda",
    "strength" to "Fitness"
)

private val GOAL_PRIORITY_OPTIONS = listOf(
    "A" to "A (Utama)",
    "B" to "B (Tune-up)",
    "C" to "C (Fun)"
)

private val GOAL_STATUS_OPTIONS = listOf(
    "active" to "Aktif",
    "completed" to "Selesai",
    "archived" to "Arsip"
)

private val TERRAIN_CHIPS = listOf(
    "Tanah & Batu",
    "Aspal",
    "Singletrack",
    "Tanjakan Curam",
    "Campuran"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    uiState: MainUiState,
    resolveFileName: (Uri) -> String,
    onBack: () -> Unit,
    onCreateGoal: (GoalUpsertRequest, Uri?) -> Unit,
    onUpdateGoal: (Int, GoalUpsertRequest) -> Unit,
    onUploadGoalGpx: (Int, Uri) -> Unit,
    onDeleteGoal: (Int) -> Unit,
    onActivateGoal: (Int) -> Unit,
    onLoadRacePlan: (Int) -> Unit = {},
    onDismissRacePlan: () -> Unit = {},
    onOpenLocalGpx: (Uri) -> Unit = {},
    onAskCoachGoal: (ActiveGoalDto) -> Unit = {}
) {
    var showForm by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<ActiveGoalDto?>(null) }
    val viewerGpxPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) onOpenLocalGpx(uri)
    }

    val gears = uiState.gears.ifEmpty { uiState.dashboard?.gears.orEmpty() }

    if (showForm || editingGoal != null) {
        GoalFullScreenForm(
            initial = editingGoal,
            gears = gears,
            isUploadingGpx = uiState.isUploadingGpx,
            resolveFileName = resolveFileName,
            onUploadGpxNow = { goalId, uri -> onUploadGoalGpx(goalId, uri) },
            onClose = {
                showForm = false
                editingGoal = null
            },
            onSave = { req, pendingGpxUri ->
                val target = editingGoal
                if (target == null) {
                    onCreateGoal(req, pendingGpxUri)
                } else {
                    onUpdateGoal(target.id, req)
                }
                showForm = false
                editingGoal = null
            }
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = { Text("Goals", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    TextButton(onClick = { viewerGpxPicker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, tint = AthleticLime, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Buka GPX", color = AthleticLime, fontWeight = FontWeight.Bold)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showForm = true },
                containerColor = AthleticLime,
                contentColor = MaterialTheme.colorScheme.background
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Goal")
            }
        }
    ) { innerPadding ->
        if (uiState.isLoadingGoals && uiState.goals.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                LoadingStateColumn("Memuat goals...")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!uiState.goalError.isNullOrBlank()) {
                item(key = "goals_error") { ErrorBanner(uiState.goalError) }
            }

            if (uiState.goals.isEmpty()) {
                item(key = "goals_empty") {
                    EmptyStateCard(
                        title = "Belum ada goal",
                        subtitle = "Tekan + untuk menambahkan target lomba atau kebugaran jangka panjang."
                    )
                }
            } else {
                items(uiState.goals, key = { "goal_${it.id}" }) { goal ->
                    GoalCard(
                        goal = goal,
                        onActivate = { onActivateGoal(goal.id) },
                        onRacePlan = { onLoadRacePlan(goal.id) },
                        onAskCoach = { onAskCoachGoal(goal) },
                        onEdit = { editingGoal = goal },
                        onDelete = { onDeleteGoal(goal.id) }
                    )
                }
            }
        }
    }

    if (uiState.isLoadingRacePlan) {
        AlertDialog(
            onDismissRequest = onDismissRacePlan,
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Menyusun Race Plan...") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = AthleticLime)
                    Text("Menghitung pacing, COT, & nutrisi...")
                }
            },
            confirmButton = {}
        )
    }

    uiState.racePlan?.let { plan ->
        RacePlanDialog(plan = plan, onDismiss = onDismissRacePlan)
    }
}

@Composable
private fun GoalCard(
    goal: ActiveGoalDto,
    onActivate: () -> Unit,
    onRacePlan: () -> Unit,
    onAskCoach: () -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    CoachCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            goal.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (goal.isPrimary) {
                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(
                                    text = "UTAMA",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AthleticLime,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        SportBadge(goal.category ?: goal.sportType)
                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Text(
                                text = "Prio ${goal.priority.uppercase(Locale.getDefault())}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        goal.daysRemaining?.let { d ->
                            val label = if (d >= 0) "H-$d" else "Selesai"
                            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = AthleticLime)
                        }
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit goal", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus goal", modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (!goal.location.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(goal.location, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            val targets = listOfNotNull(
                goal.targetDistanceKm?.let { String.format(Locale.US, "%.1f km", it) },
                goal.targetElevationM?.let { "+${it} m" },
                goal.elevationLossM?.let { "-${it} m" },
                goal.maxElevationM?.let { "max ${it} mdpl" },
                goal.maxGradientPct?.let { String.format(Locale.US, "max %.1f%%", it) }
            ).joinToString(" · ")
            if (targets.isNotBlank()) {
                Text(targets, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            }

            if (goal.elevationProfile.size >= 2) {
                ElevationProfileChart(
                    points = goal.elevationProfile,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                )
            }

            if (!goal.notes.isNullOrBlank()) {
                Text(goal.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${goalStatusLabel(goal.status)}${goal.trainingPhase?.let { " · Fase $it" } ?: ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!goal.isPrimary) {
                        OutlinedButton(
                            onClick = onActivate,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, AthleticLime.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AthleticLime)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Jadikan Utama", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRacePlan,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                    ) {
                        Text("Pacing & Nutrisi", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onAskCoach,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        border = BorderStroke(1.dp, AthleticLime.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AthleticLime)
                    ) {
                        Text("Tanya Coach AI", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun RacePlanDialog(plan: RacePlanResponse, onDismiss: () -> Unit) {
    val estHours = plan.estimatedFinishMin / 60
    val estMins = plan.estimatedFinishMin % 60
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = { Text("Race Plan · ${plan.title}", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Estimasi Finish: ${estHours}j ${estMins}m${plan.cutOffTimeMin?.let { " (COT: ${it / 60}j ${it % 60}m)" } ?: ""}",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(plan.strategySummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                if (plan.segments.isNotEmpty()) {
                    Text("Pacing Segmen", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    plan.segments.forEach { seg ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${seg.name}${seg.targetPace?.let { " · $it" } ?: ""}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                seg.effortCue?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                                seg.nutrition?.let { Text("Nutrisi: $it", style = MaterialTheme.typography.labelSmall, color = AthleticLime) }
                            }
                        }
                    }
                }
                plan.nutritionPlan?.let { n ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Text("Panduan Hidrasi & Karbo", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Air: ${n.waterMlPerHour} ml/jam · Karbo: ${n.carbsGPerHour} g/jam · Gel tiap ${n.gelIntervalMin} mnt",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    n.notes?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup", color = AthleticLime, fontWeight = FontWeight.Bold) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalFullScreenForm(
    initial: ActiveGoalDto?,
    gears: List<GearDto>,
    isUploadingGpx: Boolean,
    resolveFileName: (Uri) -> String,
    onUploadGpxNow: (Int, Uri) -> Unit,
    onClose: () -> Unit,
    onSave: (GoalUpsertRequest, Uri?) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var location by remember { mutableStateOf(initial?.location ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: initial?.sportType ?: "trail_run") }
    var priority by remember { mutableStateOf(initial?.priority?.let { if (it in listOf("A", "B", "C")) it else "A" } ?: "A") }
    var status by remember { mutableStateOf(initial?.status ?: "active") }
    var eventDateIso by remember { mutableStateOf(initial?.eventDate ?: initial?.targetDate ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    var distanceKm by remember { mutableStateOf(initial?.targetDistanceKm?.toString() ?: "") }
    var elevationGainM by remember { mutableStateOf(initial?.targetElevationM?.toString() ?: "") }
    var durationMin by remember { mutableStateOf(initial?.targetDurationMin?.toString() ?: "") }
    var cutOffTimeMin by remember { mutableStateOf(initial?.cutOffTimeMin?.toString() ?: "") }
    var targetPace by remember { mutableStateOf(initial?.targetPace ?: "") }
    var terrain by remember { mutableStateOf(initial?.terrainType ?: "") }
    var selectedGearId by remember { mutableStateOf(initial?.targetGearId) }
    var gearExpanded by remember { mutableStateOf(false) }

    var checkpointsNotes by remember { mutableStateOf(initial?.checkpointsNotes ?: "") }
    var nutritionNotes by remember { mutableStateOf(initial?.nutritionNotes ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    var pendingGpxUri by remember { mutableStateOf<Uri?>(null) }
    var selectedGpxName by remember { mutableStateOf(initial?.gpxFilename) }

    val gpxPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedGpxName = resolveFileName(uri)
            if (initial != null) {
                onUploadGpxNow(initial.id, uri)
            } else {
                pendingGpxUri = uri
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        focusedBorderColor = AthleticLime,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = AthleticLime,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = AthleticLime
    )

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = AthleticLime,
        selectedLabelColor = MaterialTheme.colorScheme.background
    )

    if (showDatePicker) {
        val initialMillis = remember(eventDateIso) {
            try {
                if (eventDateIso.isNotBlank()) {
                    LocalDate.parse(eventDateIso).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                } else null
            } catch (_: Exception) {
                null
            }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            eventDateIso = picked.toString()
                        }
                        showDatePicker = false
                    }
                ) { Text("Pilih", color = AthleticLime, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = { Text(if (initial == null) "Tambah Goal" else "Edit Goal", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                },
                actions = {
                    TextButton(
                        enabled = title.isNotBlank(),
                        onClick = {
                            onSave(
                                GoalUpsertRequest(
                                    title = title.trim(),
                                    category = category,
                                    eventDate = eventDateIso.trim().ifBlank { null },
                                    targetDistanceKm = distanceKm.replace(',', '.').toDoubleOrNull(),
                                    targetElevationM = elevationGainM.toIntOrNull(),
                                    elevationLossM = initial?.elevationLossM,
                                    maxElevationM = initial?.maxElevationM,
                                    minElevationM = initial?.minElevationM,
                                    maxGradientPct = initial?.maxGradientPct,
                                    targetDurationMin = durationMin.toIntOrNull(),
                                    cutOffTimeMin = cutOffTimeMin.toIntOrNull(),
                                    targetPace = targetPace.ifBlank { null },
                                    terrainType = terrain.ifBlank { null },
                                    location = location.ifBlank { null },
                                    priority = priority,
                                    status = status,
                                    isPrimary = initial?.isPrimary ?: false,
                                    notes = notes.ifBlank { null },
                                    checkpointsNotes = checkpointsNotes.ifBlank { null },
                                    nutritionNotes = nutritionNotes.ifBlank { null },
                                    targetGearId = selectedGearId
                                ),
                                pendingGpxUri
                            )
                        }
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold, color = AthleticLime)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card 1: Identitas Goal
            CoachCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Identitas Goal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Nama Goal") },
                        placeholder = { Text("Contoh: Argo Lasem Trail 21K") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Lokasi") },
                        placeholder = { Text("Contoh: Lasem, Rembang") },
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (eventDateIso.isBlank()) "Pilih Tanggal Target" else "Target: ${formatDisplayDate(eventDateIso)}"
                        )
                    }

                    Text("Kategori", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GOAL_CATEGORY_OPTIONS.forEach { (key, label) ->
                            FilterChip(
                                selected = category == key,
                                onClick = { category = key },
                                colors = chipColors,
                                label = { Text(label) }
                            )
                        }
                    }

                    Text("Prioritas", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GOAL_PRIORITY_OPTIONS.forEach { (key, label) ->
                            FilterChip(
                                selected = priority == key,
                                onClick = { priority = key },
                                colors = chipColors,
                                label = { Text(label) }
                            )
                        }
                    }

                    Text("Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GOAL_STATUS_OPTIONS.forEach { (key, label) ->
                            FilterChip(
                                selected = status == key,
                                onClick = { status = key },
                                colors = chipColors,
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // Card 2: Rute GPX & Profil Elevasi
            CoachCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Rute GPX", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    OutlinedButton(
                        onClick = { gpxPicker.launch(arrayOf("*/*")) },
                        enabled = !isUploadingGpx,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AthleticLime)
                    ) {
                        if (isUploadingGpx) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = AthleticLime, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Memproses GPX...")
                        } else {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(selectedGpxName ?: "Pilih File .GPX")
                        }
                    }

                    if (initial != null && (initial.elevationLossM != null || initial.maxElevationM != null || initial.maxGradientPct != null)) {
                        val gpxStats = listOfNotNull(
                            initial.targetDistanceKm?.let { String.format(Locale.US, "%.1f km", it) },
                            initial.targetElevationM?.let { "+${it} m EG" },
                            initial.elevationLossM?.let { "-${it} m EL" },
                            initial.maxElevationM?.let { "max ${it} mdpl" },
                            initial.maxGradientPct?.let { String.format(Locale.US, "max %.1f%%", it) }
                        ).joinToString(" · ")
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = gpxStats,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else if (pendingGpxUri != null) {
                        Text(
                            text = "File GPX akan diunggah otomatis setelah goal disimpan.",
                            style = MaterialTheme.typography.labelSmall,
                            color = AthleticLime
                        )
                    }

                    if (initial != null && initial.elevationProfile.size >= 2) {
                        ElevationProfileChart(
                            points = initial.elevationProfile,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                        )
                    }
                }
            }

            // Card 3: Target Fisik & Medan
            CoachCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Target & Medan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            distanceKm, { distanceKm = it },
                            label = { Text("Jarak (km)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            elevationGainM, { elevationGainM = it },
                            label = { Text("Elev Gain (m)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            durationMin, { durationMin = it },
                            label = { Text("Target (mnt)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            cutOffTimeMin, { cutOffTimeMin = it },
                            label = { Text("Cut-Off (mnt)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        targetPace, { targetPace = it },
                        label = { Text("Target Pace (opsional)") },
                        placeholder = { Text("Contoh: 6:30/km") },
                        singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth()
                    )

                    Text("Tipe Medan", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TERRAIN_CHIPS.forEach { chip ->
                            FilterChip(
                                selected = terrain.equals(chip, ignoreCase = true),
                                onClick = { terrain = if (terrain.equals(chip, ignoreCase = true)) "" else chip },
                                colors = chipColors,
                                label = { Text(chip) }
                            )
                        }
                    }

                    val selectedGearLabel = gears.firstOrNull { it.id == selectedGearId }?.name ?: "Belum dipilih"
                    ExposedDropdownMenuBox(expanded = gearExpanded, onExpandedChange = { gearExpanded = !gearExpanded }) {
                        OutlinedTextField(
                            value = selectedGearLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Gear Target") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(gearExpanded) },
                            colors = fieldColors,
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = gearExpanded,
                            onDismissRequest = { gearExpanded = false },
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            DropdownMenuItem(
                                text = { Text("Belum dipilih", color = MaterialTheme.colorScheme.onSurface) },
                                onClick = { selectedGearId = null; gearExpanded = false }
                            )
                            gears.forEach { g ->
                                DropdownMenuItem(
                                    text = { Text(g.name, color = MaterialTheme.colorScheme.onSurface) },
                                    onClick = { selectedGearId = g.id; gearExpanded = false }
                                )
                            }
                        }
                    }
                }
            }

            // Card 4: Logistik, Nutrisi & Catatan
            CoachCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Checkpoint, Nutrisi & Catatan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    OutlinedTextField(
                        checkpointsNotes, { checkpointsNotes = it },
                        label = { Text("Checkpoint / Water Station") },
                        minLines = 2, colors = fieldColors, modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        nutritionNotes, { nutritionNotes = it },
                        label = { Text("Catatan Nutrisi / Hidrasi") },
                        minLines = 2, colors = fieldColors, modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        notes, { notes = it },
                        label = { Text("Catatan Tambahan") },
                        minLines = 2, colors = fieldColors, modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        GoalUpsertRequest(
                            title = title.trim(),
                            category = category,
                            eventDate = eventDateIso.trim().ifBlank { null },
                            targetDistanceKm = distanceKm.replace(',', '.').toDoubleOrNull(),
                            targetElevationM = elevationGainM.toIntOrNull(),
                            elevationLossM = initial?.elevationLossM,
                            maxElevationM = initial?.maxElevationM,
                            minElevationM = initial?.minElevationM,
                            maxGradientPct = initial?.maxGradientPct,
                            targetDurationMin = durationMin.toIntOrNull(),
                            cutOffTimeMin = cutOffTimeMin.toIntOrNull(),
                            targetPace = targetPace.ifBlank { null },
                            terrainType = terrain.ifBlank { null },
                            location = location.ifBlank { null },
                            priority = priority,
                            status = status,
                            isPrimary = initial?.isPrimary ?: false,
                            notes = notes.ifBlank { null },
                            checkpointsNotes = checkpointsNotes.ifBlank { null },
                            nutritionNotes = nutritionNotes.ifBlank { null },
                            targetGearId = selectedGearId
                        ),
                        pendingGpxUri
                    )
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AthleticLime,
                    contentColor = MaterialTheme.colorScheme.background
                )
            ) {
                Text("Simpan Goal", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
internal fun ElevationProfileChart(
    points: List<ElevationPointDto>,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    val minElev = points.minOf { it.elev }.toFloat()
    val maxElev = points.maxOf { it.elev }.toFloat()
    val range = (maxElev - minElev).coerceAtLeast(1f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padY = 6f
        val usableH = (h - padY * 2).coerceAtLeast(1f)

        val linePath = Path()
        val fillPath = Path()

        points.forEachIndexed { idx, pt ->
            val x = (idx.toFloat() / (points.size - 1)) * w
            val norm = (pt.elev - minElev) / range
            val y = h - padY - (norm * usableH)

            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(w, h)
        fillPath.close()

        drawPath(path = fillPath, color = AthleticLime.copy(alpha = 0.16f))
        drawPath(
            path = linePath,
            color = AthleticLime,
            style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val lastY = h - padY - (((points.last().elev - minElev) / range) * usableH)
        drawCircle(color = AthleticLime, radius = 5f, center = Offset(w - 2f, lastY))
    }
}

private fun goalStatusLabel(status: String): String = when (status.lowercase(Locale.getDefault())) {
    "completed" -> "Selesai"
    "archived" -> "Arsip"
    else -> "Aktif"
}

private fun formatDisplayDate(isoDate: String): String {
    return try {
        val parsed = LocalDate.parse(isoDate)
        parsed.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID")))
    } catch (_: Exception) {
        isoDate
    }
}


