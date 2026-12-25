package com.shadowblade.ninja.render

import android.graphics.*
import com.shadowblade.ninja.core.EnemyState
import com.shadowblade.ninja.core.EnemyType
import com.shadowblade.ninja.core.PlayerAnimState
import com.shadowblade.ninja.entities.*
import com.shadowblade.ninja.level.LevelData
import com.shadowblade.ninja.level.SkyTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-polish procedural Japanese silhouette renderer.
 * Every draw method is modular so PNG sprite sheets can be swapped in easily later.
 */
class GameRenderer {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val path = Path()
    private val rect = RectF()
    private var lastTheme: SkyTheme? = null
    private var skyShader: LinearGradient? = null
    private var skyH = 0f

    // Precomputed starfield
    private val stars = Array(65) { i ->
        FloatArray(3) { j ->
            when (j) {
                0 -> ((i * 197 + 43) % 1000) / 1000f
                1 -> ((i * 313 + 71) % 620) / 1000f
                else -> 1.0f + (i % 3) * 0.85f
            }
        }
    }

    fun drawWorld(
        canvas: Canvas,
        level: LevelData,
        player: Player,
        afterimages: List<Afterimage>,
        shurikens: List<Shuriken>,
        shadowWaves: List<ShadowWave>,
        slashArcs: List<SlashArc>,
        particles: List<Particle>,
        floatingTexts: List<FloatingText>,
        camX: Float,
        camY: Float,
        scale: Float,
        screenW: Float,
        screenH: Float,
        worldTime: Float
    ) {
        drawSkyAndParallax(canvas, level.skyTheme, camX, screenW, screenH, worldTime)

        canvas.save()
        canvas.scale(scale, scale)
        canvas.translate(-camX, -camY)

        // Back scenery props
        for (prop in level.props) {
            drawProp(canvas, prop, worldTime)
        }

        // Checkpoints
        for (cp in level.checkpoints) {
            drawCheckpoint(canvas, cp, worldTime)
        }

        // Spikes
        for (s in level.spikes) {
            drawSpikeTrap(canvas, s)
        }

        // Spinning saws
        for (saw in level.saws) {
            drawSpinningSaw(canvas, saw)
        }

        // Moving platforms with rotating gears underneath
        for (mp in level.movingPlatforms) {
            drawMovingPlatform(canvas, mp)
        }

        // Solid & wood platforms
        for (p in level.platforms) {
            drawPlatform(canvas, p)
        }

        // Rolling giant boulders
        for (b in level.boulders) {
            if (!b.finished) drawBoulder(canvas, b)
        }

        // Collectibles
        for (c in level.coins) {
            if (!c.collected) drawCoin(canvas, c, worldTime)
        }
        for (sc in level.scrolls) {
            if (!sc.collected) drawScroll(canvas, sc, worldTime)
        }

        // Afterimages
        for (img in afterimages) {
            drawAfterimage(canvas, img)
        }

        // Enemies & Boss
        for (e in level.enemies) {
            if (!e.dead) {
                if (e.type == EnemyType.ONI_BOSS) {
                    drawOniBoss(canvas, e, worldTime)
                } else {
                    drawEnemy(canvas, e, worldTime)
                }
            }
        }

        // Player ninja
        drawPlayer(canvas, player, worldTime)

        // Projectiles
        for (sh in shurikens) {
            drawShuriken(canvas, sh)
        }
        for (sw in shadowWaves) {
            drawShadowWave(canvas, sw)
        }

        // Slash arcs
        for (arc in slashArcs) {
            drawSlashArc(canvas, arc)
        }

        // Particles
        for (pt in particles) {
            val alpha = ((pt.life / pt.maxLife) * 255f).toInt().coerceIn(0, 255)
            paint.color = (pt.color and 0x00FFFFFF) or (alpha shl 24)
            paint.style = Paint.Style.FILL
            canvas.drawCircle(pt.x, pt.y, pt.size * (pt.life / pt.maxLife).coerceAtLeast(0.25f), paint)
        }

        // Floating text
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 26f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        for (ft in floatingTexts) {
            val alpha = ((ft.life / 0.9f) * 255f).toInt().coerceIn(0, 255)
            paint.color = (ft.color and 0x00FFFFFF) or (alpha shl 24)
            canvas.drawText(ft.text, ft.x, ft.y, paint)
        }

        canvas.restore()
    }

    fun drawMenuBackdrop(
        canvas: Canvas,
        screenW: Float,
        screenH: Float,
        worldTime: Float
    ) {
        drawSkyAndParallax(canvas, SkyTheme.INDIGO_MOON, worldTime * 18f, screenW, screenH, worldTime)

        // Foreground cliff silhouette + torii gate + fluttering cherry blossoms
        val groundY = screenH * 0.80f
        paint.style = Paint.Style.FILL
        paint.color = 0xFF06080F.toInt()
        path.reset()
        path.moveTo(0f, groundY + 15f)
        path.lineTo(screenW * 0.25f, groundY - 12f)
        path.lineTo(screenW * 0.55f, groundY + 6f)
        path.lineTo(screenW * 0.82f, groundY - 22f)
        path.lineTo(screenW, groundY - 8f)
        path.lineTo(screenW, screenH)
        path.lineTo(0f, screenH)
        path.close()
        canvas.drawPath(path, paint)

        // Left Torii silhouette
        canvas.save()
        canvas.translate(screenW * 0.16f, groundY - 4f)
        drawToriiShape(canvas, screenH * 0.0020f, 0xFF0A0E18.toInt(), 0x88E63946.toInt())
        canvas.restore()

        // Drifting cherry petals
        for (i in 0 until 26) {
            val px = ((i * 113f + worldTime * (36f + (i % 4) * 14f)) % (screenW + 60f)) - 30f
            val py = ((i * 79f + worldTime * (22f + (i % 3) * 10f) + sin(worldTime * 2f + i) * 18f) % screenH)
            paint.color = if (i % 2 == 0) 0xAAFFB7C5.toInt() else 0x88FF8FAB.toInt()
            canvas.save()
            canvas.translate(px, py)
            canvas.rotate(worldTime * 60f + i * 35f)
            canvas.drawOval(-6f, -3f, 6f, 3f, paint)
            canvas.restore()
        }
    }

    private fun drawSkyAndParallax(
        canvas: Canvas,
        theme: SkyTheme,
        camX: Float,
        screenW: Float,
        screenH: Float,
        worldTime: Float
    ) {
        if (skyShader == null || lastTheme != theme || skyH != screenH) {
            lastTheme = theme
            skyH = screenH
            skyShader = LinearGradient(
                0f, 0f, 0f, screenH,
                intArrayOf(theme.topColor, theme.midColor, theme.horizonColor),
                floatArrayOf(0f, 0.56f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        paint.shader = skyShader
        paint.style = Paint.Style.FILL
        canvas.drawRect(0f, 0f, screenW, screenH, paint)
        paint.shader = null

        // Twinkling stars
        for (i in stars.indices) {
            val s = stars[i]
            val twinkle = (0.55f + 0.45f * sin(worldTime * 2.2f + i)).coerceIn(0.2f, 1f)
            paint.color = Color.argb((twinkle * 210).toInt(), 240, 246, 255)
            canvas.drawCircle(s[0] * screenW, s[1] * screenH, s[2], paint)
        }

        // Glowing full moon
        val moonX = screenW * 0.72f
        val moonY = screenH * 0.25f
        val moonR = screenH * 0.145f
        paint.color = theme.moonHaloColor
        canvas.drawCircle(moonX, moonY, moonR * 1.95f, paint)
        canvas.drawCircle(moonX, moonY, moonR * 1.42f, paint)
        paint.color = theme.moonColor
        canvas.drawCircle(moonX, moonY, moonR, paint)
        // Subtle moon craters
        paint.color = 0x16000000
        canvas.drawCircle(moonX - moonR * 0.26f, moonY - moonR * 0.18f, moonR * 0.22f, paint)
        canvas.drawCircle(moonX + moonR * 0.24f, moonY + moonR * 0.22f, moonR * 0.16f, paint)

        // Far parallax mountain range
        drawMountainLayer(canvas, screenW, screenH, camX * 0.08f, screenH * 0.62f, screenH * 0.18f, theme.farMountain, 1.0f)

        // Soft drifting mist band 1
        paint.color = theme.fogColor
        val mistY1 = screenH * 0.66f + sin(worldTime * 0.6f) * 8f
        canvas.drawRect(0f, mistY1, screenW, mistY1 + screenH * 0.14f, paint)

        // Mid parallax mountain range with pine silhouettes
        drawMountainLayer(canvas, screenW, screenH, camX * 0.20f, screenH * 0.73f, screenH * 0.15f, theme.midMountain, 1.45f)

        // Soft drifting mist band 2
        paint.color = theme.fogColor
        val mistY2 = screenH * 0.77f + cos(worldTime * 0.8f) * 10f
        canvas.drawRect(0f, mistY2, screenW, screenH, paint)
    }

    private fun drawMountainLayer(
        canvas: Canvas,
        screenW: Float,
        screenH: Float,
        scrollX: Float,
        baseY: Float,
        amp: Float,
        color: Int,
        freq: Float
    ) {
        paint.color = color
        paint.style = Paint.Style.FILL
        path.reset()
        path.moveTo(0f, screenH)
        val step = 64f
        var x = 0f
        while (x <= screenW + step) {
            val wx = (x + scrollX) * 0.0025f * freq
            val y = baseY - (sin(wx) * 0.55f + sin(wx * 2.3f + 1.2f) * 0.30f + cos(wx * 4.1f) * 0.15f) * amp
            path.lineTo(x, y)
            x += step
        }
        path.lineTo(screenW, screenH)
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun drawPlatform(canvas: Canvas, p: Platform) {
        paint.style = Paint.Style.FILL
        when (p.style) {
            PlatformStyle.WOOD_BRIDGE -> {
                paint.color = 0xFF0A0D14.toInt()
                canvas.drawRoundRect(p.rect, 6f, 6f, paint)
                paint.color = 0xFF2B1E1A.toInt()
                canvas.drawRect(p.x + 2f, p.y + 3f, p.x + p.w - 2f, p.y + 10f, paint)
                // Plank lines
                strokePaint.color = 0xFF1A1412.toInt()
                strokePaint.strokeWidth = 2f
                var px = p.x + 28f
                while (px < p.x + p.w - 10f) {
                    canvas.drawLine(px, p.y + 2f, px, p.y + p.h - 2f, strokePaint)
                    px += 32f
                }
            }
            PlatformStyle.FLOATING -> {
                paint.color = 0xFF080C15.toInt()
                canvas.drawRoundRect(p.rect, 10f, 10f, paint)
                // Glowing cyan edge highlight so floating platforms pop cleanly
                paint.color = 0x553BE8D0
                canvas.drawRect(p.x + 8f, p.y + 2f, p.x + p.w - 8f, p.y + 5f, paint)
            }
            PlatformStyle.STONE, PlatformStyle.CLIFF, PlatformStyle.MOVING -> {
                paint.color = 0xFF06080F.toInt()
                canvas.drawRect(p.rect, paint)
                // Crisp moonlit top rim highlight for unmistakable platform readability
                paint.color = 0x44A8C5FF
                canvas.drawRect(p.x, p.y, p.x + p.w, p.y + 5f, paint)
                // Subtle stone edge notch
                strokePaint.color = 0x22FFFFFF
                strokePaint.strokeWidth = 1.5f
                canvas.drawLine(p.x, p.y + 1f, p.x + p.w, p.y + 1f, strokePaint)
            }
        }
    }

    private fun drawMovingPlatform(canvas: Canvas, mp: MovingPlatform) {
        val p = mp.platform
        // Spinning iron gears beneath platform
        drawGear(canvas, p.x + 26f, p.y + p.h + 8f, 16f, mp.gearAngle)
        drawGear(canvas, p.x + p.w - 26f, p.y + p.h + 8f, 16f, -mp.gearAngle)
        // Platform body
        paint.style = Paint.Style.FILL
        paint.color = 0xFF090D16.toInt()
        canvas.drawRoundRect(p.rect, 6f, 6f, paint)
        paint.color = 0x88F59E0B.toInt()
        canvas.drawRect(p.x + 6f, p.y + 2f, p.x + p.w - 6f, p.y + 6f, paint)
    }

    private fun drawGear(canvas: Canvas, cx: Float, cy: Float, r: Float, angle: Float) {
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat())
        paint.color = 0xFF1F2937.toInt()
        paint.style = Paint.Style.FILL
        canvas.drawCircle(0f, 0f, r * 0.78f, paint)
        for (i in 0 until 8) {
            canvas.save()
            canvas.rotate(i * 45f)
            canvas.drawRect(-r * 0.18f, -r, r * 0.18f, -r * 0.55f, paint)
            canvas.restore()
        }
        paint.color = 0xFF9CA3AF.toInt()
        canvas.drawCircle(0f, 0f, r * 0.25f, paint)
        canvas.restore()
    }

    private fun drawSpikeTrap(canvas: Canvas, s: SpikeTrap) {
        val count = (s.w / 24f).toInt().coerceAtLeast(2)
        val spikeW = s.w / count
        val h = s.maxHeight * s.extended
        paint.style = Paint.Style.FILL

        for (i in 0 until count) {
            val sx = s.x + i * spikeW
            path.reset()
            if (s.orientation == SpikeOrientation.UP) {
                path.moveTo(sx + 1f, s.baseY)
                path.lineTo(sx + spikeW * 0.5f, s.baseY - h)
                path.lineTo(sx + spikeW - 1f, s.baseY)
            } else {
                path.moveTo(sx + 1f, s.baseY)
                path.lineTo(sx + spikeW * 0.5f, s.baseY + h)
                path.lineTo(sx + spikeW - 1f, s.baseY)
            }
            path.close()
            paint.color = 0xFF18202C.toInt()
            canvas.drawPath(path, paint)

            // Crimson blood-tipped edge
            path.reset()
            if (s.orientation == SpikeOrientation.UP) {
                path.moveTo(sx + spikeW * 0.28f, s.baseY - h * 0.55f)
                path.lineTo(sx + spikeW * 0.5f, s.baseY - h)
                path.lineTo(sx + spikeW * 0.72f, s.baseY - h * 0.55f)
            } else {
                path.moveTo(sx + spikeW * 0.28f, s.baseY + h * 0.55f)
                path.lineTo(sx + spikeW * 0.5f, s.baseY + h)
                path.lineTo(sx + spikeW * 0.72f, s.baseY + h * 0.55f)
            }
            path.close()
            paint.color = 0xFFE63946.toInt()
            canvas.drawPath(path, paint)
        }
    }

    private fun drawSpinningSaw(canvas: Canvas, saw: SpinningSaw) {
        canvas.save()
        canvas.translate(saw.x, saw.y)
        canvas.rotate(Math.toDegrees(saw.angle.toDouble()).toFloat())
        paint.style = Paint.Style.FILL

        val teeth = 10
        path.reset()
        for (i in 0 until teeth * 2) {
            val a = (i * PI / teeth).toFloat()
            val rad = if (i % 2 == 0) saw.radius else saw.radius * 0.66f
            val px = cos(a) * rad
            val py = sin(a) * rad
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        paint.color = 0xFF111827.toInt()
        canvas.drawPath(path, paint)

        strokePaint.color = 0xFFE63946.toInt()
        strokePaint.strokeWidth = 3f
        canvas.drawPath(path, strokePaint)

        paint.color = 0xFF374151.toInt()
        canvas.drawCircle(0f, 0f, saw.radius * 0.28f, paint)
        paint.color = 0xFFFF5964.toInt()
        canvas.drawCircle(0f, 0f, saw.radius * 0.12f, paint)
        canvas.restore()
    }

    private fun drawBoulder(canvas: Canvas, b: Boulder) {
        canvas.save()
        canvas.translate(b.x, b.y)
        canvas.rotate(Math.toDegrees(b.angle.toDouble()).toFloat())
        paint.style = Paint.Style.FILL
        paint.color = 0xFF141822.toInt()
        canvas.drawCircle(0f, 0f, b.radius, paint)

        // Jagged crags & crimson warning outline
        strokePaint.color = 0x66E63946
        strokePaint.strokeWidth = 4f
        canvas.drawCircle(0f, 0f, b.radius - 2f, strokePaint)

        paint.color = 0xFF262D3D.toInt()
        canvas.drawCircle(-b.radius * 0.3f, -b.radius * 0.25f, b.radius * 0.22f, paint)
        canvas.drawCircle(b.radius * 0.25f, b.radius * 0.2f, b.radius * 0.28f, paint)
        canvas.drawCircle(-b.radius * 0.1f, b.radius * 0.42f, b.radius * 0.16f, paint)
        canvas.restore()
    }

    private fun drawCheckpoint(canvas: Canvas, cp: Checkpoint, worldTime: Float) {
        paint.style = Paint.Style.FILL
        // Stone brazier pedestal
        paint.color = 0xFF131826.toInt()
        canvas.drawRect(cp.x - 16f, cp.y - 26f, cp.x + 16f, cp.y, paint)
        canvas.drawRect(cp.x - 24f, cp.y - 34f, cp.x + 24f, cp.y - 24f, paint)

        if (cp.activated) {
            val flicker = sin(worldTime * 16f) * 5f
            paint.color = 0x443BE8D0
            canvas.drawCircle(cp.x, cp.y - 52f, 44f + flicker * 0.8f, paint)
            path.reset()
            path.moveTo(cp.x - 15f, cp.y - 32f)
            path.quadTo(cp.x - 10f, cp.y - 68f + flicker, cp.x, cp.y - 78f + flicker)
            path.quadTo(cp.x + 10f, cp.y - 68f - flicker, cp.x + 15f, cp.y - 32f)
            path.close()
            paint.color = 0xFF3BE8D0.toInt()
            canvas.drawPath(path, paint)
            paint.color = 0xFFE6FFFA.toInt()
            canvas.drawCircle(cp.x, cp.y - 44f, 8f, paint)
        } else {
            paint.color = 0xFF2D3748.toInt()
            canvas.drawCircle(cp.x, cp.y - 36f, 8f, paint)
        }
    }

    private fun drawCoin(canvas: Canvas, c: Coin, worldTime: Float) {
        val sx = cos(worldTime * 4.5f + c.x * 0.02f).coerceIn(-1f, 1f)
        val w = (12f * kotlin.math.abs(sx)).coerceAtLeast(3.5f)
        paint.style = Paint.Style.FILL
        paint.color = 0x33FFD166
        canvas.drawCircle(c.x, c.y, 19f, paint)
        paint.color = 0xFFFFD166.toInt()
        canvas.drawOval(c.x - w, c.y - 12f, c.x + w, c.y + 12f, paint)
        paint.color = 0xFFFFF3C4.toInt()
        canvas.drawOval(c.x - w * 0.45f, c.y - 6f, c.x + w * 0.45f, c.y + 6f, paint)
    }

    private fun drawScroll(canvas: Canvas, sc: GoldenScroll, worldTime: Float) {
        val pulse = 1f + sin(worldTime * 5f) * 0.14f
        paint.style = Paint.Style.FILL
        paint.color = 0x38FFD166
        canvas.drawCircle(sc.x, sc.y, 34f * pulse, paint)
        paint.color = 0x55FFF3C4
        canvas.drawCircle(sc.x, sc.y, 22f * pulse, paint)

        canvas.save()
        canvas.translate(sc.x, sc.y)
        canvas.rotate(-18f)
        // Parchment body
        paint.color = 0xFFFFE599.toInt()
        canvas.drawRoundRect(-12f, -18f, 12f, 18f, 4f, 4f, paint)
        // Golden scroll rollers
        paint.color = 0xFFB45309.toInt()
        canvas.drawRoundRect(-16f, -21f, 16f, -14f, 3f, 3f, paint)
        canvas.drawRoundRect(-16f, 14f, 16f, 21f, 3f, 3f, paint)
        // Crimson ribbon
        paint.color = 0xFFE63946.toInt()
        canvas.drawRect(-12f, -4f, 12f, 4f, paint)
        canvas.restore()
    }

    private fun drawAfterimage(canvas: Canvas, img: Afterimage) {
        val a = (img.alpha.coerceIn(0f, 1f) * 185f).toInt()
        paint.color = (img.color and 0x00FFFFFF) or (a shl 24)
        paint.style = Paint.Style.FILL
        val cx = img.x + img.width * 0.5f
        canvas.drawCircle(cx, img.y + 14f, 11f, paint)
        rect.set(img.x + 6f, img.y + 24f, img.x + img.width - 6f, img.y + img.height - 6f)
        canvas.drawRoundRect(rect, 8f, 8f, paint)
    }

    private fun drawPlayer(canvas: Canvas, p: Player, worldTime: Float) {
        // Blink when invulnerable after taking damage
        if (p.invulnTimer > 0f && !p.isDashing && ((worldTime * 18f).toInt() % 2 == 0)) {
            return
        }

        val alpha = if (p.isStealth) 95 else 255

        // Glowing scarf trail behind ninja
        strokePaint.color = if (p.isStealth) 0x553BE8D0 else 0xEE3BE8D0.toInt()
        strokePaint.strokeCap = Paint.Cap.ROUND
        for (i in 0 until p.scarf.size - 1) {
            strokePaint.strokeWidth = (8.5f - i * 0.85f).coerceAtLeast(2f)
            canvas.drawLine(p.scarf[i].x, p.scarf[i].y, p.scarf[i + 1].x, p.scarf[i + 1].y, strokePaint)
        }

        val cx = p.x + p.width * 0.5f
        val bodyBottom = p.y + p.height
        val runCycle = if (p.animState == PlayerAnimState.RUN) sin(p.animTime * 16f) else 0f

        canvas.save()
        canvas.translate(cx, bodyBottom)
        if (p.facing < 0) canvas.scale(-1f, 1f)
        if (p.animState == PlayerAnimState.DASH_SLASH) canvas.rotate(18f)
        else if (p.animState == PlayerAnimState.RUN) canvas.rotate(8f)
        else if (p.animState == PlayerAnimState.DOUBLE_JUMP) canvas.rotate((p.animTime * 720f) % 360f)

        paint.style = Paint.Style.FILL
        paint.color = Color.argb(alpha, 7, 10, 18)

        // Legs
        strokePaint.color = Color.argb(alpha, 7, 10, 18)
        strokePaint.strokeWidth = 9f
        strokePaint.strokeCap = Paint.Cap.ROUND
        canvas.drawLine(-4f, -24f, -6f - runCycle * 14f, -2f, strokePaint)
        canvas.drawLine(4f, -24f, 6f + runCycle * 14f, -2f, strokePaint)

        // Torso
        path.reset()
        path.moveTo(-12f, -48f)
        path.lineTo(12f, -48f)
        path.lineTo(9f, -22f)
        path.lineTo(-9f, -22f)
        path.close()
        canvas.drawPath(path, paint)

        // Head
        canvas.drawCircle(0f, -55f, 11.5f, paint)

        // Glowing headband wrap + crisp eye slit
        paint.color = Color.argb(alpha, 59, 232, 208)
        canvas.drawRect(-11f, -58f, 11f, -54f, paint)
        paint.color = Color.argb(alpha, 255, 255, 255)
        canvas.drawRect(3f, -56f, 9f, -52.5f, paint)

        // Katana blade (slung at back or extended during dash-slash)
        strokePaint.strokeWidth = 3.5f
        if (p.isDashing) {
            strokePaint.color = 0xFF3BE8D0.toInt()
            canvas.drawLine(2f, -34f, 68f, -38f, strokePaint)
            strokePaint.color = 0xFFFFFFFF.toInt()
            strokePaint.strokeWidth = 1.6f
            canvas.drawLine(6f, -34f, 66f, -38f, strokePaint)
        } else {
            strokePaint.color = Color.argb(alpha, 180, 225, 255)
            canvas.drawLine(-6f, -36f, -28f, -68f, strokePaint)
            // Hilt
            strokePaint.color = Color.argb(alpha, 59, 232, 208)
            strokePaint.strokeWidth = 4.5f
            canvas.drawLine(-1f, -29f, -7f, -37f, strokePaint)
        }

        canvas.restore()
    }

    private fun drawEnemy(canvas: Canvas, e: Enemy, worldTime: Float) {
        val cx = e.x + e.width * 0.5f
        val bottom = e.y + e.height
        val isFlash = e.hitFlashTimer > 0f
        val bodyColor = if (isFlash) 0xFFFFFFFF.toInt() else 0xFF090C14.toInt()
        val accentColor = when (e.type) {
            EnemyType.SPEAR_GUARD -> 0xFFF59E0B.toInt()
            EnemyType.SWORD_SAMURAI -> 0xFFE63946.toInt()
            EnemyType.SHIELD_SOLDIER -> 0xFF60A5FA.toInt()
            EnemyType.ONI_BOSS -> 0xFF38BDF8.toInt()
        }

        // Telegraphed windup indicator (!)
        if (e.state == EnemyState.WINDUP) {
            paint.color = 0xFFFF5964.toInt()
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 28f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("!", cx, e.y - 16f, paint)
        }

        canvas.save()
        canvas.translate(cx, bottom)
        if (e.facing < 0) canvas.scale(-1f, 1f)

        paint.style = Paint.Style.FILL
        paint.color = bodyColor
        // Legs
        val stride = if (kotlin.math.abs(e.vx) > 20f) sin(worldTime * 11f) * 10f else 0f
        strokePaint.color = bodyColor
        strokePaint.strokeWidth = 10f
        canvas.drawLine(-6f, -24f, -8f - stride, -2f, strokePaint)
        canvas.drawLine(6f, -24f, 8f + stride, -2f, strokePaint)

        // Armored torso
        rect.set(-e.width * 0.42f, -e.height + 20f, e.width * 0.42f, -22f)
        canvas.drawRoundRect(rect, 8f, 8f, paint)

        // Head & conical kasa / kabuto helmet
        canvas.drawCircle(0f, -e.height + 14f, 12f, paint)
        path.reset()
        path.moveTo(-24f, -e.height + 12f)
        path.lineTo(0f, -e.height - 6f)
        path.lineTo(24f, -e.height + 12f)
        path.close()
        canvas.drawPath(path, paint)

        // Glowing eye visor
        paint.color = accentColor
        canvas.drawRect(3f, -e.height + 13f, 11f, -e.height + 17f, paint)

        // Weapon silhouette
        when (e.type) {
            EnemyType.SPEAR_GUARD -> {
                strokePaint.color = 0xFF334155.toInt()
                strokePaint.strokeWidth = 4f
                val thrust = if (e.state == EnemyState.ATTACK) 36f else if (e.state == EnemyState.WINDUP) -12f else 0f
                canvas.drawLine(-18f + thrust, -36f, 52f + thrust, -40f, strokePaint)
                paint.color = accentColor
                canvas.drawCircle(55f + thrust, -40f, 5f, paint)
            }
            EnemyType.SWORD_SAMURAI -> {
                strokePaint.color = accentColor
                strokePaint.strokeWidth = 4f
                val swing = if (e.state == EnemyState.ATTACK) 40f else if (e.state == EnemyState.WINDUP) -35f else 0f
                canvas.save()
                canvas.translate(10f, -38f)
                canvas.rotate(swing)
                canvas.drawLine(0f, 0f, 44f, -24f, strokePaint)
                canvas.restore()
            }
            EnemyType.SHIELD_SOLDIER -> {
                // Tall front shield that blocks shurikens
                paint.color = 0xFF1E293B.toInt()
                canvas.drawRoundRect(12f, -e.height + 18f, 25f, -12f, 5f, 5f, paint)
                paint.color = accentColor
                canvas.drawRect(20f, -e.height + 24f, 25f, -18f, paint)
            }
            EnemyType.ONI_BOSS -> {}
        }
        canvas.restore()

        // Mini HP bar above damaged normal enemies
        if (e.health < e.maxHealth) {
            val bw = 42f
            val bx = cx - bw * 0.5f
            val by = e.y - 14f
            paint.color = 0xAA000000.toInt()
            canvas.drawRect(bx, by, bx + bw, by + 6f, paint)
            paint.color = accentColor
            canvas.drawRect(bx + 1f, by + 1f, bx + 1f + (bw - 2f) * (e.health.toFloat() / e.maxHealth), by + 5f, paint)
        }
    }

    private fun drawOniBoss(canvas: Canvas, b: Enemy, worldTime: Float) {
        val cx = b.x + b.width * 0.5f
        val cy = b.y + b.height * 0.5f
        val bottom = b.y + b.height
        val auraR = 92f + sin(b.bossAuraPulse) * 14f
        val auraColor = if (b.bossPhase == 2) 0x5538BDF8 else 0x3360A5FA

        // Glowing blue Oni aura
        paint.style = Paint.Style.FILL
        paint.color = auraColor
        canvas.drawCircle(cx, cy, auraR, paint)
        paint.color = if (b.bossPhase == 2) 0x3393C5FD else 0x2238BDF8
        canvas.drawCircle(cx, cy, auraR * 1.32f, paint)

        // Telegraph warning ring
        if (b.state == EnemyState.WINDUP) {
            strokePaint.color = 0xCC38BDF8.toInt()
            strokePaint.strokeWidth = 4f
            canvas.drawCircle(cx, cy, 74f + sin(worldTime * 22f) * 8f, strokePaint)
        }

        canvas.save()
        canvas.translate(cx, bottom)
        if (b.facing < 0) canvas.scale(-1f, 1f)

        val bodyColor = if (b.hitFlashTimer > 0f) 0xFFFFFFFF.toInt() else 0xFF070A14.toInt()
        paint.color = bodyColor

        // Massive legs
        strokePaint.color = bodyColor
        strokePaint.strokeWidth = 22f
        canvas.drawLine(-18f, -44f, -24f, -2f, strokePaint)
        canvas.drawLine(18f, -44f, 24f, -2f, strokePaint)

        // Armored Oni torso
        path.reset()
        path.moveTo(-42f, -104f)
        path.lineTo(42f, -104f)
        path.lineTo(30f, -38f)
        path.lineTo(-30f, -38f)
        path.close()
        canvas.drawPath(path, paint)

        // Broad samurai shoulder pauldrons
        paint.color = if (b.bossPhase == 2) 0xFF1D4ED8.toInt() else 0xFF1E293B.toInt()
        canvas.drawRoundRect(-56f, -108f, -24f, -72f, 10f, 10f, paint)
        canvas.drawRoundRect(24f, -108f, 56f, -72f, 10f, 10f, paint)

        // Head + dramatic Oni horns
        paint.color = bodyColor
        canvas.drawCircle(0f, -118f, 22f, paint)
        path.reset()
        path.moveTo(-14f, -134f)
        path.lineTo(-34f, -172f)
        path.lineTo(-4f, -138f)
        path.close()
        canvas.drawPath(path, paint)
        path.reset()
        path.moveTo(14f, -134f)
        path.lineTo(34f, -172f)
        path.lineTo(4f, -138f)
        path.close()
        canvas.drawPath(path, paint)

        // Glowing Oni eyes
        paint.color = if (b.bossPhase == 2) 0xFF7DD3FC.toInt() else 0xFF38BDF8.toInt()
        canvas.drawOval(4f, -124f, 18f, -115f, paint)

        // Giant Odachi greatsword
        val swordRot = when (b.state) {
            EnemyState.WINDUP -> -68f
            EnemyState.ATTACK -> 32f
            else -> -18f
        }
        canvas.save()
        canvas.translate(22f, -70f)
        canvas.rotate(swordRot)
        strokePaint.color = 0xFF38BDF8.toInt()
        strokePaint.strokeWidth = 9f
        canvas.drawLine(0f, 0f, 118f, -46f, strokePaint)
        strokePaint.color = 0xFFFFFFFF.toInt()
        strokePaint.strokeWidth = 3f
        canvas.drawLine(6f, -1f, 114f, -45f, strokePaint)
        canvas.restore()

        canvas.restore()
    }

    private fun drawShuriken(canvas: Canvas, sh: Shuriken) {
        canvas.save()
        canvas.translate(sh.x, sh.y)
        canvas.rotate(Math.toDegrees(sh.angle.toDouble()).toFloat())
        paint.style = Paint.Style.FILL
        paint.color = 0xFFE2E8F0.toInt()
        for (i in 0 until 4) {
            canvas.save()
            canvas.rotate(i * 90f)
            path.reset()
            path.moveTo(0f, -4f)
            path.lineTo(14f, 0f)
            path.lineTo(0f, 4f)
            path.close()
            canvas.drawPath(path, paint)
            canvas.restore()
        }
        paint.color = 0xFF3BE8D0.toInt()
        canvas.drawCircle(0f, 0f, 3.2f, paint)
        canvas.restore()
    }

    private fun drawShadowWave(canvas: Canvas, sw: ShadowWave) {
        val pulse = 1f + sin(sw.phase) * 0.16f
        paint.style = Paint.Style.FILL
        paint.color = 0x4438BDF8
        canvas.drawCircle(sw.x, sw.y, sw.radius * 1.45f * pulse, paint)
        paint.color = 0xFF38BDF8.toInt()
        canvas.drawOval(
            sw.x - sw.radius * 0.7f,
            sw.y - sw.radius * 1.3f,
            sw.x + sw.radius * 0.7f,
            sw.y + sw.radius * 0.9f,
            paint
        )
        paint.color = 0xFFE0F2FE.toInt()
        canvas.drawOval(
            sw.x - sw.radius * 0.3f,
            sw.y - sw.radius * 0.9f,
            sw.x + sw.radius * 0.3f,
            sw.y + sw.radius * 0.6f,
            paint
        )
    }

    private fun drawSlashArc(canvas: Canvas, arc: SlashArc) {
        val t = (arc.life / arc.maxLife).coerceIn(0f, 1f)
        val alpha = (t * 240f).toInt()
        strokePaint.color = (arc.color and 0x00FFFFFF) or (alpha shl 24)
        strokePaint.strokeWidth = 14f * t + 3f
        strokePaint.strokeCap = Paint.Cap.ROUND
        canvas.save()
        canvas.translate(arc.x, arc.y)
        if (arc.facing < 0) canvas.scale(-1f, 1f)
        rect.set(-arc.radius, -arc.radius, arc.radius, arc.radius)
        canvas.drawArc(rect, arc.sweepStart, arc.sweepAngle, false, strokePaint)
        canvas.restore()
    }

    private fun drawProp(canvas: Canvas, prop: SceneryProp, worldTime: Float) {
        canvas.save()
        canvas.translate(prop.x, prop.y)
        if (prop.flip) canvas.scale(-prop.scale, prop.scale) else canvas.scale(prop.scale, prop.scale)
        when (prop.type) {
            PropType.TORII_GATE -> drawToriiShape(canvas, 1f, 0xFF0A0D16.toInt(), 0x88E63946.toInt())
            PropType.CHERRY_TREE -> drawCherryTree(canvas, worldTime)
            PropType.BAMBOO_CLUSTER -> drawBamboo(canvas, worldTime)
            PropType.LANTERN -> drawLantern(canvas, worldTime)
            PropType.CAMPFIRE -> drawCampfire(canvas, worldTime)
            PropType.HANGING_VINE -> drawVine(canvas, worldTime)
            PropType.SHINTO_SHRINE -> drawShrineGoal(canvas, worldTime)
            PropType.SIGNPOST -> {}
        }
        canvas.restore()
    }

    private fun drawToriiShape(canvas: Canvas, s: Float, darkColor: Int, trimColor: Int) {
        canvas.save()
        canvas.scale(s, s)
        paint.style = Paint.Style.FILL
        paint.color = darkColor
        // Pillars
        canvas.drawRect(-62f, -155f, -46f, 0f, paint)
        canvas.drawRect(46f, -155f, 62f, 0f, paint)
        // Crossbeams
        canvas.drawRect(-76f, -124f, 76f, -110f, paint)
        paint.color = trimColor
        canvas.drawRect(-88f, -162f, 88f, -148f, paint)
        paint.color = darkColor
        canvas.drawRect(-94f, -172f, 94f, -160f, paint)
        canvas.restore()
    }

    private fun drawCherryTree(canvas: Canvas, worldTime: Float) {
        val sway = sin(worldTime * 1.4f) * 3f
        paint.style = Paint.Style.FILL
        paint.color = 0xFF080A12.toInt()
        path.reset()
        path.moveTo(-18f, 0f)
        path.quadTo(-10f, -95f, -4f + sway, -155f)
        path.lineTo(12f + sway, -155f)
        path.quadTo(12f, -90f, 20f, 0f)
        path.close()
        canvas.drawPath(path, paint)

        // Blossom canopy clusters
        paint.color = 0x66FF8FAB
        canvas.drawCircle(-42f + sway, -158f, 52f, paint)
        canvas.drawCircle(36f + sway, -146f, 48f, paint)
        paint.color = 0x99FFB7C5.toInt()
        canvas.drawCircle(-6f + sway, -178f, 58f, paint)
        canvas.drawCircle(52f + sway, -158f, 36f, paint)
    }

    private fun drawBamboo(canvas: Canvas, worldTime: Float) {
        strokePaint.color = 0xFF10221C.toInt()
        strokePaint.strokeWidth = 9f
        val sway = sin(worldTime * 1.8f) * 4f
        canvas.drawLine(-16f, 0f, -16f + sway, -175f, strokePaint)
        strokePaint.strokeWidth = 7f
        canvas.drawLine(4f, 0f, 8f + sway * 1.2f, -210f, strokePaint)
        canvas.drawLine(24f, 0f, 22f + sway * 0.8f, -145f, strokePaint)
    }

    private fun drawLantern(canvas: Canvas, worldTime: Float) {
        paint.style = Paint.Style.FILL
        paint.color = 0xFF0F1420.toInt()
        canvas.drawRect(-5f, -92f, 5f, 0f, paint)
        canvas.drawRect(-16f, -96f, 16f, -90f, paint)
        val glow = 24f + sin(worldTime * 6f) * 3f
        paint.color = 0x44FFD166
        canvas.drawCircle(0f, -72f, glow, paint)
        paint.color = 0xFFFFD166.toInt()
        canvas.drawRoundRect(-10f, -86f, 10f, -58f, 5f, 5f, paint)
    }

    private fun drawCampfire(canvas: Canvas, worldTime: Float) {
        val f = sin(worldTime * 14f) * 5f
        paint.style = Paint.Style.FILL
        paint.color = 0x33FF6B35
        canvas.drawCircle(0f, -22f, 40f + f, paint)
        paint.color = 0xFF2B1E1A.toInt()
        canvas.drawRect(-18f, -8f, 18f, 0f, paint)
        paint.color = 0xFFFF6B35.toInt()
        path.reset()
        path.moveTo(-12f, -6f)
        path.lineTo(0f, -38f + f)
        path.lineTo(12f, -6f)
        path.close()
        canvas.drawPath(path, paint)
        paint.color = 0xFFFFD166.toInt()
        canvas.drawCircle(0f, -14f, 7f, paint)
    }

    private fun drawVine(canvas: Canvas, worldTime: Float) {
        strokePaint.color = 0xFF14281D.toInt()
        strokePaint.strokeWidth = 3f
        val sway = sin(worldTime * 2.1f) * 9f
        path.reset()
        path.moveTo(0f, 0f)
        path.quadTo(sway, 48f, sway * 1.4f, 96f)
        canvas.drawPath(path, strokePaint)
    }

    private fun drawShrineGoal(canvas: Canvas, worldTime: Float) {
        val pulse = 1f + sin(worldTime * 3.5f) * 0.08f
        paint.style = Paint.Style.FILL
        paint.color = 0x33FFD166
        canvas.drawCircle(0f, -92f, 96f * pulse, paint)

        drawToriiShape(canvas, 1.15f, 0xFF0A0D16.toInt(), 0xDDE63946.toInt())

        // Glowing golden portal beacon in the shrine center
        paint.color = 0x88FFD166.toInt()
        canvas.drawOval(-28f, -118f, 28f, -18f, paint)
        paint.color = 0xFFFFF3C4.toInt()
        canvas.drawOval(-14f, -96f, 14f, -38f, paint)
    }
}
