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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zulfikar.coachapp.data.remote.ActionScheduleDto
import com.zulfikar.coachapp.data.remote.CoachMessageDto
import com.zulfikar.coachapp.ui.MainUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("lasthopes.coach", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = onResetChat, enabled = uiState.coachMessages.isNotEmpty()) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Reset Chat")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Thin context strip
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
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
                modifier = Modifier.weight(1f).fillMaxWidth(),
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Text("Coach sedang menganalisis...", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                AssistChip(onClick = { activeMode = "debrief"; input = "Debrief sesi hari ini: " }, label = { Text("Debrief Sesi") })
                AssistChip(onClick = { activeMode = "weekly_review"; onSendMessage("Lakukan review mingguan berdasarkan data saya.", "weekly_review") }, label = { Text("Review Mingguan") })
                AssistChip(onClick = { activeMode = "pain_check"; input = "Lapor nyeri/lelah: " }, label = { Text("Lapor Nyeri/Lelah") })
                AssistChip(onClick = { activeMode = "plan_adjust"; input = "Tolong sesuaikan jadwal karena " }, label = { Text("Atur Jadwal") })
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
                    placeholder = { Text("Tulis pesan ke Coach...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(24.dp),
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
                        .background(MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim", tint = Color.White)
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
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            }
        }
        Surface(
            shape = RoundedCornerShape(
                topStart = if (isUser) 16.dp else 4.dp,
                topEnd = if (isUser) 4.dp else 16.dp,
                bottomStart = 16.dp,
                bottomEnd = 16.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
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
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                if (!isUser && actionSchedule != null && !actionSchedule.title.isNullOrBlank() && !actionSchedule.date.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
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
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = actionSchedule.title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (!actionSchedule.rationale.isNullOrBlank()) {
                                Text(
                                    text = actionSchedule.rationale,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { onApplyActionSchedule(actionSchedule) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Terapkan ke Plan", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
        if (isUser) Spacer(modifier = Modifier.width(4.dp))
    }
}
