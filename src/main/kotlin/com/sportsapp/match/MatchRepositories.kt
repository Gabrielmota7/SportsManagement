package com.sportsapp.match

import com.sportsapp.match.domain.Match
import com.sportsapp.match.domain.MatchParticipant
import com.sportsapp.match.domain.VotingStatus
import org.springframework.data.jpa.repository.JpaRepository
import java.time.Instant
import java.util.UUID

interface MatchRepository : JpaRepository<Match, UUID> {
    fun findByHomeTeamIdOrAwayTeamIdOrderByScheduledAtDesc(homeTeamId: UUID, awayTeamId: UUID): List<Match>
    fun findByChampionshipIdOrderByScheduledAtDesc(championshipId: UUID): List<Match>

    /** Guarda contra sorteio duplicado: se ja existe qualquer partida, nao sorteia de novo. */
    fun existsByChampionshipId(championshipId: UUID): Boolean

    /** Alimenta o job que fecha janelas de votação vencidas. Usa o idx_matches_voting da V1. */
    fun findByVotingStatusAndVotingClosesAtBefore(votingStatus: VotingStatus, cutoff: Instant): List<Match>
}

interface MatchParticipantRepository : JpaRepository<MatchParticipant, UUID> {
    fun findByMatchId(matchId: UUID): List<MatchParticipant>
    fun findByMatchIdAndUserId(matchId: UUID, userId: UUID): MatchParticipant?
}
