package com.sportsapp.catalog.dto

import com.sportsapp.catalog.StatAggregation
import com.sportsapp.catalog.StatDataType

data class StatDefinitionDto(
    val code: String,
    val label: String,
    val dataType: StatDataType,
    val aggregation: StatAggregation,
    val higherIsBetter: Boolean,
    val isRankable: Boolean,
)

data class SportDto(
    val code: String,
    val name: String,
    val requiresTeam: Boolean,
    val defaultSquadSize: Short?,
)

data class AgeCategoryDto(
    val code: String,
    val label: String,
    val minAge: Short?,
    val maxAge: Short?,
)
