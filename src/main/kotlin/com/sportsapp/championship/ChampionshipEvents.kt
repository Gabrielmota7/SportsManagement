package com.sportsapp.championship

import java.util.UUID

/** Publicado quando a comissao do campeonato convida um time. */
data class ChampionshipTeamInviteEvent(
    val championshipId: UUID,
    val teamId: UUID,
)

/** Publicado quando o time convidado aceita ou recusa. */
data class ChampionshipTeamInviteRespondedEvent(
    val championshipId: UUID,
    val teamId: UUID,
    val accepted: Boolean,
)

/** Publicado quando o chaveamento do mata-mata (puro ou pos-grupos) e gerado. */
data class ChampionshipKnockoutStartedEvent(
    val championshipId: UUID,
)
