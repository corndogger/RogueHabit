package com.slatehabit.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class EffortTag(val key: String, val label: String) {
    EASY("EASY", "Easy"),
    SOLID("SOLID", "Solid"),
    WRECKED("WRECKED", "Wrecked");

    companion object {
        fun fromKey(key: String?): EffortTag? =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

enum class SoundMode(val key: String, val label: String) {
    SOUND("SOUND", "Sound"),
    HAPTICS("HAPTICS", "Haptics"),
    MUTED("MUTED", "Muted");

    fun next(): SoundMode = when (this) {
        SOUND -> HAPTICS
        HAPTICS -> MUTED
        MUTED -> SOUND
    }

    companion object {
        fun fromKey(key: String?): SoundMode =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SOUND
    }
}

@Entity(
    tableName = "workout_logs",
    indices = [
        Index(value = ["dateIso"]),
        Index(value = ["moveNameSnapshot"])
    ]
)
data class WorkoutLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateIso: String, // YYYY-MM-DD
    val planNameSnapshot: String,
    val moveNameSnapshot: String,
    val setNumber: Int,
    val achievedValue: Int, // reps or seconds
    val weightLabel: String = "BW",
    val completedAt: Long = System.currentTimeMillis(),
    val effortTag: String = "" // EASY, SOLID, WRECKED, or empty
)
