package com.hdgdev.confession.domain.usecase

import com.hdgdev.confession.domain.model.ChurchDetails
import com.hdgdev.confession.domain.repository.ChurchRepository
import java.util.UUID
import javax.inject.Inject

class GetChurchDetailsUseCase @Inject constructor(
    private val repository: ChurchRepository
) {
    suspend operator fun invoke(churchId: UUID): ChurchDetails {
        return repository.getChurchDetails(churchId)
    }
}