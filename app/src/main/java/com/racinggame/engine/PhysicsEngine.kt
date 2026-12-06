package com.racinggame.engine

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import kotlin.math.*

/**
 * محرك الفيزياء - يتعامل مع حركة السيارة، التصادم، والجسيمات
 */
class PhysicsEngine {

    // Car physics constants
    private val DRAG_COEFFICIENT = 0.3f
    private val ROLLING_RESISTANCE = 0.015f
    private val GRAVITY = 9.81f

    // Particle system
    private val particles = mutableListOf<Particle>()
    private val maxParticles = 200

    // Collision
    private val collisionNormal = Vector2()
    private val collisionDepth = 0f

    fun update(deltaTime: Float, car: Car, track: Track) {
        // Apply engine force
        applyEngineForce(car, deltaTime)

        // Apply drag and rolling resistance
        applyDrag(car, deltaTime)

        // Apply steering
        applySteering(car, deltaTime)

        // Update position
        car.position += car.velocity * deltaTime

        // Handle track boundaries and collisions
        handleTrackCollision(car, track)

        // Update particles
        updateParticles(deltaTime)

        // Generate tire smoke particles when drifting
        if (car.isDrifting) {
            generateTireSmoke(car)
        }

        // Generate nitro particles
        if (car.nitroActive) {
            generateNitroParticles(car)
        }
    }

    private fun applyEngineForce(car: Car, deltaTime: Float) {
        val forward = Vector2(cos(car.rotation), sin(car.rotation))
        var engineForce = 0f

        if (car.input.acceleration > 0) {
            engineForce = car.enginePower * car.input.acceleration
            if (car.input.nitro && car.nitro > 0) {
                engineForce *= 1.5f
                car.nitro -= deltaTime * 20f
                car.nitroActive = true
            } else {
                car.nitroActive = false
                car.nitro = min(car.nitro + deltaTime * 10f, 100f)
            }
        } else if (car.input.braking > 0) {
            engineForce = -car.brakePower * car.input.braking
            car.nitroActive = false
            car.nitro = min(car.nitro + deltaTime * 5f, 100f)
        } else {
            car.nitroActive = false
            car.nitro = min(car.nitro + deltaTime * 10f, 100f)
        }

        car.velocity += forward * engineForce * deltaTime / car.mass
    }

    private fun applyDrag(car: Car, deltaTime: Float) {
        val speed = car.velocity.length()
        if (speed > 0.01f) {
            val dragForce = (DRAG_COEFFICIENT * speed * speed + ROLLING_RESISTANCE * car.mass * GRAVITY) / car.mass
            val dragDirection = (car.velocity / speed) * -1f
            car.velocity += dragDirection * dragForce * deltaTime

            // Prevent reverse movement from drag
            if (car.velocity.dot(Vector2(cos(car.rotation), sin(car.rotation))) < 0) {
                car.velocity = Vector2()
            }
        }
    }

    private fun applySteering(car: Car, deltaTime: Float) {
        val speed = car.velocity.length()
        if (speed > 1f) {
            // Steering effectiveness based on speed
            val steerFactor = min(speed / car.maxSpeed, 1f)
            val steerAngle = car.input.steering * car.maxSteerAngle * steerFactor * deltaTime

            // Check for drifting
            val lateralVelocity = car.velocity.minus(Vector2(cos(car.rotation), sin(car.rotation)) * car.velocity.dot(Vector2(cos(car.rotation), sin(car.rotation))))
            car.isDrifting = lateralVelocity.length() > speed * 0.3f && abs(car.input.steering) > 0.3f

            if (car.isDrifting) {
                // Reduce lateral velocity during drift
                val driftDrag = 0.95f
                car.velocity = Vector2(cos(car.rotation), sin(car.rotation)) * car.velocity.dot(Vector2(cos(car.rotation), sin(car.rotation))) + lateralVelocity * driftDrag
            }

            car.rotation += steerAngle
        }
    }

    private fun handleTrackCollision(car: Car, track: Track) {
        val bounds = car.getBounds()

        // Check track boundaries
        for (boundary in track.boundaries) {
            if (bounds.intersects(boundary)) {
                resolveCollision(car, boundary)
            }
        }

        // Check checkpoints
        for (checkpoint in track.checkpoints) {
            if (bounds.intersects(checkpoint) && !car.passedCheckpoints.contains(checkpoint)) {
                car.passedCheckpoints.add(checkpoint)
            }
        }
    }

    private fun resolveCollision(car: Car, boundary: Bounds) {
        val carBounds = car.getBounds()

        // Calculate overlap on each axis
        val overlapLeft = carBounds.right - boundary.left
        val overlapRight = boundary.right - carBounds.left
        val overlapTop = carBounds.bottom - boundary.top
        val overlapBottom = boundary.bottom - carBounds.top

        // Find minimum overlap
        val minOverlapX = if (overlapLeft < overlapRight) overlapLeft else -overlapRight
        val minOverlapY = if (overlapTop < overlapBottom) overlapTop else -overlapBottom

        if (abs(minOverlapX) < abs(minOverlapY)) {
            // Horizontal collision
            car.position.x -= minOverlapX
            car.velocity.x *= -0.3f // Bounce with energy loss
            generateCollisionParticles(car.position.x, car.position.y)
        } else {
            // Vertical collision
            car.position.y -= minOverlapY
            car.velocity.y *= -0.3f
            generateCollisionParticles(car.position.x, car.position.y)
        }
    }

    private fun generateCollisionParticles(x: Float, y: Float) {
        for (i in 0 until 5) {
            val angle = random() * 2 * PI
            val speed = 50f + random() * 100f
            particles.add(Particle(
                Vector2(x, y),
                Vector2(cos(angle) * speed, sin(angle) * speed),
                Color.rgb(200, 200, 200),
                0.5f + random() * 0.5f,
                ParticleType.DEBRIS
            ))
        }
    }

    private fun generateTireSmoke(car: Car) {
        if (particles.size >= maxParticles) return

        val rearOffset = Vector2(-cos(car.rotation) * car.length * 0.4f, -sin(car.rotation) * car.length * 0.4f)
        val leftTire = car.position + rearOffset + Vector2(-sin(car.rotation) * car.width * 0.4f, cos(car.rotation) * car.width * 0.4f)
        val rightTire = car.position + rearOffset + Vector2(sin(car.rotation) * car.width * 0.4f, -cos(car.rotation) * car.width * 0.4f)

        for (tirePos in listOf(leftTire, rightTire)) {
            val angle = car.rotation + PI + (random() - 0.5f) * 0.5f
            val speed = 20f + random() * 30f
            particles.add(Particle(
                tirePos,
                Vector2(cos(angle) * speed, sin(angle) * speed),
                Color.argb(150, 180, 180, 180),
                0.3f + random() * 0.4f,
                ParticleType.TIRE_SMOKE
            ))
        }
    }

    private fun generateNitroParticles(car: Car) {
        if (particles.size >= maxParticles) return

        val rearPos = car.position + Vector2(-cos(car.rotation) * car.length * 0.5f, -sin(car.rotation) * car.length * 0.5f)
        val angle = car.rotation + PI + (random() - 0.5f) * 0.3f
        val speed = 100f + random() * 50f
        particles.add(Particle(
            rearPos,
            Vector2(cos(angle) * speed, sin(angle) * speed),
            Color.argb(200, 0, 200, 255),
            0.2f + random() * 0.3f,
            ParticleType.NITRO
        ))
    }

    private fun updateParticles(deltaTime: Float) {
        for (i in particles.size - 1 downTo 0) {
            val p = particles[i]
            p.position += p.velocity * deltaTime
            p.velocity *= 0.98f // Air resistance
            p.life -= deltaTime
            p.alpha = max(0f, p.life / p.maxLife)

            if (p.life <= 0) {
                particles.removeAt(i)
            }
        }
    }

    fun renderParticles(canvas: Canvas, renderEngine: RenderEngine, camera: Camera) {
        for (particle in particles) {
            renderEngine.drawParticle(canvas, particle, camera)
        }
    }

    fun reset() {
        particles.clear()
    }

    // Particle data class
    data class Particle(
        var position: Vector2,
        var velocity: Vector2,
        val color: Int,
        var life: Float,
        val maxLife: Float,
        var alpha: Float = 1f,
        val type: ParticleType
    )

    enum class ParticleType {
        TIRE_SMOKE, NITRO, DEBRIS, SPARK
    }
}