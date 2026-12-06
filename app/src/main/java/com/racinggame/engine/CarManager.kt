package com.racinggame.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import kotlin.math.*

/**
 * مدير السيارات - يتعامل مع السيارة الرئيسية وسيارات الذكاء الاصطناعي
 */
class CarManager(private val context: Context) {

    lateinit var playerCar: Car
    private val aiCars = mutableListOf<Car>()
    private val carSpecs = mutableMapOf<CarType, CarSpecs>()

    init {
        initializeCarSpecs()
    }

    private fun initializeCarSpecs() {
        carSpecs[CarType.SPORTS_CAR] = CarSpecs(
            mass = 1300f, length = 4.5f, width = 1.9f,
            enginePower = 35000f, brakePower = 45000f,
            maxSteerAngle = 0.6f, dragCoeff = 0.3f,
            nitroCapacity = 100f
        )
        carSpecs[CarType.MUSCLE_CAR] = CarSpecs(
            mass = 1600f, length = 5.0f, width = 2.0f,
            enginePower = 40000f, brakePower = 40000f,
            maxSteerAngle = 0.5f, dragCoeff = 0.35f,
            nitroCapacity = 80f
        )
        carSpecs[CarType.SUPERCAR] = CarSpecs(
            mass = 1200f, length = 4.4f, width = 1.95f,
            enginePower = 50000f, brakePower = 55000f,
            maxSteerAngle = 0.65f, dragCoeff = 0.28f,
            nitroCapacity = 120f
        )
        carSpecs[CarType.DRIFT_CAR] = CarSpecs(
            mass = 1250f, length = 4.3f, width = 1.85f,
            enginePower = 30000f, brakePower = 40000f,
            maxSteerAngle = 0.8f, dragCoeff = 0.32f,
            nitroCapacity = 90f
        )
        carSpecs[CarType.TRUCK] = CarSpecs(
            mass = 3000f, length = 6.0f, width = 2.5f,
            enginePower = 25000f, brakePower = 35000f,
            maxSteerAngle = 0.4f, dragCoeff = 0.5f,
            nitroCapacity = 60f
        )
    }

    fun selectCar(type: CarType) {
        val specs = carSpecs[type] ?: carSpecs[CarType.SPORTS_CAR]!!
        playerCar = Car(
            type = type,
            specs = specs,
            position = Vector2(0f, 0f),
            rotation = 0f,
            input = InputManager()
        )
    }

    fun resetPlayerCar(startPos: Vector2) {
        playerCar.position = startPos
        playerCar.velocity = Vector2()
        playerCar.rotation = -PI / 2 // Facing up
        playerCar.currentSpeed = 0f
        playerCar.nitro = playerCar.specs.nitroCapacity
        playerCar.nitroActive = false
        playerCar.isDrifting = false
        playerCar.passedCheckpoints.clear()
        playerCar.lapTime = 0f
        playerCar.bestLapTime = Float.MAX_VALUE
    }

    fun update(deltaTime: Float, input: InputManager) {
        playerCar.input = input
        updateCarPhysics(playerCar, deltaTime)

        // Update AI cars
        for (aiCar in aiCars) {
            updateAICar(aiCar, deltaTime)
            updateCarPhysics(aiCar, deltaTime)
        }
    }

    private fun updateCarPhysics(car: Car, deltaTime: Float) {
        val specs = car.specs

        // Forward vector
        val forward = Vector2(cos(car.rotation), sin(car.rotation))
        val right = Vector2(-sin(car.rotation), cos(car.rotation))

        // Engine force
        var force = 0f
        if (car.input.acceleration > 0) {
            force = specs.enginePower * car.input.acceleration
            if (car.input.nitro && car.nitro > 0) {
                force *= 1.5f
                car.nitro -= deltaTime * 20f
                car.nitroActive = true
            } else {
                car.nitroActive = false
                car.nitro = min(car.nitro + deltaTime * 10f, specs.nitroCapacity)
            }
        } else if (car.input.braking > 0) {
            force = -specs.brakePower * car.input.braking
            car.nitroActive = false
            car.nitro = min(car.nitro + deltaTime * 5f, specs.nitroCapacity)
        } else {
            car.nitroActive = false
            car.nitro = min(car.nitro + deltaTime * 10f, specs.nitroCapacity)
        }

        // Apply force
        car.velocity += forward * (force * deltaTime / specs.mass)

        // Drag
        val speed = car.velocity.length()
        if (speed > 0.01f) {
            val dragForce = (specs.dragCoeff * speed * speed + 0.015f * specs.mass * 9.81f) / specs.mass
            val dragDir = (car.velocity / speed) * -1f
            car.velocity += dragDir * dragForce * deltaTime

            if (car.velocity.dot(forward) < 0) {
                car.velocity = Vector2()
            }
        }

        // Steering
        if (speed > 1f) {
            val steerFactor = min(speed / car.maxSpeed, 1f)
            val steerAngle = car.input.steering * specs.maxSteerAngle * steerFactor * deltaTime

            // Drift detection
            val lateralVel = car.velocity - forward * car.velocity.dot(forward)
            car.isDrifting = lateralVel.length() > speed * 0.3f && abs(car.input.steering) > 0.3f

            if (car.isDrifting) {
                val driftDrag = 0.95f
                car.velocity = forward * car.velocity.dot(forward) + lateralVel * driftDrag
            }

            car.rotation += steerAngle
        }

        // Update position
        car.position += car.velocity * deltaTime
        car.currentSpeed = speed * 3.6f // Convert to km/h
    }

    private fun updateAICar(car: Car, deltaTime: Float) {
        // Simple AI: follow track centerline with some randomness
        // This is a placeholder - real AI would use waypoints/racing line
        car.input.acceleration = 0.8f + (random() * 0.2f)
        car.input.steering = (random() - 0.5f) * 0.3f
    }

    fun spawnAICars(count: Int, track: Track) {
        aiCars.clear()
        for (i in 0 until count) {
            val carType = CarType.values()[random().nextInt(CarType.values().size)]
            val specs = carSpecs[carType]!!
            val offset = Vector2(
                (random() - 0.5f) * track.trackWidth * 0.5f,
                (random() - 0.5f) * 50f - 100f
            )
            val aiCar = Car(
                type = carType,
                specs = specs,
                position = track.startPosition + offset,
                rotation = -PI / 2,
                input = InputManager()
            )
            aiCars.add(aiCar)
        }
    }

    fun render(canvas: Canvas, renderEngine: RenderEngine, camera: Camera) {
        // Render AI cars first (behind player)
        for (aiCar in aiCars) {
            renderEngine.renderCar(canvas, aiCar, camera)
        }

        // Render player car last (on top)
        renderEngine.renderCar(canvas, playerCar, camera)
    }

    fun release() {
        aiCars.clear()
    }

    data class CarSpecs(
        val mass: Float,
        val length: Float,
        val width: Float,
        val enginePower: Float,
        val brakePower: Float,
        val maxSteerAngle: Float,
        val dragCoeff: Float,
        val nitroCapacity: Float
    )

    class Car(
        val type: CarType,
        val specs: CarSpecs,
        var position: Vector2,
        var rotation: Float,
        var input: InputManager
    ) {
        var velocity = Vector2()
        var currentSpeed = 0f
        var maxSpeed: Float = specs.enginePower / specs.mass * 3.6f
        var nitro: Float = specs.nitroCapacity
        var nitroActive = false
        var isDrifting = false
        val passedCheckpoints = mutableListOf<Bounds>()
        var lapTime = 0f
        var bestLapTime = Float.MAX_VALUE

        val length: Float = specs.length * 20f // Scale to pixels
        val width: Float = specs.width * 20f

        fun getBounds(): Bounds {
            val halfW = width / 2f
            val halfL = length / 2f
            val cosR = cos(rotation)
            val sinR = sin(rotation)

            val corners = arrayOf(
                Vector2(-halfW, -halfL).rotate(rotation) + position,
                Vector2(halfW, -halfL).rotate(rotation) + position,
                Vector2(halfW, halfL).rotate(rotation) + position,
                Vector2(-halfW, halfL).rotate(rotation) + position
            )

            var minX = corners[0].x
            var maxX = corners[0].x
            var minY = corners[0].y
            var maxY = corners[0].y

            for (i in 1 until 4) {
                minX = min(minX, corners[i].x)
                maxX = max(maxX, corners[i].x)
                minY = min(minY, corners[i].y)
                maxY = max(maxY, corners[i].y)
            }

            return Bounds(minX, minY, maxX, maxY)
        }
    }

    companion object {
        private const val PI = 3.14159265359f
    }
}