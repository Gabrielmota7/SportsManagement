package com.sportsapp.voting

import com.sportsapp.auth.CurrentUser
import com.sportsapp.voting.dto.CastVoteRequest
import com.sportsapp.voting.dto.MatchRatingSummaryDto
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/v1/matches/{matchId}")
class VotingController(private val votingService: VotingService) {

    /** POST /api/v1/matches/{matchId}/votes */
    @PostMapping("/votes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun castVote(@PathVariable matchId: UUID, @Valid @RequestBody body: CastVoteRequest) {
        votingService.castVote(matchId, CurrentUser.id(), body)
    }

    /** GET /api/v1/matches/{matchId}/ratings — resumo agregado, nunca os votos individuais. */
    @GetMapping("/ratings")
    fun ratings(@PathVariable matchId: UUID): List<MatchRatingSummaryDto> =
        votingService.ratingsForMatch(matchId, CurrentUser.id())
}
