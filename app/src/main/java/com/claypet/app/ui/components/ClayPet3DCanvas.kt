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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.claypet.app.model.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the Minimalist Smooth Matte Clay 3D Pet (Dog, Cat, or Gecko)
 * matching the reference vinyl art toy aesthetic:
 * - Soft velvet-matte clay 3D shading (multi-stop radial & directional lighting, zero harsh specular on body)
 * - Small glossy dark bead eyes with tiny pinpoint specular highlights & odd-eye support
 * - Distinct species skeletal rigging & organic behaviors:
 *   * Dog: Bouncy 4-legged trot, floppy/pointed ear wiggle, stubby/long tail wag, head shake on tap, limp scruff dangle on hold
 *   * Cat: Smooth feline walk, paw-licking grooming animation, curved tail balance, elongated limp scruff dangle on hold
 *   * Gecko: S-curve lateral undulation reptile crawl, pink tongue flicking & eyeball-licking action, flat thermal basking on charging port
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
    turntableAngleDeg: Float = 0f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "clay_pet_rig")

    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    isLowBatteryYawn -> 3200
                    customization.personality == PetPersonality.ACTIVE -> 1150
                    customization.personality == PetPersonality.CALM -> 2100
                    else -> 1500
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "rig_phase"
    )

    // Natural eye blink & species idle cycle (cat grooming / gecko eyeball lick)
    val behaviorCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "behavior_cycle"
    )

    val isBlinking = behaviorCycle in 45f..48.5f || behaviorCycle in 88f..91f || isChargingBasking
    val isSpeciesSpecialIdle = !isScruffDragged && !isWalking && (behaviorCycle in 16f..38f || isTappedReaction)

    Canvas(modifier = modifier) {
        val alphaMul = if (isGhostMode) 0.48f else 1f
        val accentColor = PetRepository.accentPaletteFor(customization.species, customization.accentColorIndex)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val unit = size.minDimension / 100f

        // Contact studio shadow on floor (shrinks when lifted by scruff)
        val shadowScale = if (isScruffDragged) 0.55f else 1f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x363A2E25).copy(alpha = 0.22f * alphaMul),
                    Color.Transparent
                ),
                center = Offset(cx, cy + 36f * unit),
                radius = 34f * unit * shadowScale
            ),
            topLeft = Offset(cx - 32f * unit * shadowScale, cy + 28f * unit),
            size = Size(64f * unit * shadowScale, 15f * unit * shadowScale)
        )

        // Ghost Mode translucent dashed ring indicator
        if (isGhostMode) {
            drawCircle(
                color = Color(0xAAFFFFFF),
                radius = 44f * unit,
                center = Offset(cx, cy),
                style = Stroke(width = 1.6f * unit)
            )
        }

        // Turntable horizontal offset simulation
        val turnShiftX = sin(Math.toRadians(turntableAngleDeg.toDouble())).toFloat() * 7f * unit

        when (customization.species) {
            PetSpecies.DOG -> drawMinimalClayDog(
                cx = cx + turnShiftX,
                cy = cy,
                u = unit,
                customization = customization,
                accentColor = accentColor,
                phase = phase,
                isWalking = isWalking,
                isBlinking = isBlinking,
                isTappedReaction = isTappedReaction,
                isScruffDragged = isScruffDragged,
                isChargingBasking = isChargingBasking,
                isMusicSwaying = isMusicSwaying,
                carriedToyName = carriedToyName,
                alphaMul = alphaMul
            )

            PetSpecies.CAT -> drawMinimalClayCat(
                cx = cx + turnShiftX,
                cy = cy,
                u = unit,
                customization = customization,
                accentColor = accentColor,
                phase = phase,
                isWalking = isWalking,
                isBlinking = isBlinking,
                isGrooming = isSpeciesSpecialIdle,
                isTappedReaction = isTappedReaction,
                isScruffDragged = isScruffDragged,
                isChargingBasking = isChargingBasking,
                isMusicSwaying = isMusicSwaying,
                carriedToyName = carriedToyName,
                alphaMul = alphaMul
            )

            PetSpecies.GECKO -> drawMinimalClayGecko(
                cx = cx + turnShiftX,
                cy = cy,
                u = unit,
                customization = customization,
                accentColor = accentColor,
                phase = phase,
                isWalking = isWalking,
                isBlinking = isBlinking,
                isLickingEye = isSpeciesSpecialIdle,
                isTappedReaction = isTappedReaction,
                isScruffDragged = isScruffDragged,
                isChargingBasking = isChargingBasking,
                isMusicSwaying = isMusicSwaying,
                carriedToyName = carriedToyName,
                alphaMul = alphaMul
            )
        }

        // Tap / affection floating heart particles
        if (isTappedReaction) {
            val bounce = abs(sin(phase)) * 6f * unit
            drawClayHeart(
                center = Offset(cx + 26f * unit, cy - 28f * unit - bounce),
                size = 8.5f * unit,
                color = Color(0xFFFF8DA1).copy(alpha = alphaMul)
            )
            drawClayHeart(
                center = Offset(cx - 25f * unit, cy - 22f * unit - bounce * 0.7f),
                size = 6.5f * unit,
                color = Color(0xFFFFB3C1).copy(alpha = alphaMul)
            )
        }

        // Music notes when music is playing
        if (isMusicSwaying) {
            val noteOffset = sin(phase) * 4f * unit
            drawCircle(
                color = Color(0xFFF3A852).copy(alpha = alphaMul),
                radius = 3.2f * unit,
                center = Offset(cx + 30f * unit, cy - 25f * unit + noteOffset)
            )
            drawLine(
                color = Color(0xFFF3A852).copy(alpha = alphaMul),
                start = Offset(cx + 32.5f * unit, cy - 25f * unit + noteOffset),
                end = Offset(cx + 32.5f * unit, cy - 35f * unit + noteOffset),
                strokeWidth = 1.8f * unit,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun abs(v: Float): Float = if (v < 0f) -v else v

/**
 * Helper to create a smooth velvet-matte clay 3D radial brush (bright warm top-left highlight, soft clay core, warm ambient shadow).
 */
private fun matteClayBrush(
    baseColor: Color,
    center: Offset,
    radius: Float,
    alphaMul: Float = 1f
): Brush {
    val highlight = Color(
        red = (baseColor.red + 0.08f).coerceAtMost(1f),
        green = (baseColor.green + 0.07f).coerceAtMost(1f),
        blue = (baseColor.blue + 0.05f).coerceAtMost(1f),
        alpha = baseColor.alpha * alphaMul
    )
    val core = baseColor.copy(alpha = baseColor.alpha * alphaMul)
    val shadow = Color(
        red = (baseColor.red * 0.84f).coerceIn(0f, 1f),
        green = (baseColor.green * 0.81f).coerceIn(0f, 1f),
        blue = (baseColor.blue * 0.78f).coerceIn(0f, 1f),
        alpha = baseColor.alpha * alphaMul
    )
    return Brush.radialGradient(
        colors = listOf(highlight, core, shadow),
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
        radius = radius * 1.35f
    )
}

/**
 * 1. DOG RIG: Reference creamy matte white puppy with warm yellow floppy ears, yellow collar & silver tag, small glossy dark bead eyes.
 */
private fun DrawScope.drawMinimalClayDog(
    cx: Float,
    cy: Float,
    u: Float,
    customization: PetCustomization,
    accentColor: Color,
    phase: Float,
    isWalking: Boolean,
    isBlinking: Boolean,
    isTappedReaction: Boolean,
    isScruffDragged: Boolean,
    isChargingBasking: Boolean,
    isMusicSwaying: Boolean,
    carriedToyName: String?,
    alphaMul: Float
) {
    val creamWhite = Color(0xFFFFFCF5)
    val bodyBob = when {
        isScruffDragged -> sin(phase) * 1.8f * u
        isWalking -> abs(sin(phase * 2f)) * -3.2f * u
        isMusicSwaying -> sin(phase) * 2.2f * u
        else -> sin(phase) * 1.1f * u
    }
    val scruffStretchY = if (isScruffDragged) 7.5f * u else if (isChargingBasking) -4f * u else 0f
    val headTiltDeg = when {
        isTappedReaction -> sin(phase * 3f) * 14f
        isMusicSwaying -> sin(phase * 2f) * 9f
        isScruffDragged -> sin(phase) * 4f
        else -> sin(phase * 0.5f) * 2.5f
    }

    // Scruff pinch indicator at top when held & dragged
    if (isScruffDragged) {
        drawOval(
            brush = matteClayBrush(creamWhite, Offset(cx, cy - 32f * u), 8f * u, alphaMul),
            topLeft = Offset(cx - 7f * u, cy - 36f * u),
            size = Size(14f * u, 11f * u)
        )
    }

    // Tail (wags fast on tap or walk)
    val tailWag = sin(phase * (if (isTappedReaction || isWalking) 4f else 2f)) * 18f
    val tailLen = if (customization.tailShape == TailShape.LONG) 18f * u else 11f * u
    rotate(degrees = tailWag, pivot = Offset(cx + 16f * u, cy + 12f * u + bodyBob)) {
        drawRoundRect(
            brush = matteClayBrush(accentColor, Offset(cx + 22f * u, cy + 8f * u + bodyBob), 10f * u, alphaMul),
            topLeft = Offset(cx + 14f * u, cy + 4f * u + bodyBob),
            size = Size(tailLen, 7.5f * u),
            cornerRadius = CornerRadius(4f * u, 4f * u)
        )
    }

    // Rounded matte clay torso (elongates downward when lifted by scruff)
    val bodyTop = cy + 1f * u + bodyBob
    val bodyHeight = 27f * u + scruffStretchY
    drawRoundRect(
        brush = matteClayBrush(creamWhite, Offset(cx, bodyTop + bodyHeight / 2f), 24f * u, alphaMul),
        topLeft = Offset(cx - 19f * u, bodyTop),
        size = Size(38f * u, bodyHeight),
        cornerRadius = CornerRadius(18f * u, 18f * u)
    )

    // Custom brushed spots on torso
    if (customization.spotPatternCount >= 1) {
        drawCircle(
            brush = matteClayBrush(accentColor, Offset(cx + 8f * u, bodyTop + 13f * u), 7f * u, alphaMul),
            radius = 6.2f * u,
            center = Offset(cx + 8f * u, bodyTop + 13f * u)
        )
    }
    if (customization.spotPatternCount >= 2) {
        drawCircle(
            brush = matteClayBrush(accentColor, Offset(cx - 9f * u, bodyTop + 16f * u), 5f * u, alphaMul),
            radius = 4.6f * u,
            center = Offset(cx - 9f * u, bodyTop + 16f * u)
        )
    }

    // 4 Stubby rounded clay legs (dangle limp downward when scruff-dragged, trot when walking)
    val legSwing = if (isWalking) sin(phase * 2f) * 4.5f * u else if (isScruffDragged) sin(phase * 2f) * 1.5f * u else 0f
    val legDrop = if (isScruffDragged) 7f * u else 0f
    // Back legs
    drawRoundRect(
        brush = matteClayBrush(creamWhite, Offset(cx - 14f * u, cy + 24f * u), 7f * u, alphaMul),
        topLeft = Offset(cx - 17.5f * u, cy + 20f * u + bodyBob + legDrop - legSwing),
        size = Size(9f * u, 13f * u),
        cornerRadius = CornerRadius(4.5f * u, 4.5f * u)
    )
    drawRoundRect(
        brush = matteClayBrush(creamWhite, Offset(cx + 14f * u, cy + 24f * u), 7f * u, alphaMul),
        topLeft = Offset(cx + 8.5f * u, cy + 20f * u + bodyBob + legDrop + legSwing),
        size = Size(9f * u, 13f * u),
        cornerRadius = CornerRadius(4.5f * u, 4.5f * u)
    )
    // Front legs
    drawRoundRect(
        brush = matteClayBrush(creamWhite, Offset(cx - 8f * u, cy + 25f * u), 7f * u, alphaMul),
        topLeft = Offset(cx - 11.5f * u, cy + 21f * u + bodyBob + legDrop + legSwing),
        size = Size(8.8f * u, 13.5f * u),
        cornerRadius = CornerRadius(4.5f * u, 4.5f * u)
    )
    drawRoundRect(
        brush = matteClayBrush(creamWhite, Offset(cx + 8f * u, cy + 25f * u), 7f * u, alphaMul),
        topLeft = Offset(cx + 2.7f * u, cy + 21f * u + bodyBob + legDrop - legSwing),
        size = Size(8.8f * u, 13.5f * u),
        cornerRadius = CornerRadius(4.5f * u, 4.5f * u)
    )

    // Yellow Collar & Silver Tag (exact detail from reference puppy image)
    val collarY = cy + 2.5f * u + bodyBob
    drawRoundRect(
        brush = matteClayBrush(accentColor, Offset(cx, collarY), 16f * u, alphaMul),
        topLeft = Offset(cx - 16f * u, collarY),
        size = Size(32f * u, 5.5f * u),
        cornerRadius = CornerRadius(3f * u, 3f * u)
    )
    drawCircle(
        brush = matteClayBrush(Color(0xFFD5DDE3), Offset(cx, collarY + 6.5f * u), 4f * u, alphaMul),
        radius = 3.6f * u,
        center = Offset(cx, collarY + 6.5f * u)
    )

    // Head group with head tilt & ear movement
    val headCy = cy - 11f * u + bodyBob
    rotate(degrees = headTiltDeg, pivot = Offset(cx, headCy)) {
        val earWiggle = sin(phase * 2f) * 5f
        // Ears (Floppy vs Pointed vs Folded)
        when (customization.earShape) {
            EarShape.FLOPPY -> {
                rotate(degrees = 12f + earWiggle, pivot = Offset(cx - 18f * u, headCy - 8f * u)) {
                    drawRoundRect(
                        brush = matteClayBrush(accentColor, Offset(cx - 24f * u, headCy + 2f * u), 14f * u, alphaMul),
                        topLeft = Offset(cx - 29f * u, headCy - 10f * u),
                        size = Size(12.5f * u, 24f * u),
                        cornerRadius = CornerRadius(6.5f * u, 6.5f * u)
                    )
                }
                rotate(degrees = -12f - earWiggle, pivot = Offset(cx + 18f * u, headCy - 8f * u)) {
                    drawRoundRect(
                        brush = matteClayBrush(accentColor, Offset(cx + 24f * u, headCy + 2f * u), 14f * u, alphaMul),
                        topLeft = Offset(cx + 16.5f * u, headCy - 10f * u),
                        size = Size(12.5f * u, 24f * u),
                        cornerRadius = CornerRadius(6.5f * u, 6.5f * u)
                    )
                }
            }
            EarShape.POINTED -> {
                drawRoundRect(
                    brush = matteClayBrush(accentColor, Offset(cx - 16f * u, headCy - 18f * u), 10f * u, alphaMul),
                    topLeft = Offset(cx - 21f * u, headCy - 26f * u),
                    size = Size(11f * u, 16f * u),
                    cornerRadius = CornerRadius(5f * u, 5f * u)
                )
                drawRoundRect(
                    brush = matteClayBrush(accentColor, Offset(cx + 16f * u, headCy - 18f * u), 10f * u, alphaMul),
                    topLeft = Offset(cx + 10f * u, headCy - 26f * u),
                    size = Size(11f * u, 16f * u),
                    cornerRadius = CornerRadius(5f * u, 5f * u)
                )
            }
            EarShape.FOLDED -> {
                drawRoundRect(
                    brush = matteClayBrush(accentColor, Offset(cx - 19f * u, headCy - 11f * u), 9f * u, alphaMul),
                    topLeft = Offset(cx - 25f * u, headCy - 15f * u),
                    size = Size(12f * u, 11f * u),
                    cornerRadius = CornerRadius(5.5f * u, 5.5f * u)
                )
                drawRoundRect(
                    brush = matteClayBrush(accentColor, Offset(cx + 19f * u, headCy - 11f * u), 9f * u, alphaMul),
                    topLeft = Offset(cx + 13f * u, headCy - 15f * u),
                    size = Size(12f * u, 11f * u),
                    cornerRadius = CornerRadius(5.5f * u, 5.5f * u)
                )
            }
        }

        // Smooth rounded matte clay head volume
        drawRoundRect(
            brush = matteClayBrush(creamWhite, Offset(cx, headCy), 24f * u, alphaMul),
            topLeft = Offset(cx - 21.5f * u, headCy - 17f * u),
            size = Size(43f * u, 33f * u),
            cornerRadius = CornerRadius(17.5f * u, 17.5f * u)
        )

        if (customization.spotPatternCount >= 3) {
            drawCircle(
                brush = matteClayBrush(accentColor, Offset(cx - 9f * u, headCy - 4f * u), 7f * u, alphaMul),
                radius = 5.8f * u,
                center = Offset(cx - 9f * u, headCy - 4f * u)
            )
        }

        // Small Glossy Dark Bead Eyes (with Odd-Eye support)
        val leftEyeColor = Color(customization.leftEyeColorHex).copy(alpha = alphaMul)
        val rightEyeColor = (if (customization.isOddEye) Color(customization.rightEyeColorHex) else Color(customization.leftEyeColorHex)).copy(alpha = alphaMul)
        drawGlossyBeadEyes(
            cx = cx,
            eyeY = headCy - 2f * u,
            eyeSpacing = 9.2f * u,
            eyeRadius = 2.6f * u,
            leftColor = leftEyeColor,
            rightColor = rightEyeColor,
            isBlinking = isBlinking,
            u = u
        )

        // Small glossy dark brown/black rounded nose & subtle mouth line
        drawOval(
            color = Color(0xFF2B221E).copy(alpha = alphaMul),
            topLeft = Offset(cx - 3.3f * u, headCy + 3.2f * u),
            size = Size(6.6f * u, 4.6f * u)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.7f * alphaMul),
            radius = 0.9f * u,
            center = Offset(cx - 1.2f * u, headCy + 4.4f * u)
        )

        // Occasional Mini-Room Toy carried in mouth (Chew Bone & Mini Pastel Ball)
        if (carriedToyName != null) {
            drawRoundRect(
                brush = matteClayBrush(Color(0xFFF7E4B5), Offset(cx, headCy + 10f * u), 9f * u, alphaMul),
                topLeft = Offset(cx - 8.5f * u, headCy + 8.5f * u),
                size = Size(17f * u, 4.5f * u),
                cornerRadius = CornerRadius(2.2f * u, 2.2f * u)
            )
            drawCircle(
                brush = matteClayBrush(Color(0xFFF7E4B5), Offset(cx - 8.5f * u, headCy + 10.5f * u), 4f * u, alphaMul),
                radius = 3.2f * u,
                center = Offset(cx - 8.5f * u, headCy + 10.5f * u)
            )
            drawCircle(
                brush = matteClayBrush(Color(0xFFF7E4B5), Offset(cx + 8.5f * u, headCy + 10.5f * u), 4f * u, alphaMul),
                radius = 3.2f * u,
                center = Offset(cx + 8.5f * u, headCy + 10.5f * u)
            )
        }
    }
}

/**
 * 2. CAT RIG: Creamy matte white body with pastel apricot & soft gray patches, rounded triangular ears,
 * sleek curved tail, paw-licking grooming animation, and realistic long limp scruff-dangle when held.
 */
private fun DrawScope.drawMinimalClayCat(
    cx: Float,
    cy: Float,
    u: Float,
    customization: PetCustomization,
    accentColor: Color,
    phase: Float,
    isWalking: Boolean,
    isBlinking: Boolean,
    isGrooming: Boolean,
    isTappedReaction: Boolean,
    isScruffDragged: Boolean,
    isChargingBasking: Boolean,
    isMusicSwaying: Boolean,
    carriedToyName: String?,
    alphaMul: Float
) {
    val creamBase = Color(0xFFFFFCF6)
    val softGrayPatch = Color(0xFFB5BDC4)
    val bodyBob = when {
        isScruffDragged -> sin(phase) * 1.5f * u
        isWalking -> sin(phase * 2f) * 2.2f * u
        isMusicSwaying -> sin(phase) * 2.5f * u
        else -> sin(phase) * 0.9f * u
    }

    // Long limp feline torso when held by scruff
    val scruffStretch = if (isScruffDragged) 11f * u else if (isChargingBasking) -4.5f * u else 0f

    // Sleek curved cat tail
    val tailSway = sin(phase * 1.5f) * 14f
    rotate(degrees = tailSway, pivot = Offset(cx + 16f * u, cy + 16f * u + bodyBob)) {
        val tailPath = Path().apply {
            moveTo(cx + 14f * u, cy + 16f * u + bodyBob)
            cubicTo(
                cx + 28f * u, cy + 14f * u + bodyBob,
                cx + 32f * u, cy - 4f * u + bodyBob,
                cx + 23f * u, cy - 10f * u + bodyBob
            )
        }
        drawPath(
            path = tailPath,
            color = accentColor.copy(alpha = alphaMul),
            style = Stroke(width = 6.2f * u, cap = StrokeCap.Round)
        )
    }

    // Rounded feline torso
    val bodyTop = cy + 1f * u + bodyBob
    val bodyH = 26f * u + scruffStretch
    drawRoundRect(
        brush = matteClayBrush(creamBase, Offset(cx, bodyTop + bodyH / 2f), 22f * u, alphaMul),
        topLeft = Offset(cx - 17.5f * u, bodyTop),
        size = Size(35f * u, bodyH),
        cornerRadius = CornerRadius(17f * u, 17f * u)
    )

    // Calico pastel apricot & gray patches
    drawCircle(
        brush = matteClayBrush(accentColor, Offset(cx - 8f * u, bodyTop + 11f * u), 8f * u, alphaMul),
        radius = 7f * u,
        center = Offset(cx - 8f * u, bodyTop + 11f * u)
    )
    if (customization.spotPatternCount >= 2) {
        drawCircle(
            brush = matteClayBrush(softGrayPatch, Offset(cx + 9f * u, bodyTop + 15f * u), 7f * u, alphaMul),
            radius = 6f * u,
            center = Offset(cx + 9f * u, bodyTop + 15f * u)
        )
    }

    // Cat paws (one front paw raises to face during Grooming behavior!)
    val legDrop = if (isScruffDragged) 9.5f * u else 0f
    val legWalk = if (isWalking) sin(phase * 2f) * 4f * u else 0f
    // Back legs
    drawRoundRect(
        brush = matteClayBrush(creamBase, Offset(cx - 12f * u, cy + 23f * u), 6f * u, alphaMul),
        topLeft = Offset(cx - 15.5f * u, cy + 20f * u + bodyBob + legDrop - legWalk),
        size = Size(8f * u, 12.5f * u),
        cornerRadius = CornerRadius(4f * u, 4f * u)
    )
    drawRoundRect(
        brush = matteClayBrush(creamBase, Offset(cx + 12f * u, cy + 23f * u), 6f * u, alphaMul),
        topLeft = Offset(cx + 7.5f * u, cy + 20f * u + bodyBob + legDrop + legWalk),
        size = Size(8f * u, 12.5f * u),
        cornerRadius = CornerRadius(4f * u, 4f * u)
    )

    // Left front paw
    drawRoundRect(
        brush = matteClayBrush(creamBase, Offset(cx - 7f * u, cy + 24f * u), 6f * u, alphaMul),
        topLeft = Offset(cx - 10f * u, cy + 21f * u + bodyBob + legDrop + legWalk),
        size = Size(7.8f * u, 13f * u),
        cornerRadius = CornerRadius(4f * u, 4f * u)
    )

    // Right front paw: raised to cheek if grooming, otherwise normal/dangling
    if (isGrooming && !isScruffDragged) {
        val groomBob = sin(phase * 3f) * 2.2f * u
        drawRoundRect(
            brush = matteClayBrush(creamBase, Offset(cx + 11f * u, cy - 2f * u + groomBob), 6f * u, alphaMul),
            topLeft = Offset(cx + 7f * u, cy - 6f * u + bodyBob + groomBob),
            size = Size(8.5f * u, 12f * u),
            cornerRadius = CornerRadius(4.2f * u, 4.2f * u)
        )
    } else {
        drawRoundRect(
            brush = matteClayBrush(creamBase, Offset(cx + 7f * u, cy + 24f * u), 6f * u, alphaMul),
            topLeft = Offset(cx + 2.2f * u, cy + 21f * u + bodyBob + legDrop - legWalk),
            size = Size(7.8f * u, 13f * u),
            cornerRadius = CornerRadius(4f * u, 4f * u)
        )
    }

    // Cat Head with rounded triangular clay ears
    val headCy = cy - 11f * u + bodyBob
    val headTilt = when {
        isGrooming -> 10f + sin(phase * 3f) * 5f
        isTappedReaction -> sin(phase * 3f) * 13f
        isMusicSwaying -> sin(phase * 2f) * 10f
        else -> sin(phase * 0.6f) * 2.5f
    }

    rotate(degrees = headTilt, pivot = Offset(cx, headCy)) {
        // Left & Right Cat Ears (Pointed triangular clay or folded)
        val earFoldOffset = if (customization.earShape == EarShape.FOLDED) 5f * u else 0f
        val leftEarPath = Path().apply {
            moveTo(cx - 19f * u, headCy - 6f * u)
            lineTo(cx - 16f * u, headCy - 24f * u + earFoldOffset)
            lineTo(cx - 4f * u, headCy - 14f * u)
            close()
        }
        val rightEarPath = Path().apply {
            moveTo(cx + 19f * u, headCy - 6f * u)
            lineTo(cx + 16f * u, headCy - 24f * u + earFoldOffset)
            lineTo(cx + 4f * u, headCy - 14f * u)
            close()
        }
        drawPath(leftEarPath, brush = matteClayBrush(accentColor, Offset(cx - 14f * u, headCy - 16f * u), 12f * u, alphaMul))
        drawPath(rightEarPath, brush = matteClayBrush(softGrayPatch, Offset(cx + 14f * u, headCy - 16f * u), 12f * u, alphaMul))

        // Rounded smooth clay cat head
        drawRoundRect(
            brush = matteClayBrush(creamBase, Offset(cx, headCy), 22f * u, alphaMul),
            topLeft = Offset(cx - 20f * u, headCy - 16f * u),
            size = Size(40f * u, 31f * u),
            cornerRadius = CornerRadius(16.5f * u, 16.5f * u)
        )

        // Calico forehead patches (matching reference cat image)
        drawCircle(
            brush = matteClayBrush(accentColor, Offset(cx - 10f * u, headCy - 9f * u), 8f * u, alphaMul),
            radius = 7.2f * u,
            center = Offset(cx - 10f * u, headCy - 9f * u)
        )
        drawCircle(
            brush = matteClayBrush(softGrayPatch, Offset(cx + 11f * u, headCy - 9f * u), 7f * u, alphaMul),
            radius = 6.2f * u,
            center = Offset(cx + 11f * u, headCy - 9f * u)
        )

        // Small Glossy Bead Eyes (supports Odd-Eye)
        val leftEyeColor = Color(customization.leftEyeColorHex).copy(alpha = alphaMul)
        val rightEyeColor = (if (customization.isOddEye) Color(customization.rightEyeColorHex) else Color(customization.leftEyeColorHex)).copy(alpha = alphaMul)
        drawGlossyBeadEyes(
            cx = cx,
            eyeY = headCy - 1.5f * u,
            eyeSpacing = 8.8f * u,
            eyeRadius = 2.5f * u,
            leftColor = leftEyeColor,
            rightColor = rightEyeColor,
            isBlinking = isBlinking || isGrooming,
            u = u
        )

        // Tiny pastel apricot-pink nose
        drawOval(
            color = Color(0xFFE5988B).copy(alpha = alphaMul),
            topLeft = Offset(cx - 2.3f * u, headCy + 2.8f * u),
            size = Size(4.6f * u, 3.2f * u)
        )
    }

    // Occasional Mini-Room Toy Crossover: Pastel Yarn Ball near front paws
    if (carriedToyName != null) {
        val rollX = sin(phase * 2f) * 3.5f * u
        drawCircle(
            brush = matteClayBrush(Color(0xFFFFB5C2), Offset(cx + 15f * u + rollX, cy + 28f * u), 8f * u, alphaMul),
            radius = 6.8f * u,
            center = Offset(cx + 15f * u + rollX, cy + 28f * u)
        )
    }
}

/**
 * 3. GECKO / LIZARD RIG:
 * Strictly separated reptile anatomy & motion:
 * - S-curve lateral undulation spine & plump gecko tail (NEVER walks like a dog/cat!)
 * - Low-slung four-legged reptile posture with splayed toe pads
 * - Signature Pink Tongue extending to LICK ITS EYEBALL (안구 핥기) & flicking
 * - Flat warm basking posture when USB-C charging is active
 */
private fun DrawScope.drawMinimalClayGecko(
    cx: Float,
    cy: Float,
    u: Float,
    customization: PetCustomization,
    accentColor: Color,
    phase: Float,
    isWalking: Boolean,
    isBlinking: Boolean,
    isLickingEye: Boolean,
    isTappedReaction: Boolean,
    isScruffDragged: Boolean,
    isChargingBasking: Boolean,
    isMusicSwaying: Boolean,
    carriedToyName: String?,
    alphaMul: Float
) {
    val creamBelly = Color(0xFFFFFDF6)
    val spotColor = Color(0xFFE5B54F)

    // S-curve Lateral Undulation wave phase (reptile locomotion)
    val sCurveAmp = when {
        isWalking -> 6.5f * u
        isMusicSwaying -> 4.5f * u
        isChargingBasking -> 1.5f * u
        else -> 3.0f * u
    }
    val sWave1 = sin(phase * 2f) * sCurveAmp
    val sWave2 = sin(phase * 2f - 1.4f) * sCurveAmp
    val sWave3 = sin(phase * 2f - 2.8f) * (sCurveAmp * 1.3f)

    // When charging, gecko flattens out horizontally near the bottom charging port to bask
    val baskingSquashY = if (isChargingBasking) 4.5f * u else 0f

    // Warm thermal glow underneath gecko when basking on charging port
    if (isChargingBasking) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x66FF9E44), Color.Transparent),
                center = Offset(cx, cy + 16f * u),
                radius = 38f * u
            ),
            topLeft = Offset(cx - 36f * u, cy + 2f * u),
            size = Size(72f * u, 28f * u)
        )
    }

    // Plump segmented S-curve Gecko Tail
    val tailScale = if (customization.tailShape == TailShape.PLUMP_GECKO) 1.2f else 0.85f
    for (i in 1..5) {
        val t = i / 5f
        val segX = cx + 10f * u + t * 22f * u
        val segY = cy + 14f * u + baskingSquashY + sin(phase * 2f - t * 3.2f) * sCurveAmp
        val segRadius = (7.2f - i * 0.95f) * u * tailScale
        drawCircle(
            brush = matteClayBrush(accentColor, Offset(segX, segY), segRadius * 1.2f, alphaMul),
            radius = segRadius,
            center = Offset(segX, segY)
        )
    }

    // Splayed Reptile Legs (4 low-slung legs with alternating S-curve gait)
    val gaitOffset = if (isWalking) sin(phase * 2f) * 4.5f * u else 0f
    val tuckIn = if (isScruffDragged) 3.5f * u else 0f
    // Hind reptile legs
    drawRoundRect(
        brush = matteClayBrush(accentColor, Offset(cx - 14f * u + tuckIn, cy + 18f * u), 7f * u, alphaMul),
        topLeft = Offset(cx - 19f * u + tuckIn, cy + 14f * u + baskingSquashY - gaitOffset),
        size = Size(11f * u, 7f * u),
        cornerRadius = CornerRadius(3.5f * u, 3.5f * u)
    )
    drawRoundRect(
        brush = matteClayBrush(accentColor, Offset(cx + 14f * u - tuckIn, cy + 18f * u), 7f * u, alphaMul),
        topLeft = Offset(cx + 8f * u - tuckIn, cy + 14f * u + baskingSquashY + gaitOffset),
        size = Size(11f * u, 7f * u),
        cornerRadius = CornerRadius(3.5f * u, 3.5f * u)
    )
    // Front reptile legs
    drawRoundRect(
        brush = matteClayBrush(accentColor, Offset(cx - 17f * u + tuckIn, cy + 5f * u), 7f * u, alphaMul),
        topLeft = Offset(cx - 22f * u + tuckIn, cy + 2f * u + baskingSquashY + gaitOffset),
        size = Size(11f * u, 7f * u),
        cornerRadius = CornerRadius(3.5f * u, 3.5f * u)
    )
    drawRoundRect(
        brush = matteClayBrush(accentColor, Offset(cx + 15f * u - tuckIn, cy + 5f * u), 7f * u, alphaMul),
        topLeft = Offset(cx + 9f * u - tuckIn, cy + 2f * u + baskingSquashY - gaitOffset),
        size = Size(11f * u, 7f * u),
        cornerRadius = CornerRadius(3.5f * u, 3.5f * u)
    )

    // S-curve undulating Gecko Torso (composed of overlapping smooth matte clay volumes)
    drawOval(
        brush = matteClayBrush(accentColor, Offset(cx + sWave2 * 0.5f, cy + 8f * u + baskingSquashY), 22f * u, alphaMul),
        topLeft = Offset(cx - 15f * u + sWave2 * 0.5f, cy - 3f * u + baskingSquashY),
        size = Size(30f * u, 24f * u)
    )
    // Creamy matte white underbelly strip
    drawOval(
        brush = matteClayBrush(creamBelly, Offset(cx + sWave2 * 0.4f, cy + 10f * u + baskingSquashY), 15f * u, alphaMul),
        topLeft = Offset(cx - 10f * u + sWave2 * 0.4f, cy + 2f * u + baskingSquashY),
        size = Size(20f * u, 16f * u)
    )

    // Subtle smooth clay spots on gecko back
    for (s in 0 until customization.spotPatternCount) {
        val sx = cx - 4f * u + (s * 5.5f * u) + sWave2 * 0.4f
        val sy = cy + (4f + s * 3.5f) * u + baskingSquashY
        drawCircle(
            brush = matteClayBrush(spotColor, Offset(sx, sy), 4f * u, alphaMul),
            radius = 3.1f * u,
            center = Offset(sx, sy)
        )
    }

    // Rounded Crested Gecko Head
    val headX = cx - 2f * u + sWave1 * 0.45f
    val headY = cy - 9f * u + baskingSquashY
    withTransform({
        rotate(degrees = (sWave1 * 1.4f), pivot = Offset(headX, headY))
    }) {
        drawRoundRect(
            brush = matteClayBrush(accentColor, Offset(headX, headY), 22f * u, alphaMul),
            topLeft = Offset(headX - 18.5f * u, headY - 14f * u),
            size = Size(37f * u, 27f * u),
            cornerRadius = CornerRadius(14.5f * u, 14.5f * u)
        )

        // Small Glossy Dark Bead Eyes set slightly wider apart (reptile anatomy)
        val leftEyeColor = Color(customization.leftEyeColorHex).copy(alpha = alphaMul)
        val rightEyeColor = (if (customization.isOddEye) Color(customization.rightEyeColorHex) else Color(customization.leftEyeColorHex)).copy(alpha = alphaMul)
        val rightEyePos = Offset(headX + 10.2f * u, headY - 1.5f * u)

        drawGlossyBeadEyes(
            cx = headX,
            eyeY = headY - 1.5f * u,
            eyeSpacing = 10.2f * u,
            eyeRadius = 2.8f * u,
            leftColor = leftEyeColor,
            rightColor = rightEyeColor,
            isBlinking = isBlinking,
            u = u
        )

        // Tiny nostril dots
        drawCircle(
            color = Color(0xFF5A4632).copy(alpha = 0.7f * alphaMul),
            radius = 0.8f * u,
            center = Offset(headX - 3f * u, headY + 4.5f * u)
        )
        drawCircle(
            color = Color(0xFF5A4632).copy(alpha = 0.7f * alphaMul),
            radius = 0.8f * u,
            center = Offset(headX + 3f * u, headY + 4.5f * u)
        )

        // SIGNATURE GECKO ACTION: Pink clay tongue extending to lick its own eyeball!
        if (isLickingEye || isTappedReaction) {
            val lickProgress = (sin(phase * 3f) + 1f) / 2f // 0..1
            val mouthStart = Offset(headX + 4f * u, headY + 7.5f * u)
            val targetEye = Offset(
                x = mouthStart.x + (rightEyePos.x - mouthStart.x) * (0.45f + 0.55f * lickProgress),
                y = mouthStart.y + (rightEyePos.y - mouthStart.y) * (0.45f + 0.55f * lickProgress)
            )
            val tonguePath = Path().apply {
                moveTo(mouthStart.x, mouthStart.y)
                quadraticBezierTo(
                    headX + 14f * u,
                    headY + 5f * u,
                    targetEye.x,
                    targetEye.y
                )
            }
            drawPath(
                path = tonguePath,
                color = Color(0xFFFF8FA3).copy(alpha = alphaMul),
                style = Stroke(width = 3.4f * u, cap = StrokeCap.Round)
            )
            // Rounded pink clay tongue tip touching the eyeball
            drawCircle(
                brush = matteClayBrush(Color(0xFFFF7A93), targetEye, 3.5f * u, alphaMul),
                radius = 2.6f * u,
                center = targetEye
            )
        }
    }

    // Occasional Mini-Room Toy Crossover: Tiny Succulent Leaf & Pebble
    if (carriedToyName != null) {
        drawOval(
            brush = matteClayBrush(Color(0xFF93C59F), Offset(cx - 22f * u, cy + 22f * u), 8f * u, alphaMul),
            topLeft = Offset(cx - 28f * u, cy + 18f * u),
            size = Size(12f * u, 7.5f * u)
        )
    }
}

/**
 * Draws the signature Small Glossy Dark Bead Eyes with crisp specular reflection dots.
 */
private fun DrawScope.drawGlossyBeadEyes(
    cx: Float,
    eyeY: Float,
    eyeSpacing: Float,
    eyeRadius: Float,
    leftColor: Color,
    rightColor: Color,
    isBlinking: Boolean,
    u: Float
) {
    val leftCenter = Offset(cx - eyeSpacing, eyeY)
    val rightCenter = Offset(cx + eyeSpacing, eyeY)

    if (isBlinking) {
        drawLine(
            color = leftColor,
            start = Offset(leftCenter.x - eyeRadius, leftCenter.y),
            end = Offset(leftCenter.x + eyeRadius, leftCenter.y),
            strokeWidth = 1.6f * u,
            cap = StrokeCap.Round
        )
        drawLine(
            color = rightColor,
            start = Offset(rightCenter.x - eyeRadius, rightCenter.y),
            end = Offset(rightCenter.x + eyeRadius, rightCenter.y),
            strokeWidth = 1.6f * u,
            cap = StrokeCap.Round
        )
    } else {
        // Left glossy bead eye
        drawCircle(color = leftColor, radius = eyeRadius, center = leftCenter)
        drawCircle(
            color = Color.White.copy(alpha = 0.92f),
            radius = eyeRadius * 0.34f,
            center = Offset(leftCenter.x - eyeRadius * 0.32f, leftCenter.y - eyeRadius * 0.32f)
        )

        // Right glossy bead eye
        drawCircle(color = rightColor, radius = eyeRadius, center = rightCenter)
        drawCircle(
            color = Color.White.copy(alpha = 0.92f),
            radius = eyeRadius * 0.34f,
            center = Offset(rightCenter.x - eyeRadius * 0.32f, rightCenter.y - eyeRadius * 0.32f)
        )
    }
}

private fun DrawScope.drawClayHeart(center: Offset, size: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y + size * 0.35f)
        cubicTo(
            center.x - size, center.y - size * 0.35f,
            center.x - size * 0.5f, center.y - size,
            center.x, center.y - size * 0.4f
        )
        cubicTo(
            center.x + size * 0.5f, center.y - size,
            center.x + size, center.y - size * 0.35f,
            center.x, center.y + size * 0.35f
        )
        close()
    }
    drawPath(path = path, color = color)
}
