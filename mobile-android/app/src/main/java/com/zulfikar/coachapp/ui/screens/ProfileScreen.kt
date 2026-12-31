package com.zulfikar.coachapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zulfikar.coachapp.data.remote.AthleteProfileDto
import com.zulfikar.coachapp.data.remote.AthleteProfileUpdateRequest
import com.zulfikar.coachapp.ui.components.CoachCard
import com.zulfikar.coachapp.ui.theme.AthleticBackground
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.AthleticOutline
import com.zulfikar.coachapp.ui.theme.AthleticSurfaceElevated
import com.zulfikar.coachapp.ui.theme.AthleticTextPrimary
import com.zulfikar.coachapp.ui.theme.AthleticTextSecondary
import com.zulfikar.coachapp.ui.theme.CoachGreenContainer
import com.zulfikar.coachapp.ui.theme.CoachOnGreenContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    userName: String,
    profile: AthleteProfileDto?,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSave: (AthleteProfileUpdateRequest) -> Unit,
    onLogout: () -> Unit,
    isDarkTheme: Boolean = true,
    onToggleDarkTheme: (Boolean) -> Unit = {}
) {
    var name by remember(userName) { mutableStateOf(userName) }
    var sex by remember(profile) { mutableStateOf(profile?.sex ?: "male") }
    var birthDate by remember(profile) { mutableStateOf(profile?.birthDate ?: "") }
    var heightCm by remember(profile) { mutableStateOf(profile?.heightCm?.toString() ?: "") }
    var weightKg by remember(profile) { mutableStateOf(profile?.weightKg?.toString() ?: "") }
    var maxHr by remember(profile) { mutableStateOf(profile?.maxHr?.toString() ?: "") }
    var restingHr by remember(profile) { mutableStateOf(profile?.restingHrBaseline?.toString() ?: "") }
    var z2HrMax by remember(profile) { mutableStateOf(profile?.z2HrMax?.toString() ?: "") }
    var weeklyDays by remember(profile) { mutableIntStateOf(profile?.weeklyDaysAvailable ?: 5) }
    var experience by remember(profile) { mutableStateOf(profile?.experienceLevel ?: "intermediate") }
    var injuryHistory by remember(profile) { mutableStateOf(profile?.injuryHistory ?: "") }
    var dietaryPrefs by remember(profile) { mutableStateOf(profile?.dietaryPrefs ?: "") }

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

    fun submit() {
        onSave(
            AthleteProfileUpdateRequest(
                name = name.trim().ifBlank { null },
                sex = sex,
                birthDate = birthDate.trim().ifBlank { null },
                heightCm = heightCm.toIntOrNull(),
                weightKg = weightKg.replace(',', '.').toDoubleOrNull(),
                maxHr = maxHr.toIntOrNull(),
                restingHrBaseline = restingHr.toIntOrNull(),
                z2HrMax = z2HrMax.toIntOrNull(),
                weeklyDaysAvailable = weeklyDays,
                experienceLevel = experience,
                injuryHistory = injuryHistory.trim().ifBlank { null },
                dietaryPrefs = dietaryPrefs.trim().ifBlank { null }
            )
        )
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
                title = { Text("Profil Atlet", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    TextButton(enabled = !isSaving, onClick = { submit() }) {
                        Text(if (isSaving) "..." else "Simpan", color = AthleticLime, fontWeight = FontWeight.Bold)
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
            if (profile?.bmrKcal != null && profile.proteinMinG != null && profile.proteinMaxG != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, AthleticLime.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Estimasi Dasar (Mifflin-St Jeor)", style = MaterialTheme.typography.labelSmall, color = AthleticLime, fontWeight = FontWeight.Bold)
                        Text(
                            "BMR ~${profile.bmrKcal} kcal/hari · Protein ${profile.proteinMinG}–${profile.proteinMaxG} g/hari",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            CoachCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Data Fisik", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    OutlinedTextField(name, { name = it }, label = { Text("Nama") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = sex == "male", onClick = { sex = "male" }, colors = chipColors, label = { Text("Pria") })
                        FilterChip(selected = sex == "female", onClick = { sex = "female" }, colors = chipColors, label = { Text("Wanita") })
                    }
                    OutlinedTextField(birthDate, { birthDate = it }, label = { Text("Tanggal Lahir (YYYY-MM-DD)") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(heightCm, { heightCm = it }, label = { Text("Tinggi (cm)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        OutlinedTextField(weightKg, { weightKg = it }, label = { Text("Berat (kg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                    }
                }
            }

            CoachCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Zona HR & Latihan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(maxHr, { maxHr = it }, label = { Text("Max HR") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        OutlinedTextField(restingHr, { restingHr = it }, label = { Text("RHR") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        OutlinedTextField(z2HrMax, { z2HrMax = it }, label = { Text("Z2 Cap") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                    }
                    Text("Pengalaman", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("beginner" to "Pemula", "intermediate" to "Menengah", "advanced" to "Lanjutan").forEach { (key, label) ->
                            FilterChip(selected = experience == key, onClick = { experience = key }, colors = chipColors, label = { Text(label) })
                        }
                    }
                    Text("Hari latihan/minggu: $weeklyDays", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (3..7).forEach { day ->
                            FilterChip(selected = weeklyDays == day, onClick = { weeklyDays = day }, colors = chipColors, label = { Text("$day") })
                        }
                    }
                }
            }

            CoachCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Cedera & Nutrisi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    OutlinedTextField(injuryHistory, { injuryHistory = it }, label = { Text("Riwayat Cedera") }, minLines = 2, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(dietaryPrefs, { dietaryPrefs = it }, label = { Text("Pantangan / Preferensi Makan") }, minLines = 2, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                }
            }

            Button(
                enabled = !isSaving,
                onClick = { submit() },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AthleticLime, contentColor = MaterialTheme.colorScheme.background),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(if (isSaving) "Menyimpan..." else "Simpan Profil Atlet", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text("Keluar Akun", fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}