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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.slatehabit.app.data.local.entity.CategoryEntity
import com.slatehabit.app.data.preferences.SlatePalette
import com.slatehabit.app.data.preferences.SurfaceSlot
import com.slatehabit.app.ui.components.SharpButton
import com.slatehabit.app.ui.theme.LocalSlatePalette
import com.slatehabit.app.ui.theme.sharpSlateCard

@Composable
fun ThemesScreen(
    palette: SlatePalette,
    categories: List<CategoryEntity>,
    onApplyPreset: (SlatePalette) -> Unit,
    onUpdateSurfaceColor: (SurfaceSlot, Long) -> Unit,
    onSaveCategory: (Long?, String, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSurfaceSlot by remember { mutableStateOf(SurfaceSlot.BACKDROP) }
    var hexInput by remember(activeSurfaceSlot, palette) {
        mutableStateOf(formatHexCode(getSurfaceSlotHex(palette, activeSurfaceSlot)))
    }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var isAddingCategory by remember { mutableStateOf(false) }

    val cardColor = Color(palette.cardHex)
    val borderColor = Color(palette.borderHex)
    val shadowColor = Color(palette.shadowHex)
    val textPrimary = Color(palette.textPrimaryHex)
    val textSecondary = Color(palette.textSecondaryHex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Live Mini Preview Card at Top
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(palette.backdropHex))
                .border(1.dp, borderColor)
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharpSlateCard(
                        backgroundColor = cardColor,
                        borderColor = borderColor,
                        shadowColor = shadowColor
                    )
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = palette.presetName.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = textPrimary
                    )
                    Text(
                        text = "LIVE PREVIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    categories.take(5).forEach { cat ->
                        val hex = palette.categoryColors[cat.id] ?: cat.colorHex
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(Color(hex))
                                .border(1.dp, borderColor)
                        )
                    }
                }
            }
        }

        // Section 1: Presets (4 one-tap sharp cards: Slate, Obsidian, Espresso, Light)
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
                text = "PRESETS",
                style = MaterialTheme.typography.titleLarge,
                color = textPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SlatePalette.ALL_PRESETS.forEach { preset ->
                    val isSelected = palette.presetName.equals(preset.presetName, ignoreCase = true)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(Color(preset.backdropHex))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) Color(preset.textPrimaryHex) else Color(preset.borderHex)
                            )
                            .clickable { onApplyPreset(preset) }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .background(Color(preset.cardHex))
                                .border(1.dp, Color(preset.borderHex))
                        )
                        Text(
                            text = preset.presetName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(preset.textPrimaryHex)
                        )
                    }
                }
            }
        }

        // Section 2: Surfaces (Backdrop, Card, Border, Text + 16-swatch grid + Hex input)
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
            Text(
                text = "SURFACES",
                style = MaterialTheme.typography.titleLarge,
                color = textPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SurfaceSlot.entries.forEach { slot ->
                    val selected = slot == activeSurfaceSlot
                    val slotColor = Color(getSurfaceSlotHex(palette, slot))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .background(Color(palette.backdropHex))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) textPrimary else borderColor
                            )
                            .clickable {
                                activeSurfaceSlot = slot
                                hexInput = formatHexCode(getSurfaceSlotHex(palette, slot))
                            }
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .background(slotColor)
                                .border(1.dp, borderColor)
                        )
                        Text(
                            text = slot.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = textPrimary
                        )
                    }
                }
            }

            SwatchGrid16(
                selectedHex = getSurfaceSlotHex(palette, activeSurfaceSlot),
                onSelectSwatch = { chosenHex ->
                    hexInput = formatHexCode(chosenHex)
                    onUpdateSurfaceColor(activeSurfaceSlot, chosenHex)
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(palette.backdropHex))
                        .border(1.dp, borderColor)
                        .padding(10.dp)
                ) {
                    BasicTextField(
                        value = hexInput,
                        onValueChange = { hexInput = it.uppercase().take(7) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelSmall.copy(color = textPrimary),
                        cursorBrush = SolidColor(textPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                SharpButton(
                    label = "Save",
                    onClick = {
                        parseHexCode(hexInput)?.let { parsed ->
                            onUpdateSurfaceColor(activeSurfaceSlot, parsed)
                        }
                    }
                )
            }
        }

        // Section 3: Colors (Categories list + "+ Category" button)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COLORS",
                    style = MaterialTheme.typography.titleLarge,
                    color = textPrimary
                )

                SharpButton(
                    label = "+ Category",
                    onClick = { isAddingCategory = true }
                )
            }

            categories.forEach { category ->
                val catHex = palette.categoryColors[category.id] ?: category.colorHex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(palette.backdropHex))
                        .border(1.dp, borderColor)
                        .clickable { editingCategory = category }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(Color(catHex))
                                .border(1.dp, borderColor)
                        )
                        Text(
                            text = category.name.uppercase(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = textPrimary
                        )
                    }

                    Text(
                        text = formatHexCode(catHex),
                        style = MaterialTheme.typography.labelSmall,
                        color = textSecondary
                    )
                }
            }
        }
    }

    if (editingCategory != null || isAddingCategory) {
        val currentCat = editingCategory
        val initialHex = if (currentCat != null) {
            palette.categoryColors[currentCat.id] ?: currentCat.colorHex
        } else {
            0xFFEF4444L
        }

        CategoryColorModal(
            existingCategory = currentCat,
            initialHex = initialHex,
            onDismiss = {
                editingCategory = null
                isAddingCategory = false
            },
            onSave = { name, chosenHex ->
                onSaveCategory(currentCat?.id, name, chosenHex)
                editingCategory = null
                isAddingCategory = false
            }
        )
    }
}

@Composable
private fun SwatchGrid16(
    selectedHex: Long,
    onSelectSwatch: (Long) -> Unit
) {
    val palette = LocalSlatePalette.current
    val rows = SlatePalette.SWATCH_GRID_16.chunked(8)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { rowHexes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowHexes.forEach { swatchHex ->
                    val isSelected = swatchHex == selectedHex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .background(Color(swatchHex))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) Color(palette.textPrimaryHex) else Color(palette.borderHex)
                            )
                            .clickable { onSelectSwatch(swatchHex) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryColorModal(
    existingCategory: CategoryEntity?,
    initialHex: Long,
    onDismiss: () -> Unit,
    onSave: (String, Long) -> Unit
) {
    val palette = LocalSlatePalette.current
    var nameInput by remember { mutableStateOf(existingCategory?.name ?: "") }
    var selectedHex by remember { mutableLongStateOf(initialHex) }
    var hexText by remember { mutableStateOf(formatHexCode(initialHex)) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sharpSlateCard(
                    backgroundColor = Color(palette.cardHex),
                    borderColor = Color(palette.borderHex),
                    shadowColor = Color(palette.shadowHex)
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingCategory == null) "NEW CATEGORY" else existingCategory.name.uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = Color(palette.textPrimaryHex)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(palette.backdropHex))
                    .border(1.dp, Color(palette.borderHex))
                    .padding(10.dp)
            ) {
                BasicTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color(palette.textPrimaryHex)),
                    cursorBrush = SolidColor(Color(palette.textPrimaryHex)),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SwatchGrid16(
                selectedHex = selectedHex,
                onSelectSwatch = { swatch ->
                    selectedHex = swatch
                    hexText = formatHexCode(swatch)
                }
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(palette.backdropHex))
                    .border(1.dp, Color(palette.borderHex))
                    .padding(10.dp)
            ) {
                BasicTextField(
                    value = hexText,
                    onValueChange = {
                        hexText = it.uppercase().take(7)
                        parseHexCode(hexText)?.let { parsed -> selectedHex = parsed }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelSmall.copy(color = Color(palette.textPrimaryHex)),
                    cursorBrush = SolidColor(Color(palette.textPrimaryHex)),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                SharpButton(label = "Cancel", onClick = onDismiss)
                Spacer(modifier = Modifier.width(8.dp))
                SharpButton(
                    label = "Save",
                    onClick = {
                        val finalHex = parseHexCode(hexText) ?: selectedHex
                        onSave(nameInput, finalHex)
                    },
                    enabled = nameInput.isNotBlank()
                )
            }
        }
    }
}

private fun getSurfaceSlotHex(palette: SlatePalette, slot: SurfaceSlot): Long = when (slot) {
    SurfaceSlot.BACKDROP -> palette.backdropHex
    SurfaceSlot.CARD -> palette.cardHex
    SurfaceSlot.BORDER -> palette.borderHex
    SurfaceSlot.TEXT -> palette.textPrimaryHex
}

private fun formatHexCode(colorHex: Long): String {
    val rgb = colorHex and 0xFFFFFFL
    return String.format("#%06X", rgb)
}

private fun parseHexCode(raw: String): Long? {
    val cleaned = raw.trim().removePrefix("#")
    if (cleaned.length != 6) return null
    val rgb = cleaned.toLongOrNull(16) ?: return null
    return 0xFF000000L or rgb
}
