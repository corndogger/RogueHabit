package com.slatehabit.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weight_logs")
data class WeightLogEntity(
    @PrimaryKey
    val dateIso: String, // YYYY-MM-DD
    val weightTenths: Int, // e.g., 1204 = 120.4 LB
    val loggedAt: Long
)
