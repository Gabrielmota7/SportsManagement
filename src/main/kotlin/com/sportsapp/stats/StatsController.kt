package com.sportsapp.stats

import com.sportsapp.auth.CurrentUser
import com.sportsapp.stats.dto.MatchPlayerStatDto
import com.sportsapp.stats.dto.SetMatchStatsRequest
import com.sportsapp.stats.dto.StatLeaderboardDto
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
class StatsController(private val statsService: StatsService) {

    /** PUT /api/v1/matches/{matchId}/stats — so partida FINISHED, so comissao de uma das equipes. */
    @PutMapping("/matches/{matchId}/stats")
    fun setStats(
        @PathVariable matchId: UUID,
        @Valid @RequestBody body: SetMatchStatsRequest,
    ): List<MatchPlayerStatDto> = statsService.setStats(matchId, CurrentUser.id(), body)

    /** GET /api/v1/matches/{matchId}/stats — so quem e membro de uma das equipes. */
    @GetMapping("/matches/{matchId}/stats")
    fun statsForMatch(@PathVariable matchId: UUID): List<MatchPlayerStatDto> =
        statsService.statsForMatch(matchId, CurrentUser.id())

    /** GET /api/v1/championships/{id}/leaderboards — ranking por estatistica rankeavel do esporte. */
    @GetMapping("/championships/{championshipId}/leaderboards")
    fun leaderboards(@PathVariable championshipId: UUID): List<StatLeaderboardDto> =
        statsService.leaderboardsForChampionship(championshipId)
}
