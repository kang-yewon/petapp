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
 * Multi-Pose Animal Renderer built directly from the user's 6 newly uploaded reference images:
 *
 * 1. GECKO (Image 1: `media_1795846193436_c0ec3050.jpg`):
 *    - Vertical top-down Harlequin Crested Gecko with bold black outline (`#18110D`).
 *    - Bulging ice-blue eyes (`#C4E0F2`) with vertical black slit pupils on the left & right sides of the head, plus 2 tiny nostrils at the snout tip.
 *    - Crown crest spikes at the back cheeks, warm tan diamond patch on the head (`#B48962`), pale cream body (`#F5E6C8`),
 *      and two wavy chocolate-brown longitudinal dorsal stripes (`#84583B`) running down the back + scattered brown spots.
 *    - 4 splayed legs with 5 rounded toes each (with darker brown toe tips & knee bands) and motion arc lines `((` when crawling.
 *    - Pose B (right gecko in Image 1): Pink curled tongue licking over the snout/eye with 3 action lines!
 *
 * 2. DOG (Image 2: `media_1795846292519_61deb935.jpg` — 7-Pose Golden Puppy Sheet):
 *    - Cream-golden puppy (`#FFE5B4`) with bold dark outline (`#18110D`).
 *    - Pose 1 (Walking Left / Right): 4-legged side-profile trot with floppy ear, upturned tail, and `((` motion lines.
 *    - Pose 2 (Looking Back / Head Turn): Standing and turning head over shoulder with `((` ear/head motion lines.
 *    - Pose 3 (Sniffing Up / Howling): Tilting snout upward ~40° sniffing the air.
 *    - Pose 4 (Barking): Open mouth barking upward with 3 radiating bark lines.
 *    - Pose 5 (Sitting Front): Sitting facing forward with floppy ears, round dot eyes, large black oval nose, front leg lines, and wagging tail on right.
 *
 * 3. CAT (Images 3, 4, 5: `0815526e.jpg`, `a1379211.jpg`, `88d8b434.jpg` — Siamese Cat Sheet):
 *    - Creamy off-white body (`#FAF6F0`) with bold dark espresso outline (`#251812`) and soft airbrushed Seal-Brown points (`#6E5544`)
 *      on the face mask, ears, all 4 paws, and upright curved tail!
 *    - Pose 1 (Walking Left / Right, Image 4): 4-legged side-profile walk with brown face mask, brown socks on all 4 paws, upright brown tail, 2 whiskers, and `((` motion lines.
 *    - Pose 2 (Grooming Paw, Image 3): Sitting with closed happy `︶` eyes, pink tongue licking a raised brown front paw!
 *    - Pose 3 (Sitting Front, Image 5 Left): Sitting facing forward with soft brown mask gradient around eyes & `ω` mouth, 3 whiskers per side, and brown socks.
 *    - Pose 4 (Meowing / Looking Up, Image 5 Right): Standing in profile tilting head upward with `))` meow lines.
 *
 * 4. HEART PARTICLES (Image 7: `media_1795846781756_87456a47.png`):
 *    - Thick dark espresso-brown outline (`#26160C`) with coral-salmon pink fill (`#FF8B7B`).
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
    facingDirection: Float = 1f, // -1f left, +1f right
    idleActionVariant: Int = 0   // 0: Normal Sit/Stand, 1: Groom/LookBack, 2: Bark/Meow/Lick, 3: SniffUp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pet_sheet_anim")

    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    isLowBatteryYawn -> 1800
                    customization.personality == PetPersonality.ACTIVE -> 680
                    customization.personality == PetPersonality.CALM -> 1150
                    else -> 880
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "walk_phase"
    )

    val blinkCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blink_cycle"
    )
    val isBlinking = blinkCycle in 47f..50f || blinkCycle in 92f..95f

    Canvas(modifier = modifier) {
        val alphaMul = if (isGhostMode) 0.48f else 1f
        val baseColor = PetRepository.accentPaletteFor(customization.species, customization.accentColorIndex)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val u = size.minDimension / 100f

        // Subtle soft ground shadow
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

        when (customization.species) {
            PetSpecies.DOG -> drawGoldenPuppySheetModel(
                cx = cx + turnShiftX,
                cy = cy,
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
                cy = cy,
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
                cy = cy,
                u = u,
                customization = customization,
                creamBase = baseColor,
                phase = phase,
                isWalking = isWalking,
                isBlinking = isBlinking,
                isTappedReaction = isTappedReaction,
                isScruffDragged = isScruffDragged,
                idleActionVariant = idleActionVariant,
                alphaMul = alphaMul
            )
        }

        // Heart particles matching Image 7 (Thick Dark Brown Outline + Coral Pink Fill)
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

/**
 * Draws the exact Heart from Image 7 (`media_1795846781756_87456a47.png`):
 * Thick dark brown outline (`#26160C`) + coral-salmon pink center (`#FF8B7B`).
 */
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

/**
 * ====================================================================================
 * 1. GOLDEN PUPPY SHEET MODEL (Image 2: `media_1795846292519_61deb935.jpg`)
 * - When walking (`isWalking = true`): Renders the 4-legged side-profile walking puppy
 *   facing Left or Right (`facingDirection`), with alternating stride legs, upturned tail,
 *   floppy ear, and `((` motion lines behind the hind legs.
 * - When barking/tapped (`isTappedReaction || idleActionVariant == 2`): Side-profile puppy
 *   tilting head up with open mouth and 3 radiating bark lines!
 * - When sniffing/looking back (`idleActionVariant == 1 || idleActionVariant == 3`):
 *   Side-profile puppy looking up or turning head with `((` motion arcs.
 * - When sitting idle (`idleActionVariant == 0`): Front-facing sitting puppy (bottom-right of Image 2)
 *   with floppy ears, dot eyes, large black oval nose, vertical front leg lines, and tail wagging on side.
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
    val strokeW = 3.5f * u
    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // Choose between Front-Sitting Pose vs Side-Profile Action/Walking Pose from Image 2
    val useFrontSittingPose = !isWalking && !isTappedReaction && !isScruffDragged && idleActionVariant == 0

    if (useFrontSittingPose) {
        // BOTTOM-RIGHT POSE OF IMAGE 2: Front-facing sitting golden puppy
        val tailWag = sin(phase) * 10f
        // Tail sticking out on the right hip
        rotate(degrees = tailWag, pivot = Offset(cx + 15f * u, cy + 25f * u)) {
            val tailPath = Path().apply {
                moveTo(cx + 15f * u, cy + 26f * u)
                cubicTo(cx + 27f * u, cy + 20f * u, cx + 28f * u, cy + 8f * u, cx + 22f * u, cy + 8f * u)
                cubicTo(cx + 18f * u, cy + 12f * u, cx + 17f * u, cy + 19f * u, cx + 13f * u, cy + 21f * u)
                close()
            }
            drawPath(tailPath, color = fill)
            drawPath(tailPath, color = outline, style = stroke)
        }

        // Hind haunches / back paws on left and right sides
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
        drawPath(chestPath, color = outline, style = stroke)

        // Vertical inner front leg lines (exact detail from bottom-right of Image 2)
        drawLine(color = outline, start = Offset(cx - 7.5f * u, cy + 13f * u), end = Offset(cx - 8.5f * u, cy + 36f * u), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx + 7.5f * u, cy + 13f * u), end = Offset(cx + 8.5f * u, cy + 36f * u), strokeWidth = strokeW, cap = StrokeCap.Round)

        // Head & Floppy Ears (Front view)
        val headY = cy - 17f * u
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

        val headOval = Path().apply {
            moveTo(cx - 14f * u, headY + 5f * u)
            cubicTo(cx - 17f * u, headY - 14f * u, cx + 17f * u, headY - 14f * u, cx + 14f * u, headY + 5f * u)
            cubicTo(cx + 13f * u, headY + 15f * u, cx - 13f * u, headY + 15f * u, cx - 14f * u, headY + 5f * u)
            close()
        }
        drawPath(headOval, color = fill)
        drawPath(headOval, color = outline, style = stroke)

        // Eyes & Big Oval Black Nose
        if (isBlinking) {
            drawLine(color = outline, start = Offset(cx - 8f * u, headY - 1f * u), end = Offset(cx - 4f * u, headY - 1f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
            drawLine(color = outline, start = Offset(cx + 4f * u, headY - 1f * u), end = Offset(cx + 8f * u, headY - 1f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
        } else {
            drawCircle(color = outline, radius = 2.3f * u, center = Offset(cx - 6f * u, headY - 1f * u))
            drawCircle(color = if (customization.isOddEye) Color(customization.rightEyeColorHex) else outline, radius = 2.3f * u, center = Offset(cx + 6f * u, headY - 1f * u))
        }
        drawOval(color = outline, topLeft = Offset(cx - 4.2f * u, headY + 4.0f * u), size = Size(8.4f * u, 5.2f * u))
        return
    }

    // SIDE-PROFILE POSES OF IMAGE 2 (Walking Left/Right, Sniffing Up, Barking, Looking Back)
    val dir = if (facingDirection >= 0f) 1f else -1f
    val bobY = if (isWalking) abs(sin(phase * 2f)) * -3.2f * u else 0f
    val isBarkingPose = isTappedReaction || idleActionVariant == 2
    val isSniffingUpPose = idleActionVariant == 3 || idleActionVariant == 1

    withTransform({
        scale(scaleX = dir, scaleY = 1f, pivot = Offset(cx, cy))
    }) {
        val by = cy + bobY
        val stride = if (isWalking) sin(phase * 2f) * 9.5f * u else if (isScruffDragged) 3f * u else 0f

        // 1. Background Far-Side Legs (Front-left & Hind-left legs slightly shaded)
        val farFill = Color(
            red = (fill.red * 0.94f).coerceIn(0f, 1f),
            green = (fill.green * 0.92f).coerceIn(0f, 1f),
            blue = (fill.blue * 0.88f).coerceIn(0f, 1f),
            alpha = alphaMul
        )
        drawSideDogLeg(
            topX = cx - 18f * u,
            topY = by + 11f * u,
            footX = cx - 14f * u - stride * 0.8f,
            footY = by + 33f * u,
            fill = farFill,
            outline = outline,
            stroke = stroke,
            u = u
        )
        drawSideDogLeg(
            topX = cx + 8f * u,
            topY = by + 11f * u,
            footX = cx + 7f * u + stride * 0.8f,
            footY = by + 33f * u,
            fill = farFill,
            outline = outline,
            stroke = stroke,
            u = u
        )

        // 2. Upturned Curved Puppy Tail on Left Hip (Image 2)
        val tailWag = sin(phase * 3f) * 12f
        rotate(degrees = tailWag, pivot = Offset(cx - 23f * u, by - 2f * u)) {
            val tailPath = Path().apply {
                moveTo(cx - 21f * u, by - 1f * u)
                cubicTo(cx - 33f * u, by - 8f * u, cx - 34f * u, by - 23f * u, cx - 27f * u, by - 22f * u)
                cubicTo(cx - 23f * u, by - 16f * u, cx - 23f * u, by - 8f * u, cx - 17f * u, by - 5f * u)
                close()
            }
            drawPath(tailPath, color = fill)
            drawPath(tailPath, color = outline, style = stroke)
        }

        // 3. Side-Profile Torso + Foreground Hind Leg + Foreground Front Leg
        drawSideDogLeg(
            topX = cx - 22f * u,
            topY = by + 9f * u,
            footX = cx - 25f * u + stride,
            footY = by + 34f * u,
            fill = fill,
            outline = outline,
            stroke = stroke,
            u = u
        )
        drawSideDogLeg(
            topX = cx + 14f * u,
            topY = by + 9f * u,
            footX = cx + 21f * u - stride,
            footY = by + 34f * u,
            fill = fill,
            outline = outline,
            stroke = stroke,
            u = u
        )

        // Main Torso Body
        val torsoPath = Path().apply {
            moveTo(cx - 23f * u, by - 2f * u)
            quadraticBezierTo(cx - 6f * u, by - 6f * u, cx + 11f * u, by - 5f * u)
            quadraticBezierTo(cx + 22f * u, by + 4f * u, cx + 17f * u, by + 14f * u)
            quadraticBezierTo(cx - 4f * u, by + 15f * u, cx - 22f * u, by + 13f * u)
            quadraticBezierTo(cx - 28f * u, by + 6f * u, cx - 23f * u, by - 2f * u)
            close()
        }
        drawPath(torsoPath, color = fill)
        drawPath(torsoPath, color = outline, style = stroke)

        // 4. Side-Profile Head, Snout, Nose, Eye & Floppy Ear (Tilts upward when barking or sniffing!)
        val headPitchDeg = when {
            isBarkingPose -> -28f
            isSniffingUpPose -> -34f
            else -> -5f
        }
        val neckPivot = Offset(cx + 14f * u, by - 6f * u)
        rotate(degrees = headPitchDeg, pivot = neckPivot) {
            val headPath = Path().apply {
                moveTo(cx + 6f * u, by - 5f * u)
                // Back of skull up to crown
                cubicTo(cx + 5f * u, by - 22f * u, cx + 16f * u, by - 28f * u, cx + 24f * u, by - 22f * u)
                // Forehead stop out to rounded snout tip
                lineTo(cx + 35f * u, by - 20f * u)
                if (isBarkingPose) {
                    // Open barking mouth (Bottom-left pose of Image 2!)
                    quadraticBezierTo(cx + 38f * u, by - 16f * u, cx + 31f * u, by - 13f * u)
                    lineTo(cx + 36f * u, by - 10f * u)
                    quadraticBezierTo(cx + 32f * u, by - 5f * u, cx + 20f * u, by - 5f * u)
                } else {
                    // Closed cute rounded puppy muzzle
                    cubicTo(cx + 39f * u, by - 17f * u, cx + 37f * u, by - 8f * u, cx + 23f * u, by - 8f * u)
                }
                lineTo(cx + 16f * u, by + 3f * u)
                close()
            }
            drawPath(headPath, color = fill)
            drawPath(headPath, color = outline, style = stroke)

            // Black Nose at top-front tip of snout
            drawOval(
                color = outline,
                topLeft = Offset(cx + 31.5f * u, by - 20.5f * u),
                size = Size(5.5f * u, 4.0f * u)
            )

            // Side-profile Puppy Eye
            if (isBlinking) {
                drawLine(color = outline, start = Offset(cx + 21f * u, by - 18f * u), end = Offset(cx + 25f * u, by - 18f * u), strokeWidth = 2.4f * u, cap = StrokeCap.Round)
            } else {
                drawCircle(color = outline, radius = 2.2f * u, center = Offset(cx + 23f * u, by - 18.2f * u))
            }

            // Signature Droopy Floppy Ear with open top connection (Image 2!)
            val earPath = Path().apply {
                moveTo(cx + 12f * u, by - 18f * u)
                cubicTo(cx + 3f * u, by - 10f * u, cx + 4f * u, by + 1f * u, cx + 13f * u, by + 1f * u)
                cubicTo(cx + 20f * u, by + 1f * u, cx + 20f * u, by - 9f * u, cx + 18f * u, by - 15f * u)
            }
            drawPath(earPath, color = fill)
            drawPath(earPath, color = outline, style = stroke)

            // 3 Radiating Bark Lines when barking (Bottom-left pose of Image 2)
            if (isBarkingPose) {
                drawLine(color = outline, start = Offset(cx + 41f * u, by - 18f * u), end = Offset(cx + 48f * u, by - 23f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
                drawLine(color = outline, start = Offset(cx + 42f * u, by - 14f * u), end = Offset(cx + 50f * u, by - 15f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
                drawLine(color = outline, start = Offset(cx + 41f * u, by - 10f * u), end = Offset(cx + 48f * u, by - 8f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
            }
        }

        // 5. Comic Motion Arcs `((` behind hind legs when walking or near snout when sniffing (Image 2)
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
 * 2. SIAMESE CAT SHEET MODEL (Images 3, 4, 5: `0815526e.jpg`, `a1379211.jpg`, `88d8b434.jpg`)
 * - Creamy body (`#FAF6F0`), dark espresso outline (`#251812`), and soft airbrushed Seal-Brown points (`#6E5544`)
 *   on the face mask, ears, all 4 paws, and upright curved tail!
 * - Pose A (Walking Left / Right, Image 4): 4-legged side-profile cat walk with brown face mask,
 *   brown gradient socks on all 4 legs, upright brown tail, 2 cheek whiskers, and `((` motion lines.
 * - Pose B (Grooming Paw, Image 3): Sitting with closed happy `︶` eyes, `ω` mouth + pink tongue licking a raised brown paw!
 * - Pose C (Sitting Front, Image 5 Left): Sitting facing forward with soft brown mask around eyes & `ω` mouth, 3 whiskers per side, and brown socks.
 * - Pose D (Meowing Up, Image 5 Right): Standing in profile looking up with `))` meow lines.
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
    val strokeW = 3.6f * u
    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    // 1. WALKING OR MEOWING SIDE-PROFILE POSE (Image 4 & Image 5 Right)
    if (isWalking || idleActionVariant == 2 || isTappedReaction) {
        val dir = if (facingDirection >= 0f) 1f else -1f
        val bobY = if (isWalking) abs(sin(phase * 2f)) * -2.8f * u else 0f
        val isMeowingUp = !isWalking && (idleActionVariant == 2 || isTappedReaction)

        withTransform({
            scale(scaleX = dir, scaleY = 1f, pivot = Offset(cx, cy))
        }) {
            val by = cy + bobY
            val stride = if (isWalking) sin(phase * 2f) * 9.0f * u else 0f

            // Upright Curved Seal-Brown Tail on Left Hip (Image 4 & Image 5 Right)
            val tailSway = sin(phase * 2f) * 8f
            rotate(degrees = tailSway, pivot = Offset(cx - 21f * u, by + 2f * u)) {
                val tailPath = Path().apply {
                    moveTo(cx - 20f * u, by + 3f * u)
                    cubicTo(cx - 32f * u, by - 5f * u, cx - 32f * u, by - 26f * u, cx - 23f * u, by - 24f * u)
                    cubicTo(cx - 18f * u, by - 22f * u, cx - 20f * u, by - 6f * u, cx - 15f * u, by - 1f * u)
                    close()
                }
                drawPath(tailPath, color = sealBrown)
                drawPath(tailPath, color = outline, style = stroke)
            }

            // Far-side legs with brown gradient socks
            drawSiameseSideLeg(
                topX = cx - 16f * u, topY = by + 11f * u,
                footX = cx - 12f * u - stride * 0.8f, footY = by + 33f * u,
                cream = creamBody, brown = sealBrown, outline = outline, stroke = stroke, u = u
            )
            drawSiameseSideLeg(
                topX = cx + 9f * u, topY = by + 11f * u,
                footX = cx + 8f * u + stride * 0.8f, footY = by + 33f * u,
                cream = creamBody, brown = sealBrown, outline = outline, stroke = stroke, u = u
            )

            // Near-side legs with brown gradient socks
            drawSiameseSideLeg(
                topX = cx - 21f * u, topY = by + 10f * u,
                footX = cx - 24f * u + stride, footY = by + 34f * u,
                cream = creamBody, brown = sealBrown, outline = outline, stroke = stroke, u = u
            )
            drawSiameseSideLeg(
                topX = cx + 15f * u, topY = by + 10f * u,
                footX = cx + 22f * u - stride, footY = by + 34f * u,
                cream = creamBody, brown = sealBrown, outline = outline, stroke = stroke, u = u
            )

            // Sleek Siamese Cat Torso
            val torso = Path().apply {
                moveTo(cx - 21f * u, by + 1f * u)
                quadraticBezierTo(cx - 4f * u, by - 4f * u, cx + 13f * u, by - 3f * u)
                quadraticBezierTo(cx + 22f * u, by + 6f * u, cx + 17f * u, by + 15f * u)
                quadraticBezierTo(cx - 3f * u, by + 15f * u, cx - 21f * u, by + 14f * u)
                close()
            }
            drawPath(torso, color = creamBody)
            drawPath(torso, color = outline, style = stroke)

            // Side-Profile Siamese Head with Seal-Brown Face Mask & Pointed Brown Ears (Image 4 & Image 5 Right)
            val headPitch = if (isMeowingUp) -26f else 0f
            rotate(degrees = headPitch, pivot = Offset(cx + 15f * u, by - 4f * u)) {
                // Back ear
                val backEar = Path().apply {
                    moveTo(cx + 15f * u, by - 22f * u)
                    lineTo(cx + 21f * u, by - 33f * u)
                    lineTo(cx + 26f * u, by - 22f * u)
                    close()
                }
                drawPath(backEar, color = sealBrown)
                drawPath(backEar, color = outline, style = stroke)

                val headPath = Path().apply {
                    moveTo(cx + 8f * u, by - 5f * u)
                    cubicTo(cx + 6f * u, by - 22f * u, cx + 20f * u, by - 27f * u, cx + 29f * u, by - 20f * u)
                    cubicTo(cx + 36f * u, by - 16f * u, cx + 35f * u, by - 5f * u, cx + 24f * u, by - 3f * u)
                    lineTo(cx + 16f * u, by + 4f * u)
                    close()
                }
                drawPath(headPath, color = creamBody)

                // Soft airbrushed Seal-Brown Face Mask on front of muzzle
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

                // Front pointed brown ear
                val frontEar = Path().apply {
                    moveTo(cx + 10f * u, by - 19f * u)
                    lineTo(cx + 15f * u, by - 32f * u)
                    lineTo(cx + 22f * u, by - 22f * u)
                    close()
                }
                drawPath(frontEar, color = sealBrown)
                drawPath(frontEar, color = outline, style = stroke)

                // Side Eye, Nose & 2 Cheek Whiskers (Image 4)
                drawCircle(color = outline, radius = 2.3f * u, center = Offset(cx + 25f * u, by - 15f * u))
                drawCircle(color = outline, radius = 1.6f * u, center = Offset(cx + 32.5f * u, by - 14f * u))
                // 2 short whisker strokes on cheek
                drawLine(color = outline, start = Offset(cx + 17f * u, by - 11f * u), end = Offset(cx + 21f * u, by - 10f * u), strokeWidth = 2.2f * u, cap = StrokeCap.Round)
                drawLine(color = outline, start = Offset(cx + 16.5f * u, by - 8f * u), end = Offset(cx + 20.5f * u, by - 6.8f * u), strokeWidth = 2.2f * u, cap = StrokeCap.Round)

                if (isMeowingUp) {
                    drawMotionDoubleArc(center = Offset(cx + 42f * u, by - 16f * u), u = u, color = outline, flipRight = true)
                }
            }

            if (isWalking) {
                drawMotionDoubleArc(center = Offset(cx - 34f * u, by + 20f * u), u = u, color = outline)
            }
        }
        return
    }

    // 2. GROOMING PAW POSE (Image 3: `media_1795846613407_0815526e.jpg`)
    if (idleActionVariant == 1) {
        // Upright Brown Tail on Right
        val tailPath = Path().apply {
            moveTo(cx + 18f * u, cy + 25f * u)
            cubicTo(cx + 34f * u, cy + 20f * u, cx + 36f * u, cy - 2f * u, cx + 27f * u, cy - 2f * u)
            cubicTo(cx + 22f * u, cy - 2f * u, cx + 23f * u, cy + 16f * u, cx + 16f * u, cy + 20f * u)
            close()
        }
        drawPath(tailPath, color = sealBrown)
        drawPath(tailPath, color = outline, style = stroke)

        // Sitting Cat Body with Brown Gradient Paws at bottom
        val bodyPath = Path().apply {
            moveTo(cx - 12f * u, cy - 4f * u)
            cubicTo(cx - 22f * u, cy + 10f * u, cx - 22f * u, cy + 32f * u, cx - 14f * u, cy + 37f * u)
            quadraticBezierTo(cx, cy + 40f * u, cx + 16f * u, cy + 36f * u)
            cubicTo(cx + 24f * u, cy + 30f * u, cx + 20f * u, cy + 6f * u, cx + 11f * u, cy - 5f * u)
            close()
        }
        drawPath(bodyPath, color = creamBody)
        // Brown socks shading at bottom paws
        drawOval(
            brush = Brush.radialGradient(listOf(sealBrown, softBrownFade, Color.Transparent), center = Offset(cx - 3f * u, cy + 33f * u), radius = 16f * u),
            topLeft = Offset(cx - 19f * u, cy + 21f * u),
            size = Size(32f * u, 18f * u)
        )
        drawPath(bodyPath, color = outline, style = stroke)
        // Front leg lines & toe notches
        drawLine(color = outline, start = Offset(cx - 4f * u, cy + 10f * u), end = Offset(cx - 7f * u, cy + 37f * u), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx + 8f * u, cy + 15f * u), end = Offset(cx + 4f * u, cy + 37f * u), strokeWidth = strokeW, cap = StrokeCap.Round)

        // Head tilted slightly while licking paw (Image 3)
        val headY = cy - 16f * u
        // Left & Right Seal-Brown Ears
        val leftEar = Path().apply {
            moveTo(cx - 17f * u, headY - 8f * u)
            lineTo(cx - 12f * u, headY - 26f * u)
            lineTo(cx - 1f * u, headY - 15f * u)
            close()
        }
        val rightEar = Path().apply {
            moveTo(cx + 4f * u, headY - 14f * u)
            lineTo(cx + 18f * u, headY - 23f * u)
            lineTo(cx + 19f * u, headY - 5f * u)
            close()
        }
        drawPath(leftEar, color = sealBrown)
        drawPath(leftEar, color = outline, style = stroke)
        drawPath(rightEar, color = sealBrown)
        drawPath(rightEar, color = outline, style = stroke)

        // Head Oval
        drawOval(color = creamBody, topLeft = Offset(cx - 21f * u, headY - 15f * u), size = Size(42f * u, 32f * u))
        // Soft Airbrushed Seal-Brown Muzzle Mask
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

        // Pink Tongue Licking Upward from 'ω' Mouth + Raised Seal-Brown Front Paw (Image 3!)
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
        // 'ω' mouth above tongue
        val mouthPath = Path().apply {
            moveTo(cx - 6.5f * u, headY + 2.5f * u)
            quadraticBezierTo(cx - 4.2f * u, headY + 5.2f * u, cx - 2.2f * u, headY + 2.5f * u)
            quadraticBezierTo(cx - 0.2f * u, headY + 5.2f * u, cx + 2.2f * u, headY + 2.5f * u)
        }
        drawPath(mouthPath, color = outline, style = Stroke(width = 2.6f * u, cap = StrokeCap.Round))

        // Raised Seal-Brown Front Paw curled under chin (Image 3)
        val groomBob = sin(phase * 3f) * 1.8f * u
        val raisedPaw = Path().apply {
            moveTo(cx - 12f * u, headY + 19f * u + groomBob)
            cubicTo(cx - 22f * u, headY + 18f * u + groomBob, cx - 20f * u, headY + 6f * u + groomBob, cx - 8f * u, headY + 8f * u + groomBob)
            cubicTo(cx - 1f * u, headY + 9f * u + groomBob, cx - 1f * u, headY + 17f * u + groomBob, cx - 12f * u, headY + 19f * u + groomBob)
            close()
        }
        drawPath(raisedPaw, color = sealBrown)
        drawPath(raisedPaw, color = outline, style = stroke)

        // 2 Whiskers on each cheek (Image 3)
        drawLine(color = outline, start = Offset(cx - 27f * u, headY - 3f * u), end = Offset(cx - 18f * u, headY - 1f * u), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx - 28f * u, headY + 1.5f * u), end = Offset(cx - 18f * u, headY + 2f * u), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx + 15f * u, headY + 2f * u), end = Offset(cx + 25f * u, headY + 3f * u), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx + 15f * u, headY + 5.5f * u), end = Offset(cx + 25f * u, headY + 8f * u), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
        return
    }

    // 3. FRONT-FACING SITTING SIAMESE CAT POSE (Image 5 Left: `media_1795846639228_88d8b434.jpg`)
    val tailSway = sin(phase) * 8f
    rotate(degrees = tailSway, pivot = Offset(cx + 17f * u, cy + 28f * u)) {
        val tailPath = Path().apply {
            moveTo(cx + 16f * u, cy + 28f * u)
            cubicTo(cx + 28f * u, cy + 26f * u, cx + 31f * u, cy + 8f * u, cx + 23f * u, cy + 8f * u)
            cubicTo(cx + 18f * u, cy + 8f * u, cx + 20f * u, cy + 22f * u, cx + 15f * u, cy + 24f * u)
            close()
        }
        drawPath(tailPath, color = sealBrown)
        drawPath(tailPath, color = outline, style = stroke)
    }

    // Sitting Torso with Seal-Brown Sock Gradient at Bottom Paws
    val sitBody = Path().apply {
        moveTo(cx - 13f * u, cy - 4f * u)
        cubicTo(cx - 21f * u, cy + 12f * u, cx - 22f * u, cy + 32f * u, cx - 14f * u, cy + 38f * u)
        quadraticBezierTo(cx, cy + 40f * u, cx + 14f * u, cy + 38f * u)
        cubicTo(cx + 22f * u, cy + 32f * u, cx + 21f * u, cy + 12f * u, cx + 13f * u, cy - 4f * u)
        close()
    }
    drawPath(sitBody, color = creamBody)
    drawOval(
        brush = Brush.radialGradient(listOf(sealBrown, softBrownFade, Color.Transparent), center = Offset(cx, cy + 34f * u), radius = 19f * u),
        topLeft = Offset(cx - 19f * u, cy + 22f * u),
        size = Size(38f * u, 17f * u)
    )
    drawPath(sitBody, color = outline, style = stroke)

    // Front leg division lines (Image 5 Left)
    drawLine(color = outline, start = Offset(cx - 5f * u, cy + 16f * u), end = Offset(cx - 4f * u, cy + 38f * u), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color = outline, start = Offset(cx + 5f * u, cy + 16f * u), end = Offset(cx + 4f * u, cy + 38f * u), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color = outline, start = Offset(cx - 12f * u, cy + 24f * u), end = Offset(cx - 10f * u, cy + 37f * u), strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color = outline, start = Offset(cx + 12f * u, cy + 24f * u), end = Offset(cx + 10f * u, cy + 37f * u), strokeWidth = strokeW, cap = StrokeCap.Round)

    // Front Head with Pointed Seal-Brown Ears & Airbrushed Brown Facial Mask (Image 5 Left)
    val headY = cy - 16f * u
    val leftEar = Path().apply {
        moveTo(cx - 18f * u, headY - 7f * u)
        lineTo(cx - 15f * u, headY - 24f * u)
        lineTo(cx - 4f * u, headY - 15f * u)
        close()
    }
    val rightEar = Path().apply {
        moveTo(cx + 18f * u, headY - 7f * u)
        lineTo(cx + 15f * u, headY - 24f * u)
        lineTo(cx + 4f * u, headY - 15f * u)
        close()
    }
    drawPath(leftEar, color = sealBrown)
    drawPath(leftEar, color = outline, style = stroke)
    drawPath(rightEar, color = sealBrown)
    drawPath(rightEar, color = outline, style = stroke)

    drawOval(color = creamBody, topLeft = Offset(cx - 20f * u, headY - 15f * u), size = Size(40f * u, 30f * u))
    // Soft Airbrushed Seal-Brown Center Face Mask
    drawOval(
        brush = Brush.radialGradient(listOf(sealBrown, softBrownFade, Color.Transparent), center = Offset(cx, headY + 1f * u), radius = 15f * u),
        topLeft = Offset(cx - 15f * u, headY - 8f * u),
        size = Size(30f * u, 19f * u)
    )
    drawOval(color = outline, topLeft = Offset(cx - 20f * u, headY - 15f * u), size = Size(40f * u, 30f * u), style = stroke)

    // Round Eyes & Cute 'ω' Mouth inside the brown mask (Image 5 Left)
    if (isBlinking) {
        drawLine(color = outline, start = Offset(cx - 10f * u, headY - 1f * u), end = Offset(cx - 5f * u, headY - 1f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx + 5f * u, headY - 1f * u), end = Offset(cx + 10f * u, headY - 1f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
    } else {
        drawCircle(color = outline, radius = 2.6f * u, center = Offset(cx - 7.5f * u, headY - 1f * u))
        drawCircle(color = if (customization.isOddEye) Color(customization.rightEyeColorHex) else outline, radius = 2.6f * u, center = Offset(cx + 7.5f * u, headY - 1f * u))
    }

    // Nose & 'ω' mouth
    drawOval(color = outline, topLeft = Offset(cx - 2.0f * u, headY + 0.5f * u), size = Size(4.0f * u, 2.5f * u))
    val wMouth = Path().apply {
        moveTo(cx - 4.2f * u, headY + 3.8f * u)
        quadraticBezierTo(cx - 2.1f * u, headY + 6.0f * u, cx, headY + 3.5f * u)
        quadraticBezierTo(cx + 2.1f * u, headY + 6.0f * u, cx + 4.2f * u, headY + 3.8f * u)
    }
    drawPath(wMouth, color = outline, style = Stroke(width = 2.5f * u, cap = StrokeCap.Round))

    // 3 Whiskers on Each Side (Image 5 Left)
    for (w in -1..1) {
        val wy = headY + (w * 3.2f) * u
        drawLine(color = outline, start = Offset(cx - 25f * u, wy + w * 1.2f * u), end = Offset(cx - 17f * u, wy), strokeWidth = 2.4f * u, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx + 17f * u, wy), end = Offset(cx + 25f * u, wy + w * 1.2f * u), strokeWidth = 2.4f * u, cap = StrokeCap.Round)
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
 * 3. TOP-DOWN HARLEQUIN GECKO SHEET MODEL (Image 1: `media_1795846193436_c0ec3050.jpg`)
 * - Vertical top-down view facing upward with bold black outline (`#18110D`).
 * - Bulging ice-blue eyes (`#C4E0F2`) with vertical black slit pupils protruding from both sides of the head,
 *   plus 2 tiny nostrils at the snout tip and spiky cheek crests.
 * - Warm tan diamond patch on the center of the head (`#B48962`), pale cream body (`#F5E6C8`),
 *   and two wavy longitudinal chocolate-brown dorsal stripes (`#84583B`) running down the back + scattered spots.
 * - 4 splayed legs with 5 rounded toes each (with darker brown toe tips & bands) and `((` motion arcs when crawling.
 * - Pose B (Right gecko in Image 1): Pink curled tongue licking over the snout tip with 3 radiating lines!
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
    idleActionVariant: Int,
    alphaMul: Float
) {
    val outline = Color(0xFF18110D).copy(alpha = alphaMul)
    val cream = creamBase.copy(alpha = alphaMul)
    val patternBrown = Color(0xFF84583B).copy(alpha = alphaMul)
    val headDiamondTan = Color(0xFFB48962).copy(alpha = alphaMul)
    val iceBlueEye = if (customization.isOddEye) Color(0xFF8BE8C8).copy(alpha = alphaMul) else Color(0xFFC4E0F2).copy(alpha = alphaMul)
    val strokeW = 3.2f * u
    val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val isLickingPose = isTappedReaction || idleActionVariant == 2 || idleActionVariant == 1
    val sWave = sin(phase * (if (isWalking) 3f else 1.2f)) * (if (isWalking) 3.5f * u else 1.2f * u)
    val gait = if (isWalking) sin(phase * 3f) * 4.5f * u else 0f

    // 1. 4 Splayed Gecko Limbs with 5 Rounded Toes & Brown Knee Patches (Image 1)
    // Upper-Left Front Limb
    drawTopDownGeckoLimb(
        shoulder = Offset(cx - 11f * u, cy - 12f * u),
        elbow = Offset(cx - 21f * u, cy - 14f * u - gait),
        hand = Offset(cx - 24f * u, cy - 22f * u - gait),
        cream = cream, brown = patternBrown, outline = outline, stroke = stroke,
        baseAngleDeg = -125f, u = u
    )
    // Upper-Right Front Limb
    drawTopDownGeckoLimb(
        shoulder = Offset(cx + 11f * u, cy - 10f * u),
        elbow = Offset(cx + 20f * u, cy - 8f * u + gait),
        hand = Offset(cx + 25f * u, cy - 12f * u + gait),
        cream = cream, brown = patternBrown, outline = outline, stroke = stroke,
        baseAngleDeg = -20f, u = u
    )
    // Lower-Left Hind Limb
    drawTopDownGeckoLimb(
        shoulder = Offset(cx - 10f * u, cy + 9f * u),
        elbow = Offset(cx - 20f * u, cy + 5f * u + gait),
        hand = Offset(cx - 25f * u, cy + 12f * u + gait),
        cream = cream, brown = patternBrown, outline = outline, stroke = stroke,
        baseAngleDeg = 155f, u = u
    )
    // Lower-Right Hind Limb
    drawTopDownGeckoLimb(
        shoulder = Offset(cx + 10f * u, cy + 10f * u),
        elbow = Offset(cx + 20f * u, cy + 8f * u - gait),
        hand = Offset(cx + 24f * u, cy + 16f * u - gait),
        cream = cream, brown = patternBrown, outline = outline, stroke = stroke,
        baseAngleDeg = 45f, u = u
    )

    // Motion arcs `((` beside front-left hand & back-right foot when crawling (Left gecko in Image 1!)
    if (isWalking) {
        drawMotionDoubleArc(center = Offset(cx - 34f * u, cy - 22f * u - gait), u = u, color = outline)
        drawMotionDoubleArc(center = Offset(cx + 34f * u, cy + 15f * u - gait), u = u, color = outline, flipRight = true)
    }

    // 2. Bulging Ice-Blue Lateral Eyes with Vertical Slit Pupils on Both Sides of Head (Image 1!)
    val leftEyeCenter = Offset(cx - 11.5f * u, cy - 29f * u)
    val rightEyeCenter = Offset(cx + 11.5f * u, cy - 29f * u)

    rotate(degrees = -22f, pivot = leftEyeCenter) {
        drawOval(color = iceBlueEye, topLeft = Offset(leftEyeCenter.x - 3.2f * u, leftEyeCenter.y - 4.8f * u), size = Size(6.4f * u, 9.6f * u))
        if (!isBlinking) {
            drawOval(color = outline, topLeft = Offset(leftEyeCenter.x - 1.0f * u, leftEyeCenter.y - 3.2f * u), size = Size(2.0f * u, 6.4f * u))
        }
        drawOval(color = outline, topLeft = Offset(leftEyeCenter.x - 3.2f * u, leftEyeCenter.y - 4.8f * u), size = Size(6.4f * u, 9.6f * u), style = stroke)
    }
    rotate(degrees = 22f, pivot = rightEyeCenter) {
        drawOval(color = iceBlueEye, topLeft = Offset(rightEyeCenter.x - 3.2f * u, rightEyeCenter.y - 4.8f * u), size = Size(6.4f * u, 9.6f * u))
        if (!isBlinking) {
            drawOval(color = outline, topLeft = Offset(rightEyeCenter.x - 1.0f * u, rightEyeCenter.y - 3.2f * u), size = Size(2.0f * u, 6.4f * u))
        }
        drawOval(color = outline, topLeft = Offset(rightEyeCenter.x - 3.2f * u, rightEyeCenter.y - 4.8f * u), size = Size(6.4f * u, 9.6f * u), style = stroke)
    }

    // 3. Pink Curled Tongue at Snout Tip + 3 Action Lines (Right gecko in Image 1!)
    if (isLickingPose) {
        val tonguePath = Path().apply {
            moveTo(cx - 1f * u, cy - 41f * u)
            cubicTo(cx + 1f * u, cy - 49f * u, cx + 11f * u, cy - 47f * u, cx + 8f * u, cy - 38f * u)
            close()
        }
        drawPath(tonguePath, color = Color(0xFFF38397).copy(alpha = alphaMul))
        drawPath(tonguePath, color = outline, style = Stroke(width = 2.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // 3 Radiating action lines next to tongue (Image 1 Right)
        drawLine(color = outline, start = Offset(cx + 14f * u, cy - 45f * u), end = Offset(cx + 19f * u, cy - 50f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx + 16f * u, cy - 42f * u), end = Offset(cx + 23f * u, cy - 44f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
        drawLine(color = outline, start = Offset(cx + 16f * u, cy - 39f * u), end = Offset(cx + 23f * u, cy - 39f * u), strokeWidth = 2.5f * u, cap = StrokeCap.Round)
    }

    // 4. Unified Vertical Top-Down Gecko Head + Spiky Cheek Crests + Torso + S-Curve Tail Path (Image 1)
    val geckoPath = Path().apply {
        // Snout tip at top
        moveTo(cx, cy - 42f * u)
        cubicTo(cx + 7f * u, cy - 42f * u, cx + 11f * u, cy - 34f * u, cx + 13f * u, cy - 24f * u)
        // Right spiky cheek crest (2 small spikes)
        lineTo(cx + 15.5f * u, cy - 23f * u)
        lineTo(cx + 13f * u, cy - 20.5f * u)
        lineTo(cx + 15f * u, cy - 19f * u)
        lineTo(cx + 11f * u, cy - 16f * u)
        // Right torso flank
        cubicTo(cx + 14f * u + sWave * 0.4f, cy - 4f * u, cx + 14f * u - sWave * 0.4f, cy + 8f * u, cx + 7f * u, cy + 16f * u)
        // Right side of S-curve tail down to bottom hook tip
        cubicTo(cx + 3f * u, cy + 28f * u, cx - 18f * u + sWave, cy + 37f * u, cx - 10f * u + sWave, cy + 45f * u)
        quadraticBezierTo(cx - 7f * u + sWave, cy + 47f * u, cx - 12f * u + sWave, cy + 46f * u)
        // Left side of S-curve tail sweeping back up to left hip
        cubicTo(cx - 26f * u + sWave, cy + 40f * u, cx - 8f * u, cy + 26f * u, cx - 7f * u, cy + 16f * u)
        // Left torso flank
        cubicTo(cx - 14f * u - sWave * 0.4f, cy + 8f * u, cx - 14f * u + sWave * 0.4f, cy - 4f * u, cx - 11f * u, cy - 16f * u)
        // Left spiky cheek crest (2 small spikes)
        lineTo(cx - 15f * u, cy - 19f * u)
        lineTo(cx - 13f * u, cy - 20.5f * u)
        lineTo(cx - 15.5f * u, cy - 23f * u)
        lineTo(cx - 13f * u, cy - 24f * u)
        cubicTo(cx - 11f * u, cy - 34f * u, cx - 7f * u, cy - 42f * u, cx, cy - 42f * u)
        close()
    }

    drawPath(geckoPath, color = cream)

    // 5. Head Tan Diamond Patch & Wavy Longitudinal Dorsal Stripes (Image 1 exact markings!)
    val headPatch = Path().apply {
        moveTo(cx, cy - 36f * u)
        cubicTo(cx + 8f * u, cy - 31f * u, cx + 9f * u, cy - 22f * u, cx, cy - 15f * u)
        cubicTo(cx - 9f * u, cy - 22f * u, cx - 8f * u, cy - 31f * u, cx, cy - 36f * u)
        close()
    }
    drawPath(headPatch, color = headDiamondTan)

    // Left & Right Wavy Chocolate-Brown Dorsal Stripes running down the back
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

    // Tail & Back Mottled Brown Spots
    for (s in 0..customization.spotPatternCount) {
        drawCircle(color = patternBrown, radius = 1.9f * u, center = Offset(cx, cy + (-8f + s * 6.5f) * u))
    }
    drawOval(color = patternBrown, topLeft = Offset(cx - 6f * u, cy + 25f * u), size = Size(4.5f * u, 3.2f * u))

    // 2 Tiny Nostrils at Snout Tip (Image 1)
    drawCircle(color = outline, radius = 1.0f * u, center = Offset(cx - 2.4f * u, cy - 38.5f * u))
    drawCircle(color = outline, radius = 1.0f * u, center = Offset(cx + 2.4f * u, cy - 38.5f * u))

    // Outer Bold Black Gecko Contour Outline
    drawPath(geckoPath, color = outline, style = stroke)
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
    // Brown band on elbow
    drawCircle(color = brown, radius = 2.8f * u, center = elbow)

    // 5 Rounded Splayed Gecko Toes (Image 1)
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
