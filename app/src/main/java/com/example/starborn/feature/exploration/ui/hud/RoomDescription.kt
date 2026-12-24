package com.example.starborn.feature.exploration.ui.hud

import com.example.starborn.ui.components.maestroTag
import com.example.starborn.feature.exploration.ui.ScrollContinuationCue
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.model.TravelAction
import com.example.starborn.domain.model.RoomAction
import kotlin.math.roundToInt
import com.example.starborn.feature.exploration.presentation.*
import com.example.starborn.ui.exploration.rememberRoomProse
import com.example.starborn.ui.exploration.actionHighlightAlpha
import com.example.starborn.ui.exploration.countPendingRoomInspections
import com.example.starborn.ui.exploration.needsAttention
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp

private const val ACTION_TAG = "action"

private data class InlineActionHitBox(
    val segment: InlineActionSegment,
    val line: Int,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val baseline: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(1f)
    val height: Float get() = (bottom - top).coerceAtLeast(1f)
}

private fun InlineActionSegment.accessibilityLabel(): String =
    when (val target = target) {
        is InlineActionTarget.Room -> target.action.name
        is InlineActionTarget.Npc -> target.name
        is InlineActionTarget.Enemy -> target.label
    }

private fun buildInlineActionHitBoxes(
    segments: List<InlineActionSegment>,
    layout: TextLayoutResult
): List<InlineActionHitBox> =
    buildList {
        segments.forEach { segment ->
            val start = segment.start.coerceIn(0, layout.layoutInput.text.length)
            val end = segment.end.coerceIn(start, layout.layoutInput.text.length)
            if (start >= end) return@forEach

            val lineBounds = linkedMapOf<Int, Rect>()
            for (offset in start until end) {
                val bounds = layout.getBoundingBox(offset)
                if (bounds.width <= 0f || bounds.height <= 0f) continue
                val line = layout.getLineForOffset(offset)
                lineBounds[line] = lineBounds[line]?.let { existing ->
                    Rect(
                        left = minOf(existing.left, bounds.left),
                        top = minOf(existing.top, bounds.top),
                        right = maxOf(existing.right, bounds.right),
                        bottom = maxOf(existing.bottom, bounds.bottom)
                    )
                } ?: bounds
            }

            lineBounds.forEach { (line, bounds) ->
                add(
                    InlineActionHitBox(
                        segment = segment,
                        line = line,
                        left = bounds.left,
                        top = bounds.top,
                        right = bounds.right,
                        bottom = bounds.bottom,
                        baseline = layout.getLineBaseline(line) - bounds.top
                    )
                )
            }
        }
    }

@Composable
fun RoomDescription(
    plan: InlineActionPlan?,
    description: String?,
    isDark: Boolean,
    textColor: Color,
    onAction: (RoomAction) -> Unit,
    onNpcClick: (String) -> Unit,
    onEnemyClick: (String) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
    animateHighlights: Boolean = true,
    highContrast: Boolean = false,
    onTransitionStateChanged: (Boolean) -> Unit = {}
) {
    val unifiedProseStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 20.sp,
        lineHeight = 28.sp,
        textAlign = TextAlign.Start
    )
    val currentDescription = plan?.description ?: description ?: ""
    if (currentDescription.isBlank()) {
        SideEffect { onTransitionStateChanged(false) }
        Text(
            text = "No description available.",
            style = unifiedProseStyle,
            color = textColor.copy(alpha = 0.92f),
            textAlign = TextAlign.Start,
            modifier = modifier
        )
        return
    }

    val transition = updateTransition(
        targetState = plan to currentDescription,
        label = "roomDescriptionTransition"
    )
    val isTransitioning = transition.currentState != transition.targetState
    SideEffect { onTransitionStateChanged(isTransitioning) }

    transition.AnimatedContent(
        transitionSpec = {
            ((fadeIn(animationSpec = tween(220, easing = LinearOutSlowInEasing)) +
                slideInVertically(animationSpec = tween(220, easing = LinearOutSlowInEasing)) { it / 14 })
                .togetherWith(fadeOut(animationSpec = tween(150, easing = FastOutLinearInEasing))))
                .using(SizeTransform(clip = true) { _, _ -> tween(150, easing = FastOutSlowInEasing) })
        },
        modifier = modifier
    ) { (targetPlan, targetDescription) ->
        if (targetPlan == null) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                Text(
                    text = rememberRoomProse(AnnotatedString(targetDescription), unifiedProseStyle, constraints.maxWidth),
                    style = unifiedProseStyle,
                    color = textColor,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            SinglePlanDescription(
                plan = targetPlan,
                animateHighlights = animateHighlights,
                highContrast = highContrast,
                isDark = isDark,
                textColor = textColor,
                accentColor = accentColor,
                onAction = onAction,
                onNpcClick = onNpcClick,
                onEnemyClick = onEnemyClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SinglePlanDescription(
    plan: InlineActionPlan,
    isDark: Boolean,
    textColor: Color,
    accentColor: Color,
    onAction: (RoomAction) -> Unit,
    onNpcClick: (String) -> Unit,
    onEnemyClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    animateHighlights: Boolean = true,
    highContrast: Boolean = false
) {
    val defaultColor = textColor
    val highlightColor = accentColor.copy(alpha = if (isDark) 0.85f else 1f)
    val disabledColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.48f)
    val enemyAccent = Color(0xFFFF948C)
    val shopAccent = Color(0xFFFFD466)

    val cueAlpha = actionHighlightAlpha(plan, animateHighlights)
    val annotatedText = remember(plan, highlightColor, disabledColor, cueAlpha) {
        buildAnnotatedString {
            append(plan.description)
            plan.segments.forEach { segment ->
                val target = segment.target
                val isActive = when (target) {
                    is InlineActionTarget.Room -> !segment.locked && !segment.inspected
                    else -> true
                }
                val baseColor = when (target) {
                    is InlineActionTarget.Npc -> highlightColor
                    is InlineActionTarget.Enemy -> enemyAccent
                    is InlineActionTarget.Room -> {
                        val isShop = target.action is com.example.starborn.domain.model.ShopAction
                        when {
                            segment.locked || segment.inspected -> disabledColor
                            isShop -> shopAccent
                            else -> highlightColor
                        }
                    }
                }
                val resolvedColor = if (isActive && segment.needsAttention()) {
                    lerp(baseColor, Color.White, (cueAlpha * 1.4f).coerceIn(0f, 0.36f))
                } else {
                    baseColor
                }
                val weight = if (isActive) FontWeight.Bold else FontWeight.Normal
                addStyle(
                    SpanStyle(
                        color = resolvedColor,
                        fontWeight = weight,
                        shadow = if (isActive) Shadow(resolvedColor.copy(alpha = 0.16f), Offset.Zero, 6f) else null
                    ),
                    start = segment.start,
                    end = segment.end
                )
                addStringAnnotation(
                    tag = ACTION_TAG,
                    annotation = segment.id,
                    start = segment.start,
                    end = segment.end
                )
            }
        }
    }
    val actionLookup = remember(plan) {
        plan.segments.associateBy { it.id }
    }
    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = 20.sp,
        lineHeight = 28.sp,
        color = defaultColor,
        textAlign = TextAlign.Start
    )
    var textLayout by remember(plan) { mutableStateOf<TextLayoutResult?>(null) }

    fun activateSegment(segment: InlineActionSegment) {
        when (val target = segment.target) {
            is InlineActionTarget.Room -> if (!segment.locked) onAction(target.action)
            is InlineActionTarget.Npc -> onNpcClick(target.name)
            is InlineActionTarget.Enemy -> onEnemyClick(target.id)
        }
    }

    BoxWithConstraints(modifier = modifier) {
        ClickableText(
            text = rememberRoomProse(annotatedText, bodyStyle, constraints.maxWidth, plan.segments),
            style = bodyStyle,
            onTextLayout = { textLayout = it }
        ) { offset ->
            annotatedText.getStringAnnotations(ACTION_TAG, offset, offset).firstOrNull()?.let { annotation ->
                val segment = actionLookup[annotation.item] ?: return@ClickableText
                activateSegment(segment)
            }
        }

        val hitBoxes = remember(textLayout, plan) {
            textLayout?.let { buildInlineActionHitBoxes(plan.segments, it) }.orEmpty()
        }

        hitBoxes.forEach { hitBox ->
            val segment = hitBox.segment
            val label = segment.accessibilityLabel()
            val interactionSource = remember(segment.id, hitBox.line) { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val focused by interactionSource.collectIsFocusedAsState()
            val isActive = !segment.locked && !segment.inspected
            val underline = when (val target = segment.target) {
                is InlineActionTarget.Enemy -> enemyAccent
                is InlineActionTarget.Room -> if (target.action is com.example.starborn.domain.model.ShopAction) shopAccent else highlightColor
                is InlineActionTarget.Npc -> highlightColor
            }
            val sweep = remember(segment.id, hitBox.line) { Animatable(1f) }
            LaunchedEffect(isActive, animateHighlights) {
                if (isActive && animateHighlights) {
                    sweep.snapTo(0f)
                    sweep.animateTo(1f, tween(560, easing = LinearOutSlowInEasing))
                } else {
                    sweep.snapTo(1f)
                }
            }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = hitBox.left.roundToInt(),
                            y = hitBox.top.roundToInt()
                        )
                    }
                    .size(
                        width = with(LocalDensity.current) { hitBox.width.toDp() },
                        height = with(LocalDensity.current) { hitBox.height.toDp() }
                    )
                    .drawBehind {
                        if (!isActive) return@drawBehind
                        val engaged = pressed || focused
                        if (engaged) drawRoundRect(
                            underline.copy(alpha = 0.24f),
                            cornerRadius = CornerRadius(3.dp.toPx())
                        )
                        val stroke = if (highContrast || engaged) 2.dp.toPx() else 1.dp.toPx()
                        val y = (hitBox.baseline + 3.dp.toPx()).coerceAtMost(size.height - stroke / 2)
                        drawLine(underline, Offset(0f, y), Offset(size.width, y), stroke)
                        if (sweep.value < 1f) {
                            val x = sweep.value * size.width
                            val trail = size.width * .18f
                            drawLine(
                                lerp(underline, Color.White, .72f),
                                Offset((x - trail).coerceAtLeast(0f), y),
                                Offset((x + trail).coerceAtMost(size.width), y),
                                stroke
                            )
                        }
                    }
                    .maestroTag(when (val target = segment.target) {
                        is InlineActionTarget.Room -> "room-action-${target.action.name}"
                        is InlineActionTarget.Npc -> "npc-${target.name}"
                        is InlineActionTarget.Enemy -> "engage-${target.id}"
                    })
                    .semantics {
                        contentDescription = label
                        if (!segment.locked) {
                            onClick(label = label) {
                                activateSegment(segment)
                                true
                            }
                        }
                    }
                    .clickable(
                        enabled = !segment.locked,
                        interactionSource = interactionSource,
                        indication = null
                    ) {
                        activateSegment(segment)
                    }
            )
        }
    }
}

@Composable
fun RoomDescriptionPanel(
    currentRoom: Room?,
    description: String?,
    plan: InlineActionPlan?,
    travelActions: List<TravelAction> = emptyList(),
    isDark: Boolean,
    textColor: Color,
    onAction: (RoomAction) -> Unit,
    onNpcClick: (String) -> Unit,
    onEnemyClick: (String) -> Unit,
    borderColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
    animateHighlights: Boolean = true,
    highContrast: Boolean = false
) {
    val effectiveText = plan?.description?.takeIf { it.isNotBlank() } ?: description.orEmpty()
    if (currentRoom == null && effectiveText.isBlank()) return
    val scrollState = key(currentRoom?.id) { rememberScrollState() }
    val scrollScope = rememberCoroutineScope()
    var descriptionTransitioning by remember(currentRoom?.id, effectiveText) { mutableStateOf(true) }
    LaunchedEffect(currentRoom?.id, effectiveText) {
        scrollState.scrollTo(0)
    }

    val stateShiftAnim = remember { Animatable(0f) }
    var lastDescription by remember { mutableStateOf(description) }
    var lastRoomId by remember { mutableStateOf(currentRoom?.id) }

    LaunchedEffect(description, currentRoom?.id) {
        if (lastRoomId == currentRoom?.id && lastDescription != description && !lastDescription.isNullOrBlank()) {
            stateShiftAnim.snapTo(1f)
            stateShiftAnim.animateTo(0f, animationSpec = tween(500, easing = FastOutSlowInEasing))
        }
        lastDescription = description
        lastRoomId = currentRoom?.id
    }

    val activeBorder = lerp(
        if (isDark) Color(0x5294A3B8) else accentColor.copy(alpha = if (highContrast) 0.72f else 0.38f),
        accentColor.copy(alpha = 0.92f),
        stateShiftAnim.value
    )
    val cardBg = if (highContrast) {
        Color(0xFA03060A)
    } else {
        Color(0xFF060C14).copy(alpha = if (isDark) 0.90f else 0.84f)
    }
    val overflowSlopPx = with(LocalDensity.current) { 6.dp.roundToPx() }
    val isScrollable = scrollState.maxValue != Int.MAX_VALUE && scrollState.maxValue > overflowSlopPx
    val barStartColor = if (isDark) Color(0xFF94A3B8).copy(alpha = 0.60f) else accentColor.copy(alpha = 0.92f)

    Surface(
        modifier = modifier,
        color = cardBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, activeBorder),
        shadowElevation = 8.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            lerp(
                                accentColor.copy(alpha = if (isDark) 0.03f else 0.06f),
                                accentColor.copy(alpha = 0.18f),
                                stateShiftAnim.value
                            ),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.12f)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Let the prose set the height, then match the accent stripe to it.
                Box(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .wrapContentWidth(Alignment.Start)
                            .width(2.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        lerp(barStartColor, accentColor, stateShiftAnim.value),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Box(Modifier.fillMaxWidth().padding(start = 13.5.dp)) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .verticalScroll(scrollState)
                                .padding(bottom = if (isScrollable) 28.dp else 0.dp)
                                .maestroTag("room-description-scroll")
                        ) {
                            RoomDescription(
                                plan = plan,
                                animateHighlights = animateHighlights,
                                highContrast = highContrast,
                                description = description,
                                isDark = isDark,
                                textColor = textColor,
                                onAction = onAction,
                                onNpcClick = onNpcClick,
                                onEnemyClick = onEnemyClick,
                                accentColor = accentColor,
                                modifier = Modifier.fillMaxWidth(),
                                onTransitionStateChanged = { descriptionTransitioning = it }
                            )
                        }
                        ScrollContinuationCue(
                            visible = !descriptionTransitioning && isScrollable && scrollState.viewportSize > 0 && scrollState.canScrollForward,
                            accentColor = accentColor,
                            description = "Scroll for more room description",
                            tag = "room-description-more",
                            onClick = {
                                scrollScope.launch {
                                    scrollState.animateScrollTo(
                                        (scrollState.value + scrollState.viewportSize * .7f).toInt().coerceAtMost(scrollState.maxValue)
                                    )
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
                travelActions.forEach { action ->
                    Surface(
                        onClick = { onAction(action) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = accentColor.copy(alpha = .12f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = .4f))
                    ) {
                        Text(
                            action.name,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            color = accentColor,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}
