package com.sportsapp.match

import com.sportsapp.auth.UserRepository
import com.sportsapp.auth.domain.User
import com.sportsapp.auth.domain.effectiveName
import com.sportsapp.catalog.SportPositionRepository
import com.sportsapp.catalog.SportRepository
import com.sportsapp.championship.ChampionshipRosterEntryRepository
import com.sportsapp.common.AppProperties
import com.sportsapp.common.Errors
import com.sportsapp.match.domain.*
import com.sportsapp.match.dto.*
import com.sportsapp.team.TeamMemberRepository
import com.sportsapp.team.TeamRepository
import com.sportsapp.team.TeamService
import com.sportsapp.team.domain.MembershipStatus
import com.sportsapp.team.domain.Team
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Service
class MatchService(
    private val matches: MatchRepository,
    private val participants: MatchParticipantRepository,
    private val teams: TeamRepository,
    private val members: TeamMemberRepository,
    private val users: UserRepository,
    private val sports: SportRepository,
    private val positions: SportPositionRepository,
    private val teamService: TeamService,
    private val championshipRoster: ChampionshipRosterEntryRepository,
    private val events: ApplicationEventPublisher,
    private val props: AppProperties,
) {

    @Transactional
    fun create(homeTeamId: UUID, actorId: UUID, req: CreateMatchRequest): MatchDto {
        val homeTeam = teams.findByIdAndDeletedAtIsNull(homeTeamId) ?: throw Errors.notFound("Equipe")
        teamService.requireStaff(homeTeamId, actorId)

        val hasRegisteredOpponent = req.awayTeamId != null
        val hasAdhocOpponent = !req.awayTeamName.isNullOrBlank()
        if (hasRegisteredOpponent == hasAdhocOpponent) {
            throw Errors.unprocessable(
                "OPPONENT_REQUIRED",
                "Informe um adversario cadastrado ou o nome de um adversario avulso, nao os dois.",
            )
        }

        var awayTeam: Team? = null
        if (hasRegisteredOpponent) {
            awayTeam = teams.findByIdAndDeletedAtIsNull(req.awayTeamId!!)
                ?: throw Errors.unprocessable("UNKNOWN_OPPONENT_TEAM", "Equipe adversaria nao encontrada.")
            if (awayTeam.id == homeTeamId) {
                throw Errors.unprocessable("SAME_TEAM", "Uma equipe nao pode jogar contra si mesma.")
            }
            if (awayTeam.sportId != homeTeam.sportId) {
                throw Errors.unprocessable("SPORT_MISMATCH", "As equipes jogam esportes diferentes.")
            }
        }

        val match = matches.save(
            Match(
                sportId = homeTeam.sportId,
                homeTeamId = homeTeamId,
                awayTeamId = awayTeam?.id,
                awayTeamName = if (hasAdhocOpponent) req.awayTeamName!!.trim() else null,
                scheduledAt = req.scheduledAt,
                location = req.location?.trim(),
                createdBy = actorId,
            )
        )
        events.publishEvent(MatchScheduledEvent(match.id))

        return toDto(match, homeTeam, awayTeam)
    }

    /**
     * Autorizacao e validacao de inscricao (times ACCEPTED no campeonato) ficam
     * por conta de quem chama (ChampionshipService) — este metodo so persiste.
     */
    @Transactional
    fun createChampionshipMatch(
        championshipId: UUID,
        sportId: Short,
        homeTeamId: UUID,
        awayTeamId: UUID,
        actorId: UUID,
        scheduledAt: Instant,
        location: String?,
        round: Short? = null,
        requiresWinner: Boolean = false,
        groupIndex: Short? = null,
    ): MatchDto {
        val homeTeam = teams.findById(homeTeamId).orElse(null)
        val awayTeam = teams.findById(awayTeamId).orElse(null)

        val match = matches.save(
            Match(
                sportId = sportId,
                kind = MatchKind.CHAMPIONSHIP,
                championshipId = championshipId,
                homeTeamId = homeTeamId,
                awayTeamId = awayTeamId,
                scheduledAt = scheduledAt,
                location = location?.trim(),
                round = round,
                requiresWinner = requiresWinner,
                groupIndex = groupIndex,
                createdBy = actorId,
            )
        )
        events.publishEvent(MatchScheduledEvent(match.id))

        return toDto(match, homeTeam, awayTeam)
    }

    @Transactional(readOnly = true)
    fun listForChampionship(championshipId: UUID): List<MatchDto> {
        val rows = matches.findByChampionshipIdOrderByScheduledAtDesc(championshipId)

        val teamIds = rows.flatMap { listOfNotNull(it.homeTeamId, it.awayTeamId) }.toSet()
        val teamById = teams.findAllById(teamIds).associateBy { it.id }
        val sportById = sports.findAllById(rows.map { it.sportId }.toSet()).associateBy { it.id }

        return rows.map { m ->
            toDto(m, teamById[m.homeTeamId], teamById[m.awayTeamId], sportById[m.sportId]?.code ?: "UNKNOWN")
        }
    }

    @Transactional(readOnly = true)
    fun listForTeam(teamId: UUID): List<MatchDto> {
        teams.findByIdAndDeletedAtIsNull(teamId) ?: throw Errors.notFound("Equipe")
        val rows = matches.findByHomeTeamIdOrAwayTeamIdOrderByScheduledAtDesc(teamId, teamId)

        val teamIds = rows.flatMap { listOfNotNull(it.homeTeamId, it.awayTeamId) }.toSet()
        val teamById = teams.findAllById(teamIds).associateBy { it.id }
        val sportById = sports.findAllById(rows.map { it.sportId }.toSet()).associateBy { it.id }

        return rows.map { m ->
            toDto(
                m,
                teamById[m.homeTeamId],
                m.awayTeamId?.let { teamById[it] },
                sportById[m.sportId]?.code ?: "UNKNOWN",
            )
        }
    }

    /**
     * Agenda unificada do usuario — uma consulta pra todos os times dele.
     * Janela default cobre passado recente (partida a finalizar/votar) e futuro
     * proximo; o client pode estreitar com from/to.
     */
    @Transactional(readOnly = true)
    fun agendaFor(userId: UUID, from: Instant?, to: Instant?): List<MatchDto> {
        val teamIds = teamService.activeTeamIdsOf(userId)
        if (teamIds.isEmpty()) return emptyList()

        val now = Instant.now()
        val rows = matches.findAgendaForTeams(
            teamIds = teamIds,
            from = from ?: now.minus(Duration.ofDays(7)),
            to = to ?: now.plus(Duration.ofDays(90)),
        )

        val allTeamIds = rows.flatMap { listOfNotNull(it.homeTeamId, it.awayTeamId) }.toSet()
        val teamById = teams.findAllById(allTeamIds).associateBy { it.id }
        val sportById = sports.findAllById(rows.map { it.sportId }.toSet()).associateBy { it.id }

        return rows.map { m ->
            toDto(m, teamById[m.homeTeamId], m.awayTeamId?.let { teamById[it] }, sportById[m.sportId]?.code ?: "UNKNOWN")
        }
    }

    @Transactional(readOnly = true)
    fun detail(matchId: UUID, viewerId: UUID): MatchDetailDto {
        val match = matches.findById(matchId).orElseThrow { Errors.notFound("Partida") }
        val homeTeam = teams.findById(match.homeTeamId).orElse(null)
        val awayTeam = match.awayTeamId?.let { teams.findById(it).orElse(null) }
        val sportCode = sports.findById(match.sportId).map { it.code }.orElse("UNKNOWN")

        // Membro ativo de qualquer uma das duas equipes — nao apenas comissao.
        // Usava actingTeamId (que exige isStaff), entao o proprio atleta escalado
        // nao via a escalacao da partida dele. Mesmo criterio de insider ja usado
        // por VotingService.ratingsForMatch e StatsService.statsForMatch.
        val viewerIsInsider = listOfNotNull(match.homeTeamId, match.awayTeamId).any { teamId ->
            members.findByTeamIdAndUserId(teamId, viewerId)?.status == MembershipStatus.ACTIVE
        }

        val participantDtos = if (viewerIsInsider) {
            val rows = participants.findByMatchId(matchId)
            val userById = users.findAllById(rows.map { it.userId }).associateBy { it.id }
            val positionById = positions.findAllById(rows.mapNotNull { it.positionId }.toSet()).associateBy { it.id }
            rows.map { toParticipantDto(it, userById[it.userId], positionById[it.positionId]?.code) }
        } else null

        return MatchDetailDto(
            match = toDto(match, homeTeam, awayTeam, sportCode),
            participants = participantDtos,
        )
    }

    @Transactional
    fun setLineup(matchId: UUID, actorId: UUID, req: SetLineupRequest): List<MatchParticipantDto> {
        val match = matches.findById(matchId).orElseThrow { Errors.notFound("Partida") }
        if (match.status != MatchStatus.SCHEDULED) {
            throw Errors.conflict("MATCH_NOT_EDITABLE", "So e possivel editar a escalacao antes da partida.")
        }

        val teamId = actingTeamId(match, actorId)
            ?: throw Errors.forbidden(
                "NOT_TEAM_STAFF",
                "Apenas a comissao tecnica de uma das equipes pode fazer isso.",
            )

        val roster = members.findByTeamIdAndStatus(teamId, MembershipStatus.ACTIVE).associateBy { it.userId }

        val saved = req.entries.map { entry ->
            val member = roster[entry.userId]
                ?: throw Errors.unprocessable("NOT_TEAM_MEMBER", "Atleta nao pertence a esta equipe.")

            // Em partida de campeonato, so quem foi inscrito (min/max do adm) pode ser escalado —
            // senao o elenco inscrito nao significaria nada na pratica.
            if (match.kind == MatchKind.CHAMPIONSHIP) {
                val isInRoster = championshipRoster.existsByChampionshipIdAndTeamIdAndUserId(
                    match.championshipId!!, teamId, entry.userId,
                )
                if (!isInRoster) {
                    throw Errors.unprocessable(
                        "NOT_IN_CHAMPIONSHIP_ROSTER",
                        "Este atleta nao esta inscrito no campeonato por esta equipe.",
                    )
                }
            }

            if ((entry.lineupRole == LineupRole.ABSENT) != (entry.absenceReason != null)) {
                throw Errors.unprocessable(
                    "ABSENCE_REASON_REQUIRED",
                    "Ausencia exige motivo; presenca (titular ou banco) nao pode ter motivo de ausencia.",
                )
            }

            val positionId = entry.positionCode?.let { code ->
                positions.findBySportIdAndCode(match.sportId, code)?.id
                    ?: throw Errors.unprocessable("UNKNOWN_POSITION", "Posicao invalida para este esporte.")
            } ?: member.positionId

            val participant = participants.findByMatchIdAndUserId(matchId, entry.userId)
                ?: MatchParticipant(matchId = matchId, userId = entry.userId, teamId = teamId)

            participant.lineupRole = entry.lineupRole
            participant.absenceReason = entry.absenceReason
            participant.positionId = positionId
            participant.jerseyNumber = entry.jerseyNumber ?: member.jerseyNumber

            participants.save(participant)
        }

        val userById = users.findAllById(saved.map { it.userId }).associateBy { it.id }
        val positionById = positions.findAllById(saved.mapNotNull { it.positionId }.toSet()).associateBy { it.id }
        return saved.map { toParticipantDto(it, userById[it.userId], positionById[it.positionId]?.code) }
    }

    @Transactional
    fun finish(matchId: UUID, actorId: UUID, req: FinishMatchRequest): MatchDto {
        val match = matches.findById(matchId).orElseThrow { Errors.notFound("Partida") }
        if (match.status == MatchStatus.FINISHED || match.status == MatchStatus.CANCELLED) {
            throw Errors.conflict("MATCH_ALREADY_CLOSED", "Esta partida ja foi encerrada.")
        }

        actingTeamId(match, actorId)
            ?: throw Errors.forbidden(
                "NOT_TEAM_STAFF",
                "Apenas a comissao tecnica de uma das equipes pode fazer isso.",
            )

        if (req.winnerTeamId != null && req.winnerTeamId != match.homeTeamId && req.winnerTeamId != match.awayTeamId) {
            throw Errors.unprocessable("INVALID_WINNER", "O vencedor precisa ser uma das duas equipes da partida.")
        }

        val winner = req.winnerTeamId ?: when {
            req.homeScore > req.awayScore -> match.homeTeamId
            req.awayScore > req.homeScore -> match.awayTeamId
            else -> null
        }
        if (match.requiresWinner && winner == null) {
            throw Errors.unprocessable(
                "WINNER_REQUIRED",
                "Esta partida nao pode terminar empatada sem um vencedor definido.",
            )
        }

        val now = Instant.now()
        match.homeScore = req.homeScore
        match.awayScore = req.awayScore
        match.winnerTeamId = winner
        match.status = MatchStatus.FINISHED
        match.finishedAt = now

        // Votacao abre sozinha ao encerrar: zero passo manual do tecnico.
        match.votingStatus = VotingStatus.OPEN
        match.votingOpensAt = now
        match.votingClosesAt = now.plus(Duration.ofHours(props.rules.votingWindowHours))

        matches.save(match)

        // Quem quiser reagir (ex: avancar chaveamento de campeonato) escuta este evento —
        // MatchService nao sabe nada sobre chaveamento, so avisa que a partida terminou.
        events.publishEvent(MatchFinishedEvent(match.id, match.championshipId, winner))

        val homeTeam = teams.findById(match.homeTeamId).orElse(null)
        val awayTeam = match.awayTeamId?.let { teams.findById(it).orElse(null) }
        return toDto(match, homeTeam, awayTeam)
    }

    /** Time (entre mandante e visitante) do qual o ator e comissao tecnica ativa, ou null. */
    private fun actingTeamId(match: Match, actorId: UUID): UUID? =
        listOfNotNull(match.homeTeamId, match.awayTeamId).firstOrNull { teamId ->
            members.findByTeamIdAndUserId(teamId, actorId)
                ?.let { it.status == MembershipStatus.ACTIVE && it.isStaff } == true
        }

    private fun toDto(m: Match, homeTeam: Team?, awayTeam: Team?, sportCode: String? = null) = MatchDto(
        id = m.id,
        sportCode = sportCode ?: sports.findById(m.sportId).map { it.code }.orElse("UNKNOWN"),
        kind = m.kind,
        championshipId = m.championshipId,
        round = m.round,
        groupIndex = m.groupIndex,
        homeTeamId = m.homeTeamId,
        homeTeamName = homeTeam?.name ?: "Equipe",
        awayTeamId = m.awayTeamId,
        awayTeamName = m.awayTeamName ?: awayTeam?.name,
        scheduledAt = m.scheduledAt,
        location = m.location,
        status = m.status,
        homeScore = m.homeScore,
        awayScore = m.awayScore,
        winnerTeamId = m.winnerTeamId,
        finishedAt = m.finishedAt,
        votingStatus = m.votingStatus,
        votingClosesAt = m.votingClosesAt,
        createdAt = m.createdAt,
    )

    private fun toParticipantDto(p: MatchParticipant, u: User?, positionCode: String?) = MatchParticipantDto(
        userId = p.userId,
        teamId = p.teamId,
        displayName = u?.effectiveName ?: "Atleta",
        lineupRole = p.lineupRole,
        absenceReason = p.absenceReason,
        positionCode = positionCode,
        jerseyNumber = p.jerseyNumber,
        gender = u?.gender,
    )
}
