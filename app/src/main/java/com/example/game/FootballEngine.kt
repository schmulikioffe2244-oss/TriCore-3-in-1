package com.example.game

import com.example.data.GameProgressEntity
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class LiveObstacle(
    val instanceId: Long,
    val def: GameElementDef,
    val baseX: Float,
    val baseY: Float,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var angleRad: Float = 0f,
    var scale: Float = 1f,
    var alive: Boolean = true,
    var cooldownSec: Float = 0f,
    var blinkVisible: Boolean = true,
    var triggerCount: Int = 0
)

data class ParticleFx(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var colorHex: Long,
    var lifeSec: Float,
    var maxLifeSec: Float,
    var radius: Float
)

data class ScoreBreakdown(
    val won: Boolean,
    val directGoalPoints: Int,
    val trickDribblePoints: Int,
    val actionBonusPoints: Int,
    val difficultyBonus: Int,
    val totalScore: Int,
    val coinsEarned: Int,
    val xpEarned: Int,
    val stars: Int,
    val summaryLine: String,
    val elapsedMs: Long
)

data class MatchSnapshot(
    val playerX: Float = 0.5f,
    val playerY: Float = 0.84f,
    val playerVx: Float = 0f,
    val playerVy: Float = 0f,
    val ballX: Float = 0.5f,
    val ballY: Float = 0.77f,
    val ballVx: Float = 0f,
    val ballVy: Float = 0f,
    val ballSpin: Float = 0f,
    val goalCenterX: Float = 0.5f,
    val goalWidth: Float = 0.36f,
    val goalTopY: Float = 0.055f,
    val timeLeftSec: Float = 45f,
    val elapsedSec: Float = 0f,
    val obstacles: List<LiveObstacle> = emptyList(),
    val particles: List<ParticleFx> = emptyList(),
    val fireShotActive: Boolean = false,
    val freezeRemainingSec: Float = 0f,
    val speedBoostRemainingSec: Float = 0f,
    val magnetDribbleRemainingSec: Float = 0f,
    val shieldCharges: Int = 0,
    val curveBoostRemainingSec: Float = 0f,
    val scoreMultiplier: Float = 1f,
    val shotsTaken: Int = 0,
    val wallBounces: Int = 0,
    val obstaclesBroken: Int = 0,
    val ringsPassed: Int = 0,
    val bonusCoinsPicked: Int = 0,
    val isFinished: Boolean = false,
    val breakdown: ScoreBreakdown? = null,
    val eventBanner: String = ""
)

class FootballMatchEngine(
    private val layout: GeneratedMatchLayout,
    private val progress: GameProgressEntity
) {
    private var state: MatchSnapshot

    private var moveTargetX: Float? = null
    private var moveTargetY: Float? = null
    private var aimStartX: Float = 0f
    private var aimStartY: Float = 0f
    private var aimCurrentX: Float = 0f
    private var aimCurrentY: Float = 0f
    private var isAiming: Boolean = false

    private var bannerTimerSec: Float = 0f
    private var lastTouchTimeSec: Float = -1f
    private var wasMovedOutOfStart: Boolean = false

    private val playerMaxSpeed: Float = 0.34f + (progress.speedLevel - 1) * 0.032f
    private val shotPowerFactor: Float = 0.85f + (progress.powerLevel - 1) * 0.09f
    private val dribbleSnapRadius: Float = 0.058f + (progress.controlLevel - 1) * 0.004f
    private val curveFactor: Float = 0.25f + (progress.curveLevel - 1) * 0.08f
    private val startingShield: Int = if (progress.luckLevel >= 4) 1 else 0

    init {
        val liveObs = layout.elements.mapIndexed { idx, placed ->
            val def = ObstacleCatalog.getById(placed.elementId)
            val initVx = when (def.behavior) {
                ElementBehavior.MOVING_PATROL_H -> 0.18f + (idx % 3) * 0.04f
                ElementBehavior.GOALKEEPER -> 0.16f + (def.unlockRound * 0.006f).coerceAtMost(0.18f)
                else -> 0f
            }
            val initVy = if (def.behavior == ElementBehavior.MOVING_PATROL_V) 0.15f + (idx % 3) * 0.04f else 0f
            LiveObstacle(
                instanceId = placed.instanceId,
                def = def,
                baseX = placed.x,
                baseY = placed.y,
                x = placed.x,
                y = placed.y,
                vx = initVx,
                vy = initVy,
                angleRad = (placed.rotationDeg * PI / 180.0).toFloat(),
                scale = placed.scale
            )
        }
        state = MatchSnapshot(
            goalCenterX = layout.goalOffsetX,
            goalWidth = layout.goalWidthFraction,
            obstacles = liveObs,
            shieldCharges = startingShield,
            eventBanner = layout.title
        )
        bannerTimerSec = 2.4f
    }

    fun getSnapshot(): MatchSnapshot = state

    fun getAimInfo(): Triple<Boolean, Pair<Float, Float>, Pair<Float, Float>> {
        return Triple(isAiming, aimStartX to aimStartY, aimCurrentX to aimCurrentY)
    }

    fun setMoveTarget(x: Float?, y: Float?) {
        moveTargetX = x?.coerceIn(0.06f, 0.94f)
        moveTargetY = y?.coerceIn(0.12f, 0.94f)
    }

    fun startAim(x: Float, y: Float) {
        if (state.isFinished) return
        isAiming = true
        aimStartX = x
        aimStartY = y
        aimCurrentX = x
        aimCurrentY = y
    }

    fun updateAim(x: Float, y: Float) {
        if (!isAiming) return
        aimCurrentX = x
        aimCurrentY = y
    }

    fun releaseAimAndShoot() {
        if (!isAiming || state.isFinished) {
            isAiming = false
            return
        }
        isAiming = false

        val dxPull = aimStartX - aimCurrentX
        val dyPull = aimStartY - aimCurrentY
        val dist = hypot(dxPull, dyPull)
        if (dist < 0.03f) return

        val distToBall = hypot(state.playerX - state.ballX, state.playerY - state.ballY)
        if (distToBall > 0.16f) {
            showBanner("Lauf zuerst näher zum Ball!")
            return
        }

        val norm = dist.coerceAtLeast(0.001f)
        val power = (dist / 0.24f).coerceIn(0.35f, 1.25f) * shotPowerFactor

        val speed = 0.72f * power
        val vx = (dxPull / norm) * speed
        val vy = (dyPull / norm) * speed
        val spin = (dxPull / norm) * curveFactor * if (state.curveBoostRemainingSec > 0f) 1.8f else 1.0f

        state = state.copy(
            ballVx = vx,
            ballVy = vy,
            ballSpin = spin,
            shotsTaken = state.shotsTaken + 1
        )
        lastTouchTimeSec = state.elapsedSec
        spawnParticles(state.ballX, state.ballY, if (state.fireShotActive) 0xFFEF4444 else 0xFFFFFFFF, 8)
    }

    fun quickShootTowardGoal() {
        if (state.isFinished) return
        val distToBall = hypot(state.playerX - state.ballX, state.playerY - state.ballY)
        if (distToBall > 0.17f) {
            showBanner("Geh näher an den Ball!")
            return
        }
        val dx = state.goalCenterX - state.ballX
        val dy = state.goalTopY - state.ballY
        val norm = hypot(dx, dy).coerceAtLeast(0.001f)
        val speed = 0.78f * shotPowerFactor
        state = state.copy(
            ballVx = (dx / norm) * speed,
            ballVy = (dy / norm) * speed,
            ballSpin = (dx / norm) * curveFactor * 0.6f,
            shotsTaken = state.shotsTaken + 1
        )
        lastTouchTimeSec = state.elapsedSec
        spawnParticles(state.ballX, state.ballY, 0xFFFEF08A, 8)
    }

    private fun showBanner(msg: String) {
        state = state.copy(eventBanner = msg)
        bannerTimerSec = 2.0f
    }

    fun step(dtRaw: Float) {
        if (state.isFinished) return
        val dt = dtRaw.coerceIn(0.001f, 0.045f)

        var s = state
        val newElapsed = s.elapsedSec + dt
        val newTimeLeft = (s.timeLeftSec - dt).coerceAtLeast(0f)

        if (bannerTimerSec > 0f) {
            bannerTimerSec -= dt
            if (bannerTimerSec <= 0f) {
                s = s.copy(eventBanner = "")
            }
        }

        val freezeLeft = (s.freezeRemainingSec - dt).coerceAtLeast(0f)
        val speedLeft = (s.speedBoostRemainingSec - dt).coerceAtLeast(0f)
        val magnetLeft = (s.magnetDribbleRemainingSec - dt).coerceAtLeast(0f)
        val curveLeft = (s.curveBoostRemainingSec - dt).coerceAtLeast(0f)

        var px = s.playerX
        var py = s.playerY
        var pvx = 0f
        var pvy = 0f
        val speedMult = if (speedLeft > 0f) 1.55f else 1.0f
        val tx = moveTargetX
        val ty = moveTargetY
        if (tx != null && ty != null) {
            val dx = tx - px
            val dy = ty - py
            val d = hypot(dx, dy)
            if (d > 0.008f) {
                val spd = playerMaxSpeed * speedMult
                pvx = (dx / d) * spd
                pvy = (dy / d) * spd
                px = (px + pvx * dt).coerceIn(0.06f, 0.94f)
                py = (py + pvy * dt).coerceIn(0.14f, 0.94f)
            }
        }

        if (hypot(px - 0.5f, py - 0.84f) > 0.08f) {
            wasMovedOutOfStart = true
        }

        var bx = s.ballX
        var by = s.ballY
        var bvx = s.ballVx
        var bvy = s.ballVy
        var spin = s.ballSpin

        val ballSpeed = hypot(bvx, bvy)
        if (ballSpeed > 0.05f && kotlin.math.abs(spin) > 0.01f) {
            bvx += (-bvy * spin * dt * 0.85f)
            bvy += (bvx * spin * dt * 0.85f)
            spin *= (1f - 0.6f * dt)
        }

        bx += bvx * dt
        by += bvy * dt

        var frictionPerSec = 0.88f

        val pToBallDist = hypot(bx - px, by - py)
        val playerBallRadius = if (magnetLeft > 0f) dribbleSnapRadius * 1.6f else dribbleSnapRadius
        if (pToBallDist < playerBallRadius && (newElapsed - lastTouchTimeSec) > 0.14f) {
            if (magnetLeft > 0f) {
                val leadX = px + (if (hypot(pvx, pvy) > 0.01f) pvx / hypot(pvx, pvy) * 0.045f else 0f)
                val leadY = py + (if (hypot(pvx, pvy) > 0.01f) pvy / hypot(pvx, pvy) * 0.045f else -0.045f)
                bx = bx * 0.4f + leadX * 0.6f
                by = by * 0.4f + leadY * 0.6f
                bvx = pvx * 0.9f
                bvy = pvy * 0.9f
            } else if (ballSpeed < 0.45f) {
                val pushDx = if (pToBallDist > 0.002f) (bx - px) / pToBallDist else 0f
                val pushDy = if (pToBallDist > 0.002f) (by - py) / pToBallDist else -1f
                bvx = pvx * 1.15f + pushDx * 0.16f
                bvy = pvy * 1.15f + pushDy * 0.16f
                bx = px + pushDx * (playerBallRadius + 0.005f)
                by = py + pushDy * (playerBallRadius + 0.005f)
            }
        }

        var wallBounces = s.wallBounces
        var broken = s.obstaclesBroken
        var rings = s.ringsPassed
        var bonusCoins = s.bonusCoinsPicked
        var fireShot = s.fireShotActive
        var goalWidth = s.goalWidth
        var newFreeze = freezeLeft
        var newSpeed = speedLeft
        var newMagnet = magnetLeft
        var newShield = s.shieldCharges
        var newCurve = curveLeft
        var newMult = s.scoreMultiplier
        var timeBonus = 0f

        val goalLeft = s.goalCenterX - goalWidth / 2f
        val goalRight = s.goalCenterX + goalWidth / 2f

        if (by <= s.goalTopY + 0.015f && bx in (goalLeft + 0.015f)..(goalRight - 0.015f)) {
            val wonBreakdown = buildBreakdown(
                won = true,
                shotsTaken = s.shotsTaken.coerceAtLeast(1),
                wallBounces = wallBounces,
                obstaclesBroken = broken,
                ringsPassed = rings,
                bonusCoins = bonusCoins,
                wasDribbleTrick = wasMovedOutOfStart || wallBounces > 0 || rings > 0,
                scoreMultiplier = newMult,
                elapsedMs = (newElapsed * 1000L).toLong()
            )
            spawnParticles(bx, s.goalTopY, 0xFFFACC15, 28)
            state = s.copy(
                ballX = bx,
                ballY = s.goalTopY,
                isFinished = true,
                breakdown = wonBreakdown,
                eventBanner = "TOOOR!"
            )
            return
        }

        if (bx < 0.045f) {
            bx = 0.045f
            bvx = kotlin.math.abs(bvx) * 0.85f
            wallBounces++
        } else if (bx > 0.955f) {
            bx = 0.955f
            bvx = -kotlin.math.abs(bvx) * 0.85f
            wallBounces++
        }
        if (by > 0.955f) {
            by = 0.955f
            bvy = -kotlin.math.abs(bvy) * 0.85f
            wallBounces++
        }
        if (by < s.goalTopY && (bx < goalLeft + 0.015f || bx > goalRight - 0.015f)) {
            by = s.goalTopY + 0.005f
            bvy = kotlin.math.abs(bvy) * 0.85f
            wallBounces++
        }

        val updatedObstacles = s.obstacles.toMutableList()
        val extraParticles = mutableListOf<ParticleFx>()
        var tackledOut = false

        for (i in updatedObstacles.indices) {
            val obs = updatedObstacles[i]
            if (!obs.alive) continue
            if (obs.cooldownSec > 0f) obs.cooldownSec = (obs.cooldownSec - dt).coerceAtLeast(0f)

            val frozen = newFreeze > 0f && obs.def.category == ObstacleCategory.DEFENDER
            if (!frozen) {
                when (obs.def.behavior) {
                    ElementBehavior.MOVING_PATROL_H -> {
                        obs.x += obs.vx * dt
                        if (obs.x < 0.12f || obs.x > 0.88f) {
                            obs.vx = -obs.vx
                            obs.x = obs.x.coerceIn(0.12f, 0.88f)
                        }
                    }
                    ElementBehavior.MOVING_PATROL_V -> {
                        obs.y += obs.vy * dt
                        if (obs.y < 0.16f || obs.y > 0.72f) {
                            obs.vy = -obs.vy
                            obs.y = obs.y.coerceIn(0.16f, 0.72f)
                        }
                    }
                    ElementBehavior.GOALKEEPER -> {
                        val minX = (goalLeft + 0.025f).coerceAtLeast(0.12f)
                        val maxX = (goalRight - 0.025f).coerceAtMost(0.88f)
                        val targetGx = bx.coerceIn(minX, maxX)
                        val dir = if (obs.def.id in listOf(17, 24)) {
                            if (targetGx > obs.x) 1f else -1f
                        } else {
                            if (obs.vx >= 0f) 1f else -1f
                        }
                        val spd = kotlin.math.abs(obs.vx).coerceAtLeast(0.14f)
                        obs.x += dir * spd * dt
                        if (obs.x <= minX) {
                            obs.x = minX
                            obs.vx = spd
                        } else if (obs.x >= maxX) {
                            obs.x = maxX
                            obs.vx = -spd
                        }
                    }
                    ElementBehavior.CHASER_DEFENDER -> {
                        val dx = px - obs.x
                        val dy = py - obs.y
                        val d = hypot(dx, dy).coerceAtLeast(0.001f)
                        if (d < 0.42f) {
                            val chaserSpeed = 0.11f + (obs.def.unlockRound * 0.003f).coerceAtMost(0.08f)
                            obs.x += (dx / d) * chaserSpeed * dt
                            obs.y += (dy / d) * chaserSpeed * dt
                        }
                    }
                    ElementBehavior.SPINNING_ROTOR -> {
                        obs.angleRad += 2.2f * dt
                    }
                    ElementBehavior.BLINK_WALL -> {
                        val phase = ((newElapsed * 1.4f + i) % 2f)
                        obs.blinkVisible = phase < 1.25f
                    }
                    ElementBehavior.BALL_CANNON -> {
                        if (obs.cooldownSec <= 0f) {
                            obs.cooldownSec = 3.2f
                            val d = hypot(bx - obs.x, by - obs.y)
                            if (d < 0.25f && d > 0.001f) {
                                bvx += ((bx - obs.x) / d) * 0.35f
                                bvy += ((by - obs.y) / d) * 0.35f
                                extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFFF97316, 6))
                            }
                        }
                    }
                    else -> {}
                }
            }

            if (obs.def.behavior == ElementBehavior.CHASER_DEFENDER && !frozen) {
                val dp = hypot(px - obs.x, py - obs.y)
                if (dp < obs.def.radius * 0.72f + 0.025f && obs.cooldownSec <= 0f) {
                    if (newShield > 0) {
                        newShield--
                        obs.cooldownSec = 2.5f
                        showBanner("Schild hat dich gerettet!")
                        extraParticles.addAll(makeBurst(px, py, 0xFF3B82F6, 12))
                    } else {
                        tackledOut = true
                        showBanner("Abgegrätscht von ${obs.def.name}!")
                    }
                }
            }

            val dist = hypot(bx - obs.x, by - obs.y)
            val hitRadius = obs.def.radius * obs.scale + 0.022f
            if (dist < hitRadius) {
                when (obs.def.behavior) {
                    ElementBehavior.STATIC_WALL,
                    ElementBehavior.MOVING_PATROL_H,
                    ElementBehavior.MOVING_PATROL_V,
                    ElementBehavior.GOALKEEPER,
                    ElementBehavior.CHASER_DEFENDER -> {
                        if (fireShot && obs.def.behavior != ElementBehavior.GOALKEEPER) {
                            obs.alive = false
                            fireShot = false
                            broken++
                            showBanner("Feuerschuss durchbricht ${obs.def.name}!")
                            extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFFEF4444, 14))
                        } else {
                            val nx = if (dist > 0.001f) (bx - obs.x) / dist else 0f
                            val ny = if (dist > 0.001f) (by - obs.y) / dist else 1f
                            bx = obs.x + nx * (hitRadius + 0.006f)
                            by = obs.y + ny * (hitRadius + 0.006f)
                            val dot = bvx * nx + bvy * ny
                            if (dot < 0f) {
                                bvx -= 1.85f * dot * nx
                                bvy -= 1.85f * dot * ny
                                wallBounces++
                            }
                            extraParticles.addAll(makeBurst(bx, by, obs.def.colorHex, 6))
                        }
                    }
                    ElementBehavior.BLINK_WALL -> {
                        if (obs.blinkVisible) {
                            val nx = if (dist > 0.001f) (bx - obs.x) / dist else 0f
                            val ny = if (dist > 0.001f) (by - obs.y) / dist else 1f
                            bx = obs.x + nx * (hitRadius + 0.006f)
                            by = obs.y + ny * (hitRadius + 0.006f)
                            val dot = bvx * nx + bvy * ny
                            if (dot < 0f) {
                                bvx -= 1.9f * dot * nx
                                bvy -= 1.9f * dot * ny
                                wallBounces++
                            }
                        }
                    }
                    ElementBehavior.ONE_WAY_GATE -> {
                        if (bvy > 0f) {
                            bvy = -bvy * 0.9f
                            by = obs.y - hitRadius - 0.004f
                            wallBounces++
                        }
                    }
                    ElementBehavior.BOUNCE_BUMPER -> {
                        val nx = if (dist > 0.001f) (bx - obs.x) / dist else 0f
                        val ny = if (dist > 0.001f) (by - obs.y) / dist else -1f
                        bx = obs.x + nx * (hitRadius + 0.008f)
                        by = obs.y + ny * (hitRadius + 0.008f)
                        val boostSpd = (hypot(bvx, bvy) * 1.25f).coerceIn(0.45f, 1.15f)
                        bvx = nx * boostSpd
                        bvy = ny * boostSpd
                        wallBounces++
                        extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFFEC4899, 10))
                    }
                    ElementBehavior.BREAKABLE_CRATE -> {
                        if (fireShot || ballSpeed > 0.42f) {
                            obs.alive = false
                            fireShot = false
                            broken++
                            bvx *= 0.85f
                            bvy *= 0.85f
                            showBanner("${obs.def.name} zerstört! +4 Pkt")
                            extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFFD97706, 14))
                        } else {
                            val nx = if (dist > 0.001f) (bx - obs.x) / dist else 0f
                            val ny = if (dist > 0.001f) (by - obs.y) / dist else 1f
                            bx = obs.x + nx * (hitRadius + 0.005f)
                            by = obs.y + ny * (hitRadius + 0.005f)
                            bvx = nx * 0.35f
                            bvy = ny * 0.35f
                            wallBounces++
                        }
                    }
                    ElementBehavior.SPINNING_ROTOR -> {
                        if (obs.cooldownSec <= 0f) {
                            obs.cooldownSec = 0.18f
                            val tangentX = -sin(obs.angleRad)
                            val tangentY = cos(obs.angleRad)
                            val nx = if (dist > 0.001f) (bx - obs.x) / dist else 0f
                            val ny = if (dist > 0.001f) (by - obs.y) / dist else 1f
                            bvx = (nx * 0.45f + tangentX * 0.42f)
                            bvy = (ny * 0.45f + tangentY * 0.42f)
                            bx = obs.x + nx * (hitRadius + 0.008f)
                            by = obs.y + ny * (hitRadius + 0.008f)
                            wallBounces++
                        }
                    }
                    ElementBehavior.TELEPORT_PORTAL -> {
                        if (obs.cooldownSec <= 0f) {
                            val partner = updatedObstacles.firstOrNull {
                                it.alive && it.instanceId != obs.instanceId && it.def.behavior == ElementBehavior.TELEPORT_PORTAL
                            }
                            if (partner != null) {
                                obs.cooldownSec = 1.2f
                                partner.cooldownSec = 1.2f
                                bx = partner.x
                                by = (partner.y - 0.055f).coerceAtLeast(0.10f)
                                showBanner("Portal-Sprung!")
                                extraParticles.addAll(makeBurst(partner.x, partner.y, 0xFF8B5CF6, 14))
                            }
                        }
                    }
                    ElementBehavior.ICE_ZONE -> frictionPerSec = 0.99f
                    ElementBehavior.MUD_ZONE -> frictionPerSec = 0.52f
                    ElementBehavior.TURBO_STRIP -> {
                        bvy -= 1.35f * dt
                        bvx *= (1f + 0.4f * dt)
                    }
                    ElementBehavior.WIND_UP -> bvy -= 0.95f * dt
                    ElementBehavior.WIND_RIGHT -> bvx += 0.95f * dt
                    ElementBehavior.WIND_LEFT -> bvx -= 0.95f * dt
                    ElementBehavior.MAGNET_PULL -> {
                        bvx += (obs.x - bx) * 2.2f * dt
                        bvy += (obs.y - by) * 2.2f * dt
                    }
                    ElementBehavior.REPEL_FIELD -> {
                        val dx = bx - obs.x
                        val dy = by - obs.y
                        val d = hypot(dx, dy).coerceAtLeast(0.01f)
                        bvx += (dx / d) * 1.1f * dt
                        bvy += (dy / d) * 1.1f * dt
                    }
                    ElementBehavior.VORTEX_SWIRL -> {
                        val dx = bx - obs.x
                        val dy = by - obs.y
                        bvx += (-dy * 3.4f) * dt
                        bvy += (dx * 3.4f) * dt
                    }
                    ElementBehavior.BONUS_RING -> {
                        if (obs.cooldownSec <= 0f) {
                            obs.cooldownSec = 2.5f
                            obs.triggerCount++
                            rings++
                            showBanner("Ziel-Ring getroffen! +8 Pkt")
                            extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFFFACC15, 12))
                        }
                    }
                    ElementBehavior.SHRINK_GOAL_TRAP -> {
                        if (obs.cooldownSec <= 0f) {
                            obs.cooldownSec = 4.0f
                            goalWidth = (goalWidth * 0.80f).coerceAtLeast(0.18f)
                            showBanner("Tor geschrumpft!")
                        }
                    }
                    ElementBehavior.FIRE_SHOT_POWERUP -> {
                        obs.alive = false
                        fireShot = true
                        showBanner("Feuer-Schuss bereit!")
                        extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFFEF4444, 12))
                    }
                    ElementBehavior.FREEZE_GK_POWERUP -> {
                        obs.alive = false
                        newFreeze = 4.5f
                        showBanner("Abwehr eingefroren!")
                        extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFF38BDF8, 12))
                    }
                    ElementBehavior.GIANT_GOAL_POWERUP -> {
                        obs.alive = false
                        goalWidth = (goalWidth + 0.14f).coerceAtMost(0.62f)
                        showBanner("Riesen-Tor aktiviert!")
                        extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFF22C55E, 12))
                    }
                    ElementBehavior.MAGNET_DRIBBLE_POWERUP -> {
                        obs.alive = false
                        newMagnet = 6.0f
                        showBanner("Magnet-Schuh aktiv!")
                        extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFF8B5CF6, 12))
                    }
                    ElementBehavior.SPEED_POWERUP -> {
                        obs.alive = false
                        newSpeed = 5.5f
                        showBanner("Blitz-Sprint aktiv!")
                        extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFFFACC15, 12))
                    }
                    ElementBehavior.SHIELD_POWERUP -> {
                        obs.alive = false
                        newShield++
                        showBanner("Schild-Aura aktiv!")
                        extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFF3B82F6, 12))
                    }
                    ElementBehavior.CURVE_BOOST_POWERUP -> {
                        obs.alive = false
                        newCurve = 7.0f
                        showBanner("Kurven-Meister aktiv!")
                        extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFFEC4899, 12))
                    }
                    ElementBehavior.MULTI_SCORE_POWERUP -> {
                        obs.alive = false
                        newMult += 0.5f
                        showBanner("Punkte-Multiplikator x${"%.1f".format(newMult)}!")
                        extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFFF59E0B, 14))
                    }
                    ElementBehavior.COIN_PICKUP -> {
                        obs.alive = false
                        bonusCoins += if (obs.def.id == 77) 5 else 3
                        showBanner("+Coins eingesammelt!")
                        extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFFEAB308, 10))
                    }
                    ElementBehavior.EXTRA_TIME_POWERUP -> {
                        obs.alive = false
                        timeBonus += 10f
                        showBanner("+10 Sekunden Zeit!")
                        extraParticles.addAll(makeBurst(obs.x, obs.y, 0xFF06B6D4, 12))
                    }
                    ElementBehavior.BALL_CANNON -> {
                        val nx = if (dist > 0.001f) (bx - obs.x) / dist else 0f
                        val ny = if (dist > 0.001f) (by - obs.y) / dist else 1f
                        bvx = nx * 0.55f
                        bvy = ny * 0.55f
                        wallBounces++
                    }
                }
            }
        }

        val decay = kotlin.math.exp((-1f + frictionPerSec) * 3.5f * dt)
        bvx *= decay
        bvy *= decay
        if (hypot(bvx, bvy) < 0.01f) {
            bvx = 0f
            bvy = 0f
        }

        val nextParticles = buildList {
            for (p in s.particles) {
                val nl = p.lifeSec - dt
                if (nl > 0f) {
                    add(
                        p.copy(
                            x = p.x + p.vx * dt,
                            y = p.y + p.vy * dt,
                            lifeSec = nl
                        )
                    )
                }
            }
            addAll(extraParticles)
        }

        val finalTimeLeft = (newTimeLeft + timeBonus).coerceAtMost(60f)
        val timedOut = finalTimeLeft <= 0f
        val lost = tackledOut || timedOut

        state = s.copy(
            playerX = px,
            playerY = py,
            playerVx = pvx,
            playerVy = pvy,
            ballX = bx,
            ballY = by,
            ballVx = bvx,
            ballVy = bvy,
            ballSpin = spin,
            goalWidth = goalWidth,
            timeLeftSec = finalTimeLeft,
            elapsedSec = newElapsed,
            obstacles = updatedObstacles,
            particles = nextParticles,
            fireShotActive = fireShot,
            freezeRemainingSec = newFreeze,
            speedBoostRemainingSec = newSpeed,
            magnetDribbleRemainingSec = newMagnet,
            shieldCharges = newShield,
            curveBoostRemainingSec = newCurve,
            scoreMultiplier = newMult,
            wallBounces = wallBounces,
            obstaclesBroken = broken,
            ringsPassed = rings,
            bonusCoinsPicked = bonusCoins,
            isFinished = lost,
            breakdown = if (lost) {
                buildBreakdown(
                    won = false,
                    shotsTaken = s.shotsTaken,
                    wallBounces = wallBounces,
                    obstaclesBroken = broken,
                    ringsPassed = rings,
                    bonusCoins = bonusCoins,
                    wasDribbleTrick = wasMovedOutOfStart,
                    scoreMultiplier = newMult,
                    elapsedMs = (newElapsed * 1000L).toLong()
                )
            } else null
        )
    }

    private fun buildBreakdown(
        won: Boolean,
        shotsTaken: Int,
        wallBounces: Int,
        obstaclesBroken: Int,
        ringsPassed: Int,
        bonusCoins: Int,
        wasDribbleTrick: Boolean,
        scoreMultiplier: Float,
        elapsedMs: Long
    ): ScoreBreakdown {
        if (!won) {
            val effortCoins = 2 + bonusCoins + ringsPassed
            return ScoreBreakdown(
                won = false,
                directGoalPoints = 0,
                trickDribblePoints = 0,
                actionBonusPoints = ringsPassed * 3 + obstaclesBroken * 2,
                difficultyBonus = 0,
                totalScore = ringsPassed * 3 + obstaclesBroken * 2,
                coinsEarned = effortCoins,
                xpEarned = 15,
                stars = 0,
                summaryLine = "Knapp vorbei! Du bekommst trotzdem $effortCoins Coins für deinen Einsatz.",
                elapsedMs = elapsedMs
            )
        }

        val isDirectGoal = shotsTaken <= 1 && wallBounces == 0 && !wasDribbleTrick
        val directPts = if (isDirectGoal) 10 else 0
        val trickPts = if (!isDirectGoal) 5 else 0
        val actionPts = (ringsPassed * 8) + (obstaclesBroken * 4) + (wallBounces.coerceAtMost(4) * 2)
        val diffBonus = ((layout.difficultyMultiplier - 1f) * 10f).toInt().coerceAtLeast(0)
        val rawTotal = directPts + trickPts + actionPts + diffBonus
        val total = (rawTotal * scoreMultiplier).toInt().coerceAtLeast(5)
        val coins = (total / 2).coerceAtLeast(4) + bonusCoins + progress.luckLevel
        val xp = 25 + total
        val stars = when {
            elapsedMs < 8000L || total >= 22 -> 3
            elapsedMs < 18000L || total >= 12 -> 2
            else -> 1
        }
        val summary = if (isDirectGoal) {
            "Direkter Traum-Treffer (+10 Pkt) in ${"%.1f".format(elapsedMs / 1000f)}s!"
        } else {
            "Stark gelöst mit Technik/Dribbling (+5 Pkt) & $ringsPassed Ringen!"
        }
        return ScoreBreakdown(
            won = true,
            directGoalPoints = directPts,
            trickDribblePoints = trickPts,
            actionBonusPoints = actionPts,
            difficultyBonus = diffBonus,
            totalScore = total,
            coinsEarned = coins,
            xpEarned = xp,
            stars = stars,
            summaryLine = summary,
            elapsedMs = elapsedMs
        )
    }

    private fun spawnParticles(x: Float, y: Float, colorHex: Long, count: Int) {
        val burst = makeBurst(x, y, colorHex, count)
        state = state.copy(particles = state.particles + burst)
    }

    private fun makeBurst(x: Float, y: Float, colorHex: Long, count: Int): List<ParticleFx> {
        return List(count) { idx ->
            val angle = (2.0 * PI * idx / count).toFloat()
            val spd = 0.14f + (idx % 3) * 0.08f
            ParticleFx(
                x = x,
                y = y,
                vx = cos(angle) * spd,
                vy = sin(angle) * spd,
                colorHex = colorHex,
                lifeSec = 0.55f,
                maxLifeSec = 0.55f,
                radius = 0.012f
            )
        }
    }
}
