package com.racinggame.engine

import android.content.Context
import android.graphics.*
import kotlin.math.*

/**
 * مدير المضامير - ينشئ ويدير مسارات السباق
 */
class TrackManager(private val context: Context) {

    lateinit var currentTrack: Track
    private val trackGenerators = mutableMapOf<TrackType, () -> Track>()

    init {
        initializeTrackGenerators()
    }

    private fun initializeTrackGenerators() {
        trackGenerators[TrackType.CITY_CIRCUIT] = { generateCityCircuit() }
        trackGenerators[TrackType.DESERT] = { generateDesertTrack() }
        trackGenerators[TrackType.MOUNTAIN] = { generateMountainTrack() }
        trackGenerators[TrackType.COASTAL] = { generateCoastalTrack() }
        trackGenerators[TrackType.INDUSTRIAL] = { generateIndustrialTrack() }
    }

    fun loadTrack(type: TrackType) {
        val generator = trackGenerators[type] ?: trackGenerators[TrackType.CITY_CIRCUIT]!!
        currentTrack = generator()
    }

    fun update(deltaTime: Float, car: CarManager.Car) {
        // Update dynamic track elements (weather, time of day, etc.)
    }

    private fun generateCityCircuit(): Track {
        val trackWidth = 120f
        val path = Path()
        val leftBorder = Path()
        val rightBorder = Path()
        val checkpoints = mutableListOf<Bounds>()
        val boundaries = mutableListOf<Bounds>()

        // City circuit - figure 8 with city blocks
        val centerX = 0f
        val centerY = 0f
        val radius1 = 400f
        val radius2 = 300f

        // Build track using bezier curves for smooth corners
        val points = mutableListOf<Vector2>()

        // Outer loop
        for (i in 0..36) {
            val angle = i * 2 * PI / 36 - PI / 2
            var r = radius1
            // Add some variation for city blocks
            if (i % 9 == 0) r = radius1 * 0.8f // Tight corner
            points.add(Vector2(centerX + cos(angle) * r, centerY + sin(angle) * r))
        }

        // Inner loop (figure 8 crossover)
        for (i in 0..24) {
            val angle = i * 2 * PI / 24 + PI / 2
            var r = radius2
            if (i % 6 == 0) r = radius2 * 0.7f
            points.add(Vector2(centerX + cos(angle) * r + 200f, centerY + sin(angle) * r))
        }

        // Create smooth path from points
        createTrackFromPoints(points, trackWidth, path, leftBorder, rightBorder, checkpoints, boundaries)

        val startPos = points[0] + Vector2(0f, -trackWidth / 2f)

        return Track(
            type = TrackType.CITY_CIRCUIT,
            trackPath = path,
            leftBorderPath = leftBorder,
            rightBorderPath = rightBorder,
            checkpoints = checkpoints,
            boundaries = boundaries,
            startPosition = startPos,
            trackWidth = trackWidth,
            totalLength = calculateTrackLength(points),
            bounds = calculateBounds(path)
        )
    }

    private fun generateDesertTrack(): Track {
        val trackWidth = 150f // Wider for off-road
        val path = Path()
        val leftBorder = Path()
        val rightBorder = Path()
        val checkpoints = mutableListOf<Bounds>()
        val boundaries = mutableListOf<Bounds>()

        val points = mutableListOf<Vector2>()

        // Long desert straights with wide sweeping corners
        val segments = listOf(
            Vector2(-800f, -600f), Vector2(800f, -600f),  // Long straight
            Vector2(1000f, -200f), Vector2(1000f, 400f),   // Sweeping right
            Vector2(600f, 800f), Vector2(-600f, 800f),     // Long straight back
            Vector2(-1000f, 400f), Vector2(-1000f, -200f), // Sweeping left
            Vector2(-800f, -600f)                          // Close loop
        )

        // Smooth the segments with bezier curves
        val smoothedPoints = smoothPath(segments, 8)
        createTrackFromPoints(smoothedPoints, trackWidth, path, leftBorder, rightBorder, checkpoints, boundaries)

        val startPos = smoothedPoints[0] + Vector2(0f, -trackWidth / 2f)

        return Track(
            type = TrackType.DESERT,
            trackPath = path,
            leftBorderPath = leftBorder,
            rightBorderPath = rightBorder,
            checkpoints = checkpoints,
            boundaries = boundaries,
            startPosition = startPos,
            trackWidth = trackWidth,
            totalLength = calculateTrackLength(smoothedPoints),
            bounds = calculateBounds(path)
        )
    }

    private fun generateMountainTrack(): Track {
        val trackWidth = 100f // Narrow mountain roads
        val path = Path()
        val leftBorder = Path()
        val rightBorder = Path()
        val checkpoints = mutableListOf<Bounds>()
        val boundaries = mutableListOf<Bounds>()

        val points = mutableListOf<Vector2>()

        // Tight hairpin turns up a mountain
        val hairpins = listOf(
            Vector2(0f, -500f), Vector2(150f, -300f), Vector2(-150f, -100f),
            Vector2(200f, 100f), Vector2(-200f, 300f), Vector2(150f, 500f),
            Vector2(-100f, 700f), Vector2(100f, 900f), Vector2(0f, 1100f),
            Vector2(-150f, 900f), Vector2(150f, 700f), Vector2(-200f, 500f),
            Vector2(200f, 300f), Vector2(-150f, 100f), Vector2(150f, -100f),
            Vector2(-150f, -300f), Vector2(0f, -500f)
        )

        val smoothedPoints = smoothPath(hairpins, 6)
        createTrackFromPoints(smoothedPoints, trackWidth, path, leftBorder, rightBorder, checkpoints, boundaries)

        val startPos = smoothedPoints[0] + Vector2(0f, -trackWidth / 2f)

        return Track(
            type = TrackType.MOUNTAIN,
            trackPath = path,
            leftBorderPath = leftBorder,
            rightBorderPath = rightBorder,
            checkpoints = checkpoints,
            boundaries = boundaries,
            startPosition = startPos,
            trackWidth = trackWidth,
            totalLength = calculateTrackLength(smoothedPoints),
            bounds = calculateBounds(path)
        )
    }

    private fun generateCoastalTrack(): Track {
        val trackWidth = 130f
        val path = Path()
        val leftBorder = Path()
        val rightBorder = Path()
        val checkpoints = mutableListOf<Bounds>()
        val boundaries = mutableListOf<Bounds>()

        val points = mutableListOf<Vector2>()

        // Coastal highway with bridges and tunnels
        val coastalPoints = listOf(
            Vector2(-1000f, 0f), Vector2(-600f, -200f), Vector2(-200f, -300f),
            Vector2(200f, -200f), Vector2(600f, 0f), Vector2(800f, 300f),
            Vector2(600f, 600f), Vector2(200f, 800f), Vector2(-200f, 700f),
            Vector2(-600f, 400f), Vector2(-800f, 0f), Vector2(-1000f, 0f)
        )

        val smoothedPoints = smoothPath(coastalPoints, 10)
        createTrackFromPoints(smoothedPoints, trackWidth, path, leftBorder, rightBorder, checkpoints, boundaries)

        val startPos = smoothedPoints[0] + Vector2(0f, -trackWidth / 2f)

        return Track(
            type = TrackType.COASTAL,
            trackPath = path,
            leftBorderPath = leftBorder,
            rightBorderPath = rightBorder,
            checkpoints = checkpoints,
            boundaries = boundaries,
            startPosition = startPos,
            trackWidth = trackWidth,
            totalLength = calculateTrackLength(smoothedPoints),
            bounds = calculateBounds(path)
        )
    }

    private fun generateIndustrialTrack(): Track {
        val trackWidth = 110f
        val path = Path()
        val leftBorder = Path()
        val rightBorder = Path()
        val checkpoints = mutableListOf<Bounds>()
        val boundaries = mutableListOf<Bounds>()

        val points = mutableListOf<Vector2>()

        // Industrial zone - tight technical corners
        val industrialPoints = listOf(
            Vector2(-400f, -400f), Vector2(400f, -400f), Vector2(500f, -200f),
            Vector2(500f, 200f), Vector2(300f, 400f), Vector2(-300f, 400f),
            Vector2(-500f, 200f), Vector2(-500f, -200f), Vector2(-400f, -400f)
        )

        val smoothedPoints = smoothPath(industrialPoints, 5)
        createTrackFromPoints(smoothedPoints, trackWidth, path, leftBorder, rightBorder, checkpoints, boundaries)

        val startPos = smoothedPoints[0] + Vector2(0f, -trackWidth / 2f)

        return Track(
            type = TrackType.INDUSTRIAL,
            trackPath = path,
            leftBorderPath = leftBorder,
            rightBorderPath = rightBorder,
            checkpoints = checkpoints,
            boundaries = boundaries,
            startPosition = startPos,
            trackWidth = trackWidth,
            totalLength = calculateTrackLength(smoothedPoints),
            bounds = calculateBounds(path)
        )
    }

    private fun createTrackFromPoints(
        points: List<Vector2>,
        trackWidth: Float,
        trackPath: Path,
        leftBorder: Path,
        rightBorder: Path,
        checkpoints: MutableList<Bounds>,
        boundaries: MutableList<Bounds>
    ) {
        if (points.size < 2) return

        val halfWidth = trackWidth / 2f
        val leftPoints = mutableListOf<Vector2>()
        val rightPoints = mutableListOf<Vector2>()

        // Calculate perpendicular offsets for track edges
        for (i in 0 until points.size) {
            val current = points[i]
            val next = points[(i + 1) % points.size]
            val prev = points[(i - 1 + points.size) % points.size]

            val forward = (next - current).normalize()
            val backward = (current - prev).normalize()
            val avgDir = (forward + backward).normalize()

            val perpendicular = Vector2(-avgDir.y, avgDir.x)

            leftPoints.add(current + perpendicular * halfWidth)
            rightPoints.add(current - perpendicular * halfWidth)
        }

        // Build track path (center line)
        trackPath.moveTo(points[0].x, points[0].y)
        for (i in 1 until points.size) {
            val p1 = points[i - 1]
            val p2 = points[i]
            val cp = Vector2((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
            trackPath.quadTo(p1.x, p1.y, cp.x, cp.y)
        }
        trackPath.close()

        // Build left border
        leftBorder.moveTo(leftPoints[0].x, leftPoints[0].y)
        for (i in 1 until leftPoints.size) {
            val p1 = leftPoints[i - 1]
            val p2 = leftPoints[i]
            val cp = Vector2((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
            leftBorder.quadTo(p1.x, p1.y, cp.x, cp.y)
        }
        leftBorder.close()

        // Build right border
        rightBorder.moveTo(rightPoints[0].x, rightPoints[0].y)
        for (i in 1 until rightPoints.size) {
            val p1 = rightPoints[i - 1]
            val p2 = rightPoints[i]
            val cp = Vector2((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
            rightBorder.quadTo(p1.x, p1.y, cp.x, cp.y)
        }
        rightBorder.close()

        // Generate checkpoints (every ~200 pixels along track)
        var distance = 0f
        var lastPoint = points[0]
        for (i in 1 until points.size) {
            val current = points[i]
            val segmentLength = (current - lastPoint).length()
            distance += segmentLength

            if (distance >= 200f) {
                val cp = Bounds(
                    current.x - halfWidth, current.y - 20f,
                    current.x + halfWidth, current.y + 20f
                )
                checkpoints.add(cp)
                distance = 0f
            }
            lastPoint = current
        }

        // Add start/finish checkpoint
        val startCp = Bounds(
            points[0].x - halfWidth, points[0].y - 30f,
            points[0].x + halfWidth, points[0].y + 30f
        )
        checkpoints.add(0, startCp)

        // Boundaries are the track edges expanded
        boundaries.add(Bounds(
            leftPoints.minByOrNull { it.x }!!.x - 50f,
            leftPoints.minByOrNull { it.y }!!.y - 50f,
            rightPoints.maxByOrNull { it.x }!!.x + 50f,
            rightPoints.maxByOrNull { it.y }!!.y + 50f
        ))
    }

    private fun smoothPath(points: List<Vector2>, segmentsPerCurve: Int): List<Vector2> {
        val smoothed = mutableListOf<Vector2>()
        for (i in 0 until points.size - 1) {
            val p0 = points[i]
            val p1 = points[(i + 1) % points.size]
            val p2 = points[(i + 2) % points.size]
            val p3 = points[(i + 3) % points.size]

            for (j in 0 until segmentsPerCurve) {
                val t = j / segmentsPerCurve.toFloat()
                val tt = t * t
                val ttt = tt * t

                // Catmull-Rom spline
                val x = 0.5f * ((2 * p1.x) +
                    (-p0.x + p2.x) * t +
                    (2 * p0.x - 5 * p1.x + 4 * p2.x - p3.x) * tt +
                    (-p0.x + 3 * p1.x - 3 * p2.x + p3.x) * ttt)

                val y = 0.5f * ((2 * p1.y) +
                    (-p0.y + p2.y) * t +
                    (2 * p0.y - 5 * p1.y + 4 * p2.y - p3.y) * tt +
                    (-p0.y + 3 * p1.y - 3 * p2.y + p3.y) * ttt)

                smoothed.add(Vector2(x, y))
            }
        }
        return smoothed
    }

    private fun calculateTrackLength(points: List<Vector2>): Float {
        var length = 0f
        for (i in 1 until points.size) {
            length += (points[i] - points[i - 1]).length()
        }
        return length
    }

    private fun calculateBounds(path: Path): Bounds {
        val bounds = RectF()
        path.computeBounds(bounds, true)
        return Bounds(bounds.left, bounds.top, bounds.right, bounds.bottom)
    }

    fun release() {
        currentTrack = Track.EMPTY
    }

    companion object {
        private const val PI = 3.14159265359f
    }
}

data class Track(
    val type: TrackType,
    val trackPath: Path,
    val leftBorderPath: Path,
    val rightBorderPath: Path,
    val checkpoints: List<Bounds>,
    val boundaries: List<Bounds>,
    val startPosition: Vector2,
    val trackWidth: Float,
    val totalLength: Float,
    val bounds: Bounds
) {
    companion object {
        val EMPTY = Track(
            type = TrackType.CITY_CIRCUIT,
            trackPath = Path(),
            leftBorderPath = Path(),
            rightBorderPath = Path(),
            checkpoints = emptyList(),
            boundaries = emptyList(),
            startPosition = Vector2(),
            trackWidth = 0f,
            totalLength = 0f,
            bounds = Bounds(0f, 0f, 0f, 0f)
        )
    }

    fun checkLapComplete(car: CarManager.Car): Boolean {
        // Check if car crossed start/finish line
        if (checkpoints.isEmpty()) return false
        val startLine = checkpoints[0]
        val carBounds = car.getBounds()
        return carBounds.intersects(startLine) && car.passedCheckpoints.size >= checkpoints.size - 1
    }
}