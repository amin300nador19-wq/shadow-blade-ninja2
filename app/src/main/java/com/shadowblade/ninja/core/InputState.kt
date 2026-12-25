package com.shadowblade.ninja.core

import android.graphics.RectF
import android.view.MotionEvent
import kotlin.math.hypot

/**
 * Tracks multi-touch virtual controls on screen and provides hitboxes
 * scaled dynamically to any landscape screen resolution.
 */
class InputState {
    var leftHeld = false
    var rightHeld = false
    var jumpHeld = false
    var jumpJustPressed = false
    var dashJustPressed = false
    var shurikenJustPressed = false
    var stealthJustPressed = false

    // Button geometry in screen pixels (updated on resize)
    val leftBtn = RectF()
    val rightBtn = RectF()
    var jumpCx = 0f; var jumpCy = 0f; var jumpR = 0f
    var dashCx = 0f; var dashCy = 0f; var dashR = 0f
    var shurikenCx = 0f; var shurikenCy = 0f; var shurikenR = 0f
    var stealthCx = 0f; var stealthCy = 0f; var stealthR = 0f
    val pauseBtn = RectF()
    val muteHudBtn = RectF()

    // Active pointer tracking for responsive multi-touch
    private val pointerActions = mutableMapOf<Int, String>()

    fun layout(screenW: Float, screenH: Float) {
        val unit = screenH / 10f
        val pad = unit * 0.45f

        // Left side movement buttons
        val btnW = unit * 1.45f
        val btnH = unit * 1.45f
        val moveY = screenH - pad - btnH
        leftBtn.set(pad, moveY, pad + btnW, moveY + btnH)
        rightBtn.set(pad + btnW + unit * 0.35f, moveY, pad + btnW * 2f + unit * 0.35f, moveY + btnH)

        // Right side action cluster (arc around bottom-right thumb)
        dashR = unit * 0.88f
        dashCx = screenW - pad - dashR
        dashCy = screenH - pad - dashR * 1.05f

        jumpR = unit * 0.84f
        jumpCx = dashCx - unit * 2.15f
        jumpCy = screenH - pad - jumpR * 0.98f

        shurikenR = unit * 0.66f
        shurikenCx = dashCx - unit * 1.42f
        shurikenCy = dashCy - unit * 1.85f

        stealthR = unit * 0.62f
        stealthCx = dashCx - unit * 0.08f
        stealthCy = dashCy - unit * 2.25f

        // Top-right HUD buttons
        val hudSize = unit * 0.85f
        pauseBtn.set(screenW - pad - hudSize, pad * 0.65f, screenW - pad, pad * 0.65f + hudSize)
        muteHudBtn.set(pauseBtn.left - pad * 0.55f - hudSize, pauseBtn.top, pauseBtn.left - pad * 0.55f, pauseBtn.bottom)
    }

    fun consumeFrameTriggers() {
        jumpJustPressed = false
        dashJustPressed = false
        shurikenJustPressed = false
        stealthJustPressed = false
    }

    fun resetHeld() {
        leftHeld = false
        rightHeld = false
        jumpHeld = false
        pointerActions.clear()
        consumeFrameTriggers()
    }

    fun handleGameplayTouch(event: MotionEvent, onPause: () -> Unit, onMute: () -> Unit) {
        val actionMasked = event.actionMasked
        val index = event.actionIndex

        when (actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val id = event.getPointerId(index)
                val x = event.getX(index)
                val y = event.getY(index)

                if (pauseBtn.containsExpanded(x, y, 16f)) {
                    onPause()
                    return
                }
                if (muteHudBtn.containsExpanded(x, y, 16f)) {
                    onMute()
                    return
                }

                val hit = hitTestControl(x, y)
                if (hit != null) {
                    pointerActions[id] = hit
                    when (hit) {
                        "jump" -> {
                            jumpJustPressed = true
                            jumpHeld = true
                        }
                        "dash" -> dashJustPressed = true
                        "shuriken" -> shurikenJustPressed = true
                        "stealth" -> stealthJustPressed = true
                    }
                    syncHeldFlags()
                }
            }

            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val id = event.getPointerId(i)
                    val prev = pointerActions[id]
                    if (prev == "left" || prev == "right") {
                        val x = event.getX(i)
                        val y = event.getY(i)
                        val newHit = when {
                            leftBtn.containsExpanded(x, y, 28f) -> "left"
                            rightBtn.containsExpanded(x, y, 28f) -> "right"
                            else -> prev
                        }
                        // Allow sliding thumb between left & right smoothly
                        if (x < (leftBtn.right + rightBtn.left) * 0.5f && y > leftBtn.top - 90f) {
                            pointerActions[id] = "left"
                        } else if (x >= (leftBtn.right + rightBtn.left) * 0.5f && x < rightBtn.right + 120f && y > rightBtn.top - 90f) {
                            pointerActions[id] = "right"
                        } else if (newHit != prev) {
                            pointerActions[id] = newHit
                        }
                    }
                }
                syncHeldFlags()
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val id = event.getPointerId(index)
                pointerActions.remove(id)
                syncHeldFlags()
            }

            MotionEvent.ACTION_CANCEL -> {
                resetHeld()
            }
        }
    }

    private fun hitTestControl(x: Float, y: Float): String? {
        // Check action buttons with generous touch forgiveness
        if (hypot(x - dashCx, y - dashCy) <= dashR * 1.28f) return "dash"
        if (hypot(x - jumpCx, y - jumpCy) <= jumpR * 1.28f) return "jump"
        if (hypot(x - shurikenCx, y - shurikenCy) <= shurikenR * 1.32f) return "shuriken"
        if (hypot(x - stealthCx, y - stealthCy) <= stealthR * 1.32f) return "stealth"
        if (leftBtn.containsExpanded(x, y, 36f)) return "left"
        if (rightBtn.containsExpanded(x, y, 36f)) return "right"
        return null
    }

    private fun syncHeldFlags() {
        leftHeld = pointerActions.values.contains("left")
        rightHeld = pointerActions.values.contains("right")
        jumpHeld = pointerActions.values.contains("jump")
    }

    private fun RectF.containsExpanded(x: Float, y: Float, pad: Float): Boolean {
        return x >= left - pad && x <= right + pad && y >= top - pad && y <= bottom + pad
    }
}
