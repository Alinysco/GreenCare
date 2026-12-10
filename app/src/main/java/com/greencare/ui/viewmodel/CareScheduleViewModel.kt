package com.greencare.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.greencare.data.local.room.entity.CareScheduleEntity
import com.greencare.data.local.room.entity.CareScheduleWithPlant
import com.greencare.data.local.room.entity.PlantEntity
import com.greencare.data.repository.PersonalPlantRepository
import com.greencare.util.ReminderScheduler
import com.greencare.util.VibrationHelper
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CareScheduleViewModel(
    application: Application,
    private val repository: PersonalPlantRepository
) : AndroidViewModel(application) {

    val plants: StateFlow<List<PlantEntity>> = repository.allPlants
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val schedules: StateFlow<List<CareScheduleWithPlant>> = repository.allSchedules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveSchedule(
        id: Long = 0L,
        plantId: Long,
        plantName: String,
        taskType: String,
        title: String,
        scheduledDate: Long,
        frequencyDays: Int,
        notes: String,
        reminderEnabled: Boolean
    ) {
        viewModelScope.launch {
            val savedId = repository.saveSchedule(
                CareScheduleEntity(
                    id = id,
                    plantId = plantId,
                    taskType = taskType,
                    title = title,
                    scheduledDate = scheduledDate,
                    frequencyDays = frequencyDays,
                    notes = notes,
                    reminderEnabled = reminderEnabled
                )
            )
            if (reminderEnabled) {
                ReminderScheduler.scheduleReminderForTask(
                    context = getApplication(),
                    scheduleId = savedId,
                    plantName = plantName,
                    taskTitle = title,
                    taskType = taskType,
                    scheduledDateMillis = scheduledDate
                )
            } else {
                ReminderScheduler.cancelReminder(getApplication(), savedId)
            }
        }
    }

    fun toggleComplete(item: CareScheduleWithPlant) {
        viewModelScope.launch {
            repository.toggleScheduleCompletion(item)
            VibrationHelper.triggerLightConfirmVibration(getApplication())
        }
    }

    fun deleteSchedule(id: Long) {
        viewModelScope.launch {
            ReminderScheduler.cancelReminder(getApplication(), id)
            repository.deleteScheduleById(id)
        }
    }

    fun triggerImmediateReminderTest(plantName: String, taskTitle: String): Boolean {
        return ReminderScheduler.triggerImmediateTestReminder(
            context = getApplication(),
            plantName = plantName,
            taskTitle = taskTitle
        )
    }
}
