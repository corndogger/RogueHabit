package com.slatehabit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.sharp.AccessibilityNew
import androidx.compose.material.icons.sharp.Check
import androidx.compose.material.icons.sharp.Download
import androidx.compose.material.icons.sharp.FitnessCenter
import androidx.compose.material.icons.sharp.HorizontalRule
import androidx.compose.material.icons.sharp.LinearScale
import androidx.compose.material.icons.sharp.Refresh
import androidx.compose.material.icons.sharp.Upload
import androidx.compose.material.icons.sharp.Weekend
import androidx.compose.material.icons.sharp.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.slatehabit.app.data.local.entity.CategoryEntity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.slatehabit.app.data.local.entity.SoundMode
import com.slatehabit.app.data.local.entity.HabitListType
import com.slatehabit.app.data.local.entity.HabitTemplateEntity
import com.slatehabit.app.data.local.entity.WorkoutMoveEntity
import com.slatehabit.app.data.preferences.SlatePalette
import com.slatehabit.app.data.preferences.SurfaceSlot
import com.slatehabit.app.ui.theme.LocalSlatePalette
import com.slatehabit.app.ui.theme.sharpSlateCard
import com.slatehabit.app.ui.viewmodel.SettingsSubTab

@Composable
fun SettingsScreen(
    subTab: SettingsSubTab,
    onSelectSubTab: (SettingsSubTab) -> Unit,
    templates: List<HabitTemplateEntity>,
    categories: List<CategoryEntity>,
    palette: SlatePalette,
    ownedGear: Set<String>,
    soundMode: SoundMode,
    onToggleGear: (String) -> Unit,
    onSetSoundMode: (SoundMode) -> Unit,
    onResetRoutines: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onAddTemplate: (String, Long, HabitListType, Int) -> Unit,
    onUpdateTemplate: (HabitTemplateEntity, String, Long) -> Unit,
    onMoveTemplate: (HabitTemplateEntity, Boolean) -> Unit,
    onDeleteTemplate: (HabitTemplateEntity) -> Unit,
    onApplyPreset: (SlatePalette) -> Unit,
    onUpdateSurfaceColor: (SurfaceSlot, Long) -> Unit,
    onSaveCategory: (Long?, String, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePalette = LocalSlatePalette.current
    val cardColor = Color(activePalette.cardHex)
    val backdropColor = Color(activePalette.backdropHex)
    val borderColor = Color(activePalette.borderHex)
    val textPrimary = Color(activePalette.textPrimaryHex)
    val textSecondary = Color(activePalette.textSecondaryHex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(backdropColor)
    ) {
        // Sharp 3-Segment Toggle Bar: Schedule | Gear | Themes
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SettingsSubTab.entries.forEach { segment ->
                val selected = segment == subTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (selected) cardColor else backdropColor)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) textPrimary else borderColor
                        )
                        .clickable { onSelectSubTab(segment) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = segment.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) textPrimary else textSecondary
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            when (subTab) {
                SettingsSubTab.SCHEDULE -> WeeklyScreen(
                    templates = templates,
                    categories = categories,
                    onAddTemplate = onAddTemplate,
                    onUpdateTemplate = onUpdateTemplate,
                    onMoveTemplate = onMoveTemplate,
                    onDeleteTemplate = onDeleteTemplate
                )

                SettingsSubTab.GEAR -> GearSettingsView(
                    ownedGear = ownedGear,
                    soundMode = soundMode,
                    onToggleGear = onToggleGear,
                    onSetSoundMode = onSetSoundMode,
                    onResetRoutines = onResetRoutines,
                    onExportBackup = onExportBackup,
                    onImportBackup = onImportBackup
                )

                SettingsSubTab.THEMES -> ThemesScreen(
                    palette = palette,
                    categories = categories,
                    onApplyPreset = onApplyPreset,
                    onUpdateSurfaceColor = onUpdateSurfaceColor,
                    onSaveCategory = onSaveCategory
                )
            }
        }
    }
}

@Composable
private fun GearSettingsView(
    ownedGear: Set<String>,
    soundMode: SoundMode,
    onToggleGear: (String) -> Unit,
    onSetSoundMode: (SoundMode) -> Unit,
    onResetRoutines: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit
) {
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }
    val palette = LocalSlatePalette.current
    val cardColor = Color(palette.cardHex)
    val backdropColor = Color(palette.backdropHex)
    val borderColor = Color(palette.borderHex)
    val shadowColor = Color(palette.shadowHex)
    val textPrimary = Color(palette.textPrimaryHex)
    val textSecondary = Color(palette.textSecondaryHex)
    val accentRed = Color(palette.categoryColors[1L] ?: 0xFFEF4444L)

    var showResetConfirm by remember { mutableStateOf(false) }

    val gearPairs = WorkoutMoveEntity.ALL_GEAR_ITEMS.chunked(2)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Gear Equipment Selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharpSlateCard(
                    backgroundColor = cardColor,
                    borderColor = borderColor,
                    shadowColor = shadowColor
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "GEAR",
                    style = MaterialTheme.typography.titleLarge,
                    color = textPrimary
                )
                Box(
                    modifier = Modifier
                        .background(backdropColor)
                        .border(1.dp, borderColor)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${ownedGear.size} / ${WorkoutMoveEntity.ALL_GEAR_ITEMS.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                gearPairs.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { gearName ->
                            val isLocked = gearName == "Bodyweight"
                            val isOwned = isLocked || ownedGear.contains(gearName)
                            val moveCount = WorkoutMoveEntity.STARTER_LIBRARY.count {
                                it.requiredGear.equals(gearName, ignoreCase = true)
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .sharpSlateCard(
                                        backgroundColor = if (isOwned) backdropColor else cardColor.copy(alpha = 0.7f),
                                        borderColor = if (isOwned) accentRed else borderColor,
                                        shadowColor = shadowColor,
                                        borderWidth = 1.dp,
                                        shadowOffsetX = 4.dp,
                                        shadowOffsetY = 4.dp
                                    )
                                    .clickable(enabled = !isLocked) { onToggleGear(gearName) }
                                    .padding(horizontal = 10.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = gearName.uppercase(),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (isOwned) textPrimary else textSecondary
                                        )
                                        Text(
                                            text = "$moveCount MOVES",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = textSecondary
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .background(if (isOwned) accentRed else backdropColor)
                                            .border(1.dp, if (isOwned) accentRed else borderColor),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isLocked) {
                                            Icon(
                                                imageVector = Icons.Sharp.Lock,
                                                contentDescription = "Locked",
                                                tint = Color(0xFF0B0D10),
                                                modifier = Modifier.size(12.dp)
                                            )
                                        } else if (isOwned) {
                                            Icon(
                                                imageVector = Icons.Sharp.Check,
                                                contentDescription = "Owned",
                                                tint = Color(0xFF0B0D10),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 2b. Audio Cues Selector (Sound | Haptics Only | Muted)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharpSlateCard(
                    backgroundColor = cardColor,
                    borderColor = borderColor,
                    shadowColor = shadowColor
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "AUDIO",
                style = MaterialTheme.typography.titleMedium,
                color = textPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SoundMode.entries.forEach { mode ->
                    val selected = mode == soundMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(backdropColor)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) accentRed else borderColor
                            )
                            .clickable { onSetSoundMode(mode) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) textPrimary else textSecondary
                        )
                    }
                }
            }
        }

        // 2c. One-Tap JSON Backup, Restore & Non-Destructive Reset (Strict 1-Word Titles + Sharp Icons)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharpSlateCard(
                    backgroundColor = cardColor,
                    borderColor = borderColor,
                    shadowColor = shadowColor
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "DATA",
                style = MaterialTheme.typography.titleMedium,
                color = textPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .background(backdropColor)
                        .border(1.dp, borderColor)
                        .clickable { exportLauncher.launch("slatehabit_backup.json") }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Sharp.Upload, contentDescription = "Backup", tint = textPrimary, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("BACKUP", style = MaterialTheme.typography.labelSmall, color = textPrimary)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .background(backdropColor)
                        .border(1.dp, borderColor)
                        .clickable { importLauncher.launch(arrayOf("application/json", "*/*")) }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Sharp.Download, contentDescription = "Restore", tint = textPrimary, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("RESTORE", style = MaterialTheme.typography.labelSmall, color = textPrimary)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .background(backdropColor)
                        .border(1.dp, accentRed)
                        .clickable { showResetConfirm = true }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Sharp.Refresh, contentDescription = "Reset", tint = accentRed, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("RESET", style = MaterialTheme.typography.labelSmall, color = accentRed)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showResetConfirm) {
        Dialog(onDismissRequest = { showResetConfirm = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharpSlateCard(
                        backgroundColor = cardColor,
                        borderColor = borderColor,
                        shadowColor = shadowColor
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "RESET",
                    style = MaterialTheme.typography.titleLarge,
                    color = textPrimary
                )
                Text(
                    text = "Clears active weekly routine templates only. Workout history, habit streaks, and calendar icons stay intact.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = textSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .background(backdropColor)
                            .border(1.dp, borderColor)
                            .clickable { showResetConfirm = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("CANCEL", style = MaterialTheme.typography.labelSmall, color = textPrimary)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .background(accentRed)
                            .border(1.dp, borderColor)
                            .clickable {
                                showResetConfirm = false
                                onResetRoutines()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("RESET", style = MaterialTheme.typography.labelSmall, color = Color(0xFFF1F5F9))
                    }
                }
            }
        }
    }
}
