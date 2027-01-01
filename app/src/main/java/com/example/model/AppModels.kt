package com.example.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppLanguage {
    AR,
    EN
}

@Serializable
enum class SpeedPreset(val minSec: Int, val maxSec: Int, val stepMultiplier: Float) {
    CALM(minSec = 4, maxSec = 5, stepMultiplier = 1.0f),
    FASTER(minSec = 2, maxSec = 3, stepMultiplier = 0.7f),
    VERY_SLOW(minSec = 8, maxSec = 12, stepMultiplier = 1.5f),
    CUSTOM(minSec = 4, maxSec = 5, stepMultiplier = 1.0f)
}

@Serializable
enum class EngineStatus {
    READY,
    RUNNING,
    BREAK_WAIT,
    STOPPED,
    COMPLETED
}

@Serializable
enum class TaskExecutionState {
    PENDING,
    RUNNING,
    SUCCESS,
    FAILED
}

@Serializable
enum class LogLevel {
    INFO,
    SUCCESS,
    ERROR
}

@Serializable
enum class SurfCategory {
    ALL,
    PR_SOCIAL,
    INSTAGRAM,
    NEWS,
    SAVED
}

@Serializable
data class InstagramFollowTask(
    val id: String,
    val index: Int,
    val targetHandle: String,
    val rewardUsd: Double,
    val state: TaskExecutionState = TaskExecutionState.PENDING,
    val stepNote: String = "",
    val executedAt: String = ""
)

@Serializable
data class LogEntry(
    val id: String,
    val level: LogLevel,
    val title: String,
    val detail: String,
    val timestamp: String,
    val isTaskLog: Boolean = false
)

@Serializable
data class SurfSite(
    val id: String,
    val title: String,
    val url: String,
    val category: SurfCategory,
    val description: String,
    val isCustom: Boolean = false
)

@Serializable
data class SimulatorSettings(
    val speedPreset: SpeedPreset = SpeedPreset.CALM,
    val minDelaySec: Int = 4,
    val maxDelaySec: Int = 5,
    val stepDelayMultiplier: Float = 1.0f,
    val maxTasksPerSession: Int = 50,
    val autoBreakEnabled: Boolean = true,
    val breakSafetyMarginSec: Int = 30,
    val microBreakEnabled: Boolean = false,
    val darkMode: Boolean = true,
    val language: AppLanguage = AppLanguage.AR,
    val notificationsEnabled: Boolean = true,
    val notifyStartStop: Boolean = true,
    val notifyErrorsEnd: Boolean = true,
    val syncIntervalMinutes: Int = 15
)

@Serializable
enum class SurfVideoPlatform {
    YOUTUBE,
    TIKTOK
}

@Serializable
enum class SurfWatchStatus {
    IDLE,
    WATCHING,
    PAUSED,
    COMPLETED
}

@Serializable
data class SurfVideoTask(
    val id: String,
    val index: Int,
    val platform: SurfVideoPlatform,
    val titleAr: String,
    val titleEn: String,
    val channelName: String,
    val durationSec: Int,
    val state: TaskExecutionState = TaskExecutionState.PENDING
)

@Serializable
data class AppSnapshot(
    val settings: SimulatorSettings = SimulatorSettings(),
    val connectedAccount: String = "",
    val earningsUsd: Double = 0.0,
    val lastSyncLabel: String = "2027/01/01 - 07:14 م",
    val totalExecuted: Int = 0,
    val totalSuccess: Int = 0,
    val totalFailed: Int = 0,
    val dailySuccess: Int = 0,
    val dailyTotal: Int = 0,
    val tasks: List<InstagramFollowTask> = emptyList(),
    val logs: List<LogEntry> = emptyList(),
    val surfSites: List<SurfSite> = emptyList(),
    val bookmarkedSiteIds: Set<String> = emptySet(),
    val surfVideos: List<SurfVideoTask> = emptyList(),
    val surfWatchedTotal: Int = 0
)
