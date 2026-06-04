package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import com.example.data.SaveState
import com.example.viewmodel.GameViewModel
import com.example.model.ScreenState
import kotlinx.coroutines.delay

@Composable
fun AZSurvivorApp(viewModel: GameViewModel) {
    val saveState by viewModel.saveState.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    if (viewModel.screenState == ScreenState.ActiveGame) {
                        if (!viewModel.isPaused) {
                            viewModel.isPaused = true
                            viewModel.showPauseMenu = true
                        }
                        viewModel.saveActiveRunState()
                    }
                    viewModel.stopAllAudio()
                }
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.triggerAudioRefresh()
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val currentScreen = viewModel.screenState
    if (viewModel.showPauseMenu) {
        BackHandler {
            viewModel.showPauseMenu = false
            viewModel.isPaused = false
        }
    } else if (viewModel.showCharacterUi) {
        BackHandler {
            viewModel.showCharacterUi = false
            if (currentScreen == ScreenState.ActiveGame) {
                viewModel.isPaused = false
            }
        }
    } else if (viewModel.showLevelUpOverlay || viewModel.showUpgradePathOverlay || viewModel.showPortals) {
        BackHandler {
            // Level selection or Boss choice is critical, consume back press and do nothing
        }
    } else if (currentScreen != ScreenState.MainMenu) {
        BackHandler {
            when (currentScreen) {
                ScreenState.MainMenu -> {}
                ScreenState.HeroSelect -> viewModel.navigateTo(ScreenState.MainMenu)
                ScreenState.CompanionSelect -> viewModel.navigateTo(ScreenState.HeroSelect)
                ScreenState.ActiveGame -> {
                    viewModel.isPaused = true
                    viewModel.showPauseMenu = true
                }
                ScreenState.GameOver, ScreenState.GameVictory -> {
                    viewModel.navigateTo(ScreenState.MainMenu)
                }
                ScreenState.Shop -> viewModel.navigateTo(ScreenState.MainMenu)
                ScreenState.CoopLobby -> viewModel.navigateTo(ScreenState.MainMenu)
                ScreenState.Encyclopedia -> viewModel.navigateTo(ScreenState.MainMenu)
                ScreenState.BlackMarket -> viewModel.navigateTo(ScreenState.MainMenu)
                ScreenState.Town -> viewModel.navigateTo(ScreenState.MainMenu)
                ScreenState.Marketplace -> viewModel.navigateTo(ScreenState.MainMenu)
                ScreenState.LeodonesResidence -> viewModel.navigateTo(ScreenState.Town)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkWoodColor)
            .drawBehind {
                val gradient = Brush.radialGradient(
                    colors = listOf(ImmersiveAccentBg, DarkWoodColor),
                    center = Offset(size.width / 2f, 0f),
                    radius = size.height * 1.1f
                )
                drawRect(gradient)
            }
    ) {
        Crossfade(targetState = viewModel.screenState, label = "ScreenTransition") { screen ->
            when (screen) {
                ScreenState.MainMenu -> MainMenuScreen(viewModel, saveState)
                ScreenState.HeroSelect -> HeroSelectScreen(viewModel, saveState)
                ScreenState.CompanionSelect -> CompanionSelectScreen(viewModel, saveState)
                ScreenState.ActiveGame -> ActiveGameScreen(viewModel)
                ScreenState.GameOver -> GameOverScreen(viewModel)
                ScreenState.GameVictory -> GameVictoryScreen(viewModel)
                ScreenState.Shop -> RoguelikeShopScreen(viewModel, saveState)
                ScreenState.CoopLobby -> CoopLobbyScreen(viewModel, saveState)
                ScreenState.Encyclopedia -> EncyclopediaScreen(viewModel, saveState)
                ScreenState.BlackMarket -> BlackMarketScreen(viewModel, saveState)
                ScreenState.Town -> TownScreen(viewModel, saveState)
                ScreenState.Marketplace -> MarketplaceScreen(viewModel, saveState)
                ScreenState.LeodonesResidence -> LeodonesResidenceScreen(viewModel, saveState)
            }
        }

        if (viewModel.showCharacterUi) {
            CharacterUiOverlay(viewModel = viewModel, onDismiss = {
                viewModel.showCharacterUi = false
                if (viewModel.screenState == ScreenState.ActiveGame) {
                    viewModel.isPaused = false
                }
            })
        }

        if (viewModel.showPauseMenu) {
            PauseMenuOverlay(viewModel = viewModel, onDismiss = {
                viewModel.showPauseMenu = false
                viewModel.isPaused = false
            })
        }

        // --- LOCATION ENTER BANNER NOTIFICATION ---
        var bannerVisible by remember { mutableStateOf(false) }
        var bannerTitle by remember { mutableStateOf("") }
        var bannerSubtitle by remember { mutableStateOf("") }

        LaunchedEffect(viewModel.locationBannerTriggerToken) {
            if (viewModel.locationBannerTriggerToken > 0) {
                bannerTitle = viewModel.activeLocationBannerTitle ?: ""
                bannerSubtitle = viewModel.activeLocationBannerSubtitle ?: ""
                bannerVisible = true
                delay(4000) // Show for 4 seconds
                bannerVisible = false
            }
        }

        AnimatedVisibility(
            visible = bannerVisible,
            enter = fadeIn(animationSpec = tween(600)) + slideInVertically(initialOffsetY = { -it }, animationSpec = tween(600)),
            exit = fadeOut(animationSpec = tween(600)) + slideOutVertically(targetOffsetY = { -it }, animationSpec = tween(600)),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            // Animate the line expansion under the text
            var animateLine by remember { mutableStateOf(false) }
            LaunchedEffect(bannerVisible) {
                if (bannerVisible) {
                    animateLine = true
                } else {
                    animateLine = false
                }
            }
            val lineWidthPercent by animateFloatAsState(
                targetValue = if (animateLine) 1f else 0f,
                animationSpec = tween(durationMillis = 1500),
                label = "lineWidth"
            )

            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 24.dp)
                    .widthIn(min = 280.dp, max = 500.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xEE0C0805), Color(0xEE1E130E))
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .border(
                        border = BorderStroke(
                            1.5.dp,
                            Brush.horizontalGradient(
                                listOf(Color(0xFFFFD700), Color(0xFFFF8F00), Color(0xFFFFD700))
                            )
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Aesthetic top star/diamond character icon
                    Text(
                        text = "❖  DISCOVERY  ❖",
                        color = Color(0xFFFFB300),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = bannerTitle,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Expanding divider line
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(lineWidthPercent)
                            .height(1.5.dp)
                            .background(
                                brush = Brush.horizontalGradient(
                                    listOf(Color.Transparent, Color(0xFFFFD700), Color.Transparent)
                                )
                            )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = bannerSubtitle,
                        color = Color(0xFFB0BEC5),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    }
}
