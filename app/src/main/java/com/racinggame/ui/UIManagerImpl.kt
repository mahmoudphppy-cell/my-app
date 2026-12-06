package com.racinggame.ui

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import com.racinggame.R
import com.racinggame.engine.*

/**
 * تنفيذ واجهة المستخدم - القوائم، HUD، شاشات الفوز والخسارة
 */
class UIManagerImpl(private val context: Context) : UIManager {

    private val titlePaint = Paint().apply {
        isAntiAlias = true
        textSize = 64f
        color = Color.WHITE
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setShadowLayer(8f, 2f, 2f, Color.BLACK)
    }

    private val buttonPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
        color = Color.rgb(229, 57, 53)
        setShadowLayer(6f, 2f, 2f, Color.argb(100, 0, 0, 0))
    }

    private val buttonTextPaint = Paint().apply {
        isAntiAlias = true
        textSize = 32f
        color = Color.WHITE
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    private val hudPaint = Paint().apply {
        isAntiAlias = true
        textSize = 28f
        color = Color.WHITE
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val nitroPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
        color = Color.argb(200, 0, 200, 255)
    }

    private val nitroBgPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
        color = Color.argb(100, 50, 50, 50)
    }

    private val speedometerPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = Color.rgb(255, 152, 0)
    }

    private var screenWidth = 0
    private var screenHeight = 0
    private var buttonRects = mutableMapOf<String, RectF>()

    override fun render(canvas: Canvas, gameState: GameState, car: CarManager.Car, width: Int, height: Int) {
        // HUD - Speedometer
        drawSpeedometer(canvas, car)

        // Nitro bar
        drawNitroBar(canvas, car)

        // Lap info
        canvas.drawText(
            "اللفة: ${gameState.currentLap}/${gameState.totalLaps}",
            20f, 50f,
            hudPaint
        )

        // Race time
        val raceTime = gameState.getRaceTime()
        val seconds = raceTime / 1000
        val millis = raceTime % 1000
        canvas.drawText(
            "الوقت: ${String.format("%02d.%03d", seconds, millis)}",
            width - 300f, 50f,
            hudPaint
        )

        // Best lap
        if (gameState.bestLapTime != Long.MAX_VALUE) {
            val bestSeconds = gameState.bestLapTime / 1000
            val bestMillis = gameState.bestLapTime % 1000
            canvas.drawText(
                "أفضل لفة: ${String.format("%02d.%03d", bestSeconds, bestMillis)}",
                width - 300f, 90f,
                hudPaint
            )
        }

        // Current speed
        canvas.drawText(
            "${car.currentSpeed.toInt()} كم/س",
            20f, 90f,
            hudPaint
        )
    }

    private fun drawSpeedometer(canvas: Canvas, car: CarManager.Car) {
        val centerX = 120f
        val centerY = screenHeight - 120f
        val radius = 80f

        // Background arc
        speedometerPaint.color = Color.rgb(60, 60, 60)
        canvas.drawArc(
            centerX - radius, centerY - radius,
            centerX + radius, centerY + radius,
            135f, 270f, false, speedometerPaint
        )

        // Speed arc
        val speedPercent = min(car.currentSpeed / car.maxSpeed, 1f)
        val sweepAngle = 270f * speedPercent
        speedometerPaint.color = if (speedPercent > 0.8f) Color.RED else Color.rgb(255, 152, 0)
        canvas.drawArc(
            centerX - radius, centerY - radius,
            centerX + radius, centerY + radius,
            135f, sweepAngle, false, speedometerPaint
        )

        // Needle
        val needlePaint = Paint().apply {
            isAntiAlias = true
            strokeWidth = 3f
            color = Color.WHITE
        }
        val needleAngle = 135f + sweepAngle
        val rad = needleAngle * PI / 180f
        val needleX = centerX + cos(rad) * radius * 0.8f
        val needleY = centerY + sin(rad) * radius * 0.8f
        canvas.drawLine(centerX, centerY, needleX, needleY, needlePaint)
    }

    private fun drawNitroBar(canvas: Canvas, car: CarManager.Car) {
        val barWidth = 200f
        val barHeight = 20f
        val x = screenWidth - barWidth - 20f
        val y = screenHeight - barHeight - 20f

        // Background
        canvas.drawRect(x, y, x + barWidth, y + barHeight, nitroBgPaint)

        // Nitro fill
        val nitroPercent = car.nitro / 100f
        canvas.drawRect(x, y, x + barWidth * nitroPercent, y + barHeight, nitroPaint)

        // Label
        canvas.drawText("NITRO", x - 60f, y + barHeight / 2f + 10f, hudPaint)
    }

    override fun renderPauseMenu(canvas: Canvas, width: Int, height: Int) {
        // Dim background
        val dimPaint = Paint().apply {
            color = Color.argb(150, 0, 0, 0)
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dimPaint)

        // Menu panel
        val panelWidth = 400f
        val panelHeight = 300f
        val panelLeft = (width - panelWidth) / 2f
        val panelTop = (height - panelHeight) / 2f

        canvas.drawRoundRect(
            panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight,
            20f, 20f, buttonPaint
        )

        // Title
        titlePaint.textSize = 48f
        canvas.drawText("إيقاف مؤقت", panelLeft + panelWidth / 2f, panelTop + 80f, titlePaint)

        // Buttons
        val buttonHeight = 60f
        val buttonSpacing = 20f
        val startY = panelTop + 140f

        val buttons = listOf(
            "استمرار" to UIManager.PauseAction.RESUME,
            "إعادة البدء" to UIManager.PauseAction.RESTART,
            "العودة للقائمة" to UIManager.PauseAction.QUIT
        )

        for ((i, (label, action)) in buttons.withIndex()) {
            val btnTop = startY + i * (buttonHeight + buttonSpacing)
            val btnRect = RectF(panelLeft + 50f, btnTop, panelLeft + panelWidth - 50f, btnTop + buttonHeight)
            canvas.drawRoundRect(btnRect, 10f, 10f, buttonPaint)
            canvas.drawText(label, btnRect.centerX(), btnRect.centerY() + 10f, buttonTextPaint)
            buttonRects["pause_$i"] = btnRect
        }
    }

    override fun renderCountdown(canvas: Canvas, value: Int, width: Int, height: Int) {
        // Dim background
        val dimPaint = Paint().apply {
            color = Color.argb(100, 0, 0, 0)
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dimPaint)

        // Countdown number
        titlePaint.textSize = 200f
        titlePaint.color = Color.rgb(255, 152, 0)
        canvas.drawText(value.toString(), width / 2f - 60f, height / 2f + 60f, titlePaint)

        // "Get Ready" text
        titlePaint.textSize = 48f
        titlePaint.color = Color.WHITE
        canvas.drawText("استعد!", width / 2f - 100f, height / 2f - 100f, titlePaint)
    }

    override fun renderRaceComplete(canvas: Canvas, gameState: GameState, width: Int, height: Int) {
        // Dim background
        val dimPaint = Paint().apply {
            color = Color.argb(180, 0, 0, 0)
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dimPaint)

        // Result panel
        val panelWidth = 500f
        val panelHeight = 400f
        val panelLeft = (width - panelWidth) / 2f
        val panelTop = (height - panelHeight) / 2f

        canvas.drawRoundRect(
            panelLeft, panelTop, panelLeft + panelWidth, panelTop + panelHeight,
            20f, 20f, buttonPaint
        )

        // Title
        titlePaint.textSize = 60f
        titlePaint.color = Color.rgb(255, 215, 0)
        canvas.drawText("انتهى السباق!", panelLeft + panelWidth / 2f - 180f, panelTop + 100f, titlePaint)

        // Race time
        val raceTime = gameState.getRaceTime()
        val seconds = raceTime / 1000
        val millis = raceTime % 1000
        titlePaint.textSize = 36f
        titlePaint.color = Color.WHITE
        canvas.drawText("الوقت الكلي: ${String.format("%02d.%03d", seconds, millis)}", panelLeft + 50f, panelTop + 200f, titlePaint)

        // Best lap
        if (gameState.bestLapTime != Long.MAX_VALUE) {
            val bestSeconds = gameState.bestLapTime / 1000
            val bestMillis = gameState.bestLapTime % 1000
            canvas.drawText("أفضل لفة: ${String.format("%02d.%03d", bestSeconds, bestMillis)}", panelLeft + 50f, panelTop + 260f, titlePaint)
        }

        // Continue button
        val btnRect = RectF(panelLeft + 50f, panelTop + 320f, panelLeft + panelWidth - 50f, panelTop + 380f)
        canvas.drawRoundRect(btnRect, 10f, 10f, buttonPaint)
        canvas.drawText("العودة للقائمة", btnRect.centerX(), btnRect.centerY() + 10f, buttonTextPaint)
        buttonRects["race_complete"] = btnRect
    }

    override fun renderMainMenu(canvas: Canvas, width: Int, height: Int) {
        // Background gradient
        val gradient = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            Color.rgb(18, 18, 18), Color.rgb(50, 50, 50),
            android.graphics.Shader.TileMode.CLAMP
        )
        val bgPaint = Paint().apply { shader = gradient }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Title
        titlePaint.textSize = 80f
        titlePaint.color = Color.rgb(229, 57, 53)
        canvas.drawText("لعبة السباق", width / 2f - 250f, height / 3f, titlePaint)

        // Subtitle
        titlePaint.textSize = 36f
        titlePaint.color = Color.WHITE
        canvas.drawText("Pro Racing Game", width / 2f - 120f, height / 3f + 60f, titlePaint)

        // Buttons
        val buttonHeight = 70f
        val buttonSpacing = 20f
        val startY = height / 2f

        val buttons = listOf(
            "ابدأ السباق" to UIManager.MenuAction.START,
            "الإعدادات" to UIManager.MenuAction.SETTINGS,
            "المتصدرين" to UIManager.MenuAction.LEADERBOARD,
            "خروج" to UIManager.MenuAction.EXIT
        )

        for ((i, (label, action)) in buttons.withIndex()) {
            val btnTop = startY + i * (buttonHeight + buttonSpacing)
            val btnRect = RectF(width / 2f - 200f, btnTop, width / 2f + 200f, btnTop + buttonHeight)
            canvas.drawRoundRect(btnRect, 15f, 15f, buttonPaint)
            canvas.drawText(label, btnRect.centerX(), btnRect.centerY() + 10f, buttonTextPaint)
            buttonRects["menu_$i"] = btnRect
        }
    }

    override fun onScreenResize(width: Int, height: Int) {
        screenWidth = width
        screenHeight = height
        buttonRects.clear()
    }

    override fun handleMenuTouch(event: MotionEvent, width: Int, height: Int, callback: (UIManager.MenuAction) -> Unit) {
        if (event.actionMasked != MotionEvent.ACTION_UP) return

        val x = event.x
        val y = event.y

        for (i in 0 until 4) {
            val rect = buttonRects["menu_$i"]
            if (rect != null && rect.contains(x, y)) {
                val actions = listOf(
                    UIManager.MenuAction.START,
                    UIManager.MenuAction.SETTINGS,
                    UIManager.MenuAction.LEADERBOARD,
                    UIManager.MenuAction.EXIT
                )
                callback(actions[i])
                return
            }
        }
    }

    override fun handlePauseTouch(event: MotionEvent, width: Int, height: Int, callback: (UIManager.PauseAction) -> Unit) {
        if (event.actionMasked != MotionEvent.ACTION_UP) return

        val x = event.x
        val y = event.y

        for (i in 0 until 3) {
            val rect = buttonRects["pause_$i"]
            if (rect != null && rect.contains(x, y)) {
                val actions = listOf(
                    UIManager.PauseAction.RESUME,
                    UIManager.PauseAction.RESTART,
                    UIManager.PauseAction.QUIT
                )
                callback(actions[i])
                return
            }
        }
    }

    override fun handleRaceCompleteTouch(event: MotionEvent, width: Int, height: Int, callback: () -> Unit) {
        if (event.actionMasked != MotionEvent.ACTION_UP) return

        val x = event.x
        val y = event.y
        val rect = buttonRects["race_complete"]
        if (rect != null && rect.contains(x, y)) {
            callback()
        }
    }

    companion object {
        private const val PI = 3.14159265359f
    }
}