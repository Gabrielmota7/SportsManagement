package com.sportsapp.team.dto

import com.sportsapp.auth.domain.Gender
import com.sportsapp.team.domain.MembershipStatus
import com.sportsapp.team.domain.TeamMemberRole
import jakarta.validation.constraints.*
import java.time.Instant
import java.util.UUID

data class CreateTeamRequest(
    @field:NotBlank @field:Size(min = 2, max = 60) val name: String,
    @field:NotBlank val sportCode: String,
    val gender: Gender = Gender.MIXED,
    val category: String = "ADULT",
    @field:Size(max = 80) val city: String? = null,
    val logoUrl: String? = null,
)

data class TeamDto(
    val id: UUID,
    val name: String,
    val sportCode: String,
    val gender: Gender,
    val category: String,
    val city: String?,
    val logoUrl: String?,
    val createdAt: Instant,
)

data class TeamDetailDto(
    val team: TeamDto,
    val headCoach: TeamMemberDto?,
    val memberCount: Long,
    /** Papel de quem consulta. null = visitante sem vinculo. */
    val viewerRole: TeamMemberRole?,
    val members: List<TeamMemberDto>,
    val pendingCount: Long?,
)

data class TeamMemberDto(
    val userId: UUID,
    val displayName: String,
    val photoUrl: String?,
    val role: TeamMemberRole,
    val status: MembershipStatus,
    val jerseyNumber: Short?,
    val joinedAt: Instant,
    /** Naipe do atleta — null se ele nunca completou essa etapa do onboarding. */
    val gender: Gender?,
)

data class CreateInviteRequest(
    @field:Min(1) @field:Max(720) val expiresInHours: Long = 168,
    @field:Min(1) val maxUses: Int? = null,
    val requiresApproval: Boolean = true,
    val revokePrevious: Boolean = true,
    /** Papel concedido a quem entrar. HEAD_COACH nunca e aceito aqui — so por criacao de time. */
    val roleGranted: TeamMemberRole = TeamMemberRole.ATHLETE,
)

data class InviteDto(
    val inviteId: UUID,
    /** Token em claro. Retornado uma unica vez; o banco guarda apenas o hash. */
    val url: String,
    val deepLink: String,
    val expiresAt: Instant,
    val maxUses: Int?,
    val requiresApproval: Boolean,
    val roleGranted: TeamMemberRole,
)

/** Devolvido pelo preview do convite — o suficiente pra decidir se entra, sem consumir o token. */
data class InvitePreviewDto(
    val teamId: UUID,
    val teamName: String,
    val sportCode: String,
    val logoUrl: String?,
    val requiresApproval: Boolean,
    val expiresAt: Instant,
    val roleGranted: TeamMemberRole,
)

data class JoinTeamRequest(
    @field:NotBlank val inviteToken: String,
    @field:Min(0) @field:Max(99) val jerseyNumber: Short? = null,
    val positionCode: String? = null,
)

data class JoinTeamResponse(
    val membershipId: UUID,
    val teamId: UUID,
    val status: MembershipStatus,
    val alreadyMember: Boolean,
    val message: String,
)

/** Item da aba "Meus times": o time + o meu papel nele, sem precisar de um GET por time. */
data class MyTeamDto(
    val team: TeamDto,
    val role: TeamMemberRole,
    val memberCount: Long,
)

/** Resultado de GET /teams/search — o suficiente pra decidir se convida pro campeonato. */
data class TeamSearchResultDto(
    val id: UUID,
    val name: String,
    val sportCode: String,
    val logoUrl: String?,
    val category: String,
    val city: String?,
)

data class TeamAchievementDto(
    val championshipId: UUID,
    val championshipName: String,
    val placement: Int,
    val createdAt: Instant,
)
