package com.greencare.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.greencare.data.local.room.entity.ObservationEntity
import com.greencare.data.local.room.entity.ObservationWithPlant
import com.greencare.data.local.room.entity.PlantEntity
import com.greencare.data.local.sqlite.LegacyObservationRecord
import com.greencare.data.model.GalleryPhotoItem
import com.greencare.data.repository.PersonalPlantRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ComparisonSelection(
    val first: GalleryPhotoItem? = null,
    val second: GalleryPhotoItem? = null
)

class ObservationViewModel(
    private val repository: PersonalPlantRepository
) : ViewModel() {

    val plants: StateFlow<List<PlantEntity>> = repository.allPlants
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val observations: StateFlow<List<ObservationWithPlant>> = repository.allObservations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val legacyRecords: StateFlow<List<LegacyObservationRecord>> = repository.legacyRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _comparison = MutableStateFlow(ComparisonSelection())
    val comparison: StateFlow<ComparisonSelection> = _comparison.asStateFlow()

    private val _selectedTabIndex = MutableStateFlow(0)
    val selectedTabIndex: StateFlow<Int> = _selectedTabIndex.asStateFlow()

    init {
        viewModelScope.launch {
            repository.refreshLegacyObservations()
        }
    }

    fun selectTab(index: Int) {
        _selectedTabIndex.value = index
    }

    /**
     * Flux combiné des photographies d'une plante (photo principale + observations Room + archives SQLite),
     * consommé notamment par le Fragment `PlantGalleryFragment`.
     */
    fun observeGalleryPhotos(plantId: Long): Flow<List<GalleryPhotoItem>> {
        return combine(
            repository.allPlants,
            repository.allObservations,
            repository.legacyRecords
        ) { plantList, obsList, legacyList ->
            val items = mutableListOf<GalleryPhotoItem>()

            val filteredObservations = if (plantId <= 0L) obsList else obsList.filter { it.plantId == plantId }
            filteredObservations
                .filter { !it.photoUri.isNullOrBlank() }
                .forEach { obs ->
                    items += GalleryPhotoItem(
                        key = "obs_${obs.id}",
                        plantId = obs.plantId,
                        plantName = obs.plantName,
                        photoUri = obs.photoUri!!,
                        dateMillis = obs.observationDate,
                        heightCm = obs.heightCm,
                        healthLabel = obs.healthState,
                        caption = obs.note,
                        sourceBadge = if (obs.source == "IMPORTE_SQLITE") "Archive importée" else "Suivi photo"
                    )
                }

            val targetPlants = if (plantId <= 0L) plantList else plantList.filter { it.id == plantId }
            targetPlants
                .filter { !it.photoUri.isNullOrBlank() }
                .forEach { p ->
                    val alreadyListed = items.any { it.plantId == p.id && it.photoUri == p.photoUri }
                    if (!alreadyListed) {
                        items += GalleryPhotoItem(
                            key = "plant_${p.id}",
                            plantId = p.id,
                            plantName = p.name,
                            photoUri = p.photoUri!!,
                            dateMillis = p.acquisitionDate,
                            heightCm = null,
                            healthLabel = p.healthStatus,
                            caption = "Photo de référence (${p.species})",
                            sourceBadge = "Photo principale"
                        )
                    }
                }

            if (plantId <= 0L) {
                legacyList.filter { !it.photoUri.isNullOrBlank() }.forEach { leg ->
                    val already = items.any { it.photoUri == leg.photoUri }
                    if (!already) {
                        items += GalleryPhotoItem(
                            key = "legacy_${leg.id}",
                            plantId = -1L,
                            plantName = leg.legacyPlantName,
                            photoUri = leg.photoUri!!,
                            dateMillis = leg.obsTimestamp,
                            heightCm = leg.heightCm,
                            healthLabel = leg.healthLabel,
                            caption = leg.notes,
                            sourceBadge = "Archive historique"
                        )
                    }
                }
            }

            items.sortedByDescending { it.dateMillis }
        }
    }

    fun setComparisonPair(first: GalleryPhotoItem?, second: GalleryPhotoItem?) {
        if (first != null && second != null) {
            val ordered = listOf(first, second).sortedBy { it.dateMillis }
            _comparison.value = ComparisonSelection(first = ordered[0], second = ordered[1])
        } else {
            _comparison.value = ComparisonSelection(first = first, second = second)
        }
    }

    fun addObservation(
        plantId: Long,
        note: String,
        heightCm: Float?,
        healthState: String,
        photoUri: String?,
        observationDate: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            repository.addObservation(
                ObservationEntity(
                    plantId = plantId,
                    observationDate = observationDate,
                    note = note,
                    heightCm = heightCm,
                    healthState = healthState,
                    photoUri = photoUri,
                    source = "MANUEL"
                )
            )
        }
    }

    fun deleteObservation(id: Long) {
        viewModelScope.launch {
            repository.deleteObservationById(id)
        }
    }

    fun importCsvBatch(csvText: String, onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            val count = repository.addCsvImportToSQLite(csvText)
            onComplete(count)
        }
    }

    fun migrateLegacyRecordToRoom(record: LegacyObservationRecord, targetPlantId: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.importLegacyRecordToRoom(record, targetPlantId)
            onDone()
        }
    }

    fun deleteLegacyRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteLegacyObservation(id)
        }
    }
}
