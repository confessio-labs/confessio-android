package com.hdgdev.confession.domain.usecase

import com.hdgdev.confession.domain.model.ChurchDetails
import com.hdgdev.confession.domain.model.ChurchDetailsResult
import com.hdgdev.confession.domain.repository.ChurchRepository
import java.util.UUID
import javax.inject.Inject

class GetChurchDetailsUseCase @Inject constructor(
    private val repository: ChurchRepository
) {
    suspend operator fun invoke(churchId: UUID): ChurchDetails {
        return repository.getChurchDetails(churchId)
    }

    suspend fun getResult(churchId: UUID): ChurchDetailsResult {
        return repository.getChurchDetailsResult(churchId)
    }
}