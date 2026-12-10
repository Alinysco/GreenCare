package com.greencare.data.repository

import com.greencare.data.local.room.dao.CareScheduleDao
import com.greencare.data.local.room.dao.ObservationDao
import com.greencare.data.local.room.dao.PlantDao
import com.greencare.data.local.room.dao.PlantProblemDao
import com.greencare.data.local.room.entity.CareScheduleEntity
import com.greencare.data.local.room.entity.CareScheduleWithPlant
import com.greencare.data.local.room.entity.ObservationEntity
import com.greencare.data.local.room.entity.ObservationWithPlant
import com.greencare.data.local.room.entity.PlantEntity
import com.greencare.data.local.room.entity.PlantProblemEntity
import com.greencare.data.local.room.entity.PlantProblemWithPlant
import com.greencare.data.local.room.entity.PlantWithDetails
import com.greencare.data.local.sqlite.LegacyCsvParser
import com.greencare.data.local.sqlite.LegacyObservationDbHelper
import com.greencare.data.local.sqlite.LegacyObservationRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.Calendar

object CareScheduleLogic {
    private const val DAY_MS = 86_400_000L

    fun startOfDayMillis(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun isOverdue(scheduleDate: Long, isCompleted: Boolean, now: Long = System.currentTimeMillis()): Boolean {
        if (isCompleted) return false
        return startOfDayMillis(scheduleDate) < startOfDayMillis(now)
    }

    fun isDueToday(scheduleDate: Long, isCompleted: Boolean, now: Long = System.currentTimeMillis()): Boolean {
        if (isCompleted) return false
        return startOfDayMillis(scheduleDate) == startOfDayMillis(now)
    }

    fun computeNextOccurrence(baseDate: Long, frequencyDays: Int): Long {
        val safeDays = frequencyDays.coerceAtLeast(1)
        return baseDate + safeDays * DAY_MS
    }
}

/**
 * Référentiel unique pour les données personnelles stockées localement
 * (Room + SQLiteOpenHelper), strictement séparé des données botaniques distantes (MVVM).
 */
class PersonalPlantRepository(
    private val plantDao: PlantDao,
    private val careScheduleDao: CareScheduleDao,
    private val observationDao: ObservationDao,
    private val plantProblemDao: PlantProblemDao,
    private val legacyDbHelper: LegacyObservationDbHelper
) {
    private val _legacyRecords = MutableStateFlow<List<LegacyObservationRecord>>(emptyList())
    val legacyRecords: Flow<List<LegacyObservationRecord>> = _legacyRecords.asStateFlow()

    val allPlants: Flow<List<PlantEntity>> = plantDao.observeAllPlants()
    val allSchedules: Flow<List<CareScheduleWithPlant>> = careScheduleDao.observeAllSchedulesWithPlant()
    val allObservations: Flow<List<ObservationWithPlant>> = observationDao.observeAllObservationsWithPlant()
    val allProblems: Flow<List<PlantProblemWithPlant>> = plantProblemDao.observeAllProblemsWithPlant()

    fun observePlantDetails(plantId: Long): Flow<PlantWithDetails?> =
        plantDao.observePlantWithDetails(plantId)

    fun observeObservationsForPlant(plantId: Long): Flow<List<ObservationWithPlant>> =
        observationDao.observeObservationsWithPlantByPlantId(plantId)

    suspend fun getPlantById(id: Long): PlantEntity? = plantDao.getPlantById(id)

    suspend fun savePlant(plant: PlantEntity): Long {
        return if (plant.id == 0L) {
            plantDao.insertPlant(plant)
        } else {
            plantDao.updatePlant(plant)
            plant.id
        }
    }

    suspend fun deletePlant(plant: PlantEntity) {
        plantDao.deletePlant(plant)
    }

    suspend fun deletePlantById(plantId: Long) {
        plantDao.deletePlantById(plantId)
    }

    // --- Entretien (F3) ---
    suspend fun saveSchedule(schedule: CareScheduleEntity): Long {
        return if (schedule.id == 0L) {
            careScheduleDao.insertSchedule(schedule)
        } else {
            careScheduleDao.updateSchedule(schedule)
            schedule.id
        }
    }

    suspend fun deleteScheduleById(id: Long) {
        careScheduleDao.deleteScheduleById(id)
    }

    suspend fun toggleScheduleCompletion(item: CareScheduleWithPlant) {
        val current = careScheduleDao.getScheduleById(item.id) ?: return
        val newCompleted = !current.isCompleted
        val now = System.currentTimeMillis()
        careScheduleDao.updateSchedule(
            current.copy(
                isCompleted = newCompleted,
                completedAt = if (newCompleted) now else null
            )
        )
        // Si tâche récurrente nouvellement terminée, planifier automatiquement la prochaine occurrence
        if (newCompleted && current.frequencyDays > 0) {
            val nextDate = CareScheduleLogic.computeNextOccurrence(
                maxOf(now, current.scheduledDate),
                current.frequencyDays
            )
            careScheduleDao.insertSchedule(
                current.copy(
                    id = 0L,
                    scheduledDate = nextDate,
                    isCompleted = false,
                    completedAt = null
                )
            )
        }
    }

    // --- Observations (F4) ---
    suspend fun addObservation(observation: ObservationEntity): Long {
        return observationDao.insertObservation(observation)
    }

    suspend fun deleteObservationById(id: Long) {
        observationDao.deleteObservationById(id)
    }

    // --- SQLiteOpenHelper (Contrainte #3) ---
    suspend fun refreshLegacyObservations() = withContext(Dispatchers.IO) {
        _legacyRecords.value = legacyDbHelper.getAllLegacyObservations()
    }

    suspend fun addCsvImportToSQLite(csvText: String): Int = withContext(Dispatchers.IO) {
        val count = legacyDbHelper.importCsvLines(csvText)
        _legacyRecords.value = legacyDbHelper.getAllLegacyObservations()
        count
    }

    suspend fun deleteLegacyObservation(id: Long) = withContext(Dispatchers.IO) {
        legacyDbHelper.deleteLegacyObservation(id)
        _legacyRecords.value = legacyDbHelper.getAllLegacyObservations()
    }

    suspend fun importLegacyRecordToRoom(record: LegacyObservationRecord, targetPlantId: Long) {
        observationDao.insertObservation(
            ObservationEntity(
                plantId = targetPlantId,
                observationDate = record.obsTimestamp,
                note = "[Archive - ${record.legacyPlantName}] ${record.notes}",
                heightCm = record.heightCm,
                healthState = LegacyCsvParser.normalizeHealthLabel(record.healthLabel),
                photoUri = record.photoUri,
                source = "IMPORTE_SQLITE"
            )
        )
        withContext(Dispatchers.IO) {
            legacyDbHelper.markAsImported(record.id)
            _legacyRecords.value = legacyDbHelper.getAllLegacyObservations()
        }
    }

    // --- Problèmes & Actions correctives (F6) ---
    suspend fun saveProblem(problem: PlantProblemEntity): Long {
        return if (problem.id == 0L) {
            plantProblemDao.insertProblem(problem)
        } else {
            plantProblemDao.updateProblem(problem)
            problem.id
        }
    }

    suspend fun updateProblemActionsAndStatus(
        problemId: Long,
        correctiveActions: String,
        newStatus: String
    ) {
        val existing = plantProblemDao.getProblemById(problemId) ?: return
        plantProblemDao.updateProblem(
            existing.copy(
                correctiveActions = correctiveActions,
                status = newStatus,
                resolvedDate = if (newStatus == "RESOLU") System.currentTimeMillis() else null
            )
        )
    }

    suspend fun deleteProblemById(id: Long) {
        plantProblemDao.deleteProblemById(id)
    }
}
