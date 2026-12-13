package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.AspectRatioOption
import com.example.data.CreationMode
import com.example.data.SeedData
import com.example.data.VoiceProfile
import com.example.ui.GenerationUiState
import com.example.ui.components.AiNoticeBanner
import com.example.ui.components.formatDurationMs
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

@Composable
fun CreateWizardScreen(
    mode: CreationMode,
    defaultLanguage: AppLanguage,
    defaultAspect: AspectRatioOption,
    selectedVoiceId: String,
    generationState: GenerationUiState,
    aiNoticeText: String,
    onModeChange: (CreationMode) -> Unit,
    onReadAudioMeta: (Uri) -> Pair<String, Long>,
    onPreviewVoice: (VoiceProfile) -> Unit,
    onGenerateScriptVideo: (
        title: String,
        script: String,
        language: AppLanguage,
        mode: CreationMode,
        aspect: AspectRatioOption,
        voiceId: String,
        audioUri: String?,
        audioName: String?,
        audioDurationMs: Long,
    ) -> Unit,
    onGenerateAdVideo: (
        brandName: String,
        productDetails: String,
        customScript: String,
        ctaText: String,
        durationSec: Int,
        language: AppLanguage,
        aspect: AspectRatioOption,
        voiceId: String,
        audioUri: String?,
        audioName: String?,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    var language by remember { mutableStateOf(defaultLanguage) }
    var aspectRatio by remember { mutableStateOf(defaultAspect) }
    var title by remember { mutableStateOf("") }
    var scriptText by remember {
        mutableStateOf(
            when (defaultLanguage) {
                AppLanguage.BENGALI -> "খোকন: আরে মিনা! দেখো আজকে আমাদের গ্রামের আকাশটা কত সুন্দর!\nমিনা: হ্যাঁ খোকন! চলো আজ নদীর ঘাটে নৌকায় ঘুরে আসি!\nখোকন: ওরে বাবা! ওখানে রোবো-১ আমাদের জন্য অপেক্ষা করছে!"
                AppLanguage.HINDI -> "राजू: नमस्ते मीना! आज हमारे गाँव की सुबह कितनी प्यारी है!\nमीना: हाँ राजू! चलो आज नदी के किनारे घूमने चलते हैं!"
                AppLanguage.ENGLISH -> "Leo: Hey Maya! Look how bright our village looks today!\nMaya: Yes Leo! Let us visit the river ghat and say hello to Grandpa!\nLeo: Whoa! Robo-1 is waiting near the corner shop!"
            }
        )
    }
    var chosenVoiceId by remember { mutableStateOf(selectedVoiceId) }

    // Audio upload state (zero-permission SAF OpenDocument)
    var audioUri by remember { mutableStateOf<Uri?>(null) }
    var audioFileName by remember { mutableStateOf<String?>(null) }
    var audioDurationMs by remember { mutableStateOf(0L) }

    // Ad mode fields
    var brandName by remember { mutableStateOf("") }
    var productDetails by remember { mutableStateOf("") }
    var ctaText by remember { mutableStateOf("ORDER NOW") }
    var adDurationSec by remember { mutableFloatStateOf(15f) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val (name, dur) = onReadAudioMeta(uri)
            audioUri = uri
            audioFileName = name
            audioDurationMs = dur
        }
    }

    val matchingVoices = remember(language) {
        SeedData.voiceLibrary.filter { it.language == language }
            .ifEmpty { SeedData.voiceLibrary.take(4) }
    }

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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Create Cartoon Video",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                )
                Text(
                    text = "Choose a workflow, pick Bengali, English, or Hindi, and auto-build animated scenes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextMuted,
                )
            }
        }

        // Mode switcher
        item {
            val modes = CreationMode.entries
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                modes.forEachIndexed { idx, item ->
                    val label = when (item) {
                        CreationMode.AUDIO_SCRIPT -> "Audio+Script"
                        CreationMode.SCRIPT_ONLY -> "Script"
                        CreationMode.ADVERTISEMENT -> "Ad Video"
                    }
                    SegmentedButton(
                        selected = mode == item,
                        onClick = { onModeChange(item) },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = modes.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = StudioCyanContainer,
                            activeContentColor = StudioCyan,
                            inactiveContainerColor = StudioSurface,
                            inactiveContentColor = StudioTextSecondary,
                        ),
                        modifier = Modifier.testTag("create_mode_${item.name.lowercase()}"),
                    ) {
                        Text(label, maxLines = 1, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Honest Firebase/AI notice
        item {
            AiNoticeBanner(text = aiNoticeText)
        }

        // Language selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Video Language", style = MaterialTheme.typography.titleSmall, color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = language == lang,
                            onClick = {
                                language = lang
                                val nextVoice = SeedData.voiceLibrary.firstOrNull { it.language == lang }
                                if (nextVoice != null) chosenVoiceId = nextVoice.id
                            },
                            label = { Text(lang.nativeName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioCyanContainer,
                                selectedLabelColor = StudioCyan,
                                containerColor = StudioSurface,
                                labelColor = StudioTextSecondary,
                            ),
                            modifier = Modifier.testTag("lang_chip_${lang.code}"),
                        )
                    }
                }
            }
        }

        // Mode A or C optional Audio Upload card
        if (mode == CreationMode.AUDIO_SCRIPT || mode == CreationMode.ADVERTISEMENT) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = StudioSurface),
                    border = BorderStroke(1.dp, if (audioUri != null) StudioEmerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = StudioCyan)
                            Text(
                                text = if (mode == CreationMode.AUDIO_SCRIPT) "Upload Voiceover (MP3 / WAV / M4A)" else "Optional Voiceover Audio",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                            )
                        }
                        if (audioUri == null) {
                            OutlinedButton(
                                onClick = {
                                    audioPicker.launch(arrayOf("audio/mpeg", "audio/wav", "audio/x-wav", "audio/mp4", "audio/x-m4a", "audio/*"))
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upload_audio_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.6f)),
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = StudioCyan)
                                Spacer(Modifier.width(8.dp))
                                Text("Choose Audio File", color = StudioCyan)
                            }
                        } else {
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
                                    Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = StudioEmerald)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(audioFileName ?: "Audio attached", style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1)
                                        Text(
                                            text = if (audioDurationMs > 0L) "Duration: ${formatDurationMs(audioDurationMs)} • Ready to sync" else "Ready to sync",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StudioEmerald,
                                        )
                                    }
                                    IconButton(onClick = {
                                        audioUri = null
                                        audioFileName = null
                                        audioDurationMs = 0L
                                    }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove audio", tint = StudioTextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Inputs by Mode
        if (mode == CreationMode.ADVERTISEMENT) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = brandName,
                        onValueChange = { brandName = it },
                        label = { Text("Business / Brand Name") },
                        placeholder = { Text("e.g., Fresh Sip Mango") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("ad_brand_input"),
                    )
                    OutlinedTextField(
                        value = productDetails,
                        onValueChange = { productDetails = it },
                        label = { Text("Product or Service Details") },
                        placeholder = { Text("Key benefits, offer, or discount...") },
                        minLines = 2,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("ad_product_input"),
                    )
                    OutlinedTextField(
                        value = scriptText,
                        onValueChange = { scriptText = it },
                        label = { Text("Opening Hook / Custom Ad Script (Optional)") },
                        minLines = 2,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("ad_script_input"),
                    )
                    OutlinedTextField(
                        value = ctaText,
                        onValueChange = { ctaText = it },
                        label = { Text("Call-to-Action Button Text") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("ad_cta_input"),
                    )
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Preferred Ad Duration", style = MaterialTheme.typography.bodyMedium, color = StudioTextSecondary)
                            Text("${adDurationSec.toInt()}s", style = MaterialTheme.typography.labelLarge, color = StudioAmber)
                        }
                        Slider(
                            value = adDurationSec,
                            onValueChange = { adDurationSec = it },
                            valueRange = 10f..45f,
                            steps = 6,
                            colors = SliderDefaults.colors(thumbColor = StudioAmber, activeTrackColor = StudioAmber),
                        )
                    }
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Project Title (Optional)") },
                        placeholder = { Text("e.g., Village Shop Adventure") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("project_title_input"),
                    )
                    OutlinedTextField(
                        value = scriptText,
                        onValueChange = { scriptText = it },
                        label = { Text("Story / Dialogue Script") },
                        placeholder = { Text("Put one dialogue line per sentence or 'Name: Dialogue'") },
                        minLines = 5,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("script_input"),
                    )
                    Text(
                        text = "Tip: Write each scene on a new line. Keywords like village, river, school, shop, night, or room automatically select matching backgrounds.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextMuted,
                    )
                }
            }
        }

        // Aspect ratio selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Video Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = Color.White)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AspectRatioOption.entries.forEach { opt ->
                        val selected = aspectRatio == opt
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { aspectRatio = opt }
                                .testTag("aspect_${opt.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) StudioCyanContainer else StudioSurface,
                            border = BorderStroke(1.dp, if (selected) StudioCyan else MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(opt.ratioText, style = MaterialTheme.typography.titleSmall, color = if (selected) StudioCyan else Color.White)
                                Text(opt.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall, color = StudioTextMuted)
                            }
                        }
                    }
                }
            }
        }

        // Voice selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Default Narrator / Lead Voice", style = MaterialTheme.typography.titleSmall, color = Color.White)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(matchingVoices, key = { it.id }) { voice ->
                        val isSelected = chosenVoiceId == voice.id
                        Surface(
                            modifier = Modifier.clickable { chosenVoiceId = voice.id },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) StudioCyanContainer else StudioSurface,
                            border = BorderStroke(1.dp, if (isSelected) StudioCyan else MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column {
                                    Text(voice.name, style = MaterialTheme.typography.labelLarge, color = if (isSelected) StudioCyan else Color.White)
                                    Text("${voice.style.label} • ${voice.language.nativeName}", style = MaterialTheme.typography.bodySmall, color = StudioTextMuted)
                                }
                                IconButton(
                                    onClick = { onPreviewVoice(voice) },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(Icons.Rounded.PlayCircle, contentDescription = "Preview voice", tint = StudioEmerald)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Progress or Error card
        if (generationState.isGenerating || generationState.error != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (generationState.error != null) StudioCoral.copy(alpha = 0.14f) else StudioSurface
                    ),
                    border = BorderStroke(1.dp, if (generationState.error != null) StudioCoral else StudioCyan.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (generationState.error != null) {
                            Text("Generation Error", style = MaterialTheme.typography.titleSmall, color = StudioCoral)
                            Text(generationState.error, style = MaterialTheme.typography.bodySmall, color = Color.White)
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(generationState.stepLabel, style = MaterialTheme.typography.bodyMedium, color = StudioCyan)
                                Text("${(generationState.progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                            LinearProgressIndicator(
                                progress = { generationState.progress },
                                modifier = Modifier.fillMaxWidth().height(8.dp),
                                color = StudioCyan,
                                trackColor = StudioCard,
                            )
                        }
                    }
                }
            }
        }

        // Generate CTA button
        item {
            Button(
                onClick = {
                    if (mode == CreationMode.ADVERTISEMENT) {
                        onGenerateAdVideo(
                            brandName,
                            productDetails,
                            scriptText,
                            ctaText,
                            adDurationSec.toInt(),
                            language,
                            aspectRatio,
                            chosenVoiceId,
                            audioUri?.toString(),
                            audioFileName,
                        )
                    } else {
                        onGenerateScriptVideo(
                            title,
                            scriptText,
                            language,
                            mode,
                            aspectRatio,
                            chosenVoiceId,
                            audioUri?.toString(),
                            audioFileName,
                            audioDurationMs,
                        )
                    }
                },
                enabled = !generationState.isGenerating,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioCyan,
                    contentColor = StudioCyanDark,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("generate_video_button"),
            ) {
                Icon(
                    imageVector = when (mode) {
                        CreationMode.AUDIO_SCRIPT -> Icons.Rounded.GraphicEq
                        CreationMode.SCRIPT_ONLY -> Icons.Rounded.MovieCreation
                        CreationMode.ADVERTISEMENT -> Icons.Rounded.Campaign
                    },
                    contentDescription = null,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (generationState.isGenerating) "Generating Scenes…" else "Generate Animated Cartoon",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
