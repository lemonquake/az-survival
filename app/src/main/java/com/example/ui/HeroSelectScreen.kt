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
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HeroSelectScreen(viewModel: GameViewModel, saveState: SaveState?) {
    val characters = HeroType.values()
    var selectedIndex by remember { mutableStateOf(0) }
    val hero = characters[selectedIndex]
    val listState = rememberLazyListState()
    
    val isUnlocked = when (hero) {
        HeroType.AZRIN, HeroType.AZRAEL -> true
        HeroType.EZEKIEL -> saveState?.unlockedPaladin == true
        HeroType.RAPHAEL -> saveState?.unlockedCleric == true
        HeroType.AZAZEL -> saveState?.unlockedAzazel == true
        HeroType.ONNEL -> saveState?.unlockedOnnel == true
        HeroType.GREGGY -> saveState?.unlockedGreggy == true
        HeroType.ALJAY -> saveState?.unlockedAljay == true
    }

    val heroStories = remember {
        mapOf(
            HeroType.AZRIN to "Raised in the Whispering Canopy, Azrin learned to draw her bow to the rhythm of the forest. When the volatile rifts began swallowing the ancient woodlands, she stepped forth to unleash a rain of spectral arrow fire.",
            HeroType.AZRAEL to "Born under a dark moon, Azrael spent her life deciphering void alchemy in the Obsidian Archives. She channels explosive flame rings to incinerate incoming threat waves, looking to unlock the mystery of the rifts.",
            HeroType.EZEKIEL to "A battle-hardened knight of the Sanctuary Order, Ezekiel is a bastion of unbreakable faith. Equipped with a heavy shield and holy hammer, he defends the sanctuary realm against any invading threat.",
            HeroType.RAPHAEL to "As the Sun Warden of the Golden Oasis, Raphael channels blinding sun radiation. His solar recovery tempos heal battle scars quickly, while purging evil forces under cosmic sun beams.",
            HeroType.AZAZEL to "Once a commander in the celestial host, Azazel fell after harnessing the void's gravity to save his realm. He now walks the mortal lands, crushing monsters with cosmic black holes.",
            HeroType.ONNEL to "The high priest of the Sanctuary Guild, Onnel is blessed by celestial entities. When driven to near defeat, divine light shields him, allowing him to fight back with holy hammers.",
            HeroType.GREGGY to "Supreme General of the human vanguard, Greggy leads by commanding celestial recruits. He summons spectral footmen from the higher planes, creating an impenetrable wall of steel.",
            HeroType.ALJAY to "The last heir of the Ether Shogun clan, Aljay channels pure electrical ether through his katana. He fires high-voltage lightning slashes that vaporize anything in their path."
        )
    }

    var selectedTab by remember { mutableStateOf(0) } // 0 = Story, 1 = Skills, 2 = Stats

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
        WoodGoldBanner("Hero Selection", "Explore character types")

        // 1. CAROUSEL OF HERO CARDS
        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp),
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(characters) { idx, charItem ->
                val isSelected = selectedIndex == idx
                val scale by animateFloatAsState(if (isSelected) 1.08f else 0.9f, label = "card_scale")
                val opacity by animateFloatAsState(if (isSelected) 1.0f else 0.5f, label = "card_opacity")
                val itemEmoji = when (charItem) {
                    HeroType.AZRIN -> "🔥"
                    HeroType.AZRAEL -> "🌑"
                    HeroType.EZEKIEL -> "🛡️"
                    HeroType.RAPHAEL -> "✨"
                    HeroType.AZAZEL -> "🌌"
                    HeroType.ONNEL -> "🔨"
                    HeroType.GREGGY -> "👥"
                    HeroType.ALJAY -> "⚡"
                }
                val charUnlocked = when (charItem) {
                    HeroType.AZRIN, HeroType.AZRAEL -> true
                    HeroType.EZEKIEL -> saveState?.unlockedPaladin == true
                    HeroType.RAPHAEL -> saveState?.unlockedCleric == true
                    HeroType.AZAZEL -> saveState?.unlockedAzazel == true
                    HeroType.ONNEL -> saveState?.unlockedOnnel == true
                    HeroType.GREGGY -> saveState?.unlockedGreggy == true
                    HeroType.ALJAY -> saveState?.unlockedAljay == true
                }

                val borderStroke = if (isSelected) {
                    BorderStroke(2.dp, charItem.primaryColor)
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
                        if (!charUnlocked) {
                            Text(text = "🔒", fontSize = 10.sp)
                        }
                    }
                    
                    Box(
                        modifier = Modifier
                            .size(45.dp)
                            .background(Color(0xFF0C0805), shape = RoundedCornerShape(8.dp)),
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
                        Canvas(modifier = Modifier.size(34.dp)) {
                            GameSprites.drawHero(
                                scope = this,
                                heroType = charItem,
                                x = size.width / 2f,
                                y = size.height / 2f - 6f,
                                isFacingLeft = false,
                                walkCycles = ticks,
                                isMoving = isSelected,
                                hpPercent = 1.0f,
                                tickTimer = ticks,
                                attackAnimFactor = 0f,
                                selectedIdleState = 0
                            )
                        }
                    }

                    Text(
                        text = charItem.displayName,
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
        LaunchedEffect(hero) {
            while (true) {
                ticks += 0.05f
                delay(16)
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val center = Offset(w / 2f, h * 0.75f)
                
                // Pedestal Base
                drawOval(
                    color = Color(0x66000000),
                    topLeft = Offset(center.x - 55f, center.y - 10f),
                    size = Size(110f, 25f)
                )
                drawOval(
                    color = Color(0xFF1E140B),
                    topLeft = Offset(center.x - 50f, center.y - 12f),
                    size = Size(100f, 24f)
                )
                drawOval(
                    color = hero.primaryColor.copy(alpha = 0.6f),
                    topLeft = Offset(center.x - 50f, center.y - 12f),
                    size = Size(100f, 24f),
                    style = Stroke(2f)
                )
                
                // Magical Glow Aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(hero.primaryColor.copy(alpha = 0.25f), Color.Transparent),
                        center = center,
                        radius = 80f
                    ),
                    radius = 80f,
                    center = center
                )
            }

            Canvas(modifier = Modifier.size(90.dp)) {
                GameSprites.drawHero(
                    scope = this,
                    heroType = hero,
                    x = size.width / 2f,
                    y = size.height / 2f + 10f,
                    isFacingLeft = false,
                    walkCycles = ticks,
                    isMoving = true,
                    hpPercent = 1.0f,
                    tickTimer = ticks,
                    attackAnimFactor = 0f,
                    selectedIdleState = 0
                )
            }
        }

        // 3. TABBED DETAIL PANEL
        WoodGoldCard(modifier = Modifier.fillMaxWidth().weight(1f), isHighlight = true) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Custom Tab Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF140D09), shape = RoundedCornerShape(8.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("📜 LORE", "⚔️ SKILLS", "📊 STATS").forEachIndexed { tabIdx, tabLabel ->
                        val isTabSelected = selectedTab == tabIdx
                        val tabBg = if (isTabSelected) hero.primaryColor else Color.Transparent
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
                                Text(
                                    text = "THE ${hero.displayName.uppercase()} CHRONICLES",
                                    color = hero.primaryColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = heroStories[hero] ?: "",
                                    color = ImmersiveTextMain,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp,
                                    fontFamily = FontFamily.Serif
                                )
                            }
                        }
                        1 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "SIGNATURE WEAPON: ${hero.signatureWeaponName.uppercase()}",
                                    color = hero.primaryColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = hero.signatureWeaponDesc,
                                    color = ImmersiveTextMain,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                HorizontalDivider(color = ImmersiveBorder, thickness = 0.5.dp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "ACTIVE ABILITY DETAILS",
                                    color = LightGoldColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Signature Skill: Type ${getAbilityElement(hero.activeAbilityId).displayName}",
                                    color = ImmersiveTextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                        }
                        2 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "BASE ATTRIBUTES",
                                    color = hero.primaryColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black
                                )
                                CustomStatBar("Health Points", hero.baseHp, 250f, hero.primaryColor)
                                CustomStatBar("Might Modifier", hero.baseMight * 100f, 200f, Color(0xFFE53935))
                                CustomStatBar("Stamina Speed", hero.baseSpeed, 6f, Color(0xFFFFB300))
                                CustomStatBar("Iron Defense", hero.baseArmor, 8f, Color(0xFF00ACC1))
                                CustomStatBar("Regen Recovery", hero.baseRegen, 3f, Color(0xFF43A047))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 4. SLIDER NAVIGATION & UNLOCK CONTROLS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { selectedIndex = if (selectedIndex > 0) selectedIndex - 1 else characters.size - 1 },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E140B)),
                border = BorderStroke(1.5.dp, ImmersiveBorder),
                modifier = Modifier.weight(1f).height(56.dp)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Prev", tint = ImmersiveTextMain, modifier = Modifier.size(16.dp))
            }

            if (isUnlocked) {
                Button(
                    onClick = {
                        viewModel.selectedHero = hero
                        viewModel.navigateTo(ScreenState.CompanionSelect)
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
                    Text("SELECT HERO", color = Color(0xFF0C0805), fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 0.5.sp)
                }
            } else {
                val purchaseType = when (hero) {
                    HeroType.EZEKIEL -> "ezekiel"
                    HeroType.RAPHAEL -> "raphael"
                    HeroType.AZAZEL -> "azazel"
                    HeroType.ONNEL -> "onnel"
                    HeroType.GREGGY -> "greggy"
                    HeroType.ALJAY -> "aljay"
                    else -> ""
                }
                val levelReached = saveState?.maxLevelReached ?: 1
                val requiredLevel = when (hero) {
                    HeroType.AZAZEL -> 20
                    HeroType.ONNEL -> 40
                    HeroType.GREGGY -> 40
                    HeroType.ALJAY -> 65
                    else -> 1
                }
                val isLevelMet = levelReached >= requiredLevel

                val canAfford = (saveState?.gold ?: 0) >= hero.unlockCost
                if (!isLevelMet && !canAfford) {
                    Button(
                        onClick = { },
                        enabled = false,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1A0F07),
                            disabledContainerColor = Color(0xFF1A0F07)
                        ),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                        border = BorderStroke(1.5.dp, Color.Gray.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(2.2f).height(56.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("LOCKED", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("Reach Level $requiredLevel", color = Color.Red.copy(alpha = 0.8f), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            viewModel.purchaseUpgrade(
                                type = purchaseType,
                                cost = hero.unlockCost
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
                            Text("UNLOCK HERO", color = if (canAfford) ImmersiveTextMain else Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text("${hero.unlockCost} Gold", color = if (canAfford) DeepGoldColor else Color.Gray, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            Button(
                onClick = { selectedIndex = if (selectedIndex < characters.size - 1) selectedIndex + 1 else 0 },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E140B)),
                border = BorderStroke(1.5.dp, ImmersiveBorder),
                modifier = Modifier.weight(1f).height(56.dp)
            ) {
                Icon(Icons.Default.ArrowForward, contentDescription = "Next", tint = ImmersiveTextMain, modifier = Modifier.size(16.dp))
            }
        }
    }
}
