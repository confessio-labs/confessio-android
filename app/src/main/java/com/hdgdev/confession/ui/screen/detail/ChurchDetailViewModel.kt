package com.hdgdev.confession.ui.screen.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hdgdev.confession.domain.model.ChurchDetails
import com.hdgdev.confession.domain.model.DataFreshness
import com.hdgdev.confession.domain.usecase.GetChurchDetailsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ChurchDetailViewModel @Inject constructor(
    private val getChurchDetailsUseCase: GetChurchDetailsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<ChurchDetailUiState>(ChurchDetailUiState.Loading)
    val uiState: StateFlow<ChurchDetailUiState> = _uiState

    private var loadedChurchId: String? = null

    fun loadChurchDetails(churchIdString: String) {
        if (loadedChurchId == churchIdString && _uiState.value is ChurchDetailUiState.Success) {
            return
        }
        loadedChurchId = churchIdString
        viewModelScope.launch {
            _uiState.value = ChurchDetailUiState.Loading
            try {
                val churchId = UUID.fromString(churchIdString)
                val result = getChurchDetailsUseCase.getResult(churchId)
                _uiState.value = ChurchDetailUiState.Success(result.details, result.freshness)
            } catch (e: IllegalArgumentException) {
                _uiState.value = ChurchDetailUiState.Error("Identifiant d'église invalide")
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (e: Exception) {
                _uiState.value = ChurchDetailUiState.Error(e.message ?: "Erreur inconnue")
            }
        }
    }
}

sealed interface ChurchDetailUiState {
    object Loading : ChurchDetailUiState
    data class Success(val details: ChurchDetails, val freshness: DataFreshness = DataFreshness.FRESH) : ChurchDetailUiState
    data class Error(val message: String) : ChurchDetailUiState
}