package com.sportsapp.championship

import com.sportsapp.auth.UserRepository
import com.sportsapp.auth.domain.User
import com.sportsapp.auth.domain.effectiveName
import com.sportsapp.catalog.SportPositionRepository
import com.sportsapp.catalog.SportRepository
import com.sportsapp.championship.domain.*
import com.sportsapp.championship.dto.*
import com.sportsapp.common.Errors
import com.sportsapp.match.MatchService
import com.sportsapp.match.dto.MatchDto
import com.sportsapp.team.TeamMemberRepository
import com.sportsapp.team.TeamRepository
import com.sportsapp.team.TeamService
import com.sportsapp.team.domain.MembershipStatus
import com.sportsapp.team.domain.Team
import com.sportsapp.team.domain.TeamMember
import com.sportsapp.team.domain.TeamMemberRole
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class ChampionshipService(
    private val championships: ChampionshipRepository,
    private val staff: ChampionshipStaffRepository,
    private val teamEntries: ChampionshipTeamEntryRepository,
    private val rosterEntries: ChampionshipRosterEntryRepository,
    private val teams: TeamRepository,
    private val members: TeamMemberRepository,
    private val users: UserRepository,
    private val sports: SportRepository,
    private val positions: SportPositionRepository,
    private val teamService: TeamService,
    private val matchService: MatchService,
    private val events: ApplicationEventPublisher,
) {
    companion object {
        const val MAX_STAFF = 8
    }

    @Transactional
    fun create(actorId: UUID, req: CreateChampionshipRequest): ChampionshipDto {
        val actor = users.findById(actorId).orElseThrow { Errors.notFound("Usuario") }
        if (!actor.onboardingCompleted) {
            throw Errors.forbidden("ONBOARDING_REQUIRED", "Complete seu cadastro antes de criar um campeonato.")
        }
        if (!actor.isCoach) {
            throw Errors.forbidden(
                "ROLE_REQUIRED", "Apenas tecnicos podem criar campeonatos.",
                mapOf("requiredRole" to "COACH"),
            )
        }
        val sport = sports.findByCodeAndIsActiveTrue(req.sportCode)
            ?: throw Errors.unprocessable("UNKNOWN_SPORT", "Esporte invalido ou indisponivel.")
        if (req.maxRosterSize < req.minRosterSize) {
            throw Errors.unprocessable("ROSTER_RANGE_INVALID", "O maximo de inscritos nao pode ser menor que o minimo.")
        }
        if (req.doubleRoundRobin && req.format == ChampionshipFormat.KNOCKOUT) {
            throw Errors.unprocessable(
                "INVALID_FORMAT_OPTION",
                "Ida e volta nao faz sentido em campeonato de mata-mata puro.",
            )
        }
        if (!req.autoStartKnockoutPhase && req.format != ChampionshipFormat.GROUP_KNOCKOUT) {
            throw Errors.unprocessable(
                "INVALID_FORMAT_OPTION",
                "autoStartKnockoutPhase so faz sentido em campeonato de grupos + mata-mata.",
            )
        }

        val championship = championships.save(
            Championship(
                name = req.name.trim(),
                sportId = sport.id!!,
                logoUrl = req.logoUrl,
                minRosterSize = req.minRosterSize,
                maxRosterSize = req.maxRosterSize,
                format = req.format,
                doubleRoundRobin = req.doubleRoundRobin,
                autoStartKnockoutPhase = req.autoStartKnockoutPhase,
                createdBy = actorId,
            )
        )
        // Criador vira ADMIN na mesma transacao.
        staff.save(ChampionshipStaff(championshipId = championship.id, userId = actorId, role = ChampionshipRole.ADMIN))

        return toDto(championship, sport.code)
    }

    @Transactional(readOnly = true)
    fun detail(championshipId: UUID): ChampionshipDetailDto {
        val championship = loadChampionship(championshipId)
        val sportCode = sportCodeOf(championship)

        val staffRows = staff.findByChampionshipId(championshipId)
        val staffUsers = users.findAllById(staffRows.map { it.userId }).associateBy { it.id }

        val entryRows = teamEntries.findByChampionshipId(championshipId)
        val teamRows = teams.findAllById(entryRows.map { it.teamId }).associateBy { it.id }
        val rosterCounts = rosterEntries.findByChampionshipId(championshipId).groupingBy { it.teamId }.eachCount()

        return ChampionshipDetailDto(
            championship = toDto(championship, sportCode),
            staff = staffRows.map { s -> toStaffDto(s, staffUsers[s.userId]) },
            teams = entryRows.map { e -> toEntryDto(e, teamRows[e.teamId], rosterCounts[e.teamId] ?: 0) },
        )
    }

    @Transactional
    fun addModerator(championshipId: UUID, actorId: UUID, req: AddModeratorRequest): ChampionshipStaffDto {
        loadChampionship(championshipId)
        requireAdmin(championshipId, actorId)

        val target = users.findById(req.userId).orElseThrow { Errors.notFound("Usuario") }
        if (staff.findByChampionshipIdAndUserId(championshipId, req.userId) != null) {
            throw Errors.conflict("ALREADY_CHAMPIONSHIP_STAFF", "Este usuario ja faz parte da comissao.")
        }
        if (staff.countByChampionshipId(championshipId) >= MAX_STAFF) {
            throw Errors.conflict(
                "CHAMPIONSHIP_STAFF_LIMIT_REACHED",
                "A comissao do campeonato tem limite de $MAX_STAFF pessoas.",
                mapOf("limit" to MAX_STAFF),
            )
        }

        val saved = staff.save(
            ChampionshipStaff(championshipId = championshipId, userId = req.userId, role = ChampionshipRole.MODERATOR)
        )
        return toStaffDto(saved, target)
    }

    @Transactional
    fun removeModerator(championshipId: UUID, actorId: UUID, targetUserId: UUID) {
        loadChampionship(championshipId)
        requireAdmin(championshipId, actorId)

        val target = staff.findByChampionshipIdAndUserId(championshipId, targetUserId)
            ?: throw Errors.notFound("Membro da comissao")
        if (target.role == ChampionshipRole.ADMIN) {
            throw Errors.conflict("CANNOT_REMOVE_ADMIN", "Nao e possivel remover o administrador do campeonato.")
        }
        staff.delete(target)
    }

    @Transactional
    fun inviteTeam(championshipId: UUID, actorId: UUID, req: InviteTeamRequest): ChampionshipTeamEntryDto {
        val championship = loadChampionship(championshipId)
        requireStaff(championshipId, actorId)
        requireRegistrationOpen(championship)

        val team = teams.findByIdAndDeletedAtIsNull(req.teamId)
            ?: throw Errors.unprocessable("UNKNOWN_TEAM", "Equipe nao encontrada.")
        if (team.isTemporary) {
            throw Errors.unprocessable(
                "CANNOT_INVITE_TEMPORARY_TEAM",
                "Time temporario nao pode ser convidado, so criado direto pelo campeonato.",
            )
        }
        if (team.sportId != championship.sportId) {
            throw Errors.unprocessable("SPORT_MISMATCH", "Equipe joga esporte diferente do campeonato.")
        }

        val existing = teamEntries.findByChampionshipIdAndTeamId(championshipId, req.teamId)
        if (existing != null &&
            existing.status != ChampionshipTeamStatus.DECLINED &&
            existing.status != ChampionshipTeamStatus.REVOKED
        ) {
            throw Errors.conflict("TEAM_ALREADY_INVITED", "Este time ja foi convidado ou ja esta inscrito.")
        }

        val entry = existing?.apply {
            status = ChampionshipTeamStatus.PENDING
            invitedBy = actorId
            respondedBy = null
            respondedAt = null
        } ?: ChampionshipTeamEntry(championshipId = championshipId, teamId = req.teamId, invitedBy = actorId)

        val saved = teamEntries.save(entry)
        events.publishEvent(ChampionshipTeamInviteEvent(championshipId, req.teamId))
        return toEntryDto(saved, team, 0)
    }

    @Transactional
    fun respondToInvite(
        championshipId: UUID,
        teamId: UUID,
        actorId: UUID,
        req: RespondToInviteRequest,
    ): ChampionshipTeamEntryDto {
        loadChampionship(championshipId)
        teamService.requireStaff(teamId, actorId)

        val entry = teamEntries.findByChampionshipIdAndTeamId(championshipId, teamId)
            ?: throw Errors.notFound("Convite")
        if (entry.status != ChampionshipTeamStatus.PENDING) {
            throw Errors.conflict("INVITE_NOT_PENDING", "Este convite ja foi respondido.")
        }

        entry.status = if (req.accept) ChampionshipTeamStatus.ACCEPTED else ChampionshipTeamStatus.DECLINED
        entry.respondedBy = actorId
        entry.respondedAt = Instant.now()
        val saved = teamEntries.save(entry)
        events.publishEvent(ChampionshipTeamInviteRespondedEvent(championshipId, teamId, req.accept))

        val team = teams.findById(teamId).orElse(null)
        return toEntryDto(saved, team, 0)
    }

    @Transactional(readOnly = true)
    fun pendingInvitesForTeam(teamId: UUID, actorId: UUID): List<PendingChampionshipInviteDto> {
        teamService.requireStaff(teamId, actorId)

        val entries = teamEntries.findByTeamIdAndStatus(teamId, ChampionshipTeamStatus.PENDING)
        val championshipById = championships.findAllById(entries.map { it.championshipId }).associateBy { it.id }
        return entries.mapNotNull { e ->
            championshipById[e.championshipId]?.let { c ->
                PendingChampionshipInviteDto(championshipId = c.id, championshipName = c.name, invitedAt = e.createdAt)
            }
        }
    }

    @Transactional
    fun createTemporaryTeam(championshipId: UUID, actorId: UUID, req: CreateTemporaryTeamRequest): ChampionshipTeamEntryDto {
        val championship = loadChampionship(championshipId)
        requireStaff(championshipId, actorId)
        requireRegistrationOpen(championship)

        if (req.players.size < championship.minRosterSize || req.players.size > championship.maxRosterSize) {
            throw Errors.unprocessable(
                "ROSTER_SIZE_OUT_OF_RANGE",
                "O time precisa ter entre ${championship.minRosterSize} e ${championship.maxRosterSize} jogadores.",
            )
        }

        val team = teams.save(
            Team(
                name = req.name.trim(),
                sportId = championship.sportId,
                logoUrl = req.logoUrl,
                ownerUserId = actorId,
                isTemporary = true,
                tempForChampionshipId = championshipId,
            )
        )
        // Sem isso ninguem consegue escalar/finalizar partida desse time — quem criou vira o "tecnico".
        members.save(
            TeamMember(teamId = team.id, userId = actorId, role = TeamMemberRole.HEAD_COACH, status = MembershipStatus.ACTIVE)
        )

        req.players.forEach { p ->
            val positionId = p.positionCode?.let { code ->
                positions.findBySportIdAndCode(championship.sportId, code)?.id
                    ?: throw Errors.unprocessable("UNKNOWN_POSITION", "Posicao invalida para este esporte.")
            }
            // Jogador sem conta/login — mesma forma de "usuario sem credencial" que anonymize_user ja deixa.
            val player = users.save(User(displayName = p.displayName.trim(), isAthlete = true))
            members.save(
                TeamMember(
                    teamId = team.id,
                    userId = player.id,
                    role = TeamMemberRole.ATHLETE,
                    status = MembershipStatus.ACTIVE,
                    jerseyNumber = p.jerseyNumber,
                    positionId = positionId,
                )
            )
            rosterEntries.save(ChampionshipRosterEntry(championshipId = championshipId, teamId = team.id, userId = player.id))
        }

        // Time temporario nao tem "outro lado" pra aceitar — ja nasce inscrito.
        val entry = teamEntries.save(
            ChampionshipTeamEntry(
                championshipId = championshipId,
                teamId = team.id,
                status = ChampionshipTeamStatus.ACCEPTED,
                invitedBy = actorId,
                respondedBy = actorId,
                respondedAt = Instant.now(),
            )
        )

        return toEntryDto(entry, team, req.players.size)
    }

    @Transactional
    fun setRoster(championshipId: UUID, teamId: UUID, actorId: UUID, req: SetRosterRequest): List<UUID> {
        val championship = loadChampionship(championshipId)
        val team = teams.findByIdAndDeletedAtIsNull(teamId) ?: throw Errors.notFound("Equipe")
        if (team.isTemporary) {
            throw Errors.unprocessable("TEMPORARY_TEAM_ROSTER_FIXED", "Elenco de time temporario e definido na criacao.")
        }
        requireRegistrationOpen(championship)
        teamService.requireStaff(teamId, actorId)

        requireAcceptedEntry(championshipId, teamId)

        val distinctIds = req.userIds.distinct()
        if (distinctIds.size < championship.minRosterSize || distinctIds.size > championship.maxRosterSize) {
            throw Errors.unprocessable(
                "ROSTER_SIZE_OUT_OF_RANGE",
                "O elenco inscrito precisa ter entre ${championship.minRosterSize} e ${championship.maxRosterSize} atletas.",
            )
        }
        distinctIds.forEach { userId ->
            val membership = members.findByTeamIdAndUserId(teamId, userId)
            if (membership == null || membership.status != MembershipStatus.ACTIVE) {
                throw Errors.unprocessable("NOT_TEAM_MEMBER", "Atleta nao pertence a esta equipe.")
            }
        }

        rosterEntries.deleteByChampionshipIdAndTeamId(championshipId, teamId)
        distinctIds.forEach { userId ->
            rosterEntries.save(ChampionshipRosterEntry(championshipId = championshipId, teamId = teamId, userId = userId))
        }
        return distinctIds
    }

    @Transactional
    fun createMatch(championshipId: UUID, actorId: UUID, req: CreateChampionshipMatchRequest): MatchDto {
        val championship = loadChampionship(championshipId)
        requireStaff(championshipId, actorId)
        // Rascunhar confrontos e permitido em REGISTRATION ou IN_PROGRESS — so nao depois de FINISHED.
        if (championship.status == ChampionshipStatus.FINISHED) {
            throw Errors.conflict("CHAMPIONSHIP_FINISHED", "Campeonato finalizado nao aceita novas partidas.")
        }
        if (req.homeTeamId == req.awayTeamId) {
            throw Errors.unprocessable("SAME_TEAM", "Uma equipe nao pode jogar contra si mesma.")
        }
        requireAcceptedEntry(championshipId, req.homeTeamId)
        requireAcceptedEntry(championshipId, req.awayTeamId)

        return matchService.createChampionshipMatch(
            championshipId = championshipId,
            sportId = championship.sportId,
            homeTeamId = req.homeTeamId,
            awayTeamId = req.awayTeamId,
            actorId = actorId,
            scheduledAt = req.scheduledAt,
            location = req.location,
        )
    }

    @Transactional(readOnly = true)
    fun listMatches(championshipId: UUID): List<MatchDto> {
        loadChampionship(championshipId)
        return matchService.listForChampionship(championshipId)
    }

    private fun requireAcceptedEntry(championshipId: UUID, teamId: UUID) {
        val entry = teamEntries.findByChampionshipIdAndTeamId(championshipId, teamId)
        if (entry == null || entry.status != ChampionshipTeamStatus.ACCEPTED) {
            throw Errors.conflict("TEAM_NOT_ACCEPTED", "Esta equipe ainda nao esta inscrita e aceita neste campeonato.")
        }
    }

    @Transactional
    fun start(championshipId: UUID, actorId: UUID): ChampionshipDto {
        val championship = loadChampionship(championshipId)
        requireAdmin(championshipId, actorId)
        if (championship.status != ChampionshipStatus.REGISTRATION) {
            throw Errors.conflict("CHAMPIONSHIP_ALREADY_STARTED", "Este campeonato ja foi iniciado.")
        }
        championship.status = ChampionshipStatus.IN_PROGRESS
        return toDto(championship, sportCodeOf(championship))
    }

    @Transactional
    fun finish(championshipId: UUID, actorId: UUID): ChampionshipDto {
        val championship = loadChampionship(championshipId)
        requireAdmin(championshipId, actorId)
        if (championship.status != ChampionshipStatus.IN_PROGRESS) {
            throw Errors.conflict("CHAMPIONSHIP_NOT_IN_PROGRESS", "So e possivel finalizar um campeonato em andamento.")
        }
        championship.status = ChampionshipStatus.FINISHED
        return toDto(championship, sportCodeOf(championship))
    }

    @Transactional
    fun delete(championshipId: UUID, actorId: UUID, confirmed: Boolean) {
        val championship = loadChampionship(championshipId)
        requireAdmin(championshipId, actorId)

        when (championship.status) {
            // Estado terminal: nem com confirmacao. O valor do campeonato e ser historico permanente.
            ChampionshipStatus.FINISHED ->
                throw Errors.conflict("CHAMPIONSHIP_FINISHED", "Campeonato finalizado nao pode ser excluido.")
            ChampionshipStatus.IN_PROGRESS ->
                if (!confirmed) {
                    throw Errors.conflict("CONFIRMATION_REQUIRED", "Campeonato em andamento. Confirme a exclusao.")
                }
            ChampionshipStatus.REGISTRATION -> {}
        }
        championship.deletedAt = Instant.now()
    }

    private fun loadChampionship(id: UUID): Championship =
        championships.findByIdAndDeletedAtIsNull(id) ?: throw Errors.notFound("Campeonato")

    private fun requireAdmin(championshipId: UUID, actorId: UUID): ChampionshipStaff {
        val s = staff.findByChampionshipIdAndUserId(championshipId, actorId)
        if (s == null || s.role != ChampionshipRole.ADMIN) {
            throw Errors.forbidden("NOT_CHAMPIONSHIP_ADMIN", "Apenas o administrador do campeonato pode fazer isso.")
        }
        return s
    }

    /** Nao-privado: reaproveitado por ChampionshipDrawService. */
    fun requireStaff(championshipId: UUID, actorId: UUID): ChampionshipStaff =
        staff.findByChampionshipIdAndUserId(championshipId, actorId)
            ?: throw Errors.forbidden("NOT_CHAMPIONSHIP_STAFF", "Apenas a comissao do campeonato pode fazer isso.")

    private fun requireRegistrationOpen(championship: Championship) {
        if (championship.status != ChampionshipStatus.REGISTRATION) {
            throw Errors.conflict("REGISTRATION_CLOSED", "Inscricoes deste campeonato ja estao fechadas.")
        }
    }

    private fun sportCodeOf(c: Championship) = sports.findById(c.sportId).map { it.code }.orElse("UNKNOWN")

    private fun toDto(c: Championship, sportCode: String) = ChampionshipDto(
        id = c.id, name = c.name, sportCode = sportCode, logoUrl = c.logoUrl,
        minRosterSize = c.minRosterSize, maxRosterSize = c.maxRosterSize,
        format = c.format, doubleRoundRobin = c.doubleRoundRobin,
        autoStartKnockoutPhase = c.autoStartKnockoutPhase,
        status = c.status, createdAt = c.createdAt,
    )

    private fun toStaffDto(s: ChampionshipStaff, u: User?) = ChampionshipStaffDto(
        userId = s.userId, displayName = u?.effectiveName ?: "Usuario", role = s.role, addedAt = s.addedAt,
    )

    private fun toEntryDto(e: ChampionshipTeamEntry, team: Team?, rosterCount: Int) = ChampionshipTeamEntryDto(
        teamId = e.teamId, teamName = team?.name ?: "Equipe", isTemporary = team?.isTemporary ?: false,
        status = e.status, rosterCount = rosterCount, createdAt = e.createdAt, respondedAt = e.respondedAt,
    )
}
