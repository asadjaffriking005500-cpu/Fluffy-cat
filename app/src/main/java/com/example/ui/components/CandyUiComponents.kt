package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CandyCream
import com.example.ui.theme.CandyGold
import com.example.ui.theme.CandyGoldDeep
import com.example.ui.theme.CandyPinkBright
import com.example.ui.theme.CandyPinkDeep
import com.example.ui.theme.CandyPinkPrimary
import com.example.ui.theme.CandyPlum
import com.example.ui.theme.CandyPlumDark

@Composable
fun GlossyPinkCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    colors: List<Color> = listOf(CandyPinkBright, CandyPinkPrimary, CandyPinkDeep)
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(8.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.verticalGradient(colors))
            .border(2.5.dp, Color.White.copy(alpha = 0.92f), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // Glossy top candy highlight
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 3.dp)
                .fillMaxWidth(0.68f)
                .height(size * 0.30f)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.0f))
                    )
                )
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(size * 0.54f)
        )
    }
}

@Composable
fun CandyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(CandyPinkBright, CandyPinkPrimary, CandyPinkDeep),
    enabled: Boolean = true
) {
    Box(
        modifier = modifier
            .height(54.dp)
            .shadow(if (enabled) 9.dp else 2.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(
                if (enabled) Brush.verticalGradient(colors)
                else Brush.verticalGradient(listOf(Color.Gray.copy(alpha = 0.5f), Color.Gray.copy(alpha = 0.7f)))
            )
            .border(2.5.dp, Color.White.copy(alpha = 0.92f), RoundedCornerShape(28.dp))
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        // Glossy top candy pill sheen
        if (enabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 3.dp, start = 8.dp, end = 8.dp)
                    .fillMaxWidth()
                    .height(16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.0f))
                        )
                    )
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge.copy(
                color = Color.White,
                fontWeight = FontWeight.Bold
            ),
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
fun CatEaredBannerHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Feathered pink cat ears behind the glossy banner pill
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            val earW = 28.dp.toPx()
            val earH = 22.dp.toPx()
            listOf(size.width * 0.17f, size.width * 0.83f).forEachIndexed { idx, cx ->
                val dir = if (idx == 0) -1f else 1f
                val earPath = Path().apply {
                    moveTo(cx - earW * 0.46f, 17.dp.toPx())
                    quadraticTo(
                        cx + dir * earW * 0.05f,
                        17.dp.toPx() - earH * 1.05f,
                        cx + dir * earW * 0.18f,
                        17.dp.toPx() - earH
                    )
                    quadraticTo(
                        cx + earW * 0.48f,
                        17.dp.toPx() - earH * 0.35f,
                        cx + earW * 0.46f,
                        17.dp.toPx()
                    )
                    close()
                }
                drawPath(earPath, Brush.verticalGradient(listOf(CandyPinkBright, CandyPinkPrimary)))
                drawPath(
                    earPath,
                    Color.White.copy(alpha = 0.8f),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                val inner = Path().apply {
                    moveTo(cx - earW * 0.22f, 16.dp.toPx())
                    lineTo(cx + dir * earW * 0.10f, 16.dp.toPx() - earH * 0.56f)
                    lineTo(cx + earW * 0.22f, 16.dp.toPx())
                    close()
                }
                drawPath(inner, Color(0xFFFFC1DF))
            }
        }

        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .shadow(8.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(listOf(CandyPinkBright, CandyPinkPrimary, CandyPinkDeep))
                )
                .border(2.5.dp, Color(0xFFFFD8EC), RoundedCornerShape(24.dp))
                .padding(horizontal = 22.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.7f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.28f))
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun StarProgressBar(
    score: Int,
    oneStar: Int,
    twoStar: Int,
    threeStar: Int,
    modifier: Modifier = Modifier
) {
    val fraction by animateFloatAsState(
        targetValue = (score.toFloat() / threeStar.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(350),
        label = "star_progress"
    )
    val s1Pos = (oneStar.toFloat() / threeStar.toFloat()).coerceIn(0.15f, 0.45f)
    val s2Pos = (twoStar.toFloat() / threeStar.toFloat()).coerceIn(0.5f, 0.8f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(30.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        // Track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(15.dp)
                .shadow(3.dp, RoundedCornerShape(9.dp))
                .clip(RoundedCornerShape(9.dp))
                .background(CandyPlumDark)
                .border(1.8.dp, Color(0xFFFFC1E3), RoundedCornerShape(9.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(15.dp)
                    .background(
                        Brush.horizontalGradient(listOf(CandyGold, Color(0xFFFF9800), CandyPinkPrimary))
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(Color.White.copy(alpha = 0.35f))
                )
            }
        }

        // 3 Star milestones
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.weight(s1Pos))
            StarMilestoneIcon(earned = score >= oneStar)
            Spacer(modifier = Modifier.weight((s2Pos - s1Pos).coerceAtLeast(0.1f)))
            StarMilestoneIcon(earned = score >= twoStar)
            Spacer(modifier = Modifier.weight((1f - s2Pos).coerceAtLeast(0.1f)))
            StarMilestoneIcon(earned = score >= threeStar)
        }
    }
}

@Composable
private fun StarMilestoneIcon(earned: Boolean) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .shadow(if (earned) 6.dp else 2.dp, CircleShape)
            .clip(CircleShape)
            .background(
                if (earned) Brush.verticalGradient(listOf(Color(0xFFFFF199), CandyGold, CandyGoldDeep))
                else Brush.verticalGradient(listOf(CandyPlum, CandyPlumDark))
            )
            .border(1.8.dp, if (earned) Color.White else CandyGoldDeep, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (earned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
            contentDescription = if (earned) "Star earned" else "Star locked",
            tint = if (earned) Color.White else CandyGold,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
fun CandyCardPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .shadow(8.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(listOf(Color.White, CandyCream, Color(0xFFFFD8EA)))
            )
            .border(2.5.dp, Color(0xFFFF9AD0), RoundedCornerShape(22.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        content()
    }
}
