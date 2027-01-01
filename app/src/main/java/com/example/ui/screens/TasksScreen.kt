package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SeedData
import com.example.model.EngineStatus
import com.example.model.InstagramFollowTask
import com.example.model.TaskExecutionState
import com.example.ui.components.EmbeddedSafeWebView
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldGreen
import com.example.viewmodel.MainUiState

private enum class TasksViewMode {
    PR_SOCIAL_WEB,
    INSTAGRAM_QUEUE
}

@Composable
fun TasksScreen(
    uiState: MainUiState,
    strings: AppStrings,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRefillQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf(TasksViewMode.PR_SOCIAL_WEB) }
    val snap = uiState.snapshot
    val isRunning = uiState.engineStatus == EngineStatus.RUNNING || uiState.engineStatus == EngineStatus.BREAK_WAIT
    val doneCount = remember(snap.tasks) {
        snap.tasks.count { it.state == TaskExecutionState.SUCCESS || it.state == TaskExecutionState.FAILED }
    }
    val statusText = when (uiState.engineStatus) {
        EngineStatus.RUNNING -> strings.badgeRunning
        EngineStatus.BREAK_WAIT -> strings.statusBreak
        EngineStatus.STOPPED -> strings.badgePaused
        EngineStatus.COMPLETED -> strings.statusCompleted
        EngineStatus.READY -> strings.badgeReady
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Exact Screenshot 2 Top Control Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.statusPrefix} $statusText",
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricViolet,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${snap.settings.maxTasksPerSession} / $doneCount",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = AquaCyan
                    )
                }

                Text(
                    text = if (uiState.currentStepLabel.isNotBlank()) uiState.currentStepLabel else strings.tasksBannerHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                AnimatedVisibility(visible = isRunning) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = ElectricViolet
                    )
                }

                // 4 compact pill buttons matching Screenshot 2: بدء | إيقاف | المهام | إنستجرام
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onStart,
                        enabled = !isRunning,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricViolet,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tasks_start_button")
                    ) {
                        Text(strings.btnStart, maxLines = 1, style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = onStop,
                        border = BorderStroke(1.2.dp, CoralRed),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralRed),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tasks_stop_button")
                    ) {
                        Text(strings.btnStop, maxLines = 1, style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = { mode = TasksViewMode.PR_SOCIAL_WEB },
                        border = BorderStroke(
                            1.2.dp,
                            if (mode == TasksViewMode.PR_SOCIAL_WEB) ElectricViolet else MaterialTheme.colorScheme.outline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (mode == TasksViewMode.PR_SOCIAL_WEB) ElectricViolet else MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tasks_pr_web_button")
                    ) {
                        Text(strings.btnTasks, maxLines = 1, style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = { mode = TasksViewMode.INSTAGRAM_QUEUE },
                        border = BorderStroke(
                            1.2.dp,
                            if (mode == TasksViewMode.INSTAGRAM_QUEUE) AquaCyan else MaterialTheme.colorScheme.outline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (mode == TasksViewMode.INSTAGRAM_QUEUE) AquaCyan else MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tasks_instagram_button")
                    ) {
                        Text(strings.btnInstagram, maxLines = 1, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Main Area: either real PR.Social WebView or auto-executing Instagram Follow Queue
        when (mode) {
            TasksViewMode.PR_SOCIAL_WEB -> {
                EmbeddedSafeWebView(
                    url = SeedData.PR_SOCIAL_URL,
                    headerTitle = "PR.Social",
                    showToolbar = true,
                    showUrlText = false,
                    modifier = Modifier.weight(1f)
                )
            }

            TasksViewMode.INSTAGRAM_QUEUE -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, AquaCyan.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.igOnlyNotice,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onRefillQueue) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Refill tasks",
                                        tint = AquaCyan
                                    )
                                }
                            }
                        }
                    }

                    items(snap.tasks, key = { it.id }) { task ->
                        InstagramTaskRow(task = task, strings = strings)
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
private fun InstagramTaskRow(
    task: InstagramFollowTask,
    strings: AppStrings
) {
    val (color, icon, label) = when (task.state) {
        TaskExecutionState.PENDING -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, Icons.Filled.HourglassTop, strings.pendingLabel)
        TaskExecutionState.RUNNING -> Triple(ElectricViolet, Icons.Filled.Sync, strings.runningLabel)
        TaskExecutionState.SUCCESS -> Triple(EmeraldGreen, Icons.Filled.CheckCircle, strings.successLabel)
        TaskExecutionState.FAILED -> Triple(CoralRed, Icons.Filled.ErrorOutline, strings.failedLabel)
    }

    val borderColor = when (task.state) {
        TaskExecutionState.RUNNING -> ElectricViolet
        TaskExecutionState.SUCCESS -> EmeraldGreen.copy(alpha = 0.45f)
        TaskExecutionState.FAILED -> CoralRed.copy(alpha = 0.55f)
        TaskExecutionState.PENDING -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = color,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "#${task.index} · ${task.targetHandle}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = task.stepNote.ifBlank { "Instagram Follow · +$${String.format("%.2f", task.rewardUsd)}" },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = color.copy(alpha = 0.14f)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = color,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
