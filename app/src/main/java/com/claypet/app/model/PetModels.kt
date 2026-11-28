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
    val roomTitle: String,
    val roomThemeDesc: String
) {
    DOG("강아지", "Dog", "Dog Room", "따뜻한 원목 마루 & 코지 홈 테마"),
    CAT("고양이", "Cat", "Cat Room", "포근한 크림·살구빛 파스텔 카펫 테마"),
    GECKO("도마뱀", "Gecko", "Gecko Vivarium", "따뜻한 샌드·테라코타 자연 비바리움 테마")
}

enum class EarShape(val label: String) {
    FLOPPY("처진 귀"),
    POINTED("쫑긋 선 귀"),
    FOLDED("접힌 귀")
}

enum class TailShape(val label: String) {
    LONG("긴 꼬리"),
    STUBBY("짧은 단미"),
    PLUMP_GECKO("통통 게코 꼬리")
}

enum class PetPersonality(
    val korLabel: String,
    val engLabel: String,
    val speedMultiplier: Float,
    val toyCarryChance: Float,
    val description: String
) {
    ACTIVE("활발함", "Active", 1.55f, 0.15f, "오버레이 이동 속도가 빠르고 미니 룸 장난감을 가끔 물어옴"),
    CALM("얌전함", "Calm", 0.55f, 0.10f, "하단 독(Dock)이나 위젯 위에서 낮잠·그루밍을 자주 즐김"),
    CURIOUS("호기심", "Curious", 1.15f, 0.13f, "터치 지점, 충전 포트, 화면 가장자리를 따라다니며 구경함")
}

enum class RoomItem(
    val id: String,
    val species: PetSpecies,
    val engTitle: String,
    val korTitle: String,
    val category: String
) {
    // Dog Room Exclusive Items
    DOG_CUSHION("dog_cushion", PetSpecies.DOG, "Cushion", "도넛 강아지 방석", "휴식처"),
    DOG_FRAME("dog_frame", PetSpecies.DOG, "Frame", "뼈다귀 액자", "벽면"),
    DOG_BOWL("dog_bowl", PetSpecies.DOG, "Bowl", "사료·물그릇 세트", "가구"),
    DOG_TOY("dog_toy", PetSpecies.DOG, "Toy", "개껌 & 미니 공", "장난감"),

    // Cat Room Exclusive Items
    CAT_TOWER("cat_tower", PetSpecies.CAT, "Tower", "다단 캣타워·스크래처", "가구"),
    CAT_CUSHION("cat_cushion", PetSpecies.CAT, "Cushion", "원형 살구 쿠션", "휴식처"),
    CAT_FRAME("cat_frame", PetSpecies.CAT, "Frame", "고양이 발바닥 액자", "벽면"),
    CAT_YARN("cat_yarn", PetSpecies.CAT, "Yarn", "파스텔 털실 뭉치", "장난감"),

    // Gecko Vivarium Exclusive Items
    GECKO_STONE("gecko_stone", PetSpecies.GECKO, "Stone", "일광욕 온열 바위", "휴식처"),
    GECKO_BRANCH("gecko_branch", PetSpecies.GECKO, "Branch", "등반용 유목 가지", "가구"),
    GECKO_CAVE("gecko_cave", PetSpecies.GECKO, "Cave", "테라코타 은신처 동굴", "은신처"),
    GECKO_PLANT("gecko_plant", PetSpecies.GECKO, "Plant", "다육식물 & 잎 액자", "소품")
}

data class PetCustomization(
    val species: PetSpecies,
    val customName: String,
    val earShape: EarShape,
    val tailShape: TailShape,
    val accentColorIndex: Int, // 0: Warm Yellow/Apricot, 1: Pastel Cocoa/Gray, 2: Soft Mint/Sand, 3: Rose Cream
    val spotPatternCount: Int, // 0..3 spots brushed on body
    val isOddEye: Boolean,
    val leftEyeColorHex: Long,
    val rightEyeColorHex: Long,
    val personality: PetPersonality,
    val enabledRoomItems: Set<String>
)

data class AppOverlayState(
    val activeSpecies: PetSpecies = PetSpecies.DOG,
    val screenPlayEnabled: Boolean = false,
    val isGhostMode: Boolean = false,
    val ghostModeRemainingSec: Int = 0,
    val isKeyboardAvoidanceSimulated: Boolean = false,
    val isChargingDetected: Boolean = false,
    val batteryPct: Int = 85,
    val isMusicPlayingSimulated: Boolean = false,
    val tiltRollDeg: Float = 0f,
    val tiltPitchDeg: Float = 0f,
    val currentCarriedToyName: String? = null
)

object PetRepository {
    private const val PREF_NAME = "clay_pet_prefs"
    private lateinit var prefs: SharedPreferences

    private val defaultCustomizations = mapOf(
        PetSpecies.DOG to PetCustomization(
            species = PetSpecies.DOG,
            customName = "보리 (Dog)",
            earShape = EarShape.FLOPPY,
            tailShape = TailShape.STUBBY,
            accentColorIndex = 0,
            spotPatternCount = 1,
            isOddEye = false,
            leftEyeColorHex = 0xFF1F1B1A,
            rightEyeColorHex = 0xFF1F1B1A,
            personality = PetPersonality.ACTIVE,
            enabledRoomItems = setOf("dog_cushion", "dog_frame", "dog_bowl", "dog_toy")
        ),
        PetSpecies.CAT to PetCustomization(
            species = PetSpecies.CAT,
            customName = "치즈 (Cat)",
            earShape = EarShape.POINTED,
            tailShape = TailShape.LONG,
            accentColorIndex = 1,
            spotPatternCount = 2,
            isOddEye = true,
            leftEyeColorHex = 0xFF1F1B1A,
            rightEyeColorHex = 0xFF3B6E8C,
            personality = PetPersonality.CALM,
            enabledRoomItems = setOf("cat_tower", "cat_cushion", "cat_frame", "cat_yarn")
        ),
        PetSpecies.GECKO to PetCustomization(
            species = PetSpecies.GECKO,
            customName = "망고 (Gecko)",
            earShape = EarShape.FOLDED,
            tailShape = TailShape.PLUMP_GECKO,
            accentColorIndex = 0,
            spotPatternCount = 3,
            isOddEye = false,
            leftEyeColorHex = 0xFF1A1716,
            rightEyeColorHex = 0xFF1A1716,
            personality = PetPersonality.CURIOUS,
            enabledRoomItems = setOf("gecko_stone", "gecko_branch", "gecko_cave", "gecko_plant")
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

    fun toggleRoomItem(species: PetSpecies, itemId: String) {
        updateCustomization(species) { current ->
            val nextSet = current.enabledRoomItems.toMutableSet()
            if (nextSet.contains(itemId)) {
                nextSet.remove(itemId)
            } else {
                nextSet.add(itemId)
            }
            current.copy(enabledRoomItems = nextSet)
        }
    }

    fun updateOverlayState(updater: (AppOverlayState) -> AppOverlayState) {
        _overlayState.value = updater(_overlayState.value)
    }

    fun rollOccasionalToyCarry(species: PetSpecies, forceCarry: Boolean = false): String? {
        val config = _customizations.value[species] ?: return null
        // 10~15% probability easter-egg when taking pet out to screen overlay (or forced preview)
        val chance = config.personality.toyCarryChance
        val roll = kotlin.random.Random.nextFloat()
        if (!forceCarry && roll > chance) return null

        return when (species) {
            PetSpecies.DOG -> if (config.enabledRoomItems.contains("dog_toy")) "미니 개껌 & 공" else null
            PetSpecies.CAT -> if (config.enabledRoomItems.contains("cat_yarn")) "파스텔 털실 뭉치" else null
            PetSpecies.GECKO -> if (config.enabledRoomItems.contains("gecko_plant")) "미니 다육 잎 & 조약돌" else null
        }
    }

    fun accentPaletteFor(species: PetSpecies, index: Int): Color {
        return when (species) {
            PetSpecies.DOG -> when (index % 4) {
                0 -> Color(0xFFF3C33E) // Warm Mustard Yellow (Reference Puppy Ear & Collar)
                1 -> Color(0xFFD9A373) // Caramel Latte Clay
                2 -> Color(0xFF9EA5AB) // Soft Ash Gray
                else -> Color(0xFFE8A598) // Warm Rose Clay
            }
            PetSpecies.CAT -> when (index % 4) {
                0 -> Color(0xFFF3B386) // Pastel Apricot Calico
                1 -> Color(0xFFF2AD78) // Cream & Apricot/Gray Calico (Reference Cat)
                2 -> Color(0xFF8C969E) // Soft Russian Blue Gray
                else -> Color(0xFFE5C185) // Butter Cheese Tabby
            }
            PetSpecies.GECKO -> when (index % 4) {
                0 -> Color(0xFFF6D973) // Butter Pastel Yellow Gecko (Reference Gecko)
                1 -> Color(0xFFEFA87A) // Terracotta Tangerine Gecko
                2 -> Color(0xFFA9D1B1) // Pastel Mint Moss Gecko
                else -> Color(0xFFE7CBE6) // Lavender Cream Gecko
            }
        }
    }
}
