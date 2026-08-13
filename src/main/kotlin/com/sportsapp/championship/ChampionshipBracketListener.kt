package com.sportsapp.championship

import com.sportsapp.match.MatchFinishedEvent
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener

/**
 * Duas coisas acontecem sozinhas quando MatchService.finish() publica que uma
 * partida terminou, sem MatchService saber nada de campeonato:
 * - se a partida fizer parte de um chaveamento, o vencedor avanca pra proxima
 *   rodada (advanceFromMatch);
 * - se for a ultima partida da fase de grupos de um campeonato GROUP_KNOCKOUT
 *   com inicio automatico do mata-mata, a fase final e gerada
 *   (maybeStartKnockoutPhase — noop em qualquer outro caso).
 */
@Component
class ChampionshipBracketListener(private val drawService: ChampionshipDrawService) {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onMatchFinished(event: MatchFinishedEvent) {
        if (event.championshipId == null) return
        if (event.winnerTeamId != null) {
            drawService.advanceFromMatch(event.championshipId, event.matchId, event.winnerTeamId)
        }
        drawService.maybeStartKnockoutPhase(event.championshipId)
    }
}
