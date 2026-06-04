package com.example.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import com.example.model.*
import com.example.data.SaveState
import com.example.viewmodel.GameViewModel
import androidx.compose.ui.window.Dialog
import com.airbnb.lottie.compose.LottieConstants

@Composable
fun RoguelikeShopScreen(viewModel: GameViewModel, saveState: SaveState?) {
    val gold = saveState?.gold ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (viewModel.cameFromMarketplace) {
                        viewModel.navigateTo(ScreenState.Marketplace)
                    } else if (viewModel.cameFromTown) {
                        viewModel.navigateTo(ScreenState.Town)
                    } else {
                        viewModel.navigateTo(ScreenState.MainMenu)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E140B)),
                border = BorderStroke(1.5.dp, ImmersiveBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ImmersiveTextMain)
            }
            WoodGoldCard(modifier = Modifier.wrapContentSize(), isHighlight = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.GeneratingTokens, contentDescription = "Gold", tint = DeepGoldColor)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("$gold", color = LightGoldColor, fontWeight = FontWeight.Black)
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "PERMANENT ROGUELIKE STATS",
            color = DeepGoldColor,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Serif,
            fontSize = 18.sp,
            letterSpacing = 0.5.sp,
            style = TextStyle(
                shadow = Shadow(
                    color = DeepGoldColor.copy(alpha = 0.3f),
                    blurRadius = 8f,
                    offset = Offset(0f, 0f)
                )
            )
        )

        // Upgrade Options List scroll
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ShopUpgradeItem(
                    title = "HP",
                    description = "Permanently increases maximum hitpoints (+10% per tier).",
                    level = saveState?.statHP ?: 0,
                    cost = ((saveState?.statHP ?: 0) + 1) * 90,
                    icon = Icons.Default.Favorite,
                    onBuy = { viewModel.purchaseUpgrade("hp", ((saveState?.statHP ?: 0) + 1) * 90) },
                    hasGold = gold >= ((saveState?.statHP ?: 0) + 1) * 90
                )
            }
            item {
                ShopUpgradeItem(
                    title = "MP",
                    description = "Permanently increases maximum mana capacity (+15 per tier).",
                    level = saveState?.statMp ?: 0,
                    cost = ((saveState?.statMp ?: 0) + 1) * 90,
                    icon = Icons.Default.GeneratingTokens,
                    onBuy = { viewModel.purchaseUpgrade("mp", ((saveState?.statMp ?: 0) + 1) * 90) },
                    hasGold = gold >= ((saveState?.statMp ?: 0) + 1) * 90
                )
            }
            item {
                ShopUpgradeItem(
                    title = "Movespeed",
                    description = "Permanently run and dodge enemy surrounds faster (+5% per tier).",
                    level = saveState?.statMovespeed ?: 0,
                    cost = ((saveState?.statMovespeed ?: 0) + 1) * 110,
                    icon = Icons.Default.DirectionsRun,
                    onBuy = { viewModel.purchaseUpgrade("movespeed", ((saveState?.statMovespeed ?: 0) + 1) * 110) },
                    hasGold = gold >= ((saveState?.statMovespeed ?: 0) + 1) * 110
                )
            }
            item {
                ShopUpgradeItem(
                    title = "Attack speed",
                    description = "Permanently reduces active ability recast cooldowns (-4% per tier).",
                    level = saveState?.statAttackSpeed ?: 0,
                    cost = ((saveState?.statAttackSpeed ?: 0) + 1) * 130,
                    icon = Icons.Default.Refresh,
                    onBuy = { viewModel.purchaseUpgrade("cooldown", ((saveState?.statAttackSpeed ?: 0) + 1) * 130) },
                    hasGold = gold >= ((saveState?.statAttackSpeed ?: 0) + 1) * 130
                )
            }
            item {
                ShopUpgradeItem(
                    title = "Strength",
                    description = "Permanently increases outgoing weapon damage (+10% per tier).",
                    level = saveState?.statStrength ?: 0,
                    cost = ((saveState?.statStrength ?: 0) + 1) * 120,
                    icon = Icons.Default.FlashOn,
                    onBuy = { viewModel.purchaseUpgrade("strength", ((saveState?.statStrength ?: 0) + 1) * 120) },
                    hasGold = gold >= ((saveState?.statStrength ?: 0) + 1) * 120
                )
            }
            item {
                ShopUpgradeItem(
                    title = "Agility",
                    description = "Permanently boosts speed (+2% per tier), evasion rate, and critical strike chance.",
                    level = saveState?.statAgility ?: 0,
                    cost = ((saveState?.statAgility ?: 0) + 1) * 100,
                    icon = Icons.Default.DirectionsRun,
                    onBuy = { viewModel.purchaseUpgrade("agility", ((saveState?.statAgility ?: 0) + 1) * 100) },
                    hasGold = gold >= ((saveState?.statAgility ?: 0) + 1) * 100
                )
            }
            item {
                ShopUpgradeItem(
                    title = "Intelligence",
                    description = "Permanently increases magic and elemental spell damage (+10% per tier).",
                    level = saveState?.statIntelligence ?: 0,
                    cost = ((saveState?.statIntelligence ?: 0) + 1) * 120,
                    icon = Icons.Default.FlashOn,
                    onBuy = { viewModel.purchaseUpgrade("intelligence", ((saveState?.statIntelligence ?: 0) + 1) * 120) },
                    hasGold = gold >= ((saveState?.statIntelligence ?: 0) + 1) * 120
                )
            }
            item {
                ShopUpgradeItem(
                    title = "Wisdom",
                    description = "Permanently increases HP/MP regeneration (+15% per tier).",
                    level = saveState?.statWisdom ?: 0,
                    cost = ((saveState?.statWisdom ?: 0) + 1) * 140,
                    icon = Icons.Default.Healing,
                    onBuy = { viewModel.purchaseUpgrade("wisdom", ((saveState?.statWisdom ?: 0) + 1) * 140) },
                    hasGold = gold >= ((saveState?.statWisdom ?: 0) + 1) * 140
                )
            }
            item {
                ShopUpgradeItem(
                    title = "Luck",
                    description = "Permanently increases critical hit chances, rare drop rates (+5% per tier), and evasion.",
                    level = saveState?.statLuck ?: 0,
                    cost = ((saveState?.statLuck ?: 0) + 1) * 80,
                    icon = Icons.Default.Star,
                    onBuy = { viewModel.purchaseUpgrade("luck", ((saveState?.statLuck ?: 0) + 1) * 80) },
                    hasGold = gold >= ((saveState?.statLuck ?: 0) + 1) * 80
                )
            }
            item {
                ShopUpgradeItem(
                    title = "Dexterity",
                    description = "Permanently pulls dropped gemstones and coins from farther distance (+20dp per tier).",
                    level = saveState?.statDexterity ?: 0,
                    cost = ((saveState?.statDexterity ?: 0) + 1) * 80,
                    icon = Icons.Default.FilterCenterFocus,
                    onBuy = { viewModel.purchaseUpgrade("accuracy", ((saveState?.statDexterity ?: 0) + 1) * 80) },
                    hasGold = gold >= ((saveState?.statDexterity ?: 0) + 1) * 80
                )
            }
        }
    }
}

@Composable
fun ShopUpgradeItem(
    title: String,
    description: String,
    level: Int,
    cost: Int,
    icon: ImageVector,
    onBuy: () -> Unit,
    hasGold: Boolean
) {
    val isHighlighted = hasGold && level < 5
    val borderColor = if (isHighlighted) LightGoldColor else ImmersiveBorder
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(listOf(MediumWoodColor, Color(0xFF0C0805))),
                shape = RoundedCornerShape(18.dp)
            )
            .border(
                border = BorderStroke(1.5.dp, borderColor),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Top) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .background(Color(0xFF0C0805), shape = RoundedCornerShape(12.dp))
                        .border(1.dp, ImmersiveBorder, shape = RoundedCornerShape(12.dp))
                ) {
                    Icon(icon, contentDescription = null, tint = DeepGoldColor, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(title, color = ImmersiveTextMain, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    Text(description, color = ImmersiveTextSecondary, fontSize = 11.sp, lineHeight = 14.sp, modifier = Modifier.padding(top = 2.dp))
                    Text("Level $level / 5", color = DeepGoldColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                }
            }
            
            if (level < 5) {
                Button(
                    onClick = onBuy,
                    enabled = hasGold,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasGold) CrimsonAccentColor else Color(0x33000000),
                        disabledContainerColor = Color(0x11FFFFFF)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    border = BorderStroke(1.dp, if (hasGold) DeepGoldColor else Color.Transparent)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("BUY", color = if (hasGold) LightGoldColor else Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
                        Text("$cost", color = if (hasGold) Color.White else Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            } else {
                Text("MAX OUT", color = Color(0xFF4CAF50), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 4.dp))
            }
        }
    }
}

@Composable
fun BlackMarketScreen(viewModel: GameViewModel, saveState: SaveState?) {
    val gold = saveState?.gold ?: 0
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = listOf("All", "Weapon", "Armor", "Headgear", "Gauntlets", "Boots", "Accessory")

    var showChestDialog by remember { mutableStateOf(false) }
    var revealedItem by remember { mutableStateOf<EquipmentItem?>(null) }
    var chestAnimationStage by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkWoodColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header Row: Back button and gold coin balance
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (viewModel.cameFromMarketplace) {
                        viewModel.navigateTo(ScreenState.Marketplace)
                    } else if (viewModel.cameFromTown) {
                        viewModel.navigateTo(ScreenState.Town)
                    } else {
                        viewModel.navigateTo(ScreenState.MainMenu)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E140B)),
                border = BorderStroke(1.5.dp, ImmersiveBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.bouncyClickable {
                    if (viewModel.cameFromMarketplace) {
                        viewModel.navigateTo(ScreenState.Marketplace)
                    } else if (viewModel.cameFromTown) {
                        viewModel.navigateTo(ScreenState.Town)
                    } else {
                        viewModel.navigateTo(ScreenState.MainMenu)
                    }
                }
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ImmersiveTextMain)
            }
            Text(
                text = "🏴‍☠️ BLACK MARKET",
                color = DeepGoldColor,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Serif,
                fontSize = 20.sp,
                letterSpacing = 0.5.sp
            )
            WoodGoldCard(modifier = Modifier.wrapContentSize(), isHighlight = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.GeneratingTokens, contentDescription = "Gold", tint = DeepGoldColor)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("$gold", color = LightGoldColor, fontWeight = FontWeight.Black)
                }
            }
        }

        Text(
            text = "Eldritch Gear & Unspeakable Secrets",
            color = Color.LightGray,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Filter Category horizontal scroll Row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(categories) { category ->
                val isSelected = selectedCategory == category
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) Color(0xFF4A148C) else Color(0x33000000)
                    ),
                    border = BorderStroke(1.5.dp, if (isSelected) DeepGoldColor else Color.DarkGray),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .bouncyClickable { selectedCategory = category }
                ) {
                    Text(
                        text = category.uppercase(),
                        color = if (isSelected) Color.White else Color.LightGray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Equipment Catalog Items List
        val filteredList = if (selectedCategory == "All") {
            EquipmentCatalog.items
        } else {
            EquipmentCatalog.items.filter { it.category == selectedCategory }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selectedCategory == "All") {
                item {
                    val cost = 375
                    val canAfford = gold >= cost
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF3E2723)),
                        border = BorderStroke(2.dp, LightGoldColor),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .background(Color(0x33000000), shape = RoundedCornerShape(10.dp))
                                    .border(1.dp, DeepGoldColor, shape = RoundedCornerShape(10.dp))
                            ) {
                                Text(text = "🎁", fontSize = 32.sp)
                            }
                            
                            Spacer(modifier = Modifier.width(14.dp))
                            
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MYSTERY ELDRITCH CRATE",
                                    color = LightGoldColor,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Serif
                                )
                                Text(
                                    text = "Unseal to receive a random high-end gear piece from the Black Market.",
                                    color = Color.LightGray,
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    modifier = Modifier.padding(vertical = 3.dp)
                                )
                                Text(
                                    text = "Guaranteed new item if available!",
                                    color = Color(0xFF00E676),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            
                            Spacer(modifier = Modifier.width(8.dp))
                            
                            Button(
                                onClick = {
                                    val boughtIds = saveState?.purchasedItemIds?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet() ?: emptySet()
                                    val unowned = EquipmentCatalog.items.filter { !boughtIds.contains(it.id) }
                                    val chosen = if (unowned.isNotEmpty()) unowned.random() else EquipmentCatalog.items.random()
                                    
                                    revealedItem = chosen
                                    chestAnimationStage = 0
                                    showChestDialog = true
                                    viewModel.purchaseMysteryChest(chosen, cost = 375)
                                    viewModel.playSynthSfx("levelup")
                                },
                                enabled = canAfford,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (canAfford) Color(0xFFFF9100) else Color(0x33000000)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.bouncyClickable(enabled = canAfford) {
                                    val boughtIds = saveState?.purchasedItemIds?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet() ?: emptySet()
                                    val unowned = EquipmentCatalog.items.filter { !boughtIds.contains(it.id) }
                                    val chosen = if (unowned.isNotEmpty()) unowned.random() else EquipmentCatalog.items.random()
                                    
                                    revealedItem = chosen
                                    chestAnimationStage = 0
                                    showChestDialog = true
                                    viewModel.purchaseMysteryChest(chosen, cost = 375)
                                    viewModel.playSynthSfx("levelup")
                                }
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("UNSEAL", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("$cost", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LightGoldColor)
                                        Text("🪙", fontSize = 10.sp, modifier = Modifier.padding(start = 2.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            
            items(filteredList) { item ->
                val isItemBought = viewModel.isPurchased(item.id)
                val isItemEquipped = viewModel.isEquipped(item.id)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isItemEquipped) Color(0x3D1A237E) else Color(0x221E140B)
                    ),
                    border = BorderStroke(1.5.dp, if (isItemEquipped) DeepGoldColor else Color(0x448B5A2B)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Emoji Icon Badge
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .background(Color(0x33000000), shape = RoundedCornerShape(8.dp))
                                .border(1.dp, DeepGoldColor, shape = RoundedCornerShape(8.dp))
                        ) {
                            Text(text = item.emoji, fontSize = 28.sp)
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Details Column
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.name,
                                    color = if (isItemEquipped) LightGoldColor else Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "[${item.category}]",
                                    color = Color.LightGray,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.W300
                                )
                            }
                            Text(
                                text = item.description,
                                color = Color.LightGray,
                                fontSize = 11.sp,
                                lineHeight = 13.sp,
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                            Text(
                                text = "Bonus: ${item.statDesc}",
                                color = Color(0xFF00E676),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Interactive Action button column
                        Column(horizontalAlignment = Alignment.End) {
                            if (!isItemBought) {
                                // Buy action
                                val displayCost = (item.cost * 0.75f).toInt()
                                val canAfford = gold >= displayCost
                                Button(
                                    onClick = { viewModel.purchaseEquipmentItem(item.id) },
                                    enabled = canAfford,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (canAfford) Color(0xFFD84315) else Color(0x33000000)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.bouncyClickable(enabled = canAfford) {
                                        viewModel.purchaseEquipmentItem(item.id)
                                    }
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("BUY", fontSize = 10.sp, fontWeight = FontWeight.Black)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("$displayCost", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            Text("🪙", fontSize = 10.sp, modifier = Modifier.padding(start = 2.dp))
                                        }
                                    }
                                }
                            } else {
                                // Toggle Equip/Unequip
                                if (isItemEquipped) {
                                    Text(
                                        text = "⚡ EQUIPPED",
                                        color = LightGoldColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.W900,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                    Button(
                                        onClick = { viewModel.unequipEquipmentItem(item.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x44D32F2F)),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.bouncyClickable {
                                            viewModel.unequipEquipmentItem(item.id)
                                        }
                                    ) {
                                        Text("REMOVE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.equipEquipmentItem(item.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.bouncyClickable {
                                            viewModel.equipEquipmentItem(item.id)
                                        }
                                    ) {
                                        Text("EQUIP", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showChestDialog && revealedItem != null) {
            Dialog(onDismissRequest = { showChestDialog = false }) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E140B)),
                    border = BorderStroke(2.dp, DeepGoldColor),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .clickable(enabled = chestAnimationStage == 0) {
                            chestAnimationStage = 1
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (chestAnimationStage == 0) {
                            Text(
                                text = "UNSEALING ELDRITCH CRATE...",
                                color = LightGoldColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            JuicyLottieAnimation(
                                assetName = "chest_opening.json",
                                modifier = Modifier.size(200.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "TAP TO SKIP REVEAL",
                                color = Color.Gray,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            LaunchedEffect(Unit) {
                                kotlinx.coroutines.delay(2000)
                                chestAnimationStage = 1
                            }
                        } else {
                            Text(
                                text = "CRATE UNSEALED!",
                                color = Color(0xFF00E676),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(bottom = 14.dp)
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(72.dp)
                                    .background(Color(0x33000000), shape = RoundedCornerShape(12.dp))
                                    .border(1.5.dp, DeepGoldColor, shape = RoundedCornerShape(12.dp))
                            ) {
                                Text(text = revealedItem!!.emoji, fontSize = 40.sp)
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = revealedItem!!.name,
                                color = LightGoldColor,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "[${revealedItem!!.category}]",
                                color = Color.LightGray,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            Text(
                                text = "Bonus: ${revealedItem!!.statDesc}",
                                color = Color(0xFF00E676),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = { showChestDialog = false },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("CLAIM REWARD", color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
