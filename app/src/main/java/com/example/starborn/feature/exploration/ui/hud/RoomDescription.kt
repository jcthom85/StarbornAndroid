package com.example.starborn.feature.exploration.ui.hud

import com.example.starborn.ui.components.maestroTag
import com.example.starborn.feature.exploration.ui.ScrollContinuationCue
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.starborn.domain.model.Room
import com.example.starborn.domain.model.TravelAction
import com.example.starborn.domain.model.RoomAction
import kotlin.math.roundToInt
import com.example.starborn.feature.exploration.presentation.*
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
    val bottom: Float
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
                        bottom = bounds.bottom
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
    animateHighlights: Boolean = true
) {
    val currentDescription = plan?.description ?: description ?: ""
    if (currentDescription.isBlank()) {
        Text(
            text = "No description available.",
            style = MaterialTheme.typography.bodyLarge,
            color = textColor.copy(alpha = 0.92f),
            textAlign = TextAlign.Start,
            modifier = modifier
        )
        return
    }

    AnimatedContent(
        targetState = plan to currentDescription,
        transitionSpec = {
            (fadeIn(animationSpec = tween(220, easing = LinearOutSlowInEasing)) +
                slideInVertically(animationSpec = tween(220, easing = LinearOutSlowInEasing)) { it / 14 })
                .togetherWith(fadeOut(animationSpec = tween(150, easing = FastOutLinearInEasing)))
        },
        label = "roomDescriptionTransition",
        modifier = modifier
    ) { (targetPlan, targetDescription) ->
        if (targetPlan == null) {
            Text(
                text = targetDescription,
                style = MaterialTheme.typography.bodyLarge,
                color = textColor,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            SinglePlanDescription(
                plan = targetPlan,
                animateHighlights = animateHighlights,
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
    animateHighlights: Boolean = true
) {
    val defaultColor = textColor
    val highlightColor = accentColor.copy(alpha = if (isDark) 0.78f else 0.92f)
    val disabledColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    val enemyAccent = Color(0xFFFF8A80)

    val cueAlpha = actionHighlightAlpha(plan, animateHighlights)
    val annotatedText = remember(plan, highlightColor, disabledColor, accentColor, isDark, cueAlpha) {
        buildAnnotatedString {
            append(plan.description)
            plan.segments.forEach { segment ->
                val target = segment.target
                val (color, weight, decoration) = when (target) {
                    is InlineActionTarget.Npc -> Triple(highlightColor, FontWeight.SemiBold, TextDecoration.Underline)
                    is InlineActionTarget.Enemy -> Triple(enemyAccent, FontWeight.SemiBold, TextDecoration.Underline)
                    is InlineActionTarget.Room -> {
                        val isShop = target.action is com.example.starborn.domain.model.ShopAction
                        val clr = if (segment.locked || segment.inspected) disabledColor else if (isShop) Color(0xFFFFCA28) else highlightColor
                        Triple(clr, if (segment.inspected) FontWeight.Normal else FontWeight.Bold, if (segment.locked) TextDecoration.None else TextDecoration.Underline)
                    }
                }
                val backgroundColor = when (target) {
                    is InlineActionTarget.Npc -> Color.Transparent
                    else -> Color.Transparent
                }
                addStyle(
                    SpanStyle(
                        color = color,
                        fontWeight = weight,
                        textDecoration = decoration,
                        background = if (segment.needsAttention()) accentColor.copy(alpha = cueAlpha) else backgroundColor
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
        fontSize = 15.sp,
        lineHeight = 22.5.sp,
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

    Box(modifier = modifier) {
        ClickableText(
            text = annotatedText,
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
    collapsed: Boolean = false,
    onToggleCollapsed: (() -> Unit)? = null
) {
    val effectiveText = plan?.description?.takeIf { it.isNotBlank() } ?: description.orEmpty()
    if (currentRoom == null && effectiveText.isBlank()) return
    val scrollState = rememberScrollState()
    val scrollScope = rememberCoroutineScope()
    LaunchedEffect(currentRoom?.id) {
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

    val effectiveCollapsed = collapsed && !isDark && onToggleCollapsed != null
    val pendingInspections = remember(plan) { countPendingRoomInspections(plan) }

    val activeBorder = lerp(
        if (isDark) Color(0x4794A3B8) else accentColor.copy(alpha = 0.34f),
        accentColor.copy(alpha = 0.92f),
        stateShiftAnim.value
    )
    val cardBg = Color(0xFF070D15).copy(alpha = if (isDark) 0.84f else 0.72f)

    if (effectiveCollapsed) {
        val previewLine = remember(effectiveText) {
            effectiveText.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
        }
        Surface(
            onClick = onToggleCollapsed,
            modifier = modifier.maestroTag("room-description-collapsed"),
            color = Color(0xFF070D15).copy(alpha = 0.72f),
            shape = RoundedCornerShape(13.dp),
            border = BorderStroke(1.dp, activeBorder),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(accentColor.copy(alpha = 0.90f))
                )
                Text(
                    text = previewLine,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    color = Color(0xFFDCE8F2),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (pendingInspections > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.48f))
                    ) {
                        Text(
                            text = "$pendingInspections inspect",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "▾",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = accentColor.copy(alpha = 0.85f),
                    modifier = Modifier.clearAndSetSemantics { }
                )
            }
        }
        return
    }

    val isScrollable = scrollState.maxValue != Int.MAX_VALUE && scrollState.maxValue > 0
    val barStartColor = if (isDark) Color(0xFF94A3B8).copy(alpha = 0.60f) else accentColor.copy(alpha = 0.92f)

    Surface(
        modifier = modifier,
        color = cardBg,
        shape = RoundedCornerShape(15.dp),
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
                            Color.Black.copy(alpha = 0.08f)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 13.dp, top = 13.dp, end = 15.dp, bottom = 13.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .weight(1f, fill = false),
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .fillMaxHeight()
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
                    Box(
                        modifier = Modifier
                            .weight(1f)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(
                                    end = if (!isDark && onToggleCollapsed != null) 18.dp else 0.dp,
                                    bottom = if (isScrollable) 28.dp else 0.dp
                                )
                                .verticalScroll(scrollState)
                                .maestroTag("room-description-scroll")
                        ) {
                            RoomDescription(
                                plan = plan,
                                animateHighlights = animateHighlights,
                                description = description,
                                isDark = isDark,
                                textColor = textColor,
                                onAction = onAction,
                                onNpcClick = onNpcClick,
                                onEnemyClick = onEnemyClick,
                                accentColor = accentColor,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        ScrollContinuationCue(
                            visible = isScrollable && scrollState.viewportSize > 0 && scrollState.canScrollForward,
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
            if (!isDark && onToggleCollapsed != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .semantics { contentDescription = "Collapse room description" }
                        .clickable(onClick = onToggleCollapsed)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .maestroTag("room-description-collapse"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "▴",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        ),
                        color = accentColor.copy(alpha = 0.78f)
                    )
                }
            }
        }
    }
}
