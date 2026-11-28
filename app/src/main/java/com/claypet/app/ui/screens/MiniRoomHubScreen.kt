package com.claypet.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claypet.app.model.*
import com.claypet.app.ui.components.IsometricMiniRoomView

/**
 * Clean, Uncluttered Mini Room Hub Screen:
 * - Zero boxes or buttons covering the top of the Mini Room ([삭제] 2, 4 반영)
 * - Pinch-to-Zoom & Zoom slider / Reset button ([수정] 7 반영)
 * - Room Tone & Atmosphere Selector ([수정] 6 반영)
 * - Hierarchical Category -> Sub-item selector ([수정] 5 반영)
 * - Simple, clean UI without unnecessary clutter ([수정] 1 반영)
 */
@Composable
fun MiniRoomHubScreen(
    activeSpecies: PetSpecies,
    customization: PetCustomization,
    overlayState: AppOverlayState,
    onSelectSpecies: (PetSpecies) -> Unit,
    onToggleScreenPlay: (Boolean) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(DecorCategory.REST) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val subVariants = remember(activeSpecies, selectedCategory) {
        DecorVariant.entries.filter { it.species == activeSpecies && it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F2EA))
    ) {
        // Upper Area: Clean Isometric 3D Mini Room with ZERO overlapping boxes at top
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.22f)
        ) {
            IsometricMiniRoomView(
                customization = customization,
                overlayState = overlayState,
                zoomScale = zoomScale,
                panOffset = panOffset,
                onZoomPanChange = { newScale, newOffset ->
                    zoomScale = newScale
                    panOffset = newOffset
                },
                modifier = Modifier.fillMaxSize()
            )

            // Minimal Zoom badge at bottom-right corner ONLY when zoomed or to toggle 1.5x zoom
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xCCFFFFFF))
                    .border(1.dp, Color(0xFFE0D6C8), RoundedCornerShape(16.dp))
                    .clickable {
                        if (zoomScale > 1.05f) {
                            zoomScale = 1.0f
                            panOffset = Offset.Zero
                        } else {
                            zoomScale = 1.6f
                            panOffset = Offset.Zero
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (zoomScale > 1.05f) "🔍 미니 룸 확대 버튼 (${(zoomScale * 100).toInt()}%)" else "🔍 미니 룸 확대 버튼",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF423830)
                )
            }
        }

        // Bottom Simple White Control Sheet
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
                // 1. Clean "화면에 꺼내기" Toggle + Species Room Tabs in one compact row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Species Room Switcher (강아지 방 | 고양이 방 | 도마뱀 방)
                    Row(
                        modifier = Modifier
                            .weight(1.35f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFF3EEE6))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PetSpecies.entries.forEach { species ->
                            val selected = species == activeSpecies
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) Color.White else Color.Transparent)
                                    .clickable { onSelectSpecies(species) }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = species.korName,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (selected) Color(0xFF2B221C) else Color(0xFF7D7065)
                                )
                            }
                        }
                    }

                    // Screen Play ON/OFF Button
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (overlayState.screenPlayEnabled) Color(0xFFF4C542) else Color(0xFF2B221C))
                            .clickable { onToggleScreenPlay(!overlayState.screenPlayEnabled) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (overlayState.screenPlayEnabled) "화면에서 넣기" else "화면에 꺼내기",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (overlayState.screenPlayEnabled) Color(0xFF2B221C) else Color.White
                        )
                    }
                }

                // 2. Room Tone & Atmosphere Selector (#6: 방의 전체적 톤과 분위기 설정)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "방 분위기",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF5D5146)
                    )
                    RoomAtmosphere.entries.forEach { mood ->
                        val isCurrentMood = customization.roomAtmosphere == mood
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isCurrentMood) Color(0xFFFFF4D4) else Color(0xFFF6F2EC))
                                .border(
                                    width = if (isCurrentMood) 1.6.dp else 1.dp,
                                    color = if (isCurrentMood) Color(0xFFF4C542) else Color(0xFFE3DBD0),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    PetRepository.setRoomAtmosphere(activeSpecies, mood)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(mood.floorGradientTop)
                                    .border(0.8.dp, mood.trimColor, CircleShape)
                            )
                            Text(
                                text = mood.korTitle,
                                fontSize = 11.5.sp,
                                fontWeight = if (isCurrentMood) FontWeight.Bold else FontWeight.Medium,
                                color = Color(0xFF332B25)
                            )
                        }
                    }
                }

                // 3. Category Tabs (<휴식처> <액자> <가구> <장난감>) (#5: 한 아이템을 카테고리처럼 만들고 하위 항목 선택)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DecorCategory.entries.forEach { category ->
                        val isSelectedCat = selectedCategory == category
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelectedCat) Color(0xFF2B221C) else Color(0xFFF3EEE6))
                                .clickable { selectedCategory = category }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "<${category.korTitle}>",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelectedCat) Color.White else Color(0xFF6E6257)
                            )
                        }
                    }
                }

                // 4. Sub-Items inside the selected Category (하위 항목 선택 카드)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val activeVariantId = customization.selectedDecorByCategory[selectedCategory]

                    subVariants.forEach { variant ->
                        val isChosen = activeVariantId == variant.id
                        Column(
                            modifier = Modifier
                                .widthIn(min = 124.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isChosen) Color(0xFFFFF7DC) else Color(0xFFF7F4EE))
                                .border(
                                    width = if (isChosen) 2.dp else 1.dp,
                                    color = if (isChosen) Color(0xFFF4C542) else Color(0xFFE3DBD0),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    PetRepository.selectDecorVariant(
                                        species = activeSpecies,
                                        category = selectedCategory,
                                        variantId = variant.id
                                    )
                                }
                                .padding(vertical = 10.dp, horizontal = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = variant.korTitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2B221C),
                                maxLines = 1
                            )
                            Text(
                                text = if (isChosen) "배치됨 ✓" else "선택하기",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isChosen) Color(0xFFC88A00) else Color(0xFF8C7E71)
                            )
                        }
                    }
                }
            }
        }
    }
}
