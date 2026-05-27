package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GameAudioManager
import com.example.data.GameDatabase
import com.example.data.GameRepository
import com.example.data.SaveState
import com.example.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val gameDatabase = GameDatabase.getDatabase(application)
    private val repository = GameRepository(gameDatabase.gameDao())
    private val saveStateMutex = Mutex()

    // --- Database save state exposed as a reactive StateFlow ---
    val saveState = MutableStateFlow<SaveState?>(null)
    val allSaveStates = MutableStateFlow<List<SaveState>>(emptyList())

    var currentSlotId by mutableStateOf(1)
        private set

    private var saveStateJob: Job? = null

    fun observeSaveStateForSlot(slotId: Int) {
        saveStateJob?.cancel()
        saveStateJob = viewModelScope.launch {
            repository.getSaveState(slotId).collect { state ->
                saveState.value = state ?: SaveState(id = slotId, isInitialized = false)
                if (state != null && state.isInitialized) {
                    _selectedHero = try { HeroType.valueOf(state.runHero) } catch(e: Exception) { HeroType.AZRIN }
                    _selectedCompanion = try { CompanionType.valueOf(state.runCompanion) } catch(e: Exception) { CompanionType.GRIMMY }
                } else {
                    _selectedHero = HeroType.AZRIN
                    _selectedCompanion = CompanionType.GRIMMY
                }
                loadAllSaveStates()
            }
        }
        
        // Save to prefs
        viewModelScope.launch(Dispatchers.IO) {
            val sharedPrefs = getApplication<Application>().getSharedPreferences("az_survivor_prefs", Context.MODE_PRIVATE)
            sharedPrefs.edit().putInt("last_active_slot", slotId).apply()
        }
    }

    fun loadSlot(slotId: Int) {
        currentSlotId = slotId
        saveState.value = null
        observeSaveStateForSlot(slotId)
    }

    fun loadAllSaveStates() {
        viewModelScope.launch {
            val list = mutableListOf<SaveState>()
            for (id in 1..8) {
                val s = repository.getSaveStateSingle(id) ?: SaveState(id = id, isInitialized = false)
                list.add(s)
            }
            allSaveStates.value = list
        }
    }

    fun wipeSaveStateSlot(slotId: Int) {
        viewModelScope.launch {
            val resetState = SaveState(
                id = slotId,
                isInitialized = false
            )
            repository.save(resetState)
            if (currentSlotId == slotId) {
                observeSaveStateForSlot(slotId)
            } else {
                loadAllSaveStates()
            }
        }
    }

    fun finalizeSlotCreation(hero: HeroType, companion: CompanionType) {
        val slotId = currentSlotId
        viewModelScope.launch {
            val oldState = repository.getSaveStateSingle(slotId) ?: SaveState(id = slotId)
            val newState = oldState.copy(
                isInitialized = true,
                runHero = hero.name,
                runCompanion = companion.name,
                runHp = hero.baseHp,
                runMaxHp = hero.baseHp,
                hasActiveRun = false
            )
            repository.save(newState)
            observeSaveStateForSlot(slotId)
        }
    }

    fun getHeroTypeFromId(id: Int): HeroType {
        return when (id) {
            1 -> HeroType.AZRIN
            2 -> HeroType.AZRAEL
            3 -> HeroType.EZEKIEL
            4 -> HeroType.RAPHAEL
            5 -> HeroType.AZAZEL
            6 -> HeroType.ONNEL
            7 -> HeroType.GREGGY
            8 -> HeroType.ALJAY
            else -> HeroType.AZRIN
        }
    }

    private suspend fun propagateGlobalState(updateBlock: (SaveState) -> SaveState) {
        for (i in 1..8) {
            val s = repository.getSaveStateSingle(i) ?: continue
            repository.save(updateBlock(s))
        }
        loadAllSaveStates()
    }

    private val _screenState = mutableStateOf<ScreenState>(ScreenState.MainMenu)
    var screenState: ScreenState
        get() = _screenState.value
        private set(value) {
            val oldVal = _screenState.value
            _screenState.value = value
            if (oldVal != value) {
                @Suppress("SENSELESS_COMPARISON")
                if (audioManager != null) {
                    triggerAudioRefresh()
                }
            }
        }
    var cameFromTown by mutableStateOf(false)

    // --- Active Live Run Game States ---
    var playerX by mutableStateOf(0f)
    var playerY by mutableStateOf(0f)
    var playerHp by mutableStateOf(100f)
    var playerMaxHp by mutableStateOf(100f)
    var playerMp by mutableStateOf(50f)
    var playerMaxMp by mutableStateOf(50f)
    var playerLevel by mutableStateOf(1)
    var playerXp by mutableStateOf(0)
    var playerXpNeeded by mutableStateOf(100)
    var playerCoinsCollected by mutableStateOf(0) // Run level coins
    var scorekills by mutableStateOf(0)
    var gameTimeTicks by mutableStateOf(0L) // in loops
    var isPaused by mutableStateOf(false)
    var isFacingLeft by mutableStateOf(false)
    var isMoving by mutableStateOf(false)
    var tickTimerCycle by mutableStateOf(0f)

    // STAGE PROGRESS & EQUIPMENT STATES
    var runStageLevel by mutableStateOf(1)
    var runStageTicks by mutableStateOf(0L)
    var bossSpawnedForCurrentStage by mutableStateOf(false)
    var isShieldActive by mutableStateOf(false)
    var lastShieldBreakTick by mutableStateOf(0L)
    var isReviveChargedUsedInRun by mutableStateOf(false)
    var hasReceivedAljayGiftForStage by mutableStateOf(0)

    var selectedPortalTheme by mutableStateOf(MapTheme.FOREST)
    var currentRunMapTheme by mutableStateOf(MapTheme.FOREST)
    
    // Active gameplay portals state
    var showPortals by mutableStateOf(false)
    var bluePortalX by mutableStateOf(0f)
    var bluePortalY by mutableStateOf(0f)
    var redPortalX by mutableStateOf(0f)
    var redPortalY by mutableStateOf(0f)
    var isNearBluePortal by mutableStateOf(false)
    var isNearRedPortal by mutableStateOf(false)
    var lastBossDeathX by mutableStateOf(0f)
    var lastBossDeathY by mutableStateOf(0f)

    val currentMapTheme: MapTheme
        get() = currentRunMapTheme

    // Selection Hold State
    private var _selectedHero by mutableStateOf(HeroType.AZRIN)
    var selectedHero: HeroType
        get() = _selectedHero
        set(value) {
            _selectedHero = value
            // Save to database slot if initialized
            viewModelScope.launch {
                saveStateMutex.withLock {
                    val current = saveState.value
                    if (current != null && current.isInitialized && current.runHero != value.name) {
                        repository.save(current.copy(runHero = value.name))
                    }
                }
            }
            // Save to SharedPreferences
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    val sharedPrefs = getApplication<Application>().getSharedPreferences("az_survivor_prefs", Context.MODE_PRIVATE)
                    sharedPrefs.edit().putString("last_hero", value.name).apply()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

    private var _selectedCompanion by mutableStateOf(CompanionType.GRIMMY)
    var selectedCompanion: CompanionType
        get() = _selectedCompanion
        set(value) {
            _selectedCompanion = value
            // Save to database slot if initialized
            viewModelScope.launch {
                saveStateMutex.withLock {
                    val current = saveState.value
                    if (current != null && current.isInitialized && current.runCompanion != value.name) {
                        repository.save(current.copy(runCompanion = value.name))
                    }
                }
            }
        }

    // Active weapon abilities & passive skills inside run
    val activeAbilitiesList = CopyOnWriteArrayList<ActiveAbility>()
    val passiveAbilitiesMap = ConcurrentHashMap<String, Int>() // id -> level

    // Lists of real-time physics entities (Engine lists mapped safely)
    val activeMonsters = mutableListOf<ActiveMonster>()
    val activeProjectiles = mutableListOf<ActiveProjectile>()
    val groundSpellPools = mutableListOf<GroundSpellPool>()
    val xpGems = mutableListOf<XpGem>()
    val floatingTexts = mutableListOf<FloatingText>()
    val particles = mutableListOf<Particle>()
    val battleObstacles = mutableListOf<BattleObstacle>()

    // Level-Up / Upgrades Choices States
    var showLevelUpOverlay by mutableStateOf(false)
    var showUpgradePathOverlay by mutableStateOf(false)
    var showCharacterUi by mutableStateOf(false)
    var showPauseMenu by mutableStateOf(false)

    val audioManager = GameAudioManager(application, viewModelScope) {
        triggerAudioRefresh()
    }

    val isMusicEnabled: Boolean
        get() = audioManager.isMusicEnabled

    val isSfxEnabled: Boolean
        get() = audioManager.isSfxEnabled

    fun updateMusicEnabled(enabled: Boolean) {
        audioManager.updateMusicEnabled(enabled)
    }

    fun updateSfxEnabled(enabled: Boolean) {
        audioManager.updateSfxEnabled(enabled)
    }

    val currentMight: Float
        get() {
            val pStore = saveState.value ?: SaveState()
            var eqMight = 0f
            val eqItems = listOf<String>(
                pStore.equippedWeapon, pStore.equippedArmor, pStore.equippedHeadgear,
                pStore.equippedGauntlets, pStore.equippedBoots, pStore.equippedAccessory
            ).mapNotNull { id -> EquipmentCatalog.items.find { it.id == id } }
            eqItems.forEach { eqMight += it.bonusMight }
            val mightMultiplier = selectedHero.baseMight * (1f + pStore.statStrength * 0.1f + pStore.townStrengthObeliskLevel * 0.05f + eqMight)
            val inRunMightMod = 1f + (passiveAbilitiesMap["might"] ?: 0) * 0.1f
            return mightMultiplier * inRunMightMod
        }

    val currentIntelligence: Float
        get() {
            val pStore = saveState.value ?: SaveState()
            val baseInt = 1f + pStore.statIntelligence * 0.1f
            val inRunIntMod = 1f + (passiveAbilitiesMap["might"] ?: 0) * 0.08f
            return baseInt * inRunIntMod
        }

    val currentSpeed: Float
        get() {
            val pStore = saveState.value ?: SaveState()
            var eqSpeed = 0f
            val eqItems = listOf<String>(
                pStore.equippedWeapon, pStore.equippedArmor, pStore.equippedHeadgear,
                pStore.equippedGauntlets, pStore.equippedBoots, pStore.equippedAccessory
            ).mapNotNull { id -> EquipmentCatalog.items.find { it.id == id } }
            eqItems.forEach { eqSpeed += it.bonusSpeed }
            val agilityBonus = pStore.statAgility * 0.02f
            val speedMult = selectedHero.baseSpeed * (1f + pStore.statMovespeed * 0.05f + agilityBonus + eqSpeed)
            val inRunSpeedMod = 1f + (passiveAbilitiesMap["speed"] ?: 0) * 0.08f
            return speedMult * inRunSpeedMod
        }

    val currentRegen: Float
        get() {
            val pStore = saveState.value ?: SaveState()
            var eqRegen = 0f
            val eqItems = listOf<String>(
                pStore.equippedWeapon, pStore.equippedArmor, pStore.equippedHeadgear,
                pStore.equippedGauntlets, pStore.equippedBoots, pStore.equippedAccessory
            ).mapNotNull { id -> EquipmentCatalog.items.find { it.id == id } }
            eqItems.forEach { eqRegen += it.bonusRegen }
            val baseRegen = selectedHero.baseRegen + (pStore.statWisdom * 0.15f) + eqRegen
            val inRunRegenMod = (passiveAbilitiesMap["regen"] ?: 0) * 0.5f
            return baseRegen + inRunRegenMod
        }

    var pendingUpgradeAbilityId by mutableStateOf<String?>(null)
    
    var levelUpChoices = mutableListOf<PassiveAbility>()
    var upgradePathChoices = mutableListOf<UpgradeOption>()

    // --- Co-op Multiplayer States ---
    var isCoopMode by mutableStateOf(false)
    var isPlayerDowned by mutableStateOf(false)
    var playerReviveProgress by mutableStateOf(0f)
    var coopPlayers = mutableListOf<CoopPlayer>()
    var selectedLobbyId by mutableStateOf("")
    var isHostMatch by mutableStateOf(false)
    var activeLobbiesList by mutableStateOf(listOf<CoopLobbyInfo>())
    var coopChatMessage by mutableStateOf("")
    val coopChatLogs = androidx.compose.runtime.mutableStateListOf<String>()

    // Movement axes
    var moveJoystickX by mutableStateOf(0f)
    var moveJoystickY by mutableStateOf(0f)

    // Dash states
    var dashCooldownTicks by mutableStateOf(0L)
    var dashDurationTicks by mutableStateOf(0L)
    val maxDashCooldownTicks = 180L // 3 seconds at 60 FPS
    val maxDashDurationTicks = 30L  // 0.5 seconds at 60 FPS

    // Onnel special skill state
    var onnelHealCooldownTicks by mutableStateOf(0L)

    // Summoned Footmen list
    val summonedFootmen = mutableListOf<SummonedFootman>()

    // Unique IDs for entities
    private var entityIdCounter = 0L
    private var gameLoopJob: Job? = null

    init {
        // Initialize empty database records for all slots if absent
        viewModelScope.launch {
            for (id in 1..8) {
                if (repository.getSaveStateSingle(id) == null) {
                    repository.save(SaveState(
                        id = id,
                        isInitialized = false
                    ))
                }
            }
            
            // Load last active slot from prefs
            val lastSlot = withContext(Dispatchers.IO) {
                val sharedPrefs = getApplication<Application>().getSharedPreferences("az_survivor_prefs", Context.MODE_PRIVATE)
                sharedPrefs.getInt("last_active_slot", 1)
            }
            currentSlotId = lastSlot
            observeSaveStateForSlot(lastSlot)
        }
    }

    var isResumePending by mutableStateOf(false)

    // Navigation triggers
    fun navigateTo(state: ScreenState, isResume: Boolean = false) {
        screenState = state
        if (state == ScreenState.Town) {
            isResumePending = isResume
        }
        if (state == ScreenState.ActiveGame) {
            if (!isResume) {
                startNewGame()
            } else {
                if (gameLoopJob == null) {
                    gameLoopJob = viewModelScope.launch(Dispatchers.Default) {
                        while (true) {
                            if (!isPaused) {
                                updatePhysicsAndTicks()
                            }
                            delay(16)
                        }
                    }
                }
            }
        } else {
            stopGameLoop()
        }
    }

    fun enterBluePortal() {
        if (!showPortals) return
        showPortals = false
        isNearBluePortal = false
        isNearRedPortal = false
        playerHp = playerMaxHp
        synchronized(activeMonsters) { activeMonsters.safeClear() }
        synchronized(activeProjectiles) { activeProjectiles.safeClear() }
        synchronized(groundSpellPools) { groundSpellPools.safeClear() }
        synchronized(particles) { particles.safeClear() }
        synchronized(xpGems) { xpGems.safeClear() }
        spawnFlashDamageFloatingText("🌀 RETURNING TO TOWN...", playerX, playerY - 45f, Color(0xFF00FFB3))
        saveActiveRunState()
        viewModelScope.launch {
            delay(1000)
            navigateTo(ScreenState.Town, isResume = true)
        }
    }

    fun isBossType(type: MonsterType): Boolean {
        return type == MonsterType.FROST_LICH ||
               type == MonsterType.VOID_TERROR ||
               type == MonsterType.DESERT_EMPEROR ||
               type == MonsterType.TOXIC_HYDRA ||
               type == MonsterType.NEON_MECH ||
               type == MonsterType.GRAND_SKELETON ||
               type == MonsterType.VILE_SAGE ||
               type == MonsterType.DEATH_KNIGHT ||
               type == MonsterType.COMMANDO_WOLF ||
               type == MonsterType.ANCIENT_BEETLE ||
               type == MonsterType.ELITE_BOSS
    }

    fun advanceToNextStageLevel() {
        runStageLevel++
        runStageTicks = 0L
        bossSpawnedForCurrentStage = false
        playerHp = playerMaxHp
        
        synchronized(activeMonsters) { activeMonsters.safeClear() }
        synchronized(activeProjectiles) { activeProjectiles.safeClear() }
        synchronized(groundSpellPools) { groundSpellPools.safeClear() }
        synchronized(particles) { particles.safeClear() }
        synchronized(xpGems) { xpGems.safeClear() }
        
        // Change Map Theme every 3 levels: when (runStageLevel - 1) % 3 == 0
        if ((runStageLevel - 1) % 3 == 0) {
            val nextTheme = getNextMapTheme(currentRunMapTheme)
            currentRunMapTheme = nextTheme
            spawnFlashDamageFloatingText("✨ NEW THEME: ${nextTheme.displayName.uppercase()}!", playerX, playerY - 70f, Color(0xFFFFD700))
        }
        
        spawnBattleObstacles()
        spawnFlashDamageFloatingText("⭐ DESCENDED TO FLOOR $runStageLevel!", playerX, playerY - 45f, Color(0xFF00E676))
        saveActiveRunState()
        triggerAudioRefresh()
        isPaused = false
    }

    fun enterRedPortal() {
        if (!showPortals) return
        showPortals = false
        isNearBluePortal = false
        isNearRedPortal = false
        advanceToNextStageLevel()
    }

    fun getNextMapTheme(current: MapTheme): MapTheme {
        val themes = MapTheme.values()
        val currentIndex = themes.indexOf(current)
        val nextIndex = (currentIndex + 1) % themes.size
        return themes[nextIndex]
    }

    // --- Active Run Persistence Engine (Save / Resume / Clear) ---
    fun saveActiveRunState() {
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val saved = repository.getSaveStateSingle(slotId) ?: SaveState(id = slotId)
                val abilsStr = activeAbilitiesList.joinToString(",") { "${it.id}:${it.level}" }
                val passStr = passiveAbilitiesMap.map { "${it.key}:${it.value}" }.joinToString(",")
                
                // Calculate earned gold with multipliers (equipment, torment, blessings)
                val eqItems = listOf(
                    saved.equippedWeapon,
                    saved.equippedArmor,
                    saved.equippedHeadgear,
                    saved.equippedGauntlets,
                    saved.equippedBoots,
                    saved.equippedAccessory
                ).mapNotNull { id -> EquipmentCatalog.items.find { it.id == id } }
                val eqGold = eqItems.sumOf { it.bonusGold.toDouble() }.toFloat()

                val torment = saved.portalTormentLevel
                val tormentGoldBonus = when (torment) {
                    1 -> 0.5f
                    2 -> 1.0f
                    3 -> 1.5f
                    4 -> 2.2f
                    5 -> 3.0f
                    else -> 0f
                }
                val blessingGoldBonus = if (saved.activeBlessingType == "gold" && saved.activeBlessingRunsLeft > 0) 0.2f else 0f
                val bonusGoldMult = 1f + saved.townGoldMarketLevel * 0.027f + tormentGoldBonus + blessingGoldBonus + eqGold
                
                val totalCollectedWithBonus = (playerCoinsCollected * bonusGoldMult).toInt()
                val nextGold = saved.gold + totalCollectedWithBonus
                
                // Reset playerCoinsCollected after securing it in permanent gold
                playerCoinsCollected = 0

                val updated = saved.copy(
                    gold = nextGold,
                    hasActiveRun = true,
                    runHero = selectedHero.name,
                    runCompanion = selectedCompanion.name,
                    runMapTheme = currentRunMapTheme.name,
                    runStageLevel = runStageLevel,
                    runHp = playerHp,
                    runMaxHp = playerMaxHp,
                    runLevel = playerLevel,
                    runXp = playerXp,
                    runXpNeeded = playerXpNeeded,
                    runCoins = 0, // Reset run coins since they are transferred to permanent gold!
                    runKills = scorekills,
                    runTicks = gameTimeTicks,
                    runStageTicks = runStageTicks,
                    runAbilities = abilsStr,
                    runPassives = passStr,
                    runShowPortals = showPortals,
                    runBossSpawned = bossSpawnedForCurrentStage
                )
                repository.save(updated)
            }
        }
    }

    fun clearActiveRunStateInDb() {
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val saved = repository.getSaveStateSingle(slotId) ?: return@withLock
                repository.save(saved.copy(hasActiveRun = false))
            }
        }
    }

    fun continueSavedRunState() {
        val saved = saveState.value ?: return
        if (!saved.hasActiveRun) return

        selectedHero = try { HeroType.valueOf(saved.runHero) } catch(e: Exception) { HeroType.AZRIN }
        selectedCompanion = try { CompanionType.valueOf(saved.runCompanion) } catch(e: Exception) { CompanionType.GRIMMY }
        currentRunMapTheme = try { MapTheme.valueOf(saved.runMapTheme) } catch(e: Exception) { MapTheme.FOREST }
        runStageLevel = saved.runStageLevel
        playerHp = saved.runHp
        playerMaxHp = saved.runMaxHp
        playerLevel = saved.runLevel
        playerXp = saved.runXp
        playerXpNeeded = saved.runXpNeeded
        playerCoinsCollected = saved.runCoins
        scorekills = saved.runKills
        gameTimeTicks = saved.runTicks
        runStageTicks = saved.runStageTicks

        activeAbilitiesList.clear()
        if (saved.runAbilities.isNotEmpty()) {
            saved.runAbilities.split(",").forEach { part ->
                val tokens = part.split(":")
                if (tokens.size == 2) {
                    val id = tokens[0]
                    val lvl = tokens[1].toIntOrNull() ?: 1
                    val matchingPassive = PassiveAbilityCatalog.passives.find { it.id == id }
                    activeAbilitiesList.add(ActiveAbility(
                        id = id,
                        name = matchingPassive?.name ?: id.replace("_", " ").uppercase(),
                        description = matchingPassive?.description ?: "",
                        level = lvl
                    ))
                }
            }
        } else {
            activeAbilitiesList.add(ActiveAbility(
                id = selectedHero.activeAbilityId,
                name = selectedHero.signatureWeaponName,
                description = selectedHero.signatureWeaponDesc,
                level = 1
            ))
        }

        passiveAbilitiesMap.clear()
        if (saved.runPassives.isNotEmpty()) {
            saved.runPassives.split(",").forEach { part ->
                val tokens = part.split(":")
                if (tokens.size == 2) {
                    val id = tokens[0]
                    val lvl = tokens[1].toIntOrNull() ?: 1
                    passiveAbilitiesMap[id] = lvl
                }
            }
        }

        val wisdomMpBonus = saved.statWisdom * 15f
        playerMaxMp = 50f + saved.statMp * 15f + wisdomMpBonus
        playerMp = playerMaxMp

        playerX = 0f
        playerY = 0f
        
        showPortals = saved.runShowPortals
        bossSpawnedForCurrentStage = saved.runBossSpawned
        isNearBluePortal = false
        isNearRedPortal = false
        lastBossDeathX = 0f
        lastBossDeathY = 0f

        activeMonsters.safeClear()
        activeProjectiles.safeClear()
        groundSpellPools.safeClear()
        xpGems.safeClear()
        floatingTexts.safeClear()
        particles.safeClear()
        spawnBattleObstacles()

        isPaused = showPortals
        showLevelUpOverlay = false
        showUpgradePathOverlay = false
        showCharacterUi = false

        navigateTo(ScreenState.Town, isResume = true)
    }

    // --- Roguelike Permanency Shop Actions ---
    fun purchaseUpgrade(type: String, cost: Int) {
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val current = repository.getSaveStateSingle(slotId) ?: return@withLock
                if (current.gold < cost) return@withLock

                val updated = when (type) {
                    "hp" -> {
                        if (current.statHP >= 5) return@withLock
                        current.copy(gold = current.gold - cost, statHP = current.statHP + 1)
                    }
                    "mp" -> {
                        if (current.statMp >= 5) return@withLock
                        current.copy(gold = current.gold - cost, statMp = current.statMp + 1)
                    }
                    "movespeed" -> {
                        if (current.statMovespeed >= 5) return@withLock
                        current.copy(gold = current.gold - cost, statMovespeed = current.statMovespeed + 1)
                    }
                    "cooldown" -> {
                        if (current.statAttackSpeed >= 5) return@withLock
                        current.copy(gold = current.gold - cost, statAttackSpeed = current.statAttackSpeed + 1)
                    }
                    "strength" -> {
                        if (current.statStrength >= 5) return@withLock
                        current.copy(gold = current.gold - cost, statStrength = current.statStrength + 1)
                    }
                    "agility" -> {
                        if (current.statAgility >= 5) return@withLock
                        current.copy(gold = current.gold - cost, statAgility = current.statAgility + 1)
                    }
                    "intelligence" -> {
                        if (current.statIntelligence >= 5) return@withLock
                        current.copy(gold = current.gold - cost, statIntelligence = current.statIntelligence + 1)
                    }
                    "wisdom" -> {
                        if (current.statWisdom >= 5) return@withLock
                        current.copy(gold = current.gold - cost, statWisdom = current.statWisdom + 1)
                    }
                    "luck" -> {
                        if (current.statLuck >= 5) return@withLock
                        current.copy(gold = current.gold - cost, statLuck = current.statLuck + 1)
                    }
                    "accuracy" -> {
                        if (current.statDexterity >= 5) return@withLock
                        current.copy(gold = current.gold - cost, statDexterity = current.statDexterity + 1)
                    }
                    "ezekiel" -> {
                        if (current.unlockedPaladin) return@withLock
                        _selectedHero = HeroType.EZEKIEL
                        current.copy(gold = current.gold - cost, unlockedPaladin = true, runHero = "EZEKIEL")
                    }
                    "raphael" -> {
                        if (current.unlockedCleric) return@withLock
                        _selectedHero = HeroType.RAPHAEL
                        current.copy(gold = current.gold - cost, unlockedCleric = true, runHero = "RAPHAEL")
                    }
                    "azazel" -> {
                        if (current.unlockedAzazel) return@withLock
                        _selectedHero = HeroType.AZAZEL
                        current.copy(gold = current.gold - cost, unlockedAzazel = true, runHero = "AZAZEL")
                    }
                    "onnel" -> {
                        if (current.unlockedOnnel) return@withLock
                        _selectedHero = HeroType.ONNEL
                        current.copy(gold = current.gold - cost, unlockedOnnel = true, runHero = "ONNEL")
                    }
                    "greggy" -> {
                        if (current.unlockedGreggy) return@withLock
                        _selectedHero = HeroType.GREGGY
                        current.copy(gold = current.gold - cost, unlockedGreggy = true, runHero = "GREGGY")
                    }
                    "aljay" -> {
                        if (current.unlockedAljay) return@withLock
                        _selectedHero = HeroType.ALJAY
                        current.copy(gold = current.gold - cost, unlockedAljay = true, runHero = "ALJAY")
                    }
                    "fenix" -> {
                        if (current.unlockedFenix) return@withLock
                        _selectedCompanion = CompanionType.FENIX
                        current.copy(gold = current.gold - cost, unlockedFenix = true, runCompanion = "FENIX")
                    }
                    "pixie" -> {
                        if (current.unlockedPixie) return@withLock
                        _selectedCompanion = CompanionType.PIXIE
                        current.copy(gold = current.gold - cost, unlockedPixie = true, runCompanion = "PIXIE")
                    }
                    "panda" -> {
                        if (current.unlockedPet5) return@withLock
                        _selectedCompanion = CompanionType.PANDA
                        current.copy(gold = current.gold - cost, unlockedPet5 = true, runCompanion = "PANDA")
                    }
                    "dragonet" -> {
                        if (current.unlockedPet6) return@withLock
                        _selectedCompanion = CompanionType.DRAGONET
                        current.copy(gold = current.gold - cost, unlockedPet6 = true, runCompanion = "DRAGONET")
                    }
                    "frosty" -> {
                        if (current.unlockedPet7) return@withLock
                        _selectedCompanion = CompanionType.FROSTY
                        current.copy(gold = current.gold - cost, unlockedPet7 = true, runCompanion = "FROSTY")
                    }
                    else -> current
                }

                if (updated != current) {
                    repository.save(updated)
                }
            }
        }
    }

    fun purchaseTownUpgrade(type: String, cost: Int) {
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val current = repository.getSaveStateSingle(slotId) ?: return@withLock
                if (current.gold < cost) return@withLock

                val updated = when (type) {
                    "town" -> {
                        if (current.townLevel >= 5) return@withLock
                        current.copy(gold = current.gold - cost, townLevel = current.townLevel + 1)
                    }
                    "might" -> {
                        if (current.townStrengthObeliskLevel >= 5) return@withLock
                        current.copy(gold = current.gold - cost, townStrengthObeliskLevel = current.townStrengthObeliskLevel + 1)
                    }
                    "gold" -> {
                        if (current.townGoldMarketLevel >= 5) return@withLock
                        current.copy(gold = current.gold - cost, townGoldMarketLevel = current.townGoldMarketLevel + 1)
                    }
                    "chrono" -> {
                        if (current.townChronoSpireLevel >= 5) return@withLock
                        current.copy(gold = current.gold - cost, townChronoSpireLevel = current.townChronoSpireLevel + 1)
                    }
                    "guard" -> {
                        if (current.townGuardTowerLevel >= 5) return@withLock
                        current.copy(gold = current.gold - cost, townGuardTowerLevel = current.townGuardTowerLevel + 1)
                    }
                    "aura" -> {
                        if (current.townAuraObeliskLevel >= 5) return@withLock
                        current.copy(gold = current.gold - cost, townAuraObeliskLevel = current.townAuraObeliskLevel + 1)
                    }
                    else -> current
                }

                repository.save(updated)
            }
        }
    }

    fun setTownSkin(skin: String) {
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val current = repository.getSaveStateSingle(slotId) ?: return@withLock
                repository.save(current.copy(townSkin = skin))
            }
        }
    }

    fun setPortalTormentLevel(level: Int) {
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val current = repository.getSaveStateSingle(slotId) ?: return@withLock
                repository.save(current.copy(portalTormentLevel = level))
            }
        }
    }

    fun tossCoinAtWell(): String? {
        val current = saveState.value ?: return null
        if (current.gold < 100) return null
        val blessingTypes = listOf("might", "health", "speed", "gold", "haste")
        val chosen = blessingTypes.random()
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val fresh = repository.getSaveStateSingle(slotId) ?: return@withLock
                repository.save(fresh.copy(
                    gold = fresh.gold - 100,
                    activeBlessingType = chosen,
                    activeBlessingRunsLeft = 1
                ))
            }
        }
        return chosen
    }

    fun addPlacedDecoration(type: String, x: Float, y: Float, cost: Int): Boolean {
        val current = saveState.value ?: return false
        if (current.gold < cost) return false
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val fresh = repository.getSaveStateSingle(slotId) ?: return@withLock
                val currentDecors = fresh.placedDecorations
                val newDecor = "$type:$x:$y"
                val updatedDecors = if (currentDecors.isEmpty()) newDecor else "$currentDecors,$newDecor"
                repository.save(fresh.copy(
                    gold = fresh.gold - cost,
                    placedDecorations = updatedDecors
                ))
            }
        }
        return true
    }

    fun clearAllDecorations() {
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val current = repository.getSaveStateSingle(slotId) ?: return@withLock
                repository.save(current.copy(placedDecorations = ""))
            }
        }
    }

    fun isPointInPolygon(p: androidx.compose.ui.geometry.Offset, polygon: List<androidx.compose.ui.geometry.Offset>): Boolean {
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

    fun isPointInPolygonOptimized(pX: Float, pY: Float, vertices: List<androidx.compose.ui.geometry.Offset>, obsX: Float, obsY: Float, scale: Float): Boolean {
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

    fun getClosestPointOnSegment(p: androidx.compose.ui.geometry.Offset, a: androidx.compose.ui.geometry.Offset, b: androidx.compose.ui.geometry.Offset): androidx.compose.ui.geometry.Offset {
        val abX = b.x - a.x
        val abY = b.y - a.y
        val apX = p.x - a.x
        val apY = p.y - a.y
        val abLenSq = abX * abX + abY * abY
        if (abLenSq == 0f) return a
        val t = ((apX * abX + apY * abY) / abLenSq).coerceIn(0f, 1f)
        return androidx.compose.ui.geometry.Offset(a.x + abX * t, a.y + abY * t)
    }

    fun getClosestPointOnPolygon(p: androidx.compose.ui.geometry.Offset, polygon: List<androidx.compose.ui.geometry.Offset>): androidx.compose.ui.geometry.Offset {
        var minDist = Float.MAX_VALUE
        var closestPoint = p
        var j = polygon.size - 1
        for (i in polygon.indices) {
            val vi = polygon[i]
            val vj = polygon[j]
            val pt = getClosestPointOnSegment(p, vi, vj)
            val dx = p.x - pt.x
            val dy = p.y - pt.y
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < minDist) {
                minDist = dist
                closestPoint = pt
            }
            j = i
        }
        return closestPoint
    }

    fun getClosestPointOnPolygonOptimized(pX: Float, pY: Float, vertices: List<androidx.compose.ui.geometry.Offset>, obsX: Float, obsY: Float, scale: Float): androidx.compose.ui.geometry.Offset {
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
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < minDist) {
                minDist = dist
                closestX = ptX
                closestY = ptY
            }
            j = i
        }
        return androidx.compose.ui.geometry.Offset(closestX, closestY)
    }

    private fun isNearExistingObstacle(x: Float, y: Float, threshold: Float): Boolean {
        synchronized(battleObstacles) {
            for (obs in battleObstacles) {
                val dx = obs.x - x
                val dy = obs.y - y
                if (sqrt(dx * dx + dy * dy) < threshold) {
                    return true
                }
            }
        }
        return false
    }

    fun spawnBattleObstacles() {
        synchronized(battleObstacles) {
            battleObstacles.clear()
            val levelIdx = ((runStageLevel - 1) % 4) + 1
            when (levelIdx) {
                1 -> {
                    // Scattered wilderness: 40 obstacles spread across [-2300f, 2300f]
                    repeat(40) {
                        var ox: Float
                        var oy: Float
                        var dist: Float
                        var attempts = 0
                        do {
                            ox = (Random.nextFloat() * 4600f) - 2300f
                            oy = (Random.nextFloat() * 4600f) - 2300f
                            dist = sqrt((ox - playerX) * (ox - playerX) + (oy - playerY) * (oy - playerY))
                            attempts++
                        } while (dist < 180f && attempts < 100)
                        
                        val type = when (Random.nextInt(4)) {
                            0 -> "tree"
                            1 -> "rocks"
                            2 -> "pillar"
                            else -> "wall"
                        }
                        val radius = when (type) {
                            "tree" -> 24f
                            "rocks" -> 20f
                            "pillar" -> 22f
                            else -> 25f
                        }
                        battleObstacles.add(BattleObstacle(type, ox, oy, radius))
                    }
                }
                2 -> {
                    // Labyrinth of Decay: Porous maze walls at grid intersections
                    for (gx in -2000..2000 step 500) {
                        for (gy in -2000..2000 step 500) {
                            // Skip some intersections to create larger corridors & openings
                            val skipHash = kotlin.math.abs(gx * 31 + gy * 17) % 10
                            if (skipHash < 3) continue
                            
                            val ox = gx.toFloat() + (Random.nextFloat() * 100f - 50f)
                            val oy = gy.toFloat() + (Random.nextFloat() * 100f - 50f)
                            
                            val dist = sqrt((ox - playerX) * (ox - playerX) + (oy - playerY) * (oy - playerY))
                            if (dist < 180f) continue
                            
                            val type = if (skipHash % 2 == 0) "wall" else "pillar"
                            val radius = if (type == "wall") 25f else 22f
                            battleObstacles.add(BattleObstacle(type, ox, oy, radius))
                        }
                    }
                    // Scatter mossy blighted trees/rocks in open areas
                    repeat(15) {
                        var ox: Float
                        var oy: Float
                        var dist: Float
                        var attempts = 0
                        do {
                            ox = (Random.nextFloat() * 4400f) - 2200f
                            oy = (Random.nextFloat() * 4400f) - 2200f
                            dist = sqrt((ox - playerX) * (ox - playerX) + (oy - playerY) * (oy - playerY))
                            attempts++
                        } while ((dist < 180f || isNearExistingObstacle(ox, oy, 100f)) && attempts < 100)
                        
                        if (attempts < 100) {
                            val type = if (Random.nextBoolean()) "tree" else "rocks"
                            val radius = if (type == "tree") 24f else 20f
                            battleObstacles.add(BattleObstacle(type, ox, oy, radius))
                        }
                    }
                }
                3 -> {
                    // Forgotten Graveyard: Structured cemetery plots
                    val plots = listOf(
                        Pair(-1200f, -1200f),
                        Pair(0f, -1500f),
                        Pair(1200f, -1200f),
                        Pair(-1200f, 1200f),
                        Pair(0f, 1500f),
                        Pair(1200f, 1200f)
                    )
                    
                    for (plot in plots) {
                        val cx = plot.first
                        val cy = plot.second
                        
                        // Left perimeter wall segment
                        for (wy in -120..120 step 60) {
                            val ox = cx - 200f
                            val oy = cy + wy
                            if (sqrt((ox - playerX) * (ox - playerX) + (oy - playerY) * (oy - playerY)) > 150f) {
                                battleObstacles.add(BattleObstacle("wall", ox, oy, 25f))
                            }
                        }
                        // Right perimeter wall segment
                        for (wy in -120..120 step 60) {
                            val ox = cx + 200f
                            val oy = cy + wy
                            if (sqrt((ox - playerX) * (ox - playerX) + (oy - playerY) * (oy - playerY)) > 150f) {
                                battleObstacles.add(BattleObstacle("wall", ox, oy, 25f))
                            }
                        }
                        // Top perimeter wall segment (with gate gap)
                        for (wx in -180..180 step 60) {
                            if (kotlin.math.abs(wx) < 50) continue
                            val ox = cx + wx
                            val oy = cy - 150f
                            if (sqrt((ox - playerX) * (ox - playerX) + (oy - playerY) * (oy - playerY)) > 150f) {
                                battleObstacles.add(BattleObstacle("wall", ox, oy, 25f))
                            }
                        }
                        // Bottom perimeter wall segment (with gate gap)
                        for (wx in -180..180 step 60) {
                            if (kotlin.math.abs(wx) < 50) continue
                            val ox = cx + wx
                            val oy = cy + 150f
                            if (sqrt((ox - playerX) * (ox - playerX) + (oy - playerY) * (oy - playerY)) > 150f) {
                                battleObstacles.add(BattleObstacle("wall", ox, oy, 25f))
                            }
                        }
                        
                        // Inside cemetery plot: tombstones (rocks) and crumbled columns (pillars)
                        for (gx in listOf(-100f, 100f)) {
                            for (gy in listOf(-70f, 0f, 70f)) {
                                val ox = cx + gx + (Random.nextFloat() * 20f - 10f)
                                val oy = cy + gy + (Random.nextFloat() * 20f - 10f)
                                if (sqrt((ox - playerX) * (ox - playerX) + (oy - playerY) * (oy - playerY)) > 150f) {
                                    val type = if (Random.nextFloat() < 0.75f) "rocks" else "pillar"
                                    val radius = if (type == "rocks") 20f else 22f
                                    battleObstacles.add(BattleObstacle(type, ox, oy, radius))
                                }
                            }
                        }
                    }
                    
                    // Scatter withered dead trees outside cemetery plots
                    repeat(25) {
                        var ox: Float
                        var oy: Float
                        var dist: Float
                        var attempts = 0
                        do {
                            ox = (Random.nextFloat() * 4400f) - 2200f
                            oy = (Random.nextFloat() * 4400f) - 2200f
                            dist = sqrt((ox - playerX) * (ox - playerX) + (oy - playerY) * (oy - playerY))
                            attempts++
                        } while ((dist < 180f || isNearExistingObstacle(ox, oy, 150f)) && attempts < 100)
                        
                        if (attempts < 100) {
                            battleObstacles.add(BattleObstacle("tree", ox, oy, 24f))
                        }
                    }
                }
                else -> {
                    // Level 4: The Runic Nexus Arena
                    val cx = playerX
                    val cy = playerY
                    
                    // 1. Inner circle of 8 void nexus pillars at radius 380f
                    val numPillars = 8
                    for (i in 0 until numPillars) {
                        val angle = (i * 2 * Math.PI / numPillars).toFloat()
                        val ox = cx + cos(angle) * 380f
                        val oy = cy + sin(angle) * 380f
                        battleObstacles.add(BattleObstacle("pillar", ox, oy, 22f))
                    }
                    
                    // 2. Outer circle of 8 wall barriers at radius 650f
                    val numWalls = 8
                    for (i in 0 until numWalls) {
                        if (i % 2 == 1) continue // Gaps for exit pathways
                        val angle = (i * 2 * Math.PI / numWalls).toFloat()
                        val ox = cx + cos(angle) * 650f
                        val oy = cy + sin(angle) * 650f
                        battleObstacles.add(BattleObstacle("wall", ox, oy, 25f))
                    }
                    
                    // 3. Radiating spoke shield walls from 850f to 1500f (at diagonal angles)
                    val spokeAngles = listOf(Math.PI / 4, 3 * Math.PI / 4, 5 * Math.PI / 4, 7 * Math.PI / 4)
                    for (angle in spokeAngles) {
                        for (dist in listOf(850f, 1050f, 1250f, 1450f)) {
                            val ox = cx + cos(angle).toFloat() * dist
                            val oy = cy + sin(angle).toFloat() * dist
                            battleObstacles.add(BattleObstacle("wall", ox, oy, 25f))
                        }
                    }
                    
                    // 4. Scatter void crystals (rocks) and void monoliths (trees) in outer zones
                    repeat(20) {
                        var ox: Float
                        var oy: Float
                        var dist: Float
                        var attempts = 0
                        do {
                            val r = 800f + Random.nextFloat() * 1400f
                            val ang = Random.nextFloat() * 2f * Math.PI.toFloat()
                            ox = cx + cos(ang) * r
                            oy = cy + sin(ang) * r
                            dist = sqrt((ox - cx) * (ox - cx) + (oy - cy) * (oy - cy))
                            attempts++
                        } while ((dist < 180f || isNearExistingObstacle(ox, oy, 120f)) && attempts < 100)
                        
                        if (attempts < 100) {
                            val type = if (Random.nextBoolean()) "rocks" else "tree"
                            val radius = if (type == "rocks") 20f else 24f
                            battleObstacles.add(BattleObstacle(type, ox, oy, radius))
                        }
                    }
                }
            }
        }
    }

    // --- Initializing a Fresh Survival Campaign ---
    fun startNewGame() {
        stopGameLoop()
        clearActiveRunStateInDb()

        val pStore = saveState.value ?: SaveState()

        // Calculate Equipped Items HP sums
        var eqMaxHp = 0f
        val eqItems = listOf(
            pStore.equippedWeapon,
            pStore.equippedArmor,
            pStore.equippedHeadgear,
            pStore.equippedGauntlets,
            pStore.equippedBoots,
            pStore.equippedAccessory
        ).mapNotNull { id -> EquipmentCatalog.items.find { it.id == id } }

        eqItems.forEach { item ->
            eqMaxHp += item.bonusMaxHp
        }

        // Hero Scale Factors
        val blessingHpBonus = if (pStore.activeBlessingType == "health" && pStore.activeBlessingRunsLeft > 0) 0.25f else 0f
        val hpMult = 1f + pStore.statHP * 0.1f + blessingHpBonus
        playerMaxHp = (selectedHero.baseHp * hpMult) + eqMaxHp
        playerHp = playerMaxHp
        val wisdomMpBonus = pStore.statWisdom * 15f
        playerMaxMp = 50f + pStore.statMp * 15f + wisdomMpBonus
        playerMp = playerMaxMp
        playerLevel = 1
        playerXp = 0
        playerXpNeeded = 100
        playerCoinsCollected = 0
        scorekills = 0
        playerX = 0f
        playerY = 0f
        gameTimeTicks = 0L
        isPaused = false
        showLevelUpOverlay = false
        showUpgradePathOverlay = false
        dashCooldownTicks = 0L
        dashDurationTicks = 0L
        onnelHealCooldownTicks = 0L
        summonedFootmen.safeClear()
        
        isPlayerDowned = false
        playerReviveProgress = 0f

        // Reset Stage progress & Equipment temporary states
        runStageLevel = 1
        runStageTicks = 0L
        bossSpawnedForCurrentStage = false
        isShieldActive = false
        lastShieldBreakTick = 0L
        isReviveChargedUsedInRun = false
        hasReceivedAljayGiftForStage = 0
        currentRunMapTheme = selectedPortalTheme
        showPortals = false
        isNearBluePortal = false
        isNearRedPortal = false
        lastBossDeathX = 0f
        lastBossDeathY = 0f
        
        // Register Encyclopedia discoveries
        encounterHero(selectedHero)
        encounterCompanion(selectedCompanion)

        if (isCoopMode) {
            synchronized(coopPlayers) {
                coopPlayers.forEach { peer ->
                    peer.x = playerX + Random.nextInt(-60, 60)
                    peer.y = playerY + Random.nextInt(-60, 60)
                    peer.currentHp = peer.maxHp
                    peer.isDowned = false
                    peer.reviveProgress = 0f
                }
            }
        }

        // Resettables
        activeMonsters.safeClear()
        activeProjectiles.safeClear()
        groundSpellPools.safeClear()
        xpGems.safeClear()
        floatingTexts.safeClear()
        particles.safeClear()
        activeAbilitiesList.clear()
        passiveAbilitiesMap.clear()
        spawnBattleObstacles()

        // Give Hero Signature Weapon
        val basicWeapon = ActiveAbility(
            id = selectedHero.activeAbilityId,
            name = selectedHero.signatureWeaponName,
            description = selectedHero.signatureWeaponDesc,
            level = 1
        )
        activeAbilitiesList.add(basicWeapon)

        // Seed some breakable crates / chests procedurally nearby
        synchronized(xpGems) {
            for (i in 0..12) {
                val ang = Random.nextFloat() * 2f * Math.PI.toFloat()
                val dst = 150f + Random.nextFloat() * 500f
                xpGems.safeAdd(
                    XpGem(
                        id = nextId(),
                        x = cos(ang) * dst,
                        y = sin(ang) * dst,
                        xpValue = 5,
                        isGold = true
                    )
                )
            }
        }

        // Start Physics Engine Loop
        gameLoopJob = viewModelScope.launch(Dispatchers.Default) {
            while (true) {
                if (!isPaused) {
                    updatePhysicsAndTicks()
                }
                delay(16) // tick target target ~60 FPS
            }
        }
    }

    fun stopGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = null
    }

    fun triggerDash() {
        if (dashCooldownTicks <= 0 && !isPlayerDowned && !isPaused && screenState == ScreenState.ActiveGame) {
            dashDurationTicks = maxDashDurationTicks
            dashCooldownTicks = maxDashCooldownTicks
            playSynthSfx("player_dodge")
            repeat(12) {
                particles.safeAdd(
                    Particle(
                        x = playerX,
                        y = playerY,
                        vx = (if (isFacingLeft) 1f else -1f) * (Random.nextFloat() * 5f + 3f) + (Random.nextFloat() * 2f - 1f),
                        vy = Random.nextFloat() * 4f - 2f,
                        color = Color(0xFFE0F7FA),
                        size = 3f + Random.nextFloat() * 4f,
                        lifeSec = 0.25f + Random.nextFloat() * 0.1f
                    )
                )
            }
        }
    }

    private fun nextId() = entityIdCounter++

    // --- High-Frequency Physics Calculations & Operations ---
    private fun updatePhysicsAndTicks() {
        gameTimeTicks++
        tickTimerCycle += 0.016f

        if (dashCooldownTicks > 0) dashCooldownTicks--
        if (dashDurationTicks > 0) dashDurationTicks--
        if (onnelHealCooldownTicks > 0) onnelHealCooldownTicks--

        val pStore = saveState.value ?: SaveState()

        // Sum Equipment Stats
        var eqMight = 0f
        var eqArmor = 0f
        var eqSpeed = 0f
        var eqRegen = 0f
        var eqMagnet = 0f
        var eqGold = 0f
        var eqLifesteal = 0f
        var eqCooldown = 0f

        val eqItems = listOf(
            pStore.equippedWeapon,
            pStore.equippedArmor,
            pStore.equippedHeadgear,
            pStore.equippedGauntlets,
            pStore.equippedBoots,
            pStore.equippedAccessory
        ).mapNotNull { id -> EquipmentCatalog.items.find { it.id == id } }

        eqItems.forEach { item ->
            eqMight += item.bonusMight
            eqArmor += item.bonusArmor
            eqSpeed += item.bonusSpeed
            eqRegen += item.bonusRegen
            eqMagnet += item.bonusMagnet
            eqGold += item.bonusGold
            eqLifesteal += item.bonusLifesteal
            eqCooldown += item.bonusCooldown
        }

        // Retrieve stat multipliers from Roguelike shop & Town upgrades
        val strengthMultiplier = selectedHero.baseMight * (1f + pStore.statStrength * 0.1f + pStore.townStrengthObeliskLevel * 0.05f + eqMight)
        val livenessIntelligence = (1f + pStore.statIntelligence * 0.1f) * (1f + (passiveAbilitiesMap["might"] ?: 0) * 0.08f)
        val armorBonus = selectedHero.baseArmor + (pStore.townGuardTowerLevel * 1f) + eqArmor
        val agilityMovespeedBonus = pStore.statAgility * 0.02f
        val speedMult = selectedHero.baseSpeed * (1f + pStore.statMovespeed * 0.05f + agilityMovespeedBonus + eqSpeed)
        val magnetRange = 100f + (pStore.statDexterity * 20f) + (pStore.townAuraObeliskLevel * 15f) + (if (selectedCompanion == CompanionType.PIXIE) 50f else 0f) + eqMagnet
        val baseRegen = selectedHero.baseRegen + (pStore.statWisdom * 0.15f) + eqRegen
        val baseMpRegen = 2f + pStore.statWisdom * 0.5f // MP recovery per second

        // Passive In-Run upgrades modifier application
        val blessingMight = if (pStore.activeBlessingType == "might" && pStore.activeBlessingRunsLeft > 0) 0.15f else 0f
        val inRunMightMod = 1f + (passiveAbilitiesMap["might"] ?: 0) * 0.1f + blessingMight
        val inRunArmorMod = (passiveAbilitiesMap["armor"] ?: 0) * 1.5f
        val blessingSpeed = if (pStore.activeBlessingType == "speed" && pStore.activeBlessingRunsLeft > 0) 0.15f else 0f
        val inRunSpeedMod = 1f + (passiveAbilitiesMap["speed"] ?: 0) * 0.08f + blessingSpeed
        val inRunRegenMod = (passiveAbilitiesMap["regen"] ?: 0) * 0.5f
 
        // Apply equipment and Chrono Spire cooldown reductions to haste as well
        val blessingHaste = if (pStore.activeBlessingType == "haste" && pStore.activeBlessingRunsLeft > 0) 0.15f else 0f
        val rawHaste = (passiveAbilitiesMap["haste"]?.times(0.06f) ?: 0f) + (pStore.statAttackSpeed * 0.04f) + (pStore.statWisdom * 0.03f) + (pStore.townChronoSpireLevel * 0.02f) + eqCooldown + blessingHaste

        val companionMightBonus = if (selectedCompanion == CompanionType.PANDA) 0.15f else 0f
        val livenessMight = strengthMultiplier * (inRunMightMod + companionMightBonus)
        val companionArmorBonus = if (selectedCompanion == CompanionType.GOLEM) 3f else 0f
        val livenessArmor = armorBonus + inRunArmorMod + companionArmorBonus
        val livenessSpeed = speedMult * inRunSpeedMod
        val livenessRegen = baseRegen + inRunRegenMod
        
        // Dynamically update max HP and max MP based on equipped items in real-time
        var currentEqMaxHp = 0f
        eqItems.forEach { item ->
            currentEqMaxHp += item.bonusMaxHp
        }
        val currentBlessingHpBonus = if (pStore.activeBlessingType == "health" && pStore.activeBlessingRunsLeft > 0) 0.25f else 0f
        val currentHpMult = 1f + pStore.statHP * 0.1f + currentBlessingHpBonus
        val targetMaxHp = (selectedHero.baseHp * currentHpMult) + currentEqMaxHp
        if (playerMaxHp != targetMaxHp) {
            val ratio = if (playerMaxHp > 0f) playerHp / playerMaxHp else 1.0f
            playerMaxHp = targetMaxHp
            playerHp = (playerMaxHp * ratio).coerceIn(1f, playerMaxHp)
        }

        val targetMaxMp = 50f + pStore.statMp * 15f + (pStore.statWisdom * 15f)
        if (playerMaxMp != targetMaxMp) {
            val ratio = if (playerMaxMp > 0f) playerMp / playerMaxMp else 1.0f
            playerMaxMp = targetMaxMp
            playerMp = (playerMaxMp * ratio).coerceIn(0f, playerMaxMp)
        }

        val torment = pStore.portalTormentLevel
        val tormentDmgMult = when (torment) {
            1 -> 1.1f
            2 -> 1.2f
            3 -> 1.3f
            4 -> 1.45f
            5 -> 1.6f
            else -> 1.0f
        }
        val tormentSpeedMult = when (torment) {
            3 -> 1.1f
            4 -> 1.15f
            5 -> 1.2f
            else -> 1.0f
        }

        // Shield Refresh check
        val hasPeriodicShield = eqItems.any { it.specialEffectId == "periodic_shield" }
        if (hasPeriodicShield && !isShieldActive && gameTimeTicks - lastShieldBreakTick >= 1200L) {
            isShieldActive = true
            spawnFlashDamageFloatingText("ðŸ’Ž PROTECTIVE SHIELD LAYER ON!", playerX, playerY - 30f, Color(0xFF00E5FF))
        }

        // Stardust Trail particles
        val hasStardustTrail = eqItems.any { it.specialEffectId == "stardust_trail" }
        if (hasStardustTrail && isMoving && gameTimeTicks % 12 == 0L) {
            synchronized(particles) {
                particles.safeAdd(
                    Particle(
                        x = playerX + Random.nextFloat() * 20f - 10f,
                        y = playerY + 15f,
                        vx = Random.nextFloat() * 1f - 0.5f,
                        vy = Random.nextFloat() * -1f - 0.5f,
                        color = Color(0xFFE0F7FA),
                        size = Random.nextFloat() * 4f + 1.5f
                    )
                )
            }
        }

        // Flame Trail logic
        val flameTrailLvl = passiveAbilitiesMap["flame_trail"]
        if (flameTrailLvl != null && isMoving && gameTimeTicks % 12 == 0L) {
            val durationMs = 400L + flameTrailLvl * 120L
            synchronized(groundSpellPools) {
                groundSpellPools.safeAdd(
                    GroundSpellPool(
                        id = nextId(),
                        x = playerX,
                        y = playerY + 12f,
                        radius = 45f + flameTrailLvl * 5f,
                        damagePerTick = (4f + flameTrailLvl * 2f) * livenessMight,
                        lifeSpanMs = durationMs,
                        creationTime = System.currentTimeMillis(),
                        sourceId = "flame_trail",
                        color = Color(0xFFFF5722)
                    )
                )
            }
            synchronized(particles) {
                repeat(3) {
                    particles.safeAdd(
                        Particle(
                            x = playerX + Random.nextFloat() * 20f - 10f,
                            y = playerY + 12f,
                            vx = Random.nextFloat() * 1f - 0.5f,
                            vy = Random.nextFloat() * -1f - 0.5f,
                            color = Color(0xFFFF7043),
                            size = Random.nextFloat() * 3f + 2f
                        )
                    )
                }
            }
        }

        // --- Stage Level Logic ---
        if (!isPaused && !isPlayerDowned) {
            if (!bossSpawnedForCurrentStage) {
                runStageTicks++
                if (runStageTicks >= 2400L) { // 40 seconds survival to spawn boss
                    if (runStageLevel % 6 == 0) {
                        bossSpawnedForCurrentStage = true
                        spawnStageBossEncounter()
                    } else {
                        // Survive 40 seconds on non-boss stage to advance!
                        advanceToNextStageLevel()
                    }
                }
            } else {
                val hasCurrentBossAlive = synchronized(activeMonsters) {
                    activeMonsters.any { m -> isBossType(m.monsterType) }
                }
                if (!hasCurrentBossAlive && !showPortals) {
                    playerCoinsCollected += 150
                    
                    // Clear active battle fields
                    synchronized(activeMonsters) { activeMonsters.safeClear() }
                    synchronized(activeProjectiles) { activeProjectiles.safeClear() }
                    synchronized(groundSpellPools) { groundSpellPools.safeClear() }
                    synchronized(particles) { particles.safeClear() }
                    synchronized(xpGems) { xpGems.safeClear() }
                    
                    showPortals = true
                    isPaused = true // PAUSE GAMEPLAY ON BOSS DEFEAT!
                    
                    playSynthSfx("levelup") // announce portal emergence
                    
                    spawnFlashDamageFloatingText("✨ BOSS DEFEATED!", playerX, playerY - 45f, Color(0xFFFFD700))
                    saveActiveRunState()
                }
            }
        }

        // Periodic run auto-saving inside active session (~every 5 seconds)
        if (gameTimeTicks % 300 == 0L && !isPaused && !isPlayerDowned && runStageLevel > 0) {
            saveActiveRunState()
        }

        // Player Self recovery
        if (gameTimeTicks % 60 == 0L && !isPlayerDowned) {
            playerHp = minOf(playerHp + livenessRegen + (if (selectedCompanion == CompanionType.PIXIE) 1.25f else 0f), playerMaxHp)
            playerMp = minOf(playerMp + baseMpRegen, playerMaxMp)
        }

        // Onnel Auto-Healing Special Skill
        if (selectedHero == HeroType.ONNEL && !isPlayerDowned && onnelHealCooldownTicks <= 0L) {
            if (playerHp / playerMaxHp <= 0.25f) {
                val healAmt = playerMaxHp * 0.25f
                playerHp = minOf(playerHp + healAmt, playerMaxHp)
                onnelHealCooldownTicks = 3600L // 1 minute CD
                spawnFlashDamageFloatingText("ðŸ’š PALADIN HEAL: +${healAmt.toInt()}", playerX, playerY - 35f, Color.Green)
                synchronized(particles) {
                    repeat(15) {
                        particles.safeAdd(
                            Particle(
                                x = playerX + Random.nextInt(-20, 20),
                                y = playerY + Random.nextInt(-20, 20),
                                vx = Random.nextFloat() * 2f - 1f,
                                vy = Random.nextFloat() * -3f,
                                color = Color.Green,
                                size = 5f
                            )
                        )
                    }
                }
            }
        }

        // 1. Move Hero Player
        val dashSpeedMult = if (dashDurationTicks > 0L) 2.5f else 1.0f
        val actualSpeed = (if (isPlayerDowned) livenessSpeed * 0.15f else livenessSpeed) * dashSpeedMult
        var targetVx = moveJoystickX * actualSpeed
        var targetVy = moveJoystickY * actualSpeed
        if (dashDurationTicks > 0L && targetVx == 0f && targetVy == 0f) {
            val facingMult = if (isFacingLeft) -1f else 1f
            targetVx = facingMult * actualSpeed
        }
        isMoving = targetVx != 0f || targetVy != 0f
        if (targetVx != 0f) {
            isFacingLeft = targetVx < 0f
        }

        // Spawn dash visual trail
        if (dashDurationTicks > 0L && gameTimeTicks % 3 == 0L) {
            synchronized(particles) {
                particles.safeAdd(
                    Particle(
                        x = playerX,
                        y = playerY,
                        vx = 0f,
                        vy = 0f,
                        color = Color(0xFF00E5FF).copy(alpha = 0.5f),
                        size = 12f,
                        shrinkSpeed = 0.15f,
                        alpha = 0.6f,
                        lifeSec = 0.2f
                )
            )
            }
        }

        var nextX = playerX + targetVx
        var nextY = playerY + targetVy

        // Enforce boundary limits
        nextX = nextX.coerceIn(-2500f, 2500f)
        nextY = nextY.coerceIn(-2500f, 2500f)

        // Collide against battle map obstacles using our polygon system
        synchronized(battleObstacles) {
            battleObstacles.forEach { obs ->
                val polyKey = when (obs.type) {
                    "tree" -> "tree"
                    "rocks" -> "rocks"
                    "pillar" -> "pillar"
                    else -> "wall"
                }
                val vertices = com.example.ui.StructureCollisionData.polygons[polyKey]
                if (vertices != null) {
                    val scale = obs.radius + 12f
                    if (isPointInPolygonOptimized(nextX, nextY, vertices, obs.x, obs.y, scale)) {
                        val resolved = getClosestPointOnPolygonOptimized(nextX, nextY, vertices, obs.x, obs.y, scale)
                        nextX = resolved.x
                        nextY = resolved.y
                    }
                }
            }
        }
        playerX = nextX
        playerY = nextY

        // Companion tracks player (smooth float trail)
        // Companion is placed opposite of facing direction with hovering sway
        val followAngle = if (isFacingLeft) 0.3f else 3.4f
        val targetCompX = playerX + cos(followAngle) * 45f
        val targetCompY = playerY + sin(followAngle) * 45f + sin(tickTimerCycle * 5f) * 10f

        // Companion Auto Attacks & Buff Ticks
        if (gameTimeTicks % 120 == 0L) {
            when (selectedCompanion) {
                CompanionType.GRIMMY -> {
                    // Fire death scythe slash
                    findClosestEnemy()?.let { enemy ->
                        val ang = Math.atan2((enemy.y - playerY).toDouble(), (enemy.x - playerX).toDouble()).toFloat()
                        triggerScytheLaunch(ang, livenessMight)
                    }
                }
                CompanionType.FENIX -> {
                    // Launch dual ignition burning sparks
                    val boss = findClosestEnemy()
                    if (boss != null) {
                        launchFireballAt(boss.x, boss.y, livenessMight)
                    }
                }
                CompanionType.GOLEM -> {
                    // Stomp shockwave around player
                    triggerStompWall(livenessMight)
                }
                CompanionType.PIXIE -> {
                    // Periodic tiny green sparkles
                    synchronized(particles) {
                        repeat(3) {
                            particles.safeAdd(
                                Particle(
                                    x = playerX + Random.nextInt(-20, 20),
                                    y = playerY + Random.nextInt(-20, 20),
                                    vx = Random.nextFloat() * 2f - 1f,
                                    vy = Random.nextFloat() * -3f,
                                    color = Color(0xFF00FFB3),
                                    size = 4f
                                )
                            )
                        }
                    }
                }
                CompanionType.PANDA -> {
                    synchronized(particles) {
                        repeat(3) {
                            particles.safeAdd(
                                Particle(
                                    x = playerX + Random.nextInt(-20, 20),
                                    y = playerY + Random.nextInt(-20, 20),
                                    vx = Random.nextFloat() * 2f - 1f,
                                    vy = Random.nextFloat() * -2f,
                                    color = Color(0xFF81C784),
                                    size = 4f
                                )
                            )
                        }
                    }
                }
                CompanionType.DRAGONET -> {
                    findClosestEnemy()?.let { enemy ->
                        launchHomingFireballAt(enemy, livenessMight)
                    }
                }
                CompanionType.FROSTY -> {
                    triggerFreezingPulse()
                }
            }
        }

        // 2. Spawn Monsters (Wave difficulty increments as gameTimeTicks progress)
        val pMultiplier = if (isCoopMode) {
            synchronized(coopPlayers) {
                (1 + coopPlayers.size)
            }
        } else 1
        val baseSpawnRate = maxOf(40L - (gameTimeTicks / 1200L), 12L)
        val spawnRate = maxOf(baseSpawnRate / pMultiplier, 4L)
        val maxCap = if (isCoopMode) 140 else 75
        val curMonstersCount = synchronized(activeMonsters) { activeMonsters.size }
        if (gameTimeTicks % spawnRate == 0L && curMonstersCount < maxCap) {
            spawnMonsterWave()
        }

        // 3. Auto firing hero Active Weapons slots
        activeAbilitiesList.forEach { ability ->
            val isMpDepleted = playerMp <= 0f
            val cdPenalty = if (isMpDepleted) 1.5f else 1.0f
            val cdReductionMult = 1f - ability.cooldownReduction - rawHaste
            val baseCool = (getAbilityBaseCooldown(ability.id) * cdReductionMult * cdPenalty).toLong().coerceAtLeast(10L)
            if (gameTimeTicks % baseCool == 0L) {
                val elem = getAbilityElement(ability.id)
                val isPhysicalOrWindOrLightningOrEarth = elem == DamageElement.PHYSICAL || elem == DamageElement.WIND || elem == DamageElement.LIGHTNING || elem == DamageElement.EARTH
                val abilityMight = if (isPhysicalOrWindOrLightningOrEarth) livenessMight else livenessIntelligence
                fireActiveAbility(ability, abilityMight)
            }
        }

        // --- Dual Melee Attack Passive (Azrin Warrior Special) ---
        if (selectedHero == HeroType.AZRIN) {
            val closestMeleeMonster = synchronized(activeMonsters) {
                activeMonsters.find { m ->
                    val dx = m.x - playerX
                    val dy = m.y - playerY
                    val distSq = dx * dx + dy * dy
                    distSq < 55f * 55f
                }
            }
            if (closestMeleeMonster != null && gameTimeTicks % 35 == 0L) {
                // Look up equipped weapon's element
                val pStore = saveState.value ?: SaveState()
                val eqWeapon = EquipmentCatalog.items.find { it.id == pStore.equippedWeapon }
                val damageElement = eqWeapon?.element ?: DamageElement.PHYSICAL
                
                val elementMult = DamageSystem.getMultiplier(damageElement, closestMeleeMonster.monsterType.armorType)
                val baseDamage = (15f + (activeAbilitiesList.find { it.id == "arrow_storm" }?.level?.times(5.5f) ?: 0f)) * livenessMight * 2.5f
                val meleeDamage = baseDamage * elementMult
                closestMeleeMonster.currentHp -= meleeDamage
                
                val emoji = when (damageElement) {
                    DamageElement.PHYSICAL -> ""
                    DamageElement.FIRE -> "ðŸ”¥ "
                    DamageElement.ICE -> "â„ï¸ "
                    DamageElement.LIGHTNING -> "âš¡ "
                    DamageElement.WATER -> "ðŸ’§ "
                    DamageElement.WIND -> "ðŸŒªï¸ "
                    DamageElement.EARTH -> "â›°ï¸ "
                    DamageElement.LIGHT -> "âœ¨ "
                    DamageElement.DARK -> "ðŸ”® "
                    DamageElement.POISON -> "ðŸ§ª "
                }
                val dmgColor = Color(damageElement.colorHex)
                
                spawnFlashDamageFloatingText("ðŸ—¡ï¸ DUAL SLASH! $emoji${meleeDamage.toInt()}", closestMeleeMonster.x, closestMeleeMonster.y - 12f, dmgColor)
                
                // Spawn emerald blade slash particles around the player
                synchronized(particles) {
                    repeat(8) { i ->
                        val angle = (i * Math.PI / 4).toFloat()
                        particles.safeAdd(
                            Particle(
                                x = playerX + cos(angle) * 30f,
                                y = playerY + sin(angle) * 30f,
                                vx = cos(angle) * 3f,
                                vy = sin(angle) * 3f,
                                color = Color(0xFFAEEA00),
                                size = 4f
                            )
                        )
                    }
                }
            }
        }

        // 4. Update Projectiles
        synchronized(activeProjectiles) {
            val projIter = activeProjectiles.iterator()
            while (projIter.hasNext()) {
                val proj = projIter.next()
                if (proj.isHoming) {
                    val target = synchronized(activeMonsters) {
                        activeMonsters.minByOrNull { m ->
                            val dx = m.x - proj.x
                            val dy = m.y - proj.y
                            dx * dx + dy * dy
                        }
                    }
                    if (target != null) {
                        val tdx = target.x - proj.x
                        val tdy = target.y - proj.y
                        val tdistSq = tdx * tdx + tdy * tdy
                        if (tdistSq > 0.01f) {
                            val tdist = sqrt(tdistSq)
                            val speed = sqrt(proj.vx * proj.vx + proj.vy * proj.vy).coerceAtLeast(5f)
                            val targetVx = (tdx / tdist) * speed
                            val targetVy = (tdy / tdist) * speed
                            proj.vx = proj.vx * 0.88f + targetVx * 0.12f
                            proj.vy = proj.vy * 0.88f + targetVy * 0.12f
                        }
                    }
                }
                proj.x += proj.vx
                proj.y += proj.vy
                proj.ageSec += 0.016f

                var remove = proj.ageSec >= proj.lifeSpanSec

                // Check collision with monsters (optimized square distance)
                val colMonsters = synchronized(activeMonsters) {
                    activeMonsters.filter { m ->
                        val dx = m.x - proj.x
                        val dy = m.y - proj.y
                        val distSq = dx * dx + dy * dy
                        val sumR = proj.radius + m.monsterType.size
                        distSq < sumR * sumR
                    }
                }

                for (m in colMonsters) {
                    if (!proj.didHitIds.contains(m.id)) {
                        val elementMult = DamageSystem.getMultiplier(proj.damageElement, m.monsterType.armorType)
                        val finalProjDmg = proj.damage * elementMult
                        m.currentHp -= finalProjDmg
                        
                        val emoji = when (proj.damageElement) {
                            DamageElement.PHYSICAL -> ""
                            DamageElement.FIRE -> "ðŸ”¥ "
                            DamageElement.ICE -> "â„ï¸ "
                            DamageElement.LIGHTNING -> "âš¡ "
                            DamageElement.WATER -> "ðŸ’§ "
                            DamageElement.WIND -> "ðŸŒªï¸ "
                            DamageElement.EARTH -> "â›°ï¸ "
                            DamageElement.LIGHT -> "âœ¨ "
                            DamageElement.DARK -> "ðŸ”® "
                            DamageElement.POISON -> "ðŸ§ª "
                        }
                        val dmgColor = Color(proj.damageElement.colorHex)
                        spawnFlashDamageFloatingText("$emoji${finalProjDmg.toInt()}", m.x, m.y - 10f, dmgColor)

                        // Spawn impact sparks
                        val impactColor = when (proj.sourceAbilityId) {
                            "arrow_storm" -> Color(0xFFAEEA00) // Emerald/Nature green
                            "flame_ring" -> Color(0xFFFF4081) // Hot Pink/Fire
                            "holy_cross" -> Color(0xFFFFD700) // Golden/Holy
                            "sun_ray" -> Color(0xFFFFEB3B) // Yellow/Sun
                            "meteor_strike" -> Color(0xFFFF3D00) // Deep red/lava
                            else -> Color.White
                        }
                        synchronized(particles) {
                            repeat(5) {
                                particles.safeAdd(
                                    Particle(
                                        x = m.x,
                                        y = m.y,
                                        vx = Random.nextFloat() * 4f - 2f,
                                        vy = Random.nextFloat() * 4f - 2f,
                                        color = impactColor,
                                        size = 2f + Random.nextFloat() * 3f,
                                        lifeSec = 0.25f + Random.nextFloat() * 0.15f
                                    )
                                )
                            }
                        }

                        // Play element-specific impact sound with 60ms throttle
                        val sfxName = when (proj.sourceAbilityId) {
                            "arrow_storm" -> "hit_arrow"
                            "flame_ring" -> "hit_fire"
                            "holy_cross" -> "hit_holy"
                            "sun_ray" -> "hit_zap"
                            "meteor_strike" -> "meteor"
                            else -> "hit_default"
                        }
                        playSynthSfxThrottled(sfxName)

                        // Knockback enemy if active
                        val kb = proj.knockback + (passiveAbilitiesMap["overforce"]?.times(4f) ?: 0f)
                        if (kb > 0f) {
                            val dx = m.x - playerX
                            val dy = m.y - playerY
                            val sumSq = dx * dx + dy * dy
                            if (sumSq > 0.01f) {
                                val sum = sqrt(sumSq)
                                m.x += (dx / sum) * kb
                                m.y += (dy / sum) * kb
                            }
                        }

                        // Vampiric Siphon check
                        if (proj.vampiricHealChance > 0f || (passiveAbilitiesMap["siphon"]?.times(0.04f) ?: 0f) > 0f) {
                            val chance = proj.vampiricHealChance + (passiveAbilitiesMap["siphon"]?.times(0.04f) ?: 0f)
                            if (Random.nextFloat() < chance) {
                                playerHp = minOf(playerHp + 2f, playerMaxHp)
                                spawnFlashDamageFloatingText("+2hp", playerX, playerY - 15f, Color.Green)
                            }
                        }

                        // Ignite passive
                        if (passiveAbilitiesMap["ignite"] != null) {
                            m.tintColor = Color(0xFFFF5722)
                            m.currentHp -= (passiveAbilitiesMap["ignite"] ?: 0) * 1.5f
                        }

                        // Add hit
                        proj.didHitIds = proj.didHitIds + m.id
                        if (!proj.penetrates) {
                            remove = true
                        }
                    }
                }

                if (remove) {
                    when (proj.sourceAbilityId) {
                        "meteor_strike" -> {
                            val radiusSplash = proj.radius * 2.5f
                            synchronized(activeMonsters) {
                                activeMonsters.forEach { m ->
                                    val dx = m.x - proj.x
                                    val dy = m.y - proj.y
                                    if (dx * dx + dy * dy < radiusSplash * radiusSplash) {
                                        val multiplier = DamageSystem.getMultiplier(proj.damageElement, m.monsterType.armorType)
                                        val dmg = proj.damage * 0.9f * multiplier
                                        m.currentHp -= dmg
                                        spawnFlashDamageFloatingText("ðŸ”¥ ${dmg.toInt()}", m.x, m.y - 12f, Color(0xFFFF5722))
                                    }
                                }
                            }
                            // Create fire crater pool
                            synchronized(groundSpellPools) {
                                groundSpellPools.safeAdd(
                                    GroundSpellPool(
                                        id = nextId(),
                                        x = proj.x,
                                        y = proj.y,
                                        radius = radiusSplash,
                                        damagePerTick = proj.damage * 0.25f,
                                        lifeSpanMs = 800L,
                                        creationTime = System.currentTimeMillis(),
                                        sourceId = "meteor_blast_pool",
                                        color = Color(0xFFFF3D00)
                                    )
                                )
                            }
                            // Massive radial explosion ring + smoke (35 particles)
                            val count = 35
                            synchronized(particles) {
                                for (i in 0 until count) {
                                    val angle = (i * 2 * Math.PI / count).toFloat()
                                    val speed = 1.5f + Random.nextFloat() * 6f
                                    val color = when(Random.nextInt(4)) {
                                        0 -> Color.White
                                        1 -> Color(0xFFFFEB3B)
                                        2 -> Color(0xFFFF9800)
                                        else -> Color(0xFFFF3D00)
                                    }
                                    particles.safeAdd(
                                        Particle(
                                            x = proj.x,
                                            y = proj.y,
                                            vx = cos(angle) * speed,
                                            vy = sin(angle) * speed,
                                            color = color,
                                            size = 6f + Random.nextFloat() * 6f,
                                            lifeSec = 0.6f + Random.nextFloat() * 0.4f
                                        )
                                    )
                                }
                                repeat(10) {
                                    // Dark gray smoke drifting
                                    particles.safeAdd(
                                        Particle(
                                            x = proj.x + Random.nextFloat() * 20f - 10f,
                                            y = proj.y + Random.nextFloat() * 20f - 10f,
                                            vx = Random.nextFloat() * 1.5f - 0.75f,
                                            vy = -Random.nextFloat() * 1.5f,
                                            color = Color(0xFF4E342E),
                                            size = 6f,
                                            lifeSec = 0.6f
                                        )
                                    )
                                }
                            }
                        }
                        "ice_boom" -> {
                            val radiusSplash = proj.radius * 2.2f
                            val slowDurationTicks = 120L // 2 seconds slow
                            synchronized(activeMonsters) {
                                activeMonsters.forEach { m ->
                                    val dx = m.x - proj.x
                                    val dy = m.y - proj.y
                                    if (dx * dx + dy * dy < radiusSplash * radiusSplash) {
                                        val multiplier = DamageSystem.getMultiplier(proj.damageElement, m.monsterType.armorType)
                                        val dmg = proj.damage * multiplier
                                        m.currentHp -= dmg
                                        m.statusCooldown = gameTimeTicks + slowDurationTicks
                                        spawnFlashDamageFloatingText("â„ï¸ ${dmg.toInt()}", m.x, m.y - 12f, Color(0xFF80DEEA))
                                    }
                                }
                            }
                            // Spawn blue shards particles
                            synchronized(particles) {
                                repeat(15) {
                                    val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
                                    val speed = 1f + Random.nextFloat() * 3f
                                    particles.safeAdd(
                                        Particle(
                                            x = proj.x,
                                            y = proj.y,
                                            vx = cos(angle) * speed,
                                            vy = sin(angle) * speed,
                                            color = Color(0xFF80DEEA),
                                            size = 3f + Random.nextFloat() * 2f,
                                            lifeSec = 0.4f + Random.nextFloat() * 0.2f
                                        )
                                    )
                                }
                            }
                        }
                        "flame_ring" -> {
                            // Expanding circular fire explosion ring
                            val count = 12
                            synchronized(particles) {
                                for (i in 0 until count) {
                                    val angle = (i * 2 * Math.PI / count).toFloat()
                                    val speed = 3.0f + Random.nextFloat() * 1.5f
                                    particles.safeAdd(
                                        Particle(
                                            x = proj.x,
                                            y = proj.y,
                                            vx = cos(angle) * speed,
                                            vy = sin(angle) * speed,
                                            color = if (Random.nextBoolean()) Color(0xFFFF4081) else Color(0xFFFF5722),
                                            size = 3.5f + Random.nextFloat() * 2f,
                                            lifeSec = 0.35f + Random.nextFloat() * 0.15f
                                        )
                                    )
                                }
                            }
                        }
                        "arrow_storm" -> {
                            // Directional splinter spray in flight direction
                            val angleRad = kotlin.math.atan2(proj.vy, proj.vx)
                            synchronized(particles) {
                                repeat(8) {
                                    val sprayAngle = angleRad + (Random.nextFloat() * 0.6f - 0.3f)
                                    val speed = 4f + Random.nextFloat() * 3f
                                    particles.safeAdd(
                                        Particle(
                                            x = proj.x,
                                            y = proj.y,
                                            vx = cos(sprayAngle) * speed,
                                            vy = sin(sprayAngle) * speed,
                                            color = Color(0xFFAEEA00),
                                            size = 2.5f + Random.nextFloat() * 1.5f,
                                            lifeSec = 0.25f + Random.nextFloat() * 0.1f
                                        )
                                    )
                                }
                            }
                        }
                        "holy_cross" -> {
                            // Holy cardinal/ordinal star-burst crosses
                            val count = 8
                            synchronized(particles) {
                                for (i in 0 until count) {
                                    val angle = (i * Math.PI / 4).toFloat()
                                    val speed = 2.5f + Random.nextFloat() * 1f
                                    particles.safeAdd(
                                        Particle(
                                            x = proj.x,
                                            y = proj.y,
                                            vx = cos(angle) * speed,
                                            vy = sin(angle) * speed,
                                            color = Color(0xFFFFD700),
                                            size = 3f + Random.nextFloat() * 1f,
                                            lifeSec = 0.3f + Random.nextFloat() * 0.15f
                                        )
                                    )
                                }
                            }
                        }
                        "sun_ray" -> {
                            // High vertical solar sparks flares
                            synchronized(particles) {
                                repeat(12) {
                                    particles.safeAdd(
                                        Particle(
                                            x = proj.x + Random.nextFloat() * 16f - 8f,
                                            y = proj.y + Random.nextFloat() * 24f - 12f,
                                            vx = Random.nextFloat() * 1f - 0.5f,
                                            vy = -Random.nextFloat() * 4f - 1f, // shooting upwards
                                            color = Color(0xFFFFEB3B),
                                            size = 4f,
                                            lifeSec = 0.4f
                                        )
                                    )
                                }
                            }
                        }
                        "golem_slam" -> {
                            // Earth debris particles flying around
                            synchronized(particles) {
                                repeat(10) {
                                    particles.safeAdd(
                                        Particle(
                                            x = proj.x,
                                            y = proj.y,
                                            vx = Random.nextFloat() * 5f - 2.5f,
                                            vy = Random.nextFloat() * 3f - 4f,
                                            color = Color(0xFF8D6E63),
                                            size = 3.5f + Random.nextFloat() * 2.5f,
                                            lifeSec = 0.35f + Random.nextFloat() * 0.15f
                                        )
                                    )
                                }
                            }
                        }
                        "grimmy_scythe" -> {
                            // Dark purple slash clouds
                            synchronized(particles) {
                                repeat(8) {
                                    particles.safeAdd(
                                        Particle(
                                            x = proj.x,
                                            y = proj.y,
                                            vx = Random.nextFloat() * 3f - 1.5f,
                                            vy = Random.nextFloat() * 3f - 1.5f,
                                            color = Color(0xFF6A1B9A),
                                            size = 4f,
                                            lifeSec = 0.3f
                                        )
                                    )
                                }
                            }
                        }
                        else -> {
                            // Default shatter ring particles
                            synchronized(particles) {
                                repeat(6) {
                                    particles.safeAdd(
                                        Particle(
                                            x = proj.x,
                                            y = proj.y,
                                            vx = Random.nextFloat() * 4f - 2f,
                                            vy = Random.nextFloat() * 4f - 2f,
                                            color = Color(0x90AEEA00),
                                            size = 3.5f,
                                            lifeSec = 0.3f
                                        )
                                    )
                                }
                            }
                        }
                    }
                    projIter.remove()
                }
            }
        }

        // 5. Update ground pools (Damage over time pools)
        synchronized(groundSpellPools) {
            val poolsIter = groundSpellPools.iterator()
            while (poolsIter.hasNext()) {
                val pool = poolsIter.next()
                val age = System.currentTimeMillis() - pool.creationTime
                if (age >= pool.lifeSpanMs) {
                    poolsIter.remove()
                    continue
                }

                // Deal ticks
                val now = System.currentTimeMillis()
                if (now - pool.lastTickTime >= pool.tickIntervalMs) {
                    pool.lastTickTime = now
                    synchronized(activeMonsters) {
                        activeMonsters.forEach { m ->
                            val dx = m.x - pool.x
                            val dy = m.y - pool.y
                            val distSq = dx * dx + dy * dy
                            if (distSq < pool.radius * pool.radius) {
                                val multiplier = DamageSystem.getMultiplier(pool.damageElement, m.monsterType.armorType)
                                val finalDmg = pool.damagePerTick * multiplier
                                m.currentHp -= finalDmg
                                
                                val emoji = when (pool.damageElement) {
                                    DamageElement.PHYSICAL -> ""
                                    DamageElement.FIRE -> "ðŸ”¥ "
                                    DamageElement.ICE -> "â„ï¸ "
                                    DamageElement.LIGHTNING -> "âš¡ "
                                    DamageElement.WATER -> "ðŸ’§ "
                                    DamageElement.WIND -> "ðŸŒªï¸ "
                                    DamageElement.EARTH -> "â›°ï¸ "
                                    DamageElement.LIGHT -> "âœ¨ "
                                    DamageElement.DARK -> "ðŸ”® "
                                    DamageElement.POISON -> "ðŸ§ª "
                                }
                                spawnFlashDamageFloatingText("$emoji${finalDmg.toInt()}", m.x, m.y - 8f, pool.color)
                            }
                        }
                    }
                }
            }
        }

        // 6. Update Monsters Physics
        synchronized(activeMonsters) {
            val monsterIter = activeMonsters.iterator()
            while (monsterIter.hasNext()) {
                val m = monsterIter.next()

                if (m.currentHp <= 0f) {
                    // Drop Experience gems or gold coins
                    val isCoin = Random.nextFloat() < 0.22f // 22% coin chance
                    synchronized(xpGems) {
                        xpGems.safeAdd(
                            XpGem(
                                id = nextId(),
                                x = m.x,
                                y = m.y,
                                xpValue = m.monsterType.xpReward,
                                isGold = isCoin
                            )
                        )
                    }

                    // Particles & Kills accounting
                    scorekills++
                    synchronized(particles) {
                        repeat(8) {
                            particles.safeAdd(
                                Particle(
                                    x = m.x,
                                    y = m.y,
                                    vx = Random.nextFloat() * 6f - 3f,
                                    vy = Random.nextFloat() * 6f - 3f,
                                    color = m.monsterType.color,
                                    size = 5f
                                )
                            )
                        }
                    }

                    // Elite boss victory no longer teleports back to Town immediately.
                    // Instead, portals Blue and Red will spawn.
                    if (isBossType(m.monsterType)) {
                        lastBossDeathX = m.x
                        lastBossDeathY = m.y
                    }

                    monsterIter.remove()
                    continue
                }

                var closestPeer: CoopPlayer? = null

                if (m.statusCooldown > gameTimeTicks) {
                    var pullX = 0f
                    var pullY = 0f
                    synchronized(groundSpellPools) {
                        groundSpellPools.forEach { pool ->
                            if (pool.sourceId == "void_rift") {
                                val pdx = pool.x - m.x
                                val pdy = pool.y - m.y
                                val pdistSq = pdx * pdx + pdy * pdy
                                val poolRadSq = pool.radius * pool.radius
                                if (pdistSq < poolRadSq) {
                                    val pdist = sqrt(pdistSq)
                                    val strength = 1.6f * (1f - pdist / pool.radius)
                                    if (pdist > 2f) {
                                        pullX += (pdx / pdist) * strength
                                        pullY += (pdy / pdist) * strength
                                    }
                                }
                            }
                        }
                    }
                    m.x += pullX
                    m.y += pullY
                    if (gameTimeTicks % 30 == 0L) {
                        synchronized(particles) {
                            particles.safeAdd(Particle(m.x, m.y, 0f, -0.6f, Color(0xFFE0F7FA), 3f))
                        }
                    }
                    
                    // Keep evaluating overlay touches but skip normal tracking
                    val dx = playerX - m.x
                    val dy = playerY - m.y
                    val distSq = dx * dx + dy * dy
                    var closestDistanceSq = distSq
                    if (isCoopMode) {
                        synchronized(coopPlayers) {
                            coopPlayers.forEach { peer ->
                                if (!peer.isDowned) {
                                    val pdx = peer.x - m.x
                                    val pdy = peer.y - m.y
                                    val pdistSq = pdx * pdx + pdy * pdy
                                    if (pdistSq < closestDistanceSq) {
                                        closestDistanceSq = pdistSq
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Move towards nearest target (either player or live teammate peer)
                    val dx = playerX - m.x
                    val dy = playerY - m.y
                    val distSq = dx * dx + dy * dy

                    var targetX = playerX
                    var targetY = playerY
                    var targetIsPlayer = true
                    var closestDistanceSq = distSq
                    closestPeer = null

                    if (isCoopMode) {
                        synchronized(coopPlayers) {
                            coopPlayers.forEach { peer ->
                                if (!peer.isDowned) {
                                    val pdx = peer.x - m.x
                                    val pdy = peer.y - m.y
                                    val pdistSq = pdx * pdx + pdy * pdy
                                    if (pdistSq < closestDistanceSq) {
                                        closestDistanceSq = pdistSq
                                        targetX = peer.x
                                        targetY = peer.y
                                        targetIsPlayer = false
                                        closestPeer = peer
                                    }
                                }
                            }
                        }
                    }

                    var pullX = 0f
                    var pullY = 0f
                    synchronized(groundSpellPools) {
                        groundSpellPools.forEach { pool ->
                            if (pool.sourceId == "void_rift") {
                                val pdx = pool.x - m.x
                                val pdy = pool.y - m.y
                                val pdistSq = pdx * pdx + pdy * pdy
                                val poolRadSq = pool.radius * pool.radius
                                if (pdistSq < poolRadSq) {
                                    val pdist = sqrt(pdistSq)
                                    val strength = 1.6f * (1f - pdist / pool.radius)
                                    if (pdist > 2f) {
                                        pullX += (pdx / pdist) * strength
                                        pullY += (pdy / pdist) * strength
                                    }
                                }
                            }
                        }
                    }

                    var speedMultiplier = 1.0f
                    var customBehaviorHandled = false

                    when (m.monsterType) {
                        MonsterType.GRAND_SKELETON -> {
                            val cycleTick = gameTimeTicks % 240
                            if (cycleTick in 0..30) {
                                speedMultiplier = 3.0f
                                if (gameTimeTicks % 5 == 0L) {
                                    synchronized(particles) {
                                        particles.safeAdd(
                                            Particle(
                                                x = m.x,
                                                y = m.y,
                                                vx = 0f,
                                                vy = 0f,
                                                color = Color(0xFFE040FB).copy(alpha = 0.5f),
                                                size = 14f,
                                                lifeSec = 0.3f
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        MonsterType.ANCIENT_BEETLE -> {
                            val cycleTick = gameTimeTicks % 300
                            if (cycleTick in 0..40) {
                                customBehaviorHandled = true
                                if (cycleTick == 0L) {
                                    m.lastShotTime = targetX.toLong()
                                    m.animFrame = targetY.toInt()
                                }
                                val savedTargetX = m.lastShotTime.toFloat()
                                val savedTargetY = m.animFrame.toFloat()
                                val sdx = savedTargetX - m.x
                                val sdy = savedTargetY - m.y
                                val sdistSq = sdx * sdx + sdy * sdy
                                if (sdistSq > 2f * 2f) {
                                    val sdist = sqrt(sdistSq)
                                    m.x += (sdx / sdist) * 5f
                                    m.y += (sdy / sdist) * 5f
                                }
                                m.tintColor = Color(0xFFC2185B)
                                if (cycleTick == 40L) {
                                    synchronized(groundSpellPools) {
                                        groundSpellPools.safeAdd(
                                            GroundSpellPool(
                                                id = nextId(),
                                                x = m.x,
                                                y = m.y,
                                                radius = 120f,
                                                damagePerTick = 15f,
                                                lifeSpanMs = 2000L,
                                                creationTime = System.currentTimeMillis(),
                                                sourceId = "golem_slam",
                                                color = Color(0xFFFF5722)
                                            )
                                        )
                                    }
                                    playSynthSfx("meteor")
                                }
                            } else {
                                m.tintColor = m.monsterType.color
                            }
                        }
                        MonsterType.COMMANDO_WOLF -> {
                            val cycleTick = gameTimeTicks % 180
                            if (cycleTick == 0L) {
                                customBehaviorHandled = true
                                val teleAngle = Random.nextFloat() * 2f * Math.PI.toFloat()
                                m.x = targetX + cos(teleAngle) * 70f
                                m.y = targetY + sin(teleAngle) * 70f
                                synchronized(particles) {
                                    repeat(10) {
                                        particles.safeAdd(
                                            Particle(
                                                x = m.x,
                                                y = m.y,
                                                vx = Random.nextFloat() * 2f - 1f,
                                                vy = Random.nextFloat() * 2f - 1f,
                                                color = Color.DarkGray,
                                                size = 6f
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        MonsterType.DEATH_KNIGHT -> {
                            val cycleTick = gameTimeTicks % 120
                            if (cycleTick == 0L) {
                                val angles = listOf(0f, 90f, 180f, 270f)
                                angles.forEach { angleDeg ->
                                    val ang = Math.toRadians(angleDeg.toDouble()).toFloat()
                                    synchronized(activeProjectiles) {
                                        activeProjectiles.safeAdd(
                                            ActiveProjectile(
                                                id = nextId(),
                                                originX = m.x,
                                                originY = m.y,
                                                x = m.x,
                                                y = m.y,
                                                vx = cos(ang) * 4.5f,
                                                vy = sin(ang) * 4.5f,
                                                lifeSpanSec = 3.0f,
                                                damage = 12f,
                                                radius = 12f,
                                                penetrates = true,
                                                isHoming = false,
                                                sourceAbilityId = "grimmy_scythe",
                                                vampiricHealChance = 0f,
                                                knockback = 0f,
                                                graphicType = 1,
                                                damageElement = DamageElement.DARK
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        MonsterType.VILE_SAGE -> {
                            val cycleTick = gameTimeTicks % 240
                            if (cycleTick == 0L) {
                                customBehaviorHandled = true
                                val teleAngle = Random.nextFloat() * 2f * Math.PI.toFloat()
                                m.x = targetX + cos(teleAngle) * 160f
                                m.y = targetY + sin(teleAngle) * 160f
                                for (i in 0 until 6) {
                                    val ang = (i * 2 * Math.PI / 6).toFloat()
                                    synchronized(activeProjectiles) {
                                        activeProjectiles.safeAdd(
                                            ActiveProjectile(
                                                id = nextId(),
                                                originX = m.x,
                                                originY = m.y,
                                                x = m.x,
                                                y = m.y,
                                                vx = cos(ang) * 5f,
                                                vy = sin(ang) * 5f,
                                                lifeSpanSec = 2.5f,
                                                damage = 15f,
                                                radius = 15f,
                                                penetrates = false,
                                                isHoming = false,
                                                sourceAbilityId = "flame_ring",
                                                vampiricHealChance = 0f,
                                                knockback = 0f,
                                                graphicType = 1,
                                                damageElement = DamageElement.FIRE
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        else -> {}
                    }

                    val closestDistance = sqrt(closestDistanceSq)
                    if (closestDistance > 0.1f) {
                        m.x += ((targetX - m.x) / closestDistance) * (m.monsterType.baseSpeed * tormentSpeedMult * speedMultiplier) + pullX
                        m.y += ((targetY - m.y) / closestDistance) * (m.monsterType.baseSpeed * tormentSpeedMult * speedMultiplier) + pullY
                    } else {
                        m.x += pullX
                        m.y += pullY
                    }
                }

                // Deal damage to target on overlap contacts
                val dx = playerX - m.x
                val dy = playerY - m.y
                val distSq = dx * dx + dy * dy
                var closestDistanceSq = distSq
                var targetIsPlayer = true
                if (isCoopMode) {
                    synchronized(coopPlayers) {
                        coopPlayers.forEach { peer ->
                            if (!peer.isDowned) {
                                val pdx = peer.x - m.x
                                val pdy = peer.y - m.y
                                val pdistSq = pdx * pdx + pdy * pdy
                                if (pdistSq < closestDistanceSq) {
                                    closestDistanceSq = pdistSq
                                    targetIsPlayer = false
                                }
                            }
                        }
                    }
                }

                val sizeLimit = m.monsterType.size + 14f
                if (closestDistanceSq < sizeLimit * sizeLimit) {
                    if (gameTimeTicks % 25 == 0L) {
                        if (targetIsPlayer) {
                            if (!isPlayerDowned) {
                                if (dashDurationTicks > 0L) {
                                    continue
                                }
                                if (isShieldActive) {
                                    isShieldActive = false
                                    lastShieldBreakTick = gameTimeTicks
                                    spawnFlashDamageFloatingText("🔰 SHIELD BLOCK!", playerX, playerY - 30f, Color(0xFF00E5FF))
                                } else {
                                    val evasionChance = (pStore.statLuck * 0.04f + pStore.statAgility * 0.01f).coerceIn(0f, 0.25f)
                                    if (Random.nextFloat() < evasionChance) {
                                        spawnFlashDamageFloatingText("💨 EVADED!", playerX, playerY - 25f, Color(0xFF00FFCC))
                                        playSynthSfx("player_dodge")
                                    } else {
                                        val baseDmg = m.monsterType.damage * tormentDmgMult
                                        val actualDmg = maxOf(baseDmg - livenessArmor, 1f)
                                        playerHp -= actualDmg
                                        playSynthSfx("player_hit")
                                        spawnFlashDamageFloatingText("-" + actualDmg.toInt().toString(), playerX + Random.nextInt(-10, 10), playerY - 14f, Color.Red)
                                        
                                        val iceArmorLvl = passiveAbilitiesMap["ice_armor"]
                                        if (iceArmorLvl != null) {
                                            val slowTicks = 12L + iceArmorLvl * 10L
                                            m.statusCooldown = gameTimeTicks + slowTicks
                                            spawnFlashDamageFloatingText("â„ï¸ ICE ARMOR SLOW!", m.x, m.y - 12f, Color(0xFF00E5FF))
                                        }
                                        
                                        synchronized(particles) {
                                            repeat(3) {
                                                particles.safeAdd(
                                                    Particle(
                                                        x = playerX,
                                                        y = playerY,
                                                        vx = Random.nextFloat() * 4f - 2f,
                                                        vy = Random.nextFloat() * 2f - 4f,
                                                        color = Color.Red,
                                                        size = 3f
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    if (playerHp <= 0f) {
                                        val hasRevivalCharge = eqItems.any { it.specialEffectId == "revival_charge" }
                                        if (hasRevivalCharge && !isReviveChargedUsedInRun) {
                                            isReviveChargedUsedInRun = true
                                            playerHp = playerMaxHp * 0.5f
                                            spawnFlashDamageFloatingText("â¤ï¸ UNDYING REVIVAL!", playerX, playerY - 40f, Color.Green)
                                            synchronized(particles) {
                                                repeat(25) {
                                                    particles.safeAdd(
                                                        Particle(
                                                            x = playerX,
                                                            y = playerY,
                                                            vx = Random.nextFloat() * 10f - 5f,
                                                            vy = Random.nextFloat() * 10f - 5f,
                                                            color = Color(0xFFFFD700),
                                                            size = 6f
                                                        )
                                                    )
                                                }
                                            }
                                            // Blast close monsters
                                            synchronized(activeMonsters) {
                                                activeMonsters.forEach { monst ->
                                                    val dxM = monst.x - playerX
                                                    val dyM = monst.y - playerY
                                                    if (dxM * dxM + dyM * dyM < 220f * 220f) {
                                                        monst.currentHp = 0f
                                                    }
                                                }
                                            }
                                        } else if (isCoopMode) {
                                            isPlayerDowned = true
                                            playerHp = 0f
                                            playerReviveProgress = 0f
                                            spawnFlashDamageFloatingText("ðŸ”¥ DOWNED!", playerX, playerY - 30f, Color.Red)
                                            broadcastQuickChat("Help! I am downed!")
                                            coopChatLogs.add("âš ï¸ [System]: You have been downed! Co-op allies are rushing to revive you!")
                                        } else {
                                            triggerGameOver()
                                        }
                                    }
                                }
                            }
                        } else {
                            closestPeer?.let { peer ->
                                if (!peer.isDowned) {
                                    val actualDmg = maxOf(m.monsterType.damage - 2.5f, 1f)
                                    peer.currentHp -= actualDmg
                                    spawnFlashDamageFloatingText("-" + actualDmg.toInt().toString(), peer.x, peer.y - 14f, Color(0xFFE57373))
                                    if (peer.currentHp <= 0f) {
                                        peer.isDowned = true
                                        peer.currentHp = 0f
                                        peer.reviveProgress = 0f
                                        peer.chatBubbleText = "Help! I am downed!"
                                        peer.chatBubbleAge = 150
                                        coopChatLogs.add("âš ï¸ [System]: ${peer.name} has been downed! Stand close to revive them!")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- Dual Co-op Teammates Physics & Actions ---
        if (isCoopMode) {
            synchronized(coopPlayers) {
                coopPlayers.forEach { peer ->
                    if (peer.isDowned) {
                        val pdx = playerX - peer.x
                        val pdy = playerY - peer.y
                        val pdistSq = pdx * pdx + pdy * pdy
                        if (pdistSq < 50f * 50f && !isPlayerDowned) {
                            peer.reviveProgress += 0.008f
                            if (peer.reviveProgress >= 1f) {
                                peer.isDowned = false
                                peer.currentHp = peer.maxHp * 0.4f
                                peer.reviveProgress = 0f
                                peer.chatBubbleText = "Thanks for the save!"
                                peer.chatBubbleAge = 120
                                spawnFlashDamageFloatingText("âœ¨ REVIVED ALLY!", peer.x, peer.y - 25f, Color.Green)
                                coopChatLogs.add("âœ¨ [System]: You successfully revived ${peer.name}!")
                            }
                        } else {
                            peer.reviveProgress = maxOf(0f, peer.reviveProgress - 0.002f)
                        }
                    } else {
                        // Update normal peer AI
                        val targetEnemy = synchronized(activeMonsters) {
                            activeMonsters.minByOrNull { m ->
                                val dx = m.x - peer.x
                                val dy = m.y - peer.y
                                dx * dx + dy * dy
                            }
                        }
                        val followDistSq = 280f * 280f
                        val pdx = playerX - peer.x
                        val pdy = playerY - peer.y
                        val pdistSq = pdx * pdx + pdy * pdy

                        if (targetEnemy != null) {
                            val edx = targetEnemy.x - peer.x
                            val edy = targetEnemy.y - peer.y
                            val edistSq = edx * edx + edy * edy
                            
                            if (pdistSq > followDistSq) {
                                val pdist = sqrt(pdistSq)
                                peer.isMoving = true
                                peer.isFacingLeft = pdx < 0
                                peer.x += (pdx / pdist) * peer.heroType.baseSpeed * 0.75f
                                peer.y += (pdy / pdist) * peer.heroType.baseSpeed * 0.75f
                            } else if (edistSq > 35f * 35f) {
                                val edist = sqrt(edistSq)
                                peer.isMoving = true
                                peer.isFacingLeft = edx < 0
                                peer.x += (edx / edist) * peer.heroType.baseSpeed * 0.85f
                                peer.y += (edy / edist) * peer.heroType.baseSpeed * 0.85f
                            } else {
                                peer.isMoving = false
                            }
                        } else {
                            if (pdistSq > 60f * 60f) {
                                val pdist = sqrt(pdistSq)
                                peer.isMoving = true
                                peer.isFacingLeft = pdx < 0
                                peer.x += (pdx / pdist) * peer.heroType.baseSpeed * 0.75f
                                peer.y += (pdy / pdist) * peer.heroType.baseSpeed * 0.75f
                            } else {
                                peer.isMoving = false
                            }
                        }

                        if (peer.isMoving) {
                            peer.walkAnimFactor += 0.15f
                        }

                        // Fire attack
                        val pCool = getAbilityBaseCooldown(peer.heroType.activeAbilityId)
                        if (gameTimeTicks - peer.lastAttackTime >= pCool * 1.25f) {
                            peer.lastAttackTime = gameTimeTicks
                            firePeerActiveAbility(peer, livenessMight)
                        }

                        // Speak bubbles randomly
                        if (Random.nextFloat() < 0.0015f) {
                            peer.chatBubbleText = listOf("Clear the wave!", "Covering your flank!", "Keep moving!", "Boss marker spotted!").random()
                            peer.chatBubbleAge = 120
                        }
                    }

                    if (peer.chatBubbleAge > 0) {
                        peer.chatBubbleAge--
                    }
                }
            }

            // Teammates rush to revive downed player
            if (isPlayerDowned) {
                val reviver = synchronized(coopPlayers) {
                    coopPlayers.filter { !it.isDowned }.minByOrNull { peer ->
                        val dx = peer.x - playerX
                        val dy = peer.y - playerY
                        dx * dx + dy * dy
                    }
                }
                if (reviver != null) {
                    val pdx = playerX - reviver.x
                    val pdy = playerY - reviver.y
                    val pdistSq = pdx * pdx + pdy * pdy
                    if (pdistSq > 15f * 15f) {
                        val pdist = sqrt(pdistSq)
                        reviver.isMoving = true
                        reviver.isFacingLeft = pdx < 0
                        reviver.x += (pdx / pdist) * reviver.heroType.baseSpeed * 1.15f
                        reviver.y += (pdy / pdist) * reviver.heroType.baseSpeed * 1.15f
                    } else {
                        reviver.isMoving = false
                        playerReviveProgress += 0.008f
                        reviver.chatBubbleText = "Reviving you! Clear them!"
                        reviver.chatBubbleAge = 60
                        if (playerReviveProgress >= 1f) {
                            isPlayerDowned = false
                            playerHp = playerMaxHp * 0.35f
                            playerReviveProgress = 0f
                            spawnFlashDamageFloatingText("âœ¨ REVIVED!", playerX, playerY - 30f, Color.Green)
                            coopChatLogs.add("âœ¨ [System]: ${reviver.name} successfully revived you!")
                        }
                    }
                } else {
                    val allDowned = synchronized(coopPlayers) { coopPlayers.all { it.isDowned } }
                    if (allDowned) {
                        triggerGameOver()
                    }
                }
            }
        }

        // 7. Magnet pulls XP gems and gold
        synchronized(xpGems) {
            val gemsIter = xpGems.iterator()
            while (gemsIter.hasNext()) {
                val gem = gemsIter.next()
                val dx = playerX - gem.x
                val dy = playerY - gem.y
                val distSq = dx * dx + dy * dy

                if (distSq < magnetRange * magnetRange) {
                    gem.headingTowardsPlayer = true
                }

                if (gem.headingTowardsPlayer) {
                    if (distSq > 5f * 5f) {
                        val dist = sqrt(distSq)
                        gem.x += (dx / dist) * 12f
                        gem.y += (dy / dist) * 12f
                    } else {
                        // Consume gem
                        if (gem.isGold) {
                            val baseReward = (gem.xpValue / 3) + 1
                            val greedMod = 1f + (passiveAbilitiesMap["greed"]?.times(0.20f) ?: 0f)
                            val gained = (baseReward * greedMod).toInt()
                            playerCoinsCollected += gained
                            spawnFlashDamageFloatingText("+$gained", gem.x, gem.y, Color(0xFFFFD700))
                        } else if (gem.isPotion) {
                            playerHp = minOf(playerHp + 25f, playerMaxHp)
                            spawnFlashDamageFloatingText("ðŸ’š HP +25", gem.x, gem.y, Color.Green)
                        } else {
                            // Gather standard Experience
                            val growthMod = 1f + (passiveAbilitiesMap["growth"]?.times(0.15f) ?: 0f)
                            val gained = (gem.xpValue * growthMod).toInt()
                            addPlayerExperience(gained)
                        }
                        gemsIter.remove()
                    }
                }
            }
        }

        // 8. Update transient items (floating texts, bubbles, and particles)
        synchronized(floatingTexts) {
            val textIter = floatingTexts.iterator()
            while (textIter.hasNext()) {
                val ft = textIter.next()
                ft.y -= 1f
                ft.ageFactor += 0.04f
                if (ft.ageFactor >= 1.0f) {
                    textIter.remove()
                }
            }
        }

        synchronized(particles) {
            val partIter = particles.iterator()
            while (partIter.hasNext()) {
                val p = partIter.next()
                p.x += p.vx
                p.y += p.vy
                p.y += 0.08f // slide down gravity
                p.ageSec += 0.016f
                p.alpha = maxOf(1.0f - p.ageSec / p.lifeSec, 0f)
                if (p.ageSec >= p.lifeSec) {
                    partIter.remove()
                }
            }
        }

        // Mini boss warning
        if (gameTimeTicks == 1800L) { // 30 sec mark
            spawnBossWarning()
        }

        // Update summoned footmen physics
        synchronized(summonedFootmen) {
            val footmenIter = summonedFootmen.iterator()
            while (footmenIter.hasNext()) {
                val f = footmenIter.next()
                if (f.currentHp <= 0f) {
                    footmenIter.remove()
                    continue
                }

                // Find closest enemy
                val target = synchronized(activeMonsters) {
                    activeMonsters.minByOrNull { m ->
                        val dx = m.x - f.x
                        val dy = m.y - f.y
                        dx * dx + dy * dy
                    }
                }

                if (target != null) {
                    val dx = target.x - f.x
                    val dy = target.y - f.y
                    val distSq = dx * dx + dy * dy
                    if (distSq > 30f * 30f) {
                        // Move towards enemy
                        val dist = sqrt(distSq)
                        val speed = 2.5f
                        f.x += (dx / dist) * speed
                        f.y += (dy / dist) * speed
                        f.isFacingLeft = dx < 0f
                    } else {
                        // Attack!
                        val now = System.currentTimeMillis()
                        if (now - f.lastAttackTime >= 1000L) { // attack every 1 second
                            f.lastAttackTime = now
                            val dmg = 15f * livenessMight
                            target.currentHp -= dmg
                            spawnFlashDamageFloatingText("âš”ï¸ ${dmg.toInt()}", target.x, target.y - 10f, Color.White)
                            
                            // footman takes some damage from collision
                            f.currentHp -= 10f
                        }
                    }
                } else {
                    // Return to player
                    val dx = playerX - f.x
                    val dy = playerY - f.y
                    val distSq = dx * dx + dy * dy
                    if (distSq > 60f * 60f) {
                        val dist = sqrt(distSq)
                        val speed = 3.0f
                        f.x += (dx / dist) * speed
                        f.y += (dy / dist) * speed
                        f.isFacingLeft = dx < 0f
                    }
                }
            }
        }
    }

    private fun addPlayerExperience(amt: Int) {
        playerXp += amt
        if (playerXp >= playerXpNeeded) {
            playerXp -= playerXpNeeded
            playerLevel++
            playSynthSfx("levelup")
            playerXpNeeded = (playerXpNeeded * 1.35f).toInt()
            
            // Trigger glorious Level-Up choice
            triggerLevelUp()
        }
    }

    // Creates level options (at least 30 passives + weapon modules available)
    private fun triggerLevelUp() {
        isPaused = true
        showLevelUpOverlay = true

        // Generate 4 unique random level-up selections from the huge passive pool
        val pool = PassiveAbilityCatalog.passives.shuffled()
        levelUpChoices.clear()
        levelUpChoices.addAll(pool.take(4))
    }

    // Handles user choice from level up screen overlay
    fun selectLevelUpPassiveOption(option: PassiveAbility) {
        // Upgrade run modifiers Map
        val currentLevel = passiveAbilitiesMap[option.id] ?: 0
        passiveAbilitiesMap[option.id] = minOf(currentLevel + 1, option.maxLevel)
        encounterAbility(option.id)

        val isWeaponSkill = listOf(
            "arrow_storm", "flame_ring", "holy_cross", "sun_ray", 
            "void_rift", "frost_nova", "meteor_strike", "electric_shock", "toxic_cloud",
            "fire_nova", "ice_boom", "frost_touch", "raikiri", "thunder_roar", "monsoon_flux"
        ).contains(option.id)

        if (isWeaponSkill && activeAbilitiesList.none { it.id == option.id }) {
            activeAbilitiesList.add(
                ActiveAbility(
                    id = option.id,
                    name = option.name,
                    description = option.description,
                    level = 1
                )
            )
        }

        // Show upgrade branch split for corresponding active weapon skills!
        val matchingActive = activeAbilitiesList.find { it.id == option.id }
        if (matchingActive != null) {
            // Yes, this chosen talent affects an active weapon we currently possess!
            // Open epic 3-Branch path upgrade choice menu overlay!
            pendingUpgradeAbilityId = option.id
            generateThreeUpgradePaths(option.id)
            showLevelUpOverlay = false
            showUpgradePathOverlay = true
        } else {
            // Just a passive, resume physics instantly
            showLevelUpOverlay = false
            isPaused = false
        }
    }

    // Generate 3 Upgrade Paths like Damage, Area, Cooldown, projectile count, Vampiric, Knockback, etc.
    private fun generateThreeUpgradePaths(abilityId: String) {
        upgradePathChoices.clear()
        
        // Randomly select 3 paths to offer to the player
        val allPaths = listOf(
            UpgradeOption("Might Path", "Harness raw energy. Base ability damage is amplified.", "Damage +35%", UpgradePathType.DAMAGE, Color(0xFFC62828)),
            UpgradeOption("Scope Path", "Grow size of projectiles to clear larger columns.", "Area +30%", UpgradePathType.AREA, Color(0xFF2E7D32)),
            UpgradeOption("Agility Path", "Reduces trigger reloads. Attack much faster.", "Cooldown -20%", UpgradePathType.COOLDOWN, Color(0xFF0288D1)),
            UpgradeOption("Echo Path", "Projectiles pierce an additional monster.", "Projectile Pierce +1", UpgradePathType.PROJECTILES, Color(0xFFFFB300)),
            UpgradeOption("Siphon Path", "Restores HP on target impact.", "Vampiric +8% Chance", UpgradePathType.VAMPIRIC, Color(0xFF8E24AA)),
            UpgradeOption("Force Path", "Slams targets away with strong physical power.", "Knockback +40", UpgradePathType.KNOCKBACK, Color(0xFFE64A19))
        ).shuffled()

        upgradePathChoices.addAll(allPaths.take(3))
    }

    // Activates selected branched weapon upgrade path state modification
    fun selectBranchUpgradePath(option: UpgradeOption) {
        val abilityId = pendingUpgradeAbilityId ?: return
        val currentIdx = activeAbilitiesList.indexOfFirst { it.id == abilityId }
        if (currentIdx != -1) {
            val abi = activeAbilitiesList[currentIdx]
            val updated = when (option.pathType) {
                UpgradePathType.DAMAGE -> abi.copy(bonusDamage = abi.bonusDamage + 15f, level = abi.level + 1)
                UpgradePathType.AREA -> abi.copy(bonusArea = abi.bonusArea + 0.25f, level = abi.level + 1)
                UpgradePathType.COOLDOWN -> abi.copy(cooldownReduction = abi.cooldownReduction + 0.15f, level = abi.level + 1)
                UpgradePathType.PROJECTILES -> abi.copy(extraTargets = abi.extraTargets + 1, level = abi.level + 1)
                UpgradePathType.VAMPIRIC -> abi.copy(vampiricChance = abi.vampiricChance + 0.08f, level = abi.level + 1)
                UpgradePathType.KNOCKBACK -> abi.copy(knockbackPower = abi.knockbackPower + 35f, level = abi.level + 1)
            }
            activeAbilitiesList[currentIdx] = updated
            spawnFlashDamageFloatingText("Upgraded Path!", playerX, playerY - 30f, Color(0xFFFFD700))
        }

        // Resume Active Game Engine
        pendingUpgradeAbilityId = null
        showUpgradePathOverlay = false
        isPaused = false
    }

    // --- Core Active Ability Fire Mechanics ---
    private fun fireActiveAbility(ability: ActiveAbility, might: Float) {
        val radius = 12f * ability.bonusArea
        val finalDamage = (15f + ability.bonusDamage) * might

        // Play element-specific cast sound effect
        when (ability.id) {
            "arrow_storm" -> playSynthSfx("arrow")
            "flame_ring" -> playSynthSfx("fire")
            "holy_cross" -> playSynthSfx("holy")
            "sun_ray" -> playSynthSfx("zap")
            "void_rift" -> playSynthSfx("zap")
            "frost_nova" -> playSynthSfx("holy")
            "meteor_strike" -> playSynthSfx("fire")
            "electric_shock" -> playSynthSfx("zap")
            "fire_nova" -> playSynthSfx("fire")
            "ice_boom" -> playSynthSfx("holy")
            "frost_touch" -> playSynthSfx("holy")
            "raikiri" -> playSynthSfx("zap")
            "thunder_roar" -> playSynthSfx("zap")
            "monsoon_flux" -> playSynthSfx("arrow")
        }

        when (ability.id) {
            "arrow_storm" -> {
                // Azrin: forward directional high speed cone daggers/arrows
                val baseAngle = if (isFacingLeft) Math.PI.toFloat() else 0f
                val count = 2 + ability.extraTargets
                for (i in 0 until count) {
                    val angleOffset = (i - (count - 1) / 2f) * 0.15f
                    val ang = baseAngle + angleOffset
                    val vx = cos(ang) * 9.5f
                    val vy = sin(ang) * 9.5f
                    activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = nextId(),
                            originX = playerX,
                            originY = playerY,
                            x = playerX,
                            y = playerY,
                            vx = vx,
                            vy = vy,
                            lifeSpanSec = 1.5f,
                            damage = finalDamage,
                            radius = radius,
                            penetrates = true,
                            sourceAbilityId = ability.id,
                            vampiricHealChance = ability.vampiricChance,
                            knockback = ability.knockbackPower,
                            graphicType = 0 // arrow index
                        )
                    )
                }
            }

            "flame_ring" -> {
                // Azrael: spinning orbits that stay around the player and spiral outwards
                val count = 3 + ability.extraTargets
                for (i in 0 until count) {
                    val angle = (i * 2 * Math.PI / count).toFloat()
                    val vx = cos(angle) * 3f
                    val vy = sin(angle) * 3f
                    activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = nextId(),
                            originX = playerX,
                            originY = playerY,
                            x = playerX + cos(angle) * 40f,
                            y = playerY + sin(angle) * 40f,
                            vx = vx,
                            vy = vy,
                            lifeSpanSec = 2.2f,
                            damage = finalDamage,
                            radius = radius * 1.4f,
                            penetrates = true,
                            sourceAbilityId = ability.id,
                            vampiricHealChance = ability.vampiricChance,
                            knockback = ability.knockbackPower + 10f,
                            graphicType = 1 // orb index
                        )
                    )
                }
            }

            "holy_cross" -> {
                // Ezekiel: Boomerangs that sweep outwards then fly back
                val count = 1 + ability.extraTargets
                for (i in 0 until count) {
                    val angleOffset = i * (Math.PI / 4).toFloat()
                    val vx = cos(angleOffset) * 6f
                    val vy = sin(angleOffset) * 6f
                    activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = nextId(),
                            originX = playerX,
                            originY = playerY,
                            x = playerX,
                            y = playerY,
                            vx = vx,
                            vy = vy,
                            lifeSpanSec = 1.0f, // shorter out-span
                            damage = finalDamage * 1.25f,
                            radius = radius * 1.5f,
                            penetrates = true,
                            sourceAbilityId = ability.id,
                            vampiricHealChance = ability.vampiricChance,
                            knockback = ability.knockbackPower + 25f,
                            graphicType = 2 // cross index
                        )
                    )
                    // boomerangs logic is simplified by having standard lifetimes but pierces everything
                }
            }

            "sun_ray" -> {
                // Raphael: sun lightning bolts hitting random enemies
                val count = 2 + ability.extraTargets
                val nearbyEnemies = synchronized(activeMonsters) { activeMonsters.shuffled().take(count) }
                nearbyEnemies.forEach { enemy ->
                    activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = nextId(),
                            originX = enemy.x,
                            originY = enemy.y - 120f,
                            x = enemy.x,
                            y = enemy.y - 120f,
                            vx = 0f,
                            vy = 10f, // fast downwards descent
                            lifeSpanSec = 0.5f,
                            damage = finalDamage,
                            radius = radius * 1.8f,
                            penetrates = false,
                            sourceAbilityId = ability.id,
                            vampiricHealChance = ability.vampiricChance,
                            knockback = ability.knockbackPower,
                            graphicType = 3 // beam index
                        )
                    )
                }
            }

            "void_rift" -> {
                val targetEnemy = synchronized(activeMonsters) { activeMonsters.shuffled().firstOrNull() }
                val targetX = targetEnemy?.x ?: (playerX + Random.nextFloat() * 120f - 60f)
                val targetY = targetEnemy?.y ?: (playerY + Random.nextFloat() * 120f - 60f)
                val poolRadius = 80f * ability.bonusArea
                synchronized(groundSpellPools) {
                    groundSpellPools.safeAdd(
                        GroundSpellPool(
                            id = nextId(),
                            x = targetX,
                            y = targetY,
                            radius = poolRadius,
                            damagePerTick = finalDamage * 0.45f,
                            lifeSpanMs = 4000L,
                            creationTime = System.currentTimeMillis(),
                            sourceId = "void_rift",
                            color = Color(0xFF7E57C2)
                        )
                    )
                }
                repeat(12) { i ->
                    val angle = (i * Math.PI / 6).toFloat()
                    particles.safeAdd(
                        Particle(
                            x = targetX + cos(angle) * poolRadius,
                            y = targetY + sin(angle) * poolRadius,
                            vx = -cos(angle) * 1.5f,
                            vy = -sin(angle) * 1.5f,
                            color = Color(0xFF9575CD),
                            size = 4f
                        )
                    )
                }
            }

            "frost_nova" -> {
                val freezeRadius = 140f * ability.bonusArea
                val freezeDurationTicks = 180L
                repeat(16) { i ->
                    val angle = (i * Math.PI / 8).toFloat()
                    particles.safeAdd(
                        Particle(
                            x = playerX,
                            y = playerY,
                            vx = cos(angle) * 6f,
                            vy = sin(angle) * 6f,
                            color = Color(0xFF80DEEA),
                            size = 5f
                        )
                    )
                }
                synchronized(activeMonsters) {
                    activeMonsters.forEach { m ->
                        val dx = m.x - playerX
                        val dy = m.y - playerY
                        val distSq = dx * dx + dy * dy
                        if (distSq < freezeRadius * freezeRadius) {
                            val multiplier = DamageSystem.getMultiplier(DamageElement.ICE, m.monsterType.armorType)
                            val dmg = finalDamage * 0.85f * multiplier
                            m.currentHp -= dmg
                            m.statusCooldown = gameTimeTicks + freezeDurationTicks
                            spawnFlashDamageFloatingText("❄️ ${dmg.toInt()}", m.x, m.y - 12f, Color(DamageElement.ICE.colorHex))
                        }
                    }
                }
            }

            "meteor_strike" -> {
                val strikeTargets = synchronized(activeMonsters) { activeMonsters.shuffled().take(2 + ability.extraTargets) }
                if (strikeTargets.isNotEmpty()) {
                    strikeTargets.forEach { enemy ->
                        activeProjectiles.safeAdd(
                            ActiveProjectile(
                                id = nextId(),
                                originX = enemy.x,
                                originY = enemy.y - 320f,
                                x = enemy.x,
                                y = enemy.y - 320f,
                                vx = 0f,
                                vy = 12f,
                                lifeSpanSec = 1.0f,
                                damage = finalDamage * 2.2f,
                                radius = radius * 2.2f,
                                penetrates = false,
                                sourceAbilityId = "meteor_strike",
                                vampiricHealChance = ability.vampiricChance,
                                knockback = ability.knockbackPower + 10f,
                                graphicType = 4
                            )
                        )
                        repeat(5) {
                            particles.safeAdd(
                                Particle(
                                    x = enemy.x + Random.nextFloat() * 40f - 20f,
                                    y = enemy.y + Random.nextFloat() * 10f - 5f,
                                    vx = 0f,
                                    vy = -0.5f,
                                    color = Color.Red,
                                    size = 2.5f
                                )
                            )
                        }
                    }
                }
            }

            "electric_shock" -> {
                val count = 3 + ability.extraTargets
                var lastTargetX = playerX
                var lastTargetY = playerY
                val hitTargets = mutableSetOf<Long>()
                for (jump in 0 until count) {
                    val nextEnemy = synchronized(activeMonsters) {
                        activeMonsters.filter { m -> !hitTargets.contains(m.id) }.minByOrNull { m ->
                            val dx = m.x - lastTargetX
                            val dy = m.y - lastTargetY
                            dx * dx + dy * dy
                        }
                    }
                    if (nextEnemy != null) {
                        hitTargets.add(nextEnemy.id)
                        val multiplier = DamageSystem.getMultiplier(DamageElement.LIGHTNING, nextEnemy.monsterType.armorType)
                        val jumpDmg = finalDamage * (1f - jump * 0.15f) * multiplier
                        nextEnemy.currentHp -= jumpDmg
                        nextEnemy.statusCooldown = gameTimeTicks + 40
                        spawnFlashDamageFloatingText("⚡ ${jumpDmg.toInt()}", nextEnemy.x, nextEnemy.y - 12f, Color(DamageElement.LIGHTNING.colorHex))
                        val steps = 8
                        for (i in 0..steps) {
                            val ratio = i / steps.toFloat()
                            val px = lastTargetX + (nextEnemy.x - lastTargetX) * ratio + Random.nextInt(-4, 4)
                            val py = lastTargetY + (nextEnemy.y - lastTargetY) * ratio + Random.nextInt(-4, 4)
                            particles.safeAdd(
                                Particle(
                                    x = px,
                                    y = py,
                                    vx = Random.nextFloat() * 1.5f - 0.75f,
                                    vy = Random.nextFloat() * 1.5f - 0.75f,
                                    color = Color(0xE0F7FA),
                                    size = 3f
                                )
                            )
                        }
                        lastTargetX = nextEnemy.x
                        lastTargetY = nextEnemy.y
                    } else {
                        break
                    }
                }
            }

            "toxic_cloud" -> {
                val count = 1 + ability.extraTargets / 2
                synchronized(groundSpellPools) {
                    synchronized(particles) {
                        for (i in 0 until count) {
                            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
                            val dist = Random.nextFloat() * 90f + 30f
                            val tx = playerX + cos(angle) * dist
                            val ty = playerY + sin(angle) * dist
                            val pSize = 70f * ability.bonusArea
                            groundSpellPools.safeAdd(
                                GroundSpellPool(
                                    id = nextId(),
                                    x = tx,
                                    y = ty,
                                    radius = pSize,
                                    damagePerTick = finalDamage * 0.35f,
                                    lifeSpanMs = 5000L,
                                    creationTime = System.currentTimeMillis(),
                                    sourceId = "toxic_cloud",
                                    color = Color(0xFF4CAF50)
                                )
                            )
                            repeat(8) {
                                particles.safeAdd(
                                    Particle(
                                        x = tx + Random.nextFloat() * pSize * 0.8f - pSize * 0.4f,
                                        y = ty + Random.nextFloat() * pSize * 0.8f - pSize * 0.4f,
                                        vx = 0f,
                                        vy = -Random.nextFloat() * 1.5f,
                                        color = Color(0xFF81C784),
                                        size = 3f
                                    )
                                )
                            }
                        }
                    }
                }
            }

            "fire_nova" -> {
                val count = 10 + ability.extraTargets
                for (i in 0 until count) {
                    val angle = (i * 2 * Math.PI / count).toFloat()
                    val vx = cos(angle) * 5.5f
                    val vy = sin(angle) * 5.5f
                    activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = nextId(),
                            originX = playerX,
                            originY = playerY,
                            x = playerX,
                            y = playerY,
                            vx = vx,
                            vy = vy,
                            lifeSpanSec = 1.8f,
                            damage = finalDamage,
                            radius = radius * 1.2f,
                            penetrates = true,
                            sourceAbilityId = "fire_nova",
                            vampiricHealChance = ability.vampiricChance,
                            knockback = ability.knockbackPower + 10f,
                            graphicType = 1
                        )
                    )
                }
            }

            "ice_boom" -> {
                val target = findClosestEnemy()
                val angle = if (target != null) {
                    kotlin.math.atan2(target.y - playerY, target.x - playerX)
                } else {
                    if (isFacingLeft) Math.PI.toFloat() else 0f
                }
                val vx = cos(angle) * 7f
                val vy = sin(angle) * 7f
                activeProjectiles.safeAdd(
                    ActiveProjectile(
                        id = nextId(),
                        originX = playerX,
                        originY = playerY,
                        x = playerX,
                        y = playerY,
                        vx = vx,
                        vy = vy,
                        lifeSpanSec = 1.5f,
                        damage = finalDamage * 0.8f,
                        radius = radius * 1.1f,
                        penetrates = false,
                        sourceAbilityId = "ice_boom",
                        vampiricHealChance = ability.vampiricChance,
                        knockback = ability.knockbackPower,
                        graphicType = 1
                    )
                )
            }

            "frost_touch" -> {
                val targetCount = minOf(1 + ability.level - 1 + ability.extraTargets, 5)
                val targets = synchronized(activeMonsters) { activeMonsters.shuffled().take(targetCount) }
                targets.forEach { enemy ->
                    val multiplier = DamageSystem.getMultiplier(DamageElement.ICE, enemy.monsterType.armorType)
                    val dmg = finalDamage * 0.5f * multiplier
                    enemy.currentHp -= dmg
                    enemy.statusCooldown = gameTimeTicks + 180L
                    spawnFlashDamageFloatingText("❄️ ${dmg.toInt()}", enemy.x, enemy.y - 12f, Color(DamageElement.ICE.colorHex))
                    repeat(8) {
                        particles.safeAdd(
                            Particle(
                                x = enemy.x + Random.nextFloat() * 20f - 10f,
                                y = enemy.y + Random.nextFloat() * 20f - 10f,
                                vx = Random.nextFloat() * 1f - 0.5f,
                                vy = -Random.nextFloat() * 2f,
                                color = Color(0xFFE0F7FA),
                                size = 4f + Random.nextFloat() * 3f,
                                lifeSec = 0.5f
                            )
                        )
                    }
                }
            }

            "raikiri" -> {
                val target = findClosestEnemy()
                val angle = if (target != null) {
                    kotlin.math.atan2(target.y - playerY, target.x - playerX)
                } else {
                    if (isFacingLeft) Math.PI.toFloat() else 0f
                }
                val vx = cos(angle) * 15f
                val vy = sin(angle) * 15f
                activeProjectiles.safeAdd(
                    ActiveProjectile(
                        id = nextId(),
                        originX = playerX,
                        originY = playerY,
                        x = playerX,
                        y = playerY,
                        vx = vx,
                        vy = vy,
                        lifeSpanSec = 0.8f,
                        damage = finalDamage * 1.5f,
                        radius = radius * 2.0f,
                        penetrates = true,
                        sourceAbilityId = "raikiri",
                        vampiricHealChance = ability.vampiricChance,
                        knockback = ability.knockbackPower + 5f,
                        graphicType = 5
                    )
                )
                repeat(15) {
                    val rDist = Random.nextFloat() * 200f
                    val px = playerX + cos(angle) * rDist
                    val py = playerY + sin(angle) * rDist
                    particles.safeAdd(
                        Particle(
                            x = px,
                            y = py,
                            vx = Random.nextFloat() * 2f - 1f,
                            vy = Random.nextFloat() * 2f - 1f,
                            color = Color(0xFF00E5FF),
                            size = 3f,
                            lifeSec = 0.2f
                        )
                    )
                }
            }

            "thunder_roar" -> {
                val stunRadius = 160f * ability.bonusArea
                val stunDurationTicks = 90L
                repeat(20) { i ->
                    val angle = (i * 2 * Math.PI / 20).toFloat()
                    particles.safeAdd(
                        Particle(
                            x = playerX,
                            y = playerY,
                            vx = cos(angle) * 7f,
                            vy = sin(angle) * 7f,
                            color = Color(0xFFFFFF00),
                            size = 5f
                        )
                    )
                }
                synchronized(activeMonsters) {
                    activeMonsters.forEach { m ->
                        val dx = m.x - playerX
                        val dy = m.y - playerY
                        val distSq = dx * dx + dy * dy
                        if (distSq < stunRadius * stunRadius) {
                            val multiplier = DamageSystem.getMultiplier(DamageElement.LIGHTNING, m.monsterType.armorType)
                            val dmg = finalDamage * 1.1f * multiplier
                            m.currentHp -= dmg
                            m.statusCooldown = gameTimeTicks + stunDurationTicks
                            spawnFlashDamageFloatingText("⚡ ${dmg.toInt()}", m.x, m.y - 12f, Color(DamageElement.LIGHTNING.colorHex))
                        }
                    }
                }
            }

            "monsoon_flux" -> {
                val target = findClosestEnemy()
                val targetX = target?.x ?: (playerX + Random.nextFloat() * 100f - 50f)
                val targetY = target?.y ?: (playerY + Random.nextFloat() * 100f - 50f)
                val poolRadius = 100f * ability.bonusArea
                synchronized(groundSpellPools) {
                    groundSpellPools.safeAdd(
                        GroundSpellPool(
                            id = nextId(),
                            x = targetX,
                            y = targetY,
                            radius = poolRadius,
                            damagePerTick = finalDamage * 0.4f,
                            lifeSpanMs = 3500L,
                            creationTime = System.currentTimeMillis(),
                            sourceId = "monsoon_flux",
                            color = Color(0xFF0288D1)
                        )
                    )
                }
                synchronized(particles) {
                    repeat(10) {
                        particles.safeAdd(
                            Particle(
                                x = targetX + Random.nextFloat() * poolRadius * 0.8f - poolRadius * 0.4f,
                                y = targetY - 40f + Random.nextFloat() * 10f,
                                vx = 0.5f,
                                vy = 4f + Random.nextFloat() * 2f,
                                color = Color(0xFF29B6F6),
                                size = 2.5f,
                                lifeSec = 0.3f
                            )
                        )
                    }
                }
            }
        }
    }

    private fun getAbilityBaseCooldown(id: String): Long {
        return when (id) {
            "arrow_storm" -> 60L
            "flame_ring" -> 90L
            "holy_cross" -> 110L
            "sun_ray" -> 80L
            "void_rift" -> 120L
            "frost_nova" -> 140L
            "meteor_strike" -> 100L
            "electric_shock" -> 70L
            "toxic_cloud" -> 90L
            "fire_nova" -> 100L
            "ice_boom" -> 80L
            "frost_touch" -> 120L
            "raikiri" -> 90L
            "thunder_roar" -> 130L
            "monsoon_flux" -> 110L
            else -> 100L
        }
    }

    // --- Companion Automated Trigger Utilities ---
    private fun triggerScytheLaunch(angle: Float, mightMultiplier: Float) {
        val vx = cos(angle) * 6.5f
        val vy = sin(angle) * 6.5f
        activeProjectiles.safeAdd(
            ActiveProjectile(
                id = nextId(),
                originX = playerX,
                originY = playerY,
                x = playerX,
                y = playerY,
                vx = vx,
                vy = vy,
                lifeSpanSec = 1.2f,
                damage = 25f * mightMultiplier,
                radius = 16f,
                penetrates = true,
                sourceAbilityId = "grimmy_scythe",
                vampiricHealChance = 0f,
                knockback = 45f,
                graphicType = 2, // cross represents slicing scythe beautifully
                damageElement = DamageElement.DARK
            )
        )
    }

    private fun launchFireballAt(targetX: Float, targetY: Float, mightMultiplier: Float) {
        val dx = targetX - playerX
        val dy = targetY - playerY
        val dist = sqrt(dx * dx + dy * dy)
        if (dist > 0) {
            val vx = (dx / dist) * 7.5f
            val vy = (dy / dist) * 7.5f
            activeProjectiles.safeAdd(
                ActiveProjectile(
                    id = nextId(),
                    originX = playerX,
                    originY = playerY,
                    x = playerX,
                    y = playerY,
                    vx = vx,
                    vy = vy,
                    lifeSpanSec = 2.0f,
                    damage = 35f * mightMultiplier,
                    radius = 20f,
                    penetrates = true,
                    sourceAbilityId = "fenix_fire",
                    vampiricHealChance = 0f,
                    knockback = 15f,
                    graphicType = 1, // Orb
                    damageElement = DamageElement.FIRE
                )
            )
        }
    }

    private fun launchHomingFireballAt(enemy: ActiveMonster, mightMultiplier: Float) {
        val dx = enemy.x - playerX
        val dy = enemy.y - playerY
        val dist = sqrt(dx * dx + dy * dy)
        if (dist > 0) {
            val vx = (dx / dist) * 8f
            val vy = (dy / dist) * 8f
            activeProjectiles.safeAdd(
                ActiveProjectile(
                    id = nextId(),
                    originX = playerX,
                    originY = playerY,
                    x = playerX,
                    y = playerY,
                    vx = vx,
                    vy = vy,
                    lifeSpanSec = 3.0f,
                    damage = 30f * mightMultiplier,
                    radius = 20f,
                    penetrates = false,
                    isHoming = true,
                    sourceAbilityId = "fenix_fire",
                    vampiricHealChance = 0f,
                    knockback = 10f,
                    graphicType = 1, // Orb
                    damageElement = DamageElement.FIRE
                )
            )
        }
    }

    private fun triggerFreezingPulse() {
        synchronized(activeMonsters) {
            activeMonsters.forEach { m ->
                val dx = m.x - playerX
                val dy = m.y - playerY
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < 200f) {
                    m.statusCooldown = gameTimeTicks + 90L // freeze/stun for 1.5s
                    spawnFlashDamageFloatingText("❄️ FREEZE!", m.x, m.y - 12f, Color(0xFF80DEEA))
                }
            }
        }
        repeat(15) {
            val ang = Random.nextFloat() * 2f * Math.PI.toFloat()
            val spd = Random.nextFloat() * 4f + 2f
            particles.safeAdd(
                Particle(
                    x = playerX,
                    y = playerY,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd,
                    color = Color(0xFFB2EBF2),
                    size = 5f,
                    lifeSec = 0.5f
                )
            )
        }
    }

    private fun triggerStompWall(mightMultiplier: Float) {
        // Golem defensive circle pushback
        activeProjectiles.safeAdd(
            ActiveProjectile(
                id = nextId(),
                originX = playerX,
                originY = playerY,
                x = playerX,
                y = playerY,
                vx = 0f,
                vy = 0f,
                lifeSpanSec = 0.3f, // instantaneous blast
                damage = 15f * mightMultiplier,
                radius = 140f, // huge area surrounding paladin
                penetrates = true,
                sourceAbilityId = "golem_slam",
                vampiricHealChance = 0f,
                knockback = 80f, // super-strong repulsion
                graphicType = 1,
                damageElement = DamageElement.EARTH
            )
        )
    }

    private fun findClosestEnemy(): ActiveMonster? {
        synchronized(activeMonsters) {
            if (activeMonsters.isEmpty()) return null
            return activeMonsters.minByOrNull { m ->
                val dx = m.x - playerX
                val dy = m.y - playerY
                dx * dx + dy * dy
            }
        }
    }

    // --- Dynamic Spawner Mechanics ---
    private fun spawnMonsterWave() {
        val difficultyGrade = (gameTimeTicks / 1000L).toInt()
        val themePool = when (currentRunMapTheme) {
            MapTheme.ICE_TUNDRA -> listOf(MonsterType.FROST_IMP, MonsterType.FROST_ELEMENTAL, MonsterType.FROST_WRAITH, MonsterType.ICE_GOLEM, MonsterType.SNOW_STALKER)
            MapTheme.ABYSS_VOID, MapTheme.COSMIC_CORRIDOR -> listOf(MonsterType.VOID_LURKER, MonsterType.VOID_SPIDER, MonsterType.VOID_WISP, MonsterType.VOID_REAPER, MonsterType.VOID_COMMANDER)
            MapTheme.ANCIENT_RUINS -> listOf(MonsterType.SAND_SCARAB, MonsterType.DUNE_RIPPER, MonsterType.ANCIENT_SCROLL, MonsterType.SAND_DRUID, MonsterType.CLAY_STATUE)
            MapTheme.ACID_SWAMP, MapTheme.SHADOW_FEN -> listOf(MonsterType.TOXIC_PLANT, MonsterType.TOXIC_FLY, MonsterType.PLAGUE_RAT, MonsterType.SWAMP_TENTACLE, MonsterType.TOXIC_ABOMINATION)
            MapTheme.FOREST -> listOf(MonsterType.BAT, MonsterType.ZOMBIE, MonsterType.GOBLIN, MonsterType.SLIME, MonsterType.WEREWOLF)
            MapTheme.VOLCANIC -> listOf(MonsterType.GOBLIN, MonsterType.WEREWOLF, MonsterType.DRAGON_WHELP, MonsterType.VAMPIRE)
            MapTheme.DARK_OBBLI -> listOf(MonsterType.MUMMY, MonsterType.SKELETON, MonsterType.GHOST, MonsterType.KNIGHT)
            MapTheme.CASTLE_RUINS -> listOf(MonsterType.SKELETON, MonsterType.GHOST, MonsterType.VAMPIRE, MonsterType.KNIGHT)
            MapTheme.DEEP_JUNGLE -> listOf(MonsterType.SPIDER, MonsterType.GOBLIN, MonsterType.ZOMBIE, MonsterType.WEREWOLF)
            MapTheme.CRYSTAL_PALACE -> listOf(MonsterType.ELEMENTAL, MonsterType.GHOST, MonsterType.MAGE, MonsterType.SLIME)
            MapTheme.SUNKEN_LAGOON -> listOf(MonsterType.MAGE, MonsterType.ELEMENTAL, MonsterType.SLIME, MonsterType.GHOST)
            MapTheme.CLOUD_SPIRE -> listOf(MonsterType.GHOST, MonsterType.MAGE, MonsterType.ELEMENTAL, MonsterType.KNIGHT)
            MapTheme.MEK_LAB -> listOf(MonsterType.ELEMENTAL, MonsterType.KNIGHT, MonsterType.MAGE, MonsterType.BAT)
        }
        
        val maxIndex = when {
            difficultyGrade < 1 -> 2
            difficultyGrade in 1..2 -> 3
            difficultyGrade in 3..4 -> 4
            else -> themePool.size
        }.coerceAtMost(themePool.size)
        
        val typesAvailable = themePool.subList(0, maxIndex.coerceAtLeast(1))

        val pStore = saveState.value ?: SaveState()
        val torment = pStore.portalTormentLevel
        val tormentHpMult = when (torment) {
            1 -> 1.2f
            2 -> 1.4f
            3 -> 1.6f
            4 -> 1.9f
            5 -> 2.2f
            else -> 1.0f
        }
        val tormentQtyMult = when (torment) {
            4 -> 1.2f
            5 -> 1.2f
            else -> 1.0f
        }

        val baseQty = minOf(3 + difficultyGrade, 14)
        val qty = ((if (isCoopMode) baseQty * (1 + coopPlayers.size) else baseQty) * tormentQtyMult).toInt()

        // Spawn monsters in circle patterns surrounding player
        repeat(qty) {
            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
            val spawnDistance = 280f + Random.nextFloat() * 80f
            val mType = typesAvailable.random()
            
            // Adjust stats to grow harder with time survival duration + co-op count
            val coopMult = if (isCoopMode) (1f + 0.6f * coopPlayers.size) else 1f
            val hpMod = (1f + difficultyGrade * 0.15f) * coopMult * tormentHpMult

            activeMonsters.safeAdd(
                ActiveMonster(
                    id = nextId(),
                    monsterType = mType,
                    x = playerX + cos(angle) * spawnDistance,
                    y = playerY + sin(angle) * spawnDistance,
                    currentHp = mType.maxHp * hpMod
                )
            )
            encounterMonster(mType)
        }
    }

    private fun spawnBossWarning() {
        floatingTexts.safeAdd(FloatingText(nextId(), "ALERT: GIGA OVERLORD BOSS IS SPAWNING!", playerX, playerY - 80f, Color.Red, size = 18f))
        
        // Spawn GIGA OVERLORD Boss in direction of movement
        val dist = 320f
        val coopBossMult = if (isCoopMode) (1f + 0.8f * coopPlayers.size) else 1f
        activeMonsters.safeAdd(
            ActiveMonster(
                id = nextId(),
                monsterType = MonsterType.ELITE_BOSS,
                x = playerX + dist,
                y = playerY,
                currentHp = MonsterType.ELITE_BOSS.maxHp * coopBossMult
            )
        )
        encounterMonster(MonsterType.ELITE_BOSS)
    }

    // --- UI Floating Text Notifications ---
    private fun spawnFlashDamageFloatingText(txt: String, x: Float, y: Float, col: Color) {
        floatingTexts.safeAdd(
            FloatingText(
                id = nextId(),
                text = txt,
                x = x,
                y = y,
                color = col
            )
        )
    }

    // --- Safe Save operations to SQLite Database ---
    private fun triggerGameOver() {
        stopGameLoop()
        screenState = ScreenState.GameOver

        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val saved = repository.getSaveStateSingle(slotId) ?: SaveState(id = slotId)

                val eqItems = listOf(
                    saved.equippedWeapon,
                    saved.equippedArmor,
                    saved.equippedHeadgear,
                    saved.equippedGauntlets,
                    saved.equippedBoots,
                    saved.equippedAccessory
                ).mapNotNull { id -> EquipmentCatalog.items.find { it.id == id } }
                val eqGold = eqItems.sumOf { it.bonusGold.toDouble() }.toFloat()

                val torment = saved.portalTormentLevel
                val tormentGoldBonus = when (torment) {
                    1 -> 0.5f
                    2 -> 1.0f
                    3 -> 1.5f
                    4 -> 2.2f
                    5 -> 3.0f
                    else -> 0f
                }
                val blessingGoldBonus = if (saved.activeBlessingType == "gold" && saved.activeBlessingRunsLeft > 0) 0.2f else 0f
                val bonusGoldMult = 1f + saved.townGoldMarketLevel * 0.027f + tormentGoldBonus + blessingGoldBonus + eqGold
                
                val totalCollectedWithBonus = (playerCoinsCollected * bonusGoldMult).toInt()
                val nextGold = saved.gold + totalCollectedWithBonus
                val nextScore = maxOf(saved.highScore, scorekills)

                val nextBlessingRunsLeft = maxOf(0, saved.activeBlessingRunsLeft - 1)
                val nextBlessingType = if (nextBlessingRunsLeft == 0) "" else saved.activeBlessingType

                val nextMaxLevel = maxOf(saved.maxLevelReached, playerLevel)
                repository.save(saved.copy(
                    gold = nextGold, 
                    highScore = nextScore,
                    activeBlessingRunsLeft = nextBlessingRunsLeft,
                    activeBlessingType = nextBlessingType,
                    maxLevelReached = nextMaxLevel,
                    hasActiveRun = false
                ))
            }
        }
    }

    private fun triggerVictory() {
        stopGameLoop()
        screenState = ScreenState.GameVictory

        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val saved = repository.getSaveStateSingle(slotId) ?: SaveState(id = slotId)

                val eqItems = listOf(
                    saved.equippedWeapon,
                    saved.equippedArmor,
                    saved.equippedHeadgear,
                    saved.equippedGauntlets,
                    saved.equippedBoots,
                    saved.equippedAccessory
                ).mapNotNull { id -> EquipmentCatalog.items.find { it.id == id } }
                val eqGold = eqItems.sumOf { it.bonusGold.toDouble() }.toFloat()

                val torment = saved.portalTormentLevel
                val tormentGoldBonus = when (torment) {
                    1 -> 0.5f
                    2 -> 1.0f
                    3 -> 1.5f
                    4 -> 2.2f
                    5 -> 3.0f
                    else -> 0f
                }
                val blessingGoldBonus = if (saved.activeBlessingType == "gold" && saved.activeBlessingRunsLeft > 0) 0.2f else 0f
                val bonusGoldMult = 1f + saved.townGoldMarketLevel * 0.027f + tormentGoldBonus + blessingGoldBonus + eqGold
                
                val totalCollectedWithBonus = ((playerCoinsCollected + 500) * bonusGoldMult).toInt()
                val nextGold = saved.gold + totalCollectedWithBonus
                val nextScore = maxOf(saved.highScore, scorekills)

                val nextBlessingRunsLeft = maxOf(0, saved.activeBlessingRunsLeft - 1)
                val nextBlessingType = if (nextBlessingRunsLeft == 0) "" else saved.activeBlessingType

                val nextMaxLevel = maxOf(saved.maxLevelReached, playerLevel)
                repository.save(saved.copy(
                    gold = nextGold, 
                    highScore = nextScore,
                    activeBlessingRunsLeft = nextBlessingRunsLeft,
                    activeBlessingType = nextBlessingType,
                    maxLevelReached = nextMaxLevel,
                    hasActiveRun = false
                ))
            }
        }
    }


    // --- Co-op Multiplayer Lobby Sync and Chat Hub Handling ---
    fun enterCoopLobbyMode() {
        isCoopMode = true
        isPlayerDowned = false
        playerReviveProgress = 0f
        synchronized(coopPlayers) {
            coopPlayers.clear()
        }
        coopChatLogs.clear()
        coopChatLogs.add("ðŸ“¡ Connected to AZ Survivor network lobby sync...")
        generateMockLobbies()
        navigateTo(ScreenState.CoopLobby)
    }

    fun generateMockLobbies() {
        activeLobbiesList = listOf(
            CoopLobbyInfo("LOBBY_948", "GIGA OVERLORD HUNT ðŸ‘¹", "AuraKnight_9", 2, 4, 18, "Cursed Ruins", true),
            CoopLobbyInfo("LOBBY_273", "AZRIN SPEEDRUN CLUB âš¡", "XenoSlash", 1, 4, 32, "Procedural Forest", false),
            CoopLobbyInfo("LOBBY_115", "HARDCORE ORC SLAYERS ðŸ›¡ï¸", "ElfSlayer", 3, 4, 14, "Mossy Caves", true)
        )
    }

    fun selectLobby(lobby: CoopLobbyInfo) {
        selectedLobbyId = lobby.id
        isHostMatch = false
        synchronized(coopPlayers) {
            coopPlayers.clear()
            
            // Add 2 simulated peer teammates
            coopPlayers.add(
                CoopPlayer(
                    id = nextId(),
                    name = lobby.hostName,
                    x = playerX - 45f,
                    y = playerY + 25f,
                    heroType = if (selectedHero == HeroType.AZRIN) HeroType.AZRAEL else HeroType.AZRIN,
                    companionType = CompanionType.GOLEM,
                    currentHp = 100f,
                    maxHp = 100f
                )
            )
            if (lobby.currentPlayers > 1) {
                coopPlayers.add(
                    CoopPlayer(
                        id = nextId(),
                        name = "MageGiga_7",
                        x = playerX + 45f,
                        y = playerY - 25f,
                        heroType = HeroType.EZEKIEL,
                        companionType = CompanionType.PIXIE,
                        currentHp = 140f,
                        maxHp = 140f
                    )
                )
            }
        }
        coopChatLogs.add("Joined Lobby '${lobby.name}'! Say hi to your team!")
    }

    fun hostLobby(name: String) {
        selectedLobbyId = "LOBBY_HOST_" + kotlin.random.Random.nextInt(100, 999)
        isHostMatch = true
        synchronized(coopPlayers) {
            coopPlayers.clear()
        }
        coopChatLogs.add("Lobby '$name' hosted successfully! Waiting for peers to join...")
        
        // Add random cool peers shortly
        viewModelScope.launch {
            delay(1500)
            if (selectedLobbyId.isNotEmpty()) {
                synchronized(coopPlayers) {
                    coopPlayers.add(
                        CoopPlayer(
                            id = nextId(),
                            name = "XenoSlash",
                            x = playerX - 40f,
                            y = playerY + 40f,
                            heroType = HeroType.AZRAEL,
                            companionType = CompanionType.FENIX,
                            currentHp = 80f,
                            maxHp = 80f
                        )
                    )
                }
                coopChatLogs.add("ðŸ’¬ XenoSlash joined the chamber.")
            }
            delay(1500)
            if (selectedLobbyId.isNotEmpty()) {
                synchronized(coopPlayers) {
                    coopPlayers.add(
                        CoopPlayer(
                            id = nextId(),
                            name = "RaphaelSunGod",
                            x = playerX + 45f,
                            y = playerY + 15f,
                            heroType = HeroType.RAPHAEL,
                            companionType = CompanionType.GOLEM,
                            currentHp = 120f,
                            maxHp = 120f
                        )
                    )
                }
                coopChatLogs.add("ðŸ’¬ RaphaelSunGod joined the chamber.")
            }
        }
    }

    fun sendChatMessage(msg: String) {
        if (msg.trim().isEmpty()) return
        coopChatLogs.add("ðŸ’¬ [Me]: $msg")
        coopChatMessage = ""
        // Simulate peer fast answers
        viewModelScope.launch {
            delay(1000)
            val responder = synchronized(coopPlayers) {
                if (isCoopMode && coopPlayers.isNotEmpty()) {
                    coopPlayers.random()
                } else null
            }
            if (responder != null) {
                responder.chatBubbleText = listOf(
                    "Agreed! Full weapon focus!",
                    "Let's stick close!",
                    "Buff me with health if possible!",
                    "Ready to crush!"
                ).random()
                responder.chatBubbleAge = 120
                coopChatLogs.add("💬 [${responder.name}]: ${responder.chatBubbleText}")
            }
        }
    }

    fun broadcastQuickChat(msg: String) {
        coopChatLogs.add("💬 [Me]: $msg")
    }

    fun shareResources() {
        if (playerCoinsCollected < 30) {
            coopChatLogs.add("⚠  Requires 30 coins in run balance to share!")
            return
        }
        playerCoinsCollected = maxOf(0, playerCoinsCollected - 30)
        synchronized(coopPlayers) {
            coopPlayers.forEach { peer ->
                if (!peer.isDowned) {
                    peer.currentHp = minOf(peer.maxHp, peer.currentHp + 35f)
                    spawnFlashDamageFloatingText("+HEALED!", peer.x, peer.y - 20f, Color.Green)
                }
            }
        }
        broadcastQuickChat("Dropped healing help buffs!")
        coopChatLogs.add("💰 Shared gold! Healed all active co-op allies (+35 HP).")
        
        // Spawn actual gold coins dropping
        synchronized(xpGems) {
            repeat(5) {
                val ang = kotlin.random.Random.nextFloat() * 2f * Math.PI.toFloat()
                val dst = 30f + kotlin.random.Random.nextFloat() * 40f
                xpGems.safeAdd(
                    XpGem(
                        id = nextId(),
                        x = playerX + cos(ang) * dst,
                        y = playerY + sin(ang) * dst,
                        xpValue = 5,
                        isGold = true
                    )
                )
            }
        }
    }

    // --- Discovery & Encyclopedia Sync Methods ---
    fun encounterMonster(monsterType: MonsterType) {
        val current = saveState.value ?: return
        val list = current.encounteredMonsters.split(",").map { it.trim() }.toSet()
        if (!list.contains(monsterType.name)) {
            val newList = (list + monsterType.name).joinToString(",")
            viewModelScope.launch {
                propagateGlobalState { it.copy(encounteredMonsters = newList) }
            }
            spawnFlashDamageFloatingText("ðŸ‘¾ ENCYCLOPEDIA ACCESS: " + monsterType.displayName, playerX, playerY - 45f, Color(0xFFFFCC00))
        }
    }

    fun encounterAbility(id: String) {
        val current = saveState.value ?: return
        val list = current.encounteredAbilities.split(",").map { it.trim() }.toSet()
        if (!list.contains(id)) {
            val newList = (list + id).joinToString(",")
            viewModelScope.launch {
                propagateGlobalState { it.copy(encounteredAbilities = newList) }
            }
            spawnFlashDamageFloatingText("âœ¨ ENCYCLOPEDIA CODEX: " + id.replace("_", " ").uppercase(), playerX, playerY - 50f, Color(0xFFFFD700))
        }
    }

    fun encounterHero(hero: HeroType) {
        val current = saveState.value ?: return
        val list = current.encounteredHeroes.split(",").map { it.trim() }.toSet()
        if (!list.contains(hero.name)) {
            val newList = (list + hero.name).joinToString(",")
            viewModelScope.launch {
                propagateGlobalState { it.copy(encounteredHeroes = newList) }
            }
        }
    }

    fun encounterCompanion(comp: CompanionType) {
        val current = saveState.value ?: return
        val list = current.encounteredCompanions.split(",").map { it.trim() }.toSet()
        if (!list.contains(comp.name)) {
            val newList = (list + comp.name).joinToString(",")
            viewModelScope.launch {
                propagateGlobalState { it.copy(encounteredCompanions = newList) }
            }
        }
    }

    // --- Custom teammate fire skill execution ---
    private fun firePeerActiveAbility(peer: CoopPlayer, might: Float) {
        val radius = 12f
        val finalDamage = 13f * might * 0.75f
        val count = 2

        when (peer.heroType.activeAbilityId) {
            "arrow_storm" -> playSynthSfx("arrow")
            "flame_ring" -> playSynthSfx("fire")
            "holy_cross" -> playSynthSfx("holy")
            "sun_ray" -> playSynthSfx("zap")
        }

        when (peer.heroType.activeAbilityId) {
            "arrow_storm" -> {
                val baseAngle = if (peer.isFacingLeft) Math.PI.toFloat() else 0f
                for (i in 0 until count) {
                    val angleOffset = (i - (count - 1) / 2f) * 0.15f
                    val ang = baseAngle + angleOffset
                    val vx = cos(ang) * 9.5f
                    val vy = sin(ang) * 9.5f
                    activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = nextId(),
                            originX = peer.x,
                            originY = peer.y,
                            x = peer.x,
                            y = peer.y,
                            vx = vx,
                            vy = vy,
                            lifeSpanSec = 1.5f,
                            damage = finalDamage,
                            radius = radius,
                            penetrates = true,
                            sourceAbilityId = peer.heroType.activeAbilityId,
                            vampiricHealChance = 0f,
                            knockback = 10f,
                            graphicType = 0
                        )
                    )
                }
            }
            "flame_ring" -> {
                for (i in 0 until count) {
                    val angle = (i * 2 * Math.PI / count).toFloat()
                    val vx = cos(angle) * 3f
                    val vy = sin(angle) * 3f
                    activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = nextId(),
                            originX = peer.x,
                            originY = peer.y,
                            x = peer.x + cos(angle) * 40f,
                            y = peer.y + sin(angle) * 40f,
                            vx = vx,
                            vy = vy,
                            lifeSpanSec = 2.2f,
                            damage = finalDamage,
                            radius = radius * 1.4f,
                            penetrates = true,
                            sourceAbilityId = peer.heroType.activeAbilityId,
                            vampiricHealChance = 0f,
                            knockback = 10f,
                            graphicType = 1
                        )
                    )
                }
            }
            "holy_cross" -> {
                val vx = if (peer.isFacingLeft) -6f else 6f
                activeProjectiles.safeAdd(
                    ActiveProjectile(
                        id = nextId(),
                        originX = peer.x,
                        originY = peer.y,
                        x = peer.x,
                        y = peer.y,
                        vx = vx,
                        vy = 0f,
                        lifeSpanSec = 1.2f,
                        damage = finalDamage * 1.25f,
                        radius = radius * 1.5f,
                        penetrates = true,
                        sourceAbilityId = peer.heroType.activeAbilityId,
                        vampiricHealChance = 0f,
                        knockback = 22f,
                        graphicType = 2
                    )
                )
            }
            "sun_ray" -> {
                val nearbyEnemy = synchronized(activeMonsters) { activeMonsters.shuffled().firstOrNull() }
                if (nearbyEnemy != null) {
                    activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = nextId(),
                            originX = nearbyEnemy.x,
                            originY = nearbyEnemy.y - 120f,
                            x = nearbyEnemy.x,
                            y = nearbyEnemy.y - 120f,
                            vx = 0f,
                            vy = 10f,
                            lifeSpanSec = 0.5f,
                            damage = finalDamage,
                            radius = radius * 1.8f,
                            penetrates = false,
                            sourceAbilityId = peer.heroType.activeAbilityId,
                            vampiricHealChance = 0f,
                            knockback = 0f,
                            graphicType = 3
                        )
                    )
                }
            }
        }
    }

    // --- Black Market Engine Actions ---
    fun purchaseEquipmentItem(itemId: String) {
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val pStore = repository.getSaveStateSingle(slotId) ?: return@withLock
                val item = EquipmentCatalog.items.find { it.id == itemId } ?: return@withLock
                
                if (pStore.gold >= item.cost) {
                    val alreadyBought = pStore.purchasedItemIds.split(",").map { it.trim() }.toSet()
                    if (!alreadyBought.contains(itemId)) {
                        val newGold = pStore.gold - item.cost
                        val updatedBought = (alreadyBought + itemId).filter { it.isNotEmpty() }.joinToString(",")
                        repository.save(pStore.copy(gold = newGold, purchasedItemIds = updatedBought))
                    }
                }
            }
        }
    }

    fun equipEquipmentItem(itemId: String) {
        val slotId = currentSlotId
        val item = EquipmentCatalog.items.find { it.id == itemId } ?: return
        viewModelScope.launch {
            saveStateMutex.withLock {
                val pStore = repository.getSaveStateSingle(slotId) ?: return@withLock
                val alreadyBought = pStore.purchasedItemIds.split(",").map { it.trim() }.toSet()
                if (alreadyBought.contains(itemId)) {
                    val updated = when (item.category) {
                        "Weapon" -> pStore.copy(equippedWeapon = itemId)
                        "Armor" -> pStore.copy(equippedArmor = itemId)
                        "Headgear" -> pStore.copy(equippedHeadgear = itemId)
                        "Gauntlets" -> pStore.copy(equippedGauntlets = itemId)
                        "Boots" -> pStore.copy(equippedBoots = itemId)
                        "Accessory" -> pStore.copy(equippedAccessory = itemId)
                        else -> pStore
                    }
                    repository.save(updated)
                }
            }
        }
    }

    fun unequipEquipmentItem(itemId: String) {
        val slotId = currentSlotId
        val item = EquipmentCatalog.items.find { it.id == itemId } ?: return
        viewModelScope.launch {
            saveStateMutex.withLock {
                val pStore = repository.getSaveStateSingle(slotId) ?: return@withLock
                val updated = when (item.category) {
                    "Weapon" -> if (pStore.equippedWeapon == itemId) pStore.copy(equippedWeapon = "") else pStore
                    "Armor" -> if (pStore.equippedArmor == itemId) pStore.copy(equippedArmor = "") else pStore
                    "Headgear" -> if (pStore.equippedHeadgear == itemId) pStore.copy(equippedHeadgear = "") else pStore
                    "Gauntlets" -> if (pStore.equippedGauntlets == itemId) pStore.copy(equippedGauntlets = "") else pStore
                    "Boots" -> if (pStore.equippedBoots == itemId) pStore.copy(equippedBoots = "") else pStore
                    "Accessory" -> if (pStore.equippedAccessory == itemId) pStore.copy(equippedAccessory = "") else pStore
                    else -> pStore
                }
                repository.save(updated)
            }
        }
    }

    fun isPurchased(itemId: String): Boolean {
        val pStore = saveState.value ?: return false
        val set = pStore.purchasedItemIds.split(",").map { it.trim() }.toSet()
        return set.contains(itemId)
    }

    fun isEquipped(itemId: String): Boolean {
        val pStore = saveState.value ?: return false
        return pStore.equippedWeapon == itemId ||
               pStore.equippedArmor == itemId ||
               pStore.equippedHeadgear == itemId ||
               pStore.equippedGauntlets == itemId ||
               pStore.equippedBoots == itemId ||
               pStore.equippedAccessory == itemId
    }

    private fun getBossForTheme(theme: MapTheme): MonsterType {
        return when (theme) {
            MapTheme.ICE_TUNDRA -> MonsterType.FROST_LICH
            MapTheme.ABYSS_VOID, MapTheme.COSMIC_CORRIDOR -> MonsterType.VOID_TERROR
            MapTheme.ANCIENT_RUINS -> MonsterType.DESERT_EMPEROR
            MapTheme.ACID_SWAMP, MapTheme.SHADOW_FEN -> MonsterType.TOXIC_HYDRA
            MapTheme.MEK_LAB -> MonsterType.NEON_MECH
            MapTheme.FOREST -> MonsterType.GRAND_SKELETON
            MapTheme.VOLCANIC -> MonsterType.VILE_SAGE
            MapTheme.DARK_OBBLI -> MonsterType.DEATH_KNIGHT
            MapTheme.CASTLE_RUINS -> MonsterType.DEATH_KNIGHT
            MapTheme.DEEP_JUNGLE -> MonsterType.COMMANDO_WOLF
            MapTheme.CRYSTAL_PALACE -> MonsterType.VILE_SAGE
            MapTheme.SUNKEN_LAGOON -> MonsterType.ANCIENT_BEETLE
            MapTheme.CLOUD_SPIRE -> MonsterType.COMMANDO_WOLF
            else -> MonsterType.ELITE_BOSS
        }
    }

    private fun spawnStageBossEncounter() {
        val bossType = getBossForTheme(currentRunMapTheme)
        val bossName = bossType.displayName.uppercase()
        
        val pStore = saveState.value ?: SaveState()
        val torment = pStore.portalTormentLevel
        val tormentHpMult = when (torment) {
            1 -> 1.2f
            2 -> 1.4f
            3 -> 1.6f
            4 -> 1.9f
            5 -> 2.2f
            else -> 1.0f
        }
        
        val displayAlert = if (torment == 5) "TWIN $bossName BOSSES SPAWNING! â˜ ï¸â˜ ï¸" else "ALERT: $bossName (FLOOR $runStageLevel) SPAWNING!"
        floatingTexts.safeAdd(FloatingText(nextId(), displayAlert, playerX, playerY - 80f, Color.Red, size = 18f))
        
        val coopBossMult = if (isCoopMode) (1f + 0.8f * coopPlayers.size) else 1f
        val floorMult = 1f + (runStageLevel - 1) * 0.25f
        val bossBaseHp = bossType.maxHp * floorMult * coopBossMult * tormentHpMult
        
        if (torment == 5) {
            // Spawn twin bosses!
            activeMonsters.safeAdd(
                ActiveMonster(
                    id = nextId(),
                    monsterType = bossType,
                    x = playerX + 300f,
                    y = playerY - 85f,
                    currentHp = bossBaseHp
                )
            )
            activeMonsters.safeAdd(
                ActiveMonster(
                    id = nextId(),
                    monsterType = bossType,
                    x = playerX + 300f,
                    y = playerY + 85f,
                    currentHp = bossBaseHp
                )
            )
        } else {
            activeMonsters.safeAdd(
                ActiveMonster(
                    id = nextId(),
                    monsterType = bossType,
                    x = playerX + 300f,
                    y = playerY,
                    currentHp = bossBaseHp
                )
            )
        }
        encounterMonster(bossType)
        triggerAudioRefresh()
    }

    // --- TOWN & NPC DIALOGUE SYSTEM ---
    private val _activeNpcDialogue = mutableStateOf<NpcDialogue?>(null)
    var activeNpcDialogue: NpcDialogue?
        get() = _activeNpcDialogue.value
        set(value) {
            _activeNpcDialogue.value = value
            if (value == null) {
                stopSpeech()
            }
        }
    var dialogueTextIndex by mutableStateOf(0)
    var isTypewritingComplete by mutableStateOf(false)

    fun startNpcDialogue(npcName: String) {
        val hero = selectedHero
        val themeName = currentMapTheme.displayName
        val stage = runStageLevel
        val isEligibleForAljayGift = stage >= 6 && hasReceivedAljayGiftForStage < stage
        var showAljayGiftFloating = false

        if (npcName == "Aljay" && isEligibleForAljayGift) {
            showAljayGiftFloating = true
        }

        val dialogueList = NpcDialogueCatalog.getDialogueList(
            npcName = npcName,
            hero = hero,
            themeName = themeName,
            stage = stage,
            isEligibleForAljayGift = isEligibleForAljayGift
        )

        val (emoji, desc) = when (npcName) {
            "Alex" -> Pair("ðŸ‘´", "Alex - Grandfather & Family Patriarch")
            "Jacqueline" -> Pair("ðŸ‘µ", "Jacqueline - Grandmother & Matriarch")
            "Airah" -> Pair("ðŸ§™â€â™€ï¸", "Airah - Mage sorceress, Aljay's Wife")
            "Christine" -> Pair("ðŸ‘©â€âš•ï¸", "Christine - Mother of Ezekiel & Raphael")
            "Randy" -> Pair("ðŸ§‘â€ðŸ­", "Randy - Master Blacksmith & Father")
            "Eufemia" -> Pair("ðŸ§“", "Eufemia - Runic Town Elder")
            "Jocelyn" -> Pair("ðŸ’â€â™€ï¸", "Jocelyn - Town Gossiper")
            "Aljay" -> Pair("ðŸ¤´", "Aljay - Legendary Overlord Grand Warrior")
            "Glaiza" -> Pair("ðŸ‘§", "Glaiza - Nimble Wind Scout")
            "Keith" -> Pair("ðŸ§‘â€ðŸ«", "Trainer Keith - Might Instructor")
            "Garrick" -> Pair("ðŸ´â€â˜ ï¸", "Merchant Garrick - Black Market Caravaner")
            "Elion" -> Pair("ðŸ§™â€â™‚ï¸", "Chrono Sage Elion - Temporal Controller")
            "Selene" -> Pair("ðŸ§â€â™€ï¸", "Priestess Selene - Celestial Attuner")
            else -> Pair("ðŸ‘¤", "Mysterious Townsfolk")
        }

        activeNpcDialogue = NpcDialogue(npcName, dialogueList, emoji, desc)
        dialogueTextIndex = 0
        isTypewritingComplete = false

        // Play matching speech voiceover audio if exists
        val speakerKey = npcName.lowercase()
        val targetKey = when (hero) {
            HeroType.AZRIN, HeroType.AZRAEL, HeroType.AZAZEL, HeroType.ALJAY -> "azrin_azrael"
            HeroType.EZEKIEL, HeroType.RAPHAEL, HeroType.ONNEL, HeroType.GREGGY -> "ezekiel_raphael"
        }
        val speechFile = "speech_${speakerKey}_to_${targetKey}.mp3"
        playSpeech(speechFile)

        if (showAljayGiftFloating) {
            val slotId = currentSlotId
            viewModelScope.launch {
                saveStateMutex.withLock {
                    val saved = repository.getSaveStateSingle(slotId) ?: SaveState(id = slotId)
                    repository.save(saved.copy(gold = saved.gold + 300))
                }
            }
            hasReceivedAljayGiftForStage = stage
            // We use a slight delay so they can read the floating text cleanly in the town map
            viewModelScope.launch {
                delay(400)
                spawnFlashDamageFloatingText("ðŸŽ  ALJAY'S GIFT: +300 GOLD SEEDS!", playerX, playerY - 35f, Color(0xFFFFD700))
            }
        }
    }

    fun resetTalentsAndRefund() {
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val pStore = repository.getSaveStateSingle(slotId) ?: SaveState(id = slotId)
                var refundGold = 0
                for (i in 1..pStore.statHP) refundGold += i * 90
                for (i in 1..pStore.statMp) refundGold += i * 90
                for (i in 1..pStore.statMovespeed) refundGold += i * 110
                for (i in 1..pStore.statAttackSpeed) refundGold += i * 130
                for (i in 1..pStore.statStrength) refundGold += i * 120
                for (i in 1..pStore.statAgility) refundGold += i * 100
                for (i in 1..pStore.statIntelligence) refundGold += i * 120
                for (i in 1..pStore.statWisdom) refundGold += i * 140
                for (i in 1..pStore.statLuck) refundGold += i * 80
                for (i in 1..pStore.statDexterity) refundGold += i * 80

                val updated = pStore.copy(
                    gold = pStore.gold + refundGold,
                    statHP = 0,
                    statMp = 0,
                    statMovespeed = 0,
                    statAttackSpeed = 0,
                    statStrength = 0,
                    statAgility = 0,
                    statIntelligence = 0,
                    statWisdom = 0,
                    statLuck = 0,
                    statDexterity = 0
                )
                repository.save(updated)
            }
        }
    }

    // --- AUDIO DELEGATIONS ---
    fun playSpeech(assetName: String) = audioManager.playSpeech(assetName)
    fun stopSpeech() = audioManager.stopSpeech()
    fun playSynthSfx(type: String) = audioManager.playSynthSfx(type)
    fun playSynthSfxThrottled(type: String, throttleMs: Long = 60L) = audioManager.playSynthSfxThrottled(type, throttleMs)
    fun stopAllAudio() = audioManager.stopAllAudio()

    fun triggerAudioRefresh() {
        val hasBoss = synchronized(activeMonsters) {
            activeMonsters.any { isBossType(it.monsterType) }
        }
        audioManager.triggerAudioRefresh(screenState, currentMapTheme, runStageLevel, hasBoss)
    }

    override fun onCleared() {
        super.onCleared()
        stopAllAudio()
    }

    private fun <T> MutableList<T>.safeAdd(element: T) {
        synchronized(this) {
            this.add(element)
        }
    }

    private fun <T> MutableList<T>.safeAddAll(elements: Collection<T>) {
        synchronized(this) {
            this.addAll(elements)
        }
    }

    private fun <T> MutableList<T>.safeClear() {
        synchronized(this) {
            this.clear()
        }
    }
}

data class NpcDialogue(
    val npcName: String,
    val textList: List<String>,
    val emoji: String,
    val description: String
)

data class BattleObstacle(
    val type: String,
    val x: Float,
    val y: Float,
    val radius: Float
)

data class SummonedFootman(
    val id: Long,
    var x: Float,
    var y: Float,
    var currentHp: Float,
    val maxHp: Float,
    var lastAttackTime: Long = 0L,
    var isFacingLeft: Boolean = false
)


