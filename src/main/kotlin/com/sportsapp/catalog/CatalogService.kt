package com.sportsapp.catalog

import com.sportsapp.catalog.dto.StatDefinitionDto
import com.sportsapp.common.Errors
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CatalogService(
    private val sports: SportRepository,
    private val statDefinitions: StatDefinitionRepository,
) {

    @Transactional(readOnly = true)
    fun statDefinitionsForSport(sportCode: String): List<StatDefinitionDto> {
        val sport = sports.findByCodeAndIsActiveTrue(sportCode)
            ?: throw Errors.unprocessable("UNKNOWN_SPORT", "Esporte invalido ou indisponivel.")

        return statDefinitions.findBySportIdOrderBySortOrder(sport.id!!).map {
            StatDefinitionDto(
                code = it.code, label = it.label, dataType = it.dataType,
                aggregation = it.aggregation, higherIsBetter = it.higherIsBetter, isRankable = it.isRankable,
            )
        }
    }
}
