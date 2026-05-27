package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "save_state")
data class SaveState(
    @PrimaryKey val id: Int = 1,
    val isInitialized: Boolean = false,
    val gold: Int = 0,
    val highScore: Int = 0,
    val statHP: Int = 0,
    val statMp: Int = 0,
    val statMovespeed: Int = 0,
    val statAttackSpeed: Int = 0,
    val statStrength: Int = 0,
    val statAgility: Int = 0,
    val statIntelligence: Int = 0,
    val statWisdom: Int = 0,
    val statLuck: Int = 0,
    val statDexterity: Int = 0,
    val unlockedPaladin: Boolean = false, // Ezekiel
    val unlockedCleric: Boolean = false,  // Raphael
    val unlockedFenix: Boolean = false,   // Fenix companion
    val unlockedPixie: Boolean = false,    // Pixie companion
    val maxLevelReached: Int = 1,
    val unlockedAzazel: Boolean = false,
    val unlockedOnnel: Boolean = false,
    val unlockedGreggy: Boolean = false,
    val unlockedAljay: Boolean = false,
    val unlockedPet5: Boolean = false, // Panda
    val unlockedPet6: Boolean = false, // Dragonet
    val unlockedPet7: Boolean = false, // Frosty
    
    // TOWN UPGRADES AND PASSIVES
    val townLevel: Int = 1,
    val townStrengthObeliskLevel: Int = 0,
    val townGoldMarketLevel: Int = 0,
    val townChronoSpireLevel: Int = 0,
    val townGuardTowerLevel: Int = 0,
    val townAuraObeliskLevel: Int = 0,
    
    // TOWN CUSTOMIZATION & CHALLENGES
    val townSkin: String = "default",
    val portalTormentLevel: Int = 0,
    val activeBlessingType: String = "",
    val activeBlessingRunsLeft: Int = 0,
    val placedDecorations: String = "",

    val encounteredMonsters: String = "BAT",
    val encounteredAbilities: String = "arrow_storm,might",
    val encounteredCompanions: String = "GRIMMY",
    val encounteredHeroes: String = "AZRIN,AZRAEL",
    
    // BLACK MARKET EQUIPMENT PERSISTENCE
    val purchasedItemIds: String = "",
    val equippedWeapon: String = "",
    val equippedArmor: String = "",
    val equippedHeadgear: String = "",
    val equippedGauntlets: String = "",
    val equippedBoots: String = "",
    val equippedAccessory: String = "",

    // CURRENT ACTIVE RUN SAVESTATE PERSISTENCE
    val hasActiveRun: Boolean = false,
    val runHero: String = "AZRIN",
    val runCompanion: String = "GRIMMY",
    val runMapTheme: String = "FOREST",
    val runStageLevel: Int = 1,
    val runHp: Float = 100f,
    val runMaxHp: Float = 100f,
    val runLevel: Int = 1,
    val runXp: Int = 0,
    val runXpNeeded: Int = 100,
    val runCoins: Int = 0,
    val runKills: Int = 0,
    val runTicks: Long = 0L,
    val runStageTicks: Long = 0L,
    val runAbilities: String = "",   // Format: "id:level,id:level"
    val runPassives: String = "",     // Format: "id:level,id:level"
    val runShowPortals: Boolean = false,
    val runBossSpawned: Boolean = false
)
