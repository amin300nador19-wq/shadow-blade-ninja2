package com.shadowblade.ninja.entities

import android.graphics.PointF
import android.graphics.RectF
import com.shadowblade.ninja.core.InputState
import com.shadowblade.ninja.core.PlayerAnimState
import com.shadowblade.ninja.physics.Physics
import kotlin.math.abs

class Player(startX: Float, startY: Float, var maxHealth: Int = 3) {
    val width = 34f
    val height = 66f

    var x = startX
    var y = startY
    var vx = 0f
    var vy = 0f
    var facing = 1 // 1 right, -1 left

    var health = maxHealth
    var animState = PlayerAnimState.IDLE
    var animTime = 0f

    // Platforming state
    var onGround = false
    var onWall = 0 // -1 left wall, 1 right wall
    var jumpsUsed = 0
    var coyoteTimer = 0f
    var jumpBufferTimer = 0f

    // Dash-Slash state
    var isDashing = false
    var dashTimer = 0f
    var dashCooldown = 0f
    var dashMaxCooldown = 1.15f
    private var afterimageTimer = 0f
    val dashHitEnemyIds = mutableSetOf<Int>()

    // Shuriken state
    var shurikenCooldown = 0f
    val shurikenMaxCooldown = 0.34f
    var throwAnimTimer = 0f

    // Stealth / Disguise smoke cloak
    var isStealth = false
    var stealthTimer = 0f
    var stealthCooldown = 0f
    val stealthDuration = 3.0f
    val stealthMaxCooldown = 6.5f

    // Hurt / Invulnerability
    var invulnTimer = 0f
    var hurtTimer = 0f
    var dead = false

    // Scarf trail points (world space)
    val scarf = Array(8) { PointF(x, y + 18f) }

    val hitbox = RectF()
    val slashBox = RectF()

    init {
        syncHitbox()
    }

    fun respawnAt(rx: Float, ry: Float, fullHeal: Boolean = false) {
        x = rx
        y = ry
        vx = 0f
        vy = 0f
        dead = false
        isDashing = false
        dashTimer = 0f
        isStealth = false
        stealthTimer = 0f
        invulnTimer = 1.2f
        hurtTimer = 0f
        jumpsUsed = 0
        coyoteTimer = 0f
        jumpBufferTimer = 0f
        if (fullHeal) health = maxHealth
        for (p in scarf) {
            p.set(rx, ry + 18f)
        }
        syncHitbox()
    }

    fun syncHitbox() {
        hitbox.set(x, y, x + width, y + height)
    }

    fun update(
        dt: Float,
        input: InputState,
        platforms: List<Platform>,
        onJump: (Boolean) -> Unit,
        onDash: () -> Unit,
        onThrowShuriken: (Float, Float, Int) -> Unit,
        onStealth: () -> Unit,
        spawnAfterimage: (Afterimage) -> Unit
    ) {
        animTime += dt
        if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
        if (dashCooldown > 0f) dashCooldown = (dashCooldown - dt).coerceAtLeast(0f)
        if (shurikenCooldown > 0f) shurikenCooldown = (shurikenCooldown - dt).coerceAtLeast(0f)
        if (stealthCooldown > 0f) stealthCooldown = (stealthCooldown - dt).coerceAtLeast(0f)
        if (throwAnimTimer > 0f) throwAnimTimer = (throwAnimTimer - dt).coerceAtLeast(0f)

        if (stealthTimer > 0f) {
            stealthTimer -= dt
            if (stealthTimer <= 0f) {
                isStealth = false
            }
        }

        if (dead) {
            animState = PlayerAnimState.DEAD
            vy = (vy + Physics.GRAVITY * dt).coerceAtMost(Physics.MAX_FALL_SPEED)
            y += vy * dt
            syncHitbox()
            updateScarf(dt)
            return
        }

        // Jump buffer
        if (input.jumpJustPressed) {
            jumpBufferTimer = Physics.JUMP_BUFFER_TIME
        } else if (jumpBufferTimer > 0f) {
            jumpBufferTimer -= dt
        }

        // Trigger Stealth cloak
        if (input.stealthJustPressed && stealthCooldown <= 0f && !isStealth) {
            isStealth = true
            stealthTimer = stealthDuration
            stealthCooldown = stealthMaxCooldown
            onStealth()
        }

        // Trigger Dash-Slash
        if (input.dashJustPressed && dashCooldown <= 0f && !isDashing) {
            isDashing = true
            isStealth = false
            stealthTimer = 0f
            dashTimer = 0.21f
            dashCooldown = dashMaxCooldown
            dashHitEnemyIds.clear()
            if (input.leftHeld) facing = -1
            else if (input.rightHeld) facing = 1
            vx = facing * 940f
            vy = 0f
            hurtTimer = 0f
            onDash()
        }

        // Trigger Shuriken throw
        if (input.shurikenJustPressed && shurikenCooldown <= 0f && !isDashing) {
            shurikenCooldown = shurikenMaxCooldown
            throwAnimTimer = 0.16f
            isStealth = false
            stealthTimer = 0f
            if (input.leftHeld) facing = -1
            else if (input.rightHeld) facing = 1
            val sx = if (facing > 0) x + width + 4f else x - 4f
            val sy = y + height * 0.36f
            onThrowShuriken(sx, sy, facing)
        }

        if (isDashing) {
            dashTimer -= dt
            afterimageTimer -= dt
            if (afterimageTimer <= 0f) {
                afterimageTimer = 0.032f
                spawnAfterimage(
                    Afterimage(
                        x = x,
                        y = y,
                        facing = facing,
                        color = 0xFF3BE8D0.toInt(),
                        alpha = 0.72f
                    )
                )
            }
            vx = facing * 940f
            vy = 0f
            if (dashTimer <= 0f) {
                isDashing = false
                vx *= 0.38f
            }
        } else if (hurtTimer > 0f) {
            hurtTimer -= dt
            vy = (vy + Physics.GRAVITY * dt).coerceAtMost(Physics.MAX_FALL_SPEED)
        } else {
            // Horizontal movement
            val targetVx = when {
                input.leftHeld && !input.rightHeld -> -385f
                input.rightHeld && !input.leftHeld -> 385f
                else -> 0f
            }
            val accel = if (onGround) 2800f else 1950f
            vx = moveToward(vx, targetVx, accel * dt)
            if (targetVx < -10f) facing = -1
            else if (targetVx > 10f) facing = 1

            // Coyote time
            if (onGround) {
                coyoteTimer = Physics.COYOTE_TIME
                jumpsUsed = 0
            } else if (coyoteTimer > 0f) {
                coyoteTimer -= dt
            }

            // Jump execution (ground/coyote, wall-jump, or double-jump)
            if (jumpBufferTimer > 0f) {
                when {
                    coyoteTimer > 0f -> {
                        vy = -760f
                        onGround = false
                        coyoteTimer = 0f
                        jumpBufferTimer = 0f
                        jumpsUsed = 1
                        onJump(false)
                    }
                    onWall != 0 -> {
                        vy = -740f
                        vx = -onWall * 440f
                        facing = -onWall
                        onWall = 0
                        jumpBufferTimer = 0f
                        jumpsUsed = 1
                        onJump(true)
                    }
                    jumpsUsed < 2 -> {
                        vy = -710f
                        jumpBufferTimer = 0f
                        jumpsUsed = 2
                        onJump(true)
                    }
                }
            }

            // Variable jump height cut
            if (!input.jumpHeld && vy < -260f) {
                vy *= 0.88f
            }

            // Gravity & wall slide
            vy += Physics.GRAVITY * dt
            if (onWall != 0 && vy > Physics.WALL_SLIDE_SPEED &&
                ((onWall < 0 && input.leftHeld) || (onWall > 0 && input.rightHeld))
            ) {
                vy = Physics.WALL_SLIDE_SPEED
            }
            if (vy > Physics.MAX_FALL_SPEED) vy = Physics.MAX_FALL_SPEED
        }

        // Move & resolve collisions X then Y
        val prevBottom = y + height
        x += vx * dt
        onWall = 0
        for (p in platforms) {
            if (p.oneWay) continue
            if (Physics.aabbOverlap(x, y, width, height, p.x, p.y, p.w, p.h)) {
                if (vx > 0f) {
                    x = p.x - width
                    vx = 0f
                    if (!onGround) onWall = 1
                } else if (vx < 0f) {
                    x = p.x + p.w
                    vx = 0f
                    if (!onGround) onWall = -1
                }
            }
        }

        y += vy * dt
        onGround = false
        for (p in platforms) {
            if (p.oneWay) {
                if (vy >= 0f && prevBottom <= p.y + 12f &&
                    x + width > p.x + 2f && x < p.x + p.w - 2f &&
                    y + height >= p.y && y + height <= p.y + 34f
                ) {
                    y = p.y - height
                    vy = 0f
                    onGround = true
                    x += p.dx
                }
            } else {
                if (Physics.aabbOverlap(x, y, width, height, p.x, p.y, p.w, p.h)) {
                    if (vy > 0f) {
                        y = p.y - height
                        vy = 0f
                        onGround = true
                        x += p.dx
                        y += p.dy
                    } else if (vy < 0f) {
                        y = p.y + p.h
                        vy = 0f
                    }
                }
            }
        }

        // Update slash hitbox when dashing
        if (isDashing) {
            if (facing > 0) {
                slashBox.set(x - 10f, y - 6f, x + width + 74f, y + height + 6f)
            } else {
                slashBox.set(x - 74f, y - 6f, x + width + 10f, y + height + 6f)
            }
        } else {
            slashBox.setEmpty()
        }

        // Animation state selection
        animState = when {
            isDashing -> PlayerAnimState.DASH_SLASH
            hurtTimer > 0f -> PlayerAnimState.HURT
            throwAnimTimer > 0f -> PlayerAnimState.THROW
            isStealth && abs(vx) < 20f && onGround -> PlayerAnimState.STEALTH
            !onGround && onWall != 0 && vy > 0f -> PlayerAnimState.WALL_SLIDE
            !onGround && vy < 0f && jumpsUsed >= 2 -> PlayerAnimState.DOUBLE_JUMP
            !onGround && vy < 0f -> PlayerAnimState.JUMP
            !onGround -> PlayerAnimState.FALL
            abs(vx) > 25f -> PlayerAnimState.RUN
            else -> PlayerAnimState.IDLE
        }

        syncHitbox()
        updateScarf(dt)
    }

    fun takeDamage(amount: Int, knockFromX: Float): Boolean {
        if (dead || invulnTimer > 0f || isDashing) return false
        health = (health - amount).coerceAtLeast(0)
        isStealth = false
        stealthTimer = 0f
        invulnTimer = 1.25f
        hurtTimer = 0.28f
        val dir = if (x + width * 0.5f >= knockFromX) 1f else -1f
        vx = dir * 320f
        vy = -380f
        if (health <= 0) {
            dead = true
        }
        return true
    }

    private fun updateScarf(dt: Float) {
        val anchorX = x + width * 0.5f - facing * 5f
        val anchorY = y + 18f
        scarf[0].set(anchorX, anchorY)
        val wave = kotlin.math.sin(animTime * 9f) * 3.5f
        for (i in 1 until scarf.size) {
            val prev = scarf[i - 1]
            val curr = scarf[i]
            val targetX = prev.x - facing * 8.5f - vx * 0.012f
            val targetY = prev.y + 1.4f + wave * (i * 0.18f) - vy * 0.008f
            val follow = (18f * dt).coerceIn(0.18f, 0.85f)
            curr.x += (targetX - curr.x) * follow
            curr.y += (targetY - curr.y) * follow
        }
    }

    private fun moveToward(current: Float, target: Float, maxDelta: Float): Float {
        return when {
            current < target -> (current + maxDelta).coerceAtMost(target)
            current > target -> (current - maxDelta).coerceAtLeast(target)
            else -> current
        }
    }
}
