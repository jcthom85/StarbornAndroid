package com.example.starborn.feature.exploration.ui.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.R
import com.example.starborn.domain.session.ActiveMealBuff
import com.example.starborn.feature.exploration.viewmodel.MenuTab
import com.example.starborn.feature.exploration.viewmodel.PartyMemberStatusUi
import com.example.starborn.feature.exploration.viewmodel.PartyStatusUi
import com.example.starborn.ui.background.rememberAssetPainter
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

internal fun MenuTab.fieldTitle(): String = when (this) {
    MenuTab.STATS -> "Party"
    MenuTab.INVENTORY -> "Items"
    else -> label()
}

private fun Modifier.edgeToEdge(horizontalPadding: Dp): Modifier = layout { measurable, constraints ->
    val extraPx = horizontalPadding.roundToPx() * 2
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = (constraints.minWidth + extraPx).coerceAtLeast(0),
            maxWidth = if (constraints.hasBoundedWidth) constraints.maxWidth + extraPx else constraints.maxWidth
        )
    )
    layout(placeable.width, placeable.height) {
        placeable.place(0, 0)
    }
}

@Composable
internal fun ModernFieldMenu(
    tab: MenuTab,
    detailTitle: String?,
    party: PartyStatusUi,
    selectedMemberId: String?,
    credits: String?,
    activeMeal: ActiveMealBuff? = null,
    scroll: ScrollState,
    tinkerTutorial: Boolean,
    gearTutorial: Boolean,
    roomAccent: Color,
    statusMessage: String? = null,
    onSelectTab: (MenuTab) -> Unit,
    onSelectMember: (String) -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    feedbackAction: (@Composable (Dp) -> Unit)? = null,
    returnReminderAction: @Composable () -> Unit = {},
    tutorialGuide: @Composable () -> Unit = {},
    content: @Composable () -> Unit
) {
    val highContrast = LocalFieldMenuHighContrast.current
    val largeTargets = LocalFieldMenuLargeTargets.current
    val activeAccent = if (tab == MenuTab.STATS) {
        FieldMenuDesign.signatureColor(selectedMemberId ?: party.members.firstOrNull()?.id)
    } else {
        FieldMenuDesign.cyan
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(if (highContrast) Color.Black else FieldMenuDesign.shell)
            .background(
                Brush.verticalGradient(
                    listOf(
                        (if (tab == MenuTab.STATS) activeAccent else roomAccent).copy(alpha = if (highContrast) 0f else 0.13f),
                        FieldMenuDesign.panel.copy(alpha = if (highContrast) 0f else 0.50f),
                        Color.Transparent
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top signature atmospheric accent line
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            activeAccent.copy(alpha = 0.85f),
                            FieldMenuDesign.gold.copy(alpha = 0.65f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Slim Glass Header Bar
        Surface(
            color = if (highContrast) Color.Black else FieldMenuDesign.panel.copy(alpha = 0.86f),
            modifier = Modifier.fillMaxWidth()
        ) {
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                val compact = maxWidth < 310.dp || LocalDensity.current.fontScale > 1.25f
                val heading: @Composable () -> Unit = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (detailTitle != null) {
                            Text(
                                text = tab.fieldTitle().uppercase(),
                                color = activeAccent.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = detailTitle ?: tab.fieldTitle(),
                                color = FieldMenuDesign.text,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 22.sp,
                                    lineHeight = 26.sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = if (compact) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            credits?.takeIf { it.isNotBlank() }?.let { badgeText ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xEB161007),
                                    border = BorderStroke(1.dp, FieldMenuDesign.gold.copy(alpha = 0.62f))
                                ) {
                                    Text(
                                        text = badgeText,
                                        color = FieldMenuDesign.gold,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                val actionButtonSize = if (largeTargets) 48.dp else 38.dp
                val actions: @Composable () -> Unit = {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                        feedbackAction?.invoke(actionButtonSize)
                        Surface(
                            onClick = onSave,
                            shape = CircleShape,
                            color = FieldMenuDesign.elevatedPanel.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.size(actionButtonSize)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Save, "Quick save", tint = FieldMenuDesign.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                        Surface(
                            onClick = { onSelectTab(MenuTab.SETTINGS) },
                            shape = CircleShape,
                            color = if (tab == MenuTab.SETTINGS) FieldMenuDesign.primaryActionFill else FieldMenuDesign.elevatedPanel.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, if (tab == MenuTab.SETTINGS) FieldMenuDesign.gold else Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.size(actionButtonSize)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Settings,
                                    "Settings",
                                    tint = if (tab == MenuTab.SETTINGS) FieldMenuDesign.gold else FieldMenuDesign.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = onClose,
                            shape = CircleShape,
                            color = FieldMenuDesign.elevatedPanel.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.size(actionButtonSize)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Close, "Close field menu", tint = FieldMenuDesign.text, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                if (compact) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        heading()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { actions() }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) { heading() }
                        actions()
                    }
                }
            }
        }

        if (detailTitle == null) returnReminderAction()

        statusMessage?.takeIf { it.isNotBlank() }?.let {
            Surface(
                color = FieldMenuDesign.primaryActionFill.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, FieldMenuDesign.cyan.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = it,
                    color = FieldMenuDesign.text,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Compact 1-row crew switcher ONLY on Party detail sub-screens (Attributes / Skill Tree).
        // Party root uses the Swipeable Hero Carousel directly with zero top switcher chrome.
        if (tab == MenuTab.STATS && detailTitle != null && party.members.size > 1) {
            DetailCrewSwitcherBar(
                members = party.members,
                selectedMemberId = selectedMemberId,
                onSelectMember = onSelectMember,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        HorizontalDivider(color = if (highContrast) Color.White else Color.White.copy(alpha = 0.08f))

        // Main Scrollable Viewport
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                tutorialGuide()
                content()
            }
        }

        // Floating Glass Bottom Navigation Rail or Detail Return Bar
        if (detailTitle != null) {
            HorizontalDivider(color = if (highContrast) Color.White else Color.White.copy(alpha = 0.10f))
            Surface(
                color = if (highContrast) Color.Black else FieldMenuDesign.panel,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    onClick = onBack,
                    shape = RoundedCornerShape(12.dp),
                    color = FieldMenuDesign.primaryActionFill,
                    border = BorderStroke(1.dp, activeAccent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .heightIn(min = if (largeTargets) 56.dp else 46.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = activeAccent)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Back to ${tab.fieldTitle()}",
                            color = FieldMenuDesign.text,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                FieldMenuDesign.shell.copy(alpha = 0.15f),
                                FieldMenuDesign.shell.copy(alpha = 0.96f)
                            )
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (highContrast) Color.Black else Color(0xF00B1522),
                    border = BorderStroke(1.dp, if (highContrast) Color.White else Color.White.copy(alpha = 0.13f)),
                    shadowElevation = if (highContrast) 0.dp else 10.dp,
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 5.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(MenuTab.STATS, MenuTab.INVENTORY, MenuTab.FIELD_KIT, MenuTab.JOURNAL, MenuTab.MAP).forEach { destination ->
                            val active = destination == tab
                            val beacon = (tinkerTutorial && destination == MenuTab.FIELD_KIT) ||
                                (gearTutorial && destination == MenuTab.STATS)
                            val color = when {
                                active -> FieldMenuDesign.gold
                                beacon -> FieldMenuDesign.cyan
                                else -> FieldMenuDesign.textMuted
                            }
                            Surface(
                                onClick = { onSelectTab(destination) },
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics { this.selected = active },
                                shape = RoundedCornerShape(13.dp),
                                color = if (active) FieldMenuDesign.gold.copy(alpha = 0.14f) else Color.Transparent,
                                border = when {
                                    active -> BorderStroke(1.dp, FieldMenuDesign.gold.copy(alpha = 0.55f))
                                    beacon -> BorderStroke(1.dp, FieldMenuDesign.cyan.copy(alpha = 0.65f))
                                    else -> null
                                }
                            ) {
                                Column(
                                    Modifier
                                        .heightIn(min = if (largeTargets) 68.dp else 54.dp)
                                        .padding(vertical = 6.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(contentAlignment = Alignment.TopEnd) {
                                        Icon(destination.fieldIcon(), null, tint = color, modifier = Modifier.size(20.dp))
                                        if (beacon && !active) {
                                            Box(
                                                Modifier
                                                    .offset(x = 6.dp, y = (-2).dp)
                                                    .size(7.dp)
                                                    .background(FieldMenuDesign.cyan, CircleShape)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = destination.fieldTitle(),
                                        color = if (active) FieldMenuDesign.gold else color,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailCrewSwitcherBar(
    members: List<PartyMemberStatusUi>,
    selectedMemberId: String?,
    onSelectMember: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(13.dp),
        color = Color(0xE6070D16),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            members.forEach { member ->
                val selected = member.id == selectedMemberId
                val sig = FieldMenuDesign.signatureColor(member.id)
                Surface(
                    onClick = { onSelectMember(member.id) },
                    modifier = Modifier
                        .weight(1f)
                        .semantics { this.selected = selected },
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) sig.copy(alpha = 0.18f) else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, sig.copy(alpha = 0.65f)) else null
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = member.name,
                            color = if (selected) FieldMenuDesign.text else FieldMenuDesign.textMuted,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun MenuTab.fieldIcon(): ImageVector = when (this) {
    MenuTab.STATS -> Icons.Default.People
    MenuTab.INVENTORY -> Icons.Default.Backpack
    MenuTab.FIELD_KIT -> Icons.Default.Build
    MenuTab.JOURNAL -> Icons.Default.Book
    MenuTab.MAP -> Icons.Default.Map
    MenuTab.SETTINGS -> Icons.Default.Settings
}

private fun formatMealFooter(activeMeal: ActiveMealBuff?, activeMealSummary: String?): Pair<String, String>? {
    if (activeMeal != null) {
        val count = activeMeal.remainingEncounters
        val battles = if (count == 1) "1 battle" else "$count battles"
        return "Well-Fed · ${activeMeal.recipeName}" to battles
    }
    if (!activeMealSummary.isNullOrBlank()) {
        return "Well-Fed · $activeMealSummary" to ""
    }
    return null
}

@Composable
private fun HeroDossierCard(
    member: PartyMemberStatusUi,
    mealFooter: Pair<String, String>?,
    highContrast: Boolean,
    modifier: Modifier = Modifier
) {
    val sig = FieldMenuDesign.signatureColor(member.id)
    val painter = rememberAssetPainter(member.portraitPath, painterResource(R.drawable.inventory_icon))
    val shape = RoundedCornerShape(18.dp)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = if (highContrast) Color.Black else Color(0xFF0A1422),
        border = BorderStroke(
            width = 1.dp,
            color = if (highContrast) Color.White else sig.copy(alpha = 0.40f)
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (highContrast) {
                            Brush.linearGradient(listOf(Color.Black, Color.Black))
                        } else {
                            Brush.radialGradient(
                                colors = listOf(sig.copy(alpha = 0.22f), Color.Transparent),
                                center = Offset(140f, 165f),
                                radius = 290f
                            )
                        }
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Frameless transparent character bust (matches Bare Rim Dialogue)
                    Box(
                        modifier = Modifier
                            .size(width = 100.dp, height = 104.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Image(
                            painter = painter,
                            contentDescription = member.name,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.BottomCenter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Character Name + Gold Lv X over subtle signature hairline
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = member.name,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = FieldMenuDesign.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                )
                                Text(
                                    text = "Lv ${member.level}",
                                    color = FieldMenuDesign.gold,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    maxLines = 1
                                )
                            }
                            HorizontalDivider(
                                color = if (highContrast) Color.White.copy(alpha = 0.45f) else sig.copy(alpha = 0.30f)
                            )
                        }

                        // HP Bar + Value
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "HP",
                                    color = FieldMenuDesign.mint,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.4.sp
                                    )
                                )
                                Text(
                                    text = member.hpLabel?.removeSuffix(" HP") ?: "—",
                                    color = FieldMenuDesign.text,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            member.hpProgress?.let { hp ->
                                LinearProgressIndicator(
                                    progress = { hp.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = if (hp < 0.3f) FieldMenuDesign.coral else FieldMenuDesign.mint,
                                    trackColor = Color.Black.copy(alpha = 0.55f)
                                )
                            }
                        }

                        // XP Bar + Value
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "XP",
                                    color = sig,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.4.sp
                                    )
                                )
                                Text(
                                    text = member.xpLabel,
                                    color = FieldMenuDesign.textMuted,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            LinearProgressIndicator(
                                progress = { member.xpProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.5.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = sig,
                                trackColor = Color.Black.copy(alpha = 0.55f)
                            )
                        }
                    }
                }
            }

            // Flush Well-Fed footer ribbon (anchored seamlessly to card bottom)
            mealFooter?.let { (mealTitle, remainingLabel) ->
                HorizontalDivider(color = FieldMenuDesign.ember.copy(alpha = 0.30f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    FieldMenuDesign.cookingActionFill.copy(alpha = 0.62f),
                                    FieldMenuDesign.cookingActionFill.copy(alpha = 0.28f)
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restaurant,
                            contentDescription = null,
                            tint = FieldMenuDesign.ember,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = mealTitle,
                            color = FieldMenuDesign.ember,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (remainingLabel.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = remainingLabel,
                            color = FieldMenuDesign.ember.copy(alpha = 0.92f),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ModernPartyPage(
    member: PartyMemberStatusUi?,
    onDetails: (String) -> Unit,
    onSkills: (String) -> Unit,
    availableAp: Int = 0,
    activeMealSummary: String? = null,
    activeMeal: ActiveMealBuff? = null,
    members: List<PartyMemberStatusUi> = listOfNotNull(member),
    selectedMemberId: String? = member?.id,
    onSelectMember: (String) -> Unit = {},
    showEquipmentHint: Boolean = false,
    equipment: @Composable () -> Unit
) {
    val roster = if (members.isNotEmpty()) members else listOfNotNull(member)
    val activeMember = roster.firstOrNull { it.id == selectedMemberId } ?: member ?: roster.firstOrNull()
    if (activeMember == null) {
        Text("No party members yet.", color = FieldMenuDesign.textMuted)
        return
    }
    val sig = FieldMenuDesign.signatureColor(activeMember.id)
    val effectiveAp = if (availableAp > 0) availableAp else activeMember.availableAp
    val highContrast = LocalFieldMenuHighContrast.current
    val largeTargets = LocalFieldMenuLargeTargets.current
    val largeFont = LocalDensity.current.fontScale >= 1.3f
    val mealFooter = formatMealFooter(activeMeal, activeMealSummary)

    // 1. Swipeable Hero Carousel (peek neighbor edges + side chevrons + minimal AP-aware dots)
    if (roster.size > 1) {
        val initialIdx = roster.indexOfFirst { it.id == activeMember.id }.coerceAtLeast(0)
        val pagerState = rememberPagerState(initialPage = initialIdx) { roster.size }
        val scope = rememberCoroutineScope()

        LaunchedEffect(activeMember.id, roster.size) {
            val idx = roster.indexOfFirst { it.id == activeMember.id }
            if (idx >= 0 && idx != pagerState.currentPage && !pagerState.isScrollInProgress) {
                pagerState.scrollToPage(idx)
            }
        }
        LaunchedEffect(pagerState.settledPage, roster) {
            val settled = roster.getOrNull(pagerState.settledPage)
            if (settled != null && settled.id != selectedMemberId) {
                onSelectMember(settled.id)
            }
        }

        Column(
            modifier = Modifier.edgeToEdge(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 22.dp),
                    pageSpacing = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val pageMember = roster[page]
                    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        .absoluteValue
                        .coerceIn(0f, 1f)
                    HeroDossierCard(
                        member = pageMember,
                        mealFooter = mealFooter,
                        highContrast = highContrast,
                        modifier = Modifier.graphicsLayer {
                            val scale = 1f - (0.045f * pageOffset)
                            scaleX = scale
                            scaleY = scale
                            alpha = 1f - (0.48f * pageOffset)
                        }
                    )
                }

                // Subtle flanking side chevrons
                if (pagerState.currentPage > 0) {
                    Surface(
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xCC060D16),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 6.dp)
                            .size(width = 24.dp, height = 42.dp)
                            .semantics { contentDescription = "Previous party member" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "‹",
                                color = FieldMenuDesign.text,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (pagerState.currentPage < roster.lastIndex) {
                    Surface(
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(roster.lastIndex)) }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xCC060D16),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 6.dp)
                            .size(width = 24.dp, height = 42.dp)
                            .semantics { contentDescription = "Next party member" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "›",
                                color = FieldMenuDesign.text,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Minimal centered pagination dots (active = signature capsule; inactive with unspent AP = warm gold dot)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                roster.forEachIndexed { idx, item ->
                    val isCurrent = idx == pagerState.currentPage
                    val dotSig = FieldMenuDesign.signatureColor(item.id)
                    val dotColor = when {
                        isCurrent -> dotSig
                        item.availableAp > 0 -> FieldMenuDesign.gold.copy(alpha = 0.82f)
                        else -> Color.White.copy(alpha = 0.24f)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                            .semantics {
                                contentDescription = "Switch to ${item.name}"
                                selected = isCurrent
                            }
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = if (isCurrent) 22.dp else 6.dp, height = 6.dp)
                                .then(
                                    if (isCurrent || item.availableAp > 0) {
                                        Modifier.shadow(4.dp, CircleShape, ambientColor = dotColor, spotColor = dotColor)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }
        }
    } else {
        HeroDossierCard(
            member = activeMember,
            mealFooter = mealFooter,
            highContrast = highContrast
        )
    }

    // 2. Dual Tactical Cards: Abilities & Attributes
    val cardHeight = if (largeTargets) 62.dp else 52.dp
    val abilitiesCard: @Composable (Modifier) -> Unit = { mod ->
        Surface(
            onClick = { onSkills(activeMember.id) },
            modifier = mod.heightIn(min = cardHeight),
            shape = RoundedCornerShape(13.dp),
            color = if (effectiveAp > 0) Color(0xFF1A241A) else FieldMenuDesign.elevatedPanel,
            border = BorderStroke(
                width = if (effectiveAp > 0) 1.5.dp else 1.dp,
                color = if (effectiveAp > 0) FieldMenuDesign.gold.copy(alpha = 0.80f) else Color.White.copy(alpha = 0.14f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (effectiveAp > 0) {
                            Brush.horizontalGradient(
                                listOf(FieldMenuDesign.gold.copy(alpha = 0.16f), Color.Transparent)
                            )
                        } else {
                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = if (effectiveAp > 0) FieldMenuDesign.gold else sig,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Abilities",
                        color = FieldMenuDesign.text,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (effectiveAp > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = FieldMenuDesign.gold
                        ) {
                            Text(
                                text = "$effectiveAp AP",
                                color = Color(0xFF161004),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
                Text("›", color = if (effectiveAp > 0) FieldMenuDesign.gold else sig, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    val attributesCard: @Composable (Modifier) -> Unit = { mod ->
        Surface(
            onClick = { onDetails(activeMember.id) },
            modifier = mod.heightIn(min = cardHeight),
            shape = RoundedCornerShape(13.dp),
            color = FieldMenuDesign.elevatedPanel,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = sig,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Attributes",
                        color = FieldMenuDesign.text,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text("›", color = sig, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (largeFont) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            abilitiesCard(Modifier.fillMaxWidth())
            attributesCard(Modifier.fillMaxWidth())
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            abilitiesCard(Modifier.weight(1f))
            attributesCard(Modifier.weight(1f))
        }
    }

    // 3. Equipment Section Header
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, start = 2.dp, end = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "EQUIPMENT",
            color = FieldMenuDesign.textMuted,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = 0.9.sp
            )
        )
        if (showEquipmentHint) {
            Text(
                text = "Tap slot to swap or mod",
                color = sig,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
    equipment()
}
