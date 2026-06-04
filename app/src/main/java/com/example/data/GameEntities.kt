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
    val unlockedPet8: Boolean = false, // Void Neko
    val unlockedPet9: Boolean = false, // Cyber Hound
    val unlockedPet10: Boolean = false, // King Piggy
    val unlockedPet11: Boolean = false, // Neon Goopy
    val unlockedPet12: Boolean = false, // Shadow Owl
    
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
    val runBossSpawned: Boolean = false,
    val heroLevelsString: String = "AZRIN:1:0,AZRAEL:1:0,EZEKIEL:1:0,RAPHAEL:1:0,AZAZEL:1:0,ONNEL:1:0,GREGGY:1:0,ALJAY:1:0",
    val petLevelsString: String = "GRIMMY:1:0,GOLEM:1:0,FENIX:1:0,PIXIE:1:0,PANDA:1:0,DRAGONET:1:0,FROSTY:1:0,VOID_NEKO:1:0,CYBER_PUP:1:0,GOLD_PIGGY:1:0,GOOPY:1:0,SHADOW_OWL:1:0",
    val heroElementAffinitiesString: String = "AZRIN:1,AZRAEL:1,EZEKIEL:1,RAPHAEL:1,AZAZEL:1,ONNEL:1,GREGGY:1,ALJAY:1",
    val itemImbuementsString: String = "",
    val heroStatsString: String = "AZRIN:0:0:1,AZRAEL:0:0:1,EZEKIEL:0:0:1,RAPHAEL:0:0:1,AZAZEL:0:0:1,ONNEL:0:0:1,GREGGY:0:0:1,ALJAY:0:0:1"
)

fun SaveState.parseHeroStats(): Map<String, Triple<Int, Int, Int>> {
    val map = mutableMapOf<String, Triple<Int, Int, Int>>()
    val s = this.heroStatsString.takeIf { it.isNotEmpty() } ?: "AZRIN:0:0:1,AZRAEL:0:0:1,EZEKIEL:0:0:1,RAPHAEL:0:0:1,AZAZEL:0:0:1,ONNEL:0:0:1,GREGGY:0:0:1,ALJAY:0:0:1"
    s.split(",").forEach { part ->
        val tokens = part.split(":")
        if (tokens.size == 4) {
            val heroName = tokens[0]
            val kills = tokens[1].toIntOrNull() ?: 0
            val deaths = tokens[2].toIntOrNull() ?: 0
            val mapLevel = tokens[3].toIntOrNull() ?: 1
            map[heroName] = Triple(kills, deaths, mapLevel)
        }
    }
    return map
}

fun SaveState.parseHeroElementAffinities(): Map<String, Int> {
    val map = mutableMapOf<String, Int>()
    val s = this.heroElementAffinitiesString.takeIf { it.isNotEmpty() } ?: "AZRIN:1,AZRAEL:1,EZEKIEL:1,RAPHAEL:1,AZAZEL:1,ONNEL:1,GREGGY:1,ALJAY:1"
    s.split(",").forEach { part ->
        val tokens = part.split(":")
        if (tokens.size == 2) {
            val heroName = tokens[0]
            val lvl = tokens[1].toIntOrNull() ?: 1
            map[heroName] = lvl
        }
    }
    return map
}

fun SaveState.parseItemImbuements(): Map<String, com.example.model.DamageElement> {
    val map = mutableMapOf<String, com.example.model.DamageElement>()
    val s = this.itemImbuementsString.takeIf { it.isNotEmpty() } ?: ""
    if (s.isEmpty()) return map
    s.split(",").forEach { part ->
        val tokens = part.split(":")
        if (tokens.size == 2) {
            val itemId = tokens[0]
            val elemName = tokens[1]
            val elem = com.example.model.DamageElement.values().find { it.name == elemName }
            if (elem != null) {
                map[itemId] = elem
            }
        }
    }
    return map
}

