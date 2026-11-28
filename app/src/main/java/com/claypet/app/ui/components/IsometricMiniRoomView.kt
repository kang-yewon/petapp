package com.claypet.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlin.random.Random

/**
 * Isometric 3D Mini Room View with:
 * - Natural, non-repetitive curved wandering AI (no robotic stop-move-stop loop!)
 * - Richly illustrated, outlined 3D furniture & props (matching the bold hand-drawn illustration style of the pets, never looking like basic geometric shapes!)
 * - Pinch-to-Zoom & Pan
 */
@Composable
fun IsometricMiniRoomView(
    customization: PetCustomization,
    overlayState: AppOverlayState,
    zoomScale: Float,
    panOffset: Offset,
    onZoomPanChange: (Float, Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    var petNormX by remember(customization.species) { mutableFloatStateOf(0.0f) }
    var petNormY by remember(customization.species) { mutableFloatStateOf(0.18f) }
    var velX by remember(customization.species) { mutableFloatStateOf(0.006f) }
    var velY by remember(customization.species) { mutableFloatStateOf(0.004f) }
    var facingDir by remember { mutableFloatStateOf(1f) }
    var isWalking by remember { mutableStateOf(true) }
    var idleVariant by remember { mutableIntStateOf(0) }
    var isTappedReaction by remember { mutableStateOf(false) }
    var isScruffDragged by remember { mutableStateOf(false) }

    // Organic, Non-Repetitive Behavioral Steering AI
    // Uses continuous curved velocity steering, smooth speed modulation, and natural multi-waypoint exploration
    // instead of a fixed robotic move-stop-move timer!
    LaunchedEffect(customization.species, customization.personality, isScruffDragged) {
        var waypointX = Random.nextDouble(-0.38, 0.38).toFloat()
        var waypointY = Random.nextDouble(-0.12, 0.42).toFloat()
        var chainedWaypointsLeft = Random.nextInt(2, 5) // Chains multiple curves smoothly without stopping
        var currentSpeedFactor = 1.0f
        var targetSpeedFactor = 1.1f
        var wanderNoiseAngle = 0f

        while (true) {
            if (!isScruffDragged) {
                val dx = waypointX - petNormX
                val dy = waypointY - petNormY
                val dist = hypot(dx, dy)

                // Smoothly drift speed factor so movement feels organic and alive
                currentSpeedFactor += (targetSpeedFactor - currentSpeedFactor) * 0.05f
                if (Random.nextFloat() < 0.03f) {
                    targetSpeedFactor = Random.nextDouble(0.65, 1.35).toFloat()
                }

                if (dist < 0.055f) {
                    if (chainedWaypointsLeft > 0) {
                        // Seamlessly curve into the next waypoint without stopping!
                        chainedWaypointsLeft--
                        waypointX = Random.nextDouble(-0.42, 0.42).toFloat()
                        waypointY = Random.nextDouble(-0.14, 0.44).toFloat()
                    } else {
                        // Occasionally take a natural break with a random idle pose (sit, groom, sniff, bark/meow/lick)
                        isWalking = false
                        idleVariant = when (Random.nextInt(10)) {
                            in 0..3 -> 0 // Sit front
                            in 4..6 -> 1 // Groom paw / Look back
                            in 7..8 -> 3 // Sniff up
                            else -> 2    // Bark / Meow / Lick
                        }
                        // Unpredictable rest duration (sometimes a quick 0.4s glance, sometimes a cozy 2.5s groom)
                        val organicRestMs = Random.nextLong(420L, 2600L)
                        delay(organicRestMs)

                        // Pick a new chain of 2~5 curved waypoints
                        chainedWaypointsLeft = Random.nextInt(2, 6)
                        waypointX = Random.nextDouble(-0.42, 0.42).toFloat()
                        waypointY = Random.nextDouble(-0.14, 0.44).toFloat()
                        isWalking = true
                    }
                } else {
                    isWalking = true
                    wanderNoiseAngle += Random.nextDouble(-0.14, 0.14).toFloat()
                    val desiredAngle = atan2(dy, dx) + sin(wanderNoiseAngle) * 0.25f
                    val maxStep = 0.0095f * customization.personality.speedMultiplier * currentSpeedFactor
                    val desiredVx = cos(desiredAngle) * maxStep
                    val desiredVy = sin(desiredAngle) * maxStep

                    // Smooth steering inertia (curves naturally instead of snapping in straight lines)
                    velX = velX * 0.86f + desiredVx * 0.14f
                    velY = velY * 0.86f + desiredVy * 0.14f

                    petNormX = (petNormX + velX).coerceIn(-0.45f, 0.45f)
                    petNormY = (petNormY + velY).coerceIn(-0.16f, 0.46f)

                    if (kotlin.math.abs(velX) > 0.0012f) {
                        facingDir = if (velX >= 0f) 1f else -1f
                    }
                }
            }
            delay(32L)
        }
    }

    LaunchedEffect(isTappedReaction) {
        if (isTappedReaction) {
            delay(1700L)
            isTappedReaction = false
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .clipToBounds()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (zoomScale * zoom).coerceIn(1.0f, 2.5f)
                    val maxPanX = (size.width * (newScale - 1f)) / 2f
                    val maxPanY = (size.height * (newScale - 1f)) / 2f
                    val newOffset = if (newScale <= 1.01f) {
                        Offset.Zero
                    } else {
                        Offset(
                            x = (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                            y = (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                        )
                    }
                    onZoomPanChange(newScale, newOffset)
                }
            }
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = zoomScale,
                    scaleY = zoomScale,
                    translationX = panOffset.x,
                    translationY = panOffset.y
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawIsometricRoomArchitecture(customization.roomAtmosphere)
                drawIllustratedRoomObjects(customization.selectedDecorByCategory)
            }

            val petSizeDp = 112.dp
            val centerX = widthPx * (0.5f + petNormX * 0.42f)
            val centerY = heightPx * (0.56f + petNormY * 0.34f)

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (centerX - 56.dp.toPx()).roundToInt(),
                            y = (centerY - 56.dp.toPx()).roundToInt()
                        )
                    }
                    .size(petSizeDp)
                    .pointerInput(customization.species) {
                        detectTapGestures(
                            onTap = { isTappedReaction = true }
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
                            },
                            onDragCancel = { isScruffDragged = false },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                petNormX = (petNormX + dragAmount.x / (widthPx * 0.42f)).coerceIn(-0.48f, 0.48f)
                                petNormY = (petNormY + dragAmount.y / (heightPx * 0.34f)).coerceIn(-0.22f, 0.48f)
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
                    carriedToyName = null,
                    facingDirection = facingDir,
                    idleActionVariant = idleVariant
                )
            }
        }
    }
}

private fun DrawScope.drawIsometricRoomArchitecture(atmosphere: RoomAtmosphere) {
    val w = size.width
    val h = size.height
    val apex = Offset(w * 0.5f, h * 0.07f)
    val leftCorner = Offset(w * 0.05f, h * 0.33f)
    val rightCorner = Offset(w * 0.95f, h * 0.33f)
    val centerCorner = Offset(w * 0.5f, h * 0.48f)
    val bottomCorner = Offset(w * 0.5f, h * 0.93f)
    val leftFloorCorner = Offset(w * 0.05f, h * 0.67f)
    val rightFloorCorner = Offset(w * 0.95f, h * 0.67f)

    val outlineBrown = Color(0xFF2E1E14)
    val archStroke = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Left Wall
    val leftWall = Path().apply {
        moveTo(apex.x, apex.y)
        lineTo(leftCorner.x, leftCorner.y)
        lineTo(leftFloorCorner.x, leftFloorCorner.y)
        lineTo(centerCorner.x, centerCorner.y)
        close()
    }
    drawPath(leftWall, color = atmosphere.leftWallColor)

    // Right Wall
    val rightWall = Path().apply {
        moveTo(apex.x, apex.y)
        lineTo(rightCorner.x, rightCorner.y)
        lineTo(rightFloorCorner.x, rightFloorCorner.y)
        lineTo(centerCorner.x, centerCorner.y)
        close()
    }
    drawPath(rightWall, color = atmosphere.rightWallColor)

    // Cozy Arched Sunlight Window on Right Wall (Adds rich room depth!)
    val winX = w * 0.78f
    val winY = h * 0.25f
    val winW = w * 0.11f
    val winH = h * 0.16f
    drawRoundRect(
        color = Color(0xFFD9F1FF),
        topLeft = Offset(winX, winY),
        size = Size(winW, winH),
        cornerRadius = CornerRadius(24f, 24f)
    )
    // Window frame & panes
    drawRoundRect(
        color = outlineBrown,
        topLeft = Offset(winX, winY),
        size = Size(winW, winH),
        cornerRadius = CornerRadius(24f, 24f),
        style = Stroke(width = 3.2f)
    )
    drawLine(color = outlineBrown, start = Offset(winX + winW / 2f, winY), end = Offset(winX + winW / 2f, winY + winH), strokeWidth = 2.6f)
    drawLine(color = outlineBrown, start = Offset(winX, winY + winH / 2f), end = Offset(winX + winW, winY + winH / 2f), strokeWidth = 2.6f)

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
            colors = listOf(atmosphere.floorGradientTop, atmosphere.floorGradientBottom),
            start = centerCorner,
            end = bottomCorner
        )
    )

    // Wood Plank / Tile Grout Lines on Isometric Floor
    for (p in 1..5) {
        val ratio = p / 6f
        val startLeft = Offset(
            centerCorner.x + (leftFloorCorner.x - centerCorner.x) * ratio,
            centerCorner.y + (leftFloorCorner.y - centerCorner.y) * ratio
        )
        val endRight = Offset(
            rightFloorCorner.x + (bottomCorner.x - rightFloorCorner.x) * ratio,
            rightFloorCorner.y + (bottomCorner.y - rightFloorCorner.y) * ratio
        )
        drawLine(color = atmosphere.trimColor.copy(alpha = 0.25f), start = startLeft, end = endRight, strokeWidth = 2.2f)

        val startRight = Offset(
            centerCorner.x + (rightFloorCorner.x - centerCorner.x) * ratio,
            centerCorner.y + (rightFloorCorner.y - centerCorner.y) * ratio
        )
        val endLeft = Offset(
            leftFloorCorner.x + (bottomCorner.x - leftFloorCorner.x) * ratio,
            leftFloorCorner.y + (bottomCorner.y - leftFloorCorner.y) * ratio
        )
        drawLine(color = atmosphere.trimColor.copy(alpha = 0.18f), start = startRight, end = endLeft, strokeWidth = 2.0f)
    }

    // Wooden Baseboard Moulding Strips along bottom of both walls
    val leftBaseboard = Path().apply {
        moveTo(leftFloorCorner.x, leftFloorCorner.y)
        lineTo(centerCorner.x, centerCorner.y)
        lineTo(centerCorner.x, centerCorner.y - h * 0.022f)
        lineTo(leftFloorCorner.x, leftFloorCorner.y - h * 0.022f)
        close()
    }
    val rightBaseboard = Path().apply {
        moveTo(rightFloorCorner.x, rightFloorCorner.y)
        lineTo(centerCorner.x, centerCorner.y)
        lineTo(centerCorner.x, centerCorner.y - h * 0.022f)
        lineTo(rightFloorCorner.x, rightFloorCorner.y - h * 0.022f)
        close()
    }
    drawPath(leftBaseboard, color = atmosphere.trimColor.copy(alpha = 0.55f))
    drawPath(rightBaseboard, color = atmosphere.trimColor.copy(alpha = 0.65f))

    // Bold Illustrated Room Outlines (matching the hand-drawn character art style!)
    drawPath(leftWall, color = outlineBrown, style = archStroke)
    drawPath(rightWall, color = outlineBrown, style = archStroke)
    drawPath(floorPath, color = outlineBrown, style = archStroke)

    // 3D Diorama Thick Slab Base at bottom
    val slabDepth = h * 0.028f
    val leftSlab = Path().apply {
        moveTo(leftFloorCorner.x, leftFloorCorner.y)
        lineTo(bottomCorner.x, bottomCorner.y)
        lineTo(bottomCorner.x, bottomCorner.y + slabDepth)
        lineTo(leftFloorCorner.x, leftFloorCorner.y + slabDepth)
        close()
    }
    val rightSlab = Path().apply {
        moveTo(rightFloorCorner.x, rightFloorCorner.y)
        lineTo(bottomCorner.x, bottomCorner.y)
        lineTo(bottomCorner.x, bottomCorner.y + slabDepth)
        lineTo(rightFloorCorner.x, rightFloorCorner.y + slabDepth)
        close()
    }
    drawPath(leftSlab, color = atmosphere.trimColor)
    drawPath(rightSlab, color = atmosphere.trimColor.copy(alpha = 0.82f))
    drawPath(leftSlab, color = outlineBrown, style = archStroke)
    drawPath(rightSlab, color = outlineBrown, style = archStroke)
}

/**
 * Richly Illustrated 3D Room Objects with Bold Dark Espresso Outlines (`#26160C`),
 * multi-part construction, fabric creases, wood grain, leaves, and highlights so they NEVER look like plain geometric shapes!
 */
private fun DrawScope.drawIllustratedRoomObjects(selectedMap: Map<DecorCategory, String?>) {
    val w = size.width
    val h = size.height
    val ink = Color(0xFF26160C)
    val boldStroke = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val detailStroke = Stroke(width = 2.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    selectedMap.values.filterNotNull().forEach { variantId ->
        when (variantId) {
            // ================= 1. DOG REST (Left Floor Zone) =================
            DecorVariant.DOG_REST_DONUT.id -> {
                val cx = w * 0.28f
                val cy = h * 0.58f
                // Floor shadow
                drawOval(color = Color(0x28000000), topLeft = Offset(cx - w * 0.135f, cy - h * 0.045f), size = Size(w * 0.27f, h * 0.125f))
                // Plump 3D Bolster Base with front notch opening
                drawOval(color = Color(0xFFF3C33E), topLeft = Offset(cx - w * 0.125f, cy - h * 0.055f), size = Size(w * 0.25f, h * 0.115f))
                drawOval(color = ink, topLeft = Offset(cx - w * 0.125f, cy - h * 0.055f), size = Size(w * 0.25f, h * 0.115f), style = boldStroke)
                // Inner quilted cream pillow well
                drawOval(color = Color(0xFFFFF8E7), topLeft = Offset(cx - w * 0.085f, cy - h * 0.038f), size = Size(w * 0.17f, h * 0.072f))
                drawOval(color = ink, topLeft = Offset(cx - w * 0.085f, cy - h * 0.038f), size = Size(w * 0.17f, h * 0.072f), style = detailStroke)
                // Quilted X-tuft button & fabric gather creases
                drawCircle(color = Color(0xFFD69F1A), radius = 5f, center = Offset(cx, cy - h * 0.002f))
                drawLine(color = ink, start = Offset(cx - 12f, cy - 6f), end = Offset(cx + 12f, cy + 4f), strokeWidth = 2.0f)
                drawLine(color = ink, start = Offset(cx + 12f, cy - 6f), end = Offset(cx - 12f, cy + 4f), strokeWidth = 2.0f)
                // Cute Bone-shaped throw pillow resting on bolster edge
                val bx = cx - w * 0.06f
                val by = cy - h * 0.038f
                drawRoundRect(color = Color(0xFFFF9B85), topLeft = Offset(bx - 16f, by - 7f), size = Size(32f, 14f), cornerRadius = CornerRadius(7f, 7f))
                drawRoundRect(color = ink, topLeft = Offset(bx - 16f, by - 7f), size = Size(32f, 14f), cornerRadius = CornerRadius(7f, 7f), style = detailStroke)
            }

            DecorVariant.DOG_REST_ROYAL.id -> {
                val sx = w * 0.17f
                val sy = h * 0.50f
                val sw = w * 0.23f
                val sh = h * 0.12f
                // 4 Carved Wooden Sofa Feet
                drawRoundRect(color = Color(0xFF6E472B), topLeft = Offset(sx + 8f, sy + sh - 8f), size = Size(12f, 16f), cornerRadius = CornerRadius(4f, 4f))
                drawRoundRect(color = Color(0xFF6E472B), topLeft = Offset(sx + sw - 20f, sy + sh - 8f), size = Size(12f, 16f), cornerRadius = CornerRadius(4f, 4f))
                // Tufted Backrest & Side Armrest Bolsters
                drawRoundRect(color = Color(0xFFD99B66), topLeft = Offset(sx + 6f, sy - 16f), size = Size(sw - 12f, 34f), cornerRadius = CornerRadius(14f, 14f))
                drawRoundRect(color = ink, topLeft = Offset(sx + 6f, sy - 16f), size = Size(sw - 12f, 34f), cornerRadius = CornerRadius(14f, 14f), style = boldStroke)
                // Main Seat Base & Checkered Mattress
                drawRoundRect(color = Color(0xFFF5E6D0), topLeft = Offset(sx, sy + 8f), size = Size(sw, sh - 10f), cornerRadius = CornerRadius(16f, 16f))
                drawRoundRect(color = ink, topLeft = Offset(sx, sy + 8f), size = Size(sw, sh - 10f), cornerRadius = CornerRadius(16f, 16f), style = boldStroke)
                // Left & Right rolled armrests
                drawRoundRect(color = Color(0xFFC5834E), topLeft = Offset(sx - 6f, sy + 2f), size = Size(20f, sh - 6f), cornerRadius = CornerRadius(10f, 10f))
                drawRoundRect(color = ink, topLeft = Offset(sx - 6f, sy + 2f), size = Size(20f, sh - 6f), cornerRadius = CornerRadius(10f, 10f), style = detailStroke)
                drawRoundRect(color = Color(0xFFC5834E), topLeft = Offset(sx + sw - 14f, sy + 2f), size = Size(20f, sh - 6f), cornerRadius = CornerRadius(10f, 10f))
                drawRoundRect(color = ink, topLeft = Offset(sx + sw - 14f, sy + 2f), size = Size(20f, sh - 6f), cornerRadius = CornerRadius(10f, 10f), style = detailStroke)
                // Checkered seam grid
                drawLine(color = Color(0x667D583A), start = Offset(sx + sw * 0.36f, sy + 10f), end = Offset(sx + sw * 0.36f, sy + sh - 4f), strokeWidth = 2.2f)
                drawLine(color = Color(0x667D583A), start = Offset(sx + sw * 0.64f, sy + 10f), end = Offset(sx + sw * 0.64f, sy + sh - 4f), strokeWidth = 2.2f)
            }

            DecorVariant.DOG_REST_HOUSE.id -> {
                // Detailed 3D Isometric Doghouse with shingled roof, bone nameplate, and wood planks
                val hx = w * 0.18f
                val hy = h * 0.47f
                val hw = w * 0.21f
                val hh = h * 0.16f
                // Cabin Walls
                drawRoundRect(color = Color(0xFFF6E7D2), topLeft = Offset(hx, hy), size = Size(hw, hh), cornerRadius = CornerRadius(10f, 10f))
                // Horizontal wood siding lines
                for (i in 1..3) {
                    val ly = hy + (hh / 4f) * i
                    drawLine(color = Color(0x558B6544), start = Offset(hx + 4f, ly), end = Offset(hx + hw - 4f, ly), strokeWidth = 2f)
                }
                drawRoundRect(color = ink, topLeft = Offset(hx, hy), size = Size(hw, hh), cornerRadius = CornerRadius(10f, 10f), style = boldStroke)
                // Arched Dark Interior Doorway with trim
                drawRoundRect(color = Color(0xFF4A2F20), topLeft = Offset(hx + hw * 0.30f, hy + hh * 0.34f), size = Size(hw * 0.40f, hh * 0.66f), cornerRadius = CornerRadius(24f, 24f))
                drawRoundRect(color = ink, topLeft = Offset(hx + hw * 0.30f, hy + hh * 0.34f), size = Size(hw * 0.40f, hh * 0.66f), cornerRadius = CornerRadius(24f, 24f), style = detailStroke)
                // Pitched Red-Terracotta Shingled Roof with overhang
                val roof = Path().apply {
                    moveTo(hx - 14f, hy + 10f)
                    lineTo(hx + hw * 0.5f, hy - hh * 0.48f)
                    lineTo(hx + hw + 14f, hy + 10f)
                    close()
                }
                drawPath(roof, color = Color(0xFFE06D53))
                drawPath(roof, color = ink, style = boldStroke)
                // Cute Bone Nameplate above door
                drawRoundRect(color = Color(0xFFFFE082), topLeft = Offset(hx + hw * 0.34f, hy + hh * 0.12f), size = Size(hw * 0.32f, 12f), cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(color = ink, topLeft = Offset(hx + hw * 0.34f, hy + hh * 0.12f), size = Size(hw * 0.32f, 12f), cornerRadius = CornerRadius(6f, 6f), style = detailStroke)
            }

            // ================= 2. DOG FRAME (Left Wall Zone) =================
            DecorVariant.DOG_FRAME_BONE.id -> {
                drawIllustratedHangingFrame(
                    x = w * 0.21f, y = h * 0.21f, fw = w * 0.155f, fh = h * 0.165f,
                    frameColor = Color(0xFFD29968), matColor = Color(0xFFFFFDF8), ink = ink
                ) { cx, cy, r ->
                    // Detailed Outlined 3D Bone with Red Ribbon Bow
                    val boneRect = Size(r * 1.1f, r * 0.38f)
                    drawCircle(color = Color(0xFFFFE5B4), radius = r * 0.24f, center = Offset(cx - r * 0.5f, cy - r * 0.15f))
                    drawCircle(color = Color(0xFFFFE5B4), radius = r * 0.24f, center = Offset(cx - r * 0.5f, cy + r * 0.15f))
                    drawCircle(color = Color(0xFFFFE5B4), radius = r * 0.24f, center = Offset(cx + r * 0.5f, cy - r * 0.15f))
                    drawCircle(color = Color(0xFFFFE5B4), radius = r * 0.24f, center = Offset(cx + r * 0.5f, cy + r * 0.15f))
                    drawRoundRect(color = Color(0xFFFFE5B4), topLeft = Offset(cx - boneRect.width / 2f, cy - boneRect.height / 2f), size = boneRect, cornerRadius = CornerRadius(6f, 6f))
                    drawRoundRect(color = ink, topLeft = Offset(cx - boneRect.width / 2f, cy - boneRect.height / 2f), size = boneRect, cornerRadius = CornerRadius(6f, 6f), style = detailStroke)
                    drawCircle(color = Color(0xFFFF7A6B), radius = r * 0.16f, center = Offset(cx, cy))
                }
            }

            DecorVariant.DOG_FRAME_LANDSCAPE.id -> {
                drawIllustratedHangingFrame(
                    x = w * 0.21f, y = h * 0.21f, fw = w * 0.155f, fh = h * 0.165f,
                    frameColor = Color(0xFF9C7248), matColor = Color(0xFFDDF3FF), ink = ink
                ) { cx, cy, r ->
                    // Sun, White Fluffy Cloud, and Layered Rolling Hills with Fence
                    drawCircle(color = Color(0xFFFFB74D), radius = r * 0.26f, center = Offset(cx - r * 0.35f, cy - r * 0.30f))
                    drawCircle(color = ink, radius = r * 0.26f, center = Offset(cx - r * 0.35f, cy - r * 0.30f), style = detailStroke)
                    drawOval(color = Color.White, topLeft = Offset(cx + r * 0.05f, cy - r * 0.42f), size = Size(r * 0.55f, r * 0.28f))
                    drawOval(color = Color(0xFF81C784), topLeft = Offset(cx - r * 0.85f, cy + r * 0.02f), size = Size(r * 1.7f, r * 0.72f))
                    drawOval(color = ink, topLeft = Offset(cx - r * 0.85f, cy + r * 0.02f), size = Size(r * 1.7f, r * 0.72f), style = detailStroke)
                }
            }

            DecorVariant.DOG_FRAME_PORTRAIT.id -> {
                drawIllustratedHangingFrame(
                    x = w * 0.21f, y = h * 0.21f, fw = w * 0.155f, fh = h * 0.165f,
                    frameColor = Color(0xFFE0B44A), matColor = Color(0xFFFFF3DC), ink = ink
                ) { cx, cy, r ->
                    // Golden Puppy Portrait with Floppy Ears & Nose matching Image 2!
                    drawOval(color = Color(0xFFFFE5B4), topLeft = Offset(cx - r * 0.65f, cy - r * 0.20f), size = Size(r * 0.35f, r * 0.65f))
                    drawOval(color = ink, topLeft = Offset(cx - r * 0.65f, cy - r * 0.20f), size = Size(r * 0.35f, r * 0.65f), style = detailStroke)
                    drawOval(color = Color(0xFFFFE5B4), topLeft = Offset(cx + r * 0.30f, cy - r * 0.20f), size = Size(r * 0.35f, r * 0.65f))
                    drawOval(color = ink, topLeft = Offset(cx + r * 0.30f, cy - r * 0.20f), size = Size(r * 0.35f, r * 0.65f), style = detailStroke)
                    drawCircle(color = Color(0xFFFFE5B4), radius = r * 0.42f, center = Offset(cx, cy + r * 0.05f))
                    drawCircle(color = ink, radius = r * 0.42f, center = Offset(cx, cy + r * 0.05f), style = detailStroke)
                    drawCircle(color = ink, radius = r * 0.06f, center = Offset(cx - r * 0.16f, cy - r * 0.02f))
                    drawCircle(color = ink, radius = r * 0.06f, center = Offset(cx + r * 0.16f, cy - r * 0.02f))
                    drawOval(color = ink, topLeft = Offset(cx - r * 0.12f, cy + r * 0.10f), size = Size(r * 0.24f, r * 0.14f))
                }
            }

            // ================= 3. DOG FURNITURE (Right Floor Zone) =================
            DecorVariant.DOG_FURN_BOWL.id -> {
                val tx = w * 0.59f
                val ty = h * 0.50f
                val tw = w * 0.22f
                val th = h * 0.095f
                // Isometric Wooden Feeder Stand with side legs
                drawRoundRect(color = Color(0xFF9C6D44), topLeft = Offset(tx + 6f, ty + th - 6f), size = Size(12f, 16f), cornerRadius = CornerRadius(4f, 4f))
                drawRoundRect(color = Color(0xFF9C6D44), topLeft = Offset(tx + tw - 18f, ty + th - 6f), size = Size(12f, 16f), cornerRadius = CornerRadius(4f, 4f))
                drawRoundRect(color = Color(0xFFD6A77A), topLeft = Offset(tx, ty), size = Size(tw, th), cornerRadius = CornerRadius(16f, 16f))
                drawRoundRect(color = ink, topLeft = Offset(tx, ty), size = Size(tw, th), cornerRadius = CornerRadius(16f, 16f), style = boldStroke)
                // Left Ceramic Bowl filled with mounded crunchy kibble bits
                val b1 = Offset(tx + tw * 0.28f, ty + th * 0.48f)
                drawCircle(color = Color.White, radius = w * 0.044f, center = b1)
                drawCircle(color = ink, radius = w * 0.044f, center = b1, style = detailStroke)
                drawCircle(color = Color(0xFFB8733E), radius = w * 0.034f, center = b1)
                drawCircle(color = ink, radius = w * 0.008f, center = Offset(b1.x - 6f, b1.y - 3f))
                drawCircle(color = ink, radius = w * 0.008f, center = Offset(b1.x + 5f, b1.y + 4f))
                drawCircle(color = ink, radius = w * 0.008f, center = Offset(b1.x + 4f, b1.y - 5f))
                // Right Ceramic Bowl filled with glossy blue water & specular wave
                val b2 = Offset(tx + tw * 0.72f, ty + th * 0.48f)
                drawCircle(color = Color.White, radius = w * 0.044f, center = b2)
                drawCircle(color = ink, radius = w * 0.044f, center = b2, style = detailStroke)
                drawCircle(color = Color(0xFF7AD3EA), radius = w * 0.034f, center = b2)
                drawArc(
                    color = Color.White, startAngle = 195f, sweepAngle = 115f, useCenter = false,
                    topLeft = Offset(b2.x - w * 0.022f, b2.y - w * 0.022f), size = Size(w * 0.044f, w * 0.044f),
                    style = Stroke(width = 2.8f, cap = StrokeCap.Round)
                )
            }

            DecorVariant.DOG_FURN_FOUNTAIN.id -> {
                val fx = w * 0.69f
                val fy = h * 0.55f
                // 3D Tiered Ceramic Water Fountain with Daisy Spout on top
                drawOval(color = Color(0xFFF2F8FB), topLeft = Offset(fx - w * 0.095f, fy - h * 0.045f), size = Size(w * 0.19f, h * 0.105f))
                drawOval(color = ink, topLeft = Offset(fx - w * 0.095f, fy - h * 0.045f), size = Size(w * 0.19f, h * 0.105f), style = boldStroke)
                drawOval(color = Color(0xFF7FD4EB), topLeft = Offset(fx - w * 0.072f, fy - h * 0.032f), size = Size(w * 0.144f, h * 0.072f))
                drawOval(color = ink, topLeft = Offset(fx - w * 0.072f, fy - h * 0.032f), size = Size(w * 0.144f, h * 0.072f), style = detailStroke)
                // Daisy petals in center spout
                for (a in 0..5) {
                    val rad = Math.toRadians((a * 60).toDouble())
                    drawCircle(
                        color = Color.White,
                        radius = 6f,
                        center = Offset(fx + cos(rad).toFloat() * 10f, fy + sin(rad).toFloat() * 6f)
                    )
                }
                drawCircle(color = Color(0xFFFFCA28), radius = 6.5f, center = Offset(fx, fy))
                drawCircle(color = ink, radius = 6.5f, center = Offset(fx, fy), style = detailStroke)
            }

            DecorVariant.DOG_FURN_RUG.id -> {
                val rx = w * 0.68f
                val ry = h * 0.56f
                // Braided Oval Rug with fringe tassels on left & right ends
                for (t in -2..2) {
                    drawLine(color = Color(0xFFF5E6CC), start = Offset(rx - w * 0.14f, ry + t * 6f), end = Offset(rx - w * 0.11f, ry + t * 6f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                    drawLine(color = Color(0xFFF5E6CC), start = Offset(rx + w * 0.11f, ry + t * 6f), end = Offset(rx + w * 0.14f, ry + t * 6f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                }
                drawOval(color = Color(0xFFF5E0BE), topLeft = Offset(rx - w * 0.12f, ry - h * 0.055f), size = Size(w * 0.24f, h * 0.115f))
                drawOval(color = ink, topLeft = Offset(rx - w * 0.12f, ry - h * 0.055f), size = Size(w * 0.24f, h * 0.115f), style = boldStroke)
                drawOval(color = Color(0xFFE5B879), topLeft = Offset(rx - w * 0.082f, ry - h * 0.036f), size = Size(w * 0.164f, h * 0.075f))
                drawOval(color = ink, topLeft = Offset(rx - w * 0.082f, ry - h * 0.036f), size = Size(w * 0.164f, h * 0.075f), style = detailStroke)
            }

            // ================= 4. DOG TOY (Foreground Floor Zone) =================
            DecorVariant.DOG_TOY_BONE.id -> {
                // Outlined Tennis Ball with White Seam + Knotted Rawhide Bone
                val ballC = Offset(w * 0.42f, h * 0.76f)
                drawCircle(color = Color(0xFFD4E157), radius = w * 0.036f, center = ballC)
                drawArc(
                    color = Color.White, startAngle = 25f, sweepAngle = 145f, useCenter = false,
                    topLeft = Offset(ballC.x - w * 0.024f, ballC.y - w * 0.024f), size = Size(w * 0.048f, w * 0.048f),
                    style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                )
                drawCircle(color = ink, radius = w * 0.036f, center = ballC, style = boldStroke)

                val bx = w * 0.51f
                val by = h * 0.75f
                drawCircle(color = Color(0xFFFFE5B4), radius = w * 0.021f, center = Offset(bx, by - 5f))
                drawCircle(color = Color(0xFFFFE5B4), radius = w * 0.021f, center = Offset(bx, by + 9f))
                drawCircle(color = Color(0xFFFFE5B4), radius = w * 0.021f, center = Offset(bx + w * 0.085f, by - 5f))
                drawCircle(color = Color(0xFFFFE5B4), radius = w * 0.021f, center = Offset(bx + w * 0.085f, by + 9f))
                drawRoundRect(color = Color(0xFFFFE5B4), topLeft = Offset(bx, by - 6f), size = Size(w * 0.085f, 16f), cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(color = ink, topLeft = Offset(bx - 6f, by - 9f), size = Size(w * 0.085f + 12f, 22f), cornerRadius = CornerRadius(10f, 10f), style = boldStroke)
            }

            DecorVariant.DOG_TOY_ROPE.id -> {
                // Braided Figure-8 Tug Rope with frayed tassels
                val rx = w * 0.44f
                val ry = h * 0.755f
                drawLine(color = Color(0xFFFFF3E0), start = Offset(rx - 22f, ry + 6f), end = Offset(rx - 6f, ry + 2f), strokeWidth = 8f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFFFFF3E0), start = Offset(rx + w * 0.11f, ry + 2f), end = Offset(rx + w * 0.11f + 16f, ry + 6f), strokeWidth = 8f, cap = StrokeCap.Round)
                for (i in 0..4) {
                    val cx = rx + i * (w * 0.026f)
                    val cy = ry + (i % 2) * 5f
                    drawCircle(color = if (i % 2 == 0) Color(0xFFFF7A6B) else Color(0xFFFFCA28), radius = w * 0.022f, center = Offset(cx, cy))
                    drawCircle(color = ink, radius = w * 0.022f, center = Offset(cx, cy), style = detailStroke)
                }
            }

            DecorVariant.DOG_TOY_DUCK.id -> {
                // Detailed Rubber Duck Toy with Orange Bill, Folded Wing & Outlined Silhouette
                val dx = w * 0.47f
                val dy = h * 0.755f
                drawOval(color = Color(0xFFFFD54F), topLeft = Offset(dx - 18f, dy - 10f), size = Size(48f, 28f))
                drawOval(color = ink, topLeft = Offset(dx - 18f, dy - 10f), size = Size(48f, 28f), style = boldStroke)
                // Wing detail
                drawOval(color = Color(0xFFFFB300), topLeft = Offset(dx - 4f, dy - 3f), size = Size(24f, 13f))
                drawOval(color = ink, topLeft = Offset(dx - 4f, dy - 3f), size = Size(24f, 13f), style = detailStroke)
                // Head & bill
                drawCircle(color = Color(0xFFFFE082), radius = 15f, center = Offset(dx - 10f, dy - 14f))
                drawCircle(color = ink, radius = 15f, center = Offset(dx - 10f, dy - 14f), style = boldStroke)
                drawOval(color = Color(0xFFFF7043), topLeft = Offset(dx - 31f, dy - 17f), size = Size(14f, 9f))
                drawOval(color = ink, topLeft = Offset(dx - 31f, dy - 17f), size = Size(14f, 9f), style = detailStroke)
                drawCircle(color = ink, radius = 3f, center = Offset(dx - 13f, dy - 16f))
            }

            // ================= 5. CAT REST (Right Floor Zone) =================
            DecorVariant.CAT_REST_PEACH.id -> {
                val cx = w * 0.69f
                val cy = h * 0.58f
                drawOval(color = Color(0x24000000), topLeft = Offset(cx - w * 0.125f, cy - h * 0.045f), size = Size(w * 0.25f, h * 0.115f))
                // Scalloped Macaron Cat Bed with stitched pleats
                drawOval(color = Color(0xFFFFAB91), topLeft = Offset(cx - w * 0.115f, cy - h * 0.052f), size = Size(w * 0.23f, h * 0.105f))
                drawOval(color = ink, topLeft = Offset(cx - w * 0.115f, cy - h * 0.052f), size = Size(w * 0.23f, h * 0.105f), style = boldStroke)
                drawOval(color = Color(0xFFFFF3EB), topLeft = Offset(cx - w * 0.078f, cy - h * 0.034f), size = Size(w * 0.156f, h * 0.068f))
                drawOval(color = ink, topLeft = Offset(cx - w * 0.078f, cy - h * 0.034f), size = Size(w * 0.156f, h * 0.068f), style = detailStroke)
                // Cute Cat-Ear Pillow resting inside cushion
                drawCircle(color = Color(0xFFFFCCBC), radius = 12f, center = Offset(cx + 14f, cy - 8f))
                drawCircle(color = ink, radius = 12f, center = Offset(cx + 14f, cy - 8f), style = detailStroke)
            }

            DecorVariant.CAT_REST_HAMMOCK.id -> {
                val hx = w * 0.58f
                val hy = h * 0.52f
                val hw = w * 0.22f
                val hh = h * 0.10f
                // Crossed wooden hammock stand legs
                drawLine(color = Color(0xFF8D5B38), start = Offset(hx + 6f, hy + hh), end = Offset(hx + hw - 6f, hy + 10f), strokeWidth = 8f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFF8D5B38), start = Offset(hx + 6f, hy + 10f), end = Offset(hx + hw - 6f, hy + hh), strokeWidth = 8f, cap = StrokeCap.Round)
                // Quilted Suspended Canvas Sling
                drawOval(color = Color(0xFFFFF8EE), topLeft = Offset(hx + 4f, hy), size = Size(hw - 8f, hh * 0.78f))
                drawOval(color = ink, topLeft = Offset(hx + 4f, hy), size = Size(hw - 8f, hh * 0.78f), style = boldStroke)
            }

            DecorVariant.CAT_REST_BASKET.id -> {
                // Woven Rattan Cat-Ear Dome House with weave lines & plush inner pad
                val bx = w * 0.59f
                val by = h * 0.48f
                val bw = w * 0.20f
                val bh = h * 0.15f
                // Cat ear bumps on top of rattan dome
                val leftEar = Path().apply {
                    moveTo(bx + bw * 0.15f, by + 14f)
                    lineTo(bx + bw * 0.22f, by - 14f)
                    lineTo(bx + bw * 0.42f, by + 6f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(bx + bw * 0.85f, by + 14f)
                    lineTo(bx + bw * 0.78f, by - 14f)
                    lineTo(bx + bw * 0.58f, by + 6f)
                    close()
                }
                drawPath(leftEar, color = Color(0xFFD6AE82))
                drawPath(leftEar, color = ink, style = boldStroke)
                drawPath(rightEar, color = Color(0xFFD6AE82))
                drawPath(rightEar, color = ink, style = boldStroke)
                drawOval(color = Color(0xFFE0BA8E), topLeft = Offset(bx, by), size = Size(bw, bh))
                drawOval(color = ink, topLeft = Offset(bx, by), size = Size(bw, bh), style = boldStroke)
                // Dark cozy entrance hole + pink cushion inside
                drawOval(color = Color(0xFF5A3D28), topLeft = Offset(bx + bw * 0.22f, by + bh * 0.38f), size = Size(bw * 0.56f, bh * 0.52f))
                drawOval(color = Color(0xFFFFAB91), topLeft = Offset(bx + bw * 0.26f, by + bh * 0.62f), size = Size(bw * 0.48f, bh * 0.24f))
                drawOval(color = ink, topLeft = Offset(bx + bw * 0.22f, by + bh * 0.38f), size = Size(bw * 0.56f, bh * 0.52f), style = detailStroke)
            }

            // ================= 6. CAT FRAME (Left Wall Zone so window on right wall stays clear) =================
            DecorVariant.CAT_FRAME_PAW.id -> {
                drawIllustratedHangingFrame(
                    x = w * 0.21f, y = h * 0.21f, fw = w * 0.155f, fh = h * 0.165f,
                    frameColor = Color(0xFFDAA47C), matColor = Color(0xFFFFFAF6), ink = ink
                ) { cx, cy, r ->
                    val padColor = Color(0xFFFF8B7B)
                    drawOval(color = padColor, topLeft = Offset(cx - r * 0.34f, cy - r * 0.04f), size = Size(r * 0.68f, r * 0.52f))
                    drawOval(color = ink, topLeft = Offset(cx - r * 0.34f, cy - r * 0.04f), size = Size(r * 0.68f, r * 0.52f), style = detailStroke)
                    listOf(-0.42f to -0.22f, -0.15f to -0.38f, 0.15f to -0.38f, 0.42f to -0.22f).forEach { (ox, oy) ->
                        drawCircle(color = padColor, radius = r * 0.14f, center = Offset(cx + r * ox, cy + r * oy))
                        drawCircle(color = ink, radius = r * 0.14f, center = Offset(cx + r * ox, cy + r * oy), style = Stroke(width = 1.6f))
                    }
                }
            }

            DecorVariant.CAT_FRAME_NIGHT.id -> {
                drawIllustratedHangingFrame(
                    x = w * 0.21f, y = h * 0.21f, fw = w * 0.155f, fh = h * 0.165f,
                    frameColor = Color(0xFF7D6B5D), matColor = Color(0xFF283149), ink = ink
                ) { cx, cy, r ->
                    drawCircle(color = Color(0xFFFFE082), radius = r * 0.40f, center = Offset(cx, cy))
                    drawCircle(color = Color(0xFF283149), radius = r * 0.32f, center = Offset(cx + r * 0.16f, cy - r * 0.10f))
                    drawCircle(color = Color(0xFFFFF59D), radius = 3.5f, center = Offset(cx - r * 0.42f, cy - r * 0.38f))
                    drawCircle(color = Color(0xFFFFF59D), radius = 2.8f, center = Offset(cx + r * 0.38f, cy + r * 0.35f))
                }
            }

            DecorVariant.CAT_FRAME_ART.id -> {
                drawIllustratedHangingFrame(
                    x = w * 0.21f, y = h * 0.21f, fw = w * 0.155f, fh = h * 0.165f,
                    frameColor = Color(0xFFC8996E), matColor = Color(0xFFFFF5EA), ink = ink
                ) { cx, cy, r ->
                    // Illustrated Siamese Cat Portrait matching Images 3-5!
                    drawCircle(color = Color(0xFFFAF6F0), radius = r * 0.42f, center = Offset(cx, cy + r * 0.08f))
                    drawCircle(color = Color(0xFF6B5344), radius = r * 0.24f, center = Offset(cx, cy + r * 0.10f))
                    drawCircle(color = ink, radius = r * 0.42f, center = Offset(cx, cy + r * 0.08f), style = detailStroke)
                    drawCircle(color = ink, radius = 3.2f, center = Offset(cx - r * 0.15f, cy + r * 0.04f))
                    drawCircle(color = ink, radius = 3.2f, center = Offset(cx + r * 0.15f, cy + r * 0.04f))
                }
            }

            // ================= 7. CAT FURNITURE (Left Floor Zone) =================
            DecorVariant.CAT_FURN_TOWER.id -> {
                // Detailed 3-Tier Cat Condo Tower with Condo Box, Sisal Scratching Posts, Top Bolster Bed & Hanging Toy!
                val tx = w * 0.17f
                val ty = h * 0.53f
                val tw = w * 0.22f
                // Base Board
                drawRoundRect(color = Color(0xFFE6CEB2), topLeft = Offset(tx, ty), size = Size(tw, h * 0.065f), cornerRadius = CornerRadius(14f, 14f))
                drawRoundRect(color = ink, topLeft = Offset(tx, ty), size = Size(tw, h * 0.065f), cornerRadius = CornerRadius(14f, 14f), style = boldStroke)
                // Cube Condo House on bottom tier with cat-head entrance hole
                drawRoundRect(color = Color(0xFFF5E6D3), topLeft = Offset(tx + 10f, ty - h * 0.085f), size = Size(tw * 0.52f, h * 0.095f), cornerRadius = CornerRadius(12f, 12f))
                drawRoundRect(color = ink, topLeft = Offset(tx + 10f, ty - h * 0.085f), size = Size(tw * 0.52f, h * 0.095f), cornerRadius = CornerRadius(12f, 12f), style = boldStroke)
                drawCircle(color = Color(0xFF5A402E), radius = w * 0.028f, center = Offset(tx + 10f + tw * 0.26f, ty - h * 0.035f))
                // Tall Sisal Rope Post with wound horizontal rope texture
                val px = tx + tw * 0.64f
                val py = h * 0.30f
                val pw = w * 0.048f
                val ph = h * 0.24f
                drawRoundRect(color = Color(0xFFD2A679), topLeft = Offset(px, py), size = Size(pw, ph), cornerRadius = CornerRadius(8f, 8f))
                for (r in 1..8) {
                    val ry = py + (ph / 9f) * r
                    drawLine(color = ink, start = Offset(px, ry), end = Offset(px + pw, ry + 3f), strokeWidth = 1.8f)
                }
                drawRoundRect(color = ink, topLeft = Offset(px, py), size = Size(pw, ph), cornerRadius = CornerRadius(8f, 8f), style = boldStroke)
                // Top Plush Lookout Bed with raised rim
                drawRoundRect(color = Color(0xFFFFF8EE), topLeft = Offset(tx + tw * 0.25f, py - h * 0.038f), size = Size(tw * 0.72f, h * 0.048f), cornerRadius = CornerRadius(14f, 14f))
                drawRoundRect(color = ink, topLeft = Offset(tx + tw * 0.25f, py - h * 0.038f), size = Size(tw * 0.72f, h * 0.048f), cornerRadius = CornerRadius(14f, 14f), style = boldStroke)
                // Dangling Elastic String & Pink Pom-Pom Ball
                val stringX = tx + tw * 0.90f
                drawLine(color = ink, start = Offset(stringX, py + 8f), end = Offset(stringX, py + h * 0.075f), strokeWidth = 2.4f)
                drawCircle(color = Color(0xFFFF8B7B), radius = w * 0.022f, center = Offset(stringX, py + h * 0.082f))
                drawCircle(color = ink, radius = w * 0.022f, center = Offset(stringX, py + h * 0.082f), style = detailStroke)
            }

            DecorVariant.CAT_FURN_CACTUS.id -> {
                // Detailed Cute Cactus Scratcher with Sisal Striping & Blooming Pink Flower on Crown
                val cx = w * 0.28f
                val by = h * 0.56f
                drawOval(color = Color(0xFFE0BE96), topLeft = Offset(cx - w * 0.095f, by - h * 0.03f), size = Size(w * 0.19f, h * 0.075f))
                drawOval(color = ink, topLeft = Offset(cx - w * 0.095f, by - h * 0.03f), size = Size(w * 0.19f, h * 0.075f), style = boldStroke)
                // Cactus Side Arm
                drawRoundRect(color = Color(0xFF7CB342), topLeft = Offset(cx - w * 0.075f, h * 0.39f), size = Size(w * 0.06f, h * 0.085f), cornerRadius = CornerRadius(18f, 18f))
                drawRoundRect(color = ink, topLeft = Offset(cx - w * 0.075f, h * 0.39f), size = Size(w * 0.06f, h * 0.085f), cornerRadius = CornerRadius(18f, 18f), style = boldStroke)
                // Main Cactus Trunk
                drawRoundRect(color = Color(0xFF689F38), topLeft = Offset(cx - w * 0.028f, h * 0.31f), size = Size(w * 0.056f, h * 0.24f), cornerRadius = CornerRadius(22f, 22f))
                for (r in 1..6) {
                    val ry = h * (0.33f + r * 0.032f)
                    drawLine(color = Color(0x552E5718), start = Offset(cx - w * 0.025f, ry), end = Offset(cx + w * 0.025f, ry), strokeWidth = 2.2f)
                }
                drawRoundRect(color = ink, topLeft = Offset(cx - w * 0.028f, h * 0.31f), size = Size(w * 0.056f, h * 0.24f), cornerRadius = CornerRadius(22f, 22f), style = boldStroke)
                // Pink Flower Blossom on Top
                drawCircle(color = Color(0xFFFF8B7B), radius = w * 0.024f, center = Offset(cx, h * 0.305f))
                drawCircle(color = ink, radius = w * 0.024f, center = Offset(cx, h * 0.305f), style = detailStroke)
            }

            DecorVariant.CAT_FURN_BOWL.id -> {
                val bx = w * 0.21f
                val by = h * 0.52f
                drawRoundRect(color = Color(0xFFFFF8F0), topLeft = Offset(bx, by), size = Size(w * 0.18f, h * 0.08f), cornerRadius = CornerRadius(16f, 16f))
                drawRoundRect(color = ink, topLeft = Offset(bx, by), size = Size(w * 0.18f, h * 0.08f), cornerRadius = CornerRadius(16f, 16f), style = boldStroke)
                drawCircle(color = Color(0xFFC88752), radius = w * 0.032f, center = Offset(bx + w * 0.055f, by + h * 0.04f))
                drawCircle(color = ink, radius = w * 0.032f, center = Offset(bx + w * 0.055f, by + h * 0.04f), style = detailStroke)
                drawCircle(color = Color(0xFF80DEEA), radius = w * 0.032f, center = Offset(bx + w * 0.125f, by + h * 0.04f))
                drawCircle(color = ink, radius = w * 0.032f, center = Offset(bx + w * 0.125f, by + h * 0.04f), style = detailStroke)
            }

            // ================= 8. CAT TOY (Foreground Floor Zone) =================
            DecorVariant.CAT_TOY_YARN.id -> {
                // Detailed Wound Yarn Balls with Crisscross Thread Lines & Trailing Unwound String
                val c1 = Offset(w * 0.44f, h * 0.755f)
                val c2 = Offset(w * 0.515f, h * 0.775f)
                val trail = Path().apply {
                    moveTo(c1.x, c1.y + 12f)
                    cubicTo(c1.x - 24f, c1.y + 24f, c1.x - 36f, c1.y + 6f, c1.x - 48f, c1.y + 18f)
                }
                drawPath(trail, color = ink, style = Stroke(width = 4.5f, cap = StrokeCap.Round))
                drawPath(trail, color = Color(0xFFFF8B7B), style = Stroke(width = 2.4f, cap = StrokeCap.Round))

                drawCircle(color = Color(0xFFFF8B7B), radius = w * 0.038f, center = c1)
                drawArc(color = ink, startAngle = 15f, sweepAngle = 150f, useCenter = false, topLeft = Offset(c1.x - w * 0.025f, c1.y - w * 0.025f), size = Size(w * 0.05f, w * 0.05f), style = detailStroke)
                drawArc(color = ink, startAngle = 115f, sweepAngle = 150f, useCenter = false, topLeft = Offset(c1.x - w * 0.022f, c1.y - w * 0.022f), size = Size(w * 0.044f, w * 0.044f), style = detailStroke)
                drawCircle(color = ink, radius = w * 0.038f, center = c1, style = boldStroke)

                drawCircle(color = Color(0xFFFFE082), radius = w * 0.029f, center = c2)
                drawArc(color = ink, startAngle = 40f, sweepAngle = 140f, useCenter = false, topLeft = Offset(c2.x - w * 0.018f, c2.y - w * 0.018f), size = Size(w * 0.036f, w * 0.036f), style = detailStroke)
                drawCircle(color = ink, radius = w * 0.029f, center = c2, style = boldStroke)
            }

            DecorVariant.CAT_TOY_FEATHER.id -> {
                // Wooden Wand + Cute Illustrated Plush Mouse Toy with Ears, Whiskers & Tail!
                val mx = w * 0.49f
                val my = h * 0.76f
                drawLine(color = ink, start = Offset(w * 0.38f, h * 0.78f), end = Offset(w * 0.52f, h * 0.72f), strokeWidth = 6.5f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFFD2A679), start = Offset(w * 0.38f, h * 0.78f), end = Offset(w * 0.52f, h * 0.72f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                // Plush Mouse Body, Pink Ear & Tail
                drawOval(color = Color(0xFFB0BEC5), topLeft = Offset(mx - 14f, my - 10f), size = Size(34f, 22f))
                drawOval(color = ink, topLeft = Offset(mx - 14f, my - 10f), size = Size(34f, 22f), style = boldStroke)
                drawCircle(color = Color(0xFFFFAB91), radius = 7f, center = Offset(mx - 4f, my - 10f))
                drawCircle(color = ink, radius = 7f, center = Offset(mx - 4f, my - 10f), style = detailStroke)
                drawCircle(color = ink, radius = 2.2f, center = Offset(mx - 8f, my - 2f))
            }

            DecorVariant.CAT_TOY_TRACK.id -> {
                // 2-Tier Wooden Ball Track Turntable with Colorful Rolling Balls
                val tx = w * 0.50f
                val ty = h * 0.76f
                drawOval(color = Color(0xFFD9B282), topLeft = Offset(tx - w * 0.085f, ty - h * 0.04f), size = Size(w * 0.17f, h * 0.08f))
                drawOval(color = ink, topLeft = Offset(tx - w * 0.085f, ty - h * 0.04f), size = Size(w * 0.17f, h * 0.08f), style = boldStroke)
                drawOval(color = Color(0xFFF3DEC0), topLeft = Offset(tx - w * 0.055f, ty - h * 0.03f), size = Size(w * 0.11f, h * 0.052f))
                drawOval(color = ink, topLeft = Offset(tx - w * 0.055f, ty - h * 0.03f), size = Size(w * 0.11f, h * 0.052f), style = detailStroke)
                drawCircle(color = Color(0xFFFF8B7B), radius = 7.5f, center = Offset(tx - w * 0.055f, ty + 6f))
                drawCircle(color = ink, radius = 7.5f, center = Offset(tx - w * 0.055f, ty + 6f), style = detailStroke)
                drawCircle(color = Color(0xFF4DD0E1), radius = 7.5f, center = Offset(tx + w * 0.055f, ty + 2f))
                drawCircle(color = ink, radius = 7.5f, center = Offset(tx + w * 0.055f, ty + 2f), style = detailStroke)
            }

            // ================= 9. GECKO REST (Left Floor Zone) =================
            DecorVariant.GECKO_REST_STONE.id -> {
                // Sculpted Multi-Faceted Warm Basking Rock Formation with Crack Lines & Sprout
                val rx = w * 0.18f
                val ry = h * 0.53f
                val rw = w * 0.23f
                val rh = h * 0.11f
                val rockPath = Path().apply {
                    moveTo(rx, ry + rh * 0.7f)
                    lineTo(rx + rw * 0.18f, ry + rh * 0.15f)
                    lineTo(rx + rw * 0.55f, ry)
                    lineTo(rx + rw * 0.88f, ry + rh * 0.22f)
                    lineTo(rx + rw, ry + rh * 0.68f)
                    lineTo(rx + rw * 0.72f, ry + rh)
                    lineTo(rx + rw * 0.22f, ry + rh * 0.95f)
                    close()
                }
                drawPath(rockPath, color = Color(0xFFD7B692))
                // Top sunny flat plateau facet
                val topFacet = Path().apply {
                    moveTo(rx + rw * 0.20f, ry + rh * 0.25f)
                    lineTo(rx + rw * 0.55f, ry + rh * 0.10f)
                    lineTo(rx + rw * 0.82f, ry + rh * 0.28f)
                    lineTo(rx + rw * 0.52f, ry + rh * 0.52f)
                    close()
                }
                drawPath(topFacet, color = Color(0xFFF0DEC6))
                drawPath(rockPath, color = ink, style = boldStroke)
                // Rock strata crack line
                drawLine(color = ink, start = Offset(rx + rw * 0.25f, ry + rh * 0.52f), end = Offset(rx + rw * 0.68f, ry + rh * 0.62f), strokeWidth = 2.0f)
            }

            DecorVariant.GECKO_REST_SLATE.id -> {
                val sx = w * 0.18f
                val sy = h * 0.51f
                for (tier in 0..2) {
                    val tx = sx + tier * 10f
                    val ty = sy + (2 - tier) * 14f
                    val tw = w * (0.22f - tier * 0.035f)
                    drawRoundRect(color = Color(0xFF9E9489), topLeft = Offset(tx, ty), size = Size(tw, 24f), cornerRadius = CornerRadius(8f, 8f))
                    drawRoundRect(color = ink, topLeft = Offset(tx, ty), size = Size(tw, 24f), cornerRadius = CornerRadius(8f, 8f), style = boldStroke)
                }
            }

            DecorVariant.GECKO_REST_MOSS.id -> {
                val mx = w * 0.19f
                val my = h * 0.54f
                drawOval(color = Color(0xFFA89C8E), topLeft = Offset(mx, my), size = Size(w * 0.22f, h * 0.10f))
                drawOval(color = ink, topLeft = Offset(mx, my), size = Size(w * 0.22f, h * 0.10f), style = boldStroke)
                // Bumpy lush green moss clusters
                drawOval(color = Color(0xFF7CB342), topLeft = Offset(mx + 12f, my - 6f), size = Size(w * 0.17f, h * 0.075f))
                drawOval(color = ink, topLeft = Offset(mx + 12f, my - 6f), size = Size(w * 0.17f, h * 0.075f), style = boldStroke)
                drawCircle(color = Color(0xFF9CCC65), radius = 14f, center = Offset(mx + 34f, my + 8f))
            }

            // ================= 10. GECKO FRAME (Left Wall Zone) =================
            DecorVariant.GECKO_FRAME_LEAF.id -> {
                drawIllustratedHangingFrame(
                    x = w * 0.21f, y = h * 0.21f, fw = w * 0.155f, fh = h * 0.165f,
                    frameColor = Color(0xFFC2956B), matColor = Color(0xFFFAF6EE), ink = ink
                ) { cx, cy, r ->
                    drawOval(color = Color(0xFF66BB6A), topLeft = Offset(cx - r * 0.45f, cy - r * 0.45f), size = Size(r * 0.90f, r * 0.90f))
                    drawOval(color = ink, topLeft = Offset(cx - r * 0.45f, cy - r * 0.45f), size = Size(r * 0.90f, r * 0.90f), style = detailStroke)
                    drawLine(color = ink, start = Offset(cx, cy - r * 0.45f), end = Offset(cx, cy + r * 0.50f), strokeWidth = 2.2f)
                }
            }

            DecorVariant.GECKO_FRAME_DESERT.id -> {
                drawIllustratedHangingFrame(
                    x = w * 0.21f, y = h * 0.21f, fw = w * 0.155f, fh = h * 0.165f,
                    frameColor = Color(0xFFB37A4C), matColor = Color(0xFFFFE0B2), ink = ink
                ) { cx, cy, r ->
                    drawCircle(color = Color(0xFFFF7043), radius = r * 0.30f, center = Offset(cx, cy - r * 0.15f))
                    drawCircle(color = ink, radius = r * 0.30f, center = Offset(cx, cy - r * 0.15f), style = detailStroke)
                    drawOval(color = Color(0xFFD89756), topLeft = Offset(cx - r * 0.8f, cy + r * 0.05f), size = Size(r * 1.6f, r * 0.65f))
                    drawOval(color = ink, topLeft = Offset(cx - r * 0.8f, cy + r * 0.05f), size = Size(r * 1.6f, r * 0.65f), style = detailStroke)
                }
            }

            DecorVariant.GECKO_FRAME_GECKO.id -> {
                drawIllustratedHangingFrame(
                    x = w * 0.21f, y = h * 0.21f, fw = w * 0.155f, fh = h * 0.165f,
                    frameColor = Color(0xFF7D6B58), matColor = Color(0xFFE8F5E9), ink = ink
                ) { cx, cy, r ->
                    // Top-Down Gecko Head Icon matching Image 1!
                    drawOval(color = Color(0xFFC4E0F2), topLeft = Offset(cx - r * 0.52f, cy - r * 0.22f), size = Size(r * 0.26f, r * 0.42f))
                    drawOval(color = Color(0xFFC4E0F2), topLeft = Offset(cx + r * 0.26f, cy - r * 0.22f), size = Size(r * 0.26f, r * 0.42f))
                    drawOval(color = Color(0xFFF5E6C8), topLeft = Offset(cx - r * 0.38f, cy - r * 0.45f), size = Size(r * 0.76f, r * 0.90f))
                    drawOval(color = ink, topLeft = Offset(cx - r * 0.38f, cy - r * 0.45f), size = Size(r * 0.76f, r * 0.90f), style = detailStroke)
                }
            }

            // ================= 11. GECKO FURNITURE (Right Floor Zone) =================
            DecorVariant.GECKO_FURN_BRANCH.id -> {
                // Detailed Gnarled Climbing Driftwood with Bark Rings, Forked Branches & Sprouting Leaves
                val mainBranch = Path().apply {
                    moveTo(w * 0.55f, h * 0.59f)
                    cubicTo(w * 0.62f, h * 0.47f, w * 0.72f, h * 0.46f, w * 0.82f, h * 0.53f)
                }
                drawPath(mainBranch, color = ink, style = Stroke(width = 27f, cap = StrokeCap.Round))
                drawPath(mainBranch, color = Color(0xFFB37E52), style = Stroke(width = 20f, cap = StrokeCap.Round))
                // Forked upper twig
                drawLine(color = ink, start = Offset(w * 0.68f, h * 0.48f), end = Offset(w * 0.74f, h * 0.40f), strokeWidth = 16f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFFC48F63), start = Offset(w * 0.68f, h * 0.48f), end = Offset(w * 0.74f, h * 0.40f), strokeWidth = 10f, cap = StrokeCap.Round)
                // Outlined Green Leaves sprouting from branch
                drawOval(color = Color(0xFF8BC34A), topLeft = Offset(w * 0.72f, h * 0.365f), size = Size(28f, 16f))
                drawOval(color = ink, topLeft = Offset(w * 0.72f, h * 0.365f), size = Size(28f, 16f), style = detailStroke)
                drawOval(color = Color(0xFF7CB342), topLeft = Offset(w * 0.60f, h * 0.45f), size = Size(24f, 14f))
                drawOval(color = ink, topLeft = Offset(w * 0.60f, h * 0.45f), size = Size(24f, 14f), style = detailStroke)
            }

            DecorVariant.GECKO_FURN_CAVE.id -> {
                val cx = w * 0.58f
                val cy = h * 0.49f
                val cw = w * 0.23f
                val ch = h * 0.14f
                drawOval(color = Color(0xFFE08D60), topLeft = Offset(cx, cy), size = Size(cw, ch))
                drawOval(color = ink, topLeft = Offset(cx, cy), size = Size(cw, ch), style = boldStroke)
                // Cave Entrance Arch
                drawOval(color = Color(0xFF47281A), topLeft = Offset(cx + cw * 0.20f, cy + ch * 0.40f), size = Size(cw * 0.55f, ch * 0.54f))
                drawOval(color = ink, topLeft = Offset(cx + cw * 0.20f, cy + ch * 0.40f), size = Size(cw * 0.55f, ch * 0.54f), style = boldStroke)
            }

            DecorVariant.GECKO_FURN_COCONUT.id -> {
                val cx = w * 0.59f
                val cy = h * 0.49f
                val cw = w * 0.20f
                val ch = h * 0.14f
                drawOval(color = Color(0xFF795548), topLeft = Offset(cx, cy), size = Size(cw, ch))
                drawOval(color = ink, topLeft = Offset(cx, cy), size = Size(cw, ch), style = boldStroke)
                drawOval(color = Color(0xFF2D1B15), topLeft = Offset(cx + cw * 0.24f, cy + ch * 0.42f), size = Size(cw * 0.52f, ch * 0.52f))
                drawOval(color = ink, topLeft = Offset(cx + cw * 0.24f, cy + ch * 0.42f), size = Size(cw * 0.52f, ch * 0.52f), style = detailStroke)
            }

            // ================= 12. GECKO TOY / PLANTS (Foreground Floor Zone) =================
            DecorVariant.GECKO_TOY_SUCCULENT.id -> {
                val px = w * 0.48f
                val py = h * 0.76f
                // Outlined Terracotta Pot with Rim Lip
                drawRoundRect(color = Color(0xFFD98258), topLeft = Offset(px - 26f, py - 4f), size = Size(52f, 28f), cornerRadius = CornerRadius(10f, 10f))
                drawRoundRect(color = ink, topLeft = Offset(px - 26f, py - 4f), size = Size(52f, 28f), cornerRadius = CornerRadius(10f, 10f), style = boldStroke)
                // Multi-Leaf Outlined Rosette Succulent
                for (a in 0..5) {
                    val rad = Math.toRadians((a * 60).toDouble())
                    val lx = px + cos(rad).toFloat() * 14f
                    val ly = py - 8f + sin(rad).toFloat() * 9f
                    drawCircle(color = Color(0xFF81C784), radius = 11f, center = Offset(lx, ly))
                    drawCircle(color = ink, radius = 11f, center = Offset(lx, ly), style = detailStroke)
                }
                drawCircle(color = Color(0xFFC8E6C9), radius = 9f, center = Offset(px, py - 8f))
                drawCircle(color = ink, radius = 9f, center = Offset(px, py - 8f), style = detailStroke)
                // Smooth Outlined River Pebbles beside pot
                drawOval(color = Color(0xFFD7CCC8), topLeft = Offset(px + 32f, py + 4f), size = Size(24f, 15f))
                drawOval(color = ink, topLeft = Offset(px + 32f, py + 4f), size = Size(24f, 15f), style = detailStroke)
            }

            DecorVariant.GECKO_TOY_FERN.id -> {
                val fx = w * 0.44f
                val fy = h * 0.74f
                drawRoundRect(color = Color(0xFF8D6E63), topLeft = Offset(fx, fy), size = Size(w * 0.13f, 24f), cornerRadius = CornerRadius(12f, 12f))
                drawRoundRect(color = ink, topLeft = Offset(fx, fy), size = Size(w * 0.13f, 24f), cornerRadius = CornerRadius(12f, 12f), style = boldStroke)
                drawOval(color = Color(0xFF66BB6A), topLeft = Offset(fx - 16f, fy - 12f), size = Size(32f, 18f))
                drawOval(color = ink, topLeft = Offset(fx - 16f, fy - 12f), size = Size(32f, 18f), style = detailStroke)
                drawOval(color = Color(0xFF81C784), topLeft = Offset(fx + w * 0.09f, fy - 12f), size = Size(32f, 18f))
                drawOval(color = ink, topLeft = Offset(fx + w * 0.09f, fy - 12f), size = Size(32f, 18f), style = detailStroke)
            }

            DecorVariant.GECKO_TOY_DISH.id -> {
                val dx = w * 0.43f
                val dy = h * 0.73f
                drawOval(color = Color(0xFF81C784), topLeft = Offset(dx, dy), size = Size(w * 0.15f, h * 0.072f))
                drawOval(color = ink, topLeft = Offset(dx, dy), size = Size(w * 0.15f, h * 0.072f), style = boldStroke)
                drawOval(color = Color(0xFF80DEEA), topLeft = Offset(dx + 10f, dy + 7f), size = Size(w * 0.15f - 20f, h * 0.072f - 14f))
                drawOval(color = ink, topLeft = Offset(dx + 10f, dy + 7f), size = Size(w * 0.15f - 20f, h * 0.072f - 14f), style = detailStroke)
            }
        }
    }
}

private fun DrawScope.drawIllustratedHangingFrame(
    x: Float,
    y: Float,
    fw: Float,
    fh: Float,
    frameColor: Color,
    matColor: Color,
    ink: Color,
    artContent: DrawScope.(cx: Float, cy: Float, r: Float) -> Unit
) {
    val boldStroke = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val detailStroke = Stroke(width = 2.0f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Hanging Nail & V-String above the frame!
    val topCenter = Offset(x + fw * 0.5f, y)
    val nailPos = Offset(x + fw * 0.5f, y - 16f)
    drawLine(color = ink, start = nailPos, end = Offset(x + fw * 0.25f, y), strokeWidth = 2.0f)
    drawLine(color = ink, start = nailPos, end = Offset(x + fw * 0.75f, y), strokeWidth = 2.0f)
    drawCircle(color = Color(0xFFD4AF37), radius = 4.2f, center = nailPos)
    drawCircle(color = ink, radius = 4.2f, center = nailPos, style = Stroke(width = 1.6f))

    // Drop shadow
    drawRoundRect(
        color = Color(0x24000000),
        topLeft = Offset(x + 5f, y + 6f),
        size = Size(fw, fh),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Wooden Frame Border with Bold Outline
    drawRoundRect(
        color = frameColor,
        topLeft = Offset(x, y),
        size = Size(fw, fh),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = ink,
        topLeft = Offset(x, y),
        size = Size(fw, fh),
        cornerRadius = CornerRadius(12f, 12f),
        style = boldStroke
    )
    // Inner Mat Board with Outline
    drawRoundRect(
        color = matColor,
        topLeft = Offset(x + fw * 0.12f, y + fh * 0.12f),
        size = Size(fw * 0.76f, fh * 0.76f),
        cornerRadius = CornerRadius(7f, 7f)
    )
    drawRoundRect(
        color = ink,
        topLeft = Offset(x + fw * 0.12f, y + fh * 0.12f),
        size = Size(fw * 0.76f, fh * 0.76f),
        cornerRadius = CornerRadius(7f, 7f),
        style = detailStroke
    )
    artContent(topCenter.x, y + fh * 0.5f, minOf(fw, fh) * 0.33f)
}
