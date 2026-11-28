package com.claypet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claypet.app.model.*
import com.claypet.app.ui.components.ClayPet3DCanvas
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Interactive Preview & Testbed for Smart Overlay Features (#2, #4, #5)
 * matching `smart_overlay_features_ui.jpg` and `compact_screen_overlay_ui.jpg`:
 * - Mode 1: Smart Keyboard Avoidance & Ghost Mode (터치 통과 ON)
 * - Mode 2: Context-Aware USB-C Charging Port Thermal Basking (Gecko flat on port) & Music Widget Reaction
 * - Mode 3: Compact (~1 app icon size) Home Screen Roaming & Occasional Mini-Room Toy Crossover (10~15% probability)
 */
@Composable
fun SmartOverlayLabScreen(
    activeSpecies: PetSpecies,
    customization: PetCustomization,
    overlayState: AppOverlayState,
    onSelectSpecies: (PetSpecies) -> Unit,
    onToggleRealSystemOverlay: (Boolean) -> Unit
) {
    var labSceneMode by remember { mutableIntStateOf(0) } // 0: Keyboard & Ghost, 1: Charging & Music, 2: Home Icon & Toy Crossover
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isTapped by remember { mutableStateOf(false) }
    var isScruffDragged by remember { mutableStateOf(false) }

    LaunchedEffect(labSceneMode) {
        dragOffsetX = 0f
        dragOffsetY = 0f
    }

    LaunchedEffect(isTapped) {
        if (isTapped) {
            delay(1600L)
            isTapped = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F2E9))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Scene selector pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFEBE3D5))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                "① 키보드 회피·고스트",
                "② 충전 온열·음악 연동",
                "③ 소형 아이콘·장난감"
            ).forEachIndexed { idx, label ->
                val selected = labSceneMode == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) Color.White else Color.Transparent)
                        .clickable { labSceneMode = idx }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (selected) Color(0xFF2B221C) else Color(0xFF6E6257)
                    )
                }
            }
        }

        // Species Selector Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PetSpecies.entries.forEach { species ->
                val selected = species == activeSpecies
                FilterChip(
                    selected = selected,
                    onClick = { onSelectSpecies(species) },
                    label = { Text("${species.engName} (${species.korName})", fontSize = 12.sp) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Simulated Android Phone Screen Canvas
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF9)),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (labSceneMode) {
                    0 -> KeyboardAndGhostModeScene(
                        overlayState = overlayState,
                        onToggleKeyboard = {
                            PetRepository.updateOverlayState {
                                it.copy(isKeyboardAvoidanceSimulated = !it.isKeyboardAvoidanceSimulated)
                            }
                        },
                        onToggleGhost = {
                            PetRepository.updateOverlayState {
                                it.copy(
                                    isGhostMode = !it.isGhostMode,
                                    ghostModeRemainingSec = if (!it.isGhostMode) 30 else 0
                                )
                            }
                        }
                    )

                    1 -> ChargingAndMusicScene(
                        overlayState = overlayState,
                        onToggleCharging = {
                            PetRepository.updateOverlayState {
                                it.copy(isChargingDetected = !it.isChargingDetected)
                            }
                        },
                        onToggleMusic = {
                            PetRepository.updateOverlayState {
                                it.copy(isMusicPlayingSimulated = !it.isMusicPlayingSimulated)
                            }
                        }
                    )

                    else -> HomeGridAndToyCrossoverScene(
                        activeSpecies = activeSpecies,
                        overlayState = overlayState,
                        onRollToy = {
                            val toy = PetRepository.rollOccasionalToyCarry(activeSpecies, forceCarry = true)
                            PetRepository.updateOverlayState {
                                it.copy(currentCarriedToyName = toy)
                            }
                        }
                    )
                }

                // Compact ~1 App Icon Size Pet Overlay (58.dp) positioned according to context
                val alignment = when {
                    labSceneMode == 0 && overlayState.isKeyboardAvoidanceSimulated -> Alignment.CenterEnd
                    labSceneMode == 1 && overlayState.isChargingDetected -> Alignment.BottomCenter
                    activeSpecies == PetSpecies.GECKO && labSceneMode == 2 -> Alignment.CenterEnd
                    else -> Alignment.BottomEnd
                }

                Column(
                    modifier = Modifier
                        .align(alignment)
                        .padding(
                            bottom = if (labSceneMode == 1 && overlayState.isChargingDetected) 38.dp else 64.dp,
                            end = if (labSceneMode == 1 && overlayState.isChargingDetected) 0.dp else 18.dp
                        )
                        .offset {
                            IntOffset(dragOffsetX.roundToInt(), dragOffsetY.roundToInt())
                        }
                        .pointerInput(activeSpecies) {
                            detectTapGestures(
                                onTap = { isTapped = true },
                                onDoubleTap = {
                                    PetRepository.updateOverlayState {
                                        it.copy(
                                            isGhostMode = !it.isGhostMode,
                                            ghostModeRemainingSec = if (!it.isGhostMode) 30 else 0
                                        )
                                    }
                                }
                            )
                        }
                        .pointerInput(activeSpecies) {
                            detectDragGestures(
                                onDragStart = { isScruffDragged = true },
                                onDragEnd = { isScruffDragged = false },
                                onDragCancel = { isScruffDragged = false },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragOffsetX += amount.x
                                    dragOffsetY += amount.y
                                }
                            )
                        },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (overlayState.isGhostMode) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xDD263238))
                                .border(1.dp, Color.White, RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Ghost Mode (터치 통과 ON)",
                                fontSize = 10.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                    }

                    // Strict ~1 App Icon Size (58.dp)
                    ClayPet3DCanvas(
                        customization = customization,
                        modifier = Modifier.size(58.dp),
                        isWalking = !isScruffDragged && !(labSceneMode == 1 && overlayState.isChargingDetected),
                        isTappedReaction = isTapped,
                        isScruffDragged = isScruffDragged,
                        isChargingBasking = (labSceneMode == 1 && overlayState.isChargingDetected) || overlayState.isChargingDetected,
                        isMusicSwaying = overlayState.isMusicPlayingSimulated,
                        isLowBatteryYawn = overlayState.batteryPct <= 15,
                        isGhostMode = overlayState.isGhostMode,
                        carriedToyName = overlayState.currentCarriedToyName
                    )
                }
            }
        }

        // Real System Overlay Launch Bar
        Button(
            onClick = { onToggleRealSystemOverlay(!overlayState.screenPlayEnabled) },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (overlayState.screenPlayEnabled) Color(0xFFD9534F) else Color(0xFF2B221C),
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Icon(
                if (overlayState.screenPlayEnabled) Icons.Default.StopCircle else Icons.Default.OpenInNew,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (overlayState.screenPlayEnabled)
                    "실제 안드로이드 화면 오버레이 중지 (미니 룸 복귀)"
                else
                    "실제 안드로이드 시스템 화면 위에 펫 꺼내기 (SYSTEM_ALERT_WINDOW)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun KeyboardAndGhostModeScene(
    overlayState: AppOverlayState,
    onToggleKeyboard: () -> Unit,
    onToggleGhost: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "채팅 앱 & 스마트 키보드 회피 / 고스트 모드",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF332B25)
            )
            // Chat bubbles
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF0EAE1))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text("오늘 저녁에 산책 갈까?", fontSize = 12.sp, color = Color(0xFF332B25))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.End)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF4C542))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text("On my way home! 🐾", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF2B221C))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onToggleKeyboard) {
                    Text(
                        if (overlayState.isKeyboardAvoidanceSimulated) "키보드 내리기" else "키보드 올리기 (자동 회피)",
                        fontSize = 11.5.sp
                    )
                }
                OutlinedButton(onClick = onToggleGhost) {
                    Text(
                        if (overlayState.isGhostMode) "고스트 모드 해제" else "더블탭 고스트 모드 ON",
                        fontSize = 11.5.sp
                    )
                }
            }
        }

        // Simulated Android Gboard Keyboard at bottom
        if (overlayState.isKeyboardAvoidanceSimulated) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFE5E0D8))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "▲ 키보드 상단 툴바 테두리 (펫이 자판을 가리지 않고 여기에 올라앉음)",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF5D5146)
                )
                listOf(
                    listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
                    listOf("A", "S", "D", "F", "G", "H", "J", "K", "L"),
                    listOf("Z", "X", "C", "V", "B", "N", "M", "⌫")
                ).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(key, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChargingAndMusicScene(
    overlayState: AppOverlayState,
    onToggleCharging: () -> Unit,
    onToggleMusic: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Music Player Widget at top
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "🎵 Android Music Widget",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF332B25)
                    )
                    Text(
                        text = if (overlayState.isMusicPlayingSimulated)
                            "재생 중 • 펫이 음표와 함께 리듬에 맞춰 귀와 몸을 흔듦"
                        else
                            "일시정지 • 재생 시 펫이 리듬에 반응합니다",
                        fontSize = 11.sp,
                        color = Color(0xFF7D7065)
                    )
                }
                Button(
                    onClick = onToggleMusic,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF4C542), contentColor = Color(0xFF2B221C))
                ) {
                    Text(if (overlayState.isMusicPlayingSimulated) "음악 정지" else "음악 재생", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Gyro Tilt & Battery Status Pill
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AssistChip(
                onClick = onToggleCharging,
                label = {
                    Text(
                        if (overlayState.isChargingDetected) "⚡ USB-C 충전 중 (온열 바위 모드 ON)" else "⚡ USB-C 충전 케이블 연결 시뮬레이션",
                        fontSize = 11.5.sp
                    )
                }
            )
        }

        // Bottom USB-C Charging Port Thermal Glow Zone
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    if (overlayState.isChargingDetected) Color(0xFFFFE4BC) else Color(0xFFF2ECE2)
                )
                .border(
                    width = 1.5.dp,
                    color = if (overlayState.isChargingDetected) Color(0xFFFF9E44) else Color(0xFFE0D6C8),
                    shape = RoundedCornerShape(22.dp)
                )
                .padding(vertical = 12.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (overlayState.isChargingDetected)
                    "⚡ Charging ${overlayState.batteryPct}% • 도마뱀은 충전 단자 위를 '따뜻한 온열 바위'로 인식해 배를 깔고 일광욕합니다"
                else
                    "하단 USB-C 충전 단자 구역 (충전 연결 시 온열 구역 활성화)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF5A3E28)
            )
        }
    }
}

@Composable
private fun HomeGridAndToyCrossoverScene(
    activeSpecies: PetSpecies,
    overlayState: AppOverlayState,
    onRollToy: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "안드로이드 홈 화면 (앱 아이콘 1개 크기 비교)",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF332B25)
                )
                FilledTonalButton(
                    onClick = onRollToy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("🧸 장난감 깜짝 휴대 발동", fontSize = 11.sp)
                }
            }

            // 4x2 Grid of 56.dp Android Material App Icons to compare directly with 58.dp Compact Pet!
            val sampleApps = listOf(
                "Play" to Color(0xFFD7EFFE),
                "Chrome" to Color(0xFFFFE9C8),
                "Gmail" to Color(0xFFFFDFDF),
                "Photos" to Color(0xFFE8DFF5),
                "Maps" to Color(0xFFDDF5E3),
                "Camera" to Color(0xFFE2E8F0),
                "Notes" to Color(0xFFFFF4CC),
                "Music" to Color(0xFFFFE0EC)
            )

            for (row in 0..1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    for (col in 0..3) {
                        val (name, bg) = sampleApps[row * 4 + col]
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = name.take(1),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF332B25)
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(name, fontSize = 10.sp, color = Color(0xFF6E6257))
                        }
                    }
                }
            }
        }

        Text(
            text = when (activeSpecies) {
                PetSpecies.GECKO -> "• 도마뱀(Gecko): 화면 중앙을 가리지 않고 우측 베젤(테두리)을 따라 S자 파충류 걸음으로 기어다니며 혀로 눈알을 핥습니다."
                PetSpecies.CAT -> "• 고양이(Cat): 아이콘 1개 크기로 하단 독 주변에서 앞발 그루밍을 하며, 가끔(10~15% 확률) 미니 룸의 파스텔 털실 뭉치를 굴리고 놉니다."
                PetSpecies.DOG -> "• 강아지(Dog): 아이콘 1개 크기로 아이콘 사이를 총총 걸어 다니며, 가끔(10~15% 확률) 미니 룸의 개껌·공을 물고 나옵니다."
            },
            fontSize = 11.sp,
            color = Color(0xFF5D5146),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFF3ECE1))
                .padding(10.dp)
        )
    }
}
