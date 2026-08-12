package com.sportsapp.voting.dto

import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.util.UUID

data class CastVoteRequest(
    @field:NotNull val targetUserId: UUID,
    @field:NotNull @field:DecimalMin("1.0") @field:DecimalMax("10.0") val score: BigDecimal,
    /** Exclusivo de quem vota como tecnico. */
    @field:Size(max = 500) val comment: String? = null,
)

data class MatchRatingSummaryDto(
    val userId: UUID,
    /** null enquanto o quorum de colegas nao for atingido. */
    val peerAvg: BigDecimal?,
    val peerVoteCount: Int,
    val coachScore: BigDecimal?,
    val coachComment: String?,
    val weightedAvg: BigDecimal?,
    val totalWeight: Int,
    val quorumReached: Boolean,
)
