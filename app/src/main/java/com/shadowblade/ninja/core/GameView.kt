package com.shadowblade.ninja.core

import android.content.Context
import android.graphics.Canvas
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView

/**
 * Hardware-accelerated SurfaceView hosting a dedicated 60 FPS delta-time game loop.
 */
class GameView(context: Context) : SurfaceView(context), SurfaceHolder.Callback, Runnable {
    val engine = GameEngine(context)

    @Volatile
    private var running = false
    private var thread: Thread? = null

    init {
        holder.addCallback(this)
        isFocusable = true
        isFocusableInTouchMode = true
        keepScreenOn = true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        engine.onSurfaceSizeChanged(width, height)
        resumeLoop()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        engine.onSurfaceSizeChanged(width, height)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        pauseLoop()
    }

    fun resumeLoop() {
        if (running) return
        running = true
        thread = Thread(this, "ShadowBladeGameLoop").apply { start() }
    }

    fun pauseLoop() {
        running = false
        try {
            thread?.join(600L)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
        thread = null
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        engine.handleTouch(event)
        return true
    }

    override fun run() {
        var lastTimeNs = System.nanoTime()
        val targetFrameNs = 1_000_000_000L / 60L

        while (running) {
            val frameStartNs = System.nanoTime()
            val dt = ((frameStartNs - lastTimeNs) / 1_000_000_000.0).toFloat()
            lastTimeNs = frameStartNs

            engine.update(dt)

            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    synchronized(holder) {
                        engine.render(canvas)
                    }
                }
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (_: Exception) {
                        // Surface may have been torn down mid-frame
                    }
                }
            }

            val elapsedNs = System.nanoTime() - frameStartNs
            val sleepMs = (targetFrameNs - elapsedNs) / 1_000_000L
            if (sleepMs > 1L) {
                try {
                    Thread.sleep(sleepMs)
                } catch (_: InterruptedException) {
                    // Ignore wakeup
                }
            }
        }
    }

    fun release() {
        pauseLoop()
        engine.release()
    }
}
