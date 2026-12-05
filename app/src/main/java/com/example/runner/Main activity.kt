// Keep the package line that Android Studio generated for YOUR project
// (e.g. package com.yourname.runner) and paste everything below it.
package com.example.runner

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(GameView(this))
    }
}

class GameView(context: Context) : View(context) {

    private val d = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // World
    private var groundY = 0f
    private val size = 44f * d
    private val gravity = 2600f * d
    private val jumpVelocity = -980f * d

    // Player
    private var playerX = 0f
    private var playerY = 0f
    private var velY = 0f
    private var onGround = true

    // Game state
    private val obstacles = mutableListOf<RectF>()
    private var spawnTimer = 1f
    private var speed = 320f * d
    private var score = 0f
    private var best = 0
    private var alive = true
    private var lastTime = 0L

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        groundY = h * 0.75f
        playerX = w * 0.18f
        reset()
    }

    private fun reset() {
        playerY = groundY - size
        velY = 0f
        onGround = true
        obstacles.clear()
        spawnTimer = 1f
        speed = 320f * d
        score = 0f
        alive = true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (!alive) {
                reset()
            } else if (onGround) {
                velY = jumpVelocity
                onGround = false
            }
        }
        return true
    }

    private fun update(dt: Float) {
        if (!alive) return

        score += dt * 10f
        speed += 6f * d * dt // slowly gets faster

        // Player physics
        velY += gravity * dt
        playerY += velY * dt
        if (playerY >= groundY - size) {
            playerY = groundY - size
            velY = 0f
            onGround = true
        }

        // Spawn obstacles
        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            val h = (30f + Random.nextFloat() * 40f) * d
            val w = (24f + Random.nextFloat() * 20f) * d
            obstacles.add(RectF(width.toFloat(), groundY - h, width + w, groundY))
            spawnTimer = 0.9f + Random.nextFloat() * 0.9f
        }

        // Move obstacles and check collisions
        val hitbox = RectF(
            playerX + 6f * d, playerY + 6f * d,
            playerX + size - 6f * d, playerY + size
        )
        val it = obstacles.iterator()
        while (it.hasNext()) {
            val o = it.next()
            o.offset(-speed * dt, 0f)
            if (o.right < 0f) {
                it.remove()
            } else if (RectF.intersects(hitbox, o)) {
                alive = false
                if (score.toInt() > best) best = score.toInt()
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        val now = System.nanoTime()
        if (lastTime == 0L) lastTime = now
        val dt = ((now - lastTime) / 1_000_000_000f).coerceAtMost(0.05f)
        lastTime = now
        update(dt)

        // Background
        canvas.drawColor(Color.rgb(24, 28, 44))

        // Ground
        paint.color = Color.rgb(70, 80, 110)
        canvas.drawRect(0f, groundY, width.toFloat(), height.toFloat(), paint)

        // Player
        paint.color = Color.rgb(255, 200, 60)
        canvas.drawRoundRect(
            RectF(playerX, playerY, playerX + size, playerY + size),
            8f * d, 8f * d, paint
        )

        // Obstacles
        paint.color = Color.rgb(235, 80, 90)
        for (o in obstacles) canvas.drawRect(o, paint)

        // Score
        paint.color = Color.WHITE
        paint.textSize = 22f * d
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("Score ${score.toInt()}   Best $best", 16f * d, 48f * d, paint)

        // Game over message
        if (!alive) {
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = 34f * d
            canvas.drawText("Game over", width / 2f, height * 0.35f, paint)
            paint.textSize = 18f * d
            canvas.drawText("Tap to play again", width / 2f, height * 0.35f + 36f * d, paint)
        }

        postInvalidateOnAnimation()
    }
}
