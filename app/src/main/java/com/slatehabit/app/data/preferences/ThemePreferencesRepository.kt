package com.slatehabit.app.data.preferences

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import com.slatehabit.app.data.local.entity.SoundMode
import com.slatehabit.app.data.local.entity.VolumeRampPhase
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

val Context.slateThemeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "slate_theme_preferences_v2"
)

data class SlatePalette(
    val presetName: String,
    val backdropHex: Long,
    val cardHex: Long,
    val borderHex: Long,
    val shadowHex: Long,
    val textPrimaryHex: Long,
    val textSecondaryHex: Long,
    val categoryColors: Map<Long, Long>
) {
    val isLightTheme: Boolean
        get() = Color(backdropHex).luminance() > 0.5f

    val progressTrackHex: Long
        get() = if (isLightTheme) 0xFFCBD5E1L else 0xFF262C36L

    companion object {
        val PRESET_SLATE = SlatePalette(
            presetName = "Slate",
            backdropHex = 0xFF0B0D10L,
            cardHex = 0xFF161A20L,
            borderHex = 0xFF262C36L,
            shadowHex = 0xFF050608L,
            textPrimaryHex = 0xFFF1F5F9L,
            textSecondaryHex = 0xFF94A3B8L,
            categoryColors = defaultCategoryColorMap()
        )

        val PRESET_OBSIDIAN = SlatePalette(
            presetName = "Obsidian",
            backdropHex = 0xFF000000L,
            cardHex = 0xFF0F1115L,
            borderHex = 0xFF1E222AL,
            shadowHex = 0xFF000000L,
            textPrimaryHex = 0xFFF8FAFCL,
            textSecondaryHex = 0xFF94A3B8L,
            categoryColors = defaultCategoryColorMap()
        )

        val PRESET_ESPRESSO = SlatePalette(
            presetName = "Espresso",
            backdropHex = 0xFF14110FL,
            cardHex = 0xFF211C18L,
            borderHex = 0xFF383029L,
            shadowHex = 0xFF0A0807L,
            textPrimaryHex = 0xFFF5EFEAL,
            textSecondaryHex = 0xFFA89F96L,
            categoryColors = defaultCategoryColorMap()
        )

        val PRESET_LIGHT = SlatePalette(
            presetName = "Light",
            backdropHex = 0xFFE5E7EBL,
            cardHex = 0xFFF8FAFCL,
            borderHex = 0xFF64748BL,
            shadowHex = 0xFF94A3B8L,
            textPrimaryHex = 0xFF0F172AL,
            textSecondaryHex = 0xFF334155L,
            categoryColors = defaultCategoryColorMap()
        )

        val ALL_PRESETS = listOf(
            PRESET_SLATE,
            PRESET_OBSIDIAN,
            PRESET_ESPRESSO,
            PRESET_LIGHT
        )

        val SWATCH_GRID_16 = listOf(
            0xFF0B0D10L, 0xFF161A20L, 0xFF262C36L, 0xFFF1F5F9L,
            0xFF000000L, 0xFF14110FL, 0xFF64748BL, 0xFFE5E7EBL,
            0xFFEF4444L, 0xFFF97316L, 0xFFF59E0BL, 0xFF10B981L,
            0xFF06B6D4L, 0xFF3B82F6L, 0xFF8B5CF6L, 0xFFEC4899L
        )

        fun defaultCategoryColorMap(): Map<Long, Long> = mapOf(
            1L to 0xFFEF4444L, // Vigor
            2L to 0xFF10B981L, // Health
            3L to 0xFF3B82F6L, // Intellect
            4L to 0xFFF59E0BL, // Wealth
            5L to 0xFF8B5CF6L  // Discipline
        )
    }
}

enum class SurfaceSlot(val label: String) {
    BACKDROP("Backdrop"),
    CARD("Card"),
    BORDER("Border"),
    TEXT("Text")
}

class ThemePreferencesRepository(private val context: Context) {

    private object Keys {
        val PRESET_NAME = stringPreferencesKey("v2_preset_name")
        val BACKDROP_HEX = longPreferencesKey("v2_backdrop_hex")
        val CARD_HEX = longPreferencesKey("v2_card_hex")
        val BORDER_HEX = longPreferencesKey("v2_border_hex")
        val SHADOW_HEX = longPreferencesKey("v2_shadow_hex")
        val TEXT_PRIMARY_HEX = longPreferencesKey("v2_text_primary_hex")
        val TEXT_SECONDARY_HEX = longPreferencesKey("v2_text_secondary_hex")
        val WORKOUT_SOUND_ENABLED = booleanPreferencesKey("v2_workout_sound_enabled")
        val WORKOUT_SOUND_MODE = stringPreferencesKey("v2_workout_sound_mode")
        val OWNED_GEAR = stringSetPreferencesKey("v2_owned_gear")
        val VOLUME_RAMP_PHASE = stringPreferencesKey("v2_volume_ramp_phase")
        val BODY_WEIGHT_LEGACY_LBS = intPreferencesKey("v2_fuel_weight_lbs")
        val BODY_WEIGHT_TENTHS = intPreferencesKey("v2_fuel_weight_tenths")

        fun categoryColorKey(id: Long) = longPreferencesKey("v2_cat_color_$id")
        fun levelUpAckTimestampKey(moveId: Long) = longPreferencesKey("v2_level_up_ack_$moveId")
    }

    val paletteFlow: Flow<SlatePalette> = context.slateThemeDataStore.data.map { prefs ->
        val default = SlatePalette.PRESET_SLATE
        val catMap = mutableMapOf<Long, Long>()
        SlatePalette.defaultCategoryColorMap().forEach { (id, fallback) ->
            catMap[id] = prefs[Keys.categoryColorKey(id)] ?: fallback
        }
        prefs.asMap().forEach { (key, value) ->
            if (key.name.startsWith("v2_cat_color_") && value is Long) {
                val id = key.name.removePrefix("v2_cat_color_").toLongOrNull()
                if (id != null) {
                    catMap[id] = value
                }
            }
        }

        SlatePalette(
            presetName = prefs[Keys.PRESET_NAME] ?: default.presetName,
            backdropHex = prefs[Keys.BACKDROP_HEX] ?: default.backdropHex,
            cardHex = prefs[Keys.CARD_HEX] ?: default.cardHex,
            borderHex = prefs[Keys.BORDER_HEX] ?: default.borderHex,
            shadowHex = prefs[Keys.SHADOW_HEX] ?: default.shadowHex,
            textPrimaryHex = prefs[Keys.TEXT_PRIMARY_HEX] ?: default.textPrimaryHex,
            textSecondaryHex = prefs[Keys.TEXT_SECONDARY_HEX] ?: default.textSecondaryHex,
            categoryColors = catMap
        )
    }

    val soundModeFlow: Flow<SoundMode> = context.slateThemeDataStore.data.map { prefs ->
        val raw = prefs[Keys.WORKOUT_SOUND_MODE]
        if (raw != null) {
            SoundMode.fromKey(raw)
        } else {
            val legacyEnabled = prefs[Keys.WORKOUT_SOUND_ENABLED] ?: true
            if (legacyEnabled) SoundMode.SOUND else SoundMode.MUTED
        }
    }

    val soundEnabledFlow: Flow<Boolean> = soundModeFlow.map { it == SoundMode.SOUND }

    val ownedGearFlow: Flow<Set<String>> = context.slateThemeDataStore.data.map { prefs ->
        val saved = prefs[Keys.OWNED_GEAR] ?: setOf("Bodyweight")
        saved + "Bodyweight" // Bodyweight is always locked active
    }

    val volumeRampPhaseFlow: Flow<VolumeRampPhase> = context.slateThemeDataStore.data.map { prefs ->
        VolumeRampPhase.fromKey(prefs[Keys.VOLUME_RAMP_PHASE])
    }

    val bodyWeightTenthsFlow: Flow<Int> = context.slateThemeDataStore.data.map { prefs ->
        val legacyWhole = prefs[Keys.BODY_WEIGHT_LEGACY_LBS] ?: 180
        (prefs[Keys.BODY_WEIGHT_TENTHS] ?: (legacyWhole * 10)).coerceIn(700, 5000)
    }

    val levelUpAckMapFlow: Flow<Map<Long, Long>> = context.slateThemeDataStore.data.map { prefs ->
        val map = mutableMapOf<Long, Long>()
        prefs.asMap().forEach { (key, value) ->
            if (key.name.startsWith("v2_level_up_ack_") && value is Long) {
                val moveId = key.name.removePrefix("v2_level_up_ack_").toLongOrNull()
                if (moveId != null) {
                    map[moveId] = value
                }
            }
        }
        map
    }

    suspend fun getPaletteOnce(): SlatePalette = paletteFlow.first()

    suspend fun applyPreset(preset: SlatePalette) {
        context.slateThemeDataStore.edit { prefs ->
            prefs[Keys.PRESET_NAME] = preset.presetName
            prefs[Keys.BACKDROP_HEX] = preset.backdropHex
            prefs[Keys.CARD_HEX] = preset.cardHex
            prefs[Keys.BORDER_HEX] = preset.borderHex
            prefs[Keys.SHADOW_HEX] = preset.shadowHex
            prefs[Keys.TEXT_PRIMARY_HEX] = preset.textPrimaryHex
            prefs[Keys.TEXT_SECONDARY_HEX] = preset.textSecondaryHex
        }
    }

    suspend fun updateSurfaceColor(slot: SurfaceSlot, colorHex: Long) {
        context.slateThemeDataStore.edit { prefs ->
            prefs[Keys.PRESET_NAME] = "Custom"
            when (slot) {
                SurfaceSlot.BACKDROP -> prefs[Keys.BACKDROP_HEX] = colorHex
                SurfaceSlot.CARD -> prefs[Keys.CARD_HEX] = colorHex
                SurfaceSlot.BORDER -> prefs[Keys.BORDER_HEX] = colorHex
                SurfaceSlot.TEXT -> prefs[Keys.TEXT_PRIMARY_HEX] = colorHex
            }
        }
    }

    suspend fun updateCategoryColor(categoryId: Long, colorHex: Long) {
        context.slateThemeDataStore.edit { prefs ->
            prefs[Keys.categoryColorKey(categoryId)] = colorHex
        }
    }

    suspend fun setWorkoutSoundMode(mode: SoundMode) {
        context.slateThemeDataStore.edit { prefs ->
            prefs[Keys.WORKOUT_SOUND_MODE] = mode.key
            prefs[Keys.WORKOUT_SOUND_ENABLED] = (mode == SoundMode.SOUND)
        }
    }

    suspend fun toggleOwnedGear(gearName: String) {
        if (gearName == "Bodyweight") return // Always locked active
        context.slateThemeDataStore.edit { prefs ->
            val current = (prefs[Keys.OWNED_GEAR] ?: setOf("Bodyweight")).toMutableSet()
            if (current.contains(gearName)) {
                current.remove(gearName)
            } else {
                current.add(gearName)
            }
            current.add("Bodyweight")
            prefs[Keys.OWNED_GEAR] = current
        }
    }

    suspend fun setVolumeRampPhase(phase: VolumeRampPhase) {
        context.slateThemeDataStore.edit { prefs ->
            prefs[Keys.VOLUME_RAMP_PHASE] = phase.key
        }
    }

    suspend fun updateBodyWeightTenths(weightTenths: Int) {
        val safeTenths = weightTenths.coerceIn(700, 5000)
        context.slateThemeDataStore.edit { prefs ->
            prefs[Keys.BODY_WEIGHT_TENTHS] = safeTenths
            prefs[Keys.BODY_WEIGHT_LEGACY_LBS] = (safeTenths / 10).coerceIn(70, 500)
        }
    }

    suspend fun recordLevelUpTimestamp(moveId: Long, timestampMs: Long) {
        context.slateThemeDataStore.edit { prefs ->
            prefs[Keys.levelUpAckTimestampKey(moveId)] = timestampMs
        }
    }
}
