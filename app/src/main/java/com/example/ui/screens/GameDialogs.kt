package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.game.BoosterType
import com.example.game.LevelCatalog
import com.example.ui.GameBoardState
import com.example.ui.components.CandyButton
import com.example.ui.components.CatEaredBannerHeader
import com.example.ui.components.FluffyKittenMascot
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

@Composable
fun PauseGameDialog(
    levelNumber: Int,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitToMap: () -> Unit
) {
    Dialog(onDismissRequest = onResume) {
        Column(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .shadow(18.dp, RoundedCornerShape(30.dp))
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(Color.White, CandyCream, Color(0xFFFFD8EC))))
                .border(3.dp, Color.White, RoundedCornerShape(30.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CatEaredBannerHeader(title = "Level $levelNumber Paused")
            Spacer(modifier = Modifier.height(14.dp))
            FluffyKittenMascot(modifier = Modifier.size(88.dp))
            Spacer(modifier = Modifier.height(14.dp))

            CandyButton(
                text = "Resume",
                onClick = onResume,
                colors = listOf(CandyMint, CandyMintDeep),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("resume_button")
            )
            Spacer(modifier = Modifier.height(10.dp))
            CandyButton(
                text = "Restart Level",
                onClick = onRestart,
                colors = listOf(CandyPinkBright, CandyPinkPrimary, CandyPinkDeep),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("restart_button")
            )
            Spacer(modifier = Modifier.height(10.dp))
            CandyButton(
                text = "Saga Map",
                onClick = onExitToMap,
                colors = listOf(Color(0xFF9C7CB5), CandyPlum),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exit_map_button")
            )
        }
    }
}

@Composable
fun VictoryGameDialog(
    state: GameBoardState,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onExitToMap: () -> Unit
) {
    val hasNext = state.config.levelNumber < LevelCatalog.TOTAL_LEVELS
    Dialog(onDismissRequest = {}) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .shadow(18.dp, RoundedCornerShape(32.dp))
                .clip(RoundedCornerShape(32.dp))
                .background(Brush.verticalGradient(listOf(Color.White, CandyCream, Color(0xFFFFD8EC))))
                .border(3.dp, Color.White, RoundedCornerShape(32.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CatEaredBannerHeader(title = "Sweet Victory!")
            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (s in 1..3) {
                    Icon(
                        imageVector = if (s <= state.earnedStars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = null,
                        tint = if (s <= state.earnedStars) CandyGold else CandyTextMuted.copy(alpha = 0.35f),
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            FluffyKittenMascot(modifier = Modifier.size(90.dp))
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Level ${state.config.levelNumber} Complete!",
                style = MaterialTheme.typography.headlineMedium.copy(color = CandyTextDark),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(CandyPlumDark)
                    .border(1.5.dp, CandyGold, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Score ${state.score}",
                    style = MaterialTheme.typography.labelLarge.copy(color = Color.White)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = "Coins rewarded",
                    tint = CandyGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "+${state.coinsRewarded}",
                    style = MaterialTheme.typography.labelLarge.copy(color = CandyGold)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            if (hasNext) {
                CandyButton(
                    text = "Next Level (${state.config.levelNumber + 1})",
                    onClick = onNextLevel,
                    colors = listOf(CandyMint, CandyMintDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("next_level_button")
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CandyButton(
                    text = "Replay",
                    onClick = onReplay,
                    colors = listOf(CandyPinkBright, CandyPinkPrimary),
                    modifier = Modifier.weight(1f)
                )
                CandyButton(
                    text = "Map",
                    onClick = onExitToMap,
                    colors = listOf(Color(0xFF9C7CB5), CandyPlum),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun OutOfMovesDialog(
    levelNumber: Int,
    extraMovesCount: Long,
    coins: Long = 0L,
    onUseExtraMoves: () -> Unit,
    onRetry: () -> Unit,
    onExitToMap: () -> Unit
) {
    Dialog(onDismissRequest = {}) {
        Column(
            modifier = Modifier
                .widthIn(max = 350.dp)
                .fillMaxWidth()
                .shadow(18.dp, RoundedCornerShape(32.dp))
                .clip(RoundedCornerShape(32.dp))
                .background(Brush.verticalGradient(listOf(Color.White, CandyCream, Color(0xFFFFD8EC))))
                .border(3.dp, Color.White, RoundedCornerShape(32.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CatEaredBannerHeader(title = "Out of Moves!")
            Spacer(modifier = Modifier.height(12.dp))
            FluffyKittenMascot(modifier = Modifier.size(86.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Almost there on Level $levelNumber! Keep going or try again.",
                style = MaterialTheme.typography.bodyLarge.copy(color = CandyTextDark, fontSize = 15.sp),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (extraMovesCount > 0L) {
                CandyButton(
                    text = "Use +5 Moves ($extraMovesCount left)",
                    onClick = onUseExtraMoves,
                    colors = listOf(CandyMint, CandyMintDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("use_extra_moves_button")
                )
                Spacer(modifier = Modifier.height(10.dp))
            } else if (coins >= BoosterType.EXTRA_MOVES.coinCost) {
                CandyButton(
                    text = "Get +5 Moves (${BoosterType.EXTRA_MOVES.coinCost}c)",
                    onClick = onUseExtraMoves,
                    colors = listOf(CandyMint, CandyMintDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("get_extra_moves_button")
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            CandyButton(
                text = "Try Again",
                onClick = onRetry,
                colors = listOf(CandyPinkBright, CandyPinkPrimary, CandyPinkDeep),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("retry_level_button")
            )
            Spacer(modifier = Modifier.height(10.dp))
            CandyButton(
                text = "Back to Map",
                onClick = onExitToMap,
                colors = listOf(Color(0xFF9C7CB5), CandyPlum),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
