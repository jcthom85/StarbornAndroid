package com.example.starborn.feature.hub.presentation

data class HubLabelPoint(val x: Float, val y: Float)

data class HubLabelSize(val width: Float, val height: Float)

data class HubLabelRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f

    fun inflate(delta: Float): HubLabelRect =
        HubLabelRect(left - delta, top - delta, right + delta, bottom + delta)
}

data class HubLabelInput(
    val id: String,
    val anchor: HubLabelPoint,
    val artwork: HubLabelRect?,
    val size: HubLabelSize
)

data class HubLabelPlacement(
    val bounds: HubLabelRect,
    val leader: Boolean
)

/**
 * Deterministic collision-avoiding label solver shared by Android and Desktop hub maps.
 * Places each destination pill cleanly around its ground anchor without overlapping sibling
 * labels, node artwork, or reserved HUD rects, flagging [HubLabelPlacement.leader] when
 * displaced so the renderer can draw a crisp subtle callout line.
 */
fun solveHubLabelLayout(
    nodes: List<HubLabelInput>,
    image: HubLabelRect,
    viewport: HubLabelRect,
    reserved: List<HubLabelRect> = emptyList(),
    priorityId: String? = null,
    gap: Float = 6f,
    minimumTarget: Float = 0f
): Map<String, HubLabelPlacement> {
    fun overlap(a: HubLabelRect, b: HubLabelRect): Float =
        ((minOf(a.right, b.right) - maxOf(a.left, b.left)).coerceAtLeast(0f) *
            (minOf(a.bottom, b.bottom) - maxOf(a.top, b.top)).coerceAtLeast(0f))

    fun padded(r: HubLabelRect): HubLabelRect = r.inflate(gap)

    val placed = linkedMapOf<String, HubLabelPlacement>()
    val obstacles = nodes.mapNotNull { it.artwork?.let(::padded) } + reserved.map(::padded)

    val ordered = nodes.sortedWith(
        compareBy<HubLabelInput> { if (it.id == priorityId) 0 else 1 }
            .thenBy { it.anchor.y }
            .thenBy { it.id }
    )

    ordered.forEach { node ->
        val w = node.size.width.coerceAtMost(viewport.width)
        val h = node.size.height.coerceAtMost(viewport.height)
        val art = node.artwork ?: HubLabelRect(node.anchor.x, node.anchor.y, node.anchor.x, node.anchor.y)

        val below = HubLabelPoint(node.anchor.x - w * 0.5f, maxOf(node.anchor.y, art.bottom) + gap)
        val above = HubLabelPoint(node.anchor.x - w * 0.5f, art.top - gap - h)
        val left = HubLabelPoint(art.left - gap - w, node.anchor.y - h * 0.5f)
        val right = HubLabelPoint(art.right + gap, node.anchor.y - h * 0.5f)

        val candidates = mutableListOf(below, above, left, right)
        // Side nudges around default below/above positions keep labels close to their node on portrait phones.
        for (dx in listOf(-w * 0.35f, w * 0.35f, -w * 0.65f, w * 0.65f)) {
            candidates.add(HubLabelPoint(below.x + dx, below.y))
            candidates.add(HubLabelPoint(above.x + dx, above.y))
        }
        // Adjacent margin callouts when the map is crowded (e.g., wide desktop margins or edge nodes).
        for (dy in listOf(0f, -32f, 32f, -64f, 64f, -96f, 96f)) {
            candidates.add(HubLabelPoint(image.left - gap - w, node.anchor.y - h * 0.5f + dy))
            candidates.add(HubLabelPoint(image.right + gap, node.anchor.y - h * 0.5f + dy))
        }
        for (dy in listOf(-24f, 24f, -48f, 48f, -72f, 72f)) {
            candidates.add(HubLabelPoint(below.x, below.y + dy))
        }

        val rects = candidates.map { p ->
            val x = p.x.coerceIn(viewport.left, (viewport.right - w).coerceAtLeast(viewport.left))
            val y = p.y.coerceIn(viewport.top, (viewport.bottom - h).coerceAtLeast(viewport.top))
            HubLabelRect(x, y, x + w, y + h)
        }.distinct()

        val occupied = obstacles + placed.values.map { padded(it.bounds) }
        fun penalty(r: HubLabelRect): Double = occupied.sumOf { overlap(r, it).toDouble() }

        fun routeCrossings(r: HubLabelRect): Int {
            val endX = node.anchor.x.coerceIn(r.left, r.right)
            val endY = node.anchor.y.coerceIn(r.top, r.bottom)
            fun intersectsLine(box: HubLabelRect): Boolean {
                var near = 0f
                var far = 1f
                val axes = listOf(
                    Triple(node.anchor.x, endX - node.anchor.x, box.left to box.right),
                    Triple(node.anchor.y, endY - node.anchor.y, box.top to box.bottom)
                )
                for ((start, delta, bounds) in axes) {
                    val (low, high) = bounds
                    if (delta == 0f) {
                        if (start < low || start > high) return false
                    } else {
                        val a = (low - start) / delta
                        val b = (high - start) / delta
                        near = maxOf(near, minOf(a, b))
                        far = minOf(far, maxOf(a, b))
                        if (near > far) return false
                    }
                }
                return true
            }
            val otherBoxes = nodes.filter { it.id != node.id }.mapNotNull { it.artwork } +
                reserved + placed.values.map { it.bounds }
            return otherBoxes.count(::intersectsLine)
        }

        fun distance(r: HubLabelRect): Float {
            val dx = r.centerX - node.anchor.x
            val dy = r.centerY - node.anchor.y
            fun target(box: HubLabelRect): HubLabelRect {
                val tw = box.width.coerceAtLeast(minimumTarget)
                val th = box.height.coerceAtLeast(minimumTarget)
                return HubLabelRect(
                    box.centerX - tw * 0.5f,
                    box.centerY - th * 0.5f,
                    box.centerX + tw * 0.5f,
                    box.centerY + th * 0.5f
                )
            }
            val targetOverlap = placed.values.sumOf { overlap(target(r), target(it.bounds)).toDouble() }.toFloat()
            return dx * dx + dy * dy + targetOverlap * 4f
        }

        val chosen = rects.take(2).firstOrNull { penalty(it) == 0.0 && routeCrossings(it) == 0 }
            ?: rects.filter { penalty(it) == 0.0 }.minWithOrNull(compareBy<HubLabelRect>(::routeCrossings).thenBy(::distance))
            ?: rects.minWith(compareBy<HubLabelRect> { penalty(it) }.thenBy(::distance))
        val defaultRect = rects.first()
        val displaced = kotlin.math.abs(chosen.centerX - defaultRect.centerX) > 4f ||
            kotlin.math.abs(chosen.centerY - defaultRect.centerY) > 4f
        placed[node.id] = HubLabelPlacement(chosen, displaced)
    }
    return placed
}
