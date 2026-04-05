package com.example.dodgedash

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.random.Random

class GameView(context: Context) : View(context) {

    private val backgroundPaint = Paint().apply { color = Color.parseColor("#0B1020") }
    private val playerPaint = Paint().apply { color = Color.parseColor("#4FD1C5") }
    private val obstaclePaint = Paint().apply { color = Color.parseColor("#F56565") }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 56f
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B8C1EC")
        textSize = 40f
    }

    private val player = RectF()
    private val obstacles = mutableListOf<RectF>()

    private var playerSize = 0f
    private var obstacleSize = 0f
    private var playerX = 0f
    private var playerY = 0f

    private var score = 0
    private var bestScore = 0
    private var running = false
    private var gameOver = false

    private var fallSpeed = 480f
    private var spawnIntervalMs = 700L

    private var lastFrameTime = SystemClock.elapsedRealtime()
    private var lastSpawnTime = lastFrameTime

    init {
        isClickable = true
        isFocusable = true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        playerSize = w * 0.14f
        obstacleSize = w * 0.12f
        resetGame()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)

        drawObstacles(canvas)
        canvas.drawRoundRect(player, 24f, 24f, playerPaint)

        canvas.drawText("Score: $score", 40f, 80f, textPaint)
        canvas.drawText("Best: $bestScore", 40f, 140f, hintPaint)

        if (!running && !gameOver) {
            drawCenteredText(canvas, "Tap to Start", height * 0.5f, textPaint)
            drawCenteredText(canvas, "Drag left/right to dodge", height * 0.58f, hintPaint)
        }

        if (gameOver) {
            drawCenteredText(canvas, "Game Over", height * 0.45f, textPaint)
            drawCenteredText(canvas, "Tap to Restart", height * 0.53f, hintPaint)
        }

        if (running) {
            update()
            postInvalidateOnAnimation()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (gameOver) {
                    resetGame()
                    running = true
                    invalidate()
                    return true
                }

                if (!running) {
                    running = true
                    lastFrameTime = SystemClock.elapsedRealtime()
                    lastSpawnTime = lastFrameTime
                    invalidate()
                    return true
                }
            }

            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_DOWN -> {
                playerX = event.x - playerSize / 2f
                playerX = playerX.coerceIn(0f, width - playerSize)
                syncPlayerRect()
            }
        }

        return true
    }

    private fun update() {
        val now = SystemClock.elapsedRealtime()
        val deltaSec = (now - lastFrameTime).coerceAtMost(40L) / 1000f
        lastFrameTime = now

        if (now - lastSpawnTime >= spawnIntervalMs) {
            spawnObstacle()
            lastSpawnTime = now
        }

        val iterator = obstacles.iterator()
        while (iterator.hasNext()) {
            val obstacle = iterator.next()
            obstacle.offset(0f, fallSpeed * deltaSec)

            if (RectF.intersects(obstacle, player)) {
                running = false
                gameOver = true
                bestScore = max(bestScore, score)
                return
            }

            if (obstacle.top > height) {
                iterator.remove()
                score += 1
                if (score % 10 == 0) {
                    increaseDifficulty()
                }
            }
        }
    }

    private fun increaseDifficulty() {
        fallSpeed += 60f
        spawnIntervalMs = (spawnIntervalMs - 40L).coerceAtLeast(280L)
    }

    private fun spawnObstacle() {
        val left = Random.nextFloat() * (width - obstacleSize)
        val obstacle = RectF(left, -obstacleSize, left + obstacleSize, 0f)
        obstacles.add(obstacle)
    }

    private fun drawObstacles(canvas: Canvas) {
        obstacles.forEach { obstacle ->
            canvas.drawRoundRect(obstacle, 16f, 16f, obstaclePaint)
        }
    }

    private fun resetGame() {
        obstacles.clear()
        score = 0
        running = false
        gameOver = false
        fallSpeed = 480f
        spawnIntervalMs = 700L

        playerX = (width - playerSize) / 2f
        playerY = height - playerSize - 80f
        syncPlayerRect()

        lastFrameTime = SystemClock.elapsedRealtime()
        lastSpawnTime = lastFrameTime
    }

    private fun syncPlayerRect() {
        player.set(playerX, playerY, playerX + playerSize, playerY + playerSize)
    }

    private fun drawCenteredText(canvas: Canvas, text: String, y: Float, paint: Paint) {
        val x = (width - paint.measureText(text)) / 2f
        canvas.drawText(text, x, y, paint)
    }
}
