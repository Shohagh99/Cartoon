package com.example.data

import com.squareup.moshi.JsonClass

enum class AppLanguage(val code: String, val nativeName: String, val localeTag: String) {
    BENGALI("bn", "বাংলা", "bn-BD"),
    ENGLISH("en", "English", "en-US"),
    HINDI("hi", "हिन्दी", "hi-IN"),
}

enum class CreationMode(val label: String, val subtitle: String) {
    AUDIO_SCRIPT("Audio + Script", "Upload MP3/WAV/M4A & sync scenes"),
    SCRIPT_ONLY("Script to Video", "Paste story, generate voice & scenes"),
    ADVERTISEMENT("Ad Generator", "Brand promos, product & CTA scenes"),
}

enum class BackgroundTheme(val label: String, val bnLabel: String, val hiLabel: String) {
    VILLAGE("Green Village", "সবুজ গ্রাম", "हरा-भरा गाँव"),
    RIVER("River Ghat", "নদীর ঘাট", "नदी का घाट"),
    SCHOOL("School Yard", "স্কুল প্রাঙ্গণ", "स्कूल प्रांगण"),
    SHOP("Village Shop", "দোকান / বাজার", "दुकान / बाज़ार"),
    CITY_NIGHT("Night City", "রাতের শহর", "रात का शहर"),
    ROOM("Cozy Room", "ঘরের ভেতর", "कमरे के अंदर"),
}

enum class CharacterType(val label: String, val defaultBnName: String, val defaultEnName: String, val defaultHiName: String) {
    BOY("Boy", "খোকন", "Leo", "राजू"),
    GIRL("Girl", "মিনা", "Maya", "मीना"),
    ELDER("Elder", "দাদু", "Grandpa", "दादाजी"),
    ROBOT("Robot", "রোবো-১", "Robo-1", "रोबो-1"),
    FATHER("Father", "বাবা", "Dad", "पिताजी"),
    MOTHER("Mother", "মা", "Mom", "माँ"),
    TEACHER("Teacher", "শিক্ষক", "Teacher", "शिक्षक"),
    STUDENT("Student", "ছাত্র", "Sam", "छात्र"),
    BUSINESSMAN("Businessman", "ব্যবসায়ী", "Alex", "व्यापारी"),
    SHOPKEEPER("Shopkeeper", "করিম চাচা", "Mr. Patel", "दुकानदार"),
    CUSTOMER("Customer", "ক্রেতা", "Nina", "ग्राहक"),
    FUNNY("Funny Character", "পল্টু", "Pip", "मज़ेदार"),
}

enum class CharacterMood(val label: String, val bnLabel: String) {
    HAPPY("Happy", "হাসিখুশি"),
    EXCITED("Excited", "উত্তেজিত"),
    SURPRISED("Surprised", "অবাক"),
    ANGRY("Angry", "রাগান্বিত"),
    SAD("Sad", "দুঃখী"),
}

enum class BodyAction(val label: String) {
    IDLE("Standing"),
    TALK("Talking"),
    WALK("Walking"),
    RUN("Running"),
    SIT("Sitting"),
}

enum class CameraMove(val label: String) {
    STATIC("Static"),
    ZOOM_IN("Zoom In"),
    ZOOM_OUT("Zoom Out"),
    PAN_LEFT("Pan Left"),
    PAN_RIGHT("Pan Right"),
}

enum class SfxType(val label: String, val bnLabel: String) {
    NONE("None", "সাউন্ড নেই"),
    POP("Pop", "পপ সাউন্ড"),
    BOING("Boing", "কমেডি"),
    WIN("Cheer", "জয়ধ্বনি"),
    WHOOSH("Whoosh", "উইশ"),
    LAUGH("Chuckle", "হাসি"),
}

enum class VoiceCategory(val label: String) {
    BENGALI_MALE("Bengali Male"),
    BENGALI_FEMALE("Bengali Female"),
    FUNNY_CARTOON("Funny Cartoon"),
    CHILD_FICTIONAL("Child Fictional"),
    STORYTELLING("Storytelling"),
    ADVERTISEMENT("Professional Ad"),
    ENGLISH("English Voices"),
    HINDI("Hindi Voices"),
}

enum class VoiceStyle(val label: String) {
    FRIENDLY("Friendly"),
    FUNNY("Funny"),
    EMOTIONAL("Emotional"),
    SERIOUS("Serious"),
    EXCITED("Excited"),
    PROFESSIONAL("Professional"),
    DRAMATIC("Dramatic"),
}

data class VoiceProfile(
    val id: String,
    val name: String,
    val category: VoiceCategory,
    val style: VoiceStyle,
    val language: AppLanguage,
    val pitch: Float,
    val rate: Float,
    val sampleText: String,
)

enum class AspectRatioOption(val label: String, val ratioText: String, val widthWeight: Int, val heightWeight: Int) {
    LANDSCAPE_16_9("YouTube Landscape", "16:9", 16, 9),
    PORTRAIT_9_16("Reels / Shorts", "9:16", 9, 16),
    SQUARE_1_1("Social Square", "1:1", 1, 1),
}

enum class ResolutionOption(val label: String, val shortSide: Int, val badge: String) {
    HD_720P("720p HD", 720, "HD"),
    FULL_HD_1080P("1080p Full HD", 1080, "FHD"),
    UHD_4K("4K Ultra HD", 2160, "4K"),
}

@JsonClass(generateAdapter = true)
data class SceneCharacter(
    val characterId: String = "",
    val type: String = CharacterType.BOY.name,
    val name: String = "খোকন",
    val mood: String = CharacterMood.HAPPY.name,
    val action: String = BodyAction.TALK.name,
    val voiceId: String = "bn_male_warm",
    val shirtColorHex: Long = 0xFFF97316,
    val skinColorHex: Long = 0xFFFED7AA,
    val hairColorHex: Long = 0xFF1E293B,
)

@JsonClass(generateAdapter = true)
data class CartoonScene(
    val id: String,
    val title: String = "Scene",
    val background: String = BackgroundTheme.VILLAGE.name,
    val isDuet: Boolean = true,
    val char1: SceneCharacter = SceneCharacter(),
    val char2: SceneCharacter = SceneCharacter(
        type = CharacterType.GIRL.name,
        name = "মিনা",
        voiceId = "bn_female_bright",
        shirtColorHex = 0xFFEC4899,
        skinColorHex = 0xFFFFEDD5,
    ),
    val speakerSide: Int = 1, // 1 = left, 2 = right
    val sfx: String = SfxType.POP.name,
    val cameraMove: String = CameraMove.STATIC.name,
    val dialogue: String = "",
    val durationSec: Float = 4.5f,
    val speedMultiplier: Float = 1.0f,
    val ctaHeadline: String = "",
    val ctaButtonText: String = "",
    val useIllustratedBg: Boolean = true,
)

data class VideoTemplate(
    val id: String,
    val title: String,
    val category: String,
    val language: AppLanguage,
    val mode: CreationMode,
    val aspectRatio: AspectRatioOption,
    val previewBg: BackgroundTheme,
    val description: String,
    val scenes: List<CartoonScene>,
    val overlayText: String = "",
)

data class StudioSettings(
    val defaultLanguage: AppLanguage = AppLanguage.BENGALI,
    val defaultAspectRatio: AspectRatioOption = AspectRatioOption.LANDSCAPE_16_9,
    val defaultResolution: ResolutionOption = ResolutionOption.HD_720P,
    val defaultSubtitles: Boolean = true,
    val defaultBgm: Boolean = false,
)

fun CharacterType.defaultShirtColor(): Long = when (this) {
    CharacterType.BOY -> 0xFFF97316
    CharacterType.GIRL -> 0xFFEC4899
    CharacterType.ELDER -> 0xFFE2E8F0
    CharacterType.ROBOT -> 0xFF64748B
    CharacterType.FATHER -> 0xFF0EA5E9
    CharacterType.MOTHER -> 0xFF14B8A6
    CharacterType.TEACHER -> 0xFF8B5CF6
    CharacterType.STUDENT -> 0xFF3B82F6
    CharacterType.BUSINESSMAN -> 0xFF334155
    CharacterType.SHOPKEEPER -> 0xFFF59E0B
    CharacterType.CUSTOMER -> 0xFF10B981
    CharacterType.FUNNY -> 0xFFA855F7
}

fun CharacterType.defaultSkinColor(): Long = when (this) {
    CharacterType.ROBOT -> 0xFF94A3B8
    CharacterType.ELDER -> 0xFFFDE68A
    CharacterType.GIRL, CharacterType.MOTHER -> 0xFFFFEDD5
    else -> 0xFFFED7AA
}

fun CharacterType.defaultNameFor(lang: AppLanguage): String = when (lang) {
    AppLanguage.BENGALI -> defaultBnName
    AppLanguage.ENGLISH -> defaultEnName
    AppLanguage.HINDI -> defaultHiName
}

fun BackgroundTheme.displayName(lang: AppLanguage): String = when (lang) {
    AppLanguage.BENGALI -> bnLabel
    AppLanguage.ENGLISH -> label
    AppLanguage.HINDI -> hiLabel
}

fun safeEnumValueOf(raw: String, fallback: BackgroundTheme = BackgroundTheme.VILLAGE): BackgroundTheme =
    BackgroundTheme.entries.firstOrNull { it.name == raw } ?: fallback

fun safeCharType(raw: String): CharacterType =
    CharacterType.entries.firstOrNull { it.name == raw } ?: CharacterType.BOY

fun safeMood(raw: String): CharacterMood =
    CharacterMood.entries.firstOrNull { it.name == raw } ?: CharacterMood.HAPPY

fun safeAction(raw: String): BodyAction =
    BodyAction.entries.firstOrNull { it.name == raw } ?: BodyAction.TALK

fun safeCamera(raw: String): CameraMove =
    CameraMove.entries.firstOrNull { it.name == raw } ?: CameraMove.STATIC

fun safeSfx(raw: String): SfxType =
    SfxType.entries.firstOrNull { it.name == raw } ?: SfxType.NONE

fun safeLanguage(raw: String): AppLanguage =
    AppLanguage.entries.firstOrNull { it.name == raw } ?: AppLanguage.BENGALI

fun safeAspect(raw: String): AspectRatioOption =
    AspectRatioOption.entries.firstOrNull { it.name == raw } ?: AspectRatioOption.LANDSCAPE_16_9

fun safeMode(raw: String): CreationMode =
    CreationMode.entries.firstOrNull { it.name == raw } ?: CreationMode.SCRIPT_ONLY

fun safeResolution(raw: String): ResolutionOption =
    ResolutionOption.entries.firstOrNull { it.name == raw } ?: ResolutionOption.HD_720P
