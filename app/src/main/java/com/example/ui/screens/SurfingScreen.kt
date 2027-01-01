package com.example.ui.screens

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
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SeedData
import com.example.model.AppLanguage
import com.example.model.SurfVideoPlatform
import com.example.model.SurfVideoTask
import com.example.model.SurfWatchStatus
import com.example.model.TaskExecutionState
import com.example.ui.components.EmbeddedSafeWebView
import com.example.ui.components.SectionCard
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldGreen
import com.example.viewmodel.MainUiState

private enum class SurfingMode {
    YOUTUBE,
    TIKTOK,
    PR_SOCIAL
}

private enum class VideoSubView {
    LIVE_SITE,
    AUTO_WATCH
}

@Composable
fun SurfingScreen(
    uiState: MainUiState,
    strings: AppStrings,
    onStartWatch: (SurfVideoPlatform) -> Unit,
    onStopWatch: () -> Unit,
    onResetVideos: (SurfVideoPlatform) -> Unit,
    modifier: Modifier = Modifier
) {
    // Top bar options: YouTube (real), TikTok (real), and PR.Social (real) — URLs stay hidden & non-editable!
    var mode by remember { mutableStateOf(SurfingMode.YOUTUBE) }
    var videoSubView by remember { mutableStateOf(VideoSubView.LIVE_SITE) }
    val snap = uiState.snapshot
    val isArabic = snap.settings.language == AppLanguage.AR

    Column(modifier = modifier.fillMaxSize()) {
        // Top Surfing Selector Bar (YouTube | TikTok | PR.Social)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.surfingTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = AquaCyan
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "${strings.surfingWatchedCountLabel}: ${snap.surfWatchedTotal}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = AquaCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Clean top selector chips — zero URL field!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SurfModeButton(
                        label = strings.surfingTabYoutube,
                        icon = Icons.Filled.PlayCircle,
                        selected = mode == SurfingMode.YOUTUBE,
                        accent = Color(0xFFFF4D4F),
                        onClick = { mode = SurfingMode.YOUTUBE },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("surfing_tab_youtube")
                    )
                    SurfModeButton(
                        label = strings.surfingTabTiktok,
                        icon = Icons.Filled.MusicNote,
                        selected = mode == SurfingMode.TIKTOK,
                        accent = AquaCyan,
                        onClick = { mode = SurfingMode.TIKTOK },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("surfing_tab_tiktok")
                    )
                    SurfModeButton(
                        label = strings.surfingTabPrSocial,
                        icon = Icons.Filled.Public,
                        selected = mode == SurfingMode.PR_SOCIAL,
                        accent = ElectricViolet,
                        onClick = { mode = SurfingMode.PR_SOCIAL },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("surfing_tab_pr_social")
                    )
                }

                // Clean toggle between real embedded site & hands-free simulator when on YouTube or TikTok
                if (mode == SurfingMode.YOUTUBE || mode == SurfingMode.TIKTOK) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = videoSubView == VideoSubView.LIVE_SITE,
                            onClick = { videoSubView = VideoSubView.LIVE_SITE },
                            label = { Text(strings.surfingLiveViewLabel, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = ElectricViolet
                            ),
                            modifier = Modifier.testTag("surfing_live_site_chip")
                        )
                        FilterChip(
                            selected = videoSubView == VideoSubView.AUTO_WATCH,
                            onClick = { videoSubView = VideoSubView.AUTO_WATCH },
                            label = { Text(strings.surfingAutoWatchTabLabel, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = AquaCyan
                            ),
                            modifier = Modifier.testTag("surfing_autowatch_chip")
                        )
                    }
                }
            }
        }

        when {
            mode == SurfingMode.PR_SOCIAL -> {
                // Dedicated PR.Social view — link completely hidden & non-editable!
                EmbeddedSafeWebView(
                    url = SeedData.PR_SOCIAL_URL,
                    headerTitle = "PR.Social",
                    showToolbar = true,
                    showUrlText = false,
                    modifier = Modifier.weight(1f)
                )
            }

            videoSubView == VideoSubView.LIVE_SITE -> {
                // Real YouTube or TikTok site embedded safely with NO visible or editable URL bar!
                val liveUrl = if (mode == SurfingMode.YOUTUBE) {
                    SeedData.YOUTUBE_URL
                } else {
                    SeedData.TIKTOK_URL
                }
                val liveTitle = if (mode == SurfingMode.YOUTUBE) "YouTube" else "TikTok"
                EmbeddedSafeWebView(
                    url = liveUrl,
                    headerTitle = liveTitle,
                    showToolbar = true,
                    showUrlText = false,
                    modifier = Modifier.weight(1f)
                )
            }

            else -> {
                val targetPlatform = if (mode == SurfingMode.YOUTUBE) {
                    SurfVideoPlatform.YOUTUBE
                } else {
                    SurfVideoPlatform.TIKTOK
                }
                val platformAccent = if (targetPlatform == SurfVideoPlatform.YOUTUBE) {
                    Color(0xFFFF4D4F)
                } else {
                    AquaCyan
                }
                val videos = remember(snap.surfVideos, targetPlatform) {
                    snap.surfVideos.filter { it.platform == targetPlatform }.sortedBy { it.index }
                }
                val isWatchingThis = uiState.surfWatchStatus == SurfWatchStatus.WATCHING &&
                    uiState.activeWatchPlatform == targetPlatform
                val progressFraction = if (isWatchingThis && uiState.currentVideoDurationSec > 0) {
                    (uiState.currentVideoElapsedSec.toFloat() / uiState.currentVideoDurationSec.toFloat()).coerceIn(0f, 1f)
                } else 0f

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionCard(
                            borderColor = if (isWatchingThis) platformAccent.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${strings.surfingAutoWatchTitle} · ${if (targetPlatform == SurfVideoPlatform.YOUTUBE) "YouTube" else "TikTok"}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = platformAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = platformAccent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = if (isWatchingThis) strings.surfingWatchingNowLabel else strings.surfingAutoWatchBadge,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = platformAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = if (targetPlatform == SurfVideoPlatform.YOUTUBE) {
                                                listOf(Color(0xFF281316), Color(0xFF15161D))
                                            } else {
                                                listOf(Color(0xFF0E2930), Color(0xFF181427))
                                            }
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = if (targetPlatform == SurfVideoPlatform.YOUTUBE) {
                                            Icons.Filled.PlayCircle
                                        } else {
                                            Icons.Filled.MusicNote
                                        },
                                        contentDescription = null,
                                        tint = platformAccent,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = if (isWatchingThis) {
                                                uiState.currentVideoTitle ?: ""
                                            } else {
                                                strings.surfingAutoWatchIdleHint
                                            },
                                            style = if (isWatchingThis) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isWatchingThis && uiState.currentVideoChannel != null) {
                                            Text(
                                                text = "${uiState.currentVideoChannel} · ${uiState.currentVideoElapsedSec}${strings.secShort} / ${uiState.currentVideoDurationSec}${strings.secShort}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White.copy(alpha = 0.78f)
                                            )
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { progressFraction },
                                        color = platformAccent,
                                        trackColor = Color.White.copy(alpha = 0.16f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onStartWatch(targetPlatform) },
                                    enabled = !isWatchingThis,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricViolet,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(vertical = 11.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("surfing_autowatch_start_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.surfingAutoWatchStart, maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onStopWatch,
                                    border = BorderStroke(1.2.dp, CoralRed),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralRed),
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(vertical = 11.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("surfing_autowatch_stop_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Stop,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.surfingAutoWatchStop, maxLines = 1)
                                }
                                IconButton(
                                    onClick = { onResetVideos(targetPlatform) },
                                    modifier = Modifier.testTag("surfing_autowatch_reset_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = strings.surfingAutoWatchRefill,
                                        tint = AquaCyan
                                    )
                                }
                            }
                        }
                    }

                    items(videos, key = { it.id }) { video ->
                        SurfVideoRowCard(
                            video = video,
                            isArabic = isArabic,
                            strings = strings,
                            accent = platformAccent
                        )
                    }

                    item { Spacer(modifier = Modifier.height(14.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SurfModeButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SurfVideoRowCard(
    video: SurfVideoTask,
    isArabic: Boolean,
    strings: AppStrings,
    accent: Color
) {
    val (color, icon, label) = when (video.state) {
        TaskExecutionState.RUNNING -> Triple(accent, Icons.Filled.PlayCircle, strings.runningLabel)
        TaskExecutionState.SUCCESS -> Triple(EmeraldGreen, Icons.Filled.CheckCircle, strings.successLabel)
        TaskExecutionState.FAILED -> Triple(CoralRed, Icons.Filled.Stop, strings.failedLabel)
        TaskExecutionState.PENDING -> Triple(MaterialTheme.colorScheme.onSurfaceVariant, Icons.Filled.HourglassTop, strings.pendingLabel)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (video.state == TaskExecutionState.RUNNING) accent
            else if (video.state == TaskExecutionState.SUCCESS) EmeraldGreen.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        )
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
                        text = if (isArabic) video.titleAr else video.titleEn,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${video.channelName} · ${video.durationSec}${strings.secShort}",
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
