package com.sportsapp.profile.dto

import com.sportsapp.championship.dto.ChampionshipAwardDto
import com.sportsapp.team.dto.TeamAchievementDto
import java.math.BigDecimal
import java.util.UUID

data class CareerStatDto(
    val sportCode: String,
    val statCode: String,
    val statLabel: String,
    val aggregatedValue: BigDecimal,
)

data class AthleteProfileDto(
    val userId: UUID,
    val displayName: String,
    val photoUrl: String?,
    val careerAverageRating: BigDecimal?,
    val careerStats: List<CareerStatDto>,
    val awards: List<ChampionshipAwardDto>,
    val achievements: List<TeamAchievementDto>,
)
