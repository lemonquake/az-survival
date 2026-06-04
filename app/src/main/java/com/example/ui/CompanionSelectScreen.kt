package com.example.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.core.animateFloatAsState
import com.example.model.*
import com.example.data.SaveState
import com.example.viewmodel.GameViewModel
import com.example.model.ScreenState
import kotlinx.coroutines.delay

@Composable
fun CompanionSelectScreen(viewModel: GameViewModel, saveState: SaveState?) {
    val companions = CompanionType.values()
    var selectedIndex by remember { mutableStateOf(0) }
    val comp = companions[selectedIndex]
    val listState = rememberLazyListState()

    val isUnlocked = when (comp) {
        CompanionType.GRIMMY, CompanionType.GOLEM -> true
        CompanionType.FENIX -> saveState?.unlockedFenix == true
        CompanionType.PIXIE -> saveState?.unlockedPixie == true
        CompanionType.PANDA -> saveState?.unlockedPet5 == true
        CompanionType.DRAGONET -> saveState?.unlockedPet6 == true
        CompanionType.FROSTY -> saveState?.unlockedPet7 == true
        CompanionType.VOID_NEKO -> saveState?.unlockedPet8 == true
        CompanionType.CYBER_PUP -> saveState?.unlockedPet9 == true
        CompanionType.GOLD_PIGGY -> saveState?.unlockedPet10 == true
        CompanionType.GOOPY -> saveState?.unlockedPet11 == true
        CompanionType.SHADOW_OWL -> saveState?.unlockedPet12 == true
    }

    var selectedTab by remember { mutableStateOf(0) } // 0 = Details, 1 = Passive Boost, 2 = Level Up

    LaunchedEffect(selectedIndex) {
        listState.animateScrollToItem(selectedIndex)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        WoodGoldBanner("Companion Vault", "Recruit passive supporters")

        // 1. CAROUSEL OF COMPANION CARDS
        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp),
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(companions) { idx, compItem ->
                val isSelected = selectedIndex == idx
                val scale by animateFloatAsState(if (isSelected) 1.08f else 0.9f, label = "comp_scale")
                val opacity by animateFloatAsState(if (isSelected) 1.0f else 0.5f, label = "comp_opacity")
                val itemEmoji = when (compItem) {
                    CompanionType.GRIMMY -> "🐈"
                    CompanionType.GOLEM -> "🤖"
                    CompanionType.FENIX -> "🦅"
                    CompanionType.PIXIE -> "🧚"
                    CompanionType.PANDA -> "🐼"
                    CompanionType.DRAGONET -> "🐉"
                    CompanionType.FROSTY -> "🧊"
                    CompanionType.VOID_NEKO -> "🌌"
                    CompanionType.CYBER_PUP -> "🐕"
                    CompanionType.GOLD_PIGGY -> "🐷"
                    CompanionType.GOOPY -> "🐸"
                    CompanionType.SHADOW_OWL -> "🦉"
                }
                val compUnlocked = when (compItem) {
                    CompanionType.GRIMMY, CompanionType.GOLEM -> true
                    CompanionType.FENIX -> saveState?.unlockedFenix == true
                    CompanionType.PIXIE -> saveState?.unlockedPixie == true
                    CompanionType.PANDA -> saveState?.unlockedPet5 == true
                    CompanionType.DRAGONET -> saveState?.unlockedPet6 == true
                    CompanionType.FROSTY -> saveState?.unlockedPet7 == true
                    CompanionType.VOID_NEKO -> saveState?.unlockedPet8 == true
                    CompanionType.CYBER_PUP -> saveState?.unlockedPet9 == true
                    CompanionType.GOLD_PIGGY -> saveState?.unlockedPet10 == true
                    CompanionType.GOOPY -> saveState?.unlockedPet11 == true
                    CompanionType.SHADOW_OWL -> saveState?.unlockedPet12 == true
                }

                val borderStroke = if (isSelected) {
                    BorderStroke(2.dp, compItem.color)
                } else {
                    BorderStroke(1.dp, ImmersiveBorder)
                }

                Column(
                    modifier = Modifier
                        .graphicsLayer(scaleX = scale, scaleY = scale)
                        .alpha(opacity)
                        .width(95.dp)
                        .fillMaxHeight()
                        .background(
                            brush = if (isSelected) Brush.verticalGradient(listOf(Color(0xFF23170E), Color(0xFF130A05)))
                                    else Brush.verticalGradient(listOf(Color(0xFF1E140B), Color(0xFF0C0805))),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .border(borderStroke, shape = RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedIndex = idx }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = itemEmoji, fontSize = 16.sp)
                        if (!compUnlocked) {
                            Text(text = "🔒", fontSize = 10.sp)
                        }
                    }
                    
                    Box(
                        modifier = Modifier
                            .size(45.dp)
                            .background(Color(0xFF0C0805), shape = RoundedCornerShape(22.5.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        var ticks by remember { mutableStateOf(0f) }
                        LaunchedEffect(isSelected) {
                            if (isSelected) {
                                while (true) {
                                    ticks += 0.05f
                                    delay(16)
                                }
                            }
                        }
                        Canvas(modifier = Modifier.size(32.dp)) {
                            GameSprites.drawCompanion(
                                scope = this,
                                companionType = compItem,
                                x = size.width / 2f,
                                y = size.height / 2f,
                                tickTimer = ticks
                            )
                        }
                    }

                    Text(
                        text = compItem.displayName,
                        color = if (isSelected) LightGoldColor else ImmersiveTextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 2. CENTERPIECE PEDESTAL DISPLAY
        var ticks by remember { mutableStateOf(0f) }
        LaunchedEffect(comp) {
            while (true) {
                ticks += 0.05f
                delay(16)
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val center = Offset(w / 2f, h * 0.7f)
                
                // Pedestal
                drawOval(
                    color = Color(0x66000000),
                    topLeft = Offset(center.x - 50f, center.y - 8f),
                    size = Size(100f, 20f)
                )
                drawOval(
                    color = Color(0xFF1E140B),
                    topLeft = Offset(center.x - 45f, center.y - 10f),
                    size = Size(90f, 20f)
                )
                drawOval(
                    color = comp.color.copy(alpha = 0.6f),
                    topLeft = Offset(center.x - 45f, center.y - 10f),
                    size = Size(90f, 20f),
                    style = Stroke(2f)
                )
            }

            Canvas(modifier = Modifier.size(80.dp)) {
                GameSprites.drawCompanion(
                    scope = this,
                    companionType = comp,
                    x = size.width / 2f,
                    y = size.height / 2f + 5f,
                    tickTimer = ticks
                )
            }
        }

        // 3. COMPANION INFO DETAILS CARD
        WoodGoldCard(modifier = Modifier.fillMaxWidth().weight(1f), isHighlight = true) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Tab Selection
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF140D09), shape = RoundedCornerShape(8.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("📜 DETAILS", "🛡️ PASSIVE BOOST", "🐾 LEVEL UP").forEachIndexed { tabIdx, tabLabel ->
                        val isTabSelected = selectedTab == tabIdx
                        val tabBg = if (isTabSelected) comp.color else Color.Transparent
                        val tabTextColor = if (isTabSelected) Color.White else ImmersiveTextSecondary
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .background(tabBg, shape = RoundedCornerShape(6.dp))
                                .clickable { selectedTab = tabIdx },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tabLabel,
                                color = tabTextColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    when (selectedTab) {
                        0 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = comp.displayName.uppercase(),
                                        color = comp.color,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    val statusText = if (isUnlocked) "ACTIVE SUPPORT" else "LOCKED"
                                    val statusColor = if (isUnlocked) Color(0xFF4CAF50) else Color(0xFFF44336)
                                    Text(
                                        text = statusText,
                                        color = statusColor,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = comp.description,
                                    color = ImmersiveTextMain,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                        1 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "PASSIVE SUPPORT BOOST",
                                    color = DeepGoldColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = comp.passiveDesc,
                                    color = ImmersiveTextMain,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                        2 -> {
                            val petLvl = viewModel.getPetLevel(comp)
                            val petExp = viewModel.getPetExp(comp)
                            val expNeeded = viewModel.getExpNeededForPetLevel(petLvl)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "🐾 COMPANION PROGRESS",
                                    color = DeepGoldColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                if (!isUnlocked) {
                                    Text(
                                        text = "Recruit ${comp.displayName} using Gold to unlock their leveling progress system and gain passive combat support!",
                                        color = ImmersiveTextSecondary,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Level $petLvl Supporter",
                                            color = comp.color,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = "EXP: $petExp / $expNeeded",
                                            color = LightGoldColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    // Experience bar with glowing gradient
                                    val progressFraction = (petExp.toFloat() / expNeeded.toFloat()).coerceIn(0f, 1f)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(14.dp)
                                            .background(Color(0xFF0F0A06), shape = RoundedCornerShape(7.dp))
                                            .border(BorderStroke(1.dp, ImmersiveBorder), shape = RoundedCornerShape(7.dp))
                                            .padding(1.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(progressFraction)
                                                .background(
                                                    brush = Brush.horizontalGradient(
                                                        listOf(Color(0xFF00FF87), Color(0xFF60EFFF))
                                                    ),
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        text = "Level-Scaling Attribute Bonuses:",
                                        color = ImmersiveTextMain,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    val scaledStatsText = when (comp) {
                                        CompanionType.GRIMMY -> "• Current Slit Damage: ${20 + (petLvl - 1) * 10} base DMG (scales +10 per level)\n• Slices nearby foes every 2 seconds."
                                        CompanionType.GOLEM -> "• Current Armor Reinforcement: +${3 + (petLvl - 1)} Defense (scales +1 per level)\n• Slams nearby hostiles backward periodically."
                                        CompanionType.FENIX -> "• Piercing Embers Level Scale: Level $petLvl\n• Shoots multiple fiery trails that pierce enemies."
                                        CompanionType.PIXIE -> "• Magnet Range: +${50 + (petLvl - 1) * 10} range (scales +10 per level)\n• Passive Healing: +${5 + (petLvl - 1) * 2} HP restored every 4s."
                                        CompanionType.PANDA -> "• Active Might Boost: +${15 + (petLvl - 1) * 5}% player damage (scales +5% per level)\n• Spawns protective bamboo particles."
                                        CompanionType.DRAGONET -> "• Homing Fireball Damage: ${30 + (petLvl - 1) * 15} base DMG (scales +15 per level)\n• Periodically shoots fireballs at targets."
                                        CompanionType.FROSTY -> "• Freezing Aura Duration: ${"%.1f".format(1.5 + (petLvl - 1) * 0.3)}s freeze (scales +0.3s per level)\n• Periodically slows and locks nearby foes."
                                        CompanionType.VOID_NEKO -> "• Passive Magnet Range: +${80 + (petLvl - 1) * 20} range (scales +20 per level)\n• Pulls experience gems and gold coins closer."
                                        CompanionType.CYBER_PUP -> "• Shockwave Damage: ${40 + (petLvl - 1) * 15} DMG (scales +15 per level)\n• Shock Stun Duration: ${"%.1f".format(1.2 + (petLvl - 1) * 0.2)}s static stun."
                                        CompanionType.GOLD_PIGGY -> "• Gold Yield Multiplier: +${50 + (petLvl - 1) * 10}% extra gold (scales +10% per level)\n• Piggy Feast Heal: +${3 + (petLvl - 1)} HP every 2s."
                                        CompanionType.GOOPY -> "• Puddle Damage: ${25 + (petLvl - 1) * 10} toxic DMG per tick (scales +10 per level)\n• Drips corrosive poison puddles continuously."
                                        CompanionType.SHADOW_OWL -> "• Shadow Armor Debuff: +${20 + (petLvl - 1) * 5}% DMG Amplification (scales +5% per level)\n• Movement Slow Aura: -25% enemy movement speed."
                                    }

                                    Text(
                                        text = scaledStatsText,
                                        color = ImmersiveTextSecondary,
                                        fontSize = 10.5.sp,
                                        lineHeight = 14.sp
                                    )

                                    Text(
                                        text = "💡 Defeat Bosses during survival stages to earn +1 Pet EXP!",
                                        color = DeepGoldColor,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 4. ACTION CONTROLS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { selectedIndex = if (selectedIndex > 0) selectedIndex - 1 else companions.size - 1 },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E140B)),
                border = BorderStroke(1.5.dp, ImmersiveBorder),
                modifier = Modifier.weight(1f).height(56.dp)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Prev", tint = ImmersiveTextMain, modifier = Modifier.size(16.dp))
            }

            if (isUnlocked) {
                Button(
                    onClick = {
                        viewModel.selectedCompanion = comp
                        val save = viewModel.saveState.value
                        if (save != null && !save.isInitialized) {
                            viewModel.finalizeSlotCreation(viewModel.selectedHero, comp)
                        }
                        viewModel.navigateTo(ScreenState.Town)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(2.2f)
                        .height(56.dp)
                        .background(
                            brush = Brush.horizontalGradient(listOf(Color(0xFF8B6B23), Color(0xFFD4AF37), Color(0xFF8B6B23))),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(BorderStroke(1.5.dp, Color.White.copy(alpha = 0.2f)), shape = RoundedCornerShape(12.dp))
                ) {
                    Text("START SURVIVAL", color = Color(0xFF0C0805), fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 0.5.sp)
                }
            } else {
                val purchaseType = when (comp) {
                    CompanionType.FENIX -> "fenix"
                    CompanionType.PIXIE -> "pixie"
                    CompanionType.PANDA -> "panda"
                    CompanionType.DRAGONET -> "dragonet"
                    CompanionType.FROSTY -> "frosty"
                    CompanionType.VOID_NEKO -> "pet8"
                    CompanionType.CYBER_PUP -> "pet9"
                    CompanionType.GOLD_PIGGY -> "pet10"
                    CompanionType.GOOPY -> "pet11"
                    CompanionType.SHADOW_OWL -> "pet12"
                    else -> ""
                }
                val canAfford = (saveState?.gold ?: 0) >= comp.unlockCost
                Button(
                    onClick = {
                        viewModel.purchaseUpgrade(
                            type = purchaseType,
                            cost = comp.unlockCost
                        )
                    },
                    enabled = canAfford,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1E140B),
                        disabledContainerColor = Color(0xFF150E07)
                    ),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    border = BorderStroke(1.5.dp, if (canAfford) LightGoldColor else Color.Gray.copy(alpha = 0.3f)),
                    modifier = Modifier.weight(2.2f).height(56.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("RECRUIT COMPANION", color = if (canAfford) ImmersiveTextMain else Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("${comp.unlockCost} Gold", color = if (canAfford) DeepGoldColor else Color.Gray, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            Button(
                onClick = { selectedIndex = if (selectedIndex < companions.size - 1) selectedIndex + 1 else 0 },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E140B)),
                border = BorderStroke(1.5.dp, ImmersiveBorder),
                modifier = Modifier.weight(1f).height(56.dp)
            ) {
                Icon(Icons.Default.ArrowForward, contentDescription = "Next", tint = ImmersiveTextMain, modifier = Modifier.size(16.dp))
            }
        }
    }
}
