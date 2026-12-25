package com.shadowblade.ninja.entities

import android.graphics.RectF
import com.shadowblade.ninja.core.BossAttackType
import com.shadowblade.ninja.core.EnemyState
import com.shadowblade.ninja.core.EnemyType
import com.shadowblade.ninja.physics.Physics
import kotlin.math.abs

class Enemy(
    val id: Int,
    val type: EnemyType,
    startX: Float,
    startY: Float,
    val patrolMinX: Float,
    val patrolMaxX: Float
) {
    val width: Float = when (type) {
        EnemyType.SPEAR_GUARD -> 36f
        EnemyType.SWORD_SAMURAI -> 42f
        EnemyType.SHIELD_SOLDIER -> 46f
        EnemyType.ONI_BOSS -> 92f
    }
    val height: Float = when (type) {
        EnemyType.SPEAR_GUARD -> 68f
        EnemyType.SWORD_SAMURAI -> 74f
        EnemyType.SHIELD_SOLDIER -> 72f
        EnemyType.ONI_BOSS -> 136f
    }
    val maxHealth: Int = when (type) {
        EnemyType.SPEAR_GUARD -> 2
        EnemyType.SWORD_SAMURAI -> 3
        EnemyType.SHIELD_SOLDIER -> 4
        EnemyType.ONI_BOSS -> 18
    }

    var x = startX
    var y = startY
    var vx = 0f
    var vy = 0f
    var facing = -1
    var health = maxHealth
    var state = EnemyState.PATROL
    var stateTimer = 0f
    var animTime = 0f
    var hitFlashTimer = 0f
    var attackCooldown = 0.8f
    var onGround = false
    var dead = false

    // Boss-specific state
    var bossPhase = 1
    var bossAttack = BossAttackType.NONE
    var bossAttackCount = 0
    var bossAuraPulse = 0f
    var bossRoaredPhase2 = false
    var hasDealtAttackDamage = false

    val hitbox = RectF()
    val attackBox = RectF()

    init {
        syncHitbox()
    }

    fun syncHitbox() {
        hitbox.set(x, y, x + width, y + height)
    }

    fun update(
        dt: Float,
        player: Player,
        platforms: List<Platform>,
        onEnemyAttackSlash: (Float, Float, Int, Float, Int) -> Unit,
        onBossShockwave: (Float, Float, Float) -> Unit,
        onBossPhase2Roar: () -> Unit
    ) {
        animTime += dt
        if (hitFlashTimer > 0f) hitFlashTimer = (hitFlashTimer - dt).coerceAtLeast(0f)
        if (attackCooldown > 0f) attackCooldown = (attackCooldown - dt).coerceAtLeast(0f)

        if (dead) {
            state = EnemyState.DEAD
            return
        }

        if (type == EnemyType.ONI_BOSS) {
            updateBoss(dt, player, platforms, onEnemyAttackSlash, onBossShockwave, onBossPhase2Roar)
            return
        }

        val cx = x + width * 0.5f
        val pcx = player.x + player.width * 0.5f
        val pcy = player.y + player.height * 0.5f
        val dx = pcx - cx
        val dy = pcy - (y + height * 0.5f)
        val dist = abs(dx)
        val canSeePlayer = !player.dead && !player.isStealth && dist < 390f && abs(dy) < 150f

        when (state) {
            EnemyState.PATROL -> {
                attackBox.setEmpty()
                val speed = when (type) {
                    EnemyType.SPEAR_GUARD -> 95f
                    EnemyType.SWORD_SAMURAI -> 115f
                    EnemyType.SHIELD_SOLDIER -> 70f
                    EnemyType.ONI_BOSS -> 0f
                }
                vx = facing * speed
                if (x <= patrolMinX) facing = 1
                if (x + width >= patrolMaxX) facing = -1
                if (canSeePlayer) {
                    state = EnemyState.ALERT
                    facing = if (dx >= 0) 1 else -1
                }
            }

            EnemyState.ALERT -> {
                attackBox.setEmpty()
                if (!canSeePlayer) {
                    state = EnemyState.PATROL
                } else {
                    facing = if (dx >= 0) 1 else -1
                    val attackRange = when (type) {
                        EnemyType.SPEAR_GUARD -> 125f
                        EnemyType.SWORD_SAMURAI -> 105f
                        EnemyType.SHIELD_SOLDIER -> 86f
                        EnemyType.ONI_BOSS -> 160f
                    }
                    val chaseSpeed = when (type) {
                        EnemyType.SPEAR_GUARD -> 145f
                        EnemyType.SWORD_SAMURAI -> 178f
                        EnemyType.SHIELD_SOLDIER -> 102f
                        EnemyType.ONI_BOSS -> 0f
                    }
                    if (dist <= attackRange && attackCooldown <= 0f) {
                        state = EnemyState.WINDUP
                        stateTimer = when (type) {
                            EnemyType.SPEAR_GUARD -> 0.42f
                            EnemyType.SWORD_SAMURAI -> 0.36f
                            EnemyType.SHIELD_SOLDIER -> 0.50f
                            EnemyType.ONI_BOSS -> 0.5f
                        }
                        hasDealtAttackDamage = false
                        vx = 0f
                    } else if (dist > attackRange * 0.72f) {
                        val nextX = x + facing * chaseSpeed * dt
                        vx = if (nextX >= patrolMinX - 30f && nextX + width <= patrolMaxX + 30f) {
                            facing * chaseSpeed
                        } else 0f
                    } else {
                        vx = 0f
                    }
                }
            }

            EnemyState.WINDUP -> {
                vx = 0f
                stateTimer -= dt
                if (stateTimer <= 0f) {
                    state = EnemyState.ATTACK
                    stateTimer = 0.22f
                    val reach = when (type) {
                        EnemyType.SPEAR_GUARD -> 92f
                        EnemyType.SWORD_SAMURAI -> 78f
                        EnemyType.SHIELD_SOLDIER -> 56f
                        EnemyType.ONI_BOSS -> 130f
                    }
                    val sx = if (facing > 0) x + width else x - reach
                    attackBox.set(sx, y + 8f, sx + reach, y + height - 6f)
                    onEnemyAttackSlash(
                        x + width * 0.5f + facing * 34f,
                        y + height * 0.45f,
                        facing,
                        reach * 0.85f,
                        if (type == EnemyType.SWORD_SAMURAI) 0xFFFF5964.toInt() else 0xFFFFB703.toInt()
                    )
                    if (type == EnemyType.SWORD_SAMURAI) {
                        vx = facing * 210f
                    }
                }
            }

            EnemyState.ATTACK -> {
                stateTimer -= dt
                val reach = when (type) {
                    EnemyType.SPEAR_GUARD -> 92f
                    EnemyType.SWORD_SAMURAI -> 78f
                    EnemyType.SHIELD_SOLDIER -> 56f
                    EnemyType.ONI_BOSS -> 130f
                }
                val sx = if (facing > 0) x + width else x - reach
                attackBox.set(sx, y + 8f, sx + reach, y + height - 6f)
                if (stateTimer <= 0f) {
                    attackBox.setEmpty()
                    state = EnemyState.RECOVER
                    stateTimer = 0.45f
                    attackCooldown = 0.95f
                    vx = 0f
                }
            }

            EnemyState.RECOVER, EnemyState.HURT, EnemyState.STUNNED -> {
                attackBox.setEmpty()
                vx *= 0.85f
                stateTimer -= dt
                if (stateTimer <= 0f) {
                    state = if (canSeePlayer) EnemyState.ALERT else EnemyState.PATROL
                }
            }

            EnemyState.DEAD -> {}
        }

        applyPhysics(dt, platforms)
    }

    private fun updateBoss(
        dt: Float,
        player: Player,
        platforms: List<Platform>,
        onEnemyAttackSlash: (Float, Float, Int, Float, Int) -> Unit,
        onBossShockwave: (Float, Float, Float) -> Unit,
        onBossPhase2Roar: () -> Unit
    ) {
        bossAuraPulse += dt * (if (bossPhase == 2) 7.5f else 4.2f)

        // Transition to Phase 2 at <= 50% HP
        if (bossPhase == 1 && health <= maxHealth / 2 && !bossRoaredPhase2) {
            bossPhase = 2
            bossRoaredPhase2 = true
            state = EnemyState.WINDUP
            bossAttack = BossAttackType.SHADOW_WAVE
            stateTimer = 0.65f
            vx = 0f
            onBossPhase2Roar()
        }

        val cx = x + width * 0.5f
        val pcx = player.x + player.width * 0.5f
        val dx = pcx - cx
        val dist = abs(dx)

        when (state) {
            EnemyState.PATROL, EnemyState.ALERT -> {
                attackBox.setEmpty()
                facing = if (dx >= 0) 1 else -1
                val moveSpeed = if (bossPhase == 2) 195f else 135f

                if (attackCooldown <= 0f && !player.dead) {
                    // Cycle telegraphed boss attacks
                    bossAttackCount++
                    bossAttack = when {
                        bossPhase == 2 && bossAttackCount % 3 == 0 -> BossAttackType.SHADOW_WAVE
                        dist < 220f && bossAttackCount % 2 == 1 -> BossAttackType.SWEEP_SLASH
                        dist >= 220f && bossAttackCount % 2 == 0 -> BossAttackType.JUMP_SLAM
                        else -> BossAttackType.DASH_CHARGE
                    }
                    state = EnemyState.WINDUP
                    hasDealtAttackDamage = false
                    vx = 0f
                    stateTimer = when (bossAttack) {
                        BossAttackType.SWEEP_SLASH -> if (bossPhase == 2) 0.45f else 0.62f
                        BossAttackType.DASH_CHARGE -> if (bossPhase == 2) 0.52f else 0.72f
                        BossAttackType.JUMP_SLAM -> 0.45f
                        BossAttackType.SHADOW_WAVE -> 0.58f
                        BossAttackType.NONE -> 0.4f
                    }
                } else {
                    vx = if (dist > 140f) facing * moveSpeed else 0f
                }
            }

            EnemyState.WINDUP -> {
                vx = 0f
                stateTimer -= dt
                if (stateTimer <= 0f) {
                    state = EnemyState.ATTACK
                    when (bossAttack) {
                        BossAttackType.SWEEP_SLASH -> {
                            stateTimer = 0.28f
                            onEnemyAttackSlash(
                                x + width * 0.5f + facing * 64f,
                                y + height * 0.48f,
                                facing,
                                145f,
                                0xFF38BDF8.toInt()
                            )
                        }
                        BossAttackType.DASH_CHARGE -> {
                            stateTimer = 0.46f
                            vx = facing * (if (bossPhase == 2) 760f else 620f)
                            onEnemyAttackSlash(
                                x + width * 0.5f + facing * 45f,
                                y + height * 0.5f,
                                facing,
                                115f,
                                0xFF60A5FA.toInt()
                            )
                        }
                        BossAttackType.JUMP_SLAM -> {
                            stateTimer = 0.85f
                            vy = -880f
                            vx = facing * 340f
                        }
                        BossAttackType.SHADOW_WAVE -> {
                            stateTimer = 0.35f
                            val waveSpeed = if (bossPhase == 2) 560f else 440f
                            onBossShockwave(x + width * 0.5f + facing * 44f, y + height - 30f, facing * waveSpeed)
                            if (bossPhase == 2) {
                                onBossShockwave(x + width * 0.5f - facing * 44f, y + height - 30f, -facing * waveSpeed * 0.85f)
                            }
                        }
                        BossAttackType.NONE -> stateTimer = 0.2f
                    }
                }
            }

            EnemyState.ATTACK -> {
                stateTimer -= dt
                when (bossAttack) {
                    BossAttackType.SWEEP_SLASH -> {
                        val reach = 148f
                        val sx = if (facing > 0) x + width - 10f else x - reach + 10f
                        attackBox.set(sx, y + 6f, sx + reach, y + height)
                    }
                    BossAttackType.DASH_CHARGE -> {
                        attackBox.set(x - 16f, y + 10f, x + width + 16f, y + height)
                    }
                    BossAttackType.JUMP_SLAM -> {
                        if (onGround && vy >= 0f && stateTimer < 0.55f) {
                            onBossShockwave(x + width * 0.5f + 42f, y + height - 26f, 470f)
                            onBossShockwave(x + width * 0.5f - 42f, y + height - 26f, -470f)
                            stateTimer = 0f
                        }
                        attackBox.set(x - 20f, y + height - 48f, x + width + 20f, y + height)
                    }
                    else -> attackBox.setEmpty()
                }
                if (stateTimer <= 0f) {
                    attackBox.setEmpty()
                    vx = 0f
                    state = EnemyState.RECOVER
                    stateTimer = if (bossPhase == 2) 0.42f else 0.72f
                    attackCooldown = if (bossPhase == 2) 0.65f else 1.05f
                }
            }

            EnemyState.RECOVER, EnemyState.HURT, EnemyState.STUNNED -> {
                attackBox.setEmpty()
                vx *= 0.84f
                stateTimer -= dt
                if (stateTimer <= 0f) {
                    state = EnemyState.ALERT
                }
            }

            EnemyState.DEAD -> {}
        }

        applyPhysics(dt, platforms)
        x = Physics.clamp(x, patrolMinX, patrolMaxX - width)
        syncHitbox()
    }

    private fun applyPhysics(dt: Float, platforms: List<Platform>) {
        vy = (vy + Physics.GRAVITY * dt).coerceAtMost(Physics.MAX_FALL_SPEED)
        x += vx * dt
        y += vy * dt
        onGround = false

        for (p in platforms) {
            if (p.oneWay) continue
            if (Physics.aabbOverlap(x, y, width, height, p.x, p.y, p.w, p.h)) {
                if (vy > 0f && y + height - vy * dt <= p.y + 18f) {
                    y = p.y - height
                    vy = 0f
                    onGround = true
                } else if (vx > 0f) {
                    x = p.x - width
                    vx = 0f
                    facing = -1
                } else if (vx < 0f) {
                    x = p.x + p.w
                    vx = 0f
                    facing = 1
                }
            }
        }
        syncHitbox()
    }

    fun takeDamage(amount: Int, fromX: Float, fromShuriken: Boolean): Boolean {
        if (dead) return false
        // Shield soldier blocks frontal shurikens!
        if (type == EnemyType.SHIELD_SOLDIER && fromShuriken) {
            val hitFromFront = (facing > 0 && fromX > x + width * 0.5f) ||
                    (facing < 0 && fromX < x + width * 0.5f)
            if (hitFromFront) {
                hitFlashTimer = 0.09f
                return false
            }
        }

        health -= amount
        hitFlashTimer = 0.16f
        if (health <= 0) {
            health = 0
            dead = true
            state = EnemyState.DEAD
            attackBox.setEmpty()
            return true
        }
        if (type != EnemyType.ONI_BOSS) {
            val pushDir = if (x + width * 0.5f >= fromX) 1f else -1f
            vx = pushDir * 170f
            if (state != EnemyState.ATTACK) {
                state = EnemyState.HURT
                stateTimer = 0.16f
            }
        }
        return true
    }
}
