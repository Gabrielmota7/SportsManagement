package com.sportsapp.catalog

import com.sportsapp.catalog.dto.AgeCategoryDto
import com.sportsapp.catalog.dto.SportDto
import com.sportsapp.catalog.dto.StatDefinitionDto
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1")
class CatalogController(private val catalogService: CatalogService) {

    /** GET /api/v1/sports/{sportCode}/stat-definitions — pra UI saber quais campos mostrar ao registrar estatistica. */
    @GetMapping("/sports/{sportCode}/stat-definitions")
    fun statDefinitions(@PathVariable sportCode: String): List<StatDefinitionDto> =
        catalogService.statDefinitionsForSport(sportCode)

    /** GET /api/v1/sports — alimenta o picker de esporte ao criar time. */
    @GetMapping("/sports")
    fun sports(): List<SportDto> = catalogService.listSports()

    /** GET /api/v1/age-categories — alimenta o picker de categoria ao criar time. */
    @GetMapping("/age-categories")
    fun ageCategories(): List<AgeCategoryDto> = catalogService.listAgeCategories()
}
