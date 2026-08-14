package com.sportsapp.match

import com.sportsapp.match.domain.Match
import com.sportsapp.match.domain.MatchParticipant
import com.sportsapp.match.domain.MatchStatus
import com.sportsapp.match.domain.VotingStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.UUID

interface MatchRepository : JpaRepository<Match, UUID> {
    fun findByHomeTeamIdOrAwayTeamIdOrderByScheduledAtDesc(homeTeamId: UUID, awayTeamId: UUID): List<Match>

    /**
     * Agenda unificada do usuario: uma consulta so pra todos os times dele.
     * Sem isso o app faria fan-out N+1 (um GET por time) e ordenaria no client.
     * Ordem ascendente de proposito — agenda mostra o que vem primeiro.
     * `from`/`to` chegam sempre preenchidos (o service resolve o default).
     */
    @Query(
        "select m from Match m where (m.homeTeamId in :teamIds or m.awayTeamId in :teamIds) " +
            "and m.scheduledAt >= :from and m.scheduledAt <= :to order by m.scheduledAt asc"
    )
    fun findAgendaForTeams(
        @Param("teamIds") teamIds: Collection<UUID>,
        @Param("from") from: Instant,
        @Param("to") to: Instant,
    ): List<Match>
    fun findByChampionshipIdOrderByScheduledAtDesc(championshipId: UUID): List<Match>

    /** Guarda contra sorteio duplicado: se ja existe qualquer partida, nao sorteia de novo. */
    fun existsByChampionshipId(championshipId: UUID): Boolean

    /** Alimenta o job que fecha janelas de votação vencidas. Usa o idx_matches_voting da V1. */
    fun findByVotingStatusAndVotingClosesAtBefore(votingStatus: VotingStatus, cutoff: Instant): List<Match>

    /** Existe fase de grupos sorteada pra esse campeonato? */
    fun existsByChampionshipIdAndGroupIndexIsNotNull(championshipId: UUID): Boolean

    /** Ainda tem partida de grupo nao terminada — guarda pra disparar o mata-mata pos-grupos. */
    fun countByChampionshipIdAndGroupIndexIsNotNullAndStatusNot(championshipId: UUID, status: MatchStatus): Long

    fun findByChampionshipIdAndGroupIndexAndStatus(championshipId: UUID, groupIndex: Short, status: MatchStatus): List<Match>

    /** Classificacao de LIGA: partidas fora de fase de grupos (groupIndex nulo). */
    fun findByChampionshipIdAndGroupIndexIsNullAndStatus(championshipId: UUID, status: MatchStatus): List<Match>
}

interface MatchParticipantRepository : JpaRepository<MatchParticipant, UUID> {
    fun findByMatchId(matchId: UUID): List<MatchParticipant>
    fun findByMatchIdAndUserId(matchId: UUID, userId: UUID): MatchParticipant?
}
