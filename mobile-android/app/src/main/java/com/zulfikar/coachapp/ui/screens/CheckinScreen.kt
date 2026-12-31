package com.zulfikar.coachapp.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.health.connect.client.PermissionController
import com.zulfikar.coachapp.data.health.HealthConnectAvailability
import com.zulfikar.coachapp.data.health.HealthConnectManager
import com.zulfikar.coachapp.ui.MainUiState
import com.zulfikar.coachapp.ui.components.CoachCard
import com.zulfikar.coachapp.ui.theme.AthleticBackground
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.AthleticLimeContainer
import com.zulfikar.coachapp.ui.theme.AthleticOnLime
import com.zulfikar.coachapp.ui.theme.AthleticOutline
import com.zulfikar.coachapp.ui.theme.AthleticSurfaceElevated
import com.zulfikar.coachapp.ui.theme.AthleticTextPrimary
import com.zulfikar.coachapp.ui.theme.AthleticTextSecondary
import com.zulfikar.coachapp.ui.theme.StatusCaution
import com.zulfikar.coachapp.ui.theme.StatusHighRisk
import com.zulfikar.coachapp.ui.theme.StatusOptimal
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckinScreen(
    uiState: MainUiState,
    healthConnectManager: HealthConnectManager,
    onSyncHealthConnect: () -> Unit,
    onHealthSyncError: (String) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onSubmitCheckin: (
        checkinDate: String,
        domsScore: Int,
        stairsPain: Int,
        sleepHours: Double?,
        energyScore: Int?,
        restingHr: Int?,
        notes: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onToggleReminder(granted)
    }
    val scope = rememberCoroutineScope()
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { grantedPermissions ->
        if (grantedPermissions.containsAll(healthConnectManager.requiredPermissions)) {
            onSyncHealthConnect()
        } else {
            onHealthSyncError("Izin Health Connect belum lengkap. Izinkan Steps, Sleep, dan Resting HR untuk sinkronisasi.")
        }
    }
    var checkinDate by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var domsScore by rememberSaveable { mutableFloatStateOf(3f) }
    var stairsPain by rememberSaveable { mutableFloatStateOf(2f) }
    var sleepHours by rememberSaveable { mutableStateOf("7.5") }
    var energyScore by rememberSaveable { mutableFloatStateOf(7f) }
    var restingHr by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AthleticLime,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedLabelColor = AthleticLime,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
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
                        Text("Daily Check-in", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Pantau kesiapan tubuh & recovery",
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
            // Morning Check-in Reminder Toggle Card
            CoachCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pengingat Check-in Pagi (07:00)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Notifikasi harian untuk isi DOMS, nyeri tangga, & energi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = uiState.reminderEnabled,
                        onCheckedChange = { enable ->
                            if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                                != PackageManager.PERMISSION_GRANTED
                            ) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToggleReminder(enable)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AthleticOnLime,
                            checkedTrackColor = AthleticLime,
                            checkedBorderColor = AthleticLime,
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                            uncheckedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                }
            }

            // Health Connect Sync Card
            CoachCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Android Health Connect",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Ambil otomatis langkah, jam tidur, dan resting HR hari ini tanpa menimpa skor DOMS/energi manual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            when (val availability = healthConnectManager.checkAvailability()) {
                                is HealthConnectAvailability.Unavailable -> {
                                    onHealthSyncError(availability.message)
                                }
                                HealthConnectAvailability.Available -> {
                                    scope.launch {
                                        val granted = try {
                                            healthConnectManager.hasAllPermissions()
                                        } catch (_: Exception) {
                                            false
                                        }
                                        if (granted) {
                                            onSyncHealthConnect()
                                        } else {
                                            permissionLauncher.launch(healthConnectManager.requiredPermissions)
                                        }
                                    }
                                }
                            }
                        },
                        enabled = !uiState.isSyncingHealth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, AthleticLime.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = AthleticLime
                        )
                    ) {
                        if (uiState.isSyncingHealth) {
                            CircularProgressIndicator(
                                color = AthleticLime,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Menyinkronkan...", fontWeight = FontWeight.SemiBold)
                        } else {
                            Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sync Health Connect", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (!uiState.healthSyncError.isNullOrBlank()) {
                        ErrorBanner(message = uiState.healthSyncError)
                    }
                    uiState.healthSyncSuccess?.let { synced ->
                        Surface(
                            color = AthleticLimeContainer,
                            shape = RoundedCornerShape(12.dp),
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
                                    tint = AthleticLime,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val parts = listOfNotNull(
                                    synced.steps?.let { "Steps: $it" },
                                    synced.sleepHours?.let { "Tidur: ${it}j" },
                                    synced.restingHr?.let { "RHR: $it bpm" }
                                ).joinToString(" · ")
                                Text(
                                    text = "Tersinkron (${synced.checkinDate})${if (parts.isNotBlank()) " — $parts" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = AthleticLime
                                )
                            }
                        }
                    }
                }
            }

            // Manual Check-in Sliders & Fields Card
            CoachCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = checkinDate,
                        onValueChange = { checkinDate = it },
                        label = { Text("Tanggal Check-in (YYYY-MM-DD)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    ScoreSlider(
                        label = "Skor DOMS (nyeri otot)",
                        value = domsScore,
                        onValueChange = { domsScore = it },
                        hint = "1 = segar, 10 = sangat pegal",
                        higherIsBetter = false
                    )

                    ScoreSlider(
                        label = "Nyeri Turun Tangga",
                        value = stairsPain,
                        onValueChange = { stairsPain = it },
                        hint = "1 = tidak sakit, 10 = sangat sakit",
                        higherIsBetter = false
                    )

                    ScoreSlider(
                        label = "Skor Energi",
                        value = energyScore,
                        onValueChange = { energyScore = it },
                        hint = "1 = lemas, 10 = sangat bertenaga",
                        higherIsBetter = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = sleepHours,
                            onValueChange = { sleepHours = it },
                            label = { Text("Jam Tidur") },
                            placeholder = { Text("7.5") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = restingHr,
                            onValueChange = { restingHr = it },
                            label = { Text("Resting HR") },
                            placeholder = { Text("58 (opsional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Catatan (opsional)") },
                        placeholder = { Text("Misal: Paha depan lumayan reda saat turun tangga.") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!uiState.checkinError.isNullOrBlank()) {
                ErrorBanner(message = uiState.checkinError)
            }

            uiState.checkinSuccess?.let { saved ->
                Surface(
                    color = AthleticLimeContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AthleticLime.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AthleticLime
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Check-in ${saved.checkinDate} tersimpan (DOMS ${saved.domsScore}, Tangga ${saved.stairsPain}).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AthleticLime
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSubmitCheckin(
                        checkinDate,
                        domsScore.roundToInt(),
                        stairsPain.roundToInt(),
                        sleepHours.replace(',', '.').toDoubleOrNull(),
                        energyScore.roundToInt(),
                        restingHr.toIntOrNull(),
                        notes
                    )
                },
                enabled = !uiState.isSubmittingCheckin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AthleticLime,
                    contentColor = AthleticOnLime,
                    disabledContainerColor = AthleticLime.copy(alpha = 0.35f),
                    disabledContentColor = AthleticOnLime.copy(alpha = 0.6f)
                )
            ) {
                if (uiState.isSubmittingCheckin) {
                    CircularProgressIndicator(
                        color = AthleticOnLime,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = "Simpan Check-in",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private fun sliderAccentColor(score: Int, higherIsBetter: Boolean): Color {
    return if (higherIsBetter) {
        when {
            score >= 7 -> StatusOptimal
            score >= 4 -> StatusCaution
            else -> StatusHighRisk
        }
    } else {
        when {
            score <= 3 -> StatusOptimal
            score <= 6 -> StatusCaution
            else -> StatusHighRisk
        }
    }
}

@Composable
private fun ScoreSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    hint: String,
    higherIsBetter: Boolean
) {
    val scoreInt = value.roundToInt()
    val accent = sliderAccentColor(scoreInt, higherIsBetter)

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
            ) {
                Text(
                    text = "$scoreInt / 10",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 1f..10f,
            steps = 8,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                activeTickColor = MaterialTheme.colorScheme.background.copy(alpha = 0.35f),
                inactiveTickColor = MaterialTheme.colorScheme.outline
            )
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}