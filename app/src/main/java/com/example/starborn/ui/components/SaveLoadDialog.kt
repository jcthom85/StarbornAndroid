package com.example.starborn.ui.components

import com.example.starborn.ui.components.maestroTag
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.example.starborn.R
import com.example.starborn.domain.session.GameSessionPersistence
import com.example.starborn.feature.mainmenu.SaveSlotSummary
import com.example.starborn.ui.background.rememberAssetPainter
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    modern: Boolean = false,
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
    val title = if (isSave) "Save Data" else "Load Data"
    val kicker = if (isSave) "Choose a slot for your progress." else "Choose a saved game to resume."
    val actionLabel = if (isSave) "Save" else "Load"
    val solidPanel = if (highContrast) Color.Black else if (modern) panelColor else Color(0xFF07111A)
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(20f)
            .background(Color.Black.copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 10.dp, vertical = 14.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.88f),
            color = solidPanel,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, if (highContrast) Color.White else accentColor.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.16f).compositeOver(solidPanel),
                                panelColor.copy(alpha = 0.18f).compositeOver(solidPanel),
                                Color(0xFF05080D)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accentColor.copy(alpha = 0.16f))
                                .border(1.dp, accentColor.copy(alpha = 0.36f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSave) Icons.Rounded.Save else Icons.Rounded.Download,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = title.uppercase(Locale.getDefault()),
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = kicker,
                                color = textColor.copy(alpha = 0.68f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, textColor.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                            .semantics { contentDescription = "Close save menu" }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = textColor.copy(alpha = 0.86f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = 0.72f),
                                    Color.White.copy(alpha = 0.12f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                if (effectiveBusy) Text(if (backupBusy) "Transferring backup..." else if (isSave) "Saving..." else "Working...", color = textColor, style = MaterialTheme.typography.bodyMedium)
                errorMessage?.let { Text(it, color = Color(0xFFFFAA90), style = MaterialTheme.typography.bodyMedium) }
                backupStatusMessage?.let { Text(it, color = accentColor, style = MaterialTheme.typography.bodySmall) }
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(slots.sortedWith(compareBy<SaveSlotSummary> { if (it.isAutosave) 0 else if (it.isQuickSave) 1 else 2 }.thenBy { it.slot })) { summary ->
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
                                if (confirmLoad) confirmAction = "Load Save Slot $slot?\nCurrent unsaved progress will be replaced." to { requestLoad(slot) }
                                else requestLoad(slot)
                            },
                            onRequestDelete = { slot, label ->
                                confirmAction = "$label?\nSaved progress will be permanently erased." to { requestDelete(slot) }
                            },
                            accent = accentColor,
                            textColor = textColor,
                            borderColor = borderColor,
                            actionLabel = actionLabel,
                            largeTargets = largeTargets,
                            highContrast = highContrast,
                            busy = effectiveBusy
                        )
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { exportLauncher.launch("starborn_saves_backup.starborn") },
                        enabled = !effectiveBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Upload,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Export Backup",
                            color = textColor,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                    TextButton(
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        enabled = !effectiveBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Import Backup",
                            color = textColor,
                            modifier = Modifier.padding(start = 6.dp)
                        )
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
                        color = Color.White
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
                            containerColor = Color(0xFFFF5252),
                            contentColor = Color.White
                        )
                    ) {
                        Text("Confirm", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmAction = null }) {
                        Text("Cancel", color = Color.White.copy(alpha = 0.7f))
                    }
                },
                containerColor = Color(0xFF141C24),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.border(1.dp, Color(0xFFFF5252).copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            )
        }
    }
}

@Composable
private fun SaveSlotRow(
    summary: SaveSlotSummary,
    isSave: Boolean,
    onRequestSave: (Int, Boolean) -> Unit,
    onLoad: (Int) -> Unit,
    onRequestDelete: (Int, String) -> Unit,
    accent: Color,
    textColor: Color,
    borderColor: Color,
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
        summary.isQuickSave -> Color(0xFFFFC857)
        summary.isAutosave -> Color(0xFF7CE8C8)
        occupied -> accent
        else -> textColor.copy(alpha = 0.45f)
    }

    Surface(
        tonalElevation = 4.dp,
        color = if (highContrast) Color.Black else solidSaveSlotCardColor(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (occupied) 1.2.dp else 1.dp,
            color = if (occupied) badgeColor.copy(alpha = 0.48f) else borderColor.copy(alpha = 0.28f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            if (occupied) badgeColor.copy(alpha = 0.12f).compositeOver(Color(0xFF0A141E)) else Color(0xFF0A141E),
                            Color(0xFF0A141E),
                            Color(0xFF070B10)
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left Column: Slot Badge + Title + Subtitle + Party Portraits
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeColor.copy(alpha = if (occupied) 0.16f else 0.08f),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = if (occupied) 0.6f else 0.28f))
                    ) {
                        Text(
                            text = slotLabel.uppercase(Locale.getDefault()),
                            color = if (occupied) badgeColor else textColor.copy(alpha = 0.65f),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = summary.title,
                        color = if (occupied) Color.White else textColor.copy(alpha = 0.55f),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (occupied) FontWeight.Bold else FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = summary.subtitle,
                    color = textColor.copy(alpha = if (occupied) 0.76f else 0.45f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (occupied && summary.partyPortraits.isNotEmpty()) {
                    SaveSlotPartyStrip(portraits = summary.partyPortraits)
                }
            }

            // Right Column: Primary Save/Load Action + Compact Delete Button
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val btnHeight = if (largeTargets) 50.dp else 42.dp
                if (isSave && !summary.isAutosave) {
                    val isOverwrite = !summary.isEmpty
                    Button(
                        onClick = { onRequestSave(summary.slot, isOverwrite) },
                        enabled = !busy,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.5.dp,
                            if (isOverwrite) Color(0xFFFFC857) else accent
                        ),
                        modifier = Modifier
                            .widthIn(min = 98.dp)
                            .heightIn(min = btnHeight)
                            .maestroTag("save-slot-${summary.slot}")
                            .semantics { contentDescription = "Save $slotLabel" },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1B4B5A),
                            contentColor = Color(0xFFF4F7FA),
                            disabledContainerColor = Color(0xFF061018),
                            disabledContentColor = textColor.copy(alpha = 0.4f)
                        )
                    ) {
                        Text(
                            text = if (summary.isEmpty) actionLabel else "Overwrite",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (!isSave) {
                    val canLoad = !summary.isEmpty && !busy
                    Button(
                        onClick = { onLoad(summary.slot) },
                        enabled = canLoad,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.5.dp,
                            if (canLoad) Color(0xFFFFC857) else Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier
                            .widthIn(min = 98.dp)
                            .heightIn(min = btnHeight)
                            .maestroTag("load-slot-${summary.slot}")
                            .semantics { contentDescription = "Load $slotLabel" },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1B4B5A),
                            contentColor = Color(0xFFF4F7FA),
                            disabledContainerColor = Color(0xFF061018),
                            disabledContentColor = textColor.copy(alpha = 0.35f)
                        )
                    ) {
                        Text(actionLabel, fontWeight = FontWeight.Bold)
                    }
                }

                val deleteEnabled = !summary.isEmpty || summary.isQuickSave || summary.isAutosave
                if (deleteEnabled) {
                    Surface(
                        onClick = {
                            if (!busy) {
                                val actionText = if (summary.isAutosave) "Clear Autosave" else "Delete $slotLabel"
                                onRequestDelete(summary.slot, actionText)
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF1A1216),
                        border = BorderStroke(1.dp, Color(0xFFFF9E8C).copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = Color(0xFFFF9E8C),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (summary.isAutosave) "Clear" else "Delete",
                                color = Color(0xFFFF9E8C),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun solidSaveSlotCardColor(): Color = Color(0xFF0A141E)

@Composable
private fun SaveSlotPartyStrip(
    portraits: List<String>
) {
    Row(
        modifier = Modifier.padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        portraits.take(MAX_SAVE_SLOT_PORTRAITS).forEach { portrait ->
            val painter = rememberAssetPainter(portrait, painterResource(R.drawable.main_menu_background))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
            ) {
                Image(
                    painter = painter,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

private const val MAX_SAVE_SLOT_PORTRAITS = 4

@Composable
private fun SaveSlotChip(
    text: String,
    accent: Color,
    textColor: Color,
    filled: Boolean
) {
    val bg = if (filled) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f)
    val fg = if (filled) accent else textColor.copy(alpha = 0.64f)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.28f), RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = text.uppercase(Locale.getDefault()),
            color = fg,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
        )
    }
}
