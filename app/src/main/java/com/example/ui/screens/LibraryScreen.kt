package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.BackgroundTheme
import com.example.data.BodyAction
import com.example.data.CharacterMood
import com.example.data.CharacterType
import com.example.data.SceneCharacter
import com.example.data.SeedData
import com.example.data.VideoTemplate
import com.example.data.VoiceCategory
import com.example.data.VoiceProfile
import com.example.data.VoiceStyle
import com.example.data.defaultShirtColor
import com.example.data.defaultSkinColor
import com.example.data.local.CharacterEntity
import com.example.engine.CartoonRenderer
import com.example.ui.LibraryTab
import com.example.ui.components.CharacterPortraitView
import com.example.ui.components.ColorSwatchRow
import com.example.ui.components.StudioBadgePill
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioCyanDark
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet
import java.util.UUID

@Composable
fun LibraryScreen(
    tab: LibraryTab,
    renderer: CartoonRenderer,
    selectedVoiceId: String,
    characters: List<CharacterEntity>,
    onTabChange: (LibraryTab) -> Unit,
    onSelectVoice: (String) -> Unit,
    onPreviewVoice: (VoiceProfile) -> Unit,
    onSaveCharacter: (CharacterEntity) -> Unit,
    onDeleteCharacter: (String) -> Unit,
    onUseBackground: (BackgroundTheme) -> Unit,
    onLoadTemplate: (VideoTemplate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateCharDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Studio Libraries",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
                val tabs = LibraryTab.entries
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, item ->
                        SegmentedButton(
                            selected = tab == item,
                            onClick = { onTabChange(item) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = StudioCyanContainer,
                                activeContentColor = StudioCyan,
                                inactiveContainerColor = StudioSurface,
                                inactiveContentColor = StudioTextSecondary,
                            ),
                            modifier = Modifier.testTag("lib_tab_${item.name.lowercase()}"),
                        ) {
                            Text(
                                text = when (item) {
                                    LibraryTab.BACKGROUNDS -> "Scenes"
                                    else -> item.label
                                },
                                maxLines = 1,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            when (tab) {
                LibraryTab.VOICES -> VoiceLibraryTab(
                    selectedVoiceId = selectedVoiceId,
                    onSelectVoice = onSelectVoice,
                    onPreviewVoice = onPreviewVoice,
                )
                LibraryTab.CHARACTERS -> CharacterLibraryTab(
                    renderer = renderer,
                    characters = characters,
                    onDeleteCharacter = onDeleteCharacter,
                )
                LibraryTab.BACKGROUNDS -> BackgroundLibraryTab(
                    onUseBackground = onUseBackground,
                )
                LibraryTab.TEMPLATES -> TemplatesLibraryTab(
                    onLoadTemplate = onLoadTemplate,
                )
            }
        }

        if (tab == LibraryTab.CHARACTERS) {
            FloatingActionButton(
                onClick = { showCreateCharDialog = true },
                containerColor = StudioCyan,
                contentColor = StudioCyanDark,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("create_character_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create custom character")
            }
        }
    }

    if (showCreateCharDialog) {
        CreateCharacterDialog(
            renderer = renderer,
            onDismiss = { showCreateCharDialog = false },
            onSave = { entity ->
                onSaveCharacter(entity)
                showCreateCharDialog = false
            },
        )
    }
}

@Composable
private fun VoiceLibraryTab(
    selectedVoiceId: String,
    onSelectVoice: (String) -> Unit,
    onPreviewVoice: (VoiceProfile) -> Unit,
) {
    var categoryFilter by remember { mutableStateOf<VoiceCategory?>(null) }
    var styleFilter by remember { mutableStateOf<VoiceStyle?>(null) }

    val filtered = remember(categoryFilter, styleFilter) {
        SeedData.voiceLibrary.filter { v ->
            (categoryFilter == null || v.category == categoryFilter) &&
                (styleFilter == null || v.style == styleFilter)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = categoryFilter == null,
                            onClick = { categoryFilter = null },
                            label = { Text("All Categories") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioCyanContainer, selectedLabelColor = StudioCyan),
                        )
                    }
                    items(VoiceCategory.entries) { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioCyanContainer, selectedLabelColor = StudioCyan),
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(VoiceStyle.entries) { style ->
                        FilterChip(
                            selected = styleFilter == style,
                            onClick = { styleFilter = if (styleFilter == style) null else style },
                            label = { Text(style.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = StudioAmber.copy(alpha = 0.2f), selectedLabelColor = StudioAmber),
                        )
                    }
                }
            }
        }
        items(filtered, key = { it.id }) { voice ->
            val selected = voice.id == selectedVoiceId
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectVoice(voice.id) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, if (selected) StudioCyan else MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (selected) StudioCyanContainer else StudioCard,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = if (selected) StudioCyan else StudioTextSecondary,
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(voice.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(
                            text = "${voice.category.label} • ${voice.style.label} • ${voice.language.nativeName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextMuted,
                        )
                        Text(
                            text = "\"${voice.sampleText}\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = StudioEmerald.copy(alpha = 0.16f),
                        modifier = Modifier
                            .size(44.dp)
                            .clickable { onPreviewVoice(voice) }
                            .testTag("preview_voice_${voice.id}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview ${voice.name}", tint = StudioEmerald)
                        }
                    }
                }
            }
        }
        item {
            Text(
                text = "Uses licensed on-device Text-to-Speech voices with custom pitch & cadence shaping. Does not clone real people's voices.",
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextMuted,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
private fun CharacterLibraryTab(
    renderer: CartoonRenderer,
    characters: List<CharacterEntity>,
    onDeleteCharacter: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(characters.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { entity ->
                    val previewChar = SceneCharacter(
                        characterId = entity.id,
                        type = entity.type,
                        name = entity.name,
                        mood = entity.defaultMood,
                        action = entity.defaultAction,
                        voiceId = entity.defaultVoiceId,
                        shirtColorHex = entity.shirtColorHex,
                        skinColorHex = entity.skinColorHex,
                        hairColorHex = entity.hairColorHex,
                    )
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = StudioSurface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                CharacterPortraitView(
                                    renderer = renderer,
                                    character = previewChar,
                                    sizeDp = 96.dp,
                                    modifier = Modifier.align(Alignment.Center),
                                )
                                IconButton(
                                    onClick = { onDeleteCharacter(entity.id) },
                                    modifier = Modifier.align(Alignment.TopEnd).size(32.dp),
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete ${entity.name}", tint = StudioCoral.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(entity.name, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = entity.type.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextMuted,
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun BackgroundLibraryTab(
    onUseBackground: (BackgroundTheme) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(BackgroundTheme.entries) { bg ->
            val resId = when (bg) {
                BackgroundTheme.VILLAGE -> R.drawable.img_bg_village
                BackgroundTheme.RIVER -> R.drawable.img_bg_river
                BackgroundTheme.SCHOOL -> R.drawable.img_bg_school
                else -> null
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onUseBackground(bg) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.height(112.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(150.dp)
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    when (bg) {
                                        BackgroundTheme.SHOP -> listOf(Color(0xFFF59E0B), Color(0xFFEF4444))
                                        BackgroundTheme.CITY_NIGHT -> listOf(Color(0xFF0F172A), Color(0xFF4F46E5))
                                        BackgroundTheme.ROOM -> listOf(Color(0xFFFDE68A), Color(0xFFB45309))
                                        else -> listOf(Color(0xFF38BDF8), Color(0xFF22C55E))
                                    }
                                )
                            )
                    ) {
                        if (resId != null) {
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = bg.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = bg.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(bg.label, style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text("${bg.bnLabel} • ${bg.hiLabel}", style = MaterialTheme.typography.bodySmall, color = StudioTextMuted)
                        Spacer(Modifier.height(2.dp))
                        StudioBadgePill(
                            text = if (resId != null) "ART + ANIMATED" else "PROCEDURAL 2D",
                            containerColor = StudioCard,
                            contentColor = if (resId != null) StudioEmerald else StudioCyan,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplatesLibraryTab(
    onLoadTemplate: (VideoTemplate) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(SeedData.demoTemplates, key = { it.id }) { tpl ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLoadTemplate(tpl) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            StudioBadgePill(tpl.category.uppercase(), contentColor = StudioViolet)
                            StudioBadgePill(tpl.aspectRatio.ratioText, contentColor = StudioCyan)
                        }
                        Text(tpl.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = StudioTextMuted)
                    }
                    Button(
                        onClick = { onLoadTemplate(tpl) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = StudioCyanDark),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Use", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateCharacterDialog(
    renderer: CartoonRenderer,
    onDismiss: () -> Unit,
    onSave: (CharacterEntity) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(CharacterType.BOY) }
    var mood by remember { mutableStateOf(CharacterMood.HAPPY) }
    var shirtColor by remember { mutableLongStateOf(CharacterType.BOY.defaultShirtColor()) }
    var skinColor by remember { mutableLongStateOf(CharacterType.BOY.defaultSkinColor()) }
    var hairColor by remember { mutableLongStateOf(0xFF1E293B) }

    val shirtPalette = listOf(0xFFF97316, 0xFFEC4899, 0xFF38BDF8, 0xFF22C55E, 0xFFA855F7, 0xFFF59E0B, 0xFFEF4444, 0xFF334155)
    val skinPalette = listOf(0xFFFFEDD5, 0xFFFED7AA, 0xFFFDE68A, 0xFFD9A066, 0xFF8D5524, 0xFF94A3B8)
    val hairPalette = listOf(0xFF1E293B, 0xFF451A03, 0xFFF8FAFC, 0xFF991B1B, 0xFF38BDF8, 0xFF7E22CE)

    val preview = SceneCharacter(
        type = type.name,
        name = name.ifBlank { type.label },
        mood = mood.name,
        shirtColorHex = shirtColor,
        skinColorHex = skinColor,
        hairColorHex = hairColor,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        title = { Text("Create Custom Character", color = Color.White) },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().height(380.dp),
            ) {
                item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CharacterPortraitView(renderer = renderer, character = preview, sizeDp = 110.dp)
                    }
                }
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Character Name") },
                        placeholder = { Text("e.g., Roni / রাজু") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item {
                    Text("Character Type", style = MaterialTheme.typography.labelLarge, color = StudioTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CharacterType.entries) { ct ->
                            FilterChip(
                                selected = type == ct,
                                onClick = {
                                    type = ct
                                    shirtColor = ct.defaultShirtColor()
                                    skinColor = ct.defaultSkinColor()
                                },
                                label = { Text(ct.label) },
                            )
                        }
                    }
                }
                item {
                    Text("Outfit Color", style = MaterialTheme.typography.labelLarge, color = StudioTextSecondary)
                    ColorSwatchRow(shirtPalette, shirtColor, onSelect = { shirtColor = it })
                }
                item {
                    Text("Skin / Frame Tone", style = MaterialTheme.typography.labelLarge, color = StudioTextSecondary)
                    ColorSwatchRow(skinPalette, skinColor, onSelect = { skinColor = it })
                }
                item {
                    Text("Hair / Accent Color", style = MaterialTheme.typography.labelLarge, color = StudioTextSecondary)
                    ColorSwatchRow(hairPalette, hairColor, onSelect = { hairColor = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val entity = CharacterEntity(
                        id = "char_${UUID.randomUUID().toString().take(8)}",
                        name = name.trim().ifBlank { type.label },
                        type = type.name,
                        language = AppLanguage.BENGALI.name,
                        defaultMood = mood.name,
                        defaultAction = BodyAction.TALK.name,
                        defaultVoiceId = SeedData.voiceLibrary.first().id,
                        shirtColorHex = shirtColor,
                        skinColorHex = skinColor,
                        hairColorHex = hairColor,
                    )
                    onSave(entity)
                },
                colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = StudioCyanDark),
            ) {
                Text("Save Character")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = StudioTextMuted) }
        },
    )
}
