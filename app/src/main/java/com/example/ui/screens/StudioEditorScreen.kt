package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AspectRatioOption
import com.example.data.BackgroundTheme
import com.example.data.BodyAction
import com.example.data.CameraMove
import com.example.data.CartoonScene
import com.example.data.CharacterMood
import com.example.data.CharacterType
import com.example.data.ResolutionOption
import com.example.data.SceneCharacter
import com.example.data.SeedData
import com.example.data.SfxType
import com.example.data.defaultNameFor
import com.example.data.defaultShirtColor
import com.example.data.defaultSkinColor
import com.example.data.local.CharacterEntity
import com.example.data.safeAction
import com.example.data.safeCamera
import com.example.data.safeCharType
import com.example.data.safeEnumValueOf
import com.example.data.safeMood
import com.example.data.safeSfx
import com.example.engine.CartoonRenderer
import com.example.ui.ActiveProjectState
import com.example.ui.ExportUiState
import com.example.ui.PlaybackUiState
import com.example.ui.components.CartoonStageView
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatDurationSec
import com.example.ui.components.formatFileSize
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioAmberWarm
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioCyanDark
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioEmeraldDark
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet

@Composable
fun StudioEditorScreen(
    project: ActiveProjectState,
    playback: PlaybackUiState,
    exportState: ExportUiState,
    renderer: CartoonRenderer,
    savedCharacters: List<CharacterEntity>,
    talkAmplitude: Float,
    bgmPlaying: Boolean,
    supports4K: Boolean,
    onSelectScene: (Int) -> Unit,
    onUpdateScene: ((CartoonScene) -> CartoonScene) -> Unit,
    onAddScene: () -> Unit,
    onDeleteScene: (Int) -> Unit,
    onMoveScene: (Int, Int) -> Unit,
    onRegenerateScene: () -> Unit,
    onUpdateProjectMeta: (
        title: String?,
        aspectRatio: AspectRatioOption?,
        bgmEnabled: Boolean?,
        bgmVolume: Float?,
        subtitlesEnabled: Boolean?,
        overlayText: String?,
    ) -> Unit,
    onAttachAudio: (Uri) -> Unit,
    onSaveProject: () -> Unit,
    onPlayMovie: (Int) -> Unit,
    onStopPlayback: () -> Unit,
    onPreviewVoice: () -> Unit,
    onPlaySfx: (SfxType) -> Unit,
    onToggleBgm: () -> Unit,
    onSavePng: () -> Unit,
    onExportMp4: (ResolutionOption, AspectRatioOption) -> Unit,
    onClearExportStatus: () -> Unit,
    onOpenDownloads: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var editorTab by remember { mutableIntStateOf(0) } // 0=Editor, 1=Timeline, 2=Audio & Overlay
    var showExportDialog by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onAttachAudio(uri) }

    val scene = project.selectedScene
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = StudioCyan,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedContainerColor = StudioCard,
        unfocusedContainerColor = StudioCard,
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = StudioCyan,
        unfocusedLabelColor = StudioTextMuted,
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top header bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${project.scenes.size} scenes • ${formatDurationSec(project.totalDurationSec)} • ${project.aspectRatio.ratioText}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTextMuted,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = onSaveProject,
                        modifier = Modifier.testTag("editor_save_button"),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = "Save project", tint = StudioCyan)
                    }
                    Button(
                        onClick = { showExportDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioViolet, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("editor_export_button"),
                    ) {
                        Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Live animated Stage Canvas
        item {
            CartoonStageView(
                renderer = renderer,
                scene = scene,
                aspectRatio = project.aspectRatio,
                isPlaying = playback.isPlaying,
                elapsedInSceneSec = playback.elapsedInSceneSec,
                globalTimeSec = playback.globalTimeSec,
                talkAmplitude = talkAmplitude,
                showSubtitles = project.subtitlesEnabled,
                overlayText = project.overlayText,
            )
        }

        // Transport toolbar (Play / Export / Stop / PNG)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Button(
                    onClick = { onPlayMovie(0) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = StudioEmeraldDark),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1.25f).testTag("stage_play_button"),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Play", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Button(
                    onClick = { showExportDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioViolet, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1.1f).testTag("stage_export_button"),
                ) {
                    Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("MP4", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Button(
                    onClick = onStopPlayback,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCoral, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(0.95f).testTag("stage_stop_button"),
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = "Stop", modifier = Modifier.size(18.dp))
                    Text("Stop", maxLines = 1)
                }
                Button(
                    onClick = onSavePng,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = StudioCyanDark),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier.weight(0.9f).testTag("stage_png_button"),
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = "Save Frame PNG", modifier = Modifier.size(18.dp))
                }
            }
        }

        // SFX soundboard + BGM toggle (directly inspired by HTML studio!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f).clickable { onPlaySfx(SfxType.POP) },
                    shape = RoundedCornerShape(10.dp),
                    color = StudioAmberWarm.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, StudioAmberWarm.copy(alpha = 0.45f)),
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text("Pop SFX", style = MaterialTheme.typography.labelLarge, color = StudioAmber)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f).clickable { onPlaySfx(SfxType.BOING) },
                    shape = RoundedCornerShape(10.dp),
                    color = StudioAmberWarm.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, StudioAmberWarm.copy(alpha = 0.45f)),
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text("Comedy", style = MaterialTheme.typography.labelLarge, color = StudioAmber)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f).clickable { onPlaySfx(SfxType.WIN) },
                    shape = RoundedCornerShape(10.dp),
                    color = StudioAmberWarm.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, StudioAmberWarm.copy(alpha = 0.45f)),
                ) {
                    Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        Text("Cheer", style = MaterialTheme.typography.labelLarge, color = StudioAmber)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1.1f).clickable(onClick = onToggleBgm),
                    shape = RoundedCornerShape(10.dp),
                    color = if (bgmPlaying) StudioEmerald.copy(alpha = 0.22f) else StudioCard,
                    border = BorderStroke(1.dp, if (bgmPlaying) StudioEmerald else MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (bgmPlaying) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                            contentDescription = "Toggle BGM",
                            tint = if (bgmPlaying) StudioEmerald else StudioTextMuted,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (bgmPlaying) "BGM On" else "BGM",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (bgmPlaying) StudioEmerald else StudioTextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Visual scene timeline strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(project.scenes, key = { _, s -> s.id }) { idx, s ->
                    val isSelected = idx == project.selectedSceneIndex
                    Surface(
                        modifier = Modifier
                            .clickable { onSelectScene(idx) }
                            .testTag("timeline_chip_$idx"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) StudioCyanContainer else StudioSurface,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) StudioCyan else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).width(106.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "S${idx + 1} • ${formatDurationSec(s.durationSec)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) StudioCyan else StudioAmber,
                            )
                            Text(
                                text = s.dialogue.ifBlank { s.title },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                item {
                    Surface(
                        modifier = Modifier
                            .clickable(onClick = onAddScene)
                            .testTag("add_scene_chip"),
                        shape = RoundedCornerShape(12.dp),
                        color = StudioCard,
                        border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.5f)),
                    ) {
                        Box(
                            modifier = Modifier.height(54.dp).padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add scene", tint = StudioEmerald, modifier = Modifier.size(18.dp))
                                Text("Scene", style = MaterialTheme.typography.labelLarge, color = StudioEmerald)
                            }
                        }
                    }
                }
            }
        }

        // Editor Mode Tabs
        item {
            val tabLabels = listOf("Scene", "Timeline", "Audio & FX")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabLabels.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = editorTab == idx,
                        onClick = { editorTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabLabels.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = StudioCyanContainer,
                            activeContentColor = StudioCyan,
                            inactiveContainerColor = StudioSurface,
                            inactiveContentColor = StudioTextSecondary,
                        ),
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
        }

        when (editorTab) {
            0 -> {
                // Scene Editor Controls
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = StudioSurface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Scene ${project.selectedSceneIndex + 1} Settings", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = onRegenerateScene) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Shuffle Style", color = StudioCyan)
                                    }
                                }
                            }

                            // Background picker
                            Text("Background Scene", style = MaterialTheme.typography.labelLarge, color = StudioTextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(BackgroundTheme.entries) { bg ->
                                    val selected = safeEnumValueOf(scene.background) == bg
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onUpdateScene { it.copy(background = bg.name) } },
                                        label = { Text(bg.label) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioCyanContainer, selectedLabelColor = StudioCyan),
                                    )
                                }
                            }

                            // Mode & Illustrated BG toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = scene.isDuet,
                                        onClick = { onUpdateScene { it.copy(isDuet = true) } },
                                        label = { Text("Duet (2)") },
                                    )
                                    FilterChip(
                                        selected = !scene.isDuet,
                                        onClick = { onUpdateScene { it.copy(isDuet = false, speakerSide = 1) } },
                                        label = { Text("Solo (1)") },
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Art BG", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                    Spacer(Modifier.width(6.dp))
                                    Switch(
                                        checked = scene.useIllustratedBg,
                                        onCheckedChange = { v -> onUpdateScene { it.copy(useIllustratedBg = v) } },
                                    )
                                }
                            }

                            // Speaker side & Dialogue
                            if (scene.isDuet) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = scene.speakerSide == 1,
                                        onClick = { onUpdateScene { it.copy(speakerSide = 1) } },
                                        label = { Text("Speak: ${scene.char1.name}") },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioEmerald.copy(alpha = 0.25f), selectedLabelColor = StudioEmerald),
                                    )
                                    FilterChip(
                                        selected = scene.speakerSide == 2,
                                        onClick = { onUpdateScene { it.copy(speakerSide = 2) } },
                                        label = { Text("Speak: ${scene.char2.name}") },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioEmerald.copy(alpha = 0.25f), selectedLabelColor = StudioEmerald),
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = scene.dialogue,
                                onValueChange = { txt -> onUpdateScene { it.copy(dialogue = txt) } },
                                label = { Text("Dialogue / Subtitle (BN / EN / HI)") },
                                minLines = 2,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth().testTag("dialogue_input"),
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onPreviewVoice,
                                    modifier = Modifier.weight(1f).testTag("voice_test_button"),
                                ) {
                                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Voice Test")
                                }
                                Button(
                                    onClick = onAddScene,
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = StudioEmeraldDark),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Scene", fontWeight = FontWeight.Bold)
                                }
                            }

                            // Camera & SFX & Duration
                            Text("Camera Movement", style = MaterialTheme.typography.labelLarge, color = StudioTextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(CameraMove.entries) { cam ->
                                    FilterChip(
                                        selected = safeCamera(scene.cameraMove) == cam,
                                        onClick = { onUpdateScene { it.copy(cameraMove = cam.name) } },
                                        label = { Text(cam.label) },
                                    )
                                }
                            }
                            Text("Scene Start SFX", style = MaterialTheme.typography.labelLarge, color = StudioTextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(SfxType.entries) { sfx ->
                                    FilterChip(
                                        selected = safeSfx(scene.sfx) == sfx,
                                        onClick = {
                                            onUpdateScene { it.copy(sfx = sfx.name) }
                                            if (sfx != SfxType.NONE) onPlaySfx(sfx)
                                        },
                                        label = { Text(sfx.label) },
                                    )
                                }
                            }
                            Column {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Duration", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                    Text(formatDurationSec(scene.durationSec), style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                                }
                                Slider(
                                    value = scene.durationSec,
                                    onValueChange = { d -> onUpdateScene { it.copy(durationSec = d) } },
                                    valueRange = 2f..12f,
                                    colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioCyan),
                                )
                            }
                            Column {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Animation Speed", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                    Text("${String.format("%.2f", scene.speedMultiplier)}x", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                                }
                                Slider(
                                    value = scene.speedMultiplier,
                                    onValueChange = { sp -> onUpdateScene { it.copy(speedMultiplier = sp) } },
                                    valueRange = 0.5f..2.0f,
                                    colors = SliderDefaults.colors(thumbColor = StudioAmber, activeTrackColor = StudioAmber),
                                )
                            }
                        }
                    }
                }

                // Character 1 Editor Card
                item {
                    CharacterSlotEditorCard(
                        title = "Character 1 (Left)",
                        character = scene.char1,
                        savedCharacters = savedCharacters,
                        onChange = { c -> onUpdateScene { it.copy(char1 = c) } },
                    )
                }

                // Character 2 Editor Card
                if (scene.isDuet) {
                    item {
                        CharacterSlotEditorCard(
                            title = "Character 2 (Right)",
                            character = scene.char2,
                            savedCharacters = savedCharacters,
                            onChange = { c -> onUpdateScene { it.copy(char2 = c) } },
                        )
                    }
                }
            }

            1 -> {
                // Full Story Timeline tab
                itemsIndexed(project.scenes, key = { _, s -> "tl_${s.id}" }) { idx, item ->
                    val isSelected = idx == project.selectedSceneIndex
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectScene(idx) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = StudioSurface),
                        border = BorderStroke(1.dp, if (isSelected) StudioEmerald else MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "Scene ${idx + 1} • ${safeEnumValueOf(item.background).label} • ${formatDurationSec(item.durationSec)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) StudioEmerald else StudioAmber,
                                )
                                Text(
                                    text = item.dialogue.ifBlank { "(No dialogue)" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { onPlayMovie(idx) }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play from scene", tint = StudioEmerald)
                            }
                            IconButton(onClick = { onMoveScene(idx, -1) }, enabled = idx > 0, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", tint = if (idx > 0) StudioTextSecondary else StudioTextMuted.copy(alpha = 0.3f))
                            }
                            IconButton(onClick = { onMoveScene(idx, 1) }, enabled = idx < project.scenes.lastIndex, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", tint = if (idx < project.scenes.lastIndex) StudioTextSecondary else StudioTextMuted.copy(alpha = 0.3f))
                            }
                            IconButton(
                                onClick = { onDeleteScene(idx) },
                                enabled = project.scenes.size > 1,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete scene", tint = if (project.scenes.size > 1) StudioCoral else StudioTextMuted.copy(alpha = 0.3f))
                            }
                        }
                    }
                }
            }

            2 -> {
                // Audio, Subtitles & Overlays tab
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = StudioSurface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = project.title,
                                onValueChange = { onUpdateProjectMeta(it, null, null, null, null, null) },
                                label = { Text("Project Title") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = project.overlayText,
                                onValueChange = { onUpdateProjectMeta(null, null, null, null, null, it) },
                                label = { Text("Brand / Watermark Logo Text") },
                                placeholder = { Text("Shown in top-left corner of video") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = scene.ctaHeadline,
                                onValueChange = { v -> onUpdateScene { it.copy(ctaHeadline = v) } },
                                label = { Text("Scene Ad / CTA Headline (Optional)") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = scene.ctaButtonText,
                                onValueChange = { v -> onUpdateScene { it.copy(ctaButtonText = v) } },
                                label = { Text("Scene CTA Badge Button (Optional)") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Show Subtitles Bar", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                Switch(
                                    checked = project.subtitlesEnabled,
                                    onCheckedChange = { onUpdateProjectMeta(null, null, null, null, it, null) },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Background Music (BGM)", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                Switch(
                                    checked = project.bgmEnabled,
                                    onCheckedChange = { onUpdateProjectMeta(null, null, it, null, null, null) },
                                )
                            }
                            if (project.bgmEnabled) {
                                Column {
                                    Text("BGM Volume (${(project.bgmVolume * 100).toInt()}%)", style = MaterialTheme.typography.bodySmall, color = StudioTextSecondary)
                                    Slider(
                                        value = project.bgmVolume,
                                        onValueChange = { onUpdateProjectMeta(null, null, null, it, null, null) },
                                        valueRange = 0.05f..0.8f,
                                    )
                                }
                            }

                            // Audio track box
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioCard,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = StudioCyan)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = project.audioFileName ?: "Using On-Device TTS Voiceover",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White,
                                        )
                                        if (project.audioDurationMs > 0L) {
                                            Text("Length: ${formatDurationMs(project.audioDurationMs)}", style = MaterialTheme.typography.bodySmall, color = StudioEmerald)
                                        }
                                    }
                                    OutlinedButton(onClick = {
                                        audioPicker.launch(arrayOf("audio/mpeg", "audio/wav", "audio/mp4", "audio/*"))
                                    }) {
                                        Text("Replace")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        ExportVideoDialog(
            initialAspect = project.aspectRatio,
            exportState = exportState,
            supports4K = supports4K,
            onDismiss = {
                if (!exportState.isExporting) {
                    showExportDialog = false
                    onClearExportStatus()
                }
            },
            onStartExport = { res, asp ->
                onUpdateProjectMeta(null, asp, null, null, null, null)
                onExportMp4(res, asp)
            },
            onShare = { uri ->
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "video/mp4"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(share, "Share Cartoon Video"))
            },
            onOpenDownloads = {
                showExportDialog = false
                onClearExportStatus()
                onOpenDownloads()
            },
        )
    }
}

@Composable
private fun CharacterSlotEditorCard(
    title: String,
    character: SceneCharacter,
    savedCharacters: List<CharacterEntity>,
    onChange: (SceneCharacter) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = StudioAmber)
            if (savedCharacters.isNotEmpty()) {
                Text("Swap from Library", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(savedCharacters, key = { it.id }) { entity ->
                        FilterChip(
                            selected = character.characterId == entity.id || character.name == entity.name,
                            onClick = {
                                onChange(
                                    character.copy(
                                        characterId = entity.id,
                                        type = entity.type,
                                        name = entity.name,
                                        voiceId = entity.defaultVoiceId,
                                        shirtColorHex = entity.shirtColorHex,
                                        skinColorHex = entity.skinColorHex,
                                        hairColorHex = entity.hairColorHex,
                                    )
                                )
                            },
                            label = { Text(entity.name) },
                        )
                    }
                }
            }
            OutlinedTextField(
                value = character.name,
                onValueChange = { onChange(character.copy(name = it)) },
                label = { Text("Character Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CharacterType.entries) { ct ->
                    FilterChip(
                        selected = safeCharType(character.type) == ct,
                        onClick = {
                            onChange(
                                character.copy(
                                    type = ct.name,
                                    shirtColorHex = ct.defaultShirtColor(),
                                    skinColorHex = ct.defaultSkinColor(),
                                )
                            )
                        },
                        label = { Text(ct.label) },
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CharacterMood.entries) { m ->
                    FilterChip(
                        selected = safeMood(character.mood) == m,
                        onClick = { onChange(character.copy(mood = m.name)) },
                        label = { Text(m.label) },
                    )
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(BodyAction.entries) { a ->
                    FilterChip(
                        selected = safeAction(character.action) == a,
                        onClick = { onChange(character.copy(action = a.name)) },
                        label = { Text(a.label) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ExportVideoDialog(
    initialAspect: AspectRatioOption,
    exportState: ExportUiState,
    supports4K: Boolean,
    onDismiss: () -> Unit,
    onStartExport: (ResolutionOption, AspectRatioOption) -> Unit,
    onShare: (Uri) -> Unit,
    onOpenDownloads: () -> Unit,
) {
    var aspect by remember { mutableStateOf(initialAspect) }
    var resolution by remember { mutableStateOf(ResolutionOption.HD_720P) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = { Text("Export MP4 Video", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (exportState.lastResult != null) {
                    val res = exportState.lastResult
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StudioEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StudioEmerald)
                                Text("MP4 Saved!", style = MaterialTheme.typography.titleSmall, color = StudioEmerald)
                            }
                            Text("${res.width}×${res.height} • ${formatDurationMs(res.durationMs)} • ${formatFileSize(res.sizeBytes)}", style = MaterialTheme.typography.bodySmall, color = Color.White)
                            Text("Location: Movies/AICartoonStudio/${res.fileName}", style = MaterialTheme.typography.bodySmall, color = StudioTextMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                                OutlinedButton(onClick = { onShare(res.uri) }, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Share")
                                }
                                Button(
                                    onClick = onOpenDownloads,
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = StudioEmeraldDark),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("View")
                                }
                            }
                        }
                    }
                } else if (exportState.isExporting) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(exportState.stageLabel, style = MaterialTheme.typography.bodyMedium, color = StudioCyan)
                        LinearProgressIndicator(
                            progress = { exportState.progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp)),
                            color = StudioViolet,
                            trackColor = StudioCard,
                        )
                        Text("${(exportState.progress * 100).toInt()}% • Encoding H.264 MP4 on device", style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                    }
                } else {
                    Text("Aspect Ratio", style = MaterialTheme.typography.labelLarge, color = StudioTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        AspectRatioOption.entries.forEach { opt ->
                            val selected = aspect == opt
                            Surface(
                                modifier = Modifier.weight(1f).clickable { aspect = opt },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) StudioCyanContainer else StudioCard,
                                border = BorderStroke(1.dp, if (selected) StudioCyan else MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(opt.ratioText, style = MaterialTheme.typography.titleSmall, color = if (selected) StudioCyan else Color.White)
                                    Text(opt.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                                }
                            }
                        }
                    }
                    Text("Resolution Quality", style = MaterialTheme.typography.labelLarge, color = StudioTextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        ResolutionOption.entries.forEach { opt ->
                            val selected = resolution == opt
                            Surface(
                                modifier = Modifier.weight(1f).clickable { resolution = opt },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) StudioCyanContainer else StudioCard,
                                border = BorderStroke(1.dp, if (selected) StudioCyan else MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(opt.badge, style = MaterialTheme.typography.titleSmall, color = if (selected) StudioCyan else Color.White)
                                    Text(
                                        if (opt == ResolutionOption.UHD_4K && !supports4K) "1080p cap" else opt.label.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioTextMuted,
                                    )
                                }
                            }
                        }
                    }
                    if (exportState.error != null) {
                        Text(exportState.error, style = MaterialTheme.typography.bodySmall, color = StudioCoral)
                    }
                }
            }
        },
        confirmButton = {
            if (!exportState.isExporting && exportState.lastResult == null) {
                Button(
                    onClick = { onStartExport(resolution, aspect) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioViolet, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_export_button"),
                ) {
                    Text("Render & Save MP4")
                }
            }
        },
        dismissButton = {
            if (!exportState.isExporting) {
                TextButton(onClick = onDismiss) { Text("Close", color = StudioTextMuted) }
            }
        },
    )
}
