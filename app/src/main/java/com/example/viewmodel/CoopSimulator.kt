package com.example.viewmodel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewModelScope
import com.example.model.*
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object CoopSimulator {

    fun update(vm: GameViewModel, livenessMight: Float) {
        synchronized(vm.coopPlayers) {
            vm.coopPlayers.forEach { peer ->
                if (peer.isDowned) {
                    val pdx = vm.playerX - peer.x
                    val pdy = vm.playerY - peer.y
                    val pdistSq = pdx * pdx + pdy * pdy
                    if (pdistSq < 50f * 50f && !vm.isPlayerDowned) {
                        peer.reviveProgress += 0.008f
                        if (peer.reviveProgress >= 1f) {
                            peer.isDowned = false
                            peer.currentHp = peer.maxHp * 0.4f
                            peer.reviveProgress = 0f
                            peer.chatBubbleText = "Thanks for the save!"
                            peer.chatBubbleAge = 120
                            vm.spawnFlashDamageFloatingText("✨ REVIVED ALLY!", peer.x, peer.y - 25f, Color.Green)
                            vm.coopChatLogs.add("✨ [System]: You successfully revived ${peer.name}!")
                        }
                    } else {
                        peer.reviveProgress = maxOf(0f, peer.reviveProgress - 0.002f)
                    }
                } else {
                    // Update normal peer AI
                    val targetEnemy = synchronized(vm.activeMonsters) {
                        vm.activeMonsters.minByOrNull { m ->
                            val dx = m.x - peer.x
                            val dy = m.y - peer.y
                            dx * dx + dy * dy
                        }
                    }
                    val followDistSq = 280f * 280f
                    val pdx = vm.playerX - peer.x
                    val pdy = vm.playerY - peer.y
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
                    val pCool = GamePhysicsEngine.getAbilityBaseCooldown(peer.heroType.activeAbilityId)
                    if (vm.gameTimeTicks - peer.lastAttackTime >= pCool * 1.25f) {
                        peer.lastAttackTime = vm.gameTimeTicks
                        firePeerActiveAbility(vm, peer, livenessMight)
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
        if (vm.isPlayerDowned) {
            val reviver = synchronized(vm.coopPlayers) {
                vm.coopPlayers.filter { !it.isDowned }.minByOrNull { peer ->
                    val dx = peer.x - vm.playerX
                    val dy = peer.y - vm.playerY
                    dx * dx + dy * dy
                }
            }
            if (reviver != null) {
                val pdx = vm.playerX - reviver.x
                val pdy = vm.playerY - reviver.y
                val pdistSq = pdx * pdx + pdy * pdy
                if (pdistSq > 15f * 15f) {
                    val pdist = sqrt(pdistSq)
                    reviver.isMoving = true
                    reviver.isFacingLeft = pdx < 0
                    reviver.x += (pdx / pdist) * reviver.heroType.baseSpeed * 1.15f
                    reviver.y += (pdy / pdist) * reviver.heroType.baseSpeed * 1.15f
                } else {
                    reviver.isMoving = false
                    vm.playerReviveProgress += 0.008f
                    reviver.chatBubbleText = "Reviving you! Clear them!"
                    reviver.chatBubbleAge = 60
                    if (vm.playerReviveProgress >= 1f) {
                        vm.isPlayerDowned = false
                        vm.playerHp = vm.playerMaxHp * 0.35f
                        vm.playerReviveProgress = 0f
                        vm.spawnFlashDamageFloatingText("✨ REVIVED!", vm.playerX, vm.playerY - 30f, Color.Green)
                        vm.coopChatLogs.add("✨ [System]: ${reviver.name} successfully revived you!")
                    }
                }
            } else {
                val allDowned = synchronized(vm.coopPlayers) { vm.coopPlayers.all { it.isDowned } }
                if (allDowned) {
                    vm.triggerGameOver()
                }
            }
        }
    }

    private fun firePeerActiveAbility(vm: GameViewModel, peer: CoopPlayer, might: Float) {
        val radius = 12f
        val finalDamage = 13f * might * 0.75f
        val count = 2

        when (peer.heroType.activeAbilityId) {
            "arrow_storm" -> vm.playSynthSfx("arrow")
            "flame_ring" -> vm.playSynthSfx("fire")
            "holy_cross" -> vm.playSynthSfx("holy")
            "sun_ray" -> vm.playSynthSfx("zap")
        }

        when (peer.heroType.activeAbilityId) {
            "arrow_storm" -> {
                val baseAngle = if (peer.isFacingLeft) Math.PI.toFloat() else 0f
                for (i in 0 until count) {
                    val angleOffset = (i - (count - 1) / 2f) * 0.15f
                    val ang = baseAngle + angleOffset
                    val vx = cos(ang) * 9.5f
                    val vy = sin(ang) * 9.5f
                    vm.activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = vm.nextId(),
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
                    vm.activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = vm.nextId(),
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
                vm.activeProjectiles.safeAdd(
                    ActiveProjectile(
                        id = vm.nextId(),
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
                val nearbyEnemy = synchronized(vm.activeMonsters) { vm.activeMonsters.shuffled().firstOrNull() }
                if (nearbyEnemy != null) {
                    vm.activeProjectiles.safeAdd(
                        ActiveProjectile(
                            id = vm.nextId(),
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

    fun selectLobby(vm: GameViewModel, lobby: CoopLobbyInfo) {
        vm.selectedLobbyId = lobby.id
        vm.isHostMatch = false
        synchronized(vm.coopPlayers) {
            vm.coopPlayers.clear()
            
            // Add 2 simulated peer teammates
            vm.coopPlayers.add(
                CoopPlayer(
                    id = vm.nextId(),
                    name = lobby.hostName,
                    x = vm.playerX - 45f,
                    y = vm.playerY + 25f,
                    heroType = if (vm.selectedHero == HeroType.AZRIN) HeroType.AZRAEL else HeroType.AZRIN,
                    companionType = CompanionType.GOLEM,
                    currentHp = 100f,
                    maxHp = 100f
                )
            )
            if (lobby.currentPlayers > 1) {
                vm.coopPlayers.add(
                    CoopPlayer(
                        id = vm.nextId(),
                        name = "MageGiga_7",
                        x = vm.playerX + 45f,
                        y = vm.playerY - 25f,
                        heroType = HeroType.EZEKIEL,
                        companionType = CompanionType.PIXIE,
                        currentHp = 140f,
                        maxHp = 140f
                    )
                )
            }
        }
        vm.coopChatLogs.add("Joined Lobby '${lobby.name}'! Say hi to your team!")
    }

    fun hostLobby(vm: GameViewModel, name: String) {
        vm.selectedLobbyId = "LOBBY_HOST_" + kotlin.random.Random.nextInt(100, 999)
        vm.isHostMatch = true
        synchronized(vm.coopPlayers) {
            vm.coopPlayers.clear()
        }
        vm.coopChatLogs.add("Lobby '$name' hosted successfully! Waiting for peers to join...")
        
        // Add random cool peers shortly
        vm.viewModelScope.launch {
            delay(1500)
            if (vm.selectedLobbyId.isNotEmpty()) {
                synchronized(vm.coopPlayers) {
                    vm.coopPlayers.add(
                        CoopPlayer(
                            id = vm.nextId(),
                            name = "XenoSlash",
                            x = vm.playerX - 40f,
                            y = vm.playerY + 40f,
                            heroType = HeroType.AZRAEL,
                            companionType = CompanionType.FENIX,
                            currentHp = 80f,
                            maxHp = 80f
                        )
                    )
                }
                vm.coopChatLogs.add("💬 XenoSlash joined the chamber.")
            }
            delay(1500)
            if (vm.selectedLobbyId.isNotEmpty()) {
                synchronized(vm.coopPlayers) {
                    vm.coopPlayers.add(
                        CoopPlayer(
                            id = vm.nextId(),
                            name = "RaphaelSunGod",
                            x = vm.playerX + 45f,
                            y = vm.playerY + 15f,
                            heroType = HeroType.RAPHAEL,
                            companionType = CompanionType.GOLEM,
                            currentHp = 120f,
                            maxHp = 120f
                        )
                    )
                }
                vm.coopChatLogs.add("💬 RaphaelSunGod joined the chamber.")
            }
        }
    }

    fun sendChatMessage(vm: GameViewModel, msg: String) {
        if (msg.trim().isEmpty()) return
        vm.coopChatLogs.add("💬 [Me]: $msg")
        vm.coopChatMessage = ""
        // Simulate peer fast answers
        vm.viewModelScope.launch {
            delay(1000)
            val responder = synchronized(vm.coopPlayers) {
                if (vm.isCoopMode && vm.coopPlayers.isNotEmpty()) {
                    vm.coopPlayers.random()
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
            }
        }
    }
}
