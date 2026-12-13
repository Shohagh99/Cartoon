package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.StudioDestination
import com.example.ui.StudioViewModel
import com.example.ui.screens.CreateWizardScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioEditorScreen
import com.example.ui.theme.CartoonStudioTheme
import com.example.ui.theme.StudioBg
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioTextMuted

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CartoonStudioTheme {
                CartoonStudioApp()
            }
        }
    }
}

private data class NavItem(
    val dest: StudioDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val primaryNavItems = listOf(
    NavItem(StudioDestination.HOME, "Home", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    NavItem(StudioDestination.CREATE, "Create", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavItem(StudioDestination.EDITOR, "Studio", Icons.Rounded.MovieCreation, Icons.Outlined.MovieCreation),
    NavItem(StudioDestination.LIBRARY, "Assets", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    NavItem(StudioDestination.PROJECTS, "Projects", Icons.Rounded.Folder, Icons.Outlined.Folder),
)

@Composable
private fun CartoonStudioApp(
    viewModel: StudioViewModel = viewModel(),
) {
    val currentDest by viewModel.currentDest.collectAsStateWithLifecycle()
    val libraryTab by viewModel.libraryTab.collectAsStateWithLifecycle()
    val projectsTab by viewModel.projectsTab.collectAsStateWithLifecycle()
    val createMode by viewModel.createMode.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val generation by viewModel.generation.collectAsStateWithLifecycle()
    val exportState by viewModel.export.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val characters by viewModel.savedCharacters.collectAsStateWithLifecycle()
    val downloads by viewModel.exportedVideos.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedVoiceId by viewModel.selectedVoiceId.collectAsStateWithLifecycle()
    val talkAmplitude by viewModel.talkAmplitude.collectAsStateWithLifecycle()
    val bgmPlaying by viewModel.bgmPlaying.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    if (currentDest != StudioDestination.HOME && currentDest != StudioDestination.SETTINGS) {
        BackHandler {
            viewModel.navigate(StudioDestination.HOME)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = StudioBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && currentDest != StudioDestination.SETTINGS) {
                    NavigationBar(
                        containerColor = StudioSurface,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        primaryNavItems.forEach { item ->
                            val selected = currentDest == item.dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigate(item.dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = StudioCyan,
                                    selectedTextColor = StudioCyan,
                                    indicatorColor = StudioCyanContainer,
                                    unselectedIconColor = StudioTextMuted,
                                    unselectedTextColor = StudioTextMuted,
                                ),
                                modifier = Modifier.testTag("nav_${item.dest.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && currentDest != StudioDestination.SETTINGS) {
                    NavigationRail(
                        containerColor = StudioSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        primaryNavItems.forEach { item ->
                            val selected = currentDest == item.dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigate(item.dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                    )
                                },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = StudioCyan,
                                    selectedTextColor = StudioCyan,
                                    indicatorColor = StudioCyanContainer,
                                    unselectedIconColor = StudioTextMuted,
                                    unselectedTextColor = StudioTextMuted,
                                ),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)

                    when (currentDest) {
                        StudioDestination.HOME -> DashboardScreen(
                            projects = projects,
                            characterCount = characters.size,
                            exportCount = downloads.size,
                            aiNoticeText = viewModel.aiNoticeText,
                            onCreateMode = { viewModel.openCreateWithMode(it) },
                            onOpenEditor = { viewModel.navigate(StudioDestination.EDITOR) },
                            onLoadTemplate = { viewModel.loadTemplate(it) },
                            onOpenProject = { viewModel.openSavedProject(it) },
                            onOpenLibrary = { viewModel.openLibrary(it) },
                            onOpenProjects = { viewModel.openProjects(it) },
                            onOpenSettings = { viewModel.navigate(StudioDestination.SETTINGS) },
                            modifier = contentModifier,
                        )
                        StudioDestination.CREATE -> CreateWizardScreen(
                            mode = createMode,
                            defaultLanguage = settings.defaultLanguage,
                            defaultAspect = settings.defaultAspectRatio,
                            selectedVoiceId = selectedVoiceId,
                            generationState = generation,
                            aiNoticeText = viewModel.aiNoticeText,
                            onModeChange = { viewModel.setCreateMode(it) },
                            onReadAudioMeta = { uri -> viewModel.readAudioMeta(uri) },
                            onPreviewVoice = { viewModel.playVoicePreview(it) },
                            onGenerateScriptVideo = { title, script, lang, mode, asp, vid, aUri, aName, aDur ->
                                viewModel.generateFromScript(title, script, lang, mode, asp, vid, aUri, aName, aDur)
                            },
                            onGenerateAdVideo = { brand, details, script, cta, dur, lang, asp, vid, aUri, aName ->
                                viewModel.generateAdvertisement(brand, details, script, cta, dur, lang, asp, vid, aUri, aName)
                            },
                            modifier = contentModifier,
                        )
                        StudioDestination.EDITOR -> StudioEditorScreen(
                            project = activeProject,
                            playback = playback,
                            exportState = exportState,
                            renderer = viewModel.renderer,
                            savedCharacters = characters,
                            talkAmplitude = talkAmplitude,
                            bgmPlaying = bgmPlaying,
                            supports4K = viewModel.supports4K,
                            onSelectScene = { viewModel.selectScene(it) },
                            onUpdateScene = { viewModel.updateSelectedScene(it) },
                            onAddScene = { viewModel.addScene() },
                            onDeleteScene = { viewModel.deleteScene(it) },
                            onMoveScene = { idx, delta -> viewModel.moveScene(idx, delta) },
                            onRegenerateScene = { viewModel.regenerateSelectedScene() },
                            onUpdateProjectMeta = { title, asp, bgm, vol, sub, ov ->
                                viewModel.updateProjectMeta(title, asp, bgm, vol, sub, ov)
                            },
                            onAttachAudio = { viewModel.attachAudioToActiveProject(it) },
                            onSaveProject = { viewModel.persistActiveProject() },
                            onPlayMovie = { idx -> viewModel.playMovie(idx) },
                            onStopPlayback = { viewModel.stopPlayback() },
                            onPreviewVoice = { viewModel.previewCurrentSceneVoice() },
                            onPlaySfx = { viewModel.playSfx(it) },
                            onToggleBgm = { viewModel.toggleBgmFromToolbar() },
                            onSavePng = { viewModel.saveCurrentFramePng() },
                            onExportMp4 = { res, asp -> viewModel.exportCurrentProject(res, asp) },
                            onClearExportStatus = { viewModel.clearExportStatus() },
                            onOpenDownloads = { viewModel.openProjects(com.example.ui.ProjectsTab.DOWNLOADS) },
                            modifier = contentModifier,
                        )
                        StudioDestination.LIBRARY -> LibraryScreen(
                            tab = libraryTab,
                            renderer = viewModel.renderer,
                            selectedVoiceId = selectedVoiceId,
                            characters = characters,
                            onTabChange = { viewModel.setLibraryTab(it) },
                            onSelectVoice = { viewModel.selectVoice(it) },
                            onPreviewVoice = { viewModel.playVoicePreview(it) },
                            onSaveCharacter = { viewModel.saveCustomCharacter(it) },
                            onDeleteCharacter = { viewModel.deleteCharacter(it) },
                            onUseBackground = { viewModel.startBlankProjectWithBackground(it) },
                            onLoadTemplate = { viewModel.loadTemplate(it) },
                            modifier = contentModifier,
                        )
                        StudioDestination.PROJECTS -> ProjectsScreen(
                            tab = projectsTab,
                            projects = projects,
                            downloads = downloads,
                            onTabChange = { viewModel.setProjectsTab(it) },
                            onOpenProject = { viewModel.openSavedProject(it) },
                            onDuplicateProject = { viewModel.duplicateProject(it) },
                            onDeleteProject = { viewModel.deleteProject(it) },
                            onDeleteDownload = { viewModel.deleteExportedVideo(it) },
                            modifier = contentModifier,
                        )
                        StudioDestination.SETTINGS -> SettingsScreen(
                            settings = settings,
                            supports4K = viewModel.supports4K,
                            aiNoticeText = viewModel.aiNoticeText,
                            onUpdateSettings = { viewModel.updateSettings(it) },
                            onClearLocalData = { viewModel.clearAllLocalData() },
                            onBack = { viewModel.navigate(StudioDestination.HOME) },
                            modifier = contentModifier,
                        )
                    }
                }
            }
        }
    }
}
