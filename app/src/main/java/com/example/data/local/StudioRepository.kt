package com.example.data.local

import android.content.Context
import com.example.data.AppLanguage
import com.example.data.AspectRatioOption
import com.example.data.BodyAction
import com.example.data.CartoonScene
import com.example.data.CharacterMood
import com.example.data.CharacterType
import com.example.data.ResolutionOption
import com.example.data.StudioSettings
import com.example.data.safeAspect
import com.example.data.safeLanguage
import com.example.data.safeResolution
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class StudioRepository(
    context: Context,
    private val db: AppDatabase = AppDatabase.getInstance(context),
) {
    private val prefs = context.applicationContext.getSharedPreferences("studio_prefs", Context.MODE_PRIVATE)
    private val moshi: Moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val sceneListType = Types.newParameterizedType(List::class.java, CartoonScene::class.java)
    private val sceneListAdapter = moshi.adapter<List<CartoonScene>>(sceneListType)

    val projects: Flow<List<ProjectEntity>> = db.projectDao().observeAll()
    val characters: Flow<List<CharacterEntity>> = db.characterDao().observeAll()
    val exportedVideos: Flow<List<ExportedVideoEntity>> = db.exportedVideoDao().observeAll()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: Flow<StudioSettings> = _settings.asStateFlow()

    suspend fun ensureStarterCharacters() = withContext(Dispatchers.IO) {
        if (db.characterDao().count() > 0) return@withContext
        val starters = listOf(
            CharacterEntity(
                id = "char_khokon",
                name = "খোকন",
                type = CharacterType.BOY.name,
                language = AppLanguage.BENGALI.name,
                defaultMood = CharacterMood.HAPPY.name,
                defaultAction = BodyAction.TALK.name,
                defaultVoiceId = "child_khokon",
                shirtColorHex = 0xFFF97316,
                skinColorHex = 0xFFFED7AA,
                hairColorHex = 0xFF1E293B,
            ),
            CharacterEntity(
                id = "char_mina",
                name = "মিনা",
                type = CharacterType.GIRL.name,
                language = AppLanguage.BENGALI.name,
                defaultMood = CharacterMood.HAPPY.name,
                defaultAction = BodyAction.TALK.name,
                defaultVoiceId = "bn_female_bright",
                shirtColorHex = 0xFFEC4899,
                skinColorHex = 0xFFFFEDD5,
                hairColorHex = 0xFF1E293B,
            ),
            CharacterEntity(
                id = "char_dadu",
                name = "দাদু",
                type = CharacterType.ELDER.name,
                language = AppLanguage.BENGALI.name,
                defaultMood = CharacterMood.HAPPY.name,
                defaultAction = BodyAction.IDLE.name,
                defaultVoiceId = "bn_male_deep",
                shirtColorHex = 0xFFE2E8F0,
                skinColorHex = 0xFFFDE68A,
                hairColorHex = 0xFFF8FAFC,
            ),
            CharacterEntity(
                id = "char_robo",
                name = "রোবো-১",
                type = CharacterType.ROBOT.name,
                language = AppLanguage.ENGLISH.name,
                defaultMood = CharacterMood.EXCITED.name,
                defaultAction = BodyAction.TALK.name,
                defaultVoiceId = "funny_robot",
                shirtColorHex = 0xFF64748B,
                skinColorHex = 0xFF94A3B8,
                hairColorHex = 0xFF38BDF8,
            ),
            CharacterEntity(
                id = "char_shopkeeper",
                name = "করিম চাচা",
                type = CharacterType.SHOPKEEPER.name,
                language = AppLanguage.BENGALI.name,
                defaultMood = CharacterMood.HAPPY.name,
                defaultAction = BodyAction.TALK.name,
                defaultVoiceId = "bn_male_warm",
                shirtColorHex = 0xFFF59E0B,
                skinColorHex = 0xFFFED7AA,
                hairColorHex = 0xFF334155,
            ),
            CharacterEntity(
                id = "char_alex",
                name = "Alex (Host)",
                type = CharacterType.BUSINESSMAN.name,
                language = AppLanguage.ENGLISH.name,
                defaultMood = CharacterMood.EXCITED.name,
                defaultAction = BodyAction.TALK.name,
                defaultVoiceId = "ad_pro_en",
                shirtColorHex = 0xFF38BDF8,
                skinColorHex = 0xFFFED7AA,
                hairColorHex = 0xFF1E293B,
            ),
            CharacterEntity(
                id = "char_raju",
                name = "राजू",
                type = CharacterType.STUDENT.name,
                language = AppLanguage.HINDI.name,
                defaultMood = CharacterMood.HAPPY.name,
                defaultAction = BodyAction.TALK.name,
                defaultVoiceId = "hi_male_warm",
                shirtColorHex = 0xFF3B82F6,
                skinColorHex = 0xFFFED7AA,
                hairColorHex = 0xFF1E293B,
            ),
            CharacterEntity(
                id = "char_ananya",
                name = "मीना",
                type = CharacterType.CUSTOMER.name,
                language = AppLanguage.HINDI.name,
                defaultMood = CharacterMood.HAPPY.name,
                defaultAction = BodyAction.TALK.name,
                defaultVoiceId = "hi_female_joy",
                shirtColorHex = 0xFF10B981,
                skinColorHex = 0xFFFFEDD5,
                hairColorHex = 0xFF1E293B,
            ),
        )
        db.characterDao().upsertAll(starters)
    }

    fun encodeScenes(scenes: List<CartoonScene>): String =
        sceneListAdapter.toJson(scenes)

    fun decodeScenes(json: String): List<CartoonScene> =
        runCatching { sceneListAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())

    suspend fun saveProject(project: ProjectEntity) = withContext(Dispatchers.IO) {
        db.projectDao().upsert(project.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        db.projectDao().deleteById(id)
    }

    suspend fun saveCharacter(character: CharacterEntity) = withContext(Dispatchers.IO) {
        db.characterDao().upsert(character)
    }

    suspend fun deleteCharacter(id: String) = withContext(Dispatchers.IO) {
        db.characterDao().deleteById(id)
    }

    suspend fun recordExportedVideo(video: ExportedVideoEntity) = withContext(Dispatchers.IO) {
        db.exportedVideoDao().upsert(video)
    }

    suspend fun deleteExportedVideo(id: String) = withContext(Dispatchers.IO) {
        db.exportedVideoDao().deleteById(id)
    }

    suspend fun clearProjectsAndDownloads() = withContext(Dispatchers.IO) {
        db.projectDao().clearAll()
        db.exportedVideoDao().clearAll()
    }

    private fun loadSettings(): StudioSettings = StudioSettings(
        defaultLanguage = safeLanguage(prefs.getString("lang", AppLanguage.BENGALI.name) ?: AppLanguage.BENGALI.name),
        defaultAspectRatio = safeAspect(prefs.getString("aspect", AspectRatioOption.LANDSCAPE_16_9.name) ?: AspectRatioOption.LANDSCAPE_16_9.name),
        defaultResolution = safeResolution(prefs.getString("res", ResolutionOption.HD_720P.name) ?: ResolutionOption.HD_720P.name),
        defaultSubtitles = prefs.getBoolean("subtitles", true),
        defaultBgm = prefs.getBoolean("bgm", false),
    )

    fun updateSettings(settings: StudioSettings) {
        prefs.edit()
            .putString("lang", settings.defaultLanguage.name)
            .putString("aspect", settings.defaultAspectRatio.name)
            .putString("res", settings.defaultResolution.name)
            .putBoolean("subtitles", settings.defaultSubtitles)
            .putBoolean("bgm", settings.defaultBgm)
            .apply()
        _settings.value = settings
    }
}
