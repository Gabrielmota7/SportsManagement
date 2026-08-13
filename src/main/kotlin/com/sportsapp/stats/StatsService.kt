package com.sportsapp.stats

import com.sportsapp.auth.UserRepository
import com.sportsapp.auth.domain.User
import com.sportsapp.auth.domain.effectiveName
import com.sportsapp.catalog.StatAggregation
import com.sportsapp.catalog.StatDataType
import com.sportsapp.catalog.StatDefinition
import com.sportsapp.catalog.StatDefinitionRepository
import com.sportsapp.championship.ChampionshipRepository
import com.sportsapp.common.Errors
import com.sportsapp.match.MatchParticipantRepository
import com.sportsapp.match.MatchRepository
import com.sportsapp.match.domain.LineupRole
import com.sportsapp.match.domain.MatchStatus
import com.sportsapp.stats.domain.MatchPlayerStat
import com.sportsapp.stats.domain.MatchPlayerStatId
import com.sportsapp.stats.dto.LeaderboardEntryDto
import com.sportsapp.stats.dto.MatchPlayerStatDto
import com.sportsapp.stats.dto.MatchStatEntry
import com.sportsapp.stats.dto.SetMatchStatsRequest
import com.sportsapp.stats.dto.StatLeaderboardDto
import com.sportsapp.team.TeamMemberRepository
import com.sportsapp.team.TeamRepository
import com.sportsapp.team.domain.MembershipStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

@Service
class StatsService(
    private val stats: MatchPlayerStatRepository,
    private val matches: MatchRepository,
    private val participants: MatchParticipantRepository,
    private val members: TeamMemberRepository,
    private val teams: TeamRepository,
    private val users: UserRepository,
    private val statDefinitions: StatDefinitionRepository,
    private val championships: ChampionshipRepository,
) {

    @Transactional
    fun setStats(matchId: UUID, actorId: UUID, req: SetMatchStatsRequest): List<MatchPlayerStatDto> {
        val match = matches.findById(matchId).orElseThrow { Errors.notFound("Partida") }
        if (match.status != MatchStatus.FINISHED) {
            throw Errors.conflict("MATCH_NOT_FINISHED", "So e possivel registrar estatistica depois que a partida termina.")
        }

        val teamId = actingTeamId(match.homeTeamId, match.awayTeamId, actorId)
            ?: throw Errors.forbidden("NOT_TEAM_STAFF", "Apenas a comissao tecnica de uma das equipes pode fazer isso.")

        val statDefByCode = statDefinitions.findBySportIdOrderBySortOrder(match.sportId).associateBy { it.code }

        val saved = req.entries.map { entry -> saveEntry(matchId, teamId, entry, statDefByCode, actorId) }

        val userById = users.findAllById(saved.map { it.id.userId }).associateBy { it.id }
        val statDefById = statDefByCode.values.associateBy { it.id }
        return saved.map { toDto(it, userById[it.id.userId], statDefById[it.id.statDefId]) }
    }

    private fun saveEntry(
        matchId: UUID,
        teamId: UUID,
        entry: MatchStatEntry,
        statDefByCode: Map<String, StatDefinition>,
        actorId: UUID,
    ): MatchPlayerStat {
        val statDef = statDefByCode[entry.statCode]
            ?: throw Errors.unprocessable("UNKNOWN_STAT", "Estatistica invalida pra este esporte.")

        val participant = participants.findByMatchIdAndUserId(matchId, entry.userId)
            ?: throw Errors.unprocessable("NOT_PARTICIPANT", "Este atleta nao participou desta partida.")
        if (participant.teamId != teamId) {
            throw Errors.unprocessable("NOT_TEAM_MEMBER", "Este atleta nao joga pela equipe que voce representa.")
        }
        if (participant.lineupRole == LineupRole.ABSENT) {
            throw Errors.unprocessable("PARTICIPANT_ABSENT", "Nao e possivel registrar estatistica de quem nao esteve presente.")
        }

        if (statDef.dataType == StatDataType.PERCENTAGE && entry.value > BigDecimal(100)) {
            throw Errors.unprocessable("INVALID_STAT_VALUE", "Percentual nao pode passar de 100.")
        }
        if (statDef.dataType == StatDataType.INTEGER && entry.value.stripTrailingZeros().scale() > 0) {
            throw Errors.unprocessable("INVALID_STAT_VALUE", "Esta estatistica so aceita valor inteiro.")
        }

        val id = MatchPlayerStatId(matchId, entry.userId, statDef.id!!)
        val row = stats.findById(id).orElse(MatchPlayerStat(id = id, teamId = teamId))
        row.teamId = teamId
        row.value = entry.value
        row.updatedBy = actorId
        row.updatedAt = Instant.now()
        return stats.save(row)
    }

    @Transactional(readOnly = true)
    fun statsForMatch(matchId: UUID, viewerId: UUID): List<MatchPlayerStatDto> {
        val match = matches.findById(matchId).orElseThrow { Errors.notFound("Partida") }
        val isInsider = listOfNotNull(match.homeTeamId, match.awayTeamId).any { teamId ->
            members.findByTeamIdAndUserId(teamId, viewerId)?.status == MembershipStatus.ACTIVE
        }
        if (!isInsider) {
            throw Errors.forbidden("NOT_TEAM_MEMBER", "Apenas quem e da equipe pode ver as estatisticas desta partida.")
        }

        val rows = stats.findByMatchId(matchId)
        val userById = users.findAllById(rows.map { it.id.userId }).associateBy { it.id }
        val statDefById = statDefinitions.findBySportIdOrderBySortOrder(match.sportId).associateBy { it.id }
        return rows.map { toDto(it, userById[it.id.userId], statDefById[it.id.statDefId]) }
    }

    @Transactional(readOnly = true)
    fun leaderboardsForChampionship(championshipId: UUID): List<StatLeaderboardDto> {
        val championship = championships.findByIdAndDeletedAtIsNull(championshipId) ?: throw Errors.notFound("Campeonato")
        val rankableDefs = statDefinitions.findBySportIdOrderBySortOrder(championship.sportId).filter { it.isRankable }

        return rankableDefs.map { statDef ->
            val rows = stats.findByChampionshipIdAndStatDefId(championshipId, statDef.id!!)
            val byPlayer = rows.groupBy { it.id.userId to it.teamId }
            val aggregated = byPlayer.map { (key, values) ->
                val (userId, teamId) = key
                userId to teamId to aggregate(values.map { it.value }, statDef.aggregation)
            }
            val sorted = if (statDef.higherIsBetter) {
                aggregated.sortedByDescending { it.second }
            } else {
                aggregated.sortedBy { it.second }
            }.take(10)

            val userIds = sorted.map { it.first.first }
            val teamIds = sorted.map { it.first.second }
            val userById = users.findAllById(userIds).associateBy { it.id }
            val teamById = teams.findAllById(teamIds).associateBy { it.id }

            StatLeaderboardDto(
                statCode = statDef.code,
                statLabel = statDef.label,
                higherIsBetter = statDef.higherIsBetter,
                entries = sorted.map { (key, value) ->
                    val (userId, teamId) = key
                    LeaderboardEntryDto(
                        userId = userId,
                        displayName = userById[userId]?.effectiveName ?: "Atleta",
                        teamId = teamId,
                        teamName = teamById[teamId]?.name ?: "Equipe",
                        value = value,
                    )
                },
            )
        }
    }

    private fun aggregate(values: List<BigDecimal>, aggregation: StatAggregation): BigDecimal = when (aggregation) {
        StatAggregation.SUM -> values.fold(BigDecimal.ZERO, BigDecimal::add)
        StatAggregation.MAX -> values.maxOrNull() ?: BigDecimal.ZERO
        StatAggregation.AVG -> if (values.isEmpty()) BigDecimal.ZERO else
            values.fold(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal(values.size), 2, RoundingMode.HALF_UP)
    }

    private fun actingTeamId(homeTeamId: UUID, awayTeamId: UUID?, actorId: UUID): UUID? =
        listOfNotNull(homeTeamId, awayTeamId).firstOrNull { teamId ->
            members.findByTeamIdAndUserId(teamId, actorId)?.let { it.status == MembershipStatus.ACTIVE && it.isStaff } == true
        }

    private fun toDto(s: MatchPlayerStat, u: User?, statDef: StatDefinition?) = MatchPlayerStatDto(
        userId = s.id.userId,
        displayName = u?.effectiveName ?: "Atleta",
        teamId = s.teamId,
        statCode = statDef?.code ?: "",
        statLabel = statDef?.label ?: "",
        value = s.value,
    )
}
