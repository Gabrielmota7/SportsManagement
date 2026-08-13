package com.sportsapp.profile

import com.sportsapp.auth.UserRepository
import com.sportsapp.auth.domain.ProfileVisibility
import com.sportsapp.auth.domain.effectiveName
import com.sportsapp.catalog.SportRepository
import com.sportsapp.catalog.StatAggregation
import com.sportsapp.catalog.StatDefinitionRepository
import com.sportsapp.championship.ChampionshipAwardRepository
import com.sportsapp.championship.ChampionshipRepository
import com.sportsapp.championship.ChampionshipRosterEntryRepository
import com.sportsapp.championship.dto.ChampionshipAwardDto
import com.sportsapp.common.Errors
import com.sportsapp.profile.dto.AthleteProfileDto
import com.sportsapp.profile.dto.CareerStatDto
import com.sportsapp.stats.MatchPlayerStatRepository
import com.sportsapp.stats.domain.MatchPlayerStat
import com.sportsapp.team.TeamAchievementRepository
import com.sportsapp.team.TeamRepository
import com.sportsapp.team.dto.TeamAchievementDto
import com.sportsapp.voting.MatchRatingSummaryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

/**
 * Ponto de agregacao: le direto de auth/voting/stats/championship/team ao
 * mesmo tempo, sem tentar reusar o Service de ninguem — mesmo raciocinio do
 * NotificationService (leitura de "olha tudo sobre o usuario X", nao uma
 * acao de um ator autorizado dentro de um modulo especifico).
 */
@Service
class ProfileService(
    private val users: UserRepository,
    private val ratingSummaries: MatchRatingSummaryRepository,
    private val playerStats: MatchPlayerStatRepository,
    private val statDefinitions: StatDefinitionRepository,
    private val sports: SportRepository,
    private val awards: ChampionshipAwardRepository,
    private val teamAchievements: TeamAchievementRepository,
    private val championshipRoster: ChampionshipRosterEntryRepository,
    private val championships: ChampionshipRepository,
    private val teams: TeamRepository,
) {

    @Transactional(readOnly = true)
    fun publicProfile(userId: UUID, viewerId: UUID): AthleteProfileDto {
        val user = users.findById(userId).orElseThrow { Errors.notFound("Usuario") }
        if (user.profileVisibility == ProfileVisibility.PRIVATE && viewerId != userId) {
            throw Errors.forbidden("PROFILE_PRIVATE", "Este perfil e privado.")
        }

        return AthleteProfileDto(
            userId = user.id,
            displayName = user.effectiveName,
            photoUrl = user.photoUrl,
            careerAverageRating = ratingSummaries.careerAverageForUser(userId)?.setScale(1, RoundingMode.HALF_UP),
            careerStats = careerStats(userId),
            awards = awardsFor(userId),
            achievements = achievementsFor(userId),
        )
    }

    private fun careerStats(userId: UUID): List<CareerStatDto> {
        val rows = playerStats.findByUserId(userId)
        if (rows.isEmpty()) return emptyList()

        val statDefById = statDefinitions.findAllById(rows.map { it.id.statDefId }.toSet()).associateBy { it.id!! }
        val sportCodeById = sports.findAllById(statDefById.values.map { it.sportId }.toSet()).associateBy { it.id }

        return rows.groupBy { it.id.statDefId }.mapNotNull { (statDefId, values) ->
            val statDef = statDefById[statDefId] ?: return@mapNotNull null
            CareerStatDto(
                sportCode = sportCodeById[statDef.sportId]?.code ?: "UNKNOWN",
                statCode = statDef.code,
                statLabel = statDef.label,
                aggregatedValue = aggregate(values, statDef.aggregation),
            )
        }
    }

    private fun aggregate(values: List<MatchPlayerStat>, aggregation: StatAggregation): BigDecimal {
        val nums = values.map { it.value }
        return when (aggregation) {
            StatAggregation.SUM -> nums.fold(BigDecimal.ZERO, BigDecimal::add)
            StatAggregation.MAX -> nums.maxOrNull() ?: BigDecimal.ZERO
            StatAggregation.AVG -> nums.fold(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal(nums.size), 2, RoundingMode.HALF_UP)
        }
    }

    private fun awardsFor(userId: UUID): List<ChampionshipAwardDto> {
        val rows = awards.findByWinnerUserId(userId)
        val teamById = teams.findAllById(rows.map { it.winnerTeamId }).associateBy { it.id }
        val statDefById = statDefinitions.findAllById(rows.mapNotNull { it.statDefId }.toSet()).associateBy { it.id }
        val displayName = users.findById(userId).map { it.effectiveName }.orElse("Atleta")

        return rows.map { a ->
            ChampionshipAwardDto(
                id = a.id,
                title = a.title,
                statCode = a.statDefId?.let { statDefById[it]?.code },
                winnerUserId = a.winnerUserId,
                winnerDisplayName = displayName,
                winnerTeamId = a.winnerTeamId,
                winnerTeamName = teamById[a.winnerTeamId]?.name ?: "Equipe",
                createdAt = a.createdAt,
            )
        }
    }

    private fun achievementsFor(userId: UUID): List<TeamAchievementDto> {
        val rosterEntries = championshipRoster.findByUserId(userId).distinctBy { it.championshipId to it.teamId }
        val rows = rosterEntries.mapNotNull { teamAchievements.findByChampionshipIdAndTeamId(it.championshipId, it.teamId) }
        val championshipById = championships.findAllById(rows.map { it.championshipId }).associateBy { it.id }

        return rows.map {
            TeamAchievementDto(
                championshipId = it.championshipId,
                championshipName = championshipById[it.championshipId]?.name ?: "Campeonato",
                placement = it.placement.toInt(),
                createdAt = it.createdAt,
            )
        }
    }
}
