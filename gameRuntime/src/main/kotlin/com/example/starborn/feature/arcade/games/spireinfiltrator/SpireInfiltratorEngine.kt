package com.example.starborn.feature.arcade.games.spireinfiltrator

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

enum class InfiltratorDir(val dx: Int, val dy: Int) {
    NONE(0, 0), UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0)
}

enum class SentinelState { HUNTING, VULNERABLE, DEREFERENCED }

data class InfiltratorInput(
    val up: Boolean = false,
    val down: Boolean = false,
    val left: Boolean = false,
    val right: Boolean = false,
    val boost: Boolean = false
)

enum class SpireAudioEvent {
    NONE, EAT_NODE, OVERCLOCK_START, EAT_SENTINEL, DEATH, ROUND_CLEAR, GAME_OVER
}

data class Sentinel(
    val id: Int,
    val name: String, // Red, Cyan, Gold, Violet
    var gridX: Int,
    var gridY: Int,
    var pixelX: Float,
    var pixelY: Float,
    var dir: InfiltratorDir = InfiltratorDir.UP,
    var state: SentinelState = SentinelState.HUNTING,
    var respawnTimer: Float = 0f,
    var rebootShieldSeconds: Float = 0f
)

data class SpireInfiltratorSnapshot(
    val playerGridX: Int,
    val playerGridY: Int,
    val playerPixelX: Float,
    val playerPixelY: Float,
    val playerDir: InfiltratorDir,
    val lives: Int,
    val score: Int,
    val multiplier: Int,
    val round: Int,
    val nodesRemaining: Int,
    val overclockSeconds: Float,
    val sentinels: List<Sentinel>,
    val grid: List<CharArray>,
    val gameOver: Boolean,
    val message: String,
    val elapsedSeconds: Float,
    val audioEvent: SpireAudioEvent = SpireAudioEvent.NONE,
    val boostCharge: Float = 100f,
    val isBoosting: Boolean = false
)

class SpireInfiltratorEngine(private val seed: Long = 0x53504952L) {
    companion object {
        const val COLS = 15
        const val ROWS = 15
        const val TILE_SIZE = 20f
        const val OFFSET_X = 10f
        const val OFFSET_Y = 30f
        const val TUNNEL_ROW = 7
        private const val STEP = 1f / 60f

        // 15x15 Maze Template: '#' = Wall, '.' = Data Node, 'O' = Overclock Node, ' ' = Empty
        // Row 7 features true wraparound side tunnels on cols 0..3 and 11..14!
        val BASE_MAZE = listOf(
            "###############",
            "#O.....#.....O#",
            "#.###.###.###.#",
            "#.#.........#.#",
            "#.###.# #.###.#",
            "#.....# #.....#",
            "###.### ###.###",
            "....#     #....",
            "###.#######.###",
            "#.....# #.....#",
            "#.###.# #.###.#",
            "#.#.........#.#",
            "#.###.###.###.#",
            "#O.....#.....O#",
            "###############"
        )
    }

    private var runSalt = 0L
    private var rng = seed
    private var grid = BASE_MAZE.map { it.toCharArray() }
    private var playerGridX = 7
    private var playerGridY = 11
    private var playerPixelX = 7 * TILE_SIZE + OFFSET_X + 10f
    private var playerPixelY = 11 * TILE_SIZE + OFFSET_Y + 10f
    private var playerDir = InfiltratorDir.NONE
    private var nextDir = InfiltratorDir.NONE

    private var lives = 3
    private var score = 0
    private var multiplier = 1
    private var round = 1
    private var nodesRemaining = 0
    private var overclockSeconds = 0f
    private var sentinelCombo = 0
    private var boostCharge = 100f
    private var boostingActive = false
    private var nodesEatenCounter = 0

    private var gameOver = false
    private var message = "INFILTRATE THE SPIRE MAINFRAME"
    private var elapsed = 0f
    private var accumulator = 0f
    private var currentAudioEvent = SpireAudioEvent.NONE

    private val sentinels = mutableListOf<Sentinel>()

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
        lives = 3
        score = 0
        multiplier = 1
        round = 1
        boostCharge = 100f
        boostingActive = false
        nodesEatenCounter = 0
        gameOver = false
        message = "INFILTRATE THE SPIRE MAINFRAME"
        elapsed = 0f
        accumulator = 0f
        currentAudioEvent = SpireAudioEvent.NONE
        initMazeAndEntities()
    }

    private fun initMazeAndEntities() {
        grid = BASE_MAZE.map { it.toCharArray() }
        nodesRemaining = 0
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                if (grid[r][c] == '.' || grid[r][c] == 'O') {
                    nodesRemaining++
                }
            }
        }
        resetPlayerAndSentinels()
    }

    private fun resetPlayerAndSentinels() {
        playerGridX = 7
        playerGridY = 11
        playerPixelX = tileCenterX(playerGridX)
        playerPixelY = tileCenterY(playerGridY)
        playerDir = InfiltratorDir.NONE
        nextDir = InfiltratorDir.NONE
        overclockSeconds = 0f
        sentinelCombo = 0
        boostCharge = 100f
        boostingActive = false

        sentinels.clear()
        sentinels.add(Sentinel(1, "Red", 7, 6, tileCenterX(7), tileCenterY(6), InfiltratorDir.UP))
        sentinels.add(Sentinel(2, "Cyan", 6, 7, tileCenterX(6), tileCenterY(7), InfiltratorDir.LEFT))
        sentinels.add(Sentinel(3, "Gold", 8, 7, tileCenterX(8), tileCenterY(7), InfiltratorDir.RIGHT))
        sentinels.add(Sentinel(4, "Violet", 7, 7, tileCenterX(7), tileCenterY(7), InfiltratorDir.UP))
    }

    private fun tileCenterX(col: Int): Float = col * TILE_SIZE + OFFSET_X + 10f
    private fun tileCenterY(row: Int): Float = row * TILE_SIZE + OFFSET_Y + 10f

    fun advance(deltaSeconds: Float, input: InfiltratorInput) {
        if (gameOver) return
        currentAudioEvent = SpireAudioEvent.NONE
        accumulator = (accumulator + deltaSeconds.coerceIn(0f, .1f)).coerceAtMost(.2f)
        while (accumulator >= STEP) {
            update(STEP, input)
            accumulator -= STEP
        }
    }

    private fun update(dt: Float, input: InfiltratorInput) {
        elapsed += dt

        if (overclockSeconds > 0f) {
            overclockSeconds = (overclockSeconds - dt).coerceAtLeast(0f)
            if (overclockSeconds <= 0f) {
                sentinels.forEach { if (it.state == SentinelState.VULNERABLE) it.state = SentinelState.HUNTING }
                sentinelCombo = 0
            }
        }

        // Buffer Desired Turn Input
        when {
            input.up -> nextDir = InfiltratorDir.UP
            input.down -> nextDir = InfiltratorDir.DOWN
            input.left -> nextDir = InfiltratorDir.LEFT
            input.right -> nextDir = InfiltratorDir.RIGHT
        }

        // Tactical Boost Charge Management
        val canBoost = input.boost && playerDir != InfiltratorDir.NONE && (boostCharge > 2f || (boostingActive && boostCharge > 0f))
        boostingActive = canBoost
        if (canBoost) {
            boostCharge = (boostCharge - 34f * dt).coerceAtLeast(0f)
        } else {
            boostCharge = (boostCharge + 22f * dt).coerceAtMost(100f)
        }

        val playerSpeed = (70f + (round - 1) * 4f) * (if (canBoost) 1.32f else 1f)
        movePlayer(playerSpeed * dt)

        // Move Sentinels
        val sentinelBaseSpeed = if (overclockSeconds > 0f) 38f else (51f + (round - 1) * 4.5f)
        sentinels.forEach { s ->
            if (s.rebootShieldSeconds > 0f) {
                s.rebootShieldSeconds = (s.rebootShieldSeconds - dt).coerceAtLeast(0f)
            }
            if (s.state == SentinelState.DEREFERENCED) {
                s.respawnTimer -= dt
                if (s.respawnTimer <= 0f) {
                    s.state = SentinelState.HUNTING
                    s.gridX = 7
                    s.gridY = 7
                    s.pixelX = tileCenterX(7)
                    s.pixelY = tileCenterY(7)
                    s.dir = InfiltratorDir.UP
                    s.rebootShieldSeconds = 1.5f
                }
            } else {
                moveSentinel(s, sentinelBaseSpeed * dt)
            }
        }

        checkSentinelCollisions()
    }

    private fun movePlayer(distance: Float) {
        val centerX = tileCenterX(playerGridX)
        val centerY = tileCenterY(playerGridY)

        // Allow immediate reversal at any point along a corridor, or perpendicular turns near junction center
        if (nextDir != InfiltratorDir.NONE && nextDir != playerDir) {
            if (nextDir == oppositeDir(playerDir)) {
                playerDir = nextDir
            } else if (canMove(playerGridX + nextDir.dx, playerGridY + nextDir.dy)) {
                val closeToCenter = abs(playerPixelX - centerX) <= 5.5f && abs(playerPixelY - centerY) <= 5.5f
                if (playerDir == InfiltratorDir.NONE || closeToCenter) {
                    playerDir = nextDir
                    playerPixelX = centerX
                    playerPixelY = centerY
                }
            }
        }

        if (playerDir == InfiltratorDir.NONE) return

        // Advance smoothly without 10px forward teleportation when approaching walls!
        playerPixelX += playerDir.dx * distance
        playerPixelY += playerDir.dy * distance

        // Side wraparound tunnel on Row 7
        val minTunnelX = OFFSET_X
        val maxTunnelX = OFFSET_X + COLS * TILE_SIZE
        if (playerGridY == TUNNEL_ROW) {
            if (playerPixelX < minTunnelX) {
                playerPixelX += COLS * TILE_SIZE
            } else if (playerPixelX >= maxTunnelX) {
                playerPixelX -= COLS * TILE_SIZE
            }
        }

        // Clamp against blocking wall only after reaching the current tile's center
        val curCol = floor(((playerPixelX - OFFSET_X) / TILE_SIZE).toDouble()).toInt().coerceIn(0, COLS - 1)
        val curRow = floor(((playerPixelY - OFFSET_Y) / TILE_SIZE).toDouble()).toInt().coerceIn(0, ROWS - 1)
        val curCenterX = tileCenterX(playerGridX)
        val curCenterY = tileCenterY(playerGridY)
        if (!canMove(playerGridX + playerDir.dx, playerGridY + playerDir.dy)) {
            when (playerDir) {
                InfiltratorDir.RIGHT -> if (playerPixelX > curCenterX) playerPixelX = curCenterX
                InfiltratorDir.LEFT -> if (playerPixelX < curCenterX) playerPixelX = curCenterX
                InfiltratorDir.DOWN -> if (playerPixelY > curCenterY) playerPixelY = curCenterY
                InfiltratorDir.UP -> if (playerPixelY < curCenterY) playerPixelY = curCenterY
                InfiltratorDir.NONE -> Unit
            }
        } else {
            playerGridX = ((playerPixelX - OFFSET_X - 10f) / TILE_SIZE).roundToInt().coerceIn(0, COLS - 1)
            playerGridY = ((playerPixelY - OFFSET_Y - 10f) / TILE_SIZE).roundToInt().coerceIn(0, ROWS - 1)
        }

        // Keep perpendicular axis cleanly aligned to corridor centerline
        if (playerDir.dx != 0) playerPixelY = tileCenterY(playerGridY)
        if (playerDir.dy != 0) playerPixelX = tileCenterX(playerGridX)

        // Eat Data Nodes & Overclock Cores
        val eatCol = curCol.coerceIn(0, COLS - 1)
        val eatRow = curRow.coerceIn(0, ROWS - 1)
        val activeCol = playerGridX
        val activeRow = playerGridY
        for ((r, c) in listOf(activeRow to activeCol, eatRow to eatCol)) {
            val cell = grid[r][c]
            if (cell == '.') {
                grid[r][c] = ' '
                nodesRemaining--
                nodesEatenCounter++
                score += 45 * multiplier
                // Throttle dot audio slightly (every 2nd dot) so rapid traversal feels rhythmic rather than harsh
                if (nodesEatenCounter % 2 == 1 && currentAudioEvent == SpireAudioEvent.NONE) {
                    currentAudioEvent = SpireAudioEvent.EAT_NODE
                }
                if (nodesRemaining <= 0) {
                    completeSector()
                    return
                }
            } else if (cell == 'O') {
                grid[r][c] = ' '
                nodesRemaining--
                score += 250 * multiplier
                overclockSeconds = 8.0f
                sentinelCombo = 0
                sentinels.forEach { if (it.state != SentinelState.DEREFERENCED) it.state = SentinelState.VULNERABLE }
                message = "OVERCLOCK OVERDRIVE // SENTINELS VULNERABLE"
                currentAudioEvent = SpireAudioEvent.OVERCLOCK_START
                if (nodesRemaining <= 0) {
                    completeSector()
                    return
                }
            }
        }
    }

    private fun moveSentinel(s: Sentinel, distance: Float) {
        val centerX = tileCenterX(s.gridX)
        val centerY = tileCenterY(s.gridY)

        val closeToCenter = abs(s.pixelX - centerX) < 3f && abs(s.pixelY - centerY) < 3f
        if (closeToCenter) {
            s.pixelX = centerX
            s.pixelY = centerY

            val validDirs = listOf(InfiltratorDir.UP, InfiltratorDir.DOWN, InfiltratorDir.LEFT, InfiltratorDir.RIGHT)
                .filter { d -> canMove(s.gridX + d.dx, s.gridY + d.dy) && d != oppositeDir(s.dir) }
                .ifEmpty {
                    listOf(InfiltratorDir.UP, InfiltratorDir.DOWN, InfiltratorDir.LEFT, InfiltratorDir.RIGHT)
                        .filter { d -> canMove(s.gridX + d.dx, s.gridY + d.dy) }
                }

            if (validDirs.isNotEmpty()) {
                s.dir = if (s.state == SentinelState.VULNERABLE) {
                    // Flee away from player while vulnerable
                    validDirs.maxByOrNull { d ->
                        val nx = (s.gridX + d.dx + COLS) % COLS
                        val ny = s.gridY + d.dy
                        abs(nx - playerGridX) + abs(ny - playerGridY)
                    } ?: validDirs.random(randomSource())
                } else {
                    when (s.name) {
                        "Red" -> {
                            validDirs.minByOrNull { d ->
                                val nx = (s.gridX + d.dx + COLS) % COLS
                                val ny = s.gridY + d.dy
                                abs(nx - playerGridX) + abs(ny - playerGridY)
                            } ?: validDirs.random(randomSource())
                        }
                        "Cyan" -> {
                            val targetX = (playerGridX + playerDir.dx * 2).coerceIn(0, COLS - 1)
                            val targetY = (playerGridY + playerDir.dy * 2).coerceIn(0, ROWS - 1)
                            validDirs.minByOrNull { d ->
                                val nx = (s.gridX + d.dx + COLS) % COLS
                                val ny = s.gridY + d.dy
                                abs(nx - targetX) + abs(ny - targetY)
                            } ?: validDirs.random(randomSource())
                        }
                        else -> validDirs.random(randomSource())
                    }
                }
            }
        }

        s.pixelX += s.dir.dx * distance
        s.pixelY += s.dir.dy * distance

        val minTunnelX = OFFSET_X
        val maxTunnelX = OFFSET_X + COLS * TILE_SIZE
        if (s.gridY == TUNNEL_ROW) {
            if (s.pixelX < minTunnelX) s.pixelX += COLS * TILE_SIZE
            else if (s.pixelX >= maxTunnelX) s.pixelX -= COLS * TILE_SIZE
        }

        s.gridX = ((s.pixelX - OFFSET_X - 10f) / TILE_SIZE).roundToInt().coerceIn(0, COLS - 1)
        s.gridY = ((s.pixelY - OFFSET_Y - 10f) / TILE_SIZE).roundToInt().coerceIn(0, ROWS - 1)
    }

    private fun checkSentinelCollisions() {
        sentinels.forEach { s ->
            if (s.state != SentinelState.DEREFERENCED) {
                val dist = abs(playerPixelX - s.pixelX) + abs(playerPixelY - s.pixelY)
                if (dist < 13.5f) {
                    if (s.state == SentinelState.VULNERABLE) {
                        s.state = SentinelState.DEREFERENCED
                        s.respawnTimer = 6f
                        s.rebootShieldSeconds = 0f
                        sentinelCombo++
                        val comboScore = 350 * sentinelCombo * multiplier
                        score += comboScore
                        message = "ICE ${s.name.uppercase()} DEREFERENCED // +$comboScore PTS"
                        currentAudioEvent = SpireAudioEvent.EAT_SENTINEL
                    } else if (s.rebootShieldSeconds <= 0f) {
                        killPlayer("CAUGHT BY ICE ${s.name.uppercase()}")
                        return
                    }
                }
            }
        }
    }

    private fun killPlayer(reason: String) {
        lives--
        multiplier = 1
        message = reason
        currentAudioEvent = SpireAudioEvent.DEATH
        if (lives <= 0) {
            gameOver = true
            message = "SYSTEM PURGE // $reason"
            currentAudioEvent = SpireAudioEvent.GAME_OVER
        } else {
            resetPlayerAndSentinels()
        }
    }

    private fun completeSector() {
        round++
        score += 1400 * multiplier
        multiplier = (multiplier + 1).coerceAtMost(4)
        message = "SECTOR CLEARED // ACCESSING LAYER $round"
        currentAudioEvent = SpireAudioEvent.ROUND_CLEAR
        initMazeAndEntities()
    }

    private fun canMove(c: Int, r: Int): Boolean {
        if (r !in 0 until ROWS) return false
        if (r == TUNNEL_ROW && (c == -1 || c == COLS)) return true
        if (c !in 0 until COLS) return false
        return grid[r][c] != '#'
    }

    private fun oppositeDir(d: InfiltratorDir): InfiltratorDir = when (d) {
        InfiltratorDir.UP -> InfiltratorDir.DOWN
        InfiltratorDir.DOWN -> InfiltratorDir.UP
        InfiltratorDir.LEFT -> InfiltratorDir.RIGHT
        InfiltratorDir.RIGHT -> InfiltratorDir.LEFT
        InfiltratorDir.NONE -> InfiltratorDir.NONE
    }

    private fun randomSource(): kotlin.random.Random {
        rng = rng * 6364136223846793005L + 1442695040888963407L
        return kotlin.random.Random(rng)
    }

    fun snapshot() = SpireInfiltratorSnapshot(
        playerGridX = playerGridX,
        playerGridY = playerGridY,
        playerPixelX = playerPixelX,
        playerPixelY = playerPixelY,
        playerDir = playerDir,
        lives = lives,
        score = score,
        multiplier = multiplier,
        round = round,
        nodesRemaining = nodesRemaining,
        overclockSeconds = overclockSeconds,
        sentinels = sentinels.map { it.copy() },
        grid = grid.map { it.clone() },
        gameOver = gameOver,
        message = message,
        elapsedSeconds = elapsed,
        audioEvent = currentAudioEvent,
        boostCharge = boostCharge,
        isBoosting = boostingActive
    )
}
