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
import androidx.compose.ui.graphics.drawscope.clipPath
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlin.math.absoluteValue
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// ==========================================
// --- HIGH-FIDELITY TOWN SCREEN & NPCS SYSTEM ---
// ==========================================

// --- NPC Position Backed by Compose State for high-performance fluid renders ---
class TownNpcState(
    val id: String,
    val displayName: String,
    val emoji: String,
    val description: String,
    val initialX: Float,
    val initialY: Float,
    val canWander: Boolean,
    val speed: Float = 1.2f
) {
    var x by mutableStateOf(initialX)
    var y by mutableStateOf(initialY)
    var targetX by mutableStateOf(initialX)
    var targetY by mutableStateOf(initialY)
    var isFacingLeft by mutableStateOf(false)
    var walkTimer by mutableStateOf(0f)
    val isMoving get() = canWander && (kotlin.math.abs(x - targetX) > 8f || kotlin.math.abs(y - targetY) > 8f)
}

// --- High-Fidelity Solid Map Structures ---
data class TownStructure(
    val name: String,
    val description: String,
    val emoji: String,
    val x: Float,
    val y: Float,
    val radius: Float,
    val color: Color
)

// Helper function to dynamically calculate tile types for a highly detailed town layout
fun getTileType(col: Int, row: Int, numCols: Int, numRows: Int, mapSize: Float, mapSizeY: Float): String {
    val tileW = 140f
    val tileCenterX = col * tileW + tileW / 2f
    val tileCenterY = row * tileW + tileW / 2f
    val centerX = mapSize / 2f
    val centerY = mapSizeY / 2f

    // 1. Edge gateway openings for Teleporters (allow road to outer limits for smooth look & feel)
    val isNearVerticalRoad = (tileCenterX - centerX).absoluteValue < 140f
    val isNearHorizontalRoad = (tileCenterY - centerY).absoluteValue < 140f

    if (row == 0 && isNearVerticalRoad) return "road"
    if (row == numRows - 1 && isNearVerticalRoad) return "road"
    if (col == 0 && isNearHorizontalRoad) return "road"
    if (col == numCols - 1 && isNearHorizontalRoad) return "road"

    // 2. Map boundaries are always Cliff (grey borders / castle walls)
    if (col <= 0 || row <= 0 || col >= numCols - 1 || row >= numRows - 1) {
        return "cliff"
    }

    // 3. Central Circular Plaza
    val dx = tileCenterX - centerX
    val dy = tileCenterY - centerY
    val distToCenter = kotlin.math.sqrt(dx * dx + dy * dy)
    
    if (distToCenter < 280f) {
        return "flagstone"
    }

    // 4. Roads (Vertical & Horizontal Channels forming a cross)
    if (isNearVerticalRoad || isNearHorizontalRoad) {
        return "road"
    }

    // 5. Quadrants are grass lawns
    return "grass"
}

@Composable
fun TownScreen(viewModel: GameViewModel, saveState: SaveState?) {
    val gold = saveState?.gold ?: 0

    // Pre-allocated / cached Paint objects to avoid memory allocations inside the canvas rendering loop
    val structureLabelPaint = remember {
        android.graphics.Paint().apply {
            color = android.graphics.Color.WHITE
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = android.graphics.Paint.Align.CENTER
            alpha = 150
        }
    }

    // Town Map Configurations
    val townLvl = saveState?.townLevel ?: 1
    val mapSize = 1400f + (townLvl - 1) * 400f
    val mapSizeY = mapSize + 400f
    val centerX = mapSize / 2f
    val centerY = mapSizeY / 2f
    
    // Player Position States (Spawn dynamically centered on the road)
    var playerX by remember(townLvl) {
        mutableStateOf(centerX)
    }
    var playerY by remember(townLvl) {
        mutableStateOf(
            if (viewModel.cameFromMarketplaceSpawning) {
                200f
            } else if (viewModel.cameFromLeodonesSpawning) {
                mapSizeY - 200f
            } else {
                centerY + 200f
            }
        )
    }

    LaunchedEffect(Unit) {
        if (viewModel.cameFromMarketplaceSpawning) {
            viewModel.cameFromMarketplaceSpawning = false
        }
        if (viewModel.cameFromLeodonesSpawning) {
            viewModel.cameFromLeodonesSpawning = false
        }
    }
    var playerWalkCycle by remember { mutableStateOf(0f) }
    var playerTick by remember { mutableStateOf(0f) }
    var isPlayerFacingLeft by remember { mutableStateOf(false) }
    var isPlayerMoving by remember { mutableStateOf(false) }

    // Joystick Touch Drag States
    var dragStartOffset by remember { mutableStateOf<Offset?>(null) }
    var dragCurrentOffset by remember { mutableStateOf<Offset?>(null) }

    // Navigation and Sheets Overlay
    var activeMenuSheet by remember { mutableStateOf<String?>(null) } // null, "weapons", "remixer", "portal", "help", "town_upgrades"
    var placingDecoration by remember { mutableStateOf<String?>(null) }
    var activeBlessingToast by remember { mutableStateOf<String?>(null) }

    if (activeMenuSheet != null || placingDecoration != null) {
        BackHandler {
            if (placingDecoration != null) {
                placingDecoration = null
            } else {
                activeMenuSheet = null
            }
        }
    }

    val townSkin = saveState?.townSkin ?: "default"

    // Weather particles initialization
    var weatherParticles by remember {
        mutableStateOf(List(35) {
            Offset(
                (Math.random() * mapSize).toFloat(),
                (Math.random() * mapSizeY).toFloat()
            )
        })
    }

    // Structure Textures Loader
    val portalTex = rememberAssetImage("structure_portal.png")
    val hallTex = rememberAssetImage("structure_guild_hall.png")
    val forgeTex = rememberAssetImage("structure_blacksmith.png")
    val altarTex = rememberAssetImage("structure_altar.png")
    val apothecaryTex = rememberAssetImage("structure_apothecary.png")
    val cottageTex = rememberAssetImage("structure_cottage.png")
    val wellTex = rememberAssetImage("structure_well.png")
    val trainingTex = rememberAssetImage("structure_training.png")
    val caravanTex = rememberAssetImage("structure_caravan.png")
    val spireTex = rememberAssetImage("structure_spire.png")
    val obeliskTex = rememberAssetImage("structure_obelisk.png")

    // New Terrain and Obstacle Textures
    val grassForestTex = rememberAssetImage("town_grass_lawn.png") ?: rememberAssetImage("grass_forest.png")
    val grassVolcanicTex = rememberAssetImage("grass_volcanic.png")
    val grassIceTex = rememberAssetImage("grass_ice.png")
    val grassDesertTex = rememberAssetImage("grass_desert.png")
    val dirtTex = rememberAssetImage("town_dirt_alley.png") ?: rememberAssetImage("dirt.png")
    val roadTex = rememberAssetImage("town_road_cobble.png") ?: rememberAssetImage("road.png")
    val waterTex = rememberAssetImage("town_water_canal.png") ?: rememberAssetImage("water.png")
    val cliffTex = rememberAssetImage("town_wall_brick.png") ?: rememberAssetImage("cliff.png")
    val wallBrickTex = rememberAssetImage("town_wall_brick.png") ?: rememberAssetImage("wall_brick.png")
    val wallWoodTex = rememberAssetImage("town_shrub_hedge.png") ?: rememberAssetImage("wall_wood.png")
    val marketplaceFloorTex = rememberAssetImage("town_plaza_marble.png") ?: rememberAssetImage("marketplace_floor.png")
    val plazaGoldTex = rememberAssetImage("town_plaza_gold.png")

    val treeForestTex = rememberAssetImage("tree_forest.png")
    val treeVolcanicTex = rememberAssetImage("tree_volcanic.png")
    val treeIceTex = rememberAssetImage("tree_ice.png")
    val treeDesertTex = rememberAssetImage("tree_desert.png")
    val rocksTex = rememberAssetImage("rocks.png")
    val rocksVolcanicTex = rememberAssetImage("rocks_volcanic.png")
    val rocksIceTex = rememberAssetImage("rocks_ice.png")
    val tallGrassTex = rememberAssetImage("tall_grass.png")
    val tallGrassDeadTex = rememberAssetImage("tall_grass_dead.png")
    val streetLampTex = rememberAssetImage("street_lamp.png")

    val structureTextures = remember(portalTex, hallTex, forgeTex, altarTex, apothecaryTex, cottageTex, wellTex, trainingTex, caravanTex, spireTex, obeliskTex, streetLampTex) {
        mapOf(
            "Celestial Portal" to portalTex,
            "Sanctuary Guild Hall" to hallTex,
            "Blacksmith Cold Forge" to forgeTex,
            "Altar of Synaptic Remixing" to altarTex,
            "Healer Apothecary" to apothecaryTex,
            "Family Garden Cottage" to cottageTex,
            "Plaza Shrinewater Well" to wellTex,
            "Training Grounds" to trainingTex,
            "Merchant Caravan" to caravanTex,
            "Chrono Spire" to spireTex,
            "Aura Obelisk" to obeliskTex,
            "Street Lamp" to streetLampTex
        )
    }

    val structureCollisionKeys = remember {
        mapOf(
            "Celestial Portal" to "structure_portal",
            "Sanctuary Guild Hall" to "structure_guild_hall",
            "Blacksmith Cold Forge" to "structure_blacksmith",
            "Altar of Synaptic Remixing" to "structure_altar",
            "Healer Apothecary" to "structure_apothecary",
            "Family Garden Cottage" to "structure_cottage",
            "Plaza Shrinewater Well" to "structure_well",
            "Training Grounds" to "structure_training",
            "Merchant Caravan" to "structure_caravan",
            "Chrono Spire" to "structure_spire",
            "Aura Obelisk" to "structure_obelisk"
        )
    }

    // Parse placed decorations
    val placedDecorationsList = remember(saveState?.placedDecorations) {
        val list = mutableListOf<Triple<String, Float, Float>>()
        val decorsStr = saveState?.placedDecorations ?: ""
        if (decorsStr.isNotEmpty()) {
            decorsStr.split(",").forEach { part ->
                val tokens = part.split(":")
                if (tokens.size == 3) {
                    val type = tokens[0]
                    val x = tokens[1].toFloatOrNull() ?: 0f
                    val y = tokens[2].toFloatOrNull() ?: 0f
                    list.add(Triple(type, x, y))
                }
            }
        }
        list
    }

    // Top-level layout and animation metrics to eliminate redundant allocations inside loops
    val localDensity = androidx.compose.ui.platform.LocalDensity.current
    val infiniteTransition = rememberInfiniteTransition(label = "PromptBreathe")
    val breatheScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "Breathe"
    )
    val zoom = 1.25f

    // NPC State Dialogue reference
    val npcDialogue = viewModel.activeNpcDialogue

    // Build solid collisions
    // Build solid collisions
    val structures = remember(townLvl) {
        val list = mutableListOf(
            TownStructure("Celestial Portal", "Gateway to deep volatile active rifts", "🌀", centerX, centerY, 130f, Color(0xFF6A0DAD)),
            TownStructure("Sanctuary Guild Hall", "Legendary training temple of the Slayers", "🏰", centerX - 350f, centerY - 550f, 120f, Color(0xFF1F140C)),
            TownStructure("Blacksmith Cold Forge", "Industrial workshop of Master Forger Randy", "🌋", centerX + 350f, centerY - 300f, 110f, Color(0xFF3E1510)),
            TownStructure("Altar of Synaptic Remixing", "Neural re-weaving stone platform of Eufemia", "🔮", centerX - 350f, centerY - 300f, 110f, Color(0xFF1B033A)),
            TownStructure("Healer Apothecary", "Calming medical greenhouse clinic of Christine", "🌿", centerX + 350f, centerY + 300f, 110f, Color(0xFF0F3A22)),
            TownStructure("Family Garden Cottage", "Quiet rustic cabin and orchard field of Alex", "🏡", centerX - 350f, centerY + 300f, 110f, Color(0xFF5D4037)),
            TownStructure("Plaza Shrinewater Well", "Central spring of refreshing, pure elixir core", "⛲", centerX - 200f, centerY + 200f, 75f, Color(0xFF00B0FF)),
            TownStructure("North Teleporter", "Gate leading to Salmonan Marketplace", "🌀", centerX, 100f, 60f, Color(0xFF00E5FF)),
            TownStructure("South Teleporter", "Gate leading to Leodones Residence", "🌀", centerX, mapSizeY - 100f, 60f, Color(0xFF00E5FF)),
            TownStructure("East Teleporter", "Gate leading to Eastern Shores (Closed)", "🌀", mapSize - 100f, centerY, 60f, Color(0x8800E5FF)),
            TownStructure("West Teleporter", "Gate leading to Western Slopes (Closed)", "🌀", 100f, centerY, 60f, Color(0x8800E5FF)),
            
            // Strategic street lamps placed cleanly along roads
            TownStructure("Street Lamp", "A glowing street lamp", "💡", centerX - 145f, centerY - 400f, 15f, Color.Transparent),
            TownStructure("Street Lamp", "A glowing street lamp", "💡", centerX + 145f, centerY - 400f, 15f, Color.Transparent),
            TownStructure("Street Lamp", "A glowing street lamp", "💡", centerX - 145f, centerY + 400f, 15f, Color.Transparent),
            TownStructure("Street Lamp", "A glowing street lamp", "💡", centerX + 145f, centerY + 400f, 15f, Color.Transparent),
            TownStructure("Street Lamp", "A glowing street lamp", "💡", centerX - 400f, centerY - 145f, 15f, Color.Transparent),
            TownStructure("Street Lamp", "A glowing street lamp", "💡", centerX + 400f, centerY - 145f, 15f, Color.Transparent),
            TownStructure("Street Lamp", "A glowing street lamp", "💡", centerX - 400f, centerY + 145f, 15f, Color.Transparent),
            TownStructure("Street Lamp", "A glowing street lamp", "💡", centerX + 400f, centerY + 145f, 15f, Color.Transparent)
        )
        if (townLvl >= 2) {
            list.add(TownStructure("Training Grounds", "Tactical arena for strength exercises", "🛡️", centerX + 350f, centerY - 550f, 120f, Color(0xFF795548)))
        }
        if (townLvl >= 3) {
            list.add(TownStructure("Merchant Caravan", "Trading post for traveling merchants", "🛒", centerX + 350f, centerY + 550f, 125f, Color(0xFFFFB300)))
        }
        if (townLvl >= 4) {
            list.add(TownStructure("Chrono Spire", "Mystic watchtower distorting temporal speed", "⏳", centerX - 200f, centerY - 550f, 130f, Color(0xFF00B8D4)))
        }
        if (townLvl >= 5) {
            list.add(TownStructure("Aura Obelisk", "Celestial obelisk expanding user influence range", "💎", centerX + 200f, centerY + 550f, 130f, Color(0xFFD500F9)))
        }
        list
    }

    val townObstacles = remember(townLvl) {
        listOf(
            Triple("tree", centerX - 550f, centerY - 650f),
            Triple("tree", centerX - 550f, centerY - 450f),
            Triple("tree", centerX - 200f, centerY - 650f),
            Triple("tree", centerX + 550f, centerY - 650f),
            Triple("tree", centerX + 550f, centerY - 450f),
            Triple("tree", centerX + 200f, centerY - 650f),
            Triple("tree", centerX - 550f, centerY + 650f),
            Triple("tree", centerX - 550f, centerY + 450f),
            Triple("tree", centerX + 550f, centerY + 650f),
            Triple("tree", centerX + 550f, centerY + 450f),
            Triple("rocks", centerX - 450f, centerY - 250f),
            Triple("rocks", centerX + 450f, centerY - 250f),
            Triple("rocks", centerX - 450f, centerY + 250f),
            Triple("rocks", centerX + 450f, centerY + 250f)
        )
    }

    val townTallGrass = remember(townLvl) {
        listOf(
            Offset(centerX - 500f, centerY - 550f),
            Offset(centerX + 500f, centerY - 550f),
            Offset(centerX - 500f, centerY + 550f),
            Offset(centerX + 500f, centerY + 550f)
        )
    }

    val townFlowers = remember(townLvl) {
        listOf(
            Offset(centerX - 420f, centerY - 600f),
            Offset(centerX + 420f, centerY - 600f),
            Offset(centerX - 420f, centerY + 600f),
            Offset(centerX + 420f, centerY + 600f)
        )
    }

    // Interactive NPCs Initializations
    val npcs = remember(townLvl) {
        val list = mutableListOf(
            TownNpcState("Aljay", "Aljay", "👨‍💼", "Legendary Retired Warrior", centerX - 350f, centerY - 470f, canWander = false),
            TownNpcState("Airah", "Airah", "🧙‍♀️", "Dimension Chronogrid Sage", centerX - 140f, centerY, canWander = false),
            TownNpcState("Randy", "Randy", "👨‍🏭", "Master Guild Blacksmith", centerX + 280f, centerY - 250f, canWander = false),
            TownNpcState("Eufemia", "Eufemia", "👵", "Elder Synaptic Weaver", centerX - 280f, centerY - 250f, canWander = false),
            TownNpcState("Christine", "Christine", "👩‍⚕️", "Deep Sanctuary Healer", centerX + 280f, centerY + 250f, canWander = true, speed = 0.8f),
            TownNpcState("Alex", "Alex", "👴", "Cottage Orchard Patriarch", centerX - 290f, centerY + 250f, canWander = true, speed = 0.9f),
            TownNpcState("Jacqueline", "Jacqueline", "👵", "Cottage Orchard Matriarch", centerX - 190f, centerY + 310f, canWander = false),
            TownNpcState("Jocelyn", "Jocelyn", "💁‍♀️", "Plaza Rumor Weaver", centerX, centerY + 100f, canWander = true, speed = 1.3f),
            TownNpcState("Glaiza", "Glaiza", "👧", "Swift Scout Wind Runner", centerX + 300f, centerY, canWander = true, speed = 2.4f)
        )
        if (townLvl >= 2) {
            list.add(TownNpcState("Keith", "Trainer Keith", "🧑‍🏫", "Might Instructor", centerX + 350f, centerY - 470f, canWander = false))
        }
        if (townLvl >= 3) {
            list.add(TownNpcState("Garrick", "Merchant Garrick", "🏴‍☠️", "Black Market Caravaner", centerX + 350f, centerY + 470f, canWander = false))
        }
        if (townLvl >= 4) {
            list.add(TownNpcState("Elion", "Chrono Sage Elion", "🧙‍♂️", "Temporal Controller", centerX - 200f, centerY - 470f, canWander = false))
        }
        if (townLvl >= 5) {
            list.add(TownNpcState("Selene", "Priestess Selene", "🧝‍♀️", "Celestial Attuner", centerX + 200f, centerY + 470f, canWander = false))
        }
        list
    }

    // Polygon Point-in-Polygon Check (Ray-Casting Algorithm)
    fun isPointInPolygon(p: Offset, polygon: List<Offset>): Boolean {
        var inside = false
        var j = polygon.size - 1
        for (i in polygon.indices) {
            val vi = polygon[i]
            val vj = polygon[j]
            if ((vi.y > p.y) != (vj.y > p.y) &&
                (p.x < (vj.x - vi.x) * (p.y - vi.y) / (vj.y - vi.y) + vi.x)) {
                inside = !inside
            }
            j = i
        }
        return inside
    }

    fun isPointInPolygonOptimized(pX: Float, pY: Float, vertices: List<Offset>, obsX: Float, obsY: Float, scale: Float): Boolean {
        var inside = false
        var j = vertices.size - 1
        for (i in vertices.indices) {
            val viX = obsX + vertices[i].x * scale
            val viY = obsY + vertices[i].y * scale
            val vjX = obsX + vertices[j].x * scale
            val vjY = obsY + vertices[j].y * scale
            if ((viY > pY) != (vjY > pY) &&
                (pX < (vjX - viX) * (pY - viY) / (vjY - viY) + viX)) {
                inside = !inside
            }
            j = i
        }
        return inside
    }

    // Find closest point on line segment
    fun getClosestPointOnSegment(p: Offset, a: Offset, b: Offset): Offset {
        val abX = b.x - a.x
        val abY = b.y - a.y
        val apX = p.x - a.x
        val apY = p.y - a.y
        val abLenSq = abX * abX + abY * abY
        if (abLenSq == 0f) return a
        val t = ((apX * abX + apY * abY) / abLenSq).coerceIn(0f, 1f)
        return Offset(a.x + abX * t, a.y + abY * t)
    }

    // Find closest point on polygon boundary to push player out
    fun getClosestPointOnPolygon(p: Offset, polygon: List<Offset>): Offset {
        var minDist = Float.MAX_VALUE
        var closestPoint = p
        var j = polygon.size - 1
        for (i in polygon.indices) {
            val vi = polygon[i]
            val vj = polygon[j]
            val pt = getClosestPointOnSegment(p, vi, vj)
            val dx = p.x - pt.x
            val dy = p.y - pt.y
            val dist = kotlin.math.sqrt(dx * dx + dy * dy)
            if (dist < minDist) {
                minDist = dist
                closestPoint = pt
            }
            j = i
        }
        return closestPoint
    }

    fun getClosestPointOnPolygonOptimized(pX: Float, pY: Float, vertices: List<Offset>, obsX: Float, obsY: Float, scale: Float): Offset {
        var minDist = Float.MAX_VALUE
        var closestX = pX
        var closestY = pY
        var j = vertices.size - 1
        for (i in vertices.indices) {
            val viX = obsX + vertices[i].x * scale
            val viY = obsY + vertices[i].y * scale
            val vjX = obsX + vertices[j].x * scale
            val vjY = obsY + vertices[j].y * scale
            
            val abX = vjX - viX
            val abY = vjY - viY
            val apX = pX - viX
            val apY = pY - viY
            val abLenSq = abX * abX + abY * abY
            val ptX: Float
            val ptY: Float
            if (abLenSq == 0f) {
                ptX = viX
                ptY = viY
            } else {
                val t = ((apX * abX + apY * abY) / abLenSq).coerceIn(0f, 1f)
                ptX = viX + abX * t
                ptY = viY + abY * t
            }
            
            val dx = pX - ptX
            val dy = pY - ptY
            val dist = kotlin.math.sqrt(dx * dx + dy * dy)
            if (dist < minDist) {
                minDist = dist
                closestX = ptX
                closestY = ptY
            }
            j = i
        }
        return Offset(closestX, closestY)
    }

    // Helper Collision Bounds enforcement
    fun checkCollisions(newX: Float, newY: Float): Pair<Float, Float> {
        val tileW = 140f
        val numCols = (mapSize / tileW).toInt() + 1
        val numRows = (mapSizeY / tileW).toInt() + 1

        // Try moving X first
        var testX = newX.coerceIn(40f, mapSize - 40f)
        val colX = (testX / tileW).toInt()
        val rowX = (playerY / tileW).toInt()
        val tileX = getTileType(colX, rowX, numCols, numRows, mapSize, mapSizeY)
        if (tileX == "wall_brick" || tileX == "wall_wood" || tileX == "cliff" || tileX == "water") {
            testX = playerX
        }

        // Try moving Y next
        var testY = newY.coerceIn(40f, mapSizeY - 40f)
        val colY = (playerX / tileW).toInt()
        val rowY = (testY / tileW).toInt()
        val tileY = getTileType(colY, rowY, numCols, numRows, mapSize, mapSizeY)
        if (tileY == "wall_brick" || tileY == "wall_wood" || tileY == "cliff" || tileY == "water") {
            testY = playerY
        }
        
        var cx = testX
        var cy = testY

        // Collide against structure zones
        structures.forEach { s ->
            // Portal center, Well center, and Teleporters are walkable, others block
            if (s.name != "Celestial Portal" && s.name != "Plaza Shrinewater Well" && !s.name.endsWith("Teleporter")) {
                val key = structureCollisionKeys[s.name]
                val vertices = if (key != null) StructureCollisionData.polygons[key] else null
                
                if (vertices != null) {
                    val scale = s.radius + 12f
                    if (isPointInPolygonOptimized(cx, cy, vertices, s.x, s.y, scale)) {
                        val resolved = getClosestPointOnPolygonOptimized(cx, cy, vertices, s.x, s.y, scale)
                        cx = resolved.x
                        cy = resolved.y
                    }
                } else {
                    // Fallback to legacy radial circle collision
                    val dx = cx - s.x
                    val dy = cy - s.y
                    val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                    if (dist < s.radius + 18f) {
                        val angle = kotlin.math.atan2(dy, dx)
                        cx = s.x + kotlin.math.cos(angle) * (s.radius + 18f)
                        cy = s.y + kotlin.math.sin(angle) * (s.radius + 18f)
                    }
                }
            }
        }

        // Collide against static town obstacles (trees and rocks) using polygon contours
        townObstacles.forEach { (type, ox, oy) ->
            val polyKey = if (type == "tree") "tree" else "rocks"
            val vertices = StructureCollisionData.polygons[polyKey]
            val radius = if (type == "tree") 24f else 20f
            if (vertices != null) {
                val scale = radius + 12f
                if (isPointInPolygonOptimized(cx, cy, vertices, ox, oy, scale)) {
                    val resolved = getClosestPointOnPolygonOptimized(cx, cy, vertices, ox, oy, scale)
                    cx = resolved.x
                    cy = resolved.y
                }
            }
        }

        // Collide against placed decorations using polygon contours
        placedDecorationsList.forEach { (type, tx, ty) ->
            if (type == "cherry_tree" || type == "stone_statue" || type == "ancient_monolith") {
                val polyKey = when (type) {
                    "cherry_tree" -> "tree"
                    "stone_statue", "ancient_monolith" -> "rocks"
                    else -> null
                }
                val radius = when (type) {
                    "cherry_tree" -> 24f
                    "stone_statue" -> 20f
                    "ancient_monolith" -> 22f
                    else -> 0f
                }
                val vertices = if (polyKey != null) StructureCollisionData.polygons[polyKey] else null
                if (vertices != null) {
                    val scale = radius + 12f
                    if (isPointInPolygonOptimized(cx, cy, vertices, tx, ty, scale)) {
                        val resolved = getClosestPointOnPolygonOptimized(cx, cy, vertices, tx, ty, scale)
                        cx = resolved.x
                        cy = resolved.y
                    }
                }
            }
        }

        return Pair(cx, cy)
    }

    // Determine the Closest NPC in Range
    var closestNpcState by remember { mutableStateOf<TownNpcState?>(null) }
    var closestDistState by remember { mutableStateOf(9999f) }

    // Interactive Game Frame Tick Engine (keyed on Unit to avoid restart cancellation storm)
    LaunchedEffect(Unit) {
        while (true) {
            delay(16) // Smooth 60 FPS tick cycle
            playerTick += 0.04f

            // Update Player Coordinates based on Joystick state
            if (dragStartOffset != null && dragCurrentOffset != null) {
                val dx = dragCurrentOffset!!.x - dragStartOffset!!.x
                val dy = dragCurrentOffset!!.y - dragStartOffset!!.y
                val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                if (dist > 5f) {
                    val speedScalar = 7.5f // Increased to 7.5f for faster & smoother traversal
                    val ratio = minOf(dist / 85f, 1f)
                    val angle = kotlin.math.atan2(dy, dx)
                    
                    val moveX = playerX + kotlin.math.cos(angle) * speedScalar * ratio
                    val moveY = playerY + kotlin.math.sin(angle) * speedScalar * ratio

                    isPlayerFacingLeft = kotlin.math.cos(angle) < 0f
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

            // Update NPC positions & AI behaviors
            npcs.forEach { npc ->
                npc.walkTimer += 0.04f

                if (npc.canWander) {
                    val dx = npc.targetX - npc.x
                    val dy = npc.targetY - npc.y
                    val dist = kotlin.math.sqrt(dx * dx + dy * dy)

                    if (dist > 12f) {
                        val angle = kotlin.math.atan2(dy, dx)
                        npc.x += kotlin.math.cos(angle) * npc.speed
                        npc.y += kotlin.math.sin(angle) * npc.speed
                        npc.isFacingLeft = kotlin.math.cos(angle) < 0f
                    } else {
                        // Standing briefly then choosing a sensible target area
                        if (Math.random() < 0.015) {
                            val limit = when (npc.id) {
                                "Christine" -> 90f
                                "Alex" -> 110f
                                "Jocelyn" -> 160f
                                "Glaiza" -> 250f
                                else -> 100f
                            }
                            val rx = (Math.random() * limit * 2 - limit).toFloat()
                            val ry = (Math.random() * limit * 2 - limit).toFloat()
                            
                            // Bounds within map
                            val nextTargetX = (npc.initialX + rx).coerceIn(40f, mapSize - 40f)
                            val nextTargetY = (npc.initialY + ry).coerceIn(40f, mapSizeY - 40f)

                            npc.targetX = nextTargetX
                            npc.targetY = nextTargetY
                        }
                    }
                }
            }

            // Determine the Closest NPC in Range synchronously inside the physics loop
            var closest: TownNpcState? = null
            var minD = 9999f
            npcs.forEach { npc ->
                val dx = playerX - npc.x
                val dy = playerY - npc.y
                val d = kotlin.math.sqrt(dx * dx + dy * dy)
                if (d < minD) {
                    minD = d
                    closest = npc
                }
            }
            closestNpcState = closest
            closestDistState = minD

            // Update weather particles
            weatherParticles = weatherParticles.map { p ->
                val nextY = p.y + when (townSkin) {
                    "blossom" -> 1.5f + (Math.random() * 1.5).toFloat()
                    "hellfire" -> -(1.0f + (Math.random() * 1.5).toFloat())
                    "night" -> 0.5f + (Math.random() * 1.0).toFloat()
                    "cyber" -> -(2.0f + (Math.random() * 2.0).toFloat())
                    else -> 0f
                }
                val nextX = p.x + when (townSkin) {
                    "blossom" -> 0.8f + (Math.random() * 0.8).toFloat()
                    "hellfire" -> (Math.random() * 1.0 - 0.5).toFloat()
                    "night" -> (Math.random() * 0.8 - 0.4).toFloat()
                    "cyber" -> 0f
                    else -> 0f
                }
                
                // Wrap around map boundary
                val finalX = if (nextX < 0f) mapSize else if (nextX > mapSize) 0f else nextX
                val finalY = if (nextY < 0f) mapSizeY else if (nextY > mapSizeY) 0f else nextY
                
                Offset(finalX, finalY)
            }
        }
    }

    val isNearNpc = closestNpcState != null && closestDistState < 100f
    val isNearSpecialInteractive = closestNpcState != null && closestDistState < 150f
    val distToWell = kotlin.math.sqrt((playerX - (centerX - 200f)) * (playerX - (centerX - 200f)) + (playerY - (centerY + 200f)) * (playerY - (centerY + 200f)))
    val isNearWell = distToWell < 110f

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
            // --- TOP HEADER HUD (REDESIGNED) ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFF1E140B), Color(0xFF0C0805))
                        )
                    )
                    .drawBehind {
                        drawLine(
                            color = LightGoldColor.copy(alpha = 0.5f),
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    IconButton(
                        onClick = { viewModel.navigateTo(ScreenState.MainMenu) },
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color(0xFF1A0F07), shape = RoundedCornerShape(8.dp))
                            .border(1.2.dp, LightGoldColor.copy(alpha = 0.6f), shape = RoundedCornerShape(8.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Return",
                            tint = LightGoldColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "MALASUGUE TOWN",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 1.sp,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = LightGoldColor.copy(alpha = 0.3f),
                                    blurRadius = 4f
                                )
                            )
                        )
                        Text(
                            text = "Agdao Island • Stage ${viewModel.runStageLevel}",
                            color = ImmersiveTextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // HERO Profile Button
                    Button(
                        onClick = {
                            viewModel.characterUiActiveTab = 0
                            viewModel.showCharacterUi = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E1C0C)),
                        border = BorderStroke(1.2.dp, LightGoldColor.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = "🛡️ HERO",
                            color = LightGoldColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                    }

                    // PET Button
                    Button(
                        onClick = {
                            viewModel.characterUiActiveTab = 3 // Pet tab index
                            viewModel.showCharacterUi = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF132F23)),
                        border = BorderStroke(1.2.dp, Color(0xFF81C784).copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = "🐾 PET",
                            color = Color(0xFF81C784),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                    }

                    // PLAYER Button
                    Button(
                        onClick = {
                            viewModel.characterUiActiveTab = 6 // Player tab index
                            viewModel.showCharacterUi = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E140B)),
                        border = BorderStroke(1.2.dp, LightGoldColor.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = "👤 PLAYER",
                            color = LightGoldColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                    }

                    // GOLD Button (Interactive and fixed size to never shrink)
                    Button(
                        onClick = {
                            viewModel.characterUiActiveTab = 4 // Inventory tab index
                            viewModel.showCharacterUi = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0C0805)),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        border = BorderStroke(
                            1.5.dp,
                            Brush.linearGradient(
                                listOf(Color(0xFFFFD700), Color(0xFFFF8F00), Color(0xFFFFD700))
                            )
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .widthIn(min = 110.dp)
                            .height(34.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.wrapContentWidth()
                        ) {
                            Text(text = "🪙", fontSize = 13.sp)
                            Text(
                                text = "$gold",
                                color = LightGoldColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }


            // --- 2D CANVAS EXPLORATION GAME MAP viewport ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp))
                    .border(1.dp, ImmersiveBorder)
                    .pointerInput(placingDecoration) {
                        if (placingDecoration != null) {
                            detectTapGestures { offset ->
                                val drawW = size.width
                                val drawH = size.height
                                val worldX = playerX + (offset.x - drawW / 2f) / zoom
                                val worldY = playerY + (offset.y - drawH / 2f) / zoom

                                val cost = when (placingDecoration) {
                                    "stone_statue" -> 500
                                    "fire_brazier" -> 300
                                    "ancient_monolith" -> 800
                                    "cherry_tree" -> 600
                                    "guild_banner" -> 400
                                    else -> 0
                                }
                                viewModel.addPlacedDecoration(placingDecoration!!, worldX, worldY, cost)
                                placingDecoration = null
                            }
                        } else {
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
                    }
            ) {
                // High Performance Graphics Map Renderer (zoomed in for detail)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val drawW = size.width
                    val drawH = size.height

                    withTransform({
                        scale(zoom, zoom, pivot = Offset(drawW / 2f, drawH / 2f))
                    }) {
                        // Dynamic Camera: Centers player character in the viewport
                        val cameraOffsetX = drawW / 2f - playerX
                        val cameraOffsetY = drawH / 2f - playerY

                        // --- 1. FLOOR LEVEL: Green lawns and Cobblestone Roads ---
                        val townTileWidth = 140f
                        val numCols = (mapSize / townTileWidth).toInt() + 1
                        val numRows = (mapSizeY / townTileWidth).toInt() + 1

                        for (col in 0..numCols) {
                            for (row in 0..numRows) {
                                val tx = col * townTileWidth
                                val ty = row * townTileWidth
                                val screenTx = tx + cameraOffsetX
                                val screenTy = ty + cameraOffsetY

                                if (screenTx > -townTileWidth && screenTx < drawW + townTileWidth && screenTy > -townTileWidth && screenTy < drawH + townTileWidth) {
                                    val tileType = getTileType(col, row, numCols, numRows, mapSize, mapSizeY)
                                    val tex = when (tileType) {
                                        "cliff" -> cliffTex
                                        "road" -> roadTex
                                        "dirt" -> dirtTex
                                        "grass" -> grassForestTex
                                        "flagstone" -> marketplaceFloorTex ?: grassForestTex
                                        "wall_brick" -> wallBrickTex
                                        "wall_wood" -> wallWoodTex
                                        else -> grassForestTex
                                    }
                                    
                                    if (tex != null) {
                                        // Draw base tile
                                        drawImage(
                                            image = tex,
                                            dstOffset = IntOffset(screenTx.toInt(), screenTy.toInt()),
                                            dstSize = IntSize(townTileWidth.toInt(), townTileWidth.toInt())
                                        )

                                        // Castle wall visual details (3D merlons & drop shadow)
                                        if (tileType == "cliff") {
                                            val battlementColor = Color(0xFF262423)
                                            val outlineColor = Color(0xFF8B6B23).copy(alpha = 0.5f)

                                            // Draw 3 battlement blocks on the upper edge of each wall tile for a 2.5D visual boundary
                                            repeat(3) { mIdx ->
                                                val mX = screenTx + mIdx * (townTileWidth / 3f) + 5f
                                                drawRect(
                                                    color = battlementColor,
                                                    topLeft = Offset(mX, screenTy.toFloat() - 6f),
                                                    size = Size(townTileWidth / 3f - 10f, 10f)
                                                )
                                                drawRect(
                                                    color = outlineColor,
                                                    topLeft = Offset(mX, screenTy.toFloat() - 6f),
                                                    size = Size(townTileWidth / 3f - 10f, 10f),
                                                    style = Stroke(1.dp.toPx())
                                                )
                                            }

                                            // Draw bottom shadow representing wall height
                                            drawRect(
                                                color = Color(0x55000000),
                                                topLeft = Offset(screenTx.toFloat(), screenTy + townTileWidth - 14f),
                                                size = Size(townTileWidth, 14f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // --- 1.5. DRAW PLAZA CIRCLE AND GOLD TRIM ON TOP OF BASE TILES ---
                        val plazaCenterX = centerX + cameraOffsetX
                        val plazaCenterY = centerY + cameraOffsetY
                        val plazaRadius = 280f

                        // Smooth Circular Plaza Clip Mask
                        try {
                            val circlePath = Path().apply {
                                addOval(androidx.compose.ui.geometry.Rect(
                                    center = Offset(plazaCenterX, plazaCenterY),
                                    radius = plazaRadius
                                ))
                            }

                            clipPath(circlePath) {
                                val gridStartX = ((centerX - plazaRadius) / townTileWidth).toInt() - 1
                                val gridEndX = ((centerX + plazaRadius) / townTileWidth).toInt() + 1
                                val gridStartY = ((centerY - plazaRadius) / townTileWidth).toInt() - 1
                                val gridEndY = ((centerY + plazaRadius) / townTileWidth).toInt() + 1

                                for (col in gridStartX..gridEndX) {
                                    for (row in gridStartY..gridEndY) {
                                        val tx = col * townTileWidth
                                        val ty = row * townTileWidth
                                        val screenTx = tx + cameraOffsetX
                                        val screenTy = ty + cameraOffsetY
                                        if (marketplaceFloorTex != null) {
                                            drawImage(
                                                image = marketplaceFloorTex,
                                                dstOffset = IntOffset(screenTx.toInt(), screenTy.toInt()),
                                                dstSize = IntSize(townTileWidth.toInt(), townTileWidth.toInt())
                                            )
                                        }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            // Fallback: draw solid plaza backing if clipPath fails
                            drawCircle(
                                color = Color(0xFF1E140B),
                                radius = plazaRadius,
                                center = Offset(plazaCenterX, plazaCenterY)
                            )
                        }

                        // Smooth Gold Star border ring clip mask
                        try {
                            val goldRingPath = Path().apply {
                                addOval(androidx.compose.ui.geometry.Rect(
                                    center = Offset(plazaCenterX, plazaCenterY),
                                    radius = plazaRadius
                                ))
                                addOval(androidx.compose.ui.geometry.Rect(
                                    center = Offset(plazaCenterX, plazaCenterY),
                                    radius = plazaRadius - 20f
                                ))
                                fillType = PathFillType.EvenOdd
                            }

                            clipPath(goldRingPath) {
                                val gridStartX = ((centerX - plazaRadius) / townTileWidth).toInt() - 1
                                val gridEndX = ((centerX + plazaRadius) / townTileWidth).toInt() + 1
                                val gridStartY = ((centerY - plazaRadius) / townTileWidth).toInt() - 1
                                val gridEndY = ((centerY + plazaRadius) / townTileWidth).toInt() + 1

                                for (col in gridStartX..gridEndX) {
                                    for (row in gridStartY..gridEndY) {
                                        val tx = col * townTileWidth
                                        val ty = row * townTileWidth
                                        val screenTx = tx + cameraOffsetX
                                        val screenTy = ty + cameraOffsetY
                                        if (plazaGoldTex != null) {
                                            drawImage(
                                                image = plazaGoldTex,
                                                dstOffset = IntOffset(screenTx.toInt(), screenTy.toInt()),
                                                dstSize = IntSize(townTileWidth.toInt(), townTileWidth.toInt())
                                            )
                                        }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            // Fallback: draw a flat gold stroke ring if clipPath EvenOdd fails
                            drawCircle(
                                color = Color(0xFFD4AF37),
                                radius = plazaRadius - 10f,
                                center = Offset(plazaCenterX, plazaCenterY),
                                style = Stroke(width = 20f)
                            )
                        }

                        // Fine Gold outline strokes to frame the plaza beautifully
                        drawCircle(
                            color = Color(0xFFD4AF37), // Premium Gold
                            radius = plazaRadius,
                            center = Offset(plazaCenterX, plazaCenterY),
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = Color(0xFFD4AF37),
                            radius = plazaRadius - 20f,
                            center = Offset(plazaCenterX, plazaCenterY),
                            style = Stroke(width = 1.5.dp.toPx())
                        )

                        // --- 2. DECORATIVE TALL GRASS AND OBJECTS ---
                        townTallGrass.forEach { grassPos ->
                            val gx = grassPos.x + cameraOffsetX
                            val gy = grassPos.y + cameraOffsetY
                            val tex = if (townSkin == "hellfire") tallGrassDeadTex else tallGrassTex
                            if (tex != null && gx > -30 && gx < drawW + 30 && gy > -30 && gy < drawH + 30) {
                                drawImage(
                                    image = tex,
                                    dstOffset = IntOffset((gx - 20f).toInt(), (gy - 20f).toInt()),
                                    dstSize = IntSize(40, 40)
                                )
                            }
                        }

                        // --- 2.2. DECORATIVE FLOWERS ---
                        townFlowers.forEach { flowerPos ->
                            val fx = flowerPos.x + cameraOffsetX
                            val fy = flowerPos.y + cameraOffsetY
                            if (fx > -20 && fx < drawW + 20 && fy > -20 && fy < drawH + 20) {
                                // Draw a stem/leaves
                                drawLine(Color(0xFF2E7D32), Offset(fx, fy), Offset(fx, fy + 8f), strokeWidth = 2f)
                                // Draw petals (a small cluster)
                                val petalColor = when (((flowerPos.x + flowerPos.y).toInt() % 3)) {
                                    0 -> Color(0xFFFF4081) // Pink
                                    1 -> Color(0xFFFFEB3B) // Yellow
                                    else -> Color(0xFFE040FB) // Purple
                                }
                                drawCircle(petalColor, radius = 4f, center = Offset(fx - 2f, fy - 2f))
                                drawCircle(petalColor, radius = 4f, center = Offset(fx + 2f, fy - 2f))
                                drawCircle(petalColor, radius = 4f, center = Offset(fx, fy + 2f))
                                // Center
                                drawCircle(Color.White, radius = 2.5f, center = Offset(fx, fy - 1f))
                            }
                        }

                        // --- 2.5. STATIC TREES AND ROCKS OBSTACLES ---
                        townObstacles.forEach { (type, ox, oy) ->
                            val dx = ox + cameraOffsetX
                            val dy = oy + cameraOffsetY
                            
                            if (dx > -50 && dx < drawW + 50 && dy > -100 && dy < drawH + 100) {
                                if (type == "tree") {
                                    val tex = if (townSkin == "hellfire") treeVolcanicTex else treeForestTex
                                    if (tex != null) {
                                        drawOval(
                                            color = Color(0x66000000),
                                            topLeft = Offset(dx - 24f, dy + 12f),
                                            size = Size(48f, 12f)
                                        )
                                        drawImage(
                                            image = tex,
                                            dstOffset = IntOffset((dx - 40f).toInt(), (dy - 80f).toInt()),
                                            dstSize = IntSize(80, 100)
                                        )
                                    }
                                } else {
                                    val tex = if (townSkin == "hellfire") rocksVolcanicTex else rocksTex
                                    if (tex != null) {
                                        drawOval(
                                            color = Color(0x66000000),
                                            topLeft = Offset(dx - 20f, dy + 10f),
                                            size = Size(40f, 10f)
                                        )
                                        drawImage(
                                            image = tex,
                                            dstOffset = IntOffset((dx - 30f).toInt(), (dy - 30f).toInt()),
                                            dstSize = IntSize(60, 60)
                                        )
                                    }
                                }
                            }
                        }

                        // --- 2.8. ELEGANT GOLDEN ROAD BORDERS ---
                        val roadBorderColor = Color(0xFFD4AF37).copy(alpha = 0.8f) // Premium Gold
                        val borderStroke = 3.dp.toPx()
                        
                        // North-South Highway left/right borders (excluding intersection and central circular plaza)
                        // Top segment
                        drawLine(roadBorderColor, Offset(centerX - 140f + cameraOffsetX, 0f + cameraOffsetY), Offset(centerX - 140f + cameraOffsetX, centerY - 280f + cameraOffsetY), borderStroke)
                        drawLine(roadBorderColor, Offset(centerX + 140f + cameraOffsetX, 0f + cameraOffsetY), Offset(centerX + 140f + cameraOffsetX, centerY - 280f + cameraOffsetY), borderStroke)
                        // Bottom segment
                        drawLine(roadBorderColor, Offset(centerX - 140f + cameraOffsetX, centerY + 280f + cameraOffsetY), Offset(centerX - 140f + cameraOffsetX, mapSizeY + cameraOffsetY), borderStroke)
                        drawLine(roadBorderColor, Offset(centerX + 140f + cameraOffsetX, centerY + 280f + cameraOffsetY), Offset(centerX + 140f + cameraOffsetX, mapSizeY + cameraOffsetY), borderStroke)
                        
                        // East-West Highway top/bottom borders (excluding intersection and central circular plaza)
                        // Left segment
                        drawLine(roadBorderColor, Offset(0f + cameraOffsetX, centerY - 140f + cameraOffsetY), Offset(centerX - 280f + cameraOffsetX, centerY - 140f + cameraOffsetY), borderStroke)
                        drawLine(roadBorderColor, Offset(0f + cameraOffsetX, centerY + 140f + cameraOffsetY), Offset(centerX - 280f + cameraOffsetX, centerY + 140f + cameraOffsetY), borderStroke)
                        // Right segment
                        drawLine(roadBorderColor, Offset(centerX + 280f + cameraOffsetX, centerY - 140f + cameraOffsetY), Offset(mapSize + cameraOffsetX, centerY - 140f + cameraOffsetY), borderStroke)
                        drawLine(roadBorderColor, Offset(centerX + 280f + cameraOffsetX, centerY + 140f + cameraOffsetY), Offset(mapSize + cameraOffsetX, centerY + 140f + cameraOffsetY), borderStroke)

                    // --- 3. STRUCTURE GROUND FLOORS & TILES INTERIORS ---
                    structures.forEach { s ->
                        val sx = s.x + cameraOffsetX
                        val sy = s.y + cameraOffsetY

                        // Check visibility bounds
                        if (sx > -s.radius && sx < drawW + s.radius && sy > -s.radius && sy < drawH + s.radius) {
                            val tex = structureTextures[s.name]
                            if (tex != null) {
                                // Draw high-fidelity PNG structure texture!
                                drawImage(
                                    image = tex,
                                    dstOffset = IntOffset((sx - s.radius).toInt(), (sy - s.radius).toInt()),
                                    dstSize = IntSize((s.radius * 2).toInt(), (s.radius * 2).toInt())
                                )
                                
                                // Add glow effect for street lamp
                                if (s.name == "Street Lamp") {
                                    val pulse = 0.9f + cos(playerTick * 3f) * 0.1f
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(Color(0x88FFEB3B), Color(0x22FFEB3B), Color(0x00FFEB3B)),
                                            center = Offset(sx, sy - s.radius * 0.3f), // Glow from the top lamp portion
                                            radius = 90f * pulse
                                        ),
                                        radius = 90f * pulse,
                                        center = Offset(sx, sy - s.radius * 0.3f)
                                    )
                                }

                                // Overlay active crimson swirling portal effect on top of Celestial Portal image!
                                if (s.name == "Celestial Portal") {
                                    val swirlBreathe = 0.95f + kotlin.math.cos(playerTick * 5f) * 0.08f
                                    val swirlRad = s.radius * 0.45f * swirlBreathe
                                    // Pulse red/crimson center portal core
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(Color(0xFFFF1744), Color(0xFFD50000), Color.Transparent),
                                            center = Offset(sx, sy),
                                            radius = swirlRad * 1.3f
                                        ),
                                        radius = swirlRad,
                                        center = Offset(sx, sy)
                                    )
                                    // Spin crimson sparkles ring
                                    drawCircle(
                                        color = Color(0xFFFF8A80).copy(alpha = 0.7f),
                                        radius = swirlRad * 0.7f,
                                        center = Offset(sx, sy),
                                        style = Stroke(width = 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), playerTick * -80f))
                                    )
                                }
                            } else {
                                // Fallback to procedural vector shape!
                                when (s.name) {
                                    "Celestial Portal" -> {
                                        // Portal Stone Platform
                                        drawCircle(
                                            color = Color(0xFF0F0B18),
                                            radius = s.radius,
                                            center = Offset(sx, sy)
                                        )
                                        drawCircle(
                                            color = DeepGoldColor,
                                            radius = s.radius,
                                            center = Offset(sx, sy),
                                            style = Stroke(3.dp.toPx())
                                        )

                                        // Spooky runic pillars surrounding the portal
                                        repeat(8) { idx ->
                                            val angleRad = (idx * 2 * Math.PI / 8).toFloat()
                                            val px = sx + kotlin.math.cos(angleRad) * (s.radius + 15f)
                                            val py = sy + kotlin.math.sin(angleRad) * (s.radius + 15f)

                                            // Pillar Shadow
                                            drawOval(
                                                color = Color(0x77000000),
                                                topLeft = Offset(px - 10f, py - 4f),
                                                size = Size(20f, 15f)
                                            )
                                            // Pillar stone cylinders
                                            drawCircle(
                                                color = Color(0xFF423530),
                                                radius = 10f,
                                                center = Offset(px, py - 18f)
                                            )
                                            drawCircle(
                                                color = LightGoldColor,
                                                radius = 10f,
                                                center = Offset(px, py - 18f),
                                                style = Stroke(1.5.dp.toPx())
                                            )
                                            // Glowing purple runic cap
                                            drawCircle(
                                                color = Color(0xFFE040FB),
                                                radius = 4f,
                                                center = Offset(px, py - 18f)
                                            )
                                        }

                                        // SWIRLING PORTAL EFFECT IN THE PLATFORM CORE
                                        val swirlBreathe = 0.95f + kotlin.math.cos(playerTick * 5f) * 0.08f
                                        val swirlRad = s.radius * 0.7f * swirlBreathe
                                        // Deep void base
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(Color(0xFFFF00FF), Color(0xFF4B0082), Color(0xFF000000)),
                                                center = Offset(sx, sy),
                                                radius = swirlRad * 1.2f
                                            ),
                                            radius = swirlRad,
                                            center = Offset(sx, sy)
                                        )
                                        // Ring sparkles
                                        drawCircle(
                                            color = Color(0xFF00E5FF).copy(alpha = 0.5f),
                                            radius = swirlRad * 0.5f,
                                            center = Offset(sx, sy),
                                            style = Stroke(width = 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), playerTick * -100f))
                                        )
                                    }

                                    "Blacksmith Cold Forge" -> {
                                        // Industrial metal brick area
                                        drawRoundRect(
                                            color = Color(0xFF38231E),
                                            topLeft = Offset(sx - s.radius, sy - s.radius),
                                            size = Size(s.radius * 2, s.radius * 2),
                                            cornerRadius = CornerRadius(20f, 20f)
                                        )
                                        // Forge Gold perimeter line
                                        drawRoundRect(
                                            color = Color(0xFFFFA000),
                                            topLeft = Offset(sx - s.radius, sy - s.radius),
                                            size = Size(s.radius * 2, s.radius * 2),
                                            cornerRadius = CornerRadius(20f, 20f),
                                            style = Stroke(2.dp.toPx())
                                        )

                                        // Lava furnace
                                        val furnaceLavaBreathe = 0.85f + kotlin.math.sin(playerTick * 6f) * 0.15f
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(Color(0xFFFFEB3B), Color(0xFFFF5722), Color(0xFF3E1510)),
                                                center = Offset(sx + 35f, sy - 30f),
                                                radius = 45f
                                            ),
                                            radius = 40f * furnaceLavaBreathe,
                                            center = Offset(sx + 35f, sy - 30f)
                                        )

                                        // Steel Anvil shape
                                        val anvilPath = Path().apply {
                                            moveTo(sx - 40f, sy + 25f)
                                            lineTo(sx + 40f, sy + 25f)
                                            lineTo(sx + 20f, sy + 15f)
                                            lineTo(sx + 25f, sy - 5f)
                                            lineTo(sx - 30f, sy - 5f)
                                            lineTo(sx - 20f, sy + 15f)
                                            close()
                                        }
                                        drawPath(anvilPath, color = Color(0xFF607D8B)) // Steel body
                                        drawPath(anvilPath, color = Color.White, style = Stroke(1.dp.toPx())) // anvil reflection
                                    }

                                    "Altar of Synaptic Remixing" -> {
                                        // Magic circle runic floor
                                        drawCircle(
                                            color = Color(0xFF130A24),
                                            radius = s.radius,
                                            center = Offset(sx, sy)
                                        )
                                        drawCircle(
                                            color = Color(0xFF8E24AA),
                                            radius = s.radius,
                                            center = Offset(sx, sy),
                                            style = Stroke(2.5.dp.toPx())
                                        )
                                        // Glowing magic concentric rings
                                        drawCircle(
                                            color = Color(0xFF00FFFF).copy(alpha = 0.6f),
                                            radius = s.radius * 0.7f,
                                            center = Offset(sx, sy),
                                            style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 15f), playerTick * 40f))
                                        )

                                        // Floating Cosmic Crystal at core
                                        val cryHover = kotlin.math.sin(playerTick * 4f) * 12f
                                        val crystalOffset = Offset(sx, sy - 20f + cryHover)
                                        val cryPath = Path().apply {
                                            moveTo(crystalOffset.x, crystalOffset.y - 30f)
                                            lineTo(crystalOffset.x + 15f, crystalOffset.y)
                                            lineTo(crystalOffset.x, crystalOffset.y + 30f)
                                            lineTo(crystalOffset.x - 15f, crystalOffset.y)
                                            close()
                                        }
                                        drawPath(
                                            brush = Brush.verticalGradient(listOf(Color(0xFF00E5FF), Color(0xFFD500F9))),
                                            path = cryPath
                                        )
                                        drawCircle(
                                            color = Color.White,
                                            radius = 3f,
                                            center = crystalOffset
                                        )
                                    }

                                    "Sanctuary Guild Hall" -> {
                                        // Giant Fortress floor
                                        drawRoundRect(
                                            color = Color(0xFF261D15),
                                            topLeft = Offset(sx - s.radius, sy - s.radius * 0.7f),
                                            size = Size(s.radius * 2, s.radius * 1.4f),
                                            cornerRadius = CornerRadius(15f, 15f)
                                        )
                                        drawRoundRect(
                                            color = LightGoldColor,
                                            topLeft = Offset(sx - s.radius, sy - s.radius * 0.7f),
                                            size = Size(s.radius * 2, s.radius * 1.4f),
                                            cornerRadius = CornerRadius(15f, 15f),
                                            style = Stroke(2.dp.toPx())
                                        )

                                        // Royal red greeting carpet in the middle
                                        drawRect(
                                            color = Color(0xFFB71C1C),
                                            topLeft = Offset(sx - 35f, sy - s.radius * 0.7f + 5f),
                                            size = Size(70f, s.radius * 1.4f - 10f)
                                        )

                                        // Ancient Guardian Statues bases left and right
                                        drawCircle(Color(0xFF5D4037), radius = 15f, center = Offset(sx - 80f, sy - 15f))
                                        drawCircle(Color(0xFF5D4037), radius = 15f, center = Offset(sx + 80f, sy - 15f))
                                    }

                                    "Healer Apothecary" -> {
                                        // Greenhouse herbal garden grass zone
                                        drawCircle(
                                            color = Color(0xFF0B2416),
                                            radius = s.radius,
                                            center = Offset(sx, sy)
                                        )
                                        drawCircle(
                                            color = Color(0xFF2E7D32),
                                            radius = s.radius,
                                            center = Offset(sx, sy),
                                            style = Stroke(2.5.dp.toPx())
                                        )

                                        // Garden flower rows
                                        repeat(5) { i ->
                                            val fx = sx - 60f + (i * 30f)
                                            drawCircle(Color(0xFFFF4081), radius = 4f, center = Offset(fx, sy - 40f))
                                            drawCircle(Color(0xFFE040FB), radius = 4f, center = Offset(fx + 10f, sy))
                                            drawCircle(Color(0xFF00E5FF), radius = 4f, center = Offset(fx - 15f, sy + 40f))
                                        }
                                    }

                                    "Family Garden Cottage" -> {
                                        // Cozy log cabin facade
                                        drawRoundRect(
                                            color = Color(0xFF4E342E),
                                            topLeft = Offset(sx - s.radius, sy - s.radius * 0.7f),
                                            size = Size(s.radius * 2, s.radius * 1.4f),
                                            cornerRadius = CornerRadius(12f, 12f)
                                        )
                                        // Shaded wooden columns spacing
                                        repeat(4) { i ->
                                            val colX = sx - s.radius + 15f + i * 65f
                                            drawRect(
                                                color = Color(0xFF27120E),
                                                topLeft = Offset(colX, sy - s.radius * 0.7f),
                                                size = Size(8f, s.radius * 1.4f)
                                            )
                                        }
                                    }

                                    "Plaza Shrinewater Well" -> {
                                        // Circular stone well
                                        drawCircle(color = Color(0xFF37474F), radius = s.radius, center = Offset(sx, sy))
                                        drawCircle(color = Color(0xFFB0BEC5), radius = s.radius, center = Offset(sx, sy), style = Stroke(3.dp.toPx()))
                                        
                                        // Glowing Cyan Refreshing Mineral Water inside
                                        val waterPulse = 0.96f + kotlin.math.sin(playerTick * 3f) * 0.04f
                                        drawCircle(
                                            color = Color(0xFF00E5FF),
                                            radius = (s.radius - 8f) * waterPulse,
                                            center = Offset(sx, sy)
                                        )
                                    }

                                    "Training Grounds" -> {
                                        // Wooden fence / base area
                                        drawRoundRect(
                                            color = Color(0xFF5D4037),
                                            topLeft = Offset(sx - s.radius, sy - s.radius * 0.8f),
                                            size = Size(s.radius * 2f, s.radius * 1.6f),
                                            cornerRadius = CornerRadius(10f, 10f),
                                            style = Stroke(3.dp.toPx())
                                        )
                                        // Colorful banners
                                        drawRect(Color(0xFFD32F2F), topLeft = Offset(sx - 40f, sy - 20f), size = Size(15f, 35f))
                                        drawRect(Color(0xFF1976D2), topLeft = Offset(sx + 25f, sy - 20f), size = Size(15f, 35f))
                                        drawRect(Color(0xFFFBC02D), topLeft = Offset(sx - 10f, sy - 30f), size = Size(20f, 10f))
                                        // Training target / dummy
                                        drawCircle(Color(0xFF8D6E63), radius = 16f, center = Offset(sx, sy + 15f))
                                        drawCircle(Color.White, radius = 12f, center = Offset(sx, sy + 15f))
                                        drawCircle(Color.Red, radius = 7f, center = Offset(sx, sy + 15f))
                                        drawCircle(Color.White, radius = 3f, center = Offset(sx, sy + 15f))
                                    }

                                    "Merchant Caravan" -> {
                                        // Caravan cart body
                                        drawRoundRect(
                                            color = Color(0xFF8D6E63),
                                            topLeft = Offset(sx - 45f, sy - 15f),
                                            size = Size(90f, 50f),
                                            cornerRadius = CornerRadius(8f, 8f)
                                        )
                                        // Wheels
                                        drawCircle(Color(0xFF3E2723), radius = 16f, center = Offset(sx - 30f, sy + 35f))
                                        drawCircle(Color(0xFF3E2723), radius = 16f, center = Offset(sx + 30f, sy + 35f))
                                        drawCircle(Color(0xFFB0BEC5), radius = 6f, center = Offset(sx - 30f, sy + 35f))
                                        drawCircle(Color(0xFFB0BEC5), radius = 6f, center = Offset(sx + 30f, sy + 35f))
                                        
                                        // Striped tent canopy
                                        val tentPath = Path().apply {
                                            moveTo(sx - 55f, sy - 15f)
                                            lineTo(sx + 55f, sy - 15f)
                                            lineTo(sx + 40f, sy - 45f)
                                            lineTo(sx - 40f, sy - 45f)
                                            close()
                                        }
                                        drawPath(tentPath, color = Color(0xFFD32F2F))
                                        // Draw stripes
                                        repeat(4) { i ->
                                            val offset = -30f + i * 20f
                                            drawLine(Color.White, Offset(sx + offset, sy - 15f), Offset(sx + offset * 0.8f, sy - 45f), strokeWidth = 8f)
                                        }
                                        // Loot box / chest
                                        drawRect(Color(0xFFFFB300), topLeft = Offset(sx - 75f, sy + 15f), size = Size(24f, 20f))
                                    }

                                    "Chrono Spire" -> {
                                        // Tall dark stone tower base
                                        val baseRect = Path().apply {
                                            moveTo(sx - 40f, sy + 60f)
                                            lineTo(sx + 40f, sy + 60f)
                                            lineTo(sx + 20f, sy - 60f)
                                            lineTo(sx - 20f, sy - 60f)
                                            close()
                                        }
                                        drawPath(baseRect, color = Color(0xFF263238))
                                        drawPath(baseRect, color = Color(0xFF00B8D4), style = Stroke(2.dp.toPx()))

                                        // Clock/hourglass dial
                                        drawCircle(Color(0xFF37474F), radius = 22f, center = Offset(sx, sy - 10f))
                                        drawCircle(Color(0xFFE0F7FA), radius = 18f, center = Offset(sx, sy - 10f))
                                        // Clock hand
                                        val angle = playerTick * 3f
                                        drawLine(
                                            color = Color(0xFF00E5FF),
                                            start = Offset(sx, sy - 10f),
                                            end = Offset(sx + cos(angle) * 14f, sy - 10f + sin(angle) * 14f),
                                            strokeWidth = 3f
                                        )
                                        
                                        // Floating magical hourglass top
                                        val hourglassHover = sin(playerTick * 5f) * 8f
                                        drawCircle(Color(0xFF00E5FF).copy(alpha = 0.5f), radius = 14f, center = Offset(sx, sy - 75f + hourglassHover))
                                        drawCircle(Color.White, radius = 5f, center = Offset(sx, sy - 75f + hourglassHover))
                                    }

                                    "Aura Obelisk" -> {
                                        // Large magical circle runic circle
                                        drawCircle(
                                            color = Color(0xFF311B92).copy(alpha = 0.3f),
                                            radius = s.radius,
                                            center = Offset(sx, sy)
                                        )
                                        drawCircle(
                                            color = Color(0xFFD500F9),
                                            radius = s.radius,
                                            center = Offset(sx, sy),
                                            style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 20f), playerTick * 25f))
                                        )
                                        drawCircle(
                                            color = Color(0xFF00E5FF),
                                            radius = s.radius * 0.7f,
                                            center = Offset(sx, sy),
                                            style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), -playerTick * 40f))
                                        )

                                        // Floating prism diamond core
                                        val floatY = sin(playerTick * 4.5f) * 12f
                                        val prismX = sx
                                        val prismY = sy - 15f + floatY
                                        val prism = Path().apply {
                                            moveTo(prismX, prismY - 30f)
                                            lineTo(prismX + 16f, prismY)
                                            lineTo(prismX, prismY + 30f)
                                            lineTo(prismX - 16f, prismY)
                                            close()
                                        }
                                        drawPath(
                                            brush = Brush.verticalGradient(listOf(Color(0xFFD500F9), Color(0xFF00E5FF))),
                                            path = prism
                                        )
                                        drawPath(prism, color = Color.White, style = Stroke(1.5f))
                                        
                                        // Attuning spark rings
                                        drawCircle(Color.White.copy(alpha = 0.6f), radius = 5f, center = Offset(prismX, prismY))
                                    }
                                    "North Teleporter", "South Teleporter", "East Teleporter", "West Teleporter" -> {
                                        val isClosed = s.name != "North Teleporter" && s.name != "South Teleporter"
                                        // Pad outer ring
                                        drawCircle(
                                            color = if (isClosed) Color(0x66424242) else Color(0x9900E5FF),
                                            radius = s.radius,
                                            center = Offset(sx, sy)
                                        )
                                        drawCircle(
                                            color = if (isClosed) Color(0xFF757575) else Color(0xFFFFD700),
                                            radius = s.radius,
                                            center = Offset(sx, sy),
                                            style = Stroke(3.dp.toPx())
                                        )
                                        // Swirling effect inside
                                        val swirlBreathe = 0.95f + kotlin.math.cos(playerTick * 4f) * 0.05f
                                        val swirlRad = s.radius * 0.7f * swirlBreathe
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = if (isClosed) {
                                                    listOf(Color(0xFF303030), Color(0xFF121212))
                                                } else {
                                                    listOf(Color(0xFF00E5FF), Color(0xFF006064), Color(0xFF000000))
                                                },
                                                center = Offset(sx, sy),
                                                radius = swirlRad * 1.2f
                                            ),
                                            radius = swirlRad,
                                            center = Offset(sx, sy)
                                        )
                                    }
                                }
                            }

                            // Structure Banner labels
                            if (s.name != "Street Lamp") {
                                drawContext.canvas.nativeCanvas.apply {
                                    structureLabelPaint.textSize = 10.dp.toPx()
                                    drawText(
                                        s.name.uppercase(),
                                        sx,
                                        sy + s.radius + 18f,
                                        structureLabelPaint
                                    )
                                }
                            }
                        }
                    }

                    // --- 3.5. PLACED DECORATIONS DRAWING ---
                    placedDecorationsList.forEach { (type, x, y) ->
                        val dx = x + cameraOffsetX
                        val dy = y + cameraOffsetY
                        
                        // Drop shadow
                        drawOval(
                            color = Color(0x66000000),
                            topLeft = Offset(dx - 18f, dy + 10f),
                            size = Size(36f, 10f)
                        )
                        
                        when (type) {
                            "stone_statue" -> {
                                drawRect(Color(0xFF78909C), topLeft = Offset(dx - 8f, dy - 20f), size = Size(16f, 32f))
                                drawRect(Color(0xFF90A4AE), topLeft = Offset(dx - 12f, dy - 16f), size = Size(24f, 4f))
                                drawCircle(Color(0xFFB0BEC5), radius = 6f, center = Offset(dx, dy - 26f))
                            }
                            "fire_brazier" -> {
                                drawRect(Color(0xFF455A64), topLeft = Offset(dx - 6f, dy - 10f), size = Size(12f, 22f))
                                drawCircle(Color(0xFF37474F), radius = 10f, center = Offset(dx, dy - 10f))
                                val flameHeight = 12f + (kotlin.math.sin(playerTick * 8f) * 4f)
                                drawCircle(
                                    brush = Brush.verticalGradient(listOf(Color(0xFFFF9800), Color(0xFFFF5722), Color.Transparent)),
                                    radius = 8f,
                                    center = Offset(dx, dy - 12f - flameHeight * 0.3f)
                                )
                            }
                            "ancient_monolith" -> {
                                val slab = Path().apply {
                                    moveTo(dx - 10f, dy + 15f)
                                    lineTo(dx + 10f, dy + 15f)
                                    lineTo(dx + 8f, dy - 30f)
                                    lineTo(dx - 8f, dy - 30f)
                                    close()
                                }
                                drawPath(slab, color = Color(0xFF546E7A))
                                drawPath(slab, color = Color(0xFF90A4AE), style = Stroke(1.5f))
                                if (playerTick % 1f > 0.3f) {
                                    drawCircle(Color(0xFF00FFCC), radius = 2f, center = Offset(dx, dy - 15f))
                                    drawCircle(Color(0xFF00FFCC), radius = 2f, center = Offset(dx, dy))
                                }
                            }
                            "cherry_tree" -> {
                                if (treeForestTex != null) {
                                    drawImage(
                                        image = treeForestTex,
                                        dstOffset = IntOffset((dx - 40f).toInt(), (dy - 80f).toInt()),
                                        dstSize = IntSize(80, 100)
                                    )
                                } else {
                                    drawRect(Color(0xFF5D4037), topLeft = Offset(dx - 4f, dy - 10f), size = Size(8f, 24f))
                                    drawCircle(Color(0xFFF8BBD0), radius = 22f, center = Offset(dx - 10f, dy - 18f))
                                    drawCircle(Color(0xFFF48FB1), radius = 24f, center = Offset(dx + 10f, dy - 22f))
                                    drawCircle(Color(0xFFF48FB1), radius = 26f, center = Offset(dx, dy - 30f))
                                }
                            }
                            "guild_banner" -> {
                                drawRect(Color(0xFFFFD700), topLeft = Offset(dx - 2f, dy - 35f), size = Size(4f, 50f))
                                val flag = Path().apply {
                                    moveTo(dx + 2f, dy - 30f)
                                    lineTo(dx + 22f, dy - 30f)
                                    lineTo(dx + 22f, dy - 5f)
                                    lineTo(dx + 12f, dy - 12f)
                                    lineTo(dx + 2f, dy - 5f)
                                    close()
                                }
                                drawPath(flag, color = Color(0xFFB71C1C))
                                drawPath(flag, color = Color.White, style = Stroke(1f))
                            }
                        }
                    }

                    // --- 3.6. WEATHER SYSTEM PARTICLE RENDERING ---
                    weatherParticles.forEach { p ->
                        val px = p.x + cameraOffsetX
                        val py = p.y + cameraOffsetY
                        
                        if (px > 0f && px < drawW && py > 0f && py < drawH) {
                            when (townSkin) {
                                "blossom" -> {
                                    drawOval(
                                        color = Color(0xFFF48FB1).copy(alpha = 0.75f),
                                        topLeft = Offset(px, py),
                                        size = Size(8f, 5f)
                                    )
                                }
                                "hellfire" -> {
                                    drawCircle(
                                        color = Color(0xFFFF7043).copy(alpha = 0.8f),
                                        radius = 3f + (kotlin.math.sin(playerTick * 5f + px) * 1.5f),
                                        center = Offset(px, py)
                                    )
                                }
                                "night" -> {
                                    drawCircle(
                                        color = Color(0xFF80DEEA).copy(alpha = 0.6f),
                                        radius = 2f,
                                        center = Offset(px, py)
                                    )
                                }
                                "cyber" -> {
                                    drawLine(
                                        color = Color(0xFF00FFCC).copy(alpha = 0.5f),
                                        start = Offset(px, py),
                                        end = Offset(px, py + 8f),
                                        strokeWidth = 2f
                                    )
                                }
                            }
                        }
                    }

                    // --- 4. RENDER STRATEGIC CITIZEN NPCs ---
                    // Sort NPCs vertically so they layer correctly in proper depth layering perspective!
                    val sortedNpcs = npcs.sortedBy { it.y }

                    sortedNpcs.forEach { npc ->
                        val nx = npc.x + cameraOffsetX
                        val ny = npc.y + cameraOffsetY

                        // Check within screen view bounds
                        if (nx > -50f && nx < drawW + 50f && ny > -50f && ny < drawH + 50f) {
                            val breathe = kotlin.math.cos(playerTick * 4f + npc.x) * 0.05f
                            val legSwing = if (npc.isMoving) kotlin.math.sin(npc.walkTimer * 10f) * 11f else 0f
                            val sWidth = 1f + breathe * 0.4f
                            val sHeight = 1f - breathe * 0.4f

                            // Shadow beneath NPC
                            drawOval(
                                color = Color(0x77000000),
                                topLeft = Offset(nx - 12f, ny + 15f),
                                size = Size(24f, 8f)
                            )

                            // Render character sprites
                            withTransform({
                                translate(nx, ny)
                                if (npc.isFacingLeft) scale(-1f, 1f, pivot = Offset.Zero)
                                scale(sWidth, sHeight, pivot = Offset(0f, 15f))
                            }) {
                                // Dynamic Moving/Idle legs swing
                                drawRect(Color(0xFF1F1F1F), topLeft = Offset(-5f + legSwing / 2f, 10f), size = Size(3.5f, 8f))
                                drawRect(Color(0xFF1F1F1F), topLeft = Offset(2.5f - legSwing / 2f, 10f), size = Size(3.5f, 8f))

                                when (npc.id) {
                                    "Aljay" -> {
                                        // Silver iron plated brawler chest
                                        drawRect(Color(0xFFCFD8DC), topLeft = Offset(-9f, -10f), size = Size(18f, 21f))
                                        drawRect(Color(0xFFFFD54F), topLeft = Offset(-11f, -12f), size = Size(5f, 6f)) // gold spaulders
                                        drawRect(Color(0xFFFFD54F), topLeft = Offset(6f, -12f), size = Size(5f, 6f))
                                        
                                        // Cape flowing
                                        val capeP = Path().apply {
                                            moveTo(-9f, -10f)
                                            lineTo(-15f, 12f)
                                            lineTo(-7f, 10f)
                                            close()
                                        }
                                        drawPath(capeP, color = Color(0xFFC62828)) // royal crimson cape

                                        // Head and royal crown
                                        drawCircle(Color(0xFFFFE0B2), radius = 8f, center = Offset(0f, -18f))
                                        
                                        // Golden crown
                                        val crp = Path().apply {
                                            moveTo(-8f, -25f)
                                            lineTo(-8f, -20f)
                                            lineTo(8f, -20f)
                                            lineTo(8f, -25f)
                                            lineTo(4f, -22f)
                                            lineTo(0f, -27f)
                                            lineTo(-4f, -22f)
                                            close()
                                        }
                                        drawPath(crp, color = Color(0xFFFFD700))
                                    }

                                    "Airah" -> {
                                        // Sage majestic robes
                                        val robePath = Path().apply {
                                            moveTo(-9f, 10f)
                                            lineTo(9f, 10f)
                                            lineTo(5f, -9f)
                                            lineTo(-5f, -9f)
                                            close()
                                        }
                                        drawPath(robePath, color = Color(0xFF1A237E)) // blue gown
                                        drawPath(robePath, color = Color(0xFFFFD700), style = Stroke(1.5f))

                                        // Sorceress hat
                                        drawCircle(Color(0xFFFFD27F), radius = 7.5f, center = Offset(0f, -16f))
                                        val hatPath = Path().apply {
                                            moveTo(-12f, -21f)
                                            lineTo(12f, -21f)
                                            lineTo(0f, -34f)
                                            close()
                                        }
                                        drawPath(hatPath, color = Color(0xFF0D47A1))
                                    }

                                    "Randy" -> {
                                        // Heavy smith tunic with iron belt
                                        drawRect(Color(0xFF5D4037), topLeft = Offset(-10f, -8f), size = Size(20f, 19f)) // leather apron
                                        drawRect(Color(0xFF2E1C16), topLeft = Offset(-10f, 1f), size = Size(20f, 3f))

                                        // Anvil craft mallet hammers
                                        drawLine(Color(0xFF90A4AE), Offset(10f, -4f), Offset(15f, -12f), strokeWidth = 3f)
                                        drawRect(Color(0xFF37474F), topLeft = Offset(13f, -15f), size = Size(6f, 4f))

                                        drawCircle(Color(0xFFFFE0B2), radius = 7.5f, center = Offset(0f, -15f))
                                        // Red bandana
                                        drawRect(Color(0xFFB71C1C), topLeft = Offset(-8f, -21f), size = Size(16f, 3.5f))
                                    }

                                    "Christine" -> {
                                        // Medical healer white robes
                                        val healP = Path().apply {
                                            moveTo(-8f, 10f)
                                            lineTo(8f, 10f)
                                            lineTo(5f, -8f)
                                            lineTo(-5f, -8f)
                                            close()
                                        }
                                        drawPath(healP, color = Color(0xFFF5F5F5))
                                        drawPath(healP, color = Color(0xFF2E7D32), style = Stroke(1.5f)) // emerald trim

                                        // Red cross chest emblem
                                        drawRect(Color(0xFFB71C1C), topLeft = Offset(-1.5f, -3f), size = Size(3f, 7f))
                                        drawRect(Color(0xFFB71C1C), topLeft = Offset(-3.5f, -1f), size = Size(7f, 3f))

                                        drawCircle(Color(0xFFFFF3E0), radius = 7f, center = Offset(0f, -15f))
                                        // Basket with leaves
                                        drawCircle(Color(0xFF8D6E63), radius = 4f, center = Offset(-10f, 4f))
                                        drawCircle(Color(0xFF4CAF50), radius = 2.5f, center = Offset(-10f, 2f)) // fresh herbs
                                    }

                                    "Eufemia" -> {
                                        // Cosmic purple elder robes
                                        val elderRobe = Path().apply {
                                            moveTo(-9f, 10f)
                                            lineTo(9f, 10f)
                                            lineTo(4f, -9f)
                                            lineTo(-4f, -9f)
                                            close()
                                        }
                                        drawPath(elderRobe, color = Color(0xFF4A148C)) // Royal amethyst

                                        // Flowing white beard
                                        val beardPath = Path().apply {
                                            moveTo(-5f, -12f)
                                            lineTo(5f, -12f)
                                            lineTo(0f, 2f)
                                            close()
                                        }
                                        drawPath(beardPath, color = Color(0xFFEEEEEE))

                                        drawCircle(Color(0xFFFFE0B2), radius = 7f, center = Offset(0f, -15f))

                                        // Cosmic star staff
                                        drawLine(Color(0xFF8D6E63), Offset(10f, 10f), Offset(10f, -18f), strokeWidth = 2.5f)
                                        drawCircle(Color(0xFF00E5FF), radius = 3.5f, center = Offset(10f, -20f))
                                    }

                                    "Alex" -> {
                                        // Brown elderly clothes
                                        drawRect(Color(0xFF795548), topLeft = Offset(-8f, -7f), size = Size(16f, 18f))
                                        
                                        // Elder grey beard
                                        drawCircle(Color(0xFFCFD8DC), radius = 4f, center = Offset(0f, -3f))
                                        drawCircle(Color(0xFFFFF3E0), radius = 7f, center = Offset(0f, -13f))

                                        // Wooden walking stick staff
                                        drawLine(Color(0xFF5D4037), Offset(9f, 10f), Offset(9f, -12f), strokeWidth = 2f)
                                    }

                                    "Jacqueline" -> {
                                        // Sweet old pink apron dress
                                        val apronDress = Path().apply {
                                            moveTo(-8f, 10f)
                                            lineTo(8f, 10f)
                                            lineTo(5f, -7f)
                                            lineTo(-5f, -7f)
                                            close()
                                        }
                                        drawPath(apronDress, color = Color(0xFFEC407A))
                                        
                                        // White square apron overlapping in center
                                        drawRect(Color.White, topLeft = Offset(-4f, -2f), size = Size(8f, 9f))

                                        drawCircle(Color(0xFFFFF3E0), radius = 7f, center = Offset(0f, -13f))
                                        
                                        // White braided hair hairbun
                                        drawCircle(Color(0xFFECEFF1), radius = 3.5f, center = Offset(0f, -20f))
                                    }

                                    "Jocelyn" -> {
                                        // Vibrant orange gossiping girl clothes
                                        drawRect(Color(0xFFFF9800), topLeft = Offset(-7f, -6f), size = Size(14f, 16f))
                                        drawCircle(Color(0xFFFFE0B2), radius = 7.5f, center = Offset(0f, -13f))

                                        // Blonde twin pigtails braids bouncing
                                        val ptailY = -13f + kotlin.math.sin(playerTick * 8f) * 2f
                                        drawCircle(Color(0xFFFFD54F), radius = 3.5f, center = Offset(-9f, ptailY))
                                        drawCircle(Color(0xFFFFD54F), radius = 3.5f, center = Offset(9f, ptailY))
                                    }

                                    "Glaiza" -> {
                                        // Sleek green wind scout dress
                                        drawRect(Color(0xFF2E7D32), topLeft = Offset(-7f, -8f), size = Size(14f, 18f))
                                        
                                        // Yellow crossing speed sashes
                                        drawLine(Color(0xFFFFD54F), Offset(-5f, -6f), Offset(5f, 6f), strokeWidth = 2f)

                                        drawCircle(Color(0xFFFFF3E0), radius = 7f, center = Offset(0f, -15f))

                                        // Silver swift scouting headband
                                        drawRect(Color(0xFFB0BEC5), topLeft = Offset(-7f, -20f), size = Size(14f, 2.5f))
                                    }
                                }
                            }
                        }
                    }

                    // --- 5. DRAW PLAYABLE PLAYER CHARACTER EXACTLY IN THE MIDDLE OF SCENE VIRTUAL CAMERA COORDINATE ---
                    val centerX = drawW / 2f
                    val centerY = drawH / 2f

                    // Soft drop shadow beneath Player Hero
                    drawOval(
                        color = Color(0x99000000),
                        topLeft = Offset(centerX - 16f, centerY + 18f),
                        size = Size(32f, 10f)
                    )

                    // Retrieve details of the current character and call drawHero sprite framework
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

                    // Draw accompanying floating companion pet hovering right behind Player's shoulder!
                    GameSprites.drawCompanion(
                        scope = this,
                        companionType = viewModel.selectedCompanion,
                        x = centerX - 36f * (if (isPlayerFacingLeft) -1f else 1f),
                        y = centerY - 28f,
                        tickTimer = playerTick
                    )
                }
            }

                // --- 6. FLOATING HUD DIALOGUE OVERLAY PROMPT OVER IN-RANGE NPCs ---
                npcs.forEach { npc ->
                    val dx = playerX - npc.x
                    val dy = playerY - npc.y
                    val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                    
                    if (dist < 100f) {
                        // Compute screen projection coordinates based on camera offset and zoom
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .offset(
                                        x = with(localDensity) { ((npc.x - playerX) * breatheScale * zoom).toDp() },
                                        y = with(localDensity) { ((npc.y - playerY - 80f) * breatheScale * zoom).toDp() }
                                    )
                                    .background(Color(0xDC000000), shape = RoundedCornerShape(10.dp))
                                    .border(1.dp, LightGoldColor, shape = RoundedCornerShape(10.dp))
                                    .clickable {
                                        viewModel.startNpcDialogue(npc.id)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(text = "💬", fontSize = 11.sp)
                                    Text(
                                        text = "TALK ${npc.displayName.uppercase()}",
                                        color = LightGoldColor,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // --- 7. VIRTUAL JOYSTICK ANALOG STAMP OVERLAY ---
                if (dragStartOffset != null) {
                    val start = dragStartOffset!!
                    val current = dragCurrentOffset ?: start
                    val dx = current.x - start.x
                    val dy = current.y - start.y
                    val dist = kotlin.math.sqrt(dx * dx + dy * dy)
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
                        // Joystick ring
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x40000000), shape = RoundedCornerShape(50.dp))
                                .border(2.dp, LightGoldColor, shape = RoundedCornerShape(50.dp))
                        )
                        // Joystick center knob
                        Box(
                            modifier = Modifier
                                .offset(x = cappedOffset.x.dp / 3f, y = cappedOffset.y.dp / 3f)
                                .size(36.dp)
                                .align(Alignment.Center)
                                .background(
                                    brush = Brush.verticalGradient(listOf(Color(0xFFFFD700), Color(0xFFD4AF37))),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .border(1.dp, Color.White, shape = RoundedCornerShape(18.dp))
                        )
                    }
                } else {
                    // Overlay explore prompt banner
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .navigationBarsPadding()
                            .padding(16.dp)
                            .background(Color(0x8D000000), shape = RoundedCornerShape(8.dp))
                            .border(1.dp, ImmersiveBorder.copy(alpha = 0.5f), shape = RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "🎯 CLICK/DRAG TO MOVE | GO CLOSE TO CHARACTER",
                            color = ImmersiveTextSecondary,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                // --- 8. CONTEXTUAL SPECIAL ACTION OVERLAYS HUD ---
                if (isNearNpc && closestNpcState != null) {
                    val activeNpc = closestNpcState!!
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .navigationBarsPadding()
                            .padding(16.dp)
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xEA160F0C)),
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
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(text = activeNpc.emoji, fontSize = 16.sp)
                                    Column {
                                        Text(text = activeNpc.displayName.uppercase(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                        Text(text = activeNpc.description, color = ImmersiveTextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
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

                // Determine closest structure for separate interaction
                var closestStruct: TownStructure? = null
                var minStructD = 9999f
                structures.forEach { s ->
                    val dx = playerX - s.x
                    val dy = playerY - s.y
                    val d = kotlin.math.sqrt(dx * dx + dy * dy)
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
                                            "Celestial Portal" -> "🌀"
                                            "Sanctuary Guild Hall" -> "🏰"
                                            "Blacksmith Cold Forge" -> "⚔️"
                                            "Altar of Synaptic Remixing" -> "🔮"
                                            "Healer Apothecary" -> "🌿"
                                            "Family Garden Cottage" -> "🏡"
                                            "Plaza Shrinewater Well" -> "⛲"
                                            "Training Grounds" -> "🛡️"
                                            "Merchant Caravan" -> "🛒"
                                            "Chrono Spire" -> "⏳"
                                            "Aura Obelisk" -> "💎"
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
                                    "North Teleporter" -> {
                                        Button(
                                            onClick = { viewModel.navigateTo(ScreenState.Marketplace) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                            modifier = Modifier.fillMaxWidth().height(32.dp),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "🌀 ENTER MARKETPLACE",
                                                color = Color.Black,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                    "South Teleporter" -> {
                                        Button(
                                            onClick = { viewModel.navigateTo(ScreenState.LeodonesResidence) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF)),
                                            modifier = Modifier.fillMaxWidth().height(32.dp),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "🌀 ENTER LEODONES RESIDENCE",
                                                color = Color.Black,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                    "East Teleporter", "West Teleporter" -> {
                                        Text(
                                            text = "Path closed. Work in progress!",
                                            color = Color.LightGray,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )
                                    }
                                    "Celestial Portal" -> {
                                        Button(
                                            onClick = { activeMenuSheet = "portal" },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A0DAD)),
                                            modifier = Modifier.fillMaxWidth().height(32.dp),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (viewModel.isResumePending) "🌀 CONTINUE TO BATTLE" else "🌀 TO BATTLE",
                                                color = Color.White,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                    "Sanctuary Guild Hall" -> {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Button(
                                                onClick = { activeMenuSheet = "town_upgrades" },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B6508)),
                                                modifier = Modifier.fillMaxWidth().height(32.dp),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text("🏰 UPGRADE TOWN & STRUCTURES", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                            }
                                            Button(
                                                onClick = { activeMenuSheet = "hero_select" },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF311B92)),
                                                modifier = Modifier.fillMaxWidth().height(32.dp),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text("👥 SWITCH ACTIVE HERO", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                            }
                                        }
                                    }
                                    "Blacksmith Cold Forge" -> {
                                        Button(
                                            onClick = { activeMenuSheet = "weapons" },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B5E20)),
                                            modifier = Modifier.fillMaxWidth().height(32.dp),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text("⚔️ OPEN WEAPONS FORGE", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                    "Altar of Synaptic Remixing" -> {
                                        Button(
                                            onClick = { activeMenuSheet = "remixer" },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A148C)),
                                            modifier = Modifier.fillMaxWidth().height(32.dp),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text("🔮 ACTIVATE TALENT ALTAR", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                    "Merchant Caravan" -> {
                                        Button(
                                            onClick = {
                                                viewModel.cameFromTown = true
                                                viewModel.navigateTo(ScreenState.BlackMarket)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE65100)),
                                            modifier = Modifier.fillMaxWidth().height(32.dp),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text("🛒 OPEN BLACK MARKET", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                    "Plaza Shrinewater Well" -> {
                                        if (saveState?.activeBlessingType?.isNotEmpty() == true && saveState.activeBlessingRunsLeft > 0) {
                                            val blessingName = saveState.activeBlessingType.uppercase()
                                            Text(
                                                text = "ACTIVE BLESSING: $blessingName (${saveState.activeBlessingRunsLeft} run left)",
                                                color = Color(0xFF00E676),
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                val chosen = viewModel.tossCoinAtWell()
                                                if (chosen != null) {
                                                    activeBlessingToast = chosen
                                                }
                                            },
                                            enabled = gold >= 100,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color.Transparent,
                                                disabledContainerColor = Color.Transparent
                                            ),
                                            contentPadding = PaddingValues(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(34.dp)
                                                .background(
                                                    brush = Brush.horizontalGradient(
                                                        if (gold >= 100) listOf(Color(0xFF0091EA), Color(0xFF00B0FF))
                                                        else listOf(Color(0xFF455A64), Color(0xFF607D8B))
                                                    ),
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)), shape = RoundedCornerShape(8.dp))
                                        ) {
                                            Text(text = "🪙 TOSS 100 GOLD", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- SUB-SCREEN FULL MENU SHEETS OVERLAYS ---
        if (activeMenuSheet != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(0.75f))
                    .clickable { /* Block underlying clicks */ }
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.94f)
                        .fillMaxHeight(0.85f)
                        .align(Alignment.Center)
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0806)),
                    border = BorderStroke(2.5.dp, LightGoldColor),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color(0xFF1B0F0C), Color(0xFF0F0806))))
                    ) {
                        // Sheet Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.horizontalGradient(listOf(Color(0xFF332018), Color(0xFF1E130E), Color(0xFF332018))))
                                .drawBehind {
                                    drawLine(
                                        color = LightGoldColor,
                                        start = Offset(0f, size.height),
                                        end = Offset(size.width, size.height),
                                        strokeWidth = 1.5.dp.toPx()
                                    )
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (activeMenuSheet) {
                                    "portal" -> "🌀 THE COLD SKY PORTAL"
                                    "weapons" -> "⚔️ BLACKSMITH GEAR FORGE"
                                    "remixer" -> "🔮 SYNAPTIC ALCHEMIC REMIXER"
                                    "town_upgrades" -> "🏰 TOWN COUNCIL UPGRADE STATION"
                                    "hero_select" -> "👥 CELESTIAL HERO TAVERN"
                                    else -> "📜 INTEL & MAP LEGENDS"
                                }.uppercase(),
                                color = LightGoldColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )

                            IconButton(
                                onClick = { activeMenuSheet = null },
                                modifier = Modifier
                                    .size(26.dp)
                                    .background(Color.Black, shape = RoundedCornerShape(6.dp))
                                    .border(1.dp, LightGoldColor, shape = RoundedCornerShape(6.dp))
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }

                        // Content
                        Box(modifier = Modifier.weight(1f)) {
                            when (activeMenuSheet) {
                                "portal" -> PortalZone(viewModel, saveState)
                                "weapons" -> WeaponsDealerZone(viewModel, saveState)
                                "remixer" -> TalentsRemixerZone(viewModel, saveState)
                                "help" -> MapGuideZone()
                                "hero_select" -> TownHeroSelectZone(
                                    viewModel = viewModel,
                                    saveState = saveState,
                                    onCloseSheet = { activeMenuSheet = null }
                                )
                                "town_upgrades" -> TownUpgradesZone(
                                    viewModel = viewModel,
                                    saveState = saveState,
                                    onCloseSheet = { activeMenuSheet = null },
                                    onStartPlacement = { type ->
                                        placingDecoration = type
                                        activeMenuSheet = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // --- TYPEWRITER DIALOGUE SUB-OVERLAY OVER MAP SCREEN ---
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

        // --- Placement Mode Banner Overlay ---
        if (placingDecoration != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color(0xEA162E1A))
                    .border(2.dp, Color(0xFF00E676), shape = RoundedCornerShape(0.dp))
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "🔨 PLACEMENT MODE: TAP ON THE GAME AREA TO PLACE THE ${placingDecoration!!.replace('_', ' ').uppercase()} 🔨",
                    color = Color(0xFF00E676),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
            }
        }

        // --- Blessing Toast Popup Overlay ---
        if (activeBlessingToast != null) {
            val blessing = activeBlessingToast!!
            val desc = when (blessing) {
                "might" -> "💥 Might Blessing: +15% damage for your next battle run."
                "health" -> "❤️ Health Blessing: +25% max HP for your next battle run."
                "speed" -> "⚡ Speed Blessing: +15% movement speed for your next battle run."
                "gold" -> "🪙 Gold Blessing: +20% gold earned in your next battle run."
                "haste" -> "🌀 Haste Blessing: +15% cooldown reduction for your next battle run."
                else -> "✨ You received a mysterious town blessing!"
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(0.6f))
                    .clickable { activeBlessingToast = null },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1B2A)),
                    border = BorderStroke(2.dp, Color(0xFF00B0FF)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.8f)
                        .padding(16.dp)
                        .clickable(enabled = false) { }
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "⛲ WELL BLESSING GRANTED! ⛲",
                            color = Color(0xFF00B0FF),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Text(
                            text = desc,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Button(
                            onClick = { activeBlessingToast = null },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B0FF)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                        ) {
                            Text("ACCEPT BLESSING", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MapGuideZone() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "TOWN COUNCIL & Strategic Citizen Guilds".uppercase(),
            color = LightGoldColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black
        )

        val spots = listOf(
            Triple("👨‍💼 Aljay - Overlord", "Located in front of the Northern Shrine Guild Hall. Talk to Aljay to read stories about the previous wars of the thirty-three realms.", "Guild Sanctuary"),
            Triple("🧙‍♀️ Airah - Void Sage", "Maintains the central spinning Void Portal (Gateway). Learn about dimensional rifts and stabilizing spacetime from Airah.", "Warp Portal"),
            Triple("👨‍🏭 Randy - Forger", "Located in the Northeast industrial blacksmith shop. Forges exotic grade-A weapons using cosmic ores.", "Weapon Forge"),
            Triple("👵 Eufemia - Ancient Elder", "Stands next to the Northwest Altar of Synaptic Remixing. Adjusts capabilities and base attributes.", "Remixing Altar"),
            Triple("👩‍⚕️ Christine - Apothecary", "Harvests herbal healing roots at the Southeast greenhouse flora gardens. Advises on life reconstitution.", "Greenhouse Garden"),
            Triple("👵 Alex & 👵 Jacqueline", "The elder parents of Aljay. They rest comfortably near the logs cottage in the Southwest agricultural orchard.", "Family Cottage"),
            Triple("💁‍♀️ Jocelyn - Scout informant", "Roams the town central plaza next to the water well. Rumored to hold classified updates regarding rogue entities.", "Shrinewater plaza"),
            Triple("👧 Glaiza - Wind Scout", "Races around the eastern training tracks, collecting speed stats data.", "Scouting fields")
        )

        spots.forEach { (who, desc, loc) ->
            WoodGoldCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = who, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(text = desc, color = ImmersiveTextSecondary, fontSize = 10.sp)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = loc.uppercase(),
                        color = Color(0xFF00FFCC),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .background(Color.Black, shape = RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

// ==========================================
// --- PORTAL ZONE: SPINNING PORTAL & GATEWAY ---
// ==========================================

@Composable
fun PortalZone(viewModel: GameViewModel, saveState: SaveState?) {
    // Portal spins under Infinite transition
    val infiniteTransition = rememberInfiniteTransition(label = "PortalAnim")
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(4500, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "PortalRotation"
    )
    val portalPulse by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.15f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(1500, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "PortalPulsing"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "🌌 THE CELESTIAL GATEWAY 🌌",
            color = LightGoldColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )

        Text(
            text = "A space-time rift created during the clash of entities. Stepping through forces you into the dark wilderness to fight off the horde.",
            color = ImmersiveTextSecondary,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        val selectedTorment = saveState?.portalTormentLevel ?: 0
        
        WoodGoldCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "SELECT PORTAL TORMENT DIFFICULTY",
                    color = LightGoldColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    (0..5).forEach { lvl ->
                        val isSelected = selectedTorment == lvl
                        Button(
                            onClick = { viewModel.setPortalTormentLevel(lvl) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) {
                                    if (lvl == 5) Color(0xFFD50000) else Color(0xFF6A0DAD)
                                } else Color(0xFF160F0C)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp),
                            contentPadding = PaddingValues(0.dp),
                            border = BorderStroke(1.dp, if (isSelected) Color.White else ImmersiveBorder),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "T$lvl",
                                color = if (isSelected) Color.White else ImmersiveTextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                val (tormentTitle, tormentMods) = when (selectedTorment) {
                    0 -> Pair("NORMAL INFILTRATION", "Baseline monster parameters. Regular loot drops.")
                    1 -> Pair("TORMENT I", "+20% Monster HP & Damage\n+10% Monster Move Speed\n🪙 +50% Gold Multiplier")
                    2 -> Pair("TORMENT II", "+40% Monster HP & Damage\n+20% Monster Move Speed\n🪙 +100% Gold Multiplier")
                    3 -> Pair("TORMENT III", "+60% Monster HP & Damage\n+30% Monster Move Speed\n🪙 +150% Gold Multiplier")
                    4 -> Pair("TORMENT IV", "+90% Monster HP & Damage\n+45% Monster Move Speed\n🪙 +220% Gold Multiplier")
                    5 -> Pair("TORMENT V (MAX)", "🔥 TWIN ELITE BOSSES SPAWN!\n+120% Monster HP & Damage\n+20% Monster Move Speed\n🪙 +300% Gold Multiplier")
                    else -> Pair("", "")
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.4f), shape = RoundedCornerShape(6.dp))
                        .border(1.dp, ImmersiveBorder.copy(alpha = 0.5f), shape = RoundedCornerShape(6.dp))
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = tormentTitle,
                        color = if (selectedTorment == 5) Color(0xFFFF1744) else Color(0xFFE0B034),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tormentMods,
                        color = ImmersiveTextSecondary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = 11.sp
                    )
                }
            }
        }

        Text(
            text = "SELECT MAP TARGET THEME",
            color = LightGoldColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(top = 4.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            items(MapTheme.values()) { theme ->
                val isSelected = viewModel.selectedPortalTheme == theme
                Card(
                    modifier = Modifier
                        .width(115.dp)
                        .height(72.dp)
                        .clickable {
                            viewModel.selectedPortalTheme = theme
                            val saved = saveState
                            if (saved != null && saved.hasActiveRun && saved.runMapTheme == theme.name) {
                                viewModel.isResumePending = true
                            } else {
                                viewModel.isResumePending = false
                            }
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) Color(0xFF6A0DAD) else Color(0xFF160F0C)
                    ),
                    border = BorderStroke(1.5.dp, if (isSelected) Color.White else ImmersiveBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = theme.displayName.uppercase(),
                            color = if (isSelected) Color.White else ImmersiveTextSecondary,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .background(theme.primaryBgColor)
                                .border(0.5.dp, theme.secondaryBgColor)
                        )
                        Text(
                            text = "SELECT TARGET",
                            color = Color(0xFF00FFCC),
                            fontSize = 6.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        val selectedTheme = viewModel.selectedPortalTheme
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.4f), shape = RoundedCornerShape(6.dp))
                .border(1.dp, ImmersiveBorder.copy(alpha = 0.5f), shape = RoundedCornerShape(6.dp))
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${selectedTheme.displayName}: ${selectedTheme.description}",
                color = ImmersiveTextSecondary,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }

        // Spinning, glowing portal sphere drawing with distortion
        Box(
            modifier = Modifier
                .size(160.dp)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.85f)
            ) {
                val centerOffset = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = (size.width / 2f) * portalPulse

                // Swirling background glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF6A0DAD), Color(0xFF1E0048), Color.Transparent),
                        center = centerOffset,
                        radius = baseRadius * 1.3f
                    ),
                    radius = baseRadius * 1.3f
                )

                // Outer distortion arc orbits
                withTransform({
                    rotate(rotationAngle, centerOffset)
                }) {
                    drawArc(
                        color = Color(0xFF00FFFF),
                        startAngle = 0f,
                        sweepAngle = 100f,
                        useCenter = false,
                        topLeft = Offset(centerOffset.x - baseRadius, centerOffset.y - baseRadius),
                        size = Size(baseRadius * 2f, baseRadius * 2f),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0xFFFF00FF),
                        startAngle = 180f,
                        sweepAngle = 100f,
                        useCenter = false,
                        topLeft = Offset(centerOffset.x - baseRadius, centerOffset.y - baseRadius),
                        size = Size(baseRadius * 2f, baseRadius * 2f),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Inner rotating ring
                withTransform({
                    rotate(-rotationAngle * 1.5f, centerOffset)
                }) {
                    drawCircle(
                        color = Color(0xFFFFD700).copy(alpha = 0.4f),
                        radius = baseRadius * 0.7f,
                        style = Stroke(width = 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f))
                    )
                }

                // Core density
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF050212), Color(0xFF1E112A)),
                        center = centerOffset,
                        radius = baseRadius * 0.5f
                    ),
                    radius = baseRadius * 0.5f
                )
            }

            // Portal Label overlay
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (viewModel.isResumePending) "CONTINUE TO BATTLE" else "TO BATTLE",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (viewModel.isResumePending) "RESUME RIFT" else "ENTER RIFT",
                    color = Color(0xFF00FFFF),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        // Bouncing/glowing guide arrow pointing down to the launch button
        val guideInfinite = rememberInfiniteTransition(label = "GuideAnim")
        val bounceY by guideInfinite.animateFloat(
            initialValue = 0f,
            targetValue = 6f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = androidx.compose.animation.core.tween(600, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "GuideBounce"
        )
        val guideOpacity by guideInfinite.animateFloat(
            initialValue = 0.6f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = androidx.compose.animation.core.tween(600, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "GuideOpacity"
        )

        Column(
            modifier = Modifier
                .padding(top = 4.dp, bottom = 2.dp)
                .offset(y = bounceY.dp)
                .alpha(guideOpacity),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ArrowDownward,
                contentDescription = "Embark Arrow Guide",
                tint = Color(0xFF00FFCC),
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = "READY FOR BATTLE? CLICK BELOW TO LAUNCH",
                color = Color(0xFF00FFCC),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
        }

        // Main Embarkation Button
        Button(
            onClick = {
                viewModel.navigateTo(ScreenState.ActiveGame, isResume = viewModel.isResumePending)
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF6A0DAD), Color(0xFFB03060), Color(0xFF6A0DAD))
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                .border(BorderStroke(2.dp, Color(0xFFFFD700)), shape = RoundedCornerShape(12.dp))
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val actionTitle = if (viewModel.isResumePending) "CONTINUE TO BATTLE" else "LAUNCH FRESH OUTPOST INFILTRATION"
                val actionSubtitle = if (viewModel.isResumePending) "Resume current battle state at Level ${viewModel.runStageLevel} 🌌" else "Enter portal to descend into battle zone 🌀"
                
                Text(
                    text = actionTitle,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                Text(
                    text = actionSubtitle,
                    color = Color.White.copy(0.7f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        
        Spacer(modifier = Modifier.height(4.dp))
        
        // Active Upgraded Equipment Overview Card
        WoodGoldCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "ACTIVE FORGED EQUIPMENTS SUMMARY",
                color = LightGoldColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )

            val slots = listOf(
                Pair("Weapon", viewModel.saveState.value?.equippedWeapon ?: ""),
                Pair("Armor", viewModel.saveState.value?.equippedArmor ?: ""),
                Pair("Headgear", viewModel.saveState.value?.equippedHeadgear ?: ""),
                Pair("Gauntlets", viewModel.saveState.value?.equippedGauntlets ?: ""),
                Pair("Boots", viewModel.saveState.value?.equippedBoots ?: ""),
                Pair("Accessory", viewModel.saveState.value?.equippedAccessory ?: "")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                slots.forEach { (slotName, itemId) ->
                    val item = EquipmentCatalog.findItem(itemId)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(Color(0xFF0C0805), shape = RoundedCornerShape(8.dp))
                            .border(1.dp, ImmersiveBorder, shape = RoundedCornerShape(8.dp))
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = item?.emoji ?: "❌", fontSize = 15.sp)
                        Text(
                            text = slotName.uppercase(),
                            color = ImmersiveTextSecondary,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// --- SPECIAL WEAPONS DEALER ZONE: 31 SELECTIONS ---
// ==========================================

@Composable
fun WeaponsDealerZone(viewModel: GameViewModel, saveState: SaveState?) {
    var imbuingItemId by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf("Weapon") } // "Weapon", "Armor", "Headgear", "Gauntlets", "Boots", "Accessory"
    val categories = listOf(
        Pair("Weapon", "⚔️"),
        Pair("Armor", "🛡️"),
        Pair("Headgear", "🪖"),
        Pair("Gauntlets", "🧤"),
        Pair("Boots", "🥾"),
        Pair("Accessory", "💍")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Scrollable category selection headers
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF140D09))
                .padding(vertical = 8.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { (cat, emoji) ->
                val isSel = selectedCategory == cat
                val highlightBg = if (isSel) LightGoldColor else Color(0xFF1F140C)
                val textTint = if (isSel) Color(0xFF0C0805) else Color.White

                Row(
                    modifier = Modifier
                        .background(highlightBg, shape = RoundedCornerShape(20.dp))
                        .border(1.dp, if (isSel) Color.White else ImmersiveBorder, shape = RoundedCornerShape(20.dp))
                        .clickable { selectedCategory = cat }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = emoji, fontSize = 13.sp)
                    Text(text = cat.uppercase(), color = textTint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        val filteredItems = EquipmentCatalog.items
            .filter { it.category == selectedCategory }
            .map { baseItem -> EquipmentCatalog.findItem(baseItem.id + "_forged") ?: baseItem }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = "BLACKSMITH COLD FORGE INVENTORY (${EquipmentCatalog.items.size} ITEMS AVAILABLE)",
                    color = LightGoldColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            
            items(filteredItems) { item ->
                val isPurchased = viewModel.isPurchased(item.id)
                val isEquipped = viewModel.isEquipped(item.id)

                WoodGoldCard(
                    modifier = Modifier.fillMaxWidth(),
                    isHighlight = isEquipped
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Equipment Badge Icon
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .background(Color(0xFF0C0805), shape = RoundedCornerShape(12.dp))
                                .border(1.5.dp, if (isEquipped) LightGoldColor else ImmersiveBorder, shape = RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = item.emoji, fontSize = 26.sp)
                        }

                        // Info Column
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = item.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
                                
                                if (!isPurchased) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(text = "🪙", fontSize = 11.sp)
                                        Text(text = "${item.cost}", color = LightGoldColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Text(
                                        text = if (isEquipped) "EQUIPPED" else "UNLOCKED",
                                        color = if (isEquipped) Color(0xFF4CAF50) else Color(0xFFFF9800),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(text = item.description, color = ImmersiveTextSecondary, fontSize = 10.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "STATS: ",
                                    color = DeepGoldColor,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = item.statDesc,
                                    color = Color(0xFF00FFCC),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Core Purchase or Equip Actions Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isPurchased) {
                            val canAfford = (saveState?.gold ?: 0) >= item.cost
                            Button(
                                onClick = { viewModel.purchaseEquipmentItem(item.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = if (canAfford) Color(0xFF8B6508) else Color(0xFF1E140B)),
                                border = BorderStroke(1.dp, if (canAfford) LightGoldColor else ImmersiveBorder),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text(
                                    text = if (canAfford) "PURCHASE & FORGE" else "NEED MORE GOLD 🪙",
                                    color = if (canAfford) Color.White else ImmersiveTextSecondary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val imbuedElem = viewModel.getItemElement(item.id)
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFF0F0806), RoundedCornerShape(6.dp))
                                        .border(0.5.dp, Color(imbuedElem.colorHex).copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Imbued: ${imbuedElem.displayName}",
                                        color = Color(imbuedElem.colorHex),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                
                                Button(
                                    onClick = { imbuingItemId = item.id },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A148C)),
                                    border = BorderStroke(1.dp, Color(0xFF8E24AA)),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text(text = "IMBUE", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }

                                if (isEquipped) {
                                    Button(
                                        onClick = { viewModel.unequipEquipmentItem(item.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5A1E1E)),
                                        border = BorderStroke(1.dp, Color.Red),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text(text = "UNEQUIP", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.equipEquipmentItem(item.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E5230)),
                                        border = BorderStroke(1.dp, Color(0xFF4CAF50)),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(30.dp)
                                    ) {
                                        Text(text = "EQUIP", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (imbuingItemId != null) {
        val targetItemId = imbuingItemId!!
        val targetItem = EquipmentCatalog.findItem(targetItemId)
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f))
                .clickable { imbuingItemId = null },
            contentAlignment = Alignment.Center
        ) {
            WoodGoldCard(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .heightIn(max = 480.dp)
                    .clickable(enabled = false) {},
                isHighlight = true
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "🌋 Randy's Element Imbuing Altar",
                            color = LightGoldColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        IconButton(onClick = { imbuingItemId = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                    
                    Text(
                        text = "Imbue element to: ${targetItem?.name ?: targetItemId}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Text(
                        text = "Cost: 🪙 500 Gold Seeds. Imbuing adds elemental damage bonus +15% and grants 15% elemental resistance against matched incoming monster attacks.",
                        color = ImmersiveTextSecondary,
                        fontSize = 9.sp,
                        lineHeight = 11.sp
                    )
                    
                    HorizontalDivider(color = ImmersiveBorder, thickness = 1.dp)
                    
                    val elements = DamageElement.values()
                    val goldBalance = saveState?.gold ?: 0
                    val canAfford = goldBalance >= 500
                    
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(elements) { elem ->
                            val elemColor = Color(elem.colorHex)
                            val isCurrent = viewModel.getItemElement(targetItemId) == elem
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isCurrent) Color(0xFF2A1B0D) else Color(0xFF0F0806),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (isCurrent) LightGoldColor else ImmersiveBorder,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable(enabled = canAfford && !isCurrent) {
                                        viewModel.imbueItemWithElement(targetItemId, elem)
                                        imbuingItemId = null
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val emoji = when (elem) {
                                        DamageElement.PHYSICAL -> "⚔️"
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
                                            .size(24.dp)
                                            .background(elemColor.copy(0.15f), shape = RoundedCornerShape(4.dp))
                                            .border(1.dp, elemColor, shape = RoundedCornerShape(4.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(emoji, fontSize = 12.sp)
                                    }
                                    Text(
                                        text = elem.displayName.uppercase(),
                                        color = elemColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                
                                if (isCurrent) {
                                    Text(
                                        "CURRENT",
                                        color = LightGoldColor,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                } else if (!canAfford) {
                                    Text(
                                        "LOCKED (NEED GOLD)",
                                        color = Color.Red.copy(0.7f),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Text(
                                        "IMBUE",
                                        color = Color(0xFF4CAF50),
                                        fontSize = 9.sp,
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
}

// ==========================================
// --- TALENTS REMIXER ZONE: RESET & UPGRADE ---
// ==========================================

@Composable
fun TalentsRemixerZone(viewModel: GameViewModel, saveState: SaveState?) {
    val pStore = saveState ?: SaveState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Altar Header
        WoodGoldCard(modifier = Modifier.fillMaxWidth()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "🔮 ALTAR OF SYNAPTIC REMIXING 🔮", color = LightGoldColor, fontSize = 14.sp, fontWeight = FontWeight.Black)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "A shimmering field of raw neural static. Cleanse your patterns, recover spent wealth instantly, and redistribute your baseline attributes.",
                    color = ImmersiveTextSecondary,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { viewModel.resetTalentsAndRefund() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            brush = Brush.horizontalGradient(listOf(Color(0xFF8B1E1E), Color(0xFFB02222), Color(0xFF8B1E1E))),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(BorderStroke(1.5.dp, Color(0xFFFFD700)), shape = RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = "RESET ALL TALENTS & 100% REFUND",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }

        Text(
            text = "Baseline Celestial Talents Progression".uppercase(),
            color = LightGoldColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp
        )

        // Talent List with direct purchase abilities inside Town!
        val upgrades = listOf(
            Triple("hp", "❤️ HP: Max HP +10% per level", pStore.statHP),
            Triple("mp", "💧 MP: Max MP +15 per level", pStore.statMp),
            Triple("movespeed", "🏃 Movespeed: Locomotion Speed +5% per level", pStore.statMovespeed),
            Triple("cooldown", "⏳ Attack speed: Cast Cooldown -4% per level", pStore.statAttackSpeed),
            Triple("strength", "💪 Strength: Outgoing Damage +10% per level", pStore.statStrength),
            Triple("agility", "⚡ Agility: Speed +2% & Crit per level", pStore.statAgility),
            Triple("intelligence", "🔮 Intelligence: Spell Damage +10% per level", pStore.statIntelligence),
            Triple("wisdom", "🌱 Wisdom: Regen Recovery +15% per level", pStore.statWisdom),
            Triple("luck", "🍀 Luck: Evasion +4% & Crit per level", pStore.statLuck),
            Triple("accuracy", "🎯 Dexterity: Magnet collection range +20dp per level", pStore.statDexterity)
        )

        upgrades.forEach { (type, description, level) ->
            val nextCost = when (type) {
                "hp" -> (level + 1) * 90
                "mp" -> (level + 1) * 90
                "movespeed" -> (level + 1) * 110
                "cooldown" -> (level + 1) * 130
                "strength" -> (level + 1) * 120
                "agility" -> (level + 1) * 100
                "intelligence" -> (level + 1) * 120
                "wisdom" -> (level + 1) * 140
                "luck" -> (level + 1) * 80
                "accuracy" -> (level + 1) * 80
                else -> 9999
            }
            val canUpgrade = pStore.gold >= nextCost

            WoodGoldCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = description, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = "Current Status: Level $level / 5", color = ImmersiveTextSecondary, fontSize = 10.sp)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    if (level < 5) {
                        Button(
                            onClick = { viewModel.purchaseUpgrade(type, nextCost) },
                            colors = ButtonDefaults.buttonColors(containerColor = if (canUpgrade) Color(0xFF1E5230) else Color(0xFF1E140B)),
                            border = BorderStroke(1.dp, if (canUpgrade) Color(0xFF4CAF50) else ImmersiveBorder),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(text = "UP 🪙", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(text = "$nextCost", color = LightGoldColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    } else {
                        Text(text = "MAX LEVEL ✨", color = LightGoldColor, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
fun NpcDialogueOverlay(
    dialogue: com.example.viewmodel.NpcDialogue,
    selectedHero: HeroType,
    currentIndex: Int,
    isComplete: Boolean,
    onSkipOrNext: () -> Unit,
    onClose: () -> Unit
) {
    val fullText = dialogue.textList.getOrNull(currentIndex) ?: ""
    var visibleChars by remember(dialogue, currentIndex) { mutableStateOf(0) }

    LaunchedEffect(dialogue, currentIndex) {
        visibleChars = 0
        while (visibleChars < fullText.length) {
            delay(16) // Beautiful quick typewriter pacing
            visibleChars++
        }
    }

    val typewritingDone = visibleChars >= fullText.length
    val visibleOutputText = fullText.take(visibleChars)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f))
            .clickable {
                if (!typewritingDone) {
                    visibleChars = fullText.length
                } else {
                    onSkipOrNext()
                }
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .fillMaxWidth()
                .widthIn(max = 660.dp)
                .padding(24.dp)
                .background(
                    brush = Brush.verticalGradient(listOf(Color(0xFF1E130B), Color(0xFF0C0805))),
                    shape = RoundedCornerShape(20.dp)
                )
                .border(2.dp, LightGoldColor, shape = RoundedCornerShape(20.dp))
                .clickable(enabled = false) {} // Prevent click-throughs
                .padding(20.dp)
        ) {
            // Dialogue Speaker Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(LightGoldColor.copy(alpha = 0.15f), shape = RoundedCornerShape(17.dp))
                            .border(1.dp, LightGoldColor, shape = RoundedCornerShape(17.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = dialogue.emoji, fontSize = 18.sp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = dialogue.npcName.uppercase(),
                            color = LightGoldColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = dialogue.description,
                            color = ImmersiveTextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close conversation",
                        tint = ImmersiveTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Portraits and Dialogue Body row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 100.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. NPC Portrait (Left)
                val npcImgName = "${dialogue.npcName.lowercase()}.png"
                val npcBitmap = rememberAssetImage(npcImgName)
                
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .background(Color(0xFF0F0806), RoundedCornerShape(12.dp))
                        .border(
                            BorderStroke(
                                2.dp,
                                if (npcBitmap != null) LightGoldColor else ImmersiveBorder
                            ),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (npcBitmap != null) {
                        Image(
                            bitmap = npcBitmap,
                            contentDescription = dialogue.npcName,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        // Eufemia / Elder placeholder
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = dialogue.emoji, fontSize = 32.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(text = "ELDER", color = ImmersiveTextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 2. Dialogue text body (Middle)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 90.dp)
                ) {
                    Text(
                        text = visibleOutputText,
                        color = Color.White,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // 3. Hero Portrait (Right)
                val heroImgName = "${selectedHero.name.lowercase()}.png"
                val heroBitmap = rememberAssetImage(heroImgName)
                
                Box(
                    modifier = Modifier
                        .size(90.dp) // slightly smaller as listener
                        .background(Color(0xFF0F0806), RoundedCornerShape(12.dp))
                        .border(BorderStroke(1.dp, ImmersiveBorder), RoundedCornerShape(12.dp))
                        .alpha(0.6f) // Dimmed as listener
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (heroBitmap != null) {
                        Image(
                            bitmap = heroBitmap,
                            contentDescription = selectedHero.displayName,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(text = "👤", fontSize = 24.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Help Navigation prompt line at bottom of bubble
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Page ${currentIndex + 1} of ${dialogue.textList.size}",
                    color = ImmersiveTextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clickable {
                        if (!typewritingDone) {
                            visibleChars = fullText.length
                        } else {
                            onSkipOrNext()
                        }
                    }
                ) {
                    val promptText = if (!typewritingDone) {
                        "TOUCH TO SKIP TYPEWRITING ⚡"
                    } else if (currentIndex < dialogue.textList.size - 1) {
                        "CONTINUE NEXT PAGE ➡️"
                    } else {
                        "CLOSE CHAT OVERLAY ✅"
                    }

                    Text(
                        text = promptText,
                        color = if (!typewritingDone) LightGoldColor else Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    }
}

@Composable
fun TownUpgradesZone(
    viewModel: GameViewModel,
    saveState: SaveState?,
    onCloseSheet: () -> Unit,
    onStartPlacement: (String) -> Unit
) {
    val gold = saveState?.gold ?: 0
    val townLvl = saveState?.townLevel ?: 1
    val mightLvl = saveState?.townStrengthObeliskLevel ?: 0
    val goldLvl = saveState?.townGoldMarketLevel ?: 0
    val chronoLvl = saveState?.townChronoSpireLevel ?: 0
    val guardLvl = saveState?.townGuardTowerLevel ?: 0
    val auraLvl = saveState?.townAuraObeliskLevel ?: 0

    // Tab state
    var activeTab by remember { mutableStateOf("upgrades") } // "upgrades", "customization"

    var showUpgradeSurge by remember { mutableStateOf(false) }
    var surgingUpgradeName by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()

    // Cheapest upgrade is 5000 gold
    fun getUpgradeCost(type: String, currentLvl: Int): Int? {
        if (currentLvl >= 5) return null // Max reached
        return when (type) {
            "town" -> when (currentLvl) {
                1 -> 5000
                2 -> 8000
                3 -> 12000
                4 -> 18000
                else -> 25000
            }
            "might" -> when (currentLvl) {
                0 -> 5000
                1 -> 7500
                2 -> 11000
                3 -> 16000
                4 -> 22000
                else -> 30000
            }
            "gold" -> when (currentLvl) {
                0 -> 6000
                1 -> 9000
                2 -> 13000
                3 -> 18000
                4 -> 25000
                else -> 35000
            }
            "chrono" -> when (currentLvl) {
                0 -> 7000
                1 -> 10000
                2 -> 14000
                3 -> 20000
                4 -> 28000
                else -> 40000
            }
            "guard" -> when (currentLvl) {
                0 -> 5000
                1 -> 7500
                2 -> 10500
                3 -> 14500
                4 -> 20000
                else -> 25000
            }
            "aura" -> when (currentLvl) {
                0 -> 5500
                1 -> 8000
                2 -> 11500
                3 -> 15500
                4 -> 21000
                else -> 28000
            }
            else -> 99999
        }
    }

    val upgradeItems = listOf(
        Triple("town", "🏰 EXPAND TOWN AREA", "Extends map boundaries, adds roads, and unlocks specialized passive structures."),
        Triple("might", "⚔️ MIGHT OBELISK", "Increases base outgoing damage by +5.0% per upgrade level (max 5)."),
        Triple("gold", "🪙 GOLDEN MARKET CARAVAN", "Increases gold reward yield by +2.7% per level on boss defeat (max 5)."),
        Triple("chrono", "⏳ CHRONO SPIRE WATCHTOWER", "Accelerates recast cooldowns by -2.0% per level (max 5)."),
        Triple("guard", "🛡️ GUARD DEFENSE TOWER", "Boosts base armor/defense by +1.0 per level (max 5)."),
        Triple("aura", "💎 AURA OBELISK PRISM", "Expands item/gem attraction magnet range by +15dp per level (max 5).")
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Sleek Custom Tab Selector Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF140D09))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Pair("upgrades", "🏰 UPGRADES"),
                Pair("customization", "🎨 CUSTOMIZATION")
            ).forEach { (tabId, label) ->
                val isSelected = activeTab == tabId
                Button(
                    onClick = { activeTab = tabId },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) Color(0xFF8B6508) else Color(0xFF1E130E)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isSelected) Color.White else Color.Transparent),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else ImmersiveTextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // Tab Content Block
        if (activeTab == "upgrades") {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "ENDLESS EXPEDITION PASSIVE INFRASTRUCTURES",
                    color = LightGoldColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )

                upgradeItems.forEach { (type, name, desc) ->
                    val currentLvl = when (type) {
                        "town" -> townLvl
                        "might" -> mightLvl
                        "gold" -> goldLvl
                        "chrono" -> chronoLvl
                        "guard" -> guardLvl
                        "aura" -> auraLvl
                        else -> 0
                    }
                    val isLocked = type != "town" && townLvl < when (type) {
                        "might" -> 2
                        "gold" -> 3
                        "chrono" -> 4
                        "aura" -> 5
                        "guard" -> 2
                        else -> 1
                    }

                    val cost = getUpgradeCost(type, currentLvl)

                    WoodGoldCard(modifier = Modifier.fillMaxWidth(), isHighlight = !isLocked && cost != null && gold >= cost) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = name,
                                            color = if (isLocked) Color.Gray else Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (isLocked) {
                                            Text(
                                                text = "🔒 REQS: TOWN LVL ${when (type) {
                                                    "might" -> 2
                                                    "gold" -> 3
                                                    "chrono" -> 4
                                                    "aura" -> 5
                                                    "guard" -> 2
                                                    else -> 1
                                                }}",
                                                color = Color.Red,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.background(Color.Black).padding(2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = desc,
                                        color = ImmersiveTextSecondary,
                                        fontSize = 10.sp
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "LVL $currentLvl/5",
                                        color = if (currentLvl == 5) Color.Green else LightGoldColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )

                                    if (cost != null && !isLocked) {
                                        Button(
                                            onClick = {
                                                viewModel.purchaseTownUpgrade(type, cost)
                                                surgingUpgradeName = name
                                                showUpgradeSurge = true
                                                coroutineScope.launch {
                                                    delay(1800)
                                                    showUpgradeSurge = false
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (gold >= cost) Color(0xFF2E7D32) else Color(0xFF3E2723)
                                            ),
                                            modifier = Modifier.height(26.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "UPGRADE: 🪙$cost",
                                                color = Color.White,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    } else if (cost == null) {
                                        Text(
                                            text = "MAX LEVEL",
                                            color = Color.Green,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier
                                                .background(Color.Black)
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Themes and Placeable Decorations Customizer Panel
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Theme Skins
                Text(
                    text = "SELECT TOWN THEME SKIN",
                    color = LightGoldColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )

                val currentSkin = saveState?.townSkin ?: "default"
                val skins = listOf(
                    Triple("default", "DEFAULT SLAYER PLAZA", 1),
                    Triple("night", "🔮 MYSTIC NIGHT STARGLOW", 2),
                    Triple("blossom", "🌸 CHERRY BLOSSOM GARDENS", 3),
                    Triple("cyber", "⚡ NEON CYBERPUNK RIFT", 4),
                    Triple("hellfire", "🔥 VOLCANIC HELLFIRE CRATER", 5)
                )

                skins.forEach { (skinId, skinName, minTownLvl) ->
                    val isLocked = townLvl < minTownLvl
                    val isActive = currentSkin == skinId

                    WoodGoldCard(
                        modifier = Modifier.fillMaxWidth(),
                        isHighlight = isActive && !isLocked
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = skinName,
                                    color = if (isLocked) Color.Gray else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = when (skinId) {
                                        "default" -> "Lush green grass roads and warm stone paving."
                                        "night" -> "Dark twilight meadows under a canopy of falling starry dust particles."
                                        "blossom" -> "Beautiful pink petal storm drifting over blossom gardens."
                                        "cyber" -> "Dark blue matrix grid lines with high-voltage neon sparks."
                                        "hellfire" -> "Aggressive fire ember storm blowing over magma cracks."
                                        else -> ""
                                    },
                                    color = ImmersiveTextSecondary,
                                    fontSize = 8.sp,
                                    lineHeight = 11.sp
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            if (isLocked) {
                                Text(
                                    text = "🔒 REQS: TOWN Lvl $minTownLvl",
                                    color = Color.Red,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier
                                        .background(Color.Black)
                                        .padding(4.dp)
                                )
                            } else if (isActive) {
                                Text(
                                    text = "ACTIVE",
                                    color = Color(0xFF00E676),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier
                                        .background(Color.Black)
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            } else {
                                Button(
                                    onClick = { viewModel.setTownSkin(skinId) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF8B6508)),
                                    modifier = Modifier.height(26.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text("APPLY", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(ImmersiveBorder.copy(alpha = 0.5f))
                )

                // Placeable Decorations
                Text(
                    text = "DECORATIONS & CUSTOM EDIFICE BUILDINGS",
                    color = LightGoldColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )

                val decors = listOf(
                    Triple("stone_statue", "🗿 HEROIC STONE STATUE", 500),
                    Triple("fire_brazier", "🔥 ETERNAL FLAME BRAZIER", 300),
                    Triple("ancient_monolith", "💎 ANCIENT MANA MONOLITH", 800),
                    Triple("cherry_tree", "🌸 CHERRY BLOSSOM TREE", 600),
                    Triple("guild_banner", "🚩 CRIMSON GUILD BANNER", 400)
                )

                decors.forEach { (type, name, cost) ->
                    val canAfford = gold >= cost

                    WoodGoldCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = name,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = when (type) {
                                        "stone_statue" -> "A towering slate monument dedicated to past vanguard heroes."
                                        "fire_brazier" -> "Emits warm ambient lighting and animated rising embers."
                                        "ancient_monolith" -> "Channeled magical ley-lines that emit soft green light flashes."
                                        "cherry_tree" -> "Stunning cherry-blossom foliage shedding pink leaves."
                                        "guild_banner" -> "High-flying guild color standards blowing in the wind."
                                        else -> ""
                                    },
                                    color = ImmersiveTextSecondary,
                                    fontSize = 8.sp,
                                    lineHeight = 11.sp
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Button(
                                onClick = { onStartPlacement(type) },
                                enabled = canAfford,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (canAfford) Color(0xFF2E7D32) else Color(0xFF3E2723),
                                    disabledContainerColor = Color(0xFF3E2723)
                                ),
                                modifier = Modifier.height(26.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "BUY & PLACE: 🪙$cost",
                                    color = if (canAfford) Color.White else Color.Gray,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Clear Layout Button
                val hasPlacedDecors = saveState?.placedDecorations?.isNotEmpty() == true
                Button(
                    onClick = { viewModel.clearAllDecorations() },
                    enabled = hasPlacedDecors,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasPlacedDecors) Color(0xFFC62828) else Color(0xFF37474F)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "🗑️ CLEAR ALL PLACED DECORATIONS",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        if (showUpgradeSurge) {
            androidx.compose.ui.window.Dialog(
                onDismissRequest = { showUpgradeSurge = false }
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F0B09)),
                    border = BorderStroke(2.dp, Color(0xFFC5A059)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(280.dp)
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "ENERGY SURGE ACTIVATED!",
                            color = Color(0xFF00E676),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = surgingUpgradeName,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        JuicyLottieAnimation(
                            assetName = "obelisk_upgrade.json",
                            modifier = Modifier.size(140.dp)
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "OBELISK UPGRADED SUCCESSFULLY",
                            color = LightGoldColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TownHeroSelectZone(
    viewModel: GameViewModel,
    saveState: SaveState?,
    onCloseSheet: () -> Unit
) {
    var showPetSelectOverlay by remember { mutableStateOf(false) }
    val characters = HeroType.values()
    var selectedIndex by remember { mutableStateOf(characters.indexOf(viewModel.selectedHero).coerceAtLeast(0)) }
    val hero = characters[selectedIndex]
    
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

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. HERO LIST (LEFT PANEL)
        LazyColumn(
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(characters) { idx, charItem ->
                val isSelected = selectedIndex == idx
                val charUnlocked = when (charItem) {
                    HeroType.AZRIN, HeroType.AZRAEL -> true
                    HeroType.EZEKIEL -> saveState?.unlockedPaladin == true
                    HeroType.RAPHAEL -> saveState?.unlockedCleric == true
                    HeroType.AZAZEL -> saveState?.unlockedAzazel == true
                    HeroType.ONNEL -> saveState?.unlockedOnnel == true
                    HeroType.GREGGY -> saveState?.unlockedGreggy == true
                    HeroType.ALJAY -> saveState?.unlockedAljay == true
                }
                
                val isActiveHero = viewModel.selectedHero == charItem

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = if (isSelected) Color(0xFF2A1B0D) else Color(0xFF140D09),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) LightGoldColor else ImmersiveBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { selectedIndex = idx }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Small Thumbnail Portrait
                    val thumbName = "${charItem.name.lowercase()}.png"
                    val thumbBitmap = rememberAssetImage(thumbName)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color.Black, RoundedCornerShape(6.dp))
                            .border(1.dp, if (isSelected) LightGoldColor else ImmersiveBorder, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (thumbBitmap != null) {
                            Image(
                                bitmap = thumbBitmap,
                                contentDescription = charItem.displayName,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(text = "👤", fontSize = 16.sp)
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = charItem.displayName,
                                color = if (isSelected) Color.White else ImmersiveTextMain,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (isActiveHero) {
                                Text(
                                    text = "• ACTIVE",
                                    color = Color(0xFF4CAF50),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                        Text(
                            text = if (charUnlocked) "Unlocked" else "Locked 🔒",
                            color = if (charUnlocked) Color.Gray else Color.Red.copy(0.7f),
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }

        // 2. DETAIL PANEL (RIGHT PANEL)
        WoodGoldCard(
            modifier = Modifier
                .weight(1.8f)
                .fillMaxHeight(),
            isHighlight = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Portrait Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val heroImgName = "${hero.name.lowercase()}.png"
                        val heroBitmap = rememberAssetImage(heroImgName)
                        
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .background(Color.Black, RoundedCornerShape(12.dp))
                                .border(1.5.dp, LightGoldColor, RoundedCornerShape(12.dp))
                                .padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (heroBitmap != null) {
                                Image(
                                    bitmap = heroBitmap,
                                    contentDescription = hero.displayName,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text(text = "👤", fontSize = 32.sp)
                            }
                        }

                        Column {
                            Text(
                                text = hero.displayName.uppercase(),
                                color = LightGoldColor,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Gender: ${hero.gender}",
                                color = ImmersiveTextSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = hero.signatureWeaponName,
                                color = Color.White.copy(0.9f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(color = ImmersiveBorder, thickness = 0.5.dp)

                    // Hero lore story description
                    Text(
                        text = heroStories[hero] ?: "",
                        color = ImmersiveTextMain,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        fontFamily = FontFamily.Serif
                    )

                    HorizontalDivider(color = ImmersiveBorder, thickness = 0.5.dp)

                    // Base attributes
                    Text(
                        text = "BASE STATS:",
                        color = LightGoldColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        CustomStatBar("Health Points", hero.baseHp, 250f, hero.primaryColor)
                        CustomStatBar("Might Modifier", hero.baseMight * 100f, 200f, Color(0xFFE53935))
                        CustomStatBar("Stamina Speed", hero.baseSpeed, 6f, Color(0xFFFFB300))
                        CustomStatBar("Iron Defense", hero.baseArmor, 8f, Color(0xFF00ACC1))
                        CustomStatBar("Regen Recovery", hero.baseRegen, 3f, Color(0xFF43A047))
                    }

                    // Element Affinity & Upgrade Block
                    val elem = hero.primaryElement
                    val elemLvl = viewModel.getHeroElementLevel(hero)
                    val cost = elemLvl * 150
                    val canUpgradeAffinity = isUnlocked && (saveState?.gold ?: 0) >= cost && elemLvl < 50
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "ELEMENT AFFINITY: ${elem.displayName.uppercase()}",
                        color = Color(elem.colorHex),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Level $elemLvl / 50 (+${"%.1f".format((elemLvl - 1) * 2.5f)}% DMG)", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            if (elemLvl >= 50) {
                                Text("MAX LEVEL REACHED 🌟", color = LightGoldColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Text("Upgrade: 🪙 $cost Gold Seeds", color = ImmersiveTextSecondary, fontSize = 9.sp)
                            }
                        }
                        
                        if (elemLvl < 50) {
                            Button(
                                onClick = { viewModel.upgradeElementAffinity(hero) },
                                enabled = canUpgradeAffinity,
                                colors = ButtonDefaults.buttonColors(containerColor = if (canUpgradeAffinity) Color(0xFF1E5230) else Color(0xFF1E140B)),
                                border = BorderStroke(1.dp, if (canUpgradeAffinity) Color(0xFF43A047) else Color.Gray.copy(alpha = 0.3f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("UPGRADE", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    
                    // Display passives list
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val passives = listOf(
                            Triple(10, "Elemental Core", "Boosts element signature damage by +15%"),
                            Triple(20, "Elemental Guard", "Periodically spawns orbiting element barrier particles dealing heavy damage"),
                            Triple(30, "Elemental Overload", "30% chance on elemental attack to trigger splash damage explosion"),
                            Triple(40, "Elemental Infusion", "40% chance on hit to trigger element storm pool and restore HP"),
                            Triple(50, "Elemental Ascension", "+15% Max HP, +15% Speed, +15% Cooldown Haste, +35% elemental damage")
                        )
                        passives.forEach { (lvl, title, desc) ->
                            val isPassiveUnlocked = elemLvl >= lvl
                            val textColor = if (isPassiveUnlocked) Color.White else Color.Gray.copy(alpha = 0.7f)
                            val badgeColor = if (isPassiveUnlocked) Color(elem.colorHex) else Color(0xFF1E140C)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF0F0806), shape = RoundedCornerShape(6.dp))
                                    .border(0.5.dp, if (isPassiveUnlocked) LightGoldColor.copy(alpha = 0.5f) else ImmersiveBorder, shape = RoundedCornerShape(6.dp))
                                    .padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(badgeColor, shape = RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text("Lvl $lvl", color = if (isPassiveUnlocked) Color.White else Color.Gray, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, color = textColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                    Text(desc, color = textColor.copy(0.6f), fontSize = 8.sp)
                                }
                            }
                        }
                    }

                    // Pet Selector/Switch Button Block
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "🐾 ACTIVE COMPANION PET:",
                        color = LightGoldColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF140D09), shape = RoundedCornerShape(10.dp))
                            .border(1.dp, ImmersiveBorder, shape = RoundedCornerShape(10.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val pet = viewModel.selectedCompanion
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(pet.color.copy(0.2f), shape = RoundedCornerShape(8.dp))
                                    .border(1.dp, pet.color, shape = RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🐾", fontSize = 16.sp)
                            }
                            Column {
                                Text(pet.displayName.uppercase(), color = pet.color, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                Text("Lvl ${viewModel.getPetLevel(pet)} Supporter", color = Color.White.copy(0.7f), fontSize = 9.sp)
                            }
                        }
                        
                        if (isUnlocked) {
                            Button(
                                onClick = { showPetSelectOverlay = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5C3818)),
                                border = BorderStroke(1.dp, LightGoldColor),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text("SWITCH PET", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Switch button or Locked info
                if (isUnlocked) {
                    val isActive = viewModel.selectedHero == hero
                    if (isActive) {
                        Button(
                            onClick = {},
                            enabled = false,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1E5230),
                                disabledContainerColor = Color(0x331E5230)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(36.dp)
                        ) {
                            Text("CURRENTLY SELECTED", color = Color(0xFF81C784), fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    } else {
                        Button(
                            onClick = {
                                viewModel.selectedHero = hero
                                onCloseSheet()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .background(
                                    brush = Brush.horizontalGradient(listOf(Color(0xFF8B6B23), Color(0xFFD4AF37), Color(0xFF8B6B23))),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)), shape = RoundedCornerShape(10.dp))
                        ) {
                            Text("SWITCH TO HERO", color = Color(0xFF0C0805), fontWeight = FontWeight.Black, fontSize = 10.sp)
                        }
                    }
                } else {
                    val requiredLevel = when (hero) {
                        HeroType.AZAZEL -> 20
                        HeroType.ONNEL -> 40
                        HeroType.GREGGY -> 40
                        HeroType.ALJAY -> 65
                        else -> 1
                    }
                    val levelReached = saveState?.maxLevelReached ?: 1
                    val isLevelMet = levelReached >= requiredLevel
                    val canAfford = (saveState?.gold ?: 0) >= hero.unlockCost

                    if (!isLevelMet && !canAfford) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF1A0F07), RoundedCornerShape(10.dp))
                                .border(1.dp, Color.Red.copy(0.4f), RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "LOCKED: Reach High Score Level $requiredLevel or Unlock for ${hero.unlockCost} Gold",
                                color = Color.Red,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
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
                        Button(
                            onClick = {
                                viewModel.purchaseUpgrade(purchaseType, hero.unlockCost)
                            },
                            enabled = canAfford,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1E140B),
                                disabledContainerColor = Color(0xFF150E07)
                            ),
                            border = BorderStroke(1.dp, if (canAfford) LightGoldColor else Color.Gray.copy(alpha = 0.3f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(36.dp)
                        ) {
                            Text(
                                text = "UNLOCK FOR ${hero.unlockCost} GOLD",
                                color = if (canAfford) DeepGoldColor else Color.Gray,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPetSelectOverlay) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f))
                .clickable { showPetSelectOverlay = false },
            contentAlignment = Alignment.Center
        ) {
            WoodGoldCard(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .heightIn(max = 450.dp)
                    .clickable(enabled = false) {},
                isHighlight = true
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "🐾 SELECT COMPANION PET",
                            color = LightGoldColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black
                        )
                        IconButton(onClick = { showPetSelectOverlay = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                    
                    HorizontalDivider(color = ImmersiveBorder, thickness = 1.dp)
                    
                    val companionsList = CompanionType.values()
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(companionsList) { comp ->
                            val petUnlocked = when (comp) {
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
                            val isSelected = viewModel.selectedCompanion == comp
                            
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isSelected) Color(0xFF2A1B0D) else Color(0xFF0F0806),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) LightGoldColor else if (petUnlocked) ImmersiveBorder else Color.Red.copy(0.4f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable(enabled = petUnlocked) {
                                        viewModel.selectedCompanion = comp
                                        showPetSelectOverlay = false
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(comp.color.copy(0.15f), shape = RoundedCornerShape(6.dp))
                                        .border(1.5.dp, comp.color, shape = RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (petUnlocked) "🐾" else "🔒", fontSize = 16.sp)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = comp.displayName.uppercase(),
                                            color = if (petUnlocked) comp.color else Color.Gray,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (!petUnlocked) {
                                            Text(
                                                text = "🪙 ${comp.unlockCost}",
                                                color = LightGoldColor,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        text = comp.passiveDesc,
                                        color = if (petUnlocked) Color.White.copy(0.7f) else Color.Gray,
                                        fontSize = 8.sp,
                                        lineHeight = 10.sp
                                    )
                                }
                                if (isSelected) {
                                    Text("ACTIVE", color = Color(0xFF4CAF50), fontSize = 8.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

