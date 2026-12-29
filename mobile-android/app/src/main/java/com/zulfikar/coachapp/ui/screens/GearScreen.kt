package com.zulfikar.coachapp.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zulfikar.coachapp.data.remote.GearDto
import com.zulfikar.coachapp.ui.MainUiState
import com.zulfikar.coachapp.ui.components.CoachCard
import com.zulfikar.coachapp.ui.components.EmptyStateCard
import com.zulfikar.coachapp.ui.components.LoadingStateColumn
import java.util.Locale

private val GEAR_CATEGORIES = listOf("road", "trail", "hike", "cycling", "swim", "other")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GearScreen(
    uiState: MainUiState,
    onRefresh: () -> Unit,
    onToggleStatus: (GearDto) -> Unit,
    onCreateGear: (name: String, brand: String?, category: String, maxDistanceKm: Double, notes: String?) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var retiredExpanded by rememberSaveable { mutableStateOf(false) }

    val allGears = uiState.gears.ifEmpty { uiState.dashboard?.gears.orEmpty() }
    val activeGears = allGears.filter { it.status == "active" }
    val retiredGears = allGears.filter { it.status != "active" }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Gear", fontWeight = FontWeight.Bold)
                        Text(
                            text = "${activeGears.size} aktif · ${retiredGears.size} pensiun",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh, enabled = !uiState.isLoadingGears) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Gear")
            }
        }
    ) { innerPadding ->
        if (uiState.isLoadingGears && allGears.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                LoadingStateColumn("Memuat data gear...")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!uiState.gearError.isNullOrBlank()) {
                item(key = "gear_error") {
                    ErrorBanner(message = uiState.gearError)
                }
            }

            item(key = "active_header") {
                Text("Gear Aktif", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (activeGears.isEmpty()) {
                item(key = "active_empty") {
                    EmptyStateCard(
                        title = "Belum ada gear aktif",
                        subtitle = "Tekan tombol + untuk menambahkan gear baru."
                    )
                }
            } else {
                items(activeGears, key = { "active_gear_${it.id}" }) { gear ->
                    GearTrackerCard(gear = gear, onToggleStatus = { onToggleStatus(gear) })
                }
            }

            if (retiredGears.isNotEmpty()) {
                item(key = "retired_header") {
                    Surface(
                        onClick = { retiredExpanded = !retiredExpanded },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Gear Pensiun (${retiredGears.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = if (retiredExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }
                    }
                }

                if (retiredExpanded) {
                    items(retiredGears, key = { "retired_gear_${it.id}" }) { gear ->
                        GearTrackerCard(gear = gear, onToggleStatus = { onToggleStatus(gear) })
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddGearDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, brand, category, maxKm, notes ->
                onCreateGear(name, brand, category, maxKm, notes)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun GearTrackerCard(gear: GearDto, onToggleStatus: () -> Unit) {
    val totalKm = gear.totalKm ?: gear.totalDistanceKm
    val maxKm = (gear.maxDistanceKm ?: 600.0).coerceAtLeast(1.0)
    val progress = (totalKm / maxKm).toFloat().coerceIn(0f, 1f)
    val paceText = gear.avgPaceSecPerKm?.takeIf { it > 0 }?.let {
        String.format(Locale.US, "%d:%02d/km", it / 60, it % 60)
    } ?: "-"
    val hrText = gear.avgHr?.takeIf { it > 0 }?.let { "$it bpm" } ?: "-"

    CoachCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(gear.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = listOfNotNull(gear.brand, gear.category.uppercase(Locale.getDefault())).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = onToggleStatus) {
                    Text(if (gear.status == "active") "Pensiunkan" else "Aktifkan")
                }
            }

            val wearPct = gear.wearPct ?: ((totalKm / maxKm) * 100.0)
            val isWarn = gear.warning || wearPct >= 85.0
            val barColor = when {
                wearPct >= 100.0 -> androidx.compose.ui.graphics.Color(0xFFDC2626)
                isWarn -> androidx.compose.ui.graphics.Color(0xFFD97706)
                else -> MaterialTheme.colorScheme.primary
            }
            LinearProgressIndicator(
                progress = { progress },
                color = barColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            if (isWarn && gear.status == "active") {
                Text(
                    text = String.format(Locale.US, "⚠ Odometer %.0f%% — pertimbangkan rotasi/pensiunkan gear", wearPct),
                    style = MaterialTheme.typography.labelSmall,
                    color = barColor,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = String.format(Locale.US, "%.2f / %.0f km", totalKm, maxKm),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${gear.activityCount} aktivitas",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Pace avg: $paceText", style = MaterialTheme.typography.bodySmall)
                Text("HR avg: $hrText", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddGearDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, brand: String?, category: String, maxDistanceKm: Double, notes: String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("road") }
    var categoryExpanded by remember { mutableStateOf(false) }
    var maxKm by remember { mutableStateOf("600") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Gear", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Gear") }, singleLine = true)
                OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand (opsional)") }, singleLine = true)
                ExposedDropdownMenuBox(expanded = categoryExpanded, onExpandedChange = { categoryExpanded = !categoryExpanded }) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                        GEAR_CATEGORIES.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat) }, onClick = {
                                category = cat
                                categoryExpanded = false
                            })
                        }
                    }
                }
                OutlinedTextField(value = maxKm, onValueChange = { maxKm = it }, label = { Text("Batas Jarak (km)") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Catatan (opsional)") })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val limit = maxKm.toDoubleOrNull()?.takeIf { it > 0 } ?: 600.0
                    onSave(name, brand.ifBlank { null }, category, limit, notes.ifBlank { null })
                },
                enabled = name.isNotBlank()
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
