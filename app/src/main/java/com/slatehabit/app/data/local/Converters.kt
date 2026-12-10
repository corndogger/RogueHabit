package com.slatehabit.app.data.local

import androidx.room.TypeConverter
import com.slatehabit.app.data.local.entity.HabitListType
import com.slatehabit.app.data.local.entity.WorkoutMode

class Converters {
    @TypeConverter
    fun fromHabitListType(value: HabitListType): String = value.name

    @TypeConverter
    fun toHabitListType(value: String): HabitListType = HabitListType.valueOf(value)

    @TypeConverter
    fun fromWorkoutMode(value: WorkoutMode): String = value.name

    @TypeConverter
    fun toWorkoutMode(value: String): WorkoutMode = runCatching {
        WorkoutMode.valueOf(value)
    }.getOrDefault(WorkoutMode.REPS)
}
