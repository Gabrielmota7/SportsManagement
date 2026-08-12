package com.sportsapp.voting.domain

import com.sportsapp.rating.VoterRole
import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "performance_votes")
class PerformanceVote(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "match_id", nullable = false) var matchId: UUID = UUID.randomUUID(),
    @Column(name = "target_user_id", nullable = false) var targetUserId: UUID = UUID.randomUUID(),
    @Column(name = "voter_user_id", nullable = false) var voterUserId: UUID = UUID.randomUUID(),

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "voter_role", nullable = false) var voterRole: VoterRole = VoterRole.ATHLETE,

    /** Congelado no momento do voto — mudar a politica de pesos nao reescreve o passado. */
    @Column(nullable = false) var weight: Short = 1,
    @Column(nullable = false) var score: BigDecimal = BigDecimal.ONE,
    var comment: String? = null,
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.now(),
)

/** Chave composta: precisa ser data class por causa do equals/hashCode que o JPA usa pra existsById(). */
@Embeddable
data class MatchRatingSummaryId(
    @Column(name = "match_id") var matchId: UUID = UUID.randomUUID(),
    @Column(name = "user_id") var userId: UUID = UUID.randomUUID(),
) : java.io.Serializable

@Entity
@Table(name = "match_rating_summary")
class MatchRatingSummary(
    @EmbeddedId var id: MatchRatingSummaryId = MatchRatingSummaryId(),
    @Column(name = "peer_avg") var peerAvg: BigDecimal? = null,
    @Column(name = "peer_vote_count", nullable = false) var peerVoteCount: Short = 0,
    @Column(name = "coach_score") var coachScore: BigDecimal? = null,
    @Column(name = "coach_comment") var coachComment: String? = null,
    @Column(name = "referee_score") var refereeScore: BigDecimal? = null,
    @Column(name = "weighted_avg") var weightedAvg: BigDecimal? = null,
    @Column(name = "total_weight", nullable = false) var totalWeight: Short = 0,
    @Column(name = "computed_at", nullable = false) var computedAt: Instant = Instant.now(),
)
