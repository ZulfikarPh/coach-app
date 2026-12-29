package com.zulfikar.coachapp.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zulfikar.coachapp.data.remote.ImportedActivityDto
import com.zulfikar.coachapp.ui.MainUiState
import com.zulfikar.coachapp.ui.theme.CoachOnRedContainer
import com.zulfikar.coachapp.ui.theme.CoachRedContainer
import java.util.Locale

private val SPORT_TYPES = listOf("run", "trail_run", "futsal", "cycling", "strength", "walk")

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
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by rememberSaveable { mutableStateOf<String?>(null) }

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
    }

    Scaffold(
        topBar = {
            TopAppBar(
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
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // File Picker
                    OutlinedButton(
                        onClick = { filePicker.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.AttachFile, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(selectedFileName ?: "Pilih File (.gpx / .tcx / .csv)")
                    }

                    // Sport Type Dropdown
                    ExposedDropdownMenuBox(
                        expanded = sportExpanded,
                        onExpandedChange = { sportExpanded = !sportExpanded }
                    ) {
                        OutlinedTextField(
                            value = sportType,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Jenis Olahraga (sport_type)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sportExpanded) },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = sportExpanded,
                            onDismissRequest = { sportExpanded = false }
                        ) {
                            SPORT_TYPES.forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type) },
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
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = gearExpanded) },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = gearExpanded,
                            onDismissRequest = { gearExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Tanpa gear") },
                                onClick = {
                                    selectedGearId = null
                                    gearExpanded = false
                                }
                            )
                            gears.forEach { gear ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${gear.name} (${String.format(Locale.US, "%.2f km", gear.totalDistanceKm)})")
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
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Catatan (opsional)") },
                        minLines = 2,
                        maxLines = 3,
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
                shape = RoundedCornerShape(14.dp)
            ) {
                if (uiState.isImportingActivity) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Mengunggah...")
                } else {
                    Icon(Icons.Default.CloudUpload, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Upload & Impor", fontWeight = FontWeight.SemiBold)
                }
            }

            uiState.importResult?.let { result ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Berhasil mengimpor ${result.importedCount} aktivitas.",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = activity.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${activity.sportType} · ${activity.activityDate ?: "-"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
                    color = CoachRedContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = CoachOnRedContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Peringatan Fast Start! Rata-rata HR 2 km pertama (${activity.first2kmAvgHr ?: "-"} bpm) melewati batas 139 bpm.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = CoachOnRedContainer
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
            fontWeight = FontWeight.Bold
        )
    }
}
