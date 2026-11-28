package com.claypet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claypet.app.model.*
import com.claypet.app.ui.components.IsometricMiniRoomView

@Composable
fun MiniRoomHubScreen(
    activeSpecies: PetSpecies,
    customization: PetCustomization,
    overlayState: AppOverlayState,
    onSelectSpecies: (PetSpecies) -> Unit,
    onToggleScreenPlay: (Boolean) -> Unit,
    onOpenScanCustomizer: () -> Unit
) {
    val speciesItems = remember(activeSpecies) {
        RoomItem.entries.filter { it.species == activeSpecies }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F3EB))
    ) {
        // Upper 58%: Spacious Isometric 3D Species-Dedicated Mini Room Diorama
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.15f)
        ) {
            IsometricMiniRoomView(
                customization = customization,
                overlayState = overlayState,
                modifier = Modifier.fillMaxSize()
            )

            // Top floating room badge & interaction guide pill
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xE6FFFFFF))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF4C542))
                    )
                    Text(
                        text = "${activeSpecies.roomTitle} • ${activeSpecies.roomThemeDesc}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF332B25)
                    )
                }

                Text(
                    text = "💡 펫 터치: 애교 반응 | 길게 눌러 드래그: 목덜미 들어 이동 | 더블 탭: 고스트 모드",
                    fontSize = 10.5.sp,
                    color = Color(0xFF5D5146),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xCCFFFDF8))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // Quick AI Scan & Customizer Button at Top-End
            FilledTonalButton(
                onClick = onOpenScanCustomizer,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF2B221C),
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("AI 스캔 · 편집", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }

            // Occasional Mini-Room Toy Crossover Toast Banner when active
            if (overlayState.currentCarriedToyName != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xEE2B221C))
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.Toys,
                        contentDescription = null,
                        tint = Color(0xFFF4C542),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "깜짝 이벤트! ${activeSpecies.korName}가 미니 룸에서 [${overlayState.currentCarriedToyName}]을(를) 물고 나왔어요!",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Bottom Rounded White Control Sheet (matching UI mockup)
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = Color.White,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.95f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Prominent Warm Yellow Toggle Bar: "Screen Play ON / 화면에 꺼내기"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (overlayState.screenPlayEnabled) Color(0xFFFFF3CC) else Color(0xFFF5F0E8)
                        )
                        .border(
                            width = 1.5.dp,
                            color = if (overlayState.screenPlayEnabled) Color(0xFFF4C542) else Color(0xFFE5DDD0),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (overlayState.screenPlayEnabled)
                                "Screen Play ON / 화면에 꺼내기 실행 중"
                            else
                                "Screen Play OFF / 미니 룸 대기 중",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF2B221C)
                        )
                        Text(
                            text = "아이콘 1개 크기 소형 오버레이 · 가끔 장난감 휴대(10~15%)",
                            fontSize = 11.sp,
                            color = Color(0xFF7D7065)
                        )
                    }
                    Switch(
                        checked = overlayState.screenPlayEnabled,
                        onCheckedChange = { enabled -> onToggleScreenPlay(enabled) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF2B221C),
                            checkedTrackColor = Color(0xFFF4C542)
                        )
                    )
                }

                // 2. Three-Tab Segmented Species Switcher (Dog | Cat | Gecko -> switches to each dedicated Mini Room)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF4EFE7))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PetSpecies.entries.forEach { species ->
                        val selected = species == activeSpecies
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (selected) Color.White else Color.Transparent)
                                .clickable { onSelectSpecies(species) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${species.engName} (${species.korName} 방)",
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (selected) Color(0xFF2B221C) else Color(0xFF7D7065)
                            )
                        }
                    }
                }

                // 3. Species-Dedicated Decoration Inventory Cards Row
                Text(
                    text = "${activeSpecies.roomTitle} 전용 꾸미기 인벤토리 (터치하여 배치/해제)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF5D5146)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    speciesItems.forEach { item ->
                        val isPlaced = customization.enabledRoomItems.contains(item.id)
                        Column(
                            modifier = Modifier
                                .width(84.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isPlaced) Color(0xFFFFF8E6) else Color(0xFFF6F2EC))
                                .border(
                                    width = if (isPlaced) 1.8.dp else 1.dp,
                                    color = if (isPlaced) Color(0xFFF4C542) else Color(0xFFE3DBD0),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    PetRepository.toggleRoomItem(activeSpecies, item.id)
                                }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = item.engTitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF2B221C)
                            )
                            Text(
                                text = item.korTitle,
                                fontSize = 10.sp,
                                color = Color(0xFF6E6257),
                                maxLines = 1
                            )
                            Text(
                                text = if (isPlaced) "배치됨 ✓" else "보관 중",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPlaced) Color(0xFFD19600) else Color(0xFF9C8F82)
                            )
                        }
                    }
                }

                // 4. Smart Overlay Context & Feature Quick Trigger Bar (Features #2, #4, #5)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = {
                            PetRepository.updateOverlayState {
                                it.copy(
                                    isGhostMode = !it.isGhostMode,
                                    ghostModeRemainingSec = if (!it.isGhostMode) 30 else 0
                                )
                            }
                        },
                        label = {
                            Text(
                                if (overlayState.isGhostMode) "Ghost Mode ON (터치 통과)" else "Ghost Mode (더블탭)",
                                fontSize = 11.sp
                            )
                        }
                    )
                    AssistChip(
                        onClick = {
                            PetRepository.updateOverlayState {
                                it.copy(isChargingDetected = !it.isChargingDetected)
                            }
                        },
                        label = {
                            Text(
                                if (overlayState.isChargingDetected) "⚡ USB-C 충전 온열 ON" else "⚡ 충전 온열 반응 테스트",
                                fontSize = 11.sp
                            )
                        }
                    )
                    AssistChip(
                        onClick = {
                            PetRepository.updateOverlayState {
                                it.copy(isMusicPlayingSimulated = !it.isMusicPlayingSimulated)
                            }
                        },
                        label = {
                            Text(
                                if (overlayState.isMusicPlayingSimulated) "🎵 음악 리듬 반응 ON" else "🎵 음악 재생 연동",
                                fontSize = 11.sp
                            )
                        }
                    )
                    AssistChip(
                        onClick = {
                            val toy = if (overlayState.currentCarriedToyName == null)
                                PetRepository.rollOccasionalToyCarry(activeSpecies, forceCarry = true)
                            else null
                            PetRepository.updateOverlayState {
                                it.copy(currentCarriedToyName = toy)
                            }
                        },
                        label = {
                            Text(
                                if (overlayState.currentCarriedToyName != null) "🧸 장난감 넣어두기" else "🧸 장난감 깜짝 휴대(15%)",
                                fontSize = 11.sp
                            )
                        }
                    )
                }
            }
        }
    }
}
