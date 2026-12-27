package com.example.starborn.feature.arcade.games.canopyhopper

import kotlin.math.abs
import kotlin.math.roundToInt

enum class CanopyDirection { UP, DOWN, LEFT, RIGHT }

data class CanopyHopperInput(
    val up: Boolean = false,
    val down: Boolean = false,
    val left: Boolean = false,
    val right: Boolean = false,
    val hop: Boolean = false
)

enum class CanopyHopperAudioEvent {
    NONE, HOP, NEST_CLAIMED, SPLAT, SPLASH, PICKUP, ROUND_CLEAR, GAME_OVER
}

data class CanopyPlatform(
    val id: Int,
    val lane: Int,
    val x: Float,
    val width: Float,
    val speed: Float,
    val isLilypad: Boolean = false,
    val isEel: Boolean = false,
    val electrified: Boolean = false,
    val charging: Boolean = false
)

data class CanopyHazard(
    val id: Int,
    val lane: Int,
    val x: Float,
    val width: Float,
    val speed: Float,
    val type: String = "skimmer"
)

data class CanopyPickup(
    val id: Int,
    val lane: Int,
    val x: Float,
    val type: String = "golden_spore", // "golden_spore" or "firefly"
    val collected: Boolean = false,
    val carrierPlatformId: Int? = null
)

data class CanopyHopperSnapshot(
    val hopperGridX: Int,
    val hopperGridY: Int,
    val hopperPixelX: Float,
    val hopperPixelY: Float,
    val hopProgress: Float,
    val facing: CanopyDirection,
    val lives: Int,
    val score: Int,
    val multiplier: Int,
    val round: Int,
    val nests: List<Boolean>, // 5 nest states
    val platforms: List<CanopyPlatform>,
    val hazards: List<CanopyHazard>,
    val pickups: List<CanopyPickup>,
    val poisonFog: Float, // 0f to 100f
    val gameOver: Boolean,
    val message: String,
    val elapsedSeconds: Float,
    val audioEvent: CanopyHopperAudioEvent = CanopyHopperAudioEvent.NONE
)

class CanopyHopperEngine(private val seed: Long = 0x504F4432L) {
    companion object {
        const val WORLD_WIDTH = 320f
        const val WORLD_HEIGHT = 360f
        const val TILE_WIDTH = 32f
        const val LANE_HEIGHT = 36f
        const val GRID_COLS = 10
        const val GRID_ROWS = 9
        const val NEST_COUNT = 5
        private const val STEP = 1f / 60f
    }

    private var runSalt = 0L
    private var rng = seed
    private var gridX = 4
    private var gridY = 8
    private var prevGridX = 4
    private var prevGridY = 8
    private var pixelX = 4 * TILE_WIDTH + 16f
    private var pixelY = 8 * LANE_HEIGHT + 18f
    private var hopStartX = pixelX
    private var hopTargetX = pixelX
    private var hopAnim = 1f
    private var facing = CanopyDirection.UP
    private var lives = 3
    private var score = 0
    private var multiplier = 1
    private var round = 1
    private var nests = MutableList(NEST_COUNT) { false }
    private var poisonFog = 0f
    private var gameOver = false
    private var message = "CROSS THE SWAMP TO THE CANOPY"
    private var elapsed = 0f
    private var accumulator = 0f
    private var audioEvent = CanopyHopperAudioEvent.NONE

    private var prevInput = CanopyHopperInput()
    private var pendingHop: CanopyDirection? = null
    private var platforms = mutableListOf<CanopyPlatform>()
    private var hazards = mutableListOf<CanopyHazard>()
    private var pickups = mutableListOf<CanopyPickup>()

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
        gridX = 4; gridY = 8; prevGridX = 4; prevGridY = 8
        pixelX = 4 * TILE_WIDTH + 16f; pixelY = 8 * LANE_HEIGHT + 18f
        hopStartX = pixelX; hopTargetX = pixelX
        hopAnim = 1f; facing = CanopyDirection.UP
        lives = 3; score = 0; multiplier = 1; round = 1
        nests = MutableList(NEST_COUNT) { false }
        poisonFog = 0f; gameOver = false
        message = "CROSS THE SWAMP TO THE CANOPY"; elapsed = 0f; accumulator = 0f
        audioEvent = CanopyHopperAudioEvent.NONE
        prevInput = CanopyHopperInput()
        clearPendingHop()
        spawnEntities()
    }

    fun queueHop(direction: CanopyDirection) {
        pendingHop = direction
    }

    fun clearPendingHop() {
        pendingHop = null
    }

    fun advance(deltaSeconds: Float, input: CanopyHopperInput) {
        if (gameOver) return
        audioEvent = CanopyHopperAudioEvent.NONE
        accumulator = (accumulator + deltaSeconds.coerceIn(0f, .1f)).coerceAtMost(.2f)
        while (accumulator >= STEP) {
            update(STEP, input)
            accumulator -= STEP
        }
    }

    private fun update(dt: Float, input: CanopyHopperInput) {
        elapsed += dt
        val speedScale = 1f + (round - 1) * 0.14f
        updateEntities(dt, speedScale)

        // Poison fog slowly creeping up
        poisonFog = (poisonFog + (2.3f + round * 0.35f) * dt).coerceAtMost(100f)
        if (poisonFog >= 100f) {
            killHopper("POISON FOG ENGULFED THE SWAMP", isSplash = false)
            return
        }

        // Handle Player Input (Edge-Triggered)
        val edgeUp = input.up && !prevInput.up
        val edgeDown = input.down && !prevInput.down
        val edgeLeft = input.left && !prevInput.left
        val edgeRight = input.right && !prevInput.right
        val edgeHop = input.hop && !prevInput.hop
        prevInput = input

        when {
            edgeUp || edgeHop -> queueHop(CanopyDirection.UP)
            edgeDown -> queueHop(CanopyDirection.DOWN)
            edgeLeft -> queueHop(CanopyDirection.LEFT)
            edgeRight -> queueHop(CanopyDirection.RIGHT)
        }
        if (hopAnim >= 1f) {
            when (pendingHop) {
                CanopyDirection.UP -> moveHopper(0, -1, CanopyDirection.UP)
                CanopyDirection.DOWN -> moveHopper(0, 1, CanopyDirection.DOWN)
                CanopyDirection.LEFT -> moveHopper(-1, 0, CanopyDirection.LEFT)
                CanopyDirection.RIGHT -> moveHopper(1, 0, CanopyDirection.RIGHT)
                null -> Unit
            }
            clearPendingHop()
        }

        // Smooth Hop Animation Interpolation (preserving continuous river log drift once landed!)
        if (hopAnim < 1f) {
            hopAnim = (hopAnim + 10f * dt).coerceAtMost(1f)
            val startY = prevGridY * LANE_HEIGHT + 18f
            val targetY = gridY * LANE_HEIGHT + 18f
            pixelX = hopStartX + (hopTargetX - hopStartX) * hopAnim
            pixelY = startY + (targetY - startY) * hopAnim
            gridX = ((pixelX - 16f) / TILE_WIDTH).roundToInt().coerceIn(0, GRID_COLS - 1)
        } else {
            pixelY = gridY * LANE_HEIGHT + 18f
            if (gridY !in 1..3 && gridY != 0) {
                pixelX = gridX * TILE_WIDTH + 16f
            }
        }

        // Check River Riding / Water Collision (Lanes 1, 2, 3)
        if (gridY in 1..3 && hopAnim >= 0.85f) {
            val standingPlatform = platforms.firstOrNull { plat ->
                plat.lane == gridY && pixelX >= plat.x - 8f && pixelX <= plat.x + plat.width + 8f
            }

            if (standingPlatform == null) {
                killHopper("LOST IN THE SWAMP RAPIDS", isSplash = true)
                return
            } else if (standingPlatform.isEel && standingPlatform.electrified) {
                killHopper("ELECTROCUTED BY VOLT EEL", isSplash = true)
                return
            } else {
                // Ride along with the drifting river log or lilypad!
                val drift = standingPlatform.speed * speedScale * dt
                pixelX += drift
                hopStartX = pixelX
                hopTargetX = pixelX
                gridX = ((pixelX - 16f) / TILE_WIDTH).roundToInt().coerceIn(0, GRID_COLS - 1)
                if (pixelX < 4f || pixelX > WORLD_WIDTH - 4f) {
                    killHopper("SWEPT OFF-SCREEN BY CURRENT", isSplash = true)
                    return
                }
            }
        }

        // Check Road / Thicket Hazard Collision (Lanes 5, 6, 7)
        if (gridY in 5..7) {
            val hitHazard = hazards.firstOrNull { h ->
                h.lane == gridY && abs(pixelX - (h.x + h.width / 2f)) < (h.width / 2f + 7f)
            }
            if (hitHazard != null) {
                killHopper("CRUSHED IN PREDATOR THICKET", isSplash = false)
                return
            }
        }

        // Check Pickups
        val pickup = pickups.firstOrNull { !it.collected && it.lane == gridY && abs(pixelX - it.x) < 17f }
        if (pickup != null) {
            pickups = pickups.map { if (it.id == pickup.id) it.copy(collected = true) else it }.toMutableList()
            if (pickup.type == "golden_spore") {
                val pts = 350 * multiplier
                score += pts
                poisonFog = (poisonFog - 22f).coerceAtLeast(0f)
                message = "GOLDEN SPORE DIGESTED // +$pts PTS"
                audioEvent = CanopyHopperAudioEvent.PICKUP
            } else {
                val pts = 250 * multiplier
                score += pts
                poisonFog = (poisonFog - 35f).coerceAtLeast(0f)
                message = "GLOW FIREFLY SNAGGED // FOG CLEARED"
                audioEvent = CanopyHopperAudioEvent.PICKUP
            }
        }

        // Check Canopy Nest Arrival (Lane 0) — resolve when hop reaches the nest bank!
        if (gridY == 0 && hopAnim >= 0.88f) {
            val matchedNest = (0 until NEST_COUNT).minByOrNull { idx ->
                val nestCenterX = (idx * 2 + 1) * TILE_WIDTH + 16f
                abs(pixelX - nestCenterX)
            } ?: 0
            val nestCenterX = (matchedNest * 2 + 1) * TILE_WIDTH + 16f
            val alignedWithNest = abs(pixelX - nestCenterX) <= 15.5f

            if (alignedWithNest && !nests[matchedNest]) {
                nests[matchedNest] = true
                val nestBonus = 350 * multiplier
                val timeBonus = ((100f - poisonFog) * 4f).roundToInt()
                score += nestBonus + timeBonus
                multiplier = (multiplier + 1).coerceAtMost(4)
                poisonFog = 0f
                message = "CANOPY NEST CLAIMED // ${multiplier}X"
                audioEvent = CanopyHopperAudioEvent.NEST_CLAIMED

                if (nests.all { it }) {
                    completeRound()
                } else {
                    respawnAtBottom()
                }
            } else if (alignedWithNest && nests[matchedNest]) {
                // Already occupied nest: bounce safely back onto the Lane-1 platform we leaped from
                gridY = 1
                prevGridY = 1
                pixelX = hopStartX
                pixelY = 1 * LANE_HEIGHT + 18f
                gridX = ((pixelX - 16f) / TILE_WIDTH).roundToInt().coerceIn(0, GRID_COLS - 1)
                hopAnim = 1f
                message = "NEST ALREADY OCCUPIED"
            } else {
                killHopper("IMPALED ON CANOPY BRAMBLES", isSplash = false)
            }
        }
    }

    private fun moveHopper(dx: Int, dy: Int, dir: CanopyDirection) {
        val currentCol = ((pixelX - 16f) / TILE_WIDTH).roundToInt().coerceIn(0, GRID_COLS - 1)
        val newY = (gridY + dy).coerceIn(0, GRID_ROWS - 1)
        val desiredX = when {
            dx != 0 -> (pixelX + dx * TILE_WIDTH).coerceIn(16f, WORLD_WIDTH - 16f)
            newY in 1..3 || newY == 0 -> pixelX.coerceIn(16f, WORLD_WIDTH - 16f)
            else -> currentCol * TILE_WIDTH + 16f
        }
        val newCol = ((desiredX - 16f) / TILE_WIDTH).roundToInt().coerceIn(0, GRID_COLS - 1)

        val movedHorizontally = dx != 0 && abs(desiredX - pixelX) > 2f
        val movedVertically = newY != gridY
        if (movedHorizontally || movedVertically) {
            prevGridX = gridX
            prevGridY = gridY
            hopStartX = pixelX
            hopTargetX = desiredX
            gridX = newCol
            gridY = newY
            facing = dir
            hopAnim = 0f
            if (dy < 0) {
                score += 10 * multiplier
            }
            audioEvent = CanopyHopperAudioEvent.HOP
        }
    }

    private fun killHopper(reason: String, isSplash: Boolean) {
        lives--
        multiplier = 1
        message = reason
        audioEvent = if (isSplash) CanopyHopperAudioEvent.SPLASH else CanopyHopperAudioEvent.SPLAT
        if (lives <= 0) {
            gameOver = true
            message = "GAME OVER // $reason"
            audioEvent = CanopyHopperAudioEvent.GAME_OVER
        } else {
            respawnAtBottom()
        }
    }

    private fun respawnAtBottom() {
        clearPendingHop()
        gridX = 4
        gridY = 8
        prevGridX = 4
        prevGridY = 8
        pixelX = 4 * TILE_WIDTH + 16f
        pixelY = 8 * LANE_HEIGHT + 18f
        hopStartX = pixelX
        hopTargetX = pixelX
        hopAnim = 1f
        facing = CanopyDirection.UP
    }

    private fun completeRound() {
        round++
        score += 1200 * multiplier
        nests = MutableList(NEST_COUNT) { false }
        poisonFog = 0f
        message = "SWAMP MASTERED // ADVANCING TO TIER $round"
        audioEvent = CanopyHopperAudioEvent.ROUND_CLEAR
        respawnAtBottom()
        spawnEntities()
    }

    private fun updateEntities(dt: Float, speedScale: Float) {
        platforms = platforms.map { plat ->
            var newX = plat.x + plat.speed * speedScale * dt
            if (plat.speed > 0 && newX > WORLD_WIDTH + 20f) {
                newX = -plat.width - 20f
            } else if (plat.speed < 0 && newX < -plat.width - 20f) {
                newX = WORLD_WIDTH + 20f
            }
            val phase = (elapsed * 2.5f + plat.id).toInt() % 4
            plat.copy(x = newX, electrified = plat.isEel && phase == 0, charging = plat.isEel && phase == 3)
        }.toMutableList()

        hazards = hazards.map { h ->
            var newX = h.x + h.speed * speedScale * dt
            if (h.speed > 0 && newX > WORLD_WIDTH + 20f) {
                newX = -h.width - 20f
            } else if (h.speed < 0 && newX < -h.width - 20f) {
                newX = WORLD_WIDTH + 20f
            }
            h.copy(x = newX)
        }.toMutableList()

        // Keep river-borne pickups anchored to their log!
        pickups = pickups.map { p ->
            if (p.collected || p.carrierPlatformId == null) {
                p
            } else {
                val carrier = platforms.firstOrNull { it.id == p.carrierPlatformId }
                if (carrier != null) p.copy(x = carrier.x + carrier.width * 0.5f) else p
            }
        }.toMutableList()
    }

    private fun wrapSpawnX(rawX: Float, width: Float): Float {
        val span = WORLD_WIDTH + width + 40f
        return ((rawX + 20f) % span + span) % span - 20f
    }

    private fun nextFloat(): Float {
        rng = rng * 6364136223846793005L + 1442695040888963407L
        return ((rng ushr 40) and 0xFFFFFF).toFloat() / 0xFFFFFF.toFloat()
    }

    private fun spawnEntities() {
        platforms.clear()
        hazards.clear()
        pickups.clear()

        val o1 = nextFloat() * WORLD_WIDTH
        val o2 = nextFloat() * WORLD_WIDTH
        val o3 = nextFloat() * WORLD_WIDTH
        val o5 = nextFloat() * WORLD_WIDTH
        val o6 = nextFloat() * WORLD_WIDTH
        val o7 = nextFloat() * WORLD_WIDTH

        // River Lane 1 (Moving Right - Lilypads)
        platforms.add(CanopyPlatform(1, 1, wrapSpawnX(10f + o1, 44f), 44f, 38f, isLilypad = true))
        platforms.add(CanopyPlatform(2, 1, wrapSpawnX(120f + o1, 44f), 44f, 38f, isLilypad = true))
        platforms.add(CanopyPlatform(3, 1, wrapSpawnX(230f + o1, 44f), 44f, 38f, isLilypad = true))

        // River Lane 2 (Moving Left - Medium Logs)
        val log5X = wrapSpawnX(160f + o2, 68f)
        platforms.add(CanopyPlatform(4, 2, wrapSpawnX(20f + o2, 68f), 68f, -44f))
        platforms.add(CanopyPlatform(5, 2, log5X, 68f, -44f))
        platforms.add(CanopyPlatform(6, 2, wrapSpawnX(290f + o2, 68f), 68f, -44f))

        // River Lane 3 (Moving Right - Moss Logs & Volt Eels)
        platforms.add(CanopyPlatform(7, 3, wrapSpawnX(0f + o3, 85f), 85f, 32f))
        platforms.add(CanopyPlatform(8, 3, wrapSpawnX(140f + o3, 50f), 50f, 32f, isEel = true))
        platforms.add(CanopyPlatform(9, 3, wrapSpawnX(240f + o3, 85f), 85f, 32f))

        // Road Lane 5 (Moving Left - Hover Skimmers)
        hazards.add(CanopyHazard(10, 5, wrapSpawnX(40f + o5, 34f), 34f, -54f, "skimmer"))
        hazards.add(CanopyHazard(11, 5, wrapSpawnX(185f + o5, 34f), 34f, -54f, "skimmer"))

        // Road Lane 6 (Moving Right - Razor Centipedes)
        hazards.add(CanopyHazard(12, 6, wrapSpawnX(20f + o6, 44f), 44f, 42f, "centipede"))
        hazards.add(CanopyHazard(13, 6, wrapSpawnX(175f + o6, 44f), 44f, 42f, "centipede"))

        // Road Lane 7 (Moving Left - Swamp Prowlers): keep initial spawn doorway clear of start column (x = 144f)
        val spawnDoorX = 4 * TILE_WIDTH + 16f
        var safeO7 = o7
        val rawP14 = wrapSpawnX(60f + safeO7, 50f)
        val rawP15 = wrapSpawnX(220f + safeO7, 50f)
        if ((spawnDoorX >= rawP14 - 14f && spawnDoorX <= rawP14 + 64f) ||
            (spawnDoorX >= rawP15 - 14f && spawnDoorX <= rawP15 + 64f)
        ) {
            safeO7 += 95f
        }
        hazards.add(CanopyHazard(14, 7, wrapSpawnX(60f + safeO7, 50f), 50f, -32f, "prowler"))
        hazards.add(CanopyHazard(15, 7, wrapSpawnX(220f + safeO7, 50f), 50f, -32f, "prowler"))

        // Pickups on Median Bank (Lane 4) and riding Log #5 on River Lane 2
        val leftBankCol = 1 + (nextFloat() * 3f).toInt().coerceIn(0, 2)
        val rightBankCol = 6 + (nextFloat() * 3f).toInt().coerceIn(0, 2)
        pickups.add(CanopyPickup(101, 4, leftBankCol * TILE_WIDTH + 16f, "golden_spore"))
        pickups.add(CanopyPickup(102, 4, rightBankCol * TILE_WIDTH + 16f, "firefly"))
        pickups.add(CanopyPickup(103, 2, log5X + 34f, "golden_spore", carrierPlatformId = 5))
    }

    fun snapshot() = CanopyHopperSnapshot(
        hopperGridX = gridX,
        hopperGridY = gridY,
        hopperPixelX = pixelX,
        hopperPixelY = pixelY,
        hopProgress = hopAnim,
        facing = facing,
        lives = lives,
        score = score,
        multiplier = multiplier,
        round = round,
        nests = nests.toList(),
        platforms = platforms.toList(),
        hazards = hazards.toList(),
        pickups = pickups.toList(),
        poisonFog = poisonFog,
        gameOver = gameOver,
        message = message,
        elapsedSeconds = elapsed,
        audioEvent = audioEvent
    )
}
