package com.example.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.example.model.*
import com.example.data.SaveState
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.saveable.rememberSaveable
import kotlin.math.abs
import kotlin.math.exp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.nativeCanvas
import android.media.MediaPlayer
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.platform.LocalContext

@Composable
fun MainMenuScreen(viewModel: GameViewModel, saveState: SaveState?) {
    if (viewModel.showCinematicIntro) {
        CinematicIntroOverlay(
            viewModel = viewModel,
            onDismiss = { viewModel.showCinematicIntro = false }
        )
    } else {
        val gold = saveState?.gold ?: 0
        val highScore = saveState?.highScore ?: 0

    // Animation timer for background embers, rotating runes, and hero breathing
    var tickTimer by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(16)
            tickTimer += 0.04f
        }
    }

    val embers = remember {
        List(25) {
            Triple(
                Math.random().toFloat(),
                Math.random().toFloat(),
                1.5f + Math.random().toFloat() * 2f
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        VideoPlayerFromAssets(
            assetFileName = "title_screen.mp4",
            isLooping = true,
            isMuted = true,
            modifier = Modifier.fillMaxSize()
        )

        // --- CONTENT OVERLAY ---
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // App Header
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(10.dp))
                val logoBitmap = rememberAssetImage("title.png")
                if (logoBitmap != null) {
                    Image(
                        bitmap = logoBitmap,
                        contentDescription = "AZ Survival Logo",
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(200.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    WoodGoldBanner("AZ SURVIVOR", "BY ALJAY LEODONES")
                }
            }

            val isSlotLoaded = saveState != null && saveState.isInitialized

            // Play Launch / Continue Adventure button always at the top!
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isSlotLoaded) {
                    if (saveState != null && saveState.hasActiveRun) {
                        Button(
                            onClick = { viewModel.continueSavedRunState() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .background(
                                    brush = Brush.horizontalGradient(listOf(Color(0xFF8B6B23), Color(0xFFD4AF37), Color(0xFF8B6B23))),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .border(BorderStroke(1.5.dp, Color.White.copy(alpha = 0.5f)), shape = RoundedCornerShape(18.dp))
                                .testTag("continue_adventure_button")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "CONTINUE ADVENTURE",
                                    color = Color(0xFF0C0805),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Serif,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Stage ${saveState.runStageLevel} • Lvl ${saveState.runLevel}",
                                    color = Color(0xFF332205),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Button(
                            onClick = { viewModel.navigateTo(ScreenState.HeroSelect) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E140B)),
                            border = BorderStroke(1.5.dp, DeepGoldColor),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("play_campaign_button")
                        ) {
                            Text(
                                text = "START NEW ADVENTURE",
                                color = LightGoldColor,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Serif,
                                letterSpacing = 1.sp
                            )
                        }
                    } else {
                        Button(
                            onClick = { viewModel.navigateTo(ScreenState.Town) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp)
                                .background(
                                    brush = Brush.horizontalGradient(listOf(Color(0xFF8B6B23), Color(0xFFD4AF37), Color(0xFF8B6B23))),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)), shape = RoundedCornerShape(18.dp))
                                .testTag("play_campaign_button")
                        ) {
                            Text(
                                text = "ENTER TOWN (START FRESH)",
                                color = Color(0xFF0C0805),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Serif,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = { viewModel.navigateTo(ScreenState.HeroSelect) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                            .background(
                                brush = Brush.horizontalGradient(listOf(Color(0xFF8B6B23), Color(0xFFD4AF37), Color(0xFF8B6B23))),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)), shape = RoundedCornerShape(18.dp))
                            .testTag("play_campaign_button")
                    ) {
                        Text(
                            text = "CREATE CHARACTER / SLOTS",
                            color = Color(0xFF0C0805),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }

            val allSaves by viewModel.allSaveStates.collectAsState()
            var slotToWipe by remember { mutableStateOf<Int?>(null) }

            // Save Slots Manager Frame

            // Save Slots Manager Frame
            WoodGoldCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = Color.Black.copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ADVENTURE SAVE FILES",
                        color = DeepGoldColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Serif
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { viewModel.showCinematicIntro = true },
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = "Replay Cinematic Intro",
                                tint = LightGoldColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = "ACTIVE SLOT: ${viewModel.currentSlotId}",
                            color = Color(0xFF00FFCC),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                if (allSaves.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = LightGoldColor)
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        allSaves.forEach { slotState ->
                            val isSelected = viewModel.currentSlotId == slotState.id
                            val isInitialized = slotState.isInitialized
                            val borderColor = if (isSelected) LightGoldColor else ImmersiveBorder.copy(alpha = 0.5f)
                            val borderWidth = if (isSelected) 2.dp else 1.dp
                            
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.loadSlot(slotState.id)
                                        if (!isInitialized) {
                                            viewModel.navigateTo(ScreenState.HeroSelect)
                                        }
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) Color(0xFF261D15).copy(alpha = 0.5f) else Color(0xFF140D09).copy(alpha = 0.25f)
                                ),
                                border = BorderStroke(borderWidth, borderColor),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!isInitialized) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .background(Color.Black.copy(0.4f), RoundedCornerShape(8.dp))
                                                .border(1.dp, Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("➕", fontSize = 16.sp, color = Color.Gray)
                                        }
                                        
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "EMPTY SAVE SLOT ${slotState.id}",
                                                color = Color.Gray,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                            Text(
                                                text = "Tap to create new character and start adventure",
                                                color = ImmersiveTextSecondary.copy(alpha = 0.7f),
                                                fontSize = 9.sp
                                            )
                                        }
                                    } else {
                                        val heroType = try { HeroType.valueOf(slotState.runHero) } catch(e: Exception) { HeroType.AZRIN }
                                        
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                                .border(1.dp, LightGoldColor.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Canvas(modifier = Modifier.size(32.dp)) {
                                                GameSprites.drawHero(
                                                    scope = this,
                                                    heroType = heroType,
                                                    x = size.width / 2f,
                                                    y = size.height / 2f + 4f,
                                                    isFacingLeft = false,
                                                    walkCycles = tickTimer,
                                                    isMoving = isSelected,
                                                    hpPercent = 1.0f,
                                                    tickTimer = tickTimer,
                                                    attackAnimFactor = 0f,
                                                    selectedIdleState = 0
                                                )
                                            }
                                        }
                                        
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "SLOT ${slotState.id}: ${heroType.displayName.uppercase()}",
                                                    color = if (isSelected) LightGoldColor else Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                                
                                                val statusText = if (slotState.hasActiveRun) "FLOOR ${slotState.runStageLevel} (RUNNING)" else "READY (IN TOWN)"
                                                val statusColor = if (slotState.hasActiveRun) Color(0xFFFF9100) else Color(0xFF4CAF50)
                                                Text(
                                                    text = statusText,
                                                    color = statusColor,
                                                    fontSize = 7.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier
                                                        .background(statusColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                                        .border(0.5.dp, statusColor.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                            
                                            Spacer(modifier = Modifier.height(2.dp))
                                            
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "🪙 Gold: ${slotState.gold}",
                                                    color = LightGoldColor,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "🏆 Record: ${slotState.highScore}",
                                                    color = ImmersiveTextMain,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "🏰 Town: Lvl ${slotState.townLevel}",
                                                    color = ImmersiveTextSecondary,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    
                                    if (isInitialized) {
                                        IconButton(
                                            onClick = { slotToWipe = slotState.id },
                                            modifier = Modifier
                                                .size(24.dp)
                                                .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Slot",
                                                tint = Color.Red.copy(alpha = 0.8f),
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (slotToWipe != null) {
                AlertDialog(
                    onDismissRequest = { slotToWipe = null },
                    title = { Text("RESET ADVENTURE SLOT?", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                    text = {
                        Text(
                            "Are you sure you want to reset all save progress for Slot $slotToWipe? This will completely wipe your levels, gold, stats, purchased equipment, unlocked heroes/companions, and active run state.",
                            color = ImmersiveTextMain,
                            fontSize = 12.sp
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                slotToWipe?.let { viewModel.wipeSaveStateSlot(it) }
                                slotToWipe = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                        ) {
                            Text("WIPE SAVE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { slotToWipe = null }) {
                            Text("CANCEL", color = Color.White, fontSize = 12.sp)
                        }
                    },
                    containerColor = Color(0xFF1E140B),
                    titleContentColor = Color.White,
                    textContentColor = ImmersiveTextMain
                )
            }

            // Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                Button(
                    onClick = { viewModel.navigateTo(ScreenState.Shop) },
                    enabled = isSlotLoaded,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1E140B),
                        disabledContainerColor = Color(0xFF140D09).copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(1.5.dp, if (isSlotLoaded) ImmersiveBorder else ImmersiveBorder.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("shop_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = "Shop",
                            tint = if (isSlotLoaded) DeepGoldColor else Color.Gray
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ROGUELIKE UPGRADES",
                            color = if (isSlotLoaded) ImmersiveTextMain else Color.Gray,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isSlotLoaded) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("🔒", fontSize = 12.sp)
                        }
                    }
                }

                Button(
                    onClick = { viewModel.navigateTo(ScreenState.BlackMarket) },
                    enabled = isSlotLoaded,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF261D15),
                        disabledContainerColor = Color(0xFF140D09).copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(1.5.dp, if (isSlotLoaded) DeepGoldColor else ImmersiveBorder.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .bouncyClickable(enabled = isSlotLoaded) { viewModel.navigateTo(ScreenState.BlackMarket) }
                        .testTag("black_market_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🏴‍☠️", fontSize = 18.sp, color = if (isSlotLoaded) Color.Unspecified else Color.Gray)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "BLACK MARKET GEAR",
                            color = if (isSlotLoaded) LightGoldColor else Color.Gray,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Serif
                        )
                        if (!isSlotLoaded) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("🔒", fontSize = 12.sp)
                        }
                    }
                }

                Button(
                    onClick = { viewModel.enterCoopLobbyMode() },
                    enabled = isSlotLoaded,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF16231A),
                        disabledContainerColor = Color(0xFF140D09).copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(1.5.dp, if (isSlotLoaded) Color(0xFF2E7D32) else ImmersiveBorder.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("coop_multiplayer_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = "Co-op",
                            tint = if (isSlotLoaded) Color(0xFF81C784) else Color.Gray
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "CO-OP MULTIPLAYER",
                            color = if (isSlotLoaded) Color(0xFFE8F5E9) else Color.Gray,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isSlotLoaded) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("🔒", fontSize = 12.sp)
                        }
                    }
                }

                Button(
                    onClick = { viewModel.navigateTo(ScreenState.Encyclopedia) },
                    enabled = isSlotLoaded,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF231A12),
                        disabledContainerColor = Color(0xFF140D09).copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(1.5.dp, if (isSlotLoaded) Color(0xFF8D6E63) else ImmersiveBorder.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("encyclopedia_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = "Monster Book",
                            tint = if (isSlotLoaded) Color(0xFFFFB74D) else Color.Gray
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "MONSTER BOOK",
                            color = if (isSlotLoaded) Color(0xFFFFF3E0) else Color.Gray,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isSlotLoaded) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("🔒", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
}


@Composable
fun VideoPlayerFromAssets(
    assetFileName: String,
    modifier: Modifier = Modifier,
    isLooping: Boolean = false,
    isMuted: Boolean = false,
    onVideoEnded: () -> Unit = {},
    onPlayerReady: (MediaPlayer) -> Unit = {}
) {
    val context = LocalContext.current
    val mediaPlayer = remember { MediaPlayer() }

    DisposableEffect(Unit) {
        onDispose {
            try {
                mediaPlayer.stop()
                mediaPlayer.release()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    AndroidView(
        factory = { ctx ->
            SurfaceView(ctx).apply {
                holder.addCallback(object : SurfaceHolder.Callback {
                    override fun surfaceCreated(holder: SurfaceHolder) {
                        try {
                            mediaPlayer.setDisplay(holder)
                            val afd = ctx.assets.openFd(assetFileName)
                            mediaPlayer.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            afd.close()
                            mediaPlayer.isLooping = isLooping
                            if (isMuted) {
                                mediaPlayer.setVolume(0f, 0f)
                            }
                            mediaPlayer.setOnCompletionListener {
                                onVideoEnded()
                            }
                            mediaPlayer.prepareAsync()
                            mediaPlayer.setOnPreparedListener { mp ->
                                try {
                                    mp.start()
                                    onPlayerReady(mp)
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                            onVideoEnded()
                        }
                    }

                    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

                    override fun surfaceDestroyed(holder: SurfaceHolder) {
                        mediaPlayer.setDisplay(null)
                    }
                })
            }
        },
        modifier = modifier
    )
}

@Composable
fun GlitchyTouchToStart(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "GlitchTransition")
    
    // Fast cycle for glitch trigger
    val glitchTrigger by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "GlitchTrigger"
    )
    
    // Flashing alpha
    val flashAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "FlashAlpha"
    )

    // Derive glitch state
    val random = remember { java.util.Random() }
    val isGlitching = remember(glitchTrigger) { random.nextFloat() < 0.25f }
    val offsetX = remember(glitchTrigger) { if (isGlitching) (random.nextInt(16) - 8).dp else 0.dp }
    val offsetY = remember(glitchTrigger) { if (isGlitching) (random.nextInt(8) - 4).dp else 0.dp }
    val scaleY = remember(glitchTrigger) { if (isGlitching) (0.8f + random.nextFloat() * 0.4f) else 1.0f }
    
    // Glitch color overlays
    val showColorGlitch = remember(glitchTrigger) { isGlitching && random.nextFloat() < 0.6f }
    val cyanOffset = remember(glitchTrigger) { (random.nextInt(10) - 5).dp }
    val redOffset = remember(glitchTrigger) { (random.nextInt(10) - 5).dp }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .alpha(flashAlpha)
            .graphicsLayer {
                this.scaleY = scaleY
            }
    ) {
        Text(
            text = "by Aljay Leodones",
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp,
            fontFamily = FontFamily.Serif
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.offset(x = offsetX, y = offsetY)
        ) {
            val textValue = "TOUCH TO START"
            val textStyle = TextStyle(
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 4.sp,
                fontFamily = FontFamily.Serif
            )
            
            if (showColorGlitch) {
                // Cyan channel
                Text(
                    text = textValue,
                    color = Color.Cyan.copy(alpha = 0.8f),
                    style = textStyle,
                    modifier = Modifier.offset(x = cyanOffset)
                )
                // Red channel
                Text(
                    text = textValue,
                    color = Color.Red.copy(alpha = 0.8f),
                    style = textStyle,
                    modifier = Modifier.offset(x = redOffset)
                )
            }
            
            // Base text with golden/cyan glow
            Text(
                text = textValue,
                color = Color(0xFF00FFCC),
                style = textStyle,
                modifier = Modifier.drawGlowingShadow(radius = if (isGlitching) 25f else 15f)
            )
        }
    }
}

@Composable
fun CinematicIntroOverlay(viewModel: GameViewModel, onDismiss: () -> Unit) {
    var canSkip by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.audioManager.stopAllAudio()
        delay(8000)
        canSkip = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                enabled = canSkip,
                onClick = {
                    viewModel.playSynthSfx("levelup")
                    onDismiss()
                }
            )
    ) {
        VideoPlayerFromAssets(
            assetFileName = "intro.mp4",
            isLooping = false,
            onVideoEnded = {
                viewModel.playSynthSfx("levelup")
                onDismiss()
            },
            modifier = Modifier.fillMaxSize()
        )

        if (canSkip) {
            GlitchyTouchToStart(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 80.dp)
            )
        }
    }
}

fun Modifier.drawGlowingShadow(radius: Float = 12f) = this.drawBehind {
    val sizeVal = this.size
    drawIntoCanvas { canvas ->
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            setShadowLayer(radius, 0f, 0f, android.graphics.Color.argb(180, 255, 215, 0))
        }
        canvas.nativeCanvas.drawOval(
            -10f,
            sizeVal.height / 2f - 4f,
            sizeVal.width + 10f,
            sizeVal.height / 2f + 4f,
            paint
        )
    }
}
