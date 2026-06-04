package com.example.model

import androidx.compose.ui.graphics.Color

enum class MapTheme(
    val id: String,
    val displayName: String,
    val primaryBgColor: Color,
    val secondaryBgColor: Color,
    val floorTileHash: Int,
    val description: String
) {
    FOREST("forest", "Whispering Forest", Color(0xFF1B2E15), Color(0xFF233B18), 0, "Calm green grasslands. Minor undead stalkers."),
    VOLCANIC("volcanic", "Scorched Volcano", Color(0xFF2C1005), Color(0xFF3E1708), 1, "Fiery magma grounds. High speed hell beasts."),
    ICE_TUNDRA("ice", "Frost Ice Tundra", Color(0xFF152A38), Color(0xFF1B4F72), 2, "Hypothermic arctic ice fields. Slow moving mummy titans."),
    ACID_SWAMP("acid", "Acidic Pit Ruins", Color(0xFF1F2F1F), Color(0xFF142414), 3, "Corrosive waste channels. Giant insectoid swarms."),
    DARK_OBBLI("temple", "Golden Crypt", Color(0xFF0C0805), Color(0xFF1E140B), 4, "Royal tomb vaults. Final Overlord Elite guards."),
    CASTLE_RUINS("castle", "Castle Ruins", Color(0xFF22252A), Color(0xFF2E323A), 5, "Crumbling dark stone ramparts. Haunted gargoyle patrols."),
    DEEP_JUNGLE("jungle", "Deep Jungle", Color(0xFF0B1F0D), Color(0xFF143017), 6, "Lush overgrown rainforest canopies. Venomous forest beasts."),
    ANCIENT_RUINS("ancient", "Ancient Desert Ruins", Color(0xFF37291A), Color(0xFF4C3A27), 7, "Crumbling sandstone monuments and dust storm traps."),
    CRYSTAL_PALACE("crystal", "Crystal Palace", Color(0xFF0C2430), Color(0xFF123447), 8, "Shimmering geometric crystal floors and glass corridors."),
    ABYSS_VOID("abyss", "Abyssal Void Rift", Color(0xFF0D051A), Color(0xFF1A0A32), 9, "Floating dark stellar space particles. Gravity anomaly storms."),
    SUNKEN_LAGOON("lagoon", "Sunken Lagoon", Color(0xFF021726), Color(0xFF062B44), 10, "Submerged coral reefs and dynamic neon water caverns."),
    CLOUD_SPIRE("spire", "Skyland Spire", Color(0xFF2B3A4A), Color(0xFF374D63), 11, "High altitude windy sky bridges of the ancients."),
    SHADOW_FEN("fen", "Midnight Shadow Fen", Color(0xFF0E0B19), Color(0xFF191330), 12, "Deep swamp mist obscuring sight. Poisonous night spores."),
    MEK_LAB("mek", "Aether Mechanoid Lab", Color(0xFF1A2226), Color(0xFF27333B), 13, "Humming copper machinery, pipes, and electrical coils."),
    COSMIC_CORRIDOR("cosmic", "Cosmic Singularity", Color(0xFF050212), Color(0xFF11072F), 14, "Swirling star nebulas and reality-warping void zones.")
}

sealed interface ScreenState {
    object MainMenu : ScreenState
    object HeroSelect : ScreenState
    object CompanionSelect : ScreenState
    object ActiveGame : ScreenState
    object GameOver : ScreenState
    object GameVictory : ScreenState
    object Shop : ScreenState
    object CoopLobby : ScreenState
    object Encyclopedia : ScreenState
    object BlackMarket : ScreenState
    object Town : ScreenState
    object Marketplace : ScreenState
    object LeodonesResidence : ScreenState
}
