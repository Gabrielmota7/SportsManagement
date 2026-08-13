package com.sportsapp.match

import java.util.UUID

/**
 * Publicado quando uma partida termina. Quem quiser reagir (ex: avancar
 * chaveamento de campeonato) escuta este evento — o MatchService nao
 * conhece nada sobre chaveamento, so avisa "terminou, esse foi o vencedor".
 */
data class MatchFinishedEvent(
    val matchId: UUID,
    val championshipId: UUID?,
    val winnerTeamId: UUID?,
)

/** Publicado toda vez que uma partida e criada — manual, de liga, de grupo ou de mata-mata. */
data class MatchScheduledEvent(
    val matchId: UUID,
)
