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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zulfikar.coachapp.data.remote.ScheduleUpsertRequest
import com.zulfikar.coachapp.data.remote.ScheduledSessionDto
import com.zulfikar.coachapp.ui.MainUiState
import com.zulfikar.coachapp.ui.components.CoachCard
import com.zulfikar.coachapp.ui.components.EmptyStateCard
import com.zulfikar.coachapp.ui.components.SportBadge
import com.zulfikar.coachapp.ui.theme.CoachGreenContainer
import com.zulfikar.coachapp.ui.theme.CoachGreenPrimary
import com.zulfikar.coachapp.ui.theme.CoachOnGreenContainer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val PLAN_SPORTS = listOf("run", "trail_run", "hike", "cycling", "walk", "swim", "strength", "rest")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanScreen(
    uiState: MainUiState,
    resolveFileName: (Uri) -> String,
    onRefresh: () -> Unit,
    onLoadMonth: (String) -> Unit = {},
    onGenerateWeekly: () -> Unit,
    onCreateSchedule: (ScheduleUpsertRequest) -> Unit,
    onUpdateSchedule: (Int, ScheduleUpsertRequest) -> Unit,
    onUpdateScheduleStatus: (Int, String) -> Unit,
    onUploadScheduleGpx: (Int, Uri) -> Unit,
    onDeleteSchedule: (Int) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ScheduledSessionDto?>(null) }
    var isMonthView by remember { mutableStateOf(false) }
    val currentMonth = remember { YearMonth.now() }

    val sessions = if (isMonthView && uiState.monthlySchedules.isNotEmpty()) {
        uiState.monthlySchedules
    } else {
        uiState.dashboard?.upcomingSessions.orEmpty()
    }
    val monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val weekDays = (0..6).map { monday.plusDays(it.toLong()) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, titleContentColor = MaterialTheme.colorScheme.onSurface, navigationIconContentColor = MaterialTheme.colorScheme.onSurface, actionIconContentColor = MaterialTheme.colorScheme.onSurface),
                
                title = { Text("Plan", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onRefresh, enabled = !uiState.isLoadingDashboard) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAdd = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Jadwal")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Toggle 7 Hari | Bulan
            item(key = "plan_view_toggle") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isMonthView,
                        onClick = { isMonthView = false },
                        label = { Text("7 Hari") }
                    )
                    FilterChip(
                        selected = isMonthView,
                        onClick = {
                            isMonthView = true
                            onLoadMonth(currentMonth.toString())
                        },
                        label = { Text("Bulan") }
                    )
                }
            }

            // Weekly or Monthly Calendar
            item(key = "plan_week_strip") {
                if (isMonthView) {
                    MonthlyCalendarCard(
                        month = currentMonth,
                        sessions = uiState.monthlySchedules.ifEmpty { sessions }
                    )
                } else {
                    CoachCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            weekDays.forEach { day ->
                                val isToday = day == LocalDate.now()
                                val sessionForDay = sessions.firstOrNull { it.scheduledDate == day.toString() }
                                val dotColor = when (sessionForDay?.status) {
                                    "completed" -> Color(0xFF10B981)
                                    "skipped" -> Color(0xFF94A3B8)
                                    "planned", "scheduled", "modified" -> MaterialTheme.colorScheme.primary
                                    else -> Color.Transparent
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isToday) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("id-ID")).take(3),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isToday) AthleticLime else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${day.dayOfMonth}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isToday) AthleticLime else MaterialTheme.colorScheme.onSurface
                                    )
                                    Box(Modifier.size(6.dp).clip(CircleShape).background(dotColor))
                                }
                            }
                        }
                    }
                }
            }

            // AI Generate Button
            item(key = "plan_ai_btn") {
                Button(
                    onClick = onGenerateWeekly,
                    enabled = !uiState.isGeneratingPlan,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (uiState.isGeneratingPlan) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Menyusun jadwal 7 hari...")
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Susun Ulang AI (7 Hari)", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (!uiState.coachError.isNullOrBlank()) {
                item(key = "plan_err") { ErrorBanner(uiState.coachError) }
            }

            if (sessions.isEmpty()) {
                item(key = "plan_empty") {
                    EmptyStateCard(
                        title = "Belum ada jadwal",
                        subtitle = "Tekan \"Susun Ulang AI (7 Hari)\" atau tombol + untuk menambah sesi."
                    )
                }
            } else {
                items(sessions, key = { "plan_session_${it.id}" }) { session ->
                    PlanSessionCard(
                        session = session,
                        onToggleDone = {
                            val next = if (session.status == "completed") "planned" else "completed"
                            onUpdateScheduleStatus(session.id, next)
                        },
                        onEdit = { editing = session },
                        onDelete = { onDeleteSchedule(session.id) }
                    )
                }
            }
        }
    }

    if (showAdd) {
        PlanFormDialog(
            initial = null,
            isUploadingGpx = uiState.isUploadingGpx,
            resolveFileName = resolveFileName,
            onUploadGpx = {},
            onDismiss = { showAdd = false }
        ) { req ->
            onCreateSchedule(req)
            showAdd = false
        }
    }
    editing?.let { target ->
        PlanFormDialog(
            initial = target,
            isUploadingGpx = uiState.isUploadingGpx,
            resolveFileName = resolveFileName,
            onUploadGpx = { uri -> onUploadScheduleGpx(target.id, uri) },
            onDismiss = { editing = null }
        ) { req ->
            onUpdateSchedule(target.id, req)
            editing = null
        }
    }
}

@Composable
private fun PlanSessionCard(
    session: ScheduledSessionDto,
    onToggleDone: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val hasDetails = session.workoutSteps.isNotEmpty() || !session.nutritionCue.isNullOrBlank()

    val (statusLabel, bg, fg) = when (session.status) {
        "completed" -> Triple("SELESAI", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
        "skipped" -> Triple("DILEWATI", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        else -> Triple("TERJADWAL", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
    }

    CoachCard(
        modifier = Modifier.clickable(enabled = hasDetails) { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(session.scheduledDate, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = AthleticLime)
                    SportBadge(session.sportType)
                    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
                        Text(statusLabel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = fg, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                    }
                }
                Row {
                    IconButton(onClick = onToggleDone, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.CheckCircle, contentDescription = "Selesai", modifier = Modifier.size(18.dp), tint = if (session.status == "completed") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(session.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (hasDetails) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            val targets = listOfNotNull(
                session.targetDistanceKm?.let { String.format(Locale.US, "%.1f km", it) },
                session.targetDurationMin?.let { "$it mnt" },
                session.targetHrMax?.let { "HR ≤ $it bpm" }
            ).joinToString(" · ")
            if (targets.isNotBlank()) Text(targets, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)

            // Extra Badges (+EG m, RPE, Pace, Gear)
            val extraBadges = buildList {
                session.targetElevationM?.let { add("+${it} m EG") }
                session.targetRpe?.let { add("RPE $it/10") }
                session.targetPace?.takeIf { it.isNotBlank() }?.let { add("Pace $it") }
                session.gearName?.takeIf { it.isNotBlank() && !it.equals("none", ignoreCase = true) }?.let { add("Gear: $it") }
            }
            if (extraBadges.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    extraBadges.take(3).forEach { badge ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (!session.coachNote.isNullOrBlank()) {
                Text(session.coachNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!session.rationale.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = session.rationale,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Expandable Workout Steps & Nutrition Cue
            if (expanded && hasDetails) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                if (session.workoutSteps.isNotEmpty()) {
                    Text("Struktur Sesi", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    session.workoutSteps.forEach { step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            val phaseLabel = when (step.phase?.lowercase(Locale.getDefault())) {
                                "warmup" -> "Pemanasan"
                                "main" -> "Inti"
                                "cooldown" -> "Pendinginan"
                                else -> step.title ?: "Langkah"
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "$phaseLabel${step.durationMin?.let { " · ${it}m" } ?: ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = step.instruction ?: step.title ?: "-",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                if (!session.nutritionCue.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Nutrisi: ${session.nutritionCue}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlanFormDialog(
    initial: ScheduledSessionDto?,
    isUploadingGpx: Boolean,
    resolveFileName: (Uri) -> String,
    onUploadGpx: (Uri) -> Unit,
    onDismiss: () -> Unit,
    onSave: (ScheduleUpsertRequest) -> Unit
) {
    var date by remember { mutableStateOf(initial?.scheduledDate ?: LocalDate.now().toString()) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var sport by remember { mutableStateOf(initial?.sportType ?: "run") }
    var expanded by remember { mutableStateOf(false) }
    var distance by remember { mutableStateOf(initial?.targetDistanceKm?.toString() ?: "") }
    var elevation by remember { mutableStateOf(initial?.targetElevationM?.toString() ?: "") }
    var duration by remember { mutableStateOf(initial?.targetDurationMin?.toString() ?: "") }
    var hrMax by remember { mutableStateOf(initial?.targetHrMax?.toString() ?: "") }
    var rpe by remember { mutableStateOf(initial?.targetRpe?.toString() ?: "") }
    var pace by remember { mutableStateOf(initial?.targetPace ?: "") }
    var nutritionCue by remember { mutableStateOf(initial?.nutritionCue ?: "") }
    var notes by remember { mutableStateOf(initial?.coachNote ?: "") }
    var gpxName by remember { mutableStateOf(initial?.gpxFilename) }

    val gpxPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            gpxName = resolveFileName(uri)
            onUploadGpx(uri)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Jadwal" else "Edit Jadwal", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(date, { date = it }, label = { Text("Tanggal (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(title, { title = it }, label = { Text("Judul") }, singleLine = true)
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = sport,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Jenis Olahraga") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded, { expanded = false }) {
                        PLAN_SPORTS.forEach { s ->
                            DropdownMenuItem(text = { Text(s) }, onClick = { sport = s; expanded = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(distance, { distance = it }, label = { Text("Km") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(duration, { duration = it }, label = { Text("Mnt") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(hrMax, { hrMax = it }, label = { Text("HR") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(elevation, { elevation = it }, label = { Text("+EG m") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(rpe, { rpe = it }, label = { Text("RPE") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(pace, { pace = it }, label = { Text("Pace") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(nutritionCue, { nutritionCue = it }, label = { Text("Nutrisi/Hidrasi (opsional)") }, singleLine = true)
                OutlinedTextField(notes, { notes = it }, label = { Text("Catatan") }, maxLines = 2)

                if (initial != null) {
                    OutlinedButton(
                        onClick = { gpxPicker.launch(arrayOf("*/*")) },
                        enabled = !isUploadingGpx,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isUploadingGpx) "Mengunggah GPX..." else (gpxName ?: "Upload GPX Rute"))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && date.isNotBlank(),
                onClick = {
                    onSave(
                        ScheduleUpsertRequest(
                            scheduledDate = date.trim(),
                            title = title.trim(),
                            sportType = sport,
                            targetDistanceKm = distance.replace(',', '.').toDoubleOrNull(),
                            targetElevationM = elevation.toIntOrNull(),
                            targetPace = pace.ifBlank { null },
                            targetDurationMin = duration.toIntOrNull(),
                            targetHrMax = hrMax.toIntOrNull(),
                            targetRpe = rpe.toIntOrNull(),
                            nutritionCue = nutritionCue.ifBlank { null },
                            notes = notes.ifBlank { null }
                        )
                    )
                }
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun MonthlyCalendarCard(month: YearMonth, sessions: List<ScheduledSessionDto>) {
    val firstDay = month.atDay(1)
    val startOffset = (firstDay.dayOfWeek.value - 1) // Mon=0..Sun=6
    val totalDays = month.lengthOfMonth()
    val cells = List(startOffset) { null } + (1..totalDays).toList()
    val rows = cells.chunked(7)
    val monthTitle = month.month.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("id-ID")) + " ${month.year}"

    CoachCard {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(monthTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach { d ->
                    Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                }
            }
            rows.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    for (i in 0 until 7) {
                        val dayNum = row.getOrNull(i)
                        if (dayNum == null) {
                            Box(modifier = Modifier.weight(1f).height(34.dp))
                        } else {
                            val d = month.atDay(dayNum)
                            val isToday = d == LocalDate.now()
                            val ses = sessions.firstOrNull { it.scheduledDate == d.toString() }
                            val dot = when (ses?.status) {
                                "completed" -> Color(0xFF10B981)
                                "skipped" -> Color(0xFF94A3B8)
                                "planned", "scheduled", "modified" -> MaterialTheme.colorScheme.primary
                                else -> Color.Transparent
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isToday) MaterialTheme.colorScheme.primaryContainer else Color.Transparent),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "$dayNum",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isToday || ses != null) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isToday) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Box(Modifier.size(5.dp).clip(CircleShape).background(dot))
                            }
                        }
                    }
                }
            }
        }
    }
}
