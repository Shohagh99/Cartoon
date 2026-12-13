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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BackgroundTheme
import com.example.data.CreationMode
import com.example.data.SeedData
import com.example.data.VideoTemplate
import com.example.data.local.ProjectEntity
import com.example.ui.LibraryTab
import com.example.ui.ProjectsTab
import com.example.ui.components.AiNoticeBanner
import com.example.ui.components.StudioBadgePill
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.formatDurationSec
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanDark
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioEmeraldContainer
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioViolet

@Composable
fun DashboardScreen(
    projects: List<ProjectEntity>,
    characterCount: Int,
    exportCount: Int,
    aiNoticeText: String,
    onCreateMode: (CreationMode) -> Unit,
    onOpenEditor: () -> Unit,
    onLoadTemplate: (VideoTemplate) -> Unit,
    onOpenProject: (ProjectEntity) -> Unit,
    onOpenLibrary: (LibraryTab) -> Unit,
    onOpenProjects: (ProjectsTab) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "AI Cartoon Studio",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        StudioBadgePill(
                            text = "BN • EN • HI",
                            containerColor = StudioEmeraldContainer,
                            contentColor = StudioEmerald,
                        )
                    }
                    Text(
                        text = "2D Animation, Lip Sync & MP4 Creator",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextMuted,
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("dashboard_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = StudioTextSecondary,
                    )
                }
            }
        }

        // Hero Studio Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(212.dp)
                    .clickable(onClick = onOpenEditor)
                    .testTag("hero_studio_card"),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.35f)),
                colors = CardDefaults.cardColors(containerColor = StudioSurface),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_studio),
                        contentDescription = "AI Cartoon Video Studio hero artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        StudioBg.copy(alpha = 0.45f),
                                        StudioBg.copy(alpha = 0.96f),
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudioBadgePill(
                            text = "LIVE CANVAS ENGINE",
                            containerColor = StudioBg.copy(alpha = 0.8f),
                            contentColor = StudioCyan,
                            icon = true,
                        )
                        Text(
                            text = "Turn stories & audio into animated cartoons",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 2,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onCreateMode(CreationMode.SCRIPT_ONLY) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StudioCyan,
                                    contentColor = StudioCyanDark,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("hero_create_button"),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Create New Video", fontWeight = FontWeight.Bold)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioCard.copy(alpha = 0.9f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .clickable(onClick = onOpenEditor)
                                    .testTag("hero_open_editor_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(18.dp))
                                    Text("Studio", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Honest notice for cloud AI status (Firebase declined)
        item {
            AiNoticeBanner(text = aiNoticeText)
        }

        // 3 Creation Modes
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StudioSectionHeader(title = "Create Video Modes")
                CreateModeCard(
                    icon = Icons.Rounded.GraphicEq,
                    accent = StudioCyan,
                    title = "Audio + Script to Cartoon",
                    subtitle = "Upload MP3, WAV or M4A voiceover & auto-sync animated scenes",
                    badge = "MODE A",
                    testTag = "mode_audio_script_card",
                    onClick = { onCreateMode(CreationMode.AUDIO_SCRIPT) },
                )
                CreateModeCard(
                    icon = Icons.Rounded.MovieCreation,
                    accent = StudioEmerald,
                    title = "Script to Cartoon Video",
                    subtitle = "Paste Bengali, English or Hindi script — generate cast & lip sync",
                    badge = "MODE B",
                    testTag = "mode_script_only_card",
                    onClick = { onCreateMode(CreationMode.SCRIPT_ONLY) },
                )
                CreateModeCard(
                    icon = Icons.Rounded.Campaign,
                    accent = StudioAmber,
                    title = "Business Advertisement Generator",
                    subtitle = "Create promo reels with product showcase & animated CTA screen",
                    badge = "MODE C",
                    testTag = "mode_ad_card",
                    onClick = { onCreateMode(CreationMode.ADVERTISEMENT) },
                )
            }
        }

        // Quick Studio Libraries Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StudioSectionHeader(title = "Studio Libraries")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickLibraryTile(
                        icon = Icons.Rounded.RecordVoiceOver,
                        accent = StudioCyan,
                        title = "Voices",
                        subtitle = "${SeedData.voiceLibrary.size} profiles",
                        modifier = Modifier.weight(1f).testTag("tile_voices"),
                        onClick = { onOpenLibrary(LibraryTab.VOICES) },
                    )
                    QuickLibraryTile(
                        icon = Icons.Rounded.Groups,
                        accent = StudioViolet,
                        title = "Characters",
                        subtitle = "$characterCount saved",
                        modifier = Modifier.weight(1f).testTag("tile_characters"),
                        onClick = { onOpenLibrary(LibraryTab.CHARACTERS) },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickLibraryTile(
                        icon = Icons.Rounded.Landscape,
                        accent = StudioEmerald,
                        title = "Backgrounds",
                        subtitle = "${BackgroundTheme.entries.size} scenes",
                        modifier = Modifier.weight(1f).testTag("tile_backgrounds"),
                        onClick = { onOpenLibrary(LibraryTab.BACKGROUNDS) },
                    )
                    QuickLibraryTile(
                        icon = Icons.Rounded.DownloadDone,
                        accent = StudioAmber,
                        title = "Downloads",
                        subtitle = "$exportCount MP4s",
                        modifier = Modifier.weight(1f).testTag("tile_downloads"),
                        onClick = { onOpenProjects(ProjectsTab.DOWNLOADS) },
                    )
                }
            }
        }

        // Templates Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StudioSectionHeader(
                    title = "Video Templates",
                    actionText = "See all",
                    onActionClick = { onOpenLibrary(LibraryTab.TEMPLATES) },
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(SeedData.demoTemplates, key = { it.id }) { tpl ->
                        TemplatePreviewCard(
                            template = tpl,
                            onClick = { onLoadTemplate(tpl) },
                        )
                    }
                }
            }
        }

        // My Projects section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StudioSectionHeader(
                    title = "My Projects",
                    actionText = if (projects.isNotEmpty()) "View all (${projects.size})" else null,
                    onActionClick = { onOpenProjects(ProjectsTab.PROJECTS) },
                )
                if (projects.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = StudioSurface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = StudioCard,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = StudioCyan)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("No saved projects yet", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(
                                    "Pick a template above or generate scenes from your script to start animating.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioTextMuted,
                                )
                            }
                        }
                    }
                } else {
                    projects.take(3).forEach { proj ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenProject(proj) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = StudioSurface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = StudioCard,
                                    modifier = Modifier.size(46.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = StudioCyan)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = proj.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${proj.sceneCount} scenes • ${formatDurationSec(proj.totalDurationSec)} • ${proj.language.take(2)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioTextMuted,
                                    )
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Open project", tint = StudioTextMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateModeCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    badge: String,
    testTag: String,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(50.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextMuted,
                    maxLines = 2,
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = StudioTextMuted)
        }
    }
}

@Composable
private fun QuickLibraryTile(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.15f),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = StudioTextMuted)
            }
        }
    }
}

@Composable
private fun TemplatePreviewCard(
    template: VideoTemplate,
    onClick: () -> Unit,
) {
    val imageRes = when (template.previewBg) {
        BackgroundTheme.VILLAGE -> R.drawable.img_bg_village
        BackgroundTheme.RIVER -> R.drawable.img_bg_river
        BackgroundTheme.SCHOOL -> R.drawable.img_bg_school
        else -> null
    }
    Card(
        modifier = Modifier
            .width(220.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = StudioSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(
                        Brush.linearGradient(
                            if (template.previewBg == BackgroundTheme.CITY_NIGHT) {
                                listOf(Color(0xFF0F172A), Color(0xFF312E81))
                            } else {
                                listOf(Color(0xFF0EA5E9), Color(0xFF22C55E))
                            }
                        )
                    )
            ) {
                if (imageRes != null) {
                    Image(
                        painter = painterResource(id = imageRes),
                        contentDescription = template.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = StudioBg.copy(alpha = 0.82f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = "${template.aspectRatio.ratioText} • ${template.language.nativeName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = template.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${template.category} • ${template.scenes.size} scenes",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextMuted,
                )
            }
        }
    }
}
