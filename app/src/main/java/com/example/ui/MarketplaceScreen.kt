package com.example.ui

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.geometry.CornerRadius
import com.example.model.*
import com.example.data.SaveState
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.delay
import androidx.activity.compose.BackHandler
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun MarketplaceScreen(viewModel: GameViewModel, saveState: SaveState?) {
    val gold = saveState?.gold ?: 0
    val npcDialogue = viewModel.activeNpcDialogue

    // Marketplace Map Configuration
    val mapSize = 1200f
    val zoom = 1.25f

    // Player Position States (Spawn near bottom Teleporter)
    var playerX by remember { mutableStateOf(600f) }
    var playerY by remember { mutableStateOf(850f) }
    var playerWalkCycle by remember { mutableStateOf(0f) }
    var playerTick by remember { mutableStateOf(0f) }
    var isPlayerFacingLeft by remember { mutableStateOf(false) }
    var isPlayerMoving by remember { mutableStateOf(false) }

    // Joystick Touch Drag States
    var dragStartOffset by remember { mutableStateOf<Offset?>(null) }
    var dragCurrentOffset by remember { mutableStateOf<Offset?>(null) }

    // Textures Loader
    val marketplaceFloorTex = rememberAssetImage("marketplace_floor.png")
    val gearMerchantStallTex = rememberAssetImage("gear_merchant_stall.png")
    val itemMerchantStallTex = rememberAssetImage("item_merchant_stall.png")
    val cartTex = rememberAssetImage("cart.png")
    val boxTex = rememberAssetImage("box.png")
    val foodStandTex = rememberAssetImage("food_stand.png")
    val weaponRackTex = rememberAssetImage("weapon_rack.png")
    val streetLampTex = rememberAssetImage("street_lamp.png")
    val cottageTex = rememberAssetImage("structure_cottage.png")
    val guildHallTex = rememberAssetImage("structure_guild_hall.png")
    val apothecaryTex = rememberAssetImage("structure_apothecary.png")

    // Interactive Structures & Decorations
    val structures = remember {
        listOf(
            TownStructure("Gear Merchant Stall", "Trade gear and unseal mystery crates", "🛒", 300f, 350f, 100f, Color(0xFFFFB300)),
            TownStructure("Item Merchant Stall", "Purchase permanent stat upgrades", "🛍️", 900f, 350f, 100f, Color(0xFF4CAF50)),
            TownStructure("Town Teleporter", "Gate leading back to Malasugue Town", "🌀", 600f, 1000f, 60f, Color(0xFF00E5FF)),
            TownStructure("Wooden Cart", "A heavy wooden merchant supply cart", "🛒", 500f, 300f, 40f, Color.Transparent),
            TownStructure("Wooden Crate Pile", "Stacked boxes containing raw ingredients", "📦", 700f, 300f, 35f, Color.Transparent),
            TownStructure("Fruit & Veg Barrels", "Barrels filled with fresh produce", "🍎", 200f, 600f, 35f, Color.Transparent),
            TownStructure("Weapon Rack", "Steel swords and shields for local guards", "⚔️", 1000f, 600f, 35f, Color.Transparent),
            TownStructure("Street Lamp", "A glowing medieval post providing light", "💡", 600f, 600f, 20f, Color.Transparent)
        )
    }

    // Interactive NPCs Initializations
    val npcs = remember {
        listOf(
            TownNpcState("Ivan", "Ivan", "👨‍🌾", "Aljay's Childhood Friend", 500f, 500f, canWander = true, speed = 1.0f),
            TownNpcState("Louie", "Louie", "👨‍💼", "Aljay's Childhood Friend", 700f, 500f, canWander = true, speed = 1.1f),
            TownNpcState("Geeyo", "Geeyo", "👩", "Aljay's Childhood Friend", 450f, 700f, canWander = true, speed = 0.9f),
            TownNpcState("Paul", "Paul", "👨‍🏫", "Aljay's Childhood Friend", 750f, 700f, canWander = true, speed = 1.0f)
        )
    }

    // Helper Collision Bounds enforcement
    fun checkCollisions(newX: Float, newY: Float): Pair<Float, Float> {
        var cx = newX.coerceIn(180f, 1020f)
        var cy = if (cx in 530f..670f) {
            newY.coerceIn(180f, 1050f) // Allow walking out to return teleporter
        } else {
            newY.coerceIn(180f, 1020f)
        }

        structures.forEach { s ->
            if (s.name != "Town Teleporter") {
                val dx = cx - s.x
                val dy = cy - s.y
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < s.radius + 18f) {
                    val angle = kotlin.math.atan2(dy, dx)
                    cx = s.x + cos(angle) * (s.radius + 18f)
                    cy = s.y + sin(angle) * (s.radius + 18f)
                }
            }
        }
        return Pair(cx, cy)
    }

    // Closest NPC and Distance
    var closestNpcState by remember { mutableStateOf<TownNpcState?>(null) }
    var closestDistState by remember { mutableStateOf(9999f) }

    // Game loop
    LaunchedEffect(Unit) {
        while (true) {
            delay(16)
            playerTick += 0.04f

            // Update player positions
            if (dragStartOffset != null && dragCurrentOffset != null) {
                val dx = dragCurrentOffset!!.x - dragStartOffset!!.x
                val dy = dragCurrentOffset!!.y - dragStartOffset!!.y
                val dist = sqrt(dx * dx + dy * dy)
                if (dist > 5f) {
                    val speedScalar = 7.5f
                    val ratio = minOf(dist / 85f, 1f)
                    val angle = kotlin.math.atan2(dy, dx)

                    val moveX = playerX + cos(angle) * speedScalar * ratio
                    val moveY = playerY + sin(angle) * speedScalar * ratio

                    isPlayerFacingLeft = cos(angle) < 0f
                    isPlayerMoving = true
                    playerWalkCycle += 0.06f

                    val resolved = checkCollisions(moveX, moveY)
                    playerX = resolved.first
                    playerY = resolved.second
                } else {
                    isPlayerMoving = false
                }
            } else {
                isPlayerMoving = false
            }

            // Update NPC positions
            npcs.forEach { npc ->
                npc.walkTimer += 0.04f
                if (npc.canWander) {
                    val dx = npc.targetX - npc.x
                    val dy = npc.targetY - npc.y
                    val dist = sqrt(dx * dx + dy * dy)
                    if (dist > 12f) {
                        val angle = kotlin.math.atan2(dy, dx)
                        npc.x += cos(angle) * npc.speed
                        npc.y += sin(angle) * npc.speed
                        npc.isFacingLeft = cos(angle) < 0f
                    } else {
                        if (Math.random() < 0.015) {
                            val limit = 150f
                            val rx = (Math.random() * limit * 2 - limit).toFloat()
                            val ry = (Math.random() * limit * 2 - limit).toFloat()
                            val nextTargetX = (npc.initialX + rx).coerceIn(40f, mapSize - 40f)
                            val nextTargetY = (npc.initialY + ry).coerceIn(40f, mapSize - 40f)
                            npc.targetX = nextTargetX
                            npc.targetY = nextTargetY
                        }
                    }
                }
            }

            // Determine closest NPC
            var closest: TownNpcState? = null
            var minD = 9999f
            npcs.forEach { npc ->
                val dx = playerX - npc.x
                val dy = playerY - npc.y
                val d = sqrt(dx * dx + dy * dy)
                if (d < minD) {
                    minD = d
                    closest = npc
                }
            }
            closestNpcState = closest
            closestDistState = minD
        }
    }

    val isNearNpc = closestNpcState != null && closestDistState < 100f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030101))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // --- HEADER HUD ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF160D08))
                    .drawBehind {
                        drawLine(
                            color = ImmersiveBorder,
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.navigateTo(ScreenState.Town) },
                        modifier = Modifier
                            .size(34.dp)
                            .background(Color(0xFF080503), shape = RoundedCornerShape(8.dp))
                            .border(1.dp, ImmersiveBorder, shape = RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Return",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "SALMONAN MARKETPLACE",
                            color = LightGoldColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Salmonan Kingdom | Trade gear & talk to friends",
                            color = ImmersiveTextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.characterUiActiveTab = 0
                            viewModel.showCharacterUi = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E1C0C)),
                        border = BorderStroke(1.dp, LightGoldColor.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(
                            text = "🛡️ HERO",
                            color = LightGoldColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.characterUiActiveTab = 3 // Pet
                            viewModel.showCharacterUi = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF132F23)),
                        border = BorderStroke(1.dp, Color(0xFF81C784).copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(
                            text = "🐾 PET",
                            color = Color(0xFF81C784),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.characterUiActiveTab = 6 // Player
                            viewModel.showCharacterUi = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E140B)),
                        border = BorderStroke(1.dp, LightGoldColor.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(
                            text = "👤 PLAYER",
                            color = LightGoldColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Row(
                        modifier = Modifier
                            .background(Color(0xFF0C0805), shape = RoundedCornerShape(10.dp))
                            .border(1.dp, LightGoldColor.copy(alpha = 0.6f), shape = RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(text = "🪙", fontSize = 11.sp)
                        Text(
                            text = "$gold",
                            color = LightGoldColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // --- VIEWPORT ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(0.dp))
                    .border(1.dp, ImmersiveBorder)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                dragStartOffset = offset
                                dragCurrentOffset = offset
                            },
                            onDrag = { change, dragAmount ->
                                dragCurrentOffset = (dragCurrentOffset ?: Offset.Zero) + dragAmount
                                change.consume()
                            },
                            onDragEnd = {
                                dragStartOffset = null
                                dragCurrentOffset = null
                            },
                            onDragCancel = {
                                dragStartOffset = null
                                dragCurrentOffset = null
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { tapOffset ->
                            val drawW = size.width
                            val drawH = size.height
                            npcs.forEach { npc ->
                                // Screen position of the NPC
                                val nx = (npc.x - playerX) * zoom + drawW / 2f
                                val ny = (npc.y - playerY) * zoom + drawH / 2f
                                val dx = tapOffset.x - nx
                                val dy = tapOffset.y - ny
                                val dist = sqrt(dx * dx + dy * dy)
                                // If clicked near NPC and they are within interaction range (120f map units)
                                if (dist < 60f) {
                                    val mapDist = sqrt((playerX - npc.x) * (playerX - npc.x) + (playerY - npc.y) * (playerY - npc.y))
                                    if (mapDist < 120f) {
                                        viewModel.startNpcDialogue(npc.id)
                                    }
                                }
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val drawW = size.width
                    val drawH = size.height

                    withTransform({
                        scale(zoom, zoom, pivot = Offset(drawW / 2f, drawH / 2f))
                    }) {
                        val cameraOffsetX = drawW / 2f - playerX
                        val cameraOffsetY = drawH / 2f - playerY

                        // 1. Floor level: Base Slate Tiles (Pattern 1)
                        val baseTileSize = 80f
                        val numCols = (mapSize / baseTileSize).toInt() + 1
                        val numRows = (mapSize / baseTileSize).toInt() + 1
                        for (col in 0..numCols) {
                            for (row in 0..numRows) {
                                val tileX = col * baseTileSize
                                val tileY = row * baseTileSize
                                val screenTx = tileX + cameraOffsetX
                                val screenTy = tileY + cameraOffsetY

                                if (screenTx > -baseTileSize && screenTx < drawW + baseTileSize && screenTy > -baseTileSize && screenTy < drawH + baseTileSize) {
                                    val isAlt = (col + row) % 2 == 0
                                    drawRect(
                                        color = if (isAlt) Color(0xFF12100E) else Color(0xFF191614),
                                        topLeft = Offset(screenTx, screenTy),
                                        size = Size(baseTileSize - 2f, baseTileSize - 2f)
                                    )
                                }
                            }
                        }

                        // 1.2. Paved Obsidian Roads (Pattern 2)
                        val roadColorAlt = Color(0xFF201B18)
                        val roadColorMain = Color(0xFF2B2521)
                        
                        // Draw paved bricks for horizontal road (y in 300f to 400f, x from 180f to 1020f)
                        for (rx in 180..1020 step 40) {
                            for (ry in 300..400 step 20) {
                                val sx = rx + cameraOffsetX
                                val sy = ry + cameraOffsetY
                                val isAlt = ((rx / 40) + (ry / 20)) % 2 == 0
                                drawRect(
                                    color = if (isAlt) roadColorAlt else roadColorMain,
                                    topLeft = Offset(sx.toFloat(), sy.toFloat()),
                                    size = Size(38f, 18f)
                                )
                            }
                        }
                        
                        // Draw paved bricks for vertical road (y from 180f to 1020f, x in 550f to 650f)
                        for (ry in 180..1020 step 40) {
                            for (rx in 550..650 step 20) {
                                if (ry in 300..400) continue
                                val sx = rx + cameraOffsetX
                                val sy = ry + cameraOffsetY
                                val isAlt = ((rx / 20) + (ry / 40)) % 2 == 0
                                drawRect(
                                    color = if (isAlt) roadColorAlt else roadColorMain,
                                    topLeft = Offset(sx.toFloat(), sy.toFloat()),
                                    size = Size(18f, 38f)
                                )
                            }
                        }
                        
                        // Draw elegant gold-bronze borders for roads
                        val roadBorderColor = Color(0xFF6E563B)
                        // Horizontal road borders
                        drawLine(roadBorderColor, Offset(180f + cameraOffsetX, 300f + cameraOffsetY), Offset(1020f + cameraOffsetX, 300f + cameraOffsetY), 3f)
                        drawLine(roadBorderColor, Offset(180f + cameraOffsetX, 400f + cameraOffsetY), Offset(1020f + cameraOffsetX, 400f + cameraOffsetY), 3f)
                        // Vertical road borders
                        drawLine(roadBorderColor, Offset(550f + cameraOffsetX, 180f + cameraOffsetY), Offset(550f + cameraOffsetX, 1020f + cameraOffsetY), 3f)
                        drawLine(roadBorderColor, Offset(650f + cameraOffsetX, 180f + cameraOffsetY), Offset(650f + cameraOffsetX, 1020f + cameraOffsetY), 3f)

                        // 1.3. Plaza Mosaics & Designs (Pattern 3 - Dark shades Celestial / Royal accents)
                        // A. Crossroads Center Mosaic (x=600f, y=350f)
                        val cx = 600f + cameraOffsetX
                        val cy = 350f + cameraOffsetY
                        drawCircle(Color(0xFF13100E), radius = 80f, center = Offset(cx, cy))
                        drawCircle(Color(0xFF332D28), radius = 70f, center = Offset(cx, cy), style = Stroke(6f))
                        drawCircle(Color(0xFF8B6508).copy(alpha = 0.6f), radius = 60f, center = Offset(cx, cy), style = Stroke(2f))
                        
                        // Draw 8-pointed star in center
                        for (i in 0..7) {
                            val angle = i * Math.PI / 4.0
                            val targetX = cx + kotlin.math.cos(angle).toFloat() * 50f
                            val targetY = cy + kotlin.math.sin(angle).toFloat() * 50f
                            drawLine(Color(0xFFB8860B), Offset(cx, cy), Offset(targetX, targetY), 2.5f)
                        }
                        drawCircle(Color(0xFF8B6508), radius = 10f, center = Offset(cx, cy))

                        // B. Street Lamp Base Plaza (x=600f, y=600f)
                        val lx = 600f + cameraOffsetX
                        val ly = 600f + cameraOffsetY
                        drawCircle(Color(0xFF161514), radius = 65f, center = Offset(lx, ly))
                        drawCircle(Color(0xFF3A3530), radius = 60f, center = Offset(lx, ly), style = Stroke(4f))
                        drawCircle(Color(0xFFFFD700).copy(alpha = 0.2f), radius = 50f, center = Offset(lx, ly))

                        // C. Teleporter Landing Pad (x=600f, y=1000f)
                        val tx = 600f + cameraOffsetX
                        val ty = 1000f + cameraOffsetY
                        drawCircle(Color(0xFF0F1517), radius = 75f, center = Offset(tx, ty))
                        drawCircle(Color(0xFF1E2F33), radius = 70f, center = Offset(tx, ty), style = Stroke(5f))
                        
                        // Draw runic lines inside teleporter pad
                        drawLine(Color(0xFF00E5FF).copy(alpha = 0.5f), Offset(tx - 50f, ty), Offset(tx + 50f, ty), 1.5f)
                        drawLine(Color(0xFF00E5FF).copy(alpha = 0.5f), Offset(tx, ty - 50f), Offset(tx, ty + 50f), 1.5f)

                        // 1.3. Draw City Walls along the borders (clamped to player walkable area boundaries)
                        val wallColor = Color(0xFF383533)
                        val battlementColor = Color(0xFF262423)
                        
                        // Horizontal walls (top and bottom)
                        for (wx in 180..1020 step 40) {
                            val screenWx = wx + cameraOffsetX
                            // Top wall segment
                            drawRect(
                                color = wallColor,
                                topLeft = Offset(screenWx - 20f, 160f + cameraOffsetY),
                                size = Size(40f, 20f)
                            )
                            drawRect(
                                color = battlementColor,
                                topLeft = Offset(screenWx - 15f, 150f + cameraOffsetY),
                                size = Size(30f, 10f)
                            )
                            
                            // Bottom wall segment (with a gate gap at x=530..670 for teleporter)
                            if (wx < 530 || wx > 670) {
                                drawRect(
                                    color = wallColor,
                                    topLeft = Offset(screenWx - 20f, 1020f + cameraOffsetY),
                                    size = Size(40f, 20f)
                                )
                                drawRect(
                                    color = battlementColor,
                                    topLeft = Offset(screenWx - 15f, 1040f + cameraOffsetY),
                                    size = Size(30f, 10f)
                                )
                            }
                        }
                        
                        // Vertical walls (left and right)
                        for (wy in 180..1020 step 40) {
                            val screenWy = wy + cameraOffsetY
                            // Left wall segment
                            drawRect(
                                color = wallColor,
                                topLeft = Offset(160f + cameraOffsetX, screenWy - 20f),
                                size = Size(20f, 40f)
                            )
                            drawRect(
                                color = battlementColor,
                                topLeft = Offset(150f + cameraOffsetX, screenWy - 15f),
                                size = Size(10f, 30f)
                            )
                            
                            // Right wall segment
                            drawRect(
                                color = wallColor,
                                topLeft = Offset(1020f + cameraOffsetX, screenWy - 20f),
                                size = Size(20f, 40f)
                            )
                            drawRect(
                                color = battlementColor,
                                topLeft = Offset(1040f + cameraOffsetX, screenWy - 15f),
                                size = Size(10f, 30f)
                            )
                        }

                        // 1.4. Draw Houses outside the walls (visual detail backdrop)
                        val houseScale = 140f
                        
                        // Guild Hall (top-left)
                        if (guildHallTex != null) {
                            drawImage(
                                image = guildHallTex,
                                dstOffset = IntOffset((100f - houseScale/2f + cameraOffsetX).toInt(), (100f - houseScale/2f + cameraOffsetY).toInt()),
                                dstSize = IntSize(houseScale.toInt(), houseScale.toInt())
                            )
                        }
                        // Cottage (top-right)
                        if (cottageTex != null) {
                            drawImage(
                                image = cottageTex,
                                dstOffset = IntOffset((1100f - houseScale/2f + cameraOffsetX).toInt(), (100f - houseScale/2f + cameraOffsetY).toInt()),
                                dstSize = IntSize(houseScale.toInt(), houseScale.toInt())
                            )
                        }
                        // Apothecary (bottom-left)
                        if (apothecaryTex != null) {
                            drawImage(
                                image = apothecaryTex,
                                dstOffset = IntOffset((100f - houseScale/2f + cameraOffsetX).toInt(), (1100f - houseScale/2f + cameraOffsetY).toInt()),
                                dstSize = IntSize(houseScale.toInt(), houseScale.toInt())
                            )
                        }
                        // Cottage (bottom-right)
                        if (cottageTex != null) {
                            drawImage(
                                image = cottageTex,
                                dstOffset = IntOffset((1100f - houseScale/2f + cameraOffsetX).toInt(), (1100f - houseScale/2f + cameraOffsetY).toInt()),
                                dstSize = IntSize(houseScale.toInt(), houseScale.toInt())
                            )
                        }

                        // 2. Render stalls, teleporters, and decorations
                        structures.forEach { s ->
                            val sx = s.x + cameraOffsetX
                            val sy = s.y + cameraOffsetY

                            if (sx > -s.radius && sx < drawW + s.radius && sy > -s.radius && sy < drawH + s.radius) {
                                // Draw carpet/mat under merchant stalls first
                                if (s.name.contains("Stall")) {
                                    val rugColor = if (s.name.contains("Gear")) Color(0x44D32F2F) else Color(0x44388E3C)
                                    drawRoundRect(
                                        color = rugColor,
                                        topLeft = Offset(sx - s.radius * 0.9f, sy + s.radius * 0.2f),
                                        size = Size(s.radius * 1.8f, s.radius * 0.7f),
                                        cornerRadius = CornerRadius(8f, 8f)
                                    )
                                }

                                // Get corresponding texture
                                val texToDraw = when (s.name) {
                                    "Gear Merchant Stall" -> gearMerchantStallTex
                                    "Item Merchant Stall" -> itemMerchantStallTex
                                    "Wooden Cart" -> cartTex
                                    "Wooden Crate Pile" -> boxTex
                                    "Fruit & Veg Barrels" -> foodStandTex
                                    "Weapon Rack" -> weaponRackTex
                                    "Street Lamp" -> streetLampTex
                                    else -> null
                                }

                                if (texToDraw != null) {
                                    drawImage(
                                        image = texToDraw,
                                        dstOffset = IntOffset((sx - s.radius).toInt(), (sy - s.radius).toInt()),
                                        dstSize = IntSize((s.radius * 2).toInt(), (s.radius * 2).toInt())
                                    )
                                    
                                    // Add glow effect for street lamp
                                    if (s.name == "Street Lamp") {
                                        val pulse = 0.9f + cos(playerTick * 3f) * 0.1f
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(Color(0x77FFEB3B), Color(0x22FFEB3B), Color(0x00FFEB3B)),
                                                center = Offset(sx, sy - s.radius * 0.3f), // Glow from the top lamp portion
                                                radius = 90f * pulse
                                            ),
                                            radius = 90f * pulse,
                                            center = Offset(sx, sy - s.radius * 0.3f)
                                        )
                                    }
                                } else {
                                    // Teleporter or fallback
                                    when (s.name) {
                                        "Town Teleporter" -> {
                                            drawCircle(
                                                color = Color(0x9900E5FF),
                                                radius = s.radius,
                                                center = Offset(sx, sy)
                                            )
                                            drawCircle(
                                                color = Color(0xFFFFD700),
                                                radius = s.radius,
                                                center = Offset(sx, sy),
                                                style = Stroke(3.dp.toPx())
                                            )
                                            val swirlBreathe = 0.95f + cos(playerTick * 4f) * 0.05f
                                            val swirlRad = s.radius * 0.7f * swirlBreathe
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(Color(0xFF00E5FF), Color(0xFF006064), Color(0xFF000000)),
                                                    center = Offset(sx, sy),
                                                    radius = swirlRad * 1.2f
                                                ),
                                                radius = swirlRad,
                                                center = Offset(sx, sy)
                                            )
                                        }
                                        else -> {
                                            drawCircle(Color.Gray, radius = s.radius, center = Offset(sx, sy))
                                        }
                                    }
                                }

                                // Text label
                                if (s.name.contains("Stall") || s.name == "Town Teleporter") {
                                    drawContext.canvas.nativeCanvas.apply {
                                        val paint = android.graphics.Paint().apply {
                                            color = android.graphics.Color.WHITE
                                            typeface = android.graphics.Typeface.DEFAULT_BOLD
                                            textAlign = android.graphics.Paint.Align.CENTER
                                            textSize = 10.dp.toPx()
                                            alpha = 150
                                        }
                                        drawText(s.name.uppercase(), sx, sy + s.radius + 18f, paint)
                                    }
                                }
                            }
                        }

                        // 3. Render strategic citizen NPCs
                        npcs.sortedBy { it.y }.forEach { npc ->
                            val nx = npc.x + cameraOffsetX
                            val ny = npc.y + cameraOffsetY

                            if (nx > -50f && nx < drawW + 50f && ny > -50f && ny < drawH + 50f) {
                                val breathe = cos(playerTick * 4f + npc.x) * 0.05f
                                val legSwing = if (npc.isMoving) sin(npc.walkTimer * 10f) * 11f else 0f
                                val sWidth = 1f + breathe * 0.4f
                                val sHeight = 1f - breathe * 0.4f

                                drawOval(
                                    color = Color(0x77000000),
                                    topLeft = Offset(nx - 12f, ny + 15f),
                                    size = Size(24f, 8f)
                                )

                                withTransform({
                                    translate(nx, ny)
                                    if (npc.isFacingLeft) scale(-1f, 1f, pivot = Offset.Zero)
                                    scale(sWidth, sHeight, pivot = Offset(0f, 15f))
                                }) {
                                    // Legs
                                    drawRect(Color(0xFF1F1F1F), topLeft = Offset(-5f + legSwing / 2f, 10f), size = Size(3.5f, 8f))
                                    drawRect(Color(0xFF1F1F1F), topLeft = Offset(2.5f - legSwing / 2f, 10f), size = Size(3.5f, 8f))

                                    // Custom bodies
                                    when (npc.id) {
                                        "Ivan" -> {
                                            drawRect(Color(0xFF3E2723), topLeft = Offset(-8f, -10f), size = Size(16f, 20f))
                                            drawRect(Color(0xFF2E7D32), topLeft = Offset(-10f, -8f), size = Size(4f, 5f))
                                            drawRect(Color(0xFF2E7D32), topLeft = Offset(6f, -8f), size = Size(4f, 5f))
                                        }
                                        "Louie" -> {
                                            drawRect(Color(0xFF0D47A1), topLeft = Offset(-8f, -10f), size = Size(16f, 20f))
                                            drawRect(Color(0xFFFBC02D), topLeft = Offset(-7f, -10f), size = Size(14f, 4f))
                                        }
                                        "Geeyo" -> {
                                            drawRect(Color(0xFF880E4F), topLeft = Offset(-8f, -10f), size = Size(16f, 22f))
                                            drawRect(Color(0xFFAD1457), topLeft = Offset(-9f, 2f), size = Size(18f, 10f))
                                        }
                                        "Paul" -> {
                                            drawRect(Color(0xFF1A237E), topLeft = Offset(-7f, -10f), size = Size(14f, 21f))
                                            drawRect(Color(0xFFE0F7FA), topLeft = Offset(-3f, -17f), size = Size(6f, 2f))
                                        }
                                    }

                                    // Heads
                                    drawCircle(Color(0xFFFFE0B2), radius = 7.5f, center = Offset(0f, -15f))
                                }
                            }
                        }

                        // 4. Render Player and Companion
                        val centerX = drawW / 2f
                        val centerY = drawH / 2f

                        drawOval(
                            color = Color(0x99000000),
                            topLeft = Offset(centerX - 16f, centerY + 18f),
                            size = Size(32f, 10f)
                        )

                        GameSprites.drawHero(
                            scope = this,
                            heroType = viewModel.selectedHero,
                            x = centerX,
                            y = centerY,
                            isFacingLeft = isPlayerFacingLeft,
                            walkCycles = playerWalkCycle,
                            isMoving = isPlayerMoving,
                            hpPercent = 1.0f,
                            tickTimer = playerTick,
                            attackAnimFactor = 0f,
                            selectedIdleState = if (isPlayerMoving) 0 else 1
                        )

                        GameSprites.drawCompanion(
                            scope = this,
                            companionType = viewModel.selectedCompanion,
                            x = centerX - 36f * (if (isPlayerFacingLeft) -1f else 1f),
                            y = centerY - 28f,
                            tickTimer = playerTick
                        )
                    }
                }

                // Chat bubble indicator over close NPCs
                npcs.forEach { npc ->
                    val dx = playerX - npc.x
                    val dy = playerY - npc.y
                    val dist = sqrt(dx * dx + dy * dy)
                    if (dist < 100f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset {
                                    IntOffset(
                                        x = ((npc.x - playerX) * zoom).toInt(),
                                        y = ((npc.y - playerY - 80f) * zoom).toInt()
                                    )
                                }
                                .background(Color(0xE60D1826), shape = RoundedCornerShape(8.dp))
                                .border(1.dp, LightGoldColor, shape = RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.startNpcDialogue(npc.id)
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(text = "💬 TALK", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Interactive structures panels
                var closestStruct: TownStructure? = null
                var minStructD = 9999f
                structures.forEach { s ->
                    val dx = playerX - s.x
                    val dy = playerY - s.y
                    val d = sqrt(dx * dx + dy * dy)
                    if (d < minStructD) {
                        minStructD = d
                        closestStruct = s
                    }
                }
                val isNearStruct = closestStruct != null && minStructD < (closestStruct!!.radius + 70f)

                if (isNearStruct && closestStruct != null) {
                    val activeStruct = closestStruct!!
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(16.dp)
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xEA0D1826)),
                            border = BorderStroke(1.5.dp, Color(0xFF00B0FF)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.widthIn(max = 240.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = when (activeStruct.name) {
                                            "Gear Merchant Stall" -> "🛒"
                                            "Item Merchant Stall" -> "🛍️"
                                            "Town Teleporter" -> "🌀"
                                            else -> "👾"
                                        },
                                        fontSize = 16.sp
                                    )
                                    Column {
                                        Text(text = activeStruct.name.uppercase(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                        Text(text = activeStruct.description, color = ImmersiveTextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                when (activeStruct.name) {
                                    "Gear Merchant Stall" -> {
                                        Button(
                                            onClick = {
                                                viewModel.cameFromMarketplace = true
                                                viewModel.cameFromTown = false
                                                viewModel.navigateTo(ScreenState.BlackMarket)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100)),
                                            modifier = Modifier.fillMaxWidth().height(32.dp),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text("🛒 OPEN GEAR MERCHANT", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                    "Item Merchant Stall" -> {
                                        Button(
                                            onClick = {
                                                viewModel.cameFromMarketplace = true
                                                viewModel.cameFromTown = false
                                                viewModel.navigateTo(ScreenState.Shop)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF388E3C)),
                                            modifier = Modifier.fillMaxWidth().height(32.dp),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text("🛍️ OPEN ITEM MERCHANT", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                    "Town Teleporter" -> {
                                        Button(
                                            onClick = {
                                                viewModel.cameFromMarketplaceSpawning = true
                                                viewModel.navigateTo(ScreenState.Town)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                            modifier = Modifier.fillMaxWidth().height(32.dp),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text("🌀 RETURN TO TOWN", color = Color.Black, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Chat interaction button for NPCs
                if (isNearNpc && closestNpcState != null) {
                    val activeNpc = closestNpcState!!
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .navigationBarsPadding()
                            .padding(16.dp)
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xEA160D08)),
                            border = BorderStroke(1.5.dp, LightGoldColor),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.widthIn(max = 240.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = activeNpc.emoji, fontSize = 24.sp)
                                    Column {
                                        Text(text = activeNpc.displayName.uppercase(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                        Text(text = activeNpc.description, color = LightGoldColor, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Button(
                                    onClick = { viewModel.startNpcDialogue(activeNpc.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                    contentPadding = PaddingValues(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                        .background(
                                            brush = Brush.horizontalGradient(listOf(Color(0xFF8B6508), Color(0xFFB8860B))),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .border(BorderStroke(1.dp, Color.White), shape = RoundedCornerShape(8.dp))
                                ) {
                                    Text(text = "💬 CHAT & TALK", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }

                // Virtual Touch Joystick
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 32.dp)
                ) {
                    if (dragStartOffset != null && dragCurrentOffset != null) {
                        val dx = dragCurrentOffset!!.x - dragStartOffset!!.x
                        val dy = dragCurrentOffset!!.y - dragStartOffset!!.y
                        val dist = sqrt(dx * dx + dy * dy)
                        val angle = kotlin.math.atan2(dy, dx)
                        val limit = 85f
                        val jx = if (dist > limit) cos(angle) * limit else dx
                        val jy = if (dist > limit) sin(angle) * limit else dy

                        // Outer ring shadow and circle
                        Box(
                            modifier = Modifier
                                .size(130.dp)
                                .background(Color(0x33000000), shape = RoundedCornerShape(65.dp))
                                .border(1.5.dp, Color.White.copy(alpha = 0.4f), shape = RoundedCornerShape(65.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .offset(x = (jx / 1.5f).dp, y = (jy / 1.5f).dp)
                                    .align(Alignment.Center)
                                    .background(
                                        brush = Brush.radialGradient(listOf(LightGoldColor, Color(0xFF8B6508))),
                                        shape = RoundedCornerShape(27.dp)
                                    )
                                    .border(1.5.dp, Color.White, shape = RoundedCornerShape(27.dp))
                            )
                        }
                    } else {
                        // Standing idle virtual joy hint
                        Box(
                            modifier = Modifier
                                .size(130.dp)
                                .background(Color(0x1F000000), shape = RoundedCornerShape(65.dp))
                                .border(1.5.dp, Color.White.copy(alpha = 0.15f), shape = RoundedCornerShape(65.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "MOVE GENTLY",
                                color = Color.White.copy(alpha = 0.25f),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Dialog Chat Overlay
        if (npcDialogue != null) {
            NpcDialogueOverlay(
                dialogue = npcDialogue,
                selectedHero = viewModel.selectedHero,
                currentIndex = viewModel.dialogueTextIndex,
                isComplete = viewModel.isTypewritingComplete,
                onSkipOrNext = {
                    if (viewModel.dialogueTextIndex < npcDialogue.textList.size - 1) {
                        viewModel.dialogueTextIndex++
                    } else {
                        viewModel.activeNpcDialogue = null
                    }
                },
                onClose = {
                    viewModel.activeNpcDialogue = null
                }
            )
        }
    }
}
