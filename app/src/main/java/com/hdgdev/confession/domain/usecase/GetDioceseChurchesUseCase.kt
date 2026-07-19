package com.hdgdev.confession.domain.usecase

import com.hdgdev.confession.domain.model.Church
import com.hdgdev.confession.domain.repository.ChurchRepository
import java.util.UUID
import javax.inject.Inject

class GetDioceseChurchesUseCase @Inject constructor(
    private val repository: ChurchRepository
) {
    suspend operator fun invoke(
        dioceseId: UUID,
        dateFilter: String? = null,
        hourMin: Int = 0,
        hourMax: Int = 1439
    ): List<Church> {
        return repository.searchChurchesByDiocese(
            dioceseId = dioceseId,
            dateFilter = dateFilter,
            hourMin = hourMin,
            hourMax = hourMax
        )
    }
}
