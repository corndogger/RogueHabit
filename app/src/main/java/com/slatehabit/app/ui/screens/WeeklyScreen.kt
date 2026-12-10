package com.slatehabit.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.sharp.Add
import androidx.compose.material.icons.sharp.ArrowDownward
import androidx.compose.material.icons.sharp.ArrowUpward
import androidx.compose.material.icons.sharp.Close
import androidx.compose.material.icons.sharp.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.slatehabit.app.data.local.entity.CategoryEntity
import com.slatehabit.app.data.local.entity.HabitListType
import com.slatehabit.app.data.local.entity.HabitTemplateEntity
import com.slatehabit.app.ui.components.SharpButton
import com.slatehabit.app.ui.theme.LocalSlatePalette
import com.slatehabit.app.ui.theme.sharpSlateCard

private val DAY_LABELS = listOf(
    1 to "Mon",
    2 to "Tue",
    3 to "Wed",
    4 to "Thu",
    5 to "Fri",
    6 to "Sat",
    7 to "Sun"
)

private data class EditorDialogState(
    val existing: HabitTemplateEntity? = null,
    val listType: HabitListType,
    val dayOfWeek: Int
)

@Composable
fun WeeklyScreen(
    templates: List<HabitTemplateEntity>,
    categories: List<CategoryEntity>,
    onAddTemplate: (String, Long, HabitListType, Int) -> Unit,
    onUpdateTemplate: (HabitTemplateEntity, String, Long) -> Unit,
    onMoveTemplate: (HabitTemplateEntity, Boolean) -> Unit,
    onDeleteTemplate: (HabitTemplateEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSlatePalette.current
    val cardColor = Color(palette.cardHex)
    val borderColor = Color(palette.borderHex)
    val shadowColor = Color(palette.shadowHex)
    val textPrimary = Color(palette.textPrimaryHex)
    val textSecondary = Color(palette.textSecondaryHex)

    var dialogState by remember { mutableStateOf<EditorDialogState?>(null) }
    var selectedCompactDay by remember { mutableIntStateOf(1) }

    val dailyTemplates = remember(templates) {
        templates.filter { it.listType == HabitListType.DAILY }.sortedBy { it.sortOrder }
    }

    val catMap = remember(categories) { categories.associateBy { it.id } }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top pinned horizontal bar: Daily tasks + quick "+ Add" button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .sharpSlateCard(
                        backgroundColor = cardColor,
                        borderColor = borderColor,
                        shadowColor = shadowColor
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DAILY",
                        style = MaterialTheme.typography.titleLarge,
                        color = textPrimary
                    )

                    SharpButton(
                        label = "+ Add",
                        onClick = {
                            dialogState = EditorDialogState(
                                existing = null,
                                listType = HabitListType.DAILY,
                                dayOfWeek = 0
                            )
                        }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dailyTemplates.forEach { item ->
                        val catColor = Color(
                            palette.categoryColors[item.categoryId]
                                ?: catMap[item.categoryId]?.colorHex
                                ?: 0xFF3B82F6L
                        )
                        DailyPinnedChip(
                            template = item,
                            categoryColor = catColor,
                            onEdit = {
                                dialogState = EditorDialogState(
                                    existing = item,
                                    listType = HabitListType.DAILY,
                                    dayOfWeek = 0
                                )
                            },
                            onDelete = { onDeleteTemplate(item) }
                        )
                    }
                }
            }

            // Main area: 7 columns side-by-side on wide screens, or selectable day tabs on compact screens
            if (isWideScreen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DAY_LABELS.forEach { (dayInt, label) ->
                        val dayItems = templates
                            .filter { it.listType == HabitListType.WEEKLY && it.dayOfWeek == dayInt }
                            .sortedBy { it.sortOrder }

                        DayColumnCard(
                            dayLabel = label,
                            dayTemplates = dayItems,
                            catMap = catMap,
                            onAddClick = {
                                dialogState = EditorDialogState(
                                    existing = null,
                                    listType = HabitListType.WEEKLY,
                                    dayOfWeek = dayInt
                                )
                            },
                            onEditClick = { tmpl ->
                                dialogState = EditorDialogState(
                                    existing = tmpl,
                                    listType = HabitListType.WEEKLY,
                                    dayOfWeek = dayInt
                                )
                            },
                            onMoveUp = { tmpl -> onMoveTemplate(tmpl, true) },
                            onMoveDown = { tmpl -> onMoveTemplate(tmpl, false) },
                            onDelete = { tmpl -> onDeleteTemplate(tmpl) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            } else {
                // Compact day tabs + full column editor
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DAY_LABELS.forEach { (dayInt, label) ->
                        val selected = selectedCompactDay == dayInt
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (selected) cardColor else Color(palette.backdropHex))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) textPrimary else borderColor
                                )
                                .clickable { selectedCompactDay = dayInt }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) textPrimary else textSecondary
                            )
                        }
                    }
                }

                val activeDayLabel = DAY_LABELS.first { it.first == selectedCompactDay }.second
                val dayItems = templates
                    .filter { it.listType == HabitListType.WEEKLY && it.dayOfWeek == selectedCompactDay }
                    .sortedBy { it.sortOrder }

                DayColumnCard(
                    dayLabel = activeDayLabel,
                    dayTemplates = dayItems,
                    catMap = catMap,
                    onAddClick = {
                        dialogState = EditorDialogState(
                            existing = null,
                            listType = HabitListType.WEEKLY,
                            dayOfWeek = selectedCompactDay
                        )
                    },
                    onEditClick = { tmpl ->
                        dialogState = EditorDialogState(
                            existing = tmpl,
                            listType = HabitListType.WEEKLY,
                            dayOfWeek = selectedCompactDay
                        )
                    },
                    onMoveUp = { tmpl -> onMoveTemplate(tmpl, true) },
                    onMoveDown = { tmpl -> onMoveTemplate(tmpl, false) },
                    onDelete = { tmpl -> onDeleteTemplate(tmpl) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }

    dialogState?.let { state ->
        TemplateEditorDialog(
            state = state,
            categories = categories,
            onDismiss = { dialogState = null },
            onSave = { title, categoryId ->
                if (state.existing != null) {
                    onUpdateTemplate(state.existing, title, categoryId)
                } else {
                    onAddTemplate(title, categoryId, state.listType, state.dayOfWeek)
                }
                dialogState = null
            }
        )
    }
}

@Composable
private fun DailyPinnedChip(
    template: HabitTemplateEntity,
    categoryColor: Color,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalSlatePalette.current
    Row(
        modifier = Modifier
            .height(38.dp)
            .background(Color(palette.backdropHex))
            .border(1.dp, Color(palette.borderHex))
            .clickable(onClick = onEdit),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(categoryColor)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = template.title,
            style = MaterialTheme.typography.bodyMedium,
            color = Color(palette.textPrimaryHex)
        )
        Spacer(modifier = Modifier.width(6.dp))
        IconButton(onClick = onDelete, modifier = Modifier.size(26.dp)) {
            Icon(
                imageVector = Icons.Sharp.Close,
                contentDescription = "Delete",
                tint = Color(palette.textSecondaryHex),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun DayColumnCard(
    dayLabel: String,
    dayTemplates: List<HabitTemplateEntity>,
    catMap: Map<Long, CategoryEntity>,
    onAddClick: () -> Unit,
    onEditClick: (HabitTemplateEntity) -> Unit,
    onMoveUp: (HabitTemplateEntity) -> Unit,
    onMoveDown: (HabitTemplateEntity) -> Unit,
    onDelete: (HabitTemplateEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSlatePalette.current
    val cardColor = Color(palette.cardHex)
    val borderColor = Color(palette.borderHex)
    val shadowColor = Color(palette.shadowHex)
    val textPrimary = Color(palette.textPrimaryHex)

    Column(
        modifier = modifier
            .sharpSlateCard(
                backgroundColor = cardColor,
                borderColor = borderColor,
                shadowColor = shadowColor
            )
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dayLabel.uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = textPrimary
            )
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(Color(palette.backdropHex))
                    .border(1.dp, borderColor)
                    .clickable(onClick = onAddClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Sharp.Add,
                    contentDescription = "Add Task",
                    tint = textPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            dayTemplates.forEach { item ->
                val catColor = Color(
                    palette.categoryColors[item.categoryId]
                        ?: catMap[item.categoryId]?.colorHex
                        ?: 0xFF3B82F6L
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(palette.backdropHex))
                        .border(1.dp, borderColor)
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(catColor)
                        )
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onMoveUp(item) }, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Sharp.ArrowUpward, contentDescription = "Up", tint = Color(palette.textSecondaryHex), modifier = Modifier.size(13.dp))
                        }
                        IconButton(onClick = { onMoveDown(item) }, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Sharp.ArrowDownward, contentDescription = "Down", tint = Color(palette.textSecondaryHex), modifier = Modifier.size(13.dp))
                        }
                        IconButton(onClick = { onEditClick(item) }, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Sharp.Edit, contentDescription = "Edit", tint = Color(palette.textSecondaryHex), modifier = Modifier.size(13.dp))
                        }
                        IconButton(onClick = { onDelete(item) }, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Sharp.Close, contentDescription = "Delete", tint = Color(palette.textSecondaryHex), modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateEditorDialog(
    state: EditorDialogState,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onSave: (String, Long) -> Unit
) {
    val palette = LocalSlatePalette.current
    var titleInput by remember { mutableStateOf(state.existing?.title ?: "") }
    var selectedCategoryId by remember {
        mutableLongStateOf(state.existing?.categoryId ?: categories.firstOrNull()?.id ?: 1L)
    }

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
                text = if (state.existing == null) "ADD TASK" else "EDIT TASK",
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
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color(palette.textPrimaryHex)),
                    cursorBrush = SolidColor(Color(palette.textPrimaryHex)),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(
                text = "COLORS",
                style = MaterialTheme.typography.labelSmall,
                color = Color(palette.textSecondaryHex)
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { cat ->
                    val isSelected = cat.id == selectedCategoryId
                    val catColor = Color(palette.categoryColors[cat.id] ?: cat.colorHex)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(palette.backdropHex))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) catColor else Color(palette.borderHex)
                            )
                            .clickable { selectedCategoryId = cat.id }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(catColor)
                        )
                        Text(
                            text = cat.name.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(palette.textPrimaryHex)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                SharpButton(label = "Cancel", onClick = onDismiss)
                Spacer(modifier = Modifier.width(8.dp))
                SharpButton(
                    label = "Save",
                    onClick = { onSave(titleInput, selectedCategoryId) },
                    enabled = titleInput.isNotBlank()
                )
            }
        }
    }
}
