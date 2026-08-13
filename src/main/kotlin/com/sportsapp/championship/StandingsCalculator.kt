package com.sportsapp.championship

import com.sportsapp.championship.domain.ChampionshipTeamEntry
import com.sportsapp.match.domain.Match
import java.util.UUID

/**
 * Objeto puro, sem Spring, sem repositorio — de proposito. ChampionshipDrawService
 * ja injeta ChampionshipService (pra requireStaff); se ChampionshipService precisasse
 * injetar ChampionshipDrawService de volta pra reusar essa conta (classificacao final
 * da liga, no finish()), seria dependencia circular. Um objeto sem dependencia nenhuma
 * pode ser chamado dos dois lados sem esse problema.
 */
object StandingsCalculator {

    data class Row(
        val teamId: UUID,
        val played: Int,
        val won: Int,
        val drawn: Int,
        val lost: Int,
        val goalsFor: Int,
        val goalsAgainst: Int,
        val points: Int,
        val drawOrder: Int,
    ) {
        val goalDiff get() = goalsFor - goalsAgainst
    }

    private class Accumulator {
        var played = 0
        var won = 0
        var drawn = 0
        var lost = 0
        var goalsFor = 0
        var goalsAgainst = 0
    }

    /** Pontos: vitoria=3, empate=1, derrota=0. Desempate: saldo > gols marcados > ordem do sorteio. */
    fun compute(teamEntries: List<ChampionshipTeamEntry>, finishedMatches: List<Match>): List<Row> {
        val stats = teamEntries.associate { it.teamId to Accumulator() }
        finishedMatches.forEach { m ->
            val awayId = m.awayTeamId ?: return@forEach
            val homeStats = stats[m.homeTeamId] ?: return@forEach
            val awayStats = stats[awayId] ?: return@forEach
            val hs = (m.homeScore ?: 0).toInt()
            val aws = (m.awayScore ?: 0).toInt()

            homeStats.played++; homeStats.goalsFor += hs; homeStats.goalsAgainst += aws
            awayStats.played++; awayStats.goalsFor += aws; awayStats.goalsAgainst += hs
            when {
                hs > aws -> { homeStats.won++; awayStats.lost++ }
                hs < aws -> { awayStats.won++; homeStats.lost++ }
                else -> { homeStats.drawn++; awayStats.drawn++ }
            }
        }

        return teamEntries.map { e ->
            val s = stats[e.teamId]!!
            Row(
                teamId = e.teamId,
                played = s.played, won = s.won, drawn = s.drawn, lost = s.lost,
                goalsFor = s.goalsFor, goalsAgainst = s.goalsAgainst,
                points = s.won * 3 + s.drawn,
                drawOrder = e.drawOrder?.toInt() ?: 0,
            )
        }.sortedWith(
            compareByDescending<Row> { it.points }
                .thenByDescending { it.goalDiff }
                .thenByDescending { it.goalsFor }
                .thenBy { it.drawOrder }
        )
    }
}
