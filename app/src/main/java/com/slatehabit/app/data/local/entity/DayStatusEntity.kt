package com.slatehabit.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "day_status")
data class DayStatusEntity(
    @PrimaryKey
    val dateIso: String, // YYYY-MM-DD
    val celebrated: Boolean = false,
    val isRecovery: Boolean = false, // Exposed as SICK streak-shield toggle on TODAY
    val mobilityDone: Boolean = false,
    val walkDone: Boolean = false,
    val stretchDone: Boolean = false,
    val mealsLogged: Int = 0,
    val proteinGramsLogged: Int = 0
)
