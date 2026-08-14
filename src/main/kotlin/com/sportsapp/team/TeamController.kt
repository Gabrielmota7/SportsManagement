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
@RequestMapping("/api/v1")
class TeamController(
    private val teamService: TeamService,
    private val inviteService: InviteService,
) {

    /** GET /api/v1/users/me/teams — aba "Meus times". Exclui time temporario de campeonato. */
    @GetMapping("/users/me/teams")
    fun myTeams(): List<MyTeamDto> = teamService.myTeams(CurrentUser.id())

    /** POST /api/v1/teams */
    @PostMapping("/teams")
    fun create(@Valid @RequestBody body: CreateTeamRequest): ResponseEntity<TeamDto> {
        val team = teamService.create(CurrentUser.id(), body)
        return ResponseEntity.created(URI.create("/api/v1/teams/${team.id}")).body(team)
    }

    /** GET /api/v1/teams/{teamId} — resposta varia conforme quem consulta. */
    @GetMapping("/teams/{teamId}")
    fun detail(@PathVariable teamId: UUID): TeamDetailDto =
        teamService.detail(teamId, CurrentUser.id())

    /** GET /api/v1/teams/search?q=&sportCode= — acha time de terceiros pra convidar pra campeonato. */
    @GetMapping("/teams/search")
    fun search(@RequestParam q: String, @RequestParam(required = false) sportCode: String?): List<TeamSearchResultDto> =
        teamService.searchTeams(q, sportCode)

    /** POST /api/v1/teams/{teamId}/invite-link */
    @PostMapping("/teams/{teamId}/invite-link")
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
    @PostMapping("/teams/{teamId}/join")
    fun join(
        @PathVariable teamId: UUID,
        @Valid @RequestBody body: JoinTeamRequest,
    ): ResponseEntity<JoinTeamResponse> {
        val result = inviteService.join(teamId, CurrentUser.id(), body)
        val status = if (result.alreadyMember) HttpStatus.OK else HttpStatus.CREATED
        return ResponseEntity.status(status).body(result)
    }

    /** GET /api/v1/teams/{teamId}/achievements — colocacoes em campeonatos do proprio app, so o sistema grava. */
    @GetMapping("/teams/{teamId}/achievements")
    fun achievements(@PathVariable teamId: UUID): List<TeamAchievementDto> =
        teamService.achievementsForTeam(teamId)

    /**
     * GET /api/v1/team-invites/{token}/preview — resolve o token do deep link
     * pra time/nome antes do app decidir entrar. Nao consome o convite.
     */
    @GetMapping("/team-invites/{token}/preview")
    fun previewInvite(@PathVariable token: String): InvitePreviewDto = inviteService.preview(token)

    /** GET /api/v1/teams/{teamId}/members/pending — fila de aprovacao, staff-only. */
    @GetMapping("/teams/{teamId}/members/pending")
    fun pendingMembers(@PathVariable teamId: UUID): List<TeamMemberDto> =
        teamService.listPendingMembers(teamId, CurrentUser.id())

    /** POST /api/v1/teams/{teamId}/members/{userId}/approve — staff-only. */
    @PostMapping("/teams/{teamId}/members/{userId}/approve")
    fun approveMember(@PathVariable teamId: UUID, @PathVariable userId: UUID): TeamMemberDto =
        teamService.approveMember(teamId, userId, CurrentUser.id())

    /** POST /api/v1/teams/{teamId}/members/{userId}/reject — staff-only. */
    @PostMapping("/teams/{teamId}/members/{userId}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun rejectMember(@PathVariable teamId: UUID, @PathVariable userId: UUID) {
        teamService.rejectMember(teamId, userId, CurrentUser.id())
    }
}
