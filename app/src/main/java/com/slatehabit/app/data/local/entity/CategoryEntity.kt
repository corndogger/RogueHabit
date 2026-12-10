package com.slatehabit.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val colorHex: Long
) {
    companion object {
        fun defaultCategories(): List<CategoryEntity> = listOf(
            CategoryEntity(id = 1L, name = "Vigor", colorHex = 0xFFEF4444L),
            CategoryEntity(id = 2L, name = "Health", colorHex = 0xFF10B981L),
            CategoryEntity(id = 3L, name = "Intellect", colorHex = 0xFF3B82F6L),
            CategoryEntity(id = 4L, name = "Wealth", colorHex = 0xFFF59E0BL),
            CategoryEntity(id = 5L, name = "Discipline", colorHex = 0xFF8B5CF6L)
        )
    }
}
