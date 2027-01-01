package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.EngineStatus
import com.example.model.LogEntry
import com.example.model.LogLevel
import com.example.ui.components.CyanSectionTitle
import com.example.ui.components.SectionCard
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.CoralRed
import com.example.ui.theme.CoralRedBorder
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldGreen
import com.example.viewmodel.MainUiState

private enum class LogFilter {
    ALL,
    SUCCESS,
    ERRORS,
    TASKS
}

@Composable
fun LogsScreen(
    uiState: MainUiState,
    strings: AppStrings,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(LogFilter.ALL) }
    val snap = uiState.snapshot

    val taskLogsCount = remember(snap.logs) { snap.logs.count { it.isTaskLog } }
    val filteredLogs = remember(snap.logs, filter) {
        when (filter) {
            LogFilter.ALL -> snap.logs
            LogFilter.SUCCESS -> snap.logs.filter { it.level == LogLevel.SUCCESS }
            LogFilter.ERRORS -> snap.logs.filter { it.level == LogLevel.ERROR }
            LogFilter.TASKS -> snap.logs.filter { it.isTaskLog }
        }
    }

    val statusText = when (uiState.engineStatus) {
        EngineStatus.RUNNING -> strings.badgeRunning
        EngineStatus.BREAK_WAIT -> strings.statusBreak
        EngineStatus.STOPPED -> strings.badgePaused
        EngineStatus.COMPLETED -> strings.statusCompleted
        EngineStatus.READY -> strings.badgeReady
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.logsTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onClearLogs,
                        modifier = Modifier.testTag("logs_clear_button")
                    ) {
                        Text(
                            text = strings.clearLog,
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricViolet
                        )
                    }
                }
            }

            // Current Task Summary Card (matches Screenshot 5)
            item {
                SectionCard {
                    CyanSectionTitle(text = strings.currentTaskTitle)
                    Text(
                        text = uiState.currentTaskHandle?.let { "$it · ${uiState.currentStepLabel}" }
                            ?: strings.noActiveTask,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${strings.statusPrefix} $statusText",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${strings.statsSummaryPrefix} ${strings.statTotalExecuted} ${snap.totalExecuted} | ${strings.statSuccess} ${snap.totalSuccess} | ${strings.statFailed} ${snap.totalFailed}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricViolet
                    )
                }
            }

            // Filter Chips (matches Screenshot 5: الكل | الناجحة | الأخطاء | سجل المهام)
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val itemsList = listOf(
                        LogFilter.ALL to "${strings.filterAll} (${snap.logs.size})",
                        LogFilter.SUCCESS to strings.filterSuccess,
                        LogFilter.ERRORS to strings.filterErrors,
                        LogFilter.TASKS to "${strings.filterTasksLog} ($taskLogsCount)"
                    )
                    items(itemsList) { (type, label) ->
                        FilterChip(
                            selected = filter == type,
                            onClick = { filter = type },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                selectedLabelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                item {
                    SectionCard {
                        Text(
                            text = strings.emptyLogs,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredLogs, key = { it.id }) { entry ->
                    LogEntryCard(entry = entry)
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun LogEntryCard(entry: LogEntry) {
    val (accent, border, tag) = when (entry.level) {
        LogLevel.ERROR -> Triple(CoralRed, CoralRedBorder, "ERROR")
        LogLevel.SUCCESS -> Triple(EmeraldGreen, EmeraldGreen.copy(alpha = 0.65f), "SUCCESS")
        LogLevel.INFO -> Triple(AquaCyan, AquaCyan.copy(alpha = 0.65f), "INFO")
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
            }
            Text(
                text = entry.detail,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = entry.timestamp,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
            )
        }
    }
}
