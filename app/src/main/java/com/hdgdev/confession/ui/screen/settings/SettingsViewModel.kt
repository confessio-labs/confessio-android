package com.hdgdev.confession.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hdgdev.confession.data.cache.ChurchCache
import com.hdgdev.confession.data.cache.ChurchDetailsCache
import com.hdgdev.confession.data.cache.MemoryChurchCache
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val churchCache: ChurchCache,
    private val churchDetailsCache: ChurchDetailsCache,
    private val memoryChurchCache: MemoryChurchCache
) : ViewModel() {

    fun performHardReset() {
        viewModelScope.launch {
            churchCache.clear()
            churchDetailsCache.clear()
            memoryChurchCache.clear()
        }
    }
}