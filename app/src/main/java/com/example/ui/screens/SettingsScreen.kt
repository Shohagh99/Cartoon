package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.AspectRatioOption
import com.example.data.ResolutionOption
import com.example.data.StudioSettings
import com.example.ui.components.AiNoticeBanner
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextSecondary

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    supports4K: Boolean,
    aiNoticeText: String,
    onUpdateSettings: (StudioSettings) -> Unit,
    onClearLocalData: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    var showConfirmClear by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text("Studio Settings", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            }
        }

        item {
            AiNoticeBanner(text = aiNoticeText)
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Default Language", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = settings.defaultLanguage == lang,
                                onClick = { onUpdateSettings(settings.copy(defaultLanguage = lang)) },
                                label = { Text(lang.nativeName) },
                            )
                        }
                    }

                    Text("Default Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AspectRatioOption.entries.forEach { opt ->
                            FilterChip(
                                selected = settings.defaultAspectRatio == opt,
                                onClick = { onUpdateSettings(settings.copy(defaultAspectRatio = opt)) },
                                label = { Text(opt.ratioText) },
                            )
                        }
                    }

                    Text("Default Export Resolution", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ResolutionOption.entries.forEach { opt ->
                            FilterChip(
                                selected = settings.defaultResolution == opt,
                                onClick = { onUpdateSettings(settings.copy(defaultResolution = opt)) },
                                label = { Text(opt.badge) },
                            )
                        }
                    }
                    Text(
                        text = if (supports4K) "4K H.264 encoder supported on this device." else "Hardware encoder caps at 1080p Full HD on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (supports4K) StudioEmerald else StudioTextMuted,
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Enable Subtitles by Default", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Text("Crisp Bengali, English & Hindi captions", style = MaterialTheme.typography.bodySmall, color = StudioTextMuted)
                        }
                        Switch(
                            checked = settings.defaultSubtitles,
                            onCheckedChange = { onUpdateSettings(settings.copy(defaultSubtitles = it)) },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Enable Background Music", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            Text("Gentle synthesized cartoon melody loop", style = MaterialTheme.typography.bodySmall, color = StudioTextMuted)
                        }
                        Switch(
                            checked = settings.defaultBgm,
                            onCheckedChange = { onUpdateSettings(settings.copy(defaultBgm = it)) },
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, StudioCoral.copy(alpha = 0.35f)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Storage & Local Database", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Text(
                        text = "Projects, custom characters, and export records are stored privately on this device (Room SQLite). Cloud sync and Gemini AI require Firebase setup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextSecondary,
                    )
                    OutlinedButton(
                        onClick = { showConfirmClear = true },
                        border = BorderStroke(1.dp, StudioCoral.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = StudioCoral)
                        Spacer(Modifier.width(6.dp))
                        Text("Clear Projects & Export History", color = StudioCoral)
                    }
                }
            }
        }
    }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            containerColor = StudioSurface,
            title = { Text("Clear local history?", color = Color.White) },
            text = { Text("This removes saved projects and download list entries. Your exported MP4 files in Movies remain untouched.", color = StudioTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onClearLocalData()
                        showConfirmClear = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCoral, contentColor = Color.White),
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) { Text("Cancel", color = StudioCyan) }
            },
        )
    }
}
