package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import com.example.game.BoosterType
import com.example.game.SpecialType
import com.example.ui.BoardEffectEvent
import com.example.ui.theme.CandyGold
import com.example.ui.theme.CandyPinkBright
import com.example.ui.theme.CandyPinkPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BoardEffectOverlay(
    effect: BoardEffectEvent?,
    rows: Int,
    cols: Int,
    modifier: Modifier = Modifier
) {
    if (effect == null) return
    val progress = remember(effect.id) { Animatable(0f) }

    LaunchedEffect(effect.id) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 540, easing = FastOutSlowInEasing)
        )
    }

    val t = progress.value
    if (t >= 0.99f) return

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cellW = size.width / cols.toFloat()
            val cellH = size.height / rows.toFloat()
            val alpha = (1f - t).coerceIn(0f, 1f)

            // 1. Feathered candy particle bursts on every cleared cell
            effect.clearedCells.forEach { (pos, catColor) ->
                val cx = (pos.col + 0.5f) * cellW
                val cy = (pos.row + 0.5f) * cellH
                val (lightCol, mainCol, _) = catColor.palette()

                // Expanding soft pop halo
                drawCircle(
                    color = lightCol.copy(alpha = alpha * 0.45f),
                    radius = (cellW * 0.35f) + (cellW * 0.55f * t),
                    center = Offset(cx, cy),
                    style = Stroke(width = (1f - t) * 4f + 1f)
                )

                // 6 outward feather/candy sparks per cell
                val sparkCount = 6
                for (i in 0 until sparkCount) {
                    val angle = ((i * 60.0) + (pos.row * 17 + pos.col * 31)) * (PI / 180.0)
                    val dist = cellW * (0.18f + 0.72f * t)
                    val px = cx + (dist * cos(angle)).toFloat()
                    val py = cy + (dist * sin(angle)).toFloat() + (t * t * cellH * 0.25f)
                    val sparkColor = if (i % 2 == 0) lightCol else mainCol
                    drawCircle(
                        color = sparkColor.copy(alpha = alpha),
                        radius = (cellW * 0.11f) * (1f - t * 0.55f),
                        center = Offset(px, py)
                    )
                }
            }

            // 2. Special Candy Beams & Shockwaves
            effect.triggeredSpecials.forEach { spec ->
                val sx = (spec.pos.col + 0.5f) * cellW
                val sy = (spec.pos.row + 0.5f) * cellH
                val (lightCol, mainCol, _) = spec.color.palette()

                when (spec.special) {
                    SpecialType.STRIPED_H -> {
                        val beamThickness = cellH * 0.44f * (1f - t * 0.7f)
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, mainCol.copy(alpha = alpha), Color.White.copy(alpha = alpha), mainCol.copy(alpha = alpha), Color.Transparent)
                            ),
                            start = Offset(0f, sy),
                            end = Offset(size.width, sy),
                            strokeWidth = beamThickness,
                            cap = StrokeCap.Round
                        )
                    }
                    SpecialType.STRIPED_V -> {
                        val beamThickness = cellW * 0.44f * (1f - t * 0.7f)
                        drawLine(
                            brush = Brush.verticalGradient(
                                listOf(Color.Transparent, mainCol.copy(alpha = alpha), Color.White.copy(alpha = alpha), mainCol.copy(alpha = alpha), Color.Transparent)
                            ),
                            start = Offset(sx, 0f),
                            end = Offset(sx, size.height),
                            strokeWidth = beamThickness,
                            cap = StrokeCap.Round
                        )
                    }
                    SpecialType.WRAPPED -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color.White.copy(alpha = alpha * 0.8f), CandyGold.copy(alpha = alpha * 0.6f), Color.Transparent),
                                center = Offset(sx, sy),
                                radius = cellW * (0.8f + 1.8f * t)
                            ),
                            radius = cellW * (0.8f + 1.8f * t),
                            center = Offset(sx, sy)
                        )
                    }
                    SpecialType.RAINBOW -> {
                        effect.clearedCells.keys.forEach { targetPos ->
                            val tx = (targetPos.col + 0.5f) * cellW
                            val ty = (targetPos.row + 0.5f) * cellH
                            drawLine(
                                brush = Brush.linearGradient(
                                    listOf(CandyPinkPrimary.copy(alpha = alpha), CandyGold.copy(alpha = alpha), lightCol.copy(alpha = alpha)),
                                    start = Offset(sx, sy),
                                    end = Offset(tx, ty)
                                ),
                                start = Offset(sx, sy),
                                end = Offset(tx, ty),
                                strokeWidth = 5f * (1f - t * 0.5f),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    SpecialType.NONE -> Unit
                }
            }

            // 3. Booster shockwave (Hammer / Bomb / Lollipop)
            if (effect.boosterUsed == BoosterType.BOMB || effect.boosterUsed == BoosterType.HAMMER) {
                val bx = (effect.anchorPos.col + 0.5f) * cellW
                val by = (effect.anchorPos.row + 0.5f) * cellH
                val maxR = if (effect.boosterUsed == BoosterType.BOMB) cellW * 2.2f else cellW * 1.1f
                drawCircle(
                    color = CandyGold.copy(alpha = alpha * 0.9f),
                    radius = maxR * t,
                    center = Offset(bx, by),
                    style = Stroke(width = 8f * (1f - t) + 2f)
                )
            }
        }

        // 4. Floating score popup
        if (effect.scoreGained > 0) {
            val riseY = (-56f * t).roundToInt()
            Text(
                text = "+${effect.scoreGained}",
                style = MaterialTheme.typography.titleLarge.copy(
                    color = CandyGold,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp
                ),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset { IntOffset(0, riseY) }
                    .alpha((1f - t * 0.85f).coerceIn(0f, 1f))
            )
        }
    }
}

@Composable
fun SparkleSkyOverlay(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "sky_sparkles")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkle_phase"
    )

    val points = remember {
        listOf(
            Triple(0.12f, 0.14f, 0.0f),
            Triple(0.86f, 0.18f, 1.4f),
            Triple(0.24f, 0.38f, 2.7f),
            Triple(0.76f, 0.44f, 0.9f),
            Triple(0.18f, 0.72f, 3.6f),
            Triple(0.88f, 0.76f, 4.8f)
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        points.forEach { (fx, fy, offset) ->
            val twinkle = ((sin(phase + offset) + 1f) / 2f).coerceIn(0.15f, 1f)
            val cx = size.width * fx
            val cy = size.height * fy
            val arm = 8f + twinkle * 8f
            val col = CandyPinkBright.copy(alpha = twinkle * 0.45f)
            drawLine(Color.White.copy(alpha = twinkle * 0.65f), Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = 2.5f, cap = StrokeCap.Round)
            drawLine(Color.White.copy(alpha = twinkle * 0.65f), Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = 2.5f, cap = StrokeCap.Round)
            drawCircle(col, radius = arm * 0.45f, center = Offset(cx, cy))
        }
    }
}
