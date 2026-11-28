package com.claypet.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.claypet.app.model.*
import com.claypet.app.ui.components.ClayPet3DCanvas

/**
 * Step 1: AI 3D Camera Scan & Wireframe Mesh Extraction
 * Step 2: Scan Customizer (3D Turntable + Ears & Tail + Pattern Brush & Odd-Eye + Personality Tags)
 */
@Composable
fun ScanCustomizerScreen(
    activeSpecies: PetSpecies,
    customization: PetCustomization,
    onSelectSpecies: (PetSpecies) -> Unit,
    onDoneToMiniRoom: () -> Unit
) {
    var stepIndex by remember { mutableIntStateOf(0) } // 0: Step 1 AI Camera Scan, 1: Step 2 Scan Customizer
    var turntableAngle by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF9F4EC))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Step switcher header pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFFEDE4D6))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
             listOf("Step 1: AI 카메라 3D 스캔", "Step 2: Scan Customizer").forEachIndexed { idx, title ->
                val selected = stepIndex == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) Color.White else Color.Transparent)
                        .clickable { stepIndex = idx }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color(0xFF332B25) else Color(0xFF7D7065)
                    )
                }
            }
        }

        // Species Selector Segmented Row (Dog | Cat | Gecko)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PetSpecies.entries.forEach { species ->
                val isSelected = species == activeSpecies
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) Color(0xFFF4C542) else Color(0xFFF6F1E9))
                        .clickable { onSelectSpecies(species) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${species.engName} (${species.korName})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color(0xFF2B221C) else Color(0xFF6E6257)
                    )
                }
            }
        }

        if (stepIndex == 0) {
            AiCameraWireframeScannerCard(
                customization = customization,
                onCompleteScan = { stepIndex = 1 }
            )
        } else {
            // STEP 2: 3D Turntable Stage & Fine-Tuning Customizer
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Minimal Matte Clay 3D Turntable",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF8C7E71)
                        )
                        Text(
                            text = "회전: ${turntableAngle.toInt()}°",
                            fontSize = 12.sp,
                            color = Color(0xFF6E6257)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Turntable 3D Display Stage
                    Box(
                        modifier = Modifier
                            .size(185.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xFFFFFAF1), Color(0xFFF1E6D6))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        // Turntable platform disk
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawOval(
                                color = Color(0xFFE5D7C3),
                                topLeft = Offset(size.width * 0.16f, size.height * 0.72f),
                                size = androidx.compose.ui.geometry.Size(size.width * 0.68f, size.height * 0.16f)
                            )
                        }

                        ClayPet3DCanvas(
                            customization = customization,
                            modifier = Modifier.size(135.dp),
                            isWalking = false,
                            turntableAngleDeg = turntableAngle
                        )
                    }

                    Slider(
                        value = turntableAngle,
                        onValueChange = { turntableAngle = it },
                        valueRange = -45f..45f,
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(28.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFF4C542),
                            activeTrackColor = Color(0xFFF4C542)
                        )
                    )
                }
            }

            // Customization Panel (Ears & Tail, Pattern & Odd-Eye, Personality)
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Ears & Tail Shape
                    Text(
                        text = "1. Ears & Tail (귀 · 꼬리 형태)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF332B25)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EarShape.entries.forEach { ear ->
                            val selected = customization.earShape == ear
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    PetRepository.updateCustomization(activeSpecies) {
                                        it.copy(earShape = ear)
                                    }
                                },
                                label = { Text(ear.label, fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TailShape.entries.forEach { tail ->
                            val selected = customization.tailShape == tail
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    PetRepository.updateCustomization(activeSpecies) {
                                        it.copy(tailShape = tail)
                                    }
                                },
                                label = { Text(tail.label, fontSize = 12.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF0E9DF))

                    // 2. Pattern Brush & Eyes (including Odd-Eye toggle)
                    Text(
                        text = "2. Pattern Brush & Eyes (무늬 · 점 · 오드아이)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF332B25)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Color Swatches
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

                        // Spot brush increment button
                        OutlinedButton(
                            onClick = {
                                PetRepository.updateCustomization(activeSpecies) {
                                    it.copy(spotPatternCount = (it.spotPatternCount + 1) % 4)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("무늬 점: ${customization.spotPatternCount}개", fontSize = 12.sp)
                        }
                    }

                    // Odd-Eye Switch Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "오드아이 (Odd-Eye 양쪽 눈 색상 다르게)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF423830)
                            )
                            Text(
                                text = "작고 반짝이는 검은 구슬 눈 & 사파이어 오드아이",
                                fontSize = 11.sp,
                                color = Color(0xFF8C7E71)
                            )
                        }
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

                    // 3. Personality Tags (활발함 / 얌전함 / 호기심)
                    Text(
                        text = "3. Personality (성격 태그 → 오버레이 움직임 반영)",
                        fontSize = 14.sp,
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
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (selected) Color(0xFFF4C542) else Color(0xFFF5EFE6))
                                    .clickable {
                                        PetRepository.updateCustomization(activeSpecies) {
                                            it.copy(personality = p)
                                        }
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${p.korLabel} / ${p.engLabel}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color(0xFF2B221C) else Color(0xFF6E6257)
                                )
                            }
                        }
                    }
                    Text(
                        text = "• ${customization.personality.description}",
                        fontSize = 12.sp,
                        color = Color(0xFF7D7065)
                    )

                    Button(
                        onClick = onDoneToMiniRoom,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2E2620),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "커스텀 저장 & ${activeSpecies.roomTitle} 이동",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiCameraWireframeScannerCard(
    customization: PetCustomization,
    onCompleteScan: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "ai_mesh_scanner")
    val scanLineProgress by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_laser_y"
    )

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF23272A)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Status Pill: "AI 3D Scan Complete"
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1A3A36))
                    .border(1.dp, Color(0xFF45E3C8), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFF45E3C8),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "AI 3D Wireframe Scan Complete • ${customization.species.engName} Rig Mapped",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8FF7E4)
                )
            }

            // Viewfinder Box with Glowing 3D Cyan-Mint Wireframe Overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(275.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF3A3530), Color(0xFF292420))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Pet inside viewfinder
                ClayPet3DCanvas(
                    customization = customization,
                    modifier = Modifier.size(165.dp),
                    isWalking = true
                )

                // Glowing Cyan-Mint 3D Wireframe Grid & Corner Brackets Overlay
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val cyan = Color(0x8845E3C8)

                    // 3D bounding mesh lines over the scanned pet
                    for (i in 1..6) {
                        val x = w * (0.22f + i * 0.08f)
                        drawLine(
                            color = cyan,
                            start = Offset(x, h * 0.18f),
                            end = Offset(x, h * 0.82f),
                            strokeWidth = 1.5f
                        )
                    }
                    for (j in 1..5) {
                        val y = h * (0.20f + j * 0.10f)
                        drawLine(
                            color = cyan,
                            start = Offset(w * 0.25f, y),
                            end = Offset(w * 0.75f, y),
                            strokeWidth = 1.5f
                        )
                    }

                    // Animated Laser Scan Bar
                    val scanY = h * scanLineProgress
                    drawLine(
                        color = Color(0xFF56FFE2),
                        start = Offset(w * 0.12f, scanY),
                        end = Offset(w * 0.88f, scanY),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }
            }

            Text(
                text = "반려동물의 체형·무늬·귀 형태를 추출하여 블록(Voxel)이 아닌 부드러운 무광 클레이 3D 모델과 종별 전용 골격(${customization.species.korName} Rig)으로 변환했습니다.",
                fontSize = 12.5.sp,
                color = Color(0xFFD5CFC7)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        PetRepository.updateCustomization(customization.species) {
                            it.copy(
                                accentColorIndex = (it.accentColorIndex + 1) % 4,
                                spotPatternCount = (it.spotPatternCount + 1) % 4
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("재스캔 시뮬레이션", fontSize = 12.5.sp)
                }

                Button(
                    onClick = onCompleteScan,
                    modifier = Modifier.weight(1.2f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF4C542),
                        contentColor = Color(0xFF2B221C)
                    )
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Step 2: 디테일 편집", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
