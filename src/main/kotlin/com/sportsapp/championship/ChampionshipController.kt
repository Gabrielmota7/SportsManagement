package com.sportsapp.championship

import com.sportsapp.auth.CurrentUser
import com.sportsapp.championship.dto.*
import com.sportsapp.match.dto.MatchDto
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.net.URI
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
class ChampionshipController(
    private val championshipService: ChampionshipService,
    private val drawService: ChampionshipDrawService,
) {

    /** POST /api/v1/championships — criador vira ADMIN */
    @PostMapping("/championships")
    fun create(@Valid @RequestBody body: CreateChampionshipRequest): ResponseEntity<ChampionshipDto> {
        val championship = championshipService.create(CurrentUser.id(), body)
        return ResponseEntity.created(URI.create("/api/v1/championships/${championship.id}")).body(championship)
    }

    /** GET /api/v1/users/me/championships — aba "Meus campeonatos", com o papel do usuario em cada um. */
    @GetMapping("/users/me/championships")
    fun myChampionships(): List<MyChampionshipDto> = championshipService.myChampionships(CurrentUser.id())

    @GetMapping("/championships/{id}")
    fun detail(@PathVariable id: UUID): ChampionshipDetailDto = championshipService.detail(id)

    /** DELETE /api/v1/championships/{id}?confirm=true — comportamento varia por status, ver README */
    @DeleteMapping("/championships/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun delete(@PathVariable id: UUID, @RequestParam(defaultValue = "false") confirm: Boolean) {
        championshipService.delete(id, CurrentUser.id(), confirm)
    }

    @PostMapping("/championships/{id}/start")
    fun start(@PathVariable id: UUID): ChampionshipDto = championshipService.start(id, CurrentUser.id())

    /** Estado terminal — sem endpoint de volta. */
    @PostMapping("/championships/{id}/finish")
    fun finish(@PathVariable id: UUID): ChampionshipDto = championshipService.finish(id, CurrentUser.id())

    @PostMapping("/championships/{id}/moderators")
    @ResponseStatus(HttpStatus.CREATED)
    fun addModerator(
        @PathVariable id: UUID,
        @Valid @RequestBody body: AddModeratorRequest,
    ): ChampionshipStaffDto = championshipService.addModerator(id, CurrentUser.id(), body)

    @DeleteMapping("/championships/{id}/moderators/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun removeModerator(@PathVariable id: UUID, @PathVariable userId: UUID) {
        championshipService.removeModerator(id, CurrentUser.id(), userId)
    }

    /** POST /api/v1/championships/{id}/teams/invite — so a comissao do campeonato convida */
    @PostMapping("/championships/{id}/teams/invite")
    @ResponseStatus(HttpStatus.CREATED)
    fun inviteTeam(
        @PathVariable id: UUID,
        @Valid @RequestBody body: InviteTeamRequest,
    ): ChampionshipTeamEntryDto = championshipService.inviteTeam(id, CurrentUser.id(), body)

    /** POST /api/v1/championships/{id}/teams/{teamId}/respond — so a comissao do time convidado */
    @PostMapping("/championships/{id}/teams/{teamId}/respond")
    fun respond(
        @PathVariable id: UUID,
        @PathVariable teamId: UUID,
        @Valid @RequestBody body: RespondToInviteRequest,
    ): ChampionshipTeamEntryDto = championshipService.respondToInvite(id, teamId, CurrentUser.id(), body)

    /** POST /api/v1/championships/{id}/temporary-teams — cria o time E ja inscreve o elenco */
    @PostMapping("/championships/{id}/temporary-teams")
    @ResponseStatus(HttpStatus.CREATED)
    fun createTemporaryTeam(
        @PathVariable id: UUID,
        @Valid @RequestBody body: CreateTemporaryTeamRequest,
    ): ChampionshipTeamEntryDto = championshipService.createTemporaryTeam(id, CurrentUser.id(), body)

    /** PUT /api/v1/championships/{id}/teams/{teamId}/roster — so pra time real; tecnico escolhe */
    @PutMapping("/championships/{id}/teams/{teamId}/roster")
    fun setRoster(
        @PathVariable id: UUID,
        @PathVariable teamId: UUID,
        @Valid @RequestBody body: SetRosterRequest,
    ): List<UUID> = championshipService.setRoster(id, teamId, CurrentUser.id(), body)

    /** GET /api/v1/teams/{teamId}/championship-invites — substitui notificacao push por enquanto */
    @GetMapping("/teams/{teamId}/championship-invites")
    fun pendingInvites(@PathVariable teamId: UUID): List<PendingChampionshipInviteDto> =
        championshipService.pendingInvitesForTeam(teamId, CurrentUser.id())

    /** POST /api/v1/championships/{id}/matches — criacao manual, so entre times ACCEPTED */
    @PostMapping("/championships/{id}/matches")
    @ResponseStatus(HttpStatus.CREATED)
    fun createMatch(
        @PathVariable id: UUID,
        @Valid @RequestBody body: CreateChampionshipMatchRequest,
    ): MatchDto = championshipService.createMatch(id, CurrentUser.id(), body)

    @GetMapping("/championships/{id}/matches")
    fun listMatches(@PathVariable id: UUID): List<MatchDto> = championshipService.listMatches(id)

    /** POST /api/v1/championships/{id}/draw — so uma vez; liga ou mata-mata conforme o format */
    @PostMapping("/championships/{id}/draw")
    fun draw(
        @PathVariable id: UUID,
        @Valid @RequestBody body: TriggerDrawRequest,
    ): DrawResultDto = drawService.draw(id, CurrentUser.id(), body)

    /** GET /api/v1/championships/{id}/bracket — so campeonato KNOCKOUT ou GROUP_KNOCKOUT */
    @GetMapping("/championships/{id}/bracket")
    fun bracket(@PathVariable id: UUID): BracketDto = drawService.bracket(id)

    /**
     * POST /api/v1/championships/{id}/draw-knockout — gera a fase final a partir da
     * classificacao dos grupos. Sempre disponivel (inofensivo com autoStartKnockoutPhase
     * ligado, por causa da guarda de KNOCKOUT_ALREADY_STARTED); e o unico jeito de avancar
     * quando autoStartKnockoutPhase = false.
     */
    @PostMapping("/championships/{id}/draw-knockout")
    fun drawKnockout(@PathVariable id: UUID): DrawResultDto = drawService.startKnockoutPhase(id, CurrentUser.id())

    /** GET /api/v1/championships/{id}/standings — LEAGUE (1 tabela) e GROUP_KNOCKOUT (1 por grupo); KNOCKOUT nao tem */
    @GetMapping("/championships/{id}/standings")
    fun standings(@PathVariable id: UUID): List<GroupStandingsDto> = drawService.groupStandings(id)

    /** POST /api/v1/championships/{id}/awards — so depois de FINISHED, so comissao */
    @PostMapping("/championships/{id}/awards")
    @ResponseStatus(HttpStatus.CREATED)
    fun createAward(
        @PathVariable id: UUID,
        @Valid @RequestBody body: CreateAwardRequest,
    ): ChampionshipAwardDto = championshipService.createAward(id, CurrentUser.id(), body)

    @GetMapping("/championships/{id}/awards")
    fun listAwards(@PathVariable id: UUID): List<ChampionshipAwardDto> = championshipService.listAwards(id)
}
