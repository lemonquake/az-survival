package com.example.ui

import androidx.compose.foundation.*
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.data.SaveState
import com.example.viewmodel.GameViewModel
import com.example.model.ScreenState

@Composable
fun EncyclopediaScreen(viewModel: GameViewModel, saveState: SaveState?) {
    // Tab categorization index: 0 = Heroes, 1 = Monsters, 2 = Companions, 3 = Passives
    var currentTab by remember { mutableStateOf(0) }
    
    val discoveredMonsters = remember(saveState) {
        saveState?.encounteredMonsters?.split(",")?.map { it.trim() }?.toSet() ?: emptySet()
    }
    val discoveredAbilities = remember(saveState) {
        saveState?.encounteredAbilities?.split(",")?.map { it.trim() }?.toSet() ?: emptySet()
    }
    val discoveredHeroes = remember(saveState) {
        saveState?.encounteredHeroes?.split(",")?.map { it.trim() }?.toSet() ?: emptySet()
    }
    val discoveredCompanions = remember(saveState) {
        saveState?.encounteredCompanions?.split(",")?.map { it.trim() }?.toSet() ?: emptySet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkWoodColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        // Navigation Heading
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.navigateTo(ScreenState.MainMenu) },
                modifier = Modifier.background(Color.White.copy(0.08f), RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = ImmersiveTextMain)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("THE MONSTER BOOK", color = DeepGoldColor, fontSize = 18.sp, fontWeight = FontWeight.Black)
                Text("View comprehensive stats of legendary monsters and heroes", color = ImmersiveTextSecondary, fontSize = 11.sp)
            }
        }

        // Horizontal Category Tabs
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("HEROES 🧙‍♂️", "MONSTERS 👾", "PETS 🐾", "ABILITIES ✨").forEachIndexed { i, label ->
                val active = currentTab == i
                Button(
                    onClick = { currentTab = i },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active) DeepGoldColor else Color(0xFF1E140B)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.weight(1f).height(38.dp)
                ) {
                    Text(
                        text = label,
                        color = if (active) Color.Black else ImmersiveTextMain,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // Content lists displaying details
        Box(modifier = Modifier.weight(1.0f)) {
            when (currentTab) {
                0 -> {
                    // TAB 0: Playable Heroes
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(HeroType.values().toList()) { hero ->
                            WoodGoldCard(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = "Hero", tint = LightGoldColor, modifier = Modifier.size(24.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(hero.displayName.uppercase(), color = hero.primaryColor, fontSize = 15.sp, fontWeight = FontWeight.Black)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = when (hero) {
                                        HeroType.AZRIN -> "Azrin is the legendary warrior of the Eastern Citadel. Standard ranged attacks are integrated, but she is also armed with the Dual Melee Slash passive that visually cuts down encroaching monstrosities."
                                        HeroType.AZRAEL -> "Azrael is a mystical death shadow priest apprentice with fast movements, wielding a ranged projectile scepter of the deep abyss."
                                        HeroType.EZEKIEL -> "Ezekiel is an earth shielder apprentice boy, utilizing golden boomerang cross arrays to fend off massive monster groups."
                                        HeroType.RAPHAEL -> "Raphael is a scholar from the high cathedral, manipulating celestial fire rings to vaporize the zombie and bat hordes."
                                        HeroType.AZAZEL -> "Azazel the Dark Light is a mystical shadow sorcerer commanding the dark arts, channeling black hole voids and cosmic light scepters."
                                        HeroType.ONNEL -> "Onnel is the Holy Paladin knight, protected by light. Wields a giant gold hammer and automatically casts high-potency self-healing when health drops below critical levels."
                                        HeroType.GREGGY -> "Greggy is the stalwart Templar Knight of the order, commanding Footmen summons to defend and strike side-by-side in battle."
                                        HeroType.ALJAY -> "Aljay is the supreme Ether Shogun, utilizing dual lightning katanas and triggering advanced electric attacks."
                                    },
                                    color = ImmersiveTextSecondary,
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        Column {
                                            Text("BASE HEALTH", color = ImmersiveTextSecondary, fontSize = 10.sp)
                                            Text("${hero.baseHp.toInt()} HP", color = ImmersiveTextMain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        Column {
                                            Text("VELOCITY", color = ImmersiveTextSecondary, fontSize = 10.sp)
                                            Text("${(hero.baseSpeed * 40).toInt()} Slayers", color = ImmersiveTextMain, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Box(modifier = Modifier.weight(1.5f)) {
                                        Column {
                                            Text("SIGNATURE", color = ImmersiveTextSecondary, fontSize = 10.sp)
                                            Text(hero.activeAbilityId.replace("_", " ").uppercase(), color = DeepGoldColor, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // TAB 1: Battle Monsters
                    val monsters = listOf(
                        MonsterType.BAT,
                        MonsterType.SLIME,
                        MonsterType.SKELETON,
                        MonsterType.GHOST,
                        MonsterType.ZOMBIE,
                        MonsterType.SPIDER,
                        MonsterType.GOBLIN,
                        MonsterType.MAGE,
                        MonsterType.ELEMENTAL,
                        MonsterType.ORC,
                        MonsterType.DRAGON_WHELP,
                        MonsterType.MUMMY,
                        MonsterType.VAMPIRE,
                        MonsterType.WEREWOLF,
                        MonsterType.KNIGHT,
                        MonsterType.ELITE_BOSS
                    )
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(monsters) { m ->
                            WoodGoldCard(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.BugReport, contentDescription = m.displayName, tint = m.color, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(m.displayName.uppercase(), color = ImmersiveTextMain, fontSize = 15.sp, fontWeight = FontWeight.Black)
                                    }
                                    Text("DISCOVERED ✔", color = Color(0xFF81C784), fontSize = 10.sp, fontWeight = FontWeight.Black)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = when(m) {
                                        MonsterType.BAT -> "Fast aerial rodents that swarm in massive, quick columns, confusing your defensive barriers."
                                        MonsterType.SLIME -> "Acidic bubble blobs that split into smaller forms and self-replicate upon collision."
                                        MonsterType.SKELETON -> "Restless bone soldiers wielding brittle blades, targeting the hero with continuous aggro collisions."
                                        MonsterType.GHOST -> "Phasing specters that pass through obstacles and float slowly towards your position."
                                        MonsterType.ZOMBIE -> "Slow, decay-ridden walkers with massive health capacity. Hard to pierce and knockback."
                                        MonsterType.SPIDER -> "Poisonous creepers that crawl at high speeds, aiming to capture you in webbing."
                                        MonsterType.GOBLIN -> "Agile, gold-stealing thieves that sprint away when attacked but deal nasty swift cuts."
                                        MonsterType.MAGE -> "Dark summoners emitting fire flashes periodically over nearby positions."
                                        MonsterType.ELEMENTAL -> "Living crystalline energy aggregates pulsing magnetic force and projectile shocks."
                                        MonsterType.ORC -> "Enormous heavy vanguard units that run fast when low on vitality, acting as shield splitters."
                                        MonsterType.DRAGON_WHELP -> "Young winged dragons that spit fire chunks towards the player's coordinate vectors."
                                        MonsterType.MUMMY -> "Ancient wrapped dead walkers inflicting curses and slowing player speed."
                                        MonsterType.VAMPIRE -> "Sinister bloodlord speedsters that siphon your health upon landing claws."
                                        MonsterType.WEREWOLF -> "Lycantropic beasts that rage into hyper-sprint mode when low on hp."
                                        MonsterType.KNIGHT -> "Undead armored paladins wielding divine tower shields blocking physical projectiles."
                                        else -> "The ultimate ancient demon tyrant boss carrying unmatched health pools, triggering intense screen warning."
                                    },
                                    color = ImmersiveTextSecondary,
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("BASE HEALTH", color = ImmersiveTextSecondary, fontSize = 9.sp)
                                        Text("${m.maxHp.toInt()} HP", color = ImmersiveTextMain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("DAMAGE", color = ImmersiveTextSecondary, fontSize = 9.sp)
                                        Text("${m.damage.toInt()} HP/collision", color = ImmersiveTextMain, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("XP REWARD", color = ImmersiveTextSecondary, fontSize = 9.sp)
                                        Text("+${m.xpReward} XP", color = DeepGoldColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // TAB 2: Companions
                    val companionsList = CompanionType.values().toList()
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(companionsList) { pet ->
                            WoodGoldCard(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Pets, contentDescription = pet.name, tint = LightGoldColor, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(pet.name.replace("_", " ").uppercase(), color = pet.color, fontSize = 15.sp, fontWeight = FontWeight.Black)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = when(pet) {
                                        CompanionType.GRIMMY -> "Brings deep owl wisdom to the run. Passively magnifies your magnetic collection pickup range by +45%."
                                        CompanionType.FENIX -> "Emits sacred solar sparks and rejuvenates health. Grants of +15% damage potential to all active weapons."
                                        CompanionType.GOLEM -> "A rocky mountain protector built to withstand physical damage, absorbing +2 close combat damage per collision."
                                        CompanionType.PIXIE -> "A forest nature pixie utilizing spell time manipulation. Speeds weapon recharge and cooling periods by +12%."
                                        CompanionType.PANDA -> "A cute panda holding a bamboo stalk. Grants the player a +15% raw Might increase."
                                        CompanionType.DRAGONET -> "A mini golden dragonet that spits homing fireballs to seek out and ignite nearby enemies."
                                        CompanionType.FROSTY -> "An animated ice cube companion. Emits cold pulses that slow and freeze surrounding targets."
                                        CompanionType.VOID_NEKO -> "A floating celestial cat. Boosts magnet collection range by pulling experience gems and gold coins closer."
                                        CompanionType.CYBER_PUP -> "A highly advanced mechanoid sentinel. Emits electrical shockwave stun pulses dealing lightning damage."
                                        CompanionType.GOLD_PIGGY -> "A wealthy, crown-wearing pig. Boosts gold coin yields by +50% and heals player HP periodically."
                                        CompanionType.GOOPY -> "A vibrant translucent neon slime. Continuously drips acidic poison puddles on the ground to melt hostiles."
                                        CompanionType.SHADOW_OWL -> "A nocturnal shadow owl. Emits a spectral slow aura and amplifies all damage dealt to surrounding foes."
                                    },
                                    color = ImmersiveTextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
                3 -> {
                    // TAB 3: Passive Abilities Codex
                    val mockPassives = listOf(
                        Triple("arrow_storm", "Arrow Storm Density", "Significantly increases projectile velocity, pierce and rate."),
                        Triple("flame_ring", "Flame Ring Expander", "Adds spinning thermal orbits surrounding the player."),
                        Triple("holy_cross", "Holy Cross Boomerang", "Fires rotating crosses that return with extra knockback."),
                        Triple("sun_ray", "Sun Ray Precision", "Discharges instant vertical lightning shafts onto the boss."),
                        Triple("might", "Alchemist Might Medal", "Increases raw outgoing force impacts and scaling damage."),
                        Triple("armor", "Fortress Mail Guard", "Absorbs incoming physical collisons reducing hit points lost."),
                        Triple("regen", "Vitality Cell Restore", "Continuously repairs health points tick after tick on the field."),
                        Triple("siphon", "Vampiric Touch Skill", "Steals health pools on critical projectile overlaps."),
                        Triple("greed", "Merchant Gold Pocket", "Amplifies gold coins dropped on monster destruction."),
                        Triple("growth", "Scholar XP Wisdom", "Maximizes rate of level progression, boosting gem yield.")
                    )

                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(mockPassives) { passive ->
                            WoodGoldCard(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(passive.second.uppercase(), color = ImmersiveTextMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text("UNLOCKED ✨", color = LightGoldColor, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(passive.third, color = ImmersiveTextSecondary, fontSize = 12.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Stat Upgrade Limit: Level 5 Max", color = DeepGoldColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
