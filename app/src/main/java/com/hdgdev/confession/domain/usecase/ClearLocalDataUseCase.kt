package com.hdgdev.confession.domain.usecase

import com.hdgdev.confession.domain.repository.ChurchRepository
import javax.inject.Inject

class ClearLocalDataUseCase @Inject constructor(
    private val repository: ChurchRepository
) {
    suspend operator fun invoke() {
        repository.clearLocalCache()
    }
}
