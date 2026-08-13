package com.sportsapp.championship.dto

import com.sportsapp.championship.domain.ChampionshipFormat
import com.sportsapp.championship.domain.ChampionshipRole
import com.sportsapp.championship.domain.ChampionshipStatus
import com.sportsapp.championship.domain.ChampionshipTeamStatus
import jakarta.validation.Valid
import jakarta.validation.constraints.*
import java.time.Instant
import java.util.UUID

data class CreateChampionshipRequest(
    @field:NotBlank @field:Size(min = 2, max = 80) val name: String,
    @field:NotBlank val sportCode: String,
    val logoUrl: String? = null,
    @field:Min(1) val minRosterSize: Short,
    @field:Min(1) val maxRosterSize: Short,
    @field:NotNull val format: ChampionshipFormat,
    /** So faz sentido com format = LEAGUE ou GROUP_KNOCKOUT. */
    val doubleRoundRobin: Boolean = false,
    /** So faz sentido com format = GROUP_KNOCKOUT. */
    val autoStartKnockoutPhase: Boolean = true,
    /** So faz sentido com format = KNOCKOUT ou GROUP_KNOCKOUT. */
    val thirdPlaceMatch: Boolean = false,
)

data class ChampionshipDto(
    val id: UUID,
    val name: String,
    val sportCode: String,
    val logoUrl: String?,
    val minRosterSize: Short,
    val maxRosterSize: Short,
    val format: ChampionshipFormat,
    val doubleRoundRobin: Boolean,
    val autoStartKnockoutPhase: Boolean,
    val thirdPlaceMatch: Boolean,
    val status: ChampionshipStatus,
    val createdAt: Instant,
)

data class ChampionshipStaffDto(
    val userId: UUID,
    val displayName: String,
    val role: ChampionshipRole,
    val addedAt: Instant,
)

data class ChampionshipTeamEntryDto(
    val teamId: UUID,
    val teamName: String,
    val isTemporary: Boolean,
    val status: ChampionshipTeamStatus,
    val rosterCount: Int,
    val createdAt: Instant,
    val respondedAt: Instant?,
)

data class ChampionshipDetailDto(
    val championship: ChampionshipDto,
    val staff: List<ChampionshipStaffDto>,
    val teams: List<ChampionshipTeamEntryDto>,
)

data class AddModeratorRequest(
    @field:NotNull val userId: UUID,
)

data class InviteTeamRequest(
    @field:NotNull val teamId: UUID,
)

data class RespondToInviteRequest(
    @field:NotNull val accept: Boolean,
)

data class TemporaryPlayerRequest(
    @field:NotBlank @field:Size(min = 2, max = 80) val displayName: String,
    @field:Min(0) @field:Max(99) val jerseyNumber: Short? = null,
    val positionCode: String? = null,
)

data class CreateTemporaryTeamRequest(
    @field:NotBlank @field:Size(min = 2, max = 60) val name: String,
    val logoUrl: String? = null,
    @field:NotEmpty @field:Valid val players: List<TemporaryPlayerRequest>,
)

data class SetRosterRequest(
    @field:NotEmpty val userIds: List<UUID>,
)

data class PendingChampionshipInviteDto(
    val championshipId: UUID,
    val championshipName: String,
    val invitedAt: Instant,
)

data class CreateChampionshipMatchRequest(
    @field:NotNull val homeTeamId: UUID,
    @field:NotNull val awayTeamId: UUID,
    @field:NotNull @field:Future val scheduledAt: Instant,
    @field:Size(max = 120) val location: String? = null,
)

data class TriggerDrawRequest(
    @field:NotNull @field:Future val startDate: Instant,
    @field:Min(1) val roundIntervalDays: Int = 7,
    /** Obrigatorios so quando format = GROUP_KNOCKOUT. */
    @field:Min(1) val groupCount: Int? = null,
    @field:Min(1) val qualifiersPerGroup: Int? = null,
)

data class DrawResultDto(
    val format: ChampionshipFormat,
    val totalRounds: Int,
    val matchesCreated: Int,
)

data class BracketEntryDto(
    val round: Short,
    val position: Short,
    val homeTeamId: UUID?,
    val homeTeamName: String?,
    val awayTeamId: UUID?,
    val awayTeamName: String?,
    val matchId: UUID?,
)

data class BracketDto(
    val totalRounds: Int,
    val entries: List<BracketEntryDto>,
)

data class StandingRowDto(
    val teamId: UUID,
    val teamName: String,
    val played: Int,
    val won: Int,
    val drawn: Int,
    val lost: Int,
    val goalsFor: Int,
    val goalsAgainst: Int,
    val goalDiff: Int,
    val points: Int,
)

data class GroupStandingsDto(
    val groupIndex: Short,
    val rows: List<StandingRowDto>,
)

/**
 * Como o usuario se liga a esse campeonato. Decide o que a UI oferece —
 * ADMIN ve sorteio/premiacao, TEAM_STAFF ve elenco, PLAYER so acompanha.
 */
enum class ChampionshipRelation { ADMIN, MODERATOR, TEAM_STAFF, PLAYER }

data class MyChampionshipDto(
    val championship: ChampionshipDto,
    val relation: ChampionshipRelation,
)

data class CreateAwardRequest(
    @field:NotBlank @field:Size(max = 80) val title: String,
    /** Opcional — so pra contextualizar/filtrar; premio em si e sempre escolhido na mao. */
    val statCode: String? = null,
    @field:NotNull val winnerUserId: UUID,
    @field:NotNull val winnerTeamId: UUID,
)

data class ChampionshipAwardDto(
    val id: UUID,
    val title: String,
    val statCode: String?,
    val winnerUserId: UUID,
    val winnerDisplayName: String,
    val winnerTeamId: UUID,
    val winnerTeamName: String,
    val createdAt: Instant,
)
