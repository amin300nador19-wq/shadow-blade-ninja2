package com.shadowblade.ninja.entities

import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin

enum class PlatformStyle {
    STONE,
    WOOD_BRIDGE,
    CLIFF,
    FLOATING,
    MOVING
}

class Platform(
    var x: Float,
    var y: Float,
    val w: Float,
    val h: Float,
    val style: PlatformStyle = PlatformStyle.CLIFF,
    val oneWay: Boolean = false
) {
    val rect = RectF(x, y, x + w, y + h)
    var dx = 0f
    var dy = 0f

    fun syncRect() {
        rect.set(x, y, x + w, y + h)
    }
}

class MovingPlatform(
    startX: Float,
    startY: Float,
    w: Float,
    h: Float,
    private val endX: Float,
    private val endY: Float,
    private val speed: Float = 130f,
    private var phase: Float = 0f
) {
    val platform = Platform(startX, startY, w, h, PlatformStyle.MOVING, oneWay = false)
    private val originX = startX
    private val originY = startY
    private val travelDist = kotlin.math.hypot(endX - startX, endY - startY).coerceAtLeast(1f)
    var gearAngle = 0f

    fun update(dt: Float) {
        val prevX = platform.x
        val prevY = platform.y
        phase += (speed / travelDist) * dt
        val t = (sin(phase) * 0.5f + 0.5f)
        platform.x = originX + (endX - originX) * t
        platform.y = originY + (endY - originY) * t
        platform.dx = platform.x - prevX
        platform.dy = platform.y - prevY
        platform.syncRect()
        gearAngle += (platform.dx + platform.dy) * 0.08f + dt * 2.5f
    }
}

enum class SpikeOrientation {
    UP,
    DOWN
}

class SpikeTrap(
    val x: Float,
    val baseY: Float,
    val w: Float,
    val maxHeight: Float = 36f,
    val orientation: SpikeOrientation = SpikeOrientation.UP,
    val retracting: Boolean = false,
    private val cycleSpeed: Float = 1.9f,
    private var phaseOffset: Float = 0f
) {
    var extended = 1f // 0 = retracted, 1 = fully out
    val hitbox = RectF()

    init {
        update(0f)
    }

    fun update(dt: Float) {
        if (retracting) {
            phaseOffset += dt * cycleSpeed
            val s = sin(phaseOffset)
            extended = when {
                s > 0.35f -> 1f
                s < -0.2f -> 0.08f
                else -> ((s + 0.2f) / 0.55f).coerceIn(0.08f, 1f)
            }
        } else {
            extended = 1f
        }
        val h = maxHeight * extended
        if (orientation == SpikeOrientation.UP) {
            hitbox.set(x + 6f, baseY - h + 6f, x + w - 6f, baseY)
        } else {
            hitbox.set(x + 6f, baseY, x + w - 6f, baseY + h - 6f)
        }
    }

    fun isDangerous(): Boolean = extended > 0.42f
}

class SpinningSaw(
    private val centerX: Float,
    private val centerY: Float,
    val radius: Float,
    private val moveAmpX: Float = 0f,
    private val moveAmpY: Float = 0f,
    private val moveSpeed: Float = 1.8f,
    private var movePhase: Float = 0f,
    private val spinSpeed: Float = 7.5f
) {
    var x = centerX
    var y = centerY
    var angle = 0f

    fun update(dt: Float) {
        angle += spinSpeed * dt
        if (moveAmpX != 0f || moveAmpY != 0f) {
            movePhase += moveSpeed * dt
            x = centerX + sin(movePhase) * moveAmpX
            y = centerY + cos(movePhase) * moveAmpY
        }
    }
}

class Boulder(
    val triggerX: Float,
    val startX: Float,
    val startY: Float,
    val radius: Float,
    val maxSpeed: Float = 365f,
    val endX: Float
) {
    var x = startX
    var y = startY
    var vx = 0f
    var vy = 0f
    var angle = 0f
    var active = false
    var finished = false
    var rumbleTimer = 0f

    fun reset() {
        x = startX
        y = startY
        vx = 0f
        vy = 0f
        angle = 0f
        active = false
        finished = false
        rumbleTimer = 0f
    }

    fun update(dt: Float, playerX: Float, platforms: List<Platform>, onRumble: () -> Unit) {
        if (finished) return
        if (!active && playerX >= triggerX) {
            active = true
            vx = 210f
            onRumble()
        }
        if (!active) return

        vx = (vx + 185f * dt).coerceAtMost(maxSpeed)
        vy += 1700f * dt
        x += vx * dt
        y += vy * dt
        angle += (vx / radius) * dt

        // Keep boulder rolling along platform surfaces
        for (p in platforms) {
            if (p.oneWay) continue
            if (x + radius * 0.5f > p.x && x - radius * 0.5f < p.x + p.w) {
                if (y + radius >= p.y && y - radius < p.y && vy >= 0f) {
                    y = p.y - radius
                    vy = 0f
                }
            }
        }

        rumbleTimer -= dt
        if (rumbleTimer <= 0f) {
            rumbleTimer = 0.52f
            onRumble()
        }

        if (x >= endX) {
            finished = true
            active = false
        }
    }
}

class Checkpoint(
    val x: Float,
    val y: Float,
    var activated: Boolean = false
) {
    val hitbox = RectF(x - 36f, y - 110f, x + 36f, y)
    var flameTimer = 0f
}

class GoldenScroll(
    val id: Int,
    val x: Float,
    val baseY: Float,
    var collected: Boolean = false
) {
    var y = baseY
    var bobPhase = id * 1.4f
    val hitbox = RectF()

    init {
        sync()
    }

    fun update(dt: Float) {
        bobPhase += dt * 3.2f
        y = baseY + sin(bobPhase) * 8f
        sync()
    }

    private fun sync() {
        hitbox.set(x - 20f, y - 24f, x + 20f, y + 24f)
    }
}

class Coin(
    val x: Float,
    val baseY: Float,
    val value: Int = 5,
    var collected: Boolean = false
) {
    var y = baseY
    var phase = (x * 0.03f)
    val hitbox = RectF()

    init {
        sync()
    }

    fun update(dt: Float) {
        phase += dt * 4f
        y = baseY + sin(phase) * 5f
        sync()
    }

    private fun sync() {
        hitbox.set(x - 14f, y - 14f, x + 14f, y + 14f)
    }
}

class Shuriken(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val damage: Int,
    val fromPlayer: Boolean = true,
    var life: Float = 1.6f
) {
    var angle = 0f
    var active = true
    val radius = 12f

    fun update(dt: Float) {
        x += vx * dt
        y += vy * dt
        angle += (if (vx >= 0) 22f else -22f) * dt
        life -= dt
        if (life <= 0f) active = false
    }
}

class ShadowWave(
    var x: Float,
    var y: Float,
    val vx: Float,
    val radius: Float = 26f,
    var life: Float = 2.6f
) {
    var active = true
    var phase = 0f

    fun update(dt: Float) {
        x += vx * dt
        phase += dt * 10f
        life -= dt
        if (life <= 0f) active = false
    }
}

class Afterimage(
    val x: Float,
    val y: Float,
    val facing: Int,
    val color: Int,
    var alpha: Float = 0.72f,
    val width: Float = 36f,
    val height: Float = 66f
) {
    fun update(dt: Float) {
        alpha -= dt * 3.1f
    }
}

class SlashArc(
    val x: Float,
    val y: Float,
    val facing: Int,
    val radius: Float,
    val color: Int,
    var life: Float = 0.2f,
    val maxLife: Float = 0.2f,
    val sweepStart: Float = -65f,
    val sweepAngle: Float = 140f
) {
    fun update(dt: Float) {
        life -= dt
    }
}

class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    val color: Int,
    var life: Float,
    val maxLife: Float,
    val gravity: Float = 600f,
    val additiveGlow: Boolean = false
) {
    fun update(dt: Float) {
        x += vx * dt
        y += vy * dt
        vy += gravity * dt
        life -= dt
    }
}

class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    val color: Int,
    var life: Float = 0.9f
) {
    fun update(dt: Float) {
        y -= 48f * dt
        life -= dt
    }
}

enum class PropType {
    TORII_GATE,
    CHERRY_TREE,
    BAMBOO_CLUSTER,
    LANTERN,
    CAMPFIRE,
    HANGING_VINE,
    SIGNPOST,
    SHINTO_SHRINE
}

class SceneryProp(
    val type: PropType,
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val flip: Boolean = false
)
