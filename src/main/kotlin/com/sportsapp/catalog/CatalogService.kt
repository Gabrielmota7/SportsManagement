package com.sportsapp.catalog

import com.sportsapp.catalog.dto.AgeCategoryDto
import com.sportsapp.catalog.dto.SportDto
import com.sportsapp.catalog.dto.StatDefinitionDto
import com.sportsapp.common.Errors
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CatalogService(
    private val sports: SportRepository,
    private val ageCategories: AgeCategoryRepository,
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

    /** GET /sports — alimenta o picker de esporte na criacao de time. */
    @Transactional(readOnly = true)
    fun listSports(): List<SportDto> =
        sports.findByIsActiveTrueOrderByName().map {
            SportDto(code = it.code, name = it.name, requiresTeam = it.requiresTeam, defaultSquadSize = it.defaultSquadSize)
        }

    /** GET /age-categories — alimenta o picker de categoria na criacao de time. */
    @Transactional(readOnly = true)
    fun listAgeCategories(): List<AgeCategoryDto> =
        ageCategories.findByIsActiveTrueOrderByLabel().map {
            AgeCategoryDto(code = it.code, label = it.label, minAge = it.minAge, maxAge = it.maxAge)
        }
}
