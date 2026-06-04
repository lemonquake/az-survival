package com.example.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.model.CompanionType
import com.example.model.HeroType
import com.example.model.MonsterType
import com.example.model.MapTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.abs

object GameSprites {

    // --- Renders Hero Characters ---
    fun drawHero(
        scope: DrawScope,
        heroType: HeroType,
        x: Float,
        y: Float,
        isFacingLeft: Boolean,
        walkCycles: Float,          // walking counter (0 to 2PI)
        isMoving: Boolean,
        hpPercent: Float,           // 0f to 1.0f (high/low HP states)
        tickTimer: Float,           // generic loop timers for idle patterns
        attackAnimFactor: Float,    // 0f to 1.0f (swing angle)
        selectedIdleState: Int      // 0 = Normal, 1 = Ready Stance, 2 = Mystic, 3 = Tired
    ) {
        scope.withTransform({
            translate(x, y)
            if (isFacingLeft) {
                scale(-1f, 1f, pivot = Offset.Zero)
            }
        }) {
            // Breathing factor
            val breathe = cos(tickTimer * 5f) * 0.05f
            val legSwing = if (isMoving) sin(walkCycles * 10f) * 12f else 0f
            val isTired = hpPercent < 0.35f || selectedIdleState == 3

            // Handle 4 Idle states and walking stance
            val squishWidth = 1f + (if (isTired) breathe * 0.6f else breathe * 0.3f)
            val squishHeight = 1f - (if (isTired) breathe * 1.1f else breathe * 0.4f)
            
            // Render Shadows on bottom
            drawOval(
                color = Color(0x66000000),
                topLeft = Offset(-14f, 22f),
                size = Size(28f, 10f)
            )

            // Dynamic rotation for walking bounce
            val walkBounceY = if (isMoving) abs(sin(walkCycles * 10f)) * -4f else 0f

            withTransform({
                translate(0f, walkBounceY)
                scale(squishWidth, squishHeight, pivot = Offset(0f, 20f))
            }) {
                // Draw Legs
                val legColor = Color(0xFF1E1E1E)
                // Left Leg
                drawRect(
                    color = legColor,
                    topLeft = Offset(-6f + legSwing / 2f, 16f),
                    size = Size(4f, 8f)
                )
                // Right Leg
                drawRect(
                    color = legColor,
                    topLeft = Offset(2f - legSwing / 2f, 16f),
                    size = Size(4f, 8f)
                )

                // Draw Head & Hair
                when (heroType) {
                    HeroType.AZRIN -> {
                        // Tunic Body (Nature Emerald Green)
                        val tunicPath = Path().apply {
                            moveTo(-10f, 16f)
                            lineTo(10f, 16f)
                            lineTo(8f, -4f)
                            lineTo(-8f, -4f)
                            close()
                        }
                        drawPath(tunicPath, color = Color(0xFF2E7D32))
                        
                        // Golden Cross Belts (Wood & Gold theme)
                        drawLine(Color(0xFFFFD700), Offset(-6f, -3f), Offset(6f, 14f), strokeWidth = 3f)
                        drawLine(Color(0xFF5D4037), Offset(6f, -3f), Offset(-6f, 14f), strokeWidth = 2f)

                        // Head (Skin)
                        drawCircle(Color(0xFFFFE0B2), radius = 10f, center = Offset(0f, -12f))

                        // Golden Hair (Blonde)
                        val hairPath = Path().apply {
                            moveTo(-11f, -14f)
                            lineTo(11f, -14f)
                            lineTo(12f, -8f)
                            lineTo(8f, -22f)
                            lineTo(-8f, -22f)
                            lineTo(-12f, -8f)
                            close()
                        }
                        drawPath(hairPath, color = Color(0xFFFFD54F))

                        // Green Feather Hood Arch
                        drawArc(
                            color = Color(0xFF1B5E20),
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(-11f, -22f),
                            size = Size(22f, 18f),
                            style = Stroke(3f)
                        )

                        // Bow (Equipped weapon)
                        withTransform({
                            rotate(if (isMoving) -5f else -15f + attackAnimFactor * -35f, pivot = Offset(12f, 4f))
                        }) {
                            // Dark wood styled bow
                            drawArc(
                                color = Color(0xFF5D4037),
                                startAngle = 270f,
                                sweepAngle = 180f,
                                useCenter = false,
                                topLeft = Offset(6f, -12f),
                                size = Size(10f, 26f),
                                style = Stroke(4f, cap = StrokeCap.Round)
                            )
                            // Bow string
                            drawLine(Color(0xFFE0E0E0), Offset(11f, -12f), Offset(11f, 14f), strokeWidth = 1f)
                        }
                    }

                    HeroType.AZRAEL -> {
                        // Mystic robes (Purple & Neon Pink Trim)
                        val robePath = Path().apply {
                            moveTo(-11f, 16f)
                            lineTo(11f, 16f)
                            lineTo(7f, -4f)
                            lineTo(-7f, -4f)
                            close()
                        }
                        drawPath(robePath, color = Color(0xFF4A148C))
                        drawPath(robePath, color = Color(0xFFD81B60), style = Stroke(2f)) // Violet neon trim

                        // Cape
                        val capePath = Path().apply {
                            moveTo(-8f, -4f)
                            lineTo(-16f, 12f)
                            lineTo(-5f, 16f)
                            close()
                        }
                        drawPath(capePath, color = Color(0xFF880E4F))

                        // Head (Skin)
                        drawCircle(Color(0xFFFFF3E0), radius = 9f, center = Offset(0f, -11f))

                        // Glowing Pink Hair and Dark Halo
                        drawCircle(Color(0xFFFF4081), radius = 10f, center = Offset(-2f, -13f))
                        drawArc(
                            color = Color(0xFFFFD700),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(-10f, -28f),
                            size = Size(20f, 6f),
                            style = Stroke(2f)
                        )

                        // Mystic Floating Wand (Aesthetic unique accessory)
                        val wAngle = tickTimer * 6f
                        val wOffset = Offset(14f + cos(wAngle) * 3f, -8f + sin(wAngle) * 4f)
                        drawCircle(Color(0xFFFFD700), radius = 4f, center = wOffset)
                        drawCircle(Color(0xFFFF4081), radius = 2f, center = wOffset)
                    }

                    HeroType.EZEKIEL -> {
                        // Golden Paladin Steel-Plated Heavy Armor
                        val armorPath = Path().apply {
                            moveTo(-13f, 16f)
                            lineTo(13f, 16f)
                            lineTo(10f, -3f)
                            lineTo(-10f, -3f)
                            close()
                        }
                        drawPath(armorPath, color = Color(0xFFFFA000)) // Golden primary
                        drawPath(armorPath, color = Color(0xFF1976D2), style = Stroke(2f)) // Blue trim

                        // Giant Shoulders (Spaulders)
                        drawCircle(Color(0xFFFFD54F), radius = 6f, center = Offset(-10f, -3f))
                        drawCircle(Color(0xFFFFD54F), radius = 6f, center = Offset(10f, -3f))

                        // Head (With Golden Knight Visor Helmet)
                        drawCircle(Color(0xFFB0BEC5), radius = 10f, center = Offset(0f, -13f))
                        drawRect(Color(0xFFFFA000), topLeft = Offset(-10f, -18f), size = Size(20f, 6f)) // Helmet crest
                        // Visor glowing slit (Blue)
                        drawRect(Color(0xFF00E5FF), topLeft = Offset(-5f, -13f), size = Size(10f, 2.5f))

                        // Giant Shield on Back
                        withTransform({
                            rotate(-10f + tickTimer * 2f, pivot = Offset(-14f, 2f))
                        }) {
                            drawCircle(Color(0xFF78909C), radius = 11f, center = Offset(-14f, 2f))
                            drawCircle(Color(0xFFFFD700), radius = 9f, center = Offset(-14f, 2f))
                            // Draw gold cross in the shield center
                            drawRect(Color(0xFFD84315), topLeft = Offset(-16f, 0f), size = Size(4f, 4f))
                        }
                    }

                    HeroType.RAPHAEL -> {
                        // White Gold Robes (Priest theme)
                        val robePath = Path().apply {
                            moveTo(-10f, 16f)
                            lineTo(10f, 16f)
                            lineTo(6f, -3f)
                            lineTo(-6f, -3f)
                            close()
                        }
                        drawPath(robePath, color = Color(0xFFF5F5F5)) // Pure white robe
                        drawPath(robePath, color = Color(0xFFFFD700), style = Stroke(2.5f)) // Rich gold lining

                        // Red/Crimson Satchel
                        drawRect(Color(0xFFC62828), topLeft = Offset(-5f, 2f), size = Size(10f, 5f))

                        // Head (Sun Warden Hair)
                        drawCircle(Color(0xFFFFE0B2), radius = 9.5f, center = Offset(0f, -12f))
                        // Fiery Crimson-Orange Hair spiking backwards
                        val redHair = Path().apply {
                            moveTo(-8f, -13f)
                            lineTo(-13f, -22f)
                            lineTo(-4f, -19f)
                            lineTo(0f, -24f)
                            lineTo(5f, -19f)
                            lineTo(11f, -15f)
                            close()
                        }
                        drawPath(redHair, color = Color(0xFFE64A19))

                        // Sun Staff weapon
                        withTransform({
                            rotate(cos(tickTimer * 4f) * 10f, pivot = Offset(12f, 8f))
                        }) {
                            // Staff pole (Wood/Gold)
                            drawRect(Color(0xFF5D4037), topLeft = Offset(11f, -18f), size = Size(2.5f, 36f))
                            // Staff Top Sun disk
                            drawCircle(Color(0xFFFFD700), radius = 6f, center = Offset(12f, -18f))
                            drawCircle(Color(0xFFFF5722), radius = 3f, center = Offset(12f, -18f))
                        }
                    }

                    HeroType.AZAZEL -> {
                        // Dark Robes
                        val robePath = Path().apply {
                            moveTo(-10f, 16f)
                            lineTo(10f, 16f)
                            lineTo(7f, -3f)
                            lineTo(-7f, -3f)
                            close()
                        }
                        drawPath(robePath, color = Color(0xFF1A1A2E)) // Dark purple/black robe
                        drawPath(robePath, color = Color(0xFFE94560), style = Stroke(2f)) // Crimson lining

                        // Cosmic Scepter
                        withTransform({
                            rotate(cos(tickTimer * 3f) * 15f, pivot = Offset(12f, 4f))
                        }) {
                            // Staff pole
                            drawRect(Color(0xFF0F3460), topLeft = Offset(11f, -16f), size = Size(2.5f, 32f))
                            // Cosmic orb top
                            drawCircle(Color(0xFFE94560), radius = 5f, center = Offset(12f, -16f))
                            drawCircle(Color.White, radius = 2f, center = Offset(12f, -16f))
                        }

                        // Head (Pale skin)
                        drawCircle(Color(0xFFECEFF1), radius = 9f, center = Offset(0f, -12f))

                        // Dark Purple wings (left & right on back)
                        withTransform({
                            translate(-12f, -10f)
                            rotate(-20f + sin(tickTimer * 4f) * 8f)
                        }) {
                            val wing = Path().apply {
                                moveTo(0f, 0f)
                                lineTo(-14f, -10f)
                                lineTo(-8f, 5f)
                                lineTo(-16f, 10f)
                                lineTo(0f, 12f)
                                close()
                            }
                            drawPath(wing, color = Color(0xFF4A148C))
                            drawPath(wing, color = Color(0xFF8E24AA), style = Stroke(1.5f))
                        }
                    }

                    HeroType.ONNEL -> {
                        // Green Gold Armor Plates
                        val platePath = Path().apply {
                            moveTo(-9f, 16f)
                            lineTo(9f, 16f)
                            lineTo(8f, -4f)
                            lineTo(-8f, -4f)
                            close()
                        }
                        drawPath(platePath, color = Color(0xFF1B5E20)) // Dark Green armor plate
                        drawPath(platePath, color = Color(0xFFFFD700), style = Stroke(2f)) // Gold lining

                        // Warhammer weapon
                        withTransform({
                            rotate(-20f + sin(tickTimer * 2f) * 12f, pivot = Offset(12f, 6f))
                        }) {
                            // Hammer shaft
                            drawRect(Color(0xFF5D4037), topLeft = Offset(11f, -14f), size = Size(3f, 30f))
                            // Huge Gold Hammer Head
                            drawRect(Color(0xFFFFD700), topLeft = Offset(6f, -20f), size = Size(13f, 8f))
                            drawRect(Color(0xFFB2FF59), topLeft = Offset(9f, -18f), size = Size(7f, 4f)) // Glowing emerald core
                        }

                        // Head (Golden Helmet)
                        drawCircle(Color(0xFFFFD700), radius = 9.5f, center = Offset(0f, -13f))
                        // T-shaped visor
                        drawRect(Color(0xFF1B5E20), topLeft = Offset(-3f, -15f), size = Size(6f, 4f))
                        drawRect(Color(0xFF1B5E20), topLeft = Offset(-1f, -15f), size = Size(2f, 8f))
                    }

                    HeroType.GREGGY -> {
                        // Blue-Silver Plate Suit
                        val chestPath = Path().apply {
                            moveTo(-9f, 16f)
                            lineTo(9f, 16f)
                            lineTo(7f, -4f)
                            lineTo(-7f, -4f)
                            close()
                        }
                        drawPath(chestPath, color = Color(0xFF455A64)) // Silver-blue steel armor
                        drawPath(chestPath, color = Color(0xFF00E5FF), style = Stroke(1.5f)) // Cyan trim

                        // Knight Crest on chest
                        drawCircle(Color(0xFFD50000), radius = 3f, center = Offset(0f, 6f))

                        // Shield in left hand (or back)
                        withTransform({
                            rotate(-5f + sin(tickTimer * 2f) * 5f, pivot = Offset(-12f, 4f))
                        }) {
                            drawCircle(Color(0xFF455A64), radius = 8f, center = Offset(-12f, 4f))
                            drawCircle(Color.White, radius = 6f, center = Offset(-12f, 4f))
                            // Blue star/cross in center
                            drawRect(Color(0xFF2979FF), topLeft = Offset(-14f, 2f), size = Size(4f, 4f))
                        }

                        // Sword in right hand
                        withTransform({
                            rotate(45f + attackAnimFactor * -90f, pivot = Offset(10f, 10f))
                        }) {
                            // Blade
                            drawRect(Color(0xFFCFD8DC), topLeft = Offset(9f, -12f), size = Size(3f, 22f))
                            // Guard
                            drawRect(Color(0xFFFFD700), topLeft = Offset(7f, -12f), size = Size(7f, 2f))
                        }

                        // Head (Helmet)
                        drawCircle(Color(0xFFB0BEC5), radius = 9.5f, center = Offset(0f, -13f))
                        // Crest plume (Red)
                        val plume = Path().apply {
                            moveTo(0f, -22f)
                            lineTo(-8f, -28f)
                            lineTo(4f, -25f)
                            close()
                        }
                        drawPath(plume, color = Color(0xFFD50000))
                    }

                    HeroType.ALJAY -> {
                        // Crimson Shogun Armor
                        val shogunPath = Path().apply {
                            moveTo(-10f, 16f)
                            lineTo(10f, 16f)
                            lineTo(8f, -4f)
                            lineTo(-8f, -4f)
                            close()
                        }
                        drawPath(shogunPath, color = Color(0xFFB71C1C)) // Crimson
                        drawPath(shogunPath, color = Color(0xFF00E5FF), style = Stroke(1.5f)) // Ether cyan trims

                        // Dual Cyan Katanas
                        // Katana 1 (held right)
                        withTransform({
                            rotate(25f + sin(tickTimer * 4f) * 10f, pivot = Offset(12f, 8f))
                        }) {
                            drawRect(Color(0xFF00E5FF), topLeft = Offset(11f, -16f), size = Size(2f, 24f))
                            drawRect(Color.White, topLeft = Offset(11.5f, -16f), size = Size(1f, 20f))
                            drawRect(Color(0xFFB71C1C), topLeft = Offset(10f, 8f), size = Size(4f, 3f))
                        }
                        // Katana 2 (held left or back sheathed)
                        withTransform({
                            rotate(-35f + cos(tickTimer * 4f) * 10f, pivot = Offset(-12f, 8f))
                        }) {
                            drawRect(Color(0xFF00E5FF), topLeft = Offset(-13f, -14f), size = Size(2f, 24f))
                            drawRect(Color.White, topLeft = Offset(-12.5f, -14f), size = Size(1f, 20f))
                            drawRect(Color(0xFFB71C1C), topLeft = Offset(-14f, 10f), size = Size(4f, 3f))
                        }

                        // Head (Kabuto Mask/Helmet)
                        drawCircle(Color(0xFF212121), radius = 9.5f, center = Offset(0f, -12f))
                        // Gold Shogun Horns/Crest
                        val horns = Path().apply {
                            moveTo(0f, -17f)
                            lineTo(-8f, -25f)
                            lineTo(-2f, -19f)
                            lineTo(0f, -22f)
                            lineTo(2f, -19f)
                            lineTo(8f, -25f)
                            close()
                        }
                        drawPath(horns, color = Color(0xFFFFD700))
                    }
                }

                // --- Render Animated Action Effects based on state variables ---
                if (selectedIdleState == 2) {
                    // Mystic Idle Power aura particles (Glowing points floating up)
                    val pY = -30f + (tickTimer * 20f % 25f)
                    drawCircle(Color(0xBBFFD700), radius = 2f, center = Offset(-8f, pY))
                    drawCircle(Color(0x9900E5FF), radius = 2.5f, center = Offset(8f, pY - 8f))
                }

                if (attackAnimFactor > 0f) {
                    // Sword slash sweep / bow flash programmatic overlay
                    drawArc(
                        color = Color(0x90FFFFFF),
                        startAngle = -45f,
                        sweepAngle = attackAnimFactor * 140f,
                        useCenter = true,
                        topLeft = Offset(4f, -18f),
                        size = Size(36f, 36f)
                    )
                }
            }
        }
    }

    // --- Renders Floating Companions ---
    fun drawCompanion(
        scope: DrawScope,
        companionType: CompanionType,
        x: Float,
        y: Float,
        tickTimer: Float
    ) {
        val hoverOffset = sin(tickTimer * 6f) * 6f
        val wingFlap = cos(tickTimer * 12f) * 8f

        scope.withTransform({
            translate(x, y + hoverOffset)
        }) {
            // Companion Shadow on floor
            scope.drawOval(
                color = Color(0x44000000),
                topLeft = Offset(-8f, 25f - hoverOffset),
                size = Size(16f, 6f)
            )

            when (companionType) {
                CompanionType.GRIMMY -> {
                    // Grimmy: floating dark ghost skull with scythe
                    drawCircle(Color(0xFF263238), radius = 7f, center = Offset(0f, 0f))
                    // Glowing purple hood center eyes
                    drawCircle(Color(0xFFE040FB), radius = 1.5f, center = Offset(-2f, -1f))
                    drawCircle(Color(0xFFE040FB), radius = 1.5f, center = Offset(2f, -1f))

                    // Ghost tail flowing
                    val pathTail = Path().apply {
                        moveTo(-6f, 4f)
                        lineTo(0f, 15f)
                        lineTo(6f, 4f)
                        close()
                    }
                    drawPath(pathTail, color = Color(0xFF263238))

                    // Little scythe
                    withTransform({
                        rotate(cos(tickTimer * 5f) * 20f, pivot = Offset(-4f, 4f))
                    }) {
                        // Handle
                        drawRect(Color(0xFF5D4037), topLeft = Offset(-10f, -8f), size = Size(1.5f, 22f))
                        // Curved blade
                        val blade = Path().apply {
                            moveTo(-10f, -8f)
                            lineTo(-18f, -12f)
                            quadraticTo(-14f, -4f, -10f, -4f)
                            close()
                        }
                        drawPath(blade, color = Color(0xFFB0BEC5))
                    }
                }

                CompanionType.GOLEM -> {
                    // Ancient mossy rock boulder
                    val golemBody = Path().apply {
                        moveTo(-8f, 8f)
                        lineTo(8f, 8f)
                        lineTo(6f, -6f)
                        lineTo(-6f, -6f)
                        close()
                    }
                    drawPath(golemBody, color = Color(0xFF6D4C41)) // Iron-stone body
                    // Moss overlay patch
                    drawRect(Color(0xFF4CAF50), topLeft = Offset(-4f, -6f), size = Size(8f, 3f))
                    // Glowing yellow core eye
                    drawCircle(Color(0xFFFFD700), radius = 2.5f, center = Offset(0f, 0f))

                    // Golem stout arms
                    drawCircle(Color(0xFF5D4037), radius = 3.5f, center = Offset(-8f, 2f))
                    drawCircle(Color(0xFF5D4037), radius = 3.5f, center = Offset(8f, 2f))
                }

                CompanionType.FENIX -> {
                    // Fluttering Fire Bird
                    drawCircle(Color(0xFFD84315), radius = 6f, center = Offset(0f, -2f)) // Crimson head/torso
                    // Yellow beak
                    val beak = Path().apply {
                        moveTo(4f, -3f)
                        lineTo(9f, -2f)
                        lineTo(4f, -1f)
                        close()
                    }
                    drawPath(beak, color = Color(0xFFFFB300))

                    // Fire Spark trail tail
                    drawCircle(Color(0xFFFF5722), radius = 4f, center = Offset(-6f, 3f))

                    // Left & Right Wings flapping
                    withTransform({
                        translate(-5f, -2f)
                        rotate(-wingFlap, pivot = Offset(0f, 0f))
                    }) {
                        drawRect(Color(0xFFE64A19), topLeft = Offset(-6f, -3f), size = Size(7f, 3f))
                    }
                    withTransform({
                        translate(5f, -2f)
                        rotate(wingFlap, pivot = Offset(0f, 0f))
                    }) {
                        drawRect(Color(0xFFE64A19), topLeft = Offset(-1f, -3f), size = Size(7f, 3f))
                    }
                }

                CompanionType.PIXIE -> {
                    // Cyan glowing fairy wing
                    drawCircle(Color(0xFF00E5FF), radius = 5f, center = Offset(0f, 0f))
                    drawCircle(Color(0xFFE0F7FA), radius = 3f, center = Offset(0f, 0f))

                    // Wings flitting
                    val wingA = Path().apply {
                        moveTo(3f, 0f)
                        lineTo(11f, -10f - wingFlap)
                        lineTo(8f, 4f - wingFlap)
                        close()
                    }
                    drawPath(wingA, color = Color(0xDE80DEEA))

                    val wingB = Path().apply {
                        moveTo(-3f, 0f)
                        lineTo(-11f, -10f - wingFlap)
                        lineTo(-8f, 4f - wingFlap)
                        close()
                    }
                    drawPath(wingB, color = Color(0xDE80DEEA))
                }

                CompanionType.PANDA -> {
                    // Panda body (white center)
                    drawCircle(Color.White, radius = 6f, center = Offset(0f, 0f))
                    // Black outer coat parts
                    drawCircle(Color(0xFF212121), radius = 3.5f, center = Offset(-5f, -5f)) // Left Ear
                    drawCircle(Color(0xFF212121), radius = 3.5f, center = Offset(5f, -5f))  // Right Ear
                    
                    // Face markings (black eyes, white face)
                    drawCircle(Color(0xFF212121), radius = 2f, center = Offset(-2f, -1f)) // Left eye patch
                    drawCircle(Color(0xFF212121), radius = 2f, center = Offset(2f, -1f))  // Right eye patch
                    drawCircle(Color.White, radius = 0.6f, center = Offset(-2f, -1f))
                    drawCircle(Color.White, radius = 0.6f, center = Offset(2f, -1f))
                    
                    // Bamboo shoot
                    withTransform({
                        rotate(20f + sin(tickTimer * 2f) * 10f, pivot = Offset(4f, 4f))
                    }) {
                        drawRect(Color(0xFF4CAF50), topLeft = Offset(3f, 0f), size = Size(2f, 10f)) // Green stalk
                        drawCircle(Color(0xFF81C784), radius = 1.5f, center = Offset(4f, 0f)) // Small green leaf
                    }
                }

                CompanionType.DRAGONET -> {
                    // Golden drake body
                    drawCircle(Color(0xFFFFD54F), radius = 6.5f, center = Offset(0f, -2f)) // Golden body
                    drawCircle(Color(0xFFFFB300), radius = 4f, center = Offset(4f, -4f))  // Golden head
                    
                    // Green sparkling eyes
                    drawCircle(Color(0xFF00E676), radius = 1f, center = Offset(5f, -5f))

                    // Left & right wings flapping (Red)
                    withTransform({
                        translate(-4f, -2f)
                        rotate(-wingFlap * 1.5f, pivot = Offset(0f, 0f))
                    }) {
                        val leftWing = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(-9f, -8f)
                            lineTo(-6f, 2f)
                            close()
                        }
                        drawPath(leftWing, color = Color(0xFFC62828))
                    }
                    withTransform({
                        translate(2f, -2f)
                        rotate(wingFlap * 1.5f, pivot = Offset(0f, 0f))
                    }) {
                        val rightWing = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(9f, -8f)
                            lineTo(6f, 2f)
                            close()
                        }
                        drawPath(rightWing, color = Color(0xFFC62828))
                    }
                }

                CompanionType.FROSTY -> {
                    // Pulsing Ice block
                    val pulse = 1f + sin(tickTimer * 5f) * 0.08f
                    withTransform({
                        scale(pulse, pulse, pivot = Offset.Zero)
                    }) {
                        // Cyan frost block
                        drawRect(Color(0x8000E5FF), topLeft = Offset(-5f, -5f), size = Size(10f, 10f), style = Stroke(2f))
                        drawRect(Color(0xCCB2EBF2), topLeft = Offset(-4f, -4f), size = Size(8f, 8f))
                        
                        // Floating cute eyes inside
                        drawCircle(Color(0xFF00B0FF), radius = 1.2f, center = Offset(-2f, -1f))
                        drawCircle(Color(0xFF00B0FF), radius = 1.2f, center = Offset(2f, -1f))
                    }
                }

                CompanionType.VOID_NEKO -> {
                    // Floating dark celestial cat
                    drawCircle(Color(0xFF120B24), radius = 6.5f, center = Offset(0f, -2f)) // dark purple head
                    drawCircle(Color(0xFF4A148C), radius = 5.5f, center = Offset(0f, 4f))  // purple body
                    
                    // Kitty Ears
                    val leftEar = Path().apply {
                        moveTo(-6f, -6f); lineTo(-2f, -8f); lineTo(-3f, -2f); close()
                    }
                    drawPath(leftEar, color = Color(0xFF4A148C))
                    val rightEar = Path().apply {
                        moveTo(6f, -6f); lineTo(2f, -8f); lineTo(3f, -2f); close()
                    }
                    drawPath(rightEar, color = Color(0xFF4A148C))

                    // Glowing cat eyes
                    drawCircle(Color(0xFF00E5FF), radius = 1.2f, center = Offset(-2f, -3f))
                    drawCircle(Color(0xFF00E5FF), radius = 1.2f, center = Offset(2f, -3f))

                    // Orbiting purple nebula rings
                    val ringAngle = tickTimer * 4f
                    withTransform({
                        rotate(ringAngle)
                    }) {
                        drawArc(
                            color = Color(0xFFE040FB),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(-11f, -11f),
                            size = Size(22f, 22f),
                            style = Stroke(1.5f)
                        )
                    }
                }

                CompanionType.CYBER_PUP -> {
                    // Sleek cyber hound
                    drawRoundRect(
                        color = Color(0xFF37474F), // dark metallic body
                        topLeft = Offset(-7f, -1f),
                        size = Size(14f, 8f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                    drawCircle(Color(0xFF455A64), radius = 4.5f, center = Offset(5f, -4f)) // head
                    
                    // Cyber ears
                    val lEar = Path().apply { moveTo(2f, -7f); lineTo(5f, -9f); lineTo(4f, -4f); close() }
                    drawPath(lEar, color = Color(0xFF00E5FF))
                    
                    // Cyan visor
                    drawRect(Color(0xFF00E5FF), topLeft = Offset(4f, -5f), size = Size(3f, 2f))
                    
                    // Cyber tail
                    drawRect(Color(0xFF00E5FF), topLeft = Offset(-9f, -1f), size = Size(3f, 1.5f))
                    
                    // Electric sparks
                    if (tickTimer % 1.5f < 0.3f) {
                        drawCircle(Color.White, radius = 1.5f, center = Offset(0f, -8f))
                    }
                }

                CompanionType.GOLD_PIGGY -> {
                    // Golden Piggy
                    drawCircle(Color(0xFFFF80AB), radius = 7f, center = Offset(0f, 2f)) // body
                    drawCircle(Color(0xFFFF80AB), radius = 4.5f, center = Offset(4f, -2f)) // head
                    
                    // Snout
                    drawRoundRect(Color(0xFFFF4081), topLeft = Offset(6f, -3f), size = Size(3f, 2f), cornerRadius = CornerRadius(1f, 1f))
                    
                    // Golden crown
                    val crown = Path().apply {
                        moveTo(1f, -6f)
                        lineTo(-1f, -10f)
                        lineTo(3f, -8f)
                        lineTo(7f, -10f)
                        lineTo(5f, -6f)
                        close()
                    }
                    drawPath(crown, color = Color(0xFFFFD700))
                    
                    // Sparkling effect
                    val sparkleY = -12f + sin(tickTimer * 8f) * 2f
                    drawCircle(Color.White, radius = 1.2f, center = Offset(3f, sparkleY))
                }

                CompanionType.GOOPY -> {
                    // Translucent slime
                    val squish = 1f + sin(tickTimer * 8f) * 0.1f
                    withTransform({
                        scale(squish, 2f - squish, pivot = Offset(0f, 6f))
                    }) {
                        // Slime body
                        drawCircle(Color(0x9900E676), radius = 6f, center = Offset(0f, 1f))
                        drawCircle(Color(0xCC69F0AE), radius = 4.5f, center = Offset(0f, 1f))
                        
                        // Bubble eyes
                        drawCircle(Color.White, radius = 1.5f, center = Offset(-2f, -1f))
                        drawCircle(Color.White, radius = 1.5f, center = Offset(2f, -1f))
                        drawCircle(Color.Black, radius = 0.7f, center = Offset(-2f, -1f))
                        drawCircle(Color.Black, radius = 0.7f, center = Offset(2f, -1f))
                    }
                }

                CompanionType.SHADOW_OWL -> {
                    // Spectral shadow owl
                    drawCircle(Color(0xFF1A0A3A), radius = 6.5f, center = Offset(0f, 0f)) // torso
                    drawCircle(Color(0xFF311B92), radius = 5.5f, center = Offset(0f, -6f)) // head
                    
                    // Large glowing ruby eyes
                    drawCircle(Color(0xFFFF1744), radius = 2.2f, center = Offset(-2f, -6f))
                    drawCircle(Color(0xFFFF1744), radius = 2.2f, center = Offset(2f, -6f))
                    drawCircle(Color.White, radius = 0.7f, center = Offset(-2f, -6f))
                    drawCircle(Color.White, radius = 0.7f, center = Offset(2f, -6f))
                    
                    // Flapping wings
                    withTransform({
                        translate(-5f, 0f)
                        rotate(-wingFlap * 0.8f, pivot = Offset(0f, 0f))
                    }) {
                        val owlWingLeft = Path().apply {
                            moveTo(0f, 0f); lineTo(-8f, -4f); lineTo(-5f, 5f); close()
                        }
                        drawPath(owlWingLeft, color = Color(0xFF1A0A3A))
                    }
                    withTransform({
                        translate(5f, 0f)
                        rotate(wingFlap * 0.8f, pivot = Offset(0f, 0f))
                    }) {
                        val owlWingRight = Path().apply {
                            moveTo(0f, 0f); lineTo(8f, -4f); lineTo(5f, 5f); close()
                        }
                        drawPath(owlWingRight, color = Color(0xFF1A0A3A))
                    }
                }
            }
        }
    }

    // --- Renders Game Monsters ---
    fun drawMonster(
        scope: DrawScope,
        monsterType: MonsterType,
        x: Float,
        y: Float,
        walkCycles: Float,
        isFrozen: Boolean
    ) {
        scope.withTransform({
            translate(x, y)
        }) {
            val baseColor = if (isFrozen) Color(0xFF80DEEA) else monsterType.color
            val legBounce = if (!isFrozen) sin(walkCycles * 10f) * 4f else 0f
            val isElite = monsterType.isElite

            // Monster shadow
            drawOval(
                color = Color(0x44000000),
                topLeft = Offset(-monsterType.size * 0.8f, monsterType.size * 0.9f),
                size = Size(monsterType.size * 1.6f, tagSize(monsterType))
            )

            if (monsterType.isStageBoss) {
                drawStageBossModel(scope = this, monsterType = monsterType, baseColor = baseColor, walkCycles = walkCycles, isFrozen = isFrozen)
            } else {
                when (monsterType) {
                MonsterType.BAT -> {
                    // Fluttering bat
                    val wingOffset = cos(walkCycles * 15f) * 10f
                    // Torso
                    drawCircle(baseColor, radius = monsterType.size / 2f, center = Offset(0f, 0f))
                    // Bat Ears
                    drawRect(baseColor, topLeft = Offset(-5f, -10f), size = Size(3f, 4f))
                    drawRect(baseColor, topLeft = Offset(2f, -10f), size = Size(3f, 4f))
                    // Red eyes
                    drawCircle(Color.Red, radius = 1.2f, center = Offset(-2f, -1f))
                    drawCircle(Color.Red, radius = 1.2f, center = Offset(2f, -1f))

                    // Left wing
                    val wingLeft = Path().apply {
                        moveTo(-4f, 0f)
                        lineTo(-16f, -12f - wingOffset)
                        lineTo(-10f, 4f - wingOffset)
                        close()
                    }
                    drawPath(wingLeft, color = baseColor)

                    // Right wing
                    val wingRight = Path().apply {
                        moveTo(4f, 0f)
                        lineTo(16f, -12f - wingOffset)
                        lineTo(10f, 4f - wingOffset)
                        close()
                    }
                    drawPath(wingRight, color = baseColor)
                }

                MonsterType.ZOMBIE -> {
                    // Decay Zombie with outstretched arms
                    // legs
                    drawRect(Color(0xFF3E2723), topLeft = Offset(-5f, 6f + legBounce), size = Size(3.5f, 10f))
                    drawRect(Color(0xFF3E2723), topLeft = Offset(1.5f, 6f - legBounce), size = Size(3.5f, 10f))

                    // Corpse chest tunic
                    drawRect(baseColor, topLeft = Offset(-8f, -6f), size = Size(16f, 14f))

                    // Decay Head
                    drawCircle(baseColor, radius = 6f, center = Offset(0f, -10f))
                    // Hollow white eyes
                    drawCircle(Color.White, radius = 1f, center = Offset(-2f, -10f))
                    drawCircle(Color.White, radius = 1f, center = Offset(2f, -10f))

                    // Outstretched arm
                    drawRect(baseColor, topLeft = Offset(6f, -2f), size = Size(11f, 3.5f))
                }

                MonsterType.SKELETON -> {
                    // Revenant Skeleton Bone Tunic
                    // Legs
                    drawRect(Color(0xFFE0E0E0), topLeft = Offset(-4f, 6f + legBounce), size = Size(2f, 9f))
                    drawRect(Color(0xFFE0E0E0), topLeft = Offset(2f, 6f - legBounce), size = Size(2f, 9f))

                    // Ribcage block
                    drawRect(Color(0xFF757575), topLeft = Offset(-6f, -6f), size = Size(12f, 12f))
                    // Bone stripes
                    drawRect(Color(0xFFE0E0E0), topLeft = Offset(-4f, -4f), size = Size(8f, 2f))
                    drawRect(Color(0xFFE0E0E0), topLeft = Offset(-4f, -1f), size = Size(8f, 2f))
                    drawRect(Color(0xFFE0E0E0), topLeft = Offset(-4f, 2f), size = Size(8f, 2f))

                    // Skull head
                    drawCircle(Color(0xFFEEEEEE), radius = 5.5f, center = Offset(0f, -11f))
                    // Skull face cavities
                    drawCircle(Color(0xFF212121), radius = 1.3f, center = Offset(-2f, -11f))
                    drawCircle(Color(0xFF212121), radius = 1.3f, center = Offset(2f, -11f))

                    // Carrying Iron Shield
                    drawCircle(Color(0xFF90A4AE), radius = 7f, center = Offset(-9f, 0f))
                    drawCircle(Color(0xFFFFB300), radius = 4f, center = Offset(-9f, 0f)) // Gold rim
                }

                MonsterType.ORC -> {
                    // Massive bulky brawler
                    // heavy boots
                    drawRect(Color(0xFF212121), topLeft = Offset(-7f, 10f + legBounce), size = Size(5f, 8f))
                    drawRect(Color(0xFF212121), topLeft = Offset(2f, 10f - legBounce), size = Size(5f, 8f))

                    // Huge brown torso
                    drawRect(baseColor, topLeft = Offset(-11f, -8f), size = Size(22f, 18f))
                    // Iron shoulder pads
                    drawCircle(Color(0xFF607D8B), radius = 5f, center = Offset(-10f, -6f))
                    drawCircle(Color(0xFF607D8B), radius = 5f, center = Offset(10f, -6f))

                    // Face protruding canines
                    drawCircle(baseColor, radius = 7f, center = Offset(0f, -13f))
                    // Red tiny eyes
                    drawCircle(Color.Red, radius = 1f, center = Offset(-2.5f, -14f))
                    drawCircle(Color.Red, radius = 1f, center = Offset(2.5f, -14f))

                    // Huge heavy club weapon
                    withTransform({
                        rotate(cos(walkCycles * 10f) * 20f, pivot = Offset(11f, 2f))
                    }) {
                        drawRect(Color(0xFF795548), topLeft = Offset(10f, -14f), size = Size(3f, 22f)) // wood
                        drawCircle(Color(0xFF37474F), radius = 5f, center = Offset(11f, -14f)) // iron spiked ball
                    }
                }

                MonsterType.MAGE -> {
                    // Goblin Hexer in Cobalt Blue Robe
                    val wizardRobe = Path().apply {
                        moveTo(-8f, 8f)
                        lineTo(8f, 8f)
                        lineTo(5f, -5f)
                        lineTo(-5f, -5f)
                        close()
                    }
                    drawPath(wizardRobe, color = baseColor)

                    // Glow golden edge
                    drawRect(Color(0xFFFFD700), topLeft = Offset(-4f, 6f), size = Size(8f, 2f))

                    // Hidden facial shadow
                    drawCircle(Color(0xFF212121), radius = 5f, center = Offset(0f, -10f))
                    // Glowing magical turquoise eyes
                    drawCircle(Color(0xFF00E5FF), radius = 1f, center = Offset(-2f, -10f))
                    drawCircle(Color(0xFF00E5FF), radius = 1f, center = Offset(2f, -10f))

                    // Staff
                    drawRect(Color(0xFF5D4037), topLeft = Offset(7f, -14f), size = Size(1.5f, 24f))
                    drawCircle(Color(0xFF0288D1), radius = 3.5f, center = Offset(8f, -14f)) // Sapphire orb
                }

                MonsterType.ELITE_BOSS -> {
                    // --- REDESIGNED GIGA OVERLORD (ELITE BOSS) ---
                    // Majestic Dark Obsidian Wings that flap dynamically
                    val flap = sin(walkCycles * 4.5f) * 14f
                    val wingsLeft = Path().apply {
                        moveTo(-12f, 0f)
                        cubicTo(-35f, -22f - flap, -45f, -10f - flap, -22f, 25f)
                        close()
                    }
                    drawPath(wingsLeft, color = Color(0xFF1B0000))
                    drawPath(wingsLeft, color = Color(0xFFFF3D00), style = Stroke(2f)) // Fiery wing edge glow

                    val wingsRight = Path().apply {
                        moveTo(12f, 0f)
                        cubicTo(35f, -22f - flap, 45f, -10f - flap, 22f, 25f)
                        close()
                    }
                    drawPath(wingsRight, color = Color(0xFF1B0000))
                    drawPath(wingsRight, color = Color(0xFFFF3D00), style = Stroke(2f))

                    // Rotating Fiery Halo (Runic Circle) behind the core
                    val haloAngle = walkCycles * 90f
                    withTransform({
                        rotate(haloAngle, pivot = Offset.Zero)
                    }) {
                        drawCircle(
                            color = Color(0xFFFF7043),
                            radius = 28f,
                            center = Offset.Zero,
                            style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f))
                        )
                        drawCircle(
                            color = Color(0xFFFFD54F),
                            radius = 32f,
                            center = Offset.Zero,
                            style = Stroke(1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 15f), 0f))
                        )
                    }

                    // Main Mech-Armor Core (obsidian shield body)
                    val armorBody = Path().apply {
                        moveTo(-20f, -15f)
                        lineTo(20f, -15f)
                        lineTo(16f, 18f)
                        lineTo(0f, 28f)
                        lineTo(-16f, 18f)
                        close()
                    }
                    drawPath(armorBody, color = Color(0xFF1E1E1E))
                    drawPath(armorBody, color = Color(0xFFFF3D00), style = Stroke(3.5f))

                    // Spiked Pauldrons (Shoulder guards)
                    val leftSpike = Path().apply {
                        moveTo(-20f, -10f); lineTo(-30f, -18f); lineTo(-16f, -2f); close()
                    }
                    drawPath(leftSpike, color = Color(0xFFC62828))
                    val rightSpike = Path().apply {
                        moveTo(20f, -10f); lineTo(30f, -18f); lineTo(16f, -2f); close()
                    }
                    drawPath(rightSpike, color = Color(0xFFC62828))

                    // Menacing horned helm with gold crown highlights
                    val helm = Path().apply {
                        moveTo(-12f, -15f)
                        lineTo(-16f, -28f) // left horn
                        lineTo(-8f, -20f)
                        lineTo(0f, -26f) // center spike
                        lineTo(8f, -20f)
                        lineTo(16f, -28f) // right horn
                        lineTo(12f, -15f)
                        close()
                    }
                    drawPath(helm, color = Color(0xFF111111))
                    drawPath(helm, color = Color(0xFFFFD700), style = Stroke(1.5f)) // golden crown trim

                    // Glowing Central Core Visor - Pulsates in scale
                    val corePulse = 1f + sin(walkCycles * 10f) * 0.12f
                    withTransform({
                        scale(corePulse, corePulse, pivot = Offset(0f, 0f))
                    }) {
                        // Core chamber
                        drawCircle(Color(0xFF370000), radius = 10f, center = Offset(0f, 0f))
                        // Ruby eye
                        drawCircle(Color(0xFFFF1744), radius = 6f, center = Offset(0f, 0f))
                        // Laser slit
                        drawRect(Color.White, topLeft = Offset(-5f, -1f), size = Size(10f, 2f))
                    }
                }
                MonsterType.GHOST -> {
                    // Floating ethereal ghost wrap
                    val hoverY = sin(walkCycles * 6f) * 4f
                    drawRoundRect(
                        color = Color(0xDDE0F7FA).copy(alpha = 0.6f),
                        topLeft = Offset(-8f, -16f + hoverY),
                        size = Size(16f, 26f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    // Hooded shadow
                    drawCircle(Color.Black, radius = 6f, center = Offset(0f, -6f + hoverY))
                    // Single white glowing eye spark
                    drawCircle(Color.White, radius = 1.5f, center = Offset(0f, -6f + hoverY))
                }
                MonsterType.SLIME -> {
                    // Squeezing sliding slime bounce
                    val squishX = 1f + sin(walkCycles * 8f) * 0.15f
                    val squishY = 1f - sin(walkCycles * 8f) * 0.15f
                    withTransform({
                        scale(squishX, squishY, pivot = Offset(0f, monsterType.size))
                    }) {
                        drawCircle(Color(0xFF00E676), radius = monsterType.size * 0.6f, center = Offset(0f, 0f))
                        drawCircle(Color.White, radius = 2f, center = Offset(-3f, -4f))
                        drawCircle(Color.White, radius = 2f, center = Offset(3f, -4f))
                    }
                }
                MonsterType.SPIDER -> {
                    // Creepy scuttling multi leg spider
                    drawCircle(Color(0xFFFF5722), radius = monsterType.size * 0.5f, center = Offset(0f, 0f))
                    // Scuttling legs
                    repeat(4) { i ->
                        val angle = (i * Math.PI / 4).toFloat()
                        val legX = cos(angle + walkCycles * 10f) * 12f
                        val legY = sin(angle + walkCycles * 10f) * 12f
                        drawLine(Color(0xFFFF5722), Offset(0f, 0f), Offset(legX, legY), 2.5f)
                    }
                }
                MonsterType.GOBLIN -> {
                    // Cute green goblin with pointy ears
                    drawCircle(Color(0xFF7CB342), radius = monsterType.size * 0.5f, center = Offset(0f, 0f))
                    // Pointy ears
                    drawLine(Color(0xFF558B2F), Offset(-5f, -6f), Offset(-12f, -10f), 3f)
                    drawLine(Color(0xFF558B2F), Offset(5f, -6f), Offset(12f, -10f), 3f)
                    // Glowing yellow eyes
                    drawCircle(Color.Yellow, radius = 1.6f, center = Offset(-3f, -2f))
                    drawCircle(Color.Yellow, radius = 1.6f, center = Offset(3f, -2f))
                }
                MonsterType.WEREWOLF -> {
                    // Feral dark lycan beast body with claws
                    drawCircle(Color(0xFF424242), radius = monsterType.size * 0.6f, center = Offset(0f, -3f))
                    drawCircle(Color(0xFF212121), radius = 5f, center = Offset(-8f, 6f + legBounce))
                    drawCircle(Color(0xFF212121), radius = 5f, center = Offset(8f, 6f + legBounce))
                    // Menacing red slits
                    drawLine(Color.Red, Offset(-4f, -4f), Offset(-1f, -2f), 2f)
                    drawLine(Color.Red, Offset(4f, -4f), Offset(1f, -2f), 2f)
                }
                MonsterType.DRAGON_WHELP -> {
                    // Tiny fiery dragon wings fluttering
                    val wingOffset = cos(walkCycles * 15f) * 12f
                    drawCircle(Color(0xFFFF3D00), radius = monsterType.size * 0.5f, center = Offset(0f, 0f))
                    // Orange wings
                    val wingL = Path().apply {
                        moveTo(-4f, 0f)
                        lineTo(-16f, -10f - wingOffset)
                        lineTo(-8f, 2f - wingOffset)
                        close()
                    }
                    drawPath(wingL, color = Color(0xFFFF9100))
                    val wingR = Path().apply {
                        moveTo(4f, 0f)
                        lineTo(16f, -10f - wingOffset)
                        lineTo(8f, 2f - wingOffset)
                        close()
                    }
                    drawPath(wingR, color = Color(0xFFFF9100))
                }
                MonsterType.VAMPIRE -> {
                    // Elegant dark noble wizard with red collar
                    val hoverY = cos(walkCycles * 5f) * 3f
                    // Collar
                    val collar = Path().apply {
                        moveTo(-10f, -6f + hoverY)
                        lineTo(-14f, -20f + hoverY)
                        lineTo(0f, -10f + hoverY)
                        lineTo(14f, -20f + hoverY)
                        lineTo(10f, -6f + hoverY)
                        close()
                    }
                    drawPath(collar, color = Color(0xFFFF1744))
                    drawCircle(Color(0xFF880E4F), radius = monsterType.size * 0.5f, center = Offset(0f, hoverY))
                    drawCircle(Color.White, radius = 1.5f, center = Offset(-3f, -2f + hoverY))
                    drawCircle(Color.White, radius = 1.5f, center = Offset(3f, -2f + hoverY))
                }
                MonsterType.ELEMENTAL -> {
                    // Rotating luminous cosmic neon sparks
                    val spinRot = walkCycles * 120f
                    withTransform({
                        rotate(spinRot, pivot = Offset(0f, 0f))
                    }) {
                        drawRoundRect(
                            color = Color(0xFF00B0FF),
                            topLeft = Offset(-8f, -8f),
                            size = Size(16f, 16f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        drawCircle(Color.White, radius = 3.5f, center = Offset(0f, 0f))
                    }
                }
                MonsterType.MUMMY -> {
                    // Heavy ancient sand bandage warrior
                    drawCircle(Color(0xFFD7CCC8), radius = monsterType.size * 0.5f, center = Offset(0f, 0f))
                    // Draw horizontal gold/brown bandages stripes
                    drawLine(Color(0xFF8D6E63), Offset(-8f, -4f), Offset(8f, -4f), 2f)
                    drawLine(Color(0xFF8D6E63), Offset(-9f, 2f), Offset(9f, 2f), 2f)
                    // Glowing yellow decay eye slots
                    drawCircle(Color(0xFFFFEA00), radius = 1.5f, center = Offset(-3f, -2f))
                    drawCircle(Color(0xFFFFEA00), radius = 1.5f, center = Offset(3f, -2f))
                }
                MonsterType.KNIGHT -> {
                    // Corrupt obsidian iron warden knight
                    drawRoundRect(
                        color = Color(0xFF455A64),
                        topLeft = Offset(-10f, -14f),
                        size = Size(20f, 22f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    // Plated steel visor
                    drawRect(Color.Black, topLeft = Offset(-8f, -10f), size = Size(16f, 4f))
                    // Red slit eye
                    drawLine(Color.Red, Offset(-4f, -8f), Offset(4f, -8f), 2f)
                }

                MonsterType.GRAND_SKELETON -> {
                    // --- REDESIGNED GRAND SKELETON WARLORD ---
                    // Giant skeletal body ribcage
                    drawRect(Color(0xFF5D4037), topLeft = Offset(-10f, -8f), size = Size(20f, 18f))
                    
                    // Rib cage lines
                    repeat(3) { i ->
                        drawLine(Color(0xFFEEEEEE), Offset(-8f, -4f + i*5f), Offset(8f, -4f + i*5f), 2.5f)
                    }
                    // Heavy spine bone
                    drawLine(Color(0xFFEEEEEE), Offset(0f, -8f), Offset(0f, 10f), 4f)

                    // Skull Head with glowing red fire eyes
                    drawCircle(Color(0xFFE0E0E0), radius = 10f, center = Offset(0f, -16f))
                    drawCircle(Color(0xFF424242), radius = 3f, center = Offset(-4.5f, -16f))
                    drawCircle(Color(0xFF424242), radius = 3f, center = Offset(4.5f, -16f))
                    // Red fiery iris
                    drawCircle(Color(0xFFFF3D00), radius = 1.2f, center = Offset(-4.5f, -16f))
                    drawCircle(Color(0xFFFF3D00), radius = 1.2f, center = Offset(4.5f, -16f))

                    // Golden Spike Crown
                    val crown = Path().apply {
                        moveTo(-10f, -23f)
                        lineTo(-12f, -32f) // left peak
                        lineTo(-5f, -27f)
                        lineTo(0f, -35f) // center peak
                        lineTo(5f, -27f)
                        lineTo(12f, -32f) // right peak
                        lineTo(10f, -23f)
                        close()
                    }
                    drawPath(crown, color = Color(0xFFFFD700))
                    drawPath(crown, Color(0xFFFF9800), style = Stroke(1f))

                    // Programmatic Flaming Sword Slash
                    val slashAngle = sin(walkCycles * 4.5f) * 35f
                    withTransform({
                        translate(15f, -2f)
                        rotate(slashAngle, pivot = Offset(0f, 10f))
                    }) {
                        // Handle
                        drawRect(Color(0xFF8D6E63), topLeft = Offset(-2f, 8f), size = Size(4f, 12f))
                        // Crossguard
                        drawRect(Color(0xFFFFD700), topLeft = Offset(-8f, 6f), size = Size(16f, 3f))
                        // Huge broadsword blade
                        val blade = Path().apply {
                            moveTo(-4f, 6f)
                            lineTo(-3f, -28f)
                            lineTo(0f, -34f)
                            lineTo(3f, -28f)
                            lineTo(4f, 6f)
                            close()
                        }
                        drawPath(blade, color = Color(0xFFECEFF1))
                        drawPath(blade, color = Color(0xFFFF5722), style = Stroke(1.5f)) // Fire glow edge
                    }
                }

                MonsterType.ANCIENT_BEETLE -> {
                    // --- REDESIGNED ANCIENT BEETLE TANK ---
                    // Giant spiked rock shell body
                    drawOval(baseColor, topLeft = Offset(-16f, -12f), size = Size(32f, 26f))
                    drawOval(Color(0xFF3E2723), topLeft = Offset(-13f, -10f), size = Size(26f, 22f))
                    
                    // Spikes on shell
                    drawCircle(Color(0xFF8D6E63), radius = 3.5f, center = Offset(-8f, -4f))
                    drawCircle(Color(0xFF8D6E63), radius = 3.5f, center = Offset(8f, -4f))
                    drawCircle(Color(0xFF8D6E63), radius = 3.5f, center = Offset(0f, 6f))

                    // Heavy snapping volcanic pinchers
                    val snap = abs(sin(walkCycles * 7f)) * 14f
                    val leftPincher = Path().apply {
                        moveTo(-6f, -12f)
                        quadraticTo(-20f - snap, -24f, -4f, -28f)
                        quadraticTo(-12f - snap, -18f, -4f, -12f)
                        close()
                    }
                    val rightPincher = Path().apply {
                        moveTo(6f, -12f)
                        quadraticTo(20f + snap, -24f, 4f, -28f)
                        quadraticTo(12f + snap, -18f, 4f, -12f)
                        close()
                    }
                    drawPath(leftPincher, color = baseColor)
                    drawPath(leftPincher, color = Color(0xFFFF5722), style = Stroke(1f)) // Molten lava pinchers
                    drawPath(rightPincher, color = baseColor)
                    drawPath(rightPincher, color = Color(0xFFFF5722), style = Stroke(1f))

                    // Golden glowing bugs eyes
                    drawCircle(Color(0xFFFFEB3B), radius = 2.5f, center = Offset(-6f, -12f))
                    drawCircle(Color(0xFFFFEB3B), radius = 2.5f, center = Offset(6f, -12f))
                }

                MonsterType.COMMANDO_WOLF -> {
                    // --- REDESIGNED SHADOW WOLF SENTINEL ---
                    // Giant Wolf bipedal body
                    drawCircle(baseColor, radius = monsterType.size * 0.55f, center = Offset(0f, -4f))
                    
                    // Cyber chestplate harness (glow cyan)
                    drawRect(Color(0xFF37474F), topLeft = Offset(-10f, -2f), size = Size(20f, 12f))
                    drawRect(Color(0xFF00E5FF), topLeft = Offset(-8f, 1f), size = Size(16f, 6f), style = Stroke(1.5f))

                    // Menacing Wolf snout
                    val snout = Path().apply {
                        moveTo(-5f, -8f)
                        lineTo(0f, -18f)
                        lineTo(5f, -8f)
                        close()
                    }
                    drawPath(snout, color = Color(0xFF1E1E1E))
                    // Golden growling teeth
                    drawLine(Color(0xFFFFD700), Offset(-3f, -10f), Offset(3f, -10f), 2f)

                    // Glowing red wolf predator eyes
                    drawCircle(Color.Red, radius = 2f, center = Offset(-3.5f, -9f))
                    drawCircle(Color.Red, radius = 2f, center = Offset(3.5f, -9f))

                    // Left & Right wolf ears
                    val leftEar = Path().apply {
                        moveTo(-10f, -13f); lineTo(-16f, -25f); lineTo(-4f, -15f); close()
                    }
                    val rightEar = Path().apply {
                        moveTo(10f, -13f); lineTo(16f, -25f); lineTo(4f, -15f); close()
                    }
                    drawPath(leftEar, color = baseColor)
                    drawPath(rightEar, color = baseColor)

                    // Claws dynamic swiping lines (neon yellow slash trails)
                    val swipe = sin(walkCycles * 6f) * 10f
                    drawLine(Color(0xFFFFEA00), Offset(-18f - swipe, -4f + swipe), Offset(-10f - swipe, 4f + swipe), 3f)
                    drawLine(Color(0xFFFFEA00), Offset(18f + swipe, -4f - swipe), Offset(10f + swipe, 4f - swipe), 3f)
                }

                MonsterType.DEATH_KNIGHT -> {
                    // --- REDESIGNED DEATH KNIGHT WARDEN ---
                    // Impressive heavy dark steel armor plates
                    drawRoundRect(
                        color = baseColor,
                        topLeft = Offset(-14f, -18f),
                        size = Size(28f, 32f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = Color(0xFFaa00ff), // Purple void trim
                        topLeft = Offset(-14f, -18f),
                        size = Size(28f, 32f),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(2f)
                    )

                    // Shield of souls held in left hand
                    val shieldOffset = cos(walkCycles * 4.5f) * 6f
                    withTransform({
                        translate(-16f + shieldOffset, 0f)
                    }) {
                        // Shield shape
                        val shield = Path().apply {
                            moveTo(-8f, -12f)
                            lineTo(8f, -12f)
                            lineTo(8f, 4f)
                            quadraticTo(8f, 16f, 0f, 22f)
                            quadraticTo(-8f, 16f, -8f, 4f)
                            close()
                        }
                        drawPath(shield, color = Color(0xFF37474F))
                        drawPath(shield, color = Color(0xFF00E5FF), style = Stroke(2f)) // glowing edge
                        
                        // Screaming face eyes
                        drawCircle(Color.Cyan, radius = 1.8f, center = Offset(-3f, -2f))
                        drawCircle(Color.Cyan, radius = 1.8f, center = Offset(3f, -2f))
                    }

                    // Crimson visor helmet with horned highlights
                    drawRect(Color.Black, topLeft = Offset(-10f, -12f), size = Size(20f, 6f))
                    // Glowing red visor slit
                    drawRect(Color(0xFFFF1744), topLeft = Offset(-6f, -11f), size = Size(12f, 4f))

                    // Dark energy wisps rising from pauldrons
                    val wisp = sin(walkCycles * 7f) * 4f
                    drawCircle(Color(0x807B1FA2), radius = 5.5f, center = Offset(-13f, -17f + wisp))
                    drawCircle(Color(0x807B1FA2), radius = 5.5f, center = Offset(13f, -17f - wisp))
                }

                MonsterType.VILE_SAGE -> {
                    // --- REDESIGNED VILE SAGE ---
                    val hoverY = sin(walkCycles * 4f) * 7f
                    withTransform({
                        translate(0f, hoverY)
                    }) {
                        // Starry layered wizard robes
                        val robes = Path().apply {
                            moveTo(-14f, 15f)
                            lineTo(14f, 15f)
                            lineTo(8f, -12f)
                            lineTo(-8f, -12f)
                            close()
                        }
                        drawPath(robes, color = baseColor)
                        drawPath(robes, color = Color(0xFFFFD700), style = Stroke(2f)) // Gold thread

                        // Star particles on robe
                        drawCircle(Color.White, radius = 1.2f, center = Offset(-4f, 0f))
                        drawCircle(Color.White, radius = 1.2f, center = Offset(4f, 4f))

                        // Large pointed Wizard Hat
                        val hat = Path().apply {
                            moveTo(-18f, -12f)
                            lineTo(18f, -12f)
                            lineTo(0f, -34f)
                            close()
                        }
                        drawPath(hat, color = Color(0xFF311B92))
                        drawCircle(Color(0xFFFFD700), radius = 2.5f, center = Offset(0f, -34f)) // Golden star tip

                        // Glowing yellow eyes under brim
                        drawCircle(Color.Yellow, radius = 1.8f, center = Offset(-3.5f, -8f))
                        drawCircle(Color.Yellow, radius = 1.8f, center = Offset(3.5f, -8f))
                    }

                    // Three orbiting runic spellbooks around him
                    repeat(3) { index ->
                        val orbitAngle = (walkCycles * 4.5f) + (index * (2f * Math.PI.toFloat() / 3f))
                        val bookX = cos(orbitAngle) * 32f
                        val bookY = sin(orbitAngle) * 32f + hoverY
                        
                        // Small glowing rune rectangles
                        drawRect(
                            color = Color(0xFF8E24AA),
                            topLeft = Offset(bookX - 5f, bookY - 4f),
                            size = Size(10f, 8f)
                        )
                        drawRect(
                            color = Color(0xFFE040FB),
                            topLeft = Offset(bookX - 4f, bookY - 3f),
                            size = Size(8f, 6f),
                            style = Stroke(1f)
                        )
                    }
                }
                MonsterType.FROST_IMP -> {
                    drawCircle(baseColor, radius = monsterType.size * 0.6f, center = Offset(0f, 0f))
                    drawLine(Color(0xFF00E5FF), Offset(-4f, -4f), Offset(-8f, -10f), 2.5f)
                    drawLine(Color(0xFF00E5FF), Offset(4f, -4f), Offset(8f, -10f), 2.5f)
                    drawCircle(Color.White, radius = 1.2f, center = Offset(-2f, -1f))
                    drawCircle(Color.White, radius = 1.2f, center = Offset(2f, -1f))
                }
                MonsterType.FROST_ELEMENTAL -> {
                    val spinRot = walkCycles * 100f
                    withTransform({
                        rotate(spinRot, pivot = Offset(0f, 0f))
                    }) {
                        drawRect(baseColor, topLeft = Offset(-6f, -6f), size = Size(12f, 12f))
                        drawCircle(Color.White, radius = 2.5f, center = Offset(0f, 0f))
                    }
                }
                MonsterType.FROST_WRAITH -> {
                    val hoverY = sin(walkCycles * 5f) * 3f
                    drawCircle(baseColor, radius = monsterType.size * 0.5f, center = Offset(0f, hoverY))
                    val tail = Path().apply {
                        moveTo(-6f, hoverY)
                        lineTo(0f, 12f + hoverY)
                        lineTo(6f, hoverY)
                        close()
                    }
                    drawPath(tail, color = baseColor)
                    drawCircle(Color.Cyan, radius = 1.5f, center = Offset(-2f, -1f + hoverY))
                    drawCircle(Color.Cyan, radius = 1.5f, center = Offset(2f, -1f + hoverY))
                }
                MonsterType.ICE_GOLEM -> {
                    drawRoundRect(baseColor, topLeft = Offset(-11f, -12f), size = Size(22f, 24f), cornerRadius = CornerRadius(4f, 4f))
                    drawRect(Color(0xFFE0F7FA), topLeft = Offset(-8f, -8f), size = Size(16f, 6f))
                    drawCircle(Color(0xFF00E5FF), radius = 1.8f, center = Offset(-3f, -5f))
                    drawCircle(Color(0xFF00E5FF), radius = 1.8f, center = Offset(3f, -5f))
                }
                MonsterType.SNOW_STALKER -> {
                    drawCircle(baseColor, radius = monsterType.size * 0.6f, center = Offset(0f, 0f))
                    drawCircle(Color(0xFF006064), radius = 4f, center = Offset(-6f, 6f + legBounce))
                    drawCircle(Color(0xFF006064), radius = 4f, center = Offset(6f, 6f + legBounce))
                    drawLine(Color(0xFF00E5FF), Offset(-3f, -3f), Offset(-1f, -1f), 2f)
                    drawLine(Color(0xFF00E5FF), Offset(3f, -3f), Offset(1f, -1f), 2f)
                }
                MonsterType.VOID_LURKER -> {
                    val wiggle = sin(walkCycles * 12f) * 3f
                    drawOval(baseColor, topLeft = Offset(-6f + wiggle, -8f), size = Size(12f, 16f))
                    drawCircle(Color.White, radius = 1f, center = Offset(-2f + wiggle, -3f))
                    drawCircle(Color.White, radius = 1f, center = Offset(2f + wiggle, -3f))
                }
                MonsterType.VOID_SPIDER -> {
                    drawCircle(baseColor, radius = monsterType.size * 0.5f, center = Offset(0f, 0f))
                    repeat(4) { i ->
                        val angle = (i * Math.PI / 4).toFloat()
                        val legX = cos(angle + walkCycles * 10f) * 11f
                        val legY = sin(angle + walkCycles * 10f) * 11f
                        drawLine(baseColor, Offset(0f, 0f), Offset(legX, legY), 2f)
                    }
                    drawCircle(Color.Magenta, radius = 1f, center = Offset(-2f, -2f))
                    drawCircle(Color.Magenta, radius = 1f, center = Offset(2f, -2f))
                }
                MonsterType.VOID_WISP -> {
                    val hoverY = sin(walkCycles * 6f) * 4f
                    drawCircle(baseColor, radius = monsterType.size * 0.6f, center = Offset(0f, hoverY))
                    drawCircle(Color.White, radius = 3f, center = Offset(0f, hoverY))
                }
                MonsterType.VOID_REAPER -> {
                    drawCircle(baseColor, radius = monsterType.size * 0.5f, center = Offset(0f, -2f))
                    val wingL = Path().apply {
                        moveTo(-6f, 0f)
                        lineTo(-18f, -12f)
                        lineTo(-10f, 6f)
                        close()
                    }
                    drawPath(wingL, color = Color(0xFF311B92))
                    val wingR = Path().apply {
                        moveTo(6f, 0f)
                        lineTo(18f, -12f)
                        lineTo(10f, 6f)
                        close()
                    }
                    drawPath(wingR, color = Color(0xFF311B92))
                    drawCircle(Color.White, radius = 1.5f, center = Offset(-2f, -3f))
                    drawCircle(Color.White, radius = 1.5f, center = Offset(2f, -3f))
                }
                MonsterType.VOID_COMMANDER -> {
                    drawRoundRect(baseColor, topLeft = Offset(-11f, -14f), size = Size(22f, 26f), cornerRadius = CornerRadius(5f, 5f))
                    drawCircle(Color(0xFFaa00ff), radius = 3.5f, center = Offset(0f, -2f))
                    drawRect(Color.Black, topLeft = Offset(-9f, -10f), size = Size(18f, 4f))
                    drawRect(Color(0xFFE040FB), topLeft = Offset(-5f, -9f), size = Size(10f, 2f))
                }
                MonsterType.SAND_SCARAB -> {
                    drawOval(baseColor, topLeft = Offset(-8f, -6f), size = Size(16f, 12f))
                    drawCircle(Color.Black, radius = 1.5f, center = Offset(-4f, -4f))
                    drawCircle(Color.Black, radius = 1.5f, center = Offset(4f, -4f))
                }
                MonsterType.DUNE_RIPPER -> {
                    drawCircle(baseColor, radius = monsterType.size * 0.5f, center = Offset(0f, 0f))
                    drawCircle(Color(0xFFE65100), radius = 4f, center = Offset(-5f, 5f + legBounce))
                    drawCircle(Color(0xFFE65100), radius = 4f, center = Offset(6f, 5f + legBounce))
                    drawCircle(Color.Red, radius = 1.3f, center = Offset(-2f, -2f))
                    drawCircle(Color.Red, radius = 1.3f, center = Offset(2f, -2f))
                }
                MonsterType.ANCIENT_SCROLL -> {
                    val hoverY = sin(walkCycles * 7f) * 3f
                    drawRect(baseColor, topLeft = Offset(-8f, -10f + hoverY), size = Size(16f, 20f))
                    drawRect(Color.White, topLeft = Offset(-6f, -8f + hoverY), size = Size(12f, 16f))
                    drawLine(Color.Black, Offset(-4f, -4f + hoverY), Offset(4f, -4f + hoverY), 1.5f)
                    drawLine(Color.Black, Offset(-4f, 0f + hoverY), Offset(4f, 0f + hoverY), 1.5f)
                    drawLine(Color.Black, Offset(-4f, 4f + hoverY), Offset(4f, 4f + hoverY), 1.5f)
                }
                MonsterType.SAND_DRUID -> {
                    drawRoundRect(baseColor, topLeft = Offset(-8f, -10f), size = Size(16f, 22f), cornerRadius = CornerRadius(4f, 4f))
                    drawCircle(Color(0xFFE65100), radius = 4.5f, center = Offset(0f, -14f))
                    drawLine(Color(0xFF8D6E63), Offset(10f, -16f), Offset(10f, 12f), 2f)
                    drawCircle(Color.Red, radius = 3f, center = Offset(10f, -16f))
                }
                MonsterType.CLAY_STATUE -> {
                    drawRect(baseColor, topLeft = Offset(-10f, -13f), size = Size(20f, 24f))
                    val leftEar = Path().apply {
                        moveTo(-9f, -13f); lineTo(-14f, -23f); lineTo(-5f, -13f); close()
                    }
                    val rightEar = Path().apply {
                        moveTo(9f, -13f); lineTo(14f, -23f); lineTo(5f, -13f); close()
                    }
                    drawPath(leftEar, color = baseColor)
                    drawPath(rightEar, color = baseColor)
                    drawCircle(Color.Red, radius = 1.5f, center = Offset(-3f, -5f))
                    drawCircle(Color.Red, radius = 1.5f, center = Offset(3f, -5f))
                }
                MonsterType.TOXIC_PLANT -> {
                    drawRect(Color(0xFF3E2723), topLeft = Offset(-3f, -4f), size = Size(6f, 14f))
                    drawCircle(baseColor, radius = 9f, center = Offset(0f, -10f))
                    drawCircle(Color(0xFF8E24AA), radius = 4f, center = Offset(0f, -10f))
                }
                MonsterType.TOXIC_FLY -> {
                    val flap = cos(walkCycles * 18f) * 8f
                    drawCircle(baseColor, radius = monsterType.size * 0.5f, center = Offset(0f, 0f))
                    drawLine(Color.White.copy(0.7f), Offset(-2f, -2f), Offset(-12f, -10f - flap), 2.5f)
                    drawLine(Color.White.copy(0.7f), Offset(2f, -2f), Offset(12f, -10f - flap), 2.5f)
                }
                MonsterType.PLAGUE_RAT -> {
                    drawOval(baseColor, topLeft = Offset(-10f, -5f), size = Size(20f, 10f))
                    drawLine(Color(0xFF8D6E63), Offset(-10f, 0f), Offset(-18f, 3f + legBounce), 2f)
                    drawCircle(Color.Yellow, radius = 1.2f, center = Offset(6f, -2f))
                }
                MonsterType.SWAMP_TENTACLE -> {
                    val wave = sin(walkCycles * 6f) * 6f
                    val path = Path().apply {
                        moveTo(-4f, 10f)
                        quadraticTo(-4f + wave, -2f, 0f + wave, -14f)
                        quadraticTo(4f + wave, -2f, 4f, 10f)
                        close()
                    }
                    drawPath(path, color = baseColor)
                    drawCircle(Color(0xFF8E24AA), radius = 2.5f, center = Offset(0f + wave, -14f))
                }
                MonsterType.TOXIC_ABOMINATION -> {
                    drawCircle(baseColor, radius = monsterType.size * 0.55f, center = Offset(0f, -2f))
                    drawCircle(Color(0xFF00E676), radius = 6f, center = Offset(-9f, 6f + legBounce))
                    drawCircle(Color(0xFF00E676), radius = 6f, center = Offset(9f, 6f + legBounce))
                    drawCircle(Color(0xFF8E24AA), radius = 4f, center = Offset(-6f, -10f))
                    drawCircle(Color(0xFF8E24AA), radius = 3f, center = Offset(6f, -8f))
                }
                MonsterType.FROST_LICH -> {
                    // --- REDESIGNED FROST LICH KING ---
                    val hoverY = sin(walkCycles * 3.5f) * 7f
                    
                    // Rotating Runic Glacial Circle under his floating form
                    withTransform({
                        translate(0f, hoverY)
                        rotate(-walkCycles * 60f, pivot = Offset.Zero)
                    }) {
                        drawCircle(
                            color = Color(0x8080DEEA),
                            radius = 26f,
                            style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f))
                        )
                        repeat(4) { i ->
                            val angle = i * Math.PI.toFloat() / 2f
                            drawCircle(Color(0xFF00E5FF), radius = 3.5f, center = Offset(cos(angle)*26f, sin(angle)*26f))
                        }
                    }

                    // Tattered billowy Cape of Frost
                    withTransform({
                        translate(0f, hoverY)
                    }) {
                        val cape = Path().apply {
                            moveTo(-10f, -4f)
                            cubicTo(-24f, 8f, -20f, 25f + sin(walkCycles*6f)*4f, -8f, 32f)
                            lineTo(8f, 32f)
                            cubicTo(20f, 25f + cos(walkCycles*6f)*4f, 24f, 8f, 10f, -4f)
                            close()
                        }
                        drawPath(cape, color = Color(0xFF1B4F72))
                        drawPath(cape, color = Color(0x8080DEEA), style = Stroke(1.5f))

                        // Skeletal Robe Core
                        drawCircle(Color(0xFF0D1B2A), radius = 12f, center = Offset(0f, -2f))
                        
                        // Frozen jagged skull crown
                        val crown = Path().apply {
                            moveTo(-12f, -14f)
                            lineTo(-15f, -26f) // left spike
                            lineTo(-7f, -19f)
                            lineTo(0f, -32f) // tall center spire
                            lineTo(7f, -19f)
                            lineTo(15f, -26f) // right spike
                            lineTo(12f, -14f)
                            close()
                        }
                        drawPath(crown, color = Color(0xFF00E5FF))
                        drawPath(crown, color = Color.White, style = Stroke(1f))

                        // Glowing blue hollow eyes
                        drawCircle(Color.Cyan, radius = 2.5f, center = Offset(-4f, -6f))
                        drawCircle(Color.Cyan, radius = 2.5f, center = Offset(4f, -6f))
                        // Eye flares
                        drawLine(Color.White, Offset(-6f, -6f), Offset(-2f, -6f), 1.5f)
                        drawLine(Color.White, Offset(2f, -6f), Offset(6f, -6f), 1.5f)
                    }
                }
                MonsterType.VOID_TERROR -> {
                    // --- REDESIGNED VOID TERROR LEVIATHAN ---
                    // Multiple waving outer tentacles
                    repeat(6) { index ->
                        val phase = index * (Math.PI.toFloat() / 3f)
                        val tentacleAngle = sin(walkCycles * 5f + phase) * 22f
                        withTransform({
                            rotate(tentacleAngle + (index * 60f), pivot = Offset.Zero)
                        }) {
                            // Thick organic void appendage
                            val leg = Path().apply {
                                moveTo(-4f, 0f)
                                quadraticTo(-8f, -26f, -2f, -36f)
                                quadraticTo(6f, -26f, 4f, 0f)
                                close()
                            }
                            drawPath(leg, color = Color(0xFF311B92))
                            drawPath(leg, color = Color(0xFFE040FB), style = Stroke(1.5f))
                        }
                    }

                    // Pulsating dark gravity rift core (circular black hole)
                    val pulse = 1f + sin(walkCycles * 7f) * 0.15f
                    withTransform({
                        scale(pulse, pulse, pivot = Offset.Zero)
                    }) {
                        // Outer void energy ring
                        drawCircle(Color(0xFFaa00ff), radius = 18f, style = Stroke(3f))
                        
                        // Dark singularity core
                        drawCircle(Color(0xFF0A0212), radius = 14f)
                        
                        // Giant central dilating eye
                        drawCircle(Color(0xFFFF1744), radius = 7f)
                        drawCircle(Color.Black, radius = 3.5f)
                        // Floating white glint
                        drawCircle(Color.White, radius = 1f, center = Offset(1.5f, -1.5f))
                    }
                }
                MonsterType.DESERT_EMPEROR -> {
                    // --- REDESIGNED PHARAOH EMPEROR ---
                    // Sandstorm particles rotating around
                    val sandAngle = walkCycles * 75f
                    withTransform({
                        rotate(sandAngle, pivot = Offset.Zero)
                    }) {
                        drawCircle(
                            color = Color(0xFFFFA000),
                            radius = 28f,
                            style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f))
                        )
                        // Sand sparks
                        drawCircle(Color(0xFFFFD54F), radius = 2.5f, center = Offset(28f, 0f))
                        drawCircle(Color(0xFFFFD54F), radius = 2.5f, center = Offset(-28f, 0f))
                    }

                    // Headdress Nemes cowl
                    val cowl = Path().apply {
                        moveTo(-18f, -8f)
                        lineTo(-22f, 12f)
                        lineTo(-10f, 6f)
                        lineTo(0f, -14f)
                        lineTo(10f, 6f)
                        lineTo(22f, 12f)
                        lineTo(18f, -8f)
                        close()
                    }
                    drawPath(cowl, color = Color(0xFF1565C0)) // Lapis lazuli
                    drawPath(cowl, color = Color(0xFFFFD700), style = Stroke(2.5f)) // Gold trim

                    // Sarcophagus gold mask face
                    drawOval(Color(0xFFFFC107), topLeft = Offset(-9f, -13f), size = Size(18f, 22f))
                    
                    // Ancient chin beard cylinder
                    drawRect(Color(0xFF37474F), topLeft = Offset(-2.5f, 9f), size = Size(5f, 10f))
                    drawRect(Color(0xFFFFD700), topLeft = Offset(-2.5f, 9f), size = Size(5f, 10f), style = Stroke(1f))

                    // Menacing glowing green royal eyes
                    drawCircle(Color(0xFF00E676), radius = 1.8f, center = Offset(-3.5f, -4f))
                    drawCircle(Color(0xFF00E676), radius = 1.8f, center = Offset(3.5f, -4f))

                    // Floating golden Eye of Horus sigil above his head
                    val sigilY = -24f + sin(walkCycles * 5f) * 3f
                    drawCircle(Color(0xFFFFD700), radius = 4f, center = Offset(0f, sigilY), style = Stroke(1.5f))
                    drawLine(Color(0xFFFFD700), Offset(-6f, sigilY), Offset(6f, sigilY), 1.5f)
                }
                MonsterType.TOXIC_HYDRA -> {
                    // --- REDESIGNED ACID SPORE HYDRA ---
                    // Base body
                    drawCircle(Color(0xFF1B5E20), radius = 18f, center = Offset(0f, 8f))
                    drawCircle(Color(0xFF00E676), radius = 18f, center = Offset(0f, 8f), style = Stroke(2f))

                    // Three long necks swaying independently out of phase
                    repeat(3) { i ->
                        val phase = i * 1.6f
                        val swayX = sin(walkCycles * 4.5f + phase) * 16f
                        val swayY = -18f + cos(walkCycles * 4.5f + phase) * 4f
                        
                        // Neck link line
                        drawLine(
                            color = Color(0xFF2E7D32),
                            start = Offset(0f + (i - 1) * 8f, 4f),
                            end = Offset(swayX, swayY),
                            strokeWidth = 5f
                        )
                        drawLine(
                            color = Color(0xFF00E676),
                            start = Offset(0f + (i - 1) * 8f, 4f),
                            end = Offset(swayX, swayY),
                            strokeWidth = 1.5f
                        )

                        // Head at the end of the neck
                        drawCircle(Color(0xFF1B5E20), radius = 9f, center = Offset(swayX, swayY))
                        drawCircle(Color(0xFF00E676), radius = 9f, center = Offset(swayX, swayY), style = Stroke(1.5f))
                        
                        // Menacing yellow eyes on head
                        drawCircle(Color.Yellow, radius = 1.5f, center = Offset(swayX - 2.5f, swayY - 2f))
                        drawCircle(Color.Yellow, radius = 1.5f, center = Offset(swayX + 2.5f, swayY - 2f))

                        // Spitting poison acid drop particle
                        val dropOffset = (walkCycles * 35f % 30f)
                        drawCircle(
                            color = Color(0xFFAEEA00),
                            radius = 2f,
                            center = Offset(swayX, swayY + 6f + dropOffset)
                        )
                    }
                }
                MonsterType.NEON_MECH -> {
                    // --- REDESIGNED AETHER COLOSSUS MECH ---
                    // Energy battery array back ring
                    val spin = walkCycles * 110f
                    withTransform({
                        rotate(spin, pivot = Offset.Zero)
                    }) {
                        drawRect(Color(0xFF37474F), topLeft = Offset(-18f, -18f), size = Size(36f, 36f), style = Stroke(2f))
                        drawCircle(Color(0xFF2979FF), radius = 4f, center = Offset(-18f, -18f))
                        drawCircle(Color(0xFF2979FF), radius = 4f, center = Offset(18f, -18f))
                        drawCircle(Color(0xFF2979FF), radius = 4f, center = Offset(-18f, 18f))
                        drawCircle(Color(0xFF2979FF), radius = 4f, center = Offset(18f, 18f))
                    }

                    // Main heavy armor chassis
                    drawRoundRect(
                        color = Color(0xFF212121),
                        topLeft = Offset(-16f, -15f),
                        size = Size(32f, 30f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRoundRect(
                        color = Color(0xFF2979FF),
                        topLeft = Offset(-16f, -15f),
                        size = Size(32f, 30f),
                        cornerRadius = CornerRadius(6f, 6f),
                        style = Stroke(3f)
                    )

                    // Piston Arms punching back and forth programmatically
                    val punchLeft = abs(sin(walkCycles * 6f)) * 12f
                    val punchRight = abs(cos(walkCycles * 6f)) * 12f
                    
                    // Left Arm Piston
                    drawRect(Color(0xFF78909C), topLeft = Offset(-22f, -6f + punchLeft), size = Size(6f, 12f))
                    drawCircle(Color(0xFF00E5FF), radius = 4.5f, center = Offset(-19f, 6f + punchLeft))

                    // Right Arm Piston
                    drawRect(Color(0xFF78909C), topLeft = Offset(16f, -6f + punchRight), size = Size(6f, 12f))
                    drawCircle(Color(0xFF00E5FF), radius = 4.5f, center = Offset(19f, 6f + punchRight))

                    // Visor visor shield
                    drawRect(Color.Black, topLeft = Offset(-11f, -10f), size = Size(22f, 5f))
                    // Pulsating central scanner eye
                    val eyeX = sin(walkCycles * 8f) * 6f
                    drawRect(Color(0xFFFFEA00), topLeft = Offset(eyeX - 3f, -10f), size = Size(6f, 5f))
                }
                else -> {}
            }
            }
        }
    }

    private fun drawStageBossModel(
        scope: DrawScope,
        monsterType: MonsterType,
        baseColor: Color,
        walkCycles: Float,
        isFrozen: Boolean
    ) {
        val size = monsterType.size
        val tier = monsterType.bossTier
        val element = monsterType.element
        
        val cycleVal = if (isFrozen) 0f else walkCycles
        val pulse = 1f + sin(cycleVal * 4f) * 0.08f
        val auraRadius = size * 1.3f * pulse
        
        val primaryCol = baseColor
        val accentCol = when (element) {
            com.example.model.DamageElement.FIRE -> Color(0xFFFF5722)
            com.example.model.DamageElement.ICE -> Color(0xFF80DEEA)
            com.example.model.DamageElement.POISON -> Color(0xFF00E676)
            com.example.model.DamageElement.DARK -> Color(0xFFE040FB)
            com.example.model.DamageElement.LIGHTNING -> Color(0xFFFFEA00)
            com.example.model.DamageElement.EARTH -> Color(0xFF8D6E63)
            com.example.model.DamageElement.WIND -> Color(0xFF26A69A)
            else -> Color(0xFFFFD700)
        }
        
        scope.drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accentCol.copy(alpha = 0.5f), Color.Transparent),
                center = Offset(0f, 0f),
                radius = auraRadius * 1.5f
            ),
            radius = auraRadius * 1.5f,
            center = Offset(0f, 0f)
        )
        
        val numOrbs = 3 + tier
        val step = (2 * Math.PI / numOrbs)
        for (i in 0 until numOrbs) {
            val angle = i * step + (cycleVal * 2f)
            val ox = cos(angle).toFloat() * auraRadius
            val oy = sin(angle).toFloat() * auraRadius
            scope.drawCircle(
                color = accentCol,
                radius = 3.5f + tier * 0.5f,
                center = Offset(ox, oy)
            )
            scope.drawLine(
                color = accentCol.copy(alpha = 0.25f),
                start = Offset(0f, 0f),
                end = Offset(ox, oy),
                strokeWidth = 1.5f
            )
        }
        
        when (tier) {
            1 -> {
                scope.drawCircle(primaryCol, radius = size * 0.9f, center = Offset(0f, 0f))
                scope.drawCircle(Color.Black.copy(alpha = 0.3f), radius = size * 0.7f, center = Offset(0f, 0f))
                
                val numSpikes = 6
                val sStep = (2 * Math.PI / numSpikes)
                for (i in 0 until numSpikes) {
                    val angle = i * sStep + (cycleVal * 1.2f)
                    val sx = cos(angle).toFloat() * (size * 1.1f)
                    val sy = sin(angle).toFloat() * (size * 1.1f)
                    scope.drawLine(primaryCol, Offset(0f, 0f), Offset(sx, sy), strokeWidth = 5f)
                    scope.drawCircle(accentCol, radius = 4f, center = Offset(sx, sy))
                }
            }
            2 -> {
                scope.drawRoundRect(
                    color = primaryCol,
                    topLeft = Offset(-size * 0.9f, -size * 0.7f),
                    size = Size(size * 1.8f, size * 1.4f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                scope.drawRect(accentCol, topLeft = Offset(-size * 1.1f, -size * 0.8f), size = Size(size * 0.4f, size * 0.6f))
                scope.drawRect(accentCol, topLeft = Offset(size * 0.7f, -size * 0.8f), size = Size(size * 0.4f, size * 0.6f))
                
                val snap = if (isFrozen) 0f else abs(sin(cycleVal * 5f)) * 12f
                val leftHorn = Path().apply {
                    moveTo(-size * 0.3f, -size * 0.6f)
                    quadraticTo(-size * 1.1f - snap, -size * 1.4f, -size * 0.2f, -size * 1.6f)
                    quadraticTo(-size * 0.7f - snap, -size * 1.1f, -size * 0.2f, -size * 0.6f)
                    close()
                }
                val rightHorn = Path().apply {
                    moveTo(size * 0.3f, -size * 0.6f)
                    quadraticTo(size * 1.1f + snap, -size * 1.4f, size * 0.2f, -size * 1.6f)
                    quadraticTo(size * 0.7f + snap, -size * 1.1f, size * 0.2f, -size * 0.6f)
                    close()
                }
                scope.drawPath(leftHorn, color = accentCol)
                scope.drawPath(leftHorn, color = Color.White, style = Stroke(1.5f))
                scope.drawPath(rightHorn, color = accentCol)
                scope.drawPath(rightHorn, color = Color.White, style = Stroke(1.5f))
            }
            3 -> {
                val hover = if (isFrozen) 0f else sin(cycleVal * 6f) * 6f
                scope.withTransform({
                    translate(0f, hover)
                }) {
                    val robe = Path().apply {
                        moveTo(-size * 0.7f, size * 0.9f)
                        lineTo(size * 0.7f, size * 0.9f)
                        lineTo(size * 0.3f, -size * 0.8f)
                        lineTo(-size * 0.3f, -size * 0.8f)
                        close()
                    }
                    scope.drawPath(robe, color = primaryCol)
                    scope.drawPath(robe, color = accentCol, style = Stroke(2f))
                    
                    scope.drawCircle(Color.Black, radius = size * 0.35f, center = Offset(0f, -size * 0.6f))
                    scope.drawCircle(accentCol, radius = size * 0.35f, center = Offset(0f, -size * 0.6f), style = Stroke(2.5f))
                    
                    val crown = Path().apply {
                        moveTo(-size * 0.35f, -size * 0.8f)
                        lineTo(-size * 0.45f, -size * 1.3f)
                        lineTo(-size * 0.15f, -size * 1.0f)
                        lineTo(0f, -size * 1.5f)
                        lineTo(size * 0.15f, -size * 1.0f)
                        lineTo(size * 0.45f, -size * 1.3f)
                        lineTo(size * 0.35f, -size * 0.8f)
                        close()
                    }
                    scope.drawPath(crown, color = Color(0xFFFFD700))
                    
                    scope.drawLine(
                        color = Color(0xFF8D6E63),
                        start = Offset(size * 0.6f, size * 0.8f),
                        end = Offset(size * 0.6f, -size * 1.2f),
                        strokeWidth = 4f
                    )
                    scope.drawCircle(accentCol, radius = 9f, center = Offset(size * 0.6f, -size * 1.2f))
                    scope.drawCircle(Color.White, radius = 4f, center = Offset(size * 0.6f, -size * 1.2f))
                }
            }
            4 -> {
                scope.drawOval(primaryCol, topLeft = Offset(-size * 0.8f, -size * 0.6f), size = Size(size * 1.6f, size * 1.2f))
                
                val wingSwing = if (isFrozen) 0f else sin(cycleVal * 9f) * 20f
                scope.withTransform({
                    translate(-size * 0.4f, -size * 0.2f)
                    rotate(-25f - wingSwing, pivot = Offset(0f, 0f))
                }) {
                    val leftWing = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(-size * 1.4f, -size * 0.9f)
                        lineTo(-size * 1.1f, size * 0.3f)
                        close()
                    }
                    scope.drawPath(leftWing, color = accentCol)
                    scope.drawPath(leftWing, color = Color.White, style = Stroke(2f))
                }
                scope.withTransform({
                    translate(size * 0.4f, -size * 0.2f)
                    rotate(25f + wingSwing, pivot = Offset(0f, 0f))
                }) {
                    val rightWing = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size * 1.4f, -size * 0.9f)
                        lineTo(size * 1.1f, size * 0.3f)
                        close()
                    }
                    scope.drawPath(rightWing, color = accentCol)
                    scope.drawPath(rightWing, color = Color.White, style = Stroke(2f))
                }
                
                scope.drawCircle(primaryCol, radius = size * 0.4f, center = Offset(0f, -size * 0.7f))
                scope.drawLine(accentCol, Offset(-size * 0.2f, -size * 0.9f), Offset(-size * 0.5f, -size * 1.3f), strokeWidth = 4f)
                scope.drawLine(accentCol, Offset(size * 0.2f, -size * 0.9f), Offset(size * 0.5f, -size * 1.3f), strokeWidth = 4f)
            }
            else -> {
                scope.drawRoundRect(
                    color = primaryCol,
                    topLeft = Offset(-size * 0.85f, -size * 0.9f),
                    size = Size(size * 1.7f, size * 1.6f),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                scope.drawRoundRect(
                    color = Color(0xFFFFD700),
                    topLeft = Offset(-size * 1.15f, -size * 1.0f),
                    size = Size(size * 0.45f, size * 0.6f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                scope.drawRoundRect(
                    color = Color(0xFFFFD700),
                    topLeft = Offset(size * 0.7f, -size * 1.0f),
                    size = Size(size * 0.45f, size * 0.6f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                
                val corePulse = 0.8f + abs(sin(cycleVal * 4f)) * 0.2f
                scope.drawCircle(
                    color = accentCol,
                    radius = size * 0.3f * corePulse,
                    center = Offset(0f, -size * 0.1f)
                )
                scope.drawCircle(
                    color = Color.White,
                    radius = size * 0.15f * corePulse,
                    center = Offset(0f, -size * 0.1f)
                )
                
                scope.drawCircle(primaryCol, radius = size * 0.35f, center = Offset(0f, -size * 1.1f))
                val crown = Path().apply {
                    moveTo(-size * 0.35f, -size * 1.3f)
                    lineTo(-size * 0.45f, -size * 1.7f)
                    lineTo(-size * 0.15f, -size * 1.5f)
                    lineTo(0f, -size * 1.9f)
                    lineTo(size * 0.15f, -size * 1.5f)
                    lineTo(size * 0.45f, -size * 1.7f)
                    lineTo(size * 0.35f, -size * 1.3f)
                    close()
                }
                scope.drawPath(crown, color = Color(0xFFFFD700))
                scope.drawPath(crown, color = Color(0xFFFF9800), style = Stroke(1.5f))
                
                val weaponSwing = if (isFrozen) 0f else sin(cycleVal * 7.5f) * 35f
                scope.withTransform({
                    translate(size * 0.7f, -size * 0.3f)
                    rotate(weaponSwing, pivot = Offset(0f, size * 0.3f))
                }) {
                    scope.drawRect(Color(0xFF5D4037), topLeft = Offset(-3f, size * 0.3f), size = Size(6f, size * 0.5f))
                    scope.drawRect(Color(0xFFFFD700), topLeft = Offset(-12f, size * 0.2f), size = Size(24f, 5f))
                    val blade = Path().apply {
                        moveTo(-6f, size * 0.2f)
                        lineTo(-4f, -size * 1.2f)
                        lineTo(0f, -size * 1.4f)
                        lineTo(4f, -size * 1.2f)
                        lineTo(6f, size * 0.2f)
                        close()
                    }
                    scope.drawPath(blade, color = Color(0xFFCFD8DC))
                    scope.drawPath(blade, color = accentCol, style = Stroke(2.5f))
                }
            }
        }
        
        val visorColor = Color.Black
        scope.drawRect(
            color = visorColor,
            topLeft = Offset(-size * 0.4f, -size * 0.7f - (if (tier >= 3) size * 0.4f else 0f)),
            size = Size(size * 0.8f, 12f)
        )
        
        val redEyeBreathe = 0.4f + abs(sin(cycleVal * 4f)) * 0.6f
        val eyeColor = Color.Red.copy(alpha = redEyeBreathe)
        scope.drawCircle(
            color = eyeColor,
            radius = 3.5f,
            center = Offset(-size * 0.2f, -size * 0.62f - (if (tier >= 3) size * 0.4f else 0f))
        )
        scope.drawCircle(
            color = eyeColor,
            radius = 3.5f,
            center = Offset(size * 0.2f, -size * 0.62f - (if (tier >= 3) size * 0.4f else 0f))
        )
    }

    private fun tagSize(monsterType: MonsterType): Float {
        return when (monsterType) {
            MonsterType.BAT -> 5f
            MonsterType.ZOMBIE -> 8f
            MonsterType.SKELETON -> 7f
            MonsterType.ORC -> 11f
            MonsterType.MAGE -> 6f
            MonsterType.ELITE_BOSS -> 18f
            MonsterType.GHOST -> 5f
            MonsterType.SLIME -> 6f
            MonsterType.SPIDER -> 7f
            MonsterType.GOBLIN -> 8f
            MonsterType.WEREWOLF -> 12f
            MonsterType.DRAGON_WHELP -> 9f
            MonsterType.VAMPIRE -> 10f
            MonsterType.ELEMENTAL -> 7f
            MonsterType.MUMMY -> 8f
            MonsterType.KNIGHT -> 11f
            MonsterType.GRAND_SKELETON -> 15f
            MonsterType.ANCIENT_BEETLE -> 16f
            MonsterType.COMMANDO_WOLF -> 14f
            MonsterType.DEATH_KNIGHT -> 18f
            MonsterType.VILE_SAGE -> 13f
            MonsterType.FROST_IMP -> 6f
            MonsterType.FROST_ELEMENTAL -> 7f
            MonsterType.FROST_WRAITH -> 6f
            MonsterType.ICE_GOLEM -> 11f
            MonsterType.SNOW_STALKER -> 9f
            MonsterType.VOID_LURKER -> 5f
            MonsterType.VOID_SPIDER -> 6f
            MonsterType.VOID_WISP -> 5f
            MonsterType.VOID_REAPER -> 10f
            MonsterType.VOID_COMMANDER -> 11f
            MonsterType.SAND_SCARAB -> 5f
            MonsterType.DUNE_RIPPER -> 9f
            MonsterType.ANCIENT_SCROLL -> 6f
            MonsterType.SAND_DRUID -> 7f
            MonsterType.CLAY_STATUE -> 10f
            MonsterType.TOXIC_PLANT -> 7f
            MonsterType.TOXIC_FLY -> 5f
            MonsterType.PLAGUE_RAT -> 6f
            MonsterType.SWAMP_TENTACLE -> 8f
            MonsterType.TOXIC_ABOMINATION -> 11f
            MonsterType.FROST_LICH -> 15f
            MonsterType.VOID_TERROR -> 17f
            MonsterType.DESERT_EMPEROR -> 14f
            MonsterType.TOXIC_HYDRA -> 16f
            MonsterType.NEON_MECH -> 17f
            else -> monsterType.size * 0.35f
        }
    }

    // --- Renders Projectile Assets (Epic glow icons) ---
    fun drawProjectile(scope: DrawScope, proj: com.example.model.ActiveProjectile, tickTimer: Float) {
        val radius = proj.radius * proj.sizeMultiplier
        val isCross = proj.graphicType == 2
        val isArrow = proj.graphicType == 0
        val isOrb = proj.graphicType == 1
        val isBeam = proj.graphicType == 3
        val isMeteor = proj.graphicType == 4
        val isRaikiri = proj.graphicType == 5

        scope.withTransform({
            translate(proj.x, proj.y)
        }) {
            when {
                proj.sourceAbilityId == "basic_auto_attack" -> {
                    val angleRad = kotlin.math.atan2(proj.vy, proj.vx)
                    val angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat()
                    val elemColor = Color(proj.damageElement.colorHex)
                    withTransform({
                        rotate(angleDeg)
                    }) {
                        drawLine(
                            color = elemColor.copy(alpha = 0.5f),
                            start = Offset(-radius * 2f, 0f),
                            end = Offset(0f, 0f),
                            strokeWidth = 3f
                        )
                        drawCircle(elemColor, radius = radius)
                        drawCircle(Color.White, radius = radius * 0.5f)
                    }
                }
                isCross -> {
                    // Holy Cross throwing: spinning fast
                    val rot = tickTimer * 450f % 360f
                    withTransform({
                        rotate(rot)
                    }) {
                        // Golden double Bars making crucifix
                        drawRect(Color(0xFFFFD700), topLeft = Offset(-radius, -radius / 3f), size = Size(radius * 2f, radius * 0.6f))
                        drawRect(Color(0xFFFFD700), topLeft = Offset(-radius / 3f, -radius), size = Size(radius * 0.6f, radius * 2f))
                        // Silver inner core glow
                        drawRect(Color.White, topLeft = Offset(-radius * 0.8f, -radius / 6f), size = Size(radius * 1.6f, radius * 0.3f))
                        drawRect(Color.White, topLeft = Offset(-radius / 6f, -radius * 0.8f), size = Size(radius * 0.3f, radius * 1.6f))
                    }
                }
                isArrow -> {
                    // Spectral arrow: aligned to flight velocity angle
                    val angleRad = kotlin.math.atan2(proj.vy, proj.vx)
                    val angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat()
                    withTransform({
                        rotate(angleDeg)
                    }) {
                        // Green neon glow arrow path
                        val arrow = Path().apply {
                            moveTo(radius, 0f)
                            lineTo(-radius, -radius / 1.8f)
                            lineTo(-radius * 0.5f, 0f)
                            lineTo(-radius, radius / 1.8f)
                            close()
                        }
                        drawPath(arrow, color = Color(0xFF00E676))
                        // Gold tips
                        drawCircle(Color(0xFFFFD700), radius = 2f, center = Offset(radius, 0f))
                    }
                }
                isOrb -> {
                    // Spinning neon magic flame orb
                    drawCircle(Color(0xE6FF4081), radius = radius) // pink
                    drawCircle(Color.White, radius = radius * 0.5f) // core spark
                    // Outer orbit particles
                    val ringAngle = tickTimer * 10f
                    drawCircle(Color(0xFFFFD700), radius = 1.5f, center = Offset(cos(ringAngle) * radius * 1.3f, sin(ringAngle) * radius * 1.3f))
                }
                isBeam -> {
                    // Sun Beam Lightning bolt
                    val stem = Path().apply {
                        moveTo(0f, -radius)
                        lineTo(-radius / 2f, 0f)
                        lineTo(0f, 0f)
                        lineTo(-radius / 4f, radius)
                        lineTo(radius / 2f, -2f)
                        lineTo(0f, -2f)
                        close()
                    }
                    drawPath(stem, color = Color(0xFFFFEB3B))
                    drawPath(stem, color = Color(0xFFFFD700), style = Stroke(1.5f))
                }
                isMeteor -> {
                    // Meteor Strike: Large orange-red flaming sphere, dark core, volcanic cracks
                    // Draw outer orange-red flame glow
                    drawCircle(Color(0xFFFF3D00), radius = radius)
                    drawCircle(Color(0xFFFF9100), radius = radius * 0.8f)
                    // Dark volcanic core
                    drawCircle(Color(0xFF3E2723), radius = radius * 0.5f)
                    // Volcanic cracks (criss-cross lines of yellow/light orange)
                    drawLine(Color(0xFFFFEA00), start = Offset(-radius * 0.3f, -radius * 0.1f), end = Offset(radius * 0.3f, radius * 0.2f), strokeWidth = 2f)
                    drawLine(Color(0xFFFFEA00), start = Offset(-radius * 0.1f, -radius * 0.3f), end = Offset(-radius * 0.2f, radius * 0.3f), strokeWidth = 1.5f)
                    drawLine(Color(0xFFFF9100), start = Offset(radius * 0.1f, -radius * 0.2f), end = Offset(radius * 0.2f, radius * 0.3f), strokeWidth = 1.5f)
                }
                isRaikiri -> {
                    // Raikiri: horizontal crackling electric blue beam aligned to flight angle
                    val angleRad = kotlin.math.atan2(proj.vy, proj.vx)
                    val angleDeg = Math.toDegrees(angleRad.toDouble()).toFloat()
                    withTransform({
                        rotate(angleDeg)
                    }) {
                        // Cyan/Electric Blue main beam path
                        drawRoundRect(
                            color = Color(0xFF00E5FF),
                            topLeft = Offset(-radius * 2f, -radius * 0.4f),
                            size = Size(radius * 4f, radius * 0.8f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius * 0.4f)
                        )
                        // White inner core
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(-radius * 1.8f, -radius * 0.15f),
                            size = Size(radius * 3.6f, radius * 0.3f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius * 0.15f)
                        )
                        // Zig-zag crackling electric sparks
                        drawLine(
                            color = Color(0xFFE0F7FA),
                            start = Offset(-radius * 1.5f, -radius * 0.5f),
                            end = Offset(-radius * 0.8f, -radius * 0.8f),
                            strokeWidth = 2f
                        )
                        drawLine(
                            color = Color(0xFFE0F7FA),
                            start = Offset(-radius * 0.8f, -radius * 0.8f),
                            end = Offset(0f, -radius * 0.4f),
                            strokeWidth = 2f
                        )
                        drawLine(
                            color = Color(0xFFE0F7FA),
                            start = Offset(0f, radius * 0.4f),
                            end = Offset(radius * 0.8f, radius * 0.8f),
                            strokeWidth = 2f
                        )
                        drawLine(
                            color = Color(0xFFE0F7FA),
                            start = Offset(radius * 0.8f, radius * 0.8f),
                            end = Offset(radius * 1.5f, radius * 0.5f),
                            strokeWidth = 2f
                        )
                    }
                }
            }
        }
    }

    fun drawThemeFloorTile(
        scope: DrawScope,
        theme: MapTheme,
        tileX: Float,
        tileY: Float,
        tileWidth: Float,
        tileHash: Int,
        tickTimer: Float,
        runStageLevel: Int
    ) {
        val size = Size(tileWidth, tileWidth)
        val offset = Offset(tileX, tileY)

        val levelIdx = ((runStageLevel - 1) % 4) + 1
        var primaryColor = theme.primaryBgColor
        var secondaryColor = theme.secondaryBgColor

        // Shift colors based on level index to make them progressively darker and eerier
        when (levelIdx) {
            2 -> {
                // Shift to a slightly decayed/toxic green/yellow hue or darker desaturated tint
                primaryColor = Color(
                    red = (primaryColor.red * 0.7f + 0.05f).coerceIn(0f, 1f),
                    green = (primaryColor.green * 0.7f + 0.08f).coerceIn(0f, 1f),
                    blue = (primaryColor.blue * 0.5f).coerceIn(0f, 1f),
                    alpha = primaryColor.alpha
                )
                secondaryColor = Color(
                    red = (secondaryColor.red * 0.7f + 0.05f).coerceIn(0f, 1f),
                    green = (secondaryColor.green * 0.7f + 0.08f).coerceIn(0f, 1f),
                    blue = (secondaryColor.blue * 0.5f).coerceIn(0f, 1f),
                    alpha = secondaryColor.alpha
                )
            }
            3 -> {
                // Shift to a decayed, dark, desaturated gray/brown tone (blood/dust)
                val pAvg = (primaryColor.red + primaryColor.green + primaryColor.blue) / 3f
                primaryColor = Color(
                    red = (pAvg * 0.5f + 0.08f).coerceIn(0f, 1f),
                    green = (pAvg * 0.4f + 0.03f).coerceIn(0f, 1f),
                    blue = (pAvg * 0.4f + 0.03f).coerceIn(0f, 1f),
                    alpha = primaryColor.alpha
                )
                val sAvg = (secondaryColor.red + secondaryColor.green + secondaryColor.blue) / 3f
                secondaryColor = Color(
                    red = (sAvg * 0.5f + 0.08f).coerceIn(0f, 1f),
                    green = (sAvg * 0.4f + 0.03f).coerceIn(0f, 1f),
                    blue = (sAvg * 0.4f + 0.03f).coerceIn(0f, 1f),
                    alpha = secondaryColor.alpha
                )
            }
            4 -> {
                // Shift to a deep purple/void-black pulsing tone
                val pulse = 0.8f + sin(tickTimer * 3f) * 0.2f
                primaryColor = Color(
                    red = (primaryColor.red * 0.2f + 0.04f).coerceIn(0f, 1f),
                    green = (primaryColor.green * 0.1f + 0.02f).coerceIn(0f, 1f),
                    blue = (primaryColor.blue * 0.3f + 0.12f * pulse).coerceIn(0f, 1f),
                    alpha = primaryColor.alpha
                )
                secondaryColor = Color(
                    red = (secondaryColor.red * 0.2f + 0.04f).coerceIn(0f, 1f),
                    green = (secondaryColor.green * 0.1f + 0.02f).coerceIn(0f, 1f),
                    blue = (secondaryColor.blue * 0.3f + 0.12f * pulse).coerceIn(0f, 1f),
                    alpha = secondaryColor.alpha
                )
            }
        }

        val isAlt = tileHash % 3 == 0 || tileHash == 0
        val baseColor = if (isAlt) secondaryColor else primaryColor
        scope.drawRect(color = baseColor, topLeft = offset, size = size)

        // Draw progressive level details on top of tiles
        when (levelIdx) {
            2 -> {
                // Whispering Blight details: green/purple moss spores
                if (tileHash % 3 == 0) {
                    val pulseRad = 3f + abs(sin(tickTimer * 4f + tileHash)) * 3f
                    scope.drawCircle(Color(0xCC00E676), radius = pulseRad, center = Offset(tileX + tileWidth * 0.4f, tileY + tileWidth * 0.6f))
                    scope.drawCircle(Color(0xFFE0F7FA), radius = pulseRad * 0.4f, center = Offset(tileX + tileWidth * 0.38f, tileY + tileWidth * 0.58f))
                }
                if (tileHash % 4 == 0) {
                    scope.drawLine(Color(0x994CAF50), Offset(tileX + tileWidth * 0.1f, tileY + tileWidth * 0.2f), Offset(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.4f), strokeWidth = 2f)
                }
            }
            3 -> {
                // Forgotten Graveyard details: blood stains and bones
                if (tileHash % 4 == 0) {
                    scope.drawCircle(Color(0xAA880E4F), radius = 8f, center = Offset(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.3f))
                    scope.drawCircle(Color(0xAA880E4F), radius = 5f, center = Offset(tileX + tileWidth * 0.58f, tileY + tileWidth * 0.35f))
                }
                if (tileHash % 5 == 0) {
                    // Small white bone lines
                    scope.drawLine(Color(0xFFECEFF1), Offset(tileX + tileWidth * 0.6f, tileY + tileWidth * 0.7f), Offset(tileX + tileWidth * 0.7f, tileY + tileWidth * 0.8f), strokeWidth = 3f)
                    scope.drawLine(Color(0xFFECEFF1), Offset(tileX + tileWidth * 0.65f, tileY + tileWidth * 0.75f), Offset(tileX + tileWidth * 0.58f, tileY + tileWidth * 0.85f), strokeWidth = 2.5f)
                }
            }
            4 -> {
                // Void Infestation: glowing purple fissures and mechanical wiring
                if (tileHash % 3 == 0) {
                    val fissureColor = Color(0xFFaa00ff)
                    scope.drawLine(fissureColor, Offset(tileX, tileY + tileWidth * 0.2f), Offset(tileX + tileWidth * 0.6f, tileY + tileWidth * 0.8f), strokeWidth = 3f)
                    scope.drawLine(Color(0xFF00E5FF), Offset(tileX, tileY + tileWidth * 0.2f), Offset(tileX + tileWidth * 0.6f, tileY + tileWidth * 0.8f), strokeWidth = 1f) // cyan core
                }
                if (tileHash % 5 == 0) {
                    val pulseGlow = 0.3f + abs(sin(tickTimer * 5f)) * 0.5f
                    scope.drawCircle(Color(0xFFFF4081).copy(alpha = pulseGlow), radius = 4f, center = Offset(tileX + tileWidth * 0.7f, tileY + tileWidth * 0.3f))
                }
            }
        }

        when (theme) {
            MapTheme.FOREST -> {
                when (tileHash % 6) {
                    0 -> {
                        scope.drawCircle(Color(0xFF2E7D32).copy(alpha = 0.2f), radius = 6f, center = Offset(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.4f))
                        scope.drawCircle(Color(0xFF2E7D32).copy(alpha = 0.2f), radius = 5f, center = Offset(tileX + tileWidth * 0.38f, tileY + tileWidth * 0.35f))
                    }
                    1 -> {
                        scope.drawCircle(Color(0x33FFD700), radius = 2.5f, center = Offset(tileX + tileWidth * 0.2f, tileY + tileWidth * 0.3f))
                        scope.drawCircle(Color(0x33FFFFFF), radius = 2f, center = Offset(tileX + tileWidth * 0.8f, tileY + tileWidth * 0.7f))
                    }
                    2 -> {
                        scope.drawCircle(Color(0x228D6E63), radius = 3.5f, center = Offset(tileX + tileWidth * 0.6f, tileY + tileWidth * 0.2f))
                        scope.drawCircle(Color(0x228D6E63), radius = 2.5f, center = Offset(tileX + tileWidth * 0.65f, tileY + tileWidth * 0.28f))
                    }
                    3 -> {
                        scope.drawRect(Color(0x1B81C784), topLeft = Offset(tileX + 3f, tileY + 3f), size = Size(tileWidth - 6f, tileWidth - 6f), style = Stroke(1.5f))
                    }
                    4 -> {
                        val leaf = Path().apply {
                            moveTo(tileX + tileWidth * 0.4f, tileY + tileWidth * 0.7f)
                            lineTo(tileX + tileWidth * 0.48f, tileY + tileWidth * 0.62f)
                            lineTo(tileX + tileWidth * 0.52f, tileY + tileWidth * 0.72f)
                            close()
                        }
                        scope.drawPath(leaf, color = Color(0x33E64A19))
                    }
                    else -> {
                        val root = Path().apply {
                            moveTo(tileX, tileY + tileWidth * 0.8f)
                            quadraticTo(tileX + tileWidth * 0.4f, tileY + tileWidth * 0.6f, tileX + tileWidth * 0.6f, tileY + tileWidth)
                        }
                        scope.drawPath(root, color = Color(0x223E2723), style = Stroke(2f))
                    }
                }
            }
            MapTheme.VOLCANIC -> {
                when (tileHash % 6) {
                    0 -> {
                        val lavaAlpha = 0.3f + abs(cos(tickTimer * 2f)) * 0.3f
                        val lavaColor = Color(0xFFFF3D00).copy(alpha = lavaAlpha)
                        scope.drawLine(lavaColor, Offset(tileX, tileY + tileWidth * 0.2f), Offset(tileX + tileWidth * 0.4f, tileY + tileWidth * 0.5f), strokeWidth = 3f)
                        scope.drawLine(lavaColor, Offset(tileX + tileWidth * 0.4f, tileY + tileWidth * 0.5f), Offset(tileX + tileWidth * 0.8f, tileY + tileWidth * 0.3f), strokeWidth = 2f)
                    }
                    1 -> {
                        val glow = 0.2f + abs(sin(tickTimer * 3f)) * 0.4f
                        scope.drawCircle(Color(0xFFFF9100).copy(alpha = glow), radius = 5f, center = Offset(tileX + tileWidth * 0.7f, tileY + tileWidth * 0.6f))
                        scope.drawCircle(Color(0xFFFF3D00).copy(alpha = glow * 0.6f), radius = 8f, center = Offset(tileX + tileWidth * 0.7f, tileY + tileWidth * 0.6f))
                    }
                    2 -> {
                        scope.drawRect(Color(0x33000000), topLeft = Offset(tileX + 4f, tileY + 4f), size = Size(tileWidth - 8f, tileWidth - 8f), style = Stroke(2f))
                    }
                    3 -> {
                        scope.drawCircle(Color(0x44212121), radius = 4f, center = Offset(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.3f))
                        scope.drawCircle(Color(0x44111111), radius = 3f, center = Offset(tileX + tileWidth * 0.35f, tileY + tileWidth * 0.25f))
                    }
                    4 -> {
                        scope.drawCircle(Color(0xFFFFEA00).copy(alpha = 0.25f), radius = 2f, center = Offset(tileX + tileWidth * 0.8f, tileY + tileWidth * 0.2f))
                        scope.drawCircle(Color(0xFFFF5722).copy(alpha = 0.25f), radius = 2.5f, center = Offset(tileX + tileWidth * 0.2f, tileY + tileWidth * 0.8f))
                    }
                    else -> {
                        val flow = Path().apply {
                            moveTo(tileX, tileY + tileWidth * 0.4f)
                            quadraticTo(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.45f, tileX + tileWidth, tileY + tileWidth * 0.35f)
                        }
                        scope.drawPath(flow, color = Color(0x33FF3D00), style = Stroke(2.5f))
                    }
                }
            }
            MapTheme.ICE_TUNDRA -> {
                when (tileHash % 6) {
                    0 -> {
                        val iceColor = Color(0xFFE0F7FA).copy(alpha = 0.2f)
                        scope.drawLine(iceColor, Offset(tileX + tileWidth * 0.1f, tileY + tileWidth * 0.8f), Offset(tileX + tileWidth * 0.9f, tileY + tileWidth * 0.2f), strokeWidth = 1.5f)
                    }
                    1 -> {
                        scope.drawLine(Color(0x4480DEEA), Offset(tileX + tileWidth * 0.5f, tileY), Offset(tileX + tileWidth * 0.5f, tileY + tileWidth), strokeWidth = 1f)
                        scope.drawLine(Color(0x4480DEEA), Offset(tileX, tileY + tileWidth * 0.5f), Offset(tileX + tileWidth, tileY + tileWidth * 0.5f), strokeWidth = 1f)
                    }
                    2 -> {
                        scope.drawCircle(Color.White.copy(alpha = 0.3f), radius = 2f, center = Offset(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.3f))
                        scope.drawCircle(Color.White.copy(alpha = 0.3f), radius = 1.5f, center = Offset(tileX + tileWidth * 0.7f, tileY + tileWidth * 0.6f))
                    }
                    3 -> {
                        val rune = Path().apply {
                            moveTo(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.4f)
                            lineTo(tileX + tileWidth * 0.6f, tileY + tileWidth * 0.5f)
                            lineTo(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.6f)
                            lineTo(tileX + tileWidth * 0.4f, tileY + tileWidth * 0.5f)
                            close()
                        }
                        scope.drawPath(rune, color = Color(0x3380DEEA))
                    }
                    4 -> {
                        scope.drawCircle(Color(0x2290A4AE), radius = 3f, center = Offset(tileX + tileWidth * 0.2f, tileY + tileWidth * 0.7f))
                    }
                    else -> {
                        scope.drawCircle(Color.White.copy(alpha = 0.15f), radius = 10f, center = Offset(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.5f))
                    }
                }
            }
            MapTheme.ACID_SWAMP -> {
                when (tileHash % 6) {
                    0 -> {
                        val bubbleRadius = 4f + abs(sin(tickTimer * 3f + tileHash.toFloat())) * 5f
                        scope.drawCircle(Color(0xFF00E676).copy(alpha = 0.3f), radius = bubbleRadius, center = Offset(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.5f))
                    }
                    1 -> {
                        scope.drawCircle(Color(0x33CDDC39), radius = 3f, center = Offset(tileX + tileWidth * 0.2f, tileY + tileWidth * 0.2f))
                        scope.drawCircle(Color(0x33CDDC39), radius = 4f, center = Offset(tileX + tileWidth * 0.8f, tileY + tileWidth * 0.8f))
                    }
                    2 -> {
                        val vine = Path().apply {
                            moveTo(tileX, tileY)
                            quadraticTo(tileX + tileWidth * 0.4f, tileY + tileWidth * 0.8f, tileX + tileWidth, tileY + tileWidth * 0.9f)
                        }
                        scope.drawPath(vine, color = Color(0x331B5E20), style = Stroke(2f))
                    }
                    3 -> {
                        scope.drawRect(Color(0x2233691E), topLeft = Offset(tileX + 5f, tileY + 5f), size = Size(tileWidth - 10f, tileWidth - 10f), style = Stroke(1.5f))
                    }
                    4 -> {
                        val drip = Path().apply {
                            moveTo(tileX + tileWidth * 0.6f, tileY + tileWidth * 0.3f)
                            lineTo(tileX + tileWidth * 0.63f, tileY + tileWidth * 0.42f)
                            lineTo(tileX + tileWidth * 0.57f, tileY + tileWidth * 0.42f)
                            close()
                        }
                        scope.drawPath(drip, color = Color(0x4400E676))
                    }
                    else -> {
                        scope.drawCircle(Color(0x2200FF00), radius = 8f, center = Offset(tileX + tileWidth * 0.4f, tileY + tileWidth * 0.6f))
                    }
                }
            }
            MapTheme.DARK_OBBLI -> {
                when (tileHash % 6) {
                    0 -> {
                        scope.drawRect(color = Color(0xFFC5A059).copy(alpha = 0.15f), topLeft = offset, size = size, style = Stroke(2f))
                    }
                    1 -> {
                        scope.drawLine(Color(0x22FFD700), Offset(tileX + tileWidth * 0.3f, tileY), Offset(tileX + tileWidth * 0.3f, tileY + tileWidth), strokeWidth = 1f)
                    }
                    2 -> {
                        scope.drawCircle(Color(0x33D81B60), radius = 3f, center = Offset(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.5f))
                    }
                    3 -> {
                        scope.drawLine(Color(0x22FFD700), Offset(tileX, tileY), Offset(tileX + tileWidth, tileY + tileWidth), strokeWidth = 1f)
                        scope.drawLine(Color(0x22FFD700), Offset(tileX + tileWidth, tileY), Offset(tileX, tileY + tileWidth), strokeWidth = 1f)
                    }
                    4 -> {
                        scope.drawCircle(Color(0x228D6E63), radius = 2f, center = Offset(tileX + tileWidth * 0.2f, tileY + tileWidth * 0.8f))
                        scope.drawCircle(Color(0x228D6E63), radius = 2.5f, center = Offset(tileX + tileWidth * 0.7f, tileY + tileWidth * 0.3f))
                    }
                    else -> {
                        val runePath = Path().apply {
                            moveTo(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.35f)
                            lineTo(tileX + tileWidth * 0.65f, tileY + tileWidth * 0.5f)
                            lineTo(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.65f)
                            lineTo(tileX + tileWidth * 0.35f, tileY + tileWidth * 0.5f)
                            close()
                        }
                        scope.drawPath(runePath, color = Color(0xFFFFD700).copy(alpha = 0.25f))
                    }
                }
            }
            MapTheme.CASTLE_RUINS -> {
                when (tileHash % 6) {
                    0 -> {
                        scope.drawRect(color = Color(0xFF555555).copy(alpha = 0.3f), topLeft = offset, size = size, style = Stroke(1.5f))
                    }
                    1 -> {
                        scope.drawCircle(Color(0x331B5E20), radius = 8f, center = Offset(tileX + tileWidth * 0.4f, tileY + tileWidth * 0.4f))
                    }
                    2 -> {
                        scope.drawLine(Color(0x33212121), Offset(tileX, tileY + tileWidth * 0.3f), Offset(tileX + tileWidth, tileY + tileWidth * 0.7f), strokeWidth = 2f)
                    }
                    3 -> {
                        scope.drawRect(Color(0x229E9E9E), topLeft = Offset(tileX + tileWidth * 0.4f, tileY + tileWidth * 0.4f), size = Size(tileWidth * 0.2f, tileWidth * 0.2f))
                    }
                    4 -> {
                        scope.drawCircle(Color(0x33880E4F), radius = 6f, center = Offset(tileX + tileWidth * 0.7f, tileY + tileWidth * 0.3f))
                    }
                    else -> {
                        scope.drawCircle(Color(0x22424242), radius = 3f, center = Offset(tileX + tileWidth * 0.2f, tileY + tileWidth * 0.8f))
                    }
                }
            }
            MapTheme.DEEP_JUNGLE -> {
                when (tileHash % 6) {
                    0 -> {
                        scope.drawCircle(Color(0x33FF4081), radius = 2.5f, center = Offset(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.6f))
                    }
                    1 -> {
                        val leaf = Path().apply {
                            moveTo(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.3f)
                            quadraticTo(tileX + tileWidth * 0.7f, tileY + tileWidth * 0.5f, tileX + tileWidth * 0.5f, tileY + tileWidth * 0.7f)
                            quadraticTo(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.5f, tileX + tileWidth * 0.5f, tileY + tileWidth * 0.3f)
                        }
                        scope.drawPath(leaf, color = Color(0x221B5E20))
                    }
                    2 -> {
                        val rootPath = Path().apply {
                            moveTo(tileX, tileY + tileWidth * 0.1f)
                            quadraticTo(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.6f, tileX + tileWidth, tileY + tileWidth * 0.8f)
                        }
                        scope.drawPath(rootPath, color = Color(0xFF3E2723).copy(alpha = 0.25f), style = Stroke(3f))
                    }
                    3 -> {
                        scope.drawLine(Color(0x334CAF50), Offset(tileX + tileWidth * 0.2f, tileY), Offset(tileX + tileWidth * 0.2f, tileY + tileWidth), strokeWidth = 1f)
                    }
                    4 -> {
                        val pulse = 0.15f + abs(sin(tickTimer * 2f)) * 0.2f
                        scope.drawCircle(Color(0xFFFFEB3B).copy(alpha = pulse), radius = 3f, center = Offset(tileX + tileWidth * 0.8f, tileY + tileWidth * 0.2f))
                    }
                    else -> {
                        scope.drawRect(Color(0x221B5E20), topLeft = Offset(tileX + 6f, tileY + 6f), size = Size(tileWidth - 12f, tileWidth - 12f), style = Stroke(1f))
                    }
                }
            }
            MapTheme.ANCIENT_RUINS -> {
                when (tileHash % 6) {
                    0 -> {
                        val rippleColor = Color(0xFFFFCC80).copy(alpha = 0.25f)
                        scope.drawLine(rippleColor, Offset(tileX, tileY + tileWidth * 0.3f), Offset(tileX + tileWidth, tileY + tileWidth * 0.4f), strokeWidth = 2f)
                    }
                    1 -> {
                        scope.drawLine(Color(0x335D4037), Offset(tileX + tileWidth * 0.1f, tileY + tileWidth * 0.1f), Offset(tileX + tileWidth * 0.4f, tileY + tileWidth * 0.8f), strokeWidth = 1f)
                    }
                    2 -> {
                        scope.drawRect(Color(0x1B8D6E63), topLeft = Offset(tileX + 5f, tileY + 5f), size = Size(tileWidth - 10f, tileWidth - 10f))
                    }
                    3 -> {
                        scope.drawCircle(Color(0x224E342E), radius = 4f, center = Offset(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.5f))
                    }
                    4 -> {
                        val swirl = Path().apply {
                            moveTo(tileX + tileWidth * 0.2f, tileY + tileWidth * 0.8f)
                            quadraticTo(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.6f, tileX + tileWidth * 0.8f, tileY + tileWidth * 0.8f)
                        }
                        scope.drawPath(swirl, color = Color(0x228D6E63), style = Stroke(1.5f))
                    }
                    else -> {
                        scope.drawCircle(Color(0x22FFFFFF), radius = 1.5f, center = Offset(tileX + tileWidth * 0.7f, tileY + tileWidth * 0.2f))
                    }
                }
            }
            MapTheme.CRYSTAL_PALACE -> {
                when (tileHash % 6) {
                    0 -> {
                        scope.drawLine(Color(0xFF00E5FF).copy(alpha = 0.2f), Offset(tileX, tileY), Offset(tileX + tileWidth, tileY + tileWidth), strokeWidth = 1.5f)
                    }
                    1 -> {
                        scope.drawRect(Color(0x2200E5FF), topLeft = Offset(tileX + 2f, tileY + 2f), size = Size(tileWidth - 4f, tileWidth - 4f), style = Stroke(1f))
                    }
                    2 -> {
                        scope.drawCircle(Color(0xFFE040FB).copy(alpha = 0.3f), radius = 4f, center = Offset(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.5f))
                    }
                    3 -> {
                        val flash = abs(sin(tickTimer * 4f)) * 0.2f
                        scope.drawCircle(Color.White.copy(alpha = 0.2f + flash), radius = 2f, center = Offset(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.7f))
                    }
                    4 -> {
                        scope.drawLine(Color(0x22FF4081), Offset(tileX + tileWidth * 0.1f, tileY + tileWidth * 0.9f), Offset(tileX + tileWidth * 0.9f, tileY + tileWidth * 0.1f), strokeWidth = 1f)
                    }
                    else -> {
                        val gem = Path().apply {
                            moveTo(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.3f)
                            lineTo(tileX + tileWidth * 0.7f, tileY + tileWidth * 0.5f)
                            lineTo(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.7f)
                            lineTo(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.5f)
                            close()
                        }
                        scope.drawPath(gem, color = Color(0x3300E5FF))
                    }
                }
            }
            MapTheme.ABYSS_VOID -> {
                when (tileHash % 6) {
                    0 -> {
                        scope.drawCircle(Color.White.copy(alpha = 0.4f), radius = 1.5f, center = Offset(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.7f))
                    }
                    1 -> {
                        scope.drawCircle(Color(0xFF80DEEA).copy(alpha = 0.3f), radius = 2f, center = Offset(tileX + tileWidth * 0.8f, tileY + tileWidth * 0.2f))
                    }
                    2 -> {
                        val arcPath = Path().apply {
                            addArc(Rect(tileX + tileWidth * 0.1f, tileY + tileWidth * 0.1f, tileX + tileWidth * 0.9f, tileY + tileWidth * 0.9f), 0f, 90f)
                        }
                        scope.drawPath(arcPath, color = Color(0x2280DEEA), style = Stroke(1.5f))
                    }
                    3 -> {
                        scope.drawCircle(Color(0x33E040FB), radius = 7f, center = Offset(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.5f))
                    }
                    4 -> {
                        scope.drawCircle(Color(0xFFE040FB).copy(alpha = 0.25f), radius = 1.5f, center = Offset(tileX + tileWidth * 0.2f, tileY + tileWidth * 0.4f))
                    }
                    else -> {
                        scope.drawLine(Color(0x1F80DEEA), Offset(tileX, tileY + tileWidth * 0.5f), Offset(tileX + tileWidth, tileY + tileWidth * 0.5f), strokeWidth = 1f)
                    }
                }
            }
            MapTheme.SUNKEN_LAGOON -> {
                when (tileHash % 6) {
                    0 -> {
                        val rippleShift = sin(tickTimer * 1.5f + tileHash.toFloat()) * 8f
                        val rippleColor = Color(0xFF80DEEA).copy(alpha = 0.18f)
                        scope.drawLine(rippleColor, Offset(tileX + rippleShift, tileY), Offset(tileX + tileWidth * 0.5f + rippleShift, tileY + tileWidth), strokeWidth = 2f)
                    }
                    1 -> {
                        scope.drawCircle(Color(0x33FF4081), radius = 3f, center = Offset(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.3f))
                    }
                    2 -> {
                        val shell = Path().apply {
                            addArc(Rect(tileX + tileWidth * 0.6f, tileY + tileWidth * 0.6f, tileX + tileWidth * 0.8f, tileY + tileWidth * 0.8f), 0f, 180f)
                        }
                        scope.drawPath(shell, color = Color(0x33FFFFFF), style = Stroke(1f))
                    }
                    3 -> {
                        scope.drawCircle(Color(0x2280DEEA), radius = 2f, center = Offset(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.2f))
                        scope.drawCircle(Color(0x2280DEEA), radius = 1.5f, center = Offset(tileX + tileWidth * 0.52f, tileY + tileWidth * 0.28f))
                    }
                    4 -> {
                        val weed = Path().apply {
                            moveTo(tileX + tileWidth * 0.2f, tileY + tileWidth)
                            quadraticTo(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.6f, tileX + tileWidth * 0.15f, tileY + tileWidth * 0.2f)
                        }
                        scope.drawPath(weed, color = Color(0x224CAF50), style = Stroke(2f))
                    }
                    else -> {
                        scope.drawRect(Color(0x1E00E5FF), topLeft = Offset(tileX + 8f, tileY + 8f), size = Size(tileWidth - 16f, tileWidth - 16f), style = Stroke(1f))
                    }
                }
            }
            MapTheme.CLOUD_SPIRE -> {
                when (tileHash % 6) {
                    0 -> {
                        scope.drawCircle(Color.White.copy(alpha = 0.25f), radius = 12f, center = Offset(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.4f))
                    }
                    1 -> {
                        scope.drawLine(Color(0x22FFD700), Offset(tileX, tileY + tileWidth * 0.2f), Offset(tileX + tileWidth, tileY + tileWidth * 0.2f), strokeWidth = 1.5f)
                    }
                    2 -> {
                        val feather = Path().apply {
                            moveTo(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.7f)
                            quadraticTo(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.6f, tileX + tileWidth * 0.7f, tileY + tileWidth * 0.8f)
                        }
                        scope.drawPath(feather, color = Color(0x33FFFFFF), style = Stroke(1f))
                    }
                    3 -> {
                        scope.drawLine(Color(0x22FFFFFF), Offset(tileX + tileWidth * 0.1f, tileY + tileWidth * 0.5f), Offset(tileX + tileWidth * 0.4f, tileY + tileWidth * 0.5f), strokeWidth = 1f)
                    }
                    4 -> {
                        scope.drawRect(Color(0x22FFD700), topLeft = Offset(tileX + tileWidth * 0.45f, tileY + tileWidth * 0.45f), size = Size(6f, 6f))
                    }
                    else -> {
                        scope.drawRect(Color(0x22FFD700), topLeft = Offset(tileX + 2f, tileY + 2f), size = Size(tileWidth - 4f, tileWidth - 4f), style = Stroke(1f))
                    }
                }
            }
            MapTheme.SHADOW_FEN -> {
                when (tileHash % 6) {
                    0 -> {
                        val sporeAlpha = 0.2f + abs(sin(tickTimer * 4f + tileHash.toFloat())) * 0.3f
                        scope.drawCircle(Color(0xFFE040FB).copy(alpha = sporeAlpha), radius = 3.5f, center = Offset(tileX + tileWidth * 0.4f, tileY + tileWidth * 0.6f))
                    }
                    1 -> {
                        scope.drawLine(Color(0x223E2723), Offset(tileX, tileY + tileWidth * 0.5f), Offset(tileX + tileWidth, tileY + tileWidth * 0.5f), strokeWidth = 2.5f)
                    }
                    2 -> {
                        val glow = 0.15f + abs(sin(tickTimer * 3f)) * 0.25f
                        scope.drawCircle(Color(0xFF00E5FF).copy(alpha = glow), radius = 2.5f, center = Offset(tileX + tileWidth * 0.7f, tileY + tileWidth * 0.3f))
                    }
                    3 -> {
                        scope.drawCircle(Color(0x22E040FB), radius = 4f, center = Offset(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.5f))
                    }
                    4 -> {
                        val thorn = Path().apply {
                            moveTo(tileX, tileY)
                            lineTo(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.3f)
                        }
                        scope.drawPath(thorn, color = Color(0x33000000), style = Stroke(2f))
                    }
                    else -> {
                        scope.drawCircle(Color(0x22000000), radius = 6f, center = Offset(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.7f))
                    }
                }
            }
            MapTheme.MEK_LAB -> {
                when (tileHash % 6) {
                    0 -> {
                        scope.drawRect(color = Color(0xFF37474F).copy(alpha = 0.3f), topLeft = offset, size = size, style = Stroke(1.5f))
                    }
                    1 -> {
                        scope.drawLine(Color(0xFF00E5FF).copy(alpha = 0.25f), Offset(tileX + tileWidth * 0.5f, tileY), Offset(tileX + tileWidth * 0.5f, tileY + tileWidth), strokeWidth = 2f)
                    }
                    2 -> {
                        scope.drawCircle(Color(0x2290A4AE), radius = 2f, center = Offset(tileX + 4f, tileY + 4f))
                        scope.drawCircle(Color(0x2290A4AE), radius = 2f, center = Offset(tileX + tileWidth - 4f, tileY + 4f))
                        scope.drawCircle(Color(0x2290A4AE), radius = 2f, center = Offset(tileX + 4f, tileY + tileWidth - 4f))
                        scope.drawCircle(Color(0x2290A4AE), radius = 2f, center = Offset(tileX + tileWidth - 4f, tileY + tileWidth - 4f))
                    }
                    3 -> {
                        // hazard stripes
                        scope.drawLine(Color(0x22FFEB3B), Offset(tileX, tileY), Offset(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.3f), strokeWidth = 3f)
                        scope.drawLine(Color(0x22000000), Offset(tileX, tileY), Offset(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.3f), strokeWidth = 1.5f)
                    }
                    4 -> {
                        val spark = Path().apply {
                            moveTo(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.3f)
                            lineTo(tileX + tileWidth * 0.45f, tileY + tileWidth * 0.5f)
                            lineTo(tileX + tileWidth * 0.55f, tileY + tileWidth * 0.5f)
                            lineTo(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.7f)
                        }
                        scope.drawPath(spark, color = Color(0x3300E5FF), style = Stroke(1.5f))
                    }
                    else -> {
                        val statusColor = if (tickTimer % 2f < 1f) Color(0x334CAF50) else Color(0x33F44336)
                        scope.drawCircle(statusColor, radius = 3f, center = Offset(tileX + tileWidth * 0.8f, tileY + tileWidth * 0.2f))
                    }
                }
            }
            MapTheme.COSMIC_CORRIDOR -> {
                when (tileHash % 6) {
                    0 -> {
                        scope.drawArc(
                            color = Color(0xFFFF4081).copy(alpha = 0.15f),
                            startAngle = 0f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(tileX + tileWidth * 0.2f, tileY + tileWidth * 0.2f),
                            size = Size(tileWidth * 0.6f, tileWidth * 0.6f),
                            style = Stroke(4f)
                        )
                    }
                    1 -> {
                        scope.drawLine(Color(0x22FFFFFF), Offset(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.3f), Offset(tileX + tileWidth * 0.7f, tileY + tileWidth * 0.7f), strokeWidth = 1f)
                        scope.drawCircle(Color.White.copy(alpha = 0.3f), radius = 2f, center = Offset(tileX + tileWidth * 0.3f, tileY + tileWidth * 0.3f))
                        scope.drawCircle(Color.White.copy(alpha = 0.3f), radius = 2f, center = Offset(tileX + tileWidth * 0.7f, tileY + tileWidth * 0.7f))
                    }
                    2 -> {
                        scope.drawCircle(Color(0xFFaa00ff).copy(alpha = 0.25f), radius = 5f, center = Offset(tileX + tileWidth * 0.5f, tileY + tileWidth * 0.5f))
                    }
                    3 -> {
                        scope.drawCircle(Color.White.copy(alpha = 0.2f), radius = 1.5f, center = Offset(tileX + tileWidth * 0.2f, tileY + tileWidth * 0.8f))
                    }
                    4 -> {
                        scope.drawCircle(Color(0xFFFF4081).copy(alpha = 0.25f), radius = 3f, center = Offset(tileX + tileWidth * 0.8f, tileY + tileWidth * 0.2f))
                    }
                    else -> {
                        scope.drawLine(Color(0x2200E5FF), Offset(tileX, tileY), Offset(tileX + tileWidth, tileY + tileWidth), strokeWidth = 1f)
                    }
                }
            }
        }
    }

    fun drawThemeObstacle(
        scope: DrawScope,
        theme: MapTheme,
        type: String,
        ox: Float,
        oy: Float,
        radius: Float,
        tickTimer: Float,
        runStageLevel: Int
    ) {
        val levelIdx = ((runStageLevel - 1) % 4) + 1
        
        scope.drawOval(
            color = Color(0x66000000),
            topLeft = Offset(ox - radius, oy + radius * 0.5f),
            size = Size(radius * 2f, radius * 0.5f)
        )

        when (theme) {
            MapTheme.FOREST -> {
                when (type) {
                    "tree" -> {
                        scope.drawRect(Color(0xFF5D4037), topLeft = Offset(ox - 6f, oy - 10f), size = Size(12f, 30f))
                        scope.drawCircle(Color(0xFF2E7D32), radius = 24f, center = Offset(ox, oy - 22f))
                        scope.drawCircle(Color(0xFF388E3C), radius = 18f, center = Offset(ox - 10f, oy - 28f))
                        scope.drawCircle(Color(0xFF4CAF50), radius = 14f, center = Offset(ox + 10f, oy - 24f))
                    }
                    "rocks" -> {
                        scope.drawCircle(Color(0xFF78909C), radius = radius, center = Offset(ox, oy))
                        scope.drawCircle(Color(0xFF4CAF50).copy(0.4f), radius = radius * 0.5f, center = Offset(ox - 4f, oy - 4f))
                    }
                    "pillar" -> {
                        scope.drawRect(Color(0xFF90A4AE), topLeft = Offset(ox - 10f, oy - 35f), size = Size(20f, 45f))
                        scope.drawRect(Color(0xFFB0BEC5), topLeft = Offset(ox - 12f, oy - 40f), size = Size(24f, 6f))
                        scope.drawCircle(Color(0xFF4CAF50).copy(0.5f), radius = 8f, center = Offset(ox, oy + 5f))
                    }
                    "wall_alt" -> {
                        // Ancient stone fence/railing
                        scope.drawRoundRect(Color(0xFF78909C), topLeft = Offset(ox - 24f, oy - 12f), size = Size(48f, 24f), cornerRadius = CornerRadius(3f, 3f))
                        scope.drawRect(Color(0xFF546E7A), topLeft = Offset(ox - 16f, oy - 6f), size = Size(32f, 12f))
                    }
                    else -> {
                        // Dense hedge row
                        scope.drawCircle(Color(0xFF1B5E20), radius = 22f, center = Offset(ox - 10f, oy))
                        scope.drawCircle(Color(0xFF2E7D32), radius = 22f, center = Offset(ox + 10f, oy))
                        scope.drawCircle(Color(0xFF4CAF50), radius = 16f, center = Offset(ox, oy - 8f))
                    }
                }
            }
            MapTheme.VOLCANIC -> {
                when (type) {
                    "tree" -> {
                        scope.drawRect(Color(0xFF212121), topLeft = Offset(ox - 4f, oy - 15f), size = Size(8f, 35f))
                        scope.drawLine(Color(0xFF212121), Offset(ox, oy - 5f), Offset(ox - 16f, oy - 20f), strokeWidth = 5f)
                        scope.drawLine(Color(0xFF212121), Offset(ox, oy - 12f), Offset(ox + 18f, oy - 25f), strokeWidth = 4f)
                        val glow = 0.5f + abs(sin(tickTimer * 5f)) * 0.5f
                        scope.drawCircle(Color(0xFFFF3D00).copy(alpha = glow), radius = 5f, center = Offset(ox - 16f, oy - 20f))
                    }
                    "rocks" -> {
                        scope.drawCircle(Color(0xFF1A0F0D), radius = radius, center = Offset(ox, oy))
                        scope.drawLine(Color(0xFFFF3D00), Offset(ox - 8f, oy - 8f), Offset(ox + 8f, oy + 8f), strokeWidth = 2f)
                    }
                    "pillar" -> {
                        val spireHeight = 50f + sin(tickTimer * 4f) * 5f
                        val path = Path().apply {
                            moveTo(ox, oy - spireHeight)
                            lineTo(ox + 14f, oy + 10f)
                            lineTo(ox - 14f, oy + 10f)
                            close()
                        }
                        scope.drawPath(path, color = Color(0xFFD84315))
                        scope.drawPath(path, color = Color(0xFFFFEA00), style = Stroke(2f))
                    }
                    "wall_alt" -> {
                        // lava pipes
                        scope.drawRect(Color(0xFF3E2723), topLeft = Offset(ox - 24f, oy - 10f), size = Size(48f, 20f))
                        val glow = 0.4f + abs(sin(tickTimer * 3f)) * 0.5f
                        scope.drawLine(Color(0xFFFF3D00).copy(alpha = glow), Offset(ox - 24f, oy), Offset(ox + 24f, oy), strokeWidth = 5f)
                    }
                    else -> {
                        // obsidian fortress block
                        scope.drawRoundRect(Color(0xFF212121), topLeft = Offset(ox - 22f, oy - 15f), size = Size(44f, 30f), cornerRadius = CornerRadius(5f, 5f))
                        scope.drawRoundRect(Color(0xFFD84315), topLeft = Offset(ox - 22f, oy - 15f), size = Size(44f, 30f), cornerRadius = CornerRadius(5f, 5f), style = Stroke(1.5f))
                    }
                }
            }
            MapTheme.ICE_TUNDRA -> {
                when (type) {
                    "tree" -> {
                        val path1 = Path().apply {
                            moveTo(ox, oy - 35f); lineTo(ox - 20f, oy - 15f); lineTo(ox + 20f, oy - 15f); close()
                        }
                        val path2 = Path().apply {
                            moveTo(ox, oy - 20f); lineTo(ox - 25f, oy + 5f); lineTo(ox + 25f, oy + 5f); close()
                        }
                        scope.drawRect(Color(0xFF5D4037), topLeft = Offset(ox - 4f, oy + 5f), size = Size(8f, 12f))
                        scope.drawPath(path2, color = Color(0xFF80DEEA))
                        scope.drawPath(path1, color = Color(0xFFE0F7FA))
                    }
                    "rocks" -> {
                        scope.drawRoundRect(Color(0xCC80DEEA), topLeft = Offset(ox - radius, oy - radius), size = Size(radius * 2f, radius * 2f), cornerRadius = CornerRadius(6f, 6f))
                        scope.drawLine(Color.White, Offset(ox - radius + 3f, oy - radius + 3f), Offset(ox + radius - 3f, oy - radius + 3f), strokeWidth = 2f)
                    }
                    "pillar" -> {
                        val iceSpike = Path().apply {
                            moveTo(ox, oy - 45f)
                            lineTo(ox + 10f, oy + 8f)
                            lineTo(ox - 10f, oy + 8f)
                            close()
                        }
                        scope.drawPath(iceSpike, color = Color(0xCCE0F7FA))
                        scope.drawPath(iceSpike, color = Color.White, style = Stroke(1f))
                    }
                    "wall_alt" -> {
                        // spiked wood fence
                        scope.drawRect(Color(0xFF5D4037), topLeft = Offset(ox - 22f, oy - 5f), size = Size(44f, 10f))
                        scope.drawRect(Color(0xFF3E2723), topLeft = Offset(ox - 20f, oy - 12f), size = Size(6f, 22f))
                        scope.drawRect(Color(0xFF3E2723), topLeft = Offset(ox + 14f, oy - 12f), size = Size(6f, 22f))
                    }
                    else -> {
                        // solid ice glacier blocks
                        scope.drawRoundRect(Color(0xFFECEFF1), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f), cornerRadius = CornerRadius(4f, 4f))
                        scope.drawRect(Color(0x4080DEEA), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f), style = Stroke(2f))
                    }
                }
            }
            MapTheme.ACID_SWAMP -> {
                when (type) {
                    "tree" -> {
                        scope.drawRect(Color(0xFF3E2723), topLeft = Offset(ox - 5f, oy - 12f), size = Size(10f, 32f))
                        scope.drawCircle(Color(0xFF2E7D32), radius = 16f, center = Offset(ox, oy - 18f))
                    }
                    "rocks" -> {
                        scope.drawCircle(Color(0xFF1B5E20), radius = radius, center = Offset(ox, oy))
                    }
                    "pillar" -> {
                        scope.drawRect(Color(0xFFF5F5F5), topLeft = Offset(ox - 7f, oy - 12f), size = Size(14f, 30f))
                        scope.drawOval(Color(0xFF9C27B0), topLeft = Offset(ox - 20f, oy - 28f), size = Size(40f, 20f))
                    }
                    "wall_alt" -> {
                        // green dripping stones
                        scope.drawRect(Color(0xFF37474F), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f))
                        scope.drawCircle(Color(0xFF00E676), radius = 6f, center = Offset(ox, oy + 5f))
                    }
                    else -> {
                        // rusty iron metal grate
                        scope.drawRect(Color(0xFF8D6E63), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f), style = Stroke(3f))
                        for (i in -16..16 step 8) {
                            scope.drawLine(Color(0xFF5D4037), Offset(ox + i, oy - 15f), Offset(ox + i, oy + 15f), strokeWidth = 2.5f)
                        }
                    }
                }
            }
            MapTheme.DARK_OBBLI -> {
                when (type) {
                    "tree" -> {
                        scope.drawRect(Color(0xFFFFD700), topLeft = Offset(ox - 4f, oy - 10f), size = Size(8f, 25f))
                        scope.drawCircle(Color(0xFFC5A059), radius = 18f, center = Offset(ox, oy - 16f))
                    }
                    "rocks" -> {
                        scope.drawRoundRect(Color(0xFFFFD700), topLeft = Offset(ox - 18f, oy - 10f), size = Size(36f, 20f), cornerRadius = CornerRadius(4f, 4f))
                    }
                    "pillar" -> {
                        scope.drawRect(Color(0xFFFFD700), topLeft = Offset(ox - 10f, oy - 38f), size = Size(20f, 48f))
                    }
                    "wall_alt" -> {
                        // royal gold fence
                        scope.drawRect(Color(0xFFFFD700), topLeft = Offset(ox - 24f, oy - 6f), size = Size(48f, 12f))
                        scope.drawRect(Color(0xFFC5A059), topLeft = Offset(ox - 22f, oy - 12f), size = Size(4f, 24f))
                        scope.drawRect(Color(0xFFC5A059), topLeft = Offset(ox + 18f, oy - 12f), size = Size(4f, 24f))
                    }
                    else -> {
                        // golden brick crypt wall
                        scope.drawRect(Color(0xFFD7CCC8), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f))
                        scope.drawRect(Color(0xFFFFD700), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f), style = Stroke(2f))
                    }
                }
            }
            MapTheme.CASTLE_RUINS -> {
                when (type) {
                    "tree" -> {
                        scope.drawRect(Color(0xFF212121), topLeft = Offset(ox - 5f, oy - 10f), size = Size(10f, 30f))
                    }
                    "rocks" -> {
                        scope.drawCircle(Color(0xFF616161), radius = radius, center = Offset(ox, oy))
                    }
                    "pillar" -> {
                        scope.drawRect(Color(0xFF424242), topLeft = Offset(ox - 8f, oy - 30f), size = Size(16f, 40f))
                    }
                    "wall_alt" -> {
                        // iron spike railing
                        scope.drawRect(Color(0xFF212121), topLeft = Offset(ox - 24f, oy - 4f), size = Size(48f, 8f))
                        for (i in -20..20 step 10) {
                            scope.drawLine(Color(0xFF424242), Offset(ox + i, oy - 15f), Offset(ox + i, oy + 15f), strokeWidth = 2f)
                        }
                    }
                    else -> {
                        // castle stonework rampart
                        scope.drawRect(Color(0xFF616161), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f))
                        scope.drawRect(Color(0xFF212121), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f), style = Stroke(2f))
                    }
                }
            }
            MapTheme.DEEP_JUNGLE -> {
                when (type) {
                    "tree" -> {
                        scope.drawRect(Color(0xFF5D4037), topLeft = Offset(ox - 5f, oy - 10f), size = Size(10f, 30f))
                        scope.drawCircle(Color(0xFF1B5E20), radius = 20f, center = Offset(ox, oy - 20f))
                    }
                    "rocks" -> {
                        scope.drawCircle(Color(0xFF9E9E9E), radius = radius, center = Offset(ox, oy))
                    }
                    "pillar" -> {
                        scope.drawRect(Color(0xFF8D6E63), topLeft = Offset(ox - 8f, oy - 30f), size = Size(16f, 40f))
                    }
                    "wall_alt" -> {
                        // overgrown logs/vine barricade
                        scope.drawRoundRect(Color(0xFF3E2723), topLeft = Offset(ox - 24f, oy - 12f), size = Size(48f, 24f), cornerRadius = CornerRadius(4f, 4f))
                        scope.drawLine(Color(0xFF4CAF50), Offset(ox - 24f, oy - 12f), Offset(ox + 24f, oy + 12f), strokeWidth = 3f)
                    }
                    else -> {
                        // thick jungle moss bricks
                        scope.drawRect(Color(0xFF33691E), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f))
                    }
                }
            }
            MapTheme.ANCIENT_RUINS -> {
                when (type) {
                    "tree" -> {
                        scope.drawRect(Color(0xFF5D4037), topLeft = Offset(ox - 4f, oy - 12f), size = Size(8f, 28f))
                    }
                    "rocks" -> {
                        scope.drawCircle(Color(0xFFD7CCC8), radius = radius, center = Offset(ox, oy))
                    }
                    "pillar" -> {
                        val obelisk = Path().apply {
                            moveTo(ox, oy - 40f)
                            lineTo(ox + 10f, oy + 8f)
                            lineTo(ox - 10f, oy + 8f)
                            close()
                        }
                        scope.drawPath(obelisk, color = Color(0xFFC5A059))
                    }
                    "wall_alt" -> {
                        // desert palisade posts
                        scope.drawRect(Color(0xFF8D6E63), topLeft = Offset(ox - 22f, oy - 8f), size = Size(44f, 16f))
                    }
                    else -> {
                        // sandstone brick wall block
                        scope.drawRoundRect(Color(0xFFD7CCC8), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f), cornerRadius = CornerRadius(3f, 3f))
                    }
                }
            }
            MapTheme.CRYSTAL_PALACE -> {
                when (type) {
                    "tree" -> {
                        scope.drawRect(Color(0xFFB0BEC5), topLeft = Offset(ox - 4f, oy - 10f), size = Size(8f, 25f))
                        val leafPath = Path().apply {
                            moveTo(ox, oy - 36f)
                            lineTo(ox + 16f, oy - 14f)
                            lineTo(ox - 16f, oy - 14f)
                            close()
                        }
                        scope.drawPath(leafPath, color = Color(0xCC00E5FF))
                    }
                    "rocks" -> {
                        val path = Path().apply {
                            moveTo(ox, oy - radius)
                            lineTo(ox + radius, oy)
                            lineTo(ox, oy + radius)
                            lineTo(ox - radius, oy)
                            close()
                        }
                        scope.drawPath(path, color = Color(0xFF2979FF))
                    }
                    "pillar" -> {
                        scope.drawRect(Color(0x8000E5FF), topLeft = Offset(ox - 8f, oy - 35f), size = Size(16f, 45f))
                    }
                    "wall_alt" -> {
                        // laser forcefield
                        scope.drawRect(Color(0xFF00E5FF), topLeft = Offset(ox - 22f, oy - 15f), size = Size(4f, 30f))
                        scope.drawRect(Color(0xFF00E5FF), topLeft = Offset(ox + 18f, oy - 15f), size = Size(4f, 30f))
                        val lineGlow = 0.5f + abs(sin(tickTimer * 6f)) * 0.5f
                        scope.drawLine(Color(0xFFFF4081).copy(alpha = lineGlow), Offset(ox - 18f, oy), Offset(ox + 18f, oy), strokeWidth = 3f)
                    }
                    else -> {
                        // reflective glass barrier
                        scope.drawRect(Color(0xAA00E5FF), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f))
                        scope.drawLine(Color.White, Offset(ox - 20f, oy - 10f), Offset(ox + 20f, oy + 10f), strokeWidth = 2f)
                    }
                }
            }
            MapTheme.ABYSS_VOID -> {
                when (type) {
                    "tree" -> {
                        scope.drawCircle(Color(0xFFaa00ff), radius = 10f, center = Offset(ox, oy - 18f))
                    }
                    "rocks" -> {
                        scope.drawCircle(Color(0xFF311B92), radius = radius, center = Offset(ox, oy))
                    }
                    "pillar" -> {
                        scope.drawRect(Color(0xFF1A237E), topLeft = Offset(ox - 6f, oy - 30f), size = Size(12f, 40f))
                    }
                    "wall_alt" -> {
                        // cosmic grid
                        val pulse = 0.4f + abs(sin(tickTimer * 3f)) * 0.6f
                        scope.drawRect(Color(0xFF1A0A32), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f))
                        scope.drawRect(Color(0xFFaa00ff).copy(alpha = pulse), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f), style = Stroke(2f))
                    }
                    else -> {
                        // solid void barrier
                        scope.drawRect(Color(0xFF0D051A), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f))
                        scope.drawRect(Color(0xFF00E5FF), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f), style = Stroke(1.5f))
                    }
                }
            }
            MapTheme.SUNKEN_LAGOON -> {
                when (type) {
                    "tree" -> {
                        val path = Path().apply {
                            moveTo(ox, oy + 10f)
                            quadraticTo(ox - 10f, oy - 10f, ox, oy - 30f)
                            quadraticTo(ox + 10f, oy - 10f, ox, oy + 10f)
                        }
                        scope.drawPath(path, color = Color(0xFF00ACC1))
                    }
                    "rocks" -> {
                        scope.drawCircle(Color(0xFFEC407A), radius = radius, center = Offset(ox, oy))
                    }
                    "pillar" -> {
                        scope.drawRect(Color(0xFF006064), topLeft = Offset(ox - 8f, oy - 32f), size = Size(16f, 42f))
                    }
                    "wall_alt" -> {
                        // seaweed palisade
                        scope.drawRect(Color(0xFF004D40), topLeft = Offset(ox - 24f, oy - 5f), size = Size(48f, 10f))
                    }
                    else -> {
                        // coral blocks
                        scope.drawRoundRect(Color(0xFFEC407A), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f), cornerRadius = CornerRadius(6f, 6f))
                    }
                }
            }
            MapTheme.CLOUD_SPIRE -> {
                when (type) {
                    "tree" -> {
                        scope.drawRect(Color(0xFF8D6E63), topLeft = Offset(ox - 4f, oy - 10f), size = Size(8f, 25f))
                        scope.drawCircle(Color(0xFF80DEEA), radius = 18f, center = Offset(ox, oy - 18f))
                    }
                    "rocks" -> {
                        scope.drawCircle(Color(0xFFECEFF1), radius = radius, center = Offset(ox, oy))
                    }
                    "pillar" -> {
                        scope.drawRect(Color(0xFFECEFF1), topLeft = Offset(ox - 8f, oy - 35f), size = Size(16f, 45f))
                    }
                    "wall_alt" -> {
                        // golden handrail
                        scope.drawLine(Color(0xFFFFD700), Offset(ox - 24f, oy - 8f), Offset(ox + 24f, oy - 8f), strokeWidth = 3f)
                        scope.drawRect(Color(0xFFECEFF1), topLeft = Offset(ox - 20f, oy - 8f), size = Size(4f, 20f))
                        scope.drawRect(Color(0xFFECEFF1), topLeft = Offset(ox + 16f, oy - 8f), size = Size(4f, 20f))
                    }
                    else -> {
                        // marble banister
                        scope.drawRect(Color(0xFFECEFF1), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f))
                        scope.drawRect(Color(0xFFFFD700), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f), style = Stroke(1f))
                    }
                }
            }
            MapTheme.SHADOW_FEN -> {
                when (type) {
                    "tree" -> {
                        scope.drawRect(Color(0xFF2D1E17), topLeft = Offset(ox - 5f, oy - 10f), size = Size(10f, 30f))
                        scope.drawCircle(Color(0xFF311B92), radius = 16f, center = Offset(ox, oy - 18f))
                    }
                    "rocks" -> {
                        scope.drawCircle(Color(0xFF263238), radius = radius, center = Offset(ox, oy))
                    }
                    "pillar" -> {
                        scope.drawRect(Color(0xFF4A148C), topLeft = Offset(ox - 6f, oy - 30f), size = Size(12f, 40f))
                    }
                    "wall_alt" -> {
                        // witch wood post fence
                        scope.drawRect(Color(0xFF2D1E17), topLeft = Offset(ox - 24f, oy - 6f), size = Size(48f, 12f))
                    }
                    else -> {
                        // gnarled black thorn hedge
                        scope.drawCircle(Color(0xFF000000), radius = 16f, center = Offset(ox, oy))
                        scope.drawLine(Color(0xFF311B92), Offset(ox - 20f, oy - 10f), Offset(ox + 20f, oy + 10f), strokeWidth = 3f)
                    }
                }
            }
            MapTheme.MEK_LAB -> {
                when (type) {
                    "tree" -> {
                        scope.drawRect(Color(0xFF37474F), topLeft = Offset(ox - 6f, oy - 25f), size = Size(12f, 45f))
                    }
                    "rocks" -> {
                        scope.drawCircle(Color(0xFF455A64), radius = radius, center = Offset(ox, oy))
                    }
                    "pillar" -> {
                        scope.drawRect(Color(0xFF263238), topLeft = Offset(ox - 12f, oy - 35f), size = Size(24f, 45f))
                    }
                    "wall_alt" -> {
                        // copper laser fence
                        scope.drawRect(Color(0xFF37474F), topLeft = Offset(ox - 22f, oy - 15f), size = Size(4f, 30f))
                        scope.drawRect(Color(0xFF37474F), topLeft = Offset(ox + 18f, oy - 15f), size = Size(4f, 30f))
                        val arcGlow = 0.5f + abs(sin(tickTimer * 8f)) * 0.5f
                        scope.drawLine(Color(0xFF00E5FF).copy(alpha = arcGlow), Offset(ox - 18f, oy), Offset(ox + 18f, oy), strokeWidth = 2.5f)
                    }
                    else -> {
                        // bolted steel partition plate
                        scope.drawRect(Color(0xFF546E7A), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f))
                        scope.drawCircle(Color(0xFF37474F), radius = 2f, center = Offset(ox - 20f, oy - 11f))
                        scope.drawCircle(Color(0xFF37474F), radius = 2f, center = Offset(ox + 20f, oy - 11f))
                        scope.drawCircle(Color(0xFF37474F), radius = 2f, center = Offset(ox - 20f, oy + 11f))
                        scope.drawCircle(Color(0xFF37474F), radius = 2f, center = Offset(ox + 20f, oy + 11f))
                    }
                }
            }
            MapTheme.COSMIC_CORRIDOR -> {
                when (type) {
                    "tree" -> {
                        val glow = 0.5f + abs(sin(tickTimer * 5f)) * 0.5f
                        scope.drawCircle(Color(0x9911072F), radius = radius * 1.2f, center = Offset(ox, oy))
                        scope.drawCircle(Color(0xFFaa00ff).copy(alpha = glow), radius = radius * 0.9f, center = Offset(ox, oy))
                        scope.drawCircle(Color.White, radius = radius * 0.4f, center = Offset(ox, oy))
                        repeat(3) { i ->
                            val a = tickTimer * 3f + i * 2f
                            scope.drawCircle(Color(0xFFFF4081), radius = 3f, center = Offset(ox + cos(a) * radius * 1.5f, oy + sin(a) * radius * 1.1f))
                        }
                    }
                    "rocks" -> {
                        val shard = Path().apply {
                            moveTo(ox, oy - radius)
                            lineTo(ox + radius * 0.8f, oy)
                            lineTo(ox, oy + radius)
                            lineTo(ox - radius * 0.8f, oy)
                            close()
                        }
                        scope.drawPath(shard, color = Color(0xFFE040FB))
                        scope.drawPath(shard, color = Color(0xFF00E5FF), style = Stroke(1.5f))
                    }
                    "pillar" -> {
                        scope.drawRect(Color(0xFF050212), topLeft = Offset(ox - 8f, oy - 35f), size = Size(16f, 45f))
                        scope.drawRect(Color(0xFFFF4081), topLeft = Offset(ox - 8f, oy - 35f), size = Size(16f, 45f), style = Stroke(1.5f))
                        val pulseColor = if (tickTimer % 1f < 0.5f) Color(0xFF00E5FF) else Color(0xFFaa00ff)
                        scope.drawLine(pulseColor, Offset(ox, oy - 30f), Offset(ox, oy + 5f), strokeWidth = 2f)
                    }
                    "wall_alt" -> {
                        scope.drawCircle(Color(0xFFFF4081), radius = 6f, center = Offset(ox - 22f, oy))
                        scope.drawCircle(Color(0xFFFF4081), radius = 6f, center = Offset(ox + 22f, oy))
                        val pulse = 0.4f + abs(sin(tickTimer * 6f)) * 0.6f
                        scope.drawLine(Color(0xFF00E5FF).copy(alpha = pulse), Offset(ox - 22f, oy), Offset(ox + 22f, oy), strokeWidth = 3f)
                        scope.drawLine(Color.White, Offset(ox - 22f, oy), Offset(ox + 22f, oy), strokeWidth = 1f)
                    }
                    else -> {
                        scope.drawRect(Color(0xFF11072F), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f))
                        scope.drawRect(Color(0xFF00E5FF), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f), style = Stroke(2f))
                        scope.drawLine(Color(0xFFFF4081).copy(alpha = 0.5f), Offset(ox - 12f, oy - 15f), Offset(ox + 12f, oy + 15f), strokeWidth = 1.5f)
                    }
                }
            }
            else -> {
                when (type) {
                    "tree" -> {
                        scope.drawRect(Color(0xFF5D4037), topLeft = Offset(ox - 5f, oy - 10f), size = Size(10f, 30f))
                        scope.drawCircle(theme.primaryBgColor.copy(0.9f), radius = 22f, center = Offset(ox, oy - 20f))
                    }
                    "rocks" -> {
                        scope.drawCircle(theme.secondaryBgColor, radius = radius, center = Offset(ox, oy))
                    }
                    "pillar" -> {
                        scope.drawRect(Color(0xFF78909C), topLeft = Offset(ox - 9f, oy - 30f), size = Size(18f, 40f))
                    }
                    "wall_alt" -> {
                        scope.drawRoundRect(Color(0xFF5D4037), topLeft = Offset(ox - 22f, oy - 15f), size = Size(44f, 30f), cornerRadius = CornerRadius(4f, 4f))
                    }
                    else -> {
                        scope.drawRoundRect(Color(0xFF455A64), topLeft = Offset(ox - 24f, oy - 15f), size = Size(48f, 30f), cornerRadius = CornerRadius(4f, 4f))
                    }
                }
            }
        }

        // Universal Level 2 Blight moss overlay drawn on top of the base obstacle
        if (levelIdx == 2) {
            val mossColor = Color(0xFF00E676).copy(alpha = 0.55f)
            val sporeColor = Color(0xFFE040FB).copy(alpha = 0.65f)
            scope.drawCircle(mossColor, radius = radius * 0.4f, center = Offset(ox - radius * 0.3f, oy - radius * 0.2f))
            scope.drawCircle(sporeColor, radius = 3.5f, center = Offset(ox + radius * 0.4f, oy - radius * 0.4f))
        }
    }

    fun drawActiveGamePortal(scope: DrawScope, px: Float, py: Float, portalColor: Color, tickTimer: Float) {
        scope.withTransform({
            translate(px, py)
        }) {
            val rot = tickTimer * 120f % 360f
            val pulse = 1f + sin(tickTimer * 5f) * 0.1f
            val radius = 28f * pulse
            
            // Draw portal shadow/outer glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(portalColor.copy(alpha = 0.5f), portalColor.copy(alpha = 0.1f), Color.Transparent),
                    center = Offset(0f, 0f),
                    radius = radius * 1.5f
                ),
                radius = radius * 1.5f
            )
            
            // Draw swirling arcs
            withTransform({
                rotate(rot)
            }) {
                drawArc(
                    color = portalColor,
                    startAngle = 0f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(-radius, -radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = portalColor,
                    startAngle = 180f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(-radius, -radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }
            
            // Draw reverse swirling inner dash ring
            withTransform({
                rotate(-rot * 1.5f)
            }) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.6f),
                    radius = radius * 0.6f,
                    style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f))
                )
            }
            
            // Core
            drawCircle(
                color = Color.Black,
                radius = radius * 0.4f
            )
            drawCircle(
                color = portalColor.copy(alpha = 0.8f),
                radius = radius * 0.2f
            )
        }
    }
}

