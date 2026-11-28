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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.claypet.app.model.*
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Isometric 3D Mini Room View with:
 * - Object-Aware Pet Interactions:
 *   * Goes to Cushion / Cave (`REST`) and lies down to nap (`zzz`, pose 4)
 *   * Goes to Food Bowl (`DOG_FURN_BOWL`, `CAT_FURN_BOWL`) and dips head to eat (`냠냠`, pose 5)
 *   * Goes to Water Fountain / Water Dish (`DOG_FURN_FOUNTAIN`, `GECKO_TOY_DISH`, `DOG_FURN_BOWL`) and laps water (`꿀꺽`, pose 6)
 * - Interactive Draggable Toys:
 *   * Users can touch and drag toys like the Dog Squeaky Duck (`삑삑이 오리 인형`) or Cat Feather Wand (`깃털 낚싯대`),
 *     and the pet immediately chases and plays with the toy!
 * - Gecko Heading Rotation:
 *   * When Gecko moves downward (`velY > 0`), its head smoothly rotates downward (`180°` / along velocity vector)!
 * - Isometric Wall-Aligned Window & Frames:
 *   * Skewed in true isometric perspective along the left and right walls, with real Time-of-Day scenery outside the window!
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
    var geckoHeadingDeg by remember { mutableFloatStateOf(0f) }
    var isWalking by remember { mutableStateOf(true) }
    var idleVariant by remember { mutableIntStateOf(0) }
    var isTappedReaction by remember { mutableStateOf(false) }
    var isScruffDragged by remember { mutableStateOf(false) }

    // Interactive Toy state (normalized room coordinates -0.45..0.45)
    var toyNormX by remember(customization.species) { mutableFloatStateOf(0.0f) }
    var toyNormY by remember(customization.species) { mutableFloatStateOf(0.42f) }
    var isUserPlayingWithToy by remember { mutableStateOf(false) }
    var toySqueakBounce by remember { mutableStateOf(false) }

    LaunchedEffect(toySqueakBounce) {
        if (toySqueakBounce) {
            delay(800L)
            toySqueakBounce = false
        }
    }

    // Autonomous Object-Aware & Toy-Chasing Behavioral AI
    LaunchedEffect(
        customization.species,
        customization.personality,
        customization.selectedDecorByCategory,
        isScruffDragged,
        isUserPlayingWithToy
    ) {
        var waypointX = Random.nextDouble(-0.36, 0.36).toFloat()
        var waypointY = Random.nextDouble(-0.10, 0.40).toFloat()
        var targetActionAtWaypoint = 0 // 0: normal wander, 4: sleep on rest, 5: eat bowl, 6: drink water
        var chainedWaypointsLeft = Random.nextInt(1, 4)
        var currentSpeedFactor = 1.0f
        var targetSpeedFactor = 1.1f
        var wanderNoiseAngle = 0f

        fun pickNextDestination() {
            val restId = customization.selectedDecorByCategory[DecorCategory.REST]
            val furnId = customization.selectedDecorByCategory[DecorCategory.FURNITURE]
            val toyId = customization.selectedDecorByCategory[DecorCategory.TOY]
            val roll = Random.nextInt(100)

            when {
                // 28% chance: Go to Cushion / Bed / Cave and lie down!
                roll < 28 && restId != null -> {
                    if (customization.species == PetSpecies.CAT) {
                        waypointX = 0.36f
                        waypointY = 0.08f
                    } else {
                        waypointX = -0.36f
                        waypointY = 0.08f
                    }
                    targetActionAtWaypoint = 4 // Lie down / sleep on cushion
                    chainedWaypointsLeft = 0
                }
                // 25% chance: Go to Food Bowl / Water Fountain / Water Dish to eat or drink!
                roll < 53 && (furnId == DecorVariant.DOG_FURN_BOWL.id ||
                        furnId == DecorVariant.DOG_FURN_FOUNTAIN.id ||
                        furnId == DecorVariant.CAT_FURN_BOWL.id ||
                        toyId == DecorVariant.GECKO_TOY_DISH.id) -> {
                    when {
                        furnId == DecorVariant.DOG_FURN_FOUNTAIN.id -> {
                            waypointX = 0.28f
                            waypointY = 0.02f
                            targetActionAtWaypoint = 6 // Drink water from fountain
                        }
                        furnId == DecorVariant.DOG_FURN_BOWL.id -> {
                            waypointX = 0.26f
                            waypointY = 0.02f
                            targetActionAtWaypoint = if (Random.nextBoolean()) 5 else 6 // Eat or drink from 2-bowl feeder
                        }
                        furnId == DecorVariant.CAT_FURN_BOWL.id -> {
                            waypointX = -0.26f
                            waypointY = 0.02f
                            targetActionAtWaypoint = if (Random.nextBoolean()) 5 else 6
                        }
                        else -> {
                            waypointX = -0.05f
                            waypointY = 0.36f
                            targetActionAtWaypoint = 6 // Gecko drinks from leaf water dish
                        }
                    }
                    chainedWaypointsLeft = 0
                }
                // Otherwise: Natural curved roaming
                else -> {
                    waypointX = Random.nextDouble(-0.40, 0.40).toFloat()
                    waypointY = Random.nextDouble(-0.12, 0.42).toFloat()
                    targetActionAtWaypoint = 0
                }
            }
        }

        while (true) {
            if (!isScruffDragged) {
                // If user is touching/dragging the interactive toy, pet immediately chases the toy!
                val activeTargetX = if (isUserPlayingWithToy) toyNormX else waypointX
                val activeTargetY = if (isUserPlayingWithToy) (toyNormY - 0.06f) else waypointY

                val dx = activeTargetX - petNormX
                val dy = activeTargetY - petNormY
                val dist = hypot(dx, dy)

                currentSpeedFactor += (targetSpeedFactor - currentSpeedFactor) * 0.05f
                if (Random.nextFloat() < 0.03f) {
                    targetSpeedFactor = Random.nextDouble(0.70, 1.35).toFloat()
                }

                if (isUserPlayingWithToy) {
                    if (dist > 0.045f) {
                        isWalking = true
                        val chaseAngle = atan2(dy, dx)
                        val chaseStep = 0.015f * customization.personality.speedMultiplier
                        velX = cos(chaseAngle) * chaseStep
                        velY = sin(chaseAngle) * chaseStep
                        petNormX = (petNormX + velX).coerceIn(-0.45f, 0.45f)
                        petNormY = (petNormY + velY).coerceIn(-0.16f, 0.46f)
                        facingDir = if (velX >= 0f) 1f else -1f
                        geckoHeadingDeg = Math.toDegrees(atan2(velX.toDouble(), (-velY).toDouble())).toFloat()
                    } else {
                        isWalking = false
                        idleVariant = 2 // Excited bark / meow / tongue lick at the toy!
                        isTappedReaction = true
                    }
                } else if (dist < 0.055f) {
                    if (chainedWaypointsLeft > 0 && targetActionAtWaypoint == 0) {
                        chainedWaypointsLeft--
                        pickNextDestination()
                    } else {
                        isWalking = false
                        when (targetActionAtWaypoint) {
                            4 -> {
                                // Lying down on Cushion / Cave
                                idleVariant = 4
                                delay(Random.nextLong(2400L, 4200L))
                            }
                            5 -> {
                                // Eating from Food Bowl
                                facingDir = if (waypointX >= 0f) 1f else -1f
                                idleVariant = 5
                                delay(Random.nextLong(2000L, 3400L))
                            }
                            6 -> {
                                // Drinking from Water Fountain / Bowl / Dish
                                facingDir = if (waypointX >= 0f) 1f else -1f
                                idleVariant = 6
                                delay(Random.nextLong(2000L, 3400L))
                            }
                            else -> {
                                idleVariant = when (Random.nextInt(10)) {
                                    in 0..3 -> 0 // Sit front
                                    in 4..6 -> 1 // Groom paw / Look back
                                    in 7..8 -> 3 // Sniff up
                                    else -> 2    // Bark / Meow / Lick
                                }
                                delay(Random.nextLong(500L, 2300L))
                            }
                        }
                        chainedWaypointsLeft = Random.nextInt(1, 4)
                        pickNextDestination()
                        isWalking = true
                    }
                } else {
                    isWalking = true
                    wanderNoiseAngle += Random.nextDouble(-0.12, 0.12).toFloat()
                    val desiredAngle = atan2(dy, dx) + sin(wanderNoiseAngle) * 0.20f
                    val maxStep = 0.0095f * customization.personality.speedMultiplier * currentSpeedFactor
                    val desiredVx = cos(desiredAngle) * maxStep
                    val desiredVy = sin(desiredAngle) * maxStep

                    velX = velX * 0.85f + desiredVx * 0.15f
                    velY = velY * 0.85f + desiredVy * 0.15f

                    petNormX = (petNormX + velX).coerceIn(-0.45f, 0.45f)
                    petNormY = (petNormY + velY).coerceIn(-0.16f, 0.46f)

                    if (kotlin.math.abs(velX) > 0.001f) {
                        facingDir = if (velX >= 0f) 1f else -1f
                    }
                    // Smoothly orient Gecko head toward movement direction (downward when moving down!)
                    if (hypot(velX, velY) > 0.001f) {
                        val targetHeading = if (velY > 0.0015f) 180f else if (velY < -0.0015f) 0f else geckoHeadingDeg
                        geckoHeadingDeg = targetHeading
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

        val currentHour = remember {
            Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        }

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
            val toyScreenPos = Offset(
                x = widthPx * (0.5f + toyNormX * 0.42f),
                y = heightPx * (0.56f + toyNormY * 0.34f)
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                drawIsometricRoomArchitecture(customization.roomAtmosphere, currentHour)
                drawIllustratedRoomObjects(
                    selectedMap = customization.selectedDecorByCategory,
                    interactiveToyCenter = toyScreenPos,
                    isToyActive = isUserPlayingWithToy || toySqueakBounce
                )
            }

            // Interactive Touch/Drag overlay for Toys (Squeaky Duck, Feather Wand, Yarn, Bone, etc.)
            val activeToyId = customization.selectedDecorByCategory[DecorCategory.TOY]
            if (activeToyId != null) {
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (toyScreenPos.x - 42.dp.toPx()).roundToInt(),
                                y = (toyScreenPos.y - 42.dp.toPx()).roundToInt()
                            )
                        }
                        .size(84.dp)
                        .pointerInput(activeToyId) {
                            detectTapGestures(
                                onTap = {
                                    toySqueakBounce = true
                                    isUserPlayingWithToy = true
                                }
                            )
                        }
                        .pointerInput(activeToyId) {
                            detectDragGestures(
                                onDragStart = {
                                    isUserPlayingWithToy = true
                                    toySqueakBounce = true
                                },
                                onDragEnd = {
                                    isUserPlayingWithToy = false
                                },
                                onDragCancel = {
                                    isUserPlayingWithToy = false
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    toyNormX = (toyNormX + dragAmount.x / (widthPx * 0.42f)).coerceIn(-0.44f, 0.44f)
                                    toyNormY = (toyNormY + dragAmount.y / (heightPx * 0.34f)).coerceIn(-0.12f, 0.46f)
                                }
                            )
                        }
                )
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
                            onTap = {
                                isTappedReaction = true
                                isUserPlayingWithToy = false
                            }
                        )
                    }
                    .pointerInput(customization.species) {
                        detectDragGestures(
                            onDragStart = {
                                isScruffDragged = true
                                isWalking = false
                                isUserPlayingWithToy = false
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
                    idleActionVariant = idleVariant,
                    geckoHeadingDeg = geckoHeadingDeg
                )
            }
        }
    }
}

/**
 * Helper to project a normalized point `(u, v)` onto the Left Isometric Wall plane:
 * `u` in `0f..1f` goes from `leftCorner` (`0.05w`) to `centerCorner` (`0.50w`).
 * `v` in `0f..1f` goes from the top edge of the wall down to the floor baseboard.
 * This guarantees that wall frames and windows lie strictly flush and slanted (`비스듬히`) along the isometric wall!
 */
private fun leftWallPoint(w: Float, h: Float, u: Float, v: Float): Offset {
    val topStart = Offset(w * 0.05f, h * 0.33f)
    val topEnd = Offset(w * 0.50f, h * 0.07f)
    val botStart = Offset(w * 0.05f, h * 0.67f)
    val botEnd = Offset(w * 0.50f, h * 0.48f)

    val topX = topStart.x + (topEnd.x - topStart.x) * u
    val topY = topStart.y + (topEnd.y - topStart.y) * u
    val botX = botStart.x + (botEnd.x - botStart.x) * u
    val botY = botStart.y + (botEnd.y - botStart.y) * u

    return Offset(
        x = topX + (botX - topX) * v,
        y = topY + (botY - topY) * v
    )
}

/**
 * Helper to project a normalized point `(u, v)` onto the Right Isometric Wall plane:
 * `u` in `0f..1f` goes from `centerCorner` (`0.50w`) to `rightCorner` (`0.95w`).
 * `v` in `0f..1f` goes from the top edge of the wall down to the floor baseboard.
 */
private fun rightWallPoint(w: Float, h: Float, u: Float, v: Float): Offset {
    val topStart = Offset(w * 0.50f, h * 0.07f)
    val topEnd = Offset(w * 0.95f, h * 0.33f)
    val botStart = Offset(w * 0.50f, h * 0.48f)
    val botEnd = Offset(w * 0.95f, h * 0.67f)

    val topX = topStart.x + (topEnd.x - topStart.x) * u
    val topY = topStart.y + (topEnd.y - topStart.y) * u
    val botX = botStart.x + (botEnd.x - botStart.x) * u
    val botY = botStart.y + (botEnd.y - botStart.y) * u

    return Offset(
        x = topX + (botX - topX) * v,
        y = topY + (botY - topY) * v
    )
}

private fun DrawScope.drawIsometricRoomArchitecture(atmosphere: RoomAtmosphere, currentHour: Int) {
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

    // ISOMETRIC SKEWED WINDOW ON RIGHT WALL with Dynamic Time-of-Day Scenery!
    // Skewed strictly parallel to the right wall (`u` from 0.36 to 0.74, `v` from 0.20 to 0.66)
    val winTL = rightWallPoint(w, h, 0.38f, 0.20f)
    val winTR = rightWallPoint(w, h, 0.74f, 0.20f)
    val winBR = rightWallPoint(w, h, 0.74f, 0.66f)
    val winBL = rightWallPoint(w, h, 0.38f, 0.66f)

    val windowPath = Path().apply {
        moveTo(winTL.x, winTL.y)
        lineTo(winTR.x, winTR.y)
        lineTo(winBR.x, winBR.y)
        lineTo(winBL.x, winBL.y)
        close()
    }

    // Time-of-day sky palette (Morning 6..10, Day 11..16, Sunset 17..19, Night 20..5)
    val isNightMode = atmosphere == RoomAtmosphere.MIDNIGHT_MOON || currentHour >= 20 || currentHour < 6
    val isSunsetMode = !isNightMode && (atmosphere == RoomAtmosphere.SUNSET_TERRACOTTA || currentHour in 17..19)
    val isMorningMode = !isNightMode && !isSunsetMode && currentHour in 6..10

    val skyColors = when {
        isNightMode -> listOf(Color(0xFF1B243B), Color(0xFF334166))
        isSunsetMode -> listOf(Color(0xFFFF8E6E), Color(0xFFFFD180))
        isMorningMode -> listOf(Color(0xFF9EE4FF), Color(0xFFFFF3D6))
        else -> listOf(Color(0xFF8CD6FF), Color(0xFFDDF4FF))
    }

    drawPath(
        path = windowPath,
        brush = Brush.verticalGradient(
            colors = skyColors,
            startY = winTL.y,
            endY = winBR.y
        )
    )

    // Clip scenery inside the angled window parallelogram
    clipPath(windowPath) {
        val winCenter = Offset((winTL.x + winBR.x) / 2f, (winTL.y + winBR.y) / 2f)
        when {
            isNightMode -> {
                // Crescent Moon & Twinkling Stars outside window
                drawCircle(color = Color(0xFFFFF59D), radius = 13f, center = Offset(winCenter.x - 8f, winCenter.y - 12f))
                drawCircle(color = Color(0xFF1B243B), radius = 10f, center = Offset(winCenter.x - 3f, winCenter.y - 15f))
                drawCircle(color = Color.White, radius = 2.5f, center = Offset(winCenter.x + 16f, winCenter.y - 8f))
                drawCircle(color = Color.White, radius = 2.0f, center = Offset(winCenter.x + 10f, winCenter.y + 12f))
                drawCircle(color = Color.White, radius = 2.2f, center = Offset(winCenter.x - 18f, winCenter.y + 8f))
            }
            isSunsetMode -> {
                // Glowing Sunset Sun sinking toward skewed horizon + warm clouds
                drawCircle(color = Color(0xFFFF5252), radius = 15f, center = Offset(winCenter.x, winCenter.y + 6f))
                drawOval(color = Color(0x99FFCCBC), topLeft = Offset(winCenter.x - 24f, winCenter.y - 14f), size = Size(32f, 11f))
            }
            else -> {
                // Bright Sun & Fluffy White Cloud + Distant Green Hill slanted with the wall
                drawCircle(color = Color(0xFFFFCA28), radius = 12f, center = Offset(winCenter.x - 12f, winCenter.y - 14f))
                drawOval(color = Color.White, topLeft = Offset(winCenter.x + 2f, winCenter.y - 10f), size = Size(28f, 13f))
                val hillPath = Path().apply {
                    moveTo(winBL.x - 10f, winBL.y + 10f)
                    quadraticBezierTo(winCenter.x, winCenter.y + 8f, winBR.x + 10f, winBR.y + 10f)
                    close()
                }
                drawPath(hillPath, color = Color(0xFF81C784))
            }
        }
    }

    // Isometric Window Mullions (Crossbars aligned strictly with the wall tilt!)
    val winMidTop = rightWallPoint(w, h, 0.56f, 0.20f)
    val winMidBot = rightWallPoint(w, h, 0.56f, 0.66f)
    val winMidLeft = rightWallPoint(w, h, 0.38f, 0.43f)
    val winMidRight = rightWallPoint(w, h, 0.74f, 0.43f)
    drawLine(color = outlineBrown, start = winMidTop, end = winMidBot, strokeWidth = 2.8f)
    drawLine(color = outlineBrown, start = winMidLeft, end = winMidRight, strokeWidth = 2.8f)
    drawPath(windowPath, color = outlineBrown, style = archStroke)

    // Isometric Window Sill ledge at bottom of window
    val sillBL = rightWallPoint(w, h, 0.36f, 0.68f)
    val sillBR = rightWallPoint(w, h, 0.76f, 0.68f)
    drawLine(color = outlineBrown, start = sillBL, end = sillBR, strokeWidth = 6f, cap = StrokeCap.Round)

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

    // Wooden Baseboard Moulding Strips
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

    drawPath(leftWall, color = outlineBrown, style = archStroke)
    drawPath(rightWall, color = outlineBrown, style = archStroke)
    drawPath(floorPath, color = outlineBrown, style = archStroke)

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
 * Draws all Room Objects, including:
 * - Left-Wall Skewed Isometric Picture Frames with delicate, accurate illustrations
 * - Swapped Gecko REST (Cave, Coconut) and FURNITURE (Stone, Slate, Moss, Branch)
 * - Draggable Interactive Toys at `interactiveToyCenter`
 */
private fun DrawScope.drawIllustratedRoomObjects(
    selectedMap: Map<DecorCategory, String?>,
    interactiveToyCenter: Offset,
    isToyActive: Boolean
) {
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
                drawOval(color = Color(0x28000000), topLeft = Offset(cx - w * 0.135f, cy - h * 0.045f), size = Size(w * 0.27f, h * 0.125f))
                drawOval(color = Color(0xFFF3C33E), topLeft = Offset(cx - w * 0.125f, cy - h * 0.055f), size = Size(w * 0.25f, h * 0.115f))
                drawOval(color = ink, topLeft = Offset(cx - w * 0.125f, cy - h * 0.055f), size = Size(w * 0.25f, h * 0.115f), style = boldStroke)
                drawOval(color = Color(0xFFFFF8E7), topLeft = Offset(cx - w * 0.085f, cy - h * 0.038f), size = Size(w * 0.17f, h * 0.072f))
                drawOval(color = ink, topLeft = Offset(cx - w * 0.085f, cy - h * 0.038f), size = Size(w * 0.17f, h * 0.072f), style = detailStroke)
                drawCircle(color = Color(0xFFD69F1A), radius = 5f, center = Offset(cx, cy - h * 0.002f))
                drawLine(color = ink, start = Offset(cx - 12f, cy - 6f), end = Offset(cx + 12f, cy + 4f), strokeWidth = 2.0f)
                drawLine(color = ink, start = Offset(cx + 12f, cy - 6f), end = Offset(cx - 12f, cy + 4f), strokeWidth = 2.0f)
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
                drawRoundRect(color = Color(0xFF6E472B), topLeft = Offset(sx + 8f, sy + sh - 8f), size = Size(12f, 16f), cornerRadius = CornerRadius(4f, 4f))
                drawRoundRect(color = Color(0xFF6E472B), topLeft = Offset(sx + sw - 20f, sy + sh - 8f), size = Size(12f, 16f), cornerRadius = CornerRadius(4f, 4f))
                drawRoundRect(color = Color(0xFFD99B66), topLeft = Offset(sx + 6f, sy - 16f), size = Size(sw - 12f, 34f), cornerRadius = CornerRadius(14f, 14f))
                drawRoundRect(color = ink, topLeft = Offset(sx + 6f, sy - 16f), size = Size(sw - 12f, 34f), cornerRadius = CornerRadius(14f, 14f), style = boldStroke)
                drawRoundRect(color = Color(0xFFF5E6D0), topLeft = Offset(sx, sy + 8f), size = Size(sw, sh - 10f), cornerRadius = CornerRadius(16f, 16f))
                drawRoundRect(color = ink, topLeft = Offset(sx, sy + 8f), size = Size(sw, sh - 10f), cornerRadius = CornerRadius(16f, 16f), style = boldStroke)
                drawRoundRect(color = Color(0xFFC5834E), topLeft = Offset(sx - 6f, sy + 2f), size = Size(20f, sh - 6f), cornerRadius = CornerRadius(10f, 10f))
                drawRoundRect(color = ink, topLeft = Offset(sx - 6f, sy + 2f), size = Size(20f, sh - 6f), cornerRadius = CornerRadius(10f, 10f), style = detailStroke)
                drawRoundRect(color = Color(0xFFC5834E), topLeft = Offset(sx + sw - 14f, sy + 2f), size = Size(20f, sh - 6f), cornerRadius = CornerRadius(10f, 10f))
                drawRoundRect(color = ink, topLeft = Offset(sx + sw - 14f, sy + 2f), size = Size(20f, sh - 6f), cornerRadius = CornerRadius(10f, 10f), style = detailStroke)
                drawLine(color = Color(0x667D583A), start = Offset(sx + sw * 0.36f, sy + 10f), end = Offset(sx + sw * 0.36f, sy + sh - 4f), strokeWidth = 2.2f)
                drawLine(color = Color(0x667D583A), start = Offset(sx + sw * 0.64f, sy + 10f), end = Offset(sx + sw * 0.64f, sy + sh - 4f), strokeWidth = 2.2f)
            }

            DecorVariant.DOG_REST_HOUSE.id -> {
                val hx = w * 0.18f
                val hy = h * 0.47f
                val hw = w * 0.21f
                val hh = h * 0.16f
                drawRoundRect(color = Color(0xFFF6E7D2), topLeft = Offset(hx, hy), size = Size(hw, hh), cornerRadius = CornerRadius(10f, 10f))
                for (i in 1..3) {
                    val ly = hy + (hh / 4f) * i
                    drawLine(color = Color(0x558B6544), start = Offset(hx + 4f, ly), end = Offset(hx + hw - 4f, ly), strokeWidth = 2f)
                }
                drawRoundRect(color = ink, topLeft = Offset(hx, hy), size = Size(hw, hh), cornerRadius = CornerRadius(10f, 10f), style = boldStroke)
                drawRoundRect(color = Color(0xFF4A2F20), topLeft = Offset(hx + hw * 0.30f, hy + hh * 0.34f), size = Size(hw * 0.40f, hh * 0.66f), cornerRadius = CornerRadius(24f, 24f))
                drawRoundRect(color = ink, topLeft = Offset(hx + hw * 0.30f, hy + hh * 0.34f), size = Size(hw * 0.40f, hh * 0.66f), cornerRadius = CornerRadius(24f, 24f), style = detailStroke)
                val roof = Path().apply {
                    moveTo(hx - 14f, hy + 10f)
                    lineTo(hx + hw * 0.5f, hy - hh * 0.48f)
                    lineTo(hx + hw + 14f, hy + 10f)
                    close()
                }
                drawPath(roof, color = Color(0xFFE06D53))
                drawPath(roof, color = ink, style = boldStroke)
                drawRoundRect(color = Color(0xFFFFE082), topLeft = Offset(hx + hw * 0.34f, hy + hh * 0.12f), size = Size(hw * 0.32f, 12f), cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(color = ink, topLeft = Offset(hx + hw * 0.34f, hy + hh * 0.12f), size = Size(hw * 0.32f, 12f), cornerRadius = CornerRadius(6f, 6f), style = detailStroke)
            }

            // ================= 2. ISOMETRIC SKEWED WALL FRAMES (Left Wall Zone) =================
            DecorVariant.DOG_FRAME_BONE.id -> {
                drawIsometricLeftWallFrame(
                    w = w, h = h, frameColor = Color(0xFFD29968), matColor = Color(0xFFFFFDF8), ink = ink
                ) { mapPt ->
                    // Delicate single unified dog bone path skewed onto the left wall plane!
                    val bonePath = Path().apply {
                        val p1 = mapPt(0.28f, 0.42f)
                        val p2 = mapPt(0.72f, 0.42f)
                        val p3 = mapPt(0.72f, 0.58f)
                        val p4 = mapPt(0.28f, 0.58f)
                        moveTo(p1.x, p1.y)
                        lineTo(p2.x, p2.y)
                        lineTo(p3.x, p3.y)
                        lineTo(p4.x, p4.y)
                        close()
                    }
                    val k1 = mapPt(0.26f, 0.40f)
                    val k2 = mapPt(0.26f, 0.60f)
                    val k3 = mapPt(0.74f, 0.40f)
                    val k4 = mapPt(0.74f, 0.60f)
                    listOf(k1, k2, k3, k4).forEach { kp ->
                        drawCircle(color = ink, radius = 9.5f, center = kp)
                    }
                    drawPath(bonePath, color = ink, style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    listOf(k1, k2, k3, k4).forEach { kp ->
                        drawCircle(color = Color(0xFFFFE5B4), radius = 7.0f, center = kp)
                    }
                    drawPath(bonePath, color = Color(0xFFFFE5B4))
                    // Cute red ribbon knot in center of bone
                    val center = mapPt(0.50f, 0.50f)
                    drawCircle(color = Color(0xFFFF7A6B), radius = 6.5f, center = center)
                    drawCircle(color = ink, radius = 6.5f, center = center, style = Stroke(width = 2.0f))
                }
            }

            DecorVariant.DOG_FRAME_LANDSCAPE.id -> {
                drawIsometricLeftWallFrame(
                    w = w, h = h, frameColor = Color(0xFF9C7248), matColor = Color(0xFFDDF3FF), ink = ink
                ) { mapPt ->
                    val sun = mapPt(0.35f, 0.34f)
                    drawCircle(color = Color(0xFFFFB74D), radius = 10f, center = sun)
                    drawCircle(color = ink, radius = 10f, center = sun, style = Stroke(width = 2f))
                    val hill = Path().apply {
                        val bl = mapPt(0.14f, 0.86f)
                        val mid = mapPt(0.52f, 0.48f)
                        val br = mapPt(0.86f, 0.86f)
                        moveTo(bl.x, bl.y)
                        quadraticBezierTo(mid.x, mid.y, br.x, br.y)
                        close()
                    }
                    drawPath(hill, color = Color(0xFF81C784))
                    drawPath(hill, color = ink, style = Stroke(width = 2.2f))
                }
            }

            DecorVariant.DOG_FRAME_PORTRAIT.id -> {
                drawIsometricLeftWallFrame(
                    w = w, h = h, frameColor = Color(0xFFE0B44A), matColor = Color(0xFFFFF3DC), ink = ink
                ) { mapPt ->
                    val hc = mapPt(0.50f, 0.54f)
                    val le = mapPt(0.28f, 0.56f)
                    val re = mapPt(0.72f, 0.56f)
                    drawOval(color = Color(0xFFFFE5B4), topLeft = Offset(le.x - 6f, le.y - 12f), size = Size(12f, 24f))
                    drawOval(color = ink, topLeft = Offset(le.x - 6f, le.y - 12f), size = Size(12f, 24f), style = Stroke(width = 2f))
                    drawOval(color = Color(0xFFFFE5B4), topLeft = Offset(re.x - 6f, re.y - 12f), size = Size(12f, 24f))
                    drawOval(color = ink, topLeft = Offset(re.x - 6f, re.y - 12f), size = Size(12f, 24f), style = Stroke(width = 2f))
                    drawCircle(color = Color(0xFFFFE5B4), radius = 15f, center = hc)
                    drawCircle(color = ink, radius = 15f, center = hc, style = Stroke(width = 2.2f))
                    drawCircle(color = ink, radius = 2.4f, center = mapPt(0.41f, 0.50f))
                    drawCircle(color = ink, radius = 2.4f, center = mapPt(0.59f, 0.50f))
                    val nose = mapPt(0.50f, 0.60f)
                    drawOval(color = ink, topLeft = Offset(nose.x - 4.5f, nose.y - 3f), size = Size(9f, 6f))
                }
            }

            // ================= 3. DOG FURNITURE (Right Floor Zone) =================
            DecorVariant.DOG_FURN_BOWL.id -> {
                val tx = w * 0.59f
                val ty = h * 0.50f
                val tw = w * 0.22f
                val th = h * 0.095f
                drawRoundRect(color = Color(0xFF9C6D44), topLeft = Offset(tx + 6f, ty + th - 6f), size = Size(12f, 16f), cornerRadius = CornerRadius(4f, 4f))
                drawRoundRect(color = Color(0xFF9C6D44), topLeft = Offset(tx + tw - 18f, ty + th - 6f), size = Size(12f, 16f), cornerRadius = CornerRadius(4f, 4f))
                drawRoundRect(color = Color(0xFFD6A77A), topLeft = Offset(tx, ty), size = Size(tw, th), cornerRadius = CornerRadius(16f, 16f))
                drawRoundRect(color = ink, topLeft = Offset(tx, ty), size = Size(tw, th), cornerRadius = CornerRadius(16f, 16f), style = boldStroke)
                val b1 = Offset(tx + tw * 0.28f, ty + th * 0.48f)
                drawCircle(color = Color.White, radius = w * 0.044f, center = b1)
                drawCircle(color = ink, radius = w * 0.044f, center = b1, style = detailStroke)
                drawCircle(color = Color(0xFFB8733E), radius = w * 0.034f, center = b1)
                drawCircle(color = ink, radius = w * 0.008f, center = Offset(b1.x - 6f, b1.y - 3f))
                drawCircle(color = ink, radius = w * 0.008f, center = Offset(b1.x + 5f, b1.y + 4f))
                val b2 = Offset(tx + tw * 0.72f, ty + th * 0.48f)
                drawCircle(color = Color.White, radius = w * 0.044f, center = b2)
                drawCircle(color = ink, radius = w * 0.044f, center = b2, style = detailStroke)
                drawCircle(color = Color(0xFF7AD3EA), radius = w * 0.034f, center = b2)
            }

            DecorVariant.DOG_FURN_FOUNTAIN.id -> {
                val fx = w * 0.69f
                val fy = h * 0.55f
                drawOval(color = Color(0xFFF2F8FB), topLeft = Offset(fx - w * 0.095f, fy - h * 0.045f), size = Size(w * 0.19f, h * 0.105f))
                drawOval(color = ink, topLeft = Offset(fx - w * 0.095f, fy - h * 0.045f), size = Size(w * 0.19f, h * 0.105f), style = boldStroke)
                drawOval(color = Color(0xFF7FD4EB), topLeft = Offset(fx - w * 0.072f, fy - h * 0.032f), size = Size(w * 0.144f, h * 0.072f))
                drawOval(color = ink, topLeft = Offset(fx - w * 0.072f, fy - h * 0.032f), size = Size(w * 0.144f, h * 0.072f), style = detailStroke)
                for (a in 0..5) {
                    val rad = Math.toRadians((a * 60).toDouble())
                    drawCircle(color = Color.White, radius = 6f, center = Offset(fx + cos(rad).toFloat() * 10f, fy + sin(rad).toFloat() * 6f))
                }
                drawCircle(color = Color(0xFFFFCA28), radius = 6.5f, center = Offset(fx, fy))
                drawCircle(color = ink, radius = 6.5f, center = Offset(fx, fy), style = detailStroke)
            }

            DecorVariant.DOG_FURN_RUG.id -> {
                val rx = w * 0.68f
                val ry = h * 0.56f
                drawOval(color = Color(0xFFF5E0BE), topLeft = Offset(rx - w * 0.12f, ry - h * 0.055f), size = Size(w * 0.24f, h * 0.115f))
                drawOval(color = ink, topLeft = Offset(rx - w * 0.12f, ry - h * 0.055f), size = Size(w * 0.24f, h * 0.115f), style = boldStroke)
                drawOval(color = Color(0xFFE5B879), topLeft = Offset(rx - w * 0.082f, ry - h * 0.036f), size = Size(w * 0.164f, h * 0.075f))
                drawOval(color = ink, topLeft = Offset(rx - w * 0.082f, ry - h * 0.036f), size = Size(w * 0.164f, h * 0.075f), style = detailStroke)
            }

            // ================= 4. DOG TOYS (Interactive Draggable at `interactiveToyCenter`) =================
            DecorVariant.DOG_TOY_BONE.id -> {
                val bx = interactiveToyCenter.x - w * 0.04f
                val by = interactiveToyCenter.y
                drawCircle(color = Color(0xFFFFE5B4), radius = w * 0.022f, center = Offset(bx, by - 5f))
                drawCircle(color = Color(0xFFFFE5B4), radius = w * 0.022f, center = Offset(bx, by + 9f))
                drawCircle(color = Color(0xFFFFE5B4), radius = w * 0.022f, center = Offset(bx + w * 0.085f, by - 5f))
                drawCircle(color = Color(0xFFFFE5B4), radius = w * 0.022f, center = Offset(bx + w * 0.085f, by + 9f))
                drawRoundRect(color = Color(0xFFFFE5B4), topLeft = Offset(bx, by - 6f), size = Size(w * 0.085f, 16f), cornerRadius = CornerRadius(6f, 6f))
                drawRoundRect(color = ink, topLeft = Offset(bx - 6f, by - 9f), size = Size(w * 0.085f + 12f, 22f), cornerRadius = CornerRadius(10f, 10f), style = boldStroke)
            }

            DecorVariant.DOG_TOY_ROPE.id -> {
                val rx = interactiveToyCenter.x - w * 0.05f
                val ry = interactiveToyCenter.y
                for (i in 0..4) {
                    val cx = rx + i * (w * 0.026f)
                    val cy = ry + (i % 2) * 5f
                    drawCircle(color = if (i % 2 == 0) Color(0xFFFF7A6B) else Color(0xFFFFCA28), radius = w * 0.022f, center = Offset(cx, cy))
                    drawCircle(color = ink, radius = w * 0.022f, center = Offset(cx, cy), style = detailStroke)
                }
            }

            DecorVariant.DOG_TOY_DUCK.id -> {
                // Interactive Squeaky Rubber Duck Toy (User can touch & drag to play with puppy!)
                val dx = interactiveToyCenter.x
                val dy = interactiveToyCenter.y - (if (isToyActive) 8f else 0f)
                drawOval(color = Color(0xFFFFD54F), topLeft = Offset(dx - 18f, dy - 10f), size = Size(48f, 28f))
                drawOval(color = ink, topLeft = Offset(dx - 18f, dy - 10f), size = Size(48f, 28f), style = boldStroke)
                drawOval(color = Color(0xFFFFB300), topLeft = Offset(dx - 4f, dy - 3f), size = Size(24f, 13f))
                drawOval(color = ink, topLeft = Offset(dx - 4f, dy - 3f), size = Size(24f, 13f), style = detailStroke)
                drawCircle(color = Color(0xFFFFE082), radius = 15f, center = Offset(dx - 10f, dy - 14f))
                drawCircle(color = ink, radius = 15f, center = Offset(dx - 10f, dy - 14f), style = boldStroke)
                drawOval(color = Color(0xFFFF7043), topLeft = Offset(dx - 31f, dy - 17f), size = Size(14f, 9f))
                drawOval(color = ink, topLeft = Offset(dx - 31f, dy - 17f), size = Size(14f, 9f), style = detailStroke)
                drawCircle(color = ink, radius = 3f, center = Offset(dx - 13f, dy - 16f))
                if (isToyActive) {
                    // Squeak lines `((` when user touches/drags duck
                    drawLine(color = ink, start = Offset(dx - 28f, dy - 26f), end = Offset(dx - 35f, dy - 33f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                    drawLine(color = ink, start = Offset(dx - 20f, dy - 30f), end = Offset(dx - 23f, dy - 38f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                }
            }

            // ================= 5. CAT REST (Right Floor Zone) =================
            DecorVariant.CAT_REST_PEACH.id -> {
                val cx = w * 0.69f
                val cy = h * 0.58f
                drawOval(color = Color(0x24000000), topLeft = Offset(cx - w * 0.125f, cy - h * 0.045f), size = Size(w * 0.25f, h * 0.115f))
                drawOval(color = Color(0xFFFFAB91), topLeft = Offset(cx - w * 0.115f, cy - h * 0.052f), size = Size(w * 0.23f, h * 0.105f))
                drawOval(color = ink, topLeft = Offset(cx - w * 0.115f, cy - h * 0.052f), size = Size(w * 0.23f, h * 0.105f), style = boldStroke)
                drawOval(color = Color(0xFFFFF3EB), topLeft = Offset(cx - w * 0.078f, cy - h * 0.034f), size = Size(w * 0.156f, h * 0.068f))
                drawOval(color = ink, topLeft = Offset(cx - w * 0.078f, cy - h * 0.034f), size = Size(w * 0.156f, h * 0.068f), style = detailStroke)
                drawCircle(color = Color(0xFFFFCCBC), radius = 12f, center = Offset(cx + 14f, cy - 8f))
                drawCircle(color = ink, radius = 12f, center = Offset(cx + 14f, cy - 8f), style = detailStroke)
            }

            DecorVariant.CAT_REST_HAMMOCK.id -> {
                val hx = w * 0.58f
                val hy = h * 0.52f
                val hw = w * 0.22f
                val hh = h * 0.10f
                drawLine(color = Color(0xFF8D5B38), start = Offset(hx + 6f, hy + hh), end = Offset(hx + hw - 6f, hy + 10f), strokeWidth = 8f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFF8D5B38), start = Offset(hx + 6f, hy + 10f), end = Offset(hx + hw - 6f, hy + hh), strokeWidth = 8f, cap = StrokeCap.Round)
                drawOval(color = Color(0xFFFFF8EE), topLeft = Offset(hx + 4f, hy), size = Size(hw - 8f, hh * 0.78f))
                drawOval(color = ink, topLeft = Offset(hx + 4f, hy), size = Size(hw - 8f, hh * 0.78f), style = boldStroke)
            }

            DecorVariant.CAT_REST_BASKET.id -> {
                val bx = w * 0.59f
                val by = h * 0.48f
                val bw = w * 0.20f
                val bh = h * 0.15f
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
                drawOval(color = Color(0xFF5A3D28), topLeft = Offset(bx + bw * 0.22f, by + bh * 0.38f), size = Size(bw * 0.56f, bh * 0.52f))
                drawOval(color = Color(0xFFFFAB91), topLeft = Offset(bx + bw * 0.26f, by + bh * 0.62f), size = Size(bw * 0.48f, bh * 0.24f))
                drawOval(color = ink, topLeft = Offset(bx + bw * 0.22f, by + bh * 0.38f), size = Size(bw * 0.56f, bh * 0.52f), style = detailStroke)
            }

            // ================= 6. CAT ISOMETRIC WALL FRAMES (Left Wall Zone) =================
            DecorVariant.CAT_FRAME_PAW.id -> {
                drawIsometricLeftWallFrame(
                    w = w, h = h, frameColor = Color(0xFFDAA47C), matColor = Color(0xFFFFFAF6), ink = ink
                ) { mapPt ->
                    val padColor = Color(0xFFFF8B7B)
                    val mainPad = mapPt(0.50f, 0.58f)
                    drawCircle(color = padColor, radius = 9.5f, center = mainPad)
                    drawCircle(color = ink, radius = 9.5f, center = mainPad, style = Stroke(width = 2.0f))
                    listOf(0.32f to 0.42f, 0.44f to 0.33f, 0.56f to 0.33f, 0.68f to 0.42f).forEach { (u, v) ->
                        val tp = mapPt(u, v)
                        drawCircle(color = padColor, radius = 4.2f, center = tp)
                        drawCircle(color = ink, radius = 4.2f, center = tp, style = Stroke(width = 1.6f))
                    }
                }
            }

            DecorVariant.CAT_FRAME_NIGHT.id -> {
                drawIsometricLeftWallFrame(
                    w = w, h = h, frameColor = Color(0xFF7D6B5D), matColor = Color(0xFF283149), ink = ink
                ) { mapPt ->
                    val mc = mapPt(0.50f, 0.50f)
                    drawCircle(color = Color(0xFFFFE082), radius = 13f, center = mc)
                    drawCircle(color = Color(0xFF283149), radius = 10f, center = Offset(mc.x + 5f, mc.y - 4f))
                    drawCircle(color = Color(0xFFFFF59D), radius = 2.5f, center = mapPt(0.30f, 0.32f))
                    drawCircle(color = Color(0xFFFFF59D), radius = 2.2f, center = mapPt(0.72f, 0.68f))
                }
            }

            DecorVariant.CAT_FRAME_ART.id -> {
                // Delicate Siamese Cat Portrait with Pointed Brown Ears, Soft Brown Face Mask, Eyes, 'ω' Mouth & Whiskers!
                drawIsometricLeftWallFrame(
                    w = w, h = h, frameColor = Color(0xFFC8996E), matColor = Color(0xFFFFF5EA), ink = ink
                ) { mapPt ->
                    val hc = mapPt(0.50f, 0.56f)
                    val leTip = mapPt(0.30f, 0.25f)
                    val reTip = mapPt(0.70f, 0.25f)
                    val earL = Path().apply {
                        moveTo(hc.x - 13f, hc.y - 4f)
                        lineTo(leTip.x, leTip.y)
                        lineTo(hc.x - 3f, hc.y - 12f)
                        close()
                    }
                    val earR = Path().apply {
                        moveTo(hc.x + 13f, hc.y - 4f)
                        lineTo(reTip.x, reTip.y)
                        lineTo(hc.x + 3f, hc.y - 12f)
                        close()
                    }
                    drawPath(earL, color = Color(0xFF6B5344))
                    drawPath(earL, color = ink, style = Stroke(width = 2.0f))
                    drawPath(earR, color = Color(0xFF6B5344))
                    drawPath(earR, color = ink, style = Stroke(width = 2.0f))
                    drawCircle(color = Color(0xFFFAF6F0), radius = 15f, center = hc)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFF6B5344), Color.Transparent), center = hc, radius = 11f),
                        radius = 11f,
                        center = hc
                    )
                    drawCircle(color = ink, radius = 15f, center = hc, style = Stroke(width = 2.2f))
                    drawCircle(color = ink, radius = 2.2f, center = Offset(hc.x - 5.5f, hc.y - 1f))
                    drawCircle(color = ink, radius = 2.2f, center = Offset(hc.x + 5.5f, hc.y - 1f))
                    // Cute 'ω' mouth & whiskers
                    drawLine(color = ink, start = Offset(hc.x - 3f, hc.y + 3.5f), end = Offset(hc.x + 3f, hc.y + 3.5f), strokeWidth = 2.0f, cap = StrokeCap.Round)
                    drawLine(color = ink, start = Offset(hc.x - 18f, hc.y), end = Offset(hc.x - 12f, hc.y), strokeWidth = 1.8f, cap = StrokeCap.Round)
                    drawLine(color = ink, start = Offset(hc.x + 12f, hc.y), end = Offset(hc.x + 18f, hc.y), strokeWidth = 1.8f, cap = StrokeCap.Round)
                }
            }

            // ================= 7. CAT FURNITURE (Left Floor Zone) =================
            DecorVariant.CAT_FURN_TOWER.id -> {
                val tx = w * 0.17f
                val ty = h * 0.53f
                val tw = w * 0.22f
                drawRoundRect(color = Color(0xFFE6CEB2), topLeft = Offset(tx, ty), size = Size(tw, h * 0.065f), cornerRadius = CornerRadius(14f, 14f))
                drawRoundRect(color = ink, topLeft = Offset(tx, ty), size = Size(tw, h * 0.065f), cornerRadius = CornerRadius(14f, 14f), style = boldStroke)
                drawRoundRect(color = Color(0xFFF5E6D3), topLeft = Offset(tx + 10f, ty - h * 0.085f), size = Size(tw * 0.52f, h * 0.095f), cornerRadius = CornerRadius(12f, 12f))
                drawRoundRect(color = ink, topLeft = Offset(tx + 10f, ty - h * 0.085f), size = Size(tw * 0.52f, h * 0.095f), cornerRadius = CornerRadius(12f, 12f), style = boldStroke)
                drawCircle(color = Color(0xFF5A402E), radius = w * 0.028f, center = Offset(tx + 10f + tw * 0.26f, ty - h * 0.035f))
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
                drawRoundRect(color = Color(0xFFFFF8EE), topLeft = Offset(tx + tw * 0.25f, py - h * 0.038f), size = Size(tw * 0.72f, h * 0.048f), cornerRadius = CornerRadius(14f, 14f))
                drawRoundRect(color = ink, topLeft = Offset(tx + tw * 0.25f, py - h * 0.038f), size = Size(tw * 0.72f, h * 0.048f), cornerRadius = CornerRadius(14f, 14f), style = boldStroke)
                val stringX = tx + tw * 0.90f
                drawLine(color = ink, start = Offset(stringX, py + 8f), end = Offset(stringX, py + h * 0.075f), strokeWidth = 2.4f)
                drawCircle(color = Color(0xFFFF8B7B), radius = w * 0.022f, center = Offset(stringX, py + h * 0.082f))
                drawCircle(color = ink, radius = w * 0.022f, center = Offset(stringX, py + h * 0.082f), style = detailStroke)
            }

            DecorVariant.CAT_FURN_CACTUS.id -> {
                val cx = w * 0.28f
                val by = h * 0.56f
                drawOval(color = Color(0xFFE0BE96), topLeft = Offset(cx - w * 0.095f, by - h * 0.03f), size = Size(w * 0.19f, h * 0.075f))
                drawOval(color = ink, topLeft = Offset(cx - w * 0.095f, by - h * 0.03f), size = Size(w * 0.19f, h * 0.075f), style = boldStroke)
                drawRoundRect(color = Color(0xFF7CB342), topLeft = Offset(cx - w * 0.075f, h * 0.39f), size = Size(w * 0.06f, h * 0.085f), cornerRadius = CornerRadius(18f, 18f))
                drawRoundRect(color = ink, topLeft = Offset(cx - w * 0.075f, h * 0.39f), size = Size(w * 0.06f, h * 0.085f), cornerRadius = CornerRadius(18f, 18f), style = boldStroke)
                drawRoundRect(color = Color(0xFF689F38), topLeft = Offset(cx - w * 0.028f, h * 0.31f), size = Size(w * 0.056f, h * 0.24f), cornerRadius = CornerRadius(22f, 22f))
                drawRoundRect(color = ink, topLeft = Offset(cx - w * 0.028f, h * 0.31f), size = Size(w * 0.056f, h * 0.24f), cornerRadius = CornerRadius(22f, 22f), style = boldStroke)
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

            // ================= 8. CAT TOYS (Interactive Draggable at `interactiveToyCenter`) =================
            DecorVariant.CAT_TOY_YARN.id -> {
                val c1 = Offset(interactiveToyCenter.x - 12f, interactiveToyCenter.y)
                val c2 = Offset(interactiveToyCenter.x + 18f, interactiveToyCenter.y + 8f)
                drawCircle(color = Color(0xFFFF8B7B), radius = w * 0.038f, center = c1)
                drawArc(color = ink, startAngle = 15f, sweepAngle = 150f, useCenter = false, topLeft = Offset(c1.x - w * 0.025f, c1.y - w * 0.025f), size = Size(w * 0.05f, w * 0.05f), style = detailStroke)
                drawCircle(color = ink, radius = w * 0.038f, center = c1, style = boldStroke)
                drawCircle(color = Color(0xFFFFE082), radius = w * 0.029f, center = c2)
                drawCircle(color = ink, radius = w * 0.029f, center = c2, style = boldStroke)
            }

            DecorVariant.CAT_TOY_FEATHER.id -> {
                // Interactive Feather Teaser Wand (User can touch & drag to play with Cat!)
                val fx = interactiveToyCenter.x
                val fy = interactiveToyCenter.y - (if (isToyActive) 10f else 0f)
                // Wooden handle stick
                drawLine(color = ink, start = Offset(fx - 38f, fy + 18f), end = Offset(fx + 14f, fy - 14f), strokeWidth = 7f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFFD2A679), start = Offset(fx - 38f, fy + 18f), end = Offset(fx + 14f, fy - 14f), strokeWidth = 3.8f, cap = StrokeCap.Round)
                // Bouncy string + Pink & Mint Feathers + Little Jingle Bell
                val stringEnd = Offset(fx + 26f, fy + 6f)
                drawLine(color = ink, start = Offset(fx + 14f, fy - 14f), end = stringEnd, strokeWidth = 2.2f)
                drawOval(color = Color(0xFFFF8B7B), topLeft = Offset(stringEnd.x - 6f, stringEnd.y - 4f), size = Size(24f, 12f))
                drawOval(color = ink, topLeft = Offset(stringEnd.x - 6f, stringEnd.y - 4f), size = Size(24f, 12f), style = detailStroke)
                drawOval(color = Color(0xFF80CBC4), topLeft = Offset(stringEnd.x - 14f, stringEnd.y + 2f), size = Size(22f, 11f))
                drawOval(color = ink, topLeft = Offset(stringEnd.x - 14f, stringEnd.y + 2f), size = Size(22f, 11f), style = detailStroke)
                drawCircle(color = Color(0xFFFFCA28), radius = 4.5f, center = stringEnd)
                drawCircle(color = ink, radius = 4.5f, center = stringEnd, style = detailStroke)
            }

            DecorVariant.CAT_TOY_TRACK.id -> {
                val tx = interactiveToyCenter.x
                val ty = interactiveToyCenter.y
                drawOval(color = Color(0xFFD9B282), topLeft = Offset(tx - w * 0.085f, ty - h * 0.04f), size = Size(w * 0.17f, h * 0.08f))
                drawOval(color = ink, topLeft = Offset(tx - w * 0.085f, ty - h * 0.04f), size = Size(w * 0.17f, h * 0.08f), style = boldStroke)
                drawOval(color = Color(0xFFF3DEC0), topLeft = Offset(tx - w * 0.055f, ty - h * 0.03f), size = Size(w * 0.11f, h * 0.052f))
                drawOval(color = ink, topLeft = Offset(tx - w * 0.055f, ty - h * 0.03f), size = Size(w * 0.11f, h * 0.052f), style = detailStroke)
                drawCircle(color = Color(0xFFFF8B7B), radius = 7.5f, center = Offset(tx - w * 0.055f, ty + 6f))
                drawCircle(color = Color(0xFF4DD0E1), radius = 7.5f, center = Offset(tx + w * 0.055f, ty + 2f))
            }

            // ================= 9. GECKO REST (Swapped: Terracotta Cave & Coconut Shell on Left Floor Zone!) =================
            DecorVariant.GECKO_REST_CAVE.id -> {
                val cx = w * 0.18f
                val cy = h * 0.50f
                val cw = w * 0.23f
                val ch = h * 0.14f
                drawOval(color = Color(0xFFE08D60), topLeft = Offset(cx, cy), size = Size(cw, ch))
                drawOval(color = ink, topLeft = Offset(cx, cy), size = Size(cw, ch), style = boldStroke)
                drawOval(color = Color(0xFF47281A), topLeft = Offset(cx + cw * 0.20f, cy + ch * 0.40f), size = Size(cw * 0.55f, ch * 0.54f))
                drawOval(color = ink, topLeft = Offset(cx + cw * 0.20f, cy + ch * 0.40f), size = Size(cw * 0.55f, ch * 0.54f), style = boldStroke)
            }

            DecorVariant.GECKO_REST_COCONUT.id -> {
                val cx = w * 0.19f
                val cy = h * 0.50f
                val cw = w * 0.21f
                val ch = h * 0.14f
                drawOval(color = Color(0xFF795548), topLeft = Offset(cx, cy), size = Size(cw, ch))
                drawOval(color = ink, topLeft = Offset(cx, cy), size = Size(cw, ch), style = boldStroke)
                drawOval(color = Color(0xFF2D1B15), topLeft = Offset(cx + cw * 0.24f, cy + ch * 0.42f), size = Size(cw * 0.52f, ch * 0.52f))
                drawOval(color = ink, topLeft = Offset(cx + cw * 0.24f, cy + ch * 0.42f), size = Size(cw * 0.52f, ch * 0.52f), style = detailStroke)
            }

            // ================= 10. GECKO ISOMETRIC WALL FRAMES (All 3 Redesigned Delicately!) =================
            DecorVariant.GECKO_FRAME_LEAF.id -> {
                // Delicate Botanical Monstera Leaf with Fenestration Slits, Stem & Midrib!
                drawIsometricLeftWallFrame(
                    w = w, h = h, frameColor = Color(0xFFC2956B), matColor = Color(0xFFFAF6EE), ink = ink
                ) { mapPt ->
                    val leafTop = mapPt(0.50f, 0.24f)
                    val leafBot = mapPt(0.50f, 0.72f)
                    val leafL = mapPt(0.24f, 0.50f)
                    val leafR = mapPt(0.76f, 0.50f)
                    val monstera = Path().apply {
                        moveTo(leafTop.x, leafTop.y)
                        cubicTo(leafR.x + 6f, leafTop.y + 4f, leafR.x + 8f, leafBot.y - 4f, leafBot.x, leafBot.y)
                        cubicTo(leafL.x - 8f, leafBot.y - 4f, leafL.x - 6f, leafTop.y + 4f, leafTop.x, leafTop.y)
                        close()
                    }
                    drawPath(monstera, color = Color(0xFF55A665))
                    drawPath(monstera, color = ink, style = Stroke(width = 2.0f))
                    // Midrib stem & monstera leaf cutouts
                    val stemBot = mapPt(0.50f, 0.84f)
                    drawLine(color = ink, start = leafTop, end = stemBot, strokeWidth = 2.2f, cap = StrokeCap.Round)
                    drawLine(color = Color(0xFFFAF6EE), start = mapPt(0.30f, 0.44f), end = mapPt(0.45f, 0.48f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                    drawLine(color = Color(0xFFFAF6EE), start = mapPt(0.70f, 0.44f), end = mapPt(0.55f, 0.48f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                    drawLine(color = Color(0xFFFAF6EE), start = mapPt(0.32f, 0.58f), end = mapPt(0.46f, 0.60f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                    drawLine(color = Color(0xFFFAF6EE), start = mapPt(0.68f, 0.58f), end = mapPt(0.54f, 0.60f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                }
            }

            DecorVariant.GECKO_FRAME_DESERT.id -> {
                // Delicate Desert Oasis Painting: Warm Sun, Sand Dunes, Blue Oasis Pool & Saguaro Cactus!
                drawIsometricLeftWallFrame(
                    w = w, h = h, frameColor = Color(0xFFB37A4C), matColor = Color(0xFFFFE8C2), ink = ink
                ) { mapPt ->
                    val sun = mapPt(0.34f, 0.34f)
                    drawCircle(color = Color(0xFFFF7043), radius = 8.5f, center = sun)
                    drawCircle(color = ink, radius = 8.5f, center = sun, style = Stroke(width = 1.8f))
                    // Sand dune wave
                    val dune = Path().apply {
                        val p1 = mapPt(0.14f, 0.84f)
                        val p2 = mapPt(0.45f, 0.52f)
                        val p3 = mapPt(0.86f, 0.84f)
                        moveTo(p1.x, p1.y)
                        quadraticBezierTo(p2.x, p2.y, p3.x, p3.y)
                        close()
                    }
                    drawPath(dune, color = Color(0xFFE0A458))
                    drawPath(dune, color = ink, style = Stroke(width = 2.0f))
                    // Saguaro Cactus silhouette on right
                    val cTop = mapPt(0.68f, 0.36f)
                    val cBot = mapPt(0.68f, 0.72f)
                    drawLine(color = Color(0xFF4CAF50), start = cTop, end = cBot, strokeWidth = 4.5f, cap = StrokeCap.Round)
                    drawLine(color = ink, start = cTop, end = cBot, strokeWidth = 1.8f, cap = StrokeCap.Round)
                }
            }

            DecorVariant.GECKO_FRAME_GECKO.id -> {
                // Delicate Harlequin Crested Gecko Art Poster matching uploaded Image 1!
                drawIsometricLeftWallFrame(
                    w = w, h = h, frameColor = Color(0xFF7D6B58), matColor = Color(0xFFEAF6EC), ink = ink
                ) { mapPt ->
                    val snout = mapPt(0.50f, 0.25f)
                    val neck = mapPt(0.50f, 0.56f)
                    val tail = mapPt(0.44f, 0.82f)
                    val eyeL = mapPt(0.35f, 0.40f)
                    val eyeR = mapPt(0.65f, 0.40f)
                    // Ice-blue bulging gecko eyes with vertical slit pupils
                    drawCircle(color = Color(0xFFC4E0F2), radius = 5.0f, center = eyeL)
                    drawCircle(color = ink, radius = 5.0f, center = eyeL, style = Stroke(width = 1.8f))
                    drawLine(color = ink, start = Offset(eyeL.x, eyeL.y - 3f), end = Offset(eyeL.x, eyeL.y + 3f), strokeWidth = 1.6f)
                    drawCircle(color = Color(0xFFC4E0F2), radius = 5.0f, center = eyeR)
                    drawCircle(color = ink, radius = 5.0f, center = eyeR, style = Stroke(width = 1.8f))
                    drawLine(color = ink, start = Offset(eyeR.x, eyeR.y - 3f), end = Offset(eyeR.x, eyeR.y + 3f), strokeWidth = 1.6f)
                    // Gecko diamond head & torso
                    val gPath = Path().apply {
                        moveTo(snout.x, snout.y)
                        lineTo(eyeR.x, eyeR.y + 4f)
                        lineTo(neck.x + 6f, neck.y)
                        lineTo(tail.x, tail.y)
                        lineTo(neck.x - 6f, neck.y)
                        lineTo(eyeL.x, eyeL.y + 4f)
                        close()
                    }
                    drawPath(gPath, color = Color(0xFFF5E6C8))
                    drawCircle(color = Color(0xFFB48962), radius = 5.5f, center = mapPt(0.50f, 0.42f))
                    drawPath(gPath, color = ink, style = Stroke(width = 2.0f, join = StrokeJoin.Round))
                }
            }

            // ================= 11. GECKO FURNITURE (Swapped: Stone, Slate, Moss + Driftwood on Right Floor Zone!) =================
            DecorVariant.GECKO_FURN_STONE.id -> {
                val rx = w * 0.58f
                val ry = h * 0.52f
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
                val topFacet = Path().apply {
                    moveTo(rx + rw * 0.20f, ry + rh * 0.25f)
                    lineTo(rx + rw * 0.55f, ry + rh * 0.10f)
                    lineTo(rx + rw * 0.82f, ry + rh * 0.28f)
                    lineTo(rx + rw * 0.52f, ry + rh * 0.52f)
                    close()
                }
                drawPath(topFacet, color = Color(0xFFF0DEC6))
                drawPath(rockPath, color = ink, style = boldStroke)
            }

            DecorVariant.GECKO_FURN_SLATE.id -> {
                val sx = w * 0.58f
                val sy = h * 0.50f
                for (tier in 0..2) {
                    val tx = sx + tier * 10f
                    val ty = sy + (2 - tier) * 14f
                    val tw = w * (0.22f - tier * 0.035f)
                    drawRoundRect(color = Color(0xFF9E9489), topLeft = Offset(tx, ty), size = Size(tw, 24f), cornerRadius = CornerRadius(8f, 8f))
                    drawRoundRect(color = ink, topLeft = Offset(tx, ty), size = Size(tw, 24f), cornerRadius = CornerRadius(8f, 8f), style = boldStroke)
                }
            }

            DecorVariant.GECKO_FURN_MOSS.id -> {
                val mx = w * 0.58f
                val my = h * 0.53f
                drawOval(color = Color(0xFFA89C8E), topLeft = Offset(mx, my), size = Size(w * 0.22f, h * 0.10f))
                drawOval(color = ink, topLeft = Offset(mx, my), size = Size(w * 0.22f, h * 0.10f), style = boldStroke)
                drawOval(color = Color(0xFF7CB342), topLeft = Offset(mx + 12f, my - 6f), size = Size(w * 0.17f, h * 0.075f))
                drawOval(color = ink, topLeft = Offset(mx + 12f, my - 6f), size = Size(w * 0.17f, h * 0.075f), style = boldStroke)
            }

            DecorVariant.GECKO_FURN_BRANCH.id -> {
                val mainBranch = Path().apply {
                    moveTo(w * 0.55f, h * 0.59f)
                    cubicTo(w * 0.62f, h * 0.47f, w * 0.72f, h * 0.46f, w * 0.82f, h * 0.53f)
                }
                drawPath(mainBranch, color = ink, style = Stroke(width = 27f, cap = StrokeCap.Round))
                drawPath(mainBranch, color = Color(0xFFB37E52), style = Stroke(width = 20f, cap = StrokeCap.Round))
                drawLine(color = ink, start = Offset(w * 0.68f, h * 0.48f), end = Offset(w * 0.74f, h * 0.40f), strokeWidth = 16f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFFC48F63), start = Offset(w * 0.68f, h * 0.48f), end = Offset(w * 0.74f, h * 0.40f), strokeWidth = 10f, cap = StrokeCap.Round)
                drawOval(color = Color(0xFF8BC34A), topLeft = Offset(w * 0.72f, h * 0.365f), size = Size(28f, 16f))
                drawOval(color = ink, topLeft = Offset(w * 0.72f, h * 0.365f), size = Size(28f, 16f), style = detailStroke)
            }

            // ================= 12. GECKO TOY / PLANTS (Foreground Floor Zone) =================
            DecorVariant.GECKO_TOY_SUCCULENT.id -> {
                val px = interactiveToyCenter.x
                val py = interactiveToyCenter.y
                drawRoundRect(color = Color(0xFFD98258), topLeft = Offset(px - 26f, py - 4f), size = Size(52f, 28f), cornerRadius = CornerRadius(10f, 10f))
                drawRoundRect(color = ink, topLeft = Offset(px - 26f, py - 4f), size = Size(52f, 28f), cornerRadius = CornerRadius(10f, 10f), style = boldStroke)
                for (a in 0..5) {
                    val rad = Math.toRadians((a * 60).toDouble())
                    val lx = px + cos(rad).toFloat() * 14f
                    val ly = py - 8f + sin(rad).toFloat() * 9f
                    drawCircle(color = Color(0xFF81C784), radius = 11f, center = Offset(lx, ly))
                    drawCircle(color = ink, radius = 11f, center = Offset(lx, ly), style = detailStroke)
                }
                drawCircle(color = Color(0xFFC8E6C9), radius = 9f, center = Offset(px, py - 8f))
                drawCircle(color = ink, radius = 9f, center = Offset(px, py - 8f), style = detailStroke)
            }

            DecorVariant.GECKO_TOY_FERN.id -> {
                val fx = interactiveToyCenter.x - w * 0.06f
                val fy = interactiveToyCenter.y
                drawRoundRect(color = Color(0xFF8D6E63), topLeft = Offset(fx, fy), size = Size(w * 0.13f, 24f), cornerRadius = CornerRadius(12f, 12f))
                drawRoundRect(color = ink, topLeft = Offset(fx, fy), size = Size(w * 0.13f, 24f), cornerRadius = CornerRadius(12f, 12f), style = boldStroke)
                drawOval(color = Color(0xFF66BB6A), topLeft = Offset(fx - 16f, fy - 12f), size = Size(32f, 18f))
                drawOval(color = ink, topLeft = Offset(fx - 16f, fy - 12f), size = Size(32f, 18f), style = detailStroke)
                drawOval(color = Color(0xFF81C784), topLeft = Offset(fx + w * 0.09f, fy - 12f), size = Size(32f, 18f))
                drawOval(color = ink, topLeft = Offset(fx + w * 0.09f, fy - 12f), size = Size(32f, 18f), style = detailStroke)
            }

            DecorVariant.GECKO_TOY_DISH.id -> {
                val dx = interactiveToyCenter.x - w * 0.07f
                val dy = interactiveToyCenter.y - 10f
                drawOval(color = Color(0xFF81C784), topLeft = Offset(dx, dy), size = Size(w * 0.15f, h * 0.072f))
                drawOval(color = ink, topLeft = Offset(dx, dy), size = Size(w * 0.15f, h * 0.072f), style = boldStroke)
                drawOval(color = Color(0xFF80DEEA), topLeft = Offset(dx + 10f, dy + 7f), size = Size(w * 0.15f - 20f, h * 0.072f - 14f))
                drawOval(color = ink, topLeft = Offset(dx + 10f, dy + 7f), size = Size(w * 0.15f - 20f, h * 0.072f - 14f), style = detailStroke)
            }
        }
    }
}

/**
 * Draws an Isometric Picture Frame strictly skewed parallel to the Left Isometric Wall (`비스듬히 벽을 따라 붙음`).
 */
private fun DrawScope.drawIsometricLeftWallFrame(
    w: Float,
    h: Float,
    frameColor: Color,
    matColor: Color,
    ink: Color,
    artContent: DrawScope.(mapPt: (fx: Float, fy: Float) -> Offset) -> Unit
) {
    val u1 = 0.34f
    val u2 = 0.68f
    val v1 = 0.22f
    val v2 = 0.66f

    val tl = leftWallPoint(w, h, u1, v1)
    val tr = leftWallPoint(w, h, u2, v1)
    val br = leftWallPoint(w, h, u2, v2)
    val bl = leftWallPoint(w, h, u1, v2)

    // Hanging Nail & V-Strings slanted along the left wall
    val nail = leftWallPoint(w, h, (u1 + u2) / 2f, v1 - 0.11f)
    val hangL = leftWallPoint(w, h, u1 + 0.08f, v1)
    val hangR = leftWallPoint(w, h, u2 - 0.08f, v1)
    drawLine(color = ink, start = nail, end = hangL, strokeWidth = 2.0f)
    drawLine(color = ink, start = nail, end = hangR, strokeWidth = 2.0f)
    drawCircle(color = Color(0xFFD4AF37), radius = 4.0f, center = nail)
    drawCircle(color = ink, radius = 4.0f, center = nail, style = Stroke(width = 1.6f))

    val outerQuad = Path().apply {
        moveTo(tl.x, tl.y)
        lineTo(tr.x, tr.y)
        lineTo(br.x, br.y)
        lineTo(bl.x, bl.y)
        close()
    }
    drawPath(outerQuad, color = frameColor)
    drawPath(outerQuad, color = ink, style = Stroke(width = 3.2f, join = StrokeJoin.Round))

    // Inner Mat Board Parallelogram
    val mu1 = u1 + 0.045f
    val mu2 = u2 - 0.045f
    val mv1 = v1 + 0.055f
    val mv2 = v2 - 0.055f
    val itl = leftWallPoint(w, h, mu1, mv1)
    val itr = leftWallPoint(w, h, mu2, mv1)
    val ibr = leftWallPoint(w, h, mu2, mv2)
    val ibl = leftWallPoint(w, h, mu1, mv2)

    val innerQuad = Path().apply {
        moveTo(itl.x, itl.y)
        lineTo(itr.x, itr.y)
        lineTo(ibr.x, ibr.y)
        lineTo(ibl.x, ibl.y)
        close()
    }
    drawPath(innerQuad, color = matColor)
    drawPath(innerQuad, color = ink, style = Stroke(width = 2.0f, join = StrokeJoin.Round))

    clipPath(innerQuad) {
        artContent { fx, fy ->
            val u = mu1 + (mu2 - mu1) * fx
            val v = mv1 + (mv2 - mv1) * fy
            leftWallPoint(w, h, u, v)
        }
    }
}
