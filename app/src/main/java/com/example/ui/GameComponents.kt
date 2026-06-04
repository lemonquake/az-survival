package com.example.ui

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.drawBehind
import com.example.model.*
import com.example.data.SaveState
import com.example.data.parseHeroStats
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.parseHeroLevels
import com.example.viewmodel.parsePetLevels
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import kotlinx.coroutines.delay

// Custom design colors
val DarkWoodColor = Color(0xFF0F0A06) // Immersive Obsidian Dark background bg
val MediumWoodColor = Color(0xFF1E140B) // Immersive Warm Mahogany Dark panel background
val DeepGoldColor = Color(0xFFFFD700) // Immersive Brilliant Royal Gold accent
val LightGoldColor = Color(0xFFD4AF37) // Immersive Soft Vintage Gold radiant border
val CrimsonAccentColor = Color(0xFFC62828) // Royal crimson red

val ImmersiveTextMain = Color(0xFFE0D4C3) // Soft warm peach-sandstone text color
val ImmersiveTextSecondary = Color(0xFF8C7B65) // Soft dark sandstone helper text
val ImmersiveGoldDark = Color(0xFFB8860B) // Majestic mustard gold accent
val ImmersiveAccentBg = Color(0xFF2D1B0D) // Gradient top highlights
val ImmersiveBorder = Color(0xFF3E2A19) // Burnished wood border color

// Format timer tick count into mm:ss
fun formatTime(ticks: Long): String {
    val totSec = ticks / 60
    val min = totSec / 60
    val sec = totSec % 60
    return String.format(java.util.Locale.US, "%02d:%02d", min, sec)
}

// Icon mappings for in-game displays
fun getAbilityIcons(id: String): ImageVector {
    return when (id) {
        "arrow_storm" -> Icons.Default.DirectionsRun
        "flame_ring" -> Icons.Default.FlashOn
        "holy_cross" -> Icons.Default.Shield
        "sun_ray" -> Icons.Default.Flare
        "might" -> Icons.Default.DoubleArrow
        "armor" -> Icons.Default.Security
        "speed" -> Icons.Default.Speed
        "regen" -> Icons.Default.FavoriteBorder
        "siphon" -> Icons.Default.WaterDrop
        "greed" -> Icons.Default.AttachMoney
        "growth" -> Icons.Default.TrendingUp
        "haste" -> Icons.Default.WatchLater
        else -> Icons.Default.HelpOutline
    }
}

// Asset image loader with caching utility and green screen removal
@Composable
fun rememberAssetImage(assetName: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(assetName) {
        try {
            context.assets.open(assetName).use { inputStream ->
                val bmp = BitmapFactory.decodeStream(inputStream)
                if (bmp != null) {
                    val isTree = assetName.startsWith("tree") || assetName.contains("tree")
                    val isSouthMap = assetName == "south_map.png"
                    val isGreenScreenPortrait = assetName == "fe guzman.png" || assetName == "gloria.png" || 
                            assetName == "jun.png" || assetName == "melchor.png" || 
                            assetName == "mimi.png" || assetName == "sam.png" || 
                            assetName == "sol.png" || assetName == "tina.png" || 
                            assetName == "tito boy.png"
                    
                    val needsChromaKey = isSouthMap || isTree || isGreenScreenPortrait

                    if (!needsChromaKey) {
                        bmp.asImageBitmap()
                    } else {
                        val mutableBmp = bmp.copy(android.graphics.Bitmap.Config.ARGB_8888, true)
                        val width = mutableBmp.width
                        val height = mutableBmp.height
                        val pixels = IntArray(width * height)
                        mutableBmp.getPixels(pixels, 0, width, 0, 0, width, height)
                        var modified = false
                        for (i in pixels.indices) {
                            val color = pixels[i]
                            val r = (color shr 16) and 0xFF
                            val g = (color shr 8) and 0xFF
                            val b = color and 0xFF
                            
                            if (isSouthMap) {
                                // White/light-grey background chroma key detection for the map
                                if (r > 230 && g > 230 && b > 230) {
                                    pixels[i] = 0x00000000 // Set to transparent
                                    modified = true
                                }
                            } else if (isTree) {
                                // Blue screen chroma key detection for Trees
                                if (b > 110 && b > r * 1.35f && b > g * 1.35f) {
                                    pixels[i] = 0x00000000 // Set to transparent
                                    modified = true
                                }
                            } else {
                                // Bright green chroma key detection for green-screen portraits
                                if (g > 110 && g > r * 1.35f && g > b * 1.35f) {
                                    pixels[i] = 0x00000000 // Set to transparent
                                    modified = true
                                }
                            }
                        }
                        if (modified) {
                            mutableBmp.setPixels(pixels, 0, width, 0, 0, width, height)
                        }
                        mutableBmp.asImageBitmap()
                    }
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            null
        }
    }
}

// Bouncy click animation modifier
@Composable
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioHighBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bouncy_click"
    )
    return this
        .graphicsLayer(scaleX = scale, scaleY = scale)
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.changes.any { it.pressed }) {
                        isPressed = true
                    } else if (event.changes.any { !it.pressed }) {
                        if (isPressed) {
                            onClick()
                        }
                        isPressed = false
                    }
                }
            }
        }
}

@Composable
fun WoodGoldCard(
    modifier: Modifier = Modifier,
    isHighlight: Boolean = false,
    containerColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderColor = if (isHighlight) LightGoldColor else ImmersiveBorder
    val borderWidth = if (isHighlight) 2.dp else 1.5.dp
    val bgModifier = if (containerColor != null) {
        Modifier.background(containerColor, shape = RoundedCornerShape(24.dp))
    } else {
        Modifier.background(
            brush = Brush.verticalGradient(listOf(MediumWoodColor, Color(0xFF0C0805))),
            shape = RoundedCornerShape(24.dp)
        )
    }
    Column(
        modifier = modifier
            .then(bgModifier)
            .border(
                border = BorderStroke(borderWidth, borderColor),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(18.dp)
    ) {
        content()
    }
}

@Composable
fun WoodGoldBanner(
    title: String,
    subtitle: String = ""
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.horizontalGradient(listOf(Color(0xFF0C0805), Color(0xFF1E140B), Color(0xFF0C0805))),
                shape = RoundedCornerShape(16.dp)
            )
            .border(1.5.dp, ImmersiveBorder, shape = RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp, horizontal = 18.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title.uppercase(),
                color = DeepGoldColor,
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Serif,
                textAlign = TextAlign.Center,
                letterSpacing = 2.sp,
                style = TextStyle(
                    shadow = Shadow(
                        color = DeepGoldColor.copy(alpha = 0.4f),
                        blurRadius = 10f,
                        offset = Offset(0f, 0f)
                    )
                )
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle.uppercase(),
                    color = ImmersiveTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
fun CustomStatBar(label: String, value: Float, max: Float, color: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = ImmersiveTextMain, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            val valStr = if (label.contains("Might")) "${value.toInt()}%" else String.format(java.util.Locale.US, "%.1f", value)
            Text(valStr, color = LightGoldColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(Color.Black.copy(0.6f), shape = RoundedCornerShape(3.dp))
        ) {
            val progress = (value / max).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .background(color, shape = RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
fun StatSliderMetric(
    label: String,
    value: Float,
    maxVal: Float,
    color: Color
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = ImmersiveTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("${value.toInt()}/${maxVal.toInt()}", color = ImmersiveTextMain, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (value / maxVal).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = Color(0xFF0C0805)
        )
    }
}

@Composable
fun DamageMatrixTable() {
    val elements = DamageElement.values()
    val armors = ArmorType.values()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF15100B), RoundedCornerShape(8.dp))
            .border(1.dp, DeepGoldColor.copy(0.2f), RoundedCornerShape(8.dp))
            .padding(8.dp)
    ) {
        val horizontalScrollState = rememberScrollState()
        val verticalScrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(verticalScrollState)
                .horizontalScroll(horizontalScrollState)
        ) {
            // Header Row (Armor Types)
            Row(modifier = Modifier.padding(bottom = 6.dp)) {
                Box(
                    modifier = Modifier
                        .width(100.dp)
                        .height(36.dp)
                        .background(Color(0xFF231A12))
                        .border(0.5.dp, DeepGoldColor.copy(0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Elem \\ Armor", color = LightGoldColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }

                armors.forEach { armor ->
                    Box(
                        modifier = Modifier
                            .width(85.dp)
                            .height(36.dp)
                            .background(Color(0xFF231A12))
                            .border(0.5.dp, DeepGoldColor.copy(0.3f))
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = armor.displayName,
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }

            // Data Rows
            elements.forEach { element ->
                Row {
                    val emoji = when (element) {
                        DamageElement.PHYSICAL -> "🗡️"
                        DamageElement.FIRE -> "🔥"
                        DamageElement.ICE -> "❄️"
                        DamageElement.LIGHTNING -> "⚡"
                        DamageElement.WATER -> "💧"
                        DamageElement.WIND -> "🌪️"
                        DamageElement.EARTH -> "⛰️"
                        DamageElement.LIGHT -> "✨"
                        DamageElement.DARK -> "🔮"
                        DamageElement.POISON -> "🧪"
                    }
                    Box(
                        modifier = Modifier
                            .width(100.dp)
                            .height(32.dp)
                            .background(Color(0xFF2A1F16))
                            .border(0.5.dp, DeepGoldColor.copy(0.3f))
                            .padding(start = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(emoji, fontSize = 10.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(element.displayName, color = Color(element.colorHex), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    armors.forEach { armor ->
                        val mult = DamageSystem.getMultiplier(element, armor)
                        val bgColor = when {
                            mult > 1.25f -> Color(0x334CAF50)
                            mult < 0.8f -> Color(0x33F44336)
                            else -> Color(0x1FCCCCCC)
                        }
                        val textColor = when {
                            mult > 1.25f -> Color(0xFF81C784)
                            mult < 0.8f -> Color(0xFFE57373)
                            else -> Color.White
                        }
                        Box(
                            modifier = Modifier
                                .width(85.dp)
                                .height(32.dp)
                                .background(bgColor)
                                .border(0.5.dp, DeepGoldColor.copy(0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "x${String.format(java.util.Locale.US, "%.1f", mult)}",
                                color = textColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

data class DynamicAchievement(
    val id: String,
    val title: String,
    val description: String,
    val checkUnlocked: (SaveState) -> Boolean,
    val getProgress: (SaveState) -> Pair<Int, Int> // (current, target)
)

@Composable
fun CharacterUiOverlay(viewModel: GameViewModel, onDismiss: () -> Unit) {
    val saveState by viewModel.saveState.collectAsStateWithLifecycle()
    var selectedSlotForEquip by remember { mutableStateOf<String?>(null) }

    val achievementsList = remember {
        listOf(
            DynamicAchievement(
                id = "malasugue_founder",
                title = "Malasugue Founder",
                description = "Enter the sanctuary town for the first time.",
                checkUnlocked = { it.isInitialized },
                getProgress = { if (it.isInitialized) 1 to 1 else 0 to 1 }
            ),
            DynamicAchievement(
                id = "combat_ready",
                title = "Combat Ready",
                description = "Start your survival run at least once.",
                checkUnlocked = { it.maxLevelReached > 1 || it.hasActiveRun },
                getProgress = { if (it.maxLevelReached > 1 || it.hasActiveRun) 1 to 1 else 0 to 1 }
            ),
            DynamicAchievement(
                id = "gold_pocket",
                title = "Gold Pocket",
                description = "Amass 1,000 gold in your vault.",
                checkUnlocked = { it.gold >= 1000 },
                getProgress = { it.gold to 1000 }
            ),
            DynamicAchievement(
                id = "gold_fortune",
                title = "Gold Fortune",
                description = "Amass 5,000 gold in your vault.",
                checkUnlocked = { it.gold >= 5000 },
                getProgress = { it.gold to 5000 }
            ),
            DynamicAchievement(
                id = "treasure_baron",
                title = "Treasure Baron",
                description = "Amass 15,000 gold in your vault.",
                checkUnlocked = { it.gold >= 15000 },
                getProgress = { it.gold to 15000 }
            ),
            DynamicAchievement(
                id = "midas_emperor",
                title = "Midas Emperor",
                description = "Amass 50,000 gold in your vault.",
                checkUnlocked = { it.gold >= 50000 },
                getProgress = { it.gold to 50000 }
            ),
            DynamicAchievement(
                id = "rookie_survivor",
                title = "Rookie Survivor",
                description = "Reach level 10 on a survival run.",
                checkUnlocked = { it.maxLevelReached >= 10 },
                getProgress = { it.maxLevelReached to 10 }
            ),
            DynamicAchievement(
                id = "hardened_veteran",
                title = "Hardened Veteran",
                description = "Reach level 25 on a survival run.",
                checkUnlocked = { it.maxLevelReached >= 25 },
                getProgress = { it.maxLevelReached to 25 }
            ),
            DynamicAchievement(
                id = "apex_ascendant",
                title = "Apex Ascendant",
                description = "Reach level 50 on a survival run.",
                checkUnlocked = { it.maxLevelReached >= 50 },
                getProgress = { it.maxLevelReached to 50 }
            ),
            DynamicAchievement(
                id = "tavern_recruit",
                title = "Tavern Recruit",
                description = "Unlock at least 1 premium Hero.",
                checkUnlocked = { it.unlockedPaladin || it.unlockedCleric || it.unlockedAzazel || it.unlockedOnnel || it.unlockedGreggy || it.unlockedAljay },
                getProgress = {
                    val count = listOf(it.unlockedPaladin, it.unlockedCleric, it.unlockedAzazel, it.unlockedOnnel, it.unlockedGreggy, it.unlockedAljay).count { b -> b }
                    count to 1
                }
            ),
            DynamicAchievement(
                id = "hero_legend",
                title = "Hero Legend",
                description = "Unlock 4 premium Heroes.",
                checkUnlocked = {
                    val count = listOf(it.unlockedPaladin, it.unlockedCleric, it.unlockedAzazel, it.unlockedOnnel, it.unlockedGreggy, it.unlockedAljay).count { b -> b }
                    count >= 4
                },
                getProgress = {
                    val count = listOf(it.unlockedPaladin, it.unlockedCleric, it.unlockedAzazel, it.unlockedOnnel, it.unlockedGreggy, it.unlockedAljay).count { b -> b }
                    count to 4
                }
            ),
            DynamicAchievement(
                id = "slayer_syndicate",
                title = "Slayer Syndicate",
                description = "Unlock all 8 playable Heroes.",
                checkUnlocked = {
                    it.unlockedPaladin && it.unlockedCleric && it.unlockedAzazel && it.unlockedOnnel && it.unlockedGreggy && it.unlockedAljay
                },
                getProgress = {
                    val count = 2 + listOf(it.unlockedPaladin, it.unlockedCleric, it.unlockedAzazel, it.unlockedOnnel, it.unlockedGreggy, it.unlockedAljay).count { b -> b }
                    count to 8
                }
            ),
            DynamicAchievement(
                id = "comrade_arms",
                title = "Comrade in Arms",
                description = "Unlock at least 1 premium Companion.",
                checkUnlocked = { it.unlockedFenix || it.unlockedPixie || it.unlockedPet5 || it.unlockedPet6 || it.unlockedPet7 || it.unlockedPet8 || it.unlockedPet9 || it.unlockedPet10 || it.unlockedPet11 || it.unlockedPet12 },
                getProgress = {
                    val count = listOf(it.unlockedFenix, it.unlockedPixie, it.unlockedPet5, it.unlockedPet6, it.unlockedPet7, it.unlockedPet8, it.unlockedPet9, it.unlockedPet10, it.unlockedPet11, it.unlockedPet12).count { b -> b }
                    count to 1
                }
            ),
            DynamicAchievement(
                id = "menagerie_guardian",
                title = "Menagerie Guardian",
                description = "Unlock 5 Companions.",
                checkUnlocked = {
                    val count = 2 + listOf(it.unlockedFenix, it.unlockedPixie, it.unlockedPet5, it.unlockedPet6, it.unlockedPet7, it.unlockedPet8, it.unlockedPet9, it.unlockedPet10, it.unlockedPet11, it.unlockedPet12).count { b -> b }
                    count >= 5
                },
                getProgress = {
                    val count = 2 + listOf(it.unlockedFenix, it.unlockedPixie, it.unlockedPet5, it.unlockedPet6, it.unlockedPet7, it.unlockedPet8, it.unlockedPet9, it.unlockedPet10, it.unlockedPet11, it.unlockedPet12).count { b -> b }
                    count to 5
                }
            ),
            DynamicAchievement(
                id = "bestial_shepherd",
                title = "Bestial Shepherd",
                description = "Unlock all 12 Companions.",
                checkUnlocked = {
                    it.unlockedFenix && it.unlockedPixie && it.unlockedPet5 && it.unlockedPet6 && it.unlockedPet7 && it.unlockedPet8 && it.unlockedPet9 && it.unlockedPet10 && it.unlockedPet11 && it.unlockedPet12
                },
                getProgress = {
                    val count = 2 + listOf(it.unlockedFenix, it.unlockedPixie, it.unlockedPet5, it.unlockedPet6, it.unlockedPet7, it.unlockedPet8, it.unlockedPet9, it.unlockedPet10, it.unlockedPet11, it.unlockedPet12).count { b -> b }
                    count to 12
                }
            ),
            DynamicAchievement(
                id = "stat_initiate",
                title = "Stat Initiate",
                description = "Upgrade any core stat to level 3.",
                checkUnlocked = {
                    val maxStat = listOf(it.statHP, it.statMp, it.statMovespeed, it.statAttackSpeed, it.statStrength, it.statAgility, it.statIntelligence, it.statWisdom, it.statLuck, it.statDexterity).maxOrNull() ?: 0
                    maxStat >= 3
                },
                getProgress = {
                    val maxStat = listOf(it.statHP, it.statMp, it.statMovespeed, it.statAttackSpeed, it.statStrength, it.statAgility, it.statIntelligence, it.statWisdom, it.statLuck, it.statDexterity).maxOrNull() ?: 0
                    maxStat to 3
                }
            ),
            DynamicAchievement(
                id = "paragon_power",
                title = "Paragon Power",
                description = "Upgrade any core stat to level 5.",
                checkUnlocked = {
                    val maxStat = listOf(it.statHP, it.statMp, it.statMovespeed, it.statAttackSpeed, it.statStrength, it.statAgility, it.statIntelligence, it.statWisdom, it.statLuck, it.statDexterity).maxOrNull() ?: 0
                    maxStat >= 5
                },
                getProgress = {
                    val maxStat = listOf(it.statHP, it.statMp, it.statMovespeed, it.statAttackSpeed, it.statStrength, it.statAgility, it.statIntelligence, it.statWisdom, it.statLuck, it.statDexterity).maxOrNull() ?: 0
                    maxStat to 5
                }
            ),
            DynamicAchievement(
                id = "limit_breaker",
                title = "Limit Breaker",
                description = "Upgrade town level to level 3.",
                checkUnlocked = { it.townLevel >= 3 },
                getProgress = { it.townLevel to 3 }
            ),
            DynamicAchievement(
                id = "metropolis_architect",
                title = "Metropolis Architect",
                description = "Upgrade town level to level 5.",
                checkUnlocked = { it.townLevel >= 5 },
                getProgress = { it.townLevel to 5 }
            ),
            DynamicAchievement(
                id = "gearing_up",
                title = "Gearing Up",
                description = "Equip your first piece of gear.",
                checkUnlocked = {
                    it.equippedWeapon.isNotEmpty() || it.equippedArmor.isNotEmpty() || it.equippedHeadgear.isNotEmpty() || it.equippedGauntlets.isNotEmpty() || it.equippedBoots.isNotEmpty() || it.equippedAccessory.isNotEmpty()
                },
                getProgress = {
                    val count = listOf(it.equippedWeapon, it.equippedArmor, it.equippedHeadgear, it.equippedGauntlets, it.equippedBoots, it.equippedAccessory).count { str -> str.isNotEmpty() }
                    count to 1
                }
            ),
            DynamicAchievement(
                id = "full_arsenal",
                title = "Full Arsenal",
                description = "Equip items in all 6 inventory slots.",
                checkUnlocked = {
                    it.equippedWeapon.isNotEmpty() && it.equippedArmor.isNotEmpty() && it.equippedHeadgear.isNotEmpty() && it.equippedGauntlets.isNotEmpty() && it.equippedBoots.isNotEmpty() && it.equippedAccessory.isNotEmpty()
                },
                getProgress = {
                    val count = listOf(it.equippedWeapon, it.equippedArmor, it.equippedHeadgear, it.equippedGauntlets, it.equippedBoots, it.equippedAccessory).count { str -> str.isNotEmpty() }
                    count to 6
                }
            ),
            DynamicAchievement(
                id = "monster_scholar",
                title = "Monster Scholar",
                description = "Encounter at least 5 different monster species.",
                checkUnlocked = {
                    val list = it.encounteredMonsters.split(",").filter { s -> s.isNotEmpty() }
                    list.size >= 5
                },
                getProgress = {
                    val list = it.encounteredMonsters.split(",").filter { s -> s.isNotEmpty() }
                    list.size to 5
                }
            ),
            DynamicAchievement(
                id = "lethal_bestiary",
                title = "Lethal Bestiary",
                description = "Encounter at least 15 different monster species.",
                checkUnlocked = {
                    val list = it.encounteredMonsters.split(",").filter { s -> s.isNotEmpty() }
                    list.size >= 15
                },
                getProgress = {
                    val list = it.encounteredMonsters.split(",").filter { s -> s.isNotEmpty() }
                    list.size to 15
                }
            ),
            DynamicAchievement(
                id = "torment_explorer",
                title = "Torment Explorer",
                description = "Increase Torment Portal level to 2 or higher.",
                checkUnlocked = { it.portalTormentLevel >= 2 },
                getProgress = { it.portalTormentLevel to 2 }
            ),
            DynamicAchievement(
                id = "torment_conqueror",
                title = "Torment Conqueror",
                description = "Increase Torment Portal level to 5.",
                checkUnlocked = { it.portalTormentLevel >= 5 },
                getProgress = { it.portalTormentLevel to 5 }
            )
        )
    }

    androidx.compose.animation.AnimatedVisibility(
        visible = viewModel.showCharacterUi,
        enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(250)) + slideInVertically(
            animationSpec = androidx.compose.animation.core.spring(
                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioHighBouncy,
                stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
            ),
            initialOffsetY = { -it / 2 }
        ),
        exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(200)) + slideOutVertically(
            targetOffsetY = { -it / 2 }
        ),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFA0C0805))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            WoodGoldCard(
                modifier = Modifier
                    .fillMaxWidth(0.98f)
                    .fillMaxHeight(0.92f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "HERO JOURNAL & TACTICS",
                            color = DeepGoldColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Serif
                        )
                        Text(
                            text = "MANAGE GEAR, COMPANIONS, HEROES, AND MILESTONES",
                            color = ImmersiveTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Box(
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(DeepGoldColor.copy(alpha = 0.3f))
                        )
                    }

                    // Redesigned Horizontal Scrollable Tab Selector Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "👤 CHARACTER", 
                            "⚔️ HERO", 
                            "👥 SWITCH HERO", 
                            "🐾 PET/COMPANION", 
                            "🧰 INVENTORY", 
                            "🏆 ACHIEVEMENTS",
                            "👤 PLAYER"
                        ).forEachIndexed { index, title ->
                            val selected = viewModel.characterUiActiveTab == index
                            Button(
                                onClick = { viewModel.characterUiActiveTab = index },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) Color(0xFF8B6B23) else Color(0xFF231A12)
                                ),
                                border = BorderStroke(1.dp, if (selected) LightGoldColor else DeepGoldColor.copy(alpha = 0.3f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(36.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = title,
                                    color = if (selected) Color(0xFF0C0805) else Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Content Box
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        when (viewModel.characterUiActiveTab) {
                            0 -> {
                                var showDamageMatrix by remember { mutableStateOf(false) }
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = "HERO & COMPANION SUMMARY",
                                            color = LightGoldColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color(0x33000000), RoundedCornerShape(8.dp))
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = viewModel.selectedHero.displayName,
                                                    color = Color.White,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "Deployed Champion • Level ${viewModel.playerLevel}",
                                                    color = ImmersiveTextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .background(DeepGoldColor.copy(0.12f), RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "MIGHT: x${String.format(java.util.Locale.US, "%.2f", viewModel.currentMight)}",
                                                    color = DeepGoldColor,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                        }

                                        if (viewModel.selectedCompanion != null) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(Color(0x184CAF50), RoundedCornerShape(8.dp))
                                                    .padding(10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(
                                                        text = "🐾 ${viewModel.selectedCompanion.displayName}",
                                                        color = Color(0xFFA5D6A7),
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "Level ${viewModel.getPetLevel(viewModel.selectedCompanion)} Supporter Assistant",
                                                        color = ImmersiveTextSecondary,
                                                        fontSize = 11.sp
                                                    )
                                                }
                                                Text(
                                                    text = "ACTIVE",
                                                    color = Color(0xFF81C784),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                        }
                                    }

                                    Column {
                                        Text(
                                            text = "CORE PERFORMANCE STATS",
                                            color = LightGoldColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))

                                        val statsList = listOf(
                                            Triple("❤️ HP", "${viewModel.playerHp.toInt()} / ${viewModel.playerMaxHp.toInt()}", "Level ${saveState?.statHP ?: 0}"),
                                            Triple("💧 MP", "${viewModel.playerMp.toInt()} / ${viewModel.playerMaxMp.toInt()}", "Level ${saveState?.statMp ?: 0}"),
                                            Triple("👟 Movespeed", "${String.format(java.util.Locale.US, "%.1f", viewModel.currentSpeed)} speed", "Level ${saveState?.statMovespeed ?: 0}"),
                                            Triple("⌛ Attack speed", "Cooldown: ${String.format(java.util.Locale.US, "%.0f", (1f - (viewModel.saveState.value?.statAttackSpeed ?: 0).times(0.04f).coerceIn(0f, 0.2f))*100)}%", "Level ${saveState?.statAttackSpeed ?: 0}"),
                                            Triple("💪 Strength", "Might: x${String.format(java.util.Locale.US, "%.2f", viewModel.currentMight)}", "Level ${saveState?.statStrength ?: 0}"),
                                            Triple("⚡ Agility", "Dodge/Crit active", "Level ${saveState?.statAgility ?: 0}"),
                                            Triple("🔮 Intelligence", "Spell DMG: x${String.format(java.util.Locale.US, "%.2f", viewModel.currentIntelligence)}", "Level ${saveState?.statIntelligence ?: 0}"),
                                            Triple("🌱 Wisdom", "Regen: +${String.format(java.util.Locale.US, "%.1f", viewModel.currentRegen)}/s", "Level ${saveState?.statWisdom ?: 0}"),
                                            Triple("🍀 Luck", "Evasion: ${String.format(java.util.Locale.US, "%.0f", (saveState?.statLuck?.times(4f) ?: 0f) + (saveState?.statAgility?.times(1f) ?: 0f))}%", "Level ${saveState?.statLuck ?: 0}"),
                                            Triple("🎯 Dexterity", "Magnet: +${saveState?.statDexterity?.times(20) ?: 0}dp", "Level ${saveState?.statDexterity ?: 0}")
                                        )

                                        statsList.forEach { (label, value, levelStr) ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 2.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(label, color = ImmersiveTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Text(value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                                    Text(levelStr, color = DeepGoldColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    // Expandable Damage Matrix
                                    Column {
                                        Button(
                                            onClick = { showDamageMatrix = !showDamageMatrix },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF231A12)),
                                            border = BorderStroke(1.dp, DeepGoldColor.copy(alpha = 0.4f)),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth().height(36.dp)
                                        ) {
                                            Text(
                                                text = if (showDamageMatrix) "HIDE ELEMENTAL MULTIPLIERS 🔼" else "VIEW ELEMENTAL MULTIPLIERS 🔽",
                                                color = LightGoldColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        if (showDamageMatrix) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Box(modifier = Modifier.fillMaxWidth().height(250.dp)) {
                                                DamageMatrixTable()
                                            }
                                        }
                                    }
                                }
                            }
                            1 -> {
                                HeroUltimatesTabContent(viewModel, saveState)
                            }
                            2 -> {
                                val allSaves by viewModel.allSaveStates.collectAsState()
                                val isInTown = viewModel.screenState == ScreenState.Town || viewModel.screenState == ScreenState.Marketplace || viewModel.screenState == ScreenState.LeodonesResidence
                                var slotToWipeInOverlay by remember { mutableStateOf<Int?>(null) }

                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!isInTown) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color(0xFF5A1E1E), RoundedCornerShape(8.dp))
                                                .border(1.dp, Color.Red, RoundedCornerShape(8.dp))
                                                .padding(10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "⚠️ CANNOT SWITCH ACTIVE HERO OR SAVE SLOTS DURING A BATTLE RUN! GO BACK TO TOWN TO SWITCH PROGRESS.",
                                                color = Color.White,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    } else {
                                        // 1. ACTIVE HERO TAVERN SELECTION / SHOP
                                        Text(
                                            text = "👥 DEPLOY ACTIVE HERO (IN TOWN)",
                                            color = LightGoldColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.5.sp,
                                            modifier = Modifier.padding(bottom = 2.dp)
                                        )

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState())
                                                .padding(bottom = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            HeroType.values().forEach { heroItem ->
                                                val isActive = viewModel.selectedHero == heroItem
                                                val isUnlocked = when (heroItem) {
                                                    HeroType.AZRIN, HeroType.AZRAEL -> true
                                                    HeroType.EZEKIEL -> saveState?.unlockedPaladin == true
                                                    HeroType.RAPHAEL -> saveState?.unlockedCleric == true
                                                    HeroType.AZAZEL -> saveState?.unlockedAzazel == true
                                                    HeroType.ONNEL -> saveState?.unlockedOnnel == true
                                                    HeroType.GREGGY -> saveState?.unlockedGreggy == true
                                                    HeroType.ALJAY -> saveState?.unlockedAljay == true
                                                }
                                                val requiredLevel = when (heroItem) {
                                                    HeroType.AZAZEL -> 20
                                                    HeroType.ONNEL -> 40
                                                    HeroType.GREGGY -> 40
                                                    HeroType.ALJAY -> 65
                                                    else -> 1
                                                }
                                                val levelReached = saveState?.maxLevelReached ?: 1
                                                val isLevelMet = levelReached >= requiredLevel
                                                val canAfford = (saveState?.gold ?: 0) >= heroItem.unlockCost

                                                Column(
                                                    modifier = Modifier
                                                        .width(110.dp)
                                                        .background(
                                                            color = if (isActive) Color(0xFF261D15) else Color(0xFF140D09),
                                                            shape = RoundedCornerShape(10.dp)
                                                        )
                                                        .border(
                                                            width = if (isActive) 1.5.dp else 1.dp,
                                                            color = if (isActive) LightGoldColor else ImmersiveBorder.copy(alpha = 0.5f),
                                                            shape = RoundedCornerShape(10.dp)
                                                        )
                                                        .padding(8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    // Thumbnail Image
                                                    val imgName = "${heroItem.name.lowercase()}.png"
                                                    val bitmap = rememberAssetImage(imgName)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(45.dp)
                                                            .background(Color.Black, RoundedCornerShape(6.dp))
                                                            .border(1.dp, if (isActive) LightGoldColor else Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(6.dp)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (bitmap != null) {
                                                            Image(
                                                                bitmap = bitmap,
                                                                contentDescription = heroItem.displayName,
                                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)),
                                                                contentScale = ContentScale.Crop
                                                            )
                                                        } else {
                                                            Text("👤", fontSize = 18.sp)
                                                        }
                                                    }

                                                    Text(
                                                        text = heroItem.displayName.uppercase(),
                                                        color = if (isActive) Color.White else ImmersiveTextMain,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        textAlign = TextAlign.Center
                                                    )

                                                    if (isActive) {
                                                        Button(
                                                            onClick = {},
                                                            enabled = false,
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = Color(0xFF1E5230),
                                                                disabledContainerColor = Color(0x331E5230)
                                                            ),
                                                            shape = RoundedCornerShape(6.dp),
                                                            modifier = Modifier.fillMaxWidth().height(24.dp),
                                                            contentPadding = PaddingValues(0.dp)
                                                        ) {
                                                            Text("ACTIVE", color = Color(0xFF81C784), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    } else if (isUnlocked) {
                                                        Button(
                                                            onClick = {
                                                                viewModel.selectedHero = heroItem
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B6B23)),
                                                            shape = RoundedCornerShape(6.dp),
                                                            modifier = Modifier.fillMaxWidth().height(24.dp),
                                                            contentPadding = PaddingValues(0.dp)
                                                        ) {
                                                            Text("DEPLOY", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    } else {
                                                        // locked
                                                        if (!isLevelMet && !canAfford) {
                                                            // level lock
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(24.dp)
                                                                    .background(Color(0xFF1A0F07), RoundedCornerShape(6.dp))
                                                                    .border(1.dp, Color.Red.copy(0.4f), RoundedCornerShape(6.dp)),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Text("LV$requiredLevel 🔒", color = Color.Red, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                        } else {
                                                            val purchaseType = when (heroItem) {
                                                                HeroType.EZEKIEL -> "ezekiel"
                                                                HeroType.RAPHAEL -> "raphael"
                                                                HeroType.AZAZEL -> "azazel"
                                                                HeroType.ONNEL -> "onnel"
                                                                HeroType.GREGGY -> "greggy"
                                                                HeroType.ALJAY -> "aljay"
                                                                else -> ""
                                                            }
                                                            Button(
                                                                onClick = {
                                                                    viewModel.purchaseUpgrade(purchaseType, heroItem.unlockCost)
                                                                },
                                                                enabled = canAfford,
                                                                colors = ButtonDefaults.buttonColors(
                                                                    containerColor = Color(0xFF3E2723),
                                                                    disabledContainerColor = Color(0xFF1A0F07)
                                                                ),
                                                                shape = RoundedCornerShape(6.dp),
                                                                modifier = Modifier.fillMaxWidth().height(24.dp),
                                                                contentPadding = PaddingValues(0.dp)
                                                            ) {
                                                                Text(
                                                                    text = "${heroItem.unlockCost}G 🪙",
                                                                    color = if (canAfford) DeepGoldColor else Color.Gray,
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = ImmersiveBorder.copy(alpha = 0.3f), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))

                                        // 2. SAVE SLOTS LIST
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color(0xFF1E3524), RoundedCornerShape(8.dp))
                                                .border(1.dp, Color(0xFF4CAF50), RoundedCornerShape(8.dp))
                                                .padding(10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "👤 SELECT A HERO SAVE SLOT BELOW TO SEAMLESSLY SWITCH PROGRESS",
                                                color = Color.White,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }

                                    if (allSaves.isEmpty()) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().height(150.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(color = LightGoldColor)
                                        }
                                    } else {
                                        allSaves.forEach { slotState ->
                                            val isSelected = viewModel.currentSlotId == slotState.id
                                            val isInitialized = slotState.isInitialized

                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        color = if (isSelected) Color(0xFF261D15) else Color(0xFF140D09),
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .border(
                                                        width = if (isSelected) 1.5.dp else 1.dp,
                                                        color = if (isSelected) LightGoldColor else ImmersiveBorder.copy(alpha = 0.5f),
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable(enabled = isInTown) {
                                                        if (isInitialized) {
                                                            viewModel.loadSlot(slotState.id)
                                                        } else {
                                                            viewModel.loadSlot(slotState.id)
                                                            viewModel.navigateTo(ScreenState.HeroSelect)
                                                            onDismiss()
                                                        }
                                                    }
                                                    .padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                if (!isInitialized) {
                                                    // Empty Slot UI
                                                    Box(
                                                        modifier = Modifier
                                                            .size(40.dp)
                                                            .background(Color.Black.copy(0.4f), RoundedCornerShape(6.dp))
                                                            .border(1.dp, Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(6.dp)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text("➕", fontSize = 14.sp, color = Color.Gray)
                                                    }

                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "EMPTY SAVE SLOT ${slotState.id}",
                                                            color = Color.Gray,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Black
                                                        )
                                                        Text(
                                                            text = "Tap to create new character",
                                                            color = ImmersiveTextSecondary.copy(alpha = 0.7f),
                                                            fontSize = 9.sp
                                                        )
                                                    }
                                                } else {
                                                    // Initialized Slot UI
                                                    val heroType = try { HeroType.valueOf(slotState.runHero) } catch(e: Exception) { HeroType.AZRIN }
                                                    val imgName = "${heroType.name.lowercase()}.png"
                                                    val bitmap = rememberAssetImage(imgName)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(40.dp)
                                                            .background(Color.Black, RoundedCornerShape(6.dp))
                                                            .border(1.dp, LightGoldColor, RoundedCornerShape(6.dp))
                                                            .padding(1.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        if (bitmap != null) {
                                                            Image(
                                                                bitmap = bitmap,
                                                                contentDescription = heroType.displayName,
                                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)),
                                                                contentScale = ContentScale.Crop
                                                            )
                                                        } else {
                                                            Text("👤", fontSize = 16.sp)
                                                        }
                                                    }

                                                    // Hero Name & Status Info
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Text(
                                                                text = "SLOT ${slotState.id}: ${heroType.displayName.uppercase()}",
                                                                color = Color.White,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Black
                                                            )
                                                            if (isSelected) {
                                                                Text(
                                                                    text = "• ACTIVE",
                                                                    color = Color(0xFF4CAF50),
                                                                    fontSize = 8.sp,
                                                                    fontWeight = FontWeight.Black
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = if (slotState.hasActiveRun) "Floor ${slotState.runStageLevel} (Running) | Gold: ${slotState.gold}" else "Ready in Town | Gold: ${slotState.gold}",
                                                            color = ImmersiveTextSecondary,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }

                                                    // Wipe Slot Button (only in Town)
                                                    if (isInTown) {
                                                        IconButton(
                                                            onClick = { slotToWipeInOverlay = slotState.id },
                                                            modifier = Modifier.size(24.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Delete,
                                                                contentDescription = "Wipe Save",
                                                                tint = Color.Red.copy(0.8f),
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (slotToWipeInOverlay != null) {
                                    val targetSlotId = slotToWipeInOverlay!!
                                    val isWipingActive = targetSlotId == viewModel.currentSlotId
                                    AlertDialog(
                                        onDismissRequest = { slotToWipeInOverlay = null },
                                        title = { Text("RESET ADVENTURE SLOT?", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                                        text = {
                                            Text(
                                                "Are you sure you want to reset all save progress for Slot $targetSlotId? This will completely wipe your levels, gold, stats, purchased equipment, unlocked heroes/companions, and active run state.",
                                                color = ImmersiveTextMain,
                                                fontSize = 12.sp
                                            )
                                        },
                                        confirmButton = {
                                            Button(
                                                onClick = {
                                                    viewModel.wipeSaveStateSlot(targetSlotId)
                                                    if (isWipingActive) {
                                                        viewModel.navigateTo(ScreenState.MainMenu)
                                                        onDismiss()
                                                    }
                                                    slotToWipeInOverlay = null
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                                            ) {
                                                Text("WIPE SAVE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { slotToWipeInOverlay = null }) {
                                                Text("CANCEL", color = Color.White, fontSize = 12.sp)
                                            }
                                        },
                                        containerColor = Color(0xFF1E140B),
                                        titleContentColor = Color.White,
                                        textContentColor = ImmersiveTextMain
                                    )
                                }
                            }
                            3 -> {
                                val companions = CompanionType.values()
                                var selectedIndex by remember { mutableStateOf(0) }
                                val comp = companions[selectedIndex]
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
                                var petTabIdx by remember { mutableStateOf(0) }

                                var petTicks by remember { mutableStateOf(0f) }
                                LaunchedEffect(comp) {
                                    while (true) {
                                        petTicks += 0.05f
                                        delay(16)
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "🐾 COMPANION VAULT",
                                        color = LightGoldColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )

                                    // 1. Horizontal list of pets
                                    LazyRow(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(75.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        itemsIndexed(companions) { idx, compItem ->
                                            val isSel = idx == selectedIndex
                                            val compEmoji = when (compItem) {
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

                                            Box(
                                                modifier = Modifier
                                                    .size(60.dp)
                                                    .background(
                                                        if (isSel) Color(0xFF261D15) else Color(0xFF140D09),
                                                        shape = RoundedCornerShape(8.dp)
                                                    )
                                                    .border(
                                                        width = if (isSel) 1.5.dp else 1.dp,
                                                        color = if (isSel) compItem.color else Color.Gray.copy(0.3f),
                                                        shape = RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable { selectedIndex = idx }
                                                    .padding(4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(text = compEmoji, fontSize = 16.sp)
                                                    Text(
                                                        text = if (compUnlocked) "LV${viewModel.getPetLevel(compItem)}" else "🔒",
                                                        color = if (isSel) compItem.color else Color.Gray,
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 2. Selected pet details card
                                    WoodGoldCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        isHighlight = true
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Canvas(modifier = Modifier.size(32.dp)) {
                                                        GameSprites.drawCompanion(
                                                            scope = this,
                                                            companionType = comp,
                                                            x = size.width / 2f,
                                                            y = size.height / 2f,
                                                            tickTimer = petTicks
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Column {
                                                        Text(
                                                            text = comp.displayName,
                                                            color = comp.color,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Black
                                                        )
                                                        Text(
                                                            text = if (isUnlocked) "Level ${viewModel.getPetLevel(comp)}" else "Locked Supporter",
                                                            color = ImmersiveTextSecondary,
                                                            fontSize = 10.sp
                                                        )
                                                    }
                                                }

                                                // Buy or switch action button
                                                if (isUnlocked) {
                                                    val isActiveCompanion = viewModel.selectedCompanion == comp
                                                    if (isActiveCompanion) {
                                                        Box(
                                                            modifier = Modifier
                                                                .background(Color(0x334CAF50), RoundedCornerShape(6.dp))
                                                                .border(1.dp, Color(0xFF4CAF50), RoundedCornerShape(6.dp))
                                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                                        ) {
                                                            Text("DEPLOYED", color = Color(0xFF81C784), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    } else {
                                                        Button(
                                                            onClick = {
                                                                viewModel.selectedCompanion = comp
                                                                val save = viewModel.saveState.value
                                                                if (save != null && !save.isInitialized) {
                                                                    viewModel.finalizeSlotCreation(viewModel.selectedHero, comp)
                                                                }
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B6B23)),
                                                            shape = RoundedCornerShape(6.dp),
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                            modifier = Modifier.height(28.dp)
                                                        ) {
                                                            Text("DEPLOY", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                } else {
                                                    // locked - buy button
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
                                                            viewModel.purchaseUpgrade(purchaseType, comp.unlockCost)
                                                        },
                                                        enabled = canAfford,
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = Color(0xFF3E2723),
                                                            disabledContainerColor = Color(0xFF1C130D)
                                                        ),
                                                        shape = RoundedCornerShape(6.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                        modifier = Modifier.height(28.dp)
                                                    ) {
                                                        Text(
                                                            text = "RECRUIT: ${comp.unlockCost}G 🪙",
                                                            color = if (canAfford) DeepGoldColor else Color.Gray,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(4.dp))

                                            // Tabs for details, boost, level up
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(Color(0xFF140D09), shape = RoundedCornerShape(6.dp))
                                                    .padding(2.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                listOf("DETAILS", "BOOST", "LEVELS").forEachIndexed { tabIdx, tabLabel ->
                                                    val isTabSelected = petTabIdx == tabIdx
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(24.dp)
                                                            .background(
                                                                if (isTabSelected) comp.color.copy(alpha = 0.25f) else Color.Transparent,
                                                                shape = RoundedCornerShape(4.dp)
                                                            )
                                                            .clickable { petTabIdx = tabIdx },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = tabLabel,
                                                            color = if (isTabSelected) comp.color else Color.Gray,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(4.dp))

                                            when (petTabIdx) {
                                                0 -> Text(
                                                    text = comp.description,
                                                    color = Color.White,
                                                    fontSize = 11.sp
                                                )
                                                1 -> Text(
                                                    text = comp.passiveDesc,
                                                    color = Color.LightGray,
                                                    fontSize = 11.sp
                                                )
                                                2 -> {
                                                    if (isUnlocked) {
                                                        val petLvl = viewModel.getPetLevel(comp)
                                                        val petExp = viewModel.getPetExp(comp)
                                                        val expNeeded = viewModel.getExpNeededForPetLevel(petLvl)
                                                        val progressFraction = (petExp.toFloat() / expNeeded.toFloat()).coerceIn(0f, 1f)
                                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween
                                                            ) {
                                                                Text("EXP progress:", color = Color.Gray, fontSize = 10.sp)
                                                                Text("$petExp / $expNeeded", color = LightGoldColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                            Box(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(8.dp)
                                                                    .background(Color.Black, shape = RoundedCornerShape(4.dp))
                                                                    .padding(1.dp)
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .fillMaxHeight()
                                                                        .fillMaxWidth(progressFraction)
                                                                        .background(comp.color, shape = RoundedCornerShape(3.dp))
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                            val petScalingText = when (comp) {
                                                                CompanionType.GRIMMY -> "• Scythe base damage: ${20 + (petLvl - 1) * 10} DMG\n• Reaps foes around player every 2s."
                                                                CompanionType.GOLEM -> "• Base Armor enhancement: +${3 + (petLvl - 1)} DEF\n• Slams and repels hostiles periodically."
                                                                CompanionType.FENIX -> "• Piercing Embers: level $petLvl fire trails\n• Shoots multiple scorching fire trails."
                                                                CompanionType.PIXIE -> "• Magnet: +${50 + (petLvl - 1) * 10} range\n• Heals +${5 + (petLvl - 1) * 2} HP every 4s."
                                                                CompanionType.PANDA -> "• Might Boost: +${15 + (petLvl - 1) * 5}% DMG\n• Emits protective green bamboo particles."
                                                                CompanionType.DRAGONET -> "• Homing fireball: ${30 + (petLvl - 1) * 15} DMG\n• Periodically auto-targets nearby hostiles."
                                                                CompanionType.FROSTY -> "• Glacial aura freeze: ${"%.1f".format(1.5 + (petLvl - 1) * 0.3)}s\n• Periodically slows and freezes targets."
                                                                CompanionType.VOID_NEKO -> "• Magnet range: +${80 + (petLvl - 1) * 20}%\n• Automatically vacuum-pulls coins and gems."
                                                                CompanionType.CYBER_PUP -> "• Lightning stun burst: ${40 + (petLvl - 1) * 15} DMG\n• Surrounding shock stun: ${"%.1f".format(1.2 + (petLvl - 1) * 0.2)}s."
                                                                CompanionType.GOLD_PIGGY -> "• Extra gold multiplier: +${50 + (petLvl - 1) * 10}%\n• Feasts and heals +${3 + (petLvl - 1)} HP every 2s."
                                                                CompanionType.GOOPY -> "• Corrosive slime puddle: ${25 + (petLvl - 1) * 10} DMG/s\n• Constantly drops poison hazards."
                                                                CompanionType.SHADOW_OWL -> "• Enemy defense shred: -2 armor\n• Enemy movement speed aura: -25%."
                                                            }
                                                            Text(
                                                                text = petScalingText,
                                                                color = ImmersiveTextMain,
                                                                fontSize = 9.5.sp,
                                                                lineHeight = 13.sp
                                                            )
                                                        }
                                                    } else {
                                                        Text(
                                                            text = "Recruit this companion first to unlock its leveling grid and details!",
                                                            color = Color.Gray,
                                                            fontSize = 11.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            4 -> {
                                var selectedInventorySlot by remember { mutableStateOf<String?>("Weapon") }

                                val slotsList = listOf(
                                    Triple("Weapon", saveState?.equippedWeapon ?: "", "🗡️"),
                                    Triple("Armor", saveState?.equippedArmor ?: "", "🛡️"),
                                    Triple("Headgear", saveState?.equippedHeadgear ?: "", "🪖"),
                                    Triple("Gauntlets", saveState?.equippedGauntlets ?: "", "🧤"),
                                    Triple("Boots", saveState?.equippedBoots ?: "", "🥾"),
                                    Triple("Accessory", saveState?.equippedAccessory ?: "", "💍")
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "🧰 EQUIPPED GEAR SLOTS",
                                        color = LightGoldColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )

                                    // Grid of slots
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        slotsList.take(3).forEach { (category, itemId, defaultEmoji) ->
                                            val isSelected = selectedInventorySlot == category
                                            val item = EquipmentCatalog.findItem(itemId)
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .background(
                                                        if (isSelected) Color(0xFF8B6B23).copy(alpha = 0.25f) else Color(0xFF231A12),
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (isSelected) LightGoldColor else DeepGoldColor.copy(0.2f),
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable { selectedInventorySlot = category }
                                                    .padding(6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(category.uppercase(), color = if (isSelected) LightGoldColor else DeepGoldColor, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                Text(text = item?.emoji ?: defaultEmoji, fontSize = 20.sp)
                                                Text(
                                                    text = item?.name?.replace("Greatsword", "")?.replace("Armor", "")?.trim() ?: "EMPTY",
                                                    color = if (item != null) Color.White else Color.Gray,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        slotsList.drop(3).forEach { (category, itemId, defaultEmoji) ->
                                            val isSelected = selectedInventorySlot == category
                                            val item = EquipmentCatalog.findItem(itemId)
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .background(
                                                        if (isSelected) Color(0xFF8B6B23).copy(alpha = 0.25f) else Color(0xFF231A12),
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (isSelected) LightGoldColor else DeepGoldColor.copy(0.2f),
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable { selectedInventorySlot = category }
                                                    .padding(6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(category.uppercase(), color = if (isSelected) LightGoldColor else DeepGoldColor, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                Text(text = item?.emoji ?: defaultEmoji, fontSize = 20.sp)
                                                Text(
                                                    text = item?.name?.replace("Gauntlets", "")?.replace("Sandals", "")?.replace("Amulet", "")?.trim() ?: "EMPTY",
                                                    color = if (item != null) Color.White else Color.Gray,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = ImmersiveBorder.copy(alpha = 0.3f), thickness = 1.dp, modifier = Modifier.padding(vertical = 4.dp))

                                    selectedInventorySlot?.let { currentSlot ->
                                        val ownedItems = (saveState?.purchasedItemIds ?: "")
                                             .split(",")
                                             .map { it.trim() }
                                             .filter { it.isNotEmpty() }
                                             .mapNotNull { EquipmentCatalog.findItem(it) }
                                             .filter { it.category == currentSlot }

                                        Text(
                                            text = "🎒 OWNED ${currentSlot.uppercase()} ITEMS",
                                            color = LightGoldColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black
                                        )

                                        if (ownedItems.isEmpty()) {
                                            Text(
                                                text = "You don't own any items for $currentSlot yet. Visit Randy's Blacksmith Shop in Town to purchase gear with Gold! 🪙",
                                                color = Color.Gray,
                                                fontSize = 11.sp,
                                                lineHeight = 15.sp,
                                                modifier = Modifier.padding(vertical = 10.dp)
                                            )
                                        } else {
                                            ownedItems.forEach { item ->
                                                val isEquipped = viewModel.isEquipped(item.id)
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(Color(0xFF140D09), RoundedCornerShape(8.dp))
                                                        .border(1.dp, if (isEquipped) Color(0xFF4CAF50) else Color.Gray.copy(0.2f), RoundedCornerShape(8.dp))
                                                        .padding(8.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Text(text = item.emoji, fontSize = 22.sp)
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Column {
                                                            Text(text = item.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                            Text(text = item.statDesc, color = Color(0xFF00FFCC), fontSize = 10.sp)
                                                        }
                                                    }

                                                    if (isEquipped) {
                                                        Button(
                                                            onClick = { viewModel.unequipEquipmentItem(item.id) },
                                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5A1E1E)),
                                                            shape = RoundedCornerShape(6.dp),
                                                            modifier = Modifier.height(28.dp),
                                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                                        ) {
                                                            Text("UNEQUIP", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    } else {
                                                        Button(
                                                            onClick = { viewModel.equipEquipmentItem(item.id) },
                                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E5230)),
                                                            shape = RoundedCornerShape(6.dp),
                                                            modifier = Modifier.height(28.dp),
                                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                                        ) {
                                                            Text("EQUIP", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            5 -> {
                                val achievements = achievementsList
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(achievements) { ach ->
                                        val isUnlocked = saveState?.let { ach.checkUnlocked(it) } ?: false
                                        val progress = saveState?.let { ach.getProgress(it) } ?: (0 to 1)
                                        val current = progress.first
                                        val target = progress.second
                                        val progressFraction = (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)

                                        val borderStroke = if (isUnlocked) {
                                            BorderStroke(1.2.dp, LightGoldColor)
                                        } else {
                                            BorderStroke(1.dp, Color.Gray.copy(0.2f))
                                        }

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color(0xFF140D09), RoundedCornerShape(10.dp))
                                                .border(borderStroke, shape = RoundedCornerShape(10.dp))
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            // Left content: Info and progress
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = if (isUnlocked) "🏆" else "🔒",
                                                        fontSize = 14.sp
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = ach.title,
                                                        color = if (isUnlocked) LightGoldColor else Color.White,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = ach.description,
                                                    color = ImmersiveTextMain,
                                                    fontSize = 9.5.sp,
                                                    lineHeight = 13.sp
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))

                                                // Progress bar
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(6.dp)
                                                            .background(Color.Black, shape = RoundedCornerShape(3.dp))
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxHeight()
                                                                .fillMaxWidth(progressFraction)
                                                                .background(
                                                                    if (isUnlocked) LightGoldColor else Color.Gray.copy(0.6f),
                                                                    shape = RoundedCornerShape(3.dp)
                                                                )
                                                        )
                                                    }
                                                    Text(
                                                        text = "$current / $target",
                                                        color = if (isUnlocked) LightGoldColor else Color.Gray,
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(10.dp))

                                            // Status badge on right
                                            Box(
                                                modifier = Modifier
                                                    .background(
                                                        if (isUnlocked) Color(0x334CAF50) else Color(0x33757575),
                                                        RoundedCornerShape(6.dp)
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (isUnlocked) Color(0xFF4CAF50) else Color(0xFF757575),
                                                        RoundedCornerShape(6.dp)
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = if (isUnlocked) "UNLOCKED" else "LOCKED",
                                                    color = if (isUnlocked) Color(0xFF81C784) else Color(0xFFB0BEC5),
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            6 -> {
                                val heroStats = saveState?.parseHeroStats() ?: emptyMap()
                                val heroLevels = saveState?.parseHeroLevels() ?: emptyMap()
                                
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // 1. Overview Block
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF1E140B), RoundedCornerShape(8.dp))
                                            .border(1.dp, LightGoldColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "🪙 CURRENT GOLD",
                                                color = ImmersiveTextSecondary,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                             )
                                            Text(
                                                text = "${saveState?.gold ?: 0} GOLD",
                                                color = LightGoldColor,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "ACTIVE PARTNERS",
                                                color = ImmersiveTextSecondary,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "🛡️ ${viewModel.selectedHero.displayName} | 🐾 ${viewModel.selectedCompanion?.displayName ?: "None"}",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    // 2. Unlocked Heroes Grid
                                    Column {
                                        Text(
                                            text = "👤 HEROES DISCOVERED & DEPLOYED",
                                            color = LightGoldColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            HeroType.values().forEach { heroItem ->
                                                val isUnlocked = when (heroItem) {
                                                    HeroType.AZRIN, HeroType.AZRAEL -> true
                                                    HeroType.EZEKIEL -> saveState?.unlockedPaladin == true
                                                    HeroType.RAPHAEL -> saveState?.unlockedCleric == true
                                                    HeroType.AZAZEL -> saveState?.unlockedAzazel == true
                                                    HeroType.ONNEL -> saveState?.unlockedOnnel == true
                                                    HeroType.GREGGY -> saveState?.unlockedGreggy == true
                                                    HeroType.ALJAY -> saveState?.unlockedAljay == true
                                                }
                                                
                                                Box(
                                                    modifier = Modifier
                                                        .width(90.dp)
                                                        .background(
                                                            if (isUnlocked) Color(0xFF261D15) else Color(0x33000000),
                                                            RoundedCornerShape(8.dp)
                                                        )
                                                        .border(
                                                            1.dp,
                                                            if (isUnlocked) LightGoldColor.copy(alpha = 0.5f) else Color.Gray.copy(alpha = 0.2f),
                                                            RoundedCornerShape(8.dp)
                                                        )
                                                        .padding(6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text(
                                                            text = heroItem.displayName,
                                                            color = if (isUnlocked) Color.White else Color.Gray,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = if (isUnlocked) "UNLOCKED" else "LOCKED",
                                                            color = if (isUnlocked) Color(0xFF4CAF50) else Color.Red.copy(0.7f),
                                                            fontSize = 7.5.sp,
                                                            fontWeight = FontWeight.Black
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // 3. Unlocked Companions Grid
                                    Column {
                                        Text(
                                            text = "🐾 PETS & COMPANIONS UNLOCKED",
                                            color = LightGoldColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            CompanionType.values().forEach { compItem ->
                                                val isUnlocked = when (compItem) {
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
                                                
                                                Box(
                                                    modifier = Modifier
                                                        .width(90.dp)
                                                        .background(
                                                            if (isUnlocked) Color(0xFF132F23) else Color(0x33000000),
                                                            RoundedCornerShape(8.dp)
                                                        )
                                                        .border(
                                                            1.dp,
                                                            if (isUnlocked) Color(0xFF81C784).copy(alpha = 0.5f) else Color.Gray.copy(alpha = 0.2f),
                                                            RoundedCornerShape(8.dp)
                                                        )
                                                        .padding(6.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text(
                                                            text = compItem.displayName,
                                                            color = if (isUnlocked) Color.White else Color.Gray,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = if (isUnlocked) "UNLOCKED" else "LOCKED",
                                                            color = if (isUnlocked) Color(0xFF81C784) else Color.Red.copy(0.7f),
                                                            fontSize = 7.5.sp,
                                                            fontWeight = FontWeight.Black
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // 4. Hero Lifetime Stats Table
                                    Column {
                                        Text(
                                            text = "📊 HERO PERFORMANCE STATISTICS",
                                            color = LightGoldColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        
                                        // Header Row
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color(0xFF231A12))
                                                .padding(vertical = 6.dp, horizontal = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("HERO", modifier = Modifier.weight(1.5f), color = LightGoldColor, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                            Text("LVL", modifier = Modifier.weight(0.8f), color = LightGoldColor, fontSize = 9.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                                            Text("KILLS", modifier = Modifier.weight(1.2f), color = LightGoldColor, fontSize = 9.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                                            Text("DEATHS", modifier = Modifier.weight(1.2f), color = LightGoldColor, fontSize = 9.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                                            Text("MAX FLOOR", modifier = Modifier.weight(1.2f), color = LightGoldColor, fontSize = 9.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                                        }
                                        
                                        // Hero Rows
                                        HeroType.values().forEach { heroItem ->
                                            val stats = heroStats[heroItem.name] ?: Triple(0, 0, 1)
                                            val levelPair = heroLevels[heroItem.name] ?: Pair(1, 0)
                                            
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp, horizontal = 4.dp)
                                                    .drawBehind {
                                                        drawLine(
                                                            color = ImmersiveBorder.copy(alpha = 0.15f),
                                                            start = Offset(0f, this.size.height),
                                                            end = Offset(this.size.width, this.size.height),
                                                            strokeWidth = 1f
                                                        )
                                                    },
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = heroItem.displayName,
                                                    modifier = Modifier.weight(1.5f),
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${levelPair.first}",
                                                    modifier = Modifier.weight(0.8f),
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    text = "${stats.first}",
                                                    modifier = Modifier.weight(1.2f),
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    text = "${stats.second}",
                                                    modifier = Modifier.weight(1.2f),
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center
                                                )
                                                Text(
                                                    text = "Floor ${stats.third}",
                                                    modifier = Modifier.weight(1.2f),
                                                    color = LightGoldColor,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Footer Action Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(44.dp)
                                .background(
                                    brush = Brush.horizontalGradient(listOf(Color(0xFF8B6B23), Color(0xFFD4AF37), Color(0xFF8B6B23))),
                                    shape = RoundedCornerShape(12.dp)
                                )
                        ) {
                            Text(
                                text = "CLOSE DETAILS ❌",
                                color = Color(0xFF0C0805),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        if (viewModel.screenState == ScreenState.ActiveGame) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    viewModel.stopGameLoop()
                                    viewModel.saveActiveRunState()
                                    viewModel.isPlayerDowned = false
                                    viewModel.showLevelUpOverlay = false
                                    viewModel.showUpgradePathOverlay = false
                                    viewModel.navigateTo(ScreenState.MainMenu)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3E2723)),
                                border = BorderStroke(1.dp, Color.Red.copy(0.3f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Text(
                                    text = "RETREAT TO CAMP",
                                    color = Color(0xFFFF8A80),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PauseMenuOverlay(viewModel: GameViewModel, onDismiss: () -> Unit) {
    androidx.compose.animation.AnimatedVisibility(
        visible = viewModel.showPauseMenu,
        enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(250)) + slideInVertically(
            animationSpec = androidx.compose.animation.core.spring(
                dampingRatio = androidx.compose.animation.core.Spring.DampingRatioHighBouncy,
                stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
            ),
            initialOffsetY = { -it / 2 }
        ),
        exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(200)) + slideOutVertically(
            targetOffsetY = { -it / 2 }
        ),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFA0C0805))
                .padding(24.dp)
        ) {
            WoodGoldCard(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .wrapContentHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "GAME PAUSED",
                            color = DeepGoldColor,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Serif
                        )
                        Text(
                            text = "WAVE TIME: ${formatTime(viewModel.gameTimeTicks)}",
                            color = ImmersiveTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Box(
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(DeepGoldColor.copy(alpha = 0.3f))
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0x221E140B), shape = RoundedCornerShape(10.dp))
                            .border(1.dp, DeepGoldColor.copy(alpha = 0.2f), shape = RoundedCornerShape(10.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "SETTINGS",
                            color = LightGoldColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🎵", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Music BGM", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { viewModel.updateMusicEnabled(!viewModel.isMusicEnabled) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (viewModel.isMusicEnabled) Color(0xFF2E7D32) else Color(0xFFC62828)
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(
                                    text = if (viewModel.isMusicEnabled) "ON" else "OFF",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("🔊", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sound SFX", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { viewModel.updateSfxEnabled(!viewModel.isSfxEnabled) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (viewModel.isSfxEnabled) Color(0xFF2E7D32) else Color(0xFFC62828)
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(
                                    text = if (viewModel.isSfxEnabled) "ON" else "OFF",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .background(
                                    brush = Brush.horizontalGradient(listOf(Color(0xFF8B6B23), Color(0xFFD4AF37), Color(0xFF8B6B23))),
                                    shape = RoundedCornerShape(12.dp)
                                )
                        ) {
                            Text(
                                text = "RESUME GAME ⚔️",
                                color = Color(0xFF0C0805),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.showPauseMenu = false
                                    viewModel.stopGameLoop()
                                    viewModel.saveActiveRunState()
                                    viewModel.isPlayerDowned = false
                                    viewModel.showLevelUpOverlay = false
                                    viewModel.showUpgradePathOverlay = false
                                    viewModel.navigateTo(ScreenState.Town, isResume = true)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Text(
                                    text = "TOWN 🏡",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = {
                                    viewModel.showPauseMenu = false
                                    viewModel.stopGameLoop()
                                    viewModel.saveActiveRunState()
                                    viewModel.isPlayerDowned = false
                                    viewModel.showLevelUpOverlay = false
                                    viewModel.showUpgradePathOverlay = false
                                    viewModel.navigateTo(ScreenState.MainMenu)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3E2723)),
                                border = BorderStroke(1.dp, Color.Red.copy(0.3f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Text(
                                    text = "MENU 📜",
                                    color = Color(0xFFFF8A80),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HeroUltimatesTabContent(viewModel: GameViewModel, saveState: SaveState?) {
    val hero = viewModel.selectedHero
    val lvl = viewModel.getHeroLevel(hero)
    val exp = viewModel.getHeroExp(hero)
    val needed = viewModel.getExpNeededForHeroLevel(lvl)
    val ultName = viewModel.getUltimateName(hero)
    val ultDesc = viewModel.getUltimateDescription(hero)
    
    val baseCd = viewModel.getBaseUltimateCooldownTicks(hero) / 60f
    val currentCd = baseCd * (1f - (lvl - 1) * 0.05f)
    val duration = viewModel.getUltimateDurationTicks(hero) / 60f
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Level Board Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF231A12), RoundedCornerShape(12.dp))
                .border(1.5.dp, DeepGoldColor.copy(0.5f), RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "${hero.displayName.uppercase()} LEVEL",
                        color = DeepGoldColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Level $lvl Champion",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                
                Box(
                    modifier = Modifier
                        .background(Color(0xFFE65100).copy(0.15f), RoundedCornerShape(6.dp))
                        .border(1.dp, Color(0xFFE65100), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "BOSS EXP METER",
                        color = Color(0xFFFFB74D),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Boss Kills EXP",
                    color = ImmersiveTextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$exp / $needed Kills",
                    color = LightGoldColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(Color.Black.copy(0.6f), shape = RoundedCornerShape(4.dp))
            ) {
                val progress = (exp.toFloat() / needed.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(
                            brush = Brush.horizontalGradient(listOf(Color(0xFFFFB74D), Color(0xFFFF5722))),
                            shape = RoundedCornerShape(4.dp)
                        )
                )
            }
            
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "⚠️ Grind Warning: This meter only accepts BOSS kills for EXP. Bosses spawn at Floor survival endpoints or elite torment gateways.",
                color = Color(0xFFFF8A65),
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 10.sp
            )
        }

        // Ultimate Ability Details Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF15100B), RoundedCornerShape(12.dp))
                .border(1.dp, ImmersiveBorder, RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "🔥", fontSize = 16.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "ULTIMATE: $ultName".uppercase(),
                    color = LightGoldColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
            
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = ultDesc,
                color = Color.LightGray,
                fontSize = 10.sp,
                lineHeight = 13.sp
            )
            
            Spacer(modifier = Modifier.height(10.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val cdStr = String.format(java.util.Locale.US, "%.1fs", currentCd)
                val durStr = String.format(java.util.Locale.US, "%.1fs", duration)
                val stats = listOf(
                    Pair("COOLDOWN", cdStr),
                    Pair("DURATION", durStr),
                    Pair("ABILITY TIER", "Tier $lvl")
                )
                
                stats.forEach { (label, value) ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(Color(0xFF0C0805), RoundedCornerShape(6.dp))
                            .border(0.5.dp, DeepGoldColor.copy(0.15f), RoundedCornerShape(6.dp))
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(label, color = ImmersiveTextSecondary, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        Text(value, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Hero Talent Tree progression
        Column {
            Text(
                text = "HERO TALENTS & ULTIMATE UPGRADES",
                color = LightGoldColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            
            val talents = listOf(
                Triple("Tier I (Hero Level 1)", "Unlocks the signature Ultimate ability with hero-specific full-screen visuals and damage.", lvl >= 1),
                Triple("Tier II (Hero Level 2)", "Increases ultimate impact damage and radius bounds by +30%, and reduces cooldown by 5%.", lvl >= 2),
                Triple("Tier III (Hero Level 3)", "Dramatically enhances spell count or doubles projectile counts (e.g. splits Arrow Storm/rifts).", lvl >= 3),
                Triple("Tier IV (Hero Level 4)", "Unlocks powerful utility features (invincibility thresholds, deep freezing, peer healing).", lvl >= 4),
                Triple("Tier V (Hero Level 5)", "MAX TIER: Ultimate base damage is amplified to +100%, cooldown is cut by 20%, and screenshakes double!", lvl >= 5)
            )
            
            talents.forEach { (tier, desc, unlocked) ->
                val bg = if (unlocked) Color(0x184CAF50) else Color(0x1A000000)
                val border = if (unlocked) Color(0xFF4CAF50).copy(0.6f) else ImmersiveBorder
                val textColor = if (unlocked) Color.White else Color.Gray
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(bg, RoundedCornerShape(8.dp))
                        .border(1.dp, border, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = if (unlocked) "✅" else "🔒",
                        fontSize = 10.sp
                    )
                    Column {
                        Text(
                            text = tier.uppercase(),
                            color = if (unlocked) Color(0xFFA5D6A7) else LightGoldColor.copy(alpha = 0.5f),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = desc,
                            color = textColor,
                            fontSize = 9.sp,
                            lineHeight = 11.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
