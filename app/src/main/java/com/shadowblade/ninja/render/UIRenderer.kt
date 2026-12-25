package com.shadowblade.ninja.render

import android.graphics.*
import com.shadowblade.ninja.core.*
import com.shadowblade.ninja.entities.Enemy
import com.shadowblade.ninja.entities.Player
import kotlin.math.min

/**
 * Clean, responsive Canvas-rendered menus and gameplay HUD with clickable
 * hit-regions stored for instant touch handling.
 */
class UIRenderer {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()

    // Interactive menu buttons mapped by action key
    val buttons = mutableMapOf<String, RectF>()

    private fun registerButton(key: String, left: Float, top: Float, right: Float, bottom: Float): RectF {
        val r = RectF(left, top, right, bottom)
        buttons[key] = r
        return r
    }

    fun findButtonAt(x: Float, y: Float): String? {
        for ((key, r) in buttons) {
            if (r.contains(x, y)) return key
        }
        return null
    }

    fun drawMainMenu(
        canvas: Canvas,
        w: Float,
        h: Float,
        coins: Int,
        muted: Boolean
    ) {
        buttons.clear()
        val unit = h / 10f

        // Title glow + crisp shadow typography
        titlePaint.textSize = unit * 1.48f
        titlePaint.color = 0x553BE8D0
        canvas.drawText("SHADOW BLADE", w * 0.5f, h * 0.27f + 4f, titlePaint)
        titlePaint.color = 0xFFF8FAFC.toInt()
        canvas.drawText("SHADOW BLADE", w * 0.5f, h * 0.27f, titlePaint)

        bodyPaint.textSize = unit * 0.36f
        bodyPaint.color = 0xCC3BE8D0.toInt()
        canvas.drawText("PATH OF THE SILENT MOON", w * 0.5f, h * 0.34f, bodyPaint)

        // Coin counter badge (top-left)
        drawCoinBadge(canvas, unit * 0.45f, unit * 0.40f, coins, unit)

        // Sound toggle (top-right)
        val soundBtn = registerButton("mute", w - unit * 1.55f, unit * 0.35f, w - unit * 0.45f, unit * 1.15f)
        drawPillButton(canvas, soundBtn, if (muted) "SFX OFF" else "SFX ON", 0xAA0B1024.toInt(), 0xFF3BE8D0.toInt(), unit * 0.28f)

        // Center menu stack
        val bw = unit * 4.4f
        val bh = unit * 1.02f
        val bx = (w - bw) * 0.5f
        val gap = unit * 0.28f
        var by = h * 0.44f

        val playBtn = registerButton("play", bx, by, bx + bw, by + bh)
        drawPillButton(canvas, playBtn, "PLAY", 0xEE0F172A.toInt(), 0xFF3BE8D0.toInt(), unit * 0.44f, highlight = true)

        by += bh + gap
        val levelsBtn = registerButton("levels", bx, by, bx + bw, by + bh)
        drawPillButton(canvas, levelsBtn, "LEVEL SELECT", 0xCC0F172A.toInt(), 0xFF94A3B8.toInt(), unit * 0.36f)

        by += bh + gap
        val upgradesBtn = registerButton("upgrades", bx, by, bx + bw, by + bh)
        drawPillButton(canvas, upgradesBtn, "UPGRADES", 0xCC0F172A.toInt(), 0xFFFFD166.toInt(), unit * 0.36f)
    }

    fun drawLevelSelect(
        canvas: Canvas,
        w: Float,
        h: Float,
        save: SaveManager
    ) {
        buttons.clear()
        val unit = h / 10f

        paint.style = Paint.Style.FILL
        paint.color = 0xAA06080F.toInt()
        canvas.drawRect(0f, 0f, w, h, paint)

        titlePaint.textSize = unit * 0.95f
        titlePaint.color = 0xFFF8FAFC.toInt()
        canvas.drawText("SELECT STAGE", w * 0.5f, unit * 1.35f, titlePaint)

        val backBtn = registerButton("back", unit * 0.45f, unit * 0.38f, unit * 2.0f, unit * 1.12f)
        drawPillButton(canvas, backBtn, "BACK", 0xCC0F172A.toInt(), 0xFF94A3B8.toInt(), unit * 0.32f)
        drawCoinBadge(canvas, w - unit * 2.65f, unit * 0.40f, save.coins, unit)

        val cols = 4
        val cardW = min(unit * 3.2f, (w - unit * 2.0f) / cols)
        val cardH = unit * 4.7f
        val gap = unit * 0.38f
        val totalW = cols * cardW + (cols - 1) * gap
        val startX = (w - totalW) * 0.5f
        val startY = unit * 2.5f

        for (i in GameCatalog.levels.indices) {
            val meta = GameCatalog.levels[i]
            val unlocked = i < save.unlockedLevels
            val cx = startX + i * (cardW + gap)
            val card = registerButton(if (unlocked) "lvl_$i" else "locked_$i", cx, startY, cx + cardW, startY + cardH)

            paint.style = Paint.Style.FILL
            paint.color = if (unlocked) 0xDD0F172A.toInt() else 0xAA0B0E17.toInt()
            canvas.drawRoundRect(card, 18f, 18f, paint)

            strokePaint.strokeWidth = if (meta.isBoss && unlocked) 4f else 2.5f
            strokePaint.color = when {
                !unlocked -> 0x44475569
                meta.isBoss -> 0xFF38BDF8.toInt()
                else -> 0xAA3BE8D0.toInt()
            }
            canvas.drawRoundRect(card, 18f, 18f, strokePaint)

            bodyPaint.textSize = unit * 0.32f
            bodyPaint.color = if (meta.isBoss) 0xFF38BDF8.toInt() else 0xFF94A3B8.toInt()
            canvas.drawText(meta.subtitle, card.centerX(), card.top + unit * 0.85f, bodyPaint)

            bodyPaint.textSize = unit * 0.40f
            bodyPaint.color = if (unlocked) 0xFFF8FAFC.toInt() else 0xFF64748B.toInt()
            canvas.drawText(meta.title, card.centerX(), card.top + unit * 1.48f, bodyPaint)

            if (unlocked) {
                val stars = save.getBestStars(i)
                drawStarRow(canvas, card.centerX(), card.top + unit * 2.45f, stars, unit * 0.34f)

                val scrolls = save.getCollectedScrollCount(i)
                bodyPaint.textSize = unit * 0.32f
                bodyPaint.color = 0xFFFFD166.toInt()
                canvas.drawText("SCROLLS $scrolls/3", card.centerX(), card.top + unit * 3.35f, bodyPaint)

                bodyPaint.textSize = unit * 0.36f
                bodyPaint.color = if (meta.isBoss) 0xFF38BDF8.toInt() else 0xFF3BE8D0.toInt()
                canvas.drawText(if (meta.isBoss) "FIGHT" else "ENTER", card.centerX(), card.bottom - unit * 0.55f, bodyPaint)
            } else {
                bodyPaint.textSize = unit * 0.46f
                bodyPaint.color = 0xFF64748B.toInt()
                canvas.drawText("LOCKED", card.centerX(), card.centerY() + unit * 0.35f, bodyPaint)
            }
        }
    }

    fun drawUpgrades(
        canvas: Canvas,
        w: Float,
        h: Float,
        save: SaveManager
    ) {
        buttons.clear()
        val unit = h / 10f

        paint.style = Paint.Style.FILL
        paint.color = 0xBB06080F.toInt()
        canvas.drawRect(0f, 0f, w, h, paint)

        titlePaint.textSize = unit * 0.95f
        titlePaint.color = 0xFFFFD166.toInt()
        canvas.drawText("SHINOBI FORGE", w * 0.5f, unit * 1.35f, titlePaint)

        val backBtn = registerButton("back", unit * 0.45f, unit * 0.38f, unit * 2.0f, unit * 1.12f)
        drawPillButton(canvas, backBtn, "BACK", 0xCC0F172A.toInt(), 0xFF94A3B8.toInt(), unit * 0.32f)
        drawCoinBadge(canvas, w - unit * 2.65f, unit * 0.40f, save.coins, unit)

        val types = UpgradeType.values()
        val cardW = unit * 4.1f
        val cardH = unit * 4.5f
        val gap = unit * 0.48f
        val totalW = types.size * cardW + (types.size - 1) * gap
        val startX = (w - totalW) * 0.5f
        val startY = unit * 2.6f

        for (i in types.indices) {
            val t = types[i]
            val lvl = save.getUpgradeLevel(t)
            val isMax = lvl >= t.maxLevel
            val cost = t.costForNext(lvl)
            val canAfford = !isMax && save.coins >= cost
            val cx = startX + i * (cardW + gap)

            rect.set(cx, startY, cx + cardW, startY + cardH)
            paint.style = Paint.Style.FILL
            paint.color = 0xDD0F172A.toInt()
            canvas.drawRoundRect(rect, 18f, 18f, paint)
            strokePaint.strokeWidth = 2.5f
            strokePaint.color = if (canAfford) 0xFFFFD166.toInt() else 0x5594A3B8
            canvas.drawRoundRect(rect, 18f, 18f, strokePaint)

            bodyPaint.textSize = unit * 0.44f
            bodyPaint.color = 0xFFF8FAFC.toInt()
            canvas.drawText(t.title, rect.centerX(), rect.top + unit * 0.95f, bodyPaint)

            bodyPaint.textSize = unit * 0.28f
            bodyPaint.color = 0xFFCBD5E1.toInt()
            canvas.drawText(t.description, rect.centerX(), rect.top + unit * 1.55f, bodyPaint)

            // Rank pips
            val pipGap = unit * 0.52f
            val pipStart = rect.centerX() - (t.maxLevel - 1) * pipGap * 0.5f
            for (p in 0 until t.maxLevel) {
                paint.style = Paint.Style.FILL
                paint.color = if (p < lvl) 0xFF3BE8D0.toInt() else 0xFF334155.toInt()
                canvas.drawCircle(pipStart + p * pipGap, rect.top + unit * 2.38f, unit * 0.16f, paint)
            }

            val buyBtn = registerButton(
                "buy_${t.id}",
                rect.left + unit * 0.45f,
                rect.bottom - unit * 1.28f,
                rect.right - unit * 0.45f,
                rect.bottom - unit * 0.40f
            )
            val label = if (isMax) "MAXED" else "$cost GOLD"
            val border = when {
                isMax -> 0xFF3BE8D0.toInt()
                canAfford -> 0xFFFFD166.toInt()
                else -> 0xFF64748B.toInt()
            }
            drawPillButton(canvas, buyBtn, label, 0xEE1E293B.toInt(), border, unit * 0.34f, highlight = canAfford)
        }
    }

    fun drawHUD(
        canvas: Canvas,
        w: Float,
        h: Float,
        player: Player,
        input: InputState,
        scrollsCollected: Int,
        coins: Int,
        muted: Boolean,
        boss: Enemy?
    ) {
        buttons.clear()
        val unit = h / 10f
        val pad = unit * 0.42f

        // Hearts (top-left)
        for (i in 0 until player.maxHealth) {
            val hx = pad + i * unit * 0.62f + unit * 0.25f
            val hy = pad + unit * 0.25f
            drawHeart(canvas, hx, hy, unit * 0.24f, i < player.health)
        }

        // Scrolls counter
        bodyPaint.textAlign = Paint.Align.LEFT
        bodyPaint.textSize = unit * 0.34f
        bodyPaint.color = 0xFFFFD166.toInt()
        canvas.drawText("SCROLLS $scrollsCollected/3", pad, pad + unit * 1.05f, bodyPaint)

        // Coins counter
        bodyPaint.color = 0xFFFDE68A.toInt()
        canvas.drawText("GOLD $coins", pad + unit * 2.9f, pad + unit * 1.05f, bodyPaint)
        bodyPaint.textAlign = Paint.Align.CENTER

        // Pause & Mute buttons (top-right)
        drawIconButton(canvas, input.pauseBtn, "||", 0x990F172A.toInt(), 0xAAFFFFFF.toInt(), unit * 0.34f)
        drawIconButton(canvas, input.muteHudBtn, if (muted) "X" else "♪", 0x990F172A.toInt(), 0xAA3BE8D0.toInt(), unit * 0.34f)

        // Boss HP bar
        if (boss != null && !boss.dead) {
            val bw = min(w * 0.46f, unit * 8.2f)
            val bh = unit * 0.38f
            val bx = (w - bw) * 0.5f
            val by = pad * 0.9f
            bodyPaint.textSize = unit * 0.28f
            bodyPaint.color = 0xFF7DD3FC.toInt()
            canvas.drawText(
                if (boss.bossPhase == 2) "ONI WARLORD  [PHASE II]" else "ONI WARLORD",
                w * 0.5f,
                by - 6f,
                bodyPaint
            )
            rect.set(bx, by, bx + bw, by + bh)
            paint.style = Paint.Style.FILL
            paint.color = 0xCC06080F.toInt()
            canvas.drawRoundRect(rect, 10f, 10f, paint)
            val frac = (boss.health.toFloat() / boss.maxHealth).coerceIn(0f, 1f)
            rect.set(bx + 3f, by + 3f, bx + 3f + (bw - 6f) * frac, by + bh - 3f)
            paint.color = if (boss.bossPhase == 2) 0xFF38BDF8.toInt() else 0xFF2563EB.toInt()
            canvas.drawRoundRect(rect, 7f, 7f, paint)
            strokePaint.color = 0xAA7DD3FC.toInt()
            strokePaint.strokeWidth = 2f
            rect.set(bx, by, bx + bw, by + bh)
            canvas.drawRoundRect(rect, 10f, 10f, strokePaint)
        }

        // Virtual Touch Controls
        drawMoveButton(canvas, input.leftBtn, isLeft = true, pressed = input.leftHeld)
        drawMoveButton(canvas, input.rightBtn, isLeft = false, pressed = input.rightHeld)

        drawActionCircle(
            canvas, input.jumpCx, input.jumpCy, input.jumpR,
            "JUMP", 0x55FFFFFF, 0xFF3BE8D0.toInt(), 0f
        )
        drawActionCircle(
            canvas, input.dashCx, input.dashCy, input.dashR,
            "SLASH", 0xAA3BE8D0.toInt(), 0xFF3BE8D0.toInt(),
            (player.dashCooldown / player.dashMaxCooldown).coerceIn(0f, 1f)
        )
        drawActionCircle(
            canvas, input.shurikenCx, input.shurikenCy, input.shurikenR,
            "STAR", 0x99F8FAFC.toInt(), 0xFFFFD166.toInt(),
            (player.shurikenCooldown / player.shurikenMaxCooldown).coerceIn(0f, 1f)
        )
        drawActionCircle(
            canvas, input.stealthCx, input.stealthCy, input.stealthR,
            "VEIL", 0x8894A3B8.toInt(), 0xFF818CF8.toInt(),
            (player.stealthCooldown / player.stealthMaxCooldown).coerceIn(0f, 1f)
        )
    }

    fun drawPauseOverlay(canvas: Canvas, w: Float, h: Float) {
        buttons.clear()
        val unit = h / 10f
        paint.style = Paint.Style.FILL
        paint.color = 0xAA04060B.toInt()
        canvas.drawRect(0f, 0f, w, h, paint)

        val panel = RectF(w * 0.5f - unit * 2.6f, h * 0.22f, w * 0.5f + unit * 2.6f, h * 0.78f)
        drawPanel(canvas, panel, 0xFF3BE8D0.toInt())

        titlePaint.textSize = unit * 0.72f
        titlePaint.color = 0xFFF8FAFC.toInt()
        canvas.drawText("PAUSED", w * 0.5f, panel.top + unit * 1.1f, titlePaint)

        val bw = unit * 3.8f
        val bh = unit * 0.9f
        val bx = w * 0.5f - bw * 0.5f
        var by = panel.top + unit * 1.75f

        drawPillButton(canvas, registerButton("resume", bx, by, bx + bw, by + bh), "RESUME", 0xEE0F172A.toInt(), 0xFF3BE8D0.toInt(), unit * 0.36f, highlight = true)
        by += bh + unit * 0.32f
        drawPillButton(canvas, registerButton("restart", bx, by, bx + bw, by + bh), "RESTART", 0xCC0F172A.toInt(), 0xFFFFD166.toInt(), unit * 0.34f)
        by += bh + unit * 0.32f
        drawPillButton(canvas, registerButton("menu", bx, by, bx + bw, by + bh), "MAIN MENU", 0xCC0F172A.toInt(), 0xFF94A3B8.toInt(), unit * 0.34f)
    }

    fun drawLevelCompleteOverlay(
        canvas: Canvas,
        w: Float,
        h: Float,
        levelName: String,
        scrollsFound: Int,
        hasNext: Boolean,
        isVictory: Boolean
    ) {
        buttons.clear()
        val unit = h / 10f
        paint.style = Paint.Style.FILL
        paint.color = 0xB804060B.toInt()
        canvas.drawRect(0f, 0f, w, h, paint)

        val panel = RectF(w * 0.5f - unit * 3.2f, h * 0.16f, w * 0.5f + unit * 3.2f, h * 0.84f)
        drawPanel(canvas, panel, 0xFFFFD166.toInt())

        titlePaint.textSize = unit * 0.72f
        titlePaint.color = 0xFFFFD166.toInt()
        canvas.drawText(if (isVictory) "SANCTUM CLEARED!" else "STAGE COMPLETE", w * 0.5f, panel.top + unit * 1.1f, titlePaint)

        bodyPaint.textSize = unit * 0.36f
        bodyPaint.color = 0xFFCBD5E1.toInt()
        canvas.drawText(levelName, w * 0.5f, panel.top + unit * 1.72f, bodyPaint)

        val stars = when {
            scrollsFound >= 3 -> 3
            scrollsFound >= 1 -> 2
            else -> 1
        }
        drawStarRow(canvas, w * 0.5f, panel.top + unit * 2.65f, stars, unit * 0.50f)

        bodyPaint.textSize = unit * 0.36f
        bodyPaint.color = 0xFFFFE599.toInt()
        canvas.drawText("SCROLLS COLLECTED: $scrollsFound / 3", w * 0.5f, panel.top + unit * 3.65f, bodyPaint)

        val bw = unit * 2.5f
        val bh = unit * 0.92f
        val by = panel.bottom - unit * 1.4f
        if (hasNext) {
            drawPillButton(canvas, registerButton("retry", w * 0.5f - bw - unit * 0.25f, by, w * 0.5f - unit * 0.25f, by + bh), "RETRY", 0xCC0F172A.toInt(), 0xFF94A3B8.toInt(), unit * 0.34f)
            drawPillButton(canvas, registerButton("next", w * 0.5f + unit * 0.25f, by, w * 0.5f + bw + unit * 0.25f, by + bh), "NEXT", 0xEE0F172A.toInt(), 0xFF3BE8D0.toInt(), unit * 0.36f, highlight = true)
        } else {
            drawPillButton(canvas, registerButton("retry", w * 0.5f - bw - unit * 0.25f, by, w * 0.5f - unit * 0.25f, by + bh), "REPLAY", 0xCC0F172A.toInt(), 0xFF94A3B8.toInt(), unit * 0.34f)
            drawPillButton(canvas, registerButton("menu", w * 0.5f + unit * 0.25f, by, w * 0.5f + bw + unit * 0.25f, by + bh), "MENU", 0xEE0F172A.toInt(), 0xFFFFD166.toInt(), unit * 0.36f, highlight = true)
        }
    }

    fun drawGameOverOverlay(canvas: Canvas, w: Float, h: Float) {
        buttons.clear()
        val unit = h / 10f
        paint.style = Paint.Style.FILL
        paint.color = 0xC0090406.toInt()
        canvas.drawRect(0f, 0f, w, h, paint)

        val panel = RectF(w * 0.5f - unit * 2.9f, h * 0.24f, w * 0.5f + unit * 2.9f, h * 0.76f)
        drawPanel(canvas, panel, 0xFFE63946.toInt())

        titlePaint.textSize = unit * 0.80f
        titlePaint.color = 0xFFFF5964.toInt()
        canvas.drawText("FALLEN", w * 0.5f, panel.top + unit * 1.25f, titlePaint)

        val bw = unit * 4.2f
        val bh = unit * 0.94f
        val bx = w * 0.5f - bw * 0.5f
        drawPillButton(
            canvas,
            registerButton("respawn", bx, panel.top + unit * 2.0f, bx + bw, panel.top + unit * 2.0f + bh),
            "RESPAWN AT CHECKPOINT",
            0xEE18080D.toInt(),
            0xFF3BE8D0.toInt(),
            unit * 0.30f,
            highlight = true
        )
        drawPillButton(
            canvas,
            registerButton("menu", bx, panel.top + unit * 3.25f, bx + bw, panel.top + unit * 3.25f + bh),
            "MAIN MENU",
            0xCC0F172A.toInt(),
            0xFF94A3B8.toInt(),
            unit * 0.32f
        )
    }

    private fun drawPanel(canvas: Canvas, r: RectF, borderColor: Int) {
        paint.style = Paint.Style.FILL
        paint.color = 0xEE0B1020.toInt()
        canvas.drawRoundRect(r, 24f, 24f, paint)
        strokePaint.color = borderColor
        strokePaint.strokeWidth = 3f
        canvas.drawRoundRect(r, 24f, 24f, strokePaint)
    }

    private fun drawPillButton(
        canvas: Canvas,
        r: RectF,
        text: String,
        bgColor: Int,
        borderColor: Int,
        textSize: Float,
        highlight: Boolean = false
    ) {
        if (highlight) {
            paint.style = Paint.Style.FILL
            paint.color = (borderColor and 0x00FFFFFF) or 0x26000000
            rect.set(r.left - 5f, r.top - 5f, r.right + 5f, r.bottom + 5f)
            canvas.drawRoundRect(rect, r.height() * 0.5f, r.height() * 0.5f, paint)
        }
        paint.style = Paint.Style.FILL
        paint.color = bgColor
        canvas.drawRoundRect(r, r.height() * 0.45f, r.height() * 0.45f, paint)
        strokePaint.color = borderColor
        strokePaint.strokeWidth = if (highlight) 3f else 2f
        canvas.drawRoundRect(r, r.height() * 0.45f, r.height() * 0.45f, strokePaint)

        bodyPaint.textSize = textSize
        bodyPaint.color = 0xFFF8FAFC.toInt()
        canvas.drawText(text, r.centerX(), r.centerY() + textSize * 0.35f, bodyPaint)
    }

    private fun drawIconButton(canvas: Canvas, r: RectF, text: String, bg: Int, border: Int, textSize: Float) {
        paint.style = Paint.Style.FILL
        paint.color = bg
        canvas.drawRoundRect(r, 12f, 12f, paint)
        strokePaint.color = border
        strokePaint.strokeWidth = 2f
        canvas.drawRoundRect(r, 12f, 12f, strokePaint)
        bodyPaint.textSize = textSize
        bodyPaint.color = 0xFFF8FAFC.toInt()
        canvas.drawText(text, r.centerX(), r.centerY() + textSize * 0.35f, bodyPaint)
    }

    private fun drawMoveButton(canvas: Canvas, r: RectF, isLeft: Boolean, pressed: Boolean) {
        paint.style = Paint.Style.FILL
        paint.color = if (pressed) 0x883BE8D0.toInt() else 0x550F172A
        canvas.drawRoundRect(r, 20f, 20f, paint)
        strokePaint.color = if (pressed) 0xFF3BE8D0.toInt() else 0x77FFFFFF
        strokePaint.strokeWidth = 2.5f
        canvas.drawRoundRect(r, 20f, 20f, strokePaint)

        bodyPaint.textSize = r.height() * 0.45f
        bodyPaint.color = 0xEEFFFFFF.toInt()
        canvas.drawText(if (isLeft) "◀" else "▶", r.centerX(), r.centerY() + r.height() * 0.16f, bodyPaint)
    }

    private fun drawActionCircle(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        r: Float,
        label: String,
        fillAlphaColor: Int,
        ringColor: Int,
        cooldownFrac: Float
    ) {
        paint.style = Paint.Style.FILL
        paint.color = if (cooldownFrac > 0.01f) 0x660F172A else (fillAlphaColor and 0x00FFFFFF) or 0x44000000
        canvas.drawCircle(cx, cy, r, paint)

        strokePaint.color = if (cooldownFrac > 0.01f) 0x5564748B else ringColor
        strokePaint.strokeWidth = 3f
        canvas.drawCircle(cx, cy, r, strokePaint)

        if (cooldownFrac > 0.01f) {
            rect.set(cx - r + 4f, cy - r + 4f, cx + r - 4f, cy + r - 4f)
            strokePaint.color = 0xAA000000.toInt()
            strokePaint.strokeWidth = 6f
            canvas.drawArc(rect, -90f, 360f * cooldownFrac, false, strokePaint)
        }

        bodyPaint.textSize = r * 0.34f
        bodyPaint.color = if (cooldownFrac > 0.01f) 0x9994A3B8.toInt() else 0xFFF8FAFC.toInt()
        canvas.drawText(label, cx, cy + r * 0.12f, bodyPaint)
    }

    private fun drawCoinBadge(canvas: Canvas, x: Float, y: Float, coins: Int, unit: Float) {
        rect.set(x, y, x + unit * 2.2f, y + unit * 0.72f)
        paint.style = Paint.Style.FILL
        paint.color = 0xAA0B1024.toInt()
        canvas.drawRoundRect(rect, unit * 0.36f, unit * 0.36f, paint)
        strokePaint.color = 0xAAFFD166.toInt()
        strokePaint.strokeWidth = 2f
        canvas.drawRoundRect(rect, unit * 0.36f, unit * 0.36f, strokePaint)

        paint.color = 0xFFFFD166.toInt()
        canvas.drawCircle(x + unit * 0.42f, rect.centerY(), unit * 0.18f, paint)

        bodyPaint.textSize = unit * 0.32f
        bodyPaint.color = 0xFFFFF3C4.toInt()
        canvas.drawText("$coins", x + unit * 1.32f, rect.centerY() + unit * 0.11f, bodyPaint)
    }

    private fun drawHeart(canvas: Canvas, cx: Float, cy: Float, r: Float, filled: Boolean) {
        paint.style = Paint.Style.FILL
        paint.color = if (filled) 0xFFE63946.toInt() else 0x55334155
        canvas.drawCircle(cx - r * 0.45f, cy - r * 0.15f, r * 0.58f, paint)
        canvas.drawCircle(cx + r * 0.45f, cy - r * 0.15f, r * 0.58f, paint)
        val p = Path()
        p.moveTo(cx - r * 0.96f, cy + r * 0.05f)
        p.lineTo(cx, cy + r * 1.15f)
        p.lineTo(cx + r * 0.96f, cy + r * 0.05f)
        p.close()
        canvas.drawPath(p, paint)
    }

    private fun drawStarRow(canvas: Canvas, cx: Float, cy: Float, filledCount: Int, r: Float) {
        val gap = r * 2.6f
        for (i in 0 until 3) {
            val sx = cx + (i - 1) * gap
            drawStar(canvas, sx, cy, r, i < filledCount)
        }
    }

    private fun drawStar(canvas: Canvas, cx: Float, cy: Float, r: Float, filled: Boolean) {
        val path = Path()
        for (i in 0 until 10) {
            val a = Math.toRadians((i * 36 - 90).toDouble())
            val rad = if (i % 2 == 0) r else r * 0.45f
            val px = cx + (kotlin.math.cos(a) * rad).toFloat()
            val py = cy + (kotlin.math.sin(a) * rad).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        paint.style = Paint.Style.FILL
        paint.color = if (filled) 0xFFFFD166.toInt() else 0x4464748B
        canvas.drawPath(path, paint)
        strokePaint.color = if (filled) 0xFFFFF3C4.toInt() else 0x6694A3B8
        strokePaint.strokeWidth = 2f
        canvas.drawPath(path, strokePaint)
    }
}
