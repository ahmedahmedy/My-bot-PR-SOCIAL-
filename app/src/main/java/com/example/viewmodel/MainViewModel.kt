package com.example.viewmodel

import android.webkit.CookieManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.SeedData
import com.example.data.WorkspaceRepository
import com.example.model.AppLanguage
import com.example.model.AppSnapshot
import com.example.model.EngineStatus
import com.example.model.InstagramFollowTask
import com.example.model.LogEntry
import com.example.model.LogLevel
import com.example.model.SimulatorSettings
import com.example.model.SpeedPreset
import com.example.model.SurfCategory
import com.example.model.SurfSite
import com.example.model.SurfVideoPlatform
import com.example.model.SurfWatchStatus
import com.example.model.TaskExecutionState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.URI
import java.util.UUID
import kotlin.random.Random

data class MainUiState(
    val isLoading: Boolean = true,
    val snapshot: AppSnapshot = SeedData.initialSnapshot(),
    val engineStatus: EngineStatus = EngineStatus.READY,
    val currentTaskHandle: String? = null,
    val currentStepLabel: String = "",
    val countdownSec: Int = 0,
    val sessionExecuted: Int = 0,
    val surfWatchStatus: SurfWatchStatus = SurfWatchStatus.IDLE,
    val activeWatchPlatform: SurfVideoPlatform = SurfVideoPlatform.YOUTUBE,
    val currentVideoId: String? = null,
    val currentVideoTitle: String? = null,
    val currentVideoChannel: String? = null,
    val currentVideoElapsedSec: Int = 0,
    val currentVideoDurationSec: Int = 0
)

class MainViewModel(
    private val repository: WorkspaceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var simulatorJob: Job? = null
    private var watchJob: Job? = null

    init {
        viewModelScope.launch {
            repository.snapshotFlow.collect { loaded ->
                val ensuredTasks = if (loaded.tasks.isEmpty()) {
                    SeedData.generateInstagramTasks(loaded.settings.maxTasksPerSession)
                } else {
                    loaded.tasks
                }
                val ensuredVideos = if (loaded.surfVideos.isEmpty()) {
                    SeedData.defaultSurfVideos()
                } else {
                    loaded.surfVideos
                }
                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        snapshot = loaded.copy(tasks = ensuredTasks, surfVideos = ensuredVideos)
                    )
                }
            }
        }
    }

    private fun persist(snapshot: AppSnapshot) {
        viewModelScope.launch {
            repository.saveSnapshot(snapshot)
        }
    }

    private fun updateSnapshot(
        toast: String? = null,
        transform: (AppSnapshot) -> AppSnapshot
    ) {
        val next = transform(_uiState.value.snapshot)
        _uiState.update { it.copy(snapshot = next) }
        persist(next)
        if (toast != null) {
            _events.tryEmit(toast)
        }
    }

    private fun appendLog(
        snap: AppSnapshot,
        level: LogLevel,
        title: String,
        detail: String,
        isTaskLog: Boolean = false
    ): AppSnapshot {
        val entry = LogEntry(
            id = UUID.randomUUID().toString(),
            level = level,
            title = title,
            detail = detail,
            timestamp = SeedData.currentTimestamp(),
            isTaskLog = isTaskLog
        )
        return snap.copy(logs = (listOf(entry) + snap.logs).take(120))
    }

    fun startSimulator() {
        if (simulatorJob?.isActive == true) return

        val isArabic = _uiState.value.snapshot.settings.language == AppLanguage.AR
        val currentSnap = _uiState.value.snapshot
        val hasPending = currentSnap.tasks.any { it.state == TaskExecutionState.PENDING }
        val baseTasks = if (hasPending) {
            currentSnap.tasks
        } else {
            SeedData.generateInstagramTasks(currentSnap.settings.maxTasksPerSession)
        }

        val settings = currentSnap.settings
        updateSnapshot(
            toast = if (isArabic) "بدأ محاكي مهام إنستغرام التلقائي" else "Instagram follow simulator started"
        ) { snap ->
            appendLog(
                snap.copy(tasks = baseTasks),
                level = LogLevel.INFO,
                title = if (isArabic) "بدء محرك الأتمتة" else "Automation engine started",
                detail = if (isArabic) {
                    "الحد: ${settings.maxTasksPerSession} مهمة | الفاصل بين المهام: ${settings.minDelaySec}-${settings.maxDelaySec}ث."
                } else {
                    "Limit: ${settings.maxTasksPerSession} tasks | Delay: ${settings.minDelaySec}-${settings.maxDelaySec}s."
                }
            )
        }

        _uiState.update {
            it.copy(
                engineStatus = EngineStatus.RUNNING,
                sessionExecuted = 0,
                currentStepLabel = if (isArabic) "جاري تحضير المهمة..." else "Preparing task..."
            )
        }

        simulatorJob = viewModelScope.launch {
            var completedInThisRun = 0
            while (isActive) {
                val stateNow = _uiState.value
                val snapNow = stateNow.snapshot
                val cfg = snapNow.settings
                val arabic = cfg.language == AppLanguage.AR

                if (completedInThisRun >= cfg.maxTasksPerSession) {
                    finishSession(completed = true)
                    break
                }

                val nextTask = snapNow.tasks.firstOrNull { it.state == TaskExecutionState.PENDING }
                if (nextTask == null) {
                    finishSession(completed = true)
                    break
                }

                // Mark task RUNNING
                _uiState.update { current ->
                    current.copy(
                        engineStatus = EngineStatus.RUNNING,
                        currentTaskHandle = nextTask.targetHandle,
                        currentStepLabel = if (arabic) {
                            "فتح مهمة اشتراك إنستغرام: ${nextTask.targetHandle}"
                        } else {
                            "Opening Instagram follow task: ${nextTask.targetHandle}"
                        },
                        snapshot = current.snapshot.copy(
                            tasks = current.snapshot.tasks.map { t ->
                                if (t.id == nextTask.id) {
                                    t.copy(
                                        state = TaskExecutionState.RUNNING,
                                        stepNote = if (arabic) "جاري المتابعة..." else "Following..."
                                    )
                                } else t
                            }
                        )
                    )
                }

                val stepBaseMs = (750L * cfg.stepDelayMultiplier.coerceIn(0.4f, 2.5f)).toLong()
                delay(stepBaseMs)

                _uiState.update {
                    it.copy(
                        currentStepLabel = if (arabic) {
                            "تنفيذ اشتراك تلقائي (محاكاة) لـ ${nextTask.targetHandle}"
                        } else {
                            "Simulating follow for ${nextTask.targetHandle}"
                        }
                    )
                }
                delay(stepBaseMs)

                _uiState.update {
                    it.copy(
                        currentStepLabel = if (arabic) {
                            "التحقق وتسجيل النتيجة..."
                        } else {
                            "Verifying & logging result..."
                        }
                    )
                }
                delay((stepBaseMs * 0.6f).toLong().coerceAtLeast(300L))

                val succeeded = Random.nextFloat() < 0.94f
                val doneTime = SeedData.currentTimestamp()
                completedInThisRun++

                updateSnapshot { snap ->
                    val updatedTasks = snap.tasks.map { t ->
                        if (t.id == nextTask.id) {
                            t.copy(
                                state = if (succeeded) TaskExecutionState.SUCCESS else TaskExecutionState.FAILED,
                                stepNote = if (succeeded) {
                                    if (arabic) "تم الاشتراك (محاكاة)" else "Followed (simulated)"
                                } else {
                                    if (arabic) "تعذّر التحقق المؤقت" else "Simulated check timeout"
                                },
                                executedAt = doneTime
                            )
                        } else t
                    }
                    val updatedSnap = snap.copy(
                        tasks = updatedTasks,
                        totalExecuted = snap.totalExecuted + 1,
                        totalSuccess = snap.totalSuccess + if (succeeded) 1 else 0,
                        totalFailed = snap.totalFailed + if (succeeded) 0 else 1,
                        dailyTotal = snap.dailyTotal + 1,
                        dailySuccess = snap.dailySuccess + if (succeeded) 1 else 0,
                        earningsUsd = snap.earningsUsd + if (succeeded) nextTask.rewardUsd else 0.0,
                        lastSyncLabel = doneTime
                    )
                    if (succeeded) {
                        appendLog(
                            updatedSnap,
                            level = LogLevel.SUCCESS,
                            title = if (arabic) "نجحت مهمة اشتراك إنستغرام" else "Instagram follow succeeded",
                            detail = if (arabic) {
                                "الحساب: ${nextTask.targetHandle} | +$${String.format("%.2f", nextTask.rewardUsd)} (محاكاة تلقائية)"
                            } else {
                                "Target: ${nextTask.targetHandle} | +$${String.format("%.2f", nextTask.rewardUsd)} (simulated)"
                            },
                            isTaskLog = true
                        )
                    } else {
                        appendLog(
                            updatedSnap,
                            level = LogLevel.ERROR,
                            title = if (arabic) "تخطّي مهمة إنستغرام" else "Instagram follow skipped",
                            detail = if (arabic) {
                                "الحساب: ${nextTask.targetHandle} | محاكاة خطأ مؤقت والمتابعة تلقائياً."
                            } else {
                                "Target: ${nextTask.targetHandle} | Simulated temporary error, continuing automatically."
                            },
                            isTaskLog = true
                        )
                    }
                }

                _uiState.update { it.copy(sessionExecuted = completedInThisRun) }

                // Check if micro-break is enabled every 10 tasks
                val hasMorePending = _uiState.value.snapshot.tasks.any { it.state == TaskExecutionState.PENDING }
                if (!hasMorePending || completedInThisRun >= cfg.maxTasksPerSession) {
                    finishSession(completed = true)
                    break
                }

                val isMicroBreak = cfg.microBreakEnabled && completedInThisRun % 10 == 0
                val waitSeconds = if (isMicroBreak) {
                    val margin = cfg.breakSafetyMarginSec.coerceIn(5, 15)
                    _uiState.update {
                        it.copy(
                            engineStatus = EngineStatus.BREAK_WAIT,
                            currentStepLabel = if (arabic) {
                                "استراحة ذكية وقائية (Micro-Break)..."
                            } else {
                                "Preventive Micro-Break..."
                            }
                        )
                    }
                    updateSnapshot { snap ->
                        appendLog(
                            snap,
                            level = LogLevel.INFO,
                            title = if (arabic) "استراحة ذكية وقائية" else "Preventive Micro-Break",
                            detail = if (arabic) {
                                "انتظار آمن لمدة $margin ثانية قبل استئناف المهام."
                            } else {
                                "Safe pause for ${margin}s before resuming."
                            }
                        )
                    }
                    margin
                } else {
                    val low = cfg.minDelaySec.coerceAtLeast(1)
                    val high = cfg.maxDelaySec.coerceAtLeast(low)
                    Random.nextInt(low, high + 1)
                }

                for (sec in waitSeconds downTo 1) {
                    _uiState.update {
                        it.copy(
                            countdownSec = sec,
                            currentStepLabel = if (arabic) {
                                if (isMicroBreak) "استراحة وقائية: $sec ث" else "انتظار بشري قبل المهمة التالية: $sec ث"
                            } else {
                                if (isMicroBreak) "Micro-Break: ${sec}s" else "Human delay before next task: ${sec}s"
                            }
                        )
                    }
                    delay(1000L)
                }
                _uiState.update { it.copy(countdownSec = 0) }
            }
        }
    }

    private fun finishSession(completed: Boolean) {
        val arabic = _uiState.value.snapshot.settings.language == AppLanguage.AR
        _uiState.update {
            it.copy(
                engineStatus = if (completed) EngineStatus.COMPLETED else EngineStatus.STOPPED,
                currentTaskHandle = null,
                countdownSec = 0,
                currentStepLabel = if (completed) {
                    if (arabic) "اكتملت الجلسة بنجاح" else "Session completed"
                } else {
                    if (arabic) "تم الإيقاف" else "Stopped"
                }
            )
        }
        updateSnapshot(
            toast = if (completed) {
                if (arabic) "اكتملت جميع مهام الجلسة!" else "All session tasks completed!"
            } else null
        ) { snap ->
            appendLog(
                snap,
                level = LogLevel.INFO,
                title = if (completed) {
                    if (arabic) "انتهت جلسة المحاكاة" else "Simulation session finished"
                } else {
                    if (arabic) "تم إيقاف محرك الأتمتة" else "Automation engine stopped"
                },
                detail = if (arabic) {
                    "إجمالي المنفّذ: ${snap.totalExecuted} | ناجح: ${snap.totalSuccess} | فاشل: ${snap.totalFailed}"
                } else {
                    "Executed: ${snap.totalExecuted} | Success: ${snap.totalSuccess} | Failed: ${snap.totalFailed}"
                }
            )
        }
        simulatorJob = null
    }

    fun stopSimulator() {
        val wasActive = simulatorJob?.isActive == true
        simulatorJob?.cancel()
        simulatorJob = null
        val arabic = _uiState.value.snapshot.settings.language == AppLanguage.AR
        _uiState.update {
            it.copy(
                engineStatus = EngineStatus.STOPPED,
                currentTaskHandle = null,
                countdownSec = 0,
                currentStepLabel = "",
                snapshot = it.snapshot.copy(
                    tasks = it.snapshot.tasks.map { task ->
                        if (task.state == TaskExecutionState.RUNNING) {
                            task.copy(state = TaskExecutionState.PENDING, stepNote = "")
                        } else task
                    }
                )
            )
        }
        if (wasActive) {
            updateSnapshot(
                toast = if (arabic) "تم إيقاف المحاكي" else "Simulator stopped"
            ) { snap ->
                appendLog(
                    snap,
                    level = LogLevel.INFO,
                    title = if (arabic) "إيقاف نهائي للمحاكي" else "Simulator stopped",
                    detail = if (arabic) "تم إيقاف التنفيذ التلقائي بناءً على طلبك." else "Auto-execution stopped by user."
                )
            }
        }
    }

    fun refillInstagramTasks() {
        stopSimulator()
        val count = _uiState.value.snapshot.settings.maxTasksPerSession
        val arabic = _uiState.value.snapshot.settings.language == AppLanguage.AR
        updateSnapshot(
            toast = if (arabic) "تم تحديث قائمة مهام إنستغرام ($count مهمة)" else "Refreshed Instagram task queue ($count tasks)"
        ) { snap ->
            appendLog(
                snap.copy(
                    tasks = SeedData.generateInstagramTasks(count),
                    lastSyncLabel = SeedData.currentTimestamp()
                ),
                level = LogLevel.INFO,
                title = if (arabic) "مزامنة قائمة المهام" else "Task queue synced",
                detail = if (arabic) "تم تجهيز $count مهمة اشتراك إنستغرام جديدة." else "Prepared $count new Instagram follow tasks."
            )
        }
        _uiState.update { it.copy(engineStatus = EngineStatus.READY) }
    }

    fun syncNow() {
        val arabic = _uiState.value.snapshot.settings.language == AppLanguage.AR
        val now = SeedData.currentTimestamp()
        updateSnapshot(
            toast = if (arabic) "تمت المزامنة الآن" else "Synced just now"
        ) { snap ->
            appendLog(
                snap.copy(lastSyncLabel = now),
                level = LogLevel.INFO,
                title = if (arabic) "تحديث لوحة التحكم" else "Dashboard refreshed",
                detail = if (arabic) "المتبقي: ${snap.tasks.count { it.state == TaskExecutionState.PENDING }} | ناجح اليوم: ${snap.dailySuccess}" else "Remaining: ${snap.tasks.count { it.state == TaskExecutionState.PENDING }} | Today success: ${snap.dailySuccess}"
            )
        }
    }

    fun saveSpeedSettings(
        preset: SpeedPreset,
        minDelaySec: Int,
        maxDelaySec: Int,
        stepMultiplier: Float,
        maxTasks: Int
    ) {
        val arabic = _uiState.value.snapshot.settings.language == AppLanguage.AR
        val safeMin = minDelaySec.coerceIn(1, 30)
        val safeMax = maxDelaySec.coerceIn(safeMin, 45)
        val safeTasks = maxTasks.coerceIn(5, 100)
        val safeMult = stepMultiplier.coerceIn(0.5f, 2.5f)

        updateSnapshot(
            toast = if (arabic) "تم حفظ إعدادات السرعة والتوقيت" else "Speed & timing settings saved"
        ) { snap ->
            val currentPending = snap.tasks.count { it.state == TaskExecutionState.PENDING }
            val nextTasks = if (currentPending == 0 || snap.totalExecuted == 0) {
                SeedData.generateInstagramTasks(safeTasks)
            } else {
                snap.tasks
            }
            snap.copy(
                settings = snap.settings.copy(
                    speedPreset = preset,
                    minDelaySec = safeMin,
                    maxDelaySec = safeMax,
                    stepDelayMultiplier = safeMult,
                    maxTasksPerSession = safeTasks
                ),
                tasks = nextTasks
            )
        }
    }

    fun saveBreakSettings(
        autoBreakEnabled: Boolean,
        breakSafetyMarginSec: Int,
        microBreakEnabled: Boolean
    ) {
        val arabic = _uiState.value.snapshot.settings.language == AppLanguage.AR
        updateSnapshot(
            toast = if (arabic) "تم حفظ إعدادات الاستراحات والأمان" else "Break & safety settings saved"
        ) { snap ->
            snap.copy(
                settings = snap.settings.copy(
                    autoBreakEnabled = autoBreakEnabled,
                    breakSafetyMarginSec = breakSafetyMarginSec.coerceIn(5, 90),
                    microBreakEnabled = microBreakEnabled
                )
            )
        }
    }

    fun saveSyncInterval(minutes: Int) {
        val arabic = _uiState.value.snapshot.settings.language == AppLanguage.AR
        updateSnapshot(
            toast = if (arabic) "تم حفظ فترة المزامنة ($minutes دقيقة)" else "Sync interval saved (${minutes}m)"
        ) { snap ->
            snap.copy(
                settings = snap.settings.copy(syncIntervalMinutes = minutes.coerceIn(5, 60))
            )
        }
    }

    fun setDarkMode(enabled: Boolean) {
        updateSnapshot { snap ->
            snap.copy(settings = snap.settings.copy(darkMode = enabled))
        }
    }

    fun setLanguage(language: AppLanguage) {
        updateSnapshot { snap ->
            snap.copy(settings = snap.settings.copy(language = language))
        }
    }

    fun updateNotifications(
        enabled: Boolean = _uiState.value.snapshot.settings.notificationsEnabled,
        startStop: Boolean = _uiState.value.snapshot.settings.notifyStartStop,
        errorsEnd: Boolean = _uiState.value.snapshot.settings.notifyErrorsEnd
    ) {
        updateSnapshot { snap ->
            snap.copy(
                settings = snap.settings.copy(
                    notificationsEnabled = enabled,
                    notifyStartStop = startStop,
                    notifyErrorsEnd = errorsEnd
                )
            )
        }
    }

    fun clearLogs() {
        val arabic = _uiState.value.snapshot.settings.language == AppLanguage.AR
        updateSnapshot(
            toast = if (arabic) "تم مسح السجل" else "Logs cleared"
        ) { snap ->
            snap.copy(logs = emptyList())
        }
    }

    fun clearPrSocialSession() {
        stopSimulator()
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        val arabic = _uiState.value.snapshot.settings.language == AppLanguage.AR
        viewModelScope.launch {
            val fresh = repository.resetSession()
            val updated = appendLog(
                fresh,
                level = LogLevel.INFO,
                title = if (arabic) "تم مسح جلسة PR.Social" else "PR.Social session cleared",
                detail = if (arabic) "تم تسجيل الخروج ومسح ملفات الارتباط وإعادة تهيئة الجلسة." else "Cookies cleared and local workspace reset."
            )
            repository.saveSnapshot(updated)
            _uiState.update {
                it.copy(
                    snapshot = updated,
                    engineStatus = EngineStatus.READY,
                    currentTaskHandle = null,
                    currentStepLabel = "",
                    countdownSec = 0,
                    sessionExecuted = 0
                )
            }
            _events.emit(if (arabic) "تم تسجيل الخروج ومسح جلسة PR.Social" else "PR.Social session cleared")
        }
    }

    fun toggleBookmarkSite(siteId: String) {
        updateSnapshot { snap ->
            val next = if (siteId in snap.bookmarkedSiteIds) {
                snap.bookmarkedSiteIds - siteId
            } else {
                snap.bookmarkedSiteIds + siteId
            }
            snap.copy(bookmarkedSiteIds = next)
        }
    }

    fun addCustomSurfSite(rawUrl: String): String? {
        val safeUrl = normalizeHttpsUrl(rawUrl) ?: return null
        val host = runCatching { URI(safeUrl).host?.removePrefix("www.") }.getOrNull().orEmpty()
            .ifBlank { "Site" }
        val title = host.substringBefore('.').replaceFirstChar { it.uppercase() }
        val arabic = _uiState.value.snapshot.settings.language == AppLanguage.AR

        updateSnapshot(
            toast = if (arabic) "تم حفظ الرابط في Surfing" else "Saved link to Surfing"
        ) { snap ->
            val existing = snap.surfSites.find { it.url.equals(safeUrl, ignoreCase = true) }
            if (existing != null) {
                snap.copy(bookmarkedSiteIds = snap.bookmarkedSiteIds + existing.id)
            } else {
                val created = SurfSite(
                    id = "site-custom-${UUID.randomUUID()}",
                    title = title,
                    url = safeUrl,
                    category = SurfCategory.NEWS,
                    description = host,
                    isCustom = true
                )
                snap.copy(
                    surfSites = listOf(created) + snap.surfSites,
                    bookmarkedSiteIds = snap.bookmarkedSiteIds + created.id
                )
            }
        }
        return safeUrl
    }

    fun deleteCustomSurfSite(siteId: String) {
        updateSnapshot { snap ->
            snap.copy(
                surfSites = snap.surfSites.filterNot { it.id == siteId && it.isCustom },
                bookmarkedSiteIds = snap.bookmarkedSiteIds - siteId
            )
        }
    }

    fun startSurfWatcher(platform: SurfVideoPlatform) {
        if (watchJob?.isActive == true && _uiState.value.activeWatchPlatform == platform) return
        watchJob?.cancel()

        val arabic = _uiState.value.snapshot.settings.language == AppLanguage.AR
        val platformName = if (platform == SurfVideoPlatform.YOUTUBE) "YouTube" else "TikTok"
        val currentVideos = _uiState.value.snapshot.surfVideos.ifEmpty { SeedData.defaultSurfVideos() }
        val hasPending = currentVideos.any { it.platform == platform && it.state == TaskExecutionState.PENDING }
        val readyVideos = if (hasPending) {
            currentVideos
        } else {
            val fresh = SeedData.defaultSurfVideos().filter { it.platform == platform }
            currentVideos.filterNot { it.platform == platform } + fresh
        }

        updateSnapshot(
            toast = if (arabic) "بدأ التشغيل التلقائي لـ $platformName" else "Started $platformName auto-watch"
        ) { snap ->
            appendLog(
                snap.copy(surfVideos = readyVideos),
                level = LogLevel.INFO,
                title = if (arabic) "بدء المشاهدة التلقائية ($platformName)" else "Auto-watch started ($platformName)",
                detail = if (arabic) "يشاهد التطبيق الفيديوهات تلقائياً بدون تدخل (محاكاة محلية)." else "Playing simulated videos hands-free."
            )
        }

        _uiState.update {
            it.copy(
                surfWatchStatus = SurfWatchStatus.WATCHING,
                activeWatchPlatform = platform
            )
        }

        watchJob = viewModelScope.launch {
            while (isActive) {
                val snapNow = _uiState.value.snapshot
                val isAr = snapNow.settings.language == AppLanguage.AR
                val nextVideo = snapNow.surfVideos.firstOrNull {
                    it.platform == platform && it.state == TaskExecutionState.PENDING
                }
                if (nextVideo == null) {
                    _uiState.update {
                        it.copy(
                            surfWatchStatus = SurfWatchStatus.COMPLETED,
                            currentVideoId = null,
                            currentVideoTitle = null,
                            currentVideoChannel = null,
                            currentVideoElapsedSec = 0,
                            currentVideoDurationSec = 0
                        )
                    }
                    updateSnapshot(
                        toast = if (isAr) "اكتملت قائمة فيديوهات $platformName" else "$platformName queue completed"
                    ) { snap ->
                        appendLog(
                            snap,
                            level = LogLevel.INFO,
                            title = if (isAr) "اكتملت المشاهدة التلقائية ($platformName)" else "Auto-watch finished ($platformName)",
                            detail = if (isAr) "تمت مشاهدة جميع المقاطع في القائمة." else "All videos in queue completed."
                        )
                    }
                    break
                }

                val displayTitle = if (isAr) nextVideo.titleAr else nextVideo.titleEn
                _uiState.update { curr ->
                    curr.copy(
                        surfWatchStatus = SurfWatchStatus.WATCHING,
                        currentVideoId = nextVideo.id,
                        currentVideoTitle = displayTitle,
                        currentVideoChannel = nextVideo.channelName,
                        currentVideoElapsedSec = 0,
                        currentVideoDurationSec = nextVideo.durationSec,
                        snapshot = curr.snapshot.copy(
                            surfVideos = curr.snapshot.surfVideos.map { v ->
                                if (v.id == nextVideo.id) v.copy(state = TaskExecutionState.RUNNING) else v
                            }
                        )
                    )
                }

                for (sec in 1..nextVideo.durationSec) {
                    delay(1000L)
                    _uiState.update { it.copy(currentVideoElapsedSec = sec) }
                }

                updateSnapshot { snap ->
                    val updated = snap.copy(
                        surfVideos = snap.surfVideos.map { v ->
                            if (v.id == nextVideo.id) v.copy(state = TaskExecutionState.SUCCESS) else v
                        },
                        surfWatchedTotal = snap.surfWatchedTotal + 1,
                        lastSyncLabel = SeedData.currentTimestamp()
                    )
                    appendLog(
                        updated,
                        level = LogLevel.SUCCESS,
                        title = if (isAr) "تمت مشاهدة فيديو $platformName" else "Watched $platformName video",
                        detail = "$displayTitle · ${nextVideo.channelName} (${nextVideo.durationSec}s)",
                        isTaskLog = true
                    )
                }

                delay(600L)
            }
            watchJob = null
        }
    }

    fun stopSurfWatcher() {
        val wasActive = watchJob?.isActive == true
        watchJob?.cancel()
        watchJob = null
        val isAr = _uiState.value.snapshot.settings.language == AppLanguage.AR
        _uiState.update { curr ->
            curr.copy(
                surfWatchStatus = SurfWatchStatus.PAUSED,
                currentVideoId = null,
                currentVideoElapsedSec = 0,
                currentVideoDurationSec = 0,
                snapshot = curr.snapshot.copy(
                    surfVideos = curr.snapshot.surfVideos.map { v ->
                        if (v.state == TaskExecutionState.RUNNING) v.copy(state = TaskExecutionState.PENDING) else v
                    }
                )
            )
        }
        if (wasActive) {
            updateSnapshot(
                toast = if (isAr) "تم إيقاف المشاهدة التلقائية" else "Auto-watch stopped"
            ) { snap ->
                appendLog(
                    snap,
                    level = LogLevel.INFO,
                    title = if (isAr) "إيقاف المشاهدة التلقائية" else "Auto-watch stopped",
                    detail = if (isAr) "تم إيقاف التشغيل الذاتي في صفحة Surfing." else "Auto-watch paused in Surfing."
                )
            }
        }
    }

    fun resetSurfVideos(platform: SurfVideoPlatform) {
        stopSurfWatcher()
        val isAr = _uiState.value.snapshot.settings.language == AppLanguage.AR
        val fresh = SeedData.defaultSurfVideos().filter { it.platform == platform }
        val platformName = if (platform == SurfVideoPlatform.YOUTUBE) "YouTube" else "TikTok"
        updateSnapshot(
            toast = if (isAr) "تم إعادة قائمة $platformName" else "Reset $platformName queue"
        ) { snap ->
            snap.copy(surfVideos = snap.surfVideos.filterNot { it.platform == platform } + fresh)
        }
        _uiState.update { it.copy(surfWatchStatus = SurfWatchStatus.IDLE) }
    }

    override fun onCleared() {
        simulatorJob?.cancel()
        watchJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun normalizeHttpsUrl(input: String): String? {
            val trimmed = input.trim()
            if (trimmed.isEmpty() || trimmed.contains(" ")) return null

            val candidate = when {
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
                trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.substringAfter("://")
                trimmed.contains("://") -> return null
                trimmed.contains(".") -> "https://$trimmed"
                else -> return null
            }

            return runCatching {
                val uri = URI(candidate)
                val host = uri.host
                if (uri.scheme.equals("https", ignoreCase = true) && !host.isNullOrBlank() && host.contains(".")) {
                    uri.toString()
                } else {
                    null
                }
            }.getOrNull()
        }

        fun factory(repository: WorkspaceRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(repository) as T
                }
            }
    }
}
