package com.sportsapp.stats.domain

import jakarta.persistence.Column
import jakarta.persistence.Embeddable
import jakarta.persistence.EmbeddedId
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.io.Serializable
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

/** Chave composta, mesmo padrao de RedemptionId (team/domain/Team.kt). */
@Embeddable
data class MatchPlayerStatId(
    @Column(name = "match_id") var matchId: UUID = UUID.randomUUID(),
    @Column(name = "user_id") var userId: UUID = UUID.randomUUID(),
    @Column(name = "stat_def_id") var statDefId: Int = 0,
) : Serializable

@Entity
@Table(name = "match_player_stats")
class MatchPlayerStat(
    @EmbeddedId var id: MatchPlayerStatId = MatchPlayerStatId(),
    @Column(name = "team_id", nullable = false) var teamId: UUID = UUID.randomUUID(),
    @Column(nullable = false) var value: BigDecimal = BigDecimal.ZERO,
    @Column(name = "updated_by") var updatedBy: UUID? = null,
    @Column(name = "updated_at", nullable = false) var updatedAt: Instant = Instant.now(),
)
