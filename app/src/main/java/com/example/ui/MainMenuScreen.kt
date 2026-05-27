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

@Composable
fun MainMenuScreen(viewModel: GameViewModel, saveState: SaveState?) {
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
        // --- EPIC ANIMATED CANVAS BACKGROUND ---
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Shifting deep gradient space background
            val spaceGrad = Brush.radialGradient(
                colors = listOf(Color(0xFF2C1005), Color(0xFF0F0A06)),
                center = Offset(w / 2f, h / 2f),
                radius = maxOf(w, h) * 0.7f
            )
            drawRect(spaceGrad)

            // 2. Glowing slowly rotating runic alchemical ring in center
            val center = Offset(w / 2f, h / 2f)
            val radius = minOf(w, h) * 0.35f
            val rotationAngle = tickTimer * 10f % 360f
            
            withTransform({
                rotate(rotationAngle, pivot = center)
            }) {
                drawCircle(
                    color = Color(0x1BFFD700),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 8f)
                )
                drawCircle(
                    color = Color(0x33FFD700),
                    radius = radius - 15f,
                    center = center,
                    style = Stroke(width = 2f)
                )
                repeat(8) { i ->
                    val angle = (i * Math.PI / 4).toFloat()
                    val start = Offset(
                        center.x + cos(angle) * (radius - 15f),
                        center.y + sin(angle) * (radius - 15f)
                    )
                    val end = Offset(
                        center.x + cos(angle) * radius,
                        center.y + sin(angle) * radius
                    )
                    drawLine(
                        color = Color(0x55FFD700),
                        start = start,
                        end = end,
                        strokeWidth = 3f
                    )
                }
            }

            // 3. Floating fire embers rising up
            embers.forEach { ember ->
                val xFract = ember.first
                val yFract = ember.second
                val speed = ember.third
                val y = ((yFract * h) - (tickTimer * speed * 25f)) % h
                val resolvedY = if (y < 0) y + h else y
                val sway = sin(tickTimer * speed + xFract * 10f) * 12f
                val x = (xFract * w + sway) % w
                
                drawCircle(
                    color = Color(0xFFFF9100).copy(alpha = 0.45f * (resolvedY / h)),
                    radius = 2.5f + (speed * 1.2f),
                    center = Offset(x, resolvedY)
                )
            }

            // 4. Pedestal & Heroes on Bottom Left
            val blPlatformX = w * 0.14f
            val blPlatformY = h * 0.84f
            drawOval(
                color = Color(0x44000000),
                topLeft = Offset(blPlatformX - 35f, blPlatformY + 16f),
                size = Size(70f, 15f)
            )
            drawOval(
                color = Color(0xFF1E140B),
                topLeft = Offset(blPlatformX - 30f, blPlatformY + 12f),
                size = Size(60f, 14f)
            )
            drawOval(
                color = LightGoldColor.copy(alpha = 0.5f),
                topLeft = Offset(blPlatformX - 30f, blPlatformY + 12f),
                size = Size(60f, 14f),
                style = Stroke(1.5f)
            )
            GameSprites.drawHero(this, HeroType.AZRIN, blPlatformX - 12f, blPlatformY - 4f, false, tickTimer, false, 1f, tickTimer, 0f, 0)
            GameSprites.drawHero(this, HeroType.AZRAEL, blPlatformX + 12f, blPlatformY - 10f, false, tickTimer, false, 1f, tickTimer, 0f, 2)

            // 5. Pedestal & Heroes on Bottom Right
            val brPlatformX = w * 0.86f
            val brPlatformY = h * 0.84f
            drawOval(
                color = Color(0x44000000),
                topLeft = Offset(brPlatformX - 35f, brPlatformY + 16f),
                size = Size(70f, 15f)
            )
            drawOval(
                color = Color(0xFF1E140B),
                topLeft = Offset(brPlatformX - 30f, brPlatformY + 12f),
                size = Size(60f, 14f)
            )
            drawOval(
                color = LightGoldColor.copy(alpha = 0.5f),
                topLeft = Offset(brPlatformX - 30f, brPlatformY + 12f),
                size = Size(60f, 14f),
                style = Stroke(1.5f)
            )
            GameSprites.drawHero(this, HeroType.EZEKIEL, brPlatformX - 12f, brPlatformY - 10f, true, tickTimer, false, 1f, tickTimer, 0f, 1)
            GameSprites.drawHero(this, HeroType.RAPHAEL, brPlatformX + 12f, brPlatformY - 4f, true, tickTimer, false, 1f, tickTimer, 0f, 0)
        }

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
                WoodGoldBanner("AZ SURVIVOR", "BY ALJAY LEODONES")
            }

            val allSaves by viewModel.allSaveStates.collectAsState()
            var slotToWipe by remember { mutableStateOf<Int?>(null) }

            // Save Slots Manager Frame
            WoodGoldCard(modifier = Modifier.fillMaxWidth()) {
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
                    Text(
                        text = "ACTIVE SLOT: ${viewModel.currentSlotId}",
                        color = Color(0xFF00FFCC),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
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
                                    containerColor = if (isSelected) Color(0xFF261D15) else Color(0xFF140D09)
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
                                                .background(Color.Black, RoundedCornerShape(8.dp))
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

            val isSlotLoaded = saveState != null && saveState.isInitialized

            // Action Buttons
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
