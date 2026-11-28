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
 * Rich Sculpted 3D Clay Pet Renderer (#4: 꾸미는 사물들과 동물들이 단순 도형 같지 않도록 입체 디테일 강화)
 * - Sculpted 3D muzzle snout, inner ear folds, chest fur puff, blushing cheeks, toe bean creases,
 *   whiskers (Cat), dorsal crest scales & 4-toed adhesive toe pads (Gecko), collar buckle & metallic tag (Dog).
 * - Multi-stop 3D clay shading with top-left key light, core clay tone, and subsurface rim shadow.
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
    facingDirection: Float = 1f // -1f left, +1f right
) {
    val infiniteTransition = rememberInfiniteTransition(label = "clay_pet_rig_v2")

    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    isLowBatteryYawn -> 2600
                    customization.personality == PetPersonality.ACTIVE -> 900
                    customization.personality == PetPersonality.CALM -> 1650
                    else -> 1200
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "rig_phase_v2"
    )

    val behaviorCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "behavior_cycle_v2"
    )

    val isBlinking = behaviorCycle in 45f..48.5f || behaviorCycle in 88f..91f || isChargingBasking
    val isSpeciesSpecialIdle = !isScruffDragged && !isWalking && (behaviorCycle in 16f..38f || isTappedReaction)

    Canvas(modifier = modifier) {
        val alphaMul = if (isGhostMode) 0.48f else 1f
        val accentColor = PetRepository.accentPaletteFor(customization.species, customization.accentColorIndex)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val unit = size.minDimension / 100f

        // Rich soft studio contact shadow
        val shadowScale = if (isScruffDragged) 0.55f else 1f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x4436281E).copy(alpha = 0.28f * alphaMul),
                    Color(0x1836281E).copy(alpha = 0.10f * alphaMul),
                    Color.Transparent
                ),
                center = Offset(cx, cy + 37f * unit),
                radius = 36f * unit * shadowScale
            ),
            topLeft = Offset(cx - 34f * unit * shadowScale, cy + 29f * unit),
            size = Size(68f * unit * shadowScale, 16f * unit * shadowScale)
        )

        val turnShiftX = sin(Math.toRadians(turntableAngleDeg.toDouble())).toFloat() * 7f * unit +
                (if (isWalking) facingDirection * 2.5f * unit else 0f)

        when (customization.species) {
            PetSpecies.DOG -> drawSculptedClayDog(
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

            PetSpecies.CAT -> drawSculptedClayCat(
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

            PetSpecies.GECKO -> drawSculptedClayGecko(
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

        // Affection Heart Particles on Tap
        if (isTappedReaction) {
            val bounce = abs(sin(phase)) * 7f * unit
            drawClayHeart(
                center = Offset(cx + 28f * unit, cy - 30f * unit - bounce),
                size = 9f * unit,
                color = Color(0xFFFF7A95).copy(alpha = alphaMul)
            )
            drawClayHeart(
                center = Offset(cx - 26f * unit, cy - 24f * unit - bounce * 0.7f),
                size = 7f * unit,
                color = Color(0xFFFFA5B8).copy(alpha = alphaMul)
            )
        }
    }
}

private fun abs(v: Float): Float = if (v < 0f) -v else v

/**
 * Multi-stop 3D clay shader with warm key highlight, velvet core, and ambient rim occlusion.
 */
private fun sculptedClayBrush(
    baseColor: Color,
    center: Offset,
    radius: Float,
    alphaMul: Float = 1f
): Brush {
    val highlight = Color(
        red = (baseColor.red + 0.11f).coerceAtMost(1f),
        green = (baseColor.green + 0.09f).coerceAtMost(1f),
        blue = (baseColor.blue + 0.07f).coerceAtMost(1f),
        alpha = baseColor.alpha * alphaMul
    )
    val core = baseColor.copy(alpha = baseColor.alpha * alphaMul)
    val deepShadow = Color(
        red = (baseColor.red * 0.78f).coerceIn(0f, 1f),
        green = (baseColor.green * 0.74f).coerceIn(0f, 1f),
        blue = (baseColor.blue * 0.70f).coerceIn(0f, 1f),
        alpha = baseColor.alpha * alphaMul
    )
    return Brush.radialGradient(
        colors = listOf(highlight, core, deepShadow),
        center = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f),
        radius = radius * 1.32f
    )
}

/**
 * 1. DETAILED SCULPTED CLAY DOG:
 * Includes sculpted 3D muzzle snout, brow pads, blush cheeks, chest fluff, collar buckle + metallic tag with ring,
 * individual paw pads with toe creases, and realistic floppy/pointed/folded ears with inner ear shading.
 */
private fun DrawScope.drawSculptedClayDog(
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
    val creamWhite = Color(0xFFFFFAF0)
    val warmCreamBelly = Color(0xFFF7EBD9)
    val darkOutline = Color(0x284A3828).copy(alpha = 0.18f * alphaMul)

    val bodyBob = when {
        isScruffDragged -> sin(phase) * 1.8f * u
        isWalking -> abs(sin(phase * 2f)) * -4.2f * u
        isMusicSwaying -> sin(phase) * 2.5f * u
        else -> sin(phase) * 1.2f * u
    }
    val scruffStretchY = if (isScruffDragged) 8.5f * u else if (isChargingBasking) -4f * u else 0f
    val headTiltDeg = when {
        isTappedReaction -> sin(phase * 3f) * 15f
        isMusicSwaying -> sin(phase * 2f) * 10f
        isScruffDragged -> sin(phase) * 4f
        else -> sin(phase * 0.5f) * 3f
    }

    // Scruff pinch fold when held
    if (isScruffDragged) {
        drawOval(
            brush = sculptedClayBrush(creamWhite, Offset(cx, cy - 33f * u), 9f * u, alphaMul),
            topLeft = Offset(cx - 7.5f * u, cy - 37f * u),
            size = Size(15f * u, 11f * u)
        )
    }

    // Sculpted Curved Clay Tail with tip shading
    val tailWag = sin(phase * (if (isTappedReaction || isWalking) 4.5f else 2f)) * 22f
    val tailLen = if (customization.tailShape == TailShape.LONG) 20f * u else 12.5f * u
    rotate(degrees = tailWag, pivot = Offset(cx + 15f * u, cy + 12f * u + bodyBob)) {
        val tailPath = Path().apply {
            moveTo(cx + 14f * u, cy + 13f * u + bodyBob)
            quadraticBezierTo(
                cx + 18f * u + tailLen * 0.6f, cy + 2f * u + bodyBob,
                cx + 14f * u + tailLen, cy - 3f * u + bodyBob
            )
        }
        drawPath(
            path = tailPath,
            brush = sculptedClayBrush(accentColor, Offset(cx + 22f * u, cy + 4f * u + bodyBob), 14f * u, alphaMul),
            style = Stroke(width = 7.8f * u, cap = StrokeCap.Round)
        )
        // White tail tip
        drawCircle(
            brush = sculptedClayBrush(creamWhite, Offset(cx + 14f * u + tailLen, cy - 3f * u + bodyBob), 4.5f * u, alphaMul),
            radius = 3.6f * u,
            center = Offset(cx + 14f * u + tailLen, cy - 3f * u + bodyBob)
        )
    }

    // Hind Legs with sculpted haunches & paw toes
    val legSwing = if (isWalking) sin(phase * 2f) * 5.8f * u else if (isScruffDragged) sin(phase * 2f) * 1.8f * u else 0f
    val legDrop = if (isScruffDragged) 7.5f * u else 0f

    drawSculptedPawLeg(
        x = cx - 14.5f * u,
        y = cy + 18f * u + bodyBob + legDrop - legSwing,
        w = 10f * u,
        h = 15f * u,
        color = warmCreamBelly,
        u = u,
        alphaMul = alphaMul
    )
    drawSculptedPawLeg(
        x = cx + 4.5f * u,
        y = cy + 18f * u + bodyBob + legDrop + legSwing,
        w = 10f * u,
        h = 15f * u,
        color = warmCreamBelly,
        u = u,
        alphaMul = alphaMul
    )

    // Sculpted Pear-shaped 3D Torso + Soft Belly Patch
    val bodyTop = cy + 0.5f * u + bodyBob
    val bodyHeight = 27.5f * u + scruffStretchY
    drawRoundRect(
        brush = sculptedClayBrush(creamWhite, Offset(cx, bodyTop + bodyHeight / 2f), 25f * u, alphaMul),
        topLeft = Offset(cx - 19.5f * u, bodyTop),
        size = Size(39f * u, bodyHeight),
        cornerRadius = CornerRadius(19f * u, 19f * u)
    )
    drawRoundRect(
        color = darkOutline,
        topLeft = Offset(cx - 19.5f * u, bodyTop),
        size = Size(39f * u, bodyHeight),
        cornerRadius = CornerRadius(19f * u, 19f * u),
        style = Stroke(width = 0.9f * u)
    )

    // Sculpted Chest/Belly Fur Puff Volume
    drawOval(
        brush = sculptedClayBrush(warmCreamBelly, Offset(cx, bodyTop + 13f * u), 14f * u, alphaMul),
        topLeft = Offset(cx - 11.5f * u, bodyTop + 5f * u),
        size = Size(23f * u, 17f * u)
    )

    // Custom Spot Patterns on Body
    if (customization.spotPatternCount >= 1) {
        drawOval(
            brush = sculptedClayBrush(accentColor, Offset(cx + 9f * u, bodyTop + 12f * u), 8f * u, alphaMul),
            topLeft = Offset(cx + 3f * u, bodyTop + 7f * u),
            size = Size(12.5f * u, 10.5f * u)
        )
    }
    if (customization.spotPatternCount >= 2) {
        drawOval(
            brush = sculptedClayBrush(accentColor, Offset(cx - 10f * u, bodyTop + 15f * u), 7f * u, alphaMul),
            topLeft = Offset(cx - 15f * u, bodyTop + 11f * u),
            size = Size(10f * u, 8.5f * u)
        )
    }

    // Front Legs with sculpted paws & toe creases
    drawSculptedPawLeg(
        x = cx - 12f * u,
        y = cy + 20.5f * u + bodyBob + legDrop + legSwing,
        w = 9.5f * u,
        h = 15f * u,
        color = creamWhite,
        u = u,
        alphaMul = alphaMul
    )
    drawSculptedPawLeg(
        x = cx + 2.5f * u,
        y = cy + 20.5f * u + bodyBob + legDrop - legSwing,
        w = 9.5f * u,
        h = 15f * u,
        color = creamWhite,
        u = u,
        alphaMul = alphaMul
    )

    // Detailed Collar with Stitch Line, Ring & Metallic Bell/Tag
    val collarY = cy + 2.2f * u + bodyBob
    drawRoundRect(
        brush = sculptedClayBrush(accentColor, Offset(cx, collarY), 18f * u, alphaMul),
        topLeft = Offset(cx - 16.5f * u, collarY),
        size = Size(33f * u, 5.8f * u),
        cornerRadius = CornerRadius(3.2f * u, 3.2f * u)
    )
    // Collar D-ring & shiny silver medal tag
    drawCircle(
        color = Color(0xFFB4BEC6).copy(alpha = alphaMul),
        radius = 2.0f * u,
        center = Offset(cx, collarY + 5.2f * u),
        style = Stroke(width = 1.1f * u)
    )
    drawCircle(
        brush = sculptedClayBrush(Color(0xFFE3EBF0), Offset(cx, collarY + 8.2f * u), 4.8f * u, alphaMul),
        radius = 4.0f * u,
        center = Offset(cx, collarY + 8.2f * u)
    )
    drawCircle(
        color = Color(0xFF9AA6B0).copy(alpha = alphaMul),
        radius = 4.0f * u,
        center = Offset(cx, collarY + 8.2f * u),
        style = Stroke(width = 0.8f * u)
    )

    // Detailed Head with Cheek Jowls, 3D Muzzle Snout, Eyebrows & Ears
    val headCy = cy - 11.5f * u + bodyBob
    rotate(degrees = headTiltDeg, pivot = Offset(cx, headCy)) {
        val earWiggle = sin(phase * 2f) * 5.5f

        // Detailed Ears with Inner Ear Recess
        when (customization.earShape) {
            EarShape.FLOPPY -> {
                rotate(degrees = 14f + earWiggle, pivot = Offset(cx - 18f * u, headCy - 8f * u)) {
                    drawRoundRect(
                        brush = sculptedClayBrush(accentColor, Offset(cx - 24f * u, headCy + 2f * u), 15f * u, alphaMul),
                        topLeft = Offset(cx - 30.5f * u, headCy - 10f * u),
                        size = Size(13.5f * u, 25.5f * u),
                        cornerRadius = CornerRadius(7.5f * u, 7.5f * u)
                    )
                    // Inner ear fold crease
                    drawRoundRect(
                        color = Color(0x28543418).copy(alpha = 0.22f * alphaMul),
                        topLeft = Offset(cx - 27f * u, headCy - 5f * u),
                        size = Size(6.5f * u, 16f * u),
                        cornerRadius = CornerRadius(3.5f * u, 3.5f * u)
                    )
                }
                rotate(degrees = -14f - earWiggle, pivot = Offset(cx + 18f * u, headCy - 8f * u)) {
                    drawRoundRect(
                        brush = sculptedClayBrush(accentColor, Offset(cx + 24f * u, headCy + 2f * u), 15f * u, alphaMul),
                        topLeft = Offset(cx + 17f * u, headCy - 10f * u),
                        size = Size(13.5f * u, 25.5f * u),
                        cornerRadius = CornerRadius(7.5f * u, 7.5f * u)
                    )
                    drawRoundRect(
                        color = Color(0x28543418).copy(alpha = 0.22f * alphaMul),
                        topLeft = Offset(cx + 20.5f * u, headCy - 5f * u),
                        size = Size(6.5f * u, 16f * u),
                        cornerRadius = CornerRadius(3.5f * u, 3.5f * u)
                    )
                }
            }
            EarShape.POINTED -> {
                val leftEar = Path().apply {
                    moveTo(cx - 20f * u, headCy - 8f * u)
                    quadraticBezierTo(cx - 24f * u, headCy - 29f * u, cx - 14f * u, headCy - 28f * u)
                    quadraticBezierTo(cx - 7f * u, headCy - 21f * u, cx - 7f * u, headCy - 13f * u)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + 20f * u, headCy - 8f * u)
                    quadraticBezierTo(cx + 24f * u, headCy - 29f * u, cx + 14f * u, headCy - 28f * u)
                    quadraticBezierTo(cx + 7f * u, headCy - 21f * u, cx + 7f * u, headCy - 13f * u)
                    close()
                }
                drawPath(leftEar, brush = sculptedClayBrush(accentColor, Offset(cx - 15f * u, headCy - 19f * u), 14f * u, alphaMul))
                drawPath(rightEar, brush = sculptedClayBrush(accentColor, Offset(cx + 15f * u, headCy - 19f * u), 14f * u, alphaMul))
                // Pink inner ear cushions
                drawOval(
                    color = Color(0xFFF2B5AA).copy(alpha = 0.75f * alphaMul),
                    topLeft = Offset(cx - 18f * u, headCy - 22f * u),
                    size = Size(6.5f * u, 10f * u)
                )
                drawOval(
                    color = Color(0xFFF2B5AA).copy(alpha = 0.75f * alphaMul),
                    topLeft = Offset(cx + 11.5f * u, headCy - 22f * u),
                    size = Size(6.5f * u, 10f * u)
                )
            }
            EarShape.FOLDED -> {
                drawRoundRect(
                    brush = sculptedClayBrush(accentColor, Offset(cx - 19f * u, headCy - 12f * u), 10f * u, alphaMul),
                    topLeft = Offset(cx - 26f * u, headCy - 16f * u),
                    size = Size(13f * u, 11.5f * u),
                    cornerRadius = CornerRadius(6f * u, 6f * u)
                )
                drawRoundRect(
                    brush = sculptedClayBrush(accentColor, Offset(cx + 19f * u, headCy - 12f * u), 10f * u, alphaMul),
                    topLeft = Offset(cx + 13f * u, headCy - 16f * u),
                    size = Size(13f * u, 11.5f * u),
                    cornerRadius = CornerRadius(6f * u, 6f * u)
                )
            }
        }

        // Main Cranium + Chubby Cheek Pouches (Peanut/Pear 3D head silhouette)
        drawRoundRect(
            brush = sculptedClayBrush(creamWhite, Offset(cx, headCy - 2f * u), 24f * u, alphaMul),
            topLeft = Offset(cx - 21f * u, headCy - 17.5f * u),
            size = Size(42f * u, 31f * u),
            cornerRadius = CornerRadius(17f * u, 17f * u)
        )
        // Lower chubby cheek jowls
        drawRoundRect(
            brush = sculptedClayBrush(creamWhite, Offset(cx, headCy + 5f * u), 25f * u, alphaMul),
            topLeft = Offset(cx - 23.5f * u, headCy - 4f * u),
            size = Size(47f * u, 21f * u),
            cornerRadius = CornerRadius(12f * u, 12f * u)
        )

        if (customization.spotPatternCount >= 3) {
            drawOval(
                brush = sculptedClayBrush(accentColor, Offset(cx - 10f * u, headCy - 4f * u), 8f * u, alphaMul),
                topLeft = Offset(cx - 17.5f * u, headCy - 10f * u),
                size = Size(14f * u, 13f * u)
            )
        }

        // Cute Shiba/Puppy Brow Bean Dots
        drawOval(
            brush = sculptedClayBrush(accentColor, Offset(cx - 8f * u, headCy - 8.5f * u), 3.5f * u, alphaMul),
            topLeft = Offset(cx - 10.5f * u, headCy - 10f * u),
            size = Size(5f * u, 3.2f * u)
        )
        drawOval(
            brush = sculptedClayBrush(accentColor, Offset(cx + 8f * u, headCy - 8.5f * u), 3.5f * u, alphaMul),
            topLeft = Offset(cx + 5.5f * u, headCy - 10f * u),
            size = Size(5f * u, 3.2f * u)
        )

        // Soft Rosy Cheek Blushes
        drawOval(
            color = Color(0x4DFF8E8E).copy(alpha = 0.34f * alphaMul),
            topLeft = Offset(cx - 19.5f * u, headCy + 2.5f * u),
            size = Size(8f * u, 4.8f * u)
        )
        drawOval(
            color = Color(0x4DFF8E8E).copy(alpha = 0.34f * alphaMul),
            topLeft = Offset(cx + 11.5f * u, headCy + 2.5f * u),
            size = Size(8f * u, 4.8f * u)
        )

        // Sculpted 3D Protruding Muzzle Snout Pad
        drawOval(
            brush = sculptedClayBrush(Color(0xFFFFFDF9), Offset(cx, headCy + 5.2f * u), 10f * u, alphaMul),
            topLeft = Offset(cx - 9.5f * u, headCy + 0.5f * u),
            size = Size(19f * u, 11.5f * u)
        )

        // Glossy Dark Bead Eyes with Odd-Eye & Double Specular Highlights
        val leftEyeColor = Color(customization.leftEyeColorHex).copy(alpha = alphaMul)
        val rightEyeColor = (if (customization.isOddEye) Color(customization.rightEyeColorHex) else Color(customization.leftEyeColorHex)).copy(alpha = alphaMul)
        drawDetailedBeadEyes(
            cx = cx,
            eyeY = headCy - 2.2f * u,
            eyeSpacing = 10f * u,
            eyeRadius = 2.9f * u,
            leftColor = leftEyeColor,
            rightColor = rightEyeColor,
            isBlinking = isBlinking,
            u = u
        )

        // Sculpted Button Nose + W-mouth smile + happy pink tongue tip
        drawRoundRect(
            brush = sculptedClayBrush(Color(0xFF2B211D), Offset(cx, headCy + 3.5f * u), 4.5f * u, alphaMul),
            topLeft = Offset(cx - 3.8f * u, headCy + 1.8f * u),
            size = Size(7.6f * u, 5.2f * u),
            cornerRadius = CornerRadius(2.6f * u, 2.6f * u)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.78f * alphaMul),
            radius = 1.0f * u,
            center = Offset(cx - 1.4f * u, headCy + 3.2f * u)
        )
        // Philtrum & W-smile mouth curve
        val mouthPath = Path().apply {
            moveTo(cx, headCy + 6.8f * u)
            lineTo(cx, headCy + 8.8f * u)
            moveTo(cx - 4.5f * u, headCy + 8.5f * u)
            quadraticBezierTo(cx - 2.2f * u, headCy + 10.6f * u, cx, headCy + 8.8f * u)
            quadraticBezierTo(cx + 2.2f * u, headCy + 10.6f * u, cx + 4.5f * u, headCy + 8.5f * u)
        }
        drawPath(
            path = mouthPath,
            color = Color(0xFF4A3830).copy(alpha = 0.85f * alphaMul),
            style = Stroke(width = 1.15f * u, cap = StrokeCap.Round)
        )
        // Cute pink tongue peeking out when happy/tapped
        if (isTappedReaction || isWalking) {
            drawRoundRect(
                brush = sculptedClayBrush(Color(0xFFFF889E), Offset(cx, headCy + 10.2f * u), 4f * u, alphaMul),
                topLeft = Offset(cx - 2.4f * u, headCy + 9.0f * u),
                size = Size(4.8f * u, 4.2f * u),
                cornerRadius = CornerRadius(2.4f * u, 2.4f * u)
            )
        }

        // Occasional Mini-Room Toy carried in mouth
        if (carriedToyName != null) {
            drawRoundRect(
                brush = sculptedClayBrush(Color(0xFFF7E1A8), Offset(cx, headCy + 11.5f * u), 10f * u, alphaMul),
                topLeft = Offset(cx - 9f * u, headCy + 9.5f * u),
                size = Size(18f * u, 4.8f * u),
                cornerRadius = CornerRadius(2.4f * u, 2.4f * u)
            )
            drawCircle(
                brush = sculptedClayBrush(Color(0xFFF7E1A8), Offset(cx - 9f * u, headCy + 11.8f * u), 4f * u, alphaMul),
                radius = 3.5f * u,
                center = Offset(cx - 9f * u, headCy + 11.8f * u)
            )
            drawCircle(
                brush = sculptedClayBrush(Color(0xFFF7E1A8), Offset(cx + 9f * u, headCy + 11.8f * u), 4f * u, alphaMul),
                radius = 3.5f * u,
                center = Offset(cx + 9f * u, headCy + 11.8f * u)
            )
        }
    }
}

/**
 * 2. DETAILED SCULPTED CLAY CAT:
 * Includes pink inner ear triangles, tabby forehead stripes / calico patches, sculpted whisker pads,
 * 3 whiskers on each cheek, pink bell collar, paw-licking grooming animation with pink paw pads, and striped curved tail.
 */
private fun DrawScope.drawSculptedClayCat(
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
    val creamBase = Color(0xFFFFFAF2)
    val softGrayPatch = Color(0xFFAAB4BE)
    val bodyBob = when {
        isScruffDragged -> sin(phase) * 1.5f * u
        isWalking -> abs(sin(phase * 2f)) * -3.5f * u
        isMusicSwaying -> sin(phase) * 2.5f * u
        else -> sin(phase) * 1.0f * u
    }
    val scruffStretch = if (isScruffDragged) 11.5f * u else if (isChargingBasking) -4.5f * u else 0f

    // Sleek Curved Feline Tail with Tip Accent
    val tailSway = sin(phase * 1.6f) * 16f
    rotate(degrees = tailSway, pivot = Offset(cx + 15f * u, cy + 16f * u + bodyBob)) {
        val tailPath = Path().apply {
            moveTo(cx + 14f * u, cy + 16f * u + bodyBob)
            cubicTo(
                cx + 29f * u, cy + 14f * u + bodyBob,
                cx + 34f * u, cy - 5f * u + bodyBob,
                cx + 24f * u, cy - 11f * u + bodyBob
            )
        }
        drawPath(
            path = tailPath,
            color = accentColor.copy(alpha = alphaMul),
            style = Stroke(width = 6.8f * u, cap = StrokeCap.Round)
        )
        drawCircle(
            brush = sculptedClayBrush(creamBase, Offset(cx + 24f * u, cy - 11f * u + bodyBob), 4.5f * u, alphaMul),
            radius = 3.5f * u,
            center = Offset(cx + 24f * u, cy - 11f * u + bodyBob)
        )
    }

    val legDrop = if (isScruffDragged) 9.5f * u else 0f
    val legWalk = if (isWalking) sin(phase * 2f) * 5.0f * u else 0f

    // Hind paws with toe creases
    drawSculptedPawLeg(
        x = cx - 14f * u,
        y = cy + 19f * u + bodyBob + legDrop - legWalk,
        w = 8.8f * u,
        h = 14f * u,
        color = creamBase,
        u = u,
        alphaMul = alphaMul
    )
    drawSculptedPawLeg(
        x = cx + 5.2f * u,
        y = cy + 19f * u + bodyBob + legDrop + legWalk,
        w = 8.8f * u,
        h = 14f * u,
        color = creamBase,
        u = u,
        alphaMul = alphaMul
    )

    // Sculpted Feline Torso + Chest Puff
    val bodyTop = cy + 1f * u + bodyBob
    val bodyH = 26.5f * u + scruffStretch
    drawRoundRect(
        brush = sculptedClayBrush(creamBase, Offset(cx, bodyTop + bodyH / 2f), 23f * u, alphaMul),
        topLeft = Offset(cx - 18f * u, bodyTop),
        size = Size(36f * u, bodyH),
        cornerRadius = CornerRadius(17.5f * u, 17.5f * u)
    )
    // Calico Patches
    drawOval(
        brush = sculptedClayBrush(accentColor, Offset(cx - 8f * u, bodyTop + 10f * u), 9f * u, alphaMul),
        topLeft = Offset(cx - 15f * u, bodyTop + 5f * u),
        size = Size(13f * u, 11f * u)
    )
    if (customization.spotPatternCount >= 2) {
        drawOval(
            brush = sculptedClayBrush(softGrayPatch, Offset(cx + 9f * u, bodyTop + 14f * u), 8f * u, alphaMul),
            topLeft = Offset(cx + 3f * u, bodyTop + 9f * u),
            size = Size(12f * u, 10f * u)
        )
    }

    // Left front paw
    drawSculptedPawLeg(
        x = cx - 10.5f * u,
        y = cy + 20.5f * u + bodyBob + legDrop + legWalk,
        w = 8.5f * u,
        h = 14f * u,
        color = creamBase,
        u = u,
        alphaMul = alphaMul
    )

    // Right front paw: raised to cheek with visible pink toe beans when grooming!
    if (isGrooming && !isScruffDragged) {
        val groomBob = sin(phase * 3f) * 2.4f * u
        val pawX = cx + 8f * u
        val pawY = cy - 5f * u + bodyBob + groomBob
        drawRoundRect(
            brush = sculptedClayBrush(creamBase, Offset(pawX + 4f * u, pawY + 6f * u), 7f * u, alphaMul),
            topLeft = Offset(pawX, pawY),
            size = Size(9f * u, 12.5f * u),
            cornerRadius = CornerRadius(4.5f * u, 4.5f * u)
        )
        // Pink Toe Bean Pad on raised grooming paw
        drawCircle(
            color = Color(0xFFF49AA2).copy(alpha = alphaMul),
            radius = 2.1f * u,
            center = Offset(pawX + 4.5f * u, pawY + 3.8f * u)
        )
    } else {
        drawSculptedPawLeg(
            x = cx + 2.0f * u,
            y = cy + 20.5f * u + bodyBob + legDrop - legWalk,
            w = 8.5f * u,
            h = 14f * u,
            color = creamBase,
            u = u,
            alphaMul = alphaMul
        )
    }

    // Pastel Collar & Golden Jingle Bell
    val collarY = cy + 2.2f * u + bodyBob
    drawRoundRect(
        brush = sculptedClayBrush(Color(0xFFF39A8E), Offset(cx, collarY), 15f * u, alphaMul),
        topLeft = Offset(cx - 15f * u, collarY),
        size = Size(30f * u, 4.8f * u),
        cornerRadius = CornerRadius(2.4f * u, 2.4f * u)
    )
    drawCircle(
        brush = sculptedClayBrush(Color(0xFFF7CE5B), Offset(cx, collarY + 5.8f * u), 4f * u, alphaMul),
        radius = 3.5f * u,
        center = Offset(cx, collarY + 5.8f * u)
    )
    drawLine(
        color = Color(0xFF7D5A18).copy(alpha = alphaMul),
        start = Offset(cx - 2f * u, collarY + 6.2f * u),
        end = Offset(cx + 2f * u, collarY + 6.2f * u),
        strokeWidth = 1f * u,
        cap = StrokeCap.Round
    )

    // Sculpted Cat Head with Inner Ear Triangles, Forehead Tabby Marks, Whisker Pads & Whiskers
    val headCy = cy - 11.5f * u + bodyBob
    val headTilt = when {
        isGrooming -> 11f + sin(phase * 3f) * 5f
        isTappedReaction -> sin(phase * 3f) * 14f
        isMusicSwaying -> sin(phase * 2f) * 10f
        else -> sin(phase * 0.6f) * 2.5f
    }

    rotate(degrees = headTilt, pivot = Offset(cx, headCy)) {
        val earFoldOffset = if (customization.earShape == EarShape.FOLDED) 5.5f * u else 0f
        // Outer Cat Ears
        val leftEarPath = Path().apply {
            moveTo(cx - 19.5f * u, headCy - 5f * u)
            lineTo(cx - 17f * u, headCy - 25.5f * u + earFoldOffset)
            lineTo(cx - 4f * u, headCy - 14.5f * u)
            close()
        }
        val rightEarPath = Path().apply {
            moveTo(cx + 19.5f * u, headCy - 5f * u)
            lineTo(cx + 17f * u, headCy - 25.5f * u + earFoldOffset)
            lineTo(cx + 4f * u, headCy - 14.5f * u)
            close()
        }
        drawPath(leftEarPath, brush = sculptedClayBrush(accentColor, Offset(cx - 14f * u, headCy - 16f * u), 13f * u, alphaMul))
        drawPath(rightEarPath, brush = sculptedClayBrush(softGrayPatch, Offset(cx + 14f * u, headCy - 16f * u), 13f * u, alphaMul))

        // Inner Pink Ear Cushions
        val leftInnerEar = Path().apply {
            moveTo(cx - 17f * u, headCy - 8f * u)
            lineTo(cx - 15.5f * u, headCy - 21f * u + earFoldOffset)
            lineTo(cx - 7.5f * u, headCy - 14f * u)
            close()
        }
        val rightInnerEar = Path().apply {
            moveTo(cx + 17f * u, headCy - 8f * u)
            lineTo(cx + 15.5f * u, headCy - 21f * u + earFoldOffset)
            lineTo(cx + 7.5f * u, headCy - 14f * u)
            close()
        }
        drawPath(leftInnerEar, color = Color(0xFFF5B5AE).copy(alpha = 0.85f * alphaMul))
        drawPath(rightInnerEar, color = Color(0xFFF5B5AE).copy(alpha = 0.85f * alphaMul))

        // Sculpted Rounded Cat Head
        drawRoundRect(
            brush = sculptedClayBrush(creamBase, Offset(cx, headCy), 23f * u, alphaMul),
            topLeft = Offset(cx - 21f * u, headCy - 16.5f * u),
            size = Size(42f * u, 31.5f * u),
            cornerRadius = CornerRadius(17f * u, 17f * u)
        )

        // Calico forehead patches & Tabby Stripes
        drawOval(
            brush = sculptedClayBrush(accentColor, Offset(cx - 11f * u, headCy - 10f * u), 8f * u, alphaMul),
            topLeft = Offset(cx - 18f * u, headCy - 15f * u),
            size = Size(13f * u, 11f * u)
        )
        drawOval(
            brush = sculptedClayBrush(softGrayPatch, Offset(cx + 11f * u, headCy - 10f * u), 7f * u, alphaMul),
            topLeft = Offset(cx + 5f * u, headCy - 15f * u),
            size = Size(12f * u, 10f * u)
        )
        // Forehead Tabby 'M' Stripes
        for (s in -1..1) {
            drawLine(
                color = accentColor.copy(alpha = 0.85f * alphaMul),
                start = Offset(cx + s * 3.2f * u, headCy - 13.5f * u),
                end = Offset(cx + s * 2.4f * u, headCy - 8.5f * u),
                strokeWidth = 1.6f * u,
                cap = StrokeCap.Round
            )
        }

        // Detailed Glossy Bead Eyes (supports Odd-Eye)
        val leftEyeColor = Color(customization.leftEyeColorHex).copy(alpha = alphaMul)
        val rightEyeColor = (if (customization.isOddEye) Color(customization.rightEyeColorHex) else Color(customization.leftEyeColorHex)).copy(alpha = alphaMul)
        drawDetailedBeadEyes(
            cx = cx,
            eyeY = headCy - 1.8f * u,
            eyeSpacing = 9.5f * u,
            eyeRadius = 2.8f * u,
            leftColor = leftEyeColor,
            rightColor = rightEyeColor,
            isBlinking = isBlinking || isGrooming,
            u = u
        )

        // Sculpted Plump Whisker Pads (ω) + Pink Triangular Nose
        drawCircle(
            brush = sculptedClayBrush(Color(0xFFFFFDF9), Offset(cx - 3.5f * u, headCy + 5.2f * u), 5f * u, alphaMul),
            radius = 4.2f * u,
            center = Offset(cx - 3.5f * u, headCy + 5.2f * u)
        )
        drawCircle(
            brush = sculptedClayBrush(Color(0xFFFFFDF9), Offset(cx + 3.5f * u, headCy + 5.2f * u), 5f * u, alphaMul),
            radius = 4.2f * u,
            center = Offset(cx + 3.5f * u, headCy + 5.2f * u)
        )
        drawOval(
            color = Color(0xFFE88E84).copy(alpha = alphaMul),
            topLeft = Offset(cx - 2.6f * u, headCy + 2.0f * u),
            size = Size(5.2f * u, 3.5f * u)
        )

        // Sculpted Cat Whiskers (Left & Right pairs)
        val whiskerColor = Color(0x886E5D52).copy(alpha = 0.55f * alphaMul)
        for (wIdx in -1..1) {
            val wy = headCy + (3.2f + wIdx * 2.2f) * u
            drawLine(
                color = whiskerColor,
                start = Offset(cx - 14f * u, wy - 0.5f * u),
                end = Offset(cx - 24f * u, wy + wIdx * 1.4f * u),
                strokeWidth = 1.0f * u,
                cap = StrokeCap.Round
            )
            drawLine(
                color = whiskerColor,
                start = Offset(cx + 14f * u, wy - 0.5f * u),
                end = Offset(cx + 24f * u, wy + wIdx * 1.4f * u),
                strokeWidth = 1.0f * u,
                cap = StrokeCap.Round
            )
        }
    }

    // Occasional Mini-Room Toy Crossover: Wound Pastel Yarn Ball with thread lines
    if (carriedToyName != null) {
        val rollX = sin(phase * 2f) * 4f * u
        val ballCenter = Offset(cx + 16f * u + rollX, cy + 28f * u)
        drawCircle(
            brush = sculptedClayBrush(Color(0xFFFFA5B8), ballCenter, 8.5f * u, alphaMul),
            radius = 7.2f * u,
            center = ballCenter
        )
        drawArc(
            color = Color(0xFFD96B84).copy(alpha = alphaMul),
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(ballCenter.x - 5f * u, ballCenter.y - 5f * u),
            size = Size(10f * u, 10f * u),
            style = Stroke(width = 1.2f * u, cap = StrokeCap.Round)
        )
    }
}

/**
 * 3. DETAILED SCULPTED CLAY GECKO (Crested Gecko / Leopard Gecko hybrid):
 * - Crown crest ridges along head & dorsal spine dots
 * - Splayed reptile limbs with 4 tiny adhesive toe pads per foot
 * - Banded plump segmented S-curve tail (Lateral Undulation locomotion)
 * - Signature Pink Tongue extending out to lick its own glossy eyeball!
 */
private fun DrawScope.drawSculptedClayGecko(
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
    val ridgeSpotColor = Color(0xFFD89E3A)

    val sCurveAmp = when {
        isWalking -> 7.2f * u
        isMusicSwaying -> 5.0f * u
        isChargingBasking -> 1.5f * u
        else -> 3.2f * u
    }
    val sWave1 = sin(phase * 2f) * sCurveAmp
    val sWave2 = sin(phase * 2f - 1.4f) * sCurveAmp
    val baskingSquashY = if (isChargingBasking) 4.5f * u else 0f

    if (isChargingBasking) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x66FF9E44), Color.Transparent),
                center = Offset(cx, cy + 16f * u),
                radius = 40f * u
            ),
            topLeft = Offset(cx - 38f * u, cy + 2f * u),
            size = Size(76f * u, 28f * u)
        )
    }

    // Banded Segmented Plump S-curve Gecko Tail
    val tailScale = if (customization.tailShape == TailShape.PLUMP_GECKO) 1.25f else 0.88f
    for (i in 1..6) {
        val t = i / 6f
        val segX = cx + 9f * u + t * 24f * u
        val segY = cy + 14f * u + baskingSquashY + sin(phase * 2f - t * 3.3f) * sCurveAmp
        val segRadius = (7.6f - i * 0.92f) * u * tailScale
        val segColor = if (i % 2 == 0) ridgeSpotColor else accentColor
        drawCircle(
            brush = sculptedClayBrush(segColor, Offset(segX, segY), segRadius * 1.25f, alphaMul),
            radius = segRadius,
            center = Offset(segX, segY)
        )
    }

    // Splayed Reptile Legs with 4 Adhesive Gecko Toe Pads on each foot
    val gaitOffset = if (isWalking) sin(phase * 2f) * 5.2f * u else 0f
    val tuckIn = if (isScruffDragged) 3.5f * u else 0f

    drawGeckoFootLimb(
        x = cx - 19f * u + tuckIn,
        y = cy + 14f * u + baskingSquashY - gaitOffset,
        isLeft = true,
        color = accentColor,
        u = u,
        alphaMul = alphaMul
    )
    drawGeckoFootLimb(
        x = cx + 10f * u - tuckIn,
        y = cy + 14f * u + baskingSquashY + gaitOffset,
        isLeft = false,
        color = accentColor,
        u = u,
        alphaMul = alphaMul
    )
    drawGeckoFootLimb(
        x = cx - 22f * u + tuckIn,
        y = cy + 2f * u + baskingSquashY + gaitOffset,
        isLeft = true,
        color = accentColor,
        u = u,
        alphaMul = alphaMul
    )
    drawGeckoFootLimb(
        x = cx + 12f * u - tuckIn,
        y = cy + 2f * u + baskingSquashY - gaitOffset,
        isLeft = false,
        color = accentColor,
        u = u,
        alphaMul = alphaMul
    )

    // S-curve Undulating Gecko Torso + Dorsal Spine Crest Dots
    val torsoCenter = Offset(cx + sWave2 * 0.5f, cy + 8f * u + baskingSquashY)
    drawOval(
        brush = sculptedClayBrush(accentColor, torsoCenter, 24f * u, alphaMul),
        topLeft = Offset(torsoCenter.x - 16f * u, cy - 3.5f * u + baskingSquashY),
        size = Size(32f * u, 25f * u)
    )
    drawOval(
        brush = sculptedClayBrush(creamBelly, torsoCenter, 16f * u, alphaMul),
        topLeft = Offset(torsoCenter.x - 10.5f * u, cy + 1.5f * u + baskingSquashY),
        size = Size(21f * u, 16.5f * u)
    )

    // Dorsal spine ridge bumps & leopard spots
    for (d in 0..3) {
        val dy = cy + (1f + d * 4.2f) * u + baskingSquashY
        val dx = torsoCenter.x + sin(d.toFloat()) * 1.8f * u
        drawCircle(
            brush = sculptedClayBrush(ridgeSpotColor, Offset(dx, dy), 3.2f * u, alphaMul),
            radius = 2.4f * u,
            center = Offset(dx, dy)
        )
    }
    for (s in 0 until customization.spotPatternCount) {
        val sx = torsoCenter.x - 6f * u + (s * 5.8f * u)
        val sy = cy + (4.5f + s * 3.2f) * u + baskingSquashY
        drawCircle(
            brush = sculptedClayBrush(ridgeSpotColor, Offset(sx, sy), 3.8f * u, alphaMul),
            radius = 3.0f * u,
            center = Offset(sx, sy)
        )
    }

    // Sculpted Crested Gecko Head with Eyebrow Crest Ridges
    val headX = cx - 2f * u + sWave1 * 0.45f
    val headY = cy - 9.5f * u + baskingSquashY
    withTransform({
        rotate(degrees = (sWave1 * 1.4f), pivot = Offset(headX, headY))
    }) {
        // Crown crest frills on sides of gecko head
        for (c in -1..1) {
            drawCircle(
                brush = sculptedClayBrush(ridgeSpotColor, Offset(headX - 18f * u, headY + c * 4.2f * u), 3.8f * u, alphaMul),
                radius = 3.0f * u,
                center = Offset(headX - 18f * u, headY + c * 4.2f * u)
            )
            drawCircle(
                brush = sculptedClayBrush(ridgeSpotColor, Offset(headX + 18f * u, headY + c * 4.2f * u), 3.8f * u, alphaMul),
                radius = 3.0f * u,
                center = Offset(headX + 18f * u, headY + c * 4.2f * u)
            )
        }

        drawRoundRect(
            brush = sculptedClayBrush(accentColor, Offset(headX, headY), 23f * u, alphaMul),
            topLeft = Offset(headX - 19f * u, headY - 14.5f * u),
            size = Size(38f * u, 28f * u),
            cornerRadius = CornerRadius(15f * u, 15f * u)
        )

        // Wide-set Glossy Reptile Bead Eyes + Brow Ridges
        val leftEyeColor = Color(customization.leftEyeColorHex).copy(alpha = alphaMul)
        val rightEyeColor = (if (customization.isOddEye) Color(customization.rightEyeColorHex) else Color(customization.leftEyeColorHex)).copy(alpha = alphaMul)
        val rightEyePos = Offset(headX + 10.6f * u, headY - 1.5f * u)

        drawDetailedBeadEyes(
            cx = headX,
            eyeY = headY - 1.5f * u,
            eyeSpacing = 10.6f * u,
            eyeRadius = 3.2f * u,
            leftColor = leftEyeColor,
            rightColor = rightEyeColor,
            isBlinking = isBlinking,
            u = u
        )

        // Cute Gecko Smile Line & Nostrils
        drawCircle(
            color = Color(0xFF5A4632).copy(alpha = 0.75f * alphaMul),
            radius = 0.9f * u,
            center = Offset(headX - 3.5f * u, headY + 4.5f * u)
        )
        drawCircle(
            color = Color(0xFF5A4632).copy(alpha = 0.75f * alphaMul),
            radius = 0.9f * u,
            center = Offset(headX + 3.5f * u, headY + 4.5f * u)
        )
        val smilePath = Path().apply {
            moveTo(headX - 6f * u, headY + 7.2f * u)
            quadraticBezierTo(headX, headY + 10.2f * u, headX + 6f * u, headY + 7.2f * u)
        }
        drawPath(
            path = smilePath,
            color = Color(0xFF6B533B).copy(alpha = 0.75f * alphaMul),
            style = Stroke(width = 1.1f * u, cap = StrokeCap.Round)
        )

        // SIGNATURE GECKO ACTION: Pink Tongue extending to lick its own eyeball!
        if (isLickingEye || isTappedReaction) {
            val lickProgress = (sin(phase * 3f) + 1f) / 2f
            val mouthStart = Offset(headX + 4f * u, headY + 7.8f * u)
            val targetEye = Offset(
                x = mouthStart.x + (rightEyePos.x - mouthStart.x) * (0.45f + 0.55f * lickProgress),
                y = mouthStart.y + (rightEyePos.y - mouthStart.y) * (0.45f + 0.55f * lickProgress)
            )
            val tonguePath = Path().apply {
                moveTo(mouthStart.x, mouthStart.y)
                quadraticBezierTo(
                    headX + 14.5f * u,
                    headY + 5f * u,
                    targetEye.x,
                    targetEye.y
                )
            }
            drawPath(
                path = tonguePath,
                color = Color(0xFFFF859D).copy(alpha = alphaMul),
                style = Stroke(width = 3.6f * u, cap = StrokeCap.Round)
            )
            drawCircle(
                brush = sculptedClayBrush(Color(0xFFFF6B88), targetEye, 3.8f * u, alphaMul),
                radius = 2.8f * u,
                center = targetEye
            )
        }
    }
}

private fun DrawScope.drawSculptedPawLeg(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    color: Color,
    u: Float,
    alphaMul: Float
) {
    drawRoundRect(
        brush = sculptedClayBrush(color, Offset(x + w / 2f, y + h / 2f), w, alphaMul),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = CornerRadius(w / 2f, w / 2f)
    )
    // Plump lower paw pad + 2 subtle toe division lines
    val pawY = y + h - 4.2f * u
    drawOval(
        brush = sculptedClayBrush(color, Offset(x + w / 2f, pawY + 2f * u), w * 0.7f, alphaMul),
        topLeft = Offset(x - 0.6f * u, pawY),
        size = Size(w + 1.2f * u, 4.8f * u)
    )
    val creaseColor = Color(0x335A4636).copy(alpha = 0.28f * alphaMul)
    drawLine(
        color = creaseColor,
        start = Offset(x + w * 0.36f, pawY + 1.5f * u),
        end = Offset(x + w * 0.36f, pawY + 4.3f * u),
        strokeWidth = 0.9f * u,
        cap = StrokeCap.Round
    )
    drawLine(
        color = creaseColor,
        start = Offset(x + w * 0.64f, pawY + 1.5f * u),
        end = Offset(x + w * 0.64f, pawY + 4.3f * u),
        strokeWidth = 0.9f * u,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawGeckoFootLimb(
    x: Float,
    y: Float,
    isLeft: Boolean,
    color: Color,
    u: Float,
    alphaMul: Float
) {
    drawRoundRect(
        brush = sculptedClayBrush(color, Offset(x + 5f * u, y + 3.5f * u), 8f * u, alphaMul),
        topLeft = Offset(x, y),
        size = Size(11f * u, 7f * u),
        cornerRadius = CornerRadius(3.5f * u, 3.5f * u)
    )
    // 3 Tiny rounded gecko adhesive toe pads on outer tip
    val toeBaseX = if (isLeft) x - 1.5f * u else x + 12.5f * u
    for (t in -1..1) {
        drawCircle(
            brush = sculptedClayBrush(Color(0xFFFFF5D6), Offset(toeBaseX, y + 3.5f * u + t * 2.3f * u), 2.2f * u, alphaMul),
            radius = 1.45f * u,
            center = Offset(toeBaseX, y + 3.5f * u + t * 2.3f * u)
        )
    }
}

private fun DrawScope.drawDetailedBeadEyes(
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
            strokeWidth = 1.7f * u,
            cap = StrokeCap.Round
        )
        drawLine(
            color = rightColor,
            start = Offset(rightCenter.x - eyeRadius, rightCenter.y),
            end = Offset(rightCenter.x + eyeRadius, rightCenter.y),
            strokeWidth = 1.7f * u,
            cap = StrokeCap.Round
        )
    } else {
        // Subtle eye socket shadow
        drawCircle(color = Color(0x18000000), radius = eyeRadius * 1.18f, center = leftCenter)
        drawCircle(color = Color(0x18000000), radius = eyeRadius * 1.18f, center = rightCenter)

        // Glossy Dark Bead Eyes with Primary & Secondary Catchlights
        drawCircle(color = leftColor, radius = eyeRadius, center = leftCenter)
        drawCircle(
            color = Color.White.copy(alpha = 0.95f),
            radius = eyeRadius * 0.36f,
            center = Offset(leftCenter.x - eyeRadius * 0.32f, leftCenter.y - eyeRadius * 0.32f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = eyeRadius * 0.16f,
            center = Offset(leftCenter.x + eyeRadius * 0.30f, leftCenter.y + eyeRadius * 0.30f)
        )

        drawCircle(color = rightColor, radius = eyeRadius, center = rightCenter)
        drawCircle(
            color = Color.White.copy(alpha = 0.95f),
            radius = eyeRadius * 0.36f,
            center = Offset(rightCenter.x - eyeRadius * 0.32f, rightCenter.y - eyeRadius * 0.32f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = eyeRadius * 0.16f,
            center = Offset(rightCenter.x + eyeRadius * 0.30f, rightCenter.y + eyeRadius * 0.30f)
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
