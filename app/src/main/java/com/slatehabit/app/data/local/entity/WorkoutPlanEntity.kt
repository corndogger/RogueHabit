package com.slatehabit.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlin.math.abs

@Entity(
    tableName = "workout_plans",
    indices = [Index(value = ["dayOfWeek"])]
)
data class WorkoutPlanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String, // 1-2 words: Push, Pull, Legs, Core, Cardio, Full Body, Rest
    val dayOfWeek: Int, // 1 = Mon .. 7 = Sun, 0 = Anytime
    val isRestDay: Boolean = false,
    val repStepOffset: Int = 0,
    val setStepOffset: Int = 0
) {
    val isScaled: Boolean
        get() = repStepOffset != 0 || setStepOffset != 0

    fun scaledSetsFor(baseSets: Int): Int = (baseSets + setStepOffset).coerceIn(1, 8)

    fun scaledValueFor(baseValue: Int, mode: WorkoutMode): Int {
        val stepDelta = if (mode == WorkoutMode.TIMED) repStepOffset * 5 else repStepOffset * 2
        return (baseValue + stepDelta).coerceAtLeast(1)
    }

    fun scaleBadgeLabel(): String {
        if (!isScaled) return "BASE"
        val parts = mutableListOf<String>()
        if (repStepOffset != 0) {
            val repDelta = repStepOffset * 2
            val sign = if (repDelta > 0) "+" else "-"
            parts.add("$sign${abs(repDelta)} REPS")
        }
        if (setStepOffset != 0) {
            val sign = if (setStepOffset > 0) "+" else "-"
            val unit = if (abs(setStepOffset) == 1) "SET" else "SETS"
            parts.add("$sign${abs(setStepOffset)} $unit")
        }
        return parts.joinToString(" | ")
    }

    companion object {
        fun defaultPlans(): List<WorkoutPlanEntity> = listOf(
            WorkoutPlanEntity(id = 1L, name = "Push", dayOfWeek = 1, isRestDay = false),
            WorkoutPlanEntity(id = 2L, name = "Pull", dayOfWeek = 2, isRestDay = false),
            WorkoutPlanEntity(id = 3L, name = "Legs", dayOfWeek = 3, isRestDay = false),
            WorkoutPlanEntity(id = 4L, name = "Core", dayOfWeek = 4, isRestDay = false),
            WorkoutPlanEntity(id = 5L, name = "Cardio", dayOfWeek = 5, isRestDay = false),
            WorkoutPlanEntity(id = 6L, name = "Full Body", dayOfWeek = 6, isRestDay = false),
            WorkoutPlanEntity(id = 7L, name = "Rest", dayOfWeek = 7, isRestDay = true)
        )
    }
}
