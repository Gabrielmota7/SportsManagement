package com.sportsapp.notification

import com.sportsapp.championship.ChampionshipKnockoutStartedEvent
import com.sportsapp.championship.ChampionshipTeamInviteEvent
import com.sportsapp.championship.ChampionshipTeamInviteRespondedEvent
import com.sportsapp.match.MatchFinishedEvent
import com.sportsapp.match.MatchScheduledEvent
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener

/**
 * So repassa pro NotificationService — mesmo papel do ChampionshipBracketListener.
 * AFTER_COMMIT: nao faz sentido notificar sobre algo que a transacao original
 * ainda pode desfazer.
 */
@Component
class NotificationEventListener(private val notificationService: NotificationService) {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onChampionshipTeamInvited(event: ChampionshipTeamInviteEvent) =
        notificationService.onChampionshipTeamInvited(event.championshipId, event.teamId)

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onChampionshipTeamInviteResponded(event: ChampionshipTeamInviteRespondedEvent) =
        notificationService.onChampionshipTeamInviteResponded(event.championshipId, event.teamId, event.accepted)

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onMatchScheduled(event: MatchScheduledEvent) =
        notificationService.onMatchScheduled(event.matchId)

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onMatchFinished(event: MatchFinishedEvent) =
        notificationService.onMatchFinished(event.matchId)

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onChampionshipKnockoutStarted(event: ChampionshipKnockoutStartedEvent) =
        notificationService.onChampionshipKnockoutStarted(event.championshipId)
}
