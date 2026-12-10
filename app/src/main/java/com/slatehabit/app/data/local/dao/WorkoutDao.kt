package com.slatehabit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.slatehabit.app.data.local.entity.WorkoutLogEntity
import com.slatehabit.app.data.local.entity.WorkoutMoveEntity
import com.slatehabit.app.data.local.entity.WorkoutPlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {

    @Query("SELECT * FROM workout_plans ORDER BY dayOfWeek ASC, id ASC")
    fun observeAllPlans(): Flow<List<WorkoutPlanEntity>>

    @Query("SELECT * FROM workout_plans ORDER BY dayOfWeek ASC, id ASC")
    suspend fun getAllPlansOnce(): List<WorkoutPlanEntity>

    @Query("SELECT COUNT(*) FROM workout_plans")
    suspend fun getPlanCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlans(plans: List<WorkoutPlanEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(plan: WorkoutPlanEntity): Long

    @Update
    suspend fun updatePlan(plan: WorkoutPlanEntity)

    @Query("SELECT * FROM workout_moves ORDER BY planId ASC, sortOrder ASC, id ASC")
    fun observeAllMoves(): Flow<List<WorkoutMoveEntity>>

    @Query("SELECT * FROM workout_moves WHERE planId = :planId ORDER BY sortOrder ASC, id ASC")
    suspend fun getMovesForPlanOnce(planId: Long): List<WorkoutMoveEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMoves(moves: List<WorkoutMoveEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMove(move: WorkoutMoveEntity): Long

    @Update
    suspend fun updateMove(move: WorkoutMoveEntity)

    @Update
    suspend fun updateMoves(moves: List<WorkoutMoveEntity>)

    @Query("DELETE FROM workout_moves WHERE id = :moveId")
    suspend fun deleteMoveById(moveId: Long)

    @Query("DELETE FROM workout_moves WHERE planId = :planId")
    suspend fun deleteMovesForPlan(planId: Long)

    @Query("DELETE FROM workout_moves")
    suspend fun deleteAllMoves()

    @Query("UPDATE workout_plans SET name = 'Rest', isRestDay = 1, repStepOffset = 0, setStepOffset = 0")
    suspend fun resetAllPlansToBlank()

    @Query("SELECT * FROM workout_logs ORDER BY completedAt DESC, id DESC")
    fun observeAllWorkoutLogs(): Flow<List<WorkoutLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutLog(log: WorkoutLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkoutLogs(logs: List<WorkoutLogEntity>)

    @Query("SELECT * FROM workout_moves ORDER BY planId ASC, sortOrder ASC, id ASC")
    suspend fun getAllMovesOnce(): List<WorkoutMoveEntity>

    @Query("SELECT * FROM workout_logs ORDER BY completedAt DESC, id DESC")
    suspend fun getAllWorkoutLogsOnce(): List<WorkoutLogEntity>

    @Query("UPDATE workout_logs SET effortTag = :effortTag WHERE dateIso = :dateIso AND planNameSnapshot = :planName")
    suspend fun updateEffortTagForSession(dateIso: String, planName: String, effortTag: String)
}
