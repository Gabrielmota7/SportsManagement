package com.sportsapp.championship

import com.sportsapp.match.MatchFinishedEvent
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener

/**
 * Avanco de rodada do mata-mata acontece sozinho: quando MatchService.finish()
 * publica que uma partida terminou, se ela fizer parte de um chaveamento,
 * o vencedor avanca pra proxima rodada — sem MatchService saber nada disso.
 */
@Component
class ChampionshipBracketListener(private val drawService: ChampionshipDrawService) {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onMatchFinished(event: MatchFinishedEvent) {
        if (event.championshipId == null || event.winnerTeamId == null) return
        drawService.advanceFromMatch(event.championshipId, event.matchId, event.winnerTeamId)
    }
}
