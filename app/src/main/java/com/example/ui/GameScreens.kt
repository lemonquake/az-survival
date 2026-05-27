package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import com.example.data.SaveState
import com.example.viewmodel.GameViewModel
import com.example.model.ScreenState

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
    }
}
