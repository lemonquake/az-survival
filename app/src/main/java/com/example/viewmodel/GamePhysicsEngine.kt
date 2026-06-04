package com.example.viewmodel

import androidx.compose.ui.graphics.Color
import com.example.model.*
import com.example.data.SaveState
import com.example.data.parseHeroElementAffinities
import com.example.data.parseItemImbuements
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

object GamePhysicsEngine {

    fun update(vm: GameViewModel) {
        vm.gameTimeTicks++
        vm.tickTimerCycle += 0.016f

        if (vm.dashCooldownTicks > 0) vm.dashCooldownTicks--
        if (vm.dashDurationTicks > 0) vm.dashDurationTicks--
        if (vm.onnelHealCooldownTicks > 0) vm.onnelHealCooldownTicks--

        // Decay Screenshake
        if (vm.screenshakeIntensity > 0.1f) {
            vm.screenshakeX = (Random.nextFloat() * 2f - 1f) * vm.screenshakeIntensity
            vm.screenshakeY = (Random.nextFloat() * 2f - 1f) * vm.screenshakeIntensity
            vm.screenshakeIntensity *= 0.9f
        } else {
            vm.screenshakeX = 0f
            vm.screenshakeY = 0f
            vm.screenshakeIntensity = 0f
        }

        // Decrement Cooldown and tick Active Ultimates
        if (vm.ultimateCooldownTicks > 0L) vm.ultimateCooldownTicks--
        if (vm.ultimateActiveDurationTicks > 0L) {
            vm.ultimateActiveDurationTicks--
            vm.updateActiveUltimateTick()
        }

        val pStore = vm.saveState.value ?: SaveState()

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
        ).mapNotNull { id -> EquipmentCatalog.findItem(id) }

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

        val affinityLvl = vm.getHeroElementLevel(vm.selectedHero)
        val isAscended = affinityLvl >= 50
        val ascensionMightBonus = if (isAscended) 0.35f else 0.0f

        // Retrieve stat multipliers from Roguelike shop & Town upgrades
        val strengthMultiplier = vm.selectedHero.baseMight * (1f + pStore.statStrength * 0.1f + pStore.townStrengthObeliskLevel * 0.05f + eqMight + ascensionMightBonus)
        val livenessIntelligence = (1f + pStore.statIntelligence * 0.1f) * (1f + (vm.passiveAbilitiesMap["might"] ?: 0) * 0.08f)
        val armorBonus = vm.selectedHero.baseArmor + (pStore.townGuardTowerLevel * 1f) + eqArmor
        val agilityMovespeedBonus = pStore.statAgility * 0.02f
        val speedAscensionMult = if (isAscended) 1.15f else 1.0f
        val speedMult = vm.selectedHero.baseSpeed * (1f + pStore.statMovespeed * 0.05f + agilityMovespeedBonus + eqSpeed) * speedAscensionMult
        val pixieMagnet = if (vm.selectedCompanion == CompanionType.PIXIE) (50f + (vm.getPetLevel(CompanionType.PIXIE) - 1) * 10f) else 0f
        val voidNekoMagnet = if (vm.selectedCompanion == CompanionType.VOID_NEKO) (80f + (vm.getPetLevel(CompanionType.VOID_NEKO) - 1) * 20f) else 0f
        val magnetRange = 100f + (pStore.statDexterity * 20f) + (pStore.townAuraObeliskLevel * 15f) + pixieMagnet + voidNekoMagnet + eqMagnet
        val baseRegen = vm.selectedHero.baseRegen + (pStore.statWisdom * 0.15f) + eqRegen
        val baseMpRegen = 2f + pStore.statWisdom * 0.5f // MP recovery per second

        // Passive In-Run upgrades modifier application
        val blessingMight = if (pStore.activeBlessingType == "might" && pStore.activeBlessingRunsLeft > 0) 0.15f else 0f
        val inRunMightMod = 1f + (vm.passiveAbilitiesMap["might"] ?: 0) * 0.1f + blessingMight
        val inRunArmorMod = (vm.passiveAbilitiesMap["armor"] ?: 0) * 1.5f
        val blessingSpeed = if (pStore.activeBlessingType == "speed" && pStore.activeBlessingRunsLeft > 0) 0.15f else 0f
        val inRunSpeedMod = 1f + (vm.passiveAbilitiesMap["speed"] ?: 0) * 0.08f + blessingSpeed
        val inRunRegenMod = (vm.passiveAbilitiesMap["regen"] ?: 0) * 0.5f
 
        // Apply equipment and Chrono Spire cooldown reductions to haste as well
        val blessingHaste = if (pStore.activeBlessingType == "haste" && pStore.activeBlessingRunsLeft > 0) 0.15f else 0f
        val ascensionHasteBonus = if (isAscended) 0.15f else 0.0f
        val rawHaste = (vm.passiveAbilitiesMap["haste"]?.times(0.06f) ?: 0f) + (pStore.statAttackSpeed * 0.04f) + (pStore.statWisdom * 0.03f) + (pStore.townChronoSpireLevel * 0.02f) + eqCooldown + blessingHaste + ascensionHasteBonus

        val pandaLvl = if (vm.selectedCompanion == CompanionType.PANDA) vm.getPetLevel(CompanionType.PANDA) else 0
        val companionMightBonus = if (pandaLvl > 0) (0.15f + (pandaLvl - 1) * 0.05f) else 0f
        val livenessMight = strengthMultiplier * (inRunMightMod + companionMightBonus)
        val golemLvl = if (vm.selectedCompanion == CompanionType.GOLEM) vm.getPetLevel(CompanionType.GOLEM) else 0
        val companionArmorBonus = if (golemLvl > 0) (3f + (golemLvl - 1) * 1f) else 0f
        val livenessArmor = armorBonus + inRunArmorMod + companionArmorBonus
        val livenessSpeed = speedMult * inRunSpeedMod
        val livenessRegen = baseRegen + inRunRegenMod
        
        // Dynamically update max HP and max MP based on equipped items in real-time
        var currentEqMaxHp = 0f
        eqItems.forEach { item ->
            currentEqMaxHp += item.bonusMaxHp
        }
        val currentBlessingHpBonus = if (pStore.activeBlessingType == "health" && pStore.activeBlessingRunsLeft > 0) 0.25f else 0f
        val ascensionHpMult = if (isAscended) 0.15f else 0.0f
        val currentHpMult = 1f + pStore.statHP * 0.1f + currentBlessingHpBonus + ascensionHpMult
        val targetMaxHp = (vm.selectedHero.baseHp * currentHpMult) + currentEqMaxHp
        if (vm.playerMaxHp != targetMaxHp) {
            val ratio = if (vm.playerMaxHp > 0f) vm.playerHp / vm.playerMaxHp else 1.0f
            vm.playerMaxHp = targetMaxHp
            vm.playerHp = (vm.playerMaxHp * ratio).coerceIn(1f, vm.playerMaxHp)
        }

        val targetMaxMp = 50f + pStore.statMp * 15f + (pStore.statWisdom * 15f)
        if (vm.playerMaxMp != targetMaxMp) {
            val ratio = if (vm.playerMaxMp > 0f) vm.playerMp / vm.playerMaxMp else 1.0f
            vm.playerMaxMp = targetMaxMp
            vm.playerMp = (vm.playerMaxMp * ratio).coerceIn(0f, vm.playerMaxMp)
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
        if (hasPeriodicShield && !vm.isShieldActive && vm.gameTimeTicks - vm.lastShieldBreakTick >= 1200L) {
            vm.isShieldActive = true
            vm.spawnFlashDamageFloatingText("💎 PROTECTIVE SHIELD LAYER ON!", vm.playerX, vm.playerY - 30f, Color(0xFF00E5FF))
        }

        // Stardust Trail particles
        val hasStardustTrail = eqItems.any { it.specialEffectId == "stardust_trail" }
        if (hasStardustTrail && vm.isMoving && vm.gameTimeTicks % 12 == 0L) {
            synchronized(vm.particles) {
                vm.particles.safeAdd(
                    Particle(
                        x = vm.playerX + Random.nextFloat() * 20f - 10f,
                        y = vm.playerY + 15f,
                        vx = Random.nextFloat() * 1f - 0.5f,
                        vy = Random.nextFloat() * -1f - 0.5f,
                        color = Color(0xFFE0F7FA),
                        size = Random.nextFloat() * 4f + 1.5f
                    )
                )
            }
        }

        // Flame Trail logic
        val flameTrailLvl = vm.passiveAbilitiesMap["flame_trail"]
        if (flameTrailLvl != null && vm.isMoving && vm.gameTimeTicks % 12 == 0L) {
            val durationMs = 400L + flameTrailLvl * 120L
            synchronized(vm.groundSpellPools) {
                vm.groundSpellPools.safeAdd(
                    GroundSpellPool(
                        id = vm.nextId(),
                        x = vm.playerX,
                        y = vm.playerY + 12f,
                        radius = 45f + flameTrailLvl * 5f,
                        damagePerTick = (4f + flameTrailLvl * 2f) * livenessMight,
                        lifeSpanMs = durationMs,
                        creationTime = System.currentTimeMillis(),
                        sourceId = "flame_trail",
                        color = Color(0xFFFF5722)
                    )
                )
            }
            synchronized(vm.particles) {
                repeat(3) {
                    vm.particles.safeAdd(
                        Particle(
                            x = vm.playerX + Random.nextFloat() * 20f - 10f,
                            y = vm.playerY + 12f,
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
        if (!vm.isPaused && !vm.isPlayerDowned) {
            if (!vm.bossSpawnedForCurrentStage) {
                vm.runStageTicks++
                if (vm.runStageTicks >= 2400L) { // 40 seconds survival to spawn boss
                    vm.bossSpawnedForCurrentStage = true
                    vm.spawnStageBossEncounter()
                }
            } else {
                val hasCurrentBossAlive = synchronized(vm.activeMonsters) {
                    vm.activeMonsters.any { m -> vm.isBossType(m.monsterType) }
                }
                if (!hasCurrentBossAlive && !vm.showPortals) {
                    vm.playerCoinsCollected += 150
                    
                    // Clear active battle fields
                    synchronized(vm.activeMonsters) { vm.activeMonsters.safeClear() }
                    synchronized(vm.activeProjectiles) { vm.activeProjectiles.safeClear() }
                    synchronized(vm.groundSpellPools) { vm.groundSpellPools.safeClear() }
                    synchronized(vm.particles) { vm.particles.safeClear() }
                    synchronized(vm.xpGems) { vm.xpGems.safeClear() }
                    
                    vm.showPortals = true
                    vm.isPaused = true // PAUSE GAMEPLAY ON BOSS DEFEAT!
                    
                    vm.playSynthSfx("levelup") // announce portal emergence
                    
                    vm.spawnFlashDamageFloatingText("✨ BOSS DEFEATED!", vm.playerX, vm.playerY - 45f, Color(0xFFFFD700))
                    vm.saveActiveRunState()
                }
            }
        }

        // Periodic run auto-saving inside active session (~every 5 seconds)
        if (vm.gameTimeTicks % 300 == 0L && !vm.isPaused && !vm.isPlayerDowned && vm.runStageLevel > 0) {
            vm.saveActiveRunState()
        }

        // Level 20: Elemental Guard rotating ward
        if (affinityLvl >= 20 && vm.gameTimeTicks % 45 == 0L && !vm.isPlayerDowned) {
            val primaryElem = vm.selectedHero.primaryElement
            val elemColor = Color(primaryElem.colorHex)
            val baseGuardDmg = 15f + affinityLvl * 2f
            
            synchronized(vm.activeMonsters) {
                vm.activeMonsters.forEach { m ->
                    val dx = m.x - vm.playerX
                    val dy = m.y - vm.playerY
                    if (dx * dx + dy * dy < 120f * 120f) {
                        val multiplier = DamageSystem.getMultiplier(primaryElem, m.monsterType.armorType)
                        val heroElemMult = vm.getHeroElementMultiplier(vm.selectedHero, primaryElem)
                        val finalDmg = baseGuardDmg * multiplier * heroElemMult * livenessMight
                        m.currentHp -= finalDmg
                        vm.spawnFlashDamageFloatingText("🛡️ ${finalDmg.toInt()}", m.x, m.y - 12f, elemColor)
                    }
                }
            }
            
            synchronized(vm.particles) {
                repeat(6) { i ->
                    val angle = (i * Math.PI / 3).toFloat() + (vm.gameTimeTicks * 0.05f)
                    vm.particles.safeAdd(
                        Particle(
                            x = vm.playerX + cos(angle) * 50f,
                            y = vm.playerY + sin(angle) * 50f,
                            vx = cos(angle + 1.5f).toFloat() * 2f,
                            vy = sin(angle + 1.5f).toFloat() * 2f,
                            color = elemColor,
                            size = 5f,
                            lifeSec = 0.3f
                        )
                    )
                }
            }
        }

        // Player Self recovery
        if (vm.gameTimeTicks % 60 == 0L && !vm.isPlayerDowned) {
            val pixieHeal = if (vm.selectedCompanion == CompanionType.PIXIE) (1.25f + (vm.getPetLevel(CompanionType.PIXIE) - 1) * 0.50f) else 0f
            vm.playerHp = minOf(vm.playerHp + livenessRegen + pixieHeal, vm.playerMaxHp)
            vm.playerMp = minOf(vm.playerMp + baseMpRegen, vm.playerMaxMp)
        }

        // Onnel Auto-Healing Special Skill
        if (vm.selectedHero == HeroType.ONNEL && !vm.isPlayerDowned && vm.onnelHealCooldownTicks <= 0L) {
            if (vm.playerHp / vm.playerMaxHp <= 0.25f) {
                val healAmt = vm.playerMaxHp * 0.25f
                vm.playerHp = minOf(vm.playerHp + healAmt, vm.playerMaxHp)
                vm.onnelHealCooldownTicks = 3600L // 1 minute CD
                vm.spawnFlashDamageFloatingText("💚 PALADIN HEAL: +${healAmt.toInt()}", vm.playerX, vm.playerY - 35f, Color.Green)
                synchronized(vm.particles) {
                    repeat(15) {
                        vm.particles.safeAdd(
                            Particle(
                                x = vm.playerX + Random.nextInt(-20, 20),
                                y = vm.playerY + Random.nextInt(-20, 20),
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
        val dashSpeedMult = if (vm.dashDurationTicks > 0L) 2.5f else 1.0f
        val actualSpeed = (if (vm.isPlayerDowned) livenessSpeed * 0.15f else livenessSpeed) * dashSpeedMult
        var targetVx = vm.moveJoystickX * actualSpeed
        var targetVy = vm.moveJoystickY * actualSpeed
        if (vm.dashDurationTicks > 0L && targetVx == 0f && targetVy == 0f) {
            val facingMult = if (vm.isFacingLeft) -1f else 1f
            targetVx = facingMult * actualSpeed
        }
        vm.isMoving = targetVx != 0f || targetVy != 0f
        if (targetVx != 0f) {
            vm.isFacingLeft = targetVx < 0f
        }

        // Spawn dash visual trail
        if (vm.dashDurationTicks > 0L && vm.gameTimeTicks % 3 == 0L) {
            synchronized(vm.particles) {
                vm.particles.safeAdd(
                    Particle(
                        x = vm.playerX,
                        y = vm.playerY,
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

        var nextX = vm.playerX + targetVx
        var nextY = vm.playerY + targetVy

        // Enforce boundary limits
        nextX = nextX.coerceIn(-2500f, 2500f)
        nextY = nextY.coerceIn(-2500f, 2500f)

        // Collide against battle map obstacles using our polygon system
        synchronized(vm.battleObstacles) {
            vm.battleObstacles.forEach { obs ->
                val polyKey = when (obs.type) {
                    "tree" -> "tree"
                    "rocks" -> "rocks"
                    "pillar" -> "pillar"
                    "wall_alt" -> "wall_alt"
                    else -> "wall"
                }
                val vertices = com.example.ui.StructureCollisionData.polygons[polyKey]
                if (vertices != null) {
                    val scale = obs.radius + 12f
                    if (vm.isPointInPolygonOptimized(nextX, nextY, vertices, obs.x, obs.y, scale)) {
                        val resolved = vm.getClosestPointOnPolygonOptimized(nextX, nextY, vertices, obs.x, obs.y, scale)
                        nextX = resolved.x
                        nextY = resolved.y
                    }
                }
            }
        }
        vm.playerX = nextX
        vm.playerY = nextY

        // Companion tracks player (smooth float trail)
        // Companion is placed opposite of facing direction with hovering sway
        val followAngle = if (vm.isFacingLeft) 0.3f else 3.4f
        val targetCompX = vm.playerX + cos(followAngle) * 45f
        val targetCompY = vm.playerY + sin(followAngle) * 45f + sin(vm.tickTimerCycle * 5f) * 10f

        // Companion Auto Attacks & Buff Ticks
        if (vm.gameTimeTicks % 120 == 0L) {
            when (vm.selectedCompanion) {
                CompanionType.GRIMMY -> {
                    // Fire death scythe slash
                    vm.findClosestEnemy()?.let { enemy ->
                        val ang = Math.atan2((enemy.y - vm.playerY).toDouble(), (enemy.x - vm.playerX).toDouble()).toFloat()
                        triggerScytheLaunch(vm, ang, livenessMight)
                    }
                }
                CompanionType.FENIX -> {
                    // Launch dual ignition burning sparks
                    val boss = vm.findClosestEnemy()
                    if (boss != null) {
                        launchFireballAt(vm, boss.x, boss.y, livenessMight)
                    }
                }
                CompanionType.GOLEM -> {
                    // Stomp shockwave around player
                    triggerStompWall(vm, livenessMight)
                }
                CompanionType.PIXIE -> {
                    // Periodic tiny green sparkles
                    synchronized(vm.particles) {
                        repeat(3) {
                            vm.particles.safeAdd(
                                Particle(
                                    x = vm.playerX + Random.nextInt(-20, 20),
                                    y = vm.playerY + Random.nextInt(-20, 20),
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
                    synchronized(vm.particles) {
                        repeat(3) {
                            vm.particles.safeAdd(
                                Particle(
                                    x = vm.playerX + Random.nextInt(-20, 20),
                                    y = vm.playerY + Random.nextInt(-20, 20),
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
                    vm.findClosestEnemy()?.let { enemy ->
                        launchHomingFireballAt(vm, enemy, livenessMight)
                    }
                }
                CompanionType.FROSTY -> {
                    triggerFreezingPulse(vm)
                }
                CompanionType.VOID_NEKO -> {
                    // Visual stardust flare
                    synchronized(vm.particles) {
                        repeat(5) {
                            vm.particles.safeAdd(
                                Particle(
                                    x = targetCompX + Random.nextInt(-10, 10),
                                    y = targetCompY + Random.nextInt(-10, 10),
                                    vx = Random.nextFloat() * 1.5f - 0.75f,
                                    vy = Random.nextFloat() * 1.5f - 0.75f,
                                    color = Color(0xFF9C27B0),
                                    size = 4f
                                )
                            )
                        }
                    }
                }
                CompanionType.CYBER_PUP -> {
                    val lvl = vm.getPetLevel(CompanionType.CYBER_PUP)
                    val shockDmg = 40f + (lvl - 1) * 15f
                    val stunTicks = 72L + (lvl - 1) * 12L // 1.2s + 0.2s per level (at 60fps)
                    triggerCyberShockwave(vm, shockDmg, stunTicks, livenessMight)
                }
                CompanionType.GOLD_PIGGY -> {
                    val lvl = vm.getPetLevel(CompanionType.GOLD_PIGGY)
                    val healAmt = 3f + (lvl - 1) * 1f
                    vm.playerHp = minOf(vm.playerHp + healAmt, vm.playerMaxHp)
                    vm.spawnFlashDamageFloatingText("💚 +${healAmt.toInt()}", vm.playerX, vm.playerY - 30f, Color(0xFFFF4081))
                    synchronized(vm.particles) {
                        repeat(5) {
                            vm.particles.safeAdd(
                                Particle(
                                    x = targetCompX + Random.nextInt(-8, 8),
                                    y = targetCompY + Random.nextInt(-8, 8),
                                    vx = Random.nextFloat() * 1f - 0.5f,
                                    vy = Random.nextFloat() * -2f,
                                    color = Color(0xFFFF80AB),
                                    size = 4f
                                )
                            )
                        }
                    }
                }
                CompanionType.GOOPY -> {
                    val lvl = vm.getPetLevel(CompanionType.GOOPY)
                    val goopDmg = 25f + (lvl - 1) * 10f
                    synchronized(vm.groundSpellPools) {
                        vm.groundSpellPools.safeAdd(
                            GroundSpellPool(
                                id = vm.nextId(),
                                x = vm.playerX,
                                y = vm.playerY,
                                radius = 70f + (lvl - 1) * 10f,
                                damagePerTick = goopDmg,
                                lifeSpanMs = 2500L,
                                creationTime = System.currentTimeMillis(),
                                sourceId = "toxic_cloud",
                                color = Color(0xFF00E676)
                            )
                        )
                    }
                }
                CompanionType.SHADOW_OWL -> {
                    // Spawn dark shadow ring particles
                    synchronized(vm.particles) {
                        repeat(12) { i ->
                            val ang = (i * 30f) * (Math.PI / 180f)
                            vm.particles.safeAdd(
                                Particle(
                                    x = targetCompX,
                                    y = targetCompY,
                                    vx = cos(ang).toFloat() * 3f,
                                    vy = sin(ang).toFloat() * 3f,
                                    color = Color(0xFF311B92),
                                    size = 4f
                                )
                            )
                        }
                    }
                }
            }
        }

        // 2. Spawn Monsters (Wave difficulty increments as gameTimeTicks progress)
        val pMultiplier = if (vm.isCoopMode) {
            synchronized(vm.coopPlayers) {
                (1 + vm.coopPlayers.size)
            }
        } else 1
        val baseSpawnRate = maxOf(40L - (vm.gameTimeTicks / 1200L), 12L)
        val spawnRate = maxOf(baseSpawnRate / pMultiplier, 4L)
        val maxCap = if (vm.isCoopMode) 140 else 75
        val curMonstersCount = synchronized(vm.activeMonsters) { vm.activeMonsters.size }
        if (vm.gameTimeTicks % spawnRate == 0L && curMonstersCount < maxCap) {
            vm.spawnMonsterWave()
        }

        // 3. Auto firing hero Active Weapons slots
        vm.activeAbilitiesList.forEach { ability ->
            val isMpDepleted = vm.playerMp <= 0f
            val cdPenalty = if (isMpDepleted) 1.5f else 1.0f
            val cdReductionMult = 1f - ability.cooldownReduction - rawHaste
            val baseCool = (getAbilityBaseCooldown(ability.id) * cdReductionMult * cdPenalty).toLong().coerceAtLeast(10L)
            if (vm.gameTimeTicks % baseCool == 0L) {
                val elem = getAbilityElement(ability.id)
                val isPhysicalOrWindOrLightningOrEarth = elem == DamageElement.PHYSICAL || elem == DamageElement.WIND || elem == DamageElement.LIGHTNING || elem == DamageElement.EARTH
                val abilityMight = if (isPhysicalOrWindOrLightningOrEarth) livenessMight else livenessIntelligence
                fireActiveAbility(vm, ability, abilityMight)
            }
        }

        // --- Player Basic Auto-Attack System ---
        if (!vm.isPaused && !vm.isPlayerDowned && vm.gameTimeTicks % 25 == 0L) {
            val closestMonster = synchronized(vm.activeMonsters) {
                var nearest: ActiveMonster? = null
                var minDistSq = 350f * 350f
                for (i in 0 until vm.activeMonsters.size) {
                    val m = vm.activeMonsters.getOrNull(i) ?: continue
                    val dx = m.x - vm.playerX
                    val dy = m.y - vm.playerY
                    val distSq = dx * dx + dy * dy
                    if (distSq < minDistSq) {
                        minDistSq = distSq
                        nearest = m
                    }
                }
                nearest
            }

            if (closestMonster != null) {
                val dx = closestMonster.x - vm.playerX
                val dy = closestMonster.y - vm.playerY
                val dist = sqrt(dx * dx + dy * dy)
                if (dist > 0.1f) {
                    val speed = 10f
                    val vx = (dx / dist) * speed
                    val vy = (dy / dist) * speed
                    
                    val basicDmg = 8f + vm.playerLevel * 1.5f
                    synchronized(vm.activeProjectiles) {
                        vm.activeProjectiles.safeAdd(
                            ActiveProjectile(
                                id = vm.nextId(),
                                originX = vm.playerX,
                                originY = vm.playerY,
                                x = vm.playerX,
                                y = vm.playerY,
                                vx = vx,
                                vy = vy,
                                lifeSpanSec = 1.0f,
                                damage = basicDmg,
                                radius = 8f,
                                penetrates = false,
                                sourceAbilityId = "basic_auto_attack",
                                graphicType = 1,
                                damageElement = vm.selectedHero.primaryElement
                            )
                        )
                    }
                    vm.audioManager.playSynthSfxThrottled("hit_arrow")
                }
            }
        }

        // --- Dual Melee Attack Passive (Azrin Warrior Special) ---
        if (vm.selectedHero == HeroType.AZRIN) {
            val closestMeleeMonster = synchronized(vm.activeMonsters) {
                vm.activeMonsters.find { m ->
                    val dx = m.x - vm.playerX
                    val dy = m.y - vm.playerY
                    val distSq = dx * dx + dy * dy
                    distSq < 55f * 55f
                }
            }
            if (closestMeleeMonster != null && vm.gameTimeTicks % 35 == 0L) {
                // Look up equipped weapon's element
                val pStore = vm.saveState.value ?: SaveState()
                val eqWeapon = EquipmentCatalog.findItem(pStore.equippedWeapon)
                val damageElement = eqWeapon?.element ?: DamageElement.PHYSICAL
                
                val elementMult = DamageSystem.getMultiplier(damageElement, closestMeleeMonster.monsterType.armorType)
                val baseDamage = (15f + (vm.activeAbilitiesList.find { it.id == "arrow_storm" }?.level?.times(5.5f) ?: 0f)) * livenessMight * 2.5f
                val meleeDamage = baseDamage * elementMult
                
                val isCrit = Random.nextFloat() < 0.30f
                val damageToDeal = if (isCrit) meleeDamage * 2f else meleeDamage
                closestMeleeMonster.currentHp -= damageToDeal
                
                val textCol = if (isCrit) Color.Red else Color.White
                val textVal = if (isCrit) "💥 ${damageToDeal.toInt()}" else "${damageToDeal.toInt()}"
                
                vm.spawnFlashDamageFloatingText(textVal, closestMeleeMonster.x, closestMeleeMonster.y - 12f, textCol, isCrit)
                
                // Spawn emerald blade slash particles around the player
                synchronized(vm.particles) {
                    repeat(8) { i ->
                        val angle = (i * Math.PI / 4).toFloat()
                        vm.particles.safeAdd(
                            Particle(
                                x = vm.playerX + cos(angle) * 30f,
                                y = vm.playerY + sin(angle) * 30f,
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
        val monstersSnapshot = synchronized(vm.activeMonsters) {
            ArrayList(vm.activeMonsters)
        }
        synchronized(vm.activeProjectiles) {
            val projIter = vm.activeProjectiles.iterator()
            while (projIter.hasNext()) {
                val proj = projIter.next()
                if (proj.isHoming) {
                    var target: ActiveMonster? = null
                    var minDistSq = Float.MAX_VALUE
                    for (i in 0 until monstersSnapshot.size) {
                        val m = monstersSnapshot[i]
                        val dx = m.x - proj.x
                        val dy = m.y - proj.y
                        val distSq = dx * dx + dy * dy
                        if (distSq < minDistSq) {
                            minDistSq = distSq
                            target = m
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

                // Check collision with monsters using cached snapshot (avoid filter/allocations)
                for (mIdx in 0 until monstersSnapshot.size) {
                    val m = monstersSnapshot[mIdx]
                    if (proj.didHitIds.contains(m.id)) continue
                    val dx = m.x - proj.x
                    val dy = m.y - proj.y
                    val sumR = proj.radius + m.monsterType.size
                    val distSq = dx * dx + dy * dy
                    if (distSq < sumR * sumR) {
                        val elementMult = DamageSystem.getMultiplier(proj.damageElement, m.monsterType.armorType)
                        val companionAmp = vm.getCompanionDamageAmplification(m)
                        val heroElemMult = vm.getHeroElementMultiplier(vm.selectedHero, proj.damageElement)
                        val finalProjDmg = proj.damage * elementMult * companionAmp * heroElemMult
                        
                        val isCrit = Random.nextFloat() < (if (vm.selectedHero == HeroType.AZRIN) 0.30f else 0.12f)
                        val damageToDeal = if (isCrit) finalProjDmg * 2f else finalProjDmg
                        m.currentHp -= damageToDeal

                        // Level 30: Elemental Overload splash explosion
                        if (proj.damageElement == vm.selectedHero.primaryElement && affinityLvl >= 30 && Random.nextFloat() < 0.30f) {
                            val overloadDmg = 30f + affinityLvl * 2f
                            val overloadColor = Color(proj.damageElement.colorHex)
                            
                            for (nIdx in 0 until monstersSnapshot.size) {
                                val nearbyM = monstersSnapshot[nIdx]
                                val ndx = nearbyM.x - m.x
                                val ndy = nearbyM.y - m.y
                                if (ndx * ndx + ndy * ndy < 100f * 100f) {
                                    val mult = DamageSystem.getMultiplier(proj.damageElement, nearbyM.monsterType.armorType)
                                    val finalOverloadDmg = overloadDmg * mult * heroElemMult * livenessMight
                                    nearbyM.currentHp -= finalOverloadDmg
                                    vm.spawnFlashDamageFloatingText("💥 ${finalOverloadDmg.toInt()}", nearbyM.x, nearbyM.y - 15f, overloadColor)
                                }
                            }
                            synchronized(vm.particles) {
                                repeat(10) {
                                    vm.particles.safeAdd(
                                        Particle(
                                            x = m.x,
                                            y = m.y,
                                            vx = Random.nextFloat() * 6f - 3f,
                                            vy = Random.nextFloat() * 6f - 3f,
                                            color = overloadColor,
                                            size = 4f + Random.nextFloat() * 3f,
                                            lifeSec = 0.3f
                                        )
                                    )
                                }
                            }
                            vm.audioManager.playSynthSfxThrottled("hit_zap")
                        }

                        // Weapon Imbuement Impact effects (15% trigger chance)
                        val weaponElem = vm.getItemElement(pStore.equippedWeapon)
                        if (weaponElem != DamageElement.PHYSICAL && Random.nextFloat() < 0.15f) {
                            when (weaponElem) {
                                DamageElement.FIRE -> {
                                    val bonus = 10f + affinityLvl * 1f
                                    m.currentHp -= bonus
                                    m.tintColor = Color(0xFFFF3D00)
                                    vm.spawnFlashDamageFloatingText("🔥 BURN! ${bonus.toInt()}", m.x, m.y - 12f, Color(0xFFFF3D00))
                                }
                                DamageElement.ICE -> {
                                    m.statusCooldown = vm.gameTimeTicks + 90L // 1.5s freeze
                                    m.tintColor = Color(0xFF00E5FF)
                                    vm.spawnFlashDamageFloatingText("❄️ FROZEN!", m.x, m.y - 12f, Color(0xFF00E5FF))
                                }
                                DamageElement.LIGHTNING -> {
                                    val bonus = 12f + affinityLvl * 1f
                                    m.currentHp -= bonus
                                    m.statusCooldown = vm.gameTimeTicks + 45L
                                    m.tintColor = Color(0xFFFFEA00)
                                    vm.spawnFlashDamageFloatingText("⚡ SHOCK! ${bonus.toInt()}", m.x, m.y - 12f, Color(0xFFFFEA00))
                                    // chain lightning to one nearby enemy
                                    var nextEnemy: ActiveMonster? = null
                                    for (eIdx in 0 until monstersSnapshot.size) {
                                        val enemy = monstersSnapshot[eIdx]
                                        if (enemy.id != m.id) {
                                            val edx = enemy.x - m.x
                                            val edy = enemy.y - m.y
                                            if (edx * edx + edy * edy < 150f * 150f) {
                                                nextEnemy = enemy
                                                break
                                            }
                                        }
                                    }
                                    if (nextEnemy != null) {
                                        nextEnemy.currentHp -= bonus * 0.8f
                                        nextEnemy.statusCooldown = vm.gameTimeTicks + 30L
                                        nextEnemy.tintColor = Color(0xFFFFEA00)
                                        vm.spawnFlashDamageFloatingText("⚡ CHAIN!", nextEnemy.x, nextEnemy.y - 12f, Color(0xFFFFEA00))
                                    }
                                }
                                DamageElement.POISON -> {
                                    val bonus = 8f + affinityLvl * 1f
                                    m.currentHp -= bonus
                                    m.tintColor = Color(0xFF8E24AA)
                                    vm.spawnFlashDamageFloatingText("🧪 POISON! ${bonus.toInt()}", m.x, m.y - 12f, Color(0xFF8E24AA))
                                }
                                DamageElement.DARK -> {
                                    m.statusCooldown = vm.gameTimeTicks + 60L
                                    m.tintColor = Color(0xFFaa00ff)
                                    // gravity pull towards player
                                    val dx = vm.playerX - m.x
                                    val dy = vm.playerY - m.y
                                    val dist = sqrt(dx*dx + dy*dy)
                                    if (dist > 5f) {
                                        m.x += (dx / dist) * 35f
                                        m.y += (dy / dist) * 35f
                                    }
                                    vm.spawnFlashDamageFloatingText("🔮 VOID SLOW!", m.x, m.y - 12f, Color(0xFFaa00ff))
                                }
                                DamageElement.LIGHT -> {
                                    m.statusCooldown = vm.gameTimeTicks + 60L
                                    m.currentHp -= 10f
                                    m.tintColor = Color(0xFFFFD700)
                                    vm.spawnFlashDamageFloatingText("✨ BLIND!", m.x, m.y - 12f, Color(0xFFFFD700))
                                }
                                DamageElement.WATER -> {
                                    val dx = m.x - vm.playerX
                                    val dy = m.y - vm.playerY
                                    val dist = sqrt(dx*dx + dy*dy)
                                    if (dist > 5f) {
                                        m.x += (dx / dist) * 60f
                                        m.y += (dy / dist) * 60f
                                    }
                                    vm.spawnFlashDamageFloatingText("💧 WASHED BACK!", m.x, m.y - 12f, Color(0xFF2979FF))
                                }
                                DamageElement.WIND -> {
                                    // pull other nearby enemies within 80f closer to m
                                    for (oIdx in 0 until monstersSnapshot.size) {
                                        val other = monstersSnapshot[oIdx]
                                        if (other.id != m.id) {
                                            val odx = m.x - other.x
                                            val ody = m.y - other.y
                                            val odistSq = odx * odx + ody * ody
                                            if (odistSq in (5f * 5f)..(80f * 80f)) {
                                                val odist = sqrt(odistSq)
                                                other.x += (odx / odist) * 25f
                                                other.y += (ody / odist) * 25f
                                            }
                                        }
                                    }
                                    vm.spawnFlashDamageFloatingText("🌪️ VORTEX!", m.x, m.y - 12f, Color(0xFF00E676))
                                }
                                DamageElement.EARTH -> {
                                    m.currentHp -= finalProjDmg // Deal DOUBLE DAMAGE
                                    vm.spawnFlashDamageFloatingText("⛰️ CRIT EARTH!", m.x, m.y - 15f, Color(0xFF8D6E63))
                                }
                                else -> {}
                            }
                        }
                        
                        val textCol = if (isCrit) Color.Red else Color.White
                        val textVal = if (isCrit) "💥 ${damageToDeal.toInt()}" else "${damageToDeal.toInt()}"
                        vm.spawnFlashDamageFloatingText(textVal, m.x, m.y - 10f, textCol, isCrit)

                        // Spawn impact sparks
                        val impactColor = when (proj.sourceAbilityId) {
                            "basic_auto_attack" -> Color(proj.damageElement.colorHex)
                            "arrow_storm" -> Color(0xFFAEEA00) // Emerald/Nature green
                            "flame_ring" -> Color(0xFFFF4081) // Hot Pink/Fire
                            "holy_cross" -> Color(0xFFFFD700) // Golden/Holy
                            "sun_ray" -> Color(0xFFFFEB3B) // Yellow/Sun
                            "meteor_strike" -> Color(0xFFFF3D00) // Deep red/lava
                            else -> Color(proj.damageElement.colorHex)
                        }
                        synchronized(vm.particles) {
                            repeat(5) {
                                vm.particles.safeAdd(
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
                        vm.audioManager.playSynthSfxThrottled(sfxName)

                        // Knockback enemy if active
                        val kb = proj.knockback + (vm.passiveAbilitiesMap["overforce"]?.times(4f) ?: 0f)
                        if (kb > 0f) {
                            val dx = m.x - vm.playerX
                            val dy = m.y - vm.playerY
                            val sumSq = dx * dx + dy * dy
                            if (sumSq > 0.01f) {
                                val sum = sqrt(sumSq)
                                m.x += (dx / sum) * kb
                                m.y += (dy / sum) * kb
                            }
                        }

                        // Vampiric Siphon check
                        if (proj.vampiricHealChance > 0f || (vm.passiveAbilitiesMap["siphon"]?.times(0.04f) ?: 0f) > 0f) {
                            val chance = proj.vampiricHealChance + (vm.passiveAbilitiesMap["siphon"]?.times(0.04f) ?: 0f)
                            if (Random.nextFloat() < chance) {
                                vm.playerHp = minOf(vm.playerHp + 2f, vm.playerMaxHp)
                                vm.spawnFlashDamageFloatingText("+2hp", vm.playerX, vm.playerY - 15f, Color.Green)
                            }
                        }

                        // Ignite passive
                        if (vm.passiveAbilitiesMap["ignite"] != null) {
                            m.tintColor = Color(0xFFFF5722)
                            m.currentHp -= (vm.passiveAbilitiesMap["ignite"] ?: 0) * 1.5f
                        }

                        // Add hit
                        proj.didHitIds = proj.didHitIds + m.id
                        if (!proj.penetrates) {
                            remove = true
                            break // Break early on collision
                        }
                    }
                }

                if (remove) {
                    when (proj.sourceAbilityId) {
                        "meteor_strike" -> {
                            val radiusSplash = proj.radius * 2.5f
                            val radSplashSq = radiusSplash * radiusSplash
                            for (mIdx in 0 until monstersSnapshot.size) {
                                val nearbyM = monstersSnapshot[mIdx]
                                val dx = nearbyM.x - proj.x
                                val dy = nearbyM.y - proj.y
                                if (dx * dx + dy * dy < radSplashSq) {
                                    val multiplier = DamageSystem.getMultiplier(proj.damageElement, nearbyM.monsterType.armorType)
                                    val dmg = proj.damage * 0.9f * multiplier
                                    nearbyM.currentHp -= dmg
                                    vm.spawnFlashDamageFloatingText("🔥 ${dmg.toInt()}", nearbyM.x, nearbyM.y - 12f, Color(0xFFFF5722))
                                }
                            }
                            // Create fire crater pool
                            synchronized(vm.groundSpellPools) {
                                vm.groundSpellPools.safeAdd(
                                    GroundSpellPool(
                                        id = vm.nextId(),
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
                            synchronized(vm.particles) {
                                for (i in 0 until count) {
                                    val angle = (i * 2 * Math.PI / count).toFloat()
                                    val speed = 1.5f + Random.nextFloat() * 6f
                                    val color = when(Random.nextInt(4)) {
                                        0 -> Color.White
                                        1 -> Color(0xFFFFEB3B)
                                        2 -> Color(0xFFFF9800)
                                        else -> Color(0xFFFF3D00)
                                    }
                                    vm.particles.safeAdd(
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
                                    vm.particles.safeAdd(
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
                            val radSplashSq = radiusSplash * radiusSplash
                            val slowDurationTicks = 120L // 2 seconds slow
                            for (mIdx in 0 until monstersSnapshot.size) {
                                val nearbyM = monstersSnapshot[mIdx]
                                val dx = nearbyM.x - proj.x
                                val dy = nearbyM.y - proj.y
                                if (dx * dx + dy * dy < radSplashSq) {
                                    val multiplier = DamageSystem.getMultiplier(proj.damageElement, nearbyM.monsterType.armorType)
                                    val dmg = proj.damage * multiplier
                                    nearbyM.currentHp -= dmg
                                    nearbyM.statusCooldown = vm.gameTimeTicks + slowDurationTicks
                                    vm.spawnFlashDamageFloatingText("❄️ ${dmg.toInt()}", nearbyM.x, nearbyM.y - 12f, Color(0xFF80DEEA))
                                }
                            }
                            // Spawn blue shards particles
                            synchronized(vm.particles) {
                                repeat(15) {
                                    val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
                                    val speed = 1f + Random.nextFloat() * 3f
                                    vm.particles.safeAdd(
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
                            synchronized(vm.particles) {
                                for (i in 0 until count) {
                                    val angle = (i * 2 * Math.PI / count).toFloat()
                                    val speed = 3.0f + Random.nextFloat() * 1.5f
                                    vm.particles.safeAdd(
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
                            synchronized(vm.particles) {
                                repeat(8) {
                                    val sprayAngle = angleRad + (Random.nextFloat() * 0.6f - 0.3f)
                                    val speed = 4f + Random.nextFloat() * 3f
                                    vm.particles.safeAdd(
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
                            synchronized(vm.particles) {
                                for (i in 0 until count) {
                                    val angle = (i * Math.PI / 4).toFloat()
                                    val speed = 2.5f + Random.nextFloat() * 1f
                                    vm.particles.safeAdd(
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
                            synchronized(vm.particles) {
                                repeat(12) {
                                    vm.particles.safeAdd(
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
                            synchronized(vm.particles) {
                                repeat(10) {
                                    vm.particles.safeAdd(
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
                            synchronized(vm.particles) {
                                repeat(8) {
                                    vm.particles.safeAdd(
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
                            synchronized(vm.particles) {
                                repeat(6) {
                                    vm.particles.safeAdd(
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
        synchronized(vm.groundSpellPools) {
            val poolsIter = vm.groundSpellPools.iterator()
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
                    synchronized(vm.activeMonsters) {
                        vm.activeMonsters.forEach { m ->
                            val dx = m.x - pool.x
                            val dy = m.y - pool.y
                            val distSq = dx * dx + dy * dy
                            if (distSq < pool.radius * pool.radius) {
                                val multiplier = DamageSystem.getMultiplier(pool.damageElement, m.monsterType.armorType)
                                val companionAmp = vm.getCompanionDamageAmplification(m)
                                val heroElemMult = vm.getHeroElementMultiplier(vm.selectedHero, pool.damageElement)
                                val finalDmg = pool.damagePerTick * multiplier * companionAmp * heroElemMult
                                m.currentHp -= finalDmg
                                
                                val emoji = when (pool.damageElement) {
                                    DamageElement.PHYSICAL -> ""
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
                                vm.spawnFlashDamageFloatingText("$emoji${finalDmg.toInt()}", m.x, m.y - 8f, pool.color)
                            }
                        }
                    }
                }
            }
        }

        // 6. Update Monsters Physics
        val voidRiftPools = synchronized(vm.groundSpellPools) {
            val list = ArrayList<GroundSpellPool>()
            for (i in 0 until vm.groundSpellPools.size) {
                val p = vm.groundSpellPools.getOrNull(i) ?: continue
                if (p.sourceId == "void_rift") {
                    list.add(p)
                }
            }
            list
        }
        val activeCoopPeers = if (vm.isCoopMode) {
            synchronized(vm.coopPlayers) {
                val list = ArrayList<CoopPlayer>()
                for (i in 0 until vm.coopPlayers.size) {
                    val peer = vm.coopPlayers.getOrNull(i) ?: continue
                    if (!peer.isDowned) {
                        list.add(peer)
                    }
                }
                list
            }
        } else null

        synchronized(vm.activeMonsters) {
            val monsterIter = vm.activeMonsters.iterator()
            while (monsterIter.hasNext()) {
                val m = monsterIter.next()

                if (m.currentHp <= 0f) {
                    // Drop Experience gems or gold coins
                    val isCoin = Random.nextFloat() < 0.22f // 22% coin chance
                    synchronized(vm.xpGems) {
                        vm.xpGems.safeAdd(
                            XpGem(
                                id = vm.nextId(),
                                x = m.x,
                                y = m.y,
                                xpValue = m.monsterType.xpReward,
                                isGold = isCoin
                            )
                        )
                    }

                    // Particles & Kills accounting
                    vm.scorekills++
                    synchronized(vm.particles) {
                        repeat(8) {
                            vm.particles.safeAdd(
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
                    if (vm.isBossType(m.monsterType)) {
                        vm.lastBossDeathX = m.x
                        vm.lastBossDeathY = m.y
                        vm.awardBossExp()
                    }

                    monsterIter.remove()
                    continue
                }

                var closestPeer: CoopPlayer? = null

                if (m.statusCooldown > vm.gameTimeTicks) {
                    var pullX = 0f
                    var pullY = 0f
                    for (pIdx in 0 until voidRiftPools.size) {
                        val pool = voidRiftPools[pIdx]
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
                    m.x += pullX
                    m.y += pullY
                    if (vm.gameTimeTicks % 30 == 0L) {
                        synchronized(vm.particles) {
                            vm.particles.safeAdd(Particle(m.x, m.y, 0f, -0.6f, Color(0xFFE0F7FA), 3f))
                        }
                    }
                    
                    // Keep evaluating overlay touches but skip normal tracking
                    val dx = vm.playerX - m.x
                    val dy = vm.playerY - m.y
                    val distSq = dx * dx + dy * dy
                    var closestDistanceSq = distSq
                    if (activeCoopPeers != null) {
                        for (pIdx in 0 until activeCoopPeers.size) {
                            val peer = activeCoopPeers[pIdx]
                            val pdx = peer.x - m.x
                            val pdy = peer.y - m.y
                            val pdistSq = pdx * pdx + pdy * pdy
                            if (pdistSq < closestDistanceSq) {
                                closestDistanceSq = pdistSq
                            }
                        }
                    }
                } else {
                    // Move towards nearest target (either player or live teammate peer)
                    val dx = vm.playerX - m.x
                    val dy = vm.playerY - m.y
                    val distSq = dx * dx + dy * dy

                    var targetX = vm.playerX
                    var targetY = vm.playerY
                    var targetIsPlayer = true
                    var closestDistanceSq = distSq
                    closestPeer = null

                    if (activeCoopPeers != null) {
                        for (pIdx in 0 until activeCoopPeers.size) {
                            val peer = activeCoopPeers[pIdx]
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

                    var pullX = 0f
                    var pullY = 0f
                    for (pIdx in 0 until voidRiftPools.size) {
                        val pool = voidRiftPools[pIdx]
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

                    var speedMultiplier = 1.0f
                    val owlLvl = if (vm.selectedCompanion == CompanionType.SHADOW_OWL) vm.getPetLevel(CompanionType.SHADOW_OWL) else 0
                    if (owlLvl > 0) {
                        val odx = m.x - vm.playerX
                        val ody = m.y - vm.playerY
                        if (odx * odx + ody * ody < 200f * 200f) {
                            val slowAmt = 0.25f + (owlLvl - 1) * 0.05f
                            speedMultiplier *= (1f - slowAmt).coerceAtLeast(0.1f)
                        }
                    }
                    var customBehaviorHandled = false

                    if (m.monsterType.isStageBoss) {
                        customBehaviorHandled = true
                        executeStageBossBehavior(vm, m, targetX, targetY, tormentSpeedMult, pullX, pullY, speedMultiplier)
                    } else {
                        when (m.monsterType) {
                            MonsterType.GRAND_SKELETON -> {
                                val cycleTick = vm.gameTimeTicks % 240
                                if (cycleTick in 0..30) {
                                    speedMultiplier = 3.0f
                                    if (vm.gameTimeTicks % 5 == 0L) {
                                        synchronized(vm.particles) {
                                            vm.particles.safeAdd(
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
                                val cycleTick = vm.gameTimeTicks % 300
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
                                        synchronized(vm.groundSpellPools) {
                                            vm.groundSpellPools.safeAdd(
                                                GroundSpellPool(
                                                    id = vm.nextId(),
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
                                        vm.playSynthSfx("meteor")
                                    }
                                } else {
                                    m.tintColor = m.monsterType.color
                                }
                            }
                            MonsterType.COMMANDO_WOLF -> {
                                val cycleTick = vm.gameTimeTicks % 180
                                if (cycleTick == 0L) {
                                    customBehaviorHandled = true
                                    val teleAngle = Random.nextFloat() * 2f * Math.PI.toFloat()
                                    m.x = targetX + cos(teleAngle) * 70f
                                    m.y = targetY + sin(teleAngle) * 70f
                                    synchronized(vm.particles) {
                                        repeat(10) {
                                            vm.particles.safeAdd(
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
                                val cycleTick = vm.gameTimeTicks % 120
                                if (cycleTick == 0L) {
                                    val angles = listOf(0f, 90f, 180f, 270f)
                                    angles.forEach { angleDeg ->
                                        val ang = Math.toRadians(angleDeg.toDouble()).toFloat()
                                        synchronized(vm.activeProjectiles) {
                                            vm.activeProjectiles.safeAdd(
                                                ActiveProjectile(
                                                    id = vm.nextId(),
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
                                val cycleTick = vm.gameTimeTicks % 240
                                if (cycleTick == 0L) {
                                    customBehaviorHandled = true
                                    val teleAngle = Random.nextFloat() * 2f * Math.PI.toFloat()
                                    m.x = targetX + cos(teleAngle) * 160f
                                    m.y = targetY + sin(teleAngle) * 160f
                                    for (i in 0 until 6) {
                                        val ang = (i * 2 * Math.PI / 6).toFloat()
                                        synchronized(vm.activeProjectiles) {
                                            vm.activeProjectiles.safeAdd(
                                                ActiveProjectile(
                                                    id = vm.nextId(),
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
                }

                // Deal damage to target on overlap contacts
                val dx = vm.playerX - m.x
                val dy = vm.playerY - m.y
                val distSq = dx * dx + dy * dy
                var closestDistanceSq = distSq
                var targetIsPlayer = true
                if (activeCoopPeers != null) {
                    for (pIdx in 0 until activeCoopPeers.size) {
                        val peer = activeCoopPeers[pIdx]
                        val pdx = peer.x - m.x
                        val pdy = peer.y - m.y
                        val pdistSq = pdx * pdx + pdy * pdy
                        if (pdistSq < closestDistanceSq) {
                            closestDistanceSq = pdistSq
                            targetIsPlayer = false
                        }
                    }
                }

                val sizeLimit = m.monsterType.size + 14f
                if (closestDistanceSq < sizeLimit * sizeLimit) {
                    if (vm.gameTimeTicks % 25 == 0L) {
                        if (targetIsPlayer) {
                            if (!vm.isPlayerDowned) {
                                if (vm.dashDurationTicks > 0L) {
                                    continue
                                }
                                if (vm.isShieldActive) {
                                    vm.isShieldActive = false
                                    vm.lastShieldBreakTick = vm.gameTimeTicks
                                    vm.spawnFlashDamageFloatingText("🔰 SHIELD BLOCK!", vm.playerX, vm.playerY - 30f, Color(0xFF00E5FF))
                                } else {
                                    val evasionChance = (pStore.statLuck * 0.04f + pStore.statAgility * 0.01f).coerceIn(0f, 0.25f)
                                    if (Random.nextFloat() < evasionChance) {
                                        vm.spawnFlashDamageFloatingText("💨 EVADED!", vm.playerX, vm.playerY - 25f, Color(0xFF00FFCC))
                                        vm.playSynthSfx("player_dodge")
                                    } else {
                                        val baseDmg = m.monsterType.damage * tormentDmgMult
                                         
                                         // Elemental Resistance from Imbued gear
                                         val imbuements = pStore.parseItemImbuements()
                                         val equippedIds = listOf(
                                             pStore.equippedWeapon,
                                             pStore.equippedArmor,
                                             pStore.equippedHeadgear,
                                             pStore.equippedGauntlets,
                                             pStore.equippedBoots,
                                             pStore.equippedAccessory
                                         ).filter { it.isNotEmpty() }
                                         var matchCount = 0
                                         equippedIds.forEach { id ->
                                             if (imbuements[id] == m.monsterType.element) {
                                                 matchCount++
                                             }
                                         }
                                         val elementResistance = matchCount * 0.15f
                                         val resistedBaseDmg = baseDmg * (1f - elementResistance.coerceAtMost(0.75f))
                                         val actualDmg = maxOf(resistedBaseDmg - livenessArmor, 1f)
                                         
                                         vm.playerHp -= actualDmg
                                         vm.playSynthSfx("player_hit")
                                         
                                         val pctText = if (elementResistance > 0f) " (🛡️-${(elementResistance * 100).toInt()}% Res)" else ""
                                         vm.spawnFlashDamageFloatingText("-" + actualDmg.toInt().toString() + pctText, vm.playerX + Random.nextInt(-10, 10), vm.playerY - 14f, Color.Red)
                                         
                                         // Level 40: Elemental Infusion on taking damage (40% chance)
                                         if (affinityLvl >= 40 && Random.nextFloat() < 0.40f) {
                                             val healAmt = 20f + affinityLvl * 0.5f
                                             vm.playerHp = minOf(vm.playerHp + healAmt, vm.playerMaxHp)
                                             
                                             val primaryElem = vm.selectedHero.primaryElement
                                             val elemColor = Color(primaryElem.colorHex)
                                             vm.spawnFlashDamageFloatingText("🛡️ INFUSION: +${healAmt.toInt()} HP!", vm.playerX, vm.playerY - 35f, elemColor)
                                             
                                             synchronized(vm.groundSpellPools) {
                                                 vm.groundSpellPools.safeAdd(
                                                     GroundSpellPool(
                                                         id = vm.nextId(),
                                                         x = vm.playerX,
                                                         y = vm.playerY,
                                                         radius = 180f,
                                                         damagePerTick = 30f + affinityLvl * 1f,
                                                         lifeSpanMs = 3000L,
                                                         creationTime = System.currentTimeMillis(),
                                                         sourceId = "toxic_cloud",
                                                         color = elemColor
                                                     )
                                                 )
                                             }
                                             // Blast nearby enemies away
                                             synchronized(vm.activeMonsters) {
                                                 vm.activeMonsters.forEach { nearbyM ->
                                                     val ndx = nearbyM.x - vm.playerX
                                                     val ndy = nearbyM.y - vm.playerY
                                                     val ndistSq = ndx * ndx + ndy * ndy
                                                     if (ndistSq < 180f * 180f) {
                                                         val ndist = sqrt(ndistSq)
                                                         if (ndist > 5f) {
                                                             nearbyM.x += (ndx / ndist) * 50f
                                                             nearbyM.y += (ndy / ndist) * 50f
                                                         }
                                                     }
                                                 }
                                             }
                                             vm.playSynthSfx("levelup")
                                         }
                                        
                                        val iceArmorLvl = vm.passiveAbilitiesMap["ice_armor"]
                                        if (iceArmorLvl != null) {
                                            val slowTicks = 12L + iceArmorLvl * 10L
                                            m.statusCooldown = vm.gameTimeTicks + slowTicks
                                            vm.spawnFlashDamageFloatingText("❄️ ICE ARMOR SLOW!", m.x, m.y - 12f, Color(0xFF00E5FF))
                                        }
                                        
                                        synchronized(vm.particles) {
                                            repeat(3) {
                                                vm.particles.safeAdd(
                                                    Particle(
                                                        x = vm.playerX,
                                                        y = vm.playerY,
                                                        vx = Random.nextFloat() * 4f - 2f,
                                                        vy = Random.nextFloat() * 2f - 4f,
                                                        color = Color.Red,
                                                        size = 3f
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    if (vm.playerHp <= 0f) {
                                        val hasRevivalCharge = eqItems.any { it.specialEffectId == "revival_charge" }
                                        if (hasRevivalCharge && !vm.isReviveChargedUsedInRun) {
                                            vm.isReviveChargedUsedInRun = true
                                            vm.playerHp = vm.playerMaxHp * 0.5f
                                            vm.spawnFlashDamageFloatingText("❤️ UNDYING REVIVAL!", vm.playerX, vm.playerY - 40f, Color.Green)
                                            synchronized(vm.particles) {
                                                repeat(25) {
                                                    vm.particles.safeAdd(
                                                        Particle(
                                                            x = vm.playerX,
                                                            y = vm.playerY,
                                                            vx = Random.nextFloat() * 10f - 5f,
                                                            vy = Random.nextFloat() * 10f - 5f,
                                                            color = Color(0xFFFFD700),
                                                            size = 6f
                                                        )
                                                    )
                                                }
                                            }
                                        } else if (vm.isCoopMode) {
                                            vm.isPlayerDowned = true
                                            vm.playerHp = 0f
                                            vm.playerReviveProgress = 0f
                                            vm.spawnFlashDamageFloatingText("🔥 DOWNED!", vm.playerX, vm.playerY - 30f, Color.Red)
                                            vm.broadcastQuickChat("Help! I am downed!")
                                            vm.coopChatLogs.add("⚠️ [System]: You have been downed! Co-op allies are rushing to revive you!")
                                        } else {
                                            vm.triggerGameOver()
                                        }
                                    }
                                }
                            }
                        } else {
                            closestPeer?.let { peer ->
                                if (!peer.isDowned) {
                                    val actualDmg = maxOf(m.monsterType.damage - 2.5f, 1f)
                                    peer.currentHp -= actualDmg
                                    vm.spawnFlashDamageFloatingText("-" + actualDmg.toInt().toString(), peer.x, peer.y - 14f, Color(0xFFE57373))
                                    if (peer.currentHp <= 0f) {
                                        peer.isDowned = true
                                        peer.currentHp = 0f
                                        peer.reviveProgress = 0f
                                        peer.chatBubbleText = "Help! I am downed!"
                                        peer.chatBubbleAge = 150
                                        vm.coopChatLogs.add("⚠️ [System]: ${peer.name} has been downed! Stand close to revive them!")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- Dual Co-op Teammates Physics & Actions ---
        if (vm.isCoopMode) {
            CoopSimulator.update(vm, livenessMight)
        }

        // 7. Magnet pulls XP gems and gold
        synchronized(vm.xpGems) {
            val gemsIter = vm.xpGems.iterator()
            while (gemsIter.hasNext()) {
                val gem = gemsIter.next()
                val dx = vm.playerX - gem.x
                val dy = vm.playerY - gem.y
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
                            val piggyLvl = if (vm.selectedCompanion == CompanionType.GOLD_PIGGY) vm.getPetLevel(CompanionType.GOLD_PIGGY) else 0
                            val piggyBonus = if (piggyLvl > 0) (0.50f + (piggyLvl - 1) * 0.10f) else 0f
                            val greedMod = 1f + (vm.passiveAbilitiesMap["greed"]?.times(0.20f) ?: 0f) + piggyBonus
                            val gained = (baseReward * greedMod).toInt()
                            vm.playerCoinsCollected += gained
                            vm.spawnFlashDamageFloatingText("+$gained", gem.x, gem.y, Color(0xFFFFD700))
                        } else if (gem.isPotion) {
                            vm.playerHp = minOf(vm.playerHp + 25f, vm.playerMaxHp)
                            vm.spawnFlashDamageFloatingText("💚 HP +25", gem.x, gem.y, Color.Green)
                        } else {
                            // Gather standard Experience
                            val growthMod = 1f + (vm.passiveAbilitiesMap["growth"]?.times(0.15f) ?: 0f)
                            val gained = (gem.xpValue * growthMod).toInt()
                            addPlayerExperience(vm, gained)
                        }
                        gemsIter.remove()
                    }
                }
            }
        }

        // 8. Update transient items (floating texts, bubbles, and particles)
        synchronized(vm.floatingTexts) {
            val textIter = vm.floatingTexts.iterator()
            while (textIter.hasNext()) {
                val ft = textIter.next()
                ft.y -= 1f
                ft.ageFactor += 0.04f
                if (ft.ageFactor >= 1.0f) {
                    textIter.remove()
                }
            }
        }

        synchronized(vm.particles) {
            val partIter = vm.particles.iterator()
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
        if (vm.gameTimeTicks == 1800L) { // 30 sec mark
            vm.spawnBossWarning()
        }

        // Update summoned footmen physics
        synchronized(vm.summonedFootmen) {
            val footmenIter = vm.summonedFootmen.iterator()
            while (footmenIter.hasNext()) {
                val f = footmenIter.next()
                if (f.currentHp <= 0f) {
                    footmenIter.remove()
                    continue
                }

                // Find closest enemy
                val target = synchronized(vm.activeMonsters) {
                    vm.activeMonsters.minByOrNull { m ->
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
                            vm.spawnFlashDamageFloatingText("⚔️ ${dmg.toInt()}", target.x, target.y - 10f, Color.White)
                            
                            // footman takes some damage from collision
                            f.currentHp -= 10f
                        }
                    }
                } else {
                    // Return to player
                    val dx = vm.playerX - f.x
                    val dy = vm.playerY - f.y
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

    private fun addPlayerExperience(vm: GameViewModel, amt: Int) {
        vm.playerXp += amt
        if (vm.playerXp >= vm.playerXpNeeded) {
            vm.playerXp -= vm.playerXpNeeded
            vm.playerLevel++
            vm.playSynthSfx("levelup")
            vm.playerXpNeeded = (vm.playerXpNeeded * 1.35f).toInt()
            triggerLevelUp(vm)
        }
    }

    private fun triggerLevelUp(vm: GameViewModel) {
        vm.isPaused = true
        vm.showLevelUpOverlay = true
        val pool = PassiveAbilityCatalog.passives.shuffled()
        vm.levelUpChoices.clear()
        vm.levelUpChoices.addAll(pool.take(4))
    }

    fun selectLevelUpPassiveOption(vm: GameViewModel, option: PassiveAbility) {
        val currentLevel = vm.passiveAbilitiesMap[option.id] ?: 0
        vm.passiveAbilitiesMap[option.id] = minOf(currentLevel + 1, option.maxLevel)
        vm.encounterAbility(option.id)

        val isWeaponSkill = listOf(
            "arrow_storm", "flame_ring", "holy_cross", "sun_ray", 
            "void_rift", "frost_nova", "meteor_strike", "electric_shock", "toxic_cloud",
            "fire_nova", "ice_boom", "frost_touch", "raikiri", "thunder_roar", "monsoon_flux"
        ).contains(option.id)

        if (isWeaponSkill && vm.activeAbilitiesList.none { it.id == option.id }) {
            vm.activeAbilitiesList.add(
                ActiveAbility(
                    id = option.id,
                    name = option.name,
                    description = option.description,
                    level = 1
                )
            )
        }

        val matchingActive = vm.activeAbilitiesList.find { it.id == option.id }
        if (matchingActive != null) {
            vm.pendingUpgradeAbilityId = option.id
            generateThreeUpgradePaths(vm, option.id)
            vm.showLevelUpOverlay = false
            vm.showUpgradePathOverlay = true
        } else {
            vm.showLevelUpOverlay = false
            vm.isPaused = false
        }
    }

    private fun generateThreeUpgradePaths(vm: GameViewModel, abilityId: String) {
        vm.upgradePathChoices.clear()
        val allPaths = listOf(
            UpgradeOption("Might Path", "Harness raw energy. Base ability damage is amplified.", "Damage +35%", UpgradePathType.DAMAGE, Color(0xFFC62828)),
            UpgradeOption("Scope Path", "Grow size of projectiles to clear larger columns.", "Area +30%", UpgradePathType.AREA, Color(0xFF2E7D32)),
            UpgradeOption("Agility Path", "Reduces trigger reloads. Attack much faster.", "Cooldown -20%", UpgradePathType.COOLDOWN, Color(0xFF0288D1)),
            UpgradeOption("Echo Path", "Projectiles pierce an additional monster.", "Projectile Pierce +1", UpgradePathType.PROJECTILES, Color(0xFFFFB300)),
            UpgradeOption("Siphon Path", "Restores HP on target impact.", "Vampiric +8% Chance", UpgradePathType.VAMPIRIC, Color(0xFF8E24AA)),
            UpgradeOption("Force Path", "Slams targets away with strong physical power.", "Knockback +40", UpgradePathType.KNOCKBACK, Color(0xFFE64A19))
        ).shuffled()
        vm.upgradePathChoices.addAll(allPaths.take(3))
    }

    fun selectBranchUpgradePath(vm: GameViewModel, option: UpgradeOption) {
        val abilityId = vm.pendingUpgradeAbilityId ?: return
        val currentIdx = vm.activeAbilitiesList.indexOfFirst { it.id == abilityId }
        if (currentIdx != -1) {
            val abi = vm.activeAbilitiesList[currentIdx]
            val updated = when (option.pathType) {
                UpgradePathType.DAMAGE -> abi.copy(bonusDamage = abi.bonusDamage + 15f, level = abi.level + 1)
                UpgradePathType.AREA -> abi.copy(bonusArea = abi.bonusArea + 0.25f, level = abi.level + 1)
                UpgradePathType.COOLDOWN -> abi.copy(cooldownReduction = abi.cooldownReduction + 0.15f, level = abi.level + 1)
                UpgradePathType.PROJECTILES -> abi.copy(extraTargets = abi.extraTargets + 1, level = abi.level + 1)
                UpgradePathType.VAMPIRIC -> abi.copy(vampiricChance = abi.vampiricChance + 0.08f, level = abi.level + 1)
                UpgradePathType.KNOCKBACK -> abi.copy(knockbackPower = abi.knockbackPower + 35f, level = abi.level + 1)
            }
            vm.activeAbilitiesList[currentIdx] = updated
            vm.spawnFlashDamageFloatingText("Upgraded Path!", vm.playerX, vm.playerY - 30f, Color(0xFFFFD700))
        }
        vm.pendingUpgradeAbilityId = null
        vm.showUpgradePathOverlay = false
        vm.isPaused = false
    }

    private fun fireActiveAbility(vm: GameViewModel, ability: ActiveAbility, might: Float) {
        val radius = 12f * ability.bonusArea
        val finalDamage = (15f + ability.bonusDamage) * might

        when (ability.id) {
            "arrow_storm" -> vm.playSynthSfx("arrow")
            "flame_ring" -> vm.playSynthSfx("fire")
            "holy_cross" -> vm.playSynthSfx("holy")
            "sun_ray" -> vm.playSynthSfx("zap")
            "void_rift" -> vm.playSynthSfx("zap")
            "frost_nova" -> vm.playSynthSfx("holy")
            "meteor_strike" -> vm.playSynthSfx("fire")
            "electric_shock" -> vm.playSynthSfx("zap")
            "fire_nova" -> vm.playSynthSfx("fire")
            "ice_boom" -> vm.playSynthSfx("holy")
            "frost_touch" -> vm.playSynthSfx("holy")
            "raikiri" -> vm.playSynthSfx("zap")
            "thunder_roar" -> vm.playSynthSfx("zap")
            "monsoon_flux" -> vm.playSynthSfx("arrow")
        }

        when (ability.id) {
            "arrow_storm" -> {
                val baseAngle = if (vm.isFacingLeft) Math.PI.toFloat() else 0f
                val count = 2 + ability.extraTargets
                for (i in 0 until count) {
                    val angleOffset = (i - (count - 1) / 2f) * 0.15f
                    val ang = baseAngle + angleOffset
                    val vx = cos(ang) * 9.5f
                    val vy = sin(ang) * 9.5f
                    vm.activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = vm.nextId(),
                            originX = vm.playerX,
                            originY = vm.playerY,
                            x = vm.playerX,
                            y = vm.playerY,
                            vx = vx,
                            vy = vy,
                            lifeSpanSec = 1.5f,
                            damage = finalDamage,
                            radius = radius,
                            penetrates = true,
                            sourceAbilityId = ability.id,
                            vampiricHealChance = ability.vampiricChance,
                            knockback = ability.knockbackPower,
                            graphicType = 0
                        )
                    )
                }
            }
            "flame_ring" -> {
                val count = 3 + ability.extraTargets
                for (i in 0 until count) {
                    val angle = (i * 2 * Math.PI / count).toFloat()
                    val vx = cos(angle) * 3f
                    val vy = sin(angle) * 3f
                    vm.activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = vm.nextId(),
                            originX = vm.playerX,
                            originY = vm.playerY,
                            x = vm.playerX + cos(angle) * 40f,
                            y = vm.playerY + sin(angle) * 40f,
                            vx = vx,
                            vy = vy,
                            lifeSpanSec = 2.2f,
                            damage = finalDamage,
                            radius = radius * 1.4f,
                            penetrates = true,
                            sourceAbilityId = ability.id,
                            vampiricHealChance = ability.vampiricChance,
                            knockback = ability.knockbackPower + 10f,
                            graphicType = 1
                        )
                    )
                }
            }
            "holy_cross" -> {
                val count = 1 + ability.extraTargets
                for (i in 0 until count) {
                    val angleOffset = i * (Math.PI / 4).toFloat()
                    val vx = cos(angleOffset) * 6f
                    val vy = sin(angleOffset) * 6f
                    vm.activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = vm.nextId(),
                            originX = vm.playerX,
                            originY = vm.playerY,
                            x = vm.playerX,
                            y = vm.playerY,
                            vx = vx,
                            vy = vy,
                            lifeSpanSec = 1.0f,
                            damage = finalDamage * 1.25f,
                            radius = radius * 1.5f,
                            penetrates = true,
                            sourceAbilityId = ability.id,
                            vampiricHealChance = ability.vampiricChance,
                            knockback = ability.knockbackPower + 25f,
                            graphicType = 2
                        )
                    )
                }
            }
            "sun_ray" -> {
                val count = 2 + ability.extraTargets
                val nearbyEnemies = synchronized(vm.activeMonsters) { vm.activeMonsters.shuffled().take(count) }
                nearbyEnemies.forEach { enemy ->
                    vm.activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = vm.nextId(),
                            originX = enemy.x,
                            originY = enemy.y - 120f,
                            x = enemy.x,
                            y = enemy.y - 120f,
                            vx = 0f,
                            vy = 10f,
                            lifeSpanSec = 0.5f,
                            damage = finalDamage,
                            radius = radius * 1.8f,
                            penetrates = false,
                            sourceAbilityId = ability.id,
                            vampiricHealChance = ability.vampiricChance,
                            knockback = ability.knockbackPower,
                            graphicType = 3
                        )
                    )
                }
            }
            "void_rift" -> {
                val targetEnemy = synchronized(vm.activeMonsters) { vm.activeMonsters.shuffled().firstOrNull() }
                val targetX = targetEnemy?.x ?: (vm.playerX + Random.nextFloat() * 120f - 60f)
                val targetY = targetEnemy?.y ?: (vm.playerY + Random.nextFloat() * 120f - 60f)
                val poolRadius = 80f * ability.bonusArea
                synchronized(vm.groundSpellPools) {
                    vm.groundSpellPools.safeAdd(
                        GroundSpellPool(
                            id = vm.nextId(),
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
                    vm.particles.safeAdd(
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
                    vm.particles.safeAdd(
                        Particle(
                            x = vm.playerX,
                            y = vm.playerY,
                            vx = cos(angle) * 6f,
                            vy = sin(angle) * 6f,
                            color = Color(0xFF80DEEA),
                            size = 5f
                        )
                    )
                }
                synchronized(vm.activeMonsters) {
                    vm.activeMonsters.forEach { m ->
                        val dx = m.x - vm.playerX
                        val dy = m.y - vm.playerY
                        val distSq = dx * dx + dy * dy
                        if (distSq < freezeRadius * freezeRadius) {
                            val multiplier = DamageSystem.getMultiplier(DamageElement.ICE, m.monsterType.armorType)
                            val dmg = finalDamage * 0.85f * multiplier
                            m.currentHp -= dmg
                            m.statusCooldown = vm.gameTimeTicks + freezeDurationTicks
                            vm.spawnFlashDamageFloatingText("❄️ ${dmg.toInt()}", m.x, m.y - 12f, Color(DamageElement.ICE.colorHex))
                        }
                    }
                }
            }
            "meteor_strike" -> {
                val strikeTargets = synchronized(vm.activeMonsters) { vm.activeMonsters.shuffled().take(2 + ability.extraTargets) }
                if (strikeTargets.isNotEmpty()) {
                    strikeTargets.forEach { enemy ->
                        vm.activeProjectiles.safeAdd(
                            ActiveProjectile(
                                id = vm.nextId(),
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
                            vm.particles.safeAdd(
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
                var lastTargetX = vm.playerX
                var lastTargetY = vm.playerY
                val hitTargets = mutableSetOf<Long>()
                for (jump in 0 until count) {
                    val nextEnemy = synchronized(vm.activeMonsters) {
                        vm.activeMonsters.filter { m -> !hitTargets.contains(m.id) }.minByOrNull { m ->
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
                        nextEnemy.statusCooldown = vm.gameTimeTicks + 40
                        vm.spawnFlashDamageFloatingText("⚡ ${jumpDmg.toInt()}", nextEnemy.x, nextEnemy.y - 12f, Color(DamageElement.LIGHTNING.colorHex))
                        val steps = 8
                        for (i in 0..steps) {
                            val ratio = i / steps.toFloat()
                            val px = lastTargetX + (nextEnemy.x - lastTargetX) * ratio + Random.nextInt(-4, 4)
                            val py = lastTargetY + (nextEnemy.y - lastTargetY) * ratio + Random.nextInt(-4, 4)
                            vm.particles.safeAdd(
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
                synchronized(vm.groundSpellPools) {
                    synchronized(vm.particles) {
                        for (i in 0 until count) {
                            val angle = Random.nextFloat() * 2f * Math.PI.toFloat()
                            val dist = Random.nextFloat() * 90f + 30f
                            val tx = vm.playerX + cos(angle) * dist
                            val ty = vm.playerY + sin(angle) * dist
                            val pSize = 70f * ability.bonusArea
                            vm.groundSpellPools.safeAdd(
                                GroundSpellPool(
                                    id = vm.nextId(),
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
                                vm.particles.safeAdd(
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
                    vm.activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = vm.nextId(),
                            originX = vm.playerX,
                            originY = vm.playerY,
                            x = vm.playerX,
                            y = vm.playerY,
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
                val target = vm.findClosestEnemy()
                val angle = if (target != null) {
                    kotlin.math.atan2(target.y - vm.playerY, target.x - vm.playerX)
                } else {
                    if (vm.isFacingLeft) Math.PI.toFloat() else 0f
                }
                val vx = cos(angle) * 7f
                val vy = sin(angle) * 7f
                vm.activeProjectiles.safeAdd(
                    ActiveProjectile(
                        id = vm.nextId(),
                        originX = vm.playerX,
                        originY = vm.playerY,
                        x = vm.playerX,
                        y = vm.playerY,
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
                val targets = synchronized(vm.activeMonsters) { vm.activeMonsters.shuffled().take(targetCount) }
                targets.forEach { enemy ->
                    val multiplier = DamageSystem.getMultiplier(DamageElement.ICE, enemy.monsterType.armorType)
                    val dmg = finalDamage * 0.5f * multiplier
                    enemy.currentHp -= dmg
                    enemy.statusCooldown = vm.gameTimeTicks + 180L
                    vm.spawnFlashDamageFloatingText("❄️ ${dmg.toInt()}", enemy.x, enemy.y - 12f, Color(DamageElement.ICE.colorHex))
                    repeat(8) {
                        vm.particles.safeAdd(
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
                val target = vm.findClosestEnemy()
                val angle = if (target != null) {
                    kotlin.math.atan2(target.y - vm.playerY, target.x - vm.playerX)
                } else {
                    if (vm.isFacingLeft) Math.PI.toFloat() else 0f
                }
                val vx = cos(angle) * 15f
                val vy = sin(angle) * 15f
                vm.activeProjectiles.safeAdd(
                    ActiveProjectile(
                        id = vm.nextId(),
                        originX = vm.playerX,
                        originY = vm.playerY,
                        x = vm.playerX,
                        y = vm.playerY,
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
                    val px = vm.playerX + cos(angle) * rDist
                    val py = vm.playerY + sin(angle) * rDist
                    vm.particles.safeAdd(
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
                    vm.particles.safeAdd(
                        Particle(
                            x = vm.playerX,
                            y = vm.playerY,
                            vx = cos(angle) * 7f,
                            vy = sin(angle) * 7f,
                            color = Color(0xFFFFFF00),
                            size = 5f
                        )
                    )
                }
                synchronized(vm.activeMonsters) {
                    vm.activeMonsters.forEach { m ->
                        val dx = m.x - vm.playerX
                        val dy = m.y - vm.playerY
                        val distSq = dx * dx + dy * dy
                        if (distSq < stunRadius * stunRadius) {
                            val multiplier = DamageSystem.getMultiplier(DamageElement.LIGHTNING, m.monsterType.armorType)
                            val dmg = finalDamage * 1.1f * multiplier
                            m.currentHp -= dmg
                            m.statusCooldown = vm.gameTimeTicks + stunDurationTicks
                            vm.spawnFlashDamageFloatingText("⚡ ${dmg.toInt()}", m.x, m.y - 12f, Color(DamageElement.LIGHTNING.colorHex))
                        }
                    }
                }
            }
            "monsoon_flux" -> {
                val target = vm.findClosestEnemy()
                val targetX = target?.x ?: (vm.playerX + Random.nextFloat() * 100f - 50f)
                val targetY = target?.y ?: (vm.playerY + Random.nextFloat() * 100f - 50f)
                val poolRadius = 100f * ability.bonusArea
                synchronized(vm.groundSpellPools) {
                    vm.groundSpellPools.safeAdd(
                        GroundSpellPool(
                            id = vm.nextId(),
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
                synchronized(vm.particles) {
                    repeat(10) {
                        vm.particles.safeAdd(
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

    fun getAbilityBaseCooldown(id: String): Long {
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

    private fun triggerScytheLaunch(vm: GameViewModel, angle: Float, mightMultiplier: Float) {
        val lvl = vm.getPetLevel(CompanionType.GRIMMY)
        val vx = cos(angle) * 6.5f
        val vy = sin(angle) * 6.5f
        vm.activeProjectiles.safeAdd(
            ActiveProjectile(
                id = vm.nextId(),
                originX = vm.playerX,
                originY = vm.playerY,
                x = vm.playerX,
                y = vm.playerY,
                vx = vx,
                vy = vy,
                lifeSpanSec = 1.2f,
                damage = (20f + (lvl - 1) * 10f) * mightMultiplier,
                radius = 16f,
                penetrates = true,
                sourceAbilityId = "grimmy_scythe",
                vampiricHealChance = 0f,
                knockback = 45f,
                graphicType = 2,
                damageElement = DamageElement.DARK
            )
        )
    }

    private fun launchFireballAt(vm: GameViewModel, targetX: Float, targetY: Float, mightMultiplier: Float) {
        val lvl = vm.getPetLevel(CompanionType.FENIX)
        val dx = targetX - vm.playerX
        val dy = targetY - vm.playerY
        val dist = sqrt(dx * dx + dy * dy)
        if (dist > 0) {
            val vx = (dx / dist) * 7.5f
            val vy = (dy / dist) * 7.5f
            vm.activeProjectiles.safeAdd(
                ActiveProjectile(
                    id = vm.nextId(),
                    originX = vm.playerX,
                    originY = vm.playerY,
                    x = vm.playerX,
                    y = vm.playerY,
                    vx = vx,
                    vy = vy,
                    lifeSpanSec = 2.0f,
                    damage = (35f + (lvl - 1) * 5f) * mightMultiplier,
                    radius = 20f,
                    penetrates = true,
                    sourceAbilityId = "fenix_fire",
                    vampiricHealChance = 0f,
                    knockback = 15f,
                    graphicType = 1,
                    damageElement = DamageElement.FIRE
                )
            )
        }
    }

    private fun launchHomingFireballAt(vm: GameViewModel, enemy: ActiveMonster, mightMultiplier: Float) {
        val lvl = vm.getPetLevel(CompanionType.DRAGONET)
        val dx = enemy.x - vm.playerX
        val dy = enemy.y - vm.playerY
        val dist = sqrt(dx * dx + dy * dy)
        if (dist > 0) {
            val vx = (dx / dist) * 8f
            val vy = (dy / dist) * 8f
            vm.activeProjectiles.safeAdd(
                ActiveProjectile(
                    id = vm.nextId(),
                    originX = vm.playerX,
                    originY = vm.playerY,
                    x = vm.playerX,
                    y = vm.playerY,
                    vx = vx,
                    vy = vy,
                    lifeSpanSec = 3.0f,
                    damage = (30f + (lvl - 1) * 15f) * mightMultiplier,
                    radius = 20f,
                    penetrates = false,
                    isHoming = true,
                    sourceAbilityId = "fenix_fire",
                    vampiricHealChance = 0f,
                    knockback = 10f,
                    graphicType = 1,
                    damageElement = DamageElement.FIRE
                )
            )
        }
    }

    private fun triggerFreezingPulse(vm: GameViewModel) {
        val lvl = vm.getPetLevel(CompanionType.FROSTY)
        val freezeDuration = 90L + (lvl - 1) * 18L
        synchronized(vm.activeMonsters) {
            vm.activeMonsters.forEach { m ->
                val dx = m.x - vm.playerX
                val dy = m.y - vm.playerY
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < 200f) {
                    m.statusCooldown = vm.gameTimeTicks + freezeDuration
                    vm.spawnFlashDamageFloatingText("❄️ FREEZE!", m.x, m.y - 12f, Color(0xFF80DEEA))
                }
            }
        }
        repeat(15) {
            val ang = Random.nextFloat() * 2f * Math.PI.toFloat()
            val spd = Random.nextFloat() * 4f + 2f
            vm.particles.safeAdd(
                Particle(
                    x = vm.playerX,
                    y = vm.playerY,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd,
                    color = Color(0xFFB2EBF2),
                    size = 5f,
                    lifeSec = 0.5f
                )
            )
        }
    }

    private fun triggerStompWall(vm: GameViewModel, mightMultiplier: Float) {
        val lvl = vm.getPetLevel(CompanionType.GOLEM)
        vm.activeProjectiles.safeAdd(
            ActiveProjectile(
                id = vm.nextId(),
                originX = vm.playerX,
                originY = vm.playerY,
                x = vm.playerX,
                y = vm.playerY,
                vx = 0f,
                vy = 0f,
                lifeSpanSec = 0.3f,
                damage = (15f + (lvl - 1) * 5f) * mightMultiplier,
                radius = 140f,
                penetrates = true,
                sourceAbilityId = "golem_slam",
                vampiricHealChance = 0f,
                knockback = 80f + (lvl - 1) * 10f,
                graphicType = 1,
                damageElement = DamageElement.EARTH
            )
        )
    }

    private fun triggerCyberShockwave(vm: GameViewModel, dmg: Float, stunDuration: Long, mightMultiplier: Float) {
        val radius = 180f
        synchronized(vm.activeMonsters) {
            vm.activeMonsters.forEach { m ->
                val dx = m.x - vm.playerX
                val dy = m.y - vm.playerY
                if (dx * dx + dy * dy < radius * radius) {
                    m.currentHp -= dmg * mightMultiplier
                    m.statusCooldown = vm.gameTimeTicks + stunDuration
                    vm.spawnFlashDamageFloatingText("⚡ ${dmg.toInt()}", m.x, m.y - 15f, Color(0xFF00E5FF))
                }
            }
        }
        synchronized(vm.particles) {
            repeat(16) { i ->
                val ang = (i * 22.5f) * (Math.PI / 180f)
                vm.particles.safeAdd(
                    Particle(
                        x = vm.playerX,
                        y = vm.playerY,
                        vx = cos(ang).toFloat() * 4f,
                        vy = sin(ang).toFloat() * 4f,
                        color = Color(0xFF00E5FF),
                        size = 4f,
                        lifeSec = 0.3f
                    )
                )
            }
        }
    }

    private fun executeStageBossBehavior(
        vm: GameViewModel,
        m: ActiveMonster,
        targetX: Float,
        targetY: Float,
        tormentSpeedMult: Float,
        pullX: Float,
        pullY: Float,
        petSpeedMultiplier: Float
    ) {
        val bossTier = m.monsterType.bossTier
        val gameTicks = vm.gameTimeTicks
        
        val dx = targetX - m.x
        val dy = targetY - m.y
        val distSq = dx * dx + dy * dy
        val dist = sqrt(distSq)
        
        var baseSpeedMultiplier = 1.0f
        
        when (bossTier) {
            1 -> {
                // Tier 1: Sprint charge
                val cycleTick = gameTicks % 240
                if (cycleTick in 0..45) {
                    baseSpeedMultiplier = 3.5f
                    if (gameTicks % 4 == 0L) {
                        synchronized(vm.particles) {
                            vm.particles.safeAdd(
                                Particle(
                                    x = m.x,
                                    y = m.y,
                                    vx = Random.nextFloat() * 1.5f - 0.75f,
                                    vy = Random.nextFloat() * 1.5f - 0.75f,
                                    color = m.monsterType.color,
                                    size = 12f,
                                    lifeSec = 0.4f
                                )
                            )
                        }
                    }
                }
            }
            2 -> {
                // Tier 2: Projectile Ring Nova
                val cycleTick = gameTicks % 240
                if (cycleTick in 0..15) {
                    baseSpeedMultiplier = 0.0f
                    if (gameTicks % 3 == 0L) {
                        synchronized(vm.particles) {
                            vm.particles.safeAdd(Particle(m.x, m.y - 15f, Random.nextFloat() * 4f - 2f, Random.nextFloat() * -3f - 1f, Color.White, size = 6f))
                        }
                    }
                }
                if (cycleTick == 15L) {
                    val numProjectiles = 12
                    val angleStep = (2.0 * Math.PI / numProjectiles)
                    for (i in 0 until numProjectiles) {
                        val angle = i * angleStep
                        val vx = cos(angle).toFloat() * 6.0f
                        val vy = sin(angle).toFloat() * 6.0f
                        synchronized(vm.activeProjectiles) {
                            vm.activeProjectiles.safeAdd(
                                ActiveProjectile(
                                    id = vm.nextId(),
                                    originX = m.x,
                                    originY = m.y,
                                    x = m.x,
                                    y = m.y,
                                    vx = vx,
                                    vy = vy,
                                    lifeSpanSec = 3.5f,
                                    damage = m.monsterType.damage * 0.8f,
                                    radius = 14f,
                                    penetrates = false,
                                    isHoming = false,
                                    sourceAbilityId = "boss_nova_shot",
                                    vampiricHealChance = 0f,
                                    knockback = 10f,
                                    graphicType = 1,
                                    damageElement = m.monsterType.element
                                )
                            )
                        }
                    }
                    vm.playSynthSfx("zap")
                }
            }
            3 -> {
                // Tier 3: Persistent elemental damage hazard pools
                val cycleTick = gameTicks % 300
                if (cycleTick == 0L) {
                    val poolColor = when (m.monsterType.element) {
                        DamageElement.FIRE -> Color(0xFFFF5722)
                        DamageElement.ICE -> Color(0xFF00E5FF)
                        DamageElement.POISON -> Color(0xFF00E676)
                        DamageElement.DARK -> Color(0xFF6A0DAD)
                        DamageElement.LIGHTNING -> Color(0xFFFFEB3B)
                        else -> Color(0xFFFF8F00)
                    }
                    synchronized(vm.groundSpellPools) {
                        vm.groundSpellPools.safeAdd(
                            GroundSpellPool(
                                id = vm.nextId(),
                                x = targetX,
                                y = targetY,
                                radius = 100f,
                                damagePerTick = m.monsterType.damage * 0.4f,
                                lifeSpanMs = 3000L,
                                creationTime = System.currentTimeMillis(),
                                sourceId = "boss_hazard_pool",
                                color = poolColor
                            )
                        )
                    }
                    vm.playSynthSfx("meteor")
                }
            }
            4 -> {
                // Tier 4: Ground geyser eruption warning/triggers
                val cycleTick = gameTicks % 200
                if (cycleTick == 0L) {
                    m.lastShotTime = targetX.toLong()
                    m.animFrame = targetY.toInt()
                }
                if (cycleTick == 30L) {
                    val tx = m.lastShotTime.toFloat()
                    val ty = m.animFrame.toFloat()
                    
                    val offsets = listOf(Pair(0f, 0f), Pair(-70f, 50f), Pair(70f, 50f))
                    offsets.forEach { offset ->
                        val ex = tx + offset.first
                        val ey = ty + offset.second
                        synchronized(vm.groundSpellPools) {
                            vm.groundSpellPools.safeAdd(
                                GroundSpellPool(
                                    id = vm.nextId(),
                                    x = ex,
                                    y = ey,
                                    radius = 80f,
                                    damagePerTick = m.monsterType.damage * 1.5f,
                                    lifeSpanMs = 800L,
                                    creationTime = System.currentTimeMillis(),
                                    sourceId = "boss_geyser_eruption",
                                    color = Color(0xFFFF3D00)
                                )
                            )
                        }
                    }
                    vm.playSynthSfx("explosion")
                }
            }
            5 -> {
                // Tier 5: Teleport behind player and spawn homing projectile ring
                val cycleTick = gameTicks % 360
                if (cycleTick == 0L) {
                    val blinkAngle = Random.nextFloat() * 2f * Math.PI.toFloat()
                    val blinkDist = 120f
                    
                    synchronized(vm.particles) {
                        repeat(8) {
                            vm.particles.safeAdd(Particle(m.x, m.y, Random.nextFloat()*3f-1.5f, Random.nextFloat()*3f-1.5f, Color.DarkGray, size = 8f))
                        }
                    }
                    
                    m.x = targetX + cos(blinkAngle) * blinkDist
                    m.y = targetY + sin(blinkAngle) * blinkDist
                    
                    synchronized(vm.particles) {
                        repeat(10) {
                            vm.particles.safeAdd(Particle(m.x, m.y, Random.nextFloat()*4f-2f, Random.nextFloat()*4f-2f, m.monsterType.color, size = 10f))
                        }
                    }
                    
                    synchronized(vm.groundSpellPools) {
                        vm.groundSpellPools.safeAdd(
                            GroundSpellPool(
                                id = vm.nextId(),
                                x = targetX,
                                y = targetY,
                                radius = 140f,
                                damagePerTick = m.monsterType.damage * 0.6f,
                                lifeSpanMs = 2000L,
                                creationTime = System.currentTimeMillis(),
                                sourceId = "boss_freeze_wave",
                                color = Color(0xFF80DEEA)
                            )
                        )
                    }
                    
                    val numProjectiles = 16
                    val angleStep = (2.0 * Math.PI / numProjectiles)
                    for (i in 0 until numProjectiles) {
                        val angle = i * angleStep
                        val vx = cos(angle).toFloat() * 5.0f
                        val vy = sin(angle).toFloat() * 5.0f
                        synchronized(vm.activeProjectiles) {
                            vm.activeProjectiles.safeAdd(
                                ActiveProjectile(
                                    id = vm.nextId(),
                                    originX = m.x,
                                    originY = m.y,
                                    x = m.x,
                                    y = m.y,
                                    vx = vx,
                                    vy = vy,
                                    lifeSpanSec = 4.0f,
                                    damage = m.monsterType.damage * 0.9f,
                                    radius = 12f,
                                    penetrates = false,
                                    isHoming = true,
                                    sourceAbilityId = "boss_homing_shot",
                                    vampiricHealChance = 0f,
                                    knockback = 5f,
                                    graphicType = 1,
                                    damageElement = m.monsterType.element
                                )
                            )
                        }
                    }
                    vm.playSynthSfx("haste")
                }
            }
        }
        
        val finalMultiplier = baseSpeedMultiplier * petSpeedMultiplier
        if (dist > 0.1f) {
            m.x += (dx / dist) * (m.monsterType.baseSpeed * tormentSpeedMult * finalMultiplier) + pullX
            m.y += (dy / dist) * (m.monsterType.baseSpeed * tormentSpeedMult * finalMultiplier) + pullY
        } else {
            m.x += pullX
            m.y += pullY
        }
    }
}
