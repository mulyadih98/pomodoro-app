package com.pomodoro.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pomodoro.app.BuildConfig
import com.pomodoro.app.model.AlarmSound
import com.pomodoro.app.model.PomodoroSettings
import com.pomodoro.app.model.ThemeMode
import com.pomodoro.app.ui.UpdateUiState
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: PomodoroSettings,
    playingPreviewSound: AlarmSound?,
    updateState: UpdateUiState,
    onUpdateSettings: ((PomodoroSettings) -> PomodoroSettings) -> Unit,
    onPreviewSound: (AlarmSound) -> Unit,
    onStopPreview: () -> Unit,
    onCheckUpdates: () -> Unit,
    onInstallUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    DisposableEffect(Unit) {
        onDispose { onStopPreview() }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Appearance / Theme Section
        SettingsSectionCard(title = "Tampilan") {
            Text(
                text = "Tema Aplikasi",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                        label = { Text(mode.label) }
                    )
                }
            }
        }

        // Timer Durations Section
        SettingsSectionCard(title = "Durasi Timer") {
            DurationSliderRow(
                label = "Durasi Fokus",
                valueText = "${settings.focusMinutes} menit",
                value = settings.focusMinutes.toFloat(),
                range = 5f..90f,
                steps = 16,
                onValueChange = { minutes ->
                    onUpdateSettings { it.copy(focusMinutes = minutes.roundToInt()) }
                }
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            DurationSliderRow(
                label = "Istirahat Pendek",
                valueText = "${settings.shortBreakMinutes} menit",
                value = settings.shortBreakMinutes.toFloat(),
                range = 1f..20f,
                steps = 18,
                onValueChange = { minutes ->
                    onUpdateSettings { it.copy(shortBreakMinutes = minutes.roundToInt()) }
                }
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            DurationSliderRow(
                label = "Istirahat Panjang",
                valueText = "${settings.longBreakMinutes} menit",
                value = settings.longBreakMinutes.toFloat(),
                range = 5f..45f,
                steps = 7,
                onValueChange = { minutes ->
                    onUpdateSettings { it.copy(longBreakMinutes = minutes.roundToInt()) }
                }
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            DurationSliderRow(
                label = "Interval Istirahat Panjang",
                valueText = "Setiap ${settings.longBreakInterval} sesi",
                value = settings.longBreakInterval.toFloat(),
                range = 2f..8f,
                steps = 5,
                onValueChange = { count ->
                    onUpdateSettings { it.copy(longBreakInterval = count.roundToInt()) }
                }
            )
        }

        // Notifications & Alarm Section
        SettingsSectionCard(title = "Notifikasi & Alarm") {
            ToggleRow(
                title = "Notifikasi Sesi Selesai",
                subtitle = "Tampilkan notifikasi saat timer habis",
                checked = settings.notificationsEnabled,
                onCheckedChange = { enabled ->
                    onUpdateSettings { it.copy(notificationsEnabled = enabled) }
                }
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            ToggleRow(
                title = "Suara Alarm",
                subtitle = "Putar suara alarm saat sesi selesai",
                checked = settings.soundEnabled,
                onCheckedChange = { enabled ->
                    if (!enabled) onStopPreview()
                    onUpdateSettings { it.copy(soundEnabled = enabled) }
                }
            )
            if (settings.soundEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Pilih Nada Alarm",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                AlarmSound.entries.forEach { sound ->
                    val isSelected = settings.alarmSound == sound
                    val isPlaying = playingPreviewSound == sound
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onUpdateSettings { it.copy(alarmSound = sound) }
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                onUpdateSettings { it.copy(alarmSound = sound) }
                            }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sound.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Text(
                                text = "Durasi ~${sound.durationLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onPreviewSound(sound) }) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Hentikan pratinjau" else "Putar pratinjau ${sound.label}",
                                tint = if (isPlaying) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            ToggleRow(
                title = "Getar",
                subtitle = "Getarkan perangkat saat sesi selesai",
                checked = settings.vibrationEnabled,
                onCheckedChange = { enabled ->
                    onUpdateSettings { it.copy(vibrationEnabled = enabled) }
                }
            )
        }

        // Automation Section
        SettingsSectionCard(title = "Otomatisasi") {
            ToggleRow(
                title = "Mulai Istirahat Otomatis",
                subtitle = "Langsung mulai istirahat setelah sesi fokus selesai",
                checked = settings.autoStartBreaks,
                onCheckedChange = { enabled ->
                    onUpdateSettings { it.copy(autoStartBreaks = enabled) }
                }
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            ToggleRow(
                title = "Mulai Fokus Otomatis",
                subtitle = "Langsung mulai fokus setelah istirahat selesai",
                checked = settings.autoStartFocus,
                onCheckedChange = { enabled ->
                    onUpdateSettings { it.copy(autoStartFocus = enabled) }
                }
            )
        }

        // App Update Section
        SettingsSectionCard(title = "Pembaruan Aplikasi") {
            Text(
                text = "Versi terpasang: v${BuildConfig.VERSION_NAME} (Build #${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            if (!updateState.statusMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = updateState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onCheckUpdates,
                    enabled = !updateState.isChecking && !updateState.isDownloading
                ) {
                    if (updateState.isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Memeriksa...")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cek Update")
                    }
                }
                if (updateState.availableRelease != null) {
                    FilledTonalButton(
                        onClick = onInstallUpdate,
                        enabled = !updateState.isDownloading
                    ) {
                        Text(
                            if (updateState.downloadedApk != null) {
                                "Pasang Sekarang"
                            } else {
                                "Update ke ${updateState.availableRelease.tagName}"
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Pomodoro Focus v${BuildConfig.VERSION_NAME} (Build #${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun DurationSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
