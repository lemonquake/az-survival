package com.example.model

import androidx.compose.ui.graphics.Color

enum class DamageElement(val displayName: String, val colorHex: Long) {
    PHYSICAL("Physical", 0xFF9E9E9E),
    FIRE("Fire", 0xFFFF3D00),
    ICE("Ice", 0xFF00E5FF),
    LIGHTNING("Lightning", 0xFFFFEA00),
    WATER("Water", 0xFF2979FF),
    WIND("Wind", 0xFF00E676),
    EARTH("Earth", 0xFF8D6E63),
    LIGHT("Light", 0xFFFFD700),
    DARK("Dark", 0xFFaa00ff),
    POISON("Poison", 0xFF8E24AA)
}

enum class WeaponType(val displayName: String, val description: String) {
    GREATSWORD("Greatsword", "Heavy physical slashes. Slow but devastating."),
    STAFF("Staff", "Channels raw spell might and magic waves."),
    SCYTHE("Scythe", "Harvests souls with sweeping critical strikes."),
    BOW("Bow", "Fires rapid piercing projectiles from range."),
    WAND("Wand", "Shoots homing elemental energy bolts."),
    HAMMER("Hammer", "Smashes armor, producing shockwaves."),
    DAGGER("Dagger", "Fast, high-crit strikes with venomous tips."),
    SPEAR("Spear", "Long-range piercing thrusts that pierce foes."),
    KATANA("Katana", "Unleashes sonic wind slashes with precision."),
    GRIMOIRE("Grimoire", "Summons void circles and dark magic fields.")
}

enum class ArmorType(val displayName: String, val description: String) {
    PLATE("Plate Mail", "Heavy steel armor. Excels against Physical, weak to Lightning."),
    ROBE("Magic Robe", "Laced with mana. Strong against Fire/Ice, weak to Physical."),
    CLOAK("Shadow Cloak", "Weft of shadows. Strong against Dark/Poison, weak to Light."),
    SCALES("Dragon Scales", "Toughened scales. Strong against Fire, weak to Ice."),
    CHAINMAIL("Chainmail", "Interlocking rings. Balanced physical protection."),
    SHIELD("Steel Shield", "Heavy protection. High knockback resistance."),
    LEATHER("Leather Vest", "Light. Boosts movespeed, weak to Fire."),
    VESTMENT("Sacred Vestment", "Holy cloth. Strong against Dark, weak to Physical."),
    NINJA_GARB("Ninja Garb", "Stealthy cloth. High movespeed, weak to Earth."),
    FORCE_FIELD("Force Field", "Techno-barrier. Strong against elements, weak to Dark.")
}

object DamageSystem {
    fun getMultiplier(element: DamageElement, armor: ArmorType): Float {
        return when (element) {
            DamageElement.PHYSICAL -> when (armor) {
                ArmorType.ROBE -> 1.4f
                ArmorType.FORCE_FIELD -> 0.6f
                else -> 1.0f
            }
            DamageElement.FIRE -> when (armor) {
                ArmorType.LEATHER -> 1.5f
                ArmorType.ROBE -> 1.3f
                ArmorType.SCALES -> 0.5f
                ArmorType.FORCE_FIELD -> 0.7f
                else -> 1.0f
            }
            DamageElement.ICE -> when (armor) {
                ArmorType.SCALES -> 1.5f
                ArmorType.NINJA_GARB -> 1.4f
                ArmorType.ROBE -> 0.5f
                ArmorType.FORCE_FIELD -> 0.6f
                else -> 1.0f
            }
            DamageElement.LIGHTNING -> when (armor) {
                ArmorType.PLATE -> 1.5f
                ArmorType.CHAINMAIL -> 1.3f
                ArmorType.SHIELD -> 0.5f
                ArmorType.FORCE_FIELD -> 0.7f
                else -> 1.0f
            }
            DamageElement.WATER -> when (armor) {
                ArmorType.SCALES -> 1.5f
                ArmorType.PLATE -> 0.5f
                else -> 1.0f
            }
            DamageElement.WIND -> when (armor) {
                ArmorType.NINJA_GARB -> 0.6f
                ArmorType.CLOAK -> 1.5f
                else -> 1.0f
            }
            DamageElement.EARTH -> when (armor) {
                ArmorType.CHAINMAIL -> 0.6f
                ArmorType.PLATE -> 0.8f
                ArmorType.NINJA_GARB -> 1.5f
                else -> 1.0f
            }
            DamageElement.LIGHT -> when (armor) {
                ArmorType.CLOAK -> 1.5f
                ArmorType.VESTMENT -> 0.5f
                else -> 1.0f
            }
            DamageElement.DARK -> when (armor) {
                ArmorType.VESTMENT -> 1.5f
                ArmorType.CLOAK -> 0.5f
                else -> 1.0f
            }
            DamageElement.POISON -> when (armor) {
                ArmorType.LEATHER -> 1.5f
                ArmorType.VESTMENT -> 0.5f
                else -> 1.0f
            }
        }
    }
}

// --- Hero Character Definitions ---
enum class HeroType(
    val displayName: String,
    val description: String,
    val gender: String, // "Girl" or "Boy"
    val baseHp: Float,
    val baseMight: Float,  // Damage multiplier, e.g. 1.0 = 100%
    val baseSpeed: Float,
    val baseArmor: Float,
    val baseRegen: Float,  // HP per second
    val signatureWeaponName: String,
    val signatureWeaponDesc: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val unlockCost: Int,
    val activeAbilityId: String
) {
    AZRIN(
        displayName = "Azrin",
        description = "Chonky criticals and extreme swiftness with nature's spectral bow.",
        gender = "Girl",
        baseHp = 100f,
        baseMight = 1.1f,
        baseSpeed = 4.2f,
        baseArmor = 1f,
        baseRegen = 0.2f,
        signatureWeaponName = "Ethereal Arrow Storm",
        signatureWeaponDesc = "Fires high-speed piercing energy arrows in a forward cone.",
        primaryColor = Color(0xFF2E7D32), // Emerald
        secondaryColor = Color(0xFFAEEA00),
        unlockCost = 0,
        activeAbilityId = "arrow_storm"
    ),
    AZRAEL(
        displayName = "Azrael",
        description = "Dangerous dark wizard. Massive explosion coverage and sheer power.",
        gender = "Girl",
        baseHp = 80f,
        baseMight = 1.4f,
        baseSpeed = 3.6f,
        baseArmor = 0f,
        baseRegen = 0f,
        signatureWeaponName = "Flame Nova Ring",
        signatureWeaponDesc = "Fires spinning flame rings that blow up expanding areas.",
        primaryColor = Color(0xFF6A1B9A), // Royal Purple
        secondaryColor = Color(0xFFFF4081),
        unlockCost = 0,
        activeAbilityId = "flame_ring"
    ),
    EZEKIEL(
        displayName = "Ezekiel",
        description = "Impenetrable golden armored paladin. Smashes foes in close combat.",
        gender = "Boy",
        baseHp = 150f,
        baseMight = 1.0f,
        baseSpeed = 3.2f,
        baseArmor = 4f,
        baseRegen = 0.5f,
        signatureWeaponName = "Holy Cross Shield",
        signatureWeaponDesc = "Throws spinning golden crosses that return like boomerangs.",
        primaryColor = Color(0xFFFFA000), // Amber Gold
        secondaryColor = Color(0xFF1976D2),
        unlockCost = 125,
        activeAbilityId = "holy_cross"
    ),
    RAPHAEL(
        displayName = "Raphael",
        description = "Sun warden. High healing recovery and swift spell-recast tempos.",
        gender = "Boy",
        baseHp = 120f,
        baseMight = 0.9f,
        baseSpeed = 3.8f,
        baseArmor = 2f,
        baseRegen = 2.0f,
        signatureWeaponName = "Sun Ray Zap",
        signatureWeaponDesc = "Calls down divine sun rays on random nearby enemies.",
        primaryColor = Color(0xFFE4C15A), // White Gold
        secondaryColor = Color(0xFFD84315),
        unlockCost = 250,
        activeAbilityId = "sun_ray"
    ),
    AZAZEL(
        displayName = "Azazel",
        description = "Corrupted angel of dark light. Manipulates gravity rifts to pull and crush enemies.",
        gender = "Boy",
        baseHp = 130f,
        baseMight = 1.3f,
        baseSpeed = 4.0f,
        baseArmor = 2f,
        baseRegen = 0.8f,
        signatureWeaponName = "Cosmic Singularity",
        signatureWeaponDesc = "Spawns a purple black hole sucking enemies in and dealing continuous ticking damage.",
        primaryColor = Color(0xFFaa00ff),
        secondaryColor = Color(0xFFFFD700),
        unlockCost = 10000,
        activeAbilityId = "void_rift"
    ),
    ONNEL(
        displayName = "Onnel",
        description = "Holy Paladin. Auto-heals in critical low health states.",
        gender = "Boy",
        baseHp = 180f,
        baseMight = 1.1f,
        baseSpeed = 3.4f,
        baseArmor = 5f,
        baseRegen = 1.0f,
        signatureWeaponName = "Sacred Holy Hammer",
        signatureWeaponDesc = "Throws spinning holy crosses.",
        primaryColor = Color(0xFF4CAF50),
        secondaryColor = Color(0xFFFFD700),
        unlockCost = 25000,
        activeAbilityId = "holy_cross"
    ),
    GREGGY(
        displayName = "Greggy",
        description = "Templar Knight. Summons Footmen to fight side by side.",
        gender = "Boy",
        baseHp = 160f,
        baseMight = 1.0f,
        baseSpeed = 3.5f,
        baseArmor = 4f,
        baseRegen = 0.6f,
        signatureWeaponName = "Guardian Vanguard",
        signatureWeaponDesc = "Summons Footmen that guard and attack nearby targets.",
        primaryColor = Color(0xFF2196F3),
        secondaryColor = Color(0xFFECEFF1),
        unlockCost = 25000,
        activeAbilityId = "summon_footman"
    ),
    ALJAY(
        displayName = "Aljay",
        description = "Ether Shogun. Commands Legendary Ether skills.",
        gender = "Boy",
        baseHp = 200f,
        baseMight = 1.5f,
        baseSpeed = 4.5f,
        baseArmor = 3f,
        baseRegen = 1.5f,
        signatureWeaponName = "Legendary Ether Slashes",
        signatureWeaponDesc = "Fires a wide piercing lightning laser in a straight line.",
        primaryColor = Color(0xFFFF3D00),
        secondaryColor = Color(0xFF00E5FF),
        unlockCost = 40000,
        activeAbilityId = "raikiri"
    )
}

val HeroType.primaryElement: DamageElement
    get() = when (this) {
        HeroType.AZRIN -> DamageElement.WIND
        HeroType.AZRAEL -> DamageElement.FIRE
        HeroType.EZEKIEL -> DamageElement.LIGHT
        HeroType.RAPHAEL -> DamageElement.WATER
        HeroType.AZAZEL -> DamageElement.DARK
        HeroType.ONNEL -> DamageElement.LIGHT
        HeroType.GREGGY -> DamageElement.EARTH
        HeroType.ALJAY -> DamageElement.LIGHTNING
    }

// --- Companion Definitions ---
enum class CompanionType(
    val displayName: String,
    val description: String,
    val passiveDesc: String,
    val color: Color,
    val size: Float,
    val unlockCost: Int
) {
    GRIMMY(
        displayName = "Grimmy",
        description = "A tiny floating specter carrying a miniature scythe.",
        passiveDesc = "Slits nearby foes dealing 20 base damage every 2 seconds.",
        color = Color(0xFF37474F), // Slate gray
        size = 14f,
        unlockCost = 0
    ),
    GOLEM(
        displayName = "Golem",
        description = "A small stone guardian constructed from ancient mossy rock.",
        passiveDesc = "Reinforces protection (+3 Armor) and slams nearby enemies away.",
        color = Color(0xFF795548), // Brown stone
        size = 18f,
        unlockCost = 0
    ),
    FENIX(
        displayName = "Fenix",
        description = "A vibrant crimson element bird that leaves a fiery trail.",
        passiveDesc = "Launches 2 flying embers that pierce and ignite enemy targets.",
        color = Color(0xFFDD2C00), // Fire red
        size = 13f,
        unlockCost = 225
    ),
    PIXIE(
        displayName = "Pixie",
        description = "An glowing fairy fluttering with shimmering stardust.",
        passiveDesc = "Grants +50% Magnet range and heals player by 5 HP every 4 seconds.",
        color = Color(0xFF00E5FF), // Cyan fairy
        size = 12f,
        unlockCost = 450
    ),
    PANDA(
        displayName = "Panda",
        description = "A fluffy panda master eating bamboo.",
        passiveDesc = "Boosts player Might by 15%. Spawns cute bamboo particles.",
        color = Color(0xFF81C784),
        size = 16f,
        unlockCost = 600
    ),
    DRAGONET(
        displayName = "Dragonet",
        description = "A miniature golden dragon.",
        passiveDesc = "Periodically shoots homing fireballs dealing 30 base damage.",
        color = Color(0xFFFFD700),
        size = 14f,
        unlockCost = 900
    ),
    FROSTY(
        displayName = "Frosty",
        description = "A tiny floating ice cube.",
        passiveDesc = "Emits freezing shockwaves, freezing nearby enemies for 1.5 seconds.",
        color = Color(0xFF80DEEA),
        size = 13f,
        unlockCost = 1200
    ),
    VOID_NEKO(
        displayName = "Void Neko",
        description = "A floating celestial kitty drifting with stellar energy.",
        passiveDesc = "Pulls XP gems closer and increases Magnet range by +80%.",
        color = Color(0xFF9C27B0),
        size = 14f,
        unlockCost = 1500
    ),
    CYBER_PUP(
        displayName = "Cyber Hound",
        description = "A highly-advanced mechanoid sentinel puppy.",
        passiveDesc = "Periodically stuns surrounding enemies (+1.2s) and deals 40 lightning damage.",
        color = Color(0xFF00E5FF),
        size = 15f,
        unlockCost = 1800
    ),
    GOLD_PIGGY(
        displayName = "King Piggy",
        description = "A wealthy, crown-wearing pig looking for gold seeds.",
        passiveDesc = "Boosts Gold drop rates by +50% and heals player by +3 HP every 2 seconds.",
        color = Color(0xFFFF80AB),
        size = 16f,
        unlockCost = 2200
    ),
    GOOPY(
        displayName = "Neon Goopy",
        description = "A bubbly translucent slime made of toxic ooze.",
        passiveDesc = "Periodically drips toxic poison pools on the ground dealing 25 damage per tick.",
        color = Color(0xFF00E676),
        size = 13f,
        unlockCost = 2500
    ),
    SHADOW_OWL(
        displayName = "Shadow Owl",
        description = "A spectral shadow owl with piercing dark vision.",
        passiveDesc = "Decreases nearby enemy movement speed by 25% and cuts armor by 2.",
        color = Color(0xFF311B92),
        size = 14f,
        unlockCost = 3000
    )
}

// --- Enemy / Monster Definitions ---
enum class MonsterType(
    val displayName: String,
    val maxHp: Float,
    val baseSpeed: Float,
    val damage: Float,
    val color: Color,
    val size: Float,
    val xpReward: Int,
    val element: DamageElement,
    val armorType: ArmorType,
    val isRanged: Boolean = false,
    val isElite: Boolean = false,
    val isStageBoss: Boolean = false,
    val bossTier: Int = 0
) {
    BAT("Chaos Bat", 15f, 2.2f, 4f, Color(0xFF602080), 12f, 15, DamageElement.DARK, ArmorType.CLOAK),
    ZOMBIE("腐 Stalker", 40f, 0.9f, 8f, Color(0xFF2E6F40), 18f, 25, DamageElement.POISON, ArmorType.LEATHER),
    SKELETON("Revenant Shield", 30f, 1.3f, 6f, Color(0xFFCDCDCD), 16f, 20, DamageElement.PHYSICAL, ArmorType.CHAINMAIL),
    ORC("Gorgon Brawler", 80f, 1.2f, 12f, Color(0xFF8D6E63), 22f, 50, DamageElement.EARTH, ArmorType.SHIELD, isRanged = false, isElite = false),
    MAGE("Goblin Hexer", 25f, 1.4f, 7f, Color(0xFF3F51B5), 15f, 35, DamageElement.WATER, ArmorType.ROBE, isRanged = true),
    
    // 10 NEW ENEMY TYPES
    GHOST("Wither Specter", 20f, 1.4f, 5f, Color(0xDDE0F7FA), 13f, 18, DamageElement.DARK, ArmorType.FORCE_FIELD),
    SLIME("Toxic Jelly", 18f, 1.0f, 3f, Color(0xFF00E676), 11f, 12, DamageElement.POISON, ArmorType.LEATHER),
    SPIDER("Venom Arachnid", 24f, 1.8f, 6f, Color(0xFFFF5722), 12f, 22, DamageElement.POISON, ArmorType.NINJA_GARB),
    GOBLIN("Woodland Raider", 32f, 1.5f, 7f, Color(0xFF7CB342), 14f, 20, DamageElement.PHYSICAL, ArmorType.LEATHER),
    WEREWOLF("Shadow Lycan", 90f, 2.2f, 15f, Color(0xFF424242), 20f, 60, DamageElement.PHYSICAL, ArmorType.SCALES),
    DRAGON_WHELP("Ember Wyrm", 65f, 1.4f, 11f, Color(0xFFFF3D00), 17f, 45, DamageElement.FIRE, ArmorType.SCALES),
    VAMPIRE("Crimson Noble", 110f, 1.7f, 16f, Color(0xFF880E4F), 19f, 70, DamageElement.DARK, ArmorType.VESTMENT, isRanged = true),
    ELEMENTAL("Void Spark", 45f, 1.2f, 9f, Color(0xFF00B0FF), 15f, 30, DamageElement.LIGHTNING, ArmorType.FORCE_FIELD),
    MUMMY("Pyramid Guard", 75f, 0.7f, 12f, Color(0xFFD7CCC8), 18f, 40, DamageElement.EARTH, ArmorType.PLATE),
    KNIGHT("Corrupt Warden", 130f, 0.9f, 18f, Color(0xFF455A64), 21f, 80, DamageElement.LIGHTNING, ArmorType.PLATE, isRanged = false, isElite = true),

    ELITE_BOSS("Giga Overlord", 350f, 1.5f, 20f, Color(0xFFC62828), 35f, 250, DamageElement.FIRE, ArmorType.PLATE, isRanged = false, isElite = true),

    GRAND_SKELETON("Grand Skeleton", 400f, 1.2f, 18f, Color(0xFFE0E0E0), 30f, 150, DamageElement.PHYSICAL, ArmorType.PLATE, isRanged = false, isElite = true),
    ANCIENT_BEETLE("Ancient Beetle", 600f, 0.8f, 22f, Color(0xFF8D6E63), 32f, 180, DamageElement.EARTH, ArmorType.SHIELD, isRanged = false, isElite = true),
    COMMANDO_WOLF("Commando Wolf", 500f, 2.0f, 20f, Color(0xFF455A64), 28f, 200, DamageElement.WIND, ArmorType.LEATHER, isRanged = false, isElite = true),
    DEATH_KNIGHT("Death Knight", 700f, 1.0f, 25f, Color(0xFF212121), 35f, 250, DamageElement.DARK, ArmorType.PLATE, isRanged = false, isElite = true),
    VILE_SAGE("Vile Sage", 450f, 1.3f, 20f, Color(0xFF6A1B9A), 26f, 300, DamageElement.FIRE, ArmorType.ROBE, isRanged = true, isElite = true),

    // --- 20 NEW MONSTERS (4 TYPES) ---
    // ICE / FROST TYPES
    FROST_IMP("Frost Imp", 25f, 1.8f, 5f, Color(0xFF80DEEA), 13f, 18, DamageElement.ICE, ArmorType.ROBE),
    FROST_ELEMENTAL("Cryo Spark", 50f, 1.3f, 8f, Color(0xFF4DD0E1), 15f, 30, DamageElement.ICE, ArmorType.FORCE_FIELD),
    FROST_WRAITH("Chill Specter", 45f, 1.5f, 7f, Color(0xFFB2EBF2), 14f, 28, DamageElement.ICE, ArmorType.CLOAK),
    ICE_GOLEM("Glacial Sentinel", 120f, 0.8f, 14f, Color(0xFF00ACC1), 22f, 55, DamageElement.ICE, ArmorType.PLATE),
    SNOW_STALKER("Tundra Lycan", 95f, 2.0f, 12f, Color(0xFF006064), 19f, 60, DamageElement.ICE, ArmorType.SCALES),

    // VOID / STELLAR TYPES
    VOID_LURKER("Void Larva", 22f, 1.2f, 4f, Color(0xFFB39DDB), 12f, 16, DamageElement.DARK, ArmorType.LEATHER),
    VOID_SPIDER("Rift Arachnid", 35f, 2.0f, 7f, Color(0xFF7E57C2), 13f, 22, DamageElement.DARK, ArmorType.NINJA_GARB),
    VOID_WISP("Nebula Glimmer", 30f, 1.6f, 6f, Color(0xFF9575CD), 11f, 20, DamageElement.DARK, ArmorType.FORCE_FIELD),
    VOID_REAPER("Rift Stalker", 105f, 1.8f, 15f, Color(0xFF5E35B1), 20f, 62, DamageElement.DARK, ArmorType.CLOAK),
    VOID_COMMANDER("Stellar Archon", 140f, 1.1f, 18f, Color(0xFF4527A0), 22f, 85, DamageElement.DARK, ArmorType.PLATE),

    // DESERT / ANCIENT TYPES
    SAND_SCARAB("Desert Scarab", 20f, 1.6f, 4f, Color(0xFFFFCC80), 12f, 15, DamageElement.EARTH, ArmorType.SHIELD),
    DUNE_RIPPER("Dune Prowler", 65f, 2.1f, 10f, Color(0xFFFFB74D), 18f, 45, DamageElement.EARTH, ArmorType.LEATHER),
    ANCIENT_SCROLL("Cursed Tome", 30f, 1.3f, 6f, Color(0xFFFF9800), 13f, 20, DamageElement.PHYSICAL, ArmorType.ROBE, isRanged = true),
    SAND_DRUID("Scarab Hexer", 55f, 1.2f, 9f, Color(0xFFFB8C00), 15f, 35, DamageElement.EARTH, ArmorType.ROBE, isRanged = true),
    CLAY_STATUE("Anubis Guardian", 115f, 0.9f, 16f, Color(0xFFEF6C00), 21f, 75, DamageElement.EARTH, ArmorType.PLATE),

    // TOXIC / SWAMP TYPES
    TOXIC_PLANT("Spore Spitter", 35f, 0.8f, 6f, Color(0xFFC5E1A5), 14f, 22, DamageElement.POISON, ArmorType.ROBE, isRanged = true),
    TOXIC_FLY("Swamp Mosco", 18f, 2.4f, 4f, Color(0xFF9CCC65), 10f, 14, DamageElement.POISON, ArmorType.LEATHER),
    PLAGUE_RAT("Plague Rodent", 28f, 1.9f, 5f, Color(0xFF7CB342), 12f, 18, DamageElement.POISON, ArmorType.NINJA_GARB),
    SWAMP_TENTACLE("Slime Lasher", 75f, 1.1f, 11f, Color(0xFF558B2F), 17f, 40, DamageElement.POISON, ArmorType.LEATHER),
    TOXIC_ABOMINATION("Flesheater Mutant", 150f, 1.0f, 18f, Color(0xFF33691E), 23f, 80, DamageElement.POISON, ArmorType.CHAINMAIL),

    // --- 5 NEW THEMATIC BOSSES ---
    FROST_LICH("Frost Lich King", 900f, 1.1f, 24f, Color(0xFF00E5FF), 32f, 350, DamageElement.ICE, ArmorType.ROBE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),
    VOID_TERROR("Void Terror Leviathan", 1100f, 1.2f, 28f, Color(0xFF6A0DAD), 35f, 400, DamageElement.DARK, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 5),
    DESERT_EMPEROR("Pharaoh Emperor", 1000f, 1.0f, 26f, Color(0xFFFFA000), 30f, 380, DamageElement.EARTH, ArmorType.VESTMENT, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),
    TOXIC_HYDRA("Acid Spore Hydra", 950f, 0.9f, 25f, Color(0xFF00E676), 34f, 360, DamageElement.POISON, ArmorType.SCALES, isRanged = false, isElite = true, isStageBoss = true, bossTier = 5),
    NEON_MECH("Aether Colossus Mech", 1200f, 0.8f, 30f, Color(0xFF2979FF), 36f, 450, DamageElement.LIGHTNING, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 5),

    // --- FOREST BOSSES ---
    FOREST_B1("Sylph Sproutling", 400f, 1.1f, 16f, Color(0xFF4CAF50), 28f, 200, DamageElement.EARTH, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    FOREST_B2("Woodland Charger", 550f, 1.2f, 20f, Color(0xFF2E7D32), 30f, 250, DamageElement.PHYSICAL, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    FOREST_B3("Deepwood Stalker", 750f, 1.0f, 24f, Color(0xFF1B5E20), 32f, 300, DamageElement.POISON, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    FOREST_B4("Gravewood Goliath", 1000f, 1.1f, 28f, Color(0xFF8D6E63), 34f, 400, DamageElement.EARTH, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 4),
    FOREST_B5("Cernunnos Wildlord", 1400f, 1.3f, 35f, Color(0xFFFFD700), 38f, 500, DamageElement.PHYSICAL, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),

    // --- VOLCANIC BOSSES ---
    VOLCANIC_B1("Magma Hound", 400f, 1.1f, 16f, Color(0xFFF44336), 28f, 200, DamageElement.FIRE, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    VOLCANIC_B2("Basalt Charger", 550f, 1.2f, 20f, Color(0xFFD32F2F), 30f, 250, DamageElement.FIRE, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    VOLCANIC_B3("Lava Spitfire", 750f, 1.0f, 24f, Color(0xFFB71C1C), 32f, 300, DamageElement.FIRE, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    VOLCANIC_B4("Obsidian Behemoth", 1000f, 1.1f, 28f, Color(0xFF3E2723), 34f, 400, DamageElement.FIRE, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 4),
    VOLCANIC_B5("Ignis Eternal", 1400f, 1.3f, 35f, Color(0xFFFF5722), 38f, 500, DamageElement.FIRE, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),

    // --- ICE TUNDRA BOSSES ---
    ICE_B1("Frost Crawler", 400f, 1.1f, 16f, Color(0xFF00BCD4), 28f, 200, DamageElement.ICE, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    ICE_B2("Tundra Sentinel", 550f, 1.2f, 20f, Color(0xFF00ACC1), 30f, 250, DamageElement.ICE, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    ICE_B3("Chill Sorcerer", 750f, 1.0f, 24f, Color(0xFF00838F), 32f, 300, DamageElement.ICE, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    ICE_B4("Glacial Titan", 1000f, 1.1f, 28f, Color(0xFF006064), 34f, 400, DamageElement.ICE, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 4),
    ICE_B5("Ymir Frostlord", 1400f, 1.3f, 35f, Color(0xFFB2EBF2), 38f, 500, DamageElement.ICE, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),

    // --- ACID SWAMP BOSSES ---
    ACID_B1("Slime Guzzler", 400f, 1.1f, 16f, Color(0xFF8BC34A), 28f, 200, DamageElement.POISON, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    ACID_B2("Bog Stalker", 550f, 1.2f, 20f, Color(0xFF7CB342), 30f, 250, DamageElement.POISON, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    ACID_B3("Vile Toxicant", 750f, 1.0f, 24f, Color(0xFF689F38), 32f, 300, DamageElement.POISON, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    ACID_B4("Muck Behemoth", 1000f, 1.1f, 28f, Color(0xFF33691E), 34f, 400, DamageElement.POISON, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 4),
    ACID_B5("Plague Hydra", 1400f, 1.3f, 35f, Color(0xFFCCFF90), 38f, 500, DamageElement.POISON, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),

    // --- DARK OBBLI BOSSES ---
    TEMPLE_B1("Crypt Ghoul", 400f, 1.1f, 16f, Color(0xFF9E9E9E), 28f, 200, DamageElement.DARK, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    TEMPLE_B2("Gilded Knight", 550f, 1.2f, 20f, Color(0xFF757575), 30f, 250, DamageElement.PHYSICAL, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    TEMPLE_B3("Tomb Overseer", 750f, 1.0f, 24f, Color(0xFF616161), 32f, 300, DamageElement.DARK, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    TEMPLE_B4("Pharaoh Warden", 1000f, 1.1f, 28f, Color(0xFF424242), 34f, 400, DamageElement.EARTH, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 4),
    TEMPLE_B5("Anubis Warlord", 1400f, 1.3f, 35f, Color(0xFFFFD700), 38f, 500, DamageElement.DARK, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),

    // --- CASTLE RUINS BOSSES ---
    CASTLE_B1("Sentry Armor", 400f, 1.1f, 16f, Color(0xFF607D8B), 28f, 200, DamageElement.PHYSICAL, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    CASTLE_B2("Gargoyle Guard", 550f, 1.2f, 20f, Color(0xFF546E7A), 30f, 250, DamageElement.DARK, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    CASTLE_B3("Spectral Squire", 750f, 1.0f, 24f, Color(0xFF455A64), 32f, 300, DamageElement.DARK, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    CASTLE_B4("Rampart Golem", 1000f, 1.1f, 28f, Color(0xFF37474F), 34f, 400, DamageElement.PHYSICAL, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 4),
    CASTLE_B5("Vampire Archduke", 1400f, 1.3f, 35f, Color(0xFFCFD8DC), 38f, 500, DamageElement.DARK, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),

    // --- DEEP JUNGLE BOSSES ---
    JUNGLE_B1("Thorn Panther", 400f, 1.1f, 16f, Color(0xFF009688), 28f, 200, DamageElement.POISON, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    JUNGLE_B2("Canopy Stalker", 550f, 1.2f, 20f, Color(0xFF00897B), 30f, 250, DamageElement.WIND, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    JUNGLE_B3("Spore Hexer", 750f, 1.0f, 24f, Color(0xFF00796B), 32f, 300, DamageElement.POISON, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    JUNGLE_B4("Jungle Juggernaut", 1000f, 1.1f, 28f, Color(0xFF004D40), 34f, 400, DamageElement.EARTH, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 4),
    JUNGLE_B5("Apex Wyrm", 1400f, 1.3f, 35f, Color(0xFF80CBC4), 38f, 500, DamageElement.WIND, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),

    // --- ANCIENT RUINS BOSSES ---
    ANCIENT_B1("Dune Ripper", 400f, 1.1f, 16f, Color(0xFFFFB74D), 28f, 200, DamageElement.EARTH, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    ANCIENT_B2("Sandstorm Drake", 550f, 1.2f, 20f, Color(0xFFFFA726), 30f, 250, DamageElement.EARTH, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    ANCIENT_B3("Dust Prophet", 750f, 1.0f, 24f, Color(0xFFFB8C00), 32f, 300, DamageElement.EARTH, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    ANCIENT_B4("Temple Guardian", 1000f, 1.1f, 28f, Color(0xFFE65100), 34f, 400, DamageElement.EARTH, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 4),
    ANCIENT_B5("Pharaoh Emperor", 1400f, 1.3f, 35f, Color(0xFFFFE082), 38f, 500, DamageElement.EARTH, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),

    // --- CRYSTAL PALACE BOSSES ---
    CRYSTAL_B1("Prism Spark", 400f, 1.1f, 16f, Color(0xFF00E5FF), 28f, 200, DamageElement.LIGHTNING, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    CRYSTAL_B2("Mirror Warder", 550f, 1.2f, 20f, Color(0xFF00B0FF), 30f, 250, DamageElement.LIGHTNING, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    CRYSTAL_B3("Refractor Mage", 750f, 1.0f, 24f, Color(0xFF2979FF), 32f, 300, DamageElement.LIGHTNING, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    CRYSTAL_B4("Quartz Colossus", 1000f, 1.1f, 28f, Color(0xFF3D5AFE), 34f, 400, DamageElement.LIGHTNING, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 4),
    CRYSTAL_B5("Aether Archon", 1400f, 1.3f, 35f, Color(0xFFE0F7FA), 38f, 500, DamageElement.LIGHTNING, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),

    // --- ABYSS VOID BOSSES ---
    ABYSS_B1("Void Crawler", 400f, 1.1f, 16f, Color(0xFFB39DDB), 28f, 200, DamageElement.DARK, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    ABYSS_B2("Rift Stalker", 550f, 1.2f, 20f, Color(0xFF7E57C2), 30f, 250, DamageElement.DARK, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    ABYSS_B3("Singularity Eye", 750f, 1.0f, 24f, Color(0xFF673AB7), 32f, 300, DamageElement.DARK, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    ABYSS_B4("Nebula Devourer", 1000f, 1.1f, 28f, Color(0xFF5E35B1), 34f, 400, DamageElement.DARK, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 4),
    ABYSS_B5("Void Leviathan", 1400f, 1.3f, 35f, Color(0xFF311B92), 38f, 500, DamageElement.DARK, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),

    // --- SUNKEN LAGOON BOSSES ---
    LAGOON_B1("Coral Slasher", 400f, 1.1f, 16f, Color(0xFF03A9F4), 28f, 200, DamageElement.WATER, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    LAGOON_B2("Tide Vanguard", 550f, 1.2f, 20f, Color(0xFF039BE5), 30f, 250, DamageElement.WATER, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    LAGOON_B3("Abyssal Caller", 750f, 1.0f, 24f, Color(0xFF0288D1), 32f, 300, DamageElement.WATER, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    LAGOON_B4("Reef Juggernaut", 1000f, 1.1f, 28f, Color(0xFF01579B), 34f, 400, DamageElement.WATER, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 4),
    LAGOON_B5("Poseidon Monarch", 1400f, 1.3f, 35f, Color(0xFFE0F7FA), 38f, 500, DamageElement.WATER, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),

    // --- CLOUD SPIRE BOSSES ---
    SPIRE_B1("Gale Raptor", 400f, 1.1f, 16f, Color(0xFF90CAF9), 28f, 200, DamageElement.WIND, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    SPIRE_B2("Skyward Warden", 550f, 1.2f, 20f, Color(0xFF64B5F6), 30f, 250, DamageElement.WIND, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    SPIRE_B3("Storm Summoner", 750f, 1.0f, 24f, Color(0xFF42A5F5), 32f, 300, DamageElement.WIND, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    SPIRE_B4("Aero Colossus", 1000f, 1.1f, 28f, Color(0xFF1E88E5), 34f, 400, DamageElement.WIND, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 4),
    SPIRE_B5("Zephyr Sovereign", 1400f, 1.3f, 35f, Color(0xFF1565C0), 38f, 500, DamageElement.WIND, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),

    // --- SHADOW FEN BOSSES ---
    FEN_B1("Swamp Creeper", 400f, 1.1f, 16f, Color(0xFFE91E63), 28f, 200, DamageElement.POISON, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    FEN_B2("Mist Stalker", 550f, 1.2f, 20f, Color(0xFFD81B60), 30f, 250, DamageElement.DARK, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    FEN_B3("Bog Witch", 750f, 1.0f, 24f, Color(0xFFC2185B), 32f, 300, DamageElement.POISON, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    FEN_B4("Grave Lurker", 1000f, 1.1f, 28f, Color(0xFF880E4F), 34f, 400, DamageElement.DARK, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    FEN_B5("Shadow Behemoth", 1400f, 1.3f, 35f, Color(0xFFFF80AB), 38f, 500, DamageElement.POISON, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),

    // --- MEK LAB BOSSES ---
    MEK_B1("Sentry Bot", 400f, 1.1f, 16f, Color(0xFFB0BEC5), 28f, 200, DamageElement.LIGHTNING, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    MEK_B2("Shock Guard", 550f, 1.2f, 20f, Color(0xFF90A4AE), 30f, 250, DamageElement.LIGHTNING, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    MEK_B3("Tesla Overlord", 750f, 1.0f, 24f, Color(0xFF78909C), 32f, 300, DamageElement.LIGHTNING, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    MEK_B4("Assault Titan", 1000f, 1.1f, 28f, Color(0xFF546E7A), 34f, 400, DamageElement.LIGHTNING, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 4),
    MEK_B5("Omega Mech Colossus", 1400f, 1.3f, 35f, Color(0xFF37474F), 38f, 500, DamageElement.LIGHTNING, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5),

    // --- COSMIC CORRIDOR BOSSES ---
    COSMIC_B1("Stardust Wisp", 400f, 1.1f, 16f, Color(0xFFEA80FC), 28f, 200, DamageElement.LIGHTNING, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 1),
    COSMIC_B2("Gravity Prowler", 550f, 1.2f, 20f, Color(0xFFE040FB), 30f, 250, DamageElement.DARK, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 2),
    COSMIC_B3("Nebula Mage", 750f, 1.0f, 24f, Color(0xFFD500F9), 32f, 300, DamageElement.LIGHTNING, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 3),
    COSMIC_B4("Star Devourer", 1000f, 1.1f, 28f, Color(0xAA4A148C), 34f, 400, DamageElement.DARK, ArmorType.PLATE, isRanged = false, isElite = true, isStageBoss = true, bossTier = 4),
    COSMIC_B5("Omega Singularity", 1400f, 1.3f, 35f, Color(0xFF8C9EFF), 38f, 500, DamageElement.DARK, ArmorType.PLATE, isRanged = true, isElite = true, isStageBoss = true, bossTier = 5);
}

// --- Active Weapon Skill Definitions ---
data class ActiveAbility(
    val id: String,
    val name: String,
    val description: String,
    val level: Int = 1,
    val maxLevel: Int = 5,
    // Modifiers applied through Upgrade Path Choices
    val bonusDamage: Float = 0f,
    val bonusArea: Float = 1f,     // Multiplier (1.0 = baseline)
    val cooldownReduction: Float = 0f, // percentage
    val extraTargets: Int = 0,
    val vampiricChance: Float = 0f, // chance to heal on hit
    val knockbackPower: Float = 0f
)

// --- Upgrade Path Branch Definition ---
data class UpgradeOption(
    val title: String,
    val description: String,
    val effectDescription: String,
    val pathType: UpgradePathType,
    val color: Color
)

enum class UpgradePathType {
    DAMAGE,      // Increases might / weapon damage
    AREA,        // Increases spell area / coverage
    COOLDOWN,    // Recast speed boost
    PROJECTILES, // Multiple bullets or targets
    VAMPIRIC,    // Health drain on hit
    KNOCKBACK    // Slams enemies backwards
}

// --- Passive Ability (Stats & Modifiers) Definitions ---
data class PassiveAbility(
    val id: String,
    val name: String,
    val description: String,
    val iconName: String, // String mapping or drawn representation
    val valueMultiplier: Float = 0.05f,
    val currentLevel: Int = 0,
    val maxLevel: Int = 5
)

// --- Real-time Game Entity Objects ---
data class ActiveMonster(
    val id: Long,
    val monsterType: MonsterType,
    var x: Float,
    var y: Float,
    var currentHp: Float,
    var tintColor: Color = monsterType.color,
    var statusCooldown: Long = 0L, // For freeze/stun
    var lastShotTime: Long = 0L,
    var animFrame: Int = 0
)

fun getAbilityElement(abilityId: String): DamageElement {
    return when (abilityId) {
        "arrow_storm" -> DamageElement.PHYSICAL
        "flame_ring" -> DamageElement.FIRE
        "holy_cross" -> DamageElement.LIGHT
        "sun_ray" -> DamageElement.LIGHT
        "void_rift" -> DamageElement.DARK
        "frost_nova" -> DamageElement.ICE
        "meteor_strike" -> DamageElement.FIRE
        "electric_shock" -> DamageElement.LIGHTNING
        "toxic_cloud" -> DamageElement.POISON
        "fire_nova" -> DamageElement.FIRE
        "ice_boom" -> DamageElement.ICE
        "frost_touch" -> DamageElement.ICE
        "raikiri" -> DamageElement.LIGHTNING
        "thunder_roar" -> DamageElement.LIGHTNING
        "monsoon_flux" -> DamageElement.WATER
        "grimmy_scythe" -> DamageElement.DARK
        "fenix_fire" -> DamageElement.FIRE
        "golem_slam" -> DamageElement.EARTH
        "flame_trail" -> DamageElement.FIRE
        "meteor_blast_pool" -> DamageElement.FIRE
        else -> DamageElement.PHYSICAL
    }
}

data class ActiveProjectile(
    val id: Long,
    val originX: Float,
    val originY: Float,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val lifeSpanSec: Float,
    var ageSec: Float = 0f,
    val damage: Float,
    val radius: Float,
    val isHoming: Boolean = false,
    val sourceAbilityId: String,
    val sizeMultiplier: Float = 1.0f,
    val penetrates: Boolean = false,
    var didHitIds: Set<Long> = emptySet(),
    val vampiricHealChance: Float = 0f,
    val knockback: Float = 0f,
    val graphicType: Int = 0, // Determines drawing: 0=arrow, 1=orb, 2=cross, 3=bolt
    val damageElement: DamageElement = getAbilityElement(sourceAbilityId)
)

data class GroundSpellPool(
    val id: Long,
    val x: Float,
    val y: Float,
    val radius: Float,
    val damagePerTick: Float,
    val tickIntervalMs: Long = 500L,
    var lastTickTime: Long = 0L,
    val lifeSpanMs: Long,
    val creationTime: Long,
    val sourceId: String,
    val color: Color,
    val damageElement: DamageElement = getAbilityElement(sourceId)
)

data class XpGem(
    val id: Long,
    var x: Float,
    var y: Float,
    val xpValue: Int,
    val isGold: Boolean = false, // Gold coins instead of XP jewels
    val isPotion: Boolean = false, // Health potion drop
    var headingTowardsPlayer: Boolean = false
)

data class FloatingText(
    val id: Long,
    val text: String,
    var x: Float,
    var y: Float,
    val color: Color,
    val size: Float = 14f,
    var ageFactor: Float = 0f, // 0f to 1f, rises up and fades
    val isCrit: Boolean = false
)

data class Particle(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val size: Float,
    val shrinkSpeed: Float = 0.05f,
    var alpha: Float = 1.0f,
    val lifeSec: Float = 0.5f,
    var ageSec: Float = 0f
)

data class CoopPlayer(
    val id: Long,
    val name: String,
    var x: Float,
    var y: Float,
    val heroType: HeroType,
    val companionType: CompanionType,
    var currentHp: Float,
    val maxHp: Float,
    var isDowned: Boolean = false,
    var lastAttackTime: Long = 0L,
    var isFacingLeft: Boolean = false,
    var isMoving: Boolean = false,
    var reviveProgress: Float = 0f,
    var chatBubbleText: String = "",
    var chatBubbleAge: Int = 0,
    var walkAnimFactor: Float = 0f
)

data class CoopLobbyInfo(
    val id: String,
    val name: String,
    val hostName: String,
    val currentPlayers: Int,
    val maxPlayers: Int,
    val ping: Int,
    val mapName: String,
    val hasCode: Boolean
)

data class EquipmentItem(
    val id: String,
    val name: String,
    val category: String, // "Weapon", "Armor", "Headgear", "Gauntlets", "Boots", "Accessory"
    val description: String,
    val statDesc: String,
    val cost: Int,
    val emoji: String,
    val bonusMight: Float = 0f,
    val bonusArmor: Float = 0f,
    val bonusSpeed: Float = 0f,
    val bonusMaxHp: Float = 0f,
    val bonusRegen: Float = 0f,
    val bonusMagnet: Float = 0f,
    val bonusGold: Float = 0f,
    val bonusLifesteal: Float = 0f,
    val bonusCooldown: Float = 0f,
    val specialEffectId: String = "",
    val weaponType: WeaponType? = null,
    val armorType: ArmorType? = null,
    val element: DamageElement = DamageElement.PHYSICAL
)

object EquipmentCatalog {
    fun findItem(rawId: String): EquipmentItem? {
        val cleanId = rawId.removeSuffix("_forged")
        val baseItem = items.find { it.id == cleanId } ?: return null
        return if (rawId.endsWith("_forged")) {
            baseItem.copy(
                id = rawId,
                name = baseItem.name + " (Forged)",
                cost = (baseItem.cost * 1.5f).toInt(),
                bonusMight = baseItem.bonusMight * 1.25f,
                bonusArmor = baseItem.bonusArmor * 1.25f,
                bonusSpeed = baseItem.bonusSpeed * 1.25f,
                bonusMaxHp = baseItem.bonusMaxHp * 1.25f,
                bonusRegen = baseItem.bonusRegen * 1.25f,
                bonusMagnet = baseItem.bonusMagnet * 1.25f,
                bonusGold = baseItem.bonusGold * 1.25f,
                bonusLifesteal = baseItem.bonusLifesteal * 1.25f,
                bonusCooldown = baseItem.bonusCooldown * 1.25f,
                statDesc = baseItem.statDesc + " (Forged +25%)"
            )
        } else {
            baseItem
        }
    }

    val items = listOf(
        // Weapons (10 Weapon Types)
        EquipmentItem(
            id = "dragon_slayer",
            name = "Dragon Slayer Greatsword",
            category = "Weapon",
            description = "A heavy legendary slab of metal forged in dragon fire.",
            statDesc = "Strength DMG +25%, Base Armor +1",
            cost = 250,
            emoji = "🗡️",
            bonusMight = 0.25f,
            bonusArmor = 1.0f,
            specialEffectId = "fire_splash",
            weaponType = WeaponType.GREATSWORD,
            element = DamageElement.FIRE
        ),
        EquipmentItem(
            id = "golden_relic_staff",
            name = "Golden Relic Staff",
            category = "Weapon",
            description = "An ancient staff emitting divine golden radiant warmth.",
            statDesc = "Strength DMG +10%, Cooldown Recast -12%, Magnet +25dp",
            cost = 400,
            emoji = "🔱",
            bonusMight = 0.10f,
            bonusCooldown = 0.12f,
            bonusMagnet = 25f,
            specialEffectId = "sunbeam_burst",
            weaponType = WeaponType.STAFF,
            element = DamageElement.LIGHT
        ),
        EquipmentItem(
            id = "void_scythe",
            name = "Executioner Void Scythe",
            category = "Weapon",
            description = "A reaping crescent blade harvested from the dark vacuum zone.",
            statDesc = "Strength DMG +35%",
            cost = 550,
            emoji = "☠️",
            bonusMight = 0.35f,
            specialEffectId = "execute_low_hp",
            weaponType = WeaponType.SCYTHE,
            element = DamageElement.DARK
        ),
        EquipmentItem(
            id = "nature_reaper_bow",
            name = "Nature Reaper Bow",
            category = "Weapon",
            description = "An emerald string bow drawing energy from ancient trees.",
            statDesc = "Strength DMG +15%, Movespeed +8%",
            cost = 300,
            emoji = "🏹",
            bonusMight = 0.15f,
            bonusSpeed = 0.08f,
            weaponType = WeaponType.BOW,
            element = DamageElement.WIND
        ),
        EquipmentItem(
            id = "phoenix_wand",
            name = "Phoenix Flame Wand",
            category = "Weapon",
            description = "A wand channeling pure embers of resurrection.",
            statDesc = "Strength DMG +20%, HP Recovery +0.4/sec",
            cost = 650,
            emoji = "🕯️",
            bonusMight = 0.20f,
            bonusRegen = 0.40f,
            weaponType = WeaponType.WAND,
            element = DamageElement.FIRE
        ),
        EquipmentItem(
            id = "mjolnir",
            name = "Mjolnir Shock Hammer",
            category = "Weapon",
            description = "Carries a continuous spark of direct lightning storms.",
            statDesc = "Strength DMG +40%, Armor +1.0",
            cost = 700,
            emoji = "🔨",
            bonusMight = 0.40f,
            bonusArmor = 1.0f,
            weaponType = WeaponType.HAMMER,
            element = DamageElement.LIGHTNING
        ),
        EquipmentItem(
            id = "venom_fang_dagger",
            name = "Venom Fang Dagger",
            category = "Weapon",
            description = "Quick curved blade coated with lethal swamp viper venom.",
            statDesc = "Strength DMG +18%, Cooldown -5%",
            cost = 200,
            emoji = "🗡️",
            bonusMight = 0.18f,
            bonusCooldown = 0.05f,
            weaponType = WeaponType.DAGGER,
            element = DamageElement.POISON
        ),
        EquipmentItem(
            id = "thunderbolt_spear",
            name = "Thunderbolt Spear",
            category = "Weapon",
            description = "A crackling javelin forged by sky-dwellers.",
            statDesc = "Strength DMG +22%, Movespeed +5%",
            cost = 450,
            emoji = "🔱",
            bonusMight = 0.22f,
            bonusSpeed = 0.05f,
            weaponType = WeaponType.SPEAR,
            element = DamageElement.LIGHTNING
        ),
        EquipmentItem(
            id = "tempest_katana",
            name = "Tempest Gale Katana",
            category = "Weapon",
            description = "Light folded steel that slices through wind current resistance.",
            statDesc = "Strength DMG +24%, Cooldown -8%",
            cost = 500,
            emoji = "⚔️",
            bonusMight = 0.24f,
            bonusCooldown = 0.08f,
            weaponType = WeaponType.KATANA,
            element = DamageElement.WIND
        ),
        EquipmentItem(
            id = "necronomicon_grimoire",
            name = "Void Codex Grimoire",
            category = "Weapon",
            description = "Bound in shadowy hide, contains ancient void calculations.",
            statDesc = "Strength DMG +30%, Max HP -10",
            cost = 600,
            emoji = "📖",
            bonusMight = 0.30f,
            bonusMaxHp = -10f,
            weaponType = WeaponType.GRIMOIRE,
            element = DamageElement.DARK
        ),

        // Armors (10 Armor Types)
        EquipmentItem(
            id = "elysian_plate",
            name = "Elysian Adamant Plate",
            category = "Armor",
            description = "Forged in clouds of high heaven, reflects heavy attacks.",
            statDesc = "Armor +3.5, Max HP +25",
            cost = 200,
            emoji = "🛡️",
            bonusArmor = 3.5f,
            bonusMaxHp = 25f,
            armorType = ArmorType.PLATE,
            element = DamageElement.LIGHT
        ),
        EquipmentItem(
            id = "archmage_robe",
            name = "Archmage Magic Robe",
            category = "Armor",
            description = "Infused with cold elemental crystals to absorb magic fields.",
            statDesc = "Armor +2.0, Cooldown -10%",
            cost = 300,
            emoji = "🥋",
            bonusArmor = 2.0f,
            bonusCooldown = 0.10f,
            armorType = ArmorType.ROBE,
            element = DamageElement.ICE
        ),
        EquipmentItem(
            id = "shadow_cloak",
            name = "Shadow Cloak of Azrael",
            category = "Armor",
            description = "A light velvet cape weaving together night and smoke.",
            statDesc = "Max HP +15, Movespeed +10%",
            cost = 350,
            emoji = "🧥",
            bonusMaxHp = 15f,
            bonusSpeed = 0.10f,
            specialEffectId = "dodge_chance",
            armorType = ArmorType.CLOAK,
            element = DamageElement.DARK
        ),
        EquipmentItem(
            id = "abyssal_skin",
            name = "Leviathan Abyssal Garb",
            category = "Armor",
            description = "Shimmering dragon scales that deflect pressure fields.",
            statDesc = "Armor +4.0, Magnet Range +20dp",
            cost = 500,
            emoji = "🥋",
            bonusArmor = 4.0f,
            bonusMagnet = 20f,
            armorType = ArmorType.SCALES,
            element = DamageElement.WATER
        ),
        EquipmentItem(
            id = "royal_gilded_mail",
            name = "Royal Gilded Mail",
            category = "Armor",
            description = "Thick interlocking golden rings that glow with protective force.",
            statDesc = "Armor +5.0, HP Recovery +0.25/sec",
            cost = 450,
            emoji = "🥋",
            bonusArmor = 5.0f,
            bonusRegen = 0.25f,
            specialEffectId = "periodic_shield",
            armorType = ArmorType.CHAINMAIL,
            element = DamageElement.PHYSICAL
        ),
        EquipmentItem(
            id = "steel_shield",
            name = "Iron Aegis Wall Shield",
            category = "Armor",
            description = "A giant reinforced square slab of carbonized steel.",
            statDesc = "Armor +6.0, Movespeed -5%",
            cost = 250,
            emoji = "🛡️",
            bonusArmor = 6.0f,
            bonusSpeed = -0.05f,
            armorType = ArmorType.SHIELD,
            element = DamageElement.PHYSICAL
        ),
        EquipmentItem(
            id = "gladiator_harness",
            name = "Gladiator Spike Harness",
            category = "Armor",
            description = "Thorny leather straps reflecting absolute aggression.",
            statDesc = "Strength DMG +15%, Armor +2.5",
            cost = 550,
            emoji = "🎽",
            bonusMight = 0.15f,
            bonusArmor = 2.5f,
            armorType = ArmorType.LEATHER,
            element = DamageElement.PHYSICAL
        ),
        EquipmentItem(
            id = "divine_vestment",
            name = "Divine Sacred Vestment",
            category = "Armor",
            description = "Pure gold fibers blessed by cathedral arch-priests.",
            statDesc = "Armor +2.5, HP Recovery +0.4/sec",
            cost = 400,
            emoji = "🥋",
            bonusArmor = 2.5f,
            bonusRegen = 0.40f,
            armorType = ArmorType.VESTMENT,
            element = DamageElement.LIGHT
        ),
        EquipmentItem(
            id = "shinobi_shozo",
            name = "Shinobi Shadow Shozo",
            category = "Armor",
            description = "Dark cloth tailored to hide poison vials and needles.",
            statDesc = "Movespeed +12%, Crit Chance +5%",
            cost = 380,
            emoji = "🥋",
            bonusSpeed = 0.12f,
            armorType = ArmorType.NINJA_GARB,
            element = DamageElement.POISON
        ),
        EquipmentItem(
            id = "barrier_core_armor",
            name = "Force Barrier Core Plate",
            category = "Armor",
            description = "Technological harness generating plasma shielding.",
            statDesc = "Armor +3.0, Max HP +30",
            cost = 600,
            emoji = "🛡️",
            bonusArmor = 3.0f,
            bonusMaxHp = 30f,
            armorType = ArmorType.FORCE_FIELD,
            element = DamageElement.LIGHTNING
        ),

        // Headgear
        EquipmentItem(
            id = "paladin_helm",
            name = "Paladin Golden Helm",
            category = "Headgear",
            description = "Full steel helmet with a beautiful red crest of conviction.",
            statDesc = "HP Recovery +0.50/sec, Armor +1.0",
            cost = 150,
            emoji = "🪖",
            bonusRegen = 0.50f,
            bonusArmor = 1.0f
        ),
        EquipmentItem(
            id = "sage_tiara",
            name = "Mage Sage Tiara",
            category = "Headgear",
            description = "Inlaid with focused lapis crystals to shorten spell recast reloads.",
            statDesc = "Cooldown Recast -10%, Max HP +10",
            cost = 250,
            emoji = "👑",
            bonusCooldown = 0.10f,
            bonusMaxHp = 10f
        ),
        EquipmentItem(
            id = "conqueror_crown",
            name = "Crown of the Conqueror",
            category = "Headgear",
            description = "A majestic crown radiating absolute command and authority.",
            statDesc = "Strength DMG +15%, Gold Collector +15%",
            cost = 450,
            emoji = "✨",
            bonusMight = 0.15f,
            bonusGold = 0.15f
        ),

        // Gauntlets
        EquipmentItem(
            id = "steel_bracers",
            name = "Heavy Steel Bracers",
            category = "Gauntlets",
            description = "Heavy solid arm guards that boost weapon repulsion power.",
            statDesc = "Armor +1.5, Weapon Repulsion Knockback +15",
            cost = 120,
            emoji = "🧤",
            bonusArmor = 1.5f,
            specialEffectId = "bonus_knockback"
        ),
        EquipmentItem(
            id = "spectral_gloves",
            name = "Gloves of Spectral Alacrity",
            category = "Gauntlets",
            description = "Fine-threaded silk gloves vibrating with spectral attack tempo.",
            statDesc = "Cooldown -8%, Strength DMG +5%",
            cost = 220,
            emoji = "⚡",
            bonusCooldown = 0.08f,
            bonusMight = 0.05f
        ),
        EquipmentItem(
            id = "titan_fists",
            name = "Titan Power Gauntlets",
            category = "Gauntlets",
            description = "Massive stone fists carrying earthen kinetic potential energy.",
            statDesc = "Strength DMG +15%, Armor +2.0",
            cost = 380,
            emoji = "🥊",
            bonusMight = 0.15f,
            bonusArmor = 2.0f
        ),

        // Boots
        EquipmentItem(
            id = "wing_sandals",
            name = "Swift Wing Sandals",
            category = "Boots",
            description = "Light leather footmuffs surrounded by fluttering dream feathers.",
            statDesc = "Movespeed +15%",
            cost = 150,
            emoji = "👟",
            bonusSpeed = 0.15f
        ),
        EquipmentItem(
            id = "bouncy_boots",
            name = "Bouncy Spring Boots",
            category = "Boots",
            description = "Infused with raw slime springiness! Bounce bounce bouncy wouncy!",
            statDesc = "Movespeed +10%, Constant Satisfying Walk Super-Bounce!",
            cost = 260,
            emoji = "🥾",
            bonusSpeed = 0.10f,
            specialEffectId = "super_bounce"
        ),
        EquipmentItem(
            id = "pegasus_greaves",
            name = "Pegasus Astral Greaves",
            category = "Boots",
            description = "Star metal armor plate that allows floating slightly over flooring bumps.",
            statDesc = "Magnet Range +40dp, Movespeed +12%, Stardust Particle trail",
            cost = 400,
            emoji = "👢",
            bonusMagnet = 40f,
            bonusSpeed = 0.12f,
            specialEffectId = "stardust_trail"
        ),

        // Accessories
        EquipmentItem(
            id = "lucky_coin",
            name = "Merchant Lucky Coin",
            category = "Accessory",
            description = "A golden coin displaying a laughing face, attracts wealth.",
            statDesc = "Gold Coins Reward Boosted +22%",
            cost = 150,
            emoji = "🪙",
            bonusGold = 0.22f
        ),
        EquipmentItem(
            id = "crimson_ring",
            name = "Vampiric Crimson Ring",
            category = "Accessory",
            description = "Carries a brilliant dark ruby drop that hungers for lifeforce.",
            statDesc = "Weapon strike Lifesiphoning chance +7%",
            cost = 300,
            emoji = "💍",
            bonusLifesteal = 0.07f
        ),
        EquipmentItem(
            id = "eternal_amulet",
            name = "Amulet of Eternal Rest",
            category = "Accessory",
            description = "Holds an undying sacred breath. Restores life when struck down.",
            statDesc = "Gives 1x Revival per run with 50% HP",
            cost = 500,
            emoji = "📿",
            specialEffectId = "revival_charge"
        ),
        EquipmentItem(
            id = "void_cleaver",
            name = "Void Cleaver Axe",
            category = "Weapon",
            description = "A massive distortion heavy axe that slices space-time.",
            statDesc = "Strength DMG +28%, Cooldown -8%",
            cost = 600,
            emoji = "🪓",
            bonusMight = 0.28f,
            bonusCooldown = 0.08f
        ),
        EquipmentItem(
            id = "aether_mask",
            name = "Aether Techno Goggles",
            category = "Headgear",
            description = "A dynamic helmet visor reading tactical weak spots.",
            statDesc = "Cooldown -15%, Movespeed +5%",
            cost = 480,
            emoji = "🥽",
            bonusCooldown = 0.15f,
            bonusSpeed = 0.05f
        ),
        EquipmentItem(
            id = "shun_goku_band",
            name = "Asura Demon Bandana",
            category = "Headgear",
            description = "Forbidden wrap locking the wearer into dark bloodbath trances.",
            statDesc = "Strength DMG +22%, HP Recovery -0.1/sec",
            cost = 520,
            emoji = "🧣",
            bonusMight = 0.22f,
            bonusRegen = -0.10f
        ),
        EquipmentItem(
            id = "aether_gaunts",
            name = "Aether Mechanoid Fists",
            category = "Gauntlets",
            description = "Heavy pneumatic dynamic piston punches.",
            statDesc = "Armor +3.0, Cooldown -5%",
            cost = 460,
            emoji = "🦾",
            bonusArmor = 3.0f,
            bonusCooldown = 0.05f
        ),
        EquipmentItem(
            id = "reaper_touch",
            name = "Death Touch Mittens",
            category = "Gauntlets",
            description = "Soft black leather and cold spiritual energy.",
            statDesc = "Strike Lifesiphoning +5%, Strength DMG +10%",
            cost = 510,
            emoji = "🧤",
            bonusLifesteal = 0.05f,
            bonusMight = 0.10f
        ),
        EquipmentItem(
            id = "hover_soles",
            name = "Hover Mech Soles",
            category = "Boots",
            description = "Hovering dynamos canceling out gravity resistance streams.",
            statDesc = "Movespeed +20%",
            cost = 530,
            emoji = "🛞",
            bonusSpeed = 0.20f
        ),
        EquipmentItem(
            id = "gravity_boots",
            name = "Anti-Gravity Legguards",
            category = "Boots",
            description = "Stabilized plates that ground your footing in all vacuums.",
            statDesc = "Movespeed +12%, Armor +2.0",
            cost = 580,
            emoji = "🥾",
            bonusSpeed = 0.12f,
            bonusArmor = 2.0f
        ),
        EquipmentItem(
            id = "aether_core",
            name = "Aether Plasma Core",
            category = "Accessory",
            description = "Highly reactive fluid engine boosting cellular outputs.",
            statDesc = "Strength DMG +15%, Cooldown -12%",
            cost = 600,
            emoji = "🔮",
            bonusMight = 0.15f,
            bonusCooldown = 0.12f
        ),
        EquipmentItem(
            id = "ouroboros_loop",
            name = "Ouroboros Infinite Ring",
            category = "Accessory",
            description = "A snake eating its tail symbol of eternal recovery cycles.",
            statDesc = "HP Recovery +0.6/sec, Max HP +15",
            cost = 620,
            emoji = "💍",
            bonusRegen = 0.60f,
            bonusMaxHp = 15f
        )
    )
}

object PassiveAbilityCatalog {
    val passives = listOf(
        PassiveAbility("arrow_storm", "Ethereal Arrow Storm", "Gain signature arrow skill or boost projectile density.", "icon_1"),
        PassiveAbility("flame_ring", "Flame Nova Ring", "Triggers floating explosive space expander orb rings of fire.", "icon_2"),
        PassiveAbility("holy_cross", "Holy Cross Shield", "Unleashes bouncing boomerang golden crosses.", "icon_3"),
        PassiveAbility("sun_ray", "Sun Ray Zap", "Spawns heavy fire flashes over nearby hostiles.", "icon_4"),
        PassiveAbility("void_rift", "Gravitational Void Rift", "Spawns a purple black hole sucking enemies in and dealing continuous ticking damage.", "icon_15"),
        PassiveAbility("frost_nova", "Frost Core Nova", "Renders horizontal frozen waves, completely freezing enemies and dealing splash damage.", "icon_16"),
        PassiveAbility("meteor_strike", "Cataclysmic Meteor Strike", "Summons slow-falling fire meteors causing massive splash explosions upon collision.", "icon_17"),
        PassiveAbility("electric_shock", "Coil Chain Lightning", "Shoots electrical chain bolts jumping through up to 3 monsters, stunning them.", "icon_18"),
        PassiveAbility("toxic_cloud", "Acidic Toxic Cloud", "Spawns green poisonous gas fields dealing corrosive damage over time on the ground.", "icon_19"),
        PassiveAbility("fire_nova", "Infernal Fire Nova", "Emits an expanding ring of piercing fireballs.", "icon_fire_nova"),
        PassiveAbility("ice_boom", "Cryo Ice Boom", "Shoots a freezing projectile that explodes and chills.", "icon_ice_boom"),
        PassiveAbility("frost_touch", "Frost Touch CC", "Freezes up to 5 random enemies solid in blocks of ice.", "icon_frost_touch"),
        PassiveAbility("raikiri", "Raikiri Pierce Beam", "Fires a wide piercing lightning laser in a straight line.", "icon_raikiri"),
        PassiveAbility("thunder_roar", "Thunder Roar Stun", "Triggers a sonic soundwave that damages and stuns close enemies.", "icon_thunder_roar"),
        PassiveAbility("monsoon_flux", "Monsoon Flux Storm", "Summons a localized water rainstorm dealing tick damage.", "icon_monsoon_flux"),
        PassiveAbility("flame_trail", "Blazing Flame Trail", "Leaves pools of fire behind you as you run.", "icon_flame_trail"),
        PassiveAbility("ice_armor", "Glacial Ice Armor", "Stiffens armor to slow down melee attackers.", "icon_ice_armor"),
        PassiveAbility("might", "Alchemist might", "All outgoing damage and impacts are amplified by 10%.", "icon_5"),
        PassiveAbility("armor", "Fortress mail", "Take reduced damage from close combat collisions (-1.5 per hit).", "icon_6"),
        PassiveAbility("speed", "Fleetfoot aura", "Agile leg speed moves you 8% faster on floor terrain.", "icon_7"),
        PassiveAbility("regen", "Vitality restore", "Slowly triggers passive cell self-regeneration (+0.5/sec).", "icon_8"),
        PassiveAbility("siphon", "Vampiric touch", "Weapons have a 4% chance to lifesteal 2 health when hitting foes.", "icon_9"),
        PassiveAbility("greed", "Merchant's luck", "All gold and dollar chest yields inside the run are boosted +20%.", "icon_10"),
        PassiveAbility("growth", "Scholar book", "Earn 15% experience bonus from collected gemstones.", "icon_11"),
        PassiveAbility("haste", "Chrono sand clock", "Ability recast periods and cooling are accelerated by 6%.", "icon_12"),
        PassiveAbility("overforce", "Shockwave boots", "Blows monsters backwards with increased visual impact (+25%).", "icon_13"),
        PassiveAbility("ignite", "Sulfura spark", "All standard hits ignite targets dealing extra flame ticks.", "icon_14")
    )
}

