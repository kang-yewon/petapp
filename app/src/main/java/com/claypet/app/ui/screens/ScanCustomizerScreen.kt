package com.claypet.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claypet.app.model.*
import com.claypet.app.ui.components.ClayPet3DCanvas

/**
 * Pure Pet Customizer Screen:
 * - [도마뱀]: 귀·꼬리 모양 설정 숨김, 오드아이 설정 숨김, 특기 모션 1·2 버튼을 하나의 '특기 모션' 버튼으로 통합!
 * - [강아지/고양이]: 귀·꼬리 모양, 무늬 점(0~3개), 오드아이, 특기 모션 1(고양이 그루밍 / 강아지 냄새맡기) 및 특기 모션 2(야옹 / 짖기) 모두 즉시 반영!
 * - 이동 활발함 설정: '빠름', '중간', '느림' 3단계로 변경!
 */
@Composable
fun ScanCustomizerScreen(
    activeSpecies: PetSpecies,
    customization: PetCustomization,
    onSelectSpecies: (PetSpecies) -> Unit
) {
    var previewPoseIndex by remember(activeSpecies) { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F2EA))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Species Selector Segmented Row (강아지 | 고양이 | 도마뱀)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PetSpecies.entries.forEach { species ->
                val isSelected = species == activeSpecies
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) Color(0xFFF4C542) else Color.Transparent)
                        .clickable { onSelectSpecies(species) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = species.korName,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color(0xFF2B221C) else Color(0xFF6E6257)
                    )
                }
            }
        }

        // 3D Preview Stage
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(195.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFFFFAF1), Color(0xFFF0E4D2))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawOval(
                            color = Color(0xFFE3D3BC),
                            topLeft = Offset(size.width * 0.14f, size.height * 0.72f),
                            size = androidx.compose.ui.geometry.Size(size.width * 0.72f, size.height * 0.16f)
                        )
                    }

                    ClayPet3DCanvas(
                        customization = customization,
                        modifier = Modifier.size(152.dp),
                        isWalking = previewPoseIndex == 1,
                        idleActionVariant = when {
                            activeSpecies == PetSpecies.GECKO && previewPoseIndex == 2 -> 1
                            previewPoseIndex == 2 -> 1 // Cat Grooming / Dog Sniffing
                            previewPoseIndex == 3 -> 2 // Cat Meow / Dog Bark
                            else -> 0
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Pose Preview Selector Pills:
                // Gecko has 3 buttons ("기본 자세", "걷는 모습", "특기 모션") while Dog & Cat have 4 buttons!
                val poseLabels = if (activeSpecies == PetSpecies.GECKO) {
                    listOf("기본 자세", "걷는 모습", "특기 모션")
                } else {
                    listOf("기본 자세", "걷는 모습", "특기 모션 1", "특기 모션 2")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    poseLabels.forEachIndexed { idx, label ->
                        val selected = previewPoseIndex == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Color(0xFF2B221C) else Color(0xFFF3EEE6))
                                .clickable { previewPoseIndex = idx }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else Color(0xFF6E6257)
                            )
                        }
                    }
                }
            }
        }

        // Customization Options Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. 귀 & 꼬리 모양 (도마뱀에서는 숨김!)
                if (activeSpecies != PetSpecies.GECKO) {
                    Text(
                        text = "귀 · 꼬리 모양",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF332B25)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EarShape.entries.forEach { ear ->
                            val selected = customization.earShape == ear
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) Color(0xFF2B221C) else Color(0xFFF4EFE7))
                                    .clickable {
                                        PetRepository.updateCustomization(activeSpecies) {
                                            it.copy(earShape = ear)
                                        }
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ear.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else Color(0xFF5D5146)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TailShape.entries.forEach { tail ->
                            val selected = customization.tailShape == tail
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) Color(0xFF2B221C) else Color(0xFFF4EFE7))
                                    .clickable {
                                        PetRepository.updateCustomization(activeSpecies) {
                                            it.copy(tailShape = tail)
                                        }
                                    }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tail.label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else Color(0xFF5D5146)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF0E9DF))
                }

                // 2. 색상 · 무늬 (+ 강아지/고양이만 오드아이 표시, 도마뱀은 오드아이 숨김!)
                Text(
                    text = if (activeSpecies == PetSpecies.GECKO) "색상 · 무늬 점" else "색상 · 무늬 점 · 오드아이",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF332B25)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (idx in 0..3) {
                            val swatchColor = PetRepository.accentPaletteFor(activeSpecies, idx)
                            val isCurrent = customization.accentColorIndex == idx
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (isCurrent) 3.dp else 1.dp,
                                        color = if (isCurrent) Color(0xFF2B221C) else Color(0xFFD5C8B8),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        PetRepository.updateCustomization(activeSpecies) {
                                            it.copy(accentColorIndex = idx)
                                        }
                                    }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF4EFE7))
                            .clickable {
                                PetRepository.updateCustomization(activeSpecies) {
                                    it.copy(spotPatternCount = (it.spotPatternCount + 1) % 4)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "무늬 점 ${customization.spotPatternCount}개",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF332B25)
                        )
                    }
                }

                if (activeSpecies != PetSpecies.GECKO) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "오드아이 (양쪽 눈 색상 다르게)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF423830)
                        )
                        Switch(
                            checked = customization.isOddEye,
                            onCheckedChange = { checked ->
                                PetRepository.updateCustomization(activeSpecies) {
                                    it.copy(
                                        isOddEye = checked,
                                        rightEyeColorHex = if (checked) 0xFF2376C7 else 0xFF1F1B1A
                                    )
                                }
                            }
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFFF0E9DF))

                // 3. 이동 속도 설정 ('빠름' / '중간' / '느림')
                Text(
                    text = "이동 속도 설정",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF332B25)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PetPersonality.entries.forEach { p ->
                        val selected = customization.personality == p
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) Color(0xFFF4C542) else Color(0xFFF4EFE7))
                                .clickable {
                                    PetRepository.updateCustomization(activeSpecies) {
                                        it.copy(personality = p)
                                    }
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = p.korLabel,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color(0xFF2B221C) else Color(0xFF5D5146)
                            )
                        }
                    }
                }
            }
        }
    }
}
