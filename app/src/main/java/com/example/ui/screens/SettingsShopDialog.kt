package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.PlayerProfile
import com.example.game.BoosterType
import com.example.ui.components.BoosterIconCanvas
import com.example.ui.components.CandyButton
import com.example.ui.components.CatEaredBannerHeader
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
fun SagaSettingsShopDialog(
    profile: PlayerProfile,
    isGuestMode: Boolean = false,
    onDismiss: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onBuyBooster: (BoosterType) -> Unit,
    onSignOut: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .shadow(18.dp, RoundedCornerShape(30.dp))
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(Color.White, CandyCream, Color(0xFFFFD8EC))))
                .border(3.dp, Color.White, RoundedCornerShape(30.dp))
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CatEaredBannerHeader(title = stringResource(id = R.string.settings_title))
            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(CandyPlum.copy(alpha = 0.1f))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (isGuestMode) stringResource(id = R.string.guest_mode_badge)
                    else "Signed in as ${profile.displayName}",
                    style = MaterialTheme.typography.labelLarge.copy(color = CandyPlumDark)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Audio & Haptics Settings Cards
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.85f))
                    .border(1.5.dp, Color(0xFFFFB8DC), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = CandyPinkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sound Effects",
                            style = MaterialTheme.typography.titleMedium.copy(color = CandyTextDark)
                        )
                    }
                    Switch(
                        checked = profile.soundEnabled,
                        onCheckedChange = { onToggleSound() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = CandyPinkPrimary
                        ),
                        modifier = Modifier.testTag("sound_toggle_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = null,
                            tint = CandyPinkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Haptic Feedback",
                            style = MaterialTheme.typography.titleMedium.copy(color = CandyTextDark)
                        )
                    }
                    Switch(
                        checked = profile.hapticsEnabled,
                        onCheckedChange = { onToggleHaptics() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = CandyPinkPrimary
                        ),
                        modifier = Modifier.testTag("haptics_toggle_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Booster Shop Header + Live Coin Balance Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingBag,
                        contentDescription = null,
                        tint = CandyPinkDeep,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Booster Shop",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = CandyPinkDeep,
                            fontWeight = FontWeight.ExtraBold
                        )
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(CandyPlumDark)
                        .border(1.5.dp, CandyGold, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = "Coins",
                        tint = CandyGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${profile.coins}",
                        style = MaterialTheme.typography.labelLarge.copy(color = Color.White)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            BoosterType.entries.forEach { booster ->
                val owned = when (booster) {
                    BoosterType.HAMMER -> profile.hammerCount
                    BoosterType.BOMB -> profile.bombCount
                    BoosterType.LOLLIPOP -> profile.lollipopCount
                    BoosterType.EXTRA_MOVES -> profile.extraMovesCount
                }
                val canAfford = profile.coins >= booster.coinCost
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .shadow(2.dp, RoundedCornerShape(18.dp))
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.92f))
                        .border(1.5.dp, Color(0xFFFFC1E3), RoundedCornerShape(18.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(listOf(Color(0xFFFFF4FA), Color(0xFFFFD8EC)))
                                )
                                .border(1.5.dp, CandyPinkBright, CircleShape)
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BoosterIconCanvas(boosterType = booster, modifier = Modifier.fillMaxSize())
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.padding(end = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = booster.title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = CandyTextDark,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (owned > 0) CandyMint.copy(alpha = 0.2f) else CandyPlum.copy(alpha = 0.1f))
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "x$owned",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (owned > 0) CandyMintDeep else CandyTextMuted,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                            Text(
                                text = booster.description,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = CandyTextMuted,
                                    fontSize = 11.sp
                                ),
                                maxLines = 2
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .shadow(if (canAfford) 4.dp else 0.dp, RoundedCornerShape(14.dp))
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (canAfford) Brush.verticalGradient(listOf(CandyMint, CandyMintDeep))
                                else Brush.verticalGradient(listOf(Color(0xFFAAA0B3), Color(0xFF8C8296)))
                            )
                            .border(1.5.dp, Color.White, RoundedCornerShape(14.dp))
                            .clickable(
                                enabled = canAfford,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true)
                            ) { onBuyBooster(booster) }
                            .padding(horizontal = 12.dp)
                            .testTag("buy_booster_${booster.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = CandyGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Buy ${booster.coinCost}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = Color.White,
                                    fontSize = 12.sp
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .shadow(6.dp, RoundedCornerShape(26.dp))
                        .clip(RoundedCornerShape(26.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFFFF5A52), Color(0xFFD32F2F))))
                        .border(2.dp, Color.White, RoundedCornerShape(26.dp))
                        .clickable { onSignOut() }
                        .testTag("sign_out_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isGuestMode) "Sign In" else "Sign Out",
                            style = MaterialTheme.typography.labelLarge.copy(color = Color.White)
                        )
                    }
                }
                CandyButton(
                    text = "Done",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun QuickBuyBoosterDialog(
    booster: BoosterType,
    coins: Long,
    onBuy: (BoosterType) -> Unit,
    onDismiss: () -> Unit
) {
    val canAfford = coins >= booster.coinCost
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(max = 350.dp)
                .fillMaxWidth()
                .shadow(18.dp, RoundedCornerShape(30.dp))
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(Color.White, CandyCream, Color(0xFFFFD8EC))))
                .border(3.dp, Color.White, RoundedCornerShape(30.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CatEaredBannerHeader(title = booster.title)
            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .size(76.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFFFD8EC))))
                    .border(2.5.dp, CandyPinkBright, CircleShape)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                BoosterIconCanvas(boosterType = booster, modifier = Modifier.fillMaxSize())
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = booster.description,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = CandyTextDark,
                    fontWeight = FontWeight.SemiBold
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(CandyPlumDark)
                    .border(1.5.dp, CandyGold, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = "Your coins",
                    tint = CandyGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Your Coins: $coins",
                    style = MaterialTheme.typography.labelLarge.copy(color = Color.White)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            CandyButton(
                text = if (canAfford) "Get +1 (${booster.coinCost} Coins)" else "Need ${booster.coinCost} Coins",
                onClick = { onBuy(booster) },
                enabled = canAfford,
                colors = listOf(CandyMint, CandyMintDeep),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_buy_booster_button")
            )
            Spacer(modifier = Modifier.height(10.dp))
            CandyButton(
                text = "Close",
                onClick = onDismiss,
                colors = listOf(Color(0xFF9C7CB5), CandyPlum),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_buy_close_button")
            )
        }
    }
}
