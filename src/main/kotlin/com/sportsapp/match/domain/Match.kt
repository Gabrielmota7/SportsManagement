package com.sportsapp.match.domain

import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

enum class MatchKind { FRIENDLY, CHAMPIONSHIP }
enum class MatchStatus { SCHEDULED, IN_PROGRESS, FINISHED, CANCELLED }
enum class LineupRole { STARTER, BENCH, ABSENT }
enum class AbsenceReason { NO_SHOW, INJURED, SUSPENDED, EXCUSED }
enum class VotingStatus { NOT_OPEN, OPEN, CLOSED }

@Entity
@Table(name = "matches")
class Match(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "sport_id", nullable = false) var sportId: Short = 0,

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false) var kind: MatchKind = MatchKind.FRIENDLY,

    @Column(name = "home_team_id", nullable = false) var homeTeamId: UUID = UUID.randomUUID(),
    @Column(name = "away_team_id") var awayTeamId: UUID? = null,
    @Column(name = "away_team_name") var awayTeamName: String? = null,
    @Column(name = "championship_id") var championshipId: UUID? = null,

    @Column(name = "scheduled_at", nullable = false) var scheduledAt: Instant = Instant.now(),
    var location: String? = null,

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false) var status: MatchStatus = MatchStatus.SCHEDULED,

    @Column(name = "home_score") var homeScore: Short? = null,
    @Column(name = "away_score") var awayScore: Short? = null,
    @Column(name = "finished_at") var finishedAt: Instant? = null,

    /** Rodada da liga, do grupo ou do mata-mata. Null em amistoso. */
    var round: Short? = null,
    @Column(name = "requires_winner", nullable = false) var requiresWinner: Boolean = false,
    @Column(name = "winner_team_id") var winnerTeamId: UUID? = null,
    /** Preenchido so em partida de fase de grupos (format GROUP_KNOCKOUT). */
    @Column(name = "group_index") var groupIndex: Short? = null,

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "voting_status", nullable = false) var votingStatus: VotingStatus = VotingStatus.NOT_OPEN,
    @Column(name = "voting_opens_at") var votingOpensAt: Instant? = null,
    @Column(name = "voting_closes_at") var votingClosesAt: Instant? = null,

    @Column(name = "created_by", nullable = false) var createdBy: UUID = UUID.randomUUID(),
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.now(),
)

@Entity
@Table(name = "match_participants")
class MatchParticipant(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "match_id", nullable = false) var matchId: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) var userId: UUID = UUID.randomUUID(),
    @Column(name = "team_id", nullable = false) var teamId: UUID = UUID.randomUUID(),

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "lineup_role", nullable = false) var lineupRole: LineupRole = LineupRole.BENCH,

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "absence_reason") var absenceReason: AbsenceReason? = null,

    @Column(name = "position_id") var positionId: Int? = null,
    @Column(name = "jersey_number") var jerseyNumber: Short? = null,
)
