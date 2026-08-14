package com.sportsapp.team

import com.sportsapp.auth.UserRepository
import com.sportsapp.auth.domain.ProfileVisibility
import com.sportsapp.auth.domain.User
import com.sportsapp.auth.domain.effectiveName
import com.sportsapp.catalog.AgeCategoryRepository
import com.sportsapp.catalog.SportRepository
import com.sportsapp.championship.ChampionshipRepository
import com.sportsapp.common.AppProperties
import com.sportsapp.common.Errors
import com.sportsapp.team.domain.*
import com.sportsapp.team.dto.*
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class TeamService(
    private val teams: TeamRepository,
    private val members: TeamMemberRepository,
    private val users: UserRepository,
    private val sports: SportRepository,
    private val categories: AgeCategoryRepository,
    private val achievements: TeamAchievementRepository,
    private val championships: ChampionshipRepository,
    private val props: AppProperties,
) {

    @Transactional
    fun create(ownerId: UUID, req: CreateTeamRequest): TeamDto {
        val owner = users.findById(ownerId).orElseThrow { Errors.notFound("Usuario") }

        if (!owner.onboardingCompleted) {
            throw Errors.forbidden("ONBOARDING_REQUIRED", "Complete seu cadastro antes de criar uma equipe.")
        }
        if (!owner.isCoach) {
            throw Errors.forbidden(
                "ROLE_REQUIRED", "Apenas tecnicos podem criar equipes.",
                mapOf("requiredRole" to "COACH"),
            )
        }

        val sport = sports.findByCodeAndIsActiveTrue(req.sportCode)
            ?: throw Errors.unprocessable("UNKNOWN_SPORT", "Esporte invalido ou indisponivel.")

        // Categorias de base estao inativas na tabela: a validacao e por dado,
        // nao por if hardcoded. Reativar nao exige deploy.
        categories.findByCodeAndIsActiveTrue(req.category)
            ?: throw Errors.unprocessable(
                "CATEGORY_UNAVAILABLE",
                "Categoria indisponivel. A plataforma atende apenas atletas a partir de " +
                    "${props.rules.minimumAgeYears} anos.",
            )

        val owned = teams.countByOwnerUserIdAndDeletedAtIsNullAndIsTemporaryFalse(ownerId)
        if (owned >= props.rules.freePlanMaxOwnedTeams) {
            throw Errors.conflict(
                "PLAN_LIMIT_REACHED",
                "Seu plano permite ${props.rules.freePlanMaxOwnedTeams} equipe(s) como tecnico principal.",
                mapOf("currentCount" to owned, "limit" to props.rules.freePlanMaxOwnedTeams),
            )
        }

        val team = teams.save(
            Team(
                name = req.name.trim(),
                sportId = sport.id!!,
                gender = req.gender,
                category = req.category,
                city = req.city?.trim(),
                logoUrl = req.logoUrl,
                ownerUserId = ownerId,
            )
        )

        // Criador vira tecnico principal na mesma transacao.
        members.save(
            TeamMember(
                teamId = team.id,
                userId = ownerId,
                role = TeamMemberRole.HEAD_COACH,
                status = MembershipStatus.ACTIVE,
            )
        )

        return toDto(team, sport.code)
    }

    @Transactional(readOnly = true)
    fun detail(teamId: UUID, viewerId: UUID): TeamDetailDto {
        val team = teams.findByIdAndDeletedAtIsNull(teamId) ?: throw Errors.notFound("Equipe")
        val sportCode = sports.findById(team.sportId).map { it.code }.orElse("UNKNOWN")

        val viewerMembership = members.findByTeamIdAndUserId(teamId, viewerId)
            ?.takeIf { it.status == MembershipStatus.ACTIVE }
        val viewerIsInsider = viewerMembership != null

        val active = members.findByTeamIdAndStatus(teamId, MembershipStatus.ACTIVE)
        val userById = users.findAllById(active.map { it.userId }).associateBy { it.id }

        // A privacidade e aplicada AQUI, na montagem da resposta.
        // Nunca na UI: outro cliente da API veria os dados escondidos.
        val visible = active.filter { m ->
            val u = userById[m.userId] ?: return@filter false
            viewerIsInsider || u.profileVisibility == ProfileVisibility.PUBLIC
        }

        val staffViewer = viewerMembership?.isStaff == true

        return TeamDetailDto(
            team = toDto(team, sportCode),
            headCoach = active.firstOrNull { it.role == TeamMemberRole.HEAD_COACH }
                ?.let { toMemberDto(it, userById[it.userId]) },
            // Contagem real: esconder membros nao pode falsear o tamanho do elenco.
            memberCount = active.size.toLong(),
            viewerRole = viewerMembership?.role,
            members = visible.mapNotNull { m -> userById[m.userId]?.let { toMemberDto(m, it) } },
            pendingCount = if (staffViewer)
                members.countByTeamIdAndStatus(teamId, MembershipStatus.PENDING) else null,
        )
    }

    /**
     * Aba "Meus times". Exclui time temporario de campeonato: ele reusa a infra
     * de time mas nao e um time de verdade do usuario (mesma logica que ja o
     * exclui do limite do plano, ver TeamRepository.countBy...IsTemporaryFalse).
     */
    @Transactional(readOnly = true)
    fun myTeams(userId: UUID): List<MyTeamDto> {
        val memberships = members.findByUserIdAndStatus(userId, MembershipStatus.ACTIVE)
        if (memberships.isEmpty()) return emptyList()

        val teamById = teams.findAllById(memberships.map { it.teamId })
            .filter { it.deletedAt == null && !it.isTemporary }
            .associateBy { it.id }
        val sportCodeById = sports.findAllById(teamById.values.map { it.sportId }.toSet()).associateBy { it.id }

        return memberships.mapNotNull { m ->
            val team = teamById[m.teamId] ?: return@mapNotNull null
            MyTeamDto(
                team = toDto(team, sportCodeById[team.sportId]?.code ?: "UNKNOWN"),
                role = m.role,
                memberCount = members.countByTeamIdAndStatus(team.id, MembershipStatus.ACTIVE),
            )
        }.sortedBy { it.team.name }
    }

    /**
     * GET /teams/search — acha o id de um time de terceiros pra convidar pra
     * campeonato. `sportCode` invalido/inativo devolve lista vazia em vez de
     * erro (nao vale a pena travar a busca por um filtro que nao bateu).
     */
    @Transactional(readOnly = true)
    fun searchTeams(rawQuery: String, sportCode: String?): List<TeamSearchResultDto> {
        val query = rawQuery.trim()
        if (query.length < 2) {
            throw Errors.unprocessable("QUERY_TOO_SHORT", "Digite pelo menos 2 caracteres pra buscar.")
        }
        val escaped = query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

        val sportId = sportCode?.let {
            sports.findByCodeAndIsActiveTrue(it)?.id ?: return emptyList()
        }
        val results = teams.search(escaped, sportId, PageRequest.of(0, 20))
        val sportCodeById = sports.findAllById(results.map { it.sportId }.toSet()).associateBy { it.id }
        return results.map {
            TeamSearchResultDto(
                id = it.id, name = it.name, sportCode = sportCodeById[it.sportId]?.code ?: "UNKNOWN",
                logoUrl = it.logoUrl, category = it.category, city = it.city,
            )
        }
    }

    /** Times ativos do usuario, incluindo temporarios — base da agenda unificada de partidas. */
    @Transactional(readOnly = true)
    fun activeTeamIdsOf(userId: UUID): List<UUID> =
        members.findByUserIdAndStatus(userId, MembershipStatus.ACTIVE).map { it.teamId }

    /** Publico — mesma visibilidade de ver o time. Nunca criada por usuario, so pelo sistema ao finalizar campeonato. */
    @Transactional(readOnly = true)
    fun achievementsForTeam(teamId: UUID): List<TeamAchievementDto> {
        val rows = achievements.findByTeamIdOrderByPlacementAsc(teamId)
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

    /** GET .../members/pending — fila de aprovacao, staff-only. */
    @Transactional(readOnly = true)
    fun listPendingMembers(teamId: UUID, actorId: UUID): List<TeamMemberDto> {
        requireStaff(teamId, actorId)
        val pending = members.findByTeamIdAndStatus(teamId, MembershipStatus.PENDING)
        val userById = users.findAllById(pending.map { it.userId }).associateBy { it.id }
        return pending.mapNotNull { m -> userById[m.userId]?.let { toMemberDto(m, it) } }
    }

    @Transactional
    fun approveMember(teamId: UUID, userId: UUID, actorId: UUID): TeamMemberDto {
        requireStaff(teamId, actorId)
        val member = requirePendingMember(teamId, userId)
        if (member.role != TeamMemberRole.ATHLETE) requireCoachSlotAvailable(userId)
        member.status = MembershipStatus.ACTIVE
        return toMemberDto(member, users.findById(userId).orElse(null))
    }

    /**
     * Convite de comissao tecnica so vira ACTIVE se a pessoa nao estourar o
     * limite de times como tecnico (proprio + convites aceitos em outros).
     * Chamado daqui (aprovacao) e de InviteService.join (entrada direta,
     * sem exigir aprovacao).
     */
    fun requireCoachSlotAvailable(userId: UUID) {
        val current = members.countByUserIdAndStatusAndRoleIn(
            userId, MembershipStatus.ACTIVE, listOf(TeamMemberRole.HEAD_COACH, TeamMemberRole.ASSISTANT_COACH),
        )
        if (current >= props.rules.maxTeamsAsCoach) {
            throw Errors.conflict(
                "COACH_LIMIT_REACHED",
                "Voce ja e comissao tecnica em ${props.rules.maxTeamsAsCoach} times — o limite atual da plataforma.",
                mapOf("currentCount" to current, "limit" to props.rules.maxTeamsAsCoach),
            )
        }
    }

    @Transactional
    fun rejectMember(teamId: UUID, userId: UUID, actorId: UUID) {
        requireStaff(teamId, actorId)
        val member = requirePendingMember(teamId, userId)
        member.status = MembershipStatus.REMOVED
        member.leftAt = Instant.now()
    }

    private fun requirePendingMember(teamId: UUID, userId: UUID): TeamMember {
        val member = members.findByTeamIdAndUserId(teamId, userId) ?: throw Errors.notFound("Membro")
        if (member.status != MembershipStatus.PENDING) {
            throw Errors.conflict("MEMBER_NOT_PENDING", "Este atleta nao esta aguardando aprovacao.")
        }
        return member
    }

    fun requireStaff(teamId: UUID, userId: UUID): TeamMember {
        val m = members.findByTeamIdAndUserId(teamId, userId)
        if (m == null || m.status != MembershipStatus.ACTIVE || !m.isStaff) {
            throw Errors.forbidden("NOT_TEAM_STAFF", "Apenas a comissao tecnica pode fazer isso.")
        }
        return m
    }

    private fun toDto(t: Team, sportCode: String) = TeamDto(
        id = t.id, name = t.name, sportCode = sportCode, gender = t.gender,
        category = t.category, city = t.city, logoUrl = t.logoUrl, createdAt = t.createdAt,
    )

    private fun toMemberDto(m: TeamMember, u: User?) = TeamMemberDto(
        userId = m.userId,
        displayName = u?.effectiveName ?: "Atleta",
        photoUrl = u?.photoUrl,
        role = m.role,
        status = m.status,
        jerseyNumber = m.jerseyNumber,
        joinedAt = m.joinedAt,
        gender = u?.gender,
    )
}
