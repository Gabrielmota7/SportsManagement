package com.sportsapp.match.dto

import com.sportsapp.auth.domain.Gender
import com.sportsapp.match.domain.AbsenceReason
import com.sportsapp.match.domain.LineupRole
import com.sportsapp.match.domain.MatchKind
import com.sportsapp.match.domain.MatchStatus
import com.sportsapp.match.domain.VotingStatus
import jakarta.validation.Valid
import jakarta.validation.constraints.*
import java.time.Instant
import java.util.UUID

data class CreateMatchRequest(
    val awayTeamId: UUID? = null,
    @field:Size(min = 2, max = 60) val awayTeamName: String? = null,
    @field:NotNull @field:Future val scheduledAt: Instant,
    @field:Size(max = 120) val location: String? = null,
)

data class MatchDto(
    val id: UUID,
    val sportCode: String,
    val kind: MatchKind,
    val championshipId: UUID?,
    val round: Short?,
    val groupIndex: Short?,
    val homeTeamId: UUID,
    val homeTeamName: String,
    val awayTeamId: UUID?,
    val awayTeamName: String?,
    val scheduledAt: Instant,
    val location: String?,
    val status: MatchStatus,
    val homeScore: Short?,
    val awayScore: Short?,
    val winnerTeamId: UUID?,
    val finishedAt: Instant?,
    val votingStatus: VotingStatus,
    val votingClosesAt: Instant?,
    val createdAt: Instant,
)

data class MatchDetailDto(
    val match: MatchDto,
    /** null se o viewer nao for membro ativo de nenhuma das duas equipes. */
    val participants: List<MatchParticipantDto>?,
)

data class MatchParticipantDto(
    val userId: UUID,
    val teamId: UUID,
    val displayName: String,
    val lineupRole: LineupRole,
    val absenceReason: AbsenceReason?,
    val positionCode: String?,
    val jerseyNumber: Short?,
    val gender: Gender?,
)

data class SetLineupRequest(
    @field:NotEmpty @field:Valid val entries: List<LineupEntry>,
)

data class LineupEntry(
    @field:NotNull val userId: UUID,
    @field:NotNull val lineupRole: LineupRole,
    val absenceReason: AbsenceReason? = null,
    val positionCode: String? = null,
    @field:Min(0) @field:Max(99) val jerseyNumber: Short? = null,
)

data class FinishMatchRequest(
    @field:Min(0) val homeScore: Short,
    @field:Min(0) val awayScore: Short,
    /** So obrigatorio quando o placar empata numa partida que exige vencedor (chaveamento). */
    val winnerTeamId: UUID? = null,
)
