package com.zulfikar.coachapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfikar.coachapp.data.remote.AthleteProfileUpdateRequest
import com.zulfikar.coachapp.ui.theme.AthleticBackground
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.AthleticOutline
import com.zulfikar.coachapp.ui.theme.AthleticSurface
import com.zulfikar.coachapp.ui.theme.AthleticSurfaceElevated
import com.zulfikar.coachapp.ui.theme.AthleticTextPrimary
import com.zulfikar.coachapp.ui.theme.AthleticTextSecondary

@Composable
fun OnboardingScreen(
    isSaving: Boolean,
    onComplete: (AthleteProfileUpdateRequest) -> Unit,
    onSkip: () -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(1) }

    var sex by rememberSaveable { mutableStateOf("male") }
    var birthDate by rememberSaveable { mutableStateOf("") }
    var heightCm by rememberSaveable { mutableStateOf("") }
    var weightKg by rememberSaveable { mutableStateOf("") }

    var maxHr by rememberSaveable { mutableStateOf("") }
    var restingHr by rememberSaveable { mutableStateOf("") }
    var weeklyDays by rememberSaveable { mutableIntStateOf(5) }
    var experience by rememberSaveable { mutableStateOf("intermediate") }

    var injuryHistory by rememberSaveable { mutableStateOf("") }
    var dietaryPrefs by rememberSaveable { mutableStateOf("") }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Langkah $step dari 3",
                style = MaterialTheme.typography.labelLarge,
                color = AthleticLime,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = onSkip) {
                Text("Lewati", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        LinearProgressIndicator(
            progress = { step / 3f },
            color = AthleticLime,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (step) {
                1 -> {
                    Text(
                        "Profil Fisik",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Dipakai Coach AI untuk menghitung TDEE, protein harian, dan beban latihan.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = sex == "male",
                            onClick = { sex = "male" },
                            colors = chipColors,
                            label = { Text("Pria") }
                        )
                        FilterChip(
                            selected = sex == "female",
                            onClick = { sex = "female" },
                            colors = chipColors,
                            label = { Text("Wanita") }
                        )
                    }
                    OutlinedTextField(
                        value = birthDate,
                        onValueChange = { birthDate = it },
                        label = { Text("Tanggal Lahir (YYYY-MM-DD)") },
                        placeholder = { Text("2004-04-11") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = heightCm,
                            onValueChange = { heightCm = it },
                            label = { Text("Tinggi (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = weightKg,
                            onValueChange = { weightKg = it },
                            label = { Text("Berat (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                2 -> {
                    Text(
                        "Zona HR & Kapasitas",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Jika Max HR dikosongkan, sistem akan mengestimasinya otomatis dari umur.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = maxHr,
                            onValueChange = { maxHr = it },
                            label = { Text("Max HR (bpm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = restingHr,
                            onValueChange = { restingHr = it },
                            label = { Text("Resting HR") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text("Pengalaman", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("beginner" to "Pemula", "intermediate" to "Menengah", "advanced" to "Lanjutan").forEach { (key, label) ->
                            FilterChip(
                                selected = experience == key,
                                onClick = { experience = key },
                                colors = chipColors,
                                label = { Text(label) }
                            )
                        }
                    }
                    Text("Hari latihan per minggu: $weeklyDays hari", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (3..7).forEach { day ->
                            FilterChip(
                                selected = weeklyDays == day,
                                onClick = { weeklyDays = day },
                                colors = chipColors,
                                label = { Text("$day") }
                            )
                        }
                    }
                }
                3 -> {
                    Text(
                        "Preferensi & Catatan",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Opsional — membantu Coach AI menghindari latihan berisiko dan pantangan makan.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = injuryHistory,
                        onValueChange = { injuryHistory = it },
                        label = { Text("Riwayat Cedera") },
                        placeholder = { Text("Misal: nyeri betis kanan tahun lalu") },
                        minLines = 2,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dietaryPrefs,
                        onValueChange = { dietaryPrefs = it },
                        label = { Text("Pantangan / Preferensi Makan") },
                        placeholder = { Text("Misal: tidak ada pantangan") },
                        minLines = 2,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 1) {
                OutlinedButton(
                    onClick = { step -= 1 },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Kembali", color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Button(
                enabled = !isSaving,
                onClick = {
                    if (step < 3) {
                        step += 1
                    } else {
                        onComplete(
                            AthleteProfileUpdateRequest(
                                sex = sex,
                                birthDate = birthDate.trim().ifBlank { null },
                                heightCm = heightCm.toIntOrNull(),
                                weightKg = weightKg.replace(',', '.').toDoubleOrNull(),
                                maxHr = maxHr.toIntOrNull(),
                                restingHrBaseline = restingHr.toIntOrNull(),
                                weeklyDaysAvailable = weeklyDays,
                                experienceLevel = experience,
                                injuryHistory = injuryHistory.trim().ifBlank { null },
                                dietaryPrefs = dietaryPrefs.trim().ifBlank { null }
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AthleticLime,
                    contentColor = MaterialTheme.colorScheme.background
                ),
                modifier = Modifier
                    .weight(if (step > 1) 2f else 1f)
                    .height(50.dp)
            ) {
                Text(
                    text = when {
                        isSaving -> "Menyimpan..."
                        step < 3 -> "Lanjut"
                        else -> "Selesai & Mulai"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}