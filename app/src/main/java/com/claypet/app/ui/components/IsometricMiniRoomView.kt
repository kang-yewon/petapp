package com.claypet.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.claypet.app.model.*
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Renders the spacious Isometric 3D Mini Room tailored to each species (Dog Room, Cat Room, Gecko Vivarium)
 * where the pet occupies a compact footprint (~8-12% of the room area) with plenty of open floor space
 * and interacts autonomously with its enabled species-specific furniture.
 */
@Composable
fun IsometricMiniRoomView(
    customization: PetCustomization,
    overlayState: AppOverlayState,
    modifier: Modifier = Modifier
) {
    // Autonomous roaming coordinates inside the spacious room (-1f..1f normalized floor plane)
    var petNormX by remember(customization.species) { mutableFloatStateOf(0.05f) }
    var petNormY by remember(customization.species) { mutableFloatStateOf(0.15f) }
    var targetNormX by remember(customization.species) { mutableFloatStateOf(0.25f) }
    var targetNormY by remember(customization.species) { mutableFloatStateOf(0.20f) }
    var isWalking by remember { mutableStateOf(false) }
    var isTappedReaction by remember { mutableStateOf(false) }
    var isScruffDragged by remember { mutableStateOf(false) }

    // Autonomous roaming AI inside the Mini Room
    LaunchedEffect(customization.species, customization.personality, isScruffDragged) {
        while (true) {
            if (!isScruffDragged) {
                val dx = targetNormX - petNormX
                val dy = targetNormY - petNormY
                val dist = hypot(dx, dy)
                if (dist > 0.025f) {
                    isWalking = true
                    val step = 0.011f * customization.personality.speedMultiplier
                    val angle = atan2(dy, dx)
                    petNormX = (petNormX + cos(angle) * step).coerceIn(-0.48f, 0.48f)
                    petNormY = (petNormY + sin(angle) * step).coerceIn(-0.22f, 0.48f)
                } else {
                    isWalking = false
                    delay(if (customization.personality == PetPersonality.CALM) 3800L else 2100L)
                    targetNormX = (-42..42).random() / 100f
                    targetNormY = (-18..42).random() / 100f
                }
            }
            delay(32L)
        }
    }

    LaunchedEffect(isTappedReaction) {
        if (isTappedReaction) {
            delay(1800L)
            isTappedReaction = false
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        // Draw the Isometric 3D Diorama Room & Enabled Species Furniture
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawIsometricRoomStructure(customization.species)
            drawSpeciesFurniture(customization.species, customization.enabledRoomItems)
        }

        // Compact Pet positioned on the isometric floor (pet is compact ~76.dp so room has abundant open space)
        val petSizeDp = 76.dp
        val centerX = widthPx * (0.5f + petNormX * 0.44f)
        val centerY = heightPx * (0.56f + petNormY * 0.36f)

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (centerX - 38.dp.toPx()).roundToInt(),
                        y = (centerY - 38.dp.toPx()).roundToInt()
                    )
                }
                .size(petSizeDp)
                .pointerInput(customization.species) {
                    detectTapGestures(
                        onTap = {
                            isTappedReaction = true
                        },
                        onDoubleTap = {
                            PetRepository.updateOverlayState { state ->
                                state.copy(
                                    isGhostMode = !state.isGhostMode,
                                    ghostModeRemainingSec = if (!state.isGhostMode) 30 else 0
                                )
                            }
                        }
                    )
                }
                .pointerInput(customization.species) {
                    detectDragGestures(
                        onDragStart = {
                            isScruffDragged = true
                            isWalking = false
                        },
                        onDragEnd = {
                            isScruffDragged = false
                            targetNormX = petNormX
                            targetNormY = petNormY
                        },
                        onDragCancel = {
                            isScruffDragged = false
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            petNormX = (petNormX + dragAmount.x / (widthPx * 0.44f)).coerceIn(-0.52f, 0.52f)
                            petNormY = (petNormY + dragAmount.y / (heightPx * 0.36f)).coerceIn(-0.26f, 0.52f)
                        }
                    )
                }
        ) {
            ClayPet3DCanvas(
                customization = customization,
                modifier = Modifier.fillMaxSize(),
                isWalking = isWalking,
                isTappedReaction = isTappedReaction,
                isScruffDragged = isScruffDragged,
                isChargingBasking = overlayState.isChargingDetected,
                isMusicSwaying = overlayState.isMusicPlayingSimulated,
                isLowBatteryYawn = overlayState.batteryPct <= 15,
                isGhostMode = overlayState.isGhostMode,
                carriedToyName = null
            )
        }
    }
}

private fun DrawScope.drawIsometricRoomStructure(species: PetSpecies) {
    val w = size.width
    val h = size.height
    val apex = Offset(w * 0.5f, h * 0.10f)
    val leftCorner = Offset(w * 0.08f, h * 0.34f)
    val rightCorner = Offset(w * 0.92f, h * 0.34f)
    val centerCorner = Offset(w * 0.5f, h * 0.48f)
    val bottomCorner = Offset(w * 0.5f, h * 0.90f)
    val leftFloorCorner = Offset(w * 0.08f, h * 0.66f)
    val rightFloorCorner = Offset(w * 0.92f, h * 0.66f)

    val (leftWallColor, rightWallColor, floorColors) = when (species) {
        PetSpecies.DOG -> Triple(
            Color(0xFFFBF3E4),
            Color(0xFFF3E7D3),
            listOf(Color(0xFFE5C79E), Color(0xFFD7B382)) // Warm Oak Wood Floor
        )
        PetSpecies.CAT -> Triple(
            Color(0xFFFFF4EE),
            Color(0xFFF9E8DE),
            listOf(Color(0xFFFAD8C3), Color(0xFFF2C5AC)) // Soft Pastel Cream-Apricot Carpet
        )
        PetSpecies.GECKO -> Triple(
            Color(0xFFF7EFE2),
            Color(0xFFEDE0CE),
            listOf(Color(0xFFE7C496), Color(0xFFD9A973)) // Warm Sand & Terracotta Vivarium
        )
    }

    // Left Isometric Wall
    val leftWall = Path().apply {
        moveTo(apex.x, apex.y)
        lineTo(leftCorner.x, leftCorner.y)
        lineTo(leftFloorCorner.x, leftFloorCorner.y)
        lineTo(centerCorner.x, centerCorner.y)
        close()
    }
    drawPath(leftWall, color = leftWallColor)

    // Right Isometric Wall
    val rightWall = Path().apply {
        moveTo(apex.x, apex.y)
        lineTo(rightCorner.x, rightCorner.y)
        lineTo(rightFloorCorner.x, rightFloorCorner.y)
        lineTo(centerCorner.x, centerCorner.y)
        close()
    }
    drawPath(rightWall, color = rightWallColor)

    // Isometric Floor Diamond
    val floorPath = Path().apply {
        moveTo(centerCorner.x, centerCorner.y)
        lineTo(leftFloorCorner.x, leftFloorCorner.y)
        lineTo(bottomCorner.x, bottomCorner.y)
        lineTo(rightFloorCorner.x, rightFloorCorner.y)
        close()
    }
    drawPath(
        path = floorPath,
        brush = Brush.linearGradient(
            colors = floorColors,
            start = centerCorner,
            end = bottomCorner
        )
    )

    // Subtle 3D baseboard & corner trim lines
    drawLine(
        color = Color(0x337A634E),
        start = apex,
        end = centerCorner,
        strokeWidth = 3f
    )
    drawLine(
        color = Color(0x447A634E),
        start = leftFloorCorner,
        end = centerCorner,
        strokeWidth = 4f
    )
    drawLine(
        color = Color(0x447A634E),
        start = rightFloorCorner,
        end = centerCorner,
        strokeWidth = 4f
    )
    // Thickness base lip at bottom of diorama
    drawLine(
        color = Color(0x557A634E),
        start = leftFloorCorner,
        end = bottomCorner,
        strokeWidth = 7f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0x557A634E),
        start = rightFloorCorner,
        end = bottomCorner,
        strokeWidth = 7f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawSpeciesFurniture(species: PetSpecies, enabledItems: Set<String>) {
    val w = size.width
    val h = size.height

    when (species) {
        PetSpecies.DOG -> {
            // 1. Dog Cushion (Soft Yellow & Cream Donut Bed on left floor)
            if (enabledItems.contains("dog_cushion")) {
                drawOval(
                    color = Color(0xFFF4C542),
                    topLeft = Offset(w * 0.21f, h * 0.53f),
                    size = Size(w * 0.21f, h * 0.11f)
                )
                drawOval(
                    color = Color(0xFFFFF8E8),
                    topLeft = Offset(w * 0.245f, h * 0.55f),
                    size = Size(w * 0.14f, h * 0.07f)
                )
            }
            // 2. Bone Art Wall Frame (Left wall)
            if (enabledItems.contains("dog_frame")) {
                drawRoundRect(
                    color = Color(0xFFD2A679),
                    topLeft = Offset(w * 0.24f, h * 0.24f),
                    size = Size(w * 0.13f, h * 0.14f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = Color(0xFFFFFDF8),
                    topLeft = Offset(w * 0.255f, h * 0.258f),
                    size = Size(w * 0.10f, h * 0.104f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                // Mini bone icon inside frame
                drawRoundRect(
                    color = Color(0xFFF3C33E),
                    topLeft = Offset(w * 0.28f, h * 0.30f),
                    size = Size(w * 0.05f, h * 0.02f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            // 3. Double Food & Water Bowl (Right wall base)
            if (enabledItems.contains("dog_bowl")) {
                drawRoundRect(
                    color = Color(0xFFEFE6D8),
                    topLeft = Offset(w * 0.62f, h * 0.52f),
                    size = Size(w * 0.17f, h * 0.075f),
                    cornerRadius = CornerRadius(16f, 16f)
                )
                drawCircle(
                    color = Color(0xFFC68B59),
                    radius = w * 0.028f,
                    center = Offset(w * 0.665f, h * 0.555f)
                )
                drawCircle(
                    color = Color(0xFF7EC4CF),
                    radius = w * 0.028f,
                    center = Offset(w * 0.742f, h * 0.555f)
                )
            }
            // 4. Chew Bone & Pastel Ball Toy (Foreground floor)
            if (enabledItems.contains("dog_toy")) {
                drawCircle(
                    color = Color(0xFFF4B942),
                    radius = w * 0.028f,
                    center = Offset(w * 0.42f, h * 0.75f)
                )
                drawRoundRect(
                    color = Color(0xFFFFF8EA),
                    topLeft = Offset(w * 0.52f, h * 0.73f),
                    size = Size(w * 0.08f, h * 0.028f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
        }

        PetSpecies.CAT -> {
            // 1. Multi-level Cat Tower & Scratcher (Left corner)
            if (enabledItems.contains("cat_tower")) {
                // Base platform
                drawRoundRect(
                    color = Color(0xFFE8D3B9),
                    topLeft = Offset(w * 0.20f, h * 0.51f),
                    size = Size(w * 0.18f, h * 0.07f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                // Vertical scratching post pillar
                drawRoundRect(
                    color = Color(0xFFD7BC9B),
                    topLeft = Offset(w * 0.265f, h * 0.33f),
                    size = Size(w * 0.048f, h * 0.20f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                // Top perch bed
                drawRoundRect(
                    color = Color(0xFFF3DFC8),
                    topLeft = Offset(w * 0.215f, h * 0.30f),
                    size = Size(w * 0.15f, h * 0.055f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }
            // 2. Round Peach Cat Cushion (Right floor)
            if (enabledItems.contains("cat_cushion")) {
                drawOval(
                    color = Color(0xFFF6B794),
                    topLeft = Offset(w * 0.59f, h * 0.54f),
                    size = Size(w * 0.20f, h * 0.105f)
                )
                drawOval(
                    color = Color(0xFFFFE5D4),
                    topLeft = Offset(w * 0.625f, h * 0.56f),
                    size = Size(w * 0.13f, h * 0.065f)
                )
            }
            // 3. Cat Paw Wall Painting Frame (Right wall)
            if (enabledItems.contains("cat_frame")) {
                drawRoundRect(
                    color = Color(0xFFE0B796),
                    topLeft = Offset(w * 0.60f, h * 0.24f),
                    size = Size(w * 0.13f, h * 0.14f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = Color(0xFFFFFAF6),
                    topLeft = Offset(w * 0.615f, h * 0.258f),
                    size = Size(w * 0.10f, h * 0.104f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawCircle(
                    color = Color(0xFFF3A683),
                    radius = w * 0.022f,
                    center = Offset(w * 0.665f, h * 0.315f)
                )
            }
            // 4. Pastel Yarn Balls (Foreground floor)
            if (enabledItems.contains("cat_yarn")) {
                drawCircle(
                    color = Color(0xFFFFB5C2),
                    radius = w * 0.032f,
                    center = Offset(w * 0.44f, h * 0.75f)
                )
                drawCircle(
                    color = Color(0xFFF7D488),
                    radius = w * 0.026f,
                    center = Offset(w * 0.51f, h * 0.77f)
                )
            }
        }

        PetSpecies.GECKO -> {
            // 1. Warm Basking Stone (온열 바위)
            if (enabledItems.contains("gecko_stone")) {
                drawOval(
                    color = Color(0xFFD6B99B),
                    topLeft = Offset(w * 0.22f, h * 0.55f),
                    size = Size(w * 0.22f, h * 0.10f)
                )
                drawOval(
                    color = Color(0xFFE8D1B5),
                    topLeft = Offset(w * 0.24f, h * 0.56f),
                    size = Size(w * 0.17f, h * 0.07f)
                )
            }
            // 2. Climbing Driftwood Branch (등반용 유목)
            if (enabledItems.contains("gecko_branch")) {
                val branchPath = Path().apply {
                    moveTo(w * 0.30f, h * 0.58f)
                    quadraticBezierTo(w * 0.46f, h * 0.44f, w * 0.62f, h * 0.49f)
                }
                drawPath(
                    path = branchPath,
                    color = Color(0xFFB5855B),
                    style = Stroke(width = 18f, cap = StrokeCap.Round)
                )
            }
            // 3. Terracotta Hideout Cave (은신처 동굴)
            if (enabledItems.contains("gecko_cave")) {
                drawOval(
                    color = Color(0xFFD88C64),
                    topLeft = Offset(w * 0.58f, h * 0.50f),
                    size = Size(w * 0.22f, h * 0.13f)
                )
                drawOval(
                    color = Color(0xFF6B422E),
                    topLeft = Offset(w * 0.62f, h * 0.55f),
                    size = Size(w * 0.11f, h * 0.07f)
                )
            }
            // 4. Mini Succulent Plants & Botanical Wall Frame
            if (enabledItems.contains("gecko_plant")) {
                // Botanical wall frame
                drawRoundRect(
                    color = Color(0xFFCDA37B),
                    topLeft = Offset(w * 0.60f, h * 0.24f),
                    size = Size(w * 0.13f, h * 0.14f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = Color(0xFFFAF6EE),
                    topLeft = Offset(w * 0.615f, h * 0.258f),
                    size = Size(w * 0.10f, h * 0.104f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawCircle(
                    color = Color(0xFF83B88C),
                    radius = w * 0.025f,
                    center = Offset(w * 0.665f, h * 0.31f)
                )
                // Succulent rosettes on floor
                drawCircle(
                    color = Color(0xFF88B990),
                    radius = w * 0.033f,
                    center = Offset(w * 0.48f, h * 0.76f)
                )
                drawCircle(
                    color = Color(0xFFA5CEA8),
                    radius = w * 0.022f,
                    center = Offset(w * 0.54f, h * 0.74f)
                )
            }
        }
    }
}
