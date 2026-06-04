package com.example.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.viewmodel.GameViewModel
import com.example.model.ScreenState

@Composable
fun GameOverScreen(viewModel: GameViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        WoodGoldCard(modifier = Modifier.fillMaxWidth(), isHighlight = true) {
            JuicyLottieAnimation(
                assetName = "defeat_screen.json",
                modifier = Modifier
                    .size(120.dp)
                    .align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "DEFEAT",
                color = CrimsonAccentColor,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Serif,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "You were overrun by the monster horde of AZ Survivor.",
                color = ImmersiveTextMain,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = ImmersiveBorder, thickness = 1.dp)
            Spacer(modifier = Modifier.height(14.dp))

            RunStatsField("Surviving Hero", viewModel.selectedHero.displayName, DeepGoldColor)
            RunStatsField("Horde Kills Secured", "${viewModel.scorekills} Foes", ImmersiveTextMain)
            RunStatsField("Bounty Coins Collected", "${viewModel.playerCoinsCollected} Gold", LightGoldColor)
            RunStatsField("Time Resisted", formatTime(viewModel.gameTimeTicks), Color.Cyan)

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { viewModel.navigateTo(ScreenState.MainMenu) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF8B6B23), Color(0xFFD4AF37), Color(0xFF8B6B23))),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)), shape = RoundedCornerShape(14.dp))
                    .testTag("game_over_menu_button")
            ) {
                Text(
                    text = "RETURN TO MAIN MENU",
                    color = Color(0xFF0C0805),
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
fun GameVictoryScreen(viewModel: GameViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        WoodGoldCard(modifier = Modifier.fillMaxWidth(), isHighlight = true) {
            JuicyLottieAnimation(
                assetName = "victory_screen.json",
                modifier = Modifier
                    .size(120.dp)
                    .align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "GLORIOUS VICTORY!",
                color = DeepGoldColor,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Serif,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Giga Overlord Boss defeated! You survived the adventure trails.",
                color = ImmersiveTextMain,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = ImmersiveBorder, thickness = 1.dp)
            Spacer(modifier = Modifier.height(14.dp))

            RunStatsField("Warden Hero", viewModel.selectedHero.displayName, DeepGoldColor)
            RunStatsField("Run Kills", "${viewModel.scorekills} Enemies", ImmersiveTextMain)
            RunStatsField("Bounty Earned", "${viewModel.playerCoinsCollected} Gold", LightGoldColor)
            RunStatsField("Completion Time", formatTime(viewModel.gameTimeTicks), Color.Green)

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "+500 GOLD VICTORY SECURED BONUS!",
                color = Color(0xFF4CAF50),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { viewModel.navigateTo(ScreenState.Town) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF2E7D32), Color(0xFF4CAF50), Color(0xFF2E7D32))),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)), shape = RoundedCornerShape(14.dp))
                    .testTag("victory_menu_button")
            ) {
                Text(
                    text = "CLAIM REWARDS & OUT",
                    color = Color(0xFF0C0805),
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
fun RunStatsField(label: String, valStr: String, col: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = ImmersiveTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(valStr, color = col, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
