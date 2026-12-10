package com.slatehabit.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Locale
import kotlin.math.roundToInt

enum class WorkoutBlockType(val label: String) {
    MAIN("Main"),
    FINISHER("Finisher")
}

enum class VolumeRampPhase(
    val key: String,
    val shortLabel: String,
    val displayLabel: String,
    val multiplier: Float
) {
    PHASE_1("PHASE_1", "60%", "Phase 1 (60%)", 0.60f),
    PHASE_2("PHASE_2", "75%", "Phase 2 (75%)", 0.75f),
    PHASE_3("PHASE_3", "90%", "Phase 3 (90%)", 0.90f),
    FULL("FULL", "100%", "Full (100%)", 1.00f);

    companion object {
        fun fromKey(key: String?): VolumeRampPhase =
            entries.firstOrNull { it.key == key } ?: FULL
    }
}



data class EffectiveMoveTargets(
    val sets: Int,
    val value: Int,
    val restSeconds: Int
)

data class MoveFormGuide(
    val targetMuscle: String, // 1-2 words
    val setupCue: String,     // short crisp cue
    val driveCue: String      // short crisp cue
)

data class LibraryMoveTemplate(
    val name: String,
    val muscleGroup: String, // Push, Pull, Legs, Core, Cardio
    val requiredGear: String,
    val mode: WorkoutMode,
    val defaultSets: Int,
    val defaultValue: Int,
    val defaultRestSeconds: Int = 60,
    val defaultBlock: String = "MAIN"
)

@Entity(
    tableName = "workout_moves",
    indices = [Index(value = ["planId", "sortOrder"])]
)
data class WorkoutMoveEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val planId: Long,
    val name: String,
    val mode: WorkoutMode,
    val targetSets: Int,
    val targetValue: Int, // target reps or target seconds
    val restSeconds: Int = 60,
    val weightLabel: String = "BW",
    val sortOrder: Int = 0,
    val blockType: String = "MAIN" // MAIN or FINISHER
) {
    val isFinisher: Boolean
        get() = blockType.equals("FINISHER", ignoreCase = true)

    companion object {
        val ALL_GEAR_ITEMS: List<String> = listOf(
            "Bodyweight",
            "Dumbbells",
            "Kettlebell",
            "Pullup Bar",
            "Dip Bars",
            "Bands",
            "Bench",
            "Weighted Vest",
            "Ab Wheel",
            "Jump Rope"
        )

        val SETUP_PRIMARY_GEAR: List<String> = listOf(
            "Bodyweight",
            "Dumbbells",
            "Pullup Bar",
            "Bands",
            "Bench"
        )

        /**
         * Anchors 100% target to LAST logged performance (+1 rep or +5s progressive overload)
         * when history exists, falling back to template targetValue when no history exists.
         * Applies Routine Scale offsets and Volume Ramp (60%/75%/90%/100%).
         */
        fun computeEffectiveTargets(
            move: WorkoutMoveEntity,
            plan: WorkoutPlanEntity?,
            rampPhase: VolumeRampPhase,
            lastLoggedValue: Int? = null
        ): EffectiveMoveTargets {
            val scaledSets = plan?.scaledSetsFor(move.targetSets) ?: move.targetSets

            val anchorValue = if (lastLoggedValue != null && lastLoggedValue > 0) {
                if (move.mode == WorkoutMode.TIMED) lastLoggedValue + 5 else lastLoggedValue + 1
            } else {
                move.targetValue
            }
            val scaledValue = plan?.scaledValueFor(anchorValue, move.mode) ?: anchorValue

            val rampedSets = (scaledSets * rampPhase.multiplier).roundToInt().coerceAtLeast(1)
            val rampedValue = if (move.mode == WorkoutMode.TIMED) {
                (((scaledValue * rampPhase.multiplier) / 5f).roundToInt() * 5).coerceAtLeast(10)
            } else {
                (scaledValue * rampPhase.multiplier).roundToInt().coerceAtLeast(1)
            }

            return EffectiveMoveTargets(
                sets = rampedSets.coerceIn(1, 8),
                value = rampedValue.coerceAtLeast(1),
                restSeconds = move.restSeconds.coerceIn(15, 300)
            )
        }

        val STARTER_LIBRARY: List<LibraryMoveTemplate> = listOf(
            // PUSH (16)
            LibraryMoveTemplate("Pushups", "Push", "Bodyweight", WorkoutMode.REPS, 4, 20, 60, "MAIN"),
            LibraryMoveTemplate("Diamond Pushups", "Push", "Bodyweight", WorkoutMode.REPS, 3, 15, 60, "MAIN"),
            LibraryMoveTemplate("Pike Pushups", "Push", "Bodyweight", WorkoutMode.REPS, 3, 12, 60, "MAIN"),
            LibraryMoveTemplate("Decline Pushups", "Push", "Bench", WorkoutMode.REPS, 3, 15, 60, "MAIN"),
            LibraryMoveTemplate("Archer Pushups", "Push", "Bodyweight", WorkoutMode.REPS, 3, 10, 60, "MAIN"),
            LibraryMoveTemplate("Wide Pushups", "Push", "Bodyweight", WorkoutMode.REPS, 3, 18, 60, "MAIN"),
            LibraryMoveTemplate("Dumbbell Press", "Push", "Dumbbells", WorkoutMode.REPS, 4, 12, 75, "MAIN"),
            LibraryMoveTemplate("Incline Press", "Push", "Bench", WorkoutMode.REPS, 3, 12, 75, "MAIN"),
            LibraryMoveTemplate("Shoulder Press", "Push", "Dumbbells", WorkoutMode.REPS, 3, 12, 60, "MAIN"),
            LibraryMoveTemplate("Lateral Raises", "Push", "Dumbbells", WorkoutMode.REPS, 3, 15, 45, "MAIN"),
            LibraryMoveTemplate("Floor Flyes", "Push", "Dumbbells", WorkoutMode.REPS, 3, 14, 60, "MAIN"),
            LibraryMoveTemplate("Dip Bar Dips", "Push", "Dip Bars", WorkoutMode.REPS, 4, 12, 75, "MAIN"),
            LibraryMoveTemplate("Bench Dips", "Push", "Bench", WorkoutMode.REPS, 3, 15, 60, "MAIN"),
            LibraryMoveTemplate("Overhead Tricep", "Push", "Dumbbells", WorkoutMode.REPS, 3, 14, 60, "MAIN"),
            LibraryMoveTemplate("Band Pushdowns", "Push", "Bands", WorkoutMode.REPS, 3, 18, 45, "FINISHER"),
            LibraryMoveTemplate("Pushup Burnout", "Push", "Weighted Vest", WorkoutMode.MAX, 2, 20, 75, "FINISHER"),

            // PULL (15)
            LibraryMoveTemplate("Pullups", "Pull", "Pullup Bar", WorkoutMode.REPS, 4, 10, 75, "MAIN"),
            LibraryMoveTemplate("Chin Ups", "Pull", "Pullup Bar", WorkoutMode.REPS, 3, 10, 75, "MAIN"),
            LibraryMoveTemplate("Neutral Pullups", "Pull", "Pullup Bar", WorkoutMode.REPS, 3, 10, 75, "MAIN"),
            LibraryMoveTemplate("Inverted Rows", "Pull", "Dip Bars", WorkoutMode.REPS, 3, 15, 60, "MAIN"),
            LibraryMoveTemplate("Doorway Rows", "Pull", "Bodyweight", WorkoutMode.REPS, 3, 15, 60, "MAIN"),
            LibraryMoveTemplate("Dumbbell Rows", "Pull", "Dumbbells", WorkoutMode.REPS, 4, 12, 60, "MAIN"),
            LibraryMoveTemplate("Renegade Rows", "Pull", "Dumbbells", WorkoutMode.REPS, 3, 12, 60, "MAIN"),
            LibraryMoveTemplate("Kettlebell Rows", "Pull", "Kettlebell", WorkoutMode.REPS, 4, 12, 60, "MAIN"),
            LibraryMoveTemplate("Band Rows", "Pull", "Bands", WorkoutMode.REPS, 3, 18, 45, "MAIN"),
            LibraryMoveTemplate("Face Pulls", "Pull", "Bands", WorkoutMode.REPS, 3, 18, 45, "FINISHER"),
            LibraryMoveTemplate("Band Pull Aparts", "Pull", "Bands", WorkoutMode.REPS, 3, 20, 45, "FINISHER"),
            LibraryMoveTemplate("Bicep Curls", "Pull", "Dumbbells", WorkoutMode.REPS, 3, 14, 45, "MAIN"),
            LibraryMoveTemplate("Hammer Curls", "Pull", "Dumbbells", WorkoutMode.REPS, 3, 14, 45, "MAIN"),
            LibraryMoveTemplate("Superman Holds", "Pull", "Bodyweight", WorkoutMode.TIMED, 3, 45, 45, "FINISHER"),
            LibraryMoveTemplate("Prone YTWs", "Pull", "Bodyweight", WorkoutMode.REPS, 3, 12, 45, "FINISHER"),

            // LEGS (14)
            LibraryMoveTemplate("Air Squats", "Legs", "Bodyweight", WorkoutMode.REPS, 4, 25, 60, "MAIN"),
            LibraryMoveTemplate("Bulgarian Split", "Legs", "Bench", WorkoutMode.REPS, 3, 12, 60, "MAIN"),
            LibraryMoveTemplate("Goblet Squats", "Legs", "Kettlebell", WorkoutMode.REPS, 4, 15, 60, "MAIN"),
            LibraryMoveTemplate("Jump Squats", "Legs", "Bodyweight", WorkoutMode.REPS, 3, 15, 60, "FINISHER"),
            LibraryMoveTemplate("Reverse Lunges", "Legs", "Bodyweight", WorkoutMode.REPS, 3, 20, 60, "MAIN"),
            LibraryMoveTemplate("Walking Lunges", "Legs", "Weighted Vest", WorkoutMode.REPS, 3, 20, 60, "MAIN"),
            LibraryMoveTemplate("Step Ups", "Legs", "Bench", WorkoutMode.REPS, 3, 16, 60, "MAIN"),
            LibraryMoveTemplate("Romanian Deadlift", "Legs", "Dumbbells", WorkoutMode.REPS, 4, 12, 75, "MAIN"),
            LibraryMoveTemplate("Single Leg RDL", "Legs", "Kettlebell", WorkoutMode.REPS, 3, 10, 60, "MAIN"),
            LibraryMoveTemplate("Glute Bridges", "Legs", "Bodyweight", WorkoutMode.REPS, 3, 20, 45, "MAIN"),
            LibraryMoveTemplate("Hip Thrusts", "Legs", "Bench", WorkoutMode.REPS, 3, 16, 60, "MAIN"),
            LibraryMoveTemplate("Wall Sit", "Legs", "Bodyweight", WorkoutMode.TIMED, 3, 60, 45, "FINISHER"),
            LibraryMoveTemplate("Calf Raises", "Legs", "Bodyweight", WorkoutMode.REPS, 4, 25, 45, "FINISHER"),
            LibraryMoveTemplate("Kettlebell Swings", "Legs", "Kettlebell", WorkoutMode.REPS, 4, 20, 60, "FINISHER"),

            // CORE (12)
            LibraryMoveTemplate("Plank", "Core", "Bodyweight", WorkoutMode.TIMED, 3, 60, 45, "FINISHER"),
            LibraryMoveTemplate("Side Plank", "Core", "Bodyweight", WorkoutMode.TIMED, 3, 45, 45, "FINISHER"),
            LibraryMoveTemplate("Hollow Hold", "Core", "Bodyweight", WorkoutMode.TIMED, 3, 45, 45, "FINISHER"),
            LibraryMoveTemplate("Dead Bug", "Core", "Bodyweight", WorkoutMode.REPS, 3, 16, 45, "FINISHER"),
            LibraryMoveTemplate("Leg Raises", "Core", "Bodyweight", WorkoutMode.REPS, 3, 15, 45, "FINISHER"),
            LibraryMoveTemplate("Hanging Raises", "Core", "Pullup Bar", WorkoutMode.REPS, 3, 12, 60, "FINISHER"),
            LibraryMoveTemplate("Flutter Kicks", "Core", "Bodyweight", WorkoutMode.TIMED, 3, 45, 45, "FINISHER"),
            LibraryMoveTemplate("Russian Twists", "Core", "Kettlebell", WorkoutMode.REPS, 3, 20, 45, "FINISHER"),
            LibraryMoveTemplate("Ab Wheel Rollout", "Core", "Ab Wheel", WorkoutMode.REPS, 3, 12, 60, "FINISHER"),
            LibraryMoveTemplate("Plank Taps", "Core", "Bodyweight", WorkoutMode.REPS, 3, 20, 45, "FINISHER"),
            LibraryMoveTemplate("Bicycle Crunches", "Core", "Bodyweight", WorkoutMode.REPS, 3, 24, 45, "FINISHER"),
            LibraryMoveTemplate("V-Ups", "Core", "Bodyweight", WorkoutMode.REPS, 3, 14, 45, "FINISHER"),

            // CARDIO (10)
            LibraryMoveTemplate("Burpees", "Cardio", "Bodyweight", WorkoutMode.MAX, 3, 15, 75, "FINISHER"),
            LibraryMoveTemplate("Mountain Climbers", "Cardio", "Bodyweight", WorkoutMode.TIMED, 4, 45, 45, "FINISHER"),
            LibraryMoveTemplate("High Knees", "Cardio", "Bodyweight", WorkoutMode.TIMED, 4, 45, 45, "FINISHER"),
            LibraryMoveTemplate("Jump Rope", "Cardio", "Jump Rope", WorkoutMode.TIMED, 4, 60, 45, "MAIN"),
            LibraryMoveTemplate("Double Unders", "Cardio", "Jump Rope", WorkoutMode.REPS, 4, 30, 60, "MAIN"),
            LibraryMoveTemplate("Plank Jacks", "Cardio", "Bodyweight", WorkoutMode.TIMED, 3, 45, 45, "FINISHER"),
            LibraryMoveTemplate("Skater Jumps", "Cardio", "Bodyweight", WorkoutMode.TIMED, 3, 45, 45, "MAIN"),
            LibraryMoveTemplate("Box Jumps", "Cardio", "Bench", WorkoutMode.REPS, 3, 12, 60, "MAIN"),
            LibraryMoveTemplate("Shadow Boxing", "Cardio", "Bodyweight", WorkoutMode.TIMED, 4, 60, 45, "MAIN"),
            LibraryMoveTemplate("Sprint Intervals", "Cardio", "Bodyweight", WorkoutMode.TIMED, 5, 30, 60, "MAIN")
        )

        fun resolveFormGuide(moveName: String): MoveFormGuide {
            val n = moveName.lowercase(Locale.US)
            return when {
                "diamond" in n -> MoveFormGuide("Triceps", "Hands Diamond", "Elbows Tight")
                "pike" in n -> MoveFormGuide("Shoulders", "Hips High", "Head Forward")
                "pushup" in n || "press" in n || "flye" in n -> MoveFormGuide("Chest", "Core Braced", "Full Lockout")
                "pullup" in n || "chin" in n || "hanging" in n -> MoveFormGuide("Back", "Dead Hang", "Chest Bar")
                "row" in n || "face pull" in n || "pull apart" in n -> MoveFormGuide("Upper Back", "Back Flat", "Squeeze Blades")
                "squat" in n || "wall sit" in n || "calf" in n -> MoveFormGuide("Quads", "Chest Tall", "Drive Heels")
                "lunge" in n || "split" in n || "step up" in n || "skater" in n || "box jump" in n -> MoveFormGuide("Legs", "Split Stance", "Knee Track")
                "rdl" in n || "deadlift" in n || "bridge" in n || "thrust" in n || "swing" in n -> MoveFormGuide("Glutes", "Hips Back", "Snap Forward")
                "ab wheel" in n || "rollout" in n -> MoveFormGuide("Core", "Ribs Tucked", "Slow Extend")
                "plank" in n || "superman" in n -> MoveFormGuide("Core", "Glutes Tight", "Zero Sag")
                "hollow" in n || "dead bug" in n || "leg raise" in n || "flutter" in n || "twist" in n || "crunch" in n || "v-up" in n -> MoveFormGuide("Abs", "Low Back Flat", "Controlled Curl")
                "jump rope" in n || "double under" in n || "shadow" in n -> MoveFormGuide("Cardio", "Light Bounce", "Wrists Fast")
                "burpee" in n || "climber" in n || "high knee" in n || "sprint" in n -> MoveFormGuide("Full Body", "Fast Tempo", "Clean Landing")
                else -> MoveFormGuide("Arms", "Shoulders Set", "Smooth Drive")
            }
        }

        fun defaultMoves(): List<WorkoutMoveEntity> = listOf(
            // Plan 1: Push (Mon)
            WorkoutMoveEntity(id = 1L, planId = 1L, name = "Pushups", mode = WorkoutMode.REPS, targetSets = 4, targetValue = 20, restSeconds = 60, weightLabel = "BW", sortOrder = 0, blockType = "MAIN"),
            WorkoutMoveEntity(id = 2L, planId = 1L, name = "Diamond Pushups", mode = WorkoutMode.REPS, targetSets = 3, targetValue = 15, restSeconds = 60, weightLabel = "BW", sortOrder = 1, blockType = "MAIN"),
            WorkoutMoveEntity(id = 3L, planId = 1L, name = "Pike Pushups", mode = WorkoutMode.REPS, targetSets = 3, targetValue = 12, restSeconds = 60, weightLabel = "BW", sortOrder = 2, blockType = "MAIN"),
            WorkoutMoveEntity(id = 4L, planId = 1L, name = "Plank", mode = WorkoutMode.TIMED, targetSets = 3, targetValue = 60, restSeconds = 45, weightLabel = "BW", sortOrder = 3, blockType = "FINISHER"),

            // Plan 2: Pull (Tue)
            WorkoutMoveEntity(id = 5L, planId = 2L, name = "Pullups", mode = WorkoutMode.REPS, targetSets = 4, targetValue = 10, restSeconds = 75, weightLabel = "BW", sortOrder = 0, blockType = "MAIN"),
            WorkoutMoveEntity(id = 6L, planId = 2L, name = "Chin Ups", mode = WorkoutMode.REPS, targetSets = 3, targetValue = 10, restSeconds = 75, weightLabel = "BW", sortOrder = 1, blockType = "MAIN"),
            WorkoutMoveEntity(id = 7L, planId = 2L, name = "Inverted Rows", mode = WorkoutMode.REPS, targetSets = 3, targetValue = 15, restSeconds = 60, weightLabel = "BW", sortOrder = 2, blockType = "MAIN"),
            WorkoutMoveEntity(id = 8L, planId = 2L, name = "Hollow Hold", mode = WorkoutMode.TIMED, targetSets = 3, targetValue = 45, restSeconds = 45, weightLabel = "BW", sortOrder = 3, blockType = "FINISHER"),

            // Plan 3: Legs (Wed)
            WorkoutMoveEntity(id = 9L, planId = 3L, name = "Air Squats", mode = WorkoutMode.REPS, targetSets = 4, targetValue = 25, restSeconds = 60, weightLabel = "BW", sortOrder = 0, blockType = "MAIN"),
            WorkoutMoveEntity(id = 10L, planId = 3L, name = "Bulgarian Split", mode = WorkoutMode.REPS, targetSets = 3, targetValue = 12, restSeconds = 60, weightLabel = "BW", sortOrder = 1, blockType = "MAIN"),
            WorkoutMoveEntity(id = 11L, planId = 3L, name = "Reverse Lunges", mode = WorkoutMode.REPS, targetSets = 3, targetValue = 20, restSeconds = 60, weightLabel = "BW", sortOrder = 2, blockType = "MAIN"),
            WorkoutMoveEntity(id = 12L, planId = 3L, name = "Glute Bridges", mode = WorkoutMode.REPS, targetSets = 3, targetValue = 20, restSeconds = 45, weightLabel = "BW", sortOrder = 3, blockType = "FINISHER"),

            // Plan 4: Core (Thu)
            WorkoutMoveEntity(id = 13L, planId = 4L, name = "Plank", mode = WorkoutMode.TIMED, targetSets = 4, targetValue = 60, restSeconds = 45, weightLabel = "BW", sortOrder = 0, blockType = "MAIN"),
            WorkoutMoveEntity(id = 14L, planId = 4L, name = "Hollow Hold", mode = WorkoutMode.TIMED, targetSets = 3, targetValue = 45, restSeconds = 45, weightLabel = "BW", sortOrder = 1, blockType = "MAIN"),
            WorkoutMoveEntity(id = 15L, planId = 4L, name = "Mountain Climbers", mode = WorkoutMode.TIMED, targetSets = 3, targetValue = 45, restSeconds = 45, weightLabel = "BW", sortOrder = 2, blockType = "FINISHER"),

            // Plan 5: Cardio (Fri)
            WorkoutMoveEntity(id = 16L, planId = 5L, name = "Burpees", mode = WorkoutMode.MAX, targetSets = 4, targetValue = 15, restSeconds = 60, weightLabel = "BW", sortOrder = 0, blockType = "MAIN"),
            WorkoutMoveEntity(id = 17L, planId = 5L, name = "Mountain Climbers", mode = WorkoutMode.TIMED, targetSets = 4, targetValue = 45, restSeconds = 45, weightLabel = "BW", sortOrder = 1, blockType = "MAIN"),
            WorkoutMoveEntity(id = 18L, planId = 5L, name = "Air Squats", mode = WorkoutMode.REPS, targetSets = 3, targetValue = 25, restSeconds = 45, weightLabel = "BW", sortOrder = 2, blockType = "FINISHER"),

            // Plan 6: Full Body (Sat)
            WorkoutMoveEntity(id = 19L, planId = 6L, name = "Pullups", mode = WorkoutMode.REPS, targetSets = 3, targetValue = 10, restSeconds = 60, weightLabel = "BW", sortOrder = 0, blockType = "MAIN"),
            WorkoutMoveEntity(id = 20L, planId = 6L, name = "Pushups", mode = WorkoutMode.REPS, targetSets = 3, targetValue = 20, restSeconds = 60, weightLabel = "BW", sortOrder = 1, blockType = "MAIN"),
            WorkoutMoveEntity(id = 21L, planId = 6L, name = "Air Squats", mode = WorkoutMode.REPS, targetSets = 3, targetValue = 25, restSeconds = 60, weightLabel = "BW", sortOrder = 2, blockType = "MAIN"),
            WorkoutMoveEntity(id = 22L, planId = 6L, name = "Burpees", mode = WorkoutMode.MAX, targetSets = 3, targetValue = 15, restSeconds = 60, weightLabel = "BW", sortOrder = 3, blockType = "FINISHER")
        )
    }
}
