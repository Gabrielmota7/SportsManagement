package com.sportsapp.stats

import com.sportsapp.stats.domain.MatchPlayerStat
import com.sportsapp.stats.domain.MatchPlayerStatId
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface MatchPlayerStatRepository : JpaRepository<MatchPlayerStat, MatchPlayerStatId> {

    @Query("select s from MatchPlayerStat s where s.id.matchId = :matchId")
    fun findByMatchId(@Param("matchId") matchId: UUID): List<MatchPlayerStat>

    /** Dataset por campeonato+estatistica costuma ser pequeno — agregacao (sum/avg/max) fica em Kotlin, ver StatsService. */
    @Query(
        "select s from MatchPlayerStat s, Match m " +
            "where m.id = s.id.matchId and m.championshipId = :championshipId and s.id.statDefId = :statDefId"
    )
    fun findByChampionshipIdAndStatDefId(
        @Param("championshipId") championshipId: UUID,
        @Param("statDefId") statDefId: Int,
    ): List<MatchPlayerStat>

    /** Career: todo valor ja registrado pra esse atleta, em qualquer partida. Usado no perfil publico. */
    @Query("select s from MatchPlayerStat s where s.id.userId = :userId")
    fun findByUserId(@Param("userId") userId: UUID): List<MatchPlayerStat>
}
