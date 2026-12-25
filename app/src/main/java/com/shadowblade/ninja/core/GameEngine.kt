package com.shadowblade.ninja.core

import android.content.Context
import android.graphics.Canvas
import android.view.MotionEvent
import com.shadowblade.ninja.entities.*
import com.shadowblade.ninja.level.LevelData
import com.shadowblade.ninja.level.LevelManager
import com.shadowblade.ninja.physics.Physics
import com.shadowblade.ninja.render.GameRenderer
import com.shadowblade.ninja.render.UIRenderer
import kotlin.math.abs
import kotlin.random.Random

/**
 * Central game simulation controller coordinating physics, entities, AI,
 * juice/VFX (hit-stop, screen shake, particles, afterimages), camera follow,
 * audio, persistence, and UI state transitions.
 */
class GameEngine(context: Context) {
    val saveManager = SaveManager(context)
    val audioManager = AudioManager(saveManager)
    val input = InputState()
    private val gameRenderer = GameRenderer()
    private val uiRenderer = UIRenderer()

    var mode = GameMode.MENU
    private var currentLevelIndex = 0
    private var level: LevelData = LevelManager.buildLevel(0)
    private var player = Player(level.spawnX, level.spawnY, saveManager.getMaxHealth())

    private var respawnX = level.spawnX
    private var respawnY = level.spawnY
    private val scrollFlags = BooleanArray(3)
    private val combinedPlatforms = mutableListOf<Platform>()

    // Dynamic world entities & VFX
    private val shurikens = mutableListOf<Shuriken>()
    private val shadowWaves = mutableListOf<ShadowWave>()
    private val afterimages = mutableListOf<Afterimage>()
    private val slashArcs = mutableListOf<SlashArc>()
    private val particles = mutableListOf<Particle>()
    private val floatingTexts = mutableListOf<FloatingText>()

    // Camera & juice
    private var screenW = 1280f
    private var screenH = 720f
    private var viewScale = 1f
    private var camX = 0f
    private var camY = 0f
    private var shakeIntensity = 0f
    private var hitStopTimer = 0f
    private var worldTime = 0f
    private var emberTimer = 0f

    fun onSurfaceSizeChanged(w: Int, h: Int) {
        screenW = w.toFloat().coerceAtLeast(1f)
        screenH = h.toFloat().coerceAtLeast(1f)
        viewScale = screenH / Physics.WORLD_VIEW_H
        input.layout(screenW, screenH)
    }

    fun startLevel(index: Int) {
        currentLevelIndex = index.coerceIn(0, GameCatalog.levels.lastIndex)
        level = LevelManager.buildLevel(currentLevelIndex)
        player = Player(level.spawnX, level.spawnY, saveManager.getMaxHealth())
        player.dashMaxCooldown = saveManager.getDashCooldown()
        respawnX = level.spawnX
        respawnY = level.spawnY
        for (i in 0..2) {
            scrollFlags[i] = saveManager.isScrollCollected(currentLevelIndex, i)
        }
        shurikens.clear()
        shadowWaves.clear()
        afterimages.clear()
        slashArcs.clear()
        particles.clear()
        floatingTexts.clear()
        input.resetHeld()
        shakeIntensity = 0f
        hitStopTimer = 0f
        camX = (player.x - (screenW / viewScale) * 0.35f).coerceAtLeast(0f)
        camY = 0f
        mode = GameMode.PLAYING
    }

    private fun respawnAtCheckpoint() {
        player.maxHealth = saveManager.getMaxHealth()
        player.dashMaxCooldown = saveManager.getDashCooldown()
        player.respawnAt(respawnX, respawnY, fullHeal = true)
        shurikens.clear()
        shadowWaves.clear()
        for (b in level.boulders) {
            if (!b.finished) b.reset()
        }
        input.resetHeld()
        mode = GameMode.PLAYING
    }

    fun handleTouch(event: MotionEvent) {
        if (mode == GameMode.PLAYING) {
            input.handleGameplayTouch(
                event,
                onPause = {
                    audioManager.play("ui_click")
                    input.resetHeld()
                    mode = GameMode.PAUSED
                },
                onMute = {
                    audioManager.toggleMute()
                }
            )
            return
        }

        if (event.actionMasked != MotionEvent.ACTION_DOWN) return
        val hit = uiRenderer.findButtonAt(event.x, event.y) ?: return
        audioManager.play("ui_click")

        when (mode) {
            GameMode.MENU -> when (hit) {
                "play" -> startLevel((saveManager.unlockedLevels - 1).coerceAtLeast(0))
                "levels" -> mode = GameMode.LEVEL_SELECT
                "upgrades" -> mode = GameMode.UPGRADES
                "mute" -> audioManager.toggleMute()
            }
            GameMode.LEVEL_SELECT -> {
                if (hit == "back") {
                    mode = GameMode.MENU
                } else if (hit.startsWith("lvl_")) {
                    val idx = hit.removePrefix("lvl_").toIntOrNull() ?: return
                    startLevel(idx)
                }
            }
            GameMode.UPGRADES -> {
                if (hit == "back") {
                    mode = GameMode.MENU
                } else if (hit.startsWith("buy_")) {
                    val id = hit.removePrefix("buy_")
                    val type = UpgradeType.values().firstOrNull { it.id == id }
                    if (type != null) {
                        saveManager.buyUpgrade(type)
                    }
                }
            }
            GameMode.PAUSED -> when (hit) {
                "resume" -> mode = GameMode.PLAYING
                "restart" -> startLevel(currentLevelIndex)
                "menu" -> mode = GameMode.MENU
            }
            GameMode.LEVEL_COMPLETE, GameMode.VICTORY -> when (hit) {
                "next" -> startLevel(currentLevelIndex + 1)
                "retry" -> startLevel(currentLevelIndex)
                "menu" -> mode = GameMode.MENU
            }
            GameMode.GAME_OVER -> when (hit) {
                "respawn" -> respawnAtCheckpoint()
                "menu" -> mode = GameMode.MENU
            }
            GameMode.PLAYING -> {}
        }
    }

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.045f)
        worldTime += dt

        if (mode != GameMode.PLAYING) {
            input.consumeFrameTriggers()
            return
        }

        // Hit-stop freeze frame for juicy sword impacts
        if (hitStopTimer > 0f) {
            hitStopTimer -= dt
            if (shakeIntensity > 0f) shakeIntensity *= 0.85f
            return
        }

        // Moving platforms
        combinedPlatforms.clear()
        combinedPlatforms.addAll(level.platforms)
        for (mp in level.movingPlatforms) {
            mp.update(dt)
            combinedPlatforms.add(mp.platform)
        }

        // Player simulation
        player.update(
            dt = dt,
            input = input,
            platforms = combinedPlatforms,
            onJump = { isDouble ->
                audioManager.play(if (isDouble) "double_jump" else "jump")
                spawnBurst(
                    player.x + player.width * 0.5f,
                    player.y + player.height,
                    if (isDouble) 0xFF3BE8D0.toInt() else 0xFFCBD5E1.toInt(),
                    8,
                    160f
                )
            },
            onDash = {
                audioManager.play("slash")
                shakeIntensity = maxOf(shakeIntensity, 8f)
                slashArcs.add(
                    SlashArc(
                        x = player.x + player.width * 0.5f + player.facing * 28f,
                        y = player.y + player.height * 0.45f,
                        facing = player.facing,
                        radius = 74f,
                        color = 0xFF3BE8D0.toInt(),
                        life = 0.22f,
                        maxLife = 0.22f
                    )
                )
            },
            onThrowShuriken = { sx, sy, dir ->
                audioManager.play("shuriken")
                shurikens.add(
                    Shuriken(
                        x = sx,
                        y = sy,
                        vx = dir * 790f,
                        vy = 0f,
                        damage = saveManager.getShurikenDamage(),
                        fromPlayer = true
                    )
                )
            },
            onStealth = {
                audioManager.play("stealth")
                spawnBurst(player.x + player.width * 0.5f, player.y + player.height * 0.5f, 0xFF818CF8.toInt(), 16, 180f)
            },
            spawnAfterimage = { img -> afterimages.add(img) }
        )
        input.consumeFrameTriggers()

        // Clamp player to world left edge
        if (player.x < 0f) {
            player.x = 0f
            if (player.vx < 0f) player.vx = 0f
            player.syncHitbox()
        }

        // Death pit check
        if (!player.dead && player.y > level.deathY) {
            player.health = 0
            player.dead = true
            audioManager.play("player_hurt")
            mode = GameMode.GAME_OVER
            return
        }

        // Spikes
        for (s in level.spikes) {
            s.update(dt)
            if (s.isDangerous() && !player.dead && Physics.aabbOverlap(player.hitbox, s.hitbox)) {
                damagePlayer(1, s.x + s.w * 0.5f)
            }
        }

        // Spinning saws
        for (saw in level.saws) {
            saw.update(dt)
            if (!player.dead && Physics.circleIntersectsRect(saw.x, saw.y, saw.radius * 0.82f, player.hitbox)) {
                damagePlayer(1, saw.x)
            }
        }

        // Giant rolling boulders
        for (b in level.boulders) {
            b.update(dt, player.x, combinedPlatforms) {
                audioManager.play("boulder")
                shakeIntensity = maxOf(shakeIntensity, 10f)
            }
            if (b.active && !player.dead && Physics.circleIntersectsRect(b.x, b.y, b.radius * 0.88f, player.hitbox)) {
                damagePlayer(2, b.x)
            }
        }

        // Checkpoints
        for (cp in level.checkpoints) {
            if (!cp.activated && Physics.aabbOverlap(player.hitbox, cp.hitbox)) {
                cp.activated = true
                respawnX = cp.x - player.width * 0.5f
                respawnY = cp.y - player.height - 4f
                player.health = player.maxHealth
                audioManager.play("checkpoint")
                spawnBurst(cp.x, cp.y - 50f, 0xFF3BE8D0.toInt(), 20, 220f)
                floatingTexts.add(FloatingText(cp.x, cp.y - 95f, "CHECKPOINT", 0xFF3BE8D0.toInt()))
            }
        }

        // Coins
        for (c in level.coins) {
            if (c.collected) continue
            c.update(dt)
            if (Physics.aabbOverlap(player.hitbox, c.hitbox)) {
                c.collected = true
                saveManager.coins += c.value
                audioManager.play("coin")
                spawnBurst(c.x, c.y, 0xFFFFD166.toInt(), 8, 130f)
            }
        }

        // Golden Scrolls
        for (sc in level.scrolls) {
            if (sc.collected) continue
            sc.update(dt)
            if (Physics.aabbOverlap(player.hitbox, sc.hitbox)) {
                sc.collected = true
                if (sc.id in scrollFlags.indices) scrollFlags[sc.id] = true
                saveManager.markScrollCollected(currentLevelIndex, sc.id)
                audioManager.play("scroll")
                spawnBurst(sc.x, sc.y, 0xFFFFD166.toInt(), 22, 240f)
                floatingTexts.add(FloatingText(sc.x, sc.y - 34f, "SCROLL!", 0xFFFFD166.toInt()))
            }
        }

        // Enemies & Boss AI + Combat
        var bossAlive = false
        for (e in level.enemies) {
            if (e.dead) continue
            if (e.type == EnemyType.ONI_BOSS) bossAlive = true

            e.update(
                dt = dt,
                player = player,
                platforms = combinedPlatforms,
                onEnemyAttackSlash = { sx, sy, dir, radius, color ->
                    slashArcs.add(SlashArc(sx, sy, dir, radius, color, 0.24f, 0.24f))
                    audioManager.play("slash")
                },
                onBossShockwave = { wx, wy, wvx ->
                    shadowWaves.add(ShadowWave(wx, wy, wvx))
                    shakeIntensity = maxOf(shakeIntensity, 12f)
                    audioManager.play("boulder")
                },
                onBossPhase2Roar = {
                    audioManager.play("boss_roar")
                    shakeIntensity = 18f
                    spawnBurst(e.x + e.width * 0.5f, e.y + e.height * 0.5f, 0xFF38BDF8.toInt(), 36, 340f)
                    floatingTexts.add(FloatingText(e.x + e.width * 0.5f, e.y - 25f, "PHASE II", 0xFF7DD3FC.toInt()))
                }
            )

            // Player dash-slash hits enemy (can pierce multiple enemies in one dash!)
            if (player.isDashing && !player.dashHitEnemyIds.contains(e.id) &&
                Physics.aabbOverlap(player.slashBox, e.hitbox)
            ) {
                player.dashHitEnemyIds.add(e.id)
                val dmg = if (e.type == EnemyType.ONI_BOSS) 2 else 3
                val didHit = e.takeDamage(dmg, player.x + player.width * 0.5f, fromShuriken = false)
                if (didHit) {
                    hitStopTimer = 0.045f
                    shakeIntensity = maxOf(shakeIntensity, 11f)
                    audioManager.play(if (e.dead) "enemy_die" else "hit")
                    spawnBurst(e.x + e.width * 0.5f, e.y + e.height * 0.45f, 0xFFE63946.toInt(), 16, 280f)
                    spawnBurst(e.x + e.width * 0.5f, e.y + e.height * 0.45f, 0xFFFFFFFF.toInt(), 6, 240f)
                    if (e.dead) {
                        saveManager.coins += if (e.type == EnemyType.ONI_BOSS) 100 else 15
                    }
                }
            }

            // Enemy active attack hits player
            if (!e.attackBox.isEmpty && !player.dead && !e.hasDealtAttackDamage &&
                Physics.aabbOverlap(e.attackBox, player.hitbox)
            ) {
                if (damagePlayer(1, e.x + e.width * 0.5f)) {
                    e.hasDealtAttackDamage = true
                }
            }
        }

        // Update Shurikens
        val shIt = shurikens.iterator()
        while (shIt.hasNext()) {
            val sh = shIt.next()
            sh.update(dt)
            var hit = false
            // Hit solid wall
            for (p in combinedPlatforms) {
                if (!p.oneWay && Physics.circleIntersectsRect(sh.x, sh.y, sh.radius, p.rect)) {
                    hit = true
                    spawnBurst(sh.x, sh.y, 0xFFCBD5E1.toInt(), 5, 110f)
                    break
                }
            }
            if (!hit && sh.fromPlayer) {
                for (e in level.enemies) {
                    if (!e.dead && Physics.circleIntersectsRect(sh.x, sh.y, sh.radius, e.hitbox)) {
                        val didHit = e.takeDamage(sh.damage, sh.x, fromShuriken = true)
                        audioManager.play(if (didHit && e.dead) "enemy_die" else "hit")
                        spawnBurst(
                            sh.x, sh.y,
                            if (didHit) 0xFFE63946.toInt() else 0xFF60A5FA.toInt(),
                            if (didHit) 10 else 6,
                            180f
                        )
                        if (!didHit) {
                            floatingTexts.add(FloatingText(e.x + e.width * 0.5f, e.y - 12f, "BLOCKED", 0xFF60A5FA.toInt()))
                        } else if (e.dead) {
                            saveManager.coins += if (e.type == EnemyType.ONI_BOSS) 100 else 15
                        }
                        hit = true
                        break
                    }
                }
            }
            if (hit || !sh.active) shIt.remove()
        }

        // Update Boss Shadow Waves
        val swIt = shadowWaves.iterator()
        while (swIt.hasNext()) {
            val sw = swIt.next()
            sw.update(dt)
            if (!player.dead && Physics.circleIntersectsRect(sw.x, sw.y, sw.radius * 0.85f, player.hitbox)) {
                damagePlayer(1, sw.x)
                sw.active = false
            }
            if (!sw.active) swIt.remove()
        }

        // Update VFX lists
        afterimages.removeAll { it.update(dt); it.alpha <= 0f }
        slashArcs.removeAll { it.update(dt); it.life <= 0f }
        particles.removeAll { it.update(dt); it.life <= 0f }
        floatingTexts.removeAll { it.update(dt); it.life <= 0f }

        // Ambient floating campfire embers & petals
        emberTimer -= dt
        if (emberTimer <= 0f) {
            emberTimer = 0.22f
            val viewW = screenW / viewScale
            particles.add(
                Particle(
                    x = camX + Random.nextFloat() * viewW,
                    y = 20f + Random.nextFloat() * 520f,
                    vx = -25f + Random.nextFloat() * 50f,
                    vy = -25f - Random.nextFloat() * 35f,
                    size = 2.5f + Random.nextFloat() * 2.5f,
                    color = if (level.isBossLevel) 0xFF7DD3FC.toInt() else 0xFFFFB7C5.toInt(),
                    life = 2.4f,
                    maxLife = 2.4f,
                    gravity = 12f
                )
            )
        }

        // Smooth camera follow with look-ahead
        val viewW = screenW / viewScale
        val targetCamX = (player.x + player.facing * 125f - viewW * 0.42f)
            .coerceIn(0f, (level.worldWidth - viewW).coerceAtLeast(0f))
        camX += (targetCamX - camX) * (7.5f * dt).coerceIn(0f, 1f)
        camY = 0f

        if (shakeIntensity > 0f) {
            shakeIntensity = (shakeIntensity - dt * 36f).coerceAtLeast(0f)
        }

        // Check level clear / boss victory
        if (level.isBossLevel) {
            if (!bossAlive) {
                completeLevel(isVictory = true)
            }
        } else if (abs(player.x + player.width * 0.5f - level.goalX) < 68f &&
            abs(player.y + player.height - level.goalY) < 95f
        ) {
            completeLevel(isVictory = false)
        }

        // Transition to Game Over if player died
        if (player.dead && mode == GameMode.PLAYING) {
            mode = GameMode.GAME_OVER
        }
    }

    private fun damagePlayer(amount: Int, fromX: Float): Boolean {
        val took = player.takeDamage(amount, fromX)
        if (took) {
            audioManager.play("player_hurt")
            shakeIntensity = maxOf(shakeIntensity, 14f)
            hitStopTimer = 0.04f
            spawnBurst(player.x + player.width * 0.5f, player.y + player.height * 0.5f, 0xFFE63946.toInt(), 16, 260f)
        }
        return took
    }

    private fun completeLevel(isVictory: Boolean) {
        saveManager.recordLevelComplete(currentLevelIndex, scrollFlags)
        saveManager.coins += if (isVictory) 120 else 50
        audioManager.play("level_clear")
        input.resetHeld()
        mode = if (isVictory) GameMode.VICTORY else GameMode.LEVEL_COMPLETE
    }

    private fun spawnBurst(x: Float, y: Float, color: Int, count: Int, speed: Float) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
            val spd = speed * (0.35f + Random.nextFloat() * 0.75f)
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = kotlin.math.cos(angle) * spd,
                    vy = kotlin.math.sin(angle) * spd - 60f,
                    size = 3.5f + Random.nextFloat() * 4f,
                    color = color,
                    life = 0.28f + Random.nextFloat() * 0.34f,
                    maxLife = 0.62f,
                    gravity = 480f
                )
            )
        }
    }

    fun render(canvas: Canvas) {
        when (mode) {
            GameMode.MENU, GameMode.LEVEL_SELECT, GameMode.UPGRADES -> {
                gameRenderer.drawMenuBackdrop(canvas, screenW, screenH, worldTime)
                when (mode) {
                    GameMode.MENU -> uiRenderer.drawMainMenu(canvas, screenW, screenH, saveManager.coins, audioManager.muted)
                    GameMode.LEVEL_SELECT -> uiRenderer.drawLevelSelect(canvas, screenW, screenH, saveManager)
                    GameMode.UPGRADES -> uiRenderer.drawUpgrades(canvas, screenW, screenH, saveManager)
                    else -> {}
                }
            }

            GameMode.PLAYING, GameMode.PAUSED, GameMode.LEVEL_COMPLETE, GameMode.GAME_OVER, GameMode.VICTORY -> {
                val sx = if (shakeIntensity > 0.2f) (Random.nextFloat() - 0.5f) * shakeIntensity * 1.4f else 0f
                val sy = if (shakeIntensity > 0.2f) (Random.nextFloat() - 0.5f) * shakeIntensity * 1.4f else 0f

                gameRenderer.drawWorld(
                    canvas = canvas,
                    level = level,
                    player = player,
                    afterimages = afterimages,
                    shurikens = shurikens,
                    shadowWaves = shadowWaves,
                    slashArcs = slashArcs,
                    particles = particles,
                    floatingTexts = floatingTexts,
                    camX = camX + sx,
                    camY = camY + sy,
                    scale = viewScale,
                    screenW = screenW,
                    screenH = screenH,
                    worldTime = worldTime
                )

                val scrollsFound = scrollFlags.count { it }
                val boss = if (level.isBossLevel) level.enemies.firstOrNull { it.type == EnemyType.ONI_BOSS } else null

                if (mode == GameMode.PLAYING) {
                    uiRenderer.drawHUD(
                        canvas, screenW, screenH, player, input,
                        scrollsFound, saveManager.coins, audioManager.muted, boss
                    )
                } else if (mode == GameMode.PAUSED) {
                    uiRenderer.drawPauseOverlay(canvas, screenW, screenH)
                } else if (mode == GameMode.LEVEL_COMPLETE || mode == GameMode.VICTORY) {
                    uiRenderer.drawLevelCompleteOverlay(
                        canvas, screenW, screenH,
                        level.name,
                        scrollsFound,
                        hasNext = currentLevelIndex < GameCatalog.levels.lastIndex,
                        isVictory = mode == GameMode.VICTORY
                    )
                } else if (mode == GameMode.GAME_OVER) {
                    uiRenderer.drawGameOverOverlay(canvas, screenW, screenH)
                }
            }
        }
    }

    fun release() {
        audioManager.release()
    }
}
