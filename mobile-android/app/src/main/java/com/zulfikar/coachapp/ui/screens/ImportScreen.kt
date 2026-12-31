package com.zulfikar.coachapp.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zulfikar.coachapp.data.remote.ImportedActivityDto
import com.zulfikar.coachapp.ui.MainUiState
import com.zulfikar.coachapp.ui.components.CoachCard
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

private val SPORT_TYPES = listOf("run", "trail_run", "futsal", "cycling", "strength", "walk")

private fun formatFileSize(bytes: Long?): String {
    if (bytes == null || bytes <= 0L) return ""
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(
    uiState: MainUiState,
    resolveFileName: (Uri) -> String,
    onImportActivity: (
        fileUri: Uri,
        sportType: String,
        gearId: Int?,
        title: String?,
        notes: String?
    ) -> Unit
) {
    val context = LocalContext.current
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedFileSize by rememberSaveable { mutableStateOf<String?>(null) }

    var sportType by rememberSaveable { mutableStateOf("run") }
    var sportExpanded by remember { mutableStateOf(false) }

    val gears = uiState.dashboard?.gears.orEmpty()
    var selectedGearId by rememberSaveable { mutableStateOf<Int?>(null) }
    var gearExpanded by remember { mutableStateOf(false) }

    var title by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        selectedUri = uri
        selectedFileName = uri?.let { resolveFileName(it) }
        selectedFileSize = uri?.let { targetUri ->
            try {
                context.contentResolver.query(targetUri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (idx >= 0 && !cursor.isNull(idx)) formatFileSize(cursor.getLong(idx)) else null
                    } else null
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AthleticLime,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = AthleticLime,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        focusedTrailingIconColor = AthleticLime,
        unfocusedTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = AthleticLime
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = {
                    Column {
                        Text("Import Aktivitas", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Upload file .gpx, .tcx, atau .csv Strava",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Modern Dropzone File Picker
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selectedUri != null) AthleticLime.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { filePicker.launch(arrayOf("*/*")) }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(if (selectedUri != null) AthleticLimeContainer else MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selectedUri != null) Icons.AutoMirrored.Filled.InsertDriveFile else Icons.Default.CloudUpload,
                            contentDescription = null,
                            tint = AthleticLime,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    if (selectedFileName != null) {
                        Text(
                            text = selectedFileName!!,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        val meta = listOfNotNull(
                            selectedFileSize?.takeIf { it.isNotBlank() },
                            "Ketuk untuk ganti file"
                        ).joinToString(" · ")
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = AthleticLime
                        )
                    } else {
                        Text(
                            text = "Pilih file aktivitas",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Mendukung format .gpx, .tcx, atau .csv Strava",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Metadata Card
            CoachCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Sport Type Dropdown
                    ExposedDropdownMenuBox(
                        expanded = sportExpanded,
                        onExpandedChange = { sportExpanded = !sportExpanded }
                    ) {
                        OutlinedTextField(
                            value = sportType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Jenis Olahraga") },
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sportExpanded) },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = sportExpanded,
                            onDismissRequest = { sportExpanded = false },
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            SPORT_TYPES.forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type, color = MaterialTheme.colorScheme.onSurface) },
                                    onClick = {
                                        sportType = type
                                        sportExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Gear Dropdown
                    val selectedGearName = gears.firstOrNull { it.id == selectedGearId }?.name ?: "Tanpa gear"
                    ExposedDropdownMenuBox(
                        expanded = gearExpanded,
                        onExpandedChange = { gearExpanded = !gearExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedGearName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Gear (opsional)") },
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = gearExpanded) },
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
                                text = { Text("Tanpa gear", color = MaterialTheme.colorScheme.onSurface) },
                                onClick = {
                                    selectedGearId = null
                                    gearExpanded = false
                                }
                            )
                            gears.forEach { gear ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            "${gear.name} (${String.format(Locale.US, "%.2f km", gear.totalDistanceKm)})",
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        selectedGearId = gear.id
                                        gearExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul aktivitas (opsional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Catatan (opsional)") },
                        minLines = 2,
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!uiState.importError.isNullOrBlank()) {
                ErrorBanner(message = uiState.importError)
            }

            Button(
                onClick = {
                    val uri = selectedUri ?: return@Button
                    onImportActivity(uri, sportType, selectedGearId, title, notes)
                },
                enabled = selectedUri != null && !uiState.isImportingActivity,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AthleticLime,
                    contentColor = AthleticOnLime,
                    disabledContainerColor = AthleticLime.copy(alpha = 0.3f),
                    disabledContentColor = AthleticOnLime.copy(alpha = 0.6f)
                )
            ) {
                if (uiState.isImportingActivity) {
                    CircularProgressIndicator(
                        color = AthleticOnLime,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Mengunggah...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Upload & Impor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            uiState.importResult?.let { result ->
                Surface(
                    color = AthleticLimeContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AthleticLime.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AthleticLime
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Berhasil mengimpor ${result.importedCount} aktivitas.",
                            fontWeight = FontWeight.SemiBold,
                            color = AthleticLime
                        )
                    }
                }

                result.activities.forEach { activity ->
                    ImportedActivityCard(activity = activity)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ImportedActivityCard(activity: ImportedActivityDto) {
    CoachCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activity.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = activity.activityDate ?: "-",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SportBadge(sportType = activity.sportType)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricChip("Jarak", String.format(Locale.US, "%.2f km", activity.distanceKm))
                MetricChip("Elevasi", activity.elevationGainM?.let { String.format(Locale.US, "%.0f m", it) } ?: "-")
                MetricChip("Avg HR", activity.avgHr?.let { "$it bpm" } ?: "-")
            }
            if (activity.fastStartWarning) {
                Surface(
                    color = StatusHighRiskContainer,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StatusHighRisk.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = StatusHighRisk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Peringatan Fast Start! Rata-rata HR 2 km pertama (${activity.first2kmAvgHr ?: "-"} bpm) melewati batas 139 bpm.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = StatusHighRisk
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
