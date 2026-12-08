package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import com.example.game.BoosterType
import com.example.game.CatColor
import com.example.game.SpecialType
import com.example.ui.theme.CandyGold
import com.example.ui.theme.CandyGoldDeep
import com.example.ui.theme.CandyPinkBright
import com.example.ui.theme.CandyPinkDeep
import com.example.ui.theme.CandyPinkPrimary
import com.example.ui.theme.CatBlueDark
import com.example.ui.theme.CatBlueLight
import com.example.ui.theme.CatBlueMain
import com.example.ui.theme.CatOrangeDark
import com.example.ui.theme.CatOrangeLight
import com.example.ui.theme.CatOrangeMain
import com.example.ui.theme.CatPinkDark
import com.example.ui.theme.CatPinkLight
import com.example.ui.theme.CatPinkMain
import com.example.ui.theme.CatPurpleDark
import com.example.ui.theme.CatPurpleLight
import com.example.ui.theme.CatPurpleMain
import com.example.ui.theme.CatWhiteDark
import com.example.ui.theme.CatWhiteLight
import com.example.ui.theme.CatWhiteMain
import com.example.ui.theme.CatYellowDark
import com.example.ui.theme.CatYellowLight
import com.example.ui.theme.CatYellowMain
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun CatColor.palette(): Triple<Color, Color, Color> = when (this) {
    CatColor.PINK -> Triple(CatPinkLight, CatPinkMain, CatPinkDark)
    CatColor.BLUE -> Triple(CatBlueLight, CatBlueMain, CatBlueDark)
    CatColor.ORANGE -> Triple(CatOrangeLight, CatOrangeMain, CatOrangeDark)
    CatColor.PURPLE -> Triple(CatPurpleLight, CatPurpleMain, CatPurpleDark)
    CatColor.YELLOW -> Triple(CatYellowLight, CatYellowMain, CatYellowDark)
    CatColor.WHITE -> Triple(CatWhiteLight, CatWhiteMain, CatWhiteDark)
}

@Composable
fun CatCandyView(
    color: CatColor,
    special: SpecialType,
    modifier: Modifier = Modifier,
    isHinted: Boolean = false
) {
    val hintScale = if (isHinted) {
        val infiniteTransition = rememberInfiniteTransition(label = "hint_anim")
        val pulse by infiniteTransition.animateFloat(
            initialValue = 0.93f,
            targetValue = 1.09f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 550),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hint_pulse"
        )
        pulse
    } else 1f

    if (special == SpecialType.RAINBOW) {
        val infiniteTransition = rememberInfiniteTransition(label = "rainbow_anim")
        val spinAngle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rainbow_spin"
        )

        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = hintScale
                    scaleY = hintScale
                }
        ) {
            // Rotating rainbow rays in a lightweight GPU-rotated layer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = spinAngle }
                    .drawWithCache {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val radius = minOf(size.width, size.height) * 0.47f
                        val rayCount = 14
                        val rayColors = listOf(
                            Color(0xFFFF4D9E),
                            Color(0xFFFFB830),
                            Color(0xFFFFEE44),
                            Color(0xFF4BE87A),
                            Color(0xFF33C4FF),
                            Color(0xFFB366FF)
                        )
                        val rays = List(rayCount) { i ->
                            val angle = (i * 360f / rayCount) * (PI / 180.0)
                            val end = Offset(
                                cx + (radius * 1.32f * cos(angle)).toFloat(),
                                cy + (radius * 1.32f * sin(angle)).toFloat()
                            )
                            val brush = Brush.linearGradient(
                                colors = listOf(Color.White, rayColors[i % 6].copy(alpha = 0f)),
                                start = Offset(cx, cy),
                                end = end
                            )
                            Triple(Offset(cx, cy), end, brush)
                        }
                        val strokeW = radius * 0.24f
                        onDrawBehind {
                            rays.forEach { (start, end, brush) ->
                                drawLine(
                                    brush = brush,
                                    start = start,
                                    end = end,
                                    strokeWidth = strokeW,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
            )
            // Cached static Rainbow Feather Cat face on top
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val radius = minOf(size.width, size.height) * 0.47f
                        val r = radius * 0.85f
                        val headCy = cy + r * 0.08f
                        val glowBrush = Brush.radialGradient(
                            listOf(Color.White, Color(0xFFFFE6FA).copy(alpha = 0.65f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = radius * 1.15f
                        )
                        val earBrush = Brush.linearGradient(
                            listOf(Color(0xFFFF4D9E), Color(0xFFFFD83D), Color(0xFF33C4FF))
                        )
                        val ears = listOf(-1f, 1f).map { dir ->
                            Path().apply {
                                val bx = cx + dir * r * 0.52f
                                val by = headCy - r * 0.35f
                                moveTo(bx - dir * r * 0.22f, by)
                                lineTo(bx + dir * r * 0.38f, by - r * 0.66f)
                                lineTo(bx + dir * r * 0.34f, by + r * 0.22f)
                                close()
                            }
                        }
                        val headPath = buildFluffyFeatherHeadPath(cx, headCy, r)
                        val sweepBrush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFFFF4D9E),
                                Color(0xFFFF9A2E),
                                Color(0xFFFFEE44),
                                Color(0xFF4BE87A),
                                Color(0xFF33C4FF),
                                Color(0xFFB366FF),
                                Color(0xFFFF4D9E)
                            ),
                            center = Offset(cx, headCy)
                        )
                        val sheenBrush = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.86f), Color.White.copy(alpha = 0.0f)),
                            center = Offset(cx, headCy + r * 0.08f),
                            radius = r * 0.78f
                        )
                        val headOutlineStroke = Stroke(width = r * 0.09f, join = StrokeJoin.Round)
                        val winkLeft = buildWinkEyePath(cx - r * 0.38f, headCy - r * 0.05f, r * 0.19f)
                        val winkRight = buildWinkEyePath(cx + r * 0.38f, headCy - r * 0.05f, r * 0.19f)
                        val eyeStroke = Stroke(width = r * 0.19f * 0.42f, cap = StrokeCap.Round)
                        val smilePath = Path().apply {
                            moveTo(cx - r * 0.22f, headCy + r * 0.22f)
                            quadraticTo(cx, headCy + r * 0.46f, cx + r * 0.22f, headCy + r * 0.22f)
                        }
                        val smileStroke = Stroke(width = r * 0.09f, cap = StrokeCap.Round)

                        onDrawBehind {
                            drawCircle(brush = glowBrush, radius = radius * 1.15f, center = Offset(cx, cy))
                            ears.forEach { drawPath(path = it, brush = earBrush) }
                            drawPath(path = headPath, brush = sweepBrush)
                            drawOval(
                                brush = sheenBrush,
                                topLeft = Offset(cx - r * 0.82f, headCy - r * 0.68f),
                                size = Size(r * 1.64f, r * 1.36f)
                            )
                            drawPath(path = headPath, color = Color.White, style = headOutlineStroke)
                            drawPath(path = winkLeft, color = Color(0xFF2B0B38), style = eyeStroke)
                            drawPath(path = winkRight, color = Color(0xFF2B0B38), style = eyeStroke)
                            drawPath(path = smilePath, color = Color(0xFF3E104A), style = smileStroke)
                        }
                    }
            )
        }
        return
    }

    // Standard & Special (Striped/Wrapped) Feather Cats: 100% cached geometry & gradients, ZERO per-frame allocations!
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = hintScale
                scaleY = hintScale
            }
            .drawWithCache {
                val (lightCol, mainCol, darkCol) = color.palette()
                val radius = minOf(size.width, size.height) * 0.43f
                val cx = size.width / 2f
                val cy = size.height / 2f
                val headCy = cy + radius * 0.10f

                val wrappedHalo = if (special == SpecialType.WRAPPED) {
                    Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.9f), CandyGold.copy(alpha = 0.65f), mainCol.copy(alpha = 0.25f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = radius * 1.28f
                    )
                } else null

                val earWidth = radius * 0.56f
                val earHeight = radius * 0.64f
                val earGrad = Brush.verticalGradient(listOf(lightCol, mainCol, darkCol))
                val earStroke = Stroke(width = radius * 0.055f, join = StrokeJoin.Round)
                val innerEarGrad = Brush.verticalGradient(
                    listOf(Color(0xFFFFCBE4), if (color == CatColor.PINK) Color(0xFFFF95C8) else Color(0xFFFF86BE))
                )
                val earPaths = listOf(-1f, 1f).map { dir ->
                    val outer = Path().apply {
                        val baseX = cx + dir * radius * 0.54f
                        val baseY = headCy - radius * 0.38f
                        moveTo(baseX - dir * earWidth * 0.46f, baseY - earHeight * 0.02f)
                        quadraticTo(
                            baseX + dir * earWidth * 0.12f,
                            baseY - earHeight * 0.98f,
                            baseX + dir * earWidth * 0.54f,
                            baseY - earHeight * 0.96f
                        )
                        quadraticTo(
                            baseX + dir * earWidth * 0.64f,
                            baseY - earHeight * 0.58f,
                            baseX + dir * earWidth * 0.78f,
                            baseY - earHeight * 0.50f
                        )
                        quadraticTo(
                            baseX + dir * earWidth * 0.66f,
                            baseY - earHeight * 0.08f,
                            baseX + dir * earWidth * 0.46f,
                            baseY + earHeight * 0.30f
                        )
                        close()
                    }
                    val inner = Path().apply {
                        val bx = cx + dir * radius * 0.54f
                        val by = headCy - radius * 0.42f
                        moveTo(bx - dir * earWidth * 0.14f, by + earHeight * 0.02f)
                        lineTo(bx + dir * earWidth * 0.38f, by - earHeight * 0.58f)
                        lineTo(bx + dir * earWidth * 0.28f, by + earHeight * 0.14f)
                        close()
                    }
                    outer to inner
                }

                val headPath = buildFluffyFeatherHeadPath(cx, headCy, radius)
                val headGrad = Brush.radialGradient(
                    colors = listOf(lightCol, mainCol, darkCol),
                    center = Offset(cx - radius * 0.22f, headCy - radius * 0.34f),
                    radius = radius * 1.48f
                )
                val crownSheen = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.76f), Color.White.copy(alpha = 0.04f))
                )
                val headOutlineStroke = Stroke(
                    width = if (special == SpecialType.WRAPPED) radius * 0.11f else radius * 0.055f,
                    join = StrokeJoin.Round
                )

                val stripedBrush = when (special) {
                    SpecialType.STRIPED_H -> Brush.horizontalGradient(
                        listOf(Color.White.copy(alpha = 0.25f), Color.White.copy(alpha = 0.88f), Color.White.copy(alpha = 0.25f))
                    )
                    SpecialType.STRIPED_V -> Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.25f), Color.White.copy(alpha = 0.88f), Color.White.copy(alpha = 0.25f))
                    )
                    else -> null
                }

                val cheekColor = if (color == CatColor.PINK) Color(0xFFFF9EC8) else Color(0xFFFF7AA8)
                val cheekBrushes = listOf(-1f, 1f).map { dir ->
                    val center = Offset(cx + dir * radius * 0.48f, headCy + radius * 0.16f)
                    center to Brush.radialGradient(
                        colors = listOf(cheekColor.copy(alpha = 0.75f), cheekColor.copy(alpha = 0f)),
                        center = center,
                        radius = radius * 0.24f
                    )
                }

                val eyeY = headCy - radius * 0.04f
                val eyeOffset = radius * 0.38f
                val eyeR = radius * 0.19f
                val leftWink = (color == CatColor.WHITE || color == CatColor.PURPLE || color == CatColor.YELLOW)
                val rightWink = (color == CatColor.ORANGE || color == CatColor.PINK || color == CatColor.YELLOW)
                val leftWinkPath = if (leftWink) buildWinkEyePath(cx - eyeOffset, eyeY, eyeR) else null
                val rightWinkPath = if (rightWink) buildWinkEyePath(cx + eyeOffset, eyeY, eyeR) else null
                val winkStroke = Stroke(width = eyeR * 0.42f, cap = StrokeCap.Round)

                val nosePath = Path().apply {
                    moveTo(cx - radius * 0.095f, headCy + radius * 0.12f)
                    lineTo(cx + radius * 0.095f, headCy + radius * 0.12f)
                    lineTo(cx, headCy + radius * 0.22f)
                    close()
                }
                val mouthPath = Path().apply {
                    moveTo(cx - radius * 0.21f, headCy + radius * 0.29f)
                    quadraticTo(cx - radius * 0.10f, headCy + radius * 0.41f, cx, headCy + radius * 0.26f)
                    quadraticTo(cx + radius * 0.10f, headCy + radius * 0.41f, cx + radius * 0.21f, headCy + radius * 0.29f)
                }
                val mouthStroke = Stroke(width = radius * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val plumeAlpha = if (color == CatColor.WHITE) 0.75f else 0.35f

                onDrawBehind {
                    if (wrappedHalo != null) {
                        drawCircle(brush = wrappedHalo, radius = radius * 1.28f, center = Offset(cx, cy))
                    }

                    // Drop shadow
                    drawOval(
                        color = Color.Black.copy(alpha = 0.22f),
                        topLeft = Offset(cx - radius * 0.90f, cy + radius * 0.64f),
                        size = Size(radius * 1.80f, radius * 0.42f)
                    )

                    // Ears
                    earPaths.forEach { (outer, inner) ->
                        drawPath(path = outer, brush = earGrad)
                        drawPath(path = outer, color = darkCol.copy(alpha = 0.55f), style = earStroke)
                        drawPath(path = inner, brush = innerEarGrad)
                    }

                    // Feathered Head
                    drawPath(path = headPath, brush = headGrad)

                    // Silky feather cheek highlights
                    listOf(-1f, 1f).forEach { dir ->
                        drawLine(
                            color = Color.White.copy(alpha = plumeAlpha),
                            start = Offset(cx + dir * radius * 0.72f, headCy + radius * 0.02f),
                            end = Offset(cx + dir * radius * 0.96f, headCy + radius * 0.10f),
                            strokeWidth = radius * 0.07f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White.copy(alpha = plumeAlpha * 0.85f),
                            start = Offset(cx + dir * radius * 0.68f, headCy + radius * 0.22f),
                            end = Offset(cx + dir * radius * 0.92f, headCy + radius * 0.30f),
                            strokeWidth = radius * 0.06f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Striped ribbons
                    if (stripedBrush != null) {
                        if (special == SpecialType.STRIPED_H) {
                            for (i in -1..1) {
                                val yOff = headCy + i * radius * 0.40f
                                drawRoundRect(
                                    brush = stripedBrush,
                                    topLeft = Offset(cx - radius * 0.86f, yOff - radius * 0.09f),
                                    size = Size(radius * 1.72f, radius * 0.18f),
                                    cornerRadius = CornerRadius(radius * 0.09f, radius * 0.09f)
                                )
                            }
                        } else {
                            for (i in -1..1) {
                                val xOff = cx + i * radius * 0.42f
                                drawRoundRect(
                                    brush = stripedBrush,
                                    topLeft = Offset(xOff - radius * 0.09f, headCy - radius * 0.70f),
                                    size = Size(radius * 0.18f, radius * 1.40f),
                                    cornerRadius = CornerRadius(radius * 0.09f, radius * 0.09f)
                                )
                            }
                        }
                    }

                    // Forehead feather markings
                    if ((color == CatColor.PINK || color == CatColor.ORANGE || color == CatColor.YELLOW) &&
                        special == SpecialType.NONE
                    ) {
                        for (i in -1..1) {
                            val sx = cx + i * radius * 0.18f
                            val topY = if (i == 0) headCy - radius * 0.74f else headCy - radius * 0.66f
                            drawLine(
                                color = darkCol.copy(alpha = 0.42f),
                                start = Offset(sx, topY),
                                end = Offset(sx, headCy - radius * 0.46f),
                                strokeWidth = radius * 0.085f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Glossy crown sheen
                    drawOval(
                        brush = crownSheen,
                        topLeft = Offset(cx - radius * 0.56f, headCy - radius * 0.68f),
                        size = Size(radius * 1.12f, radius * 0.36f)
                    )

                    // Crisp outer feather outline
                    drawPath(
                        path = headPath,
                        color = if (special == SpecialType.WRAPPED) CandyGold else darkCol.copy(alpha = 0.62f),
                        style = headOutlineStroke
                    )

                    // Airbrushed cheeks
                    cheekBrushes.forEach { (center, brush) ->
                        drawCircle(brush = brush, radius = radius * 0.24f, center = center)
                    }

                    // Eyes
                    if (leftWinkPath != null) {
                        drawPath(path = leftWinkPath, color = Color(0xFF2B0B38), style = winkStroke)
                    } else {
                        val ex = cx - eyeOffset
                        drawCircle(color = Color(0xFF1F062A), radius = eyeR, center = Offset(ex, eyeY))
                        drawCircle(color = Color(0xFF632885).copy(alpha = 0.55f), radius = eyeR * 0.65f, center = Offset(ex, eyeY + eyeR * 0.2f))
                        drawCircle(color = Color.White, radius = eyeR * 0.38f, center = Offset(ex - eyeR * 0.30f, eyeY - eyeR * 0.30f))
                        drawCircle(color = Color.White.copy(alpha = 0.9f), radius = eyeR * 0.19f, center = Offset(ex + eyeR * 0.28f, eyeY + eyeR * 0.28f))
                    }

                    if (rightWinkPath != null) {
                        drawPath(path = rightWinkPath, color = Color(0xFF2B0B38), style = winkStroke)
                    } else {
                        val ex = cx + eyeOffset
                        drawCircle(color = Color(0xFF1F062A), radius = eyeR, center = Offset(ex, eyeY))
                        drawCircle(color = Color(0xFF632885).copy(alpha = 0.55f), radius = eyeR * 0.65f, center = Offset(ex, eyeY + eyeR * 0.2f))
                        drawCircle(color = Color.White, radius = eyeR * 0.38f, center = Offset(ex - eyeR * 0.30f, eyeY - eyeR * 0.30f))
                        drawCircle(color = Color.White.copy(alpha = 0.9f), radius = eyeR * 0.19f, center = Offset(ex + eyeR * 0.28f, eyeY + eyeR * 0.28f))
                    }

                    // Nose & ":3" Smile
                    drawPath(
                        path = nosePath,
                        color = if (color == CatColor.PINK) Color(0xFF421254) else Color(0xFFFF4D8D)
                    )
                    drawPath(path = mouthPath, color = Color(0xFF3E104A), style = mouthStroke)

                    // Whiskers
                    listOf(-1f, 1f).forEach { dir ->
                        drawLine(
                            color = darkCol.copy(alpha = 0.50f),
                            start = Offset(cx + dir * radius * 0.58f, headCy + radius * 0.08f),
                            end = Offset(cx + dir * radius * 0.88f, headCy + radius * 0.02f),
                            strokeWidth = radius * 0.042f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = darkCol.copy(alpha = 0.50f),
                            start = Offset(cx + dir * radius * 0.58f, headCy + radius * 0.21f),
                            end = Offset(cx + dir * radius * 0.88f, headCy + radius * 0.25f),
                            strokeWidth = radius * 0.042f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
    )
}

private fun buildWinkEyePath(ex: Float, ey: Float, r: Float): Path = Path().apply {
    moveTo(ex - r * 0.9f, ey + r * 0.18f)
    quadraticTo(ex, ey - r * 0.88f, ex + r * 0.9f, ey + r * 0.18f)
}

private fun buildFluffyFeatherHeadPath(cx: Float, cy: Float, r: Float): Path {
    return Path().apply {
        moveTo(cx - r * 0.36f, cy - r * 0.72f)
        quadraticTo(cx - r * 0.14f, cy - r * 0.92f, cx - r * 0.04f, cy - r * 0.80f)
        quadraticTo(cx + r * 0.04f, cy - r * 0.98f, cx + r * 0.12f, cy - r * 0.78f)
        quadraticTo(cx + r * 0.24f, cy - r * 0.88f, cx + r * 0.38f, cy - r * 0.72f)

        quadraticTo(cx + r * 0.82f, cy - r * 0.62f, cx + r * 0.94f, cy - r * 0.26f)
        quadraticTo(cx + r * 1.12f, cy - r * 0.12f, cx + r * 0.96f, cy + r * 0.04f)
        quadraticTo(cx + r * 1.13f, cy + r * 0.18f, cx + r * 0.93f, cy + r * 0.30f)
        quadraticTo(cx + r * 1.04f, cy + r * 0.48f, cx + r * 0.78f, cy + r * 0.56f)

        quadraticTo(cx + r * 0.46f, cy + r * 0.84f, cx + r * 0.14f, cy + r * 0.80f)
        quadraticTo(cx, cy + r * 0.90f, cx - r * 0.14f, cy + r * 0.80f)
        quadraticTo(cx - r * 0.46f, cy + r * 0.84f, cx - r * 0.78f, cy + r * 0.56f)

        quadraticTo(cx - r * 1.04f, cy + r * 0.48f, cx - r * 0.93f, cy + r * 0.30f)
        quadraticTo(cx - r * 1.13f, cy + r * 0.18f, cx - r * 0.96f, cy + r * 0.04f)
        quadraticTo(cx - r * 1.12f, cy - r * 0.12f, cx - r * 0.94f, cy - r * 0.26f)
        quadraticTo(cx - r * 0.82f, cy - r * 0.62f, cx - r * 0.36f, cy - r * 0.72f)
        close()
    }
}

@Composable
fun FluffyKittenMascot(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "kitten_wave")
    val waveAngle by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "paw_wave"
    )

    Box(modifier = modifier) {
        // Static cached mascot body & feathered head
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val cx = w * 0.46f
                    val cy = h * 0.48f
                    val r = minOf(w, h) * 0.34f

                    val bodyBrush = Brush.verticalGradient(listOf(Color.White, Color(0xFFF6ECF2)))
                    val collarBrush = Brush.horizontalGradient(listOf(CandyPinkDeep, CandyPinkPrimary, CandyPinkBright))
                    val bellBrush = Brush.radialGradient(listOf(Color(0xFFFFF8B8), CandyGold, CandyGoldDeep))
                    val earPairs = listOf(-1f, 1f).map { dir ->
                        val ear = Path().apply {
                            val bx = cx + dir * r * 0.54f
                            val by = cy - r * 0.45f
                            moveTo(bx - dir * r * 0.28f, by)
                            lineTo(bx + dir * r * 0.36f, by - r * 0.68f)
                            lineTo(bx + dir * r * 0.40f, by + r * 0.25f)
                            close()
                        }
                        val inner = Path().apply {
                            val bx = cx + dir * r * 0.54f
                            val by = cy - r * 0.45f
                            moveTo(bx - dir * r * 0.12f, by)
                            lineTo(bx + dir * r * 0.23f, by - r * 0.42f)
                            lineTo(bx + dir * r * 0.22f, by + r * 0.12f)
                            close()
                        }
                        ear to inner
                    }
                    val headPath = buildFluffyFeatherHeadPath(cx, cy, r)
                    val headBrush = Brush.radialGradient(
                        listOf(Color.White, Color(0xFFFFFAFC), Color(0xFFEDE1EA)),
                        center = Offset(cx - r * 0.2f, cy - r * 0.2f),
                        radius = r * 1.4f
                    )
                    val strokeW = Stroke(width = r * 0.045f, join = StrokeJoin.Round)
                    val cheeks = listOf(-1f, 1f).map { dir ->
                        val c = Offset(cx + dir * r * 0.50f, cy + r * 0.16f)
                        c to Brush.radialGradient(
                            listOf(Color(0xFFFF9EC8).copy(alpha = 0.7f), Color.Transparent),
                            center = c,
                            radius = r * 0.24f
                        )
                    }
                    val nose = Path().apply {
                        moveTo(cx - r * 0.09f, cy + r * 0.11f)
                        lineTo(cx + r * 0.09f, cy + r * 0.11f)
                        lineTo(cx, cy + r * 0.21f)
                        close()
                    }
                    val mouth = Path().apply {
                        moveTo(cx - r * 0.18f, cy + r * 0.26f)
                        quadraticTo(cx, cy + r * 0.56f, cx + r * 0.18f, cy + r * 0.26f)
                        close()
                    }

                    onDrawBehind {
                        drawOval(
                            brush = bodyBrush,
                            topLeft = Offset(cx - r * 0.84f, cy + r * 0.48f),
                            size = Size(r * 1.68f, r * 1.26f)
                        )
                        drawRoundRect(
                            brush = collarBrush,
                            topLeft = Offset(cx - r * 0.66f, cy + r * 0.62f),
                            size = Size(r * 1.32f, r * 0.22f),
                            cornerRadius = CornerRadius(r * 0.11f, r * 0.11f)
                        )
                        drawCircle(brush = bellBrush, radius = r * 0.21f, center = Offset(cx, cy + r * 0.89f))
                        drawCircle(color = Color(0xFF6B4100), radius = r * 0.05f, center = Offset(cx, cy + r * 0.95f))

                        earPairs.forEach { (ear, inner) ->
                            drawPath(path = ear, color = Color.White)
                            drawPath(path = ear, color = Color(0xFFE6D9E2), style = strokeW)
                            drawPath(path = inner, color = Color(0xFFFFA8CE))
                        }

                        drawPath(path = headPath, brush = headBrush)
                        drawPath(path = headPath, color = Color(0xFFE2D0DC), style = strokeW)

                        cheeks.forEach { (c, b) -> drawCircle(brush = b, radius = r * 0.24f, center = c) }

                        listOf(-1f, 1f).forEach { dir ->
                            val ex = cx + dir * r * 0.40f
                            val ey = cy - r * 0.06f
                            drawCircle(color = Color(0xFF1A3A6E), radius = r * 0.22f, center = Offset(ex, ey))
                            drawCircle(color = Color(0xFF0E132B), radius = r * 0.15f, center = Offset(ex, ey))
                            drawCircle(color = Color.White, radius = r * 0.08f, center = Offset(ex - r * 0.07f, ey - r * 0.07f))
                            drawCircle(color = Color.White, radius = r * 0.04f, center = Offset(ex + r * 0.06f, ey + r * 0.06f))
                        }

                        drawPath(path = nose, color = Color(0xFFFF66A3))
                        drawPath(path = mouth, color = Color(0xFFD62B66))
                    }
                }
        )

        // Lightweight waving paw layer
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.46f
            val cy = h * 0.48f
            val r = minOf(w, h) * 0.34f
            rotate(degrees = waveAngle, pivot = Offset(cx + r * 0.72f, cy + r * 0.72f)) {
                drawOval(
                    color = Color.White,
                    topLeft = Offset(cx + r * 0.64f, cy + r * 0.14f),
                    size = Size(r * 0.58f, r * 0.70f)
                )
                drawOval(
                    color = Color(0xFFE0D2DC),
                    topLeft = Offset(cx + r * 0.64f, cy + r * 0.14f),
                    size = Size(r * 0.58f, r * 0.70f),
                    style = Stroke(width = r * 0.045f)
                )
                drawCircle(
                    color = CandyPinkBright,
                    radius = r * 0.12f,
                    center = Offset(cx + r * 0.93f, cy + r * 0.45f)
                )
                listOf(-0.14f, 0f, 0.14f).forEachIndexed { idx, dx ->
                    val dy = if (idx == 1) -0.05f else 0.02f
                    drawCircle(
                        color = CandyPinkBright,
                        radius = r * 0.055f,
                        center = Offset(cx + r * (0.93f + dx), cy + r * (0.28f + dy))
                    )
                }
            }
        }
    }
}

@Composable
fun BoosterIconCanvas(boosterType: BoosterType, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.drawWithCache {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = minOf(size.width, size.height) * 0.41f
            val hammerHandle = Brush.horizontalGradient(listOf(Color(0xFFCC6D1E), Color(0xFFFFBC6B)))
            val hammerHead = Brush.verticalGradient(listOf(Color(0xFF54CEFF), Color(0xFF5D2FD6)))
            val bombGrad = Brush.radialGradient(listOf(Color(0xFFBD66FF), Color(0xFF4C169E)))
            val swirlGrad = Brush.sweepGradient(
                listOf(
                    Color(0xFFFF3D8B),
                    Color(0xFFFFB830),
                    Color(0xFF4BE87A),
                    Color(0xFF29B6F6),
                    Color(0xFFA84BFF),
                    Color(0xFFFF3D8B)
                ),
                center = Offset(cx, cy - r * 0.12f)
            )
            val pawGrad = Brush.verticalGradient(listOf(CandyPinkBright, CandyPinkPrimary, CandyPinkDeep))
            val toeGrad = Brush.verticalGradient(listOf(CandyPinkBright, CandyPinkPrimary))

            onDrawBehind {
                when (boosterType) {
                    BoosterType.HAMMER -> {
                        rotate(degrees = -34f, pivot = Offset(cx, cy)) {
                            drawRoundRect(
                                brush = hammerHandle,
                                topLeft = Offset(cx - r * 0.13f, cy - r * 0.1f),
                                size = Size(r * 0.26f, r * 1.05f),
                                cornerRadius = CornerRadius(r * 0.13f, r * 0.13f)
                            )
                            drawRoundRect(
                                brush = hammerHead,
                                topLeft = Offset(cx - r * 0.58f, cy - r * 0.64f),
                                size = Size(r * 1.16f, r * 0.54f),
                                cornerRadius = CornerRadius(r * 0.22f, r * 0.22f)
                            )
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.5f),
                                topLeft = Offset(cx - r * 0.44f, cy - r * 0.56f),
                                size = Size(r * 0.88f, r * 0.12f),
                                cornerRadius = CornerRadius(r * 0.06f, r * 0.06f)
                            )
                        }
                    }
                    BoosterType.BOMB -> {
                        drawLine(
                            color = CandyGold,
                            start = Offset(cx, cy - r * 0.62f),
                            end = Offset(cx + r * 0.26f, cy - r * 0.94f),
                            strokeWidth = r * 0.13f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(color = Color(0xFFFF5722), radius = r * 0.17f, center = Offset(cx + r * 0.29f, cy - r * 0.95f))
                        drawCircle(color = CandyGold, radius = r * 0.09f, center = Offset(cx + r * 0.29f, cy - r * 0.95f))
                        drawCircle(brush = bombGrad, radius = r * 0.72f, center = Offset(cx, cy + r * 0.08f))
                        drawCircle(color = Color.White.copy(alpha = 0.9f), radius = r * 0.2f, center = Offset(cx, cy + r * 0.2f))
                        listOf(-0.24f, 0f, 0.24f).forEachIndexed { idx, dx ->
                            val dy = if (idx == 1) -0.14f else -0.04f
                            drawCircle(
                                color = Color.White.copy(alpha = 0.9f),
                                radius = r * 0.09f,
                                center = Offset(cx + r * dx, cy + r * dy)
                            )
                        }
                    }
                    BoosterType.LOLLIPOP -> {
                        drawRoundRect(
                            color = Color(0xFFEDE4F0),
                            topLeft = Offset(cx - r * 0.09f, cy + r * 0.25f),
                            size = Size(r * 0.18f, r * 0.72f),
                            cornerRadius = CornerRadius(r * 0.09f, r * 0.09f)
                        )
                        drawCircle(brush = swirlGrad, radius = r * 0.67f, center = Offset(cx, cy - r * 0.12f))
                        drawCircle(
                            color = Color.White.copy(alpha = 0.75f),
                            radius = r * 0.42f,
                            center = Offset(cx, cy - r * 0.12f),
                            style = Stroke(width = r * 0.09f)
                        )
                    }
                    BoosterType.EXTRA_MOVES -> {
                        drawOval(
                            brush = pawGrad,
                            topLeft = Offset(cx - r * 0.50f, cy - r * 0.08f),
                            size = Size(r * 1.00f, r * 0.76f)
                        )
                        listOf(-0.48f, -0.17f, 0.17f, 0.48f).forEachIndexed { idx, dx ->
                            val dy = if (idx == 1 || idx == 2) -0.45f else -0.24f
                            drawCircle(brush = toeGrad, radius = r * 0.18f, center = Offset(cx + r * dx, cy + r * dy))
                        }
                    }
                }
            }
        }
    )
}
