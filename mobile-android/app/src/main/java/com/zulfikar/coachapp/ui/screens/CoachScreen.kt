package com.zulfikar.coachapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfikar.coachapp.data.remote.ActionScheduleDto
import com.zulfikar.coachapp.data.remote.CoachMessageDto
import com.zulfikar.coachapp.ui.AiTextSanitizer
import com.zulfikar.coachapp.ui.components.BrandWordmark
import com.zulfikar.coachapp.ui.theme.LocalCoachDarkTheme
import com.zulfikar.coachapp.ui.MainUiState
import com.zulfikar.coachapp.ui.theme.AthleticBackground
import com.zulfikar.coachapp.ui.theme.AthleticLime
import com.zulfikar.coachapp.ui.theme.AthleticOutline
import com.zulfikar.coachapp.ui.theme.AthleticSurface
import com.zulfikar.coachapp.ui.theme.AthleticSurfaceElevated
import com.zulfikar.coachapp.ui.theme.AthleticTextPrimary
import com.zulfikar.coachapp.ui.theme.AthleticTextSecondary
import com.zulfikar.coachapp.ui.theme.CoachGreenContainer
import com.zulfikar.coachapp.ui.theme.CoachOnGreenContainer
import java.util.Locale

@Composable
fun CoachScreen(
    uiState: MainUiState,
    initialMode: String? = null,
    onInitialModeConsumed: () -> Unit = {},
    onSendMessage: (message: String, mode: String) -> Unit,
    onApplyActionSchedule: (ActionScheduleDto) -> Unit = {},
    onResetChat: () -> Unit
) {
    var input by rememberSaveable { mutableStateOf("") }
    var activeMode by rememberSaveable { mutableStateOf("chat") }
    val listState = rememberLazyListState()

    LaunchedEffect(initialMode) {
        if (!initialMode.isNullOrBlank()) {
            activeMode = initialMode
            if (initialMode == "debrief" && input.isBlank()) {
                input = "Debrief sesi hari ini: "
            }
            onInitialModeConsumed()
        }
    }

    LaunchedEffect(uiState.coachMessages.size) {
        if (uiState.coachMessages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.coachMessages.size - 1)
        }
    }

    val readinessScore = uiState.dashboard?.readiness?.score?.toString() ?: "-"
    val acwrRatio = uiState.dashboard?.analytics?.acwr?.ratio?.let { String.format(Locale.US, "%.2f", it) } ?: "-"
    val sleep = uiState.dashboard?.latestCheckin?.sleepHours?.let { "${it}j" } ?: "-"
    val goal = uiState.dashboard?.activeGoal?.title ?: "-"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = AthleticLime,
                        modifier = Modifier.size(22.dp)
                    )
                    BrandWordmark(isDarkTheme = LocalCoachDarkTheme.current, height = 22.dp)
                }
                IconButton(
                    onClick = onResetChat,
                    enabled = uiState.coachMessages.isNotEmpty()
                ) {
                    Icon(
                        Icons.Default.DeleteSweep,
                        contentDescription = "Reset Chat",
                        tint = if (uiState.coachMessages.isNotEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            // Thin context strip
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Readiness $readinessScore · ACWR $acwrRatio · Tidur 7h: $sleep · Goal: $goal",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (uiState.coachMessages.isEmpty() && !uiState.isSendingChat) {
                    item(key = "coach_empty") {
                        Text(
                            text = "Mulai dengan memilih Quick Action di bawah atau ketik laporan latihan / keluhan Anda.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                }

                items(uiState.coachMessages, key = { "msg_${it.id}" }) { msg ->
                    ChatBubble(
                        message = msg,
                        actionSchedule = uiState.latestActionSchedule[msg.id],
                        onApplyActionSchedule = onApplyActionSchedule
                    )
                }

                if (uiState.isSendingChat) {
                    item(key = "coach_typing") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = AthleticLime,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "Coach sedang menganalisis...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!uiState.chatError.isNullOrBlank()) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    ErrorBanner(uiState.chatError)
                }
            }

            // Quick Action Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val chipColors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface
                )
                val chipBorder = AssistChipDefaults.assistChipBorder(
                    enabled = true,
                    borderColor = MaterialTheme.colorScheme.outline
                )
                AssistChip(
                    onClick = { activeMode = "debrief"; input = "Debrief sesi hari ini: " },
                    colors = chipColors,
                    border = chipBorder,
                    shape = RoundedCornerShape(999.dp),
                    label = { Text("Debrief Sesi", style = MaterialTheme.typography.labelSmall) }
                )
                AssistChip(
                    onClick = {
                        activeMode = "weekly_review"
                        onSendMessage("Lakukan review mingguan berdasarkan data saya.", "weekly_review")
                    },
                    colors = chipColors,
                    border = chipBorder,
                    shape = RoundedCornerShape(999.dp),
                    label = { Text("Review Mingguan", style = MaterialTheme.typography.labelSmall) }
                )
                AssistChip(
                    onClick = { activeMode = "pain_check"; input = "Lapor nyeri/lelah: " },
                    colors = chipColors,
                    border = chipBorder,
                    shape = RoundedCornerShape(999.dp),
                    label = { Text("Lapor Nyeri/Lelah", style = MaterialTheme.typography.labelSmall) }
                )
                AssistChip(
                    onClick = { activeMode = "plan_adjust"; input = "Tolong sesuaikan jadwal karena " },
                    colors = chipColors,
                    border = chipBorder,
                    shape = RoundedCornerShape(999.dp),
                    label = { Text("Atur Jadwal", style = MaterialTheme.typography.labelSmall) }
                )
            }

            // Input Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, bottom = 12.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Tulis pesan ke Coach...", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    maxLines = 3,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = AthleticLime,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = AthleticLime
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    enabled = input.isNotBlank() && !uiState.isSendingChat,
                    onClick = {
                        onSendMessage(input, activeMode)
                        input = ""
                        activeMode = "chat"
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (input.isNotBlank() && !uiState.isSendingChat) AthleticLime else MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Kirim",
                        tint = if (input.isNotBlank() && !uiState.isSendingChat) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: CoachMessageDto,
    actionSchedule: ActionScheduleDto? = null,
    onApplyActionSchedule: (ActionScheduleDto) -> Unit = {}
) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier
                    .padding(end = 8.dp, top = 2.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = AthleticLime,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(
                topStart = if (isUser) 16.dp else 4.dp,
                topEnd = if (isUser) 4.dp else 16.dp,
                bottomStart = 16.dp,
                bottomEnd = 16.dp
            ),
            color = if (isUser) AthleticLime else MaterialTheme.colorScheme.surface,
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isUser) message.content else AiTextSanitizer.sanitize(message.content),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface
                )
                if (!message.logLine.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = message.logLine,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                if (!isUser && actionSchedule != null && !actionSchedule.title.isNullOrBlank() && !actionSchedule.date.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Usulan Jadwal · ${actionSchedule.date}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AthleticLime
                            )
                            Text(
                                text = AiTextSanitizer.sanitize(actionSchedule.title),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!actionSchedule.rationale.isNullOrBlank()) {
                                Text(
                                    text = AiTextSanitizer.sanitize(actionSchedule.rationale),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { onApplyActionSchedule(actionSchedule) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AthleticLime,
                                    contentColor = MaterialTheme.colorScheme.background
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    "Terapkan ke Plan",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
        if (isUser) Spacer(modifier = Modifier.width(4.dp))
    }
}