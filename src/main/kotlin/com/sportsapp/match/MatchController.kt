package com.sportsapp.match

import com.sportsapp.auth.CurrentUser
import com.sportsapp.match.dto.*
import jakarta.validation.Valid
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.net.URI
import java.time.Instant
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
class MatchController(private val matchService: MatchService) {

    /** POST /api/v1/teams/{teamId}/matches — a equipe da URL vira mandante. */
    @PostMapping("/teams/{teamId}/matches")
    fun create(
        @PathVariable teamId: UUID,
        @Valid @RequestBody body: CreateMatchRequest,
    ): ResponseEntity<MatchDto> {
        val match = matchService.create(teamId, CurrentUser.id(), body)
        return ResponseEntity.created(URI.create("/api/v1/matches/${match.id}")).body(match)
    }

    /** GET /api/v1/teams/{teamId}/matches */
    @GetMapping("/teams/{teamId}/matches")
    fun listForTeam(@PathVariable teamId: UUID): List<MatchDto> =
        matchService.listForTeam(teamId)

    /**
     * GET /api/v1/users/me/matches?from=&to= — agenda unificada de todos os times
     * do usuario. Sem isso a Home faria um GET por time e ordenaria no client.
     */
    @GetMapping("/users/me/matches")
    fun myAgenda(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) from: Instant?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) to: Instant?,
    ): List<MatchDto> = matchService.agendaFor(CurrentUser.id(), from, to)

    /** GET /api/v1/matches/{matchId} — escalacao so aparece para quem e da equipe. */
    @GetMapping("/matches/{matchId}")
    fun detail(@PathVariable matchId: UUID): MatchDetailDto =
        matchService.detail(matchId, CurrentUser.id())

    /** PUT /api/v1/matches/{matchId}/lineup */
    @PutMapping("/matches/{matchId}/lineup")
    fun setLineup(
        @PathVariable matchId: UUID,
        @Valid @RequestBody body: SetLineupRequest,
    ): List<MatchParticipantDto> = matchService.setLineup(matchId, CurrentUser.id(), body)

    /** POST /api/v1/matches/{matchId}/finish */
    @PostMapping("/matches/{matchId}/finish")
    fun finish(
        @PathVariable matchId: UUID,
        @Valid @RequestBody body: FinishMatchRequest,
    ): MatchDto = matchService.finish(matchId, CurrentUser.id(), body)
}
