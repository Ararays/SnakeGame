package com.example.snakegame

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.random.Random

class GameView(context: Context, attrs: AttributeSet?) :
    SurfaceView(context, attrs),
    Runnable {

    // ============================================================
    // РАЗМЕРЫ ИГРОВОГО ПОЛЯ
    // ============================================================
    private val GRID_SIZE = 20
    private var cellSize = 0f
    private var offsetX = 0f
    private var offsetY = 0f

    // ============================================================
    // ЗМЕЙКА И ЕДА
    // ============================================================
    private val snake = mutableListOf<Pair<Int, Int>>()
    private var foodX = 0
    private var foodY = 0
    private var direction = Direction.RIGHT
    private var nextDirection = Direction.RIGHT

    // ============================================================
    // ПАРАМЕТРЫ ИГРЫ
    // ============================================================
    private var score = 0
    private var gameOver = false
    private var gameWin = false
    private var moveCounter = 0
    private val MOVE_DELAY = 10

    // ============================================================
    // КИСТИ ДЛЯ РИСОВАНИЯ
    // ============================================================
    private val fieldPaint = Paint().apply {
        color = Color.parseColor("#1B263B")
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint().apply {
        color = Color.parseColor("#00E5FF")
        style = Paint.Style.STROKE
        strokeWidth = 6f
        isAntiAlias = true
    }
    private val gridPaint = Paint().apply {
        color = Color.parseColor("#33FFFFFF")
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }
    private val snakePaint = Paint().apply {
        color = Color.parseColor("#4CAF50")
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    private val headPaint = Paint().apply {
        color = Color.parseColor("#C6FF00")
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    private val foodPaint = Paint().apply {
        color = Color.parseColor("#F44336")
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    private val scorePaint = Paint().apply {
        color = Color.WHITE
        textSize = 60f
        isAntiAlias = true
        typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(8f, 4f, 4f, Color.BLACK)
    }
    private val gameOverPaint = Paint().apply {
        color = Color.parseColor("#F44336")
        textSize = 100f
        isAntiAlias = true
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
        setShadowLayer(10f, 5f, 5f, Color.BLACK)
    }
    private val overlayPaint = Paint().apply {
        color = Color.parseColor("#CC000000")
        style = Paint.Style.FILL
    }
    private val redBorderPaint = Paint().apply {
        color = Color.parseColor("#F44336")
        style = Paint.Style.STROKE
        strokeWidth = 8f
    }

    private var thread: Thread? = null
    private var isRunning = false

    init {
        post {
            val topMargin = 200f
            val bottomMargin = 100f
            val availableHeight = height - topMargin - bottomMargin
            val fieldSize = Math.min(width.toFloat(), availableHeight)
            cellSize = fieldSize / GRID_SIZE
            offsetX = (width - fieldSize) / 2f
            offsetY = topMargin

            // Змейка из 3 сегментов в центре поля
            snake.clear()
            snake.add(Pair(10, 10))
            snake.add(Pair(9, 10))
            snake.add(Pair(8, 10))
            spawnFood()
        }

        holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                startGame()
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                stopGame()
            }
        })
    }

    private fun startGame() {
        if (thread == null) {
            isRunning = true
            thread = Thread(this)
            thread?.start()
        }
    }

    private fun stopGame() {
        isRunning = false
        thread?.join()
        thread = null
    }

    override fun run() {
        while (isRunning) {
            if (!gameOver && !gameWin) {
                update()
            }
            draw()
            try {
                Thread.sleep(16)
            } catch (e: InterruptedException) {
                e.printStackTrace()
            }
        }
    }

    private fun update() {
        moveCounter++
        if (moveCounter < MOVE_DELAY) return
        moveCounter = 0

        if (snake.isEmpty()) return
        direction = nextDirection
        val head = snake[0]
        val newHead = when (direction) {
            Direction.UP -> Pair(head.first, head.second - 1)
            Direction.DOWN -> Pair(head.first, head.second + 1)
            Direction.LEFT -> Pair(head.first - 1, head.second)
            Direction.RIGHT -> Pair(head.first + 1, head.second)
        }

        // Выход за границы
        if (newHead.first < 0 || newHead.first >= GRID_SIZE ||
            newHead.second < 0 || newHead.second >= GRID_SIZE
        ) {
            gameOver = true
            return
        }

        // Столкновение с телом
        if (snake.contains(newHead)) {
            gameOver = true
            return
        }

        snake.add(0, newHead)

        if (newHead.first == foodX && newHead.second == foodY) {
            score++
            if (snake.size == GRID_SIZE * GRID_SIZE) {
                gameWin = true
            } else {
                spawnFood()
            }
        } else {
            snake.removeAt(snake.size - 1)
        }
    }

    private fun spawnFood() {
        do {
            foodX = Random.nextInt(GRID_SIZE)
            foodY = Random.nextInt(GRID_SIZE)
        } while (snake.contains(Pair(foodX, foodY)))
    }

    private fun draw() {
        val holder = holder ?: return
        val canvas = holder.lockCanvas() ?: return

        canvas.drawColor(Color.parseColor("#0D1B2A"))

        val fieldRight = offsetX + GRID_SIZE * cellSize
        val fieldBottom = offsetY + GRID_SIZE * cellSize

        // Фон и рамка поля
        canvas.drawRect(offsetX, offsetY, fieldRight, fieldBottom, fieldPaint)
        canvas.drawRect(offsetX, offsetY, fieldRight, fieldBottom, borderPaint)

        // Счёт
        canvas.drawText("Счёт: $score", offsetX + 20f, offsetY - 40f, scorePaint)

        // Сетка
        for (i in 0..GRID_SIZE) {
            val x = offsetX + i * cellSize
            val y = offsetY + i * cellSize
            canvas.drawLine(x, offsetY, x, fieldBottom, gridPaint)
            canvas.drawLine(offsetX, y, fieldRight, y, gridPaint)
        }

        // Еда
        val fcx = offsetX + foodX * cellSize + cellSize / 2
        val fcy = offsetY + foodY * cellSize + cellSize / 2
        canvas.drawCircle(fcx, fcy, cellSize / 2 - 4f, foodPaint)

        // Змейка
        for ((index, segment) in snake.withIndex()) {
            val left = offsetX + segment.first * cellSize
            val top = offsetY + segment.second * cellSize
            val paint = if (index == 0) headPaint else snakePaint
            canvas.drawRoundRect(
                left + 2f, top + 2f, left + cellSize - 2f, top + cellSize - 2f,
                10f, 10f, paint
            )
        }

        // Game Over
        if (gameOver) {
            val centerX = offsetX + GRID_SIZE * cellSize / 2
            val centerY = offsetY + GRID_SIZE * cellSize / 2
            canvas.drawRect(centerX - 400f, centerY - 100f, centerX + 400f, centerY + 100f, overlayPaint)
            canvas.drawRect(centerX - 400f, centerY - 100f, centerX + 400f, centerY + 100f, redBorderPaint)
            canvas.drawText("GAME OVER", centerX, centerY + 30f, gameOverPaint)
        }

        holder.unlockCanvasAndPost(canvas)
    }

    private var touchStartX = 0f
    private var touchStartY = 0f

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                touchStartX = event.x
                touchStartY = event.y
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.x - touchStartX
                val dy = event.y - touchStartY
                if (Math.abs(dx) > Math.abs(dy)) {
                    if (dx > 0 && direction != Direction.LEFT) nextDirection = Direction.RIGHT
                    else if (dx < 0 && direction != Direction.RIGHT) nextDirection = Direction.LEFT
                } else {
                    if (dy > 0 && direction != Direction.UP) nextDirection = Direction.DOWN
                    else if (dy < 0 && direction != Direction.DOWN) nextDirection = Direction.UP
                }
            }
        }
        return true
    }
}
