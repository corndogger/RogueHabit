package com.slatehabit.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "habit_templates",
    indices = [
        Index(value = ["listType", "dayOfWeek", "isActive"]),
        Index(value = ["categoryId"])
    ]
)
data class HabitTemplateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val categoryId: Long,
    val listType: HabitListType,
    val dayOfWeek: Int, // 0 for DAILY; 1 = Monday .. 7 = Sunday for WEEKLY
    val sortOrder: Int,
    val isActive: Boolean = true
) {
    companion object {
        fun defaultTemplates(): List<HabitTemplateEntity> = listOf(
            // Fixed Daily Habits (dayOfWeek = 0)
            HabitTemplateEntity(id = 1L, title = "Hydrate Early", categoryId = 2L, listType = HabitListType.DAILY, dayOfWeek = 0, sortOrder = 0, isActive = true),
            HabitTemplateEntity(id = 2L, title = "Market Prep", categoryId = 4L, listType = HabitListType.DAILY, dayOfWeek = 0, sortOrder = 1, isActive = true),
            HabitTemplateEntity(id = 3L, title = "Strength Lift", categoryId = 1L, listType = HabitListType.DAILY, dayOfWeek = 0, sortOrder = 2, isActive = true),
            HabitTemplateEntity(id = 4L, title = "Study Block", categoryId = 3L, listType = HabitListType.DAILY, dayOfWeek = 0, sortOrder = 3, isActive = true),
            HabitTemplateEntity(id = 5L, title = "Zero Impulse", categoryId = 5L, listType = HabitListType.DAILY, dayOfWeek = 0, sortOrder = 4, isActive = true),

            // Weekly Rotation Habits (1 = Monday .. 7 = Sunday)
            HabitTemplateEntity(id = 6L, title = "Week Plan", categoryId = 5L, listType = HabitListType.WEEKLY, dayOfWeek = 1, sortOrder = 0, isActive = true),
            HabitTemplateEntity(id = 7L, title = "Cardio Sprint", categoryId = 1L, listType = HabitListType.WEEKLY, dayOfWeek = 1, sortOrder = 1, isActive = true),

            HabitTemplateEntity(id = 8L, title = "Code Sprint", categoryId = 3L, listType = HabitListType.WEEKLY, dayOfWeek = 2, sortOrder = 0, isActive = true),
            HabitTemplateEntity(id = 9L, title = "Trade Audit", categoryId = 4L, listType = HabitListType.WEEKLY, dayOfWeek = 2, sortOrder = 1, isActive = true),

            HabitTemplateEntity(id = 10L, title = "Mobility Work", categoryId = 2L, listType = HabitListType.WEEKLY, dayOfWeek = 3, sortOrder = 0, isActive = true),
            HabitTemplateEntity(id = 11L, title = "Course Labs", categoryId = 3L, listType = HabitListType.WEEKLY, dayOfWeek = 3, sortOrder = 1, isActive = true),

            HabitTemplateEntity(id = 12L, title = "Chart Replay", categoryId = 4L, listType = HabitListType.WEEKLY, dayOfWeek = 4, sortOrder = 0, isActive = true),
            HabitTemplateEntity(id = 13L, title = "Tempo Run", categoryId = 1L, listType = HabitListType.WEEKLY, dayOfWeek = 4, sortOrder = 1, isActive = true),

            HabitTemplateEntity(id = 14L, title = "Weekly Ledger", categoryId = 4L, listType = HabitListType.WEEKLY, dayOfWeek = 5, sortOrder = 0, isActive = true),
            HabitTemplateEntity(id = 15L, title = "Desk Reset", categoryId = 5L, listType = HabitListType.WEEKLY, dayOfWeek = 5, sortOrder = 1, isActive = true),

            HabitTemplateEntity(id = 16L, title = "Long Trail", categoryId = 1L, listType = HabitListType.WEEKLY, dayOfWeek = 6, sortOrder = 0, isActive = true),
            HabitTemplateEntity(id = 17L, title = "Meal Batch", categoryId = 2L, listType = HabitListType.WEEKLY, dayOfWeek = 6, sortOrder = 1, isActive = true),

            HabitTemplateEntity(id = 18L, title = "Full Reset", categoryId = 5L, listType = HabitListType.WEEKLY, dayOfWeek = 7, sortOrder = 0, isActive = true),
            HabitTemplateEntity(id = 19L, title = "Read Chapter", categoryId = 3L, listType = HabitListType.WEEKLY, dayOfWeek = 7, sortOrder = 1, isActive = true)
        )
    }
}
