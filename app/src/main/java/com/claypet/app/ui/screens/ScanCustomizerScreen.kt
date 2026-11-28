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
 * Pure Pet Customizer Screen ([삭제 3] 스캔 기능 비활성화, 그냥 기존 동물 커스텀하는 방식으로. 커스텀 창으로 변경)
 * Clean, minimal layout ([수정 1] 앱 UI 복잡하지 않고 심플하게 구성)
 */
@Composable
fun ScanCustomizerScreen(
    activeSpecies: PetSpecies,
    customization: PetCustomization,
    onSelectSpecies: (PetSpecies) -> Unit
) {
    var turntableAngle by remember { mutableFloatStateOf(0f) }
    var previewPoseIndex by remember { mutableIntStateOf(0) } // 0: 앉기, 1: 걷기, 2: 그루밍/뒤돌아보기, 3: 짖기/야옹/낼름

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

        // 3D Turntable Preview Stage (Bigger 155.dp pet preview)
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
                        turntableAngleDeg = turntableAngle,
                        idleActionVariant = when (previewPoseIndex) {
                            2 -> 1
                            3 -> 2
                            else -> 0
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Pose Preview Selector Pills (앉기 / 걷기 / 그루밍·돌아보기 / 짖기·야옹·혀낼름)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("기본 자세", "걷는 모습", "특기 모션 1", "특기 모션 2").forEachIndexed { idx, label ->
                        val selected = previewPoseIndex == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Color(0xFF2B221C) else Color(0xFFF3EEE6))
                                .clickable { previewPoseIndex = idx }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else Color(0xFF6E6257)
                            )
                        }
                    }
                }
            }
        }

        // Clean Customization Options Card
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
                // 1. 귀 & 꼬리 모양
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

                // 2. 색상 · 무늬 · 오드아이
                Text(
                    text = "색상 · 무늬 · 오드아이",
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
                                    rightEyeColorHex = if (checked) 0xFF336B8E else 0xFF1F1B1A
                                )
                            }
                        }
                    )
                }

                HorizontalDivider(color = Color(0xFFF0E9DF))

                // 3. 성격
                Text(
                    text = "성격 (이동 활발함 설정)",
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
