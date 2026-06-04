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
import kotlin.math.absoluteValue

@Composable
fun LeodonesResidenceScreen(viewModel: GameViewModel, saveState: SaveState?) {
    val gold = saveState?.gold ?: 0
    val npcDialogue = viewModel.activeNpcDialogue
    val context = LocalContext.current

    // Map Dimensions
    val mapWidth = 1448f
    val mapHeight = 1086f
    val zoom = 1.25f

    // Player Position States (Spawn near the center-top road gateway)
    var playerX by remember { mutableStateOf(720f) }
    var playerY by remember { mutableStateOf(180f) }
    var playerWalkCycle by remember { mutableStateOf(0f) }
    var playerTick by remember { mutableStateOf(0f) }
    var isPlayerFacingLeft by remember { mutableStateOf(false) }
    var isPlayerMoving by remember { mutableStateOf(false) }

    // Joystick Touch Drag States
    var dragStartOffset by remember { mutableStateOf<Offset?>(null) }
    var dragCurrentOffset by remember { mutableStateOf<Offset?>(null) }

    // Decode Bitmap in memory for pixel-level collision check
    val mapBitmap = remember {
        try {
            context.assets.open("south_map.png").use { inputStream ->
                BitmapFactory.decodeStream(inputStream)
            }
        } catch (e: Exception) {
            null
        }
    }

    // Textures Loader
    val mapOverlayTex = rememberAssetImage("south_map.png")
    val grassTex = rememberAssetImage("leodones_grass.png")
    val dirtTex = rememberAssetImage("leodones_dirt.png")
    val cobbleTex = rememberAssetImage("leodones_cobble.png")
    val brickTex = rememberAssetImage("leodones_brick.png")
    val gravelTex = rememberAssetImage("leodones_gravel.png")

    // Interactive Structures & Teleporters
    val structures = remember {
        listOf(
            TownStructure("Town Teleporter", "Gate leading back to Malasugue Town", "🌀", 720f, 80f, 60f, Color(0xFF00E5FF))
        )
    }

    // 9 NPCs in the family of Aljay positioned close to their corresponding structures
    val npcs = remember {
        listOf(
            TownNpcState("Gloria", "Gloria", "👵", "Aljay's Grandmother (Alex's Mother)", 320f, 380f, canWander = false),
            TownNpcState("Fe Guzman", "Fe Guzman", "👩‍💼", "Aljay's Aunt", 1000f, 500f, canWander = false),
            TownNpcState("Mimi", "Mimi", "👩", "Aljay's Cousin", 720f, 420f, canWander = true, speed = 0.9f),
            TownNpcState("Tina", "Tina", "👧", "Aljay's Cousin", 560f, 520f, canWander = true, speed = 1.0f),
            TownNpcState("Jun", "Jun", "🧑", "Aljay's Cousin (Male)", 880f, 520f, canWander = true, speed = 1.2f),
            TownNpcState("Sol", "Sol", "👵", "Aljay's Aunt", 420f, 750f, canWander = false),
            TownNpcState("Melchor", "Melchor", "👨‍💼", "Aljay's Uncle", 1050f, 820f, canWander = false),
            TownNpcState("Sam", "Sam", "👨‍🏫", "Aljay's Uncle", 660f, 920f, canWander = true, speed = 0.8f),
            TownNpcState("Tito Boy", "Tito Boy", "👴", "Aljay's Uncle", 150f, 980f, canWander = false)
        )
    }

    // Dynamic Pixel-Level and Circle Collision Checker
    fun isWalkable(x: Float, y: Float, bitmap: android.graphics.Bitmap?): Boolean {
        if (bitmap == null) return true
        val px = x.toInt().coerceIn(0, bitmap.width - 1)
        val py = y.toInt().coerceIn(0, bitmap.height - 1)
        val pixel = bitmap.getPixel(px, py)
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        // Walkable if pixel is white/light-grey (background of south_map.png)
        return (r > 230 && g > 230 && b > 230)
    }

    fun checkCollisions(newX: Float, newY: Float): Pair<Float, Float> {
        var cx = newX.coerceIn(40f, mapWidth - 40f)
        var cy = newY.coerceIn(40f, mapHeight - 40f)

        // Pixel-level sliding collision check against the structural obstacles
        if (!isWalkable(cx, playerY, mapBitmap)) {
            cx = playerX
        }
        if (!isWalkable(playerX, cy, mapBitmap)) {
            cy = playerY
        }

        // Circular collision check against NPCs (family members have collisions ON)
        npcs.forEach { npc ->
            val dx = cx - npc.x
            val dy = cy - npc.y
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < 36f) {
                val angle = kotlin.math.atan2(dy, dx)
                cx = npc.x + cos(angle) * 36f
                cy = npc.y + sin(angle) * 36f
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

            // Update player positions via joystick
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

            // Update wandering NPCs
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
                            val limit = 120f
                            val rx = (Math.random() * limit * 2 - limit).toFloat()
                            val ry = (Math.random() * limit * 2 - limit).toFloat()
                            val nextTargetX = (npc.initialX + rx).coerceIn(40f, mapWidth - 40f)
                            val nextTargetY = (npc.initialY + ry).coerceIn(40f, mapHeight - 40f)
                            
                            // Ensure the wander target is walkable
                            if (isWalkable(nextTargetX, nextTargetY, mapBitmap)) {
                                npc.targetX = nextTargetX
                                npc.targetY = nextTargetY
                            }
                        }
                    }
                }
            }

            // Find closest NPC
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

    // Layout pattern for Leodones Residence
    fun getTileTexture(col: Int, row: Int, numCols: Int, numRows: Int): ImageBitmap? {
        val centerX = numCols / 2
        val centerY = numRows / 2

        // Vertical road in the center
        val isVerticalRoad = (col - centerX).absoluteValue <= 2
        // Horizontal road in the middle
        val isHorizontalRoad = (row - centerY).absoluteValue <= 2

        if (isVerticalRoad || isHorizontalRoad) {
            return cobbleTex
        }

        // Top-left sector
        if (col < centerX - 2 && row < centerY - 2) {
            return if ((col + row) % 7 == 0) brickTex else grassTex
        }
        // Top-right sector
        if (col > centerX + 2 && row < centerY - 2) {
            return if ((col + row) % 5 == 0) gravelTex else grassTex
        }
        // Bottom-left sector
        if (col < centerX - 2 && row > centerY + 2) {
            return if ((col + row) % 6 == 0) dirtTex else grassTex
        }
        
        // Default garden grass
        return grassTex
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020101))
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
                    .background(Color(0xFF101B15))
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
                        onClick = { 
                            viewModel.cameFromLeodonesSpawning = true
                            viewModel.navigateTo(ScreenState.Town) 
                        },
                        modifier = Modifier
                            .size(34.dp)
                            .background(Color(0xFF040A06), shape = RoundedCornerShape(8.dp))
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
                            text = "LEODONES RESIDENCE",
                            color = LightGoldColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Leodones Clan | Aljay's Ancestral Family Ground",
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
                            .background(Color(0xFF020904), shape = RoundedCornerShape(10.dp))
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

            // --- VIEWPORT CANVAS ---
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
                                val nx = (npc.x - playerX) * zoom + drawW / 2f
                                val ny = (npc.y - playerY) * zoom + drawH / 2f
                                val dx = tapOffset.x - nx
                                val dy = tapOffset.y - ny
                                val dist = sqrt(dx * dx + dy * dy)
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

                        // 1. Tile 5 procedurally generated textures under the map structures
                        val tileSize = 96f
                        val numCols = (mapWidth / tileSize).toInt() + 1
                        val numRows = (mapHeight / tileSize).toInt() + 1
                        for (col in 0..numCols) {
                            for (row in 0..numRows) {
                                val tx = col * tileSize
                                val ty = row * tileSize
                                val screenTx = tx + cameraOffsetX
                                val screenTy = ty + cameraOffsetY

                                if (screenTx > -tileSize && screenTx < drawW + tileSize && screenTy > -tileSize && screenTy < drawH + tileSize) {
                                    val tex = getTileTexture(col, row, numCols, numRows)
                                    if (tex != null) {
                                        drawImage(
                                            image = tex,
                                            dstOffset = IntOffset(screenTx.toInt(), screenTy.toInt()),
                                            dstSize = IntSize(tileSize.toInt(), tileSize.toInt())
                                        )
                                    } else {
                                        drawRect(
                                            color = Color(0xFF1B4D22),
                                            topLeft = Offset(screenTx, screenTy),
                                            size = Size(tileSize, tileSize)
                                        )
                                    }
                                }
                            }
                        }

                        // 2. Draw map layout structures overlay (south_map.png transparent background)
                        if (mapOverlayTex != null) {
                            drawImage(
                                image = mapOverlayTex,
                                dstOffset = IntOffset(cameraOffsetX.toInt(), cameraOffsetY.toInt()),
                                dstSize = IntSize(mapWidth.toInt(), mapHeight.toInt())
                            )
                        }

                        // 3. Draw Teleporter Stone Landing Pad at (720f, 80f)
                        val port = structures[0]
                        val sx = port.x + cameraOffsetX
                        val sy = port.y + cameraOffsetY
                        drawCircle(
                            color = Color(0x9900E5FF),
                            radius = port.radius,
                            center = Offset(sx, sy)
                        )
                        drawCircle(
                            color = Color(0xFFFFD700),
                            radius = port.radius,
                            center = Offset(sx, sy),
                            style = Stroke(3.dp.toPx())
                        )
                        val swirlBreathe = 0.95f + cos(playerTick * 4f) * 0.05f
                        val swirlRad = port.radius * 0.7f * swirlBreathe
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF00E5FF), Color(0xFF006064), Color(0xFF000000)),
                                center = Offset(sx, sy),
                                radius = swirlRad * 1.2f
                            ),
                            radius = swirlRad,
                            center = Offset(sx, sy)
                        )

                        // 4. Render family NPCs (differentiated with hair/clothing styles)
                        npcs.sortedBy { it.y }.forEach { npc ->
                            val nx = npc.x + cameraOffsetX
                            val ny = npc.y + cameraOffsetY

                            if (nx > -50f && nx < drawW + 50f && ny > -50f && ny < drawH + 50f) {
                                val breathe = cos(playerTick * 4f + npc.x) * 0.05f
                                val legSwing = if (npc.isMoving) sin(npc.walkTimer * 10f) * 11f else 0f
                                val sWidth = 1f + breathe * 0.4f
                                val sHeight = 1f - breathe * 0.4f

                                // Shadow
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

                                    // Render custom clothing colors and bodies matching descriptions
                                    val clothesColor = when (npc.id) {
                                        "Gloria" -> Color(0xFFBA55D3)
                                        "Fe Guzman" -> Color(0xFFDC143C)
                                        "Mimi" -> Color(0xFF1E90FF)
                                        "Tina" -> Color(0xFFFF69B4)
                                        "Jun" -> Color(0xFF2E8B57)
                                        "Sol" -> Color(0xFFDAA520)
                                        "Melchor" -> Color(0xFF4682B4)
                                        "Sam" -> Color(0xFF008080)
                                        "Tito Boy" -> Color(0xFF8B4513)
                                        else -> Color.Gray
                                    }

                                    // Body block
                                    drawRect(clothesColor, topLeft = Offset(-8f, -10f), size = Size(16f, 20f))

                                    // Head skin
                                    drawCircle(Color(0xFFFFE0B2), radius = 7.5f, center = Offset(0f, -15f))
                                }
                            }
                        }

                        // 5. Render Hero & Companion
                        val heroCenterX = drawW / 2f
                        val heroCenterY = drawH / 2f

                        drawOval(
                            color = Color(0x99000000),
                            topLeft = Offset(heroCenterX - 16f, heroCenterY + 18f),
                            size = Size(32f, 10f)
                        )

                        GameSprites.drawHero(
                            scope = this,
                            heroType = viewModel.selectedHero,
                            x = heroCenterX,
                            y = heroCenterY,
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
                            x = heroCenterX - 36f * (if (isPlayerFacingLeft) -1f else 1f),
                            y = heroCenterY - 28f,
                            tickTimer = playerTick
                        )
                    }
                }

                // NPC Dialogue trigger button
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
                                .background(Color(0xE60D1E16), shape = RoundedCornerShape(8.dp))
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
                            colors = CardDefaults.cardColors(containerColor = Color(0xEA0D1E16)),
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

                // Teleporter details panel card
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
                            colors = CardDefaults.cardColors(containerColor = Color(0xEA0D1E16)),
                            border = BorderStroke(1.5.dp, Color(0xFF00B0FF)),
                            modifier = Modifier.width(220.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(text = "🌀", fontSize = 16.sp)
                                    Column {
                                        Text(text = activeStruct.name.uppercase(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                        Text(text = activeStruct.description, color = ImmersiveTextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { 
                                        viewModel.cameFromLeodonesSpawning = true
                                        viewModel.navigateTo(ScreenState.Town) 
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                    modifier = Modifier.fillMaxWidth().height(32.dp),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "🌀 RETURN TO TOWN",
                                        color = Color.Black,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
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
