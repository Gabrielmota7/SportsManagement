package com.sportsapp.team

import com.sportsapp.auth.JwtService
import com.sportsapp.auth.UserRepository
import com.sportsapp.catalog.SportPositionRepository
import com.sportsapp.catalog.SportRepository
import com.sportsapp.common.Errors
import com.sportsapp.team.domain.*
import com.sportsapp.team.dto.*
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.UUID

@Service
class InviteService(
    private val invites: TeamInviteRepository,
    private val redemptions: TeamInviteRedemptionRepository,
    private val members: TeamMemberRepository,
    private val teams: TeamRepository,
    private val users: UserRepository,
    private val positions: SportPositionRepository,
    private val sports: SportRepository,
    private val teamService: TeamService,
    private val hasher: JwtService,
    @Value("\${app.invite.base-url:https://app.sportsapp.com/i}") private val baseUrl: String,
    @Value("\${app.invite.deep-link-scheme:sportsapp}") private val scheme: String,
) {

    private val random = SecureRandom()

    @Transactional
    fun create(teamId: UUID, actorId: UUID, req: CreateInviteRequest): InviteDto {
        teamService.requireStaff(teamId, actorId)

        // HEAD_COACH so existe por criacao de time — convite nunca concede o cargo maximo.
        if (req.roleGranted == TeamMemberRole.HEAD_COACH) {
            throw Errors.unprocessable("INVALID_INVITE_ROLE", "Convite nao pode conceder tecnico principal.")
        }

        // Por padrao invalidamos links antigos: um convite esquecido num grupo
        // de WhatsApp e uma porta aberta que ninguem lembra que existe.
        if (req.revokePrevious) invites.revokeAllForTeam(teamId, Instant.now())

        val rawToken = generateToken()
        val invite = invites.save(
            TeamInvite(
                teamId = teamId,
                tokenHash = hasher.hash(rawToken),
                createdBy = actorId,
                requiresApproval = req.requiresApproval,
                maxUses = req.maxUses,
                roleGranted = req.roleGranted,
                expiresAt = Instant.now().plus(Duration.ofHours(req.expiresInHours)),
            )
        )

        return InviteDto(
            inviteId = invite.id,
            url = "$baseUrl/$rawToken",
            deepLink = "$scheme://invite/$rawToken",
            expiresAt = invite.expiresAt,
            maxUses = invite.maxUses,
            requiresApproval = invite.requiresApproval,
            roleGranted = invite.roleGranted,
        )
    }

    /**
     * Resolve token -> time sem consumir o convite (sem lock, sem redemption).
     * O deep link so carrega o token; o app precisa saber de qual time e do
     * nome antes de decidir se entra (tela de confirmacao).
     */
    @Transactional(readOnly = true)
    fun preview(rawToken: String): InvitePreviewDto {
        val invite = invites.findByTokenHash(hasher.hash(rawToken))
            ?: throw Errors.unprocessable("INVALID_INVITE_TOKEN", "Convite invalido.")

        invite.rejectionReason()?.let { reason ->
            throw Errors.conflict(reason, "Este convite nao esta mais valido.")
        }

        val team = teams.findByIdAndDeletedAtIsNull(invite.teamId) ?: throw Errors.notFound("Equipe")
        val sportCode = sports.findById(team.sportId).map { it.code }.orElse("UNKNOWN")

        return InvitePreviewDto(
            teamId = team.id,
            teamName = team.name,
            sportCode = sportCode,
            logoUrl = team.logoUrl,
            requiresApproval = invite.requiresApproval,
            expiresAt = invite.expiresAt,
            roleGranted = invite.roleGranted,
        )
    }

    @Transactional
    fun join(teamId: UUID, userId: UUID, req: JoinTeamRequest): JoinTeamResponse {
        val user = users.findById(userId).orElseThrow { Errors.notFound("Usuario") }

        // Ponto onde o fluxo forca cadastro completo. O app trata este codigo
        // abrindo a tela de onboarding e repetindo a chamada depois.
        if (!user.onboardingCompleted) {
            throw Errors.forbidden(
                "ONBOARDING_REQUIRED",
                "Complete seu cadastro para entrar em uma equipe.",
                mapOf("teamId" to teamId),
            )
        }

        // PESSIMISTIC_WRITE: serializa cliques simultaneos no mesmo link.
        val invite = invites.findByTokenHashForUpdate(hasher.hash(req.inviteToken))
            ?: throw Errors.unprocessable("INVALID_INVITE_TOKEN", "Convite invalido.")

        // O token e valido, mas para outra equipe: nao vaza qual.
        if (invite.teamId != teamId) {
            throw Errors.unprocessable("INVALID_INVITE_TOKEN", "Convite invalido.")
        }

        invite.rejectionReason()?.let { reason ->
            throw Errors.conflict(reason, "Este convite nao esta mais valido.")
        }

        // O papel exigido depende do que o convite concede — comissao tecnica
        // exige isCoach, nao isAthlete (a pessoa pode nunca ter marcado atleta).
        val requiresCoachFlag = invite.roleGranted != TeamMemberRole.ATHLETE
        if (requiresCoachFlag && !user.isCoach) {
            throw Errors.forbidden(
                "ROLE_REQUIRED", "E preciso ter perfil de tecnico para entrar na comissao de uma equipe.",
                mapOf("requiredRole" to "COACH"),
            )
        }
        if (!requiresCoachFlag && !user.isAthlete) {
            throw Errors.forbidden(
                "ROLE_REQUIRED", "E preciso ter perfil de atleta para entrar em uma equipe.",
                mapOf("requiredRole" to "ATHLETE"),
            )
        }

        val team = teams.findByIdAndDeletedAtIsNull(teamId) ?: throw Errors.notFound("Equipe")

        // Convite de comissao tecnica sem aprovacao vira ACTIVE na hora — checa
        // o limite antes de qualquer efeito colateral (idempotencia, camisa, etc).
        if (requiresCoachFlag && !invite.requiresApproval) teamService.requireCoachSlotAvailable(userId)

        // Idempotencia: reabrir o link nao duplica nada.
        members.findByTeamIdAndUserId(teamId, userId)?.let { existing ->
            if (existing.status == MembershipStatus.ACTIVE || existing.status == MembershipStatus.PENDING) {
                return JoinTeamResponse(
                    membershipId = existing.id,
                    teamId = teamId,
                    status = existing.status,
                    alreadyMember = true,
                    message = "Voce ja faz parte desta equipe.",
                )
            }
            // Ex-membro voltando: reativa em vez de criar linha nova.
            existing.role = invite.roleGranted
            existing.status = if (invite.requiresApproval) MembershipStatus.PENDING else MembershipStatus.ACTIVE
            existing.leftAt = null
            existing.joinedAt = Instant.now()
            registerRedemption(invite, userId)
            return response(existing, "Bem-vindo de volta!")
        }

        req.jerseyNumber?.let { n ->
            if (members.existsByTeamIdAndJerseyNumberAndStatus(teamId, n, MembershipStatus.ACTIVE)) {
                throw Errors.conflict(
                    "JERSEY_TAKEN", "A camisa $n ja pertence a outro atleta ativo.",
                    mapOf("jerseyNumber" to n),
                )
            }
        }

        val positionId = req.positionCode?.let {
            positions.findBySportIdAndCode(team.sportId, it)?.id
                ?: throw Errors.unprocessable("UNKNOWN_POSITION", "Posicao invalida para este esporte.")
        }

        val member = members.save(
            TeamMember(
                teamId = teamId,
                userId = userId,
                role = invite.roleGranted,
                status = if (invite.requiresApproval) MembershipStatus.PENDING else MembershipStatus.ACTIVE,
                jerseyNumber = req.jerseyNumber,
                positionId = positionId,
            )
        )
        registerRedemption(invite, userId)

        return response(
            member,
            if (invite.requiresApproval) "Aguardando aprovacao do tecnico."
            else "Voce entrou na equipe!",
        )
    }

    /** use_count so cresce em resgates distintos — a PK da tabela garante isso. */
    private fun registerRedemption(invite: TeamInvite, userId: UUID) {
        val id = RedemptionId(invite.id, userId)
        if (!redemptions.existsById(id)) {
            redemptions.save(TeamInviteRedemption(id = id))
            invite.useCount += 1
        }
    }

    private fun response(m: TeamMember, msg: String) = JoinTeamResponse(
        membershipId = m.id, teamId = m.teamId, status = m.status,
        alreadyMember = false, message = msg,
    )

    /** 32 bytes de entropia: inviavel de adivinhar, curto o bastante para QR code. */
    private fun generateToken(): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }
}
