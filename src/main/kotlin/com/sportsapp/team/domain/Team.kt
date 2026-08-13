package com.sportsapp.team.domain

import com.sportsapp.auth.domain.Gender
import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

enum class TeamMemberRole { HEAD_COACH, ASSISTANT_COACH, ATHLETE }
enum class MembershipStatus { PENDING, ACTIVE, INACTIVE, REMOVED }

@Entity
@Table(name = "teams")
class Team(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(nullable = false) var name: String = "",
    @Column(name = "sport_id", nullable = false) var sportId: Short = 0,
    @Column(name = "logo_url") var logoUrl: String? = null,

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false) var gender: Gender = Gender.MIXED,

    @Column(nullable = false) var category: String = "ADULT",
    var city: String? = null,
    @Column(name = "owner_user_id", nullable = false) var ownerUserId: UUID = UUID.randomUUID(),
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.now(),
    @Column(name = "deleted_at") var deletedAt: Instant? = null,

    /** Time avulso criado por um campeonato: reaproveita toda a infra de time, mas nao e reutilizavel fora dali. */
    @Column(name = "is_temporary", nullable = false) var isTemporary: Boolean = false,
    @Column(name = "temp_for_championship_id") var tempForChampionshipId: UUID? = null,
)

@Entity
@Table(name = "team_members")
class TeamMember(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "team_id", nullable = false) var teamId: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) var userId: UUID = UUID.randomUUID(),

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false) var role: TeamMemberRole = TeamMemberRole.ATHLETE,

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false) var status: MembershipStatus = MembershipStatus.ACTIVE,

    @Column(name = "jersey_number") var jerseyNumber: Short? = null,
    @Column(name = "position_id") var positionId: Int? = null,
    @Column(name = "joined_at", nullable = false) var joinedAt: Instant = Instant.now(),
    @Column(name = "left_at") var leftAt: Instant? = null,
) {
    val isStaff: Boolean
        get() = role == TeamMemberRole.HEAD_COACH || role == TeamMemberRole.ASSISTANT_COACH
}

@Entity
@Table(name = "team_invites")
class TeamInvite(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "team_id", nullable = false) var teamId: UUID = UUID.randomUUID(),
    /** SHA-256 do token. O valor em claro so existe na resposta da criacao. */
    @Column(name = "token_hash", nullable = false) var tokenHash: ByteArray = ByteArray(0),
    @Column(name = "created_by", nullable = false) var createdBy: UUID = UUID.randomUUID(),

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "role_granted", nullable = false) var roleGranted: TeamMemberRole = TeamMemberRole.ATHLETE,

    @Column(name = "requires_approval", nullable = false) var requiresApproval: Boolean = true,
    @Column(name = "max_uses") var maxUses: Int? = null,
    @Column(name = "use_count", nullable = false) var useCount: Int = 0,
    @Column(name = "expires_at", nullable = false) var expiresAt: Instant = Instant.now(),
    @Column(name = "revoked_at") var revokedAt: Instant? = null,
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.now(),
) {
    /** Motivo da recusa, ou null se o convite esta valido. */
    fun rejectionReason(now: Instant = Instant.now()): String? = when {
        revokedAt != null -> "INVITE_REVOKED"
        expiresAt.isBefore(now) -> "INVITE_EXPIRED"
        maxUses != null && useCount >= maxUses!! -> "INVITE_EXHAUSTED"
        else -> null
    }
}

/**
 * Chave composta. Precisa ser `data class`: o JPA usa equals/hashCode para
 * identidade de embedded ids, e uma classe comum quebraria existsById().
 */
@Embeddable
data class RedemptionId(
    @Column(name = "invite_id") var inviteId: UUID = UUID.randomUUID(),
    @Column(name = "user_id") var userId: UUID = UUID.randomUUID(),
) : java.io.Serializable

@Entity
@Table(name = "team_invite_redemptions")
class TeamInviteRedemption(
    @EmbeddedId var id: RedemptionId = RedemptionId(),
    @Column(name = "redeemed_at", nullable = false) var redeemedAt: Instant = Instant.now(),
)

/**
 * Colocacao final de um time num campeonato — SO gravada pelo sistema quando
 * o campeonato termina (ChampionshipService.computeAchievements), nunca por
 * usuario. E a "conquista" da aba do time.
 */
@Entity
@Table(name = "team_achievements")
class TeamAchievement(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "championship_id", nullable = false) var championshipId: UUID = UUID.randomUUID(),
    @Column(name = "team_id", nullable = false) var teamId: UUID = UUID.randomUUID(),
    @Column(nullable = false) var placement: Short = 1,
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.now(),
)
