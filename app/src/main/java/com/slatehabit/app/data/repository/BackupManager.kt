package com.slatehabit.app.data.repository

import android.content.Context
import android.net.Uri
import com.slatehabit.app.data.local.dao.HabitDao
import com.slatehabit.app.data.local.dao.WorkoutDao
import com.slatehabit.app.data.local.entity.CategoryEntity
import com.slatehabit.app.data.local.entity.DailyLogEntity
import com.slatehabit.app.data.local.entity.DayStatusEntity
import com.slatehabit.app.data.local.entity.HabitListType
import com.slatehabit.app.data.local.entity.HabitTemplateEntity
import com.slatehabit.app.data.local.entity.SoundMode
import com.slatehabit.app.data.local.entity.VolumeRampPhase
import com.slatehabit.app.data.local.entity.WeightLogEntity
import com.slatehabit.app.data.local.entity.WorkoutLogEntity
import com.slatehabit.app.data.local.entity.WorkoutMode
import com.slatehabit.app.data.local.entity.WorkoutMoveEntity
import com.slatehabit.app.data.local.entity.WorkoutPlanEntity
import com.slatehabit.app.data.preferences.ThemePreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class BackupManager(
    private val appContext: Context,
    private val habitDao: HabitDao,
    private val workoutDao: WorkoutDao,
    private val themeRepository: ThemePreferencesRepository
) {
    suspend fun exportToUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject().apply {
                put("schemaVersion", 6)
                put("exportedAt", System.currentTimeMillis())

                put("categories", JSONArray().apply {
                    habitDao.getCategoriesOnce().forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("name", c.name)
                            put("colorHex", c.colorHex)
                        })
                    }
                })

                put("habitTemplates", JSONArray().apply {
                    habitDao.getAllTemplatesOnce().forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("title", t.title)
                            put("categoryId", t.categoryId)
                            put("listType", t.listType.name)
                            put("dayOfWeek", t.dayOfWeek)
                            put("sortOrder", t.sortOrder)
                            put("isActive", t.isActive)
                        })
                    }
                })

                put("dailyLogs", JSONArray().apply {
                    habitDao.getAllLogsOnce().forEach { l ->
                        put(JSONObject().apply {
                            put("id", l.id)
                            put("dateIso", l.dateIso)
                            put("templateId", l.templateId)
                            put("titleSnapshot", l.titleSnapshot)
                            put("categoryIdSnapshot", l.categoryIdSnapshot)
                            put("listTypeSnapshot", l.listTypeSnapshot.name)
                            put("isCompleted", l.isCompleted)
                            put("completedAt", l.completedAt ?: JSONObject.NULL)
                        })
                    }
                })

                put("dayStatuses", JSONArray().apply {
                    habitDao.getAllDayStatusesOnce().forEach { s ->
                        put(JSONObject().apply {
                            put("dateIso", s.dateIso)
                            put("celebrated", s.celebrated)
                            put("isRecovery", s.isRecovery)
                            put("mobilityDone", s.mobilityDone)
                            put("walkDone", s.walkDone)
                            put("stretchDone", s.stretchDone)
                            put("mealsLogged", s.mealsLogged)
                            put("proteinGramsLogged", s.proteinGramsLogged)
                        })
                    }
                })

                put("workoutPlans", JSONArray().apply {
                    workoutDao.getAllPlansOnce().forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("name", p.name)
                            put("dayOfWeek", p.dayOfWeek)
                            put("isRestDay", p.isRestDay)
                            put("repStepOffset", p.repStepOffset)
                            put("setStepOffset", p.setStepOffset)
                        })
                    }
                })

                put("workoutMoves", JSONArray().apply {
                    workoutDao.getAllMovesOnce().forEach { m ->
                        put(JSONObject().apply {
                            put("id", m.id)
                            put("planId", m.planId)
                            put("name", m.name)
                            put("mode", m.mode.name)
                            put("targetSets", m.targetSets)
                            put("targetValue", m.targetValue)
                            put("restSeconds", m.restSeconds)
                            put("weightLabel", m.weightLabel)
                            put("sortOrder", m.sortOrder)
                            put("blockType", m.blockType)
                        })
                    }
                })

                put("workoutLogs", JSONArray().apply {
                    workoutDao.getAllWorkoutLogsOnce().forEach { w ->
                        put(JSONObject().apply {
                            put("id", w.id)
                            put("dateIso", w.dateIso)
                            put("planNameSnapshot", w.planNameSnapshot)
                            put("moveNameSnapshot", w.moveNameSnapshot)
                            put("setNumber", w.setNumber)
                            put("achievedValue", w.achievedValue)
                            put("weightLabel", w.weightLabel)
                            put("completedAt", w.completedAt)
                            put("effortTag", w.effortTag)
                        })
                    }
                })

                val weightTenths = themeRepository.bodyWeightTenthsFlow.first()
                val ramp = themeRepository.volumeRampPhaseFlow.first()
                val gear = themeRepository.ownedGearFlow.first()
                val soundMode = themeRepository.soundModeFlow.first()
                put("weightLogs", JSONArray().apply {
                    habitDao.getAllWeightLogsOnce().forEach { wl ->
                        put(JSONObject().apply {
                            put("dateIso", wl.dateIso)
                            put("weightTenths", wl.weightTenths)
                            put("loggedAt", wl.loggedAt)
                        })
                    }
                })

                put("preferences", JSONObject().apply {
                    put("weightTenths", weightTenths)
                    put("volumeRampPhase", ramp.key)
                    put("soundMode", soundMode.key)
                    put("ownedGear", JSONArray(gear.toList()))
                })
            }

            appContext.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: error("Output stream unavailable")

            "Export Complete"
        }
    }

    suspend fun importFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val rawText = appContext.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Input stream unavailable")

            val root = JSONObject(rawText)
            val version = root.optInt("schemaVersion", -1)
            require(version in 1..10) { "Invalid backup schema" }
            require(root.has("categories") && root.has("workoutPlans")) { "Missing required tables" }

            val categories = mutableListOf<CategoryEntity>()
            val catArr = root.getJSONArray("categories")
            for (i in 0 until catArr.length()) {
                val o = catArr.getJSONObject(i)
                categories.add(CategoryEntity(o.getLong("id"), o.getString("name"), o.getLong("colorHex")))
            }
            if (categories.isNotEmpty()) habitDao.insertCategories(categories)

            val templates = mutableListOf<HabitTemplateEntity>()
            val tmplArr = root.optJSONArray("habitTemplates") ?: JSONArray()
            for (i in 0 until tmplArr.length()) {
                val o = tmplArr.getJSONObject(i)
                templates.add(
                    HabitTemplateEntity(
                        id = o.getLong("id"),
                        title = o.getString("title"),
                        categoryId = o.getLong("categoryId"),
                        listType = runCatching { HabitListType.valueOf(o.getString("listType")) }.getOrDefault(HabitListType.DAILY),
                        dayOfWeek = o.getInt("dayOfWeek"),
                        sortOrder = o.getInt("sortOrder"),
                        isActive = o.optBoolean("isActive", true)
                    )
                )
            }
            if (templates.isNotEmpty()) habitDao.insertTemplates(templates)

            val dailyLogs = mutableListOf<DailyLogEntity>()
            val logArr = root.optJSONArray("dailyLogs") ?: JSONArray()
            for (i in 0 until logArr.length()) {
                val o = logArr.getJSONObject(i)
                dailyLogs.add(
                    DailyLogEntity(
                        id = o.getLong("id"),
                        dateIso = o.getString("dateIso"),
                        templateId = o.getLong("templateId"),
                        titleSnapshot = o.getString("titleSnapshot"),
                        categoryIdSnapshot = o.getLong("categoryIdSnapshot"),
                        listTypeSnapshot = runCatching { HabitListType.valueOf(o.getString("listTypeSnapshot")) }.getOrDefault(HabitListType.DAILY),
                        isCompleted = o.optBoolean("isCompleted", false),
                        completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt")
                    )
                )
            }
            if (dailyLogs.isNotEmpty()) habitDao.insertDailyLogsReplace(dailyLogs)

            val statuses = mutableListOf<DayStatusEntity>()
            val statusArr = root.optJSONArray("dayStatuses") ?: JSONArray()
            for (i in 0 until statusArr.length()) {
                val o = statusArr.getJSONObject(i)
                statuses.add(
                    DayStatusEntity(
                        dateIso = o.getString("dateIso"),
                        celebrated = o.optBoolean("celebrated", false),
                        isRecovery = o.optBoolean("isRecovery", false),
                        mobilityDone = o.optBoolean("mobilityDone", false),
                        walkDone = o.optBoolean("walkDone", false),
                        stretchDone = o.optBoolean("stretchDone", false),
                        mealsLogged = o.optInt("mealsLogged", 0),
                        proteinGramsLogged = o.optInt("proteinGramsLogged", 0)
                    )
                )
            }
            if (statuses.isNotEmpty()) habitDao.insertDayStatuses(statuses)

            val plans = mutableListOf<WorkoutPlanEntity>()
            val planArr = root.getJSONArray("workoutPlans")
            for (i in 0 until planArr.length()) {
                val o = planArr.getJSONObject(i)
                plans.add(
                    WorkoutPlanEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        dayOfWeek = o.getInt("dayOfWeek"),
                        isRestDay = o.optBoolean("isRestDay", false),
                        repStepOffset = o.optInt("repStepOffset", 0),
                        setStepOffset = o.optInt("setStepOffset", 0)
                    )
                )
            }
            if (plans.isNotEmpty()) workoutDao.insertPlans(plans)

            val moves = mutableListOf<WorkoutMoveEntity>()
            val moveArr = root.optJSONArray("workoutMoves") ?: JSONArray()
            for (i in 0 until moveArr.length()) {
                val o = moveArr.getJSONObject(i)
                moves.add(
                    WorkoutMoveEntity(
                        id = o.getLong("id"),
                        planId = o.getLong("planId"),
                        name = o.getString("name"),
                        mode = runCatching { WorkoutMode.valueOf(o.getString("mode")) }.getOrDefault(WorkoutMode.REPS),
                        targetSets = o.getInt("targetSets"),
                        targetValue = o.getInt("targetValue"),
                        restSeconds = o.optInt("restSeconds", 60),
                        weightLabel = o.optString("weightLabel", "BW"),
                        sortOrder = o.optInt("sortOrder", 0),
                        blockType = o.optString("blockType", "MAIN")
                    )
                )
            }
            if (moves.isNotEmpty()) workoutDao.insertMoves(moves)

            val wLogs = mutableListOf<WorkoutLogEntity>()
            val wLogArr = root.optJSONArray("workoutLogs") ?: JSONArray()
            for (i in 0 until wLogArr.length()) {
                val o = wLogArr.getJSONObject(i)
                wLogs.add(
                    WorkoutLogEntity(
                        id = o.getLong("id"),
                        dateIso = o.getString("dateIso"),
                        planNameSnapshot = o.getString("planNameSnapshot"),
                        moveNameSnapshot = o.getString("moveNameSnapshot"),
                        setNumber = o.getInt("setNumber"),
                        achievedValue = o.getInt("achievedValue"),
                        weightLabel = o.optString("weightLabel", "BW"),
                        completedAt = o.optLong("completedAt", System.currentTimeMillis()),
                        effortTag = o.optString("effortTag", "")
                    )
                )
            }
            if (wLogs.isNotEmpty()) workoutDao.insertWorkoutLogs(wLogs)

            val weightLogs = mutableListOf<WeightLogEntity>()
            val weightArr = root.optJSONArray("weightLogs") ?: JSONArray()
            for (i in 0 until weightArr.length()) {
                val o = weightArr.getJSONObject(i)
                weightLogs.add(
                    WeightLogEntity(
                        dateIso = o.getString("dateIso"),
                        weightTenths = o.optInt("weightTenths", 1800),
                        loggedAt = o.optLong("loggedAt", System.currentTimeMillis())
                    )
                )
            }
            if (weightLogs.isNotEmpty()) habitDao.insertWeightLogs(weightLogs)

            root.optJSONObject("preferences")?.let { pref ->
                val wt = if (pref.has("weightTenths")) {
                    pref.optInt("weightTenths", 1800)
                } else {
                    pref.optInt("weightLbs", 180) * 10
                }
                themeRepository.updateBodyWeightTenths(wt)
                themeRepository.setVolumeRampPhase(
                    VolumeRampPhase.fromKey(pref.optString("volumeRampPhase", "FULL"))
                )
                themeRepository.setWorkoutSoundMode(
                    SoundMode.fromKey(pref.optString("soundMode", "SOUND"))
                )
            }

            "Import Complete"
        }
    }
}
