package com.shadowblade.ninja.physics

import android.graphics.RectF
import kotlin.math.max
import kotlin.math.min

/**
 * Shared physics constants and collision utilities in virtual world units.
 * Virtual viewport is approximately 1280 x 720 world units (scaled cleanly to device).
 */
object Physics {
    const val WORLD_VIEW_H = 720f

    const val GRAVITY = 2150f
    const val MAX_FALL_SPEED = 1150f
    const val WALL_SLIDE_SPEED = 240f

    const val COYOTE_TIME = 0.13f       // Jump forgiveness after leaving edge
    const val JUMP_BUFFER_TIME = 0.14f  // Queue jump slightly before landing

    fun aabbOverlap(a: RectF, b: RectF): Boolean =
        a.left < b.right && a.right > b.left && a.top < b.bottom && a.bottom > b.top

    fun aabbOverlap(
        ax: Float, ay: Float, aw: Float, ah: Float,
        bx: Float, by: Float, bw: Float, bh: Float
    ): Boolean = ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by

    fun circleIntersectsRect(cx: Float, cy: Float, r: Float, rect: RectF): Boolean {
        val closestX = max(rect.left, min(cx, rect.right))
        val closestY = max(rect.top, min(cy, rect.bottom))
        val dx = cx - closestX
        val dy = cy - closestY
        return dx * dx + dy * dy <= r * r
    }

    fun clamp(v: Float, minV: Float, maxV: Float): Float =
        when {
            v < minV -> minV
            v > maxV -> maxV
            else -> v
        }

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}
