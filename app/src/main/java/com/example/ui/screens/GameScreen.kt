package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerProfile
import com.example.game.BoosterType
import com.example.game.CatColor
import com.example.game.CatTile
import com.example.game.GridPos
import com.example.game.SpecialType
import com.example.ui.GameBoardState
import com.example.ui.GameStatus
import com.example.ui.components.BoardEffectOverlay
import com.example.ui.components.BoosterIconCanvas
import com.example.ui.components.CandyCardPanel
import com.example.ui.components.CatCandyView
import com.example.ui.components.CatEaredBannerHeader
import com.example.ui.components.FluffyKittenMascot
import com.example.ui.components.GlossyPinkCircleButton
import com.example.ui.components.SparkleSkyOverlay
import com.example.ui.components.StarProgressBar
import com.example.ui.theme.CandyCellDark
import com.example.ui.theme.CandyCellLight
import com.example.ui.theme.CandyCream
import com.example.ui.theme.CandyGold
import com.example.ui.theme.CandyGoldDeep
import com.example.ui.theme.CandyMint
import com.example.ui.theme.CandyMintDeep
import com.example.ui.theme.CandyPinkBright
import com.example.ui.theme.CandyPinkDeep
import com.example.ui.theme.CandyPinkPrimary
import com.example.ui.theme.CandyPlum
import com.example.ui.theme.CandyPlumBorder
import com.example.ui.theme.CandyPlumDark
import com.example.ui.theme.CandyTextDark
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class TilePlacement(
    val tile: CatTile,
    val row: Int,
    val col: Int
)

@Composable
fun GameScreen(
    state: GameBoardState,
    profile: PlayerProfile,
    isGuestMode: Boolean = false,
    boosterPrompt: BoosterType? = null,
    onTileTap: (GridPos) -> Unit,
    onTileSwipe: (GridPos, GridPos) -> Unit,
    onBoosterSelected: (BoosterType) -> Unit,
    onCancelBooster: () -> Unit = {},
    onDismissBoosterPrompt: () -> Unit = {},
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onExitToMap: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onBuyBooster: (BoosterType) -> Unit,
    onSignOut: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var showSettings by remember { mutableStateOf(false) }

    BackHandler {
        if (state.status == GameStatus.PLAYING) onPause() else onExitToMap()
    }

    val performTap: (GridPos) -> Unit = { pos ->
        if (profile.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onTileTap(pos)
    }

    val performSwipe: (GridPos, GridPos) -> Unit = { from, to ->
        if (profile.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onTileSwipe(from, to)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_kingdom_bg),
            contentDescription = "Fluffy Cats Candy kingdom scenery",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        SparkleSkyOverlay()

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val isWideLayout = maxWidth >= 600.dp && maxWidth > maxHeight

            if (isWideLayout) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .width(198.dp)
                            .fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            LevelMovesTargetHud(state = state)
                        }

                        FluffyKittenMascot(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(130.dp)
                                .offset(y = 6.dp)
                        )

                        GlossyPinkCircleButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            onClick = { showSettings = true },
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(4.dp)
                                .testTag("game_settings_button"),
                            size = 48.dp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Match3CandyBoard(
                            state = state,
                            onTileTap = performTap,
                            onTileSwipe = performSwipe,
                            modifier = Modifier.fillMaxHeight(0.95f)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .width(92.dp)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        GlossyPinkCircleButton(
                            icon = Icons.Rounded.Pause,
                            contentDescription = "Pause game",
                            onClick = onPause,
                            modifier = Modifier.testTag("pause_game_button"),
                            size = 48.dp
                        )

                        BoosterCapsuleBar(
                            profile = profile,
                            activeBooster = state.activeBooster,
                            vertical = true,
                            onBoosterClick = onBoosterSelected
                        )

                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            GlossyPinkCircleButton(
                                icon = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                onClick = { showSettings = true },
                                modifier = Modifier.testTag("game_settings_button"),
                                size = 46.dp
                            )

                            CatEaredBannerHeader(
                                title = "Level ${state.config.levelNumber}",
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )

                            GlossyPinkCircleButton(
                                icon = Icons.Rounded.Pause,
                                contentDescription = "Pause game",
                                onClick = onPause,
                                modifier = Modifier.testTag("pause_game_button"),
                                size = 46.dp
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CandyCardPanel(modifier = Modifier.weight(0.95f)) {
                                Text(
                                    text = stringResource(id = R.string.moves_label),
                                    style = MaterialTheme.typography.labelLarge.copy(color = CandyTextDark)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Pets,
                                        contentDescription = null,
                                        tint = CandyPinkBright,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${state.movesLeft}",
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            color = CandyTextDark,
                                            fontSize = 28.sp
                                        ),
                                        modifier = Modifier.testTag("moves_remaining_text")
                                    )
                                }
                            }

                            CandyCardPanel(modifier = Modifier.weight(1.65f)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.horizontalGradient(listOf(CandyPinkBright, CandyPinkPrimary)))
                                        .padding(horizontal = 14.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.target_label),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = Color.White,
                                            fontSize = 12.sp
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    state.config.targets.forEach { target ->
                                        TargetCatCounter(
                                            color = target.color,
                                            collected = state.collectedByColor[target.color] ?: 0,
                                            required = target.requiredCount
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .widthIn(max = 500.dp)
                                .fillMaxWidth(0.94f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .shadow(4.dp, RoundedCornerShape(14.dp))
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CandyPlumDark.copy(alpha = 0.88f))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${state.score}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = CandyGold,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    modifier = Modifier.testTag("score_value_text")
                                )
                            }

                            StarProgressBar(
                                score = state.score,
                                oneStar = state.config.oneStarScore,
                                twoStar = state.config.twoStarScore,
                                threeStar = state.config.threeStarScore,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Match3CandyBoard(
                            state = state,
                            onTileTap = performTap,
                            onTileSwipe = performSwipe,
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .fillMaxWidth(0.97f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FluffyKittenMascot(modifier = Modifier.size(68.dp))
                        BoosterCapsuleBar(
                            profile = profile,
                            activeBooster = state.activeBooster,
                            vertical = false,
                            onBoosterClick = onBoosterSelected,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = state.comboMessage != null && state.status == GameStatus.PLAYING,
                enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Box(
                    modifier = Modifier
                        .shadow(14.dp, RoundedCornerShape(28.dp))
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.horizontalGradient(listOf(CandyPinkPrimary, CandyGold)))
                        .border(2.5.dp, Color.White, RoundedCornerShape(28.dp))
                        .padding(horizontal = 24.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = state.comboMessage ?: "",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
            }

            val armedBooster = state.activeBooster
            if (armedBooster != null && armedBooster != BoosterType.EXTRA_MOVES) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .shadow(8.dp, RoundedCornerShape(22.dp))
                        .clip(RoundedCornerShape(22.dp))
                        .background(CandyPlumDark.copy(alpha = 0.94f))
                        .border(2.dp, CandyGold, RoundedCornerShape(22.dp))
                        .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Tap a cat: ${armedBooster.title}",
                        style = MaterialTheme.typography.labelLarge.copy(color = Color.White)
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(CandyPinkPrimary)
                            .clickable { onCancelBooster() }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("cancel_booster_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cancel booster",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White)
                        )
                    }
                }
            }
        }
    }

    when (state.status) {
        GameStatus.PAUSED -> PauseGameDialog(
            levelNumber = state.config.levelNumber,
            onResume = onResume,
            onRestart = onRestart,
            onExitToMap = onExitToMap
        )
        GameStatus.WON -> VictoryGameDialog(
            state = state,
            onNextLevel = { onNextLevel(state.config.levelNumber + 1) },
            onReplay = onRestart,
            onExitToMap = onExitToMap
        )
        GameStatus.OUT_OF_MOVES -> OutOfMovesDialog(
            levelNumber = state.config.levelNumber,
            extraMovesCount = profile.extraMovesCount,
            coins = profile.coins,
            onUseExtraMoves = { onBoosterSelected(BoosterType.EXTRA_MOVES) },
            onRetry = onRestart,
            onExitToMap = onExitToMap
        )
        GameStatus.PLAYING -> Unit
    }

    if (boosterPrompt != null) {
        QuickBuyBoosterDialog(
            booster = boosterPrompt,
            coins = profile.coins,
            onBuy = onBuyBooster,
            onDismiss = onDismissBoosterPrompt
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
private fun LevelMovesTargetHud(state: GameBoardState) {
    CatEaredBannerHeader(
        title = "Level ${state.config.levelNumber}",
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(6.dp))
    CandyCardPanel(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(id = R.string.moves_label),
            style = MaterialTheme.typography.titleMedium.copy(color = CandyTextDark)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Pets,
                contentDescription = null,
                tint = CandyPinkBright,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "${state.movesLeft}",
                style = MaterialTheme.typography.displayLarge.copy(
                    color = CandyTextDark,
                    fontSize = 32.sp
                ),
                modifier = Modifier.testTag("moves_remaining_text")
            )
        }
    }
    Spacer(modifier = Modifier.height(6.dp))
    CandyCardPanel(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.horizontalGradient(listOf(CandyPinkBright, CandyPinkPrimary, CandyPinkDeep)))
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(id = R.string.target_label),
                style = MaterialTheme.typography.labelLarge.copy(color = Color.White)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            state.config.targets.forEach { target ->
                TargetCatCounter(
                    color = target.color,
                    collected = state.collectedByColor[target.color] ?: 0,
                    required = target.requiredCount
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = "Score: ${state.score}",
        style = MaterialTheme.typography.labelLarge.copy(
            color = CandyGold,
            fontWeight = FontWeight.ExtraBold
        )
    )
    Spacer(modifier = Modifier.height(2.dp))
    StarProgressBar(
        score = state.score,
        oneStar = state.config.oneStarScore,
        twoStar = state.config.twoStarScore,
        threeStar = state.config.threeStarScore
    )
}

@Composable
private fun TargetCatCounter(
    color: CatColor,
    collected: Int,
    required: Int
) {
    val remaining = (required - collected).coerceAtLeast(0)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(34.dp)) {
            CatCandyView(color = color, special = SpecialType.NONE)
        }
        Spacer(modifier = Modifier.width(3.dp))
        if (remaining == 0) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Target complete",
                tint = CandyMintDeep,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Text(
                text = "$remaining",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = CandyTextDark,
                    fontWeight = FontWeight.ExtraBold
                )
            )
        }
    }
}

@Composable
private fun Match3CandyBoard(
    state: GameBoardState,
    onTileTap: (GridPos) -> Unit,
    onTileSwipe: (GridPos, GridPos) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = state.config.rows
    val cols = state.config.cols
    val aspect = cols.toFloat() / rows.toFloat()
    val density = LocalDensity.current

    // Gentle shake offset for invalid swaps
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(state.invalidSwapPair) {
        if (state.invalidSwapPair != null) {
            val pattern = listOf(-10f, 10f, -7f, 7f, -4f, 0f)
            pattern.forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 32))
            }
        } else {
            shakeOffset.snapTo(0f)
        }
    }

    var draggedTilePos by remember { mutableStateOf<GridPos?>(null) }
    var dragNudge by remember { mutableStateOf(Offset.Zero) }

    val latestState by rememberUpdatedState(state)
    val latestOnTap by rememberUpdatedState(onTileTap)
    val latestOnSwipe by rememberUpdatedState(onTileSwipe)

    // Flatten active tiles for 60fps ID-keyed GPU translation animations
    val placements = remember(state.board, rows, cols) {
        buildList(rows * cols) {
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val tile = state.board[r][c]
                    if (tile != null && state.config.activeMask[r][c]) {
                        add(TilePlacement(tile, r, c))
                    }
                }
            }
        }
    }

    val isInitialFreshBoard = state.score == 0 && state.movesLeft == state.config.moves

    Box(
        modifier = modifier
            .aspectRatio(aspect, matchHeightConstraintsFirst = true)
            .shadow(16.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(CandyPlum.copy(alpha = 0.82f), CandyPlumDark.copy(alpha = 0.84f))
                )
            )
            .border(3.5.dp, CandyPlumBorder, RoundedCornerShape(24.dp))
            .padding(6.dp)
            .testTag("match3_board")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val spacingPx = remember(density) { with(density) { 3.dp.toPx() } }
            val boardWidthPx = constraints.maxWidth.toFloat()
            val boardHeightPx = constraints.maxHeight.toFloat()
            val cellW = (boardWidthPx - spacingPx * (cols - 1)).coerceAtLeast(1f) / cols.toFloat()
            val cellH = (boardHeightPx - spacingPx * (rows - 1)).coerceAtLeast(1f) / rows.toFloat()
            val cellWDp = with(density) { cellW.toDp() }
            val cellHDp = with(density) { cellH.toDp() }

            val latestCellW by rememberUpdatedState(cellW)
            val latestCellH by rememberUpdatedState(cellH)

            // Unified board-wide swipe & tap handler (zero per-cell pointer conflicts!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(rows, cols, spacingPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val curState = latestState
                            if (curState.status != GameStatus.PLAYING || curState.isBusy) {
                                return@awaitEachGesture
                            }
                            val cw = latestCellW
                            val ch = latestCellH
                            val startCol = (down.position.x / (cw + spacingPx)).toInt().coerceIn(0, cols - 1)
                            val startRow = (down.position.y / (ch + spacingPx)).toInt().coerceIn(0, rows - 1)
                            val startPos = GridPos(startRow, startCol)
                            if (!curState.config.activeMask[startRow][startCol]) {
                                return@awaitEachGesture
                            }

                            draggedTilePos = startPos
                            dragNudge = Offset.Zero
                            val threshold = minOf(cw, ch) * 0.24f
                            val maxNudge = minOf(cw, ch) * 0.22f
                            var swiped = false

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break

                                if (!change.pressed) {
                                    draggedTilePos = null
                                    dragNudge = Offset.Zero
                                    if (!swiped) {
                                        latestOnTap(startPos)
                                    }
                                    break
                                }

                                val dx = change.position.x - down.position.x
                                val dy = change.position.y - down.position.y

                                // Live rubber-band finger follow on the touched cat
                                dragNudge = if (abs(dx) >= abs(dy)) {
                                    Offset(dx.coerceIn(-maxNudge, maxNudge), 0f)
                                } else {
                                    Offset(0f, dy.coerceIn(-maxNudge, maxNudge))
                                }

                                if (abs(dx) > threshold || abs(dy) > threshold) {
                                    swiped = true
                                    change.consume()
                                    draggedTilePos = null
                                    dragNudge = Offset.Zero
                                    val targetPos = if (abs(dx) >= abs(dy)) {
                                        GridPos(startRow, startCol + if (dx > 0) 1 else -1)
                                    } else {
                                        GridPos(startRow + if (dy > 0) 1 else -1, startCol)
                                    }
                                    latestOnSwipe(startPos, targetPos)
                                    // Drain remaining move events until finger lifts
                                    while (true) {
                                        val releaseEvent = awaitPointerEvent()
                                        if (releaseEvent.changes.none { it.pressed }) break
                                    }
                                    break
                                }
                            }
                        }
                    }
            ) {
                // Layer 1: Static checkerboard cell slots (with testTags & accessibility semantics)
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (c in 0 until cols) {
                                val pos = GridPos(r, c)
                                val active = state.config.activeMask[r][c]
                                val isSelected = state.selectedPos == pos
                                if (!active) {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                } else {
                                    val cellBg = if ((r + c) % 2 == 0) CandyCellDark else CandyCellLight
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSelected) CandyPinkPrimary.copy(alpha = 0.58f)
                                                else cellBg
                                            )
                                            .border(
                                                width = if (isSelected) 2.2.dp else 0.75.dp,
                                                color = if (isSelected) CandyGold else CandyPlumBorder.copy(alpha = 0.45f),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .semantics {
                                                onClick {
                                                    onTileTap(pos)
                                                    true
                                                }
                                            }
                                            .testTag("tile_${r}_${c}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Layer 2: Floating 60fps ID-keyed Cat Tiles (smooth glide + gravity drop)
                placements.forEach { placement ->
                    key(placement.tile.id) {
                        val pos = GridPos(placement.row, placement.col)
                        val targetX = placement.col * (cellW + spacingPx)
                        val targetY = placement.row * (cellH + spacingPx)
                        val spawnStartY = if (isInitialFreshBoard) targetY else (targetY - cellH * 1.35f)

                        val animX = remember { Animatable(targetX) }
                        val animY = remember { Animatable(spawnStartY) }

                        LaunchedEffect(targetX, targetY) {
                            val spec = spring<Float>(dampingRatio = 0.78f, stiffness = 560f)
                            launch { animX.animateTo(targetX, animationSpec = spec) }
                            launch { animY.animateTo(targetY, animationSpec = spec) }
                        }

                        val isSelected = state.selectedPos == pos
                        val isDragged = draggedTilePos == pos
                        val isHinted = state.hintPair?.let { it.first == pos || it.second == pos } == true
                        val isInvalidShaking = state.invalidSwapPair?.let { it.first == pos || it.second == pos } == true

                        val tileScale by animateFloatAsState(
                            targetValue = when {
                                isDragged -> 1.12f
                                isSelected -> 1.14f
                                else -> 1f
                            },
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 520f),
                            label = "tile_scale"
                        )

                        Box(
                            modifier = Modifier
                                .size(cellWDp, cellHDp)
                                .graphicsLayer {
                                    val nudgeX = if (isDragged) dragNudge.x else 0f
                                    val nudgeY = if (isDragged) dragNudge.y else 0f
                                    val shake = if (isInvalidShaking) shakeOffset.value else 0f
                                    translationX = animX.value + nudgeX + shake
                                    translationY = animY.value + nudgeY
                                    scaleX = tileScale
                                    scaleY = tileScale
                                }
                                .padding(2.dp)
                        ) {
                            CatCandyView(
                                color = placement.tile.color,
                                special = placement.tile.special,
                                isHinted = isHinted,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                // Layer 3: Real-time Particles, Beams, Shockwaves & Score Popups
                BoardEffectOverlay(
                    effect = state.lastEffect,
                    rows = rows,
                    cols = cols,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun BoosterCapsuleBar(
    profile: PlayerProfile,
    activeBooster: BoosterType?,
    vertical: Boolean,
    onBoosterClick: (BoosterType) -> Unit,
    modifier: Modifier = Modifier
) {
    val content: @Composable () -> Unit = {
        BoosterType.entries.forEach { booster ->
            val count = when (booster) {
                BoosterType.HAMMER -> profile.hammerCount
                BoosterType.BOMB -> profile.bombCount
                BoosterType.LOLLIPOP -> profile.lollipopCount
                BoosterType.EXTRA_MOVES -> profile.extraMovesCount
            }
            val selected = activeBooster == booster

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true)
                    ) { onBoosterClick(booster) }
                    .padding(horizontal = 3.dp, vertical = 2.dp)
                    .testTag("booster_${booster.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(50.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .shadow(if (selected) 9.dp else 4.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                if (selected) Brush.verticalGradient(listOf(CandyGold, Color(0xFFFF9800)))
                                else Brush.verticalGradient(listOf(Color.White, Color(0xFFFFE5F1)))
                            )
                            .border(2.dp, if (selected) CandyPinkPrimary else Color.White, CircleShape)
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BoosterIconCanvas(boosterType = booster, modifier = Modifier.fillMaxSize())
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(20.dp)
                            .shadow(2.dp, CircleShape)
                            .clip(CircleShape)
                            .background(if (count > 0) CandyMint else CandyGoldDeep)
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (count > 0) {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Buy ${booster.title}",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                Text(
                    text = booster.shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = CandyTextDark,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
        }
    }

    val containerModifier = modifier
        .shadow(10.dp, RoundedCornerShape(30.dp))
        .clip(RoundedCornerShape(30.dp))
        .background(
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.94f), CandyCream.copy(alpha = 0.94f), Color(0xFFFFD1E8).copy(alpha = 0.94f))
            )
        )
        .border(2.5.dp, Color.White, RoundedCornerShape(30.dp))
        .padding(horizontal = 8.dp, vertical = 6.dp)

    if (vertical) {
        Column(
            modifier = containerModifier,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) { content() }
    } else {
        Row(
            modifier = containerModifier,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) { content() }
    }
}
