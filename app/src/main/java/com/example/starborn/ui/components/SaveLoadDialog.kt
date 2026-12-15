package com.example.starborn.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.starborn.R
import com.example.starborn.domain.session.GameSessionPersistence
import com.example.starborn.feature.mainmenu.SaveSlotSummary
import com.example.starborn.ui.background.rememberAssetPainter
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SaveCream = Color(0xFFFDF3D7)
private val SaveGold = Color(0xFFEBB95C)
private val SaveSky = Color(0xFF7BD3FF)
private val SaveAmethyst = Color(0xFFC4B5FD)
private val SaveMuted = Color(0xFFA9BDD4)
private val SaveCoral = Color(0xFFF08A7E)
private val SaveIndigoTop = Color(0xFF0D1829)
private val SaveIndigoBottom = Color(0xFF070E19)
private val SaveMoonBorder = Color(0x33D6E8FF)

@Composable
fun SaveLoadDialog(
    mode: String,
    slots: List<SaveSlotSummary>,
    onSave: (Int) -> Unit,
    onLoad: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    onDismiss: () -> Unit,
    accentColor: Color,
    panelColor: Color,
    borderColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    modern: Boolean = true,
    largeTargets: Boolean = false,
    highContrast: Boolean = false,
    confirmLoad: Boolean = false,
    busy: Boolean = false,
    errorMessage: String? = null,
    onSlotsChanged: () -> Unit = {}
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val backupPersistence = remember(context) {
        GameSessionPersistence(File(context.filesDir, "datastore"))
    }
    var backupStatusMessage by remember { mutableStateOf<String?>(null) }
    var backupBusy by remember { mutableStateOf(false) }
    val effectiveBusy = busy || backupBusy
    val requestSave: (Int) -> Unit = { if (!effectiveBusy) onSave(it) }
    val requestLoad: (Int) -> Unit = { if (!effectiveBusy) onLoad(it) }
    val requestDelete: (Int) -> Unit = { if (!effectiveBusy) onDelete(it) }
    val isSave = mode.equals("save", ignoreCase = true)
    val title = if (isSave) "Save Game" else "Load Game"
    val kicker = if (isSave) "Choose a slot to record your progress." else "Tap any saved game to resume."
    val actionLabel = if (isSave) "Save" else "Load"
    val solidPanel = if (highContrast) Color.Black else SaveIndigoBottom
    var confirmAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupBusy = true
            backupStatusMessage = null
            try {
                val archive = withContext(Dispatchers.IO) { backupPersistence.exportBackupArchive() }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(archive) }
                        ?: error("Unable to open destination file.")
                }
                backupStatusMessage = "Backup exported (${archive.size / 1024} KB)."
            } catch (e: Exception) {
                backupStatusMessage = e.message ?: "Backup export failed."
            } finally {
                backupBusy = false
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        confirmAction = "Import Save Backup?\nMatching slots in the backup file will replace local save data." to {
            scope.launch {
                backupBusy = true
                backupStatusMessage = null
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                            ?: error("Unable to read selected backup file.")
                    }
                    val count = withContext(Dispatchers.IO) {
                        backupPersistence.importBackupArchive(bytes)
                    }
                    onSlotsChanged()
                    backupStatusMessage = "Restored $count save slot(s) from backup."
                } catch (e: Exception) {
                    backupStatusMessage = e.message ?: "Backup import failed."
                } finally {
                    backupBusy = false
                }
            }
        }
    }

    val orderedSlots = remember(slots) {
        slots.sortedWith(
            compareBy<SaveSlotSummary> {
                when {
                    it.isAutosave -> 0
                    it.isQuickSave -> 1
                    else -> 2
                }
            }.thenBy { it.slot }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(20f)
            .background(Color(0xD604080F)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 14.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.89f),
            color = solidPanel,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, if (highContrast) Color.White else SaveMoonBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (highContrast) {
                            Brush.verticalGradient(listOf(Color.Black, Color.Black))
                        } else {
                            Brush.verticalGradient(listOf(SaveIndigoTop, SaveIndigoBottom))
                        }
                    )
            ) {
                // Top sky-to-gold hairline accent
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, SaveSky, SaveGold, Color.Transparent)
                            )
                        )
                )

                // Sleek Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = title,
                            color = SaveCream,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = kicker,
                            color = SaveMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = Color(0xFF122034),
                        border = BorderStroke(1.dp, if (highContrast) Color.White else SaveMoonBorder),
                        modifier = Modifier
                            .size(if (largeTargets) 46.dp else 38.dp)
                            .semantics { contentDescription = "Close save menu" }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = null,
                                tint = textColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = if (highContrast) Color.White else Color.White.copy(alpha = 0.08f))

                if (effectiveBusy || errorMessage != null || backupStatusMessage != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (effectiveBusy) {
                            Text(
                                text = if (backupBusy) "Transferring backup…" else if (isSave) "Saving…" else "Loading…",
                                color = SaveCream,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                        errorMessage?.let {
                            Text(it, color = SaveCoral, style = MaterialTheme.typography.bodySmall)
                        }
                        backupStatusMessage?.let {
                            Text(it, color = SaveSky, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Slot List
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    items(orderedSlots, key = { "${it.isAutosave}_${it.isQuickSave}_${it.slot}" }) { summary ->
                        SaveSlotRow(
                            summary = summary,
                            isSave = isSave,
                            onRequestSave = { slot, isOverwrite ->
                                if (isOverwrite) {
                                    confirmAction = "Overwrite Save Slot $slot?\nPrevious save data will be replaced." to { requestSave(slot) }
                                } else {
                                    requestSave(slot)
                                }
                            },
                            onLoad = { slot ->
                                if (confirmLoad) {
                                    confirmAction = "Load Save Slot $slot?\nCurrent unsaved progress will be replaced." to { requestLoad(slot) }
                                } else {
                                    requestLoad(slot)
                                }
                            },
                            onRequestDelete = { slot, label ->
                                confirmAction = "$label?\nSaved progress will be permanently erased." to { requestDelete(slot) }
                            },
                            textColor = textColor,
                            actionLabel = actionLabel,
                            largeTargets = largeTargets,
                            highContrast = highContrast,
                            busy = effectiveBusy
                        )
                    }
                }

                // Framed Backup Footer Bar
                HorizontalDivider(color = if (highContrast) Color.White else Color.White.copy(alpha = 0.09f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (highContrast) Color.Black else Color(0xF0060C15))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { if (!effectiveBusy) exportLauncher.launch("starborn_saves_backup.starborn") },
                        enabled = !effectiveBusy,
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xD90F1B2C),
                        border = BorderStroke(1.dp, if (highContrast) Color.White else SaveMoonBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = if (largeTargets) 48.dp else 40.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Upload,
                                contentDescription = null,
                                tint = SaveSky,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Export Backup",
                                color = textColor,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = { if (!effectiveBusy) importLauncher.launch(arrayOf("*/*")) },
                        enabled = !effectiveBusy,
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xD90F1B2C),
                        border = BorderStroke(1.dp, if (highContrast) Color.White else SaveMoonBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = if (largeTargets) 48.dp else 40.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = SaveGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Import Backup",
                                color = textColor,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        confirmAction?.let { (prompt, action) ->
            AlertDialog(
                onDismissRequest = { confirmAction = null },
                title = {
                    Text(
                        text = "Confirm Action",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SaveCream
                    )
                },
                text = {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            confirmAction = null
                            action()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD94A4A),
                            contentColor = Color.White
                        )
                    ) {
                        Text("Confirm", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmAction = null }) {
                        Text("Cancel", color = SaveMuted)
                    }
                },
                containerColor = SaveIndigoTop,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.border(1.dp, SaveCoral.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            )
        }
    }
}

private fun formatSlotAge(savedAtMillis: Long?): String {
    if (savedAtMillis == null || savedAtMillis <= 0L) return ""
    val diffMs = (System.currentTimeMillis() - savedAtMillis).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L
    return when {
        mins < 1L -> "Just now"
        mins < 60L -> "${mins}m ago"
        hours < 24L -> "${hours}h ago"
        days == 1L -> "Yesterday"
        days < 7L -> "${days}d ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(savedAtMillis))
    }
}

@Composable
private fun SaveSlotRow(
    summary: SaveSlotSummary,
    isSave: Boolean,
    onRequestSave: (Int, Boolean) -> Unit,
    onLoad: (Int) -> Unit,
    onRequestDelete: (Int, String) -> Unit,
    textColor: Color,
    actionLabel: String,
    largeTargets: Boolean = false,
    highContrast: Boolean = false,
    busy: Boolean = false
) {
    val slotLabel = when {
        summary.isQuickSave -> "Quicksave"
        summary.isAutosave -> "Autosave"
        else -> "Slot ${summary.slot}"
    }
    val occupied = summary.state != null && !summary.isEmpty
    val badgeColor = when {
        summary.isAutosave -> SaveSky
        summary.isQuickSave -> SaveGold
        occupied -> SaveAmethyst
        else -> SaveMuted
    }

    // Collapsed 1-line whisper row for empty slots in Load mode
    if (!occupied && !isSave) {
        Surface(
            color = if (highContrast) Color.Black else Color(0x8809101C),
            shape = RoundedCornerShape(13.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = if (highContrast) 0.4f else 0.09f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SaveMuted.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, SaveMuted.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = slotLabel.uppercase(Locale.getDefault()),
                        color = SaveMuted.copy(alpha = 0.65f),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        ),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "Empty slot",
                    color = SaveMuted.copy(alpha = 0.55f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        return
    }

    val canTapCard = when {
        busy -> false
        isSave -> !summary.isAutosave
        else -> occupied
    }
    val onPrimaryAction: () -> Unit = {
        if (isSave && !summary.isAutosave) {
            onRequestSave(summary.slot, occupied)
        } else if (!isSave && occupied) {
            onLoad(summary.slot)
        }
    }
    val ageLabel = remember(summary.savedAtMillis) { formatSlotAge(summary.savedAtMillis) }
    val cardBase = if (highContrast) Color.Black else Color(0xFF0A1422)

    Surface(
        onClick = onPrimaryAction,
        enabled = canTapCard,
        color = cardBase,
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(
            width = if (occupied) 1.dp else 1.dp,
            color = when {
                highContrast -> Color.White
                occupied -> badgeColor.copy(alpha = 0.38f)
                else -> SaveSky.copy(alpha = 0.30f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (highContrast) {
                        Brush.horizontalGradient(listOf(Color.Black, Color.Black))
                    } else if (occupied) {
                        Brush.horizontalGradient(
                            listOf(
                                badgeColor.copy(alpha = 0.12f).compositeOver(cardBase),
                                cardBase,
                                Color(0xFF080E18)
                            )
                        )
                    } else {
                        Brush.horizontalGradient(listOf(Color(0xB80B1524), Color(0xB809111E)))
                    }
                )
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = badgeColor.copy(alpha = if (occupied) 0.15f else 0.10f),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = if (occupied) 0.50f else 0.30f))
                    ) {
                        Text(
                            text = slotLabel.uppercase(Locale.getDefault()),
                            color = badgeColor,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            ),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (occupied && ageLabel.isNotBlank()) {
                        Text(
                            text = ageLabel,
                            color = SaveMuted,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }

                if (occupied) {
                    Text(
                        text = summary.title,
                        color = textColor,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (summary.subtitle.isNotBlank()) {
                        Text(
                            text = summary.subtitle,
                            color = SaveMuted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (summary.partyPortraits.isNotEmpty()) {
                        SaveSlotPartyStrip(portraits = summary.partyPortraits)
                    }
                } else {
                    Text(
                        text = "Empty slot — tap to save progress",
                        color = SaveMuted.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Right Actions: Sleek Pill CTA + Quiet Circular Trash Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val pillHeight = if (largeTargets) 44.dp else 34.dp
                if (isSave && summary.isAutosave) {
                    Text(
                        text = "Auto",
                        color = SaveMuted,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                    )
                } else if (isSave) {
                    val pillAccent = if (occupied) SaveGold else SaveSky
                    Surface(
                        onClick = { onRequestSave(summary.slot, occupied) },
                        enabled = !busy,
                        shape = RoundedCornerShape(999.dp),
                        color = pillAccent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, pillAccent.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .heightIn(min = pillHeight)
                            .maestroTag("save-slot-${summary.slot}")
                            .semantics { contentDescription = "Save $slotLabel" }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (occupied) "Overwrite" else actionLabel,
                                color = if (occupied) SaveCream else SaveSky,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    }
                } else if (occupied) {
                    Surface(
                        onClick = { onLoad(summary.slot) },
                        enabled = !busy,
                        shape = RoundedCornerShape(999.dp),
                        color = SaveGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, SaveGold.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .heightIn(min = pillHeight)
                            .maestroTag("load-slot-${summary.slot}")
                            .semantics { contentDescription = "Load $slotLabel" }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = actionLabel,
                                color = SaveCream,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    }
                }

                if (occupied) {
                    val deleteLabel = if (summary.isAutosave) "Clear Autosave" else "Delete $slotLabel"
                    Surface(
                        onClick = { if (!busy) onRequestDelete(summary.slot, deleteLabel) },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.04f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .size(if (largeTargets) 44.dp else 34.dp)
                            .semantics { contentDescription = deleteLabel }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = SaveMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveSlotPartyStrip(
    portraits: List<String>
) {
    Row(
        modifier = Modifier.padding(top = 3.dp),
        horizontalArrangement = Arrangement.spacedBy((-5).dp),
        verticalAlignment = Alignment.Bottom
    ) {
        portraits.take(MAX_SAVE_SLOT_PORTRAITS).forEach { portrait ->
            val painter = rememberAssetPainter(portrait, painterResource(R.drawable.inventory_icon))
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomCenter,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

private const val MAX_SAVE_SLOT_PORTRAITS = 4
