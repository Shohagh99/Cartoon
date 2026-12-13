package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.local.ExportedVideoEntity
import com.example.data.local.ProjectEntity
import com.example.ui.ProjectsTab
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatDurationSec
import com.example.ui.components.formatFileSize
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextSecondary

@Composable
fun ProjectsScreen(
    tab: ProjectsTab,
    projects: List<ProjectEntity>,
    downloads: List<ExportedVideoEntity>,
    onTabChange: (ProjectsTab) -> Unit,
    onOpenProject: (ProjectEntity) -> Unit,
    onDuplicateProject: (ProjectEntity) -> Unit,
    onDeleteProject: (String) -> Unit,
    onDeleteDownload: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var previewVideo by remember { mutableStateOf<ExportedVideoEntity?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Projects & Downloads", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            val tabs = ProjectsTab.entries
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
                        modifier = Modifier.testTag("projects_tab_${item.name.lowercase()}"),
                    ) {
                        Text(item.label)
                    }
                }
            }
        }

        if (tab == ProjectsTab.PROJECTS) {
            if (projects.isEmpty()) {
                EmptyLibraryState(
                    icon = Icons.Rounded.FolderOpen,
                    title = "No saved projects yet",
                    tip = "Generate a cartoon from a script or open a template in the Editor to save projects locally.",
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(projects, key = { it.id }) { proj ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenProject(proj) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = StudioSurface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = StudioCard,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Movie, contentDescription = null, tint = StudioCyan)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(proj.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${proj.sceneCount} scenes • ${formatDurationSec(proj.totalDurationSec)} • ${proj.aspectRatio.replace("_", " ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioTextMuted,
                                    )
                                }
                                IconButton(onClick = { onDuplicateProject(proj) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate", tint = StudioTextSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteProject(proj.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StudioCoral.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (downloads.isEmpty()) {
                EmptyLibraryState(
                    icon = Icons.Rounded.DownloadDone,
                    title = "No exported MP4 videos",
                    tip = "Open the Studio Editor and tap Export MP4 to render & save HD videos directly to your device.",
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(downloads, key = { it.id }) { vid ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { previewVideo = vid },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = StudioSurface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = StudioEmerald.copy(alpha = 0.16f),
                                    modifier = Modifier.size(46.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview video", tint = StudioEmerald)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(vid.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${vid.resolution.replace("_", " ")} • ${formatDurationMs(vid.durationMs)} • ${formatFileSize(vid.sizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioAmber,
                                    )
                                    Text(vid.fileName, style = MaterialTheme.typography.labelSmall, color = StudioTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = {
                                    runCatching {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "video/mp4"
                                            putExtra(Intent.EXTRA_STREAM, Uri.parse(vid.fileUri))
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share MP4"))
                                    }
                                }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share MP4", tint = StudioCyan, modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { onDeleteDownload(vid.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = StudioCoral.copy(alpha = 0.85f), modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (previewVideo != null) {
        val vid = previewVideo!!
        AlertDialog(
            onDismissRequest = { previewVideo = null },
            containerColor = StudioSurface,
            title = { Text(vid.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val mc = MediaController(ctx)
                            mc.setAnchorView(this)
                            setMediaController(mc)
                            setVideoURI(Uri.parse(vid.fileUri))
                            setOnPreparedListener { start() }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                )
            },
            confirmButton = {
                TextButton(onClick = { previewVideo = null }) {
                    Text("Done", color = StudioCyan)
                }
            },
        )
    }
}

@Composable
private fun EmptyLibraryState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    tip: String,
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = StudioCard,
                modifier = Modifier.size(64.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(32.dp))
                }
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(tip, style = MaterialTheme.typography.bodySmall, color = StudioTextMuted)
        }
    }
}
