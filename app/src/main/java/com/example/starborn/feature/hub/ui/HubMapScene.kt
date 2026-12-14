package com.example.starborn.feature.hub.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.starborn.feature.hub.presentation.HubLabelInput
import com.example.starborn.feature.hub.presentation.HubLabelPoint
import com.example.starborn.feature.hub.presentation.HubLabelRect
import com.example.starborn.feature.hub.presentation.HubLabelSize
import com.example.starborn.feature.hub.presentation.HubMapLayouts
import com.example.starborn.feature.hub.presentation.nodeMatchesQuest
import com.example.starborn.feature.hub.presentation.solveHubLabelLayout
import com.example.starborn.feature.hub.viewmodel.HubNodeUi
import com.example.starborn.feature.hub.viewmodel.HubQuestUi
import kotlin.math.roundToInt
import kotlin.math.sin

private data class PreparedHubNode(
    val node: HubNodeUi,
    val painter: Painter?,
    val anchorX: Float,
    val anchorY: Float,
    val imageSizePx: Float,
    val anchorRatio: Float,
    val artworkRect: HubLabelRect?,
    val labelSize: HubLabelSize
)

/**
 * Full-bleed authored map scene with shared ground anchors, collision-free label placement,
 * subtle leader lines, and a "HERE" beacon for the player's current location.
 */
@Composable
internal fun HubMapScene(
    hubId: String?,
    background: Painter,
    nodes: List<HubNodeUi>,
    selectedId: String?,
    trackedQuest: HubQuestUi?,
    onSelect: (HubNodeUi) -> Unit,
    onEnter: (HubNodeUi) -> Unit,
    modifier: Modifier = Modifier,
    newlyUnlockedNodeId: String? = null,
    visualTheme: HubVisualTheme = hubVisualTheme(hubId, null),
    reducedMotion: Boolean = false
) {
    val layout = HubMapLayouts.all[hubId] ?: return
    val textMeasurer = rememberTextMeasurer()

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val intrinsic = background.intrinsicSize
        val aspect = if (intrinsic.width > 0 && intrinsic.height > 0) intrinsic.width / intrinsic.height else 9f / 16f
        val viewportWidthPx = constraints.maxWidth.toFloat()
        val viewportHeightPx = constraints.maxHeight.toFloat()
        val transform = HubMapTransform.fit(viewportWidthPx, viewportHeightPx, aspect)
        val mapWidth = with(density) { transform.width.toDp() }
        val viewportWidth = maxWidth

        val idlePhase: Float
        val selectPulse: Float
        if (reducedMotion) {
            idlePhase = 0f
            selectPulse = 0.35f
        } else {
            val infiniteTransition = rememberInfiniteTransition(label = "hub_map_motion")
            idlePhase = infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 6.2831855f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3800, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "idle_phase"
            ).value
            selectPulse = infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1900, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "select_pulse"
            ).value
        }

        val labelStyle = TextStyle(
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        val maxLabelWidthPx = with(density) { minOf(120.dp, mapWidth * 0.34f).toPx() }
        val pillPadXPx = with(density) { 18.dp.toPx() }
        val pillPadYPx = with(density) { 10.dp.toPx() }
        val iconSpacePx = with(density) { 15.dp.toPx() }
        val minTargetPx = with(density) { 36.dp.toPx() }
        val gapPx = with(density) { 4.dp.toPx() }

        val prepared = nodes.mapNotNull { node ->
            val site = (if (node.id == "astra_access") layout.astraDock else layout.sites[node.id])
                ?: return@mapNotNull null
            val usesSyntheticPosition = node.id == "astra_access" || node.id == "astra_disembark"
            val nodeX = if (usesSyntheticPosition) site.x else node.centerX
            val nodeY = if (usesSyntheticPosition) site.y else node.centerY
            val anchorX = transform.x(nodeX)
            val anchorY = transform.y(nodeY)
            val painter = if (site.artworkWidth > 0f) {
                rememberHubNodePainter(
                    if (node.id == "astra_access") "images/nodes/astra_ship_map_v2.webp" else node.iconPath
                )
            } else null
            val imageSize = minOf(mapWidth * site.artworkWidth, viewportWidth * 0.34f)
            val imageSizePx = with(density) { imageSize.toPx() }
            val anchorRatio = if (node.id == "astra_access") 0.79f else 0.94f

            val artworkRect = if (painter != null && imageSizePx > 0f) {
                val top = (anchorY - imageSizePx * anchorRatio)
                    .coerceIn(0f, (viewportHeightPx - imageSizePx).coerceAtLeast(0f))
                val left = (anchorX - imageSizePx * 0.5f)
                    .coerceIn(0f, (viewportWidthPx - imageSizePx).coerceAtLeast(0f))
                // Shrink collision box slightly around transparent padding so labels stay snug to art.
                HubLabelRect(
                    left = left + imageSizePx * 0.14f,
                    top = top + imageSizePx * 0.10f,
                    right = left + imageSizePx * 0.86f,
                    bottom = top + imageSizePx * 0.94f
                )
            } else null

            val objective = trackedQuest?.let { nodeMatchesQuest(node, it) } == true
            val hasIcon = !node.canEnter || objective || node.completed
            val extraIconW = if (hasIcon) iconSpacePx else 0f
            val measured = textMeasurer.measure(
                text = AnnotatedString(node.title),
                style = labelStyle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                constraints = Constraints(maxWidth = (maxLabelWidthPx - pillPadXPx - extraIconW).toInt().coerceAtLeast(1))
            )
            val pillW = (measured.size.width + pillPadXPx + extraIconW).coerceAtMost(maxLabelWidthPx)
            val pillH = (measured.size.height + pillPadYPx).coerceAtLeast(with(density) { 26.dp.toPx() })

            PreparedHubNode(
                node = node,
                painter = painter,
                anchorX = anchorX,
                anchorY = anchorY,
                imageSizePx = imageSizePx,
                anchorRatio = anchorRatio,
                artworkRect = artworkRect,
                labelSize = HubLabelSize(pillW, pillH)
            )
        }

        val viewportRect = HubLabelRect(
            left = with(density) { 6.dp.toPx() },
            top = with(density) { 4.dp.toPx() },
            right = (viewportWidthPx - with(density) { 6.dp.toPx() }).coerceAtLeast(1f),
            bottom = (viewportHeightPx - with(density) { 4.dp.toPx() }).coerceAtLeast(1f)
        )
        val imageRect = HubLabelRect(
            left = transform.offsetX.coerceAtLeast(0f),
            top = 0f,
            right = (transform.offsetX + transform.width).coerceAtMost(viewportWidthPx),
            bottom = viewportHeightPx
        )
        val labelInputs = prepared.map { item ->
            HubLabelInput(
                id = item.node.id,
                anchor = HubLabelPoint(item.anchorX, item.anchorY),
                artwork = item.artworkRect,
                size = item.labelSize
            )
        }
        // Selection changes visual emphasis only; preserve label coordinates until hub/geometry changes.
        val placementPriority = remember(hubId) { selectedId }
        val placements = remember(labelInputs, imageRect, viewportRect, placementPriority) {
            solveHubLabelLayout(
                nodes = labelInputs,
                image = imageRect,
                viewport = viewportRect,
                priorityId = placementPriority,
                gap = gapPx,
                minimumTarget = minTargetPx
            )
        }

        Box(Modifier.fillMaxSize()) {
            // Primary authored map artwork extends seamlessly under top/bottom scrims without hard cropping.
            Image(
                painter = background,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .offset { IntOffset(transform.offsetX.roundToInt(), transform.offsetY.roundToInt()) }
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .requiredSize(mapWidth, with(density) { transform.imageHeight.toDp() })
            )

            // Soft horizontal edge-feather ONLY when map is narrower than viewport (landscape/tablet).
            if (transform.offsetX > 1f || transform.offsetX + transform.width < viewportWidthPx - 1f) {
                Canvas(Modifier.fillMaxSize()) {
                    val feather = 28.dp.toPx()
                    val fadeBase = visualTheme.backdropColor
                    val fitLeft = transform.offsetX
                    val fitRight = transform.offsetX + transform.width
                    if (fitLeft > 1f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(fadeBase.copy(alpha = 0.85f), Color.Transparent),
                                startX = fitLeft,
                                endX = fitLeft + feather
                            ),
                            topLeft = Offset(fitLeft, 0f),
                            size = Size(feather.coerceAtMost(size.width - fitLeft), size.height)
                        )
                    }
                    if (fitRight < size.width - 1f) {
                        val startX = (fitRight - feather).coerceAtLeast(0f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, fadeBase.copy(alpha = 0.85f)),
                                startX = startX,
                                endX = fitRight
                            ),
                            topLeft = Offset(startX, 0f),
                            size = Size((fitRight - startX).coerceAtLeast(0f), size.height)
                        )
                    }
                }
            }

            // --- Layer 1: Ground Contact Shadows, Selection Aura, Objective/HERE Beacons & Leader Lines ---
            Canvas(Modifier.fillMaxSize()) {
                val dashed = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                prepared.forEach { item ->
                    val node = item.node
                    val selected = node.id == selectedId
                    val objective = trackedQuest?.let { nodeMatchesQuest(node, it) } == true
                    val isNewlyUnlocked = node.id == newlyUnlockedNodeId
                    val isHere = node.isCurrentLocation
                    val anchorX = item.anchorX
                    val anchorY = item.anchorY
                    val highlightColor = when {
                        !node.canEnter -> Color(0xFFFFB394)
                        selected || objective -> Color(0xFFFFD477)
                        isHere -> visualTheme.secondaryAccent
                        else -> visualTheme.accent
                    }

                    if (item.painter != null && item.imageSizePx > 0f) {
                        val isFloating = node.id == "astra_access" || node.id == "the_sky"
                        val shadowWidth = item.imageSizePx * (if (node.id == "astra_access") 0.76f else 0.70f)
                        val shadowHeight = shadowWidth * 0.28f
                        val floatProgress = if (isFloating && !reducedMotion) sin(idlePhase + (node.id.hashCode() % 7)) else 0f
                        val shadowScale = if (isFloating) 1f - (floatProgress * 0.08f) else 1f
                        val shadowAlpha = (if (node.canEnter) 0.62f else 0.30f) * (if (isFloating) 0.9f - (floatProgress * 0.1f) else 1f)

                        if (selected) {
                            val haloRadius = item.imageSizePx * 0.64f
                            val haloCenterY = anchorY - item.imageSizePx * 0.36f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        highlightColor.copy(alpha = 0.30f + 0.08f * (1f - selectPulse)),
                                        visualTheme.accent.copy(alpha = 0.09f),
                                        Color.Transparent
                                    ),
                                    center = Offset(anchorX, haloCenterY),
                                    radius = haloRadius
                                ),
                                center = Offset(anchorX, haloCenterY),
                                radius = haloRadius
                            )
                        }

                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF02070D).copy(alpha = shadowAlpha),
                                    Color(0xFF02070D).copy(alpha = shadowAlpha * 0.55f),
                                    Color.Transparent
                                ),
                                center = Offset(anchorX, anchorY),
                                radius = (shadowWidth * shadowScale) / 2f
                            ),
                            topLeft = Offset(anchorX - (shadowWidth * shadowScale) / 2f, anchorY - (shadowHeight * shadowScale) / 2f),
                            size = Size(shadowWidth * shadowScale, shadowHeight * shadowScale)
                        )

                        if (selected || objective || isNewlyUnlocked || isHere) {
                            val ringColor = when {
                                isNewlyUnlocked -> visualTheme.accent
                                selected || objective -> Color(0xFFFFD477)
                                else -> visualTheme.secondaryAccent
                            }
                            val pulseRadius = (shadowWidth * 0.48f) + (shadowWidth * 0.38f * selectPulse)
                            val pulseHeight = pulseRadius * 0.28f
                            val baseAlpha = if (selected || isNewlyUnlocked) 0.72f else 0.48f
                            val pulseAlpha = (1f - selectPulse).coerceIn(0f, 1f) * baseAlpha
                            drawOval(
                                color = ringColor.copy(alpha = pulseAlpha),
                                topLeft = Offset(anchorX - pulseRadius, anchorY - pulseHeight),
                                size = Size(pulseRadius * 2f, pulseHeight * 2f),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                            if (selected) {
                                drawOval(
                                    color = highlightColor.copy(alpha = 0.55f),
                                    topLeft = Offset(anchorX - shadowWidth * 0.52f, anchorY - shadowHeight * 0.54f),
                                    size = Size(shadowWidth * 1.04f, shadowHeight * 1.08f),
                                    style = Stroke(width = 1.4.dp.toPx())
                                )
                            }
                        }
                    } else if (selected || objective || isNewlyUnlocked || isHere) {
                        val pinRadius = 14.dp.toPx() + (10.dp.toPx() * selectPulse)
                        val pulseAlpha = (1f - selectPulse).coerceIn(0f, 1f) * if (selected) 0.72f else 0.48f
                        drawCircle(
                            color = highlightColor.copy(alpha = pulseAlpha),
                            center = Offset(anchorX, anchorY),
                            radius = pinRadius,
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }

                    // Draw clean leader line when collision solver displaced this label from its default spot
                    val placement = placements[node.id]
                    if (placement != null && placement.leader) {
                        val b = placement.bounds
                        val endX = anchorX.coerceIn(b.left + 8.dp.toPx(), (b.right - 8.dp.toPx()).coerceAtLeast(b.left))
                        val endY = anchorY.coerceIn(b.top, b.bottom)
                        drawLine(
                            color = highlightColor.copy(alpha = if (selected) 0.85f else 0.45f),
                            start = Offset(anchorX, anchorY),
                            end = Offset(endX, endY),
                            strokeWidth = if (selected) 1.5.dp.toPx() else 1.1.dp.toPx(),
                            pathEffect = if (selected) null else dashed
                        )
                        drawCircle(
                            color = highlightColor.copy(alpha = if (selected) 0.92f else 0.65f),
                            radius = 2.6.dp.toPx(),
                            center = Offset(anchorX, anchorY)
                        )
                    }
                }
            }

            // --- Layer 2: Illustrated Node Sprites, Tactical Pins, HERE Beacon, & Collision-Free Pills ---
            prepared.forEach { item ->
                val node = item.node
                val selected = node.id == selectedId
                val objective = trackedQuest?.let { nodeMatchesQuest(node, it) } == true
                val tint = when {
                    !node.canEnter -> Color(0xFFFFB394)
                    selected || objective -> Color(0xFFFFD477)
                    node.completed -> Color(0xFF8CE5BA)
                    else -> visualTheme.accent
                }

                val reveal = remember(node.id) {
                    Animatable(if (node.id == newlyUnlockedNodeId && !reducedMotion) 0f else 1f)
                }
                LaunchedEffect(node.id, newlyUnlockedNodeId, reducedMotion) {
                    if (node.id == newlyUnlockedNodeId && !reducedMotion) {
                        reveal.snapTo(0f)
                        kotlinx.coroutines.delay(250)
                        reveal.animateTo(
                            1f,
                            spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            )
                        )
                    } else {
                        reveal.snapTo(1f)
                    }
                }

                val imageSizeDp = with(density) { item.imageSizePx.toDp() }
                val spriteLeftPx = (item.anchorX - item.imageSizePx * 0.5f)
                    .coerceIn(0f, (viewportWidthPx - item.imageSizePx).coerceAtLeast(0f))
                val spriteTopPx = (item.anchorY - item.imageSizePx * item.anchorRatio)
                    .coerceIn(0f, (viewportHeightPx - item.imageSizePx).coerceAtLeast(0f))

                if (item.painter != null && item.imageSizePx > 0f) {
                    val isFloating = node.id == "astra_access" || node.id == "the_sky"
                    val floatOffsetPx = if (isFloating && !reducedMotion) {
                        sin(idlePhase.toDouble() + (node.id.hashCode() % 7)).toFloat() * with(density) { 3.dp.toPx() }
                    } else 0f

                    val targetScale = when {
                        selected -> 1.09f
                        selectedId != null -> 0.97f
                        else -> 1.0f
                    }
                    val scale by animateFloatAsState(
                        targetValue = if (reducedMotion) 1f else targetScale,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "node_scale_${node.id}"
                    )

                    val targetAlpha = when {
                        !node.canEnter -> 0.48f
                        selected -> 1f
                        selectedId != null -> 0.90f
                        else -> 1f
                    }
                    val animatedAlpha by animateFloatAsState(
                        targetValue = targetAlpha,
                        animationSpec = tween(durationMillis = 200),
                        label = "node_alpha_${node.id}"
                    )

                    Image(
                        painter = item.painter,
                        contentDescription = "Artwork: ${node.title}",
                        contentScale = ContentScale.Fit,
                        alpha = animatedAlpha * reveal.value.coerceIn(0f, 1f),
                        modifier = Modifier
                            .offset { IntOffset(spriteLeftPx.roundToInt(), spriteTopPx.roundToInt()) }
                            .size(imageSizeDp)
                            .graphicsLayer {
                                scaleX = scale * (0.55f + 0.45f * reveal.value)
                                scaleY = scale * (0.55f + 0.45f * reveal.value)
                                translationY = floatOffsetPx
                                transformOrigin = TransformOrigin(0.5f, item.anchorRatio)
                            }
                            .zIndex(if (selected) 3f else 2f)
                            .pointerInput(node.id, node.canEnter) {
                                detectTapGestures(
                                    onTap = { onSelect(node) },
                                    onDoubleTap = { onSelect(node); if (node.canEnter) onEnter(node) }
                                )
                            }
                    )
                } else {
                    val pinScale by animateFloatAsState(
                        targetValue = if (selected && !reducedMotion) 1.18f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "pin_scale_${node.id}"
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color(0xEB07141D),
                        border = BorderStroke(if (selected) 2.dp else 1.2.dp, tint),
                        shadowElevation = if (selected) 8.dp else 2.dp,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (item.anchorX - with(density) { 12.dp.toPx() }).roundToInt(),
                                    (item.anchorY - with(density) { 12.dp.toPx() }).roundToInt()
                                )
                            }
                            .size(24.dp)
                            .graphicsLayer {
                                scaleX = pinScale
                                scaleY = pinScale
                            }
                            .zIndex(if (selected) 3f else 2f)
                            .pointerInput(node.id, node.canEnter) {
                                detectTapGestures(
                                    onTap = { onSelect(node) },
                                    onDoubleTap = { onSelect(node); if (node.canEnter) onEnter(node) }
                                )
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (!node.canEnter || node.completed || objective) {
                                Icon(
                                    imageVector = when {
                                        !node.canEnter -> Icons.Default.Lock
                                        objective -> Icons.Default.Star
                                        else -> Icons.Default.CheckCircle
                                    },
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else {
                                Box(
                                    Modifier
                                        .size(if (selected) 8.dp else 6.dp)
                                        .background(tint, CircleShape)
                                )
                            }
                        }
                    }
                }

                // "HERE" crew beacon on the node the player walked out of
                if (node.isCurrentLocation) {
                    val beaconW = with(density) { 54.dp.toPx() }
                    val beaconH = with(density) { 18.dp.toPx() }
                    val beaconX = (item.anchorX - beaconW * 0.5f)
                        .coerceIn(4f, (viewportWidthPx - beaconW - 4f).coerceAtLeast(4f))
                    val beaconY = (if (item.painter != null) spriteTopPx - beaconH * 0.35f else item.anchorY - with(density) { 26.dp.toPx() })
                        .coerceIn(4f, (viewportHeightPx - beaconH - 4f).coerceAtLeast(4f))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xEB07141F),
                        border = BorderStroke(1.2.dp, visualTheme.secondaryAccent.copy(alpha = 0.88f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .zIndex(7f)
                            .offset { IntOffset(beaconX.roundToInt(), beaconY.roundToInt()) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(6.dp)
                                    .background(visualTheme.secondaryAccent, CircleShape)
                            )
                            Text(
                                text = "HERE",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.7.sp
                            )
                        }
                    }
                }

                // --- Layer 3: Collision-Free Frosted Label Pill ---
                val placement = placements[node.id] ?: return@forEach
                val b = placement.bounds
                val pillWidthDp = with(density) { b.width.toDp() }
                val pillHeightDp = with(density) { b.height.toDp() }
                val statusIcon = when {
                    !node.canEnter -> Icons.Default.Lock
                    objective -> Icons.Default.Star
                    node.completed -> Icons.Default.CheckCircle
                    else -> null
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .zIndex(if (selected) 6f else 5f)
                        .offset { IntOffset(b.left.roundToInt(), b.top.roundToInt()) }
                        .size(pillWidthDp, pillHeightDp)
                        .graphicsLayer {
                            alpha = reveal.value.coerceIn(0f, 1f)
                            translationY = (1f - reveal.value.coerceIn(0f, 1f)) * 10.dp.toPx()
                        }
                        .semantics {
                            contentDescription = "Enter ${node.title}"
                            role = Role.Button
                            onClick(label = "Select ${node.title}") { onSelect(node); true }
                        }
                        .pointerInput(node.id, node.canEnter) {
                            detectTapGestures(
                                onTap = { onSelect(node) },
                                onDoubleTap = { onSelect(node); if (node.canEnter) onEnter(node) }
                            )
                        }
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) visualTheme.panelColor.copy(alpha = 0.96f) else Color(0xD90A0D12),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = tint.copy(alpha = if (selected) 0.95f else if (objective) 0.72f else 0.42f)
                        ),
                        shadowElevation = if (selected) 8.dp else 3.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                        ) {
                            if (statusIcon != null) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Text(
                                text = node.title,
                                color = if (selected) Color.White else Color(0xFFEAF2F8),
                                style = labelStyle,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
