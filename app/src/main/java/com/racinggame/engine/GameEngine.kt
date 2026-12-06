package com.racinggame.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.racinggame.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * محرك اللعبة الرئيسي - يدير حلقة اللعبة والرسم والتحديث
 */
class GameEngine(context: Context, attrs: AttributeSet) : SurfaceView(context, attrs), SurfaceHolder.Callback, Runnable {

    private var gameThread: Thread? = null
    private val isRunning = AtomicBoolean(false)
    private val surfaceHolder: SurfaceHolder = holder.apply { addCallback(this) }

    // Game state
    private lateinit var gameState: GameState
    private lateinit var inputManager: InputManager
    private lateinit var physicsEngine: PhysicsEngine
    private lateinit var renderEngine: RenderEngine
    private lateinit var audioEngine: AudioEngine
    private lateinit var carManager: CarManager
    private lateinit var trackManager: TrackManager
    private lateinit var camera: Camera
    private lateinit var uiManager: UIManager

    // Timing
    private var lastFrameTime: Long = System.nanoTime()
    private val targetFPS = 60
    private val frameTimeNanos = 1_000_000_000L / targetFPS

    // Screen dimensions
    private var screenWidth = 0
    private var screenHeight = 0

    init {
        setFocusable(true)
        initializeGame()
    }

    private fun initializeGame() {
        gameState = GameState()
        inputManager = InputManager()
        physicsEngine = PhysicsEngine()
        renderEngine = RenderEngine(context)
        audioEngine = AudioEngine(context)
        carManager = CarManager(context)
        trackManager = TrackManager(context)
        camera = Camera()
        uiManager = UIManager(context)

        // Load initial track and car
        trackManager.loadTrack(TrackType.CITY_CIRCUIT)
        carManager.selectCar(CarType.SPORTS_CAR)

        audioEngine.playMusic(AudioEngine.MusicTrack.MENU_THEME)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        isRunning.set(true)
        gameThread = Thread(this).apply { start() }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        screenWidth = width
        screenHeight = height
        camera.setViewport(width, height)
        renderEngine.onSurfaceChanged(width, height)
        uiManager.onScreenResize(width, height)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        isRunning.set(false)
        gameThread?.join()
        cleanup()
    }

    override fun run() {
        while (isRunning.get()) {
            val frameStart = System.nanoTime()
            val deltaTime = (frameStart - lastFrameTime) / 1_000_000_000.0f
            lastFrameTime = frameStart

            update(deltaTime)
            draw()

            // Frame rate limiting
            val frameEnd = System.nanoTime()
            val frameDuration = frameEnd - frameStart
            val sleepTime = (frameTimeNanos - frameDuration) / 1_000_000L

            if (sleepTime > 0) {
                try {
                    Thread.sleep(sleepTime)
                } catch (e: InterruptedException) {
                    Thread.currentThread().interrupt()
                    break
                }
            }
        }
    }

    private fun update(deltaTime: Float) {
        val clampedDelta = min(deltaTime, 1f / 30f) // Cap at 30 FPS minimum

        when (gameState.currentState) {
            GameState.State.PLAYING -> {
                inputManager.update()
                carManager.update(clampedDelta, inputManager)
                physicsEngine.update(clampedDelta, carManager.playerCar, trackManager.currentTrack)
                trackManager.update(clampedDelta, carManager.playerCar)
                camera.update(carManager.playerCar)
                gameState.updateRaceProgress(carManager.playerCar, trackManager.currentTrack)

                // Check win/lose conditions
                if (gameState.isRaceComplete) {
                    gameState.currentState = GameState.State.RACE_COMPLETE
                    audioEngine.playSound(AudioEngine.SoundEffect.VICTORY)
                }
            }
            GameState.State.PAUSED -> {
                // Handle pause menu input
            }
            GameState.State.COUNTDOWN -> {
                gameState.updateCountdown(clampedDelta)
            }
        }
    }

    private fun draw() {
        val canvas = surfaceHolder.lockCanvas() ?: return
        try {
            canvas.drawColor(0xFF121212.toInt())

            // Apply camera transformation
            canvas.save()
            canvas.translate(-camera.position.x + screenWidth / 2f, -camera.position.y + screenHeight / 2f)

            // Render track
            renderEngine.renderTrack(canvas, trackManager.currentTrack, camera)

            // Render cars
            carManager.render(canvas, renderEngine, camera)

            // Render particles/effects
            physicsEngine.renderParticles(canvas, renderEngine, camera)

            canvas.restore()

            // Render UI (HUD)
            uiManager.render(canvas, gameState, carManager.playerCar, screenWidth, screenHeight)

            // Render pause/menu overlays
            when (gameState.currentState) {
                GameState.State.PAUSED -> uiManager.renderPauseMenu(canvas, screenWidth, screenHeight)
                GameState.State.COUNTDOWN -> uiManager.renderCountdown(canvas, gameState.countdownValue, screenWidth, screenHeight)
                GameState.State.RACE_COMPLETE -> uiManager.renderRaceComplete(canvas, gameState, screenWidth, screenHeight)
                GameState.State.MENU -> uiManager.renderMainMenu(canvas, screenWidth, screenHeight)
            }
        } finally {
            surfaceHolder.unlockCanvasAndPost(canvas)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        inputManager.onTouchEvent(event, screenWidth, screenHeight)

        when (gameState.currentState) {
            GameState.State.MENU -> {
                uiManager.handleMenuTouch(event, screenWidth, screenHeight) { action ->
                    when (action) {
                        UIManager.MenuAction.START -> startRace()
                        UIManager.MenuAction.SETTINGS -> gameState.currentState = GameState.State.SETTINGS
                        UIManager.MenuAction.LEADERBOARD -> gameState.currentState = GameState.State.LEADERBOARD
                        UIManager.MenuAction.EXIT -> (context as? android.app.Activity)?.finish()
                    }
                }
            }
            GameState.State.PAUSED -> {
                uiManager.handlePauseTouch(event, screenWidth, screenHeight) { action ->
                    when (action) {
                        UIManager.PauseAction.RESUME -> gameState.currentState = GameState.State.PLAYING
                        UIManager.PauseAction.RESTART -> restartRace()
                        UIManager.PauseAction.QUIT -> gameState.currentState = GameState.State.MENU
                    }
                }
            }
            GameState.State.RACE_COMPLETE -> {
                uiManager.handleRaceCompleteTouch(event, screenWidth, screenHeight) {
                    gameState.currentState = GameState.State.MENU
                }
            }
        }
        return true
    }

    private fun startRace() {
        gameState.startRace()
        carManager.resetPlayerCar(trackManager.currentTrack.startPosition)
        physicsEngine.reset()
        audioEngine.playMusic(AudioEngine.MusicTrack.RACE_THEME)
        audioEngine.playSound(AudioEngine.SoundEffect.ENGINE_START)
    }

    private fun restartRace() {
        gameState.reset()
        startRace()
    }

    private fun cleanup() {
        audioEngine.release()
        renderEngine.release()
        carManager.release()
        trackManager.release()
    }

    companion object {
        const val TAG = "GameEngine"
    }
}

/**
 * حالة اللعبة الحالية
 */
class GameState {
    enum class State {
        MENU, COUNTDOWN, PLAYING, PAUSED, RACE_COMPLETE, SETTINGS, LEADERBOARD
    }

    var currentState: State = State.MENU
    var currentLap = 0
    var totalLaps = 3
    var raceStartTime = 0L
    var bestLapTime = Long.MAX_VALUE
    var currentLapStartTime = 0L
    var countdownValue = 3
    var isRaceComplete = false

    fun startRace() {
        currentState = State.COUNTDOWN
        countdownValue = 3
        currentLap = 0
        raceStartTime = System.currentTimeMillis()
        currentLapStartTime = raceStartTime
        isRaceComplete = false
    }

    fun updateCountdown(deltaTime: Float) {
        // Countdown logic handled in UI
    }

    fun updateRaceProgress(car: Car, track: Track) {
        if (currentState != State.PLAYING) return

        // Check lap completion
        if (track.checkLapComplete(car)) {
            currentLap++
            val lapTime = System.currentTimeMillis() - currentLapStartTime
            if (lapTime < bestLapTime) bestLapTime = lapTime
            currentLapStartTime = System.currentTimeMillis()

            if (currentLap >= totalLaps) {
                isRaceComplete = true
            }
        }
    }

    fun getRaceTime(): Long = System.currentTimeMillis() - raceStartTime
    fun getCurrentLapTime(): Long = System.currentTimeMillis() - currentLapStartTime

    fun reset() {
        currentState = State.MENU
        currentLap = 0
        raceStartTime = 0
        bestLapTime = Long.MAX_VALUE
        currentLapStartTime = 0
        countdownValue = 3
        isRaceComplete = false
    }
}

/**
 * مدير الإدخال (اللمس، المستشعرات، إلخ)
 */
class InputManager {
    var steering = 0f
    var acceleration = 0f
    var braking = 0f
    var handbrake = false
    var nitro = false

    private var touchX = 0f
    private var touchY = 0f
    private var screenWidth = 0
    private var screenHeight = 0

    fun update() {
        // Smooth steering return to center
        steering *= 0.9f
    }

    fun onTouchEvent(event: MotionEvent, width: Int, height: Int) {
        screenWidth = width
        screenHeight = height

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val pointerCount = event.pointerCount
                for (i in 0 until pointerCount) {
                    val x = event.getX(i)
                    val y = event.getY(i)

                    // Left side - steering
                    if (x < width * 0.4f) {
                        steering = ((x / (width * 0.4f)) - 0.5f) * 2f
                    }
                    // Right bottom - acceleration/brake
                    else if (x > width * 0.6f && y > height * 0.5f) {
                        acceleration = 1f - (y - height * 0.5f) / (height * 0.5f)
                        braking = 0f
                    }
                    // Right top - brake
                    else if (x > width * 0.6f && y <= height * 0.5f) {
                        braking = 1f - y / (height * 0.5f)
                        acceleration = 0f
                    }
                    // Nitro button area
                    if (x > width * 0.8f && y < height * 0.3f) {
                        nitro = true
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                acceleration = 0f
                braking = 0f
                nitro = false
            }
        }
    }
}

/**
 * الكاميرا تتبع السيارة
 */
class Camera {
    var position = Vector2(0f, 0f)
    var zoom = 1f
    var targetZoom = 1f
    private var viewportWidth = 0f
    private var viewportHeight = 0f

    fun setViewport(width: Int, height: Int) {
        viewportWidth = width.toFloat()
        viewportHeight = height.toFloat()
    }

    fun update(car: Car) {
        // Smooth camera follow
        val targetX = car.position.x + car.velocity.x * 0.5f
        val targetY = car.position.y + car.velocity.y * 0.5f

        position.x += (targetX - position.x) * 0.1f
        position.y += (targetY - position.y) * 0.1f

        // Dynamic zoom based on speed
        val speed = car.velocity.length()
        targetZoom = 1f + (speed / car.maxSpeed) * 0.3f
        zoom += (targetZoom - zoom) * 0.05f
    }
}

/**
 * متجه ثنائي الأبعاد
 */
data class Vector2(var x: Float = 0f, var y: Float = 0f) {
    fun length(): Float = kotlin.math.sqrt(x * x + y * y)
    fun lengthSquared(): Float = x * x + y * y

    operator fun plus(other: Vector2) = Vector2(x + other.x, y + other.y)
    operator fun minus(other: Vector2) = Vector2(x - other.x, y - other.y)
    operator fun times(scalar: Float) = Vector2(x * scalar, y * scalar)
    operator fun div(scalar: Float) = Vector2(x / scalar, y / scalar)

    fun normalize(): Vector2 {
        val len = length()
        return if (len > 0) this / len else Vector2()
    }

    fun dot(other: Vector2): Float = x * other.x + y * other.y

    fun rotate(angle: Float): Vector2 {
        val cos = kotlin.math.cos(angle)
        val sin = kotlin.math.sin(angle)
        return Vector2(x * cos - y * sin, x * sin + y * cos)
    }
}

/**
 * مستطيل للتصادم
 */
data class Bounds(var left: Float, var top: Float, var right: Float, var bottom: Float) {
    fun intersects(other: Bounds): Boolean {
        return left < other.right && right > other.left &&
               top < other.bottom && bottom > other.top
    }

    fun contains(point: Vector2): Boolean {
        return point.x >= left && point.x <= right &&
               point.y >= top && point.y <= bottom
    }
}

/**
 * واجهة للمدير الصوتي
 */
interface AudioEngine {
    enum class MusicTrack { MENU_THEME, RACE_THEME, VICTORY_THEME }
    enum class SoundEffect { ENGINE_START, ENGINE_REV, TIRE_SCREECH, COLLISION, NITRO, VICTORY, COUNTDOWN_BEEP }

    fun playMusic(track: MusicTrack)
    fun playSound(effect: SoundEffect)
    fun setMusicVolume(volume: Float)
    fun setSoundVolume(volume: Float)
    fun pause()
    fun resume()
    fun release()
}

/**
 * واجهة لمدير الواجهة
 */
interface UIManager {
    enum class MenuAction { START, SETTINGS, LEADERBOARD, EXIT }
    enum class PauseAction { RESUME, RESTART, QUIT }

    fun render(canvas: Canvas, gameState: GameState, car: Car, width: Int, height: Int)
    fun renderPauseMenu(canvas: Canvas, width: Int, height: Int)
    fun renderCountdown(canvas: Canvas, value: Int, width: Int, height: Int)
    fun renderRaceComplete(canvas: Canvas, gameState: GameState, width: Int, height: Int)
    fun renderMainMenu(canvas: Canvas, width: Int, height: Int)
    fun onScreenResize(width: Int, height: Int)
    fun handleMenuTouch(event: MotionEvent, width: Int, height: Int, callback: (MenuAction) -> Unit)
    fun handlePauseTouch(event: MotionEvent, width: Int, height: Int, callback: (PauseAction) -> Unit)
    fun handleRaceCompleteTouch(event: MotionEvent, width: Int, height: Int, callback: () -> Unit)
}