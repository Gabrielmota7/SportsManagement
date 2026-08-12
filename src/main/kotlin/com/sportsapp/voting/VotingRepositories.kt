package com.sportsapp.voting

import com.sportsapp.voting.domain.MatchRatingSummary
import com.sportsapp.voting.domain.MatchRatingSummaryId
import com.sportsapp.voting.domain.PerformanceVote
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface PerformanceVoteRepository : JpaRepository<PerformanceVote, UUID> {
    fun findByMatchIdAndVoterUserIdAndTargetUserId(matchId: UUID, voterUserId: UUID, targetUserId: UUID): PerformanceVote?
    fun findByMatchIdAndTargetUserId(matchId: UUID, targetUserId: UUID): List<PerformanceVote>
}

interface MatchRatingSummaryRepository : JpaRepository<MatchRatingSummary, MatchRatingSummaryId> {
    @Query("select s from MatchRatingSummary s where s.id.matchId = :matchId")
    fun findByMatchId(@Param("matchId") matchId: UUID): List<MatchRatingSummary>
}
