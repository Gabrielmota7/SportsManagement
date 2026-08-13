package com.sportsapp.championship

import com.sportsapp.championship.domain.*
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface ChampionshipRepository : JpaRepository<Championship, UUID> {
    fun findByIdAndDeletedAtIsNull(id: UUID): Championship?
}

interface ChampionshipStaffRepository : JpaRepository<ChampionshipStaff, UUID> {
    fun findByChampionshipIdAndUserId(championshipId: UUID, userId: UUID): ChampionshipStaff?
    fun findByChampionshipId(championshipId: UUID): List<ChampionshipStaff>
    fun countByChampionshipId(championshipId: UUID): Long

    /** Campeonatos que eu administro/modero. */
    fun findByUserId(userId: UUID): List<ChampionshipStaff>
}

interface ChampionshipTeamEntryRepository : JpaRepository<ChampionshipTeamEntry, UUID> {
    fun findByChampionshipIdAndTeamId(championshipId: UUID, teamId: UUID): ChampionshipTeamEntry?
    fun findByChampionshipId(championshipId: UUID): List<ChampionshipTeamEntry>

    /** Convites pendentes de um time — substitui notificacao push por enquanto. */
    fun findByTeamIdAndStatus(teamId: UUID, status: ChampionshipTeamStatus): List<ChampionshipTeamEntry>

    /** So preenchido apos o sorteio de um campeonato GROUP_KNOCKOUT. */
    fun findByChampionshipIdAndGroupIndex(championshipId: UUID, groupIndex: Short): List<ChampionshipTeamEntry>

    /** Campeonatos onde algum dos meus times entrou — alimenta a aba "Meus campeonatos". */
    fun findByTeamIdIn(teamIds: Collection<UUID>): List<ChampionshipTeamEntry>
}

interface ChampionshipRosterEntryRepository : JpaRepository<ChampionshipRosterEntry, UUID> {
    fun findByChampionshipIdAndTeamId(championshipId: UUID, teamId: UUID): List<ChampionshipRosterEntry>
    fun findByChampionshipId(championshipId: UUID): List<ChampionshipRosterEntry>
    fun existsByChampionshipIdAndTeamIdAndUserId(championshipId: UUID, teamId: UUID, userId: UUID): Boolean

    /** Usado pelo perfil publico do atleta pra achar em quais campeonatos/times ele jogou. */
    fun findByUserId(userId: UUID): List<ChampionshipRosterEntry>

    @Modifying
    @Query("delete from ChampionshipRosterEntry r where r.championshipId = :championshipId and r.teamId = :teamId")
    fun deleteByChampionshipIdAndTeamId(
        @Param("championshipId") championshipId: UUID,
        @Param("teamId") teamId: UUID,
    ): Int
}

interface ChampionshipBracketEntryRepository : JpaRepository<ChampionshipBracketEntry, UUID> {
    fun findByChampionshipIdAndRoundAndPosition(championshipId: UUID, round: Short, position: Short): ChampionshipBracketEntry?
    fun findByChampionshipIdOrderByRoundAscPositionAsc(championshipId: UUID): List<ChampionshipBracketEntry>
    fun findByMatchId(matchId: UUID): ChampionshipBracketEntry?
    fun existsByChampionshipId(championshipId: UUID): Boolean
}

interface ChampionshipAwardRepository : JpaRepository<ChampionshipAward, UUID> {
    fun findByChampionshipIdOrderByCreatedAtDesc(championshipId: UUID): List<ChampionshipAward>
    fun findByWinnerUserId(winnerUserId: UUID): List<ChampionshipAward>
}
