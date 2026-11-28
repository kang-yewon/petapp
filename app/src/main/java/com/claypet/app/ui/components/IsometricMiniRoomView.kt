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

/**
 * Isometric 3D Mini Room View with:
 * - Pinch-to-Zoom & Pan (#7: 미니 룸은 확대 가능하게 하기)
 * - Configurable Room Tone & Atmosphere (#6: 방의 전체적 톤과 분위기도 설정할 수 있도록)
 * - Richly detailed 3D furniture & sub-variant items (#4 & #5: 꾸미는 사물 디테일 추가 & 카테고리별 하위 항목)
 * - Bigger, lively pet (~108.dp inside room) roaming autonomously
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
    var targetNormX by remember(customization.species) { mutableFloatStateOf(0.28f) }
    var targetNormY by remember(customization.species) { mutableFloatStateOf(0.24f) }
    var facingDir by remember { mutableFloatStateOf(1f) }
    var isWalking by remember { mutableStateOf(true) }
    var isTappedReaction by remember { mutableStateOf(false) }
    var isScruffDragged by remember { mutableStateOf(false) }

    // Continuous autonomous roaming inside the Mini Room
    LaunchedEffect(customization.species, customization.personality, isScruffDragged) {
        while (true) {
            if (!isScruffDragged) {
                val dx = targetNormX - petNormX
                val dy = targetNormY - petNormY
                val dist = hypot(dx, dy)
                if (dist > 0.025f) {
                    isWalking = true
                    facingDir = if (dx >= 0f) 1f else -1f
                    val step = 0.012f * customization.personality.speedMultiplier
                    val angle = atan2(dy, dx)
                    petNormX = (petNormX + cos(angle) * step).coerceIn(-0.46f, 0.46f)
                    petNormY = (petNormY + sin(angle) * step).coerceIn(-0.18f, 0.48f)
                } else {
                    isWalking = false
                    delay(if (customization.personality == PetPersonality.CALM) 2400L else 1350L)
                    targetNormX = (-42..42).random() / 100f
                    targetNormY = (-15..44).random() / 100f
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
                drawIsometricRoomWithAtmosphere(customization.roomAtmosphere)
                drawDetailedRoomDecorVariants(customization.selectedDecorByCategory)
            }

            // Larger 108.dp Pet inside the Mini Room (#3: 동물 크기 키우기)
            val petSizeDp = 108.dp
            val centerX = widthPx * (0.5f + petNormX * 0.42f)
            val centerY = heightPx * (0.56f + petNormY * 0.34f)

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (centerX - 54.dp.toPx()).roundToInt(),
                            y = (centerY - 54.dp.toPx()).roundToInt()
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
                                targetNormX = petNormX
                                targetNormY = petNormY
                            },
                            onDragCancel = { isScruffDragged = false },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                petNormX = (petNormX + dragAmount.x / (widthPx * 0.42f)).coerceIn(-0.50f, 0.50f)
                                petNormY = (petNormY + dragAmount.y / (heightPx * 0.34f)).coerceIn(-0.24f, 0.50f)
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
                    facingDirection = facingDir
                )
            }
        }
    }
}

private fun DrawScope.drawIsometricRoomWithAtmosphere(atmosphere: RoomAtmosphere) {
    val w = size.width
    val h = size.height
    val apex = Offset(w * 0.5f, h * 0.08f)
    val leftCorner = Offset(w * 0.06f, h * 0.33f)
    val rightCorner = Offset(w * 0.94f, h * 0.33f)
    val centerCorner = Offset(w * 0.5f, h * 0.48f)
    val bottomCorner = Offset(w * 0.5f, h * 0.92f)
    val leftFloorCorner = Offset(w * 0.06f, h * 0.67f)
    val rightFloorCorner = Offset(w * 0.94f, h * 0.67f)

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

    // Subtle Wall Wainscoting / Panel Lines for architectural depth
    for (i in 1..3) {
        val t = i / 4f
        val lx = centerCorner.x + (leftFloorCorner.x - centerCorner.x) * t
        val ly = centerCorner.y + (leftFloorCorner.y - centerCorner.y) * t
        val topY = apex.y + (leftCorner.y - apex.y) * t
        drawLine(
            color = atmosphere.trimColor.copy(alpha = 0.12f),
            start = Offset(lx, topY),
            end = Offset(lx, ly),
            strokeWidth = 2f
        )

        val rx = centerCorner.x + (rightFloorCorner.x - centerCorner.x) * t
        val ry = centerCorner.y + (rightFloorCorner.y - centerCorner.y) * t
        val rTopY = apex.y + (rightCorner.y - apex.y) * t
        drawLine(
            color = atmosphere.trimColor.copy(alpha = 0.12f),
            start = Offset(rx, rTopY),
            end = Offset(rx, ry),
            strokeWidth = 2f
        )
    }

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

    // Isometric Floor Wood Plank / Tile Grid Lines for rich texture
    for (p in 1..4) {
        val ratio = p / 5f
        val startLeft = Offset(
            centerCorner.x + (leftFloorCorner.x - centerCorner.x) * ratio,
            centerCorner.y + (leftFloorCorner.y - centerCorner.y) * ratio
        )
        val endRight = Offset(
            rightFloorCorner.x + (bottomCorner.x - rightFloorCorner.x) * ratio,
            rightFloorCorner.y + (bottomCorner.y - rightFloorCorner.y) * ratio
        )
        drawLine(
            color = atmosphere.trimColor.copy(alpha = 0.18f),
            start = startLeft,
            end = endRight,
            strokeWidth = 2f
        )

        val startRight = Offset(
            centerCorner.x + (rightFloorCorner.x - centerCorner.x) * ratio,
            centerCorner.y + (rightFloorCorner.y - centerCorner.y) * ratio
        )
        val endLeft = Offset(
            leftFloorCorner.x + (bottomCorner.x - leftFloorCorner.x) * ratio,
            leftFloorCorner.y + (bottomCorner.y - leftFloorCorner.y) * ratio
        )
        drawLine(
            color = atmosphere.trimColor.copy(alpha = 0.14f),
            start = startRight,
            end = endLeft,
            strokeWidth = 1.8f
        )
    }

    // Cozy Sunlight Window / Ambient Glow cast onto room corner
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(atmosphere.ambientGlowColor, Color.Transparent),
            center = centerCorner,
            radius = w * 0.45f
        ),
        radius = w * 0.45f,
        center = centerCorner
    )

    // Baseboard Moulding & Thick 3D Diorama Platform Edge
    drawLine(color = atmosphere.trimColor.copy(alpha = 0.45f), start = apex, end = centerCorner, strokeWidth = 3.5f)
    drawLine(color = atmosphere.trimColor.copy(alpha = 0.65f), start = leftFloorCorner, end = centerCorner, strokeWidth = 6f)
    drawLine(color = atmosphere.trimColor.copy(alpha = 0.65f), start = rightFloorCorner, end = centerCorner, strokeWidth = 6f)
    drawLine(
        color = atmosphere.trimColor,
        start = leftFloorCorner,
        end = bottomCorner,
        strokeWidth = 10f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = atmosphere.trimColor,
        start = rightFloorCorner,
        end = bottomCorner,
        strokeWidth = 10f,
        cap = StrokeCap.Round
    )
}

/**
 * Draws the detailed 3D furniture variants selected across the 4 categories (REST, FRAME, FURNITURE, TOY).
 */
private fun DrawScope.drawDetailedRoomDecorVariants(selectedMap: Map<DecorCategory, String?>) {
    val w = size.width
    val h = size.height

    selectedMap.values.filterNotNull().forEach { variantId ->
        when (variantId) {
            // ================= DOG REST (Left Floor Zone) =================
            DecorVariant.DOG_REST_DONUT.id -> {
                // Contact shadow
                drawOval(color = Color(0x26000000), topLeft = Offset(w * 0.17f, h * 0.54f), size = Size(w * 0.25f, h * 0.125f))
                // Outer quilted yellow bolster ring
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFBE07A), Color(0xFFF2BF36), Color(0xFFD69F1A)),
                        center = Offset(w * 0.28f, h * 0.58f),
                        radius = w * 0.15f
                    ),
                    topLeft = Offset(w * 0.18f, h * 0.525f),
                    size = Size(w * 0.23f, h * 0.12f)
                )
                // Inner sunken plush cream cushion
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFDF8), Color(0xFFEBDDC8)),
                        center = Offset(w * 0.29f, h * 0.585f),
                        radius = w * 0.09f
                    ),
                    topLeft = Offset(w * 0.22f, h * 0.548f),
                    size = Size(w * 0.15f, h * 0.075f)
                )
                // Tufted stitch lines on bolster
                for (a in 0..5) {
                    val rad = Math.toRadians((a * 60).toDouble())
                    val sx = w * 0.295f + cos(rad).toFloat() * w * 0.07f
                    val sy = h * 0.585f + sin(rad).toFloat() * h * 0.035f
                    val ex = w * 0.295f + cos(rad).toFloat() * w * 0.105f
                    val ey = h * 0.585f + sin(rad).toFloat() * h * 0.052f
                    drawLine(color = Color(0x558F680A), start = Offset(sx, sy), end = Offset(ex, ey), strokeWidth = 2.2f)
                }
            }

            DecorVariant.DOG_REST_ROYAL.id -> {
                // Checkered Sofa Bed with bolsters and wooden legs
                drawRoundRect(
                    color = Color(0xFF7D583A),
                    topLeft = Offset(w * 0.18f, h * 0.52f),
                    size = Size(w * 0.23f, h * 0.12f),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                drawRoundRect(
                    color = Color(0xFFE8D3B9),
                    topLeft = Offset(w * 0.19f, h * 0.51f),
                    size = Size(w * 0.21f, h * 0.10f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                // Checkered cushion pattern + mini pillow
                drawLine(color = Color(0x448B6B4E), start = Offset(w * 0.25f, h * 0.51f), end = Offset(w * 0.25f, h * 0.61f), strokeWidth = 2f)
                drawLine(color = Color(0x448B6B4E), start = Offset(w * 0.33f, h * 0.51f), end = Offset(w * 0.33f, h * 0.61f), strokeWidth = 2f)
                drawRoundRect(
                    color = Color(0xFFF4C542),
                    topLeft = Offset(w * 0.205f, h * 0.525f),
                    size = Size(w * 0.06f, h * 0.045f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }

            DecorVariant.DOG_REST_HOUSE.id -> {
                // Cozy Wooden Doghouse with pitched roof and arched entrance
                drawRoundRect(
                    color = Color(0xFFF2E3CE),
                    topLeft = Offset(w * 0.19f, h * 0.48f),
                    size = Size(w * 0.20f, h * 0.15f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                val roof = Path().apply {
                    moveTo(w * 0.17f, h * 0.49f)
                    lineTo(w * 0.29f, h * 0.41f)
                    lineTo(w * 0.41f, h * 0.49f)
                    close()
                }
                drawPath(roof, color = Color(0xFFD97952))
                // Arched dark doorway
                drawRoundRect(
                    color = Color(0xFF593D2B),
                    topLeft = Offset(w * 0.255f, h * 0.53f),
                    size = Size(w * 0.07f, h * 0.10f),
                    cornerRadius = CornerRadius(20f, 20f)
                )
            }

            // ================= DOG FRAME (Left Wall Zone) =================
            DecorVariant.DOG_FRAME_BONE.id -> {
                drawDetailedWallFrame(
                    x = w * 0.22f, y = h * 0.21f, fw = w * 0.15f, fh = h * 0.16f,
                    frameColor = Color(0xFFC99768), canvasColor = Color(0xFFFFFDF8)
                ) { cx, cy, r ->
                    // Detailed 3D Bone graphic with bow
                    drawRoundRect(
                        color = Color(0xFFF3C33E),
                        topLeft = Offset(cx - r * 0.55f, cy - r * 0.18f),
                        size = Size(r * 1.1f, r * 0.36f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawCircle(color = Color(0xFFF3C33E), radius = r * 0.24f, center = Offset(cx - r * 0.55f, cy - r * 0.15f))
                    drawCircle(color = Color(0xFFF3C33E), radius = r * 0.24f, center = Offset(cx - r * 0.55f, cy + r * 0.15f))
                    drawCircle(color = Color(0xFFF3C33E), radius = r * 0.24f, center = Offset(cx + r * 0.55f, cy - r * 0.15f))
                    drawCircle(color = Color(0xFFF3C33E), radius = r * 0.24f, center = Offset(cx + r * 0.55f, cy + r * 0.15f))
                }
            }

            DecorVariant.DOG_FRAME_LANDSCAPE.id -> {
                drawDetailedWallFrame(
                    x = w * 0.22f, y = h * 0.21f, fw = w * 0.15f, fh = h * 0.16f,
                    frameColor = Color(0xFF9C7A54), canvasColor = Color(0xFFD8F0FA)
                ) { cx, cy, r ->
                    // Sun & rolling green hills painting
                    drawCircle(color = Color(0xFFFFB74D), radius = r * 0.28f, center = Offset(cx - r * 0.3f, cy - r * 0.25f))
                    drawOval(color = Color(0xFF81C784), topLeft = Offset(cx - r * 0.8f, cy), size = Size(r * 1.6f, r * 0.7f))
                }
            }

            DecorVariant.DOG_FRAME_PORTRAIT.id -> {
                drawDetailedWallFrame(
                    x = w * 0.22f, y = h * 0.21f, fw = w * 0.15f, fh = h * 0.16f,
                    frameColor = Color(0xFFD4AF37), canvasColor = Color(0xFF3E4A59)
                ) { cx, cy, r ->
                    // Puppy silhouette portrait with crown
                    drawCircle(color = Color(0xFFFFF8E8), radius = r * 0.42f, center = Offset(cx, cy + r * 0.08f))
                    drawCircle(color = Color(0xFFF3C33E), radius = r * 0.18f, center = Offset(cx - r * 0.38f, cy + r * 0.05f))
                    drawCircle(color = Color(0xFFF3C33E), radius = r * 0.18f, center = Offset(cx + r * 0.38f, cy + r * 0.05f))
                    drawCircle(color = Color(0xFF222222), radius = r * 0.07f, center = Offset(cx - r * 0.14f, cy))
                    drawCircle(color = Color(0xFF222222), radius = r * 0.07f, center = Offset(cx + r * 0.14f, cy))
                }
            }

            // ================= DOG FURNITURE (Right Floor Zone) =================
            DecorVariant.DOG_FURN_BOWL.id -> {
                // Raised wooden stand + 2 ceramic bowls with kibble granules & glossy water ripple
                drawRoundRect(
                    color = Color(0xFFC89D70),
                    topLeft = Offset(w * 0.60f, h * 0.51f),
                    size = Size(w * 0.20f, h * 0.09f),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                // Left Food Bowl
                drawCircle(color = Color(0xFFFFFDF8), radius = w * 0.042f, center = Offset(w * 0.655f, h * 0.555f))
                drawCircle(color = Color(0xFFB87642), radius = w * 0.033f, center = Offset(w * 0.655f, h * 0.555f))
                // Individual kibble dots
                drawCircle(color = Color(0xFF8C5225), radius = w * 0.008f, center = Offset(w * 0.648f, h * 0.55f))
                drawCircle(color = Color(0xFF8C5225), radius = w * 0.008f, center = Offset(w * 0.662f, h * 0.558f))
                // Right Water Bowl
                drawCircle(color = Color(0xFFFFFDF8), radius = w * 0.042f, center = Offset(w * 0.745f, h * 0.555f))
                drawCircle(color = Color(0xFF6EC6D9), radius = w * 0.033f, center = Offset(w * 0.745f, h * 0.555f))
                drawArc(
                    color = Color.White,
                    startAngle = 200f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(w * 0.725f, h * 0.542f),
                    size = Size(w * 0.04f, h * 0.025f),
                    style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                )
            }

            DecorVariant.DOG_FURN_FOUNTAIN.id -> {
                // Ceramic flower pet water fountain
                drawOval(color = Color(0xFFEAF4F8), topLeft = Offset(w * 0.61f, h * 0.50f), size = Size(w * 0.18f, h * 0.10f))
                drawOval(color = Color(0xFF88D4E8), topLeft = Offset(w * 0.63f, h * 0.515f), size = Size(w * 0.14f, h * 0.07f))
                drawCircle(color = Color(0xFFF4C542), radius = w * 0.022f, center = Offset(w * 0.70f, h * 0.545f))
            }

            DecorVariant.DOG_FURN_RUG.id -> {
                // Woven concentric pastel rug with fringe
                drawOval(color = Color(0xFFF5E6CC), topLeft = Offset(w * 0.56f, h * 0.51f), size = Size(w * 0.25f, h * 0.13f))
                drawOval(color = Color(0xFFE8C382), topLeft = Offset(w * 0.595f, h * 0.53f), size = Size(w * 0.18f, h * 0.09f))
                drawOval(color = Color(0xFFFFF8EB), topLeft = Offset(w * 0.63f, h * 0.55f), size = Size(w * 0.11f, h * 0.05f))
            }

            // ================= DOG TOY (Foreground Floor Zone) =================
            DecorVariant.DOG_TOY_BONE.id -> {
                // Detailed Tennis Ball with curved white seam + Knotted Chew Bone
                val ballC = Offset(w * 0.42f, h * 0.76f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFDCE775), Color(0xFFAFB42B)), center = ballC, radius = w * 0.045f),
                    radius = w * 0.036f,
                    center = ballC
                )
                drawArc(
                    color = Color.White,
                    startAngle = 30f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(ballC.x - w * 0.024f, ballC.y - w * 0.024f),
                    size = Size(w * 0.048f, w * 0.048f),
                    style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                )
                // Knotted Bone
                val bx = w * 0.52f
                val by = h * 0.745f
                drawRoundRect(
                    color = Color(0xFFF7E5BC),
                    topLeft = Offset(bx, by),
                    size = Size(w * 0.09f, h * 0.028f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawCircle(color = Color(0xFFEDD298), radius = w * 0.022f, center = Offset(bx, by + h * 0.014f))
                drawCircle(color = Color(0xFFEDD298), radius = w * 0.022f, center = Offset(bx + w * 0.09f, by + h * 0.014f))
            }

            DecorVariant.DOG_TOY_ROPE.id -> {
                // Twisted multicolor tug rope with frayed ends
                for (i in 0..4) {
                    drawCircle(
                        color = if (i % 2 == 0) Color(0xFFE57373) else Color(0xFFF4C542),
                        radius = w * 0.022f,
                        center = Offset(w * (0.43f + i * 0.028f), h * (0.75f + (i % 2) * 0.01f))
                    )
                }
            }

            DecorVariant.DOG_TOY_DUCK.id -> {
                // Cute squeaky yellow rubber duck toy
                drawOval(color = Color(0xFFFFD54F), topLeft = Offset(w * 0.45f, h * 0.74f), size = Size(w * 0.09f, h * 0.05f))
                drawCircle(color = Color(0xFFFFE082), radius = w * 0.028f, center = Offset(w * 0.465f, h * 0.73f))
                drawOval(color = Color(0xFFFF8A65), topLeft = Offset(w * 0.43f, h * 0.725f), size = Size(w * 0.025f, h * 0.014f))
                drawCircle(color = Color(0xFF222222), radius = w * 0.005f, center = Offset(w * 0.46f, h * 0.725f))
            }

            // ================= CAT REST (Right Floor Zone) =================
            DecorVariant.CAT_REST_PEACH.id -> {
                drawOval(color = Color(0x24000000), topLeft = Offset(w * 0.58f, h * 0.55f), size = Size(w * 0.23f, h * 0.115f))
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFCBB0), Color(0xFFF3A782), Color(0xFFD98762)),
                        center = Offset(w * 0.68f, h * 0.59f),
                        radius = w * 0.14f
                    ),
                    topLeft = Offset(w * 0.585f, h * 0.535f),
                    size = Size(w * 0.22f, h * 0.11f)
                )
                drawOval(
                    color = Color(0xFFFFEFE6),
                    topLeft = Offset(w * 0.625f, h * 0.558f),
                    size = Size(w * 0.14f, h * 0.065f)
                )
            }

            DecorVariant.CAT_REST_HAMMOCK.id -> {
                // Wooden frame hammock bed
                drawRoundRect(color = Color(0xFFB8885C), topLeft = Offset(w * 0.58f, h * 0.56f), size = Size(w * 0.22f, h * 0.07f), cornerRadius = CornerRadius(12f, 12f))
                drawOval(color = Color(0xFFFFF4E6), topLeft = Offset(w * 0.595f, h * 0.525f), size = Size(w * 0.19f, h * 0.09f))
            }

            DecorVariant.CAT_REST_BASKET.id -> {
                // Woven rattan cat basket dome
                drawOval(color = Color(0xFFD7B186), topLeft = Offset(w * 0.59f, h * 0.50f), size = Size(w * 0.20f, h * 0.14f))
                drawOval(color = Color(0xFF6B4C35), topLeft = Offset(w * 0.625f, h * 0.55f), size = Size(w * 0.11f, h * 0.07f))
            }

            // ================= CAT FRAME (Right Wall Zone) =================
            DecorVariant.CAT_FRAME_PAW.id -> {
                drawDetailedWallFrame(
                    x = w * 0.61f, y = h * 0.21f, fw = w * 0.15f, fh = h * 0.16f,
                    frameColor = Color(0xFFDAA986), canvasColor = Color(0xFFFFFAF6)
                ) { cx, cy, r ->
                    // Detailed Cat Paw Bean Print (Main pad + 4 toe beans!)
                    val padColor = Color(0xFFF39C86)
                    drawOval(color = padColor, topLeft = Offset(cx - r * 0.34f, cy - r * 0.04f), size = Size(r * 0.68f, r * 0.52f))
                    drawCircle(color = padColor, radius = r * 0.14f, center = Offset(cx - r * 0.42f, cy - r * 0.22f))
                    drawCircle(color = padColor, radius = r * 0.15f, center = Offset(cx - r * 0.15f, cy - r * 0.38f))
                    drawCircle(color = padColor, radius = r * 0.15f, center = Offset(cx + r * 0.15f, cy - r * 0.38f))
                    drawCircle(color = padColor, radius = r * 0.14f, center = Offset(cx + r * 0.42f, cy - r * 0.22f))
                }
            }

            DecorVariant.CAT_FRAME_NIGHT.id -> {
                drawDetailedWallFrame(
                    x = w * 0.61f, y = h * 0.21f, fw = w * 0.15f, fh = h * 0.16f,
                    frameColor = Color(0xFF8C7A6B), canvasColor = Color(0xFF283149)
                ) { cx, cy, r ->
                    drawCircle(color = Color(0xFFFFE082), radius = r * 0.38f, center = Offset(cx, cy))
                    drawCircle(color = Color(0xFF283149), radius = r * 0.30f, center = Offset(cx + r * 0.16f, cy - r * 0.10f))
                }
            }

            DecorVariant.CAT_FRAME_ART.id -> {
                drawDetailedWallFrame(
                    x = w * 0.61f, y = h * 0.21f, fw = w * 0.15f, fh = h * 0.16f,
                    frameColor = Color(0xFFD2A679), canvasColor = Color(0xFFFFF3E6)
                ) { cx, cy, r ->
                    drawCircle(color = Color(0xFF423830), radius = r * 0.36f, center = Offset(cx, cy + r * 0.08f))
                    val ears = Path().apply {
                        moveTo(cx - r * 0.34f, cy)
                        lineTo(cx - r * 0.38f, cy - r * 0.48f)
                        lineTo(cx - r * 0.05f, cy - r * 0.22f)
                        moveTo(cx + r * 0.34f, cy)
                        lineTo(cx + r * 0.38f, cy - r * 0.48f)
                        lineTo(cx + r * 0.05f, cy - r * 0.22f)
                    }
                    drawPath(ears, color = Color(0xFF423830))
                }
            }

            // ================= CAT FURNITURE (Left Floor Zone) =================
            DecorVariant.CAT_FURN_TOWER.id -> {
                // Multi-level 3-tier Wooden Cat Tower with sisal rope wraps, condo hole, and dangling pom-pom ball!
                drawRoundRect(
                    color = Color(0xFFE4CCB0),
                    topLeft = Offset(w * 0.18f, h * 0.52f),
                    size = Size(w * 0.21f, h * 0.075f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                // Sisal scratching post with rope texture lines
                val postX = w * 0.26f
                val postY = h * 0.29f
                val postW = w * 0.052f
                val postH = h * 0.25f
                drawRoundRect(
                    color = Color(0xFFCFA87E),
                    topLeft = Offset(postX, postY),
                    size = Size(postW, postH),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                for (r in 1..7) {
                    val ry = postY + (postH / 8f) * r
                    drawLine(color = Color(0x557A5632), start = Offset(postX, ry), end = Offset(postX + postW, ry + 4f), strokeWidth = 2.2f)
                }
                // Middle platform
                drawRoundRect(
                    color = Color(0xFFF0DEC6),
                    topLeft = Offset(w * 0.19f, h * 0.41f),
                    size = Size(w * 0.14f, h * 0.042f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                // Top plush perch bed
                drawRoundRect(
                    color = Color(0xFFF8ECE0),
                    topLeft = Offset(w * 0.205f, h * 0.265f),
                    size = Size(w * 0.165f, h * 0.052f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                // Dangling string & pink pom-pom ball
                drawLine(
                    color = Color(0xFF9C846C),
                    start = Offset(w * 0.35f, h * 0.315f),
                    end = Offset(w * 0.35f, h * 0.375f),
                    strokeWidth = 2.2f
                )
                drawCircle(color = Color(0xFFFF9EB1), radius = w * 0.022f, center = Offset(w * 0.35f, h * 0.382f))
            }

            DecorVariant.CAT_FURN_CACTUS.id -> {
                // Cute Green Cactus Scratching Post with pink flower on top
                drawOval(color = Color(0xFFD9B38C), topLeft = Offset(w * 0.19f, h * 0.53f), size = Size(w * 0.19f, h * 0.07f))
                drawRoundRect(
                    color = Color(0xFF66BB6A),
                    topLeft = Offset(w * 0.26f, h * 0.31f),
                    size = Size(w * 0.05f, h * 0.24f),
                    cornerRadius = CornerRadius(20f, 20f)
                )
                drawRoundRect(
                    color = Color(0xFF81C784),
                    topLeft = Offset(w * 0.21f, h * 0.38f),
                    size = Size(w * 0.05f, h * 0.08f),
                    cornerRadius = CornerRadius(16f, 16f)
                )
                drawCircle(color = Color(0xFFFF80AB), radius = w * 0.022f, center = Offset(w * 0.285f, h * 0.305f))
            }

            DecorVariant.CAT_FURN_BOWL.id -> {
                // Elevated ceramic cat bowls
                drawOval(color = Color(0xFFFFF8F0), topLeft = Offset(w * 0.21f, h * 0.52f), size = Size(w * 0.16f, h * 0.075f))
                drawCircle(color = Color(0xFFD99B66), radius = w * 0.032f, center = Offset(w * 0.26f, h * 0.55f))
                drawCircle(color = Color(0xFF80DEEA), radius = w * 0.032f, center = Offset(w * 0.325f, h * 0.55f))
            }

            // ================= CAT TOY (Foreground Floor Zone) =================
            DecorVariant.CAT_TOY_YARN.id -> {
                // Detailed Yarn Balls with wound thread lines & trailing yarn tail
                val c1 = Offset(w * 0.44f, h * 0.755f)
                val c2 = Offset(w * 0.515f, h * 0.775f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFC4D0), Color(0xFFF07892)), center = c1, radius = w * 0.045f),
                    radius = w * 0.038f,
                    center = c1
                )
                drawArc(
                    color = Color(0xFFC94A68),
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(c1.x - w * 0.025f, c1.y - w * 0.025f),
                    size = Size(w * 0.05f, w * 0.05f),
                    style = Stroke(width = 2.2f, cap = StrokeCap.Round)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFE599), Color(0xFFE6B84D)), center = c2, radius = w * 0.035f),
                    radius = w * 0.030f,
                    center = c2
                )
            }

            DecorVariant.CAT_TOY_FEATHER.id -> {
                // Teaser wand & plush gray mouse toy
                drawLine(color = Color(0xFFB8885C), start = Offset(w * 0.40f, h * 0.78f), end = Offset(w * 0.53f, h * 0.73f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawOval(color = Color(0xFF9EA7B0), topLeft = Offset(w * 0.48f, h * 0.75f), size = Size(w * 0.07f, h * 0.04f))
                drawCircle(color = Color(0xFFFF8A80), radius = w * 0.015f, center = Offset(w * 0.555f, h * 0.74f))
            }

            DecorVariant.CAT_TOY_TRACK.id -> {
                // Wooden circular ball track toy
                drawOval(color = Color(0xFFD7B186), topLeft = Offset(w * 0.42f, h * 0.72f), size = Size(w * 0.16f, h * 0.08f))
                drawOval(color = Color(0xFFB5895A), topLeft = Offset(w * 0.445f, h * 0.732f), size = Size(w * 0.11f, h * 0.055f))
                drawCircle(color = Color(0xFFFF80AB), radius = w * 0.016f, center = Offset(w * 0.45f, h * 0.76f))
                drawCircle(color = Color(0xFF4DD0E1), radius = w * 0.016f, center = Offset(w * 0.54f, h * 0.76f))
            }

            // ================= GECKO REST (Left Floor Zone) =================
            DecorVariant.GECKO_REST_STONE.id -> {
                // Layered Basking Rock with mineral highlights & warm thermal aura
                drawOval(color = Color(0x28000000), topLeft = Offset(w * 0.18f, h * 0.555f), size = Size(w * 0.24f, h * 0.11f))
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFEAD4B8), Color(0xFFCDA882), Color(0xFFA6825E)),
                        center = Offset(w * 0.28f, h * 0.58f),
                        radius = w * 0.15f
                    ),
                    topLeft = Offset(w * 0.19f, h * 0.54f),
                    size = Size(w * 0.23f, h * 0.105f)
                )
                drawOval(
                    color = Color(0xFFF3E2CC),
                    topLeft = Offset(w * 0.22f, h * 0.552f),
                    size = Size(w * 0.16f, h * 0.065f)
                )
            }

            DecorVariant.GECKO_REST_SLATE.id -> {
                // Multi-tiered natural slate rock steps
                drawRoundRect(color = Color(0xFF8D847B), topLeft = Offset(w * 0.18f, h * 0.56f), size = Size(w * 0.23f, h * 0.07f), cornerRadius = CornerRadius(12f, 12f))
                drawRoundRect(color = Color(0xFFA69C92), topLeft = Offset(w * 0.20f, h * 0.535f), size = Size(w * 0.18f, h * 0.055f), cornerRadius = CornerRadius(12f, 12f))
                drawRoundRect(color = Color(0xFFC2B7AC), topLeft = Offset(w * 0.22f, h * 0.515f), size = Size(w * 0.13f, h * 0.045f), cornerRadius = CornerRadius(10f, 10f))
            }

            DecorVariant.GECKO_REST_MOSS.id -> {
                // Lush green moss pillow stone
                drawOval(color = Color(0xFF9E9284), topLeft = Offset(w * 0.19f, h * 0.545f), size = Size(w * 0.22f, h * 0.10f))
                drawOval(color = Color(0xFF7CB342), topLeft = Offset(w * 0.21f, h * 0.54f), size = Size(w * 0.18f, h * 0.075f))
                drawCircle(color = Color(0xFF9CCC65), radius = w * 0.035f, center = Offset(w * 0.27f, h * 0.565f))
            }

            // ================= GECKO FRAME (Right Wall Zone) =================
            DecorVariant.GECKO_FRAME_LEAF.id -> {
                drawDetailedWallFrame(
                    x = w * 0.61f, y = h * 0.21f, fw = w * 0.15f, fh = h * 0.16f,
                    frameColor = Color(0xFFC2956B), canvasColor = Color(0xFFFAF6EE)
                ) { cx, cy, r ->
                    // Botanical Monstera Leaf illustration with ribs
                    drawOval(color = Color(0xFF559E68), topLeft = Offset(cx - r * 0.45f, cy - r * 0.45f), size = Size(r * 0.90f, r * 0.90f))
                    drawLine(color = Color(0xFFFAF6EE), start = Offset(cx, cy - r * 0.45f), end = Offset(cx, cy + r * 0.48f), strokeWidth = 2.4f)
                    drawLine(color = Color(0xFFFAF6EE), start = Offset(cx - r * 0.45f, cy - r * 0.15f), end = Offset(cx - r * 0.12f, cy - r * 0.05f), strokeWidth = 2.2f)
                    drawLine(color = Color(0xFFFAF6EE), start = Offset(cx + r * 0.45f, cy - r * 0.15f), end = Offset(cx + r * 0.12f, cy - r * 0.05f), strokeWidth = 2.2f)
                }
            }

            DecorVariant.GECKO_FRAME_DESERT.id -> {
                drawDetailedWallFrame(
                    x = w * 0.61f, y = h * 0.21f, fw = w * 0.15f, fh = h * 0.16f,
                    frameColor = Color(0xFFB37A4C), canvasColor = Color(0xFFFFE0B2)
                ) { cx, cy, r ->
                    drawCircle(color = Color(0xFFE65100), radius = r * 0.30f, center = Offset(cx, cy - r * 0.15f))
                    drawOval(color = Color(0xFFD89756), topLeft = Offset(cx - r * 0.8f, cy + r * 0.05f), size = Size(r * 1.6f, r * 0.65f))
                }
            }

            DecorVariant.GECKO_FRAME_GECKO.id -> {
                drawDetailedWallFrame(
                    x = w * 0.61f, y = h * 0.21f, fw = w * 0.15f, fh = h * 0.16f,
                    frameColor = Color(0xFF7D6B58), canvasColor = Color(0xFFE8F5E9)
                ) { cx, cy, r ->
                    drawCircle(color = Color(0xFFF6D973), radius = r * 0.38f, center = Offset(cx, cy))
                    drawCircle(color = Color(0xFF222222), radius = r * 0.08f, center = Offset(cx - r * 0.16f, cy - r * 0.05f))
                    drawCircle(color = Color(0xFF222222), radius = r * 0.08f, center = Offset(cx + r * 0.16f, cy - r * 0.05f))
                }
            }

            // ================= GECKO FURNITURE (Right/Center Zone) =================
            DecorVariant.GECKO_FURN_BRANCH.id -> {
                // Sculpted Climbing Driftwood Branch with secondary forks & tiny green leaf sprouts
                val mainBranch = Path().apply {
                    moveTo(w * 0.32f, h * 0.56f)
                    cubicTo(w * 0.45f, h * 0.42f, w * 0.58f, h * 0.45f, w * 0.72f, h * 0.52f)
                }
                drawPath(mainBranch, color = Color(0xFF8F613C), style = Stroke(width = 24f, cap = StrokeCap.Round))
                drawPath(mainBranch, color = Color(0xFFB5835A), style = Stroke(width = 16f, cap = StrokeCap.Round))
                // Forked sub-branch
                drawLine(
                    color = Color(0xFFA8764E),
                    start = Offset(w * 0.52f, h * 0.46f),
                    end = Offset(w * 0.58f, h * 0.39f),
                    strokeWidth = 11f,
                    cap = StrokeCap.Round
                )
                // Sprouting leaves on driftwood
                drawOval(color = Color(0xFF7CB342), topLeft = Offset(w * 0.565f, h * 0.365f), size = Size(w * 0.045f, h * 0.025f))
                drawOval(color = Color(0xFF8BC34A), topLeft = Offset(w * 0.44f, h * 0.43f), size = Size(w * 0.04f, h * 0.022f))
            }

            DecorVariant.GECKO_FURN_CAVE.id -> {
                // Terracotta Hideout Cave with sculpted arch rim
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFE89F74), Color(0xFFCC784E), Color(0xFFA65935)),
                        center = Offset(w * 0.68f, h * 0.54f),
                        radius = w * 0.14f
                    ),
                    topLeft = Offset(w * 0.57f, h * 0.49f),
                    size = Size(w * 0.23f, h * 0.14f)
                )
                drawOval(color = Color(0xFF4F2D1D), topLeft = Offset(w * 0.615f, h * 0.545f), size = Size(w * 0.12f, h * 0.075f))
            }

            DecorVariant.GECKO_FURN_COCONUT.id -> {
                // Natural Dark Coconut Shell Hut
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF8D6E63), Color(0xFF5D4037), Color(0xFF3E2723)),
                        center = Offset(w * 0.68f, h * 0.54f),
                        radius = w * 0.13f
                    ),
                    topLeft = Offset(w * 0.59f, h * 0.49f),
                    size = Size(w * 0.19f, h * 0.135f)
                )
                drawOval(color = Color(0xFF271714), topLeft = Offset(w * 0.635f, h * 0.548f), size = Size(w * 0.095f, h * 0.068f))
            }

            // ================= GECKO TOY / PLANTS (Foreground Floor Zone) =================
            DecorVariant.GECKO_TOY_SUCCULENT.id -> {
                // Terracotta pot + multi-layered rosette succulent petals + smooth river pebbles
                val px = w * 0.48f
                val py = h * 0.76f
                // Pot rim
                drawOval(color = Color(0xFFD2825B), topLeft = Offset(px - w * 0.055f, py - h * 0.032f), size = Size(w * 0.11f, h * 0.064f))
                // Layered succulent leaves
                for (a in 0..7) {
                    val rad = Math.toRadians((a * 45).toDouble())
                    val lx = px + cos(rad).toFloat() * w * 0.025f
                    val ly = py + sin(rad).toFloat() * h * 0.015f
                    drawCircle(color = Color(0xFF7CB382), radius = w * 0.020f, center = Offset(lx, ly))
                }
                drawCircle(color = Color(0xFFA5D6A7), radius = w * 0.018f, center = Offset(px, py))
                // River pebbles beside pot
                drawOval(color = Color(0xFFC8BCA8), topLeft = Offset(px + w * 0.06f, py + h * 0.005f), size = Size(w * 0.045f, h * 0.025f))
            }

            DecorVariant.GECKO_TOY_FERN.id -> {
                // Tropical fern fronds & hollow bark log
                drawRoundRect(color = Color(0xFF8D6E63), topLeft = Offset(w * 0.43f, h * 0.74f), size = Size(w * 0.12f, h * 0.045f), cornerRadius = CornerRadius(12f, 12f))
                drawOval(color = Color(0xFF66BB6A), topLeft = Offset(w * 0.40f, h * 0.72f), size = Size(w * 0.07f, h * 0.035f))
                drawOval(color = Color(0xFF81C784), topLeft = Offset(w * 0.52f, h * 0.72f), size = Size(w * 0.07f, h * 0.035f))
            }

            DecorVariant.GECKO_TOY_DISH.id -> {
                // Leaf-shaped shallow reptile water dish
                drawOval(color = Color(0xFF81C784), topLeft = Offset(w * 0.43f, h * 0.73f), size = Size(w * 0.14f, h * 0.07f))
                drawOval(color = Color(0xFF80DEEA), topLeft = Offset(w * 0.45f, h * 0.742f), size = Size(w * 0.10f, h * 0.046f))
            }
        }
    }
}

private fun DrawScope.drawDetailedWallFrame(
    x: Float,
    y: Float,
    fw: Float,
    fh: Float,
    frameColor: Color,
    canvasColor: Color,
    artContent: DrawScope.(cx: Float, cy: Float, r: Float) -> Unit
) {
    // Drop shadow on wall
    drawRoundRect(
        color = Color(0x22000000),
        topLeft = Offset(x + 4f, y + 6f),
        size = Size(fw, fh),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Outer wooden moulding
    drawRoundRect(
        color = frameColor,
        topLeft = Offset(x, y),
        size = Size(fw, fh),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Inner mat board
    drawRoundRect(
        color = canvasColor,
        topLeft = Offset(x + fw * 0.11f, y + fh * 0.11f),
        size = Size(fw * 0.78f, fh * 0.78f),
        cornerRadius = CornerRadius(7f, 7f)
    )
    artContent(x + fw * 0.5f, y + fh * 0.5f, minOf(fw, fh) * 0.34f)
}
