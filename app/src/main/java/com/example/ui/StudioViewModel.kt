package com.example.ui

import android.app.Application
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.AspectRatioOption
import com.example.data.BackgroundTheme
import com.example.data.BodyAction
import com.example.data.CameraMove
import com.example.data.CartoonScene
import com.example.data.CharacterMood
import com.example.data.CharacterType
import com.example.data.CreationMode
import com.example.data.ResolutionOption
import com.example.data.SceneCharacter
import com.example.data.SeedData
import com.example.data.SfxType
import com.example.data.StudioSettings
import com.example.data.VideoTemplate
import com.example.data.VoiceProfile
import com.example.data.ai.AdBriefRequest
import com.example.data.ai.AiStudioService
import com.example.data.ai.LocalPlaceholderAiStudioService
import com.example.data.defaultNameFor
import com.example.data.defaultShirtColor
import com.example.data.defaultSkinColor
import com.example.data.local.CharacterEntity
import com.example.data.local.ExportedVideoEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.StudioRepository
import com.example.data.safeAspect
import com.example.data.safeLanguage
import com.example.data.safeMode
import com.example.data.safeSfx
import com.example.engine.AudioEngine
import com.example.engine.CartoonRenderer
import com.example.engine.ExportResult
import com.example.engine.VideoExporter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

enum class StudioDestination(val label: String) {
    HOME("Home"),
    CREATE("Create"),
    EDITOR("Editor"),
    LIBRARY("Library"),
    PROJECTS("Projects"),
    SETTINGS("Settings"),
}

enum class LibraryTab(val label: String) {
    VOICES("Voices"),
    CHARACTERS("Characters"),
    BACKGROUNDS("Backgrounds"),
    TEMPLATES("Templates"),
}

enum class ProjectsTab(val label: String) {
    PROJECTS("My Projects"),
    DOWNLOADS("Downloads"),
}

data class ActiveProjectState(
    val id: String = "proj_${UUID.randomUUID().toString().take(8)}",
    val title: String = "গ্রামের সকাল (Village Story)",
    val language: AppLanguage = AppLanguage.BENGALI,
    val mode: CreationMode = CreationMode.SCRIPT_ONLY,
    val aspectRatio: AspectRatioOption = AspectRatioOption.LANDSCAPE_16_9,
    val scenes: List<CartoonScene> = SeedData.demoTemplates.first().scenes,
    val selectedSceneIndex: Int = 0,
    val audioUri: String? = null,
    val audioFileName: String? = null,
    val audioDurationMs: Long = 0L,
    val bgmEnabled: Boolean = false,
    val bgmVolume: Float = 0.25f,
    val subtitlesEnabled: Boolean = true,
    val overlayText: String = "",
    val lastSavedAt: Long = 0L,
) {
    val selectedScene: CartoonScene
        get() = scenes.getOrElse(selectedSceneIndex.coerceIn(0, (scenes.size - 1).coerceAtLeast(0))) {
            CartoonScene(id = "default")
        }

    val totalDurationSec: Float
        get() = scenes.sumOf { (it.durationSec / it.speedMultiplier.coerceAtLeast(0.5f)).toDouble() }.toFloat()
}

data class PlaybackUiState(
    val isPlaying: Boolean = false,
    val activeSceneIndex: Int = 0,
    val elapsedInSceneSec: Float = 0f,
    val globalTimeSec: Float = 0f,
)

data class GenerationUiState(
    val isGenerating: Boolean = false,
    val stepLabel: String = "",
    val progress: Float = 0f,
    val aiNotice: String? = null,
    val error: String? = null,
)

data class ExportUiState(
    val isExporting: Boolean = false,
    val stageLabel: String = "",
    val progress: Float = 0f,
    val lastResult: ExportResult? = null,
    val error: String? = null,
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StudioRepository(application)
    private val aiService: AiStudioService = LocalPlaceholderAiStudioService()
    val renderer = CartoonRenderer(application)
    val audioEngine = AudioEngine(application)
    private val videoExporter = VideoExporter(application, renderer)

    val supports4K: Boolean = VideoExporter.supports4K()
    val aiNoticeText: String = aiService.noticeText

    val projects: StateFlow<List<ProjectEntity>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedCharacters: StateFlow<List<CharacterEntity>> = repository.characters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exportedVideos: StateFlow<List<ExportedVideoEntity>> = repository.exportedVideos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<StudioSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudioSettings())

    val talkAmplitude: StateFlow<Float> = audioEngine.talkAmplitude
    val bgmPlaying: StateFlow<Boolean> = audioEngine.bgmPlaying
    val isSpeaking: StateFlow<Boolean> = audioEngine.isSpeaking

    private val _currentDest = MutableStateFlow(StudioDestination.HOME)
    val currentDest: StateFlow<StudioDestination> = _currentDest.asStateFlow()

    private val _libraryTab = MutableStateFlow(LibraryTab.VOICES)
    val libraryTab: StateFlow<LibraryTab> = _libraryTab.asStateFlow()

    private val _projectsTab = MutableStateFlow(ProjectsTab.PROJECTS)
    val projectsTab: StateFlow<ProjectsTab> = _projectsTab.asStateFlow()

    private val _activeProject = MutableStateFlow(ActiveProjectState())
    val activeProject: StateFlow<ActiveProjectState> = _activeProject.asStateFlow()

    private val _playback = MutableStateFlow(PlaybackUiState())
    val playback: StateFlow<PlaybackUiState> = _playback.asStateFlow()

    private val _generation = MutableStateFlow(GenerationUiState(aiNotice = aiService.noticeText))
    val generation: StateFlow<GenerationUiState> = _generation.asStateFlow()

    private val _export = MutableStateFlow(ExportUiState())
    val export: StateFlow<ExportUiState> = _export.asStateFlow()

    private val _selectedVoiceId = MutableStateFlow("bn_male_warm")
    val selectedVoiceId: StateFlow<String> = _selectedVoiceId.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _createMode = MutableStateFlow(CreationMode.SCRIPT_ONLY)
    val createMode: StateFlow<CreationMode> = _createMode.asStateFlow()

    private var playbackJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureStarterCharacters()
        }
    }

    fun navigate(dest: StudioDestination) {
        if (_currentDest.value == StudioDestination.EDITOR && dest != StudioDestination.EDITOR) {
            stopPlayback()
        }
        _currentDest.value = dest
    }

    fun openLibrary(tab: LibraryTab) {
        _libraryTab.value = tab
        navigate(StudioDestination.LIBRARY)
    }

    fun openProjects(tab: ProjectsTab) {
        _projectsTab.value = tab
        navigate(StudioDestination.PROJECTS)
    }

    fun openCreateWithMode(mode: CreationMode) {
        _createMode.value = mode
        _generation.update { it.copy(error = null) }
        navigate(StudioDestination.CREATE)
    }

    fun setLibraryTab(tab: LibraryTab) { _libraryTab.value = tab }
    fun setProjectsTab(tab: ProjectsTab) { _projectsTab.value = tab }
    fun setCreateMode(mode: CreationMode) { _createMode.value = mode }
    fun selectVoice(voiceId: String) { _selectedVoiceId.value = voiceId }
    fun clearStatusMessage() { _statusMessage.value = null }
    fun clearExportStatus() { _export.update { it.copy(error = null, lastResult = null) } }

    fun postMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun loadTemplate(template: VideoTemplate) {
        stopPlayback()
        _activeProject.value = ActiveProjectState(
            id = "proj_${UUID.randomUUID().toString().take(8)}",
            title = template.title,
            language = template.language,
            mode = template.mode,
            aspectRatio = template.aspectRatio,
            scenes = template.scenes.map { it.copy(id = "s_${UUID.randomUUID().toString().take(6)}") },
            selectedSceneIndex = 0,
            subtitlesEnabled = settings.value.defaultSubtitles,
            bgmEnabled = settings.value.defaultBgm,
            overlayText = template.overlayText,
        )
        persistActiveProject(silent = true)
        navigate(StudioDestination.EDITOR)
        postMessage("Loaded template: ${template.title}")
    }

    fun openSavedProject(entity: ProjectEntity) {
        stopPlayback()
        val scenes = repository.decodeScenes(entity.scenesJson).ifEmpty {
            SeedData.demoTemplates.first().scenes
        }
        _activeProject.value = ActiveProjectState(
            id = entity.id,
            title = entity.title,
            language = safeLanguage(entity.language),
            mode = safeMode(entity.mode),
            aspectRatio = safeAspect(entity.aspectRatio),
            scenes = scenes,
            selectedSceneIndex = 0,
            audioUri = entity.audioUri,
            audioFileName = entity.audioFileName,
            audioDurationMs = entity.audioDurationMs,
            bgmEnabled = entity.bgmEnabled,
            bgmVolume = entity.bgmVolume,
            subtitlesEnabled = entity.subtitlesEnabled,
            overlayText = entity.overlayText,
            lastSavedAt = entity.updatedAt,
        )
        navigate(StudioDestination.EDITOR)
    }

    fun startBlankProjectWithBackground(bg: BackgroundTheme) {
        stopPlayback()
        val lang = settings.value.defaultLanguage
        val newScene = CartoonScene(
            id = "s_${UUID.randomUUID().toString().take(6)}",
            title = "Scene 1",
            background = bg.name,
            isDuet = true,
            char1 = SceneCharacter(
                type = CharacterType.BOY.name,
                name = CharacterType.BOY.defaultNameFor(lang),
                voiceId = _selectedVoiceId.value,
                shirtColorHex = CharacterType.BOY.defaultShirtColor(),
                skinColorHex = CharacterType.BOY.defaultSkinColor(),
            ),
            char2 = SceneCharacter(
                type = CharacterType.GIRL.name,
                name = CharacterType.GIRL.defaultNameFor(lang),
                voiceId = if (lang == AppLanguage.BENGALI) "bn_female_bright" else if (lang == AppLanguage.HINDI) "hi_female_joy" else "en_female_clear",
                shirtColorHex = CharacterType.GIRL.defaultShirtColor(),
                skinColorHex = CharacterType.GIRL.defaultSkinColor(),
            ),
            dialogue = when (lang) {
                AppLanguage.BENGALI -> "হ্যালো! নতুন কার্টুন দৃশ্যে স্বাগতম!"
                AppLanguage.HINDI -> "नमस्ते! नए कार्टून दृश्य में आपका स्वागत है!"
                AppLanguage.ENGLISH -> "Hello! Welcome to your new animated scene!"
            },
        )
        _activeProject.value = ActiveProjectState(
            id = "proj_${UUID.randomUUID().toString().take(8)}",
            title = "${bg.label} Story",
            language = lang,
            aspectRatio = settings.value.defaultAspectRatio,
            scenes = listOf(newScene),
            selectedSceneIndex = 0,
            subtitlesEnabled = settings.value.defaultSubtitles,
        )
        persistActiveProject(silent = true)
        navigate(StudioDestination.EDITOR)
    }

    fun duplicateProject(entity: ProjectEntity) {
        viewModelScope.launch {
            val copy = entity.copy(
                id = "proj_${UUID.randomUUID().toString().take(8)}",
                title = "${entity.title} (Copy)",
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
            )
            repository.saveProject(copy)
            postMessage("Duplicated project.")
        }
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repository.deleteProject(id)
            postMessage("Project deleted.")
        }
    }

    fun generateFromScript(
        titleInput: String,
        script: String,
        language: AppLanguage,
        mode: CreationMode,
        aspectRatio: AspectRatioOption,
        voiceId: String,
        audioUri: String? = null,
        audioFileName: String? = null,
        audioDurationMs: Long = 0L,
    ) {
        viewModelScope.launch {
            _generation.value = GenerationUiState(isGenerating = true, stepLabel = "Preparing studio…", progress = 0.08f)
            runCatching {
                aiService.generateScenesFromScript(
                    script = script,
                    language = language,
                    primaryVoiceId = voiceId,
                    audioDurationMs = audioDurationMs,
                    onProgress = { step, frac ->
                        _generation.update { it.copy(stepLabel = step, progress = frac) }
                    },
                )
            }.onSuccess { result ->
                _activeProject.value = ActiveProjectState(
                    id = "proj_${UUID.randomUUID().toString().take(8)}",
                    title = titleInput.trim().ifBlank { result.title },
                    language = language,
                    mode = mode,
                    aspectRatio = aspectRatio,
                    scenes = result.scenes,
                    selectedSceneIndex = 0,
                    audioUri = audioUri,
                    audioFileName = audioFileName,
                    audioDurationMs = audioDurationMs,
                    subtitlesEnabled = settings.value.defaultSubtitles,
                    bgmEnabled = settings.value.defaultBgm,
                )
                persistActiveProject(silent = true)
                _generation.value = GenerationUiState(
                    isGenerating = false,
                    progress = 1f,
                    aiNotice = result.noticeMessage,
                )
                navigate(StudioDestination.EDITOR)
                postMessage("Generated ${result.scenes.size} animated scenes!")
            }.onFailure { err ->
                _generation.value = GenerationUiState(
                    isGenerating = false,
                    error = err.localizedMessage ?: "Failed to generate scenes.",
                )
            }
        }
    }

    fun generateAdvertisement(
        brandName: String,
        productDetails: String,
        customScript: String,
        ctaText: String,
        durationSec: Int,
        language: AppLanguage,
        aspectRatio: AspectRatioOption,
        voiceId: String,
        audioUri: String? = null,
        audioFileName: String? = null,
    ) {
        viewModelScope.launch {
            _generation.value = GenerationUiState(isGenerating = true, stepLabel = "Building ad storyboard…", progress = 0.1f)
            runCatching {
                aiService.generateAdScenes(
                    brief = AdBriefRequest(
                        brandName = brandName,
                        productDetails = productDetails,
                        customScript = customScript,
                        ctaText = ctaText,
                        durationSec = durationSec,
                        language = language,
                        voiceId = voiceId,
                    ),
                    onProgress = { step, frac ->
                        _generation.update { it.copy(stepLabel = step, progress = frac) }
                    },
                )
            }.onSuccess { result ->
                _activeProject.value = ActiveProjectState(
                    id = "proj_${UUID.randomUUID().toString().take(8)}",
                    title = result.title,
                    language = language,
                    mode = CreationMode.ADVERTISEMENT,
                    aspectRatio = aspectRatio,
                    scenes = result.scenes,
                    selectedSceneIndex = 0,
                    audioUri = audioUri,
                    audioFileName = audioFileName,
                    overlayText = brandName.trim(),
                    subtitlesEnabled = true,
                    bgmEnabled = true,
                )
                persistActiveProject(silent = true)
                _generation.value = GenerationUiState(
                    isGenerating = false,
                    progress = 1f,
                    aiNotice = result.noticeMessage,
                )
                navigate(StudioDestination.EDITOR)
                postMessage("Advertisement storyboard ready!")
            }.onFailure { err ->
                _generation.value = GenerationUiState(
                    isGenerating = false,
                    error = err.localizedMessage ?: "Failed to build advertisement.",
                )
            }
        }
    }

    // Scene Editing Operations
    fun selectScene(index: Int) {
        val size = _activeProject.value.scenes.size
        if (index in 0 until size) {
            _activeProject.update { it.copy(selectedSceneIndex = index) }
            _playback.update { it.copy(activeSceneIndex = index, elapsedInSceneSec = 0f) }
        }
    }

    fun updateSelectedScene(transform: (CartoonScene) -> CartoonScene) {
        _activeProject.update { state ->
            val idx = state.selectedSceneIndex.coerceIn(0, (state.scenes.size - 1).coerceAtLeast(0))
            if (state.scenes.isEmpty()) return@update state
            val mutable = state.scenes.toMutableList()
            mutable[idx] = transform(mutable[idx])
            state.copy(scenes = mutable)
        }
    }

    fun addScene() {
        _activeProject.update { state ->
            val base = state.selectedScene
            val newScene = base.copy(
                id = "s_${UUID.randomUUID().toString().take(6)}",
                title = "Scene ${state.scenes.size + 1}",
                speakerSide = if (base.isDuet && base.speakerSide == 1) 2 else 1,
                dialogue = when (state.language) {
                    AppLanguage.BENGALI -> "নতুন ডায়ালগ এখানে লিখুন..."
                    AppLanguage.HINDI -> "नया संवाद यहाँ लिखें..."
                    AppLanguage.ENGLISH -> "Type your next scene dialogue here..."
                },
            )
            val list = state.scenes + newScene
            state.copy(scenes = list, selectedSceneIndex = list.lastIndex)
        }
        persistActiveProject(silent = true)
        postMessage("Added new scene.")
    }

    fun deleteScene(index: Int) {
        _activeProject.update { state ->
            if (state.scenes.size <= 1) return@update state
            val list = state.scenes.toMutableList().apply { removeAt(index) }
            state.copy(scenes = list, selectedSceneIndex = index.coerceIn(0, list.lastIndex))
        }
        persistActiveProject(silent = true)
    }

    fun moveScene(index: Int, delta: Int) {
        _activeProject.update { state ->
            val target = index + delta
            if (index !in state.scenes.indices || target !in state.scenes.indices) return@update state
            val list = state.scenes.toMutableList()
            val item = list.removeAt(index)
            list.add(target, item)
            state.copy(scenes = list, selectedSceneIndex = target)
        }
    }

    fun regenerateSelectedScene() {
        val current = _activeProject.value.selectedScene
        val lang = _activeProject.value.language
        viewModelScope.launch {
            val (updated, notice) = aiService.regenerateSingleScene(current, lang)
            updateSelectedScene { updated }
            _generation.update { it.copy(aiNotice = notice) }
            postMessage("Regenerated scene style & camera!")
        }
    }

    fun updateProjectMeta(
        title: String? = null,
        aspectRatio: AspectRatioOption? = null,
        bgmEnabled: Boolean? = null,
        bgmVolume: Float? = null,
        subtitlesEnabled: Boolean? = null,
        overlayText: String? = null,
    ) {
        _activeProject.update { state ->
            state.copy(
                title = title ?: state.title,
                aspectRatio = aspectRatio ?: state.aspectRatio,
                bgmEnabled = bgmEnabled ?: state.bgmEnabled,
                bgmVolume = bgmVolume ?: state.bgmVolume,
                subtitlesEnabled = subtitlesEnabled ?: state.subtitlesEnabled,
                overlayText = overlayText ?: state.overlayText,
            )
        }
        if (bgmEnabled != null || bgmVolume != null) {
            val st = _activeProject.value
            audioEngine.toggleBgm(st.bgmEnabled, st.bgmVolume)
        }
    }

    fun attachAudioToActiveProject(uri: Uri) {
        val (name, durMs) = readAudioMeta(uri)
        _activeProject.update {
            it.copy(audioUri = uri.toString(), audioFileName = name, audioDurationMs = durMs)
        }
        persistActiveProject(silent = true)
        postMessage("Attached audio: $name")
    }

    fun readAudioMeta(uri: Uri): Pair<String, Long> {
        val ctx = getApplication<Application>()
        var displayName = "uploaded_audio.mp3"
        runCatching {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) displayName = c.getString(0) ?: displayName
            }
        }
        val durationMs = runCatching {
            val mmr = MediaMetadataRetriever()
            mmr.setDataSource(ctx, uri)
            val d = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            mmr.release()
            d
        }.getOrDefault(0L)
        return displayName to durationMs
    }

    fun persistActiveProject(silent: Boolean = false) {
        val st = _activeProject.value
        val entity = ProjectEntity(
            id = st.id,
            title = st.title.trim().ifBlank { "Untitled Cartoon" },
            language = st.language.name,
            mode = st.mode.name,
            aspectRatio = st.aspectRatio.name,
            scenesJson = repository.encodeScenes(st.scenes),
            audioUri = st.audioUri,
            audioFileName = st.audioFileName,
            audioDurationMs = st.audioDurationMs,
            bgmEnabled = st.bgmEnabled,
            bgmVolume = st.bgmVolume,
            subtitlesEnabled = st.subtitlesEnabled,
            overlayText = st.overlayText,
            previewBg = st.scenes.firstOrNull()?.background ?: BackgroundTheme.VILLAGE.name,
            sceneCount = st.scenes.size,
            totalDurationSec = st.totalDurationSec,
        )
        viewModelScope.launch {
            repository.saveProject(entity)
            _activeProject.update { it.copy(lastSavedAt = System.currentTimeMillis()) }
            if (!silent) postMessage("Project saved locally!")
        }
    }

    // Character Library Operations
    fun saveCustomCharacter(character: CharacterEntity) {
        viewModelScope.launch {
            repository.saveCharacter(character)
            postMessage("Saved character: ${character.name}")
        }
    }

    fun deleteCharacter(id: String) {
        viewModelScope.launch {
            repository.deleteCharacter(id)
            postMessage("Removed character from library.")
        }
    }

    // Playback & Audio
    fun playVoicePreview(voice: VoiceProfile) {
        audioEngine.speakVoice(voice, voice.sampleText)
    }

    fun previewCurrentSceneVoice() {
        val scene = _activeProject.value.selectedScene
        val speaker = if (scene.isDuet && scene.speakerSide == 2) scene.char2 else scene.char1
        audioEngine.speakSceneDialogue(speaker.voiceId, scene.dialogue)
    }

    fun playSfx(sfx: SfxType) = audioEngine.playSfx(sfx)

    fun toggleBgmFromToolbar() {
        val next = !audioEngine.bgmPlaying.value
        updateProjectMeta(bgmEnabled = next)
    }

    fun playMovie(fromSceneIndex: Int = 0) {
        stopPlayback()
        val project = _activeProject.value
        if (project.scenes.isEmpty()) return
        val startIdx = fromSceneIndex.coerceIn(0, project.scenes.lastIndex)

        if (project.bgmEnabled) {
            audioEngine.toggleBgm(true, project.bgmVolume)
        }

        val hasUploadedAudio = !project.audioUri.isNullOrBlank()
        if (hasUploadedAudio && startIdx == 0) {
            audioEngine.playUploadedAudio(Uri.parse(project.audioUri))
        }

        playbackJob = viewModelScope.launch {
            var globalTime = 0f
            for (idx in startIdx..project.scenes.lastIndex) {
                if (!isActive) break
                val scene = _activeProject.value.scenes.getOrNull(idx) ?: break
                _activeProject.update { it.copy(selectedSceneIndex = idx) }
                _playback.value = PlaybackUiState(
                    isPlaying = true,
                    activeSceneIndex = idx,
                    elapsedInSceneSec = 0f,
                    globalTimeSec = globalTime,
                )

                val sfx = safeSfx(scene.sfx)
                if (sfx != SfxType.NONE) audioEngine.playSfx(sfx)

                if (!hasUploadedAudio) {
                    val speaker = if (scene.isDuet && scene.speakerSide == 2) scene.char2 else scene.char1
                    audioEngine.speakSceneDialogue(speaker.voiceId, scene.dialogue)
                }

                val sceneDuration = (scene.durationSec / scene.speedMultiplier.coerceAtLeast(0.5f)).coerceAtLeast(1.0f)
                var elapsed = 0f
                val stepSec = 0.04f
                while (isActive && elapsed < sceneDuration) {
                    _playback.value = PlaybackUiState(
                        isPlaying = true,
                        activeSceneIndex = idx,
                        elapsedInSceneSec = elapsed,
                        globalTimeSec = globalTime + elapsed,
                    )
                    delay((stepSec * 1000).toLong())
                    elapsed += stepSec
                }
                globalTime += sceneDuration
            }
            stopPlayback()
        }
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        audioEngine.stopSpeech()
        audioEngine.stopUploadedAudio()
        _playback.update { it.copy(isPlaying = false, elapsedInSceneSec = 0f) }
    }

    // Export MP4 & PNG
    fun exportCurrentProject(resolution: ResolutionOption, aspect: AspectRatioOption) {
        stopPlayback()
        val project = _activeProject.value
        persistActiveProject(silent = true)
        viewModelScope.launch {
            _export.value = ExportUiState(isExporting = true, stageLabel = "Starting video encoder…", progress = 0.02f)
            val result = videoExporter.exportMp4(
                title = project.title,
                scenes = project.scenes,
                aspect = aspect,
                resolution = resolution,
                showSubtitles = project.subtitlesEnabled,
                bgmEnabled = project.bgmEnabled,
                overlayText = project.overlayText,
                onProgress = { stage, frac ->
                    _export.update { it.copy(stageLabel = stage, progress = frac) }
                },
            )
            result.onSuccess { exported ->
                repository.recordExportedVideo(
                    ExportedVideoEntity(
                        id = "vid_${UUID.randomUUID().toString().take(8)}",
                        projectId = project.id,
                        title = project.title,
                        fileUri = exported.uri.toString(),
                        fileName = exported.fileName,
                        aspectRatio = aspect.name,
                        resolution = resolution.name,
                        durationMs = exported.durationMs,
                        sizeBytes = exported.sizeBytes,
                    )
                )
                _export.value = ExportUiState(
                    isExporting = false,
                    progress = 1f,
                    stageLabel = "Saved to Movies/AICartoonStudio!",
                    lastResult = exported,
                )
                postMessage("Exported MP4 (${exported.width}×${exported.height})!")
            }.onFailure { err ->
                _export.value = ExportUiState(
                    isExporting = false,
                    error = err.localizedMessage ?: "Export failed on this device encoder.",
                )
            }
        }
    }

    fun saveCurrentFramePng() {
        val project = _activeProject.value
        viewModelScope.launch {
            val res = videoExporter.saveFramePng(
                title = project.title,
                scene = project.selectedScene,
                aspect = project.aspectRatio,
                showSubtitles = project.subtitlesEnabled,
                overlayText = project.overlayText,
            )
            res.onSuccess {
                postMessage("Saved frame PNG to Pictures/AICartoonStudio!")
            }.onFailure {
                postMessage("Could not save PNG: ${it.localizedMessage}")
            }
        }
    }

    fun deleteExportedVideo(id: String) {
        viewModelScope.launch {
            repository.deleteExportedVideo(id)
            postMessage("Removed export entry.")
        }
    }

    fun updateSettings(newSettings: StudioSettings) {
        repository.updateSettings(newSettings)
        postMessage("Settings updated.")
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            repository.clearProjectsAndDownloads()
            postMessage("Cleared local projects & download history.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopPlayback()
        audioEngine.release()
    }
}
