package com.claypet.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.graphics.drawscope.withTransform
import com.claypet.app.model.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Character Model Renderer built directly from the user's 3 uploaded reference images:
 *
 * 1. DOG (Reference Image 1):
 *    - Bold black comic/sticker outline (`#0D0B0A`), warm peach-tan body (`#F6CFA0`).
 *    - Upright bean/peanut-shaped full-body posture showing all 4 round paws forward with BLACK toe beans (1 large pad + 3 toe dots each).
 *    - Big rounded floppy ears curving outward from the top sides of the head with open inner-line contour.
 *    - Simple dot eyes, tiny horizontal oval nose (no mouth line), and a 2-tuft jagged tail sticking out on the lower right.
 *
 * 2. CAT (Reference Image 2):
 *    - Bold black outline (`#0D0B0A`), warm ivory-cream body (`#FFF9EC`).
 *    - Upright plump bean-shaped posture showing all 4 round paws forward with CORAL-PINK toe beans (`#F5A492`, 1 large pad + 4 toe dots each).
 *    - Pointed ears with soft pink inner triangles (`#FAD0C8`), 3 golden-tan rounded vertical stripes (`#D9B37C`) on forehead.
 *    - Dot eyes, bold `ω` cat mouth right between the eyes, 2 thick whisker strokes on each cheek, and a curved tail on the right with golden-tan bands.
 *
 * 3. GECKO / LIZARD (Reference Image 3):
 *    - Top-down/3/4 S-curve harlequin crested gecko with dark espresso-brown contour outline (`#3C2415`).
 *    - Two-tone harlequin pattern: warm camel-tan dorsal crest (`#D2A679`), pale butter-cream lateral wave stripe (`#F8E5A0`), and rich dark espresso-brown side flanks (`#5A3821`) with spotted markings on legs/tail.
 *    - Pointed snout with darker diamond crown patch on forehead, brow bulge, and large ice-blue almond eye (`#B5DAEE`) with a vertical black slit pupil!
 *    - Splayed reptile limbs with 4-5 rounded digits and dark brown toe tips, plus signature pink tongue eyeball-licking animation.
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
    facingDirection: Float = 1f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "reference_pet_rig")

    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    isLowBatteryYawn -> 2400
                    customization.personality == PetPersonality.ACTIVE -> 850
                    customization.personality == PetPersonality.CALM -> 1500
                    else -> 1100
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase_anim"
    )

    val behaviorCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "behavior_anim"
    )

    val isBlinking = behaviorCycle in 46f..49f || behaviorCycle in 89f..92f
    val isSpeciesSpecialIdle = !isScruffDragged && !isWalking && (behaviorCycle in 16f..36f || isTappedReaction)

    Canvas(modifier = modifier) {
        val alphaMul = if (isGhostMode) 0.48f else 1f
        val bodyBaseColor = PetRepository.accentPaletteFor(customization.species, customization.accentColorIndex)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val unit = size.minDimension / 100f

        // Soft floor contact shadow
        val shadowScale = if (isScruffDragged) 0.55f else 1f
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x402A1E17).copy(alpha = 0.25f * alphaMul),
                    Color.Transparent
                ),
                center = Offset(cx, cy + 43f * unit),
                radius = 34f * unit * shadowScale
            ),
            topLeft = Offset(cx - 32f * unit * shadowScale, cy + 36f * unit),
            size = Size(64f * unit * shadowScale, 14f * unit * shadowScale)
        )

        val turnShiftX = sin(Math.toRadians(turntableAngleDeg.toDouble())).toFloat() * 6f * unit

        when (customization.species) {
            PetSpecies.DOG -> drawReferencePuppyModel(
                cx = cx + turnShiftX,
                cy = cy,
                u = unit,
                customization = customization,
                furColor = bodyBaseColor,
                phase = phase,
                isWalking = isWalking,
                isBlinking = isBlinking,
                isTappedReaction = isTappedReaction,
                isScruffDragged = isScruffDragged,
                carriedToyName = carriedToyName,
                alphaMul = alphaMul
            )

            PetSpecies.CAT -> drawReferenceCatModel(
                cx = cx + turnShiftX,
                cy = cy,
                u = unit,
                customization = customization,
                furColor = bodyBaseColor,
                phase = phase,
                isWalking = isWalking,
                isBlinking = isBlinking,
                isGrooming = isSpeciesSpecialIdle,
                isTappedReaction = isTappedReaction,
                isScruffDragged = isScruffDragged,
                carriedToyName = carriedToyName,
                alphaMul = alphaMul
            )

            PetSpecies.GECKO -> drawReferenceGeckoModel(
                cx = cx + turnShiftX,
                cy = cy,
                u = unit,
                customization = customization,
                dorsalTanColor = bodyBaseColor,
                phase = phase,
                isWalking = isWalking,
                isBlinking = isBlinking,
                isLickingEye = isSpeciesSpecialIdle,
                isTappedReaction = isTappedReaction,
                isScruffDragged = isScruffDragged,
                carriedToyName = carriedToyName,
                alphaMul = alphaMul,
                facingDirection = facingDirection
            )
        }

        // Floating heart particles when tapped
        if (isTappedReaction) {
            val bounce = abs(sin(phase)) * 7f * unit
            drawHeartParticle(
                center = Offset(cx + 30f * unit, cy - 32f * unit - bounce),
                size = 8.5f * unit,
                color = Color(0xFFFF758F).copy(alpha = alphaMul)
            )
            drawHeartParticle(
                center = Offset(cx - 28f * unit, cy - 25f * unit - bounce * 0.7f),
                size = 6.5f * unit,
                color = Color(0xFFFFA2B6).copy(alpha = alphaMul)
            )
        }
    }
}

private fun abs(v: Float): Float = if (v < 0f) -v else v

private fun softBodyBrush(base: Color, center: Offset, radius: Float, alphaMul: Float): Brush {
    val light = Color(
        red = (base.red + 0.05f).coerceAtMost(1f),
        green = (base.green + 0.04f).coerceAtMost(1f),
        blue = (base.blue + 0.03f).coerceAtMost(1f),
        alpha = base.alpha * alphaMul
    )
    val core = base.copy(alpha = base.alpha * alphaMul)
    val shade = Color(
        red = (base.red * 0.91f).coerceIn(0f, 1f),
        green = (base.green * 0.89f).coerceIn(0f, 1f),
        blue = (base.blue * 0.86f).coerceIn(0f, 1f),
        alpha = base.alpha * alphaMul
    )
    return Brush.radialGradient(
        colors = listOf(light, core, shade),
        center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
        radius = radius * 1.35f
    )
}

/**
 * ====================================================================================
 * 1. REFERENCE DOG MODEL (Exact match to uploaded Image 1: `media_1795844670814_330766e1.png`)
 * - Upright tilted peanut/bean body with bold black outline (`4.2f * u`).
 * - Large rounded floppy ears curving out from the head with open inner contour arcs.
 * - 4 forward-facing paws (2 upper front paws on chest, 2 lower hind paws at bottom)
 *   each showing a semi-circular arch hood and BLACK paw pad (1 big oval + 3 black toe dots).
 * - Small round black eyes, tiny horizontal black oval nose, and 2-tuft jagged tail on bottom right.
 * ====================================================================================
 */
private fun DrawScope.drawReferencePuppyModel(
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
    carriedToyName: String?,
    alphaMul: Float
) {
    val inkBlack = Color(0xFF0E0C0A).copy(alpha = alphaMul)
    val strokeW = 4.2f * u
    val boldStroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val bodyTilt = when {
        isTappedReaction -> sin(phase * 3f) * 10f
        isWalking -> sin(phase * 2f) * 6f
        isScruffDragged -> sin(phase * 2f) * 4f
        else -> -4f + sin(phase) * 2f // Signature slight adorable tilt from Image 1
    }
    val walkBounceY = if (isWalking) abs(sin(phase * 2f)) * -4.5f * u else 0f
    val scruffStretch = if (isScruffDragged) 6f * u else 0f

    withTransform({
        rotate(degrees = bodyTilt, pivot = Offset(cx, cy))
    }) {
        val by = cy + walkBounceY

        // 1. Jagged 2-Tuft Puppy Tail on lower right (Exact match to Image 1!)
        val tailWag = sin(phase * (if (isWalking || isTappedReaction) 4f else 2f)) * 14f
        val tailScale = when (customization.tailShape) {
            TailShape.LONG -> 1.25f
            TailShape.STUBBY -> 0.85f
            TailShape.PLUMP_GECKO -> 1.05f
        }
        rotate(degrees = tailWag, pivot = Offset(cx + 18f * u, by + 24f * u)) {
            val tailPath = Path().apply {
                moveTo(cx + 16f * u, by + 18f * u)
                lineTo(cx + (16f + 11f * tailScale) * u, by + 9f * u)
                lineTo(cx + (16f + 13f * tailScale) * u, by + 14f * u)
                lineTo(cx + (16f + 19f * tailScale) * u, by + 6f * u)
                cubicTo(
                    cx + (16f + 24f * tailScale) * u, by + 19f * u,
                    cx + (16f + 19f * tailScale) * u, by + 31f * u,
                    cx + 14f * u, by + 31f * u
                )
                close()
            }
            drawPath(tailPath, brush = softBodyBrush(furColor, Offset(cx + 26f * u, by + 20f * u), 18f * u, alphaMul))
            drawPath(tailPath, color = inkBlack, style = boldStroke)
        }

        // 2. Unified Peanut / Bean Upright Body + Head + Ears Silhouette (Image 1)
        val bodyPath = Path().apply {
            // Top forehead crown between ears
            moveTo(cx - 11f * u, by - 35f * u)
            quadraticBezierTo(cx, by - 38f * u, cx + 12f * u, by - 33f * u)

            // Right Ear (Floppy rounded ear from Image 1, or Pointed/Folded variant)
            when (customization.earShape) {
                EarShape.POINTED -> {
                    lineTo(cx + 27f * u, by - 46f * u)
                    quadraticBezierTo(cx + 33f * u, by - 32f * u, cx + 24f * u, by - 16f * u)
                }
                EarShape.FOLDED -> {
                    quadraticBezierTo(cx + 28f * u, by - 36f * u, cx + 28f * u, by - 22f * u)
                    quadraticBezierTo(cx + 25f * u, by - 16f * u, cx + 21f * u, by - 16f * u)
                }
                EarShape.FLOPPY -> {
                    cubicTo(
                        cx + 26f * u, by - 42f * u,
                        cx + 39f * u, by - 30f * u,
                        cx + 35f * u, by - 14f * u
                    )
                    cubicTo(
                        cx + 32f * u, by - 6f * u,
                        cx + 24f * u, by - 8f * u,
                        cx + 21f * u, by - 13f * u
                    )
                }
            }

            // Right cheek & right waist down to bottom-right hind paw
            quadraticBezierTo(cx + 22f * u, by - 6f * u, cx + 20f * u, by - 2f * u)
            cubicTo(
                cx + 28f * u, by + 4f * u,
                cx + 23f * u, by + 18f * u,
                cx + 19f * u, by + 31f * u + scruffStretch
            )
            // Bottom-right hind paw outer curve
            cubicTo(
                cx + 17f * u, by + 44f * u + scruffStretch,
                cx - 1f * u, by + 44f * u + scruffStretch,
                cx - 4f * u, by + 35f * u + scruffStretch
            )
            // Crotch notch between the two bottom hind paws
            quadraticBezierTo(cx - 8f * u, by + 32f * u + scruffStretch, cx - 12f * u, by + 35f * u + scruffStretch)
            // Bottom-left hind paw outer curve
            cubicTo(
                cx - 16f * u, by + 42f * u + scruffStretch,
                cx - 31f * u, by + 40f * u + scruffStretch,
                cx - 30f * u, by + 26f * u + scruffStretch
            )
            // Left waist & left upper paw bulge
            cubicTo(
                cx - 29f * u, by + 14f * u,
                cx - 25f * u, by + 6f * u,
                cx - 27f * u, by - 3f * u
            )
            quadraticBezierTo(cx - 29f * u, by - 11f * u, cx - 23f * u, by - 16f * u)
            quadraticBezierTo(cx - 21f * u, by - 21f * u, cx - 19f * u, by - 24f * u)

            // Left Ear (Big floppy ear curving top-left from Image 1)
            when (customization.earShape) {
                EarShape.POINTED -> {
                    lineTo(cx - 29f * u, by - 46f * u)
                    lineTo(cx - 11f * u, by - 35f * u)
                }
                EarShape.FOLDED -> {
                    quadraticBezierTo(cx - 30f * u, by - 28f * u, cx - 24f * u, by - 36f * u)
                    lineTo(cx - 11f * u, by - 35f * u)
                }
                EarShape.FLOPPY -> {
                    cubicTo(
                        cx - 28f * u, by - 22f * u,
                        cx - 36f * u, by - 28f * u,
                        cx - 33f * u, by - 39f * u
                    )
                    cubicTo(
                        cx - 30f * u, by - 49f * u,
                        cx - 12f * u, by - 47f * u,
                        cx - 8f * u, by - 36f * u
                    )
                }
            }
            close()
        }

        drawPath(bodyPath, brush = softBodyBrush(furColor, Offset(cx, by), 42f * u, alphaMul))

        // Optional subtle body spot patterns when user increases spot count in Customizer
        val spotShade = Color(
            red = (furColor.red * 0.85f).coerceIn(0f, 1f),
            green = (furColor.green * 0.80f).coerceIn(0f, 1f),
            blue = (furColor.blue * 0.72f).coerceIn(0f, 1f),
            alpha = alphaMul
        )
        if (customization.spotPatternCount >= 1) {
            drawCircle(color = spotShade, radius = 6.5f * u, center = Offset(cx + 6f * u, by + 12f * u))
        }
        if (customization.spotPatternCount >= 2) {
            drawCircle(color = spotShade, radius = 5.0f * u, center = Offset(cx - 9f * u, by + 16f * u))
        }
        if (customization.spotPatternCount >= 3) {
            drawCircle(color = spotShade, radius = 5.5f * u, center = Offset(cx + 8f * u, by - 26f * u))
        }

        drawPath(bodyPath, color = inkBlack, style = boldStroke)

        // Inner cheek-to-ear open contour lines (exact linework detail from Image 1)
        val leftCheekArc = Path().apply {
            moveTo(cx - 23f * u, by - 16f * u)
            quadraticBezierTo(cx - 19f * u, by - 24f * u, cx - 15f * u, by - 29f * u)
        }
        drawPath(leftCheekArc, color = inkBlack, style = boldStroke)

        // 3. Cute Puppy Face: Simple Round Black Bead Eyes + Small Horizontal Oval Nose (Image 1)
        val leftEyePos = Offset(cx - 9.5f * u, by - 18.5f * u)
        val rightEyePos = Offset(cx + 10.5f * u, by - 15.5f * u)
        val leftEyeColor = Color(customization.leftEyeColorHex).copy(alpha = alphaMul)
        val rightEyeColor = (if (customization.isOddEye) Color(customization.rightEyeColorHex) else Color(customization.leftEyeColorHex)).copy(alpha = alphaMul)

        if (isBlinking) {
            drawLine(color = inkBlack, start = Offset(leftEyePos.x - 3f * u, leftEyePos.y), end = Offset(leftEyePos.x + 3f * u, leftEyePos.y), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
            drawLine(color = inkBlack, start = Offset(rightEyePos.x - 3f * u, rightEyePos.y), end = Offset(rightEyePos.x + 3f * u, rightEyePos.y), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
        } else {
            drawCircle(color = leftEyeColor, radius = 2.8f * u, center = leftEyePos)
            drawCircle(color = rightEyeColor, radius = 2.8f * u, center = rightEyePos)
        }

        // Small tilted horizontal oval nose right between the eyes
        rotate(degrees = 10f, pivot = Offset(cx - 0.5f * u, by - 14.5f * u)) {
            drawOval(
                color = inkBlack,
                topLeft = Offset(cx - 3.2f * u, by - 16.0f * u),
                size = Size(5.4f * u, 3.0f * u)
            )
        }

        // 4. All 4 Forward-Facing Paws with Bold Arch Lines & BLACK Toe Beans (1 big pad + 3 toe dots)
        val pawWave = if (isWalking || isTappedReaction) sin(phase * 2f) * 2.5f * u else 0f

        // Upper-Left Front Paw
        drawStickerFrontPaw(
            center = Offset(cx - 18.5f * u, by - 5.5f * u + pawWave),
            archAngleDeg = 28f,
            beanColor = inkBlack,
            outlineColor = inkBlack,
            toeCount = 3,
            u = u,
            strokeW = strokeW
        )
        // Upper-Right Front Paw
        drawStickerFrontPaw(
            center = Offset(cx + 13.5f * u, by + 1.0f * u - pawWave),
            archAngleDeg = -22f,
            beanColor = inkBlack,
            outlineColor = inkBlack,
            toeCount = 3,
            u = u,
            strokeW = strokeW
        )
        // Lower-Left Hind Paw
        drawStickerFrontPaw(
            center = Offset(cx - 19.0f * u, by + 27.5f * u + scruffStretch - pawWave),
            archAngleDeg = 5f,
            beanColor = inkBlack,
            outlineColor = inkBlack,
            toeCount = 3,
            u = u,
            strokeW = strokeW
        )
        // Lower-Right Hind Paw
        drawStickerFrontPaw(
            center = Offset(cx + 7.5f * u, by + 29.5f * u + scruffStretch + pawWave),
            archAngleDeg = -5f,
            beanColor = inkBlack,
            outlineColor = inkBlack,
            toeCount = 3,
            u = u,
            strokeW = strokeW
        )

        // Occasional carried toy
        if (carriedToyName != null) {
            drawRoundRect(
                color = Color(0xFFFFF3D1),
                topLeft = Offset(cx - 8f * u, by - 10f * u),
                size = Size(16f * u, 4.5f * u),
                cornerRadius = CornerRadius(2f * u, 2f * u)
            )
            drawRoundRect(
                color = inkBlack,
                topLeft = Offset(cx - 8f * u, by - 10f * u),
                size = Size(16f * u, 4.5f * u),
                cornerRadius = CornerRadius(2f * u, 2f * u),
                style = Stroke(width = 1.8f * u)
            )
        }
    }
}

/**
 * ====================================================================================
 * 2. REFERENCE CAT MODEL (Exact match to uploaded Image 2: `media_1795844681146_a9a55299.jpg`)
 * - Plump upright cream-white cat (`#FFF9EC`) with bold black outline (`4.2f * u`).
 * - Pointed ears with soft pink inner triangles (`#F9C8C0`).
 * - 3 golden-tan rounded vertical stripes (`#D9B37C`) at the top of the forehead.
 * - Round black eyes, bold `ω` cat smile right between the eyes, 2 bold whisker lines on each cheek.
 * - 4 forward-facing paws (2 upper front paws, 2 lower hind paws) with CORAL-PINK toe beans
 *   (`#F5A492`, 1 large pad + 4 toe dots on each paw!).
 * - Curved tail on the lower right with 3 golden-tan stripes and a bold black outline.
 * ====================================================================================
 */
private fun DrawScope.drawReferenceCatModel(
    cx: Float,
    cy: Float,
    u: Float,
    customization: PetCustomization,
    furColor: Color,
    phase: Float,
    isWalking: Boolean,
    isBlinking: Boolean,
    isGrooming: Boolean,
    isTappedReaction: Boolean,
    isScruffDragged: Boolean,
    carriedToyName: String?,
    alphaMul: Float
) {
    val inkBlack = Color(0xFF0E0C0A).copy(alpha = alphaMul)
    val tabbyGold = Color(0xFFDAB47D).copy(alpha = alphaMul)
    val innerEarPink = Color(0xFFFACBC4).copy(alpha = alphaMul)
    val pawBeanPink = Color(0xFFF5A391).copy(alpha = alphaMul)
    val strokeW = 4.2f * u
    val boldStroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    val bodyTilt = when {
        isTappedReaction -> sin(phase * 3f) * 9f
        isWalking -> sin(phase * 2f) * 5.5f
        isGrooming -> 6f + sin(phase * 2f) * 3f
        else -> -3f + sin(phase) * 1.8f
    }
    val walkBounceY = if (isWalking) abs(sin(phase * 2f)) * -4.0f * u else 0f
    val scruffStretch = if (isScruffDragged) 7f * u else 0f

    withTransform({
        rotate(degrees = bodyTilt, pivot = Offset(cx, cy))
    }) {
        val by = cy + walkBounceY

        // 1. Striped Curved Cat Tail on lower-right (Exact match to Image 2!)
        val tailSway = sin(phase * 2f) * 12f
        rotate(degrees = tailSway, pivot = Offset(cx + 18f * u, by + 26f * u)) {
            val tailPath = Path().apply {
                moveTo(cx + 18f * u, by + 22f * u)
                cubicTo(
                    cx + 28f * u, by + 8f * u,
                    cx + 39f * u, by + 10f * u,
                    cx + 34f * u, by + 26f * u
                )
                cubicTo(
                    cx + 30f * u, by + 35f * u,
                    cx + 21f * u, by + 36f * u,
                    cx + 14f * u, by + 35f * u
                )
                close()
            }
            drawPath(tailPath, color = furColor.copy(alpha = alphaMul))

            // 3 Golden-tan stripes across the tail
            drawLine(
                color = tabbyGold,
                start = Offset(cx + 26f * u, by + 14f * u),
                end = Offset(cx + 35f * u, by + 17f * u),
                strokeWidth = 4.5f * u,
                cap = StrokeCap.Butt
            )
            drawLine(
                color = tabbyGold,
                start = Offset(cx + 22f * u, by + 21f * u),
                end = Offset(cx + 33f * u, by + 26f * u),
                strokeWidth = 5.0f * u,
                cap = StrokeCap.Butt
            )
            drawLine(
                color = tabbyGold,
                start = Offset(cx + 18f * u, by + 28f * u),
                end = Offset(cx + 26f * u, by + 34f * u),
                strokeWidth = 4.8f * u,
                cap = StrokeCap.Butt
            )

            drawPath(tailPath, color = inkBlack, style = boldStroke)
        }

        // 2. Plump Upright Cat Body + Pointed Ears Silhouette (Image 2)
        val earFold = if (customization.earShape == EarShape.FOLDED) 6f * u else 0f
        val catBodyPath = Path().apply {
            // Left ear base -> Left ear tip -> Forehead
            moveTo(cx - 22f * u, by - 27f * u)
            cubicTo(
                cx - 20f * u, by - 43f * u + earFold,
                cx - 14f * u, by - 47f * u + earFold,
                cx - 4f * u, by - 36f * u
            )
            // Forehead crown between ears
            quadraticBezierTo(cx + 4f * u, by - 36f * u, cx + 11f * u, by - 33f * u)
            // Right ear tip -> Right ear outer base
            cubicTo(
                cx + 22f * u, by - 39f * u + earFold,
                cx + 29f * u, by - 37f * u + earFold,
                cx + 25f * u, by - 21f * u
            )
            // Right cheek
            cubicTo(
                cx + 29f * u, by - 14f * u,
                cx + 28f * u, by - 7f * u,
                cx + 25f * u, by - 3f * u
            )
            // Right upper paw outer bulge
            cubicTo(
                cx + 30f * u, by + 1f * u,
                cx + 29f * u, by + 10f * u,
                cx + 24f * u, by + 13f * u
            )
            // Right side torso down to bottom-right hind paw
            lineTo(cx + 20f * u, by + 27f * u + scruffStretch)
            cubicTo(
                cx + 21f * u, by + 44f * u + scruffStretch,
                cx - 2f * u, by + 46f * u + scruffStretch,
                cx - 6f * u, by + 35f * u + scruffStretch
            )
            // Crotch curve between hind paws
            quadraticBezierTo(cx - 10f * u, by + 33f * u + scruffStretch, cx - 14f * u, by + 36f * u + scruffStretch)
            // Bottom-left hind paw outer curve
            cubicTo(
                cx - 22f * u, by + 43f * u + scruffStretch,
                cx - 36f * u, by + 37f * u + scruffStretch,
                cx - 33f * u, by + 22f * u + scruffStretch
            )
            // Left torso up to left upper paw bulge
            lineTo(cx - 28f * u, by + 8f * u)
            cubicTo(
                cx - 33f * u, by + 3f * u,
                cx - 32f * u, by - 6f * u,
                cx - 27f * u, by - 9f * u
            )
            // Left cheek back to left ear base
            cubicTo(
                cx - 29f * u, by - 16f * u,
                cx - 27f * u, by - 23f * u,
                cx - 22f * u, by - 27f * u
            )
            close()
        }

        drawPath(catBodyPath, brush = softBodyBrush(furColor, Offset(cx, by), 44f * u, alphaMul))

        // 3. Three Golden-Tan Forehead Tabby Stripes (Exact match to Image 2!)
        val stripeCount = customization.spotPatternCount.coerceAtLeast(1)
        for (i in -1..1) {
            if (i == 0 || stripeCount >= 2) {
                val sx = cx + (1.5f + i * 5.2f) * u
                val sy = by - 35.2f * u + abs(i.toFloat()) * 0.8f * u
                drawRoundRect(
                    color = tabbyGold,
                    topLeft = Offset(sx - 2.1f * u, sy),
                    size = Size(4.2f * u, 7.8f * u),
                    cornerRadius = CornerRadius(2.1f * u, 2.1f * u)
                )
            }
        }

        // Pink Inner Ear Triangles (Image 2)
        val leftInnerEar = Path().apply {
            moveTo(cx - 18.5f * u, by - 29.5f * u)
            lineTo(cx - 14.5f * u, by - 39.5f * u + earFold)
            lineTo(cx - 8.5f * u, by - 33.5f * u)
            close()
        }
        val rightInnerEar = Path().apply {
            moveTo(cx + 14.5f * u, by - 30.5f * u)
            lineTo(cx + 22.5f * u, by - 33.5f * u + earFold)
            lineTo(cx + 21.5f * u, by - 24.5f * u)
            close()
        }
        drawPath(leftInnerEar, color = innerEarPink)
        drawPath(rightInnerEar, color = innerEarPink)

        // Draw outer bold black cat body outline over the forehead stripes
        drawPath(catBodyPath, color = inkBlack, style = boldStroke)

        // 4. Cat Face: Round Black Eyes, Bold 'ω' Mouth between eyes, and 2 Whiskers on each cheek (Image 2)
        val leftEyePos = Offset(cx - 10.2f * u, by - 17.5f * u)
        val rightEyePos = Offset(cx + 11.2f * u, by - 14.5f * u)
        val leftEyeColor = Color(customization.leftEyeColorHex).copy(alpha = alphaMul)
        val rightEyeColor = (if (customization.isOddEye) Color(customization.rightEyeColorHex) else Color(customization.leftEyeColorHex)).copy(alpha = alphaMul)

        if (isBlinking) {
            drawLine(color = inkBlack, start = Offset(leftEyePos.x - 3f * u, leftEyePos.y), end = Offset(leftEyePos.x + 3f * u, leftEyePos.y), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
            drawLine(color = inkBlack, start = Offset(rightEyePos.x - 3f * u, rightEyePos.y), end = Offset(rightEyePos.x + 3f * u, rightEyePos.y), strokeWidth = 2.6f * u, cap = StrokeCap.Round)
        } else {
            drawCircle(color = leftEyeColor, radius = 2.9f * u, center = leftEyePos)
            drawCircle(color = rightEyeColor, radius = 2.9f * u, center = rightEyePos)
        }

        // Bold 'ω' Cat Mouth directly between the eyes
        val mouthX = cx + 0.5f * u
        val mouthY = by - 14.2f * u
        val catMouth = Path().apply {
            moveTo(mouthX - 4.2f * u, mouthY - 0.5f * u)
            quadraticBezierTo(mouthX - 2.2f * u, mouthY + 2.4f * u, mouthX, mouthY - 0.3f * u)
            quadraticBezierTo(mouthX + 2.2f * u, mouthY + 2.4f * u, mouthX + 4.2f * u, mouthY - 0.5f * u)
        }
        drawPath(
            path = catMouth,
            color = inkBlack,
            style = Stroke(width = 2.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // 2 Thick Black Whisker Strokes on Each Cheek (Image 2)
        val whiskerStroke = 2.6f * u
        // Left cheek 2 whiskers
        drawLine(color = inkBlack, start = Offset(cx - 24f * u, by - 20.5f * u), end = Offset(cx - 19f * u, by - 19f * u), strokeWidth = whiskerStroke, cap = StrokeCap.Round)
        drawLine(color = inkBlack, start = Offset(cx - 24.5f * u, by - 16.5f * u), end = Offset(cx - 19.5f * u, by - 16.5f * u), strokeWidth = whiskerStroke, cap = StrokeCap.Round)
        // Right cheek 2 whiskers
        drawLine(color = inkBlack, start = Offset(cx + 19f * u, by - 14.5f * u), end = Offset(cx + 24f * u, by - 14.5f * u), strokeWidth = whiskerStroke, cap = StrokeCap.Round)
        drawLine(color = inkBlack, start = Offset(cx + 19f * u, by - 11.2f * u), end = Offset(cx + 24f * u, by - 10.2f * u), strokeWidth = whiskerStroke, cap = StrokeCap.Round)

        // 5. All 4 Forward-Facing Paws with Bold Arch Hoods & CORAL-PINK 4-Toe Beans (Image 2!)
        val pawWave = if (isWalking || isTappedReaction) sin(phase * 2f) * 2.5f * u else 0f
        val groomLiftY = if (isGrooming) -4.5f * u else 0f

        // Upper-Left Front Paw
        drawStickerFrontPaw(
            center = Offset(cx - 21.5f * u, by - 2.5f * u + pawWave),
            archAngleDeg = 22f,
            beanColor = pawBeanPink,
            outlineColor = inkBlack,
            toeCount = 4,
            u = u,
            strokeW = strokeW
        )
        // Upper-Right Front Paw (lifts slightly toward face when grooming)
        drawStickerFrontPaw(
            center = Offset(cx + 18.0f * u, by + 2.0f * u - pawWave + groomLiftY),
            archAngleDeg = -18f,
            beanColor = pawBeanPink,
            outlineColor = inkBlack,
            toeCount = 4,
            u = u,
            strokeW = strokeW
        )
        // Lower-Left Hind Paw
        drawStickerFrontPaw(
            center = Offset(cx - 21.5f * u, by + 26.5f * u + scruffStretch - pawWave),
            archAngleDeg = 10f,
            beanColor = pawBeanPink,
            outlineColor = inkBlack,
            toeCount = 4,
            u = u,
            strokeW = strokeW
        )
        // Lower-Right Hind Paw
        drawStickerFrontPaw(
            center = Offset(cx + 8.5f * u, by + 30.5f * u + scruffStretch + pawWave),
            archAngleDeg = -8f,
            beanColor = pawBeanPink,
            outlineColor = inkBlack,
            toeCount = 4,
            u = u,
            strokeW = strokeW
        )

        // Occasional carried yarn ball
        if (carriedToyName != null) {
            drawCircle(
                color = Color(0xFFFFA5B8),
                radius = 6.5f * u,
                center = Offset(cx, by + 8f * u)
            )
            drawCircle(
                color = inkBlack,
                radius = 6.5f * u,
                center = Offset(cx, by + 8f * u),
                style = Stroke(width = 2.0f * u)
            )
        }
    }
}

/**
 * Helper to draw the signature forward-facing paw from Reference Images 1 & 2:
 * - Bold black curved arch line framing the top of the paw
 * - 1 large oval main pad + 3 (Dog) or 4 (Cat) round toe bean dots arranged in an arc above it.
 */
private fun DrawScope.drawStickerFrontPaw(
    center: Offset,
    archAngleDeg: Float,
    beanColor: Color,
    outlineColor: Color,
    toeCount: Int,
    u: Float,
    strokeW: Float
) {
    rotate(degrees = archAngleDeg, pivot = center) {
        // Bold black semi-circular arch hood around the top of the paw
        val archRect = Rect(
            left = center.x - 8.8f * u,
            top = center.y - 8.5f * u,
            right = center.x + 8.8f * u,
            bottom = center.y + 6.5f * u
        )
        drawArc(
            color = outlineColor,
            startAngle = 192f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = archRect.topLeft,
            size = archRect.size,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        // Main central palm pad
        drawOval(
            color = beanColor,
            topLeft = Offset(center.x - 4.2f * u, center.y - 1.2f * u),
            size = Size(8.4f * u, 6.4f * u)
        )

        // Toe bean dots arranged in a curved fan above the main pad
        if (toeCount == 3) {
            // 3 toe dots (Reference Image 1: Puppy)
            val angles = listOf(-38f, 0f, 38f)
            angles.forEach { deg ->
                val rad = Math.toRadians((deg - 90f).toDouble())
                val tx = center.x + cos(rad).toFloat() * 5.2f * u
                val ty = center.y + 1.4f * u + sin(rad).toFloat() * 5.2f * u
                drawCircle(
                    color = beanColor,
                    radius = 1.45f * u,
                    center = Offset(tx, ty)
                )
            }
        } else {
            // 4 toe dots (Reference Image 2: Cat)
            val angles = listOf(-48f, -16f, 16f, 48f)
            angles.forEach { deg ->
                val rad = Math.toRadians((deg - 90f).toDouble())
                val tx = center.x + cos(rad).toFloat() * 5.6f * u
                val ty = center.y + 1.6f * u + sin(rad).toFloat() * 5.4f * u
                drawCircle(
                    color = beanColor,
                    radius = 1.55f * u,
                    center = Offset(tx, ty)
                )
            }
        }
    }
}

/**
 * ====================================================================================
 * 3. REFERENCE GECKO MODEL (Exact match to uploaded Image 3: `media_1795844772346_c4001dfa.jpg`)
 * - S-curve 3/4 view Harlequin Crested Gecko looking toward the top-right with tail curving to bottom-left.
 * - Colors from Image 3:
 *   * Deep Espresso Outline (`#3A2314`)
 *   * Dark Chocolate Brown Flanks & Limbs (`#5D3A22`)
 *   * Warm Camel-Tan Dorsal Back & Snout (`#D2A679`) with a darker diamond/teardrop crown mark (`#A3784E`)
 *   * Pale Butter-Cream Lateral Wave & Tail Stripe (`#F6E4A2`) with organic harlequin mottled spots
 *   * Large Ice-Blue Almond Eye (`#B7DCF0`) with a sharp vertical black slit pupil!
 *   * Splayed limbs with 4-5 rounded toes with dark brown tips.
 * ====================================================================================
 */
private fun DrawScope.drawReferenceGeckoModel(
    cx: Float,
    cy: Float,
    u: Float,
    customization: PetCustomization,
    dorsalTanColor: Color,
    phase: Float,
    isWalking: Boolean,
    isBlinking: Boolean,
    isLickingEye: Boolean,
    isTappedReaction: Boolean,
    isScruffDragged: Boolean,
    carriedToyName: String?,
    alphaMul: Float,
    facingDirection: Float
) {
    val espressoOutline = Color(0xFF3A2314).copy(alpha = alphaMul)
    val darkFlankBrown = Color(0xFF5D3A22).copy(alpha = alphaMul)
    val paleCreamYellow = Color(0xFFF6E4A2).copy(alpha = alphaMul)
    val crownPatchTan = Color(
        red = (dorsalTanColor.red * 0.78f).coerceIn(0f, 1f),
        green = (dorsalTanColor.green * 0.74f).coerceIn(0f, 1f),
        blue = (dorsalTanColor.blue * 0.68f).coerceIn(0f, 1f),
        alpha = alphaMul
    )
    val iceBlueEye = if (customization.isOddEye) Color(0xFF8BE8C8).copy(alpha = alphaMul) else Color(0xFFB7DCF0).copy(alpha = alphaMul)

    val outlineStroke = Stroke(width = 3.0f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val sWave = sin(phase * (if (isWalking) 3f else 1.5f)) * (if (isWalking) 4.0f * u else 1.6f * u)
    val limbWalk = if (isWalking) sin(phase * 3f) * 3.5f * u else 0f

    // 1. Splayed Reptile Limbs with 4-5 Rounded Toes & Dark Brown Mottled Markings (Image 3)
    // Left Hind Leg (extending middle-left)
    drawReferenceGeckoLimb(
        hip = Offset(cx - 17f * u, cy + 1f * u - sWave * 0.4f),
        knee = Offset(cx - 28f * u, cy - 8f * u + limbWalk),
        foot = Offset(cx - 33f * u, cy + 1f * u + limbWalk),
        baseColor = paleCreamYellow,
        mottleColor = darkFlankBrown,
        outlineColor = espressoOutline,
        toeAngles = listOf(155f, 185f, 215f, 245f),
        u = u,
        stroke = outlineStroke
    )

    // Right Hind Leg (extending down-center with knee bend and 5 splayed toes, exact match to Image 3!)
    drawReferenceGeckoLimb(
        hip = Offset(cx - 9f * u, cy + 5f * u + sWave * 0.3f),
        knee = Offset(cx + 2f * u, cy + 10f * u - limbWalk),
        foot = Offset(cx + 6f * u, cy + 20f * u - limbWalk),
        baseColor = paleCreamYellow,
        mottleColor = darkFlankBrown,
        outlineColor = espressoOutline,
        toeAngles = listOf(130f, 90f, 50f, 15f, -20f),
        u = u,
        stroke = outlineStroke
    )

    // Right Front Leg (tucked under chest/neck with dark brown arm & 3-4 cute toes)
    drawReferenceGeckoLimb(
        hip = Offset(cx + 5f * u, cy - 11f * u + sWave * 0.3f),
        knee = Offset(cx + 9f * u, cy - 4f * u + limbWalk),
        foot = Offset(cx + 15f * u, cy - 6f * u + limbWalk),
        baseColor = darkFlankBrown,
        mottleColor = darkFlankBrown,
        outlineColor = espressoOutline,
        toeAngles = listOf(75f, 35f, -5f, -40f),
        u = u,
        stroke = outlineStroke
    )

    // Top-left Front Shoulder/Hand peeking behind neck (Image 3)
    val backShoulder = Path().apply {
        moveTo(cx + 2f * u, cy - 26f * u)
        cubicTo(cx + 3f * u, cy - 33f * u, cx + 11f * u, cy - 33f * u, cx + 15f * u, cy - 28f * u)
        close()
    }
    drawPath(backShoulder, color = paleCreamYellow)
    drawPath(backShoulder, color = espressoOutline, style = outlineStroke)

    // 2. Main S-Curve Gecko Body & Sweeping Curved Tail Path (Image 3 silhouette)
    val geckoBodyPath = Path().apply {
        // Start at pointed snout tip on top-right
        moveTo(cx + 42f * u, cy - 18f * u + sWave * 0.3f)
        // Lower jaw & throat curve
        cubicTo(
            cx + 41f * u, cy - 11f * u + sWave * 0.3f,
            cx + 26f * u, cy - 8f * u + sWave * 0.3f,
            cx + 14f * u, cy - 12f * u + sWave * 0.3f
        )
        // Chest & belly arch down toward pelvis
        cubicTo(
            cx + 2f * u, cy - 8f * u,
            cx - 5f * u, cy - 1f * u,
            cx - 14f * u, cy + 7f * u - sWave * 0.4f
        )
        // Inner right curve of sweeping tail down to bottom-left tip
        cubicTo(
            cx - 26f * u, cy + 16f * u,
            cx - 34f * u, cy + 32f * u + sWave * 0.5f,
            cx - 20f * u, cy + 41f * u + sWave * 0.5f
        )
        // Rounded tail tip at bottom
        quadraticBezierTo(
            cx - 15f * u, cy + 43f * u + sWave * 0.5f,
            cx - 23f * u, cy + 43f * u + sWave * 0.5f
        )
        // Outer left curve of tail sweeping up through back spine
        cubicTo(
            cx - 42f * u, cy + 37f * u + sWave * 0.5f,
            cx - 36f * u, cy + 12f * u,
            cx - 21f * u, cy - 6f * u - sWave * 0.4f
        )
        // Dorsal spine arch up to back of head
        cubicTo(
            cx - 12f * u, cy - 18f * u,
            cx + 1f * u, cy - 25f * u,
            cx + 14f * u, cy - 28f * u + sWave * 0.3f
        )
        // Top of head & brow bulge
        cubicTo(
            cx + 20f * u, cy - 32f * u + sWave * 0.3f,
            cx + 26f * u, cy - 31f * u + sWave * 0.3f,
            cx + 30f * u, cy - 27f * u + sWave * 0.3f
        )
        // Brow bump & slope down to snout tip
        quadraticBezierTo(cx + 32f * u, cy - 31f * u + sWave * 0.3f, cx + 34f * u, cy - 25f * u + sWave * 0.3f)
        quadraticBezierTo(cx + 43f * u, cy - 22f * u + sWave * 0.3f, cx + 42f * u, cy - 18f * u + sWave * 0.3f)
        close()
    }

    // Base fill: Pale Butter-Cream Lateral & Tail tone
    drawPath(geckoBodyPath, color = paleCreamYellow)

    // 3. Camel-Tan Dorsal Back Band & Head Fill (Upper half of body & head, Image 3)
    val dorsalTanPath = Path().apply {
        moveTo(cx + 42f * u, cy - 18f * u + sWave * 0.3f)
        cubicTo(
            cx + 32f * u, cy - 14f * u + sWave * 0.3f,
            cx + 18f * u, cy - 16f * u + sWave * 0.3f,
            cx + 10f * u, cy - 20f * u + sWave * 0.3f
        )
        cubicTo(
            cx - 2f * u, cy - 16f * u,
            cx - 14f * u, cy - 5f * u,
            cx - 24f * u, cy + 7f * u - sWave * 0.4f
        )
        cubicTo(
            cx - 15f * u, cy - 14f * u,
            cx + 1f * u, cy - 25f * u,
            cx + 14f * u, cy - 28f * u + sWave * 0.3f
        )
        cubicTo(
            cx + 22f * u, cy - 32f * u + sWave * 0.3f,
            cx + 32f * u, cy - 28f * u + sWave * 0.3f,
            cx + 42f * u, cy - 18f * u + sWave * 0.3f
        )
        close()
    }
    drawPath(dorsalTanPath, color = dorsalTanColor.copy(alpha = alphaMul))

    // 4. Rich Dark Espresso-Brown Flank & Lower Jaw Stripe (Image 3 harlequin pattern)
    val darkFlankPath = Path().apply {
        moveTo(cx + 41f * u, cy - 16f * u + sWave * 0.3f)
        cubicTo(
            cx + 35f * u, cy - 11f * u + sWave * 0.3f,
            cx + 22f * u, cy - 9f * u + sWave * 0.3f,
            cx + 13f * u, cy - 13f * u + sWave * 0.3f
        )
        cubicTo(
            cx + 2f * u, cy - 10f * u,
            cx - 8f * u, cy + 1f * u,
            cx - 24f * u, cy + 15f * u - sWave * 0.3f
        )
        cubicTo(
            cx - 15f * u, cy + 2f * u,
            cx - 5f * u, cy - 12f * u,
            cx + 9f * u, cy - 17f * u + sWave * 0.3f
        )
        cubicTo(
            cx + 18f * u, cy - 13f * u + sWave * 0.3f,
            cx + 30f * u, cy - 13f * u + sWave * 0.3f,
            cx + 41f * u, cy - 16f * u + sWave * 0.3f
        )
        close()
    }
    drawPath(darkFlankPath, color = darkFlankBrown)

    // Harlequin mottled spots along lower back & tail (exact details from Image 3)
    val spotCount = customization.spotPatternCount.coerceAtLeast(1)
    drawCircle(color = darkFlankBrown, radius = 2.6f * u, center = Offset(cx - 14f * u, cy - 11f * u))
    if (spotCount >= 2) {
        drawOval(color = darkFlankBrown, topLeft = Offset(cx - 24f * u, cy - 1f * u), size = Size(4.2f * u, 3.0f * u))
        drawOval(color = darkFlankBrown, topLeft = Offset(cx - 25.5f * u, cy + 3f * u), size = Size(3.6f * u, 2.6f * u))
    }
    if (spotCount >= 3) {
        drawCircle(color = darkFlankBrown, radius = 1.8f * u, center = Offset(cx - 26f * u, cy + 7.5f * u))
    }

    // Darker Diamond/Triangle Crown Patch on top of Gecko Snout (Image 3)
    val crownPatch = Path().apply {
        moveTo(cx + 22f * u, cy - 26f * u + sWave * 0.3f)
        lineTo(cx + 33f * u, cy - 22f * u + sWave * 0.3f)
        lineTo(cx + 24f * u, cy - 19f * u + sWave * 0.3f)
        close()
    }
    drawPath(crownPatch, color = crownPatchTan)

    // Outer Bold Espresso Contour Outline
    drawPath(geckoBodyPath, color = espressoOutline, style = outlineStroke)

    // 5. Large Ice-Blue Almond Reptile Eye with Vertical Black Slit Pupil (Exact match to Image 3!)
    val eyeCenter = Offset(cx + 25.5f * u, cy - 16.5f * u + sWave * 0.3f)
    if (isBlinking) {
        drawLine(
            color = espressoOutline,
            start = Offset(eyeCenter.x - 3.8f * u, eyeCenter.y),
            end = Offset(eyeCenter.x + 3.8f * u, eyeCenter.y),
            strokeWidth = 2.4f * u,
            cap = StrokeCap.Round
        )
    } else {
        // Ice-blue almond eye fill
        drawOval(
            color = iceBlueEye,
            topLeft = Offset(eyeCenter.x - 4.0f * u, eyeCenter.y - 2.8f * u),
            size = Size(8.0f * u, 5.6f * u)
        )
        // Vertical black slit pupil
        drawOval(
            color = Color(0xFF101418).copy(alpha = alphaMul),
            topLeft = Offset(eyeCenter.x - 1.0f * u, eyeCenter.y - 2.3f * u),
            size = Size(2.0f * u, 4.6f * u)
        )
        // Dark brown almond eye outline
        drawOval(
            color = espressoOutline,
            topLeft = Offset(eyeCenter.x - 4.0f * u, eyeCenter.y - 2.8f * u),
            size = Size(8.0f * u, 5.6f * u),
            style = Stroke(width = 1.8f * u)
        )
    }

    // 6. Signature Gecko Action: Pink Tongue extending out to lick its Ice-Blue Eyeball!
    if (isLickingEye || isTappedReaction) {
        val lickT = (sin(phase * 3f) + 1f) / 2f
        val mouthTip = Offset(cx + 34f * u, cy - 13f * u + sWave * 0.3f)
        val tongueEnd = Offset(
            x = mouthTip.x + (eyeCenter.x - mouthTip.x) * (0.45f + 0.55f * lickT),
            y = mouthTip.y + (eyeCenter.y - mouthTip.y) * (0.45f + 0.55f * lickT)
        )
        val tonguePath = Path().apply {
            moveTo(mouthTip.x, mouthTip.y)
            quadraticBezierTo(cx + 33f * u, cy - 18f * u + sWave * 0.3f, tongueEnd.x, tongueEnd.y)
        }
        drawPath(
            path = tonguePath,
            color = Color(0xFFFF7A95).copy(alpha = alphaMul),
            style = Stroke(width = 3.2f * u, cap = StrokeCap.Round)
        )
        drawCircle(
            color = Color(0xFFFF5E7E).copy(alpha = alphaMul),
            radius = 2.2f * u,
            center = tongueEnd
        )
    }
}

private fun DrawScope.drawReferenceGeckoLimb(
    hip: Offset,
    knee: Offset,
    foot: Offset,
    baseColor: Color,
    mottleColor: Color,
    outlineColor: Color,
    toeAngles: List<Float>,
    u: Float,
    stroke: Stroke
) {
    // Limb bone segments
    val limbPath = Path().apply {
        moveTo(hip.x, hip.y)
        quadraticBezierTo(knee.x, knee.y, foot.x, foot.y)
    }
    drawPath(limbPath, color = outlineColor, style = Stroke(width = 9.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(limbPath, color = baseColor, style = Stroke(width = 6.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    // Mottled brown knee stripe
    drawCircle(color = mottleColor, radius = 2.6f * u, center = knee)

    // Splayed rounded gecko toes with dark brown tips
    toeAngles.forEach { angleDeg ->
        val rad = Math.toRadians(angleDeg.toDouble())
        val tipX = foot.x + cos(rad).toFloat() * 5.8f * u
        val tipY = foot.y + sin(rad).toFloat() * 5.8f * u
        drawLine(
            color = outlineColor,
            start = foot,
            end = Offset(tipX, tipY),
            strokeWidth = 4.6f * u,
            cap = StrokeCap.Round
        )
        drawLine(
            color = mottleColor,
            start = foot,
            end = Offset(tipX, tipY),
            strokeWidth = 2.4f * u,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawHeartParticle(center: Offset, size: Float, color: Color) {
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
    drawPath(path = path, color = color, style = Fill)
}
