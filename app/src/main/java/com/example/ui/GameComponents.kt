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
import com.example.model.*
import com.example.data.SaveState
import com.example.viewmodel.GameViewModel
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed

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

// Asset image loader with caching utility
@Composable
fun rememberAssetImage(assetName: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(assetName) {
        try {
            context.assets.open(assetName).use { inputStream ->
                BitmapFactory.decodeStream(inputStream)?.asImageBitmap()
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
    content: @Composable ColumnScope.() -> Unit
) {
    val borderColor = if (isHighlight) LightGoldColor else ImmersiveBorder
    val borderWidth = if (isHighlight) 2.dp else 1.5.dp
    Column(
        modifier = modifier
            .background(
                brush = Brush.verticalGradient(listOf(MediumWoodColor, Color(0xFF0C0805))),
                shape = RoundedCornerShape(24.dp)
            )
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

@Composable
fun CharacterUiOverlay(viewModel: GameViewModel, onDismiss: () -> Unit) {
    val saveState by viewModel.saveState.collectAsStateWithLifecycle()
    var activeTab by remember { mutableStateOf(0) }
    var selectedSlotForEquip by remember { mutableStateOf<String?>(null) }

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
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.90f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "HERO PROFILE DETAILS",
                            color = DeepGoldColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Serif
                        )
                        Text(
                            text = "CHARACTER SHEET & DAMAGE MATCHUPS",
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

                    // Tab Selector Row
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf("CHARACTER SHEET", "DAMAGE MATRIX", "SWITCH HERO/SAVES").forEachIndexed { index, title ->
                            val selected = activeTab == index
                            Button(
                                onClick = { activeTab = index },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selected) Color(0xFF8B6B23) else Color(0xFF231A12)
                                ),
                                border = BorderStroke(1.dp, if (selected) LightGoldColor else DeepGoldColor.copy(alpha = 0.3f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f).height(38.dp)
                            ) {
                                Text(
                                    text = title,
                                    color = if (selected) Color(0xFF0C0805) else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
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
                        if (activeTab == 0) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "HERO & COMPANION SYSTEM",
                                        color = LightGoldColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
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
                                                text = "Deployable Champion • Level ${viewModel.playerLevel}",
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
                                        Spacer(modifier = Modifier.height(8.dp))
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
                                                    text = "Loyal Battle Companion Assistant",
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
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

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
                                                .padding(vertical = 3.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(label, color = ImmersiveTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                                Text(levelStr, color = DeepGoldColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "EQUIPPED INVENTORY GEAR (TAP TO SWAP ANYTIME)",
                                            color = LightGoldColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))

                                        val slotsList = listOf(
                                            Triple("Weapon", saveState?.equippedWeapon ?: "", "🗡️"),
                                            Triple("Armor", saveState?.equippedArmor ?: "", "🛡️"),
                                            Triple("Headgear", saveState?.equippedHeadgear ?: "", "🪖"),
                                            Triple("Gauntlets", saveState?.equippedGauntlets ?: "", "🧤"),
                                            Triple("Boots", saveState?.equippedBoots ?: "", "🥾"),
                                            Triple("Accessory", saveState?.equippedAccessory ?: "", "💍")
                                        )

                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            for (rowIdx in 0..1) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    for (colIdx in 0..2) {
                                                        val slotIdx = rowIdx * 3 + colIdx
                                                        val (category, itemId, defaultEmoji) = slotsList[slotIdx]
                                                        val equippedItem = EquipmentCatalog.items.find { it.id == itemId }
                                                        val isSelected = selectedSlotForEquip == category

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
                                                                .clickable {
                                                                    selectedSlotForEquip = if (isSelected) null else category
                                                                }
                                                                .padding(6.dp),
                                                            horizontalAlignment = Alignment.CenterHorizontally
                                                        ) {
                                                            Text(
                                                                text = category.uppercase(),
                                                                color = if (isSelected) LightGoldColor else DeepGoldColor,
                                                                fontSize = 8.sp,
                                                                fontWeight = FontWeight.Black,
                                                                maxLines = 1
                                                            )
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            Text(
                                                                text = equippedItem?.emoji ?: defaultEmoji,
                                                                fontSize = 18.sp
                                                            )
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                            Text(
                                                                text = equippedItem?.name?.replace("Greatsword", "")?.replace("Armor", "")?.replace("Gauntlets", "")?.replace("Amulet", "")?.replace("Crown", "")?.replace("Sandals", "")?.trim() ?: "EMPTY",
                                                                color = if (equippedItem != null) Color.White else Color.Gray,
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                textAlign = TextAlign.Center
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        selectedSlotForEquip?.let { currentSlot ->
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(Color(0xFF1F140B), RoundedCornerShape(10.dp))
                                                    .border(1.dp, LightGoldColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                                    .padding(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "SELECT $currentSlot TO EQUIP".uppercase(),
                                                        color = LightGoldColor,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Black
                                                    )
                                                    Text(
                                                        text = "CLOSE ❌",
                                                        color = Color.Red,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.clickable { selectedSlotForEquip = null }
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(6.dp))

                                                val ownedItems = EquipmentCatalog.items.filter { 
                                                    it.category == currentSlot && viewModel.isPurchased(it.id)
                                                }

                                                if (ownedItems.isEmpty()) {
                                                    Text(
                                                        text = "You don't own any items for this slot. Buy them from the Blacksmith in Town! 🪙",
                                                        color = Color.Gray,
                                                        fontSize = 10.sp,
                                                        modifier = Modifier.padding(vertical = 10.dp)
                                                    )
                                                } else {
                                                    LazyRow(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        items(ownedItems) { item ->
                                                            val isEquipped = viewModel.isEquipped(item.id)
                                                            Column(
                                                                modifier = Modifier
                                                                    .width(130.dp)
                                                                    .background(Color(0xFF0C0805), RoundedCornerShape(8.dp))
                                                                    .border(1.dp, if (isEquipped) Color(0xFF4CAF50) else Color(0x33FFFFFF), RoundedCornerShape(8.dp))
                                                                    .padding(6.dp),
                                                                horizontalAlignment = Alignment.CenterHorizontally
                                                            ) {
                                                                Text(text = item.emoji, fontSize = 20.sp)
                                                                Text(text = item.name, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
                                                                Spacer(modifier = Modifier.height(2.dp))
                                                                Text(text = item.statDesc, color = Color(0xFF00FFCC), fontSize = 8.sp, maxLines = 1, textAlign = TextAlign.Center)
                                                                Spacer(modifier = Modifier.height(4.dp))
                                                                if (isEquipped) {
                                                                    Button(
                                                                        onClick = { viewModel.unequipEquipmentItem(item.id) },
                                                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5A1E1E)),
                                                                        shape = RoundedCornerShape(4.dp),
                                                                        modifier = Modifier.fillMaxWidth().height(22.dp),
                                                                        contentPadding = PaddingValues(0.dp)
                                                                    ) {
                                                                        Text("UNEQUIP", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                                    }
                                                                } else {
                                                                    Button(
                                                                        onClick = { viewModel.equipEquipmentItem(item.id) },
                                                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E5230)),
                                                                        shape = RoundedCornerShape(4.dp),
                                                                        modifier = Modifier.fillMaxWidth().height(22.dp),
                                                                        contentPadding = PaddingValues(0.dp)
                                                                    ) {
                                                                        Text("EQUIP", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (viewModel.screenState == ScreenState.ActiveGame) {
                                    Column {
                                        Text(
                                            text = "CURRENT RUN SKILLS & PASSIVES",
                                            color = LightGoldColor,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))

                                        if (viewModel.activeAbilitiesList.isNotEmpty()) {
                                            viewModel.activeAbilitiesList.forEach { active ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("⚔️ ${active.name.uppercase()}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                    Text("LV${active.level}", color = DeepGoldColor, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                                }
                                            }
                                        }

                                        val passivesUnzipped = viewModel.passiveAbilitiesMap.keys.toList()
                                        if (passivesUnzipped.isNotEmpty()) {
                                            passivesUnzipped.forEach { pId ->
                                                val level = viewModel.passiveAbilitiesMap[pId] ?: 1
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 1.5.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("✨ ${pId.replace("_", " ").uppercase()}", color = ImmersiveTextSecondary, fontSize = 11.sp)
                                                    Text("LV$level", color = Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (activeTab == 1) {
                            DamageMatrixTable()
                        } else {
                            val allSaves by viewModel.allSaveStates.collectAsState()
                            val isInTown = viewModel.screenState == ScreenState.Town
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
                    }

                    // Footer Action Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .background(
                                    brush = Brush.horizontalGradient(listOf(Color(0xFF8B6B23), Color(0xFFD4AF37), Color(0xFF8B6B23))),
                                    shape = RoundedCornerShape(12.dp)
                                )
                        ) {
                            Text(
                                text = "CLOSE DETAILS ❌",
                                color = Color(0xFF0C0805),
                                fontSize = 14.sp,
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
                                    .height(48.dp)
                            ) {
                                Text(
                                    text = "RETREAT TO CAMP",
                                    color = Color(0xFFFF8A80),
                                    fontSize = 12.sp,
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
