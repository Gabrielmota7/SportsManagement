package com.sportsapp.stats.dto

import jakarta.validation.Valid
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull
import java.math.BigDecimal
import java.util.UUID

data class SetMatchStatsRequest(
    @field:NotEmpty @field:Valid val entries: List<MatchStatEntry>,
)

data class MatchStatEntry(
    @field:NotNull val userId: UUID,
    @field:NotBlank val statCode: String,
    @field:NotNull @field:DecimalMin("0") val value: BigDecimal,
)

data class MatchPlayerStatDto(
    val userId: UUID,
    val displayName: String,
    val teamId: UUID,
    val statCode: String,
    val statLabel: String,
    val value: BigDecimal,
)

data class LeaderboardEntryDto(
    val userId: UUID,
    val displayName: String,
    val teamId: UUID,
    val teamName: String,
    val value: BigDecimal,
)

data class StatLeaderboardDto(
    val statCode: String,
    val statLabel: String,
    val higherIsBetter: Boolean,
    val entries: List<LeaderboardEntryDto>,
)
