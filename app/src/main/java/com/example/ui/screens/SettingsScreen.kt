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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SeedData
import com.example.model.AppLanguage
import com.example.model.SimulatorSettings
import com.example.model.SpeedPreset
import com.example.ui.components.CyanSectionTitle
import com.example.ui.components.SectionCard
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricViolet
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: SimulatorSettings,
    strings: AppStrings,
    onSaveSpeed: (SpeedPreset, Int, Int, Float, Int) -> Unit,
    onSaveBreaks: (Boolean, Int, Boolean) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onNotificationsChange: (Boolean, Boolean, Boolean) -> Unit,
    onSaveSyncInterval: (Int) -> Unit,
    onLogoutClearSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Local editable state initialized from persisted settings
    var preset by remember(settings.speedPreset) { mutableStateOf(settings.speedPreset) }
    var minDelay by remember(settings.minDelaySec) { mutableIntStateOf(settings.minDelaySec) }
    var maxDelay by remember(settings.maxDelaySec) { mutableIntStateOf(settings.maxDelaySec) }
    var stepMult by remember(settings.stepDelayMultiplier) { mutableFloatStateOf(settings.stepDelayMultiplier) }
    var maxTasks by remember(settings.maxTasksPerSession) { mutableIntStateOf(settings.maxTasksPerSession) }

    var autoBreak by remember(settings.autoBreakEnabled) { mutableStateOf(settings.autoBreakEnabled) }
    var breakMargin by remember(settings.breakSafetyMarginSec) { mutableIntStateOf(settings.breakSafetyMarginSec) }
    var microBreak by remember(settings.microBreakEnabled) { mutableStateOf(settings.microBreakEnabled) }

    var syncMinutes by remember(settings.syncIntervalMinutes) { mutableIntStateOf(settings.syncIntervalMinutes) }

    fun applyPreset(target: SpeedPreset) {
        preset = target
        if (target != SpeedPreset.CUSTOM) {
            minDelay = target.minSec
            maxDelay = target.maxSec
            stepMult = target.stepMultiplier
        }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Card 1: Speed & Human Timing (matches Screenshot 3)
            item {
                SectionCard {
                    CyanSectionTitle(text = strings.speedSectionTitle)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PresetButton(
                            label = strings.presetCalm,
                            selected = preset == SpeedPreset.CALM,
                            onClick = { applyPreset(SpeedPreset.CALM) },
                            modifier = Modifier.weight(1f)
                        )
                        PresetButton(
                            label = strings.presetFaster,
                            selected = preset == SpeedPreset.FASTER,
                            onClick = { applyPreset(SpeedPreset.FASTER) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PresetButton(
                            label = strings.presetCustom,
                            selected = preset == SpeedPreset.CUSTOM,
                            onClick = { applyPreset(SpeedPreset.CUSTOM) },
                            modifier = Modifier.weight(1f)
                        )
                        PresetButton(
                            label = strings.presetVerySlow,
                            selected = preset == SpeedPreset.VERY_SLOW,
                            onClick = { applyPreset(SpeedPreset.VERY_SLOW) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "${strings.betweenTasksLabel}: $minDelay – $maxDelay ${strings.secShort}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = minDelay.toFloat(),
                        onValueChange = {
                            preset = SpeedPreset.CUSTOM
                            minDelay = it.roundToInt()
                            if (maxDelay < minDelay) maxDelay = minDelay
                        },
                        valueRange = 1f..20f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricViolet,
                            activeTrackColor = ElectricViolet
                        )
                    )
                    Slider(
                        value = maxDelay.toFloat(),
                        onValueChange = {
                            preset = SpeedPreset.CUSTOM
                            maxDelay = it.roundToInt().coerceAtLeast(minDelay)
                        },
                        valueRange = 1f..30f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricViolet,
                            activeTrackColor = ElectricViolet
                        )
                    )

                    Text(
                        text = "${strings.stepMultiplierLabel}: ${String.format("%.1f", stepMult)}x",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = stepMult,
                        onValueChange = {
                            preset = SpeedPreset.CUSTOM
                            stepMult = ((it * 10f).roundToInt() / 10f)
                        },
                        valueRange = 0.5f..2.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricViolet,
                            activeTrackColor = ElectricViolet
                        )
                    )

                    Text(
                        text = "${strings.maxTasksLabel}: $maxTasks",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = maxTasks.toFloat(),
                        onValueChange = { maxTasks = it.roundToInt() },
                        valueRange = 5f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricViolet,
                            activeTrackColor = ElectricViolet
                        )
                    )

                    Button(
                        onClick = { onSaveSpeed(preset, minDelay, maxDelay, stepMult, maxTasks) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricViolet,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_save_speed_button")
                    ) {
                        Text(strings.saveSpeedBtn, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Card 2: Breaks & Safety (matches Screenshot 1)
            item {
                SectionCard {
                    CyanSectionTitle(text = strings.breaksSectionTitle)

                    ToggleRow(
                        label = strings.autoBreakLabel,
                        checked = autoBreak,
                        onCheckedChange = { autoBreak = it }
                    )
                    Text(
                        text = "${strings.breakMarginLabel}: $breakMargin ${strings.secShort}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = breakMargin.toFloat(),
                        onValueChange = { breakMargin = it.roundToInt() },
                        valueRange = 5f..90f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricViolet,
                            activeTrackColor = ElectricViolet
                        )
                    )
                    ToggleRow(
                        label = strings.microBreakLabel,
                        checked = microBreak,
                        onCheckedChange = { microBreak = it }
                    )
                    Button(
                        onClick = { onSaveBreaks(autoBreak, breakMargin, microBreak) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AquaCyan,
                            contentColor = Color(0xFF04262C)
                        ),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_save_breaks_button")
                    ) {
                        Text(strings.saveBreaksBtn, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Card 3: Appearance & Language (matches Screenshot 1)
            item {
                SectionCard {
                    CyanSectionTitle(text = strings.appearanceSectionTitle)
                    ToggleRow(
                        label = strings.darkModeLabel,
                        checked = settings.darkMode,
                        onCheckedChange = onDarkModeChange
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LanguageButton(
                            label = "العربية",
                            selected = settings.language == AppLanguage.AR,
                            onClick = { onLanguageChange(AppLanguage.AR) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_lang_ar_button")
                        )
                        LanguageButton(
                            label = "English",
                            selected = settings.language == AppLanguage.EN,
                            onClick = { onLanguageChange(AppLanguage.EN) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_lang_en_button")
                        )
                    }
                }
            }

            // Card 4: Notifications (matches Screenshot 4)
            item {
                SectionCard {
                    CyanSectionTitle(text = strings.notificationsSectionTitle)
                    ToggleRow(
                        label = strings.notifEnableLabel,
                        checked = settings.notificationsEnabled,
                        onCheckedChange = {
                            onNotificationsChange(it, settings.notifyStartStop, settings.notifyErrorsEnd)
                        }
                    )
                    ToggleRow(
                        label = strings.notifStartStopLabel,
                        checked = settings.notifyStartStop,
                        onCheckedChange = {
                            onNotificationsChange(settings.notificationsEnabled, it, settings.notifyErrorsEnd)
                        }
                    )
                    ToggleRow(
                        label = strings.notifErrorsLabel,
                        checked = settings.notifyErrorsEnd,
                        onCheckedChange = {
                            onNotificationsChange(settings.notificationsEnabled, settings.notifyStartStop, it)
                        }
                    )
                }
            }

            // Card 5: Sync Settings (matches Screenshot 4)
            item {
                SectionCard {
                    CyanSectionTitle(text = strings.syncSectionTitle)
                    Text(
                        text = "${strings.syncIntervalLabel}: $syncMinutes ${strings.minLabel}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Slider(
                        value = syncMinutes.toFloat(),
                        onValueChange = { syncMinutes = it.roundToInt() },
                        valueRange = 5f..60f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricViolet,
                            activeTrackColor = ElectricViolet
                        )
                    )
                    OutlinedButton(
                        onClick = { onSaveSyncInterval(syncMinutes) },
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.saveSyncBtn, color = ElectricViolet)
                    }
                }
            }

            // Card 6: Account & App Info (matches Screenshot 4)
            item {
                SectionCard {
                    CyanSectionTitle(text = strings.accountSectionTitle)
                    Text(
                        text = "${strings.versionLabel} ${SeedData.APP_VERSION}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${strings.supportedPlatformLabel} PR.Social",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = onLogoutClearSession,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_logout_clear_button")
                    ) {
                        Text(
                            text = strings.logoutClearBtn,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun PresetButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selected) {
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricViolet,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(999.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            modifier = modifier
        ) {
            Text(label, maxLines = 1, style = MaterialTheme.typography.labelLarge)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricViolet),
            shape = RoundedCornerShape(999.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            modifier = modifier
        ) {
            Text(label, maxLines = 1, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun LanguageButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) ElectricViolet else MaterialTheme.colorScheme.outline
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = if (selected) ElectricViolet else MaterialTheme.colorScheme.onSurfaceVariant
        ),
        shape = RoundedCornerShape(999.dp),
        contentPadding = PaddingValues(vertical = 11.dp),
        modifier = modifier
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ElectricViolet
            )
        )
    }
}
