package com.greencare.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.greencare.data.local.room.entity.PlantEntity
import com.greencare.data.local.room.entity.PlantProblemEntity
import com.greencare.data.local.room.entity.PlantProblemWithPlant
import com.greencare.data.model.DiagnosticAdvisor
import com.greencare.data.model.DiagnosticSuggestion
import com.greencare.data.repository.PersonalPlantRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProblemViewModel(
    private val repository: PersonalPlantRepository
) : ViewModel() {

    val plants: StateFlow<List<PlantEntity>> = repository.allPlants
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val problems: StateFlow<List<PlantProblemWithPlant>> = repository.allProblems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun analyzeSymptoms(category: String, symptoms: String, speciesHint: String = ""): DiagnosticSuggestion =
        DiagnosticAdvisor.analyzeSymptoms(category, symptoms, speciesHint)

    fun saveProblem(
        plantId: Long,
        category: String,
        title: String,
        symptoms: String,
        severity: String,
        correctiveActions: String,
        speciesHint: String = ""
    ) {
        val suggestion = DiagnosticAdvisor.analyzeSymptoms(category, symptoms, speciesHint)
        val initialStatus = if (correctiveActions.isNotBlank()) "EN_TRAITEMENT" else "ACTIF"
        viewModelScope.launch {
            repository.saveProblem(
                PlantProblemEntity(
                    plantId = plantId,
                    category = category,
                    title = title,
                    symptoms = symptoms,
                    severity = severity,
                    recommendedAdvice = suggestion.formatAdviceText(),
                    correctiveActions = correctiveActions,
                    status = initialStatus
                )
            )
        }
    }

    fun updateProblemActionsAndStatus(problemId: Long, correctiveActions: String, newStatus: String) {
        viewModelScope.launch {
            repository.updateProblemActionsAndStatus(problemId, correctiveActions, newStatus)
        }
    }

    fun deleteProblem(id: Long) {
        viewModelScope.launch {
            repository.deleteProblemById(id)
        }
    }
}
