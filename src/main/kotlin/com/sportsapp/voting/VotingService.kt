package com.sportsapp.voting

import com.sportsapp.common.Errors
import com.sportsapp.match.MatchParticipantRepository
import com.sportsapp.match.MatchRepository
import com.sportsapp.match.domain.LineupRole
import com.sportsapp.match.domain.MatchStatus
import com.sportsapp.match.domain.VotingStatus
import com.sportsapp.rating.RatingCalculator
import com.sportsapp.rating.Vote
import com.sportsapp.rating.VoterRole
import com.sportsapp.team.TeamMemberRepository
import com.sportsapp.team.domain.MembershipStatus
import com.sportsapp.voting.domain.MatchRatingSummary
import com.sportsapp.voting.domain.MatchRatingSummaryId
import com.sportsapp.voting.domain.PerformanceVote
import com.sportsapp.voting.dto.CastVoteRequest
import com.sportsapp.voting.dto.MatchRatingSummaryDto
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class VotingService(
    private val votes: PerformanceVoteRepository,
    private val summaries: MatchRatingSummaryRepository,
    private val matches: MatchRepository,
    private val participants: MatchParticipantRepository,
    private val members: TeamMemberRepository,
    private val calculator: RatingCalculator,
) {

    @Transactional
    fun castVote(matchId: UUID, actorId: UUID, req: CastVoteRequest) {
        val match = matches.findById(matchId).orElseThrow { Errors.notFound("Partida") }

        if (match.status != MatchStatus.FINISHED) {
            throw Errors.conflict("MATCH_NOT_FINISHED", "So e possivel avaliar depois que a partida termina.")
        }
        if (match.votingStatus != VotingStatus.OPEN) {
            throw Errors.conflict("VOTING_CLOSED", "A janela de votacao desta partida ja fechou.")
        }
        if (actorId == req.targetUserId) {
            throw Errors.unprocessable("NO_SELF_VOTE", "Nao e possivel votar em si mesmo.")
        }

        val targetParticipant = participants.findByMatchIdAndUserId(matchId, req.targetUserId)
            ?: throw Errors.unprocessable("TARGET_NOT_PARTICIPANT", "Este atleta nao participou desta partida.")
        if (targetParticipant.lineupRole == LineupRole.ABSENT) {
            throw Errors.unprocessable("TARGET_DID_NOT_PLAY", "Nao e possivel avaliar quem nao esteve presente na partida.")
        }

        val voterParticipant = participants.findByMatchIdAndUserId(matchId, actorId)
        val (voterRole, weight) = resolveVoterRoleAndWeight(targetParticipant.teamId, actorId, voterParticipant?.teamId, voterParticipant?.lineupRole)

        if (req.comment != null && voterRole != VoterRole.COACH) {
            throw Errors.unprocessable("COMMENT_ONLY_COACH", "Comentario e exclusivo de quem vota como tecnico.")
        }

        val vote = votes.findByMatchIdAndVoterUserIdAndTargetUserId(matchId, actorId, req.targetUserId)
            ?: PerformanceVote(matchId = matchId, targetUserId = req.targetUserId, voterUserId = actorId)

        vote.voterRole = voterRole
        vote.weight = weight.toShort()
        vote.score = req.score
        vote.comment = req.comment?.trim()
        votes.save(vote)

        recompute(matchId, req.targetUserId)
    }

    @Transactional(readOnly = true)
    fun ratingsForMatch(matchId: UUID, viewerId: UUID): List<MatchRatingSummaryDto> {
        val match = matches.findById(matchId).orElseThrow { Errors.notFound("Partida") }
        val isInsider = listOfNotNull(match.homeTeamId, match.awayTeamId).any { teamId ->
            members.findByTeamIdAndUserId(teamId, viewerId)?.status == MembershipStatus.ACTIVE
        }
        if (!isInsider) {
            throw Errors.forbidden("NOT_TEAM_MEMBER", "Apenas quem e da equipe pode ver as avaliacoes desta partida.")
        }

        return summaries.findByMatchId(matchId).map { toDto(it) }
    }

    /**
     * Se o ator e comissao tecnica ativa do time do alvo, vota como COACH.
     * Senao, se o ator participou da partida no mesmo time do alvo e nao esteve ausente, vota como ATHLETE.
     * Isso tambem bloqueia voto cruzado entre times adversarios, sem checagem extra.
     */
    private fun resolveVoterRoleAndWeight(
        targetTeamId: UUID,
        actorId: UUID,
        voterTeamId: UUID?,
        voterLineupRole: LineupRole?,
    ): Pair<VoterRole, Int> {
        val coachMembership = members.findByTeamIdAndUserId(targetTeamId, actorId)
        if (coachMembership != null && coachMembership.status == MembershipStatus.ACTIVE && coachMembership.isStaff) {
            return VoterRole.COACH to calculator.weightFor(VoterRole.COACH)
        }
        if (voterTeamId == targetTeamId && voterLineupRole != null && voterLineupRole != LineupRole.ABSENT) {
            return VoterRole.ATHLETE to calculator.weightFor(VoterRole.ATHLETE)
        }
        throw Errors.forbidden("NOT_ELIGIBLE_TO_VOTE", "Voce nao pode avaliar este atleta nesta partida.")
    }

    private fun recompute(matchId: UUID, targetUserId: UUID) {
        val allVotes = votes.findByMatchIdAndTargetUserId(matchId, targetUserId)
        val result = calculator.compute(allVotes.map { Vote(it.voterRole, it.score, it.weight.toInt()) })

        val id = MatchRatingSummaryId(matchId, targetUserId)
        val summary = summaries.findById(id).orElse(MatchRatingSummary(id = id))
        summary.peerAvg = result.peerAvg
        summary.peerVoteCount = result.peerVoteCount.toShort()
        summary.coachScore = result.coachScore
        summary.coachComment = allVotes.firstOrNull { it.voterRole == VoterRole.COACH }?.comment
        summary.refereeScore = result.refereeScore
        summary.weightedAvg = result.weightedAvg
        summary.totalWeight = result.totalWeight.toShort()
        summary.computedAt = Instant.now()
        summaries.save(summary)
    }

    private fun toDto(s: MatchRatingSummary) = MatchRatingSummaryDto(
        userId = s.id.userId,
        peerAvg = s.peerAvg,
        peerVoteCount = s.peerVoteCount.toInt(),
        coachScore = s.coachScore,
        coachComment = s.coachComment,
        weightedAvg = s.weightedAvg,
        totalWeight = s.totalWeight.toInt(),
        quorumReached = s.weightedAvg != null,
    )
}
