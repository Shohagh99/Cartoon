package com.example.data.ai

import com.example.data.AppLanguage
import com.example.data.BackgroundTheme
import com.example.data.BodyAction
import com.example.data.CameraMove
import com.example.data.CartoonScene
import com.example.data.CharacterMood
import com.example.data.CharacterType
import com.example.data.SceneCharacter
import com.example.data.SfxType
import com.example.data.defaultNameFor
import com.example.data.defaultShirtColor
import com.example.data.defaultSkinColor
import kotlinx.coroutines.delay
import java.util.UUID

data class AiGenerationResult(
    val title: String,
    val scenes: List<CartoonScene>,
    val isPlaceholderMode: Boolean,
    val noticeMessage: String,
)

data class AdBriefRequest(
    val brandName: String,
    val productDetails: String,
    val customScript: String,
    val ctaText: String,
    val durationSec: Int,
    val language: AppLanguage,
    val voiceId: String,
)

interface AiStudioService {
    val isCloudAiAvailable: Boolean
    val noticeText: String

    suspend fun generateScenesFromScript(
        script: String,
        language: AppLanguage,
        primaryVoiceId: String,
        audioDurationMs: Long = 0L,
        onProgress: (step: String, fraction: Float) -> Unit = { _, _ -> },
    ): AiGenerationResult

    suspend fun generateAdScenes(
        brief: AdBriefRequest,
        onProgress: (step: String, fraction: Float) -> Unit = { _, _ -> },
    ): AiGenerationResult

    suspend fun regenerateSingleScene(
        existing: CartoonScene,
        language: AppLanguage,
    ): Pair<CartoonScene, String>
}

/**
 * Local offline fallback used because Firebase setup was declined.
 * Never makes direct REST calls or embeds API keys.
 */
class LocalPlaceholderAiStudioService : AiStudioService {

    override val isCloudAiAvailable: Boolean = false
    override val noticeText: String =
        "Cloud Gemini AI requires Firebase setup. Showing local smart script breakdown."

    override suspend fun generateScenesFromScript(
        script: String,
        language: AppLanguage,
        primaryVoiceId: String,
        audioDurationMs: Long,
        onProgress: (String, Float) -> Unit,
    ): AiGenerationResult {
        onProgress("Analyzing script structure…", 0.2f)
        delay(220)
        onProgress("Identifying characters & dialogue turns…", 0.48f)
        delay(240)

        val cleaned = script.trim()
        val rawSegments = if (cleaned.isBlank()) {
            defaultLinesFor(language)
        } else {
            splitIntoScenes(cleaned)
        }.take(10)

        val defaultSecondaryVoice = when (language) {
            AppLanguage.BENGALI -> "bn_female_bright"
            AppLanguage.HINDI -> "hi_female_joy"
            AppLanguage.ENGLISH -> "en_female_clear"
        }

        val perSceneAudioSec = if (audioDurationMs > 0L && rawSegments.isNotEmpty()) {
            (audioDurationMs / 1000f / rawSegments.size).coerceIn(2.5f, 12f)
        } else 0f

        onProgress("Matching animated backgrounds & camera moves…", 0.76f)
        delay(220)

        val detectedBg = detectBackground(cleaned, BackgroundTheme.VILLAGE)
        val castPair = pickCastFor(cleaned, language, primaryVoiceId, defaultSecondaryVoice)

        val scenes = rawSegments.mapIndexed { idx, segment ->
            val colonIdx = segment.indexOf(':').takeIf { it in 1..20 }
                ?: segment.indexOf('：').takeIf { it in 1..20 }
            val spokenText = if (colonIdx != null && colonIdx < segment.lastIndex) {
                segment.substring(colonIdx + 1).trim()
            } else {
                segment.trim()
            }
            val speakerLabel = if (colonIdx != null) segment.substring(0, colonIdx).trim() else ""
            val speakerSide = when {
                speakerLabel.isNotBlank() && speakerLabel.equals(castPair.second.name, ignoreCase = true) -> 2
                speakerLabel.isNotBlank() && speakerLabel.equals(castPair.first.name, ignoreCase = true) -> 1
                idx % 2 == 0 -> 1
                else -> 2
            }

            val sceneBg = detectBackground(spokenText, detectedBg)
            val mood = detectMood(spokenText)
            val sfx = when (mood) {
                CharacterMood.SURPRISED -> SfxType.BOING
                CharacterMood.EXCITED -> SfxType.WIN
                else -> if (idx == 0) SfxType.POP else SfxType.NONE
            }
            val camera = when (idx % 4) {
                0 -> CameraMove.ZOOM_IN
                1 -> CameraMove.STATIC
                2 -> CameraMove.PAN_RIGHT
                else -> CameraMove.ZOOM_OUT
            }
            val duration = if (perSceneAudioSec > 0f) {
                perSceneAudioSec
            } else {
                (spokenText.length / 13f).coerceIn(3.2f, 7.5f)
            }

            CartoonScene(
                id = "scene_${UUID.randomUUID().toString().take(8)}",
                title = "Scene ${idx + 1}",
                background = sceneBg.name,
                isDuet = true,
                char1 = castPair.first.copy(
                    mood = if (speakerSide == 1) mood.name else CharacterMood.HAPPY.name,
                    action = if (speakerSide == 1) BodyAction.TALK.name else BodyAction.IDLE.name,
                ),
                char2 = castPair.second.copy(
                    mood = if (speakerSide == 2) mood.name else CharacterMood.HAPPY.name,
                    action = if (speakerSide == 2) BodyAction.TALK.name else BodyAction.IDLE.name,
                ),
                speakerSide = speakerSide,
                sfx = sfx.name,
                cameraMove = camera.name,
                dialogue = spokenText,
                durationSec = duration,
            )
        }

        onProgress("Syncing lip movements & timeline…", 1.0f)
        delay(160)

        val title = scenes.firstOrNull()?.dialogue
            ?.take(28)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: when (language) {
                AppLanguage.BENGALI -> "নতুন কার্টুন গল্প"
                AppLanguage.HINDI -> "नई कार्टून कहानी"
                AppLanguage.ENGLISH -> "New Cartoon Story"
            }

        return AiGenerationResult(
            title = title,
            scenes = scenes,
            isPlaceholderMode = true,
            noticeMessage = noticeText,
        )
    }

    override suspend fun generateAdScenes(
        brief: AdBriefRequest,
        onProgress: (String, Float) -> Unit,
    ): AiGenerationResult {
        onProgress("Drafting commercial hook & CTA storyboard…", 0.35f)
        delay(240)
        val brand = brief.brandName.trim().ifBlank { "Fresh Studio" }
        val details = brief.productDetails.trim().ifBlank {
            when (brief.language) {
                AppLanguage.BENGALI -> "সেরা মানের পণ্য ও দ্রুত ডেলিভারি"
                AppLanguage.HINDI -> "बेहतरीन गुणवत्ता और तेज़ डिलीवरी"
                AppLanguage.ENGLISH -> "premium quality at an everyday price"
            }
        }
        val cta = brief.ctaText.trim().ifBlank {
            when (brief.language) {
                AppLanguage.BENGALI -> "এখনই অর্ডার করুন"
                AppLanguage.HINDI -> "अभी ऑर्डर करें"
                AppLanguage.ENGLISH -> "ORDER NOW"
            }
        }
        val eachDur = (brief.durationSec / 3f).coerceIn(3.5f, 8.0f)

        val presenter = SceneCharacter(
            type = CharacterType.BUSINESSMAN.name,
            name = CharacterType.BUSINESSMAN.defaultNameFor(brief.language),
            mood = CharacterMood.EXCITED.name,
            action = BodyAction.TALK.name,
            voiceId = brief.voiceId,
            shirtColorHex = 0xFF38BDF8,
            skinColorHex = 0xFFFED7AA,
        )
        val customer = SceneCharacter(
            type = CharacterType.CUSTOMER.name,
            name = CharacterType.CUSTOMER.defaultNameFor(brief.language),
            mood = CharacterMood.HAPPY.name,
            action = BodyAction.IDLE.name,
            voiceId = when (brief.language) {
                AppLanguage.BENGALI -> "bn_female_bright"
                AppLanguage.HINDI -> "hi_female_joy"
                AppLanguage.ENGLISH -> "en_female_clear"
            },
            shirtColorHex = 0xFF10B981,
            skinColorHex = 0xFFFFEDD5,
        )

        val hookLine = brief.customScript.trim().takeIf { it.isNotBlank() }?.let { splitIntoScenes(it).firstOrNull() }
            ?: when (brief.language) {
                AppLanguage.BENGALI -> "আপনি কি খুঁজছেন $brand? এখনই দেখে নিন!"
                AppLanguage.HINDI -> "क्या आप ढूँढ रहे हैं $brand? अब इंतज़ार खत्म!"
                AppLanguage.ENGLISH -> "Looking for something better? Meet $brand!"
            }

        val valueLine = when (brief.language) {
            AppLanguage.BENGALI -> "$brand দিচ্ছে $details — একেবারে সহজ ও সাশ্রয়ী মূল্যে!"
            AppLanguage.HINDI -> "$brand लाया है $details — शानदार और भरोसेमंद!"
            AppLanguage.ENGLISH -> "$brand delivers $details — crafted to make your day easier!"
        }

        val ctaLine = when (brief.language) {
            AppLanguage.BENGALI -> "আজই যুক্ত হোন $brand এর সাথে! $cta!"
            AppLanguage.HINDI -> "आज ही चुनें $brand! $cta!"
            AppLanguage.ENGLISH -> "Don't wait! Grab $brand today — $cta!"
        }

        onProgress("Assembling animated ad scenes…", 0.8f)
        delay(220)

        val scenes = listOf(
            CartoonScene(
                id = "ad_1_${UUID.randomUUID().toString().take(6)}",
                title = "Ad Hook",
                background = BackgroundTheme.CITY_NIGHT.name,
                isDuet = false,
                char1 = presenter,
                speakerSide = 1,
                sfx = SfxType.WHOOSH.name,
                cameraMove = CameraMove.ZOOM_IN.name,
                dialogue = hookLine,
                durationSec = eachDur,
                ctaHeadline = brand.uppercase(),
            ),
            CartoonScene(
                id = "ad_2_${UUID.randomUUID().toString().take(6)}",
                title = "Product Showcase",
                background = BackgroundTheme.SHOP.name,
                isDuet = true,
                char1 = presenter.copy(action = BodyAction.IDLE.name),
                char2 = customer.copy(mood = CharacterMood.SURPRISED.name, action = BodyAction.TALK.name),
                speakerSide = 2,
                sfx = SfxType.POP.name,
                cameraMove = CameraMove.PAN_RIGHT.name,
                dialogue = valueLine,
                durationSec = eachDur,
                ctaHeadline = brand,
            ),
            CartoonScene(
                id = "ad_3_${UUID.randomUUID().toString().take(6)}",
                title = "Call To Action",
                background = BackgroundTheme.VILLAGE.name,
                isDuet = true,
                char1 = presenter.copy(mood = CharacterMood.HAPPY.name, action = BodyAction.TALK.name),
                char2 = customer.copy(mood = CharacterMood.EXCITED.name, action = BodyAction.IDLE.name),
                speakerSide = 1,
                sfx = SfxType.WIN.name,
                cameraMove = CameraMove.ZOOM_OUT.name,
                dialogue = ctaLine,
                durationSec = eachDur + 0.5f,
                ctaHeadline = "$brand • SPECIAL OFFER",
                ctaButtonText = cta,
            ),
        )
        onProgress("Ready to preview!", 1.0f)

        return AiGenerationResult(
            title = "$brand Ad",
            scenes = scenes,
            isPlaceholderMode = true,
            noticeMessage = noticeText,
        )
    }

    override suspend fun regenerateSingleScene(
        existing: CartoonScene,
        language: AppLanguage,
    ): Pair<CartoonScene, String> {
        delay(220)
        val allBgs = BackgroundTheme.entries
        val nextBg = allBgs[(allBgs.indexOfFirst { it.name == existing.background }.coerceAtLeast(0) + 1) % allBgs.size]
        val allMoods = CharacterMood.entries
        val nextMood = allMoods[(allMoods.indexOfFirst { it.name == existing.char1.mood }.coerceAtLeast(0) + 1) % allMoods.size]
        val nextCam = CameraMove.entries.random()
        val updated = existing.copy(
            background = nextBg.name,
            cameraMove = nextCam.name,
            char1 = existing.char1.copy(mood = nextMood.name),
        )
        return updated to noticeText
    }

    private fun splitIntoScenes(script: String): List<String> {
        val byLines = script.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (byLines.size >= 2) return byLines
        return script.split(Regex("[।.!?]+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .ifEmpty { listOf(script) }
    }

    private fun detectBackground(text: String, fallback: BackgroundTheme): BackgroundTheme {
        val lower = text.lowercase()
        return when {
            listOf("নদী", "নৌকা", "river", "boat", "ghat", "नदी", "नाव").any { it in lower } -> BackgroundTheme.RIVER
            listOf("স্কুল", "ক্লাস", "school", "teacher", "student", "स्कूल", "कक्षा").any { it in lower } -> BackgroundTheme.SCHOOL
            listOf("দোকান", "বাজার", "shop", "store", "market", "buy", "price", "दुकान", "बाज़ार").any { it in lower } -> BackgroundTheme.SHOP
            listOf("রাত", "শহর", "city", "night", "office", "business", "रात", "शहर").any { it in lower } -> BackgroundTheme.CITY_NIGHT
            listOf("ঘর", "বাড়ি", "room", "home", "house", "table", "कमरा", "घर").any { it in lower } -> BackgroundTheme.ROOM
            listOf("গ্রাম", "সূর্য", "village", "tree", "sun", "গাছ", "गाँव").any { it in lower } -> BackgroundTheme.VILLAGE
            else -> fallback
        }
    }

    private fun detectMood(text: String): CharacterMood {
        val lower = text.lowercase()
        return when {
            listOf("ওরে", "অবাক", "wow", "whoa", "surprise", "what!", "वाह", "अरे").any { it in lower } -> CharacterMood.SURPRISED
            listOf("রাগ", "angry", "mad", "stop", "गुस्सा").any { it in lower } -> CharacterMood.ANGRY
            listOf("দুঃখ", "কান্না", "sad", "cry", "sorry", "दुख").any { it in lower } -> CharacterMood.SAD
            listOf("দারুণ", "বাহ", "!", "amazing", "awesome", "great", "offer", "ज़बरदस्त").any { it in lower } -> CharacterMood.EXCITED
            else -> CharacterMood.HAPPY
        }
    }

    private fun pickCastFor(
        text: String,
        lang: AppLanguage,
        primaryVoiceId: String,
        secondaryVoiceId: String,
    ): Pair<SceneCharacter, SceneCharacter> {
        val lower = text.lowercase()
        val t1 = when {
            listOf("দোকান", "shop", "दुकान").any { it in lower } -> CharacterType.BOY
            listOf("রোবট", "robot", "रोबोट").any { it in lower } -> CharacterType.ROBOT
            listOf("শিক্ষক", "teacher", "गुरुजी").any { it in lower } -> CharacterType.STUDENT
            else -> CharacterType.BOY
        }
        val t2 = when {
            listOf("দোকান", "shop", "दुकान").any { it in lower } -> CharacterType.SHOPKEEPER
            listOf("রোবট", "robot", "रोबोट").any { it in lower } -> CharacterType.ROBOT
            listOf("শিক্ষক", "teacher", "गुरुजी").any { it in lower } -> CharacterType.TEACHER
            listOf("দাদু", "grandpa", "दादा").any { it in lower } -> CharacterType.ELDER
            else -> CharacterType.GIRL
        }
        return SceneCharacter(
            type = t1.name,
            name = t1.defaultNameFor(lang),
            mood = CharacterMood.HAPPY.name,
            action = BodyAction.TALK.name,
            voiceId = primaryVoiceId,
            shirtColorHex = t1.defaultShirtColor(),
            skinColorHex = t1.defaultSkinColor(),
        ) to SceneCharacter(
            type = t2.name,
            name = t2.defaultNameFor(lang),
            mood = CharacterMood.HAPPY.name,
            action = BodyAction.IDLE.name,
            voiceId = secondaryVoiceId,
            shirtColorHex = t2.defaultShirtColor(),
            skinColorHex = t2.defaultSkinColor(),
        )
    }

    private fun defaultLinesFor(lang: AppLanguage): List<String> = when (lang) {
        AppLanguage.BENGALI -> listOf(
            "আরে মিনা! দেখো আজকে আমাদের গ্রামের আকাশটা কত সুন্দর!",
            "হ্যাঁ খোকন! চলো আজ নদীর ঘাটে গিয়ে নৌকায় ঘুরে আসি!",
            "ওরে বাবা! ওই দেখো নদীর পাড়ে রোবো-১ আমাদের ডাকছে!"
        )
        AppLanguage.HINDI -> listOf(
            "नमस्ते मीना! आज हमारे गाँव की सुबह कितनी प्यारी है!",
            "हाँ राजू! चलो आज नदी के किनारे घूमने चलते हैं!",
            "वाह! वहाँ देखो हमारा रोबोट दोस्त इंतज़ार कर रहा है!"
        )
        AppLanguage.ENGLISH -> listOf(
            "Hey Maya! Look how bright and sunny the village looks today!",
            "Yes Leo! Let us take a ride down by the river ghat!",
            "Whoa! Robo-1 is waiting for us near the school yard!"
        )
    }
}
