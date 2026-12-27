package com.example.starborn.feature.arcade.games.orbitaldefense

import kotlin.math.abs
import kotlin.math.sin

enum class EnemyType(val points: Int, val divePoints: Int, val maxHp: Int) {
    FLAGSHIP(180, 320, 4),
    CRUISER(105, 190, 2),
    SWARM(55, 110, 1),
    MYSTERY(900, 900, 4),
    DREADNOUGHT(2200, 2200, 44)
}

enum class EnemyFlightState { GRID, DIVING, RETURNING, MYSTERY_FLYBY }

data class EnemyShip(
    val id: Int,
    val type: EnemyType,
    val gridCol: Int,
    val gridRow: Int,
    var x: Float, // 0f to 1f normalized
    var y: Float, // 0f to 1f normalized
    var hp: Int,
    var flightState: EnemyFlightState = EnemyFlightState.GRID,
    var diveProgress: Float = 0f,
    var diveStartX: Float = 0f,
    var diveStartY: Float = 0f,
    var alive: Boolean = true,
    var hitFlashSeconds: Float = 0f
)

data class Projectile(
    val id: Int,
    var x: Float,
    var y: Float,
    val vy: Float,
    val isPlayer: Boolean,
    var active: Boolean = true
)

data class OrbitalExplosion(
    val x: Float,
    val y: Float,
    val time: Float,
    val enemyType: EnemyType?,
    val isBig: Boolean = false
)

data class OrbitalDefenseInput(
    val shipTargetX: Float? = null,
    val moveLeft: Boolean = false,
    val moveRight: Boolean = false,
    val fire: Boolean = false,
    val triggerEmp: Boolean = false
)

enum class OrbitalAudioEvent {
    NONE, PLAYER_FIRE, ENEMY_EXPLODE, MYSTERY_SPAWN, EMP_BLAST, PLAYER_HIT, ROUND_CLEAR, GAME_OVER
}

data class OrbitalDefenseSnapshot(
    val playerX: Float, // 0f to 1f
    val lives: Int,
    val score: Int,
    val multiplier: Int,
    val empBombs: Int,
    val round: Int,
    val enemies: List<EnemyShip>,
    val projectiles: List<Projectile>,
    val empActiveSeconds: Float,
    val dreadnoughtCharging: Boolean,
    val gameOver: Boolean,
    val message: String,
    val elapsedSeconds: Float,
    val audioEvent: OrbitalAudioEvent = OrbitalAudioEvent.NONE,
    val playerInvulnSeconds: Float = 0f,
    val explosions: List<OrbitalExplosion> = emptyList()
)

class OrbitalDefenseEngine(private val seed: Long = 0x5A454E49L) {
    companion object {
        const val STEP = 1f / 60f
        const val PLAYER_Y = 0.90f
        const val PLAYER_WIDTH = 0.08f
        const val GRID_COLS = 6
        const val GRID_ROWS = 3
        const val DREADNOUGHT_SECTOR = 3
        const val EXPLOSION_SECONDS = 0.42f
        val DREADNOUGHT_CANNON_OFFSETS = listOf(-.11f, 0f, .11f)
    }

    private var runSalt = 0L
    private var rng = seed
    private var playerX = 0.5f
    private var lives = 3
    private var score = 0
    private var multiplier = 1
    private var streak = 0
    private var empBombs = 1
    private var round = 1
    private var fireCooldown = 0f
    private var empActiveSeconds = 0f
    private var playerInvulnSeconds = 0f
    private var diveCooldown = 2.5f
    private var dreadnoughtFireCooldown = 2f
    private var mysteryCooldown = 12f
    private var nextEntityId = 1

    private var gameOver = false
    private var message = "ORBITAL DEFENSE // SECTOR 1 ACTIVE"
    private var elapsed = 0f
    private var accumulator = 0f
    private var currentAudioEvent = OrbitalAudioEvent.NONE

    private val enemies = mutableListOf<EnemyShip>()
    private val projectiles = mutableListOf<Projectile>()
    private val explosions = mutableListOf<OrbitalExplosion>()

    init {
        reset()
    }

    fun reset() = reset(randomizeSeed = false)

    fun reset(randomizeSeed: Boolean) {
        if (randomizeSeed) {
            runSalt = (runSalt + 1L) * -7046029254386353131L
            rng = seed xor runSalt
        } else {
            rng = seed
        }
        playerX = 0.5f
        lives = 3
        score = 0
        multiplier = 1
        streak = 0
        empBombs = 1
        round = 1
        fireCooldown = 0f
        empActiveSeconds = 0f
        playerInvulnSeconds = 0f
        diveCooldown = 2.5f
        dreadnoughtFireCooldown = 2f
        mysteryCooldown = 12f
        nextEntityId = 1
        gameOver = false
        message = "ORBITAL DEFENSE // SECTOR 1 ACTIVE"
        elapsed = 0f
        accumulator = 0f
        currentAudioEvent = OrbitalAudioEvent.NONE
        enemies.clear()
        projectiles.clear()
        explosions.clear()
        spawnWave()
    }

    private fun spawnWave() {
        enemies.clear()
        if (round % DREADNOUGHT_SECTOR == 0) {
            dreadnoughtFireCooldown = 2f
            val bossHp = EnemyType.DREADNOUGHT.maxHp + ((round / DREADNOUGHT_SECTOR) - 1).coerceAtLeast(0) * 14
            enemies.add(EnemyShip(nextEntityId++, EnemyType.DREADNOUGHT, 0, 0, .5f, .18f, bossHp))
            return
        }
        for (r in 0 until GRID_ROWS) {
            val type = when (r) {
                0 -> EnemyType.FLAGSHIP
                1 -> EnemyType.CRUISER
                else -> EnemyType.SWARM
            }
            for (c in 0 until GRID_COLS) {
                val gridX = 0.18f + c * 0.13f
                val gridY = 0.12f + r * 0.09f
                enemies.add(
                    EnemyShip(
                        id = nextEntityId++,
                        type = type,
                        gridCol = c,
                        gridRow = r,
                        x = gridX,
                        y = gridY,
                        hp = type.maxHp,
                        flightState = EnemyFlightState.GRID
                    )
                )
            }
        }
    }

    fun advance(deltaSeconds: Float, input: OrbitalDefenseInput) {
        if (gameOver) return
        currentAudioEvent = OrbitalAudioEvent.NONE
        accumulator = (accumulator + deltaSeconds.coerceIn(0f, .1f)).coerceAtMost(.2f)
        while (accumulator >= STEP) {
            update(STEP, input)
            accumulator -= STEP
        }
    }

    private fun update(dt: Float, input: OrbitalDefenseInput) {
        elapsed += dt
        explosions.removeAll { elapsed - it.time >= EXPLOSION_SECONDS }
        if (playerInvulnSeconds > 0f) {
            playerInvulnSeconds = (playerInvulnSeconds - dt).coerceAtLeast(0f)
        }
        enemies.forEach { e ->
            if (e.hitFlashSeconds > 0f) {
                e.hitFlashSeconds = (e.hitFlashSeconds - dt).coerceAtLeast(0f)
            }
        }

        // 1. Player Movement
        val moveSpeed = 1.25f
        if (input.shipTargetX != null) {
            val diff = input.shipTargetX - playerX
            playerX += (diff * 15f * dt).coerceIn(-moveSpeed * dt, moveSpeed * dt)
        } else {
            if (input.moveLeft) playerX -= moveSpeed * dt
            if (input.moveRight) playerX += moveSpeed * dt
        }
        playerX = playerX.coerceIn(0.06f, 0.94f)

        // 2. EMP Trigger
        if (input.triggerEmp && empBombs > 0 && empActiveSeconds <= 0f) {
            empBombs--
            empActiveSeconds = 3.0f
            projectiles.removeAll { !it.isPlayer }
            message = "EMP DETONATION // BULLETS CLEARED"
            currentAudioEvent = OrbitalAudioEvent.EMP_BLAST
        }

        if (empActiveSeconds > 0f) {
            empActiveSeconds = (empActiveSeconds - dt).coerceAtLeast(0f)
        }

        // 3. Player Firing
        fireCooldown -= dt
        if (input.fire && fireCooldown <= 0f) {
            fireCooldown = 0.19f
            projectiles.add(Projectile(nextEntityId++, playerX - 0.024f, PLAYER_Y - 0.03f, -1.22f, isPlayer = true))
            projectiles.add(Projectile(nextEntityId++, playerX + 0.024f, PLAYER_Y - 0.03f, -1.22f, isPlayer = true))
            if (currentAudioEvent == OrbitalAudioEvent.NONE) {
                currentAudioEvent = OrbitalAudioEvent.PLAYER_FIRE
            }
        }

        // 4. Update Grid Wave Sway
        val waveSway = sin(elapsed * 2.2f) * 0.06f
        enemies.filter { it.alive && it.flightState == EnemyFlightState.GRID }.forEach { e ->
            if (e.type == EnemyType.DREADNOUGHT) {
                e.x = .5f + sin(elapsed * 1.35f) * .25f
                e.y = .18f
            } else {
                e.x = .18f + e.gridCol * .13f + waveSway
                e.y = .12f + e.gridRow * .09f
            }
        }

        // 5. Dive Bombing AI
        diveCooldown -= dt
        if (diveCooldown <= 0f && empActiveSeconds <= 0f) {
            val aliveInGrid = enemies.filter { it.alive && it.flightState == EnemyFlightState.GRID && it.type != EnemyType.DREADNOUGHT }
            if (aliveInGrid.isNotEmpty()) {
                val diver = aliveInGrid.random(randomSource())
                diver.flightState = EnemyFlightState.DIVING
                diver.diveProgress = 0f
                diver.diveStartX = diver.x
                diver.diveStartY = diver.y
            }
            diveCooldown = (2.2f - (round - 1) * 0.15f).coerceAtLeast(0.8f)
        }

        val speedMultiplier = 1f + (round - 1) * 0.1f
        enemies.filter { it.alive && it.flightState != EnemyFlightState.GRID }.forEach { e ->
            when (e.flightState) {
                EnemyFlightState.DIVING -> {
                    if (empActiveSeconds <= 0f) {
                        e.diveProgress += dt * 0.85f * speedMultiplier
                        e.y = e.diveStartY + (1.06f - e.diveStartY) * e.diveProgress
                        e.x = (e.diveStartX + sin(e.diveProgress * 6.28f) * 0.18f).coerceIn(0.05f, 0.95f)

                        if (randomFloat() < 0.038f * speedMultiplier) {
                            projectiles.add(Projectile(nextEntityId++, e.x, e.y + 0.02f, 0.63f * speedMultiplier, isPlayer = false))
                        }

                        if (e.diveProgress >= 1f) {
                            e.flightState = EnemyFlightState.RETURNING
                            e.diveProgress = 0f
                        }
                    }
                }
                EnemyFlightState.RETURNING -> {
                    e.y = 0.05f + (0.12f + e.gridRow * 0.09f - 0.05f) * e.diveProgress
                    e.diveProgress += dt * 1.2f
                    if (e.diveProgress >= 1f) {
                        e.flightState = EnemyFlightState.GRID
                    }
                }
                EnemyFlightState.MYSTERY_FLYBY -> {
                    e.x += dt * 0.34f
                    if (e.x > 1.12f) {
                        e.alive = false
                    }
                }
                else -> Unit
            }
        }

        // 6. Mystery Mothership Spawning
        mysteryCooldown -= dt
        if (mysteryCooldown <= 0f) {
            mysteryCooldown = 16f + randomFloat() * 8f
            enemies.add(
                EnemyShip(
                    id = nextEntityId++,
                    type = EnemyType.MYSTERY,
                    gridCol = -1,
                    gridRow = -1,
                    x = -0.08f,
                    y = 0.06f,
                    hp = EnemyType.MYSTERY.maxHp,
                    flightState = EnemyFlightState.MYSTERY_FLYBY
                )
            )
            currentAudioEvent = OrbitalAudioEvent.MYSTERY_SPAWN
        }

        // 7. Enemy Shooting (Grid & Dreadnought)
        if (empActiveSeconds <= 0f && randomFloat() < (0.038f + round * 0.009f)) {
            val shooters = enemies.filter {
                it.alive && it.flightState == EnemyFlightState.GRID && it.type != EnemyType.DREADNOUGHT
            }
            if (shooters.isNotEmpty()) {
                val shooter = shooters.random(randomSource())
                projectiles.add(Projectile(nextEntityId++, shooter.x, shooter.y + 0.02f, 0.58f * speedMultiplier, isPlayer = false))
            }
        }

        val dreadnought = enemies.firstOrNull { it.alive && it.type == EnemyType.DREADNOUGHT }
        if (dreadnought != null && empActiveSeconds <= 0f) {
            dreadnoughtFireCooldown -= dt
            if (dreadnoughtFireCooldown <= 0f) {
                for (offset in DREADNOUGHT_CANNON_OFFSETS) {
                    projectiles.add(
                        Projectile(
                            nextEntityId++,
                            dreadnought.x + offset,
                            dreadnought.y + .045f,
                            .53f,
                            isPlayer = false
                        )
                    )
                }
                dreadnoughtFireCooldown = 1.35f
            }
        }

        // 8. Update Projectiles & Collisions
        val pIterator = projectiles.iterator()
        while (pIterator.hasNext()) {
            val p = pIterator.next()
            p.y += p.vy * dt

            if (p.isPlayer) {
                val target = enemies.firstOrNull { e ->
                    val halfWidth = if (e.type == EnemyType.DREADNOUGHT) .11f else .048f
                    e.alive && abs(p.x - e.x) < halfWidth && abs(p.y - e.y) < .04f
                }
                if (target != null) {
                    p.active = false
                    pIterator.remove()
                    target.hp--
                    target.hitFlashSeconds = 0.11f
                    if (target.hp <= 0) {
                        target.alive = false
                        explosions.add(
                            OrbitalExplosion(
                                x = target.x,
                                y = target.y,
                                time = elapsed,
                                enemyType = target.type,
                                isBig = target.type == EnemyType.DREADNOUGHT || target.type == EnemyType.MYSTERY || target.type == EnemyType.FLAGSHIP
                            )
                        )
                        val basePts = if (target.flightState == EnemyFlightState.DIVING) target.type.divePoints else target.type.points
                        val earnedPts = basePts * multiplier
                        score += earnedPts
                        streak++
                        if (streak % 10 == 0) {
                            multiplier = (multiplier + 1).coerceAtMost(4)
                        }
                        message = "${target.type.name} DESTROYED // +$earnedPts PTS"
                        currentAudioEvent = OrbitalAudioEvent.ENEMY_EXPLODE
                    }
                    continue
                }
            } else {
                if (abs(p.x - playerX) < PLAYER_WIDTH / 2f && abs(p.y - PLAYER_Y) < 0.035f) {
                    p.active = false
                    pIterator.remove()
                    hitPlayer("HULL STRUCK BY ORBITAL PLASMA")
                    continue
                }
            }

            if (p.y < -0.05f || p.y > 1.05f) {
                p.active = false
                pIterator.remove()
            }
        }

        // 9. Enemy / Player Direct Collision Check
        enemies.filter { it.alive && it.flightState == EnemyFlightState.DIVING }.forEach { e ->
            if (abs(e.x - playerX) < 0.058f && abs(e.y - PLAYER_Y) < 0.038f) {
                e.alive = false
                explosions.add(OrbitalExplosion(e.x, e.y, elapsed, e.type, isBig = false))
                hitPlayer("RAMMED BY DIVING ${e.type.name}")
            }
        }

        // 10. Wave Clear Check
        if (enemies.none { it.alive && it.type != EnemyType.MYSTERY }) {
            completeWave()
        }
    }

    private fun hitPlayer(reason: String) {
        if (playerInvulnSeconds > 0f) return
        lives--
        playerInvulnSeconds = 1.15f
        multiplier = 1
        streak = 0
        explosions.add(OrbitalExplosion(playerX, PLAYER_Y, elapsed, enemyType = null, isBig = true))
        message = reason
        currentAudioEvent = OrbitalAudioEvent.PLAYER_HIT
        if (lives <= 0) {
            gameOver = true
            message = "ORBITAL DEFENSE BREACHED // $reason"
            currentAudioEvent = OrbitalAudioEvent.GAME_OVER
        }
    }

    private fun completeWave() {
        round++
        val waveBonus = 1400 * multiplier
        score += waveBonus
        if (lives < 3) lives++
        if (empBombs < 2) empBombs++
        multiplier = (multiplier + 1).coerceAtMost(4)
        message = if (round % DREADNOUGHT_SECTOR == 0) "DREADNOUGHT INCOMING"
            else "SECTOR ${round - 1} CLEAR  ·  +$waveBonus"
        projectiles.clear()
        fireCooldown = 0f
        currentAudioEvent = OrbitalAudioEvent.ROUND_CLEAR
        spawnWave()
    }

    private fun randomFloat(): Float {
        rng = rng * 6364136223846793005L + 1442695040888963407L
        return (rng ushr 32).toFloat() / 4294967296.0f
    }

    private fun randomSource(): kotlin.random.Random {
        rng = rng * 6364136223846793005L + 1442695040888963407L
        return kotlin.random.Random(rng)
    }

    fun snapshot() = OrbitalDefenseSnapshot(
        playerX = playerX,
        lives = lives,
        score = score,
        multiplier = multiplier,
        empBombs = empBombs,
        round = round,
        enemies = enemies.filter { it.alive }.map { it.copy() },
        projectiles = projectiles.filter { it.active }.map { it.copy() },
        empActiveSeconds = empActiveSeconds,
        dreadnoughtCharging = round % DREADNOUGHT_SECTOR == 0 && empActiveSeconds <= 0f && dreadnoughtFireCooldown <= .45f,
        gameOver = gameOver,
        message = message,
        elapsedSeconds = elapsed,
        audioEvent = currentAudioEvent,
        playerInvulnSeconds = playerInvulnSeconds,
        explosions = explosions.toList()
    )
}
