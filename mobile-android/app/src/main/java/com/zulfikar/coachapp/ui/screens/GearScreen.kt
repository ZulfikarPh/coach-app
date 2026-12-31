package com.zulfikar.coachapp.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zulfikar.coachapp.data.remote.GearDto
import com.zulfikar.coachapp.ui.MainUiState
import com.zulfikar.coachapp.ui.components.CoachCard
import com.zulfikar.coachapp.ui.components.EmptyStateCard
import com.zulfikar.coachapp.ui.components.LoadingStateColumn
import com.zulfikar.coachapp.ui.theme.AthleticBackground
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.AthleticLimeContainer
import com.zulfikar.coachapp.ui.theme.AthleticOnLime
import com.zulfikar.coachapp.ui.theme.AthleticOutline
import com.zulfikar.coachapp.ui.theme.AthleticSurface
import com.zulfikar.coachapp.ui.theme.AthleticSurfaceElevated
import com.zulfikar.coachapp.ui.theme.AthleticTextPrimary
import com.zulfikar.coachapp.ui.theme.AthleticTextSecondary
import com.zulfikar.coachapp.ui.theme.StatusCaution
import com.zulfikar.coachapp.ui.theme.StatusHighRisk
import com.zulfikar.coachapp.ui.theme.StatusOptimal
import java.util.Locale

private val GEAR_CATEGORIES = listOf("road", "trail", "hike", "cycling", "swim", "other")

private fun gearCategoryIcon(category: String): ImageVector = when (category.lowercase(Locale.getDefault())) {
    "trail", "hike" -> Icons.Rounded.Terrain
    "cycling" -> Icons.AutoMirrored.Filled.DirectionsBike
    "swim" -> Icons.Default.Pool
    "other" -> Icons.Default.SportsScore
    else -> Icons.AutoMirrored.Filled.DirectionsRun
}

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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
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
                    IconButton(
                        onClick = onRefresh,
                        enabled = !uiState.isLoadingGears,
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
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                shape = CircleShape,
                containerColor = AthleticLime,
                contentColor = AthleticOnLime,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!uiState.gearError.isNullOrBlank()) {
                item(key = "gear_error") {
                    ErrorBanner(message = uiState.gearError)
                }
            }

            item(key = "active_header") {
                Text(
                    "Gear Aktif",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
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
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Gear Pensiun (${retiredGears.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = if (retiredExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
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
    val wearPct = gear.wearPct ?: ((totalKm / maxKm) * 100.0)
    val barColor = when {
        wearPct > 95.0 -> StatusHighRisk
        wearPct > 75.0 -> StatusCaution
        else -> StatusOptimal
    }
    val isActive = gear.status == "active"
    val paceText = gear.avgPaceSecPerKm?.takeIf { it > 0 }?.let {
        String.format(Locale.US, "%d:%02d/km", it / 60, it % 60)
    } ?: "-"
    val hrText = gear.avgHr?.takeIf { it > 0 }?.let { "$it bpm" } ?: "-"

    CoachCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (isActive) AthleticLimeContainer else MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = gearCategoryIcon(gear.category),
                            contentDescription = null,
                            tint = if (isActive) AthleticLime else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            gear.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = listOfNotNull(gear.brand, gear.category.uppercase(Locale.getDefault())).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onToggleStatus,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, if (isActive) MaterialTheme.colorScheme.outline else AthleticLime.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isActive) MaterialTheme.colorScheme.onSurfaceVariant else AthleticLime
                    )
                ) {
                    Text(
                        if (isActive) "Pensiunkan" else "Aktifkan",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = String.format(Locale.US, "%.2f / %.0f km", totalKm, maxKm),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = String.format(Locale.US, "%.0f%%", wearPct),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = barColor
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }

            if ((gear.warning || wearPct > 75.0) && isActive) {
                Text(
                    text = String.format(Locale.US, "Odometer %.0f%% — pertimbangkan rotasi atau pensiunkan gear", wearPct),
                    style = MaterialTheme.typography.labelSmall,
                    color = barColor,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Pace avg: $paceText",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "HR avg: $hrText",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${gear.activityCount} sesi",
                    style = MaterialTheme.typography.labelMedium,
                    color = AthleticLime,
                    fontWeight = FontWeight.SemiBold
                )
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
        title = { Text("Tambah Gear", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Gear") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors)
                OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand (opsional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors)
                ExposedDropdownMenuBox(expanded = categoryExpanded, onExpandedChange = { categoryExpanded = !categoryExpanded }) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori") },
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                        GEAR_CATEGORIES.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat, color = MaterialTheme.colorScheme.onSurface) }, onClick = {
                                category = cat
                                categoryExpanded = false
                            })
                        }
                    }
                }
                OutlinedTextField(value = maxKm, onValueChange = { maxKm = it }, label = { Text("Batas Jarak (km)") }, singleLine = true, shape = RoundedCornerShape(12.dp), colors = fieldColors)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Catatan (opsional)") }, shape = RoundedCornerShape(12.dp), colors = fieldColors)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val limit = maxKm.toDoubleOrNull()?.takeIf { it > 0 } ?: 600.0
                    onSave(name, brand.ifBlank { null }, category, limit, notes.ifBlank { null })
                },
                enabled = name.isNotBlank(),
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