package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AspectRatioOption
import com.example.data.CartoonScene
import com.example.data.SceneCharacter
import com.example.engine.CartoonRenderer
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextSecondary

@Composable
fun CartoonStageView(
    renderer: CartoonRenderer,
    scene: CartoonScene,
    aspectRatio: AspectRatioOption,
    isPlaying: Boolean,
    elapsedInSceneSec: Float,
    globalTimeSec: Float,
    talkAmplitude: Float,
    showSubtitles: Boolean,
    overlayText: String,
    modifier: Modifier = Modifier,
) {
    // Gentle idle clock so clouds/birds/blinking stay alive even when paused
    var idleTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            var startNanos = -1L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (startNanos < 0L) startNanos = frameNanos
                    idleTime = (frameNanos - startNanos) / 1_000_000_000f
                }
            }
        }
    }

    val ratio = when (aspectRatio) {
        AspectRatioOption.LANDSCAPE_16_9 -> 16f / 9f
        AspectRatioOption.PORTRAIT_9_16 -> 9f / 16f
        AspectRatioOption.SQUARE_1_1 -> 1f
    }

    val effectiveTime = if (isPlaying) globalTimeSec else idleTime

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black)
            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .then(
                    if (aspectRatio == AspectRatioOption.PORTRAIT_9_16) {
                        Modifier
                            .fillMaxWidth(0.58f)
                            .aspectRatio(ratio)
                    } else if (aspectRatio == AspectRatioOption.SQUARE_1_1) {
                        Modifier
                            .fillMaxWidth(0.78f)
                            .aspectRatio(ratio)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(ratio)
                    }
                )
        ) {
            drawIntoCanvas { canvas ->
                renderer.renderFrame(
                    canvas = canvas.nativeCanvas,
                    width = size.width.toInt().coerceAtLeast(1),
                    height = size.height.toInt().coerceAtLeast(1),
                    scene = scene,
                    elapsedInSceneSec = elapsedInSceneSec,
                    totalTimeSec = effectiveTime,
                    isPlaying = isPlaying,
                    talkLevel = talkAmplitude,
                    showSubtitles = showSubtitles,
                    overlayText = overlayText,
                )
            }
        }

        if (isPlaying) {
            Surface(
                shape = CircleShape,
                color = StudioCoral.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    Text(
                        text = "PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
fun CharacterPortraitView(
    renderer: CartoonRenderer,
    character: SceneCharacter,
    sizeDp: Dp = 76.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
    ) {
        drawIntoCanvas { canvas ->
            renderer.renderCharacterPortrait(
                canvas = canvas.nativeCanvas,
                width = size.width.toInt().coerceAtLeast(1),
                height = size.height.toInt().coerceAtLeast(1),
                char = character,
                t = 0f,
            )
        }
    }
}

@Composable
fun AiNoticeBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = StudioCyanContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "AI mode notice",
                tint = StudioCyan,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = StudioTextSecondary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
fun StudioSectionHeader(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
        )
        if (actionText != null && onActionClick != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                color = StudioCyan,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun StudioBadgePill(
    text: String,
    containerColor: Color = StudioCard,
    contentColor: Color = StudioAmber,
    icon: Boolean = false,
) {
    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, contentColor.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(12.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
            )
        }
    }
}

@Composable
fun ColorSwatchRow(
    colors: List<Long>,
    selectedColor: Long,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(colors) { hex ->
            val isSelected = hex == selectedColor
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(
                        width = if (isSelected) 3.dp else 1.5.dp,
                        color = if (isSelected) Color.White else StudioTextMuted.copy(alpha = 0.4f),
                        shape = CircleShape,
                    )
                    .clickable { onSelect(hex) },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected color",
                        tint = if (hex == 0xFFE2E8F0L || hex == 0xFFFDE68AL || hex == 0xFFFED7AAL || hex == 0xFFFFEDD5L || hex == 0xFFF8FAFCL) {
                            Color(0xFF0F172A)
                        } else Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

fun formatDurationSec(sec: Float): String {
    val total = sec.toInt().coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return if (m > 0) "${m}m ${s.toString().padStart(2, '0')}s" else "${s}s"
}

fun formatDurationMs(ms: Long): String = formatDurationSec(ms / 1000f)

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024f
    return if (kb < 1024f) "${kb.toInt()} KB" else String.format("%.1f MB", kb / 1024f)
}
