package com.racinggame.engine

import android.content.Context
import android.graphics.*
import android.graphics.Paint.Style
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * محرك الرسم - يتعامل مع رسم المضمار، السيارات، والمؤثرات البصرية
 */
class RenderEngine(private val context: Context) {

    private val trackPaint = Paint().apply {
        isAntiAlias = true
        style = Style.FILL
    }
    private val trackBorderPaint = Paint().apply {
        isAntiAlias = true
        style = Style.STROKE
        strokeWidth = 4f
        color = Color.rgb(80, 80, 80)
    }
    private val checkpointPaint = Paint().apply {
        isAntiAlias = true
        style = Style.FILL
        color = Color.argb(100, 0, 255, 100)
    }
    private val carPaint = Paint().apply {
        isAntiAlias = true
        style = Style.FILL
    }
    private val carOutlinePaint = Paint().apply {
        isAntiAlias = true
        style = Style.STROKE
        strokeWidth = 2f
        color = Color.BLACK
    }
    private val particlePaint = Paint().apply {
        isAntiAlias = true
        style = Style.FILL
    }
    private val shadowPaint = Paint().apply {
        isAntiAlias = true
        style = Style.FILL
        color = Color.argb(80, 0, 0, 0)
    }
    private val grassPaint = Paint().apply {
        isAntiAlias = true
        style = Style.FILL
        color = Color.rgb(30, 80, 30)
    }
    private val sandPaint = Paint().apply {
        isAntiAlias = true
        style = Style.FILL
        color = Color.rgb(200, 180, 120)
    }

    // Shader for gradient track
    private var trackShader: LinearGradient? = null
    private var screenWidth = 0
    private var screenHeight = 0

    // Car textures (generated procedurally)
    private val carBitmaps = mutableMapOf<CarType, Bitmap>()

    fun onSurfaceChanged(width: Int, height: Int) {
        screenWidth = width
        screenHeight = height
        generateCarTextures()
    }

    private fun generateCarTextures() {
        carBitmaps.clear()
        for (type in CarType.values()) {
            carBitmaps[type] = generateCarBitmap(type)
        }
    }

    private fun generateCarBitmap(type: CarType): Bitmap {
        val size = 128
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply {
            isAntiAlias = true
            style = Style.FILL
            color = type.color
        }
        val outlinePaint = Paint().apply {
            isAntiAlias = true
            style = Style.STROKE
            strokeWidth = 3f
            color = Color.rgb(
                max(0, Color.red(type.color) - 40),
                max(0, Color.green(type.color) - 40),
                max(0, Color.blue(type.color) - 40)
            )
        }

        val halfW = size / 2f
        val halfH = size / 2f
        val carLength = size * 0.7f
        val carWidth = size * 0.4f

        val path = Path().apply {
            // Car body
            moveTo(halfW, halfH - carLength * 0.5f) // Front tip
            lineTo(halfW + carWidth * 0.5f, halfH - carLength * 0.2f) // Front right
            lineTo(halfW + carWidth * 0.5f, halfH + carLength * 0.3f) // Rear right
            lineTo(halfW + carWidth * 0.3f, halfH + carLength * 0.5f) // Rear right bottom
            lineTo(halfW - carWidth * 0.3f, halfH + carLength * 0.5f) // Rear left bottom
            lineTo(halfW - carWidth * 0.5f, halfH + carLength * 0.3f) // Rear left
            lineTo(halfW - carWidth * 0.5f, halfH - carLength * 0.2f) // Front left
            close()

            // Windshield
            moveTo(halfW, halfH - carLength * 0.4f)
            lineTo(halfW + carWidth * 0.3f, halfH - carLength * 0.1f)
            lineTo(halfW + carWidth * 0.2f, halfH + carLength * 0.1f)
            lineTo(halfW - carWidth * 0.2f, halfH + carLength * 0.1f)
            lineTo(halfW - carWidth * 0.3f, halfH - carLength * 0.1f)
            close()
        }

        canvas.drawPath(path, paint)
        canvas.drawPath(path, outlinePaint)

        // Add details based on car type
        when (type) {
            CarType.SPORTS_CAR -> {
                // Racing stripes
                val stripePaint = Paint().apply {
                    isAntiAlias = true
                    style = Style.FILL
                    color = Color.WHITE
                }
                canvas.drawRect(
                    halfW - 2f, halfH - carLength * 0.5f,
                    halfW + 2f, halfH + carLength * 0.5f,
                    stripePaint
                )
            }
            CarType.MUSCLE_CAR -> {
                // Hood scoop
                val scoopPaint = Paint().apply {
                    isAntiAlias = true
                    style = Style.FILL
                    color = Color.BLACK
                }
                canvas.drawRect(
                    halfW - 8f, halfH - carLength * 0.3f,
                    halfW + 8f, halfH - carLength * 0.1f,
                    scoopPaint
                )
            }
            CarType.SUPERCAR -> {
                // Neon glow effect
                val glowPaint = Paint().apply {
                    isAntiAlias = true
                    style = Style.STROKE
                    strokeWidth = 4f
                    color = Color.argb(150, 0, 255, 255)
                    setShadowLayer(10f, 0f, 0f, Color.argb(200, 0, 255, 255))
                }
                canvas.drawPath(path, glowPaint)
            }
        }

        return bitmap
    }

    fun renderTrack(canvas: Canvas, track: Track, camera: Camera) {
        // Draw grass/sand background
        val bgRect = RectF(
            track.bounds.left - 500, track.bounds.top - 500,
            track.bounds.right + 500, track.bounds.bottom + 500
        )
        canvas.drawRect(bgRect, if (track.type == TrackType.DESERT) sandPaint else grassPaint)

        // Draw track surface
        trackPaint.shader = trackShader
        canvas.drawPath(track.trackPath, trackPaint)

        // Draw track borders
        canvas.drawPath(track.leftBorderPath, trackBorderPaint)
        canvas.drawPath(track.rightBorderPath, trackBorderPaint)

        // Draw checkpoints
        for (checkpoint in track.checkpoints) {
            canvas.drawRect(checkpoint.left, checkpoint.top, checkpoint.right, checkpoint.bottom, checkpointPaint)
        }

        // Draw start/finish line
        val startLinePaint = Paint().apply {
            isAntiAlias = true
            style = Style.STROKE
            strokeWidth = 6f
            color = Color.WHITE
            pathEffect = DashPathEffect(floatArrayOf(20f, 10f), 0f)
        }
        canvas.drawLine(
            track.startPosition.x - track.trackWidth / 2f, track.startPosition.y,
            track.startPosition.x + track.trackWidth / 2f, track.startPosition.y,
            startLinePaint
        )
    }

    fun renderCar(canvas: Canvas, car: Car, camera: Camera) {
        canvas.save()
        canvas.translate(car.position.x, car.position.y)
        canvas.rotate(car.rotation * 180f / PI.toFloat())

        // Draw shadow
        val shadowOffset = 8f * camera.zoom
        canvas.drawRect(
            -car.width / 2f + shadowOffset, -car.length / 2f + shadowOffset,
            car.width / 2f + shadowOffset, car.length / 2f + shadowOffset,
            shadowPaint
        )

        // Draw car bitmap
        val bitmap = carBitmaps[car.type] ?: return
        val destRect = RectF(-car.width / 2f, -car.length / 2f, car.width / 2f, car.length / 2f)
        canvas.drawBitmap(bitmap, null, destRect, carPaint)

        // Draw nitro glow
        if (car.nitroActive) {
            val nitroPaint = Paint().apply {
                isAntiAlias = true
                style = Style.FILL
                color = Color.argb(100, 0, 200, 255)
                setShadowLayer(20f * camera.zoom, 0f, 0f, Color.argb(150, 0, 200, 255))
            }
            val rearRect = RectF(
                -car.width * 0.3f, car.length * 0.4f,
                car.width * 0.3f, car.length * 0.5f
            )
            canvas.drawRect(rearRect, nitroPaint)
        }

        canvas.restore()
    }

    fun drawParticle(canvas: Canvas, particle: PhysicsEngine.Particle, camera: Camera) {
        particlePaint.color = particle.color
        particlePaint.alpha = (particle.alpha * 255).toInt()

        val size = particle.type.size * camera.zoom
        canvas.drawCircle(
            particle.position.x, particle.position.y,
            size, particlePaint
        )
    }

    fun release() {
        for (bitmap in carBitmaps.values) {
            bitmap.recycle()
        }
        carBitmaps.clear()
    }

    companion object {
        const val TAG = "RenderEngine"
        private const val PI = 3.14159265359f
    }
}

/**
 * أنواع السيارات
 */
enum class CarType(
    val name: String,
    val color: Int,
    val maxSpeed: Float,
    val acceleration: Float,
    val handling: Float,
    val nitroCapacity: Float
) {
    SPORTS_CAR("سيارة رياضية", Color.rgb(229, 57, 53), 280f, 8.5f, 0.85f, 100f),
    MUSCLE_CAR("عضلية", Color.rgb(255, 152, 0), 260f, 9.0f, 0.7f, 80f),
    SUPERCAR("سوبركار", Color.rgb(156, 39, 176), 320f, 7.5f, 0.9f, 120f),
    DRIFT_CAR("انجراف", Color.rgb(33, 150, 243), 240f, 7.0f, 1.0f, 90f),
    TRUCK("شاحنة", Color.rgb(121, 85, 72), 200f, 5.0f, 0.5f, 60f)
}

/**
 * أنواع المضامير
 */
enum class TrackType(
    val name: String,
    val laps: Int,
    val difficulty: Int
) {
    CITY_CIRCUIT("حلبة المدينة", 3, 1),
    DESERT("الصحراء", 4, 2),
    MOUNTAIN("الجبل", 5, 3),
    COASTAL("الساحل", 3, 2),
    INDUSTRIAL("الصناعية", 4, 3)
}