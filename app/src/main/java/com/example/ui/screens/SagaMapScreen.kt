package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.LevelProgress
import com.example.data.PlayerProfile
import com.example.data.UiState
import com.example.game.BoosterType
import com.example.game.LevelCatalog
import com.example.game.LevelConfig
import com.example.game.SpecialType
import com.example.ui.components.CandyButton
import com.example.ui.components.CatCandyView
import com.example.ui.components.CatEaredBannerHeader
import com.example.ui.components.FluffyKittenMascot
import com.example.ui.components.GlossyPinkCircleButton
import com.example.ui.components.SparkleSkyOverlay
import com.example.ui.theme.CandyCream
import com.example.ui.theme.CandyGold
import com.example.ui.theme.CandyMint
import com.example.ui.theme.CandyMintDeep
import com.example.ui.theme.CandyPinkBright
import com.example.ui.theme.CandyPinkDeep
import com.example.ui.theme.CandyPinkPrimary
import com.example.ui.theme.CandyPlum
import com.example.ui.theme.CandyPlumDark
import com.example.ui.theme.CandyTextDark
import com.example.ui.theme.CandyTextMuted
import kotlinx.coroutines.launch
import kotlin.math.sin

@Composable
fun SagaMapScreen(
    profileState: UiState<PlayerProfile>,
    levelsState: UiState<Map<Int, LevelProgress>>,
    isGuestMode: Boolean = false,
    onPlayLevel: (Int) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onBuyBooster: (BoosterType) -> Unit,
    onSignOut: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data ?: PlayerProfile()
    val levelsMap = (levelsState as? UiState.Success)?.data ?: emptyMap()
    val highestUnlocked = profile.highestUnlockedLevel.toInt().coerceIn(1, LevelCatalog.TOTAL_LEVELS)

    var selectedWorldIndex by remember(highestUnlocked) {
        mutableIntStateOf((highestUnlocked - 1) / 100)
    }
    var previewLevel by remember { mutableStateOf<LevelConfig?>(null) }
    var showSettings by remember { mutableStateOf(false) }

    val activeWorld = LevelCatalog.worlds[selectedWorldIndex.coerceIn(0, LevelCatalog.worlds.lastIndex)]
    val worldLevels = remember(activeWorld) {
        (activeWorld.startLevel..activeWorld.endLevel).toList()
    }
    val worldStarsEarned = remember(activeWorld, levelsMap) {
        (activeWorld.startLevel..activeWorld.endLevel).sumOf { lvl ->
            levelsMap[lvl]?.stars?.toInt() ?: 0
        }
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_kingdom_bg),
            contentDescription = "Candy Kingdom map background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x331E0938), Color(0x522A1146))
                    )
                )
        )
        SparkleSkyOverlay()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top Candy Stats Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatBadgePill(
                        icon = Icons.Rounded.Favorite,
                        iconTint = Color(0xFFFF3B6B),
                        text = "${profile.lives}"
                    )
                    StatBadgePill(
                        icon = Icons.Rounded.Star,
                        iconTint = CandyGold,
                        text = "${profile.totalStars}/${LevelCatalog.TOTAL_LEVELS * 3}"
                    )
                    StatBadgePill(
                        icon = Icons.Rounded.MonetizationOn,
                        iconTint = CandyGold,
                        text = "${profile.coins}"
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isGuestMode) {
                        Row(
                            modifier = Modifier
                                .shadow(4.dp, RoundedCornerShape(18.dp))
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.horizontalGradient(listOf(CandyPinkBright, CandyPinkPrimary)))
                                .border(1.5.dp, Color.White, RoundedCornerShape(18.dp))
                                .clickable { onSignOut() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("guest_sign_in_chip"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Sign in with Google",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Sign In",
                                style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontSize = 12.sp)
                            )
                        }
                    }

                    GlossyPinkCircleButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings and shop",
                        onClick = { showSettings = true },
                        modifier = Modifier.testTag("map_settings_button"),
                        size = 46.dp
                    )
                }
            }

            // World Selector Strip (Worlds 1..10 covering all 999 levels)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(LevelCatalog.worlds.size) { index ->
                    val world = LevelCatalog.worlds[index]
                    val isSelected = index == selectedWorldIndex
                    Box(
                        modifier = Modifier
                            .shadow(if (isSelected) 7.dp else 2.dp, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (isSelected) Brush.verticalGradient(listOf(CandyPinkBright, CandyPinkPrimary, CandyPinkDeep))
                                else Brush.verticalGradient(listOf(Color.White, CandyCream, Color(0xFFFFE0EF)))
                            )
                            .border(
                                2.dp,
                                if (isSelected) Color.White else CandyPinkBright,
                                RoundedCornerShape(20.dp)
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true)
                            ) {
                                selectedWorldIndex = index
                                scope.launch { listState.scrollToItem(0) }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("world_tab_${world.id}")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = world.name,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (isSelected) Color.White else CandyTextDark,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = world.subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isSelected) Color.White.copy(alpha = 0.92f) else CandyTextMuted
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Active Kingdom Banner with World Stars + Quick Jump to Current Level
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .shadow(4.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(CandyPlumDark.copy(alpha = 0.85f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = CandyGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${activeWorld.name} • $worldStarsEarned/${worldLevels.size * 3}",
                        style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontSize = 12.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(CandyGold)
                        .clickable {
                            val targetWorldIdx = (highestUnlocked - 1) / 100
                            selectedWorldIndex = targetWorldIdx
                            val targetLocalIdx = (highestUnlocked - 1) % 100
                            scope.launch { listState.animateScrollToItem(targetLocalIdx) }
                        }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("jump_current_level_chip"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = CandyPlumDark,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Lv $highestUnlocked",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = CandyPlumDark,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (profileState is UiState.Loading || levelsState is UiState.Loading) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CandyPinkPrimary)
                }
            } else if (profileState is UiState.Error) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = profileState.message,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            } else {
                // Winding 999-Level Saga Path
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = 10.dp, bottom = 100.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    items(worldLevels.size, key = { worldLevels[it] }) { idx ->
                        val levelNum = worldLevels[idx]
                        val progress = levelsMap[levelNum]
                        val isUnlocked = levelNum <= highestUnlocked
                        val isCurrent = levelNum == highestUnlocked
                        val offsetFraction = sin(idx * 0.72).toFloat()

                        SagaLevelNodeRow(
                            levelNumber = levelNum,
                            stars = progress?.stars?.toInt() ?: 0,
                            isUnlocked = isUnlocked,
                            isCurrent = isCurrent,
                            horizontalBias = offsetFraction,
                            accentColor = activeWorld.accentColor,
                            hasNext = idx < worldLevels.lastIndex,
                            nextBias = sin((idx + 1) * 0.72).toFloat(),
                            onClick = {
                                if (isUnlocked) {
                                    previewLevel = LevelCatalog.getLevelConfig(levelNum)
                                }
                            }
                        )
                    }
                }
            }
        }

        // Bottom Mascot + Quick Play CTA
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FluffyKittenMascot(modifier = Modifier.size(82.dp))

            CandyButton(
                text = "Play Level $highestUnlocked",
                onClick = { previewLevel = LevelCatalog.getLevelConfig(highestUnlocked) },
                colors = listOf(CandyPinkBright, CandyPinkPrimary, CandyPinkDeep),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
                    .testTag("play_current_level_button")
            )
        }
    }

    previewLevel?.let { levelConfig ->
        LevelPreviewDialog(
            config = levelConfig,
            bestScore = levelsMap[levelConfig.levelNumber]?.bestScore?.toInt() ?: 0,
            earnedStars = levelsMap[levelConfig.levelNumber]?.stars?.toInt() ?: 0,
            onDismiss = { previewLevel = null },
            onStart = {
                previewLevel = null
                onPlayLevel(levelConfig.levelNumber)
            }
        )
    }

    if (showSettings) {
        SagaSettingsShopDialog(
            profile = profile,
            isGuestMode = isGuestMode,
            onDismiss = { showSettings = false },
            onToggleSound = onToggleSound,
            onToggleHaptics = onToggleHaptics,
            onBuyBooster = onBuyBooster,
            onSignOut = {
                showSettings = false
                onSignOut()
            }
        )
    }
}

@Composable
private fun StatBadgePill(
    icon: ImageVector,
    iconTint: Color,
    text: String
) {
    Row(
        modifier = Modifier
            .shadow(4.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(CandyPlumDark.copy(alpha = 0.88f))
            .border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(17.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontSize = 12.sp)
        )
    }
}

private val SagaDashPathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)

@Composable
private fun SagaLevelNodeRow(
    levelNumber: Int,
    stars: Int,
    isUnlocked: Boolean,
    isCurrent: Boolean,
    horizontalBias: Float,
    accentColor: Color,
    hasNext: Boolean,
    nextBias: Float,
    onClick: () -> Unit
) {
    val pulseScale = if (isCurrent) {
        val infiniteTransition = rememberInfiniteTransition(label = "node_pulse")
        val p by infiniteTransition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "node_scale"
        )
        p
    } else 1f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(94.dp),
        contentAlignment = Alignment.Center
    ) {
        if (hasNext) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val startX = size.width / 2f + horizontalBias * (size.width * 0.25f)
                val endX = size.width / 2f + nextBias * (size.width * 0.25f)
                drawLine(
                    color = Color.White.copy(alpha = 0.78f),
                    start = Offset(startX, size.height * 0.5f),
                    end = Offset(endX, size.height * 1.4f),
                    strokeWidth = 8.dp.toPx(),
                    pathEffect = SagaDashPathEffect
                )
            }
        }

        val shiftDp = (horizontalBias * 96).dp
        Column(
            modifier = Modifier
                .offset(x = shiftDp)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
                .clickable(
                    enabled = isUnlocked,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 40.dp),
                    onClick = onClick
                )
                .testTag("level_node_$levelNumber"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isUnlocked && stars > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (s in 1..3) {
                        Icon(
                            imageVector = if (s <= stars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = if (s <= stars) CandyGold else Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(if (isCurrent) 68.dp else 56.dp)
                    .shadow(if (isCurrent) 12.dp else 5.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        when {
                            isCurrent -> Brush.verticalGradient(listOf(Color(0xFFFFEE88), CandyGold, Color(0xFFFF8800)))
                            isUnlocked -> Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.88f), accentColor))
                            else -> Brush.verticalGradient(listOf(Color(0xFF8C7A9B), Color(0xFF5D4D6E)))
                        }
                    )
                    .border(
                        width = if (isCurrent) 3.5.dp else 2.5.dp,
                        color = Color.White,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!isUnlocked) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked level $levelNumber",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$levelNumber",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White)
                        )
                    }
                } else {
                    Text(
                        text = "$levelNumber",
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = Color.White,
                            fontSize = if (isCurrent) 22.sp else 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelPreviewDialog(
    config: LevelConfig,
    bestScore: Int,
    earnedStars: Int,
    onDismiss: () -> Unit,
    onStart: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .shadow(18.dp, RoundedCornerShape(30.dp))
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(Color.White, CandyCream, Color(0xFFFFD8EC))))
                .border(3.dp, Color.White, RoundedCornerShape(30.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CatEaredBannerHeader(title = "Level ${config.levelNumber}")

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = config.world.name,
                style = MaterialTheme.typography.titleMedium.copy(color = CandyTextMuted)
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (s in 1..3) {
                    Icon(
                        imageVector = if (s <= earnedStars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = null,
                        tint = if (s <= earnedStars) CandyGold else CandyTextMuted.copy(alpha = 0.4f),
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Target Cats (${config.moves} Moves)",
                style = MaterialTheme.typography.titleMedium.copy(color = CandyTextDark)
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                config.targets.forEach { target ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.size(50.dp)) {
                            CatCandyView(color = target.color, special = SpecialType.NONE)
                        }
                        Text(
                            text = "${target.requiredCount}",
                            style = MaterialTheme.typography.titleLarge.copy(color = CandyTextDark)
                        )
                    }
                }
            }

            if (bestScore > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Best Score: $bestScore",
                    style = MaterialTheme.typography.bodyMedium.copy(color = CandyPinkDeep, fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CandyButton(
                    text = "Close",
                    onClick = onDismiss,
                    colors = listOf(Color(0xFF9C7CB5), CandyPlum),
                    modifier = Modifier.weight(1f)
                )
                CandyButton(
                    text = "Play!",
                    onClick = onStart,
                    colors = listOf(CandyMint, CandyMintDeep),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("start_level_dialog_button")
                )
            }
        }
    }
}
