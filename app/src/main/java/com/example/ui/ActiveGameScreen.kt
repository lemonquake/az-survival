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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.geometry.CornerRadius
import com.example.model.*
import com.example.data.SaveState
import com.example.viewmodel.GameViewModel
import com.example.model.ScreenState
import com.example.model.MapTheme
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// --- Dynamic Active Game loop Screen (Canvas + overlays) ---
@Composable
fun ActiveGameScreen(viewModel: GameViewModel) {
    val saveState by viewModel.saveState.collectAsStateWithLifecycle()
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val screenHeight = configuration.screenHeightDp.dp

    val infiniteTransition = rememberInfiniteTransition(label = "ultimate_runic")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(6000, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "rotation"
    )

    // Terrain and Obstacle Textures
    val grassForestTex = rememberAssetImage("grass_forest.png")
    val grassVolcanicTex = rememberAssetImage("grass_volcanic.png")
    val grassIceTex = rememberAssetImage("grass_ice.png")
    val grassDesertTex = rememberAssetImage("grass_desert.png")
    val dirtTex = rememberAssetImage("dirt.png")
    val roadTex = rememberAssetImage("road.png")
    val waterTex = rememberAssetImage("water.png")
    val cliffTex = rememberAssetImage("cliff.png")

    val treeForestTex = rememberAssetImage("tree_forest.png")
    val treeVolcanicTex = rememberAssetImage("tree_volcanic.png")
    val treeIceTex = rememberAssetImage("tree_ice.png")
    val treeDesertTex = rememberAssetImage("tree_desert.png")
    val rocksTex = rememberAssetImage("rocks.png")
    val rocksVolcanicTex = rememberAssetImage("rocks_volcanic.png")
    val rocksIceTex = rememberAssetImage("rocks_ice.png")
    val tallGrassTex = rememberAssetImage("tall_grass.png")
    val tallGrassDeadTex = rememberAssetImage("tall_grass_dead.png")

    var dragStartOffset by remember { mutableStateOf<Offset?>(null) }
    var dragCurrentOffset by remember { mutableStateOf<Offset?>(null) }

    // Pre-allocated / cached Paint objects to avoid memory allocations inside the canvas rendering loop
    val portalBluePaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.CYAN
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val portalRedPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.RED
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val peerNicknamePaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val chatBubbleBgPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#E01A0E05") // deep brown amber bubble
        }
    }
    val chatBubbleBorderPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#D4AF37")
            style = android.graphics.Paint.Style.STROKE
        }
    }
    val chatBubbleTextPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#FFFFE0")
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val floatingTextPaint = remember {
        android.graphics.Paint().apply {
            isFakeBoldText = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        dragStartOffset = offset
                        dragCurrentOffset = offset
                    },
                    onDragEnd = {
                        dragStartOffset = null
                        dragCurrentOffset = null
                        viewModel.moveJoystickX = 0f
                        viewModel.moveJoystickY = 0f
                    },
                    onDragCancel = {
                        dragStartOffset = null
                        dragCurrentOffset = null
                        viewModel.moveJoystickX = 0f
                        viewModel.moveJoystickY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val current = dragCurrentOffset ?: return@detectDragGestures
                        val next = current + dragAmount
                        dragCurrentOffset = next

                        val start = dragStartOffset ?: return@detectDragGestures
                        val dx = next.x - start.x
                        val dy = next.y - start.y
                        val len = sqrt(dx * dx + dy * dy)
                        if (len > 0.1f) {
                            // Normalize joystick
                            val radiusLimit = 85f
                            val factor = if (len > radiusLimit) radiusLimit / len else 1.0f
                            viewModel.moveJoystickX = (dx / radiusLimit) * factor
                            viewModel.moveJoystickY = (dy / radiusLimit) * factor
                        }
                    }
                )
            }
            .background(Color(0xFF1E331E)) // fallback grass dark background
    ) {
        // High Speed Game Graphics Render Engine Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val drawW = size.width
            val drawH = size.height
            val centerScreenX = drawW / 2f
            val centerScreenY = drawH / 2f
            val cameraZoom = 1.30f // Zoom in by at least 30%

            withTransform({
                scale(cameraZoom, cameraZoom, pivot = Offset(centerScreenX, centerScreenY))
            }) {
                // --- 1. Procedural Infinite Floor Map Background Layout ---
            val tileWidth = 140f
            val startCol = ((viewModel.playerX - centerScreenX) / tileWidth).toInt() - 1
            val endCol = ((viewModel.playerX + centerScreenX) / tileWidth).toInt() + 1
            val startRow = ((viewModel.playerY - centerScreenY) / tileWidth).toInt() - 1
            val endRow = ((viewModel.playerY + centerScreenY) / tileWidth).toInt() + 1

            for (col in startCol..endCol) {
                for (row in startRow..endRow) {
                    val tileX = col * tileWidth - viewModel.playerX + centerScreenX
                    val tileY = row * tileWidth - viewModel.playerY + centerScreenY

                    val tileHash = ((col * 8191 + row * 131071).absoluteValue) % 20
                    val theme = viewModel.currentMapTheme

                    GameSprites.drawThemeFloorTile(
                        scope = this,
                        theme = theme,
                        tileX = tileX,
                        tileY = tileY,
                        tileWidth = tileWidth,
                        tileHash = tileHash,
                        tickTimer = viewModel.tickTimerCycle,
                        runStageLevel = viewModel.runStageLevel
                    )

                    drawRect(
                        color = Color(0x0C000000),
                        topLeft = Offset(tileX, tileY),
                        size = Size(tileWidth, tileWidth),
                        style = Stroke(1f)
                    )
                }
            }

            // --- 1.5. Render Battle Map Obstacles (Procedural Unique Assets) ---
            synchronized(viewModel.battleObstacles) {
                viewModel.battleObstacles.forEach { obs ->
                    val ox = obs.x - viewModel.playerX + centerScreenX
                    val oy = obs.y - viewModel.playerY + centerScreenY
                    
                    if (ox > -100f && ox < drawW + 100f && oy > -150f && oy < drawH + 150f) {
                        val theme = viewModel.currentMapTheme
                        GameSprites.drawThemeObstacle(
                            scope = this,
                            theme = theme,
                            type = obs.type,
                            ox = ox,
                            oy = oy,
                            radius = obs.radius,
                            tickTimer = viewModel.tickTimerCycle,
                            runStageLevel = viewModel.runStageLevel
                        )
                    }
                }
            }

            // --- 2. Render On-Ground XP Jewels and Gold Coins ---
            synchronized(viewModel.xpGems) {
                viewModel.xpGems.forEach { gem ->
                    val x = gem.x - viewModel.playerX + centerScreenX
                    val y = gem.y - viewModel.playerY + centerScreenY
                    if (gem.isGold) {
                        // Polished ancient golden coins
                        drawCircle(DeepGoldColor, radius = 6.5f, center = Offset(x, y))
                        drawCircle(LightGoldColor, radius = 4f, center = Offset(x, y))
                    } else {
                        // Glowing teal emerald survival xp diamond crystals
                        val path = Path().apply {
                            moveTo(x, y - 8f)
                            lineTo(x + 5f, y)
                            lineTo(x, y + 8f)
                            lineTo(x - 5f, y)
                            close()
                        }
                        drawPath(path, color = Color(0xFF00E5FF))
                    }
                }
            }

            // --- 3. Render Ground Spell Area Pools ---
            synchronized(viewModel.groundSpellPools) {
                viewModel.groundSpellPools.forEach { pool ->
                    val px = pool.x - viewModel.playerX + centerScreenX
                    val py = pool.y - viewModel.playerY + centerScreenY
                    drawAnimatedSpellPool(pool, px, py, viewModel.tickTimerCycle)
                }
            }



            // --- 4. Render Active Projectiles ---
            synchronized(viewModel.activeProjectiles) {
                viewModel.activeProjectiles.forEach { proj ->
                    val x = proj.x - viewModel.playerX + centerScreenX
                    val y = proj.y - viewModel.playerY + centerScreenY
                    proj.let {
                        val originalX = it.x
                        val originalY = it.y
                        it.x = x
                        it.y = y
                        GameSprites.drawProjectile(this, it, viewModel.tickTimerCycle)
                        it.x = originalX
                        it.y = originalY
                    }
                }
            }

            // --- 5. Render Hordes of Encroaching Monsters ---
            synchronized(viewModel.activeMonsters) {
                viewModel.activeMonsters.forEach { monster ->
                    val mx = monster.x - viewModel.playerX + centerScreenX
                    val my = monster.y - viewModel.playerY + centerScreenY
                    
                    // HP Bar Indicator above monster head
                    val barWidth = monster.monsterType.size * 1.5f
                    val barTop = my - monster.monsterType.size * 1.1f - 8f
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(mx - barWidth / 2f, barTop),
                        size = Size(barWidth, 3.5f)
                    )
                    drawRect(
                        color = Color.Red,
                        topLeft = Offset(mx - barWidth / 2f, barTop),
                        size = Size(barWidth * (monster.currentHp / (monster.monsterType.maxHp * (1f + (viewModel.gameTimeTicks / 1000L).toInt() * 0.15f))).coerceIn(0f, 1f), 3.5f)
                    )

                    // Draw the core animated monster sprite
                    GameSprites.drawMonster(
                        scope = this,
                        monsterType = monster.monsterType,
                        x = mx,
                        y = my,
                        walkCycles = viewModel.tickTimerCycle,
                        isFrozen = monster.statusCooldown > viewModel.gameTimeTicks
                    )
                }
            }

            // --- 6. Draw Companion Element (Leash distance and following trail) ---
            val walkCycles = if (viewModel.isMoving) viewModel.tickTimerCycle else 0f
            val followAngle = if (viewModel.isFacingLeft) 0.3f else 3.4f
            val compX = centerScreenX + cos(followAngle) * 45f
            val compY = centerScreenY + sin(followAngle) * 45f + sin(viewModel.tickTimerCycle * 5f) * 10f
            GameSprites.drawCompanion(
                scope = this,
                companionType = viewModel.selectedCompanion,
                x = compX,
                y = compY,
                tickTimer = viewModel.tickTimerCycle
            )

            // --- 6.5. Draw Summoned Footmen (Greggy's ability) ---
            synchronized(viewModel.summonedFootmen) {
                viewModel.summonedFootmen.forEach { footman ->
                    val fx = footman.x - viewModel.playerX + centerScreenX
                    val fy = footman.y - viewModel.playerY + centerScreenY
                    
                    // Draw mini health bar above footman
                    val barWidth = 14f * density
                    val barTop = fy - 22f * density
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(fx - barWidth / 2f, barTop),
                        size = Size(barWidth, 2.5f * density)
                    )
                    drawRect(
                        color = Color(0xFF4CAF50), // Green for ally
                        topLeft = Offset(fx - barWidth / 2f, barTop),
                        size = Size(barWidth * (footman.currentHp / footman.maxHp).coerceIn(0f, 1f), 2.5f * density)
                    )

                    // Draw the core animated footman sprite scaled/styled as a smaller Ezekiel (ally)
                    withTransform({
                        scale(0.85f, 0.85f, pivot = Offset(fx, fy))
                    }) {
                        GameSprites.drawHero(
                            scope = this,
                            heroType = HeroType.EZEKIEL,
                            x = fx,
                            y = fy,
                            isFacingLeft = footman.isFacingLeft,
                            walkCycles = viewModel.tickTimerCycle * 1.2f,
                            isMoving = true,
                            hpPercent = footman.currentHp / footman.maxHp,
                            tickTimer = viewModel.tickTimerCycle,
                            attackAnimFactor = if (viewModel.gameTimeTicks - footman.lastAttackTime < 10) 1f else 0f,
                            selectedIdleState = 0
                        )
                    }
                }
            }

            // --- 7. Draw Core Hero Object in screen center (Static focus camera) ---
            GameSprites.drawHero(
                scope = this,
                heroType = viewModel.selectedHero,
                x = centerScreenX,
                y = centerScreenY,
                isFacingLeft = viewModel.isFacingLeft,
                walkCycles = walkCycles,
                isMoving = viewModel.isMoving,
                hpPercent = viewModel.playerHp / viewModel.playerMaxHp,
                tickTimer = viewModel.tickTimerCycle,
                attackAnimFactor = if (viewModel.isMoving && viewModel.gameTimeTicks % 40 < 15) 1f else 0f,
                selectedIdleState = if (viewModel.playerHp / viewModel.playerMaxHp < 0.35f) 3 else (viewModel.gameTimeTicks / 300 % 4).toInt()
            )

            // Draw player local reviving circle
            if (viewModel.isPlayerDowned && viewModel.playerReviveProgress > 0f) {
                val sizeProgress = 18f * density
                drawArc(
                    color = Color.White.copy(0.35f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(centerScreenX - sizeProgress, centerScreenY - sizeProgress),
                    size = Size(sizeProgress * 2f, sizeProgress * 2f),
                    style = Stroke(3f * density)
                )
                drawArc(
                    color = Color(0xFFFFD700), // golden savior light
                    startAngle = -90f,
                    sweepAngle = viewModel.playerReviveProgress * 360f,
                    useCenter = false,
                    topLeft = Offset(centerScreenX - sizeProgress, centerScreenY - sizeProgress),
                    size = Size(sizeProgress * 2f, sizeProgress * 2f),
                    style = Stroke(3.5f * density)
                )
            }

            // --- 7.5. Render Co-op Peers and Companions (Relatively mapped by camera) ---
            if (viewModel.isCoopMode) {
                synchronized(viewModel.coopPlayers) {
                    viewModel.coopPlayers.forEach { peer ->
                        val px = peer.x - viewModel.playerX + centerScreenX
                        val py = peer.y - viewModel.playerY + centerScreenY

                        // Draw peer teammate companion
                        val pFollowAngle = if (peer.isFacingLeft) 0.3f else 3.4f
                        val pCompX = px + cos(pFollowAngle) * 35f
                        val pCompY = py + sin(pFollowAngle) * 35f + sin(viewModel.tickTimerCycle * 5f) * 6f
                        GameSprites.drawCompanion(
                            scope = this,
                            companionType = peer.companionType,
                            x = pCompX,
                            y = pCompY,
                            tickTimer = viewModel.tickTimerCycle
                        )

                        // Draw peer teammate hero
                        GameSprites.drawHero(
                            scope = this,
                            heroType = peer.heroType,
                            x = px,
                            y = py,
                            isFacingLeft = peer.isFacingLeft,
                            walkCycles = if (peer.isMoving) peer.walkAnimFactor else 0f,
                            isMoving = peer.isMoving,
                            hpPercent = peer.currentHp / peer.maxHp,
                            tickTimer = viewModel.tickTimerCycle,
                            attackAnimFactor = if (peer.isMoving && viewModel.gameTimeTicks % 40 < 15) 1f else 0f,
                            selectedIdleState = if (peer.isDowned) 3 else (viewModel.gameTimeTicks / 300 % 4).toInt()
                        )

                        // Draw nickname above peer head
                        drawContext.canvas.nativeCanvas.apply {
                            peerNicknamePaint.textSize = 11f * density
                            drawText(peer.name + if (peer.isDowned) " [DOWNED! 🆘]" else "", px, py - 32f, peerNicknamePaint)
                        }

                        // Draw active Chat bubble text if present
                        if (peer.chatBubbleText.isNotEmpty() && peer.chatBubbleAge > 0) {
                            drawContext.canvas.nativeCanvas.apply {
                                chatBubbleBorderPaint.strokeWidth = 1.5f * density
                                chatBubbleTextPaint.textSize = 10f * density
                                val textY = py - 52f
                                val textWidth = chatBubbleTextPaint.measureText(peer.chatBubbleText)
                                val rectF = android.graphics.RectF(px - textWidth / 2f - 8f * density, textY - 14f * density, px + textWidth / 2f + 8f * density, textY + 6f * density)
                                drawRoundRect(rectF, 6f * density, 6f * density, chatBubbleBgPaint)
                                drawRoundRect(rectF, 6f * density, 6f * density, chatBubbleBorderPaint)
                                drawText(peer.chatBubbleText, px, textY, chatBubbleTextPaint)
                            }
                        }

                        // Draw reviving circular progress arc if teammate reviving peer
                        if (peer.isDowned && peer.reviveProgress > 0f) {
                            val sizeProgress = 16f * density
                            drawArc(
                                color = Color.White.copy(0.35f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(px - sizeProgress, py - sizeProgress),
                                size = Size(sizeProgress * 2f, sizeProgress * 2f),
                                style = Stroke(3f * density)
                            )
                            drawArc(
                                color = Color.Green,
                                startAngle = -90f,
                                sweepAngle = peer.reviveProgress * 360f,
                                useCenter = false,
                                topLeft = Offset(px - sizeProgress, py - sizeProgress),
                                size = Size(sizeProgress * 2f, sizeProgress * 2f),
                                style = Stroke(3.5f * density)
                            )
                        }
                    }
                }
            }

            // --- 8. Floating damage text and shiny elements ---
            synchronized(viewModel.floatingTexts) {
                viewModel.floatingTexts.forEach { text ->
                    val tx = text.x - viewModel.playerX + centerScreenX
                    val ty = text.y - viewModel.playerY + centerScreenY
                    
                    // Quick pop animation
                    val popFactor = (1f - text.ageFactor * 2.5f).coerceIn(0f, 1f)
                    val baseSize = if (text.isCrit) 20f else 14f
                    val scale = 1f + 0.6f * popFactor
                    
                    drawContext.canvas.nativeCanvas.apply {
                        floatingTextPaint.color = text.color.toArgb()
                        floatingTextPaint.textSize = baseSize * scale * density
                        floatingTextPaint.alpha = ((1f - text.ageFactor).coerceIn(0f, 1f) * 255).toInt()
                        drawText(text.text, tx, ty, floatingTextPaint)
                    }
                }
            }

            // --- 9. Dynamic active blast particles ---
            synchronized(viewModel.particles) {
                viewModel.particles.forEach { p ->
                    val px = p.x - viewModel.playerX + centerScreenX
                    val py = p.y - viewModel.playerY + centerScreenY
                    drawCircle(
                        color = p.color.copy(alpha = p.alpha),
                        radius = p.size * p.alpha,
                        center = Offset(px, py)
                    )
                }
            }

            // --- 9.5. Render Epic Ultimate Abilities Visual Animations ---
            if (viewModel.ultimateActiveDurationTicks > 0L && viewModel.activeUltimateHero != null) {
                val activeHero = viewModel.activeUltimateHero!!
                val ultLvl = viewModel.activeUltimateLevel
                val ultDuration = viewModel.ultimateActiveDurationTicks.toFloat()
                
                when (activeHero) {
                    HeroType.AZRIN -> {
                        val angle = if (viewModel.isFacingLeft) Math.PI.toFloat() else 0f
                        val progress = 1f - (ultDuration / 30f)
                        val arrowX = centerScreenX + cos(angle) * progress * 800f
                        val arrowY = centerScreenY + sin(angle) * progress * 800f
                        
                        drawCircle(
                            color = Color(0x33AEEA00),
                            radius = 60f + progress * 240f,
                            center = Offset(arrowX, arrowY)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.8f * (1f - progress)),
                            radius = 15f + progress * 60f,
                            center = Offset(arrowX, arrowY)
                        )
                    }
                    HeroType.AZRAEL -> {
                        val age = 120f - ultDuration
                        val cycle = (age / 12f).toInt()
                        val pulse = (age % 12f) / 12f
                        
                        val rng = java.util.Random(cycle.toLong() * 9999L)
                        val rx = centerScreenX + (rng.nextFloat() * 400f - 200f)
                        val ry = centerScreenY + (rng.nextFloat() * 400f - 200f)
                        
                        drawCircle(
                            color = Color(0xFFaa00ff).copy(alpha = 0.25f * (1f - pulse)),
                            radius = pulse * (100f + ultLvl * 20f),
                            center = Offset(rx, ry)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.6f * (1f - pulse)),
                            radius = pulse * (100f + ultLvl * 20f),
                            center = Offset(rx, ry),
                            style = Stroke(3f)
                        )
                    }
                    HeroType.EZEKIEL -> {
                        val angle = (viewModel.gameTimeTicks * 0.12f)
                        val hammerX = centerScreenX + cos(angle) * (110f + ultLvl * 10f)
                        val hammerY = centerScreenY + sin(angle) * (110f + ultLvl * 10f)
                        
                        drawCircle(
                            color = Color(0x22FFA000),
                            radius = 45f,
                            center = Offset(centerScreenX, centerScreenY)
                        )
                        drawCircle(
                            color = Color(0xFFFFD700),
                            radius = 45f,
                            center = Offset(centerScreenX, centerScreenY),
                            style = Stroke(2f)
                        )
                        
                        drawCircle(
                            color = Color(0xFFFFD700),
                            radius = 22f + ultLvl * 2f,
                            center = Offset(hammerX, hammerY)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 12f,
                            center = Offset(hammerX, hammerY)
                        )
                        drawLine(
                            color = Color(0xFFFFA000),
                            start = Offset(hammerX - 15f, hammerY),
                            end = Offset(hammerX + 15f, hammerY),
                            strokeWidth = 4f
                        )
                        drawLine(
                            color = Color(0xFFFFA000),
                            start = Offset(hammerX, hammerY - 15f),
                            end = Offset(hammerX, hammerY + 15f),
                            strokeWidth = 4f
                        )
                    }
                    HeroType.RAPHAEL -> {
                        val progress = ultDuration / 60f
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.75f * progress), Color(0xFFFFD700).copy(alpha = 0.4f * progress)),
                                center = Offset(centerScreenX, centerScreenY),
                                radius = drawW * 0.8f
                            ),
                            topLeft = Offset(0f, 0f),
                            size = Size(drawW, drawH)
                        )
                        
                        drawCircle(
                            color = Color.White,
                            radius = 80f * progress,
                            center = Offset(centerScreenX, centerScreenY)
                        )
                        drawCircle(
                            color = Color(0xFFFFD700),
                            radius = 120f * progress,
                            center = Offset(centerScreenX, centerScreenY),
                            style = Stroke(6f)
                        )
                    }
                    HeroType.AZAZEL -> {
                        val progress = 1f - (ultDuration / 150f)
                        val rotation = progress * 720f
                        
                        repeat(3) { idx ->
                            val offsetAngle = idx * 120 * (Math.PI / 180f) + rotation * (Math.PI / 180f)
                            val rx = centerScreenX + cos(offsetAngle).toFloat() * 160f
                            val ry = centerScreenY + sin(offsetAngle).toFloat() * 160f
                            
                            drawCircle(
                                color = Color.Black,
                                radius = 28f + ultLvl * 5f,
                                center = Offset(rx, ry)
                            )
                            drawCircle(
                                color = Color(0xFFaa00ff),
                                radius = (28f + ultLvl * 5f) * (1.1f + 0.1f * sin(viewModel.tickTimerCycle * 8f)),
                                center = Offset(rx, ry),
                                style = Stroke(4f)
                            )
                            repeat(4) { sIdx ->
                                val sRad = (28f + ultLvl * 5f) * (1.2f + sIdx * 0.3f)
                                drawArc(
                                    color = Color(0xFF00E5FF).copy(alpha = 0.4f),
                                    startAngle = sIdx * 90f + rotation,
                                    sweepAngle = 45f,
                                    useCenter = false,
                                    topLeft = Offset(rx - sRad, ry - sRad),
                                    size = Size(sRad * 2f, sRad * 2f),
                                    style = Stroke(1.5f)
                                )
                            }
                        }
                    }
                    HeroType.ONNEL -> {
                        val sx = viewModel.onnelSanctuaryX - viewModel.playerX + centerScreenX
                        val sy = viewModel.onnelSanctuaryY - viewModel.playerY + centerScreenY
                        val progress = ultDuration / 300f
                        
                        drawCircle(
                            color = Color(0x184CAF50),
                            radius = 200f,
                            center = Offset(sx, sy)
                        )
                        drawCircle(
                            color = Color(0xFF81C784).copy(alpha = 0.6f * progress),
                            radius = 200f,
                            center = Offset(sx, sy),
                            style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), rotationAngle))
                        )
                        drawCircle(
                            color = Color(0xFFFFD700).copy(alpha = 0.4f * progress),
                            radius = 120f,
                            center = Offset(sx, sy),
                            style = Stroke(1.5f)
                        )
                    }
                    HeroType.GREGGY -> {
                        val progress = 1f - (ultDuration / 40f)
                        drawCircle(
                            color = Color(0xFFFFD700).copy(alpha = 0.35f * (1f - progress)),
                            radius = progress * 350f,
                            center = Offset(centerScreenX, centerScreenY),
                            style = Stroke(5f)
                        )
                    }
                    HeroType.ALJAY -> {
                        val rng = java.util.Random((viewModel.gameTimeTicks / 5).toLong())
                        
                        repeat(5) {
                            val x1 = centerScreenX + (rng.nextFloat() * 800f - 400f)
                            val y1 = centerScreenY + (rng.nextFloat() * 600f - 300f)
                            val x2 = x1 + (rng.nextFloat() * 300f - 150f)
                            val y2 = y1 + (rng.nextFloat() * 300f - 150f)
                            
                            drawLine(
                                color = Color(0xFF00E5FF),
                                start = Offset(x1, y1),
                                end = Offset(x2, y2),
                                strokeWidth = 5f
                            )
                            drawLine(
                                color = Color.White,
                                start = Offset(x1, y1),
                                end = Offset(x2, y2),
                                strokeWidth = 2f
                            )
                        }
                    }
                }
            } // end of ultimate check
        } // end of withTransform
    } // end of Canvas

        // --- Heads-Up Display HUD indicators (Top panel alignment) ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            // Experience Progress Indicator Bar with gold border
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LV${viewModel.playerLevel}",
                    color = LightGoldColor,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(end = 8.dp)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(14.dp)
                        .background(Color(0xFF1B0C02), shape = RoundedCornerShape(7.dp))
                        .border(1.5.dp, DeepGoldColor, shape = RoundedCornerShape(7.dp))
                ) {
                    val progress = (viewModel.playerXp.toFloat() / viewModel.playerXpNeeded.toFloat()).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progress)
                            .background(
                                Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFF0288D1))),
                                shape = RoundedCornerShape(7.dp)
                            )
                    )
                    Text(
                        text = "${viewModel.playerXp}/${viewModel.playerXpNeeded} XP",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Player HP Bar, Timer, and Gold Info (Row 1 of stats)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // HP Bar container
                Box(
                    modifier = Modifier
                        .width(160.dp)
                        .height(16.dp)
                        .background(Color(0xFF1B0300), shape = RoundedCornerShape(8.dp))
                        .border(1.5.dp, DeepGoldColor, shape = RoundedCornerShape(8.dp))
                ) {
                    val hpRatio = (viewModel.playerHp / viewModel.playerMaxHp).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(hpRatio)
                            .background(Color(0xFFD84315), shape = RoundedCornerShape(8.dp))
                    )
                    Text(
                        text = "${viewModel.playerHp.toInt()} / ${viewModel.playerMaxHp.toInt()} HP",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // Wave Info & Sec Time Timer
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = DeepGoldColor, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = formatTime(viewModel.gameTimeTicks),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Gold Info
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.GeneratingTokens, contentDescription = null, tint = DeepGoldColor, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${viewModel.playerCoinsCollected}",
                        color = LightGoldColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Action Buttons aligned to the right (Row 2 of HUD)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        viewModel.characterUiActiveTab = 0
                        viewModel.isPaused = true
                        viewModel.showCharacterUi = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E1C0C)),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, DeepGoldColor),
                    modifier = Modifier.height(28.dp).testTag("character_ui_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Character UI",
                            tint = LightGoldColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "HERO",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Button(
                    onClick = {
                        viewModel.characterUiActiveTab = 3
                        viewModel.isPaused = true
                        viewModel.showCharacterUi = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF132F23)),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFF81C784)),
                    modifier = Modifier.height(28.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "🐾 PET",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Button(
                    onClick = {
                        viewModel.characterUiActiveTab = 6
                        viewModel.isPaused = true
                        viewModel.showCharacterUi = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E140B)),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, LightGoldColor),
                    modifier = Modifier.height(28.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "👤 PLAYER",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = {
                        viewModel.isPaused = true
                        viewModel.showPauseMenu = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3E2723)),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, DeepGoldColor),
                    modifier = Modifier.height(28.dp).testTag("pause_menu_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = "Pause Menu",
                            tint = LightGoldColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "PAUSE",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }

        // --- Responsive Joystick Touch Anchor overlay ---
        if (dragStartOffset != null) {
            val start = dragStartOffset!!
            val current = dragCurrentOffset ?: start
            val dx = current.x - start.x
            val dy = current.y - start.y
            val dist = sqrt(dx * dx + dy * dy)
            val radLimit = 85f
            val cappedOffset = if (dist > radLimit) {
                Offset((dx / dist) * radLimit, (dy / dist) * radLimit)
            } else {
                Offset(dx, dy)
            }

            val localDensity = androidx.compose.ui.platform.LocalDensity.current
            Box(
                modifier = Modifier
                    .offset(
                        x = with(localDensity) { start.x.toDp() } - 50.dp,
                        y = with(localDensity) { start.y.toDp() } - 50.dp
                    )
                    .size(100.dp)
            ) {
                // outer ring
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x33000000), shape = RoundedCornerShape(50.dp))
                        .border(2.dp, DeepGoldColor, shape = RoundedCornerShape(50.dp))
                )
                // knob
                Box(
                    modifier = Modifier
                        .offset(x = cappedOffset.x.dp / 3f, y = cappedOffset.y.dp / 3f)
                        .size(36.dp)
                        .align(Alignment.Center)
                        .background(
                            brush = Brush.verticalGradient(listOf(LightGoldColor, DeepGoldColor)),
                            shape = RoundedCornerShape(18.dp)
                        )
                )
            }
        } else {
            // Anchor instruction banner
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 60.dp)
                    .background(Color(0x66000000), shape = RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "DRAG ANYWHERE TO MOVE HERO",
                    color = Color.LightGray,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp
                )
            }
        }



        // --- Level Up Modal Overlay Choice (Highly detailed detailed dual-section RPG modal with green benefits!) ---
        androidx.compose.animation.AnimatedVisibility(
            visible = viewModel.showLevelUpOverlay,
            enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(250)) + slideInVertically(
                animationSpec = androidx.compose.animation.core.spring(
                    dampingRatio = androidx.compose.animation.core.Spring.DampingRatioHighBouncy,
                    stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                ),
                initialOffsetY = { it / 2 }
            ),
            exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(200)) + slideOutVertically(
                targetOffsetY = { it / 2 }
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xF2080503)) // Dark backdrop to pause play and focus visual attention
                    .padding(16.dp)
            ) {
                val passiveMetadata = remember {
                    mapOf(
                        "arrow_storm" to Pair("Ethereal Arrow Storm", "Gain signature arrow skill or boost projectile density."),
                        "flame_ring" to Pair("Flame Nova Ring", "Triggers floating explosive space expander orb rings of fire."),
                        "holy_cross" to Pair("Holy Cross Shield", "Unleashes bouncing boomerang golden crosses."),
                        "sun_ray" to Pair("Sun Ray Zap", "Spawns heavy fire flashes over nearby hostiles."),
                        "void_rift" to Pair("Gravitational Void Rift", "Spawns a purple black hole sucking enemies in and dealing continuous ticking damage."),
                        "frost_nova" to Pair("Frost Core Nova", "Renders horizontal frozen waves, completely freezing enemies and dealing splash damage."),
                        "meteor_strike" to Pair("Cataclysmic Meteor Strike", "Summons slow-falling fire meteors causing massive splash explosions upon collision."),
                        "electric_shock" to Pair("Coil Chain Lightning", "Shoots electrical chain bolts jumping through up to 3 monsters, stunning them."),
                        "toxic_cloud" to Pair("Acidic Toxic Cloud", "Spawns green poisonous gas fields dealing corrosive damage over time on the ground."),
                        "might" to Pair("Alchemist Might", "All outgoing damage and impacts are amplified by 10%."),
                        "armor" to Pair("Fortress Mail", "Take reduced damage from close combat collisions (-1.5 per hit)."),
                        "speed" to Pair("Fleetfoot Aura", "Agile leg speed moves you 8% faster on floor terrain."),
                        "regen" to Pair("Vitality Restore", "Slowly triggers passive cell self-regeneration (+0.5/sec)."),
                        "siphon" to Pair("Vampiric Touch", "Weapons have a 4% chance to lifesteal 2 health when hitting foes."),
                        "greed" to Pair("Merchant's Luck", "All gold and dollar chest yields inside the run are boosted +20%."),
                        "growth" to Pair("Scholar Book", "Earn 15% bonus experience from collected gemstones."),
                        "haste" to Pair("Chrono Sand Clock", "Ability recast periods and cooling are accelerated by 6%."),
                        "overforce" to Pair("Shockwave Boots", "Blows monsters backwards with increased visual impact (+25%)."),
                        "ignite" to Pair("Sulfura Spark", "All standard hits ignite targets dealing extra flame ticks.")
                    )
                }

                val getPassiveCurrentEffect: (String, Int) -> String = remember {
                    { id, level ->
                        when (id) {
                            "might" -> "Outgo dmg amp +${level * 10}%"
                            "armor" -> "Collision dmg -${level * 1.5} per hit"
                            "speed" -> "Mov speed +${level * 8}%"
                            "regen" -> "Regen +${level * 0.5} HP/sec"
                            "siphon" -> "Life lifesteal +${level * 4}% chance"
                            "greed" -> "Gold yields +${level * 20}%"
                            "growth" -> "Exp gems +${level * 15}%"
                            "haste" -> "Recast cooldown +${level * 6}%"
                            "overforce" -> "+${level * 4} knockback impact"
                            "ignite" -> "Burn hits deal +${level * 1.5} ticks"
                            "arrow_storm" -> "Arrow Storm active"
                            "flame_ring" -> "Flame Ring active"
                            "holy_cross" -> "Holy Cross active"
                            "sun_ray" -> "Sun Ray active"
                            "void_rift" -> "Void Rift active"
                            "frost_nova" -> "Frost Nova active"
                            "meteor_strike" -> "Meteor Strike active"
                            "electric_shock" -> "Volt Chain active"
                            "toxic_cloud" -> "Acid Pool active"
                            "flame_ring" -> "Flame Ring active"
                            "holy_cross" -> "Holy Shield active"
                            "sun_ray" -> "Sun Ray blast active"
                            else -> "Skill Lv.$level active"
                        }
                    }
                }

                val getPassiveNextBenefitText: (String, Int) -> String = remember {
                    { id, curLevel ->
                        when (id) {
                            "might" -> "+10% DMG"
                            "armor" -> "DMG -1.5 per hit"
                            "speed" -> "+8% Speed"
                            "regen" -> "+0.5 HP/s Regen"
                            "siphon" -> "+4% Lifesteal"
                            "greed" -> "+20% Gold"
                            "growth" -> "+15% EXP"
                            "haste" -> "-6% Cooldown"
                            "overforce" -> "+4 Knockback"
                            "ignite" -> "+1.5 Burn Dmg"
                            "arrow_storm" -> if (curLevel == 0) "NEW: Arrow Storm" else "+Density Upgrade"
                            "flame_ring" -> if (curLevel == 0) "NEW: Flame Ring" else "+Expansion Orbs"
                            "holy_cross" -> if (curLevel == 0) "NEW: Shield Cross" else "+Cross DMG"
                            "sun_ray" -> if (curLevel == 0) "NEW: Sun Zap" else "+Beams & Precision"
                            else -> "+1 Upgrade"
                        }
                    }
                }

                WoodGoldCard(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.95f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "⭐ LEVEL UP COMPLETED ⭐",
                            color = LightGoldColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Serif,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                        Text(
                            text = "YOUR POWER RISES TO LEVEL ${viewModel.playerLevel}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // --- SECTION A: CURRENT LEARNED TALENTS & SKILLS ---
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.align(Alignment.Start).padding(vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, tint = LightGoldColor, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ACTIVE CHRONICLES & UNLOCKED PASSIVES",
                                color = LightGoldColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }

                        val learnedPassives = viewModel.passiveAbilitiesMap.filter { it.value > 0 }
                        if (learnedPassives.isEmpty()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0x221E140B)),
                                border = BorderStroke(1.dp, Color(0x33FFC107)),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                            ) {
                                Text(
                                    text = "No passive talents learned inside this run yet. Choose your first talent below to initialize your chronicle!",
                                    color = Color.Gray,
                                    fontSize = 10.sp,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                                )
                            }
                        } else {
                            // 2-column dynamic list of learned talents
                            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                val list = learnedPassives.toList()
                                for (i in list.indices step 2) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                                        // Column 1
                                        Box(modifier = Modifier.weight(1f)) {
                                            val item = list[i]
                                            val meta = passiveMetadata[item.first] ?: Pair(item.first, "")
                                            LearnedTalentCard(
                                                id = item.first,
                                                name = meta.first,
                                                level = item.second,
                                                effect = getPassiveCurrentEffect(item.first, item.second)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        // Column 2
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (i + 1 < list.size) {
                                                val item = list[i + 1]
                                                val meta = passiveMetadata[item.first] ?: Pair(item.first, "")
                                                LearnedTalentCard(
                                                    id = item.first,
                                                    name = meta.first,
                                                    level = item.second,
                                                    effect = getPassiveCurrentEffect(item.first, item.second)
                                                )
                                            } else {
                                                Spacer(modifier = Modifier.fillMaxWidth())
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // --- SECTION B: CHOOSE NEW UPGRADE ---
                        JuicyLottieAnimation(
                            assetName = "victory_screen.json",
                            modifier = Modifier
                                .size(72.dp)
                                .align(Alignment.CenterHorizontally)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.align(Alignment.Start).padding(vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = LightGoldColor, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "MANIFEST UPGRADE (CHOOSE ONE)",
                                color = LightGoldColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }

                        // Display choices
                        viewModel.levelUpChoices.forEach { passive ->
                            val currentLevel = viewModel.passiveAbilitiesMap[passive.id] ?: 0
                            val isNew = currentLevel == 0

                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xDC1E140B)),
                                border = BorderStroke(1.5.dp, DeepGoldColor),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .bouncyClickable { viewModel.selectLevelUpPassiveOption(passive) }
                                    .testTag("passive_choice_${passive.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(Color(0x33000000), shape = RoundedCornerShape(18.dp))
                                    ) {
                                        Icon(
                                            imageVector = getAbilityIcons(passive.id),
                                            contentDescription = null,
                                            tint = LightGoldColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = passive.name,
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            
                                            if (isNew) {
                                                Box(
                                                    modifier = Modifier
                                                        .background(Color(0xFFE65100), shape = RoundedCornerShape(4.dp))
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                ) {
                                                    Text("NEW! 🆕", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                                }
                                            } else {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text("Lv.$currentLevel", color = Color.LightGray, fontSize = 9.sp)
                                                    Text(" ➜ ", color = Color.Gray, fontSize = 9.sp)
                                                    Text("Lv.${currentLevel + 1}", color = Color(0xFF00E676), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    Text(" (+1)", color = Color(0xFF00E676), fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                        Text(
                                            text = passive.description,
                                            color = Color.LightGray,
                                            fontSize = 9.sp,
                                            lineHeight = 11.sp,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    
                                    // Breathtaking green benefit pill
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0x111B5E20), shape = RoundedCornerShape(12.dp))
                                            .border(1.dp, Color(0xFF00E676), shape = RoundedCornerShape(12.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("📈 ", fontSize = 8.sp)
                                            Text(
                                                text = getPassiveNextBenefitText(passive.id, currentLevel),
                                                color = Color(0xFF00E676),
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 0.2.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- 3-Branch Weapon Upgrade Path Modal Selector ---
        if (viewModel.showUpgradePathOverlay) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCD000000))
                    .padding(24.dp)
            ) {
                WoodGoldCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "WEAPON UPGRADED!",
                        color = LightGoldColor,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Serif,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Text(
                        text = "CHOOSE ONE SPECIALIZED UPGRADE PATH BRANCH",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )

                    viewModel.upgradePathChoices.forEach { option ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0x1A000000)),
                            border = BorderStroke(2.dp, option.color),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clickable { viewModel.selectBranchUpgradePath(option) }
                                .testTag("path_option_${option.pathType.name}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(option.title, color = option.color, fontSize = 15.sp, fontWeight = FontWeight.Black)
                                    Box(
                                        modifier = Modifier
                                            .background(option.color.copy(alpha = 0.2f), shape = RoundedCornerShape(4.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(option.effectDescription, color = option.color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(option.description, color = Color.LightGray, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // --- 9.9. Floating ULTIMATE button overlay (bottom-right, beside Dash) ---
        val pulseScale by infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.08f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = androidx.compose.animation.core.tween(1200, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "pulse"
        )
        val finalScale = if (viewModel.ultimateCooldownTicks <= 0L) pulseScale else 1.0f

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 90.dp, end = 104.dp)
                .size(68.dp)
                .graphicsLayer(scaleX = finalScale, scaleY = finalScale)
                .background(Color(0xFF1E140B).copy(alpha = 0.85f), shape = RoundedCornerShape(34.dp))
                .border(2.dp, if (viewModel.ultimateCooldownTicks <= 0L) DeepGoldColor else Color.Gray.copy(alpha = 0.4f), shape = RoundedCornerShape(34.dp))
                .clip(RoundedCornerShape(34.dp))
                .clickable(enabled = viewModel.ultimateCooldownTicks <= 0L && !viewModel.isPlayerDowned && !viewModel.isPaused) {
                    viewModel.triggerUltimate()
                }
        ) {
            val ringColor = if (viewModel.ultimateCooldownTicks <= 0L) DeepGoldColor else Color.Gray.copy(alpha = 0.3f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                withTransform({
                    rotate(rotationAngle)
                }) {
                    drawCircle(
                        color = ringColor,
                        radius = size.minDimension / 2f - 4f,
                        style = Stroke(
                            width = 2.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f)
                        )
                    )
                }
            }

            if (viewModel.ultimateCooldownTicks > 0L) {
                val baseCd = viewModel.getBaseUltimateCooldownTicks(viewModel.selectedHero)
                val actualCd = (baseCd * (1f - (viewModel.getHeroLevel(viewModel.selectedHero) - 1) * 0.05f))
                val cooldownProgress = viewModel.ultimateCooldownTicks.toFloat() / actualCd
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = Color.Black.copy(alpha = 0.6f),
                        startAngle = -90f,
                        sweepAngle = cooldownProgress * 360f,
                        useCenter = true
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (viewModel.ultimateCooldownTicks > 0L) {
                    val secs = String.format("%.1f", viewModel.ultimateCooldownTicks / 60f)
                    Text(
                        text = "${secs}s",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                } else {
                    val ultIcon = when (viewModel.selectedHero) {
                        HeroType.AZRIN -> Icons.Default.AutoAwesome
                        HeroType.AZRAEL -> Icons.Default.FlashOn
                        HeroType.EZEKIEL -> Icons.Default.Shield
                        HeroType.RAPHAEL -> Icons.Default.Flare
                        HeroType.AZAZEL -> Icons.Default.BlurCircular
                        HeroType.ONNEL -> Icons.Default.AddModerator
                        HeroType.GREGGY -> Icons.Default.Campaign
                        HeroType.ALJAY -> Icons.Default.OfflineBolt
                    }
                    Icon(
                        imageVector = ultIcon,
                        contentDescription = "Ultimate",
                        tint = DeepGoldColor,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = "ULTIMATE",
                        color = DeepGoldColor,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // --- 10. Floating DASH button overlay (bottom-right) ---
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 90.dp, end = 24.dp)
                .size(68.dp)
                .background(Color(0xFF1E140B).copy(alpha = 0.8f), shape = RoundedCornerShape(34.dp))
                .border(2.dp, ImmersiveGoldDark, shape = RoundedCornerShape(34.dp))
                .clip(RoundedCornerShape(34.dp))
                .clickable(enabled = viewModel.dashCooldownTicks <= 0L && !viewModel.isPlayerDowned && !viewModel.isPaused) {
                    viewModel.triggerDash()
                }
        ) {
            if (viewModel.dashCooldownTicks > 0L) {
                val cooldownProgress = viewModel.dashCooldownTicks.toFloat() / viewModel.maxDashCooldownTicks.toFloat()
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = Color.Black.copy(alpha = 0.6f),
                        startAngle = -90f,
                        sweepAngle = cooldownProgress * 360f,
                        useCenter = true
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (viewModel.dashCooldownTicks > 0L) {
                    val secs = String.format("%.1f", viewModel.dashCooldownTicks / 60f)
                    Text(
                        text = "${secs}s",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = "Dash",
                        tint = LightGoldColor,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = "DASH",
                        color = LightGoldColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // --- Full Screen Boss Defeated Portal Choice Overlay ---
        androidx.compose.animation.AnimatedVisibility(
            visible = viewModel.showPortals,
            enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(300)) + slideInVertically(initialOffsetY = { -it / 3 }),
            exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(250)) + slideOutVertically(targetOffsetY = { it / 3 }),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xE60A0808)) // Dark premium overlay backdrop
                    .padding(24.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF261D15), Color(0xFF15100B))
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .border(
                            2.dp,
                            Brush.linearGradient(
                                listOf(Color(0xFFD4AF37), Color(0x33D4AF37), Color(0xFFFF5722))
                            ),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .padding(24.dp)
                ) {
                    Text(
                        text = "🏆 STAGE CLEAR!",
                        color = Color(0xFFFFD700), // Gold
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "The Stage Boss has been slain. Choose your path.",
                        color = Color.LightGray,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Option: Blue Portal (Return to Town)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0x3300E5FF)),
                            border = BorderStroke(2.dp, Color(0xFF00E5FF)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.enterBluePortal() }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .background(Color(0x1A00E5FF), shape = RoundedCornerShape(30.dp))
                                        .border(1.dp, Color(0xFF00E5FF), shape = RoundedCornerShape(30.dp))
                                ) {
                                    Text(
                                        text = "🌀",
                                        fontSize = 28.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "RETURN TO TOWN",
                                    color = Color(0xFF00E5FF),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Secure your current gold and retreat to purchase gear, weapons, or permanent upgrades.",
                                    color = Color(0xFFE0F7FA),
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.height(52.dp)
                                )
                            }
                        }

                        // Right Option: Red Portal (Go Down Deeper)
                        val nextLevel = viewModel.runStageLevel + 1
                        val isThemeChange = nextLevel % 3 == 1
                        val nextTheme = viewModel.getNextMapTheme(viewModel.currentRunMapTheme)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0x33FF1744)),
                            border = BorderStroke(2.dp, Color(0xFFFF1744)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.enterRedPortal() }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .background(Color(0x1AFF1744), shape = RoundedCornerShape(30.dp))
                                        .border(1.dp, Color(0xFFFF1744), shape = RoundedCornerShape(30.dp))
                                ) {
                                    Text(
                                        text = "👹",
                                        fontSize = 28.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "DESCEND DEEPER",
                                    color = Color(0xFFFF1744),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                val detailText = if (isThemeChange) {
                                    "Progress to Floor $nextLevel.\n✨ NEW THEME: ${nextTheme.displayName.uppercase()}! ✨"
                                } else {
                                    "Descend to Floor $nextLevel.\nKeep fighting in ${viewModel.currentRunMapTheme.displayName}."
                                }
                                Text(
                                    text = detailText,
                                    color = Color(0xFFFFEBEE),
                                    fontSize = 10.sp,
                                    lineHeight = 13.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.height(52.dp)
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
private fun LearnedTalentCard(id: String, name: String, level: Int, effect: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0x33000000)),
        border = BorderStroke(1.dp, Color(0x55FFC107)),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .background(Color(0x33000000), shape = RoundedCornerShape(12.dp))
            ) {
                Icon(
                    imageVector = getAbilityIcons(id),
                    contentDescription = null,
                    tint = LightGoldColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = "$name (Lv.$level)",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = effect,
                    color = Color.LightGray,
                    fontSize = 8.sp,
                    lineHeight = 10.sp
                )
            }
        }
    }
}

// --- Row Utility Extensions for Cards layout ---
@Composable
fun RowColumnScope(
    modifier: Modifier = Modifier,
    valignment: Alignment.Vertical = Alignment.CenterVertically,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier,
        verticalAlignment = valignment,
        content = content
    )
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAnimatedSpellPool(
    pool: com.example.model.GroundSpellPool,
    px: Float,
    py: Float,
    tickTimer: Float
) {
    val radius = pool.radius
    val sourceId = pool.sourceId
    val ageMs = System.currentTimeMillis() - pool.creationTime
    val lifePercent = (1f - (ageMs.toFloat() / pool.lifeSpanMs.toFloat())).coerceIn(0f, 1f)
    
    // Outer glow for all spells (fading over life)
    drawCircle(
        color = pool.color.copy(alpha = 0.08f * lifePercent),
        radius = radius * 1.2f,
        center = Offset(px, py)
    )

    when (sourceId) {
        "void_rift" -> {
            // 1. VOID RIFT: Menacing dark vortex / black hole
            val rotation = (tickTimer * -80f) % 360f
            // Draw central vacuum core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black, Color(0xFF1A0033), Color(0x00aa00ff)),
                    center = Offset(px, py),
                    radius = radius
                ),
                radius = radius,
                center = Offset(px, py)
            )
            // Rotating vortex arms
            withTransform({
                translate(px, py)
                rotate(rotation)
            }) {
                val path = Path().apply {
                    moveTo(0f, 0f)
                    cubicTo(-radius * 0.4f, -radius * 0.2f, -radius * 0.8f, radius * 0.1f, -radius, 0f)
                    cubicTo(-radius * 0.8f, radius * 0.3f, -radius * 0.3f, radius * 0.4f, 0f, 0f)
                }
                repeat(4) { i ->
                    withTransform({
                        rotate(i * 90f)
                    }) {
                        drawPath(path, color = Color(0xAAaa00ff))
                        drawPath(path, color = Color(0xEE00E5FF), style = Stroke(2f)) // glowing cyan edge
                    }
                }
            }
            // Pulsing central event horizon
            val pulse = radius * (0.2f + 0.05f * sin(tickTimer * 6f))
            drawCircle(
                color = Color(0xFFaa00ff),
                radius = pulse,
                center = Offset(px, py)
            )
            drawCircle(
                color = Color.White,
                radius = pulse * 0.5f,
                center = Offset(px, py)
            )
        }
        
        "toxic_cloud" -> {
            // 2. TOXIC CLOUD: Shifting green gas cloud
            val pulse = sin(tickTimer * 3.5f) * 6f
            val shiftX = cos(tickTimer * 2f) * 8f
            val shiftY = sin(tickTimer * 2f) * 8f
            
            // Multiple overlapping translucent green cloud circles
            val cloudColors = listOf(
                Color(0x3300E676),
                Color(0x447CB342),
                Color(0x3381C784)
            )
            
            cloudColors.forEachIndexed { i, color ->
                val angle = i * 120f + tickTimer * 25f
                val dx = px + cos(Math.toRadians(angle.toDouble()).toFloat()) * (radius * 0.25f) + shiftX
                val dy = py + sin(Math.toRadians(angle.toDouble()).toFloat()) * (radius * 0.25f) + shiftY
                val rad = radius * 0.7f + pulse * (1f - i * 0.1f)
                
                drawCircle(
                    color = color.copy(alpha = color.alpha * lifePercent),
                    radius = rad,
                    center = Offset(dx, dy)
                )
                drawCircle(
                    color = Color(0xFF00E676).copy(alpha = 0.3f * lifePercent),
                    radius = rad,
                    center = Offset(dx, dy),
                    style = Stroke(2f)
                )
            }
            
            // Rising animated toxic gas bubbles
            repeat(5) { idx ->
                val bubblePhase = (tickTimer * 1.5f + idx * 45f) % 360f
                val bRad = 3f + (idx % 3) * 2f
                val bx = px + sin(bubblePhase) * (radius * 0.5f) + (idx * 12f % (radius * 0.8f)) - radius * 0.4f
                val by = py - (bubblePhase / 360f) * radius + radius * 0.2f
                drawCircle(
                    color = Color(0xBB8E24AA), // purple bubbles
                    radius = bRad,
                    center = Offset(bx, by)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.8f),
                    radius = bRad * 0.3f,
                    center = Offset(bx - bRad * 0.2f, by - bRad * 0.2f)
                )
            }
        }
        
        "meteor_blast_pool", "flame_trail" -> {
            // 3. METEOR BLAST POOL & FLAME TRAIL: Cracked lava and rising flames
            // Draw scorched magma circle backdrop
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFF3D00), Color(0xFFFF9100), Color(0x00FF3D00)),
                    center = Offset(px, py),
                    radius = radius
                ),
                radius = radius,
                center = Offset(px, py)
            )
            
            // Magma cracks
            val numCracks = 6
            repeat(numCracks) { i ->
                val angle1 = Math.toRadians((i * (360f / numCracks)).toDouble()).toFloat()
                val angle2 = Math.toRadians((i * (360f / numCracks) + 30f).toDouble()).toFloat()
                val startX = px + cos(angle1) * (radius * 0.1f)
                val startY = py + sin(angle1) * (radius * 0.1f)
                val midX = px + cos(angle2) * (radius * 0.5f)
                val midY = py + sin(angle2) * (radius * 0.5f)
                val endX = px + cos(angle1) * (radius * 0.85f)
                val endY = py + sin(angle1) * (radius * 0.85f)
                
                drawLine(
                    color = Color(0xFFFFEA00), // bright yellow core cracks
                    start = Offset(startX, startY),
                    end = Offset(midX, midY),
                    strokeWidth = 3f
                )
                drawLine(
                    color = Color(0xFFFFEA00),
                    start = Offset(midX, midY),
                    end = Offset(endX, endY),
                    strokeWidth = 2f
                )
            }
            
            // Flame sparks / flares rising
            repeat(6) { idx ->
                val sparkTimer = tickTimer * 3.5f + idx * 60f
                val sx = px + cos(sparkTimer) * (radius * 0.4f + (idx * 5f % (radius * 0.4f)))
                val sy = py + sin(sparkTimer) * (radius * 0.4f + (idx * 5f % (radius * 0.4f))) - (sparkTimer % 15f)
                val sRad = 4f + sin(sparkTimer) * 2f
                drawCircle(
                    color = Color(0xFFFF9100),
                    radius = sRad,
                    center = Offset(sx, sy)
                )
                drawCircle(
                    color = Color(0xFFFFEA00),
                    radius = sRad * 0.5f,
                    center = Offset(sx, sy)
                )
            }
        }
        
        "ice_boom" -> {
            // 4. ICE BOOM: Glacial hex circle with a central snowflake
            val rotation = (tickTimer * 20f) % 360f
            // Outer frosty ring
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = 0.2f),
                radius = radius,
                center = Offset(px, py)
            )
            // Frost border ring
            drawCircle(
                color = Color(0xFFB2EBF2),
                radius = radius,
                center = Offset(px, py),
                style = Stroke(3f)
            )
            
            // Frost shards / spikes pointing outward
            repeat(8) { i ->
                val angle = Math.toRadians((i * 45f).toDouble()).toFloat()
                val startX = px + cos(angle) * (radius * 0.9f)
                val startY = py + sin(angle) * (radius * 0.9f)
                val endX = px + cos(angle) * (radius * 1.15f)
                val endY = py + sin(angle) * (radius * 1.15f)
                drawLine(
                    color = Color(0xFF00E5FF),
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = 4f
                )
                drawLine(
                    color = Color.White,
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = 1.5f
                )
            }
            
            // Central rotating snowflake
            withTransform({
                translate(px, py)
                rotate(rotation)
            }) {
                // Draw 6 snowflake arms
                repeat(6) { idx ->
                    withTransform({
                        rotate(idx * 60f)
                    }) {
                        // Main arm line
                        drawLine(Color.White, Offset(0f, 0f), Offset(radius * 0.7f, 0f), 3f)
                        // Side branches
                        drawLine(Color(0xFFE0F7FA), Offset(radius * 0.35f, 0f), Offset(radius * 0.5f, radius * 0.15f), 2f)
                        drawLine(Color(0xFFE0F7FA), Offset(radius * 0.35f, 0f), Offset(radius * 0.5f, -radius * 0.15f), 2f)
                        drawLine(Color(0xFFE0F7FA), Offset(radius * 0.55f, 0f), Offset(radius * 0.65f, radius * 0.1f), 2f)
                        drawLine(Color(0xFFE0F7FA), Offset(radius * 0.55f, 0f), Offset(radius * 0.65f, -radius * 0.1f), 2f)
                    }
                }
            }
        }
        
        "monsoon_flux" -> {
            // 5. MONSOON FLUX: Water whirlpool
            val swirlSpeed = (tickTimer * -120f) % 360f
            // Water base pool
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF00B0FF), Color(0xFF2979FF), Color(0x002979FF)),
                    center = Offset(px, py),
                    radius = radius
                ),
                radius = radius,
                center = Offset(px, py)
            )
            
            // Concentric expanding waves
            repeat(3) { idx ->
                val wavePhase = (tickTimer * 0.08f + idx * 0.33f) % 1.0f
                val waveRad = radius * wavePhase
                val waveAlpha = (1f - wavePhase) * 0.6f
                drawCircle(
                    color = Color(0xFFE0F7FA).copy(alpha = waveAlpha * lifePercent),
                    radius = waveRad,
                    center = Offset(px, py),
                    style = Stroke(3f)
                )
            }
            
            // Swirling water spiral arms
            withTransform({
                translate(px, py)
                rotate(swirlSpeed)
            }) {
                val path = Path().apply {
                    moveTo(0f, 0f)
                    quadraticTo(radius * 0.3f, -radius * 0.2f, radius * 0.8f, 0f)
                }
                repeat(4) { i ->
                    withTransform({
                        rotate(i * 90f)
                    }) {
                        drawPath(path, color = Color(0xFF00E5FF).copy(alpha = 0.6f), style = Stroke(4f))
                        drawPath(path, color = Color.White.copy(alpha = 0.8f), style = Stroke(1.5f))
                    }
                }
            }
        }
        
        else -> {
            // 6. DEFAULT / MAGIC CIRCLE: Runic rotating circles
            val rotation1 = (tickTimer * 30f) % 360f
            val rotation2 = (tickTimer * -45f) % 360f
            
            // Soft translucent spell pad
            drawCircle(
                color = pool.color.copy(alpha = 0.15f * lifePercent),
                radius = radius,
                center = Offset(px, py)
            )
            
            // Outer runic dashed ring (rotating clockwise)
            withTransform({
                translate(px, py)
                rotate(rotation1)
            }) {
                drawCircle(
                    color = pool.color.copy(alpha = 0.7f * lifePercent),
                    radius = radius,
                    style = Stroke(
                        width = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
                    )
                )
            }
            
            // Inner runic ring (rotating counter-clockwise)
            withTransform({
                translate(px, py)
                rotate(rotation2)
            }) {
                drawCircle(
                    color = pool.color.copy(alpha = 0.5f * lifePercent),
                    radius = radius * 0.65f,
                    style = Stroke(
                        width = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )
                )
                
                // Draw 4 runic tick lines pointing inward
                repeat(4) { i ->
                    withTransform({
                        rotate(i * 90f)
                    }) {
                        drawLine(
                            color = pool.color.copy(alpha = 0.8f * lifePercent),
                            start = Offset(radius * 0.5f, 0f),
                            end = Offset(radius * 0.65f, 0f),
                            strokeWidth = 2.5f
                        )
                    }
                }
            }
            
            // Glowing star shape in the center
            val scale = 0.9f + 0.1f * sin(tickTimer * 5f)
            withTransform({
                translate(px, py)
                scale(scale, scale, pivot = Offset.Zero)
            }) {
                val path = Path().apply {
                    moveTo(0f, -radius * 0.3f)
                    quadraticTo(0f, 0f, radius * 0.3f, 0f)
                    quadraticTo(0f, 0f, 0f, radius * 0.3f)
                    quadraticTo(0f, 0f, -radius * 0.3f, 0f)
                    quadraticTo(0f, 0f, 0f, -radius * 0.3f)
                    close()
                }
                drawPath(path, color = pool.color.copy(alpha = 0.8f * lifePercent))
                drawPath(path, color = Color.White.copy(alpha = 0.9f * lifePercent), style = Stroke(1f))
            }
        }
    }
}

