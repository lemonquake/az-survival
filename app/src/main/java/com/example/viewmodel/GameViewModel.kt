package com.example.viewmodel

import android.app.Application
import android.content.Context
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.example.data.SettingsManager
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
import com.example.data.parseHeroStats
import com.example.data.parseHeroElementAffinities
import com.example.data.parseItemImbuements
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

@HiltViewModel
class GameViewModel @Inject constructor(
    application: Application,
    private val repository: GameRepository,
    val audioManager: GameAudioManager,
    private val settingsManager: SettingsManager
) : AndroidViewModel(application) {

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
        
        // Save to settingsManager
        viewModelScope.launch(Dispatchers.IO) {
            settingsManager.saveInt("last_active_slot", slotId)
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
    private val _showCinematicIntro = mutableStateOf(true)
    var showCinematicIntro: Boolean
        get() = _showCinematicIntro.value
        set(value) {
            _showCinematicIntro.value = value
            if (value) {
                stopAllAudio()
            } else {
                triggerAudioRefresh()
            }
        }
    var cameFromTown by mutableStateOf(false)
    var cameFromMarketplace by mutableStateOf(false)
    var cameFromMarketplaceSpawning by mutableStateOf(false)
    var cameFromLeodones by mutableStateOf(false)
    var cameFromLeodonesSpawning by mutableStateOf(false)

    var activeLocationBannerTitle by mutableStateOf<String?>(null)
    var activeLocationBannerSubtitle by mutableStateOf<String?>(null)
    var locationBannerTriggerToken by mutableStateOf(0)

    fun triggerLocationBanner(title: String, subtitle: String) {
        activeLocationBannerTitle = title
        activeLocationBannerSubtitle = subtitle
        locationBannerTriggerToken++
    }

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
            // Save to SettingsManager
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    settingsManager.saveString("last_hero", value.name)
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
    var characterUiActiveTab by mutableStateOf(0)
    var showPauseMenu by mutableStateOf(false)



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
            ).mapNotNull { id -> EquipmentCatalog.findItem(id) }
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
            ).mapNotNull { id -> EquipmentCatalog.findItem(id) }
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
            ).mapNotNull { id -> EquipmentCatalog.findItem(id) }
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
    var entityIdCounter = 0L
    private var gameLoopJob: Job? = null

    init {
        audioManager.onAudioRefreshNeeded = {
            triggerAudioRefresh()
        }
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
            
            // Load last active slot from settingsManager
            val lastSlot = withContext(Dispatchers.IO) {
                settingsManager.getInt("last_active_slot", 1)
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
            triggerLocationBanner("MALASUGUE TOWN", "Salmonan Kingdom | Agdao Island")
        }
        if (state == ScreenState.Marketplace) {
            triggerLocationBanner("SALMONAN MARKETPLACE", "Salmonan Kingdom")
        }
        if (state == ScreenState.LeodonesResidence) {
            triggerLocationBanner("LEODONES RESIDENCE", "Leodones Clan | South of Malasugue")
        }
        if (state == ScreenState.ActiveGame) {
            if (!isResume) {
                startNewGame()
            } else {
                triggerLocationBanner(currentRunMapTheme.displayName.uppercase(), "Floor $runStageLevel | Resuming Battle")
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
        showPortals = false
        viewModelScope.launch {
            delay(1000)
            navigateTo(ScreenState.Town, isResume = true)
        }
    }

    fun isBossType(type: MonsterType): Boolean {
        return type.isStageBoss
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
        triggerLocationBanner(currentRunMapTheme.displayName.uppercase(), "Floor $runStageLevel | The Descent Continues")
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
                ).mapNotNull { id -> EquipmentCatalog.findItem(id) }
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
                    "pet8" -> {
                        if (current.unlockedPet8) return@withLock
                        _selectedCompanion = CompanionType.VOID_NEKO
                        current.copy(gold = current.gold - cost, unlockedPet8 = true, runCompanion = "VOID_NEKO")
                    }
                    "pet9" -> {
                        if (current.unlockedPet9) return@withLock
                        _selectedCompanion = CompanionType.CYBER_PUP
                        current.copy(gold = current.gold - cost, unlockedPet9 = true, runCompanion = "CYBER_PUP")
                    }
                    "pet10" -> {
                        if (current.unlockedPet10) return@withLock
                        _selectedCompanion = CompanionType.GOLD_PIGGY
                        current.copy(gold = current.gold - cost, unlockedPet10 = true, runCompanion = "GOLD_PIGGY")
                    }
                    "pet11" -> {
                        if (current.unlockedPet11) return@withLock
                        _selectedCompanion = CompanionType.GOOPY
                        current.copy(gold = current.gold - cost, unlockedPet11 = true, runCompanion = "GOOPY")
                    }
                    "pet12" -> {
                        if (current.unlockedPet12) return@withLock
                        _selectedCompanion = CompanionType.SHADOW_OWL
                        current.copy(gold = current.gold - cost, unlockedPet12 = true, runCompanion = "SHADOW_OWL")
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
            val theme = currentRunMapTheme
            val levelIdx = ((runStageLevel - 1) % 4) + 1
            val px = playerX
            val py = playerY

            when (theme) {
                MapTheme.FOREST, MapTheme.DEEP_JUNGLE, MapTheme.SHADOW_FEN -> {
                    val primaryWall = "wall"
                    val secondaryWall = "wall_alt"

                    when (levelIdx) {
                        1 -> {
                            for (xVal in -2200..2200 step 80) {
                                val xF = xVal.toFloat()
                                if (xF >= -350f && xF <= 350f) continue
                                val yF = sin(xF * 0.005f) * 200f
                                if (sqrt((xF - px) * (xF - px) + (yF - py) * (yF - py)) > 150f) {
                                    val type = if (xVal % 320 == 0) "pillar" else primaryWall
                                    battleObstacles.add(BattleObstacle(type, xF, yF, if (type == "pillar") 22f else 25f))
                                }
                            }
                            for (yVal in -2200..2200 step 80) {
                                val yF = yVal.toFloat()
                                if (yF >= -350f && yF <= 350f) continue
                                val xF = sin(yF * 0.005f) * 200f
                                if (sqrt((xF - px) * (xF - px) + (yF - py) * (yF - py)) > 150f) {
                                    val type = if (yVal % 320 == 0) "pillar" else secondaryWall
                                    battleObstacles.add(BattleObstacle(type, xF, yF, if (type == "pillar") 22f else 25f))
                                }
                            }
                            repeat(35) {
                                var ox: Float; var oy: Float; var dist: Float; var attempts = 0
                                do {
                                    val quadX = if (Random.nextBoolean()) 1 else -1
                                    val quadY = if (Random.nextBoolean()) 1 else -1
                                    ox = quadX * (400f + Random.nextFloat() * 1600f)
                                    oy = quadY * (400f + Random.nextFloat() * 1600f)
                                    dist = sqrt((ox - px) * (ox - px) + (oy - py) * (oy - py))
                                    attempts++
                                } while ((dist < 220f || isNearExistingObstacle(ox, oy, 130f)) && attempts < 80)
                                if (attempts < 80) {
                                    val type = if (Random.nextFloat() < 0.7f) "tree" else "rocks"
                                    battleObstacles.add(BattleObstacle(type, ox, oy, if (type == "tree") 24f else 20f))
                                }
                            }
                        }
                        2 -> {
                            for (gx in -2000..2000 step 450) {
                                for (gy in -2000..2000 step 450) {
                                    if (kotlin.math.abs(gx) < 300 && kotlin.math.abs(gy) < 300) continue
                                    if (Random.nextFloat() < 0.35f) continue
                                    val ox = gx.toFloat() + (Random.nextFloat() * 100f - 50f)
                                    val oy = gy.toFloat() + (Random.nextFloat() * 100f - 50f)
                                    if (sqrt((ox - px) * (ox - px) + (oy - py) * (oy - py)) > 200f) {
                                        val type = if (Random.nextFloat() < 0.7f) "tree" else "rocks"
                                        battleObstacles.add(BattleObstacle(type, ox, oy, if (type == "tree") 24f else 20f))
                                    }
                                }
                            }
                        }
                        3 -> {
                            val centers = listOf(Pair(-1000f, -1000f), Pair(1000f, -1000f), Pair(-1000f, 1000f), Pair(1000f, 1000f))
                            for (center in centers) {
                                val cx = center.first
                                val cy = center.second
                                for (angleIdx in 0..12) {
                                    val angle = (angleIdx * 2 * Math.PI / 12).toFloat()
                                    if (angleIdx == 0 || angleIdx == 6) continue
                                    val ox = cx + cos(angle) * 220f
                                    val oy = cy + sin(angle) * 220f
                                    if (sqrt((ox - px) * (ox - px) + (oy - py) * (oy - py)) > 150f) {
                                        battleObstacles.add(BattleObstacle("tree", ox, oy, 24f))
                                    }
                                }
                            }
                        }
                        else -> {
                            val cx = px
                            val cy = py
                            for (i in 0 until 16) {
                                if (i % 4 == 0) continue
                                val angle = (i * 2 * Math.PI / 16).toFloat()
                                val ox = cx + cos(angle) * 600f
                                val oy = cy + sin(angle) * 600f
                                battleObstacles.add(BattleObstacle("tree", ox, oy, 24f))
                            }
                            for (i in 0 until 8) {
                                val angle = (i * 2 * Math.PI / 8).toFloat()
                                val ox = cx + cos(angle) * 350f
                                val oy = cy + sin(angle) * 350f
                                battleObstacles.add(BattleObstacle("pillar", ox, oy, 22f))
                            }
                        }
                    }
                }

                MapTheme.VOLCANIC, MapTheme.ACID_SWAMP -> {
                    val lavaWall = "wall"
                    when (levelIdx) {
                        1 -> {
                            for (valIdx in -2200..2200 step 80) {
                                val vF = valIdx.toFloat()
                                if (vF >= -350f && vF <= 350f) continue
                                if (sqrt((vF - px) * (vF - px) + (vF - py) * (vF - py)) > 150f) {
                                    battleObstacles.add(BattleObstacle(lavaWall, vF, vF, 25f))
                                }
                                if (sqrt((vF - px) * (vF - px) + (-vF - py) * (-vF - py)) > 150f) {
                                    battleObstacles.add(BattleObstacle(lavaWall, vF, -vF, 25f))
                                }
                            }
                            repeat(25) {
                                var ox: Float; var oy: Float; var dist: Float; var attempts = 0
                                do {
                                    ox = (Random.nextFloat() * 4000f) - 2000f
                                    oy = (Random.nextFloat() * 4000f) - 2000f
                                    dist = sqrt((ox - px) * (ox - px) + (oy - py) * (oy - py))
                                    attempts++
                                } while ((dist < 220f || isNearExistingObstacle(ox, oy, 130f)) && attempts < 80)
                                if (attempts < 80) {
                                    battleObstacles.add(BattleObstacle("rocks", ox, oy, 20f))
                                }
                            }
                        }
                        2 -> {
                            for (gx in -2000..2000 step 480) {
                                for (gy in -2000..2000 step 480) {
                                    if (kotlin.math.abs(gx) < 300 && kotlin.math.abs(gy) < 300) continue
                                    if (Random.nextFloat() < 0.3f) continue
                                    val ox = gx.toFloat() + (Random.nextFloat() * 80f - 40f)
                                    val oy = gy.toFloat() + (Random.nextFloat() * 80f - 40f)
                                    if (sqrt((ox - px) * (ox - px) + (oy - py) * (oy - py)) > 200f) {
                                        val type = if (Random.nextFloat() < 0.25f) "pillar" else lavaWall
                                        battleObstacles.add(BattleObstacle(type, ox, oy, if (type == "pillar") 22f else 25f))
                                    }
                                }
                            }
                        }
                        3 -> {
                            val centers = listOf(Pair(-1100f, -1100f), Pair(1100f, -1100f), Pair(-1100f, 1100f), Pair(1100f, 1100f))
                            for (center in centers) {
                                val cx = center.first
                                val cy = center.second
                                for (w in -160..160 step 80) {
                                    if (kotlin.math.abs(w) < 40) continue
                                    battleObstacles.add(BattleObstacle(lavaWall, cx + w, cy - 160f, 25f))
                                    battleObstacles.add(BattleObstacle(lavaWall, cx + w, cy + 160f, 25f))
                                    battleObstacles.add(BattleObstacle(lavaWall, cx - 160f, cy + w, 25f))
                                    battleObstacles.add(BattleObstacle(lavaWall, cx + 160f, cy + w, 25f))
                                }
                            }
                        }
                        else -> {
                            val cx = px
                            val cy = py
                            for (i in 0 until 12) {
                                if (i % 3 == 0) continue
                                val angle = (i * 2 * Math.PI / 12).toFloat()
                                val ox = cx + cos(angle) * 580f
                                val oy = cy + sin(angle) * 580f
                                battleObstacles.add(BattleObstacle(lavaWall, ox, oy, 25f))
                            }
                            for (i in 0 until 6) {
                                val angle = (i * 2 * Math.PI / 6).toFloat()
                                val ox = cx + cos(angle) * 320f
                                val oy = cy + sin(angle) * 320f
                                battleObstacles.add(BattleObstacle("pillar", ox, oy, 22f))
                            }
                        }
                    }
                }

                MapTheme.ICE_TUNDRA -> {
                    val iceWall = "wall"
                    when (levelIdx) {
                        1 -> {
                            val centers = listOf(Pair(-1000f, -1000f), Pair(1000f, -1000f), Pair(-1000f, 1000f), Pair(1000f, 1000f))
                            for (center in centers) {
                                val cx = center.first
                                val cy = center.second
                                for (aIdx in 0 until 8) {
                                    val angle = (aIdx * 2 * Math.PI / 8).toFloat()
                                    val ox = cx + cos(angle) * 200f
                                    val oy = cy + sin(angle) * 200f
                                    battleObstacles.add(BattleObstacle("rocks", ox, oy, 24f))
                                }
                            }
                            for (i in -1500..1500 step 120) {
                                val xVal = i.toFloat()
                                if (kotlin.math.abs(xVal) < 400f) continue
                                battleObstacles.add(BattleObstacle(iceWall, xVal, 0f, 25f))
                            }
                        }
                        2 -> {
                            for (gx in -2000..2000 step 500) {
                                for (gy in -2000..2000 step 500) {
                                    if (kotlin.math.abs(gx) < 300 && kotlin.math.abs(gy) < 300) continue
                                    val ox = gx.toFloat() + (Random.nextFloat() * 120f - 60f)
                                    val oy = gy.toFloat() + (Random.nextFloat() * 120f - 60f)
                                    val type = if (Random.nextBoolean()) "rocks" else "pillar"
                                    battleObstacles.add(BattleObstacle(type, ox, oy, if (type == "rocks") 20f else 22f))
                                }
                            }
                        }
                        3 -> {
                            val centers = listOf(Pair(-1100f, -1100f), Pair(1100f, -1100f), Pair(-1100f, 1100f), Pair(1100f, 1100f))
                            for (center in centers) {
                                val cx = center.first
                                val cy = center.second
                                for (wy in -160..160 step 80) {
                                    battleObstacles.add(BattleObstacle(iceWall, cx - 180f, cy + wy, 25f))
                                    battleObstacles.add(BattleObstacle(iceWall, cx + 180f, cy + wy, 25f))
                                }
                            }
                        }
                        else -> {
                            val cx = px
                            val cy = py
                            for (i in 0 until 6) {
                                val angle = (i * 2 * Math.PI / 6).toFloat()
                                val ox = cx + cos(angle) * 550f
                                val oy = cy + sin(angle) * 550f
                                battleObstacles.add(BattleObstacle(iceWall, ox, oy, 25f))
                            }
                            for (i in 0 until 6) {
                                val angle = ((i + 0.5f) * 2 * Math.PI / 6).toFloat()
                                val ox = cx + cos(angle) * 300f
                                val oy = cy + sin(angle) * 300f
                                battleObstacles.add(BattleObstacle("pillar", ox, oy, 22f))
                            }
                        }
                    }
                }

                MapTheme.DARK_OBBLI, MapTheme.CASTLE_RUINS, MapTheme.ANCIENT_RUINS -> {
                    val stoneWall = "wall"
                    val gatePillar = "pillar"
                    when (levelIdx) {
                        1 -> {
                            for (xVal in -2200..2200 step 75) {
                                val xF = xVal.toFloat()
                                if (xF >= -320f && xF <= 320f) continue
                                if (sqrt((xF - px) * (xF - px) + (0f - py) * (0f - py)) > 130f) {
                                    battleObstacles.add(BattleObstacle(stoneWall, xF, 0f, 25f))
                                }
                            }
                            for (yVal in -2200..2200 step 75) {
                                val yF = yVal.toFloat()
                                if (yF >= -320f && yF <= 320f) continue
                                if (sqrt((0f - px) * (0f - px) + (yF - py) * (yF - py)) > 130f) {
                                    battleObstacles.add(BattleObstacle(stoneWall, 0f, yF, 25f))
                                }
                            }
                            for (pos in listOf(-320f, 320f)) {
                                battleObstacles.add(BattleObstacle(gatePillar, pos, 0f, 22f))
                                battleObstacles.add(BattleObstacle(gatePillar, 0f, pos, 22f))
                            }
                        }
                        2 -> {
                            for (gx in -2000..2000 step 400) {
                                for (gy in -2000..2000 step 400) {
                                    if (kotlin.math.abs(gx) < 300 && kotlin.math.abs(gy) < 300) continue
                                    if ((gx / 400) % 2 == 0 && (gy / 400) % 2 == 0) {
                                        battleObstacles.add(BattleObstacle(stoneWall, gx.toFloat(), gy.toFloat(), 25f))
                                    }
                                }
                            }
                        }
                        3 -> {
                            val centers = listOf(Pair(-1100f, -1100f), Pair(1100f, -1100f), Pair(-1100f, 1100f), Pair(1100f, 1100f))
                            for (center in centers) {
                                val cx = center.first
                                val cy = center.second
                                for (w in -150..150 step 75) {
                                    if (kotlin.math.abs(w) < 40) continue
                                    battleObstacles.add(BattleObstacle(stoneWall, cx + w, cy - 150f, 25f))
                                    battleObstacles.add(BattleObstacle(stoneWall, cx + w, cy + 150f, 25f))
                                    battleObstacles.add(BattleObstacle(stoneWall, cx - 150f, cy + w, 25f))
                                    battleObstacles.add(BattleObstacle(stoneWall, cx + 150f, cy + w, 25f))
                                }
                            }
                        }
                        else -> {
                            val cx = px
                            val cy = py
                            for (dx in listOf(-450f, 450f)) {
                                for (dy in -600..600 step 150) {
                                    battleObstacles.add(BattleObstacle(gatePillar, cx + dx, cy + dy.toFloat(), 22f))
                                }
                            }
                            for (i in 0 until 8) {
                                if (i % 2 == 1) continue
                                val angle = (i * 2 * Math.PI / 8).toFloat()
                                val ox = cx + cos(angle) * 700f
                                val oy = cy + sin(angle) * 700f
                                battleObstacles.add(BattleObstacle(stoneWall, ox, oy, 25f))
                            }
                        }
                    }
                }

                MapTheme.CRYSTAL_PALACE, MapTheme.MEK_LAB -> {
                    val laserWall = "wall_alt"
                    val powerCore = "pillar"
                    when (levelIdx) {
                        1 -> {
                            for (xVal in -2200..2200 step 100) {
                                val xF = xVal.toFloat()
                                if (xF >= -350f && xF <= 350f) continue
                                if (xVal % 400 == 0) {
                                    battleObstacles.add(BattleObstacle(laserWall, xF, 0f, 25f))
                                }
                            }
                            for (yVal in -2200..2200 step 100) {
                                val yF = yVal.toFloat()
                                if (yF >= -350f && yF <= 350f) continue
                                if (yVal % 400 == 0) {
                                    battleObstacles.add(BattleObstacle(laserWall, 0f, yF, 25f))
                                }
                            }
                        }
                        2 -> {
                            for (gx in -2000..2000 step 400) {
                                for (gy in -2000..2000 step 400) {
                                    if (kotlin.math.abs(gx) < 300 && kotlin.math.abs(gy) < 300) continue
                                    if ((gx + gy) % 800 == 0) {
                                        battleObstacles.add(BattleObstacle(powerCore, gx.toFloat(), gy.toFloat(), 22f))
                                    }
                                }
                            }
                        }
                        3 -> {
                            val centers = listOf(Pair(-1100f, -1100f), Pair(1100f, -1100f), Pair(-1100f, 1100f), Pair(1100f, 1100f))
                            for (center in centers) {
                                val cx = center.first
                                val cy = center.second
                                for (w in -150..150 step 75) {
                                    battleObstacles.add(BattleObstacle(laserWall, cx + w, cy - 150f, 25f))
                                    battleObstacles.add(BattleObstacle(laserWall, cx + w, cy + 150f, 25f))
                                }
                                battleObstacles.add(BattleObstacle(powerCore, cx, cy, 22f))
                            }
                        }
                        else -> {
                            val cx = px
                            val cy = py
                            for (i in 0 until 8) {
                                val angle = (i * 2 * Math.PI / 8).toFloat()
                                val ox = cx + cos(angle) * 380f
                                val oy = cy + sin(angle) * 380f
                                battleObstacles.add(BattleObstacle(powerCore, ox, oy, 22f))
                            }
                            for (i in 0 until 12) {
                                if (i % 3 == 0) continue
                                val angle = (i * 2 * Math.PI / 12).toFloat()
                                val ox = cx + cos(angle) * 650f
                                val oy = cy + sin(angle) * 650f
                                battleObstacles.add(BattleObstacle(laserWall, ox, oy, 25f))
                            }
                        }
                    }
                }

                MapTheme.ABYSS_VOID, MapTheme.COSMIC_CORRIDOR -> {
                    val voidWall = "wall"
                    val singularityObelisk = "pillar"
                    when (levelIdx) {
                        1 -> {
                            for (i in 0 until 24) {
                                val angle = (i * Math.PI / 12).toFloat()
                                val ox = cos(angle) * 1100f
                                val oy = sin(angle) * 1100f
                                if (sqrt((ox - px) * (ox - px) + (oy - py) * (oy - py)) > 150f) {
                                    val type = if (i % 6 == 0) singularityObelisk else voidWall
                                    battleObstacles.add(BattleObstacle(type, ox, oy, if (type == "pillar") 22f else 25f))
                                }
                            }
                            repeat(20) {
                                var ox: Float; var oy: Float; var dist: Float; var attempts = 0
                                do {
                                    ox = (Random.nextFloat() * 4000f) - 2000f
                                    oy = (Random.nextFloat() * 4000f) - 2000f
                                    dist = sqrt((ox - px) * (ox - px) + (oy - py) * (oy - py))
                                    attempts++
                                } while ((dist < 220f || isNearExistingObstacle(ox, oy, 130f)) && attempts < 80)
                                if (attempts < 80) {
                                    battleObstacles.add(BattleObstacle("rocks", ox, oy, 20f))
                                }
                            }
                        }
                        2 -> {
                            for (gx in -2000..2000 step 480) {
                                for (gy in -2000..2000 step 480) {
                                    if (kotlin.math.abs(gx) < 300 && kotlin.math.abs(gy) < 300) continue
                                    if (Random.nextFloat() < 0.25f) continue
                                    val ox = gx.toFloat() + (Random.nextFloat() * 100f - 50f)
                                    val oy = gy.toFloat() + (Random.nextFloat() * 100f - 50f)
                                    if (sqrt((ox - px) * (ox - px) + (oy - py) * (oy - py)) > 200f) {
                                        val type = if (Random.nextBoolean()) "rocks" else "pillar"
                                        battleObstacles.add(BattleObstacle(type, ox, oy, if (type == "rocks") 20f else 22f))
                                    }
                                }
                            }
                        }
                        3 -> {
                            val centers = listOf(Pair(-1100f, -1100f), Pair(1100f, -1100f), Pair(-1100f, 1100f), Pair(1100f, 1100f))
                            for (center in centers) {
                                val cx = center.first
                                val cy = center.second
                                for (a in 0 until 8) {
                                    if (a == 0 || a == 4) continue
                                    val ang = (a * 2 * Math.PI / 8).toFloat()
                                    val ox = cx + cos(ang) * 160f
                                    val oy = cy + sin(ang) * 160f
                                    battleObstacles.add(BattleObstacle(voidWall, ox, oy, 25f))
                                }
                                battleObstacles.add(BattleObstacle(singularityObelisk, cx, cy, 22f))
                            }
                        }
                        else -> {
                            val cx = px
                            val cy = py
                            for (i in 0 until 10) {
                                val distVal = 350f + i * 40f
                                val angle = (i * 0.45f).toFloat()
                                val ox = cx + cos(angle) * distVal
                                val oy = cy + sin(angle) * distVal
                                battleObstacles.add(BattleObstacle(voidWall, ox, oy, 25f))
                            }
                            for (i in 0 until 10) {
                                val distVal = 350f + i * 40f
                                val angle = (i * 0.45f + Math.PI).toFloat()
                                val ox = cx + cos(angle) * distVal
                                val oy = cy + sin(angle) * distVal
                                battleObstacles.add(BattleObstacle(voidWall, ox, oy, 25f))
                            }
                        }
                    }
                }

                MapTheme.SUNKEN_LAGOON, MapTheme.CLOUD_SPIRE -> {
                    val boundaryWall = "wall"
                    val supportColumn = "pillar"
                    when (levelIdx) {
                        1 -> {
                            for (xVal in -2200..2200 step 80) {
                                val xF = xVal.toFloat()
                                if (xF >= -350f && xF <= 350f) continue
                                if (sqrt((xF - px) * (xF - px) + (150f - py) * (150f - py)) > 130f) {
                                    battleObstacles.add(BattleObstacle(boundaryWall, xF, 150f, 25f))
                                }
                                if (sqrt((xF - px) * (xF - px) + (-150f - py) * (-150f - py)) > 130f) {
                                    battleObstacles.add(BattleObstacle(boundaryWall, xF, -150f, 25f))
                                }
                            }
                        }
                        2 -> {
                            for (gx in -2000..2000 step 480) {
                                for (gy in -2000..2000 step 480) {
                                    if (kotlin.math.abs(gx) < 300 && kotlin.math.abs(gy) < 300) continue
                                    val ox = gx.toFloat() + (Random.nextFloat() * 100f - 50f)
                                    val oy = gy.toFloat() + (Random.nextFloat() * 100f - 50f)
                                    if (sqrt((ox - px) * (ox - px) + (oy - py) * (oy - py)) > 200f) {
                                        val type = if (Random.nextBoolean()) boundaryWall else supportColumn
                                        battleObstacles.add(BattleObstacle(type, ox, oy, if (type == boundaryWall) 25f else 22f))
                                    }
                                }
                            }
                        }
                        3 -> {
                            val centers = listOf(Pair(-1000f, -1000f), Pair(1000f, -1000f), Pair(-1000f, 1000f), Pair(1000f, 1000f))
                            for (center in centers) {
                                val cx = center.first
                                val cy = center.second
                                for (i in 0 until 6) {
                                    val angle = (i * 2 * Math.PI / 6).toFloat()
                                    val ox = cx + cos(angle) * 150f
                                    val oy = cy + sin(angle) * 150f
                                    battleObstacles.add(BattleObstacle(supportColumn, ox, oy, 22f))
                                }
                            }
                        }
                        else -> {
                            val cx = px
                            val cy = py
                            for (i in 0 until 8) {
                                val angle = (i * 2 * Math.PI / 8).toFloat()
                                val ox = cx + cos(angle) * 420f
                                val oy = cy + sin(angle) * 420f
                                battleObstacles.add(BattleObstacle(supportColumn, ox, oy, 22f))
                            }
                            for (i in 0 until 12) {
                                if (i % 3 == 0) continue
                                val angle = (i * 2 * Math.PI / 12).toFloat()
                                val ox = cx + cos(angle) * 650f
                                val oy = cy + sin(angle) * 650f
                                battleObstacles.add(BattleObstacle(boundaryWall, ox, oy, 25f))
                            }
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
        ).mapNotNull { id -> EquipmentCatalog.findItem(id) }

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

        triggerLocationBanner(currentRunMapTheme.displayName.uppercase(), "Floor 1 | Let the Expedition Begin")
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

    fun nextId() = entityIdCounter++

    // --- High-Frequency Physics Calculations & Operations ---
    private fun updatePhysicsAndTicks() {
        GamePhysicsEngine.update(this)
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
        GamePhysicsEngine.selectLevelUpPassiveOption(this, option)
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
        GamePhysicsEngine.selectBranchUpgradePath(this, option)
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

    fun findClosestEnemy(): ActiveMonster? {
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
    fun spawnMonsterWave() {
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

    fun spawnBossWarning() {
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

    fun spawnFlashDamageFloatingText(txt: String, x: Float, y: Float, col: Color, isCrit: Boolean = false) {
        val rand = java.util.Random()
        val offsetX = (rand.nextFloat() * 24f) - 12f
        val offsetY = (rand.nextFloat() * 16f) - 8f
        floatingTexts.safeAdd(
            FloatingText(
                id = nextId(),
                text = txt,
                x = x + offsetX,
                y = y + offsetY,
                color = col,
                isCrit = isCrit
            )
        )
    }

    // --- Safe Save operations to SQLite Database ---
    fun triggerGameOver() {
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
                ).mapNotNull { id -> EquipmentCatalog.findItem(id) }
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

                // Update hero stats
                val statsMap = saved.parseHeroStats().toMutableMap()
                val heroKey = selectedHero.name
                val currentStats = statsMap[heroKey] ?: Triple(0, 0, 1)
                val newKills = currentStats.first + scorekills
                val newDeaths = currentStats.second + 1
                val newMaxMapLevel = maxOf(currentStats.third, runStageLevel)
                statsMap[heroKey] = Triple(newKills, newDeaths, newMaxMapLevel)
                val newStatsString = statsMap.map { "${it.key}:${it.value.first}:${it.value.second}:${it.value.third}" }.joinToString(",")

                repository.save(saved.copy(
                    gold = nextGold, 
                    highScore = nextScore,
                    activeBlessingRunsLeft = nextBlessingRunsLeft,
                    activeBlessingType = nextBlessingType,
                    maxLevelReached = nextMaxLevel,
                    hasActiveRun = false,
                    heroStatsString = newStatsString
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
                ).mapNotNull { id -> EquipmentCatalog.findItem(id) }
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

                // Update hero stats (no death on victory)
                val statsMap = saved.parseHeroStats().toMutableMap()
                val heroKey = selectedHero.name
                val currentStats = statsMap[heroKey] ?: Triple(0, 0, 1)
                val newKills = currentStats.first + scorekills
                val newDeaths = currentStats.second
                val newMaxMapLevel = maxOf(currentStats.third, runStageLevel)
                statsMap[heroKey] = Triple(newKills, newDeaths, newMaxMapLevel)
                val newStatsString = statsMap.map { "${it.key}:${it.value.first}:${it.value.second}:${it.value.third}" }.joinToString(",")

                repository.save(saved.copy(
                    gold = nextGold, 
                    highScore = nextScore,
                    activeBlessingRunsLeft = nextBlessingRunsLeft,
                    activeBlessingType = nextBlessingType,
                    maxLevelReached = nextMaxLevel,
                    hasActiveRun = false,
                    heroStatsString = newStatsString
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
        CoopSimulator.selectLobby(this, lobby)
    }

    fun hostLobby(name: String) {
        CoopSimulator.hostLobby(this, name)
    }

    fun sendChatMessage(msg: String) {
        CoopSimulator.sendChatMessage(this, msg)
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
    

    // --- Black Market Engine Actions ---
    fun purchaseEquipmentItem(itemId: String) {
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val pStore = repository.getSaveStateSingle(slotId) ?: return@withLock
                val cleanId = itemId.removeSuffix("_forged")
                val item = EquipmentCatalog.items.find { it.id == cleanId } ?: return@withLock
                
                val isForged = itemId.endsWith("_forged")
                val actualCost = if (isForged) {
                    (item.cost * 1.5f).toInt()
                } else {
                    (item.cost * 0.75f).toInt()
                }
                
                if (pStore.gold >= actualCost) {
                    val alreadyBought = pStore.purchasedItemIds.split(",").map { it.trim() }.toSet()
                    if (!alreadyBought.contains(itemId)) {
                        val newGold = pStore.gold - actualCost
                        val updatedBought = (alreadyBought + itemId).filter { it.isNotEmpty() }.joinToString(",")
                        val updated = pStore.copy(gold = newGold, purchasedItemIds = updatedBought)
                        repository.save(updated)
                        viewModelScope.launch(Dispatchers.Main) {
                            saveState.value = updated
                        }
                    }
                }
            }
        }
    }

    fun purchaseMysteryChest(item: EquipmentItem, cost: Int = 500) {
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val pStore = repository.getSaveStateSingle(slotId) ?: return@withLock
                if (pStore.gold >= cost) {
                    val alreadyBought = pStore.purchasedItemIds.split(",").map { it.trim() }.toSet()
                    if (!alreadyBought.contains(item.id)) {
                        val newGold = pStore.gold - cost
                        val updatedBought = (alreadyBought + item.id).filter { it.isNotEmpty() }.joinToString(",")
                        val updated = pStore.copy(gold = newGold, purchasedItemIds = updatedBought)
                        repository.save(updated)
                        viewModelScope.launch(Dispatchers.Main) {
                            saveState.value = updated
                        }
                    }
                }
            }
        }
    }

    fun equipEquipmentItem(itemId: String) {
        val slotId = currentSlotId
        val item = EquipmentCatalog.findItem(itemId) ?: return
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
        val item = EquipmentCatalog.findItem(itemId) ?: return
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

    private fun getBossForTheme(theme: MapTheme, stage: Int): MonsterType {
        val tier = ((stage - 1) % 5) + 1
        return when (theme) {
            MapTheme.FOREST -> when (tier) {
                1 -> MonsterType.FOREST_B1
                2 -> MonsterType.FOREST_B2
                3 -> MonsterType.FOREST_B3
                4 -> MonsterType.FOREST_B4
                else -> MonsterType.FOREST_B5
            }
            MapTheme.VOLCANIC -> when (tier) {
                1 -> MonsterType.VOLCANIC_B1
                2 -> MonsterType.VOLCANIC_B2
                3 -> MonsterType.VOLCANIC_B3
                4 -> MonsterType.VOLCANIC_B4
                else -> MonsterType.VOLCANIC_B5
            }
            MapTheme.ICE_TUNDRA -> when (tier) {
                1 -> MonsterType.ICE_B1
                2 -> MonsterType.ICE_B2
                3 -> MonsterType.ICE_B3
                4 -> MonsterType.ICE_B4
                else -> MonsterType.ICE_B5
            }
            MapTheme.ACID_SWAMP -> when (tier) {
                1 -> MonsterType.ACID_B1
                2 -> MonsterType.ACID_B2
                3 -> MonsterType.ACID_B3
                4 -> MonsterType.ACID_B4
                else -> MonsterType.ACID_B5
            }
            MapTheme.DARK_OBBLI -> when (tier) {
                1 -> MonsterType.TEMPLE_B1
                2 -> MonsterType.TEMPLE_B2
                3 -> MonsterType.TEMPLE_B3
                4 -> MonsterType.TEMPLE_B4
                else -> MonsterType.TEMPLE_B5
            }
            MapTheme.CASTLE_RUINS -> when (tier) {
                1 -> MonsterType.CASTLE_B1
                2 -> MonsterType.CASTLE_B2
                3 -> MonsterType.CASTLE_B3
                4 -> MonsterType.CASTLE_B4
                else -> MonsterType.CASTLE_B5
            }
            MapTheme.DEEP_JUNGLE -> when (tier) {
                1 -> MonsterType.JUNGLE_B1
                2 -> MonsterType.JUNGLE_B2
                3 -> MonsterType.JUNGLE_B3
                4 -> MonsterType.JUNGLE_B4
                else -> MonsterType.JUNGLE_B5
            }
            MapTheme.ANCIENT_RUINS -> when (tier) {
                1 -> MonsterType.ANCIENT_B1
                2 -> MonsterType.ANCIENT_B2
                3 -> MonsterType.ANCIENT_B3
                4 -> MonsterType.ANCIENT_B4
                else -> MonsterType.ANCIENT_B5
            }
            MapTheme.CRYSTAL_PALACE -> when (tier) {
                1 -> MonsterType.CRYSTAL_B1
                2 -> MonsterType.CRYSTAL_B2
                3 -> MonsterType.CRYSTAL_B3
                4 -> MonsterType.CRYSTAL_B4
                else -> MonsterType.CRYSTAL_B5
            }
            MapTheme.ABYSS_VOID -> when (tier) {
                1 -> MonsterType.ABYSS_B1
                2 -> MonsterType.ABYSS_B2
                3 -> MonsterType.ABYSS_B3
                4 -> MonsterType.ABYSS_B4
                else -> MonsterType.ABYSS_B5
            }
            MapTheme.SUNKEN_LAGOON -> when (tier) {
                1 -> MonsterType.LAGOON_B1
                2 -> MonsterType.LAGOON_B2
                3 -> MonsterType.LAGOON_B3
                4 -> MonsterType.LAGOON_B4
                else -> MonsterType.LAGOON_B5
            }
            MapTheme.CLOUD_SPIRE -> when (tier) {
                1 -> MonsterType.SPIRE_B1
                2 -> MonsterType.SPIRE_B2
                3 -> MonsterType.SPIRE_B3
                4 -> MonsterType.SPIRE_B4
                else -> MonsterType.SPIRE_B5
            }
            MapTheme.SHADOW_FEN -> when (tier) {
                1 -> MonsterType.FEN_B1
                2 -> MonsterType.FEN_B2
                3 -> MonsterType.FEN_B3
                4 -> MonsterType.FEN_B4
                else -> MonsterType.FEN_B5
            }
            MapTheme.MEK_LAB -> when (tier) {
                1 -> MonsterType.MEK_B1
                2 -> MonsterType.MEK_B2
                3 -> MonsterType.MEK_B3
                4 -> MonsterType.MEK_B4
                else -> MonsterType.MEK_B5
            }
            MapTheme.COSMIC_CORRIDOR -> when (tier) {
                1 -> MonsterType.COSMIC_B1
                2 -> MonsterType.COSMIC_B2
                3 -> MonsterType.COSMIC_B3
                4 -> MonsterType.COSMIC_B4
                else -> MonsterType.COSMIC_B5
            }
            else -> when (tier) {
                1 -> MonsterType.FOREST_B1
                2 -> MonsterType.FOREST_B2
                3 -> MonsterType.FOREST_B3
                4 -> MonsterType.FOREST_B4
                else -> MonsterType.FOREST_B5
            }
        }
    }

    fun spawnStageBossEncounter() {
        val bossType = getBossForTheme(currentRunMapTheme, runStageLevel)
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
        if (showCinematicIntro && screenState == ScreenState.MainMenu) {
            stopAllAudio()
            return
        }
        val hasBoss = synchronized(activeMonsters) {
            activeMonsters.any { isBossType(it.monsterType) }
        }
        audioManager.triggerAudioRefresh(screenState, currentMapTheme, runStageLevel, hasBoss)
    }

    override fun onCleared() {
        super.onCleared()
        stopAllAudio()
    }

    
    // --- HERO TALENTS & ULTIMATE ENGINE ---
    var screenshakeX by mutableStateOf(0f)
    var screenshakeY by mutableStateOf(0f)
    var screenshakeIntensity by mutableStateOf(0f)

    var ultimateCooldownTicks by mutableStateOf(0L)
    var ultimateActiveDurationTicks by mutableStateOf(0L)
    var activeUltimateHero by mutableStateOf<HeroType?>(null)
    var activeUltimateLevel by mutableStateOf(1)
    
    // Invincibility shield for Ezekiel Ultimate
    var isEzekielInvincible by mutableStateOf(false)
    // Sanctuary coordinates for Onnel Ultimate
    var onnelSanctuaryX by mutableStateOf(0f)
    var onnelSanctuaryY by mutableStateOf(0f)

    fun getHeroLevel(hero: HeroType): Int {
        val s = saveState.value ?: return 1
        return s.parseHeroLevels()[hero.name]?.first ?: 1
    }

    fun getHeroExp(hero: HeroType): Int {
        val s = saveState.value ?: return 0
        return s.parseHeroLevels()[hero.name]?.second ?: 0
    }

    fun getHeroElementLevel(hero: HeroType): Int {
        val s = saveState.value ?: return 1
        return s.parseHeroElementAffinities()[hero.name] ?: 1
    }

    fun getHeroElementMultiplier(hero: HeroType, element: DamageElement): Float {
        val s = saveState.value ?: return 1.0f
        val base = if (hero.primaryElement == element) 1.25f else 1.00f
        val level = getHeroElementLevel(hero)
        val levelBonus = (level - 1) * 0.025f // +2.5% per level, up to level 50 (+125% bonus)
        val level10Bonus = if (level >= 10 && hero.primaryElement == element) 0.15f else 0.0f
        val level50Bonus = if (level >= 50 && hero.primaryElement == element) 0.35f else 0.0f
        
        // Items imbuement bonus
        val imbuements = s.parseItemImbuements()
        val equippedIds = listOf(
            s.equippedWeapon,
            s.equippedArmor,
            s.equippedHeadgear,
            s.equippedGauntlets,
            s.equippedBoots,
            s.equippedAccessory
        ).filter { it.isNotEmpty() }
        
        var imbuementBonus = 0f
        equippedIds.forEach { id ->
            if (imbuements[id] == element) {
                imbuementBonus += 0.15f // +15% per matching imbued item
            }
        }
        
        return base + levelBonus + level10Bonus + level50Bonus + imbuementBonus
    }

    fun getItemElement(itemId: String): DamageElement {
        val s = saveState.value ?: return DamageElement.PHYSICAL
        val imbuements = s.parseItemImbuements()
        val imbued = imbuements[itemId]
        if (imbued != null) return imbued
        val item = EquipmentCatalog.findItem(itemId)
        return item?.element ?: DamageElement.PHYSICAL
    }

    fun upgradeElementAffinity(hero: HeroType) {
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val current = repository.getSaveStateSingle(slotId) ?: SaveState(id = slotId)
                val affinities = current.parseHeroElementAffinities().toMutableMap()
                val currentLvl = affinities[hero.name] ?: 1
                if (currentLvl >= 50) return@withLock
                val cost = currentLvl * 150
                if (current.gold >= cost) {
                    affinities[hero.name] = currentLvl + 1
                    val newString = affinities.map { "${it.key}:${it.value}" }.joinToString(",")
                    val updated = current.copy(
                        gold = current.gold - cost,
                        heroElementAffinitiesString = newString
                    )
                    repository.save(updated)
                    viewModelScope.launch(Dispatchers.Main) {
                        saveState.value = updated
                        playSynthSfx("levelup")
                        spawnFlashDamageFloatingText("✨ AFFINITY LEVEL UP! Level ${currentLvl + 1} ⭐", playerX, playerY - 110f, Color(0xFFFFD700))
                    }
                }
            }
        }
    }

    fun imbueItemWithElement(itemId: String, element: DamageElement) {
        val slotId = currentSlotId
        viewModelScope.launch {
            saveStateMutex.withLock {
                val current = repository.getSaveStateSingle(slotId) ?: SaveState(id = slotId)
                val cost = 500
                if (current.gold >= cost) {
                    val imbuements = current.parseItemImbuements().toMutableMap()
                    imbuements[itemId] = element
                    val newString = imbuements.map { "${it.key}:${it.value.name}" }.joinToString(",")
                    val updated = current.copy(
                        gold = current.gold - cost,
                        itemImbuementsString = newString
                    )
                    repository.save(updated)
                    viewModelScope.launch(Dispatchers.Main) {
                        saveState.value = updated
                        playSynthSfx("zap")
                        val item = EquipmentCatalog.findItem(itemId)
                        spawnFlashDamageFloatingText("🔥 IMBUED: ${item?.name ?: itemId} with ${element.name}!", playerX, playerY - 110f, Color(element.colorHex))
                    }
                }
            }
        }
    }

    fun getPetLevel(companion: CompanionType): Int {
        val s = saveState.value ?: return 1
        return s.parsePetLevels()[companion.name]?.first ?: 1
    }

    fun getPetExp(companion: CompanionType): Int {
        val s = saveState.value ?: return 0
        return s.parsePetLevels()[companion.name]?.second ?: 0
    }

    fun getCompanionDamageAmplification(m: ActiveMonster): Float {
        val owlLvl = if (selectedCompanion == CompanionType.SHADOW_OWL) getPetLevel(CompanionType.SHADOW_OWL) else 0
        if (owlLvl > 0) {
            val dx = m.x - playerX
            val dy = m.y - playerY
            if (dx * dx + dy * dy < 200f * 200f) {
                // Amplify damage by +20% + 5% per level (simulates armor reduction!)
                return 1.20f + (owlLvl - 1) * 0.05f
            }
        }
        return 1.0f
    }

    fun getBaseUltimateCooldownTicks(hero: HeroType): Long {
        return when (hero) {
            HeroType.AZRIN -> 900L   // 15s
            HeroType.AZRAEL -> 1320L // 22s
            HeroType.EZEKIEL -> 1080L // 18s
            HeroType.RAPHAEL -> 1200L // 20s
            HeroType.AZAZEL -> 1500L // 25s
            HeroType.ONNEL -> 1440L  // 24s
            HeroType.GREGGY -> 1200L // 20s
            HeroType.ALJAY -> 1800L  // 30s
        }
    }

    fun getUltimateDurationTicks(hero: HeroType): Long {
        return when (hero) {
            HeroType.AZRIN -> 30L   // 0.5s
            HeroType.AZRAEL -> 120L // 2.0s
            HeroType.EZEKIEL -> 240L // 4.0s
            HeroType.RAPHAEL -> 60L  // 1.0s
            HeroType.AZAZEL -> 150L // 2.5s
            HeroType.ONNEL -> 360L  // 6.0s
            HeroType.GREGGY -> 480L // 8.0s
            HeroType.ALJAY -> 60L   // 1.0s
        }
    }

    fun getExpNeededForHeroLevel(level: Int): Int {
        return when (level) {
            1 -> 2
            2 -> 4
            3 -> 6
            4 -> 8
            else -> 10
        }
    }

    fun getExpNeededForPetLevel(level: Int): Int {
        return when (level) {
            1 -> 2
            2 -> 4
            3 -> 6
            4 -> 8
            else -> 10
        }
    }

    fun getUltimateName(hero: HeroType): String {
        return when (hero) {
            HeroType.AZRIN -> "Spectrum Arrow Rage"
            HeroType.AZRAEL -> "Dark Apocalypse Eruption"
            HeroType.EZEKIEL -> "Heavenly Hammer Wrath"
            HeroType.RAPHAEL -> "Solar Eclipse Flash"
            HeroType.AZAZEL -> "Singularity Gravity Nova"
            HeroType.ONNEL -> "Divine Runic Sanctuary"
            HeroType.GREGGY -> "Vanguard War Horn"
            HeroType.ALJAY -> "Supreme Raikiri Slash"
        }
    }

    fun getUltimateDescription(hero: HeroType): String {
        return when (hero) {
            HeroType.AZRIN -> "Fires a giant piercing spectrum arrow that deals massive damage to all enemies in its path."
            HeroType.AZRAEL -> "Triggers a violent dark apocalypse eruption, creating a ring of dark fire around the player."
            HeroType.EZEKIEL -> "Gains complete invincibility and summons orbiting giant hammers of holy wrath."
            HeroType.RAPHAEL -> "Unleashes a sudden solar flash that instantly burns and blinds all screenspace enemies."
            HeroType.AZAZEL -> "Creates a gravity singularity vortex that pulls enemies towards its center while dealing continuous damage."
            HeroType.ONNEL -> "Deploys a divine runic sanctuary that periodically heals allies and deals holy damage to enemies."
            HeroType.GREGGY -> "Blows the vanguard war horn, boosting allies' speed and damage while summoning footmen."
            HeroType.ALJAY -> "Performs a supreme lightning raikiri slash, executing a high-speed dash that kills everything."
        }
    }

    fun triggerUltimate() {
        val currentLvl = getHeroLevel(selectedHero)
        ultimateCooldownTicks = getBaseUltimateCooldownTicks(selectedHero)
        ultimateActiveDurationTicks = getUltimateDurationTicks(selectedHero)
        activeUltimateHero = selectedHero
        activeUltimateLevel = currentLvl
        playSynthSfx("levelup") // announce ultimate activation sfx!
        
        when (selectedHero) {
            HeroType.AZRIN -> {
                val angle = if (isFacingLeft) Math.PI.toFloat() else 0f
                val baseDmg = 120f + currentLvl * 50f
                synchronized(activeProjectiles) {
                    activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = nextId(),
                            originX = playerX,
                            originY = playerY,
                            x = playerX,
                            y = playerY,
                            vx = cos(angle) * 14f,
                            vy = sin(angle) * 14f,
                            lifeSpanSec = 2.5f,
                            damage = baseDmg,
                            radius = 32f,
                            penetrates = true,
                            sourceAbilityId = "ultimate_azrin",
                            graphicType = 0,
                            damageElement = DamageElement.PHYSICAL
                        )
                    )
                }
            }
            HeroType.AZRAEL -> {
                // Dark Apocalypse Eruption instant screenshake
            }
            HeroType.EZEKIEL -> {
                isEzekielInvincible = true
            }
            HeroType.RAPHAEL -> {
                // Solar Eclipse Flash - burn all active enemies on screen instantly!
                synchronized(activeMonsters) {
                    activeMonsters.forEach { m ->
                        val baseDmg = 80f + currentLvl * 30f
                        dealUltimateDamage(m, baseDmg, DamageElement.LIGHT)
                    }
                }
            }
            HeroType.AZAZEL -> {
                // Singularity Gravity Nova
            }
            HeroType.ONNEL -> {
                onnelSanctuaryX = playerX
                onnelSanctuaryY = playerY
            }
            HeroType.GREGGY -> {
                // Vanguard War Horn summons 3 footmen
                synchronized(summonedFootmen) {
                    repeat(3) { i ->
                        summonedFootmen.safeAdd(
                            SummonedFootman(
                                id = nextId(),
                                x = playerX + (i - 1) * 35f,
                                y = playerY + 25f,
                                currentHp = 80f + currentLvl * 25f,
                                maxHp = 80f + currentLvl * 25f
                            )
                        )
                    }
                }
            }
            HeroType.ALJAY -> {
                // Supreme Raikiri Slash
            }
        }

        screenshakeIntensity = when (selectedHero) {
            HeroType.ALJAY -> 45f
            HeroType.AZRAEL -> 40f
            HeroType.AZAZEL -> 35f
            else -> 28f
        }
    }

    fun updateActiveUltimateTick() {
        val currentLvl = activeUltimateLevel
        when (activeUltimateHero) {
            HeroType.AZRIN -> {
                // Azrin ultimate is a single arrow launch, no periodic tick needed
            }
            HeroType.AZRAEL -> {
                if (ultimateActiveDurationTicks % 15 == 0L) {
                    // Periodic dark eruption waves
                    synchronized(activeMonsters) {
                        activeMonsters.forEach { m ->
                            val dx = m.x - playerX
                            val dy = m.y - playerY
                            if (dx * dx + dy * dy < 250f * 250f) {
                                dealUltimateDamage(m, 25f + currentLvl * 8f, DamageElement.DARK)
                            }
                        }
                    }
                }
            }
            HeroType.RAPHAEL -> {
                // Raphael ultimate is instant flash
            }
            HeroType.AZAZEL -> {
                // Gravity singularity pull
                synchronized(activeMonsters) {
                    activeMonsters.forEach { m ->
                        val dx = m.x - playerX
                        val dy = m.y - playerY
                        val distSq = dx * dx + dy * dy
                        if (distSq < 300f * 300f) {
                            val dist = sqrt(distSq)
                            if (dist > 10f) {
                                m.x -= (dx / dist) * 4.5f
                                m.y -= (dy / dist) * 4.5f
                            }
                            if (gameTimeTicks % 12 == 0L) {
                                dealUltimateDamage(m, 12f + currentLvl * 4f, DamageElement.DARK)
                            }
                        }
                    }
                }
            }
            HeroType.ONNEL -> {
                val dx = playerX - onnelSanctuaryX
                val dy = playerY - onnelSanctuaryY
                if (dx * dx + dy * dy < 200f * 200f) {
                    playerHp = (playerHp + playerMaxHp * 0.005f).coerceAtMost(playerMaxHp)
                }
                
                synchronized(activeMonsters) {
                    activeMonsters.forEach { m ->
                        val mdx = m.x - onnelSanctuaryX
                        val mdy = m.y - onnelSanctuaryY
                        if (mdx * mdx + mdy * mdy < 200f * 200f) {
                            if (gameTimeTicks % 15 == 0L) {
                                dealUltimateDamage(m, 15f + currentLvl * 5f, DamageElement.LIGHT)
                            }
                            m.x -= (m.x - playerX) * 0.03f
                        }
                    }
                }
            }
            else -> {}
        }
        
        if (ultimateActiveDurationTicks == 0L) {
            isEzekielInvincible = false
            activeUltimateHero = null
        }
    }

    fun awardBossExp() {
        val slotId = currentSlotId
        val hero = selectedHero
        val pet = selectedCompanion
        viewModelScope.launch {
            saveStateMutex.withLock {
                val current = repository.getSaveStateSingle(slotId) ?: SaveState(id = slotId)
                
                // 1. Hero EXP Award
                val levelsMap = current.parseHeroLevels().toMutableMap()
                val currentPair = levelsMap[hero.name] ?: Pair(1, 0)
                var lvl = currentPair.first
                var exp = currentPair.second + 1
                
                val expNeeded = getExpNeededForHeroLevel(lvl)
                var leveledUp = false
                if (exp >= expNeeded) {
                    exp -= expNeeded
                    lvl++
                    leveledUp = true
                }
                levelsMap[hero.name] = Pair(lvl, exp)
                val newString = levelsMap.map { "${it.key}:${it.value.first}:${it.value.second}" }.joinToString(",")
                
                // 2. Pet EXP Award
                val petLevelsMap = current.parsePetLevels().toMutableMap()
                val petPair = petLevelsMap[pet.name] ?: Pair(1, 0)
                var petLvl = petPair.first
                var petExp = petPair.second + 1
                
                val petExpNeeded = getExpNeededForPetLevel(petLvl)
                var petLeveledUp = false
                if (petExp >= petExpNeeded) {
                    petExp -= petExpNeeded
                    petLvl++
                    petLeveledUp = true
                }
                petLevelsMap[pet.name] = Pair(petLvl, petExp)
                val newPetString = petLevelsMap.map { "${it.key}:${it.value.first}:${it.value.second}" }.joinToString(",")
                
                val updated = current.copy(heroLevelsString = newString, petLevelsString = newPetString)
                repository.save(updated)
                saveState.value = updated
                
                viewModelScope.launch(Dispatchers.Main) {
                    spawnFlashDamageFloatingText("💀 BOSS SLAIN: +1 HERO/PET EXP!", playerX, playerY - 80f, Color(0xFF00FFB3))
                    if (leveledUp) {
                        spawnFlashDamageFloatingText("⭐ HERO LEVEL UP! Level $lvl ⭐", playerX, playerY - 110f, Color(0xFFFFD700))
                        screenshakeIntensity = 45f
                    }
                    if (petLeveledUp) {
                        spawnFlashDamageFloatingText("🐾 PET LEVEL UP! Level $petLvl ⭐", playerX, playerY - 140f, Color(0xFF81C784))
                        screenshakeIntensity = 45f
                    }
                }
            }
        }
    }

    fun dealUltimateDamage(m: ActiveMonster, dmg: Float, element: DamageElement) {
        val elementMult = DamageSystem.getMultiplier(element, m.monsterType.armorType)
        val heroElemMult = getHeroElementMultiplier(selectedHero, element)
        val finalDmg = dmg * elementMult * currentMight * heroElemMult
        m.currentHp -= finalDmg
        
        val emoji = when (element) {
            DamageElement.PHYSICAL -> "⚔️ "
            DamageElement.FIRE -> "🔥 "
            DamageElement.ICE -> "❄️ "
            DamageElement.LIGHTNING -> "⚡ "
            DamageElement.WATER -> "💧 "
            DamageElement.WIND -> "🌪️ "
            DamageElement.EARTH -> "⛰️ "
            DamageElement.LIGHT -> "✨ "
            DamageElement.DARK -> "🔮 "
            DamageElement.POISON -> "🧪 "
        }
        val dmgColor = Color(element.colorHex)
        spawnFlashDamageFloatingText("$emoji${finalDmg.toInt()}", m.x, m.y - 15f, dmgColor)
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

// --- Top-Level List Extensions ---
fun <T> MutableList<T>.safeAdd(element: T) {
    synchronized(this) {
        this.add(element)
    }
}

fun <T> MutableList<T>.safeAddAll(elements: Collection<T>) {
    synchronized(this) {
        this.addAll(elements)
    }
}

fun <T> MutableList<T>.safeClear() {
    synchronized(this) {
        this.clear()
    }
}

fun SaveState.parseHeroLevels(): Map<String, Pair<Int, Int>> {
    val map = mutableMapOf<String, Pair<Int, Int>>()
    val s = this.heroLevelsString.takeIf { it.isNotEmpty() } ?: "AZRIN:1:0,AZRAEL:1:0,EZEKIEL:1:0,RAPHAEL:1:0,AZAZEL:1:0,ONNEL:1:0,GREGGY:1:0,ALJAY:1:0"
    s.split(",").forEach { part ->
        val tokens = part.split(":")
        if (tokens.size == 3) {
            val heroName = tokens[0]
            val lvl = tokens[1].toIntOrNull() ?: 1
            val exp = tokens[2].toIntOrNull() ?: 0
            map[heroName] = Pair(lvl, exp)
        }
    }
    return map
}

fun SaveState.parsePetLevels(): Map<String, Pair<Int, Int>> {
    val map = mutableMapOf<String, Pair<Int, Int>>()
    val s = this.petLevelsString.takeIf { it.isNotEmpty() } ?: "GRIMMY:1:0,GOLEM:1:0,FENIX:1:0,PIXIE:1:0,PANDA:1:0,DRAGONET:1:0,FROSTY:1:0,VOID_NEKO:1:0,CYBER_PUP:1:0,GOLD_PIGGY:1:0,GOOPY:1:0,SHADOW_OWL:1:0"
    s.split(",").forEach { part ->
        val tokens = part.split(":")
        if (tokens.size == 3) {
            val petName = tokens[0]
            val lvl = tokens[1].toIntOrNull() ?: 1
            val exp = tokens[2].toIntOrNull() ?: 0
            map[petName] = Pair(lvl, exp)
        }
    }
    return map
}
