package com.sportsapp.team

import com.sportsapp.auth.CurrentUser
import com.sportsapp.team.dto.*
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.net.URI
import java.util.UUID

@RestController
@RequestMapping("/api/v1/teams")
class TeamController(
    private val teamService: TeamService,
    private val inviteService: InviteService,
) {

    /** POST /api/v1/teams */
    @PostMapping
    fun create(@Valid @RequestBody body: CreateTeamRequest): ResponseEntity<TeamDto> {
        val team = teamService.create(CurrentUser.id(), body)
        return ResponseEntity.created(URI.create("/api/v1/teams/${team.id}")).body(team)
    }

    /** GET /api/v1/teams/{teamId} — resposta varia conforme quem consulta. */
    @GetMapping("/{teamId}")
    fun detail(@PathVariable teamId: UUID): TeamDetailDto =
        teamService.detail(teamId, CurrentUser.id())

    /** POST /api/v1/teams/{teamId}/invite-link */
    @PostMapping("/{teamId}/invite-link")
    @ResponseStatus(HttpStatus.CREATED)
    fun createInvite(
        @PathVariable teamId: UUID,
        @Valid @RequestBody(required = false) body: CreateInviteRequest?,
    ): InviteDto = inviteService.create(teamId, CurrentUser.id(), body ?: CreateInviteRequest())

    /**
     * POST /api/v1/teams/{teamId}/join
     * O token vai no BODY, nunca na URL: URL entra em log de acesso,
     * em referer e no historico do navegador.
     */
    @PostMapping("/{teamId}/join")
    fun join(
        @PathVariable teamId: UUID,
        @Valid @RequestBody body: JoinTeamRequest,
    ): ResponseEntity<JoinTeamResponse> {
        val result = inviteService.join(teamId, CurrentUser.id(), body)
        val status = if (result.alreadyMember) HttpStatus.OK else HttpStatus.CREATED
        return ResponseEntity.status(status).body(result)
    }

    /** GET /api/v1/teams/{teamId}/achievements — colocacoes em campeonatos do proprio app, so o sistema grava. */
    @GetMapping("/{teamId}/achievements")
    fun achievements(@PathVariable teamId: UUID): List<TeamAchievementDto> =
        teamService.achievementsForTeam(teamId)
}
