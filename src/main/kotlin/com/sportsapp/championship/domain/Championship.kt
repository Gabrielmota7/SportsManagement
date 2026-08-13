package com.sportsapp.championship.domain

import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

enum class ChampionshipRole { ADMIN, MODERATOR }
enum class ChampionshipTeamStatus { PENDING, ACCEPTED, DECLINED, REVOKED }
enum class ChampionshipStatus { REGISTRATION, IN_PROGRESS, FINISHED }
enum class ChampionshipFormat { LEAGUE, KNOCKOUT, GROUP_KNOCKOUT }

@Entity
@Table(name = "championships")
class Championship(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(nullable = false) var name: String = "",
    @Column(name = "sport_id", nullable = false) var sportId: Short = 0,
    @Column(name = "logo_url") var logoUrl: String? = null,

    @Column(name = "min_roster_size", nullable = false) var minRosterSize: Short = 1,
    @Column(name = "max_roster_size", nullable = false) var maxRosterSize: Short = 1,

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false) var format: ChampionshipFormat = ChampionshipFormat.LEAGUE,
    /** So faz sentido com format = LEAGUE ou GROUP_KNOCKOUT (ida e volta). */
    @Column(name = "double_round_robin", nullable = false) var doubleRoundRobin: Boolean = false,

    /** So faz sentido com format = GROUP_KNOCKOUT. */
    @Column(name = "auto_start_knockout_phase", nullable = false) var autoStartKnockoutPhase: Boolean = true,
    /** So faz sentido com format = KNOCKOUT ou GROUP_KNOCKOUT. Ver ChampionshipDrawService.buildBracket/advance. */
    @Column(name = "third_place_match", nullable = false) var thirdPlaceMatch: Boolean = false,
    /** Gravado no sorteio de grupos, reusado quando a fase final eh gerada. */
    @Column(name = "qualifiers_per_group") var qualifiersPerGroup: Short? = null,
    /** Gravado quando a fase final (mata-mata) eh construida — ver ChampionshipDrawService.buildBracket. */
    @Column(name = "knockout_round_offset") var knockoutRoundOffset: Short? = null,

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false) var status: ChampionshipStatus = ChampionshipStatus.REGISTRATION,

    /**
     * Gravados no momento do sorteio — permitem calcular a data de rodadas
     * futuras do mata-mata (criadas so quando a rodada anterior termina,
     * bem depois da chamada original de POST .../draw).
     */
    @Column(name = "draw_start_date") var drawStartDate: Instant? = null,
    @Column(name = "round_interval_days") var roundIntervalDays: Short? = null,

    @Column(name = "created_by", nullable = false) var createdBy: UUID = UUID.randomUUID(),
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.now(),
    @Column(name = "deleted_at") var deletedAt: Instant? = null,
)

@Entity
@Table(name = "championship_staff")
class ChampionshipStaff(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "championship_id", nullable = false) var championshipId: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) var userId: UUID = UUID.randomUUID(),

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false) var role: ChampionshipRole = ChampionshipRole.MODERATOR,

    @Column(name = "added_at", nullable = false) var addedAt: Instant = Instant.now(),
)

@Entity
@Table(name = "championship_team_entries")
class ChampionshipTeamEntry(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "championship_id", nullable = false) var championshipId: UUID = UUID.randomUUID(),
    @Column(name = "team_id", nullable = false) var teamId: UUID = UUID.randomUUID(),

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false) var status: ChampionshipTeamStatus = ChampionshipTeamStatus.PENDING,

    @Column(name = "invited_by", nullable = false) var invitedBy: UUID = UUID.randomUUID(),
    @Column(name = "responded_by") var respondedBy: UUID? = null,
    @Column(name = "responded_at") var respondedAt: Instant? = null,
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.now(),

    /** Preenchidos no sorteio, so quando o campeonato eh GROUP_KNOCKOUT. */
    @Column(name = "group_index") var groupIndex: Short? = null,
    @Column(name = "draw_order") var drawOrder: Short? = null,
)

@Entity
@Table(name = "championship_roster_entries")
class ChampionshipRosterEntry(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "championship_id", nullable = false) var championshipId: UUID = UUID.randomUUID(),
    @Column(name = "team_id", nullable = false) var teamId: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) var userId: UUID = UUID.randomUUID(),
    @Column(name = "registered_at", nullable = false) var registeredAt: Instant = Instant.now(),
)

/**
 * Uma entrada por posicao do chaveamento de mata-mata. A rodada 1 nasce
 * com todas as posicoes (algumas com away_team_id nulo = bye, sem partida);
 * as rodadas seguintes nascem vazias e vao sendo preenchidas conforme as
 * anteriores terminam (ver ChampionshipDrawService.advance).
 */
@Entity
@Table(name = "championship_bracket_entries")
class ChampionshipBracketEntry(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "championship_id", nullable = false) var championshipId: UUID = UUID.randomUUID(),
    @Column(nullable = false) var round: Short = 1,
    @Column(nullable = false) var position: Short = 0,
    @Column(name = "home_team_id") var homeTeamId: UUID? = null,
    @Column(name = "away_team_id") var awayTeamId: UUID? = null,
    @Column(name = "match_id") var matchId: UUID? = null,
)

/**
 * Com statDefId preenchido = sugestao vinda de uma estatistica rankeavel (a
 * comissao ve o ranking e confirma); sem statDefId = categoria livre que a
 * comissao inventou e escolheu o vencedor na mao. So depois do campeonato
 * terminar (ver ChampionshipService.createAward).
 */
@Entity
@Table(name = "championship_awards")
class ChampionshipAward(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "championship_id", nullable = false) var championshipId: UUID = UUID.randomUUID(),
    @Column(nullable = false) var title: String = "",
    @Column(name = "stat_def_id") var statDefId: Int? = null,
    @Column(name = "winner_user_id", nullable = false) var winnerUserId: UUID = UUID.randomUUID(),
    @Column(name = "winner_team_id", nullable = false) var winnerTeamId: UUID = UUID.randomUUID(),
    @Column(name = "created_by", nullable = false) var createdBy: UUID = UUID.randomUUID(),
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.now(),
)
