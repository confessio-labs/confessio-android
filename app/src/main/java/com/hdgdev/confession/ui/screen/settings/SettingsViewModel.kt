package com.hdgdev.confession.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hdgdev.confession.domain.usecase.ClearLocalDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ResetState {
    object Idle : ResetState
    object Running : ResetState
    object Success : ResetState
    data class Error(val message: String) : ResetState
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val clearLocalDataUseCase: ClearLocalDataUseCase
) : ViewModel() {

    private val _resetState = MutableStateFlow<ResetState>(ResetState.Idle)
    val resetState: StateFlow<ResetState> = _resetState.asStateFlow()

    fun performHardReset() {
        viewModelScope.launch {
            _resetState.value = ResetState.Running
            try {
                clearLocalDataUseCase()
                _resetState.value = ResetState.Success
            } catch (e: Exception) {
                _resetState.value = ResetState.Error(e.message ?: "Erreur lors de la réinitialisation")
            }
        }
    }
}