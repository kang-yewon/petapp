package com.claypet.app.model

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PetSpecies(
    val korName: String,
    val engName: String,
    val roomTitle: String
) {
    DOG("강아지", "Dog", "강아지 방"),
    CAT("고양이", "Cat", "고양이 방"),
    GECKO("도마뱀", "Gecko", "도마뱀 방")
}

enum class EarShape(val label: String) {
    FLOPPY("처진 귀"),
    POINTED("쫑긋 귀"),
    FOLDED("접힌 귀")
}

enum class TailShape(val label: String) {
    LONG("긴 꼬리"),
    STUBBY("짧은 꼬리"),
    PLUMP_GECKO("통통 꼬리")
}

enum class PetPersonality(
    val korLabel: String,
    val speedMultiplier: Float,
    val toyCarryChance: Float
) {
    ACTIVE("빠름", 1.50f, 0.30f),
    CURIOUS("중간", 1.10f, 0.30f),
    CALM("느림", 0.72f, 0.30f)
}

enum class RoomAtmosphere(
    val korTitle: String,
    val leftWallColor: Color,
    val rightWallColor: Color,
    val floorGradientTop: Color,
    val floorGradientBottom: Color,
    val trimColor: Color,
    val ambientGlowColor: Color
) {
    COZY_WOOD(
        korTitle = "따뜻한 우드",
        leftWallColor = Color(0xFFFBF3E4),
        rightWallColor = Color(0xFFF2E5D0),
        floorGradientTop = Color(0xFFE4C59A),
        floorGradientBottom = Color(0xFFCFA570),
        trimColor = Color(0xFF9C7A54),
        ambientGlowColor = Color(0x33FFD584)
    ),
    PASTEL_PEACH(
        korTitle = "파스텔 살구",
        leftWallColor = Color(0xFFFFF4EE),
        rightWallColor = Color(0xFFF8E6DC),
        floorGradientTop = Color(0xFFF7D5C0),
        floorGradientBottom = Color(0xFFEBBAA0),
        trimColor = Color(0xFFB88870),
        ambientGlowColor = Color(0x33FFB694)
    ),
    SUNSET_TERRACOTTA(
        korTitle = "노을 테라코타",
        leftWallColor = Color(0xFFF7EAE0),
        rightWallColor = Color(0xFFEDD8C8),
        floorGradientTop = Color(0xFFE3B78E),
        floorGradientBottom = Color(0xFFCC9162),
        trimColor = Color(0xFF8F5C38),
        ambientGlowColor = Color(0x38FF9D5C)
    ),
    FOREST_SAGE(
        korTitle = "포레스트 세이지",
        leftWallColor = Color(0xFFEEF4EC),
        rightWallColor = Color(0xFFE0EAE0),
        floorGradientTop = Color(0xFFC8D9C2),
        floorGradientBottom = Color(0xFFA7BFA0),
        trimColor = Color(0xFF6B8565),
        ambientGlowColor = Color(0x33A6E3B2)
    ),
    MIDNIGHT_MOON(
        korTitle = "달빛 코지 밤",
        leftWallColor = Color(0xFF353B49),
        rightWallColor = Color(0xFF2B303C),
        floorGradientTop = Color(0xFF495163),
        floorGradientBottom = Color(0xFF373D4B),
        trimColor = Color(0xFF6A748A),
        ambientGlowColor = Color(0x44FFE082)
    )
}

enum class DecorCategory(val korTitle: String) {
    REST("휴식처"),
    FRAME("액자"),
    FURNITURE("가구"),
    TOY("장난감")
}

enum class DecorVariant(
    val id: String,
    val species: PetSpecies,
    val category: DecorCategory,
    val korTitle: String
) {
    // 1. DOG ROOM VARIANTS
    DOG_REST_DONUT("dog_rest_donut", PetSpecies.DOG, DecorCategory.REST, "도넛 방석"),
    DOG_REST_ROYAL("dog_rest_royal", PetSpecies.DOG, DecorCategory.REST, "체크 소파 베드"),
    DOG_REST_HOUSE("dog_rest_house", PetSpecies.DOG, DecorCategory.REST, "우드 강아지집"),

    DOG_FRAME_BONE("dog_frame_bone", PetSpecies.DOG, DecorCategory.FRAME, "뼈다귀 액자"),
    DOG_FRAME_LANDSCAPE("dog_frame_landscape", PetSpecies.DOG, DecorCategory.FRAME, "들판 풍경 액자"),
    DOG_FRAME_PORTRAIT("dog_frame_portrait", PetSpecies.DOG, DecorCategory.FRAME, "강아지 명화 액자"),

    DOG_FURN_BOWL("dog_furn_bowl", PetSpecies.DOG, DecorCategory.FURNITURE, "우드 2구 식기"),
    DOG_FURN_FOUNTAIN("dog_furn_fountain", PetSpecies.DOG, DecorCategory.FURNITURE, "세라믹 급수기"),
    DOG_FURN_RUG("dog_furn_rug", PetSpecies.DOG, DecorCategory.FURNITURE, "파스텔 원형 러그"),

    DOG_TOY_BONE("dog_toy_bone", PetSpecies.DOG, DecorCategory.TOY, "개껌"),
    DOG_TOY_ROPE("dog_toy_rope", PetSpecies.DOG, DecorCategory.TOY, "매듭 터그 로프"),
    DOG_TOY_DUCK("dog_toy_duck", PetSpecies.DOG, DecorCategory.TOY, "삑삑이 오리 인형"),

    // 2. CAT ROOM VARIANTS
    CAT_REST_PEACH("cat_rest_peach", PetSpecies.CAT, DecorCategory.REST, "살구 마카롱 쿠션"),
    CAT_REST_HAMMOCK("cat_rest_hammock", PetSpecies.CAT, DecorCategory.REST, "원목 해먹 침대"),
    CAT_REST_BASKET("cat_rest_basket", PetSpecies.CAT, DecorCategory.REST, "라탄 숨숨집 바구니"),

    CAT_FRAME_PAW("cat_frame_paw", PetSpecies.CAT, DecorCategory.FRAME, "고양이 발바닥 액자"),
    CAT_FRAME_NIGHT("cat_frame_night", PetSpecies.CAT, DecorCategory.FRAME, "밤하늘 초승달 액자"),
    CAT_FRAME_ART("cat_frame_art", PetSpecies.CAT, DecorCategory.FRAME, "고양이 드로잉 액자"),

    CAT_FURN_TOWER("cat_furn_tower", PetSpecies.CAT, DecorCategory.FURNITURE, "3단 원목 캣타워"),
    CAT_FURN_CACTUS("cat_furn_cactus", PetSpecies.CAT, DecorCategory.FURNITURE, "선인장 스크래처"),
    CAT_FURN_BOWL("cat_furn_bowl", PetSpecies.CAT, DecorCategory.FURNITURE, "도자기 높이 식기"),

    CAT_TOY_YARN("cat_toy_yarn", PetSpecies.CAT, DecorCategory.TOY, "파스텔 털실 뭉치"),
    CAT_TOY_FEATHER("cat_toy_feather", PetSpecies.CAT, DecorCategory.TOY, "깃털 낚싯대"),
    CAT_TOY_TRACK("cat_toy_track", PetSpecies.CAT, DecorCategory.TOY, "원목 공 트랙 장난감"),

    // 3. GECKO ROOM VARIANTS
    // Swapped per user request: Terracotta & Coconut Shell moved to REST (휴식처),
    // and original 3 stones (Stone, Slate, Moss) moved to FURNITURE (가구)
    GECKO_REST_CAVE("gecko_rest_cave", PetSpecies.GECKO, DecorCategory.REST, "테라코타 동굴 은신처"),
    GECKO_REST_COCONUT("gecko_rest_coconut", PetSpecies.GECKO, DecorCategory.REST, "코코넛 쉘 은신처"),

    GECKO_FRAME_LEAF("gecko_frame_leaf", PetSpecies.GECKO, DecorCategory.FRAME, "보태니컬 몬스테라 액자"),
    GECKO_FRAME_DESERT("gecko_frame_desert", PetSpecies.GECKO, DecorCategory.FRAME, "사막 오아시스 풍경 액자"),
    GECKO_FRAME_GECKO("gecko_frame_gecko", PetSpecies.GECKO, DecorCategory.FRAME, "게코 아트 포스터 액자"),

    GECKO_FURN_STONE("gecko_furn_stone", PetSpecies.GECKO, DecorCategory.FURNITURE, "온열 일광욕 바위"),
    GECKO_FURN_SLATE("gecko_furn_slate", PetSpecies.GECKO, DecorCategory.FURNITURE, "자연 적층 슬레이트"),
    GECKO_FURN_MOSS("gecko_furn_moss", PetSpecies.GECKO, DecorCategory.FURNITURE, "촉촉 이끼 쿠션석"),
    GECKO_FURN_BRANCH("gecko_furn_branch", PetSpecies.GECKO, DecorCategory.FURNITURE, "자연 유목 등반 가지"),

    GECKO_TOY_SUCCULENT("gecko_toy_succulent", PetSpecies.GECKO, DecorCategory.TOY, "다육식물"),
    GECKO_TOY_FERN("gecko_toy_fern", PetSpecies.GECKO, DecorCategory.TOY, "열대 양치식물"),
    GECKO_TOY_DISH("gecko_toy_dish", PetSpecies.GECKO, DecorCategory.TOY, "나뭇잎 워터 접시")
}

data class PetCustomization(
    val species: PetSpecies,
    val earShape: EarShape,
    val tailShape: TailShape,
    val accentColorIndex: Int,
    val spotPatternCount: Int, // 0..3 spots
    val isOddEye: Boolean,
    val leftEyeColorHex: Long,
    val rightEyeColorHex: Long,
    val personality: PetPersonality,
    val roomAtmosphere: RoomAtmosphere,
    val selectedDecorByCategory: Map<DecorCategory, String?>
)

data class AppOverlayState(
    val activeSpecies: PetSpecies = PetSpecies.DOG,
    val screenPlayEnabled: Boolean = false,
    val isGhostMode: Boolean = false,
    val ghostModeRemainingSec: Int = 0,
    val isChargingDetected: Boolean = false,
    val batteryPct: Int = 85,
    val isMusicPlayingSimulated: Boolean = false,
    val currentCarriedToyName: String? = null
)

object PetRepository {
    private const val PREF_NAME = "clay_pet_prefs_v3"
    private lateinit var prefs: SharedPreferences

    private val defaultCustomizations = mapOf(
        PetSpecies.DOG to PetCustomization(
            species = PetSpecies.DOG,
            earShape = EarShape.FLOPPY,
            tailShape = TailShape.LONG,
            accentColorIndex = 0,
            spotPatternCount = 0,
            isOddEye = false,
            leftEyeColorHex = 0xFF1A130E,
            rightEyeColorHex = 0xFF2B78C5,
            personality = PetPersonality.ACTIVE,
            roomAtmosphere = RoomAtmosphere.COZY_WOOD,
            selectedDecorByCategory = mapOf(
                DecorCategory.REST to DecorVariant.DOG_REST_DONUT.id,
                DecorCategory.FRAME to DecorVariant.DOG_FRAME_BONE.id,
                DecorCategory.FURNITURE to DecorVariant.DOG_FURN_BOWL.id,
                DecorCategory.TOY to DecorVariant.DOG_TOY_DUCK.id
            )
        ),
        PetSpecies.CAT to PetCustomization(
            species = PetSpecies.CAT,
            earShape = EarShape.POINTED,
            tailShape = TailShape.LONG,
            accentColorIndex = 0,
            spotPatternCount = 0,
            isOddEye = false,
            leftEyeColorHex = 0xFF251812,
            rightEyeColorHex = 0xFF2B78C5,
            personality = PetPersonality.CURIOUS,
            roomAtmosphere = RoomAtmosphere.PASTEL_PEACH,
            selectedDecorByCategory = mapOf(
                DecorCategory.REST to DecorVariant.CAT_REST_PEACH.id,
                DecorCategory.FRAME to DecorVariant.CAT_FRAME_PAW.id,
                DecorCategory.FURNITURE to DecorVariant.CAT_FURN_TOWER.id,
                DecorCategory.TOY to DecorVariant.CAT_TOY_FEATHER.id
            )
        ),
        PetSpecies.GECKO to PetCustomization(
            species = PetSpecies.GECKO,
            earShape = EarShape.FOLDED,
            tailShape = TailShape.PLUMP_GECKO,
            accentColorIndex = 0,
            spotPatternCount = 0, // Default 0 spots on Gecko!
            isOddEye = false,
            leftEyeColorHex = 0xFF1A1716,
            rightEyeColorHex = 0xFF1A1716,
            personality = PetPersonality.CURIOUS,
            roomAtmosphere = RoomAtmosphere.SUNSET_TERRACOTTA,
            selectedDecorByCategory = mapOf(
                DecorCategory.REST to DecorVariant.GECKO_REST_CAVE.id,
                DecorCategory.FRAME to DecorVariant.GECKO_FRAME_LEAF.id,
                DecorCategory.FURNITURE to DecorVariant.GECKO_FURN_STONE.id,
                DecorCategory.TOY to DecorVariant.GECKO_TOY_SUCCULENT.id
            )
        )
    )

    private val _customizations = MutableStateFlow(defaultCustomizations)
    val customizations: StateFlow<Map<PetSpecies, PetCustomization>> = _customizations.asStateFlow()

    private val _overlayState = MutableStateFlow(AppOverlayState())
    val overlayState: StateFlow<AppOverlayState> = _overlayState.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val savedSpecies = prefs.getString("active_species", PetSpecies.DOG.name)
            ?.let { runCatching { PetSpecies.valueOf(it) }.getOrNull() } ?: PetSpecies.DOG
        _overlayState.value = _overlayState.value.copy(activeSpecies = savedSpecies)
    }

    fun selectSpecies(species: PetSpecies) {
        _overlayState.value = _overlayState.value.copy(activeSpecies = species)
        if (::prefs.isInitialized) {
            prefs.edit().putString("active_species", species.name).apply()
        }
    }

    fun updateCustomization(species: PetSpecies, updater: (PetCustomization) -> PetCustomization) {
        val currentMap = _customizations.value.toMutableMap()
        val existing = currentMap[species] ?: defaultCustomizations.getValue(species)
        currentMap[species] = updater(existing)
        _customizations.value = currentMap
    }

    fun selectDecorVariant(species: PetSpecies, category: DecorCategory, variantId: String?) {
        updateCustomization(species) { current ->
            val nextMap = current.selectedDecorByCategory.toMutableMap()
            nextMap[category] = if (nextMap[category] == variantId) null else variantId
            current.copy(selectedDecorByCategory = nextMap)
        }
    }

    fun setRoomAtmosphere(species: PetSpecies, atmosphere: RoomAtmosphere) {
        updateCustomization(species) { current ->
            current.copy(roomAtmosphere = atmosphere)
        }
    }

    fun updateOverlayState(updater: (AppOverlayState) -> AppOverlayState) {
        _overlayState.value = updater(_overlayState.value)
    }

    fun rollOccasionalToyCarry(species: PetSpecies, forceCarry: Boolean = false): String? {
        val config = _customizations.value[species] ?: return null
        val chance = 0.30f // 30% probability per user request
        val roll = kotlin.random.Random.nextFloat()
        if (!forceCarry && roll > chance) return null
        val selectedToyId = config.selectedDecorByCategory[DecorCategory.TOY]
        return DecorVariant.entries.find { it.id == selectedToyId }?.korTitle
            ?: when (species) {
                PetSpecies.DOG -> "개껌"
                PetSpecies.CAT -> "파스텔 털실 뭉치"
                PetSpecies.GECKO -> "다육식물"
            }
    }

    fun accentPaletteFor(species: PetSpecies, index: Int): Color {
        return when (species) {
            PetSpecies.DOG -> when (index % 4) {
                0 -> Color(0xFFFFE5B4) // Reference Cream-Golden Retriever Puppy
                1 -> Color(0xFFF3C68F) // Warm Apricot Gold
                2 -> Color(0xFFFFF3DC) // Ivory Cream Puppy
                else -> Color(0xFFD9A679) // Caramel Biscuit Puppy
            }
            PetSpecies.CAT -> when (index % 4) {
                0 -> Color(0xFFFAF6F0) // Reference Siamese Cat (Cream Body + Seal Brown Points)
                1 -> Color(0xFFFFF3E0) // Warm Latte Siamese
                2 -> Color(0xFFF2ECE4) // Lilac Point Siamese
                else -> Color(0xFFFDF7F2) // Chocolate Point Siamese
            }
            PetSpecies.GECKO -> when (index % 4) {
                0 -> Color(0xFFF5E6C8) // Reference Harlequin Crested Gecko
                1 -> Color(0xFFF7E09E) // Banana Harlequin Gecko
                2 -> Color(0xFFF2D2B6) // Peach Flame Gecko
                else -> Color(0xFFDCEAD8) // Mossy Harlequin Gecko
            }
        }
    }
}
