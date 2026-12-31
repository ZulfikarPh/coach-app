package com.zulfikar.coachapp.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfikar.coachapp.data.gpx.GpxRouteData
import com.zulfikar.coachapp.data.gpx.RaceStrategyShare
import com.zulfikar.coachapp.ui.MainUiState
import com.zulfikar.coachapp.ui.components.CoachCard
import com.zulfikar.coachapp.ui.theme.AthleticBackground
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.AthleticOutline
import com.zulfikar.coachapp.ui.theme.AthleticSurfaceElevated
import com.zulfikar.coachapp.ui.theme.AthleticTextPrimary
import com.zulfikar.coachapp.ui.theme.AthleticTextSecondary
import com.zulfikar.coachapp.ui.theme.CoachGreenContainer
import com.zulfikar.coachapp.ui.theme.CoachOnGreenContainer
import java.util.Locale

@Composable
fun GuideHubScreen(
    uiState: MainUiState,
    activeRoute: GpxRouteData?,
    onPickGpxFile: (Uri) -> Unit,
    onOpenViewer: (GpxRouteData) -> Unit,
    onStartLiveGuide: (GpxRouteData) -> Unit,
    onOpenGoals: () -> Unit,
    onAskCoach: () -> Unit,
    onClearRoute: () -> Unit = {},
    goalRoute: GpxRouteData? = null,
    onPickGoalGpxFile: (Uri) -> Unit = onPickGpxFile
) {
    val goalGpxPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) onPickGoalGpxFile(uri)
    }

    val gpxPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) onPickGpxFile(uri)
    }

    val context = LocalContext.current
    val primaryGoal = uiState.goals.firstOrNull { it.isPrimary } ?: uiState.goals.firstOrNull()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.Explore,
                        contentDescription = null,
                        tint = AthleticLime,
                        modifier = Modifier.size(28.dp)
                    )
                    Column {
                        Text(
                            text = "Trail Guide",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Peta GPS real-time, pemandu suara, & pengingat nutrisi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Kartu 1: Rute GPX Aktif / Terakhir Dibuka
            item {
                if (activeRoute != null) {
                    CoachCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "GPX BEBAS / NON-GOAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = onClearRoute,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Hapus rute tersimpan",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = activeRoute.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%.1f km · +%d m EG · max %d mdpl · grad %.1f%%",
                                    activeRoute.totalDistanceKm,
                                    activeRoute.elevationGainM,
                                    activeRoute.maxElevationM,
                                    activeRoute.maxGradientPct
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = AthleticLime
                            )
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenViewer(activeRoute) },
                                    modifier = Modifier.weight(1f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                                ) {
                                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Peta & Elevasi", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = { gpxPicker.launch(arrayOf("*/*")) },
                                    modifier = Modifier.weight(1f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                                ) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Ganti GPX", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                } else {
                    CoachCard {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Bedah Rute GPX (Non-Goal)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pilih file .gpx dari penyimpanan HP atau buka langsung dari WhatsApp/File Manager untuk menampilkan peta navigasi, elevasi, peringatan off-route, dan suara Bahasa Indonesia.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { gpxPicker.launch(arrayOf("*/*")) },
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Pilih & Bedah File .GPX", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Kartu 2: Integrasi Goal Aktif & Coach AI
            item {
                CoachCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Flag, contentDescription = null, tint = AthleticLime, modifier = Modifier.size(18.dp))
                            Text(
                                text = primaryGoal?.title ?: "Belum Ada Goal Aktif",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (primaryGoal != null) {
                            val dist = primaryGoal.targetDistanceKm?.let { String.format(Locale.US, "%.1f km", it) } ?: "-"
                            val eg = primaryGoal.targetElevationM?.let { "+$it m" } ?: "-"
                            val date = primaryGoal.eventDate ?: "Target tanggal belum diatur"
                            Text(
                                text = "$dist · $eg · $date",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            primaryGoal.nutritionNotes?.takeIf { it.isNotBlank() }?.let { note ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Pengingat Nutrisi: $note",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                if (goalRoute != null) onStartLiveGuide(goalRoute) else goalGpxPicker.launch(arrayOf("*/*"))
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AthleticLime,
                                contentColor = MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (goalRoute != null) "Mulai Panduan Live (GPS + Suara)" else "Pilih GPX & Mulai Panduan",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenGoals,
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                            ) {
                                Text("Kelola Goal", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = onAskCoach,
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, AthleticLime.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AthleticLime)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Strategi Coach", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (primaryGoal != null || activeRoute != null) {
                            OutlinedButton(
                                onClick = {
                                    val text = RaceStrategyShare.buildStrategyText(primaryGoal, activeRoute)
                                    val title = primaryGoal?.title ?: activeRoute?.name ?: "Strategi Race"
                                    RaceStrategyShare.shareText(context, title, text)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = AthleticLime, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Bagikan Strategi Race (WA / Crew)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

