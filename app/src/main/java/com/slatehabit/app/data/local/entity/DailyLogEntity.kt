package com.slatehabit.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "daily_logs",
    indices = [
        Index(value = ["dateIso", "templateId"], unique = true),
        Index(value = ["dateIso"])
    ]
)
data class DailyLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateIso: String, // YYYY-MM-DD
    val templateId: Long,
    val titleSnapshot: String,
    val categoryIdSnapshot: Long,
    val listTypeSnapshot: HabitListType,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null
)
