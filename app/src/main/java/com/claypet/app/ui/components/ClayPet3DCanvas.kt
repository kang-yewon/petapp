package com.claypet.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import com.claypet.app.model.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Multi-Pose Animal Renderer with full support for:
 * - EarShape (처진 귀 / 쫑긋 귀 / 접힌 귀) & TailShape (긴 꼬리 / 짧은 꼬리 / 통통 꼬리) on both Dog and Cat
 * - Spot Patterns (`0..3` spots: 0 = zero spots on all animals; 1..3 = clearly visible spots on Dog, Cat, and Gecko)
 * - Odd-Eye on Dog and Cat across all poses (front sitting and side profile, slightly larger eyes so odd-eye sapphire blue is unmistakable!)
 * - Gecko Heading Rotation (`geckoHeadingDeg`): When Gecko moves downward (`dy > 0`), its head rotates downward!
 * - Object-Specific Action Poses (`idleActionVariant`):
 *   * `0`: Front Sitting Pose
 *   * `1`: Grooming Paw (Cat) / Looking Back & Head Turn (Dog) / Tongue Lick (Gecko)
 *   * `2`: Barking (Dog) / Meowing Up (Cat) / Tongue Lick (Gecko)
 *   * `3`: Sniffing Up
 *   * `4`: Lying Down / Sleeping on Cushion or Cave (`zzz` sleep bubble!)
 *   * `5`: Eating from Food Bowl (`냠냠` head dipping with food crumbs!)
 *   * `6`: Drinking from Water Bowl / Fountain (`꿀꺽` tongue lapping with water droplets!)
 */
@Composable
fun ClayPet3DCanvas(
    customization: PetCustomization,
    modifier: Modifier = Modifier,
    isWalking: Boolean = false,
    isTappedReaction: Boolean = false,
    isScruffDragged: Boolean = false,
    isChargingBasking: Boolean = false,
    isMusicSwaying: Boolean = false,
    isLowBatteryYawn: Boolean = false,
    isGhostMode: Boolean = false,
    carriedToyName: String? = null,
    turntableAngleDeg: Float = 0f,
    facingDirection: Float = 1f,
    idleActionVariant: Int = 0,
    geckoHeadingDeg: Float = 0f // 0f = head up, 180f = head down when moving downward!
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pet_sheet_anim_v3")

    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    isLowBatteryYawn -> 1800
                    customization.personality == PetPersonality.ACTIVE -> 650
                    customization.personality == PetPersonality.CALM -> 1150
                    else -> 860
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "walk_phase_v3"
    )

    val blinkCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blink_cycle_v3"
    )
    val isBlinking = blinkCycle in 47f..50f || blinkCycle in 92f..95f

    Canvas(modifier = modifier) {
        val alphaMul = if (isGhostMode) 0.48f else 1f
        val baseColor = PetRepository.accentPaletteFor(customization.species, customization.accentColorIndex)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension / 100f

        // Ground contact shadow
        val shadowScale = if (isScruffDragged) 0.55f else 1f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x33261A12).copy(alpha = 0.22f * alphaMul),
                    Color.Transparent
                ),
                center = Offset(cx, cy + 41f * u),
                radius = 36f * u * shadowScale
            ),
            topLeft = Offset(cx - 34f * u * shadowScale, cy + 34f * u),
            size = Size(68f * u * shadowScale, 13f * u * shadowScale)
        )

        val turnShiftX = sin(Math.toRadians(turntableAngleDeg.toDouble())).toFloat() * 5f * u
        val musicSwayAngle = if (isMusicSwaying) sin(phase * 2f) * 9f else 0f
        val musicBounceY = if (isMusicSwaying) -abs(sin(phase * 2f)) * 4.5f * u else 0f

        // Warm thermal basking glow underneath pet when charging basking is active!
        if (isChargingBasking) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x99FF9E44).copy(alpha = 0.65f * alphaMul),
                        Color(0x44FF7043).copy(alpha = 0.30f * alphaMul),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy + 8f * u),
                    radius = 44f * u
                ),
                topLeft = Offset(cx - 42f * u, cy - 28f * u),
                size = Size(84f * u, 72f * u)
            )
        }

        withTransform({
            rotate(degrees = musicSwayAngle, pivot = Offset(cx, cy + 20f * u))
        }) {
            when (customization.species) {
                PetSpecies.DOG -> drawGoldenPuppySheetModel(
                    cx = cx + turnShiftX,
                    cy = cy + musicBounceY,
                    u = u,
                    customization = customization,
                    furColor = baseColor,
                    phase = phase,
                    isWalking = isWalking,
                    isBlinking = isBlinking,
                    isTappedReaction = isTappedReaction,
                    isScruffDragged = isScruffDragged,
                    facingDirection = facingDirection,
                    idleActionVariant = idleActionVariant,
                    alphaMul = alphaMul
                )

                PetSpecies.CAT -> drawSiameseCatSheetModel(
                    cx = cx + turnShiftX,
                    cy = cy + musicBounceY,
                    u = u,
                    customization = customization,
                    furColor = baseColor,
                    phase = phase,
                    isWalking = isWalking,
                    isBlinking = isBlinking,
                    isTappedReaction = isTappedReaction,
                    isScruffDragged = isScruffDragged,
                    facingDirection = facingDirection,
                    idleActionVariant = idleActionVariant,
                    alphaMul = alphaMul
                )

                PetSpecies.GECKO -> drawTopDownGeckoSheetModel(
                    cx = cx + turnShiftX,
                    cy = cy + musicBounceY,
                    u = u,
                    customization = customization,
                    creamBase = baseColor,
                    phase = phase,
                    isWalking = isWalking,
                    isBlinking = isBlinking,
                    isTappedReaction = isTappedReaction,
                    isScruffDragged = isScruffDragged,
                    isChargingBasking = isChargingBasking,
                    idleActionVariant = idleActionVariant,
                    geckoHeadingDeg = geckoHeadingDeg,
                    alphaMul = alphaMul
                )
            }

            // Occasional Mini-Room Toy carried out onto the screen (30% chance!)
            if (carriedToyName != null) {
                drawCarriedMiniRoomToy(
                    species = customization.species,
                    cx = cx + turnShiftX,
                    cy = cy + musicBounceY,
                    u = u,
                    phase = phase,
                    alphaMul = alphaMul
                )
            }
        }

        // Floating Musical Notes when music is playing!
        if (isMusicSwaying) {
            drawFloatingMusicNotes(cx, cy, u, phase, alphaMul)
        }

        // Action particles for sleeping (4), eating (5), drinking (6), or tapped hearts
        if (!isWalking && !isScruffDragged) {
            when (idleActionVariant) {
                4 -> drawSleepingZzzParticles(cx, cy, u, phase, alphaMul)
                5 -> drawEatingCrumbsParticles(cx, cy, u, phase, facingDirection, alphaMul)
                6 -> drawDrinkingWaterDrops(cx, cy, u, phase, facingDirection, alphaMul)
            }
        }

        if (isTappedReaction) {
            val bounce = abs(sin(phase)) * 6f * u
            drawOutlinedLogoHeart(
                center = Offset(cx + 28f * u, cy - 30f * u - bounce),
                size = 9.5f * u,
                alphaMul = alphaMul,
                u = u
            )
            drawOutlinedLogoHeart(
                center = Offset(cx - 27f * u, cy - 23f * u - bounce * 0.7f),
                size = 7.2f * u,
                alphaMul = alphaMul,
                u = u
            )
        }
    }
}

private fun abs(v: Float): Float = if (v < 0f) -v else v

private fun DrawScope.drawOutlinedLogoHeart(
    center: Offset,
    size: Float,
    alphaMul: Float,
    u: Float
) {
    val path = Path().apply {
        moveTo(center.x, center.y + size * 0.55f)
        cubicTo(
            center.x - size * 1.15f, center.y - size * 0.15f,
            center.x - size * 0.65f, center.y - size * 0.95f,
            center.x, center.y - size * 0.30f
        )
        cubicTo(
            center.x + size * 0.65f, center.y - size * 0.95f,
            center.x + size * 1.15f, center.y - size * 0.15f,
            center.x, center.y + size * 0.55f
        )
        close()
    }
    drawPath(path = path, color = Color(0xFFFF8B7B).copy(alpha = alphaMul), style = Fill)
    drawPath(
        path = path,
        color = Color(0xFF26160C).copy(alpha = alphaMul),
        style = Stroke(width = 2.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawSleepingZzzParticles(cx: Float, cy: Float, u: Float, phase: Float, alphaMul: Float) {
    val floatY = sin(phase) * 3f * u
    val zColor = Color(0xFF5D4636).copy(alpha = 0.85f * alphaMul)
    for (i in 0..1) {
        val zx = cx + (18f + i * 10f) * u
        val zy = cy - (24f + i * 11f) * u + floatY
        val s = (4.5f + i * 1.5f) * u
        val zPath = Path().apply {
            moveTo(zx - s, zy - s)
            lineTo(zx + s, zy - s)
            lineTo(zx - s, zy + s)
            lineTo(zx + s, zy + s)
        }
        drawPath(zPath, color = zColor, style = Stroke(width = 2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawEatingCrumbsParticles(cx: Float, cy: Float, u: Float, phase: Float, dir: Float, alphaMul: Float) {
    val bounce = abs(sin(phase * 3f)) * 4f * u
    val mouthX = cx + dir * 28f * u
    val mouthY = cy + 16f * u
    drawCircle(color = Color(0xFFB8733E).copy(alpha = alphaMul), radius = 2.4f * u, center = Offset(mouthX + dir * 6f * u, mouthY - bounce))
    drawCircle(color = Color(0xFFD69F4C).copy(alpha = alphaMul), radius = 2.0f * u, center = Offset(mouthX + dir * 11f * u, mouthY + 3f * u - bounce * 0.6f))
}

private fun DrawScope.drawDrinkingWaterDrops(cx: Float, cy: Float, u: Float, phase: Float, dir: Float, alphaMul: Float) {
    val splash = abs(sin(phase * 3f)) * 5f * u
    val mouthX = cx + dir * 28f * u
    val mouthY = cy + 14f * u
    drawCircle(color = Color(0xFF4DD0E1).copy(alpha = alphaMul), radius = 2.6f * u, center = Offset(mouthX + dir * 7f * u, mouthY - splash))
    drawCircle(color = Color(0xFF80DEEA).copy(alpha = alphaMul), radius = 2.0f * u, center = Offset(mouthX + dir * 12f * u, mouthY + 2f * u - splash * 0.7f))
}

private fun DrawScope.drawFloatingMusicNotes(cx: Float, cy: Float, u: Float, phase: Float, alphaMul: Float) {
    val noteInk = Color(0xFF26160C).copy(alpha = alphaMul)
    val noteFill1 = Color(0xFFFF8B7B).copy(alpha = alphaMul)
    val noteFill2 = Color(0xFFFFCA28).copy(alpha = alphaMul)
    val bob1 = sin(phase * 2f) * 5f * u
    val bob2 = cos(phase * 2f) * 5f * u

    // Left Eighth Note (♪)
    val n1x = cx - 30f * u
    val n1y = cy - 22f * u + bob1
    drawCircle(color = noteFill1, radius = 3.8f * u, center = Offset(n1x, n1y))
    drawCircle(color = noteInk, radius = 3.8f * u, center = Offset(n1x, n1y), style = Stroke(width = 2.0f * u))
    drawLine(color = noteInk, start = Offset(n1x + 3.2f * u, n1y), end = Offset(n1x + 3.2f * u, n1y - 12f * u), strokeWidth = 2.4f * u, cap = StrokeCap.Round)
    drawLine(color = noteInk, start = Offset(n1x + 3.2f * u, n1y - 12f * u), end = Offset(n1x + 9.5f * u, n1y - 9f * u), strokeWidth = 2.6f * u, cap = StrokeCap.Round)

    // Right Beamed Note (♫)
    val n2x = cx + 28f * u
    val n2y = cy - 26f * u + bob2
    drawCircle(color = noteFill2, radius = 3.5f * u, center = Offset(n2x, n2y))
    drawCircle(color = noteInk, radius = 3.5f * u, center = Offset(n2x, n2y), style = Stroke(width = 2.0f * u))
    drawCircle(color = noteFill2, radius = 3.5f * u, center = Offset(n2x + 9f * u, n2y - 2f * u))
    drawCircle(color = noteInk, radius = 3.5f * u, center = Offset(n2x + 9f * u, n2y - 2f * u), style = Stroke(width = 2.0f * u))
    drawLine(color = noteInk, start = Offset(n2x + 3f * u, n2y), end = Offset(n2x + 3f * u, n2y - 11f * u), strokeWidth = 2.2f * u, cap = StrokeCap.Round)
    drawLine(color = noteInk, start = Offset(n2x + 12f * u, n2y - 2f * u), end = Offset(n2x + 12f * u, n2y - 13f * u), strokeWidth = 2.2f * u, cap = StrokeCap.Round)
    drawLine(color = noteInk, start = Offset(n2x + 3f * u, n2y - 11f * u), end = Offset(n2x + 12f * u, n2y - 13f * u), strokeWidth = 2.8f * u, cap = StrokeCap.Round)
}

private fun DrawScope.drawCarriedMiniRoomToy(
    species: PetSpecies,
    cx: Float,
    cy: Float,
    u: Float,
    phase: Float,
    alphaMul: Float
) {
    val ink = Color(0xFF26160C).copy(alpha = alphaMul)
    val stroke = Stroke(width = 2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val bob = sin(phase * 2f) * 2.5f * u

    when (species) {
        PetSpecies.DOG -> {
            // Cute Chew Bone & Yellow Squeaky Duck/Ball right beside puppy's front paws
            val bx = cx + 22f * u
            val by = cy + 32f * u + bob * 0.4f
            drawCircle(color = Color(0xFFFFE5B4).copy(alpha = alphaMul), radius = 3.2f * u, center = Offset(bx - 6f * u, by - 2f * u))
            drawCircle(color = Color(0xFFFFE5B4).copy(alpha = alphaMul), radius = 3.2f * u, center = Offset(bx - 6f * u, by + 2f * u))
            drawCircle(color = Color(0xFFFFE5B4).copy(alpha = alphaMul), radius = 3.2f * u, center = Offset(bx + 6f * u, by - 2f * u))
            drawCircle(color = Color(0xFFFFE5B4).copy(alpha = alphaMul), radius = 3.2f * u, center = Offset(bx + 6f * u, by + 2f * u))
            drawRoundRect(
                color = Color(0xFFFFE5B4).copy(alpha = alphaMul),
                topLeft = Offset(bx - 6.5f * u, by - 2.6f * u),
                size = Size(13f * u, 5.2f * u),
                cornerRadius = CornerRadius(2.5f * u, 2.5f * u)
            )
            drawRoundRect(
                color = ink,
                topLeft = Offset(bx - 8.5f * u, by - 4.2f * u),
                size = Size(17f * u, 8.4f * u),
                cornerRadius = CornerRadius(4f * u, 4f * u),
                style = stroke
            )
        }
        PetSpecies.CAT -> {
            // Pastel Pink Wound Yarn Ball rolling beside cat's front paws
            val yx = cx - 22f * u + bob
            val yy = cy + 33f * u
            drawCircle(color = Color(0xFFFF8B7B).copy(alpha = alphaMul), radius = 7.2f * u, center = Offset(yx, yy))
            drawArc(
                color = ink, startAngle = 20f, sweepAngle = 140f, useCenter = false,
                topLeft = Offset(yx - 4.5f * u, yy - 4.5f * u), size = Size(9f * u, 9f * u),
                style = Stroke(width = 1.6f * u, cap = StrokeCap.Round)
            )
            drawCircle(color = ink, radius = 7.2f * u, center = Offset(yx, yy), style = stroke)
        }
        PetSpecies.GECKO -> {
            // Mini Green Succulent Rosette Leaf & Smooth Pebble beside Gecko
            val lx = cx + 24f * u
            val ly = cy + 20f * u
            drawOval(color = Color(0xFF81C784).copy(alpha = alphaMul), topLeft = Offset(lx - 7f * u, ly - 4.5f * u), size = Size(14f * u, 9f * u))
            drawOval(color = ink, topLeft = Offset(lx - 7f * u, ly - 4.5f * u), size = Size(14f * u, 9f * u), style = stroke)
        }
    }
}

/**
 * ====================================================================================
 * 1. GOLDEN PUPPY SHEET MODEL (Image 2)
 * Fixed per user request:
 * - EarShape (처진 귀 / 쫑긋 귀 / 접힌 귀) applies clearly to both Front Sitting and Side Profile poses!
 * - TailShape (긴 꼬리 / 짧은 꼬리 / 통통 꼬리) applies clearly to both Front Sitting and Side Profile poses!
 * - SpotPatternCount (0..3) renders visible warm caramel-brown spots on body & head!
 * - Odd-Eye (`customization.isOddEye`) renders a clear Sapphire Blue eye (`#2B78C5`) vs dark brown eye!
 * - Supports Lying Down on Cushion (`idleActionVariant == 4`), Eating (`5`), and Drinking (`6`).
 * ====================================================================================
 */
private fun DrawScope.drawGoldenPuppySheetModel(
    cx: Float,
    cy: Float,
    u: Float,
    customization: PetCustomization,
    furColor: Color,
    phase: Float,
    isWalking: Boolean,
    isBlinking: Boolean,
    isTappedReaction: Boolean,
    isScruffDragged: Boolean,
    facingDirection: Float,
    idleActionVariant: Int,
    alphaMul: Float
) {
    val outline = Color(0xFF1A130E).copy(alpha = alphaMul)
    val fill = furColor.copy(alpha = alphaMul)
    val spotColor = Color(0xFFB87844).copy(alpha = 0.85f * alphaMul)
    val leftEyeColor = outline
    val rightEyeColor = if (customization.isOddEye) Color(0xFF2376C7).copy(alpha = alphaMul) else outline
    val strokeW = 3.5f * u
    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val useFrontSittingPose = !isWalking && !isTappedReaction && !isScruffDragged && idleActionVariant == 0

    if (useFrontSittingPose) {
        val tailWag = sin(phase) * 10f
        // Tail on right hip respecting TailShape (LONG / STUBBY / PLUMP_GECKO)
        rotate(degrees = tailWag, pivot = Offset(cx + 15f * u, cy + 25f * u)) {
            val tailPath = Path().apply {
                when (customization.tailShape) {
                    TailShape.LONG -> {
                        moveTo(cx + 15f * u, cy + 26f * u)
                        cubicTo(cx + 31f * u, cy + 20f * u, cx + 33f * u, cy + 3f * u, cx + 25f * u, cy + 3f * u)
                        cubicTo(cx + 19f * u, cy + 8f * u, cx + 18f * u, cy + 18f * u, cx + 13f * u, cy + 21f * u)
                    }
                    TailShape.STUBBY -> {
                        moveTo(cx + 15f * u, cy + 26f * u)
                        cubicTo(cx + 22f * u, cy + 24f * u, cx + 23f * u, cy + 16f * u, cx + 18f * u, cy + 16f * u)
                        cubicTo(cx + 15f * u, cy + 17f * u, cx + 14f * u, cy + 20f * u, cx + 13f * u, cy + 22f * u)
                    }
                    TailShape.PLUMP_GECKO -> {
                        moveTo(cx + 15f * u, cy + 27f * u)
                        cubicTo(cx + 32f * u, cy + 26f * u, cx + 34f * u, cy + 8f * u, cx + 23f * u, cy + 7f * u)
                        cubicTo(cx + 14f * u, cy + 8f * u, cx + 15f * u, cy + 18f * u, cx + 13f * u, cy + 21f * u)
                    }
                }
                close()
            }
            drawPath(tailPath, color = fill)
            drawPath(tailPath, color = outline, style = stroke)
        }

        // Hind haunches
        val leftHaunch = Path().apply {
            moveTo(cx - 14f * u, cy + 11f * u)
            cubicTo(cx - 24f * u, cy + 14f * u, cx - 23f * u, cy + 31f * u, cx - 18f * u, cy + 33f * u)
            cubicTo(cx - 25f * u, cy + 34f * u, cx - 24f * u, cy + 40f * u, cx - 12f * u, cy + 39f * u)
            close()
        }
        val rightHaunch = Path().apply {
            moveTo(cx + 14f * u, cy + 11f * u)
            cubicTo(cx + 24f * u, cy + 14f * u, cx + 23f * u, cy + 31f * u, cx + 18f * u, cy + 33f * u)
            cubicTo(cx + 25f * u, cy + 34f * u, cx + 24f * u, cy + 40f * u, cx + 12f * u, cy + 39f * u)
            close()
        }
        drawPath(leftHaunch, color = fill)
        drawPath(leftHaunch, color = outline, style = stroke)
        drawPath(rightHaunch, color = fill)
        drawPath(rightHaunch, color = outline, style = stroke)

        // Chest & Front Sitting Legs
        val chestPath = Path().apply {
            moveTo(cx - 12f * u, cy - 6f * u)
            cubicTo(cx - 18f * u, cy + 6f * u, cx - 17f * u, cy + 25f * u, cx - 15f * u, cy + 37f * u)
            quadraticBezierTo(cx - 8f * u, cy + 41f * u, cx - 2f * u, cy + 38f * u)
            lineTo(cx, cy + 20f * u)
            lineTo(cx + 2f * u, cy + 38f * u)
            quadraticBezierTo(cx + 8f * u, cy + 41f * u, cx + 15f * u, cy + 37f * u)
            cubicTo(cx + 17f * u, cy + 25f * u, cx + 18f * u, cy + 6f * u, cx + 12f * u, cy - 6f * u)
            close()
        }
        drawPath(chestPath, color = fill)

        // Spot Patterns on Chest/Body (1..3)
        if (customization.spotPatternCount >= 1) {
            drawOval(color = spotColor, topLeft = Offset(cx - 11f * u, cy + 4f * u), size = Size(9.5f * u, 7.5f * u))
        }
        if (customization.spotPatternCount >= 2) {
            drawOval(color = spotColor, topLeft = Offset(cx + 3f * u, cy + 9f * u), size = Size(8.5f * u, 7.0f * u))
        }

        drawPath(chestPath, color = outline, style = stroke)
        drawLine(color = outline, start = Offset(cx - 7.5f * u, cy + 13f * u), end = Offset(cx - 8.5f * u, cy + 36f * u), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx + 7.5f * u, cy + 13f * u), end = Offset(cx + 8.5f * u, cy + 36f * u), strokeWidth = strokeW, cap = StrokeCap.Round)

        // Front Head & Ears respecting EarShape (FLOPPY / POINTED / FOLDED)
        val headY = cy - 17f * u
        when (customization.earShape) {
            EarShape.FLOPPY -> {
                val leftEar = Path().apply {
                    moveTo(cx - 12f * u, headY - 12f * u)
                    cubicTo(cx - 26f * u, headY - 8f * u, cx - 29f * u, headY + 10f * u, cx - 20f * u, headY + 13f * u)
                    cubicTo(cx - 14f * u, headY + 14f * u, cx - 12f * u, headY + 4f * u, cx - 13f * u, headY - 3f * u)
                }
                val rightEar = Path().apply {
                    moveTo(cx + 12f * u, headY - 12f * u)
                    cubicTo(cx + 26f * u, headY - 8f * u, cx + 29f * u, headY + 10f * u, cx + 20f * u, headY + 13f * u)
                    cubicTo(cx + 14f * u, headY + 14f * u, cx + 12f * u, headY + 4f * u, cx + 13f * u, headY - 3f * u)
                }
                drawPath(leftEar, color = fill)
                drawPath(leftEar, color = outline, style = stroke)
                drawPath(rightEar, color = fill)
                drawPath(rightEar, color = outline, style = stroke)
            }
            EarShape.POINTED -> {
                val leftEar = Path().apply {
                    moveTo(cx - 14f * u, headY - 6f * u)
                    lineTo(cx - 22f * u, headY - 26f * u)
                    lineTo(cx - 4f * u, headY - 13f * u)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + 14f * u, headY - 6f * u)
                    lineTo(cx + 22f * u, headY - 26f * u)
                    lineTo(cx + 4f * u, headY - 13f * u)
                    close()
                }
                drawPath(leftEar, color = fill)
                drawPath(leftEar, color = outline, style = stroke)
                drawPath(rightEar, color = fill)
                drawPath(rightEar, color = outline, style = stroke)
            }
            EarShape.FOLDED -> {
                val leftEar = Path().apply {
                    moveTo(cx - 11f * u, headY - 11f * u)
                    quadraticBezierTo(cx - 26f * u, headY - 19f * u, cx - 25f * u, headY - 4f * u)
                    quadraticBezierTo(cx - 19f * u, headY - 2f * u, cx - 13f * u, headY - 6f * u)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + 11f * u, headY - 11f * u)
                    quadraticBezierTo(cx + 26f * u, headY - 19f * u, cx + 25f * u, headY - 4f * u)
                    quadraticBezierTo(cx + 19f * u, headY - 2f * u, cx + 13f * u, headY - 6f * u)
                    close()
                }
                drawPath(leftEar, color = fill)
                drawPath(leftEar, color = outline, style = stroke)
                drawPath(rightEar, color = fill)
                drawPath(rightEar, color = outline, style = stroke)
            }
        }

        val headOval = Path().apply {
            moveTo(cx - 14f * u, headY + 5f * u)
            cubicTo(cx - 17f * u, headY - 14f * u, cx + 17f * u, headY - 14f * u, cx + 14f * u, headY + 5f * u)
            cubicTo(cx + 13f * u, headY + 15f * u, cx - 13f * u, headY + 15f * u, cx - 14f * u, headY + 5f * u)
            close()
        }
        drawPath(headOval, color = fill)
        if (customization.spotPatternCount >= 3) {
            drawOval(color = spotColor, topLeft = Offset(cx - 11f * u, headY - 9f * u), size = Size(9f * u, 8f * u))
        }
        drawPath(headOval, color = outline, style = stroke)

        // Eyes (supports Odd-Eye with sapphire blue ring & highlight!)
        if (isBlinking) {
            drawLine(color = outline, start = Offset(cx - 8f * u, headY - 1f * u), end = Offset(cx - 4f * u, headY - 1f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
            drawLine(color = outline, start = Offset(cx + 4f * u, headY - 1f * u), end = Offset(cx + 8f * u, headY - 1f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
        } else {
            drawCircle(color = leftEyeColor, radius = 2.8f * u, center = Offset(cx - 6f * u, headY - 1f * u))
            drawCircle(color = rightEyeColor, radius = 2.8f * u, center = Offset(cx + 6f * u, headY - 1f * u))
            if (customization.isOddEye) {
                drawCircle(color = Color(0xFF74B9FF).copy(alpha = alphaMul), radius = 1.2f * u, center = Offset(cx + 5.5f * u, headY - 1.5f * u))
            }
        }
        drawOval(color = outline, topLeft = Offset(cx - 4.2f * u, headY + 4.0f * u), size = Size(8.4f * u, 5.2f * u))
        return
    }

    // SIDE-PROFILE POSES (Walking, Barking, Sniffing, Lying on Cushion (4), Eating (5), Drinking (6))
    val dir = if (facingDirection >= 0f) 1f else -1f
    val isLyingOnCushion = idleActionVariant == 4
    val isEatingBowl = idleActionVariant == 5
    val isDrinkingWater = idleActionVariant == 6
    val isBarkingPose = isTappedReaction || idleActionVariant == 2
    val isSniffingUpPose = idleActionVariant == 3 || idleActionVariant == 1

    val bobY = when {
        isLyingOnCushion -> 11f * u // Low cozy posture on cushion
        isWalking -> abs(sin(phase * 2f)) * -3.2f * u
        else -> 0f
    }

    withTransform({
        scale(scaleX = dir, scaleY = 1f, pivot = Offset(cx, cy))
    }) {
        val by = cy + bobY
        val stride = if (isWalking) sin(phase * 2f) * 9.5f * u else if (isScruffDragged) 3f * u else 0f

        // 1. Legs (tucked horizontally when lying down on cushion!)
        val farFill = Color(
            red = (fill.red * 0.94f).coerceIn(0f, 1f),
            green = (fill.green * 0.92f).coerceIn(0f, 1f),
            blue = (fill.blue * 0.88f).coerceIn(0f, 1f),
            alpha = alphaMul
        )
        if (!isLyingOnCushion) {
            drawSideDogLeg(cx - 18f * u, by + 11f * u, cx - 14f * u - stride * 0.8f, by + 33f * u, farFill, outline, stroke, u)
            drawSideDogLeg(cx + 8f * u, by + 11f * u, cx + 7f * u + stride * 0.8f, by + 33f * u, farFill, outline, stroke, u)
            drawSideDogLeg(cx - 22f * u, by + 9f * u, cx - 25f * u + stride, by + 34f * u, fill, outline, stroke, u)
            drawSideDogLeg(cx + 14f * u, by + 9f * u, cx + 21f * u - stride, by + 34f * u, fill, outline, stroke, u)
        } else {
            // Stretched-out resting paws on cushion
            drawRoundRect(color = fill, topLeft = Offset(cx - 30f * u, by + 8f * u), size = Size(18f * u, 8f * u), cornerRadius = CornerRadius(4f * u, 4f * u))
            drawRoundRect(color = outline, topLeft = Offset(cx - 30f * u, by + 8f * u), size = Size(18f * u, 8f * u), cornerRadius = CornerRadius(4f * u, 4f * u), style = stroke)
            drawRoundRect(color = fill, topLeft = Offset(cx + 12f * u, by + 8f * u), size = Size(19f * u, 8f * u), cornerRadius = CornerRadius(4f * u, 4f * u))
            drawRoundRect(color = outline, topLeft = Offset(cx + 12f * u, by + 8f * u), size = Size(19f * u, 8f * u), cornerRadius = CornerRadius(4f * u, 4f * u), style = stroke)
        }

        // 2. Side Tail respecting TailShape (LONG / STUBBY / PLUMP_GECKO)
        val tailWag = sin(phase * 3f) * 12f
        rotate(degrees = tailWag, pivot = Offset(cx - 23f * u, by - 2f * u)) {
            val tailPath = Path().apply {
                when (customization.tailShape) {
                    TailShape.LONG -> {
                        moveTo(cx - 21f * u, by - 1f * u)
                        cubicTo(cx - 36f * u, by - 9f * u, cx - 37f * u, by - 27f * u, cx - 28f * u, by - 25f * u)
                        cubicTo(cx - 23f * u, by - 18f * u, cx - 23f * u, by - 8f * u, cx - 17f * u, by - 5f * u)
                    }
                    TailShape.STUBBY -> {
                        moveTo(cx - 21f * u, by - 1f * u)
                        cubicTo(cx - 29f * u, by - 5f * u, cx - 29f * u, by - 14f * u, cx - 23f * u, by - 13f * u)
                        cubicTo(cx - 20f * u, by - 10f * u, cx - 20f * u, by - 6f * u, cx - 17f * u, by - 5f * u)
                    }
                    TailShape.PLUMP_GECKO -> {
                        moveTo(cx - 21f * u, by + 1f * u)
                        cubicTo(cx - 38f * u, by - 6f * u, cx - 39f * u, by - 23f * u, cx - 27f * u, by - 23f * u)
                        cubicTo(cx - 18f * u, by - 18f * u, cx - 20f * u, by - 8f * u, cx - 17f * u, by - 5f * u)
                    }
                }
                close()
            }
            drawPath(tailPath, color = fill)
            drawPath(tailPath, color = outline, style = stroke)
        }

        // 3. Side Torso + Spot Patterns
        val torsoPath = Path().apply {
            moveTo(cx - 23f * u, by - 2f * u)
            quadraticBezierTo(cx - 6f * u, by - 6f * u, cx + 11f * u, by - 5f * u)
            quadraticBezierTo(cx + 22f * u, by + 4f * u, cx + 17f * u, by + 14f * u)
            quadraticBezierTo(cx - 4f * u, by + 15f * u, cx - 22f * u, by + 13f * u)
            quadraticBezierTo(cx - 28f * u, by + 6f * u, cx - 23f * u, by - 2f * u)
            close()
        }
        drawPath(torsoPath, color = fill)
        if (customization.spotPatternCount >= 1) {
            drawOval(color = spotColor, topLeft = Offset(cx - 16f * u, by - 2f * u), size = Size(12f * u, 9f * u))
        }
        if (customization.spotPatternCount >= 2) {
            drawOval(color = spotColor, topLeft = Offset(cx - 1f * u, by + 1f * u), size = Size(10f * u, 8f * u))
        }
        drawPath(torsoPath, color = outline, style = stroke)

        // 4. Side Head pitching down for Eating/Drinking or up for Barking/Sniffing
        val headPitchDeg = when {
            isEatingBowl || isDrinkingWater -> 32f + sin(phase * 4f) * 8f // Dips head into bowl!
            isLyingOnCushion -> 14f
            isBarkingPose -> -28f
            isSniffingUpPose -> -34f
            else -> -5f
        }
        val neckPivot = Offset(cx + 14f * u, by - 6f * u)
        rotate(degrees = headPitchDeg, pivot = neckPivot) {
            val headPath = Path().apply {
                moveTo(cx + 6f * u, by - 5f * u)
                cubicTo(cx + 5f * u, by - 22f * u, cx + 16f * u, by - 28f * u, cx + 24f * u, by - 22f * u)
                lineTo(cx + 35f * u, by - 20f * u)
                if (isBarkingPose || isDrinkingWater) {
                    quadraticBezierTo(cx + 38f * u, by - 16f * u, cx + 31f * u, by - 13f * u)
                    lineTo(cx + 36f * u, by - 10f * u)
                    quadraticBezierTo(cx + 32f * u, by - 5f * u, cx + 20f * u, by - 5f * u)
                } else {
                    cubicTo(cx + 39f * u, by - 17f * u, cx + 37f * u, by - 8f * u, cx + 23f * u, by - 8f * u)
                }
                lineTo(cx + 16f * u, by + 3f * u)
                close()
            }
            drawPath(headPath, color = fill)
            if (customization.spotPatternCount >= 3) {
                drawCircle(color = spotColor, radius = 4.5f * u, center = Offset(cx + 16f * u, by - 20f * u))
            }
            drawPath(headPath, color = outline, style = stroke)

            // Pink lapping tongue when drinking water
            if (isDrinkingWater) {
                drawOval(color = Color(0xFFFF859D), topLeft = Offset(cx + 33f * u, by - 13f * u), size = Size(6.5f * u, 3.5f * u))
            }

            // Nose
            drawOval(color = outline, topLeft = Offset(cx + 31.5f * u, by - 20.5f * u), size = Size(5.5f * u, 4.0f * u))

            // Eye (shows Sapphire Blue when Odd-Eye is enabled, or closed when sleeping on cushion)
            if (isBlinking || isLyingOnCushion) {
                drawLine(color = outline, start = Offset(cx + 21f * u, by - 18f * u), end = Offset(cx + 25f * u, by - 18f * u), strokeWidth = 2.4f * u, cap = StrokeCap.Round)
            } else {
                drawCircle(color = rightEyeColor, radius = 2.6f * u, center = Offset(cx + 23f * u, by - 18.2f * u))
                if (customization.isOddEye) {
                    drawCircle(color = Color(0xFF74B9FF).copy(alpha = alphaMul), radius = 1.1f * u, center = Offset(cx + 22.5f * u, by - 18.6f * u))
                }
            }

            // Side Ear respecting EarShape (FLOPPY / POINTED / FOLDED)
            when (customization.earShape) {
                EarShape.FLOPPY -> {
                    val earPath = Path().apply {
                        moveTo(cx + 12f * u, by - 18f * u)
                        cubicTo(cx + 3f * u, by - 10f * u, cx + 4f * u, by + 1f * u, cx + 13f * u, by + 1f * u)
                        cubicTo(cx + 20f * u, by + 1f * u, cx + 20f * u, by - 9f * u, cx + 18f * u, by - 15f * u)
                    }
                    drawPath(earPath, color = fill)
                    drawPath(earPath, color = outline, style = stroke)
                }
                EarShape.POINTED -> {
                    val earPath = Path().apply {
                        moveTo(cx + 9f * u, by - 21f * u)
                        lineTo(cx + 13f * u, by - 36f * u)
                        lineTo(cx + 21f * u, by - 23f * u)
                        close()
                    }
                    drawPath(earPath, color = fill)
                    drawPath(earPath, color = outline, style = stroke)
                }
                EarShape.FOLDED -> {
                    val earPath = Path().apply {
                        moveTo(cx + 10f * u, by - 22f * u)
                        quadraticBezierTo(cx + 4f * u, by - 30f * u, cx + 18f * u, by - 28f * u)
                        quadraticBezierTo(cx + 22f * u, by - 24f * u, cx + 17f * u, by - 19f * u)
                        close()
                    }
                    drawPath(earPath, color = fill)
                    drawPath(earPath, color = outline, style = stroke)
                }
            }

            if (isBarkingPose) {
                drawLine(color = outline, start = Offset(cx + 41f * u, by - 18f * u), end = Offset(cx + 48f * u, by - 23f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
                drawLine(color = outline, start = Offset(cx + 42f * u, by - 14f * u), end = Offset(cx + 50f * u, by - 15f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
                drawLine(color = outline, start = Offset(cx + 41f * u, by - 10f * u), end = Offset(cx + 48f * u, by - 8f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
            }
        }

        if (isWalking) {
            drawMotionDoubleArc(center = Offset(cx - 35f * u, by + 15f * u), u = u, color = outline)
        } else if (isSniffingUpPose) {
            drawMotionDoubleArc(center = Offset(cx + 38f * u, by - 26f * u), u = u, color = outline)
        }
    }
}

private fun DrawScope.drawSideDogLeg(
    topX: Float,
    topY: Float,
    footX: Float,
    footY: Float,
    fill: Color,
    outline: Color,
    stroke: Stroke,
    u: Float
) {
    val path = Path().apply {
        moveTo(topX - 4.5f * u, topY)
        lineTo(footX - 4.5f * u, footY - 4f * u)
        quadraticBezierTo(footX - 4.5f * u, footY, footX + 1.5f * u, footY)
        quadraticBezierTo(footX + 6.5f * u, footY, footX + 5.5f * u, footY - 4.5f * u)
        lineTo(topX + 4.5f * u, topY)
        close()
    }
    drawPath(path, color = fill)
    drawPath(path, color = outline, style = stroke)
}

/**
 * ====================================================================================
 * 2. SIAMESE CAT SHEET MODEL (Images 3, 4, 5)
 * Fixed per user request:
 * - EarShape (처진 귀 / 쫑긋 귀 / 접힌 귀) & TailShape (긴 꼬리 / 짧은 꼬리 / 통통 꼬리) apply to all Cat poses!
 * - SpotPatternCount (0..3) renders cute seal-brown spots on the Siamese cat's back/belly!
 * - Odd-Eye (`customization.isOddEye`) renders a clear Sapphire Blue eye!
 * - Grooming pose (`idleActionVariant == 1`) works reliably in Customizer ("특기 모션 1") and Mini Room!
 * - Object action poses: Lying on cushion (`4`), Eating (`5`), Drinking (`6`).
 * ====================================================================================
 */
private fun DrawScope.drawSiameseCatSheetModel(
    cx: Float,
    cy: Float,
    u: Float,
    customization: PetCustomization,
    furColor: Color,
    phase: Float,
    isWalking: Boolean,
    isBlinking: Boolean,
    isTappedReaction: Boolean,
    isScruffDragged: Boolean,
    facingDirection: Float,
    idleActionVariant: Int,
    alphaMul: Float
) {
    val outline = Color(0xFF251812).copy(alpha = alphaMul)
    val creamBody = furColor.copy(alpha = alphaMul)
    val sealBrown = Color(0xFF6B5344).copy(alpha = alphaMul)
    val softBrownFade = Color(0x997B6252).copy(alpha = 0.65f * alphaMul)
    val rightEyeColor = if (customization.isOddEye) Color(0xFF2376C7).copy(alpha = alphaMul) else outline
    val strokeW = 3.6f * u
    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val isLyingOnCushion = !isWalking && idleActionVariant == 4
    val isEatingBowl = !isWalking && idleActionVariant == 5
    val isDrinkingWater = !isWalking && idleActionVariant == 6
    val isMeowingPose = !isWalking && (idleActionVariant == 2 || isTappedReaction)

    // 1. SIDE-PROFILE POSES (Walking, Meowing Up, Lying on Cushion, Eating, Drinking)
    if (isWalking || isMeowingPose || isLyingOnCushion || isEatingBowl || isDrinkingWater) {
        val dir = if (facingDirection >= 0f) 1f else -1f
        val bobY = when {
            isLyingOnCushion -> 11f * u
            isWalking -> abs(sin(phase * 2f)) * -2.8f * u
            else -> 0f
        }

        withTransform({
            scale(scaleX = dir, scaleY = 1f, pivot = Offset(cx, cy))
        }) {
            val by = cy + bobY
            val stride = if (isWalking) sin(phase * 2f) * 9.0f * u else 0f

            // Upright Curved Seal-Brown Tail respecting TailShape (LONG / STUBBY / PLUMP_GECKO)
            val tailSway = sin(phase * 2f) * 8f
            rotate(degrees = tailSway, pivot = Offset(cx - 21f * u, by + 2f * u)) {
                val tailPath = Path().apply {
                    when (customization.tailShape) {
                        TailShape.LONG -> {
                            moveTo(cx - 20f * u, by + 3f * u)
                            cubicTo(cx - 33f * u, by - 5f * u, cx - 33f * u, by - 27f * u, cx - 23f * u, by - 25f * u)
                            cubicTo(cx - 18f * u, by - 22f * u, cx - 20f * u, by - 6f * u, cx - 15f * u, by - 1f * u)
                        }
                        TailShape.STUBBY -> {
                            moveTo(cx - 20f * u, by + 3f * u)
                            cubicTo(cx - 28f * u, by - 1f * u, cx - 28f * u, by - 13f * u, cx - 22f * u, by - 12f * u)
                            cubicTo(cx - 18f * u, by - 11f * u, cx - 18f * u, by - 4f * u, cx - 15f * u, by - 1f * u)
                        }
                        TailShape.PLUMP_GECKO -> {
                            moveTo(cx - 20f * u, by + 4f * u)
                            cubicTo(cx - 36f * u, by - 4f * u, cx - 37f * u, by - 24f * u, cx - 24f * u, by - 24f * u)
                            cubicTo(cx - 15f * u, by - 21f * u, cx - 17f * u, by - 6f * u, cx - 15f * u, by - 1f * u)
                        }
                    }
                    close()
                }
                drawPath(tailPath, color = sealBrown)
                drawPath(tailPath, color = outline, style = stroke)
            }

            if (!isLyingOnCushion) {
                drawSiameseSideLeg(cx - 16f * u, by + 11f * u, cx - 12f * u - stride * 0.8f, by + 33f * u, creamBody, sealBrown, outline, stroke, u)
                drawSiameseSideLeg(cx + 9f * u, by + 11f * u, cx + 8f * u + stride * 0.8f, by + 33f * u, creamBody, sealBrown, outline, stroke, u)
                drawSiameseSideLeg(cx - 21f * u, by + 10f * u, cx - 24f * u + stride, by + 34f * u, creamBody, sealBrown, outline, stroke, u)
                drawSiameseSideLeg(cx + 15f * u, by + 10f * u, cx + 22f * u - stride, by + 34f * u, creamBody, sealBrown, outline, stroke, u)
            } else {
                // Tucked loaf paws when lying on cushion
                drawRoundRect(color = sealBrown, topLeft = Offset(cx - 27f * u, by + 8f * u), size = Size(16f * u, 7.5f * u), cornerRadius = CornerRadius(4f * u, 4f * u))
                drawRoundRect(color = outline, topLeft = Offset(cx - 27f * u, by + 8f * u), size = Size(16f * u, 7.5f * u), cornerRadius = CornerRadius(4f * u, 4f * u), style = stroke)
                drawRoundRect(color = sealBrown, topLeft = Offset(cx + 12f * u, by + 8f * u), size = Size(17f * u, 7.5f * u), cornerRadius = CornerRadius(4f * u, 4f * u))
                drawRoundRect(color = outline, topLeft = Offset(cx + 12f * u, by + 8f * u), size = Size(17f * u, 7.5f * u), cornerRadius = CornerRadius(4f * u, 4f * u), style = stroke)
            }

            // Sleek Siamese Cat Torso + Spot Patterns
            val torso = Path().apply {
                moveTo(cx - 21f * u, by + 1f * u)
                quadraticBezierTo(cx - 4f * u, by - 4f * u, cx + 13f * u, by - 3f * u)
                quadraticBezierTo(cx + 22f * u, by + 6f * u, cx + 17f * u, by + 15f * u)
                quadraticBezierTo(cx - 3f * u, by + 15f * u, cx - 21f * u, by + 14f * u)
                close()
            }
            drawPath(torso, color = creamBody)
            if (customization.spotPatternCount >= 1) {
                drawOval(color = softBrownFade, topLeft = Offset(cx - 15f * u, by + 1f * u), size = Size(11f * u, 8f * u))
            }
            if (customization.spotPatternCount >= 2) {
                drawOval(color = softBrownFade, topLeft = Offset(cx - 1f * u, by + 3f * u), size = Size(9.5f * u, 7.5f * u))
            }
            drawPath(torso, color = outline, style = stroke)

            // Side-Profile Siamese Head
            val headPitch = when {
                isEatingBowl || isDrinkingWater -> 30f + sin(phase * 4f) * 7f
                isLyingOnCushion -> 12f
                isMeowingPose -> -26f
                else -> 0f
            }
            rotate(degrees = headPitch, pivot = Offset(cx + 15f * u, by - 4f * u)) {
                val headPath = Path().apply {
                    moveTo(cx + 8f * u, by - 5f * u)
                    cubicTo(cx + 6f * u, by - 22f * u, cx + 20f * u, by - 27f * u, cx + 29f * u, by - 20f * u)
                    cubicTo(cx + 36f * u, by - 16f * u, cx + 35f * u, by - 5f * u, cx + 24f * u, by - 3f * u)
                    lineTo(cx + 16f * u, by + 4f * u)
                    close()
                }
                drawPath(headPath, color = creamBody)

                if (customization.spotPatternCount >= 3) {
                    drawCircle(color = softBrownFade, radius = 4.2f * u, center = Offset(cx + 15f * u, by - 16f * u))
                }

                // Soft airbrushed Seal-Brown Face Mask
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(sealBrown, softBrownFade, Color.Transparent),
                        center = Offset(cx + 28f * u, by - 12f * u),
                        radius = 12f * u
                    ),
                    radius = 12f * u,
                    center = Offset(cx + 28f * u, by - 12f * u)
                )
                drawPath(headPath, color = outline, style = stroke)

                // Side Ears respecting EarShape (POINTED / FOLDED / FLOPPY)
                when (customization.earShape) {
                    EarShape.POINTED -> {
                        val frontEar = Path().apply {
                            moveTo(cx + 10f * u, by - 19f * u)
                            lineTo(cx + 15f * u, by - 32f * u)
                            lineTo(cx + 22f * u, by - 22f * u)
                            close()
                        }
                        drawPath(frontEar, color = sealBrown)
                        drawPath(frontEar, color = outline, style = stroke)
                    }
                    EarShape.FOLDED -> {
                        val foldEar = Path().apply {
                            moveTo(cx + 10f * u, by - 20f * u)
                            quadraticBezierTo(cx + 16f * u, by - 29f * u, cx + 25f * u, by - 24f * u)
                            quadraticBezierTo(cx + 22f * u, by - 19f * u, cx + 15f * u, by - 19f * u)
                            close()
                        }
                        drawPath(foldEar, color = sealBrown)
                        drawPath(foldEar, color = outline, style = stroke)
                    }
                    EarShape.FLOPPY -> {
                        val flopEar = Path().apply {
                            moveTo(cx + 11f * u, by - 18f * u)
                            cubicTo(cx + 4f * u, by - 12f * u, cx + 5f * u, by - 2f * u, cx + 13f * u, by - 3f * u)
                            cubicTo(cx + 18f * u, by - 4f * u, cx + 18f * u, by - 12f * u, cx + 17f * u, by - 17f * u)
                            close()
                        }
                        drawPath(flopEar, color = sealBrown)
                        drawPath(flopEar, color = outline, style = stroke)
                    }
                }

                // Side Eye (closed when sleeping on cushion, Sapphire Blue if Odd-Eye)
                if (isBlinking || isLyingOnCushion) {
                    drawLine(color = outline, start = Offset(cx + 23f * u, by - 15f * u), end = Offset(cx + 27f * u, by - 15f * u), strokeWidth = 2.4f * u, cap = StrokeCap.Round)
                } else {
                    drawCircle(color = rightEyeColor, radius = 2.5f * u, center = Offset(cx + 25f * u, by - 15f * u))
                    if (customization.isOddEye) {
                        drawCircle(color = Color(0xFF74B9FF).copy(alpha = alphaMul), radius = 1.0f * u, center = Offset(cx + 24.5f * u, by - 15.5f * u))
                    }
                }
                drawCircle(color = outline, radius = 1.6f * u, center = Offset(cx + 32.5f * u, by - 14f * u))
                drawLine(color = outline, start = Offset(cx + 17f * u, by - 11f * u), end = Offset(cx + 21f * u, by - 10f * u), strokeWidth = 2.2f * u, cap = StrokeCap.Round)
                drawLine(color = outline, start = Offset(cx + 16.5f * u, by - 8f * u), end = Offset(cx + 20.5f * u, by - 6.8f * u), strokeWidth = 2.2f * u, cap = StrokeCap.Round)

                if (isMeowingPose) {
                    drawMotionDoubleArc(center = Offset(cx + 42f * u, by - 16f * u), u = u, color = outline, flipRight = true)
                }
            }

            if (isWalking) {
                drawMotionDoubleArc(center = Offset(cx - 34f * u, by + 20f * u), u = u, color = outline)
            }
        }
        return
    }

    // 2. GROOMING PAW POSE (Image 3 — "특기 모션 1" in Customizer & Grooming Idle in Mini Room!)
    if (idleActionVariant == 1) {
        drawCatSittingTail(cx, cy, u, customization.tailShape, sealBrown, outline, stroke, sin(phase) * 6f)

        val bodyPath = Path().apply {
            moveTo(cx - 12f * u, cy - 4f * u)
            cubicTo(cx - 22f * u, cy + 10f * u, cx - 22f * u, cy + 32f * u, cx - 14f * u, cy + 37f * u)
            quadraticBezierTo(cx, cy + 40f * u, cx + 16f * u, cy + 36f * u)
            cubicTo(cx + 24f * u, cy + 30f * u, cx + 20f * u, cy + 6f * u, cx + 11f * u, cy - 5f * u)
            close()
        }
        drawPath(bodyPath, color = creamBody)
        if (customization.spotPatternCount >= 1) {
            drawOval(color = softBrownFade, topLeft = Offset(cx + 2f * u, cy + 6f * u), size = Size(10f * u, 8f * u))
        }
        if (customization.spotPatternCount >= 2) {
            drawOval(color = softBrownFade, topLeft = Offset(cx - 14f * u, cy + 12f * u), size = Size(9f * u, 7f * u))
        }
        drawOval(
            brush = Brush.radialGradient(listOf(sealBrown, softBrownFade, Color.Transparent), center = Offset(cx - 3f * u, cy + 33f * u), radius = 16f * u),
            topLeft = Offset(cx - 19f * u, cy + 21f * u),
            size = Size(32f * u, 18f * u)
        )
        drawPath(bodyPath, color = outline, style = stroke)
        drawLine(color = outline, start = Offset(cx - 4f * u, cy + 10f * u), end = Offset(cx - 7f * u, cy + 37f * u), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx + 8f * u, cy + 15f * u), end = Offset(cx + 4f * u, cy + 37f * u), strokeWidth = strokeW, cap = StrokeCap.Round)

        val headY = cy - 16f * u
        drawCatFrontEars(cx, headY, u, customization.earShape, sealBrown, outline, stroke)

        drawOval(color = creamBody, topLeft = Offset(cx - 21f * u, headY - 15f * u), size = Size(42f * u, 32f * u))
        drawOval(
            brush = Brush.radialGradient(listOf(sealBrown, softBrownFade, Color.Transparent), center = Offset(cx - 2f * u, headY + 3f * u), radius = 13f * u),
            topLeft = Offset(cx - 15f * u, headY - 7f * u),
            size = Size(26f * u, 20f * u)
        )
        drawOval(color = outline, topLeft = Offset(cx - 21f * u, headY - 15f * u), size = Size(42f * u, 32f * u), style = stroke)

        // Closed Happy Curved Eyes `︶` `︶` (Image 3)
        drawArc(
            color = outline, startAngle = 20f, sweepAngle = 140f, useCenter = false,
            topLeft = Offset(cx - 14f * u, headY - 5f * u), size = Size(7.5f * u, 4.5f * u),
            style = Stroke(width = 3.0f * u, cap = StrokeCap.Round)
        )
        drawArc(
            color = outline, startAngle = 20f, sweepAngle = 140f, useCenter = false,
            topLeft = Offset(cx + 3.5f * u, headY - 3.5f * u), size = Size(7.5f * u, 4.5f * u),
            style = Stroke(width = 3.0f * u, cap = StrokeCap.Round)
        )

        // Pink Tongue Licking Upward + Raised Seal-Brown Front Paw (Image 3!)
        drawOval(
            color = Color(0xFFF6A2A8).copy(alpha = alphaMul),
            topLeft = Offset(cx - 5.5f * u, headY + 3.5f * u),
            size = Size(5.5f * u, 7.5f * u)
        )
        drawOval(
            color = outline,
            topLeft = Offset(cx - 5.5f * u, headY + 3.5f * u),
            size = Size(5.5f * u, 7.5f * u),
            style = Stroke(width = 2.4f * u)
        )
        val mouthPath = Path().apply {
            moveTo(cx - 6.5f * u, headY + 2.5f * u)
            quadraticBezierTo(cx - 4.2f * u, headY + 5.2f * u, cx - 2.2f * u, headY + 2.5f * u)
            quadraticBezierTo(cx - 0.2f * u, headY + 5.2f * u, cx + 2.2f * u, headY + 2.5f * u)
        }
        drawPath(mouthPath, color = outline, style = Stroke(width = 2.6f * u, cap = StrokeCap.Round))

        val groomBob = sin(phase * 3f) * 1.8f * u
        val raisedPaw = Path().apply {
            moveTo(cx - 12f * u, headY + 19f * u + groomBob)
            cubicTo(cx - 22f * u, headY + 18f * u + groomBob, cx - 20f * u, headY + 6f * u + groomBob, cx - 8f * u, headY + 8f * u + groomBob)
            cubicTo(cx - 1f * u, headY + 9f * u + groomBob, cx - 1f * u, headY + 17f * u + groomBob, cx - 12f * u, headY + 19f * u + groomBob)
            close()
        }
        drawPath(raisedPaw, color = sealBrown)
        drawPath(raisedPaw, color = outline, style = stroke)

        drawLine(color = outline, start = Offset(cx - 27f * u, headY - 3f * u), end = Offset(cx - 18f * u, headY - 1f * u), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx - 28f * u, headY + 1.5f * u), end = Offset(cx - 18f * u, headY + 2f * u), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx + 15f * u, headY + 2f * u), end = Offset(cx + 25f * u, headY + 3f * u), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx + 15f * u, headY + 5.5f * u), end = Offset(cx + 25f * u, headY + 8f * u), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
        return
    }

    // 3. FRONT-FACING SITTING SIAMESE CAT POSE (Image 5 Left)
    drawCatSittingTail(cx, cy, u, customization.tailShape, sealBrown, outline, stroke, sin(phase) * 8f)

    val sitBody = Path().apply {
        moveTo(cx - 13f * u, cy - 4f * u)
        cubicTo(cx - 21f * u, cy + 12f * u, cx - 22f * u, cy + 32f * u, cx - 14f * u, cy + 38f * u)
        quadraticBezierTo(cx, cy + 40f * u, cx + 14f * u, cy + 38f * u)
        cubicTo(cx + 22f * u, cy + 32f * u, cx + 21f * u, cy + 12f * u, cx + 13f * u, cy - 4f * u)
        close()
    }
    drawPath(sitBody, color = creamBody)
    if (customization.spotPatternCount >= 1) {
        drawOval(color = softBrownFade, topLeft = Offset(cx - 13f * u, cy + 4f * u), size = Size(9.5f * u, 7.5f * u))
    }
    if (customization.spotPatternCount >= 2) {
        drawOval(color = softBrownFade, topLeft = Offset(cx + 4f * u, cy + 8f * u), size = Size(9.0f * u, 7.0f * u))
    }
    drawOval(
        brush = Brush.radialGradient(listOf(sealBrown, softBrownFade, Color.Transparent), center = Offset(cx, cy + 34f * u), radius = 19f * u),
        topLeft = Offset(cx - 19f * u, cy + 22f * u),
        size = Size(38f * u, 17f * u)
    )
    drawPath(sitBody, color = outline, style = stroke)

    drawLine(color = outline, start = Offset(cx - 5f * u, cy + 16f * u), end = Offset(cx - 4f * u, cy + 38f * u), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color = outline, start = Offset(cx + 5f * u, cy + 16f * u), end = Offset(cx + 4f * u, cy + 38f * u), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color = outline, start = Offset(cx - 12f * u, cy + 24f * u), end = Offset(cx - 10f * u, cy + 37f * u), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color = outline, start = Offset(cx + 12f * u, cy + 24f * u), end = Offset(cx + 10f * u, cy + 37f * u), strokeWidth = strokeW, cap = StrokeCap.Round)

    val headY = cy - 16f * u
    drawCatFrontEars(cx, headY, u, customization.earShape, sealBrown, outline, stroke)

    drawOval(color = creamBody, topLeft = Offset(cx - 20f * u, headY - 15f * u), size = Size(40f * u, 30f * u))
    if (customization.spotPatternCount >= 3) {
        drawOval(color = softBrownFade, topLeft = Offset(cx - 12f * u, headY - 12f * u), size = Size(8f * u, 6f * u))
    }
    drawOval(
        brush = Brush.radialGradient(listOf(sealBrown, softBrownFade, Color.Transparent), center = Offset(cx, headY + 1f * u), radius = 15f * u),
        topLeft = Offset(cx - 15f * u, headY - 8f * u),
        size = Size(30f * u, 19f * u)
    )
    drawOval(color = outline, topLeft = Offset(cx - 20f * u, headY - 15f * u), size = Size(40f * u, 30f * u), style = stroke)

    if (isBlinking) {
        drawLine(color = outline, start = Offset(cx - 10f * u, headY - 1f * u), end = Offset(cx - 5f * u, headY - 1f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx + 5f * u, headY - 1f * u), end = Offset(cx + 10f * u, headY - 1f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
    } else {
        drawCircle(color = outline, radius = 2.8f * u, center = Offset(cx - 7.5f * u, headY - 1f * u))
        drawCircle(color = rightEyeColor, radius = 2.8f * u, center = Offset(cx + 7.5f * u, headY - 1f * u))
        if (customization.isOddEye) {
            drawCircle(color = Color(0xFF74B9FF).copy(alpha = alphaMul), radius = 1.2f * u, center = Offset(cx + 7.0f * u, headY - 1.5f * u))
        }
    }

    drawOval(color = outline, topLeft = Offset(cx - 2.0f * u, headY + 0.5f * u), size = Size(4.0f * u, 2.5f * u))
    val wMouth = Path().apply {
        moveTo(cx - 4.2f * u, headY + 3.8f * u)
        quadraticBezierTo(cx - 2.1f * u, headY + 6.0f * u, cx, headY + 3.5f * u)
        quadraticBezierTo(cx + 2.1f * u, headY + 6.0f * u, cx + 4.2f * u, headY + 3.8f * u)
    }
    drawPath(wMouth, color = outline, style = Stroke(width = 2.5f * u, cap = StrokeCap.Round))

    for (w in -1..1) {
        val wy = headY + (w * 3.2f) * u
        drawLine(color = outline, start = Offset(cx - 25f * u, wy + w * 1.2f * u), end = Offset(cx - 17f * u, wy), strokeWidth = 2.4f * u, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx + 17f * u, wy), end = Offset(cx + 25f * u, wy + w * 1.2f * u), strokeWidth = 2.4f * u, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawCatFrontEars(
    cx: Float,
    headY: Float,
    u: Float,
    earShape: EarShape,
    sealBrown: Color,
    outline: Color,
    stroke: Stroke
) {
    when (earShape) {
        EarShape.POINTED -> {
            val leftEar = Path().apply {
                moveTo(cx - 18f * u, headY - 7f * u)
                lineTo(cx - 15f * u, headY - 25f * u)
                lineTo(cx - 4f * u, headY - 14f * u)
                close()
            }
            val rightEar = Path().apply {
                moveTo(cx + 18f * u, headY - 7f * u)
                lineTo(cx + 15f * u, headY - 25f * u)
                lineTo(cx + 4f * u, headY - 14f * u)
                close()
            }
            drawPath(leftEar, color = sealBrown)
            drawPath(leftEar, color = outline, style = stroke)
            drawPath(rightEar, color = sealBrown)
            drawPath(rightEar, color = outline, style = stroke)
        }
        EarShape.FOLDED -> {
            val leftEar = Path().apply {
                moveTo(cx - 18f * u, headY - 6f * u)
                quadraticBezierTo(cx - 28f * u, headY - 19f * u, cx - 14f * u, headY - 19f * u)
                lineTo(cx - 6f * u, headY - 13f * u)
                close()
            }
            val rightEar = Path().apply {
                moveTo(cx + 18f * u, headY - 6f * u)
                quadraticBezierTo(cx + 28f * u, headY - 19f * u, cx + 14f * u, headY - 19f * u)
                lineTo(cx + 6f * u, headY - 13f * u)
                close()
            }
            drawPath(leftEar, color = sealBrown)
            drawPath(leftEar, color = outline, style = stroke)
            drawPath(rightEar, color = sealBrown)
            drawPath(rightEar, color = outline, style = stroke)
        }
        EarShape.FLOPPY -> {
            val leftEar = Path().apply {
                moveTo(cx - 17f * u, headY - 8f * u)
                cubicTo(cx - 30f * u, headY - 4f * u, cx - 31f * u, headY + 12f * u, cx - 22f * u, headY + 13f * u)
                cubicTo(cx - 16f * u, headY + 12f * u, cx - 15f * u, headY + 2f * u, cx - 16f * u, headY - 4f * u)
                close()
            }
            val rightEar = Path().apply {
                moveTo(cx + 17f * u, headY - 8f * u)
                cubicTo(cx + 30f * u, headY - 4f * u, cx + 31f * u, headY + 12f * u, cx + 22f * u, headY + 13f * u)
                cubicTo(cx + 16f * u, headY + 12f * u, cx + 15f * u, headY + 2f * u, cx + 16f * u, headY - 4f * u)
                close()
            }
            drawPath(leftEar, color = sealBrown)
            drawPath(leftEar, color = outline, style = stroke)
            drawPath(rightEar, color = sealBrown)
            drawPath(rightEar, color = outline, style = stroke)
        }
    }
}

private fun DrawScope.drawCatSittingTail(
    cx: Float,
    cy: Float,
    u: Float,
    tailShape: TailShape,
    sealBrown: Color,
    outline: Color,
    stroke: Stroke,
    tailSway: Float
) {
    rotate(degrees = tailSway, pivot = Offset(cx + 17f * u, cy + 28f * u)) {
        val tailPath = Path().apply {
            when (tailShape) {
                TailShape.LONG -> {
                    moveTo(cx + 16f * u, cy + 28f * u)
                    cubicTo(cx + 30f * u, cy + 26f * u, cx + 34f * u, cy + 4f * u, cx + 25f * u, cy + 4f * u)
                    cubicTo(cx + 19f * u, cy + 4f * u, cx + 21f * u, cy + 22f * u, cx + 15f * u, cy + 24f * u)
                }
                TailShape.STUBBY -> {
                    moveTo(cx + 16f * u, cy + 28f * u)
                    cubicTo(cx + 25f * u, cy + 28f * u, cx + 26f * u, cy + 17f * u, cx + 20f * u, cy + 17f * u)
                    cubicTo(cx + 16f * u, cy + 17f * u, cx + 16f * u, cy + 22f * u, cx + 15f * u, cy + 24f * u)
                }
                TailShape.PLUMP_GECKO -> {
                    moveTo(cx + 16f * u, cy + 29f * u)
                    cubicTo(cx + 36f * u, cy + 28f * u, cx + 38f * u, cy + 5f * u, cx + 25f * u, cy + 5f * u)
                    cubicTo(cx + 15f * u, cy + 6f * u, cx + 17f * u, cy + 20f * u, cx + 15f * u, cy + 23f * u)
                }
            }
            close()
        }
        drawPath(tailPath, color = sealBrown)
        drawPath(tailPath, color = outline, style = stroke)
    }
}

private fun DrawScope.drawSiameseSideLeg(
    topX: Float,
    topY: Float,
    footX: Float,
    footY: Float,
    cream: Color,
    brown: Color,
    outline: Color,
    stroke: Stroke,
    u: Float
) {
    val path = Path().apply {
        moveTo(topX - 4f * u, topY)
        lineTo(footX - 4f * u, footY - 4f * u)
        quadraticBezierTo(footX - 4f * u, footY, footX + 1.5f * u, footY)
        quadraticBezierTo(footX + 6f * u, footY, footX + 5f * u, footY - 4f * u)
        lineTo(topX + 4f * u, topY)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colors = listOf(cream, cream, brown),
            startY = topY,
            endY = footY
        )
    )
    drawPath(path, color = outline, style = stroke)
}

/**
 * ====================================================================================
 * 3. TOP-DOWN HARLEQUIN GECKO SHEET MODEL (Image 1)
 * Fixed per user request:
 * - Rotates by `geckoHeadingDeg` so when Gecko walks downward (`dy > 0`), its head faces downward!
 * - Removed default spot when `spotPatternCount == 0` (`0 until customization.spotPatternCount`).
 * ====================================================================================
 */
private fun DrawScope.drawTopDownGeckoSheetModel(
    cx: Float,
    cy: Float,
    u: Float,
    customization: PetCustomization,
    creamBase: Color,
    phase: Float,
    isWalking: Boolean,
    isBlinking: Boolean,
    isTappedReaction: Boolean,
    isScruffDragged: Boolean,
    isChargingBasking: Boolean,
    idleActionVariant: Int,
    geckoHeadingDeg: Float,
    alphaMul: Float
) {
    val outline = Color(0xFF18110D).copy(alpha = alphaMul)
    val cream = creamBase.copy(alpha = alphaMul)
    val patternBrown = Color(0xFF84583B).copy(alpha = alphaMul)
    val headDiamondTan = Color(0xFFB48962).copy(alpha = alphaMul)
    val iceBlueEye = Color(0xFFC4E0F2).copy(alpha = alphaMul)
    val strokeW = 3.2f * u
    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val isLickingPose = isTappedReaction || idleActionVariant == 2 || idleActionVariant == 1 || idleActionVariant == 6
    val sWave = if (isChargingBasking) 0f else sin(phase * (if (isWalking) 3f else 1.2f)) * (if (isWalking) 3.5f * u else 1.2f * u)
    val gait = if (isWalking && !isChargingBasking) sin(phase * 3f) * 4.5f * u else 0f
    // When charging basking, Gecko splays out its belly flat and wide (1.14x width) to soak up the warmth!
    val bellyFlatScaleX = if (isChargingBasking) 1.14f else 1.0f
    val limbSplayOut = if (isChargingBasking) 4.0f * u else 0f

    withTransform({
        rotate(degrees = geckoHeadingDeg, pivot = Offset(cx, cy))
        scale(scaleX = bellyFlatScaleX, scaleY = 1f, pivot = Offset(cx, cy))
    }) {
        // 1. 4 Splayed Gecko Limbs (splayed even wider flat when basking on charging port!)
        drawTopDownGeckoLimb(
            shoulder = Offset(cx - 11f * u, cy - 12f * u),
            elbow = Offset(cx - 21f * u - limbSplayOut, cy - 14f * u - gait),
            hand = Offset(cx - 24f * u - limbSplayOut, cy - 22f * u - gait),
            cream = cream, brown = patternBrown, outline = outline, stroke = stroke,
            baseAngleDeg = -125f, u = u
        )
        drawTopDownGeckoLimb(
            shoulder = Offset(cx + 11f * u, cy - 10f * u),
            elbow = Offset(cx + 20f * u + limbSplayOut, cy - 8f * u + gait),
            hand = Offset(cx + 25f * u + limbSplayOut, cy - 12f * u + gait),
            cream = cream, brown = patternBrown, outline = outline, stroke = stroke,
            baseAngleDeg = -20f, u = u
        )
        drawTopDownGeckoLimb(
            shoulder = Offset(cx - 10f * u, cy + 9f * u),
            elbow = Offset(cx - 20f * u - limbSplayOut, cy + 5f * u + gait),
            hand = Offset(cx - 25f * u - limbSplayOut, cy + 12f * u + gait),
            cream = cream, brown = patternBrown, outline = outline, stroke = stroke,
            baseAngleDeg = 155f, u = u
        )
        drawTopDownGeckoLimb(
            shoulder = Offset(cx + 10f * u, cy + 10f * u),
            elbow = Offset(cx + 20f * u + limbSplayOut, cy + 8f * u - gait),
            hand = Offset(cx + 24f * u + limbSplayOut, cy + 16f * u - gait),
            cream = cream, brown = patternBrown, outline = outline, stroke = stroke,
            baseAngleDeg = 45f, u = u
        )

        if (isWalking && !isChargingBasking) {
            drawMotionDoubleArc(center = Offset(cx - 34f * u, cy - 22f * u - gait), u = u, color = outline)
            drawMotionDoubleArc(center = Offset(cx + 34f * u, cy + 15f * u - gait), u = u, color = outline, flipRight = true)
        }

        // 2. Bulging Ice-Blue Lateral Eyes with Vertical Slit Pupils (closed peacefully when basking on charging port!)
        val leftEyeCenter = Offset(cx - 11.5f * u, cy - 29f * u)
        val rightEyeCenter = Offset(cx + 11.5f * u, cy - 29f * u)

        rotate(degrees = -22f, pivot = leftEyeCenter) {
            drawOval(color = iceBlueEye, topLeft = Offset(leftEyeCenter.x - 3.2f * u, leftEyeCenter.y - 4.8f * u), size = Size(6.4f * u, 9.6f * u))
            if (!isBlinking && idleActionVariant != 4 && !isChargingBasking) {
                drawOval(color = outline, topLeft = Offset(leftEyeCenter.x - 1.0f * u, leftEyeCenter.y - 3.2f * u), size = Size(2.0f * u, 6.4f * u))
            }
            drawOval(color = outline, topLeft = Offset(leftEyeCenter.x - 3.2f * u, leftEyeCenter.y - 4.8f * u), size = Size(6.4f * u, 9.6f * u), style = stroke)
        }
        rotate(degrees = 22f, pivot = rightEyeCenter) {
            drawOval(color = iceBlueEye, topLeft = Offset(rightEyeCenter.x - 3.2f * u, rightEyeCenter.y - 4.8f * u), size = Size(6.4f * u, 9.6f * u))
            if (!isBlinking && idleActionVariant != 4 && !isChargingBasking) {
                drawOval(color = outline, topLeft = Offset(rightEyeCenter.x - 1.0f * u, rightEyeCenter.y - 3.2f * u), size = Size(2.0f * u, 6.4f * u))
            }
            drawOval(color = outline, topLeft = Offset(rightEyeCenter.x - 3.2f * u, rightEyeCenter.y - 4.8f * u), size = Size(6.4f * u, 9.6f * u), style = stroke)
        }

        // 3. Pink Curled Tongue at Snout Tip + 3 Action Lines
        if (isLickingPose) {
            val tonguePath = Path().apply {
                moveTo(cx - 1f * u, cy - 41f * u)
                cubicTo(cx + 1f * u, cy - 49f * u, cx + 11f * u, cy - 47f * u, cx + 8f * u, cy - 38f * u)
                close()
            }
            drawPath(tonguePath, color = Color(0xFFF38397).copy(alpha = alphaMul))
            drawPath(tonguePath, color = outline, style = Stroke(width = 2.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))

            drawLine(color = outline, start = Offset(cx + 14f * u, cy - 45f * u), end = Offset(cx + 19f * u, cy - 50f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
            drawLine(color = outline, start = Offset(cx + 16f * u, cy - 42f * u), end = Offset(cx + 23f * u, cy - 44f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
            drawLine(color = outline, start = Offset(cx + 16f * u, cy - 39f * u), end = Offset(cx + 23f * u, cy - 39f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
        }

        // 4. Unified Vertical Top-Down Gecko Body Path
        val geckoPath = Path().apply {
            moveTo(cx, cy - 42f * u)
            cubicTo(cx + 7f * u, cy - 42f * u, cx + 11f * u, cy - 34f * u, cx + 13f * u, cy - 24f * u)
            lineTo(cx + 15.5f * u, cy - 23f * u)
            lineTo(cx + 13f * u, cy - 20.5f * u)
            lineTo(cx + 15f * u, cy - 19f * u)
            lineTo(cx + 11f * u, cy - 16f * u)
            cubicTo(cx + 14f * u + sWave * 0.4f, cy - 4f * u, cx + 14f * u - sWave * 0.4f, cy + 8f * u, cx + 7f * u, cy + 16f * u)
            cubicTo(cx + 3f * u, cy + 28f * u, cx - 18f * u + sWave, cy + 37f * u, cx - 10f * u + sWave, cy + 45f * u)
            quadraticBezierTo(cx - 7f * u + sWave, cy + 47f * u, cx - 12f * u + sWave, cy + 46f * u)
            cubicTo(cx - 26f * u + sWave, cy + 40f * u, cx - 8f * u, cy + 26f * u, cx - 7f * u, cy + 16f * u)
            cubicTo(cx - 14f * u - sWave * 0.4f, cy + 8f * u, cx - 14f * u + sWave * 0.4f, cy - 4f * u, cx - 11f * u, cy - 16f * u)
            lineTo(cx - 15f * u, cy - 19f * u)
            lineTo(cx - 13f * u, cy - 20.5f * u)
            lineTo(cx - 15.5f * u, cy - 23f * u)
            lineTo(cx - 13f * u, cy - 24f * u)
            cubicTo(cx - 11f * u, cy - 34f * u, cx - 7f * u, cy - 42f * u, cx, cy - 42f * u)
            close()
        }

        drawPath(geckoPath, color = cream)

        val headPatch = Path().apply {
            moveTo(cx, cy - 36f * u)
            cubicTo(cx + 8f * u, cy - 31f * u, cx + 9f * u, cy - 22f * u, cx, cy - 15f * u)
            cubicTo(cx - 9f * u, cy - 22f * u, cx - 8f * u, cy - 31f * u, cx, cy - 36f * u)
            close()
        }
        drawPath(headPatch, color = headDiamondTan)

        val leftWavyStripe = Path().apply {
            moveTo(cx - 5f * u, cy - 16f * u)
            cubicTo(cx - 10f * u, cy - 8f * u, cx - 3f * u, cy - 2f * u, cx - 8f * u, cy + 5f * u)
            cubicTo(cx - 11f * u, cy + 10f * u, cx - 4f * u, cy + 14f * u, cx - 4f * u, cy + 21f * u)
        }
        val rightWavyStripe = Path().apply {
            moveTo(cx + 5f * u, cy - 16f * u)
            cubicTo(cx + 10f * u, cy - 8f * u, cx + 3f * u, cy - 2f * u, cx + 8f * u, cy + 5f * u)
            cubicTo(cx + 11f * u, cy + 10f * u, cx + 4f * u, cy + 14f * u, cx + 3f * u, cy + 19f * u)
        }
        drawPath(leftWavyStripe, color = patternBrown, style = Stroke(width = 4.6f * u, cap = StrokeCap.Round))
        drawPath(rightWavyStripe, color = patternBrown, style = Stroke(width = 4.6f * u, cap = StrokeCap.Round))

        // Strictly 0 spots when spotPatternCount == 0!
        for (s in 0 until customization.spotPatternCount) {
            drawCircle(color = patternBrown, radius = 2.4f * u, center = Offset(cx, cy + (-7f + s * 7.5f) * u))
        }

        drawCircle(color = outline, radius = 1.0f * u, center = Offset(cx - 2.4f * u, cy - 38.5f * u))
        drawCircle(color = outline, radius = 1.0f * u, center = Offset(cx + 2.4f * u, cy - 38.5f * u))

        drawPath(geckoPath, color = outline, style = stroke)
    }
}

private fun DrawScope.drawTopDownGeckoLimb(
    shoulder: Offset,
    elbow: Offset,
    hand: Offset,
    cream: Color,
    brown: Color,
    outline: Color,
    stroke: Stroke,
    baseAngleDeg: Float,
    u: Float
) {
    val armPath = Path().apply {
        moveTo(shoulder.x, shoulder.y)
        quadraticBezierTo(elbow.x, elbow.y, hand.x, hand.y)
    }
    drawPath(armPath, color = outline, style = Stroke(width = 9.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(armPath, color = cream, style = Stroke(width = 5.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(color = brown, radius = 2.8f * u, center = elbow)

    val fanOffsets = listOf(-56f, -28f, 0f, 28f, 56f)
    fanOffsets.forEach { offsetDeg ->
        val rad = Math.toRadians((baseAngleDeg + offsetDeg).toDouble())
        val tip = Offset(hand.x + cos(rad).toFloat() * 5.6f * u, hand.y + sin(rad).toFloat() * 5.6f * u)
        drawLine(color = outline, start = hand, end = tip, strokeWidth = 5.0f * u, cap = StrokeCap.Round)
        drawLine(color = cream, start = hand, end = tip, strokeWidth = 2.5f * u, cap = StrokeCap.Round)
        drawCircle(color = brown, radius = 1.2f * u, center = tip)
    }
}

private fun DrawScope.drawMotionDoubleArc(
    center: Offset,
    u: Float,
    color: Color,
    flipRight: Boolean = false
) {
    val startAngle = if (flipRight) -40f else 140f
    drawArc(
        color = color,
        startAngle = startAngle,
        sweepAngle = 80f,
        useCenter = false,
        topLeft = Offset(center.x - 4f * u, center.y - 5f * u),
        size = Size(8f * u, 10f * u),
        style = Stroke(width = 2.2f * u, cap = StrokeCap.Round)
    )
    val outerShift = if (flipRight) 3.5f * u else -3.5f * u
    drawArc(
        color = color,
        startAngle = startAngle,
        sweepAngle = 80f,
        useCenter = false,
        topLeft = Offset(center.x - 4f * u + outerShift, center.y - 6.5f * u),
        size = Size(8f * u, 13f * u),
        style = Stroke(width = 2.2f * u, cap = StrokeCap.Round)
    )
}
