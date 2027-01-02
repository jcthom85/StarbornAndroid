package com.example.starborn.feature.entitlement

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.ui.background.rememberAssetPainter

private const val CRASH_SITE_BACKDROP = "images/rooms/world_2/upgraded/crash_site.webp"
private enum class CheckpointStatus { SAVING, FAILED, SAVED }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Full-screen overlay displayed right after the Planetary Impact crash cinematic finishes
 * (or when loading a post-World-1 save while in Demo mode), and also reusable as an optional
 * Upgrade modal from Main Menu or Settings.
 */
@Composable
fun DemoEndUnlockOverlay(
    entitlement: FullGameEntitlementUiState,
    isEndOfDemo: Boolean,
    onUnlockClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onRedeemCodeClick: () -> Unit,
    onSecondaryExit: () -> Unit,
    secondaryExitLabel: String = if (isEndOfDemo) "Return to Title" else "Continue World 1 Demo",
    modifier: Modifier = Modifier,
    saveBeforeUnlock: (suspend () -> Boolean)? = null,
    feedbackLocation: String? = null,
    onFeedbackOpened: (() -> Unit)? = null
) {
    val gold = Color(0xFFFFD166)
    val cyan = Color(0xFF7BE4FF)
    val panelTop = Color(0xF40B1322)
    val panelBottom = Color(0xFA060B15)

    // Only a real campaign cutoff writes progress. Previews and the title offer must never save.
    var checkpoint by remember(saveBeforeUnlock != null) {
        mutableStateOf(if (saveBeforeUnlock == null) CheckpointStatus.SAVED else CheckpointStatus.SAVING)
    }
    BackHandler {
        if (checkpoint == CheckpointStatus.SAVED) onSecondaryExit()
    }
    if (saveBeforeUnlock != null && checkpoint == CheckpointStatus.SAVING) {
        LaunchedEffect(Unit) {
            checkpoint = if (saveBeforeUnlock()) CheckpointStatus.SAVED else CheckpointStatus.FAILED
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("demo-end-unlock-overlay"),
        contentAlignment = Alignment.Center
    ) {
        // Consume touches in the margins too, so the room behind the offer stays untouched.
        Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF050912)) {}
        if (isEndOfDemo) {
            Image(
                painter = rememberAssetPainter(CRASH_SITE_BACKDROP, ColorPainter(Color(0xFF070C17))),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to Color(0xBB060B15),
                                0.45f to Color(0xCC060B15),
                                1f to Color(0xF2050912)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xD8050912))
            )
        }

        if (checkpoint != CheckpointStatus.SAVED) {
            Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
                Column(
                    modifier = Modifier.systemBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
                ) {
                    if (checkpoint == CheckpointStatus.SAVING) {
                        CircularProgressIndicator(color = gold)
                        Text("Saving your progress…", color = Color.White)
                    } else {
                        Text(
                            "Couldn’t save your progress. Check available storage and try again. " +
                                "Leaving now may lose your latest progress.",
                            color = Color.White, textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { checkpoint = CheckpointStatus.SAVING },
                            modifier = Modifier.testTag("demo-save-retry")
                        ) { Text("Retry Save") }
                        TextButton(onClick = onSecondaryExit) {
                            Text("Return to Title Without Saving", color = cyan)
                        }
                    }
                }
            }
            return@Box
        }

        Surface(
            modifier = Modifier
                .systemBarsPadding()
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, gold.copy(alpha = 0.48f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(panelTop, panelBottom)))
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, cyan, gold, Color.Transparent)
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = gold.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, gold.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = if (isEndOfDemo) "END OF WORLD 1 DEMO" else "HOLD THE STARS · FULL EDITION",
                            color = gold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    Text(
                        text = if (isEndOfDemo) "Welcome to Sector 9" else "Unlock the Full Journey",
                        color = Color(0xFFF7F4EB),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp
                        ),
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = when {
                            !isEndOfDemo -> "World 1 is free all the way through the Sector 9 crash landing. Unlock once to continue across all 6 worlds — all of your saves and crew progress carry right over."
                            saveBeforeUnlock == null -> "This is a preview of the demo ending. Your progress hasn’t changed."
                            else -> "Your progress is saved. Unlock the full game to continue your journey with Nova and Zeke."
                        },
                        color = Color(0xFFD0DCEB),
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x99111D30),
                        border = BorderStroke(1.dp, cyan.copy(alpha = 0.22f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            UnlockFeatureRow("Explore Worlds 2–6: Sector 9, Spire, Foundry, The Ring & The Source")
                            UnlockFeatureRow("Full crew progression, skill trees, crafting, fishing & side quests")
                            UnlockFeatureRow("One-time unlock — zero ads, zero extra microtransactions")
                            UnlockFeatureRow("Your current save continues seamlessly right where you left off")
                        }
                    }

                    entitlement.statusMessage?.let { msg ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = cyan.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, cyan.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = msg,
                                color = Color(0xFFE6F6FF),
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }

                    val priceSuffix = entitlement.formattedPrice?.let { " — $it" }.orEmpty()
                    val busy = entitlement.purchaseInProgress || entitlement.restoreInProgress

                    if (entitlement.storePurchaseEnabled) {
                        Button(
                            onClick = onUnlockClick,
                            enabled = !busy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("demo-unlock-buy-button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = gold,
                                contentColor = Color(0xFF0A101B)
                            )
                        ) {
                            if (entitlement.purchaseInProgress) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF0A101B)
                                )
                                Spacer(Modifier.size(10.dp))
                                Text("Opening Google Play…", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = "Unlock Full Game$priceSuffix",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF192538),
                            border = BorderStroke(1.dp, gold.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "Full Game Unlock arrives at launch — beta testers can redeem a code below.",
                                color = gold,
                                style = MaterialTheme.typography.labelLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRestoreClick,
                            enabled = !busy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .testTag("demo-unlock-restore-button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, cyan.copy(alpha = 0.42f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = cyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = if (entitlement.restoreInProgress) "Checking…" else "Restore",
                                color = Color(0xFFEAF6FF),
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = onRedeemCodeClick,
                            enabled = !busy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .testTag("demo-unlock-redeem-button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, gold.copy(alpha = 0.42f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Redeem,
                                contentDescription = null,
                                tint = gold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = "Redeem Code",
                                color = Color(0xFFFFF4D2),
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                    if (isEndOfDemo && com.example.starborn.BuildConfig.ENABLE_FEEDBACK) {
                        com.example.starborn.feature.feedback.SendFeedbackPillButton(
                            source = "demo_end_checkin",
                            location = feedbackLocation ?: "Sector 9",
                            label = "Share Chapter 1 Feedback",
                            buttonHeight = 40.dp,
                            horizontalPadding = 14.dp,
                            onOpened = onFeedbackOpened
                        )
                    }

                    TextButton(
                        onClick = onSecondaryExit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("demo-unlock-exit-button")
                    ) {
                        Text(
                            text = secondaryExitLabel,
                            color = Color(0xFFB5C4D8),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnlockFeatureRow(text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = Color(0xFF7FE8A8),
            modifier = Modifier
                .padding(top = 2.dp)
                .size(15.dp)
        )
        Text(
            text = text,
            color = Color(0xFFE4ECF7),
            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp)
        )
    }
}

/**
 * Compact Game Edition & Entitlement status card for Settings (both Title and In-Game).
 */
@Composable
fun GameEditionSettingsCard(
    manager: PlayBillingManager,
    onOpenUpgradeSheet: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val state by manager.uiState.collectAsStateWithLifecycle()

    val accent = when (state.unlockSource) {
        UnlockSource.BETA_FOUNDER -> FieldMenuDesign.gold
        UnlockSource.PLAY_PURCHASE, UnlockSource.DEBUG_OVERRIDE -> Color(0xFF7FE8A8)
        UnlockSource.NONE -> FieldMenuDesign.cyan
    }

    val badgeTitle = when (state.unlockSource) {
        UnlockSource.BETA_FOUNDER -> "Beta Founder · Full Game Unlocked"
        UnlockSource.PLAY_PURCHASE -> "Full Game Unlocked"
        UnlockSource.DEBUG_OVERRIDE -> "Full Game (Debug Override)"
        UnlockSource.NONE -> "World 1 Demo"
    }

    val badgeSubtitle = when (state.unlockSource) {
        UnlockSource.BETA_FOUNDER -> "Thank you for beta testing Hold the Stars! All 6 worlds are permanently unlocked on this device, and your saves carry right into full launch."
        UnlockSource.PLAY_PURCHASE -> "All 6 worlds unlocked via Google Play. Your purchase and saves carry across updates."
        UnlockSource.DEBUG_OVERRIDE -> "Developer override active (Worlds 1–6 accessible)."
        UnlockSource.NONE -> "Play all of World 1 free up to the Sector 9 crash landing. Unlock once to continue across Worlds 2–6 with your saves intact."
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.36f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            com.example.starborn.ui.components.StarbornDialogTokens.MidnightTop.copy(alpha = 0.94f),
                            com.example.starborn.ui.components.StarbornDialogTokens.MidnightBottom.copy(alpha = 0.96f)
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, accent, Color.Transparent)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (state.hasFullAccess) Icons.Rounded.AutoAwesome else Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "GAME EDITION",
                        color = accent,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    )
                }

                Text(
                    text = badgeTitle,
                    color = FieldMenuDesign.text,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = badgeSubtitle,
                    color = FieldMenuDesign.textMuted,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp)
                )

                state.statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = FieldMenuDesign.cyan,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                if (!state.hasFullAccess) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.storePurchaseEnabled) {
                            val priceTag = state.formattedPrice?.let { " ($it)" }.orEmpty()
                            Button(
                                onClick = {
                                    if (onOpenUpgradeSheet != null) {
                                        onOpenUpgradeSheet()
                                    } else if (activity != null) {
                                        manager.launchPurchaseFlow(activity)
                                    }
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FieldMenuDesign.gold,
                                    contentColor = Color(0xFF0A101B)
                                )
                            ) {
                                Text("Unlock Full Game$priceTag", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = { manager.refreshPurchases(userInitiated = true) },
                            modifier = Modifier.heightIn(min = 42.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, FieldMenuDesign.cyan.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Restore", color = FieldMenuDesign.text, fontSize = 12.sp)
                        }
                    }
                    OutlinedButton(
                        onClick = { manager.openPlayRedeemCode(context) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 38.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, FieldMenuDesign.gold.copy(alpha = 0.4f))
                    ) {
                        Text("Redeem Beta / Promo Code on Google Play", color = FieldMenuDesign.gold, fontSize = 12.sp)
                    }
                } else if (state.unlockSource == UnlockSource.BETA_FOUNDER && !state.playPurchaseUnlocked) {
                    // Beta Founders can also redeem a Play Promo Code if they want permanent cross-device Google Play ownership
                    OutlinedButton(
                        onClick = { manager.openPlayRedeemCode(context) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 38.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, FieldMenuDesign.gold.copy(alpha = 0.35f))
                    ) {
                        Text("Redeem Google Play Key (Optional Cloud Link)", color = FieldMenuDesign.gold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

/**
 * Developer & Playtest controls for simulating World 1 Demo vs Full Game Unlock anytime.
 */
@Composable
fun DeveloperAccessModeControls(
    manager: PlayBillingManager,
    onPreviewEndOfDemo: (() -> Unit)? = null
) {
    val state by manager.uiState.collectAsStateWithLifecycle()
    if (!state.allowDebugOverride) return

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Demo / Full Game Test Mode",
            color = FieldMenuDesign.text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(FieldMenuDesign.deepCard)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                AccessOverride.AUTO to "Auto",
                AccessOverride.FORCE_DEMO to "Demo Lock",
                AccessOverride.FORCE_FULL to "Force Full"
            ).forEach { (override, label) ->
                val active = state.debugOverride == override
                Surface(
                    onClick = { manager.setDebugOverride(override) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = if (active) FieldMenuDesign.primaryActionFill else Color.Transparent,
                    border = if (active) BorderStroke(1.dp, FieldMenuDesign.cyan) else null
                ) {
                    Text(
                        text = label,
                        color = if (active) FieldMenuDesign.text else FieldMenuDesign.textMuted,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
                    )
                }
            }
        }
        onPreviewEndOfDemo?.let { preview ->
            OutlinedButton(
                onClick = preview,
                modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, FieldMenuDesign.gold.copy(alpha = 0.55f))
            ) {
                Text("Preview End-of-Demo Unlock Screen", color = FieldMenuDesign.gold, fontSize = 12.sp)
            }
        }
    }
}
