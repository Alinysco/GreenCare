package com.greencare.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.greencare.data.model.BotanicalSpecies
import com.greencare.data.repository.BotanicalRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BotanicalSearchUiState(
    val query: String = "",
    val selectedCategory: String = "Toutes",
    val results: List<BotanicalSpecies> = emptyList(),
    val dataSource: String = "Encyclopédie botanique",
    val apiNote: String? = null,
    val isLoading: Boolean = false,
    val selectedSpecies: BotanicalSpecies? = null
)

class BotanicalSearchViewModel(
    private val botanicalRepository: BotanicalRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BotanicalSearchUiState())
    val uiState: StateFlow<BotanicalSearchUiState> = _uiState.asStateFlow()

    init {
        searchNow()
    }

    fun updateQuery(newQuery: String) {
        _uiState.value = _uiState.value.copy(query = newQuery)
    }

    fun selectCategory(category: String) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
        searchNow()
    }

    fun searchNow() {
        val q = _uiState.value.query
        val cat = _uiState.value.selectedCategory
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            val res = botanicalRepository.searchSpecies(q, cat)
            _uiState.value = _uiState.value.copy(
                results = res.items,
                dataSource = res.dataSource,
                apiNote = res.apiNote,
                isLoading = false
            )
        }
    }

    fun openSpeciesDetail(species: BotanicalSpecies) {
        _uiState.value = _uiState.value.copy(selectedSpecies = species)
        viewModelScope.launch {
            val enriched = botanicalRepository.enrichSpeciesDetails(species)
            _uiState.value = _uiState.value.copy(selectedSpecies = enriched)
        }
    }

    fun dismissSpeciesDetail() {
        _uiState.value = _uiState.value.copy(selectedSpecies = null)
    }
}
