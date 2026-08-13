package com.sportsapp.notification

import com.sportsapp.championship.ChampionshipRepository
import com.sportsapp.championship.ChampionshipStaffRepository
import com.sportsapp.championship.ChampionshipTeamEntryRepository
import com.sportsapp.championship.domain.ChampionshipTeamStatus
import com.sportsapp.common.PushSender
import com.sportsapp.match.MatchParticipantRepository
import com.sportsapp.match.MatchRepository
import com.sportsapp.match.domain.LineupRole
import com.sportsapp.notification.domain.Device
import com.sportsapp.notification.domain.NotificationPreference
import com.sportsapp.notification.domain.NotificationPreferenceId
import com.sportsapp.notification.domain.NotificationType
import com.sportsapp.notification.dto.NotificationPreferenceDto
import com.sportsapp.team.TeamMemberRepository
import com.sportsapp.team.TeamRepository
import com.sportsapp.team.domain.MembershipStatus
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

/**
 * Le repositorio de outro modulo direto (nao o Service) de proposito: quem
 * chama aqui e um listener de sistema (AFTER_COMMIT), nao uma requisicao de
 * usuario autenticado — os Services de time/campeonato fazem checagem de
 * ator (requireStaff etc.) que nao se aplica nesse contexto.
 */
@Service
class NotificationService(
    private val devices: DeviceRepository,
    private val preferences: NotificationPreferenceRepository,
    private val pushSender: PushSender,
    private val members: TeamMemberRepository,
    private val teams: TeamRepository,
    private val matches: MatchRepository,
    private val participants: MatchParticipantRepository,
    private val championships: ChampionshipRepository,
    private val championshipStaff: ChampionshipStaffRepository,
    private val championshipTeamEntries: ChampionshipTeamEntryRepository,
) {

    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun registerDevice(userId: UUID, fcmToken: String, platform: String) {
        val existing = devices.findByFcmToken(fcmToken)
        if (existing != null) {
            existing.userId = userId
            existing.platform = platform
            existing.lastSeenAt = Instant.now()
            devices.save(existing)
        } else {
            devices.save(Device(userId = userId, fcmToken = fcmToken, platform = platform))
        }
    }

    @Transactional
    fun unregisterDevice(fcmToken: String) {
        devices.deleteByFcmToken(fcmToken)
    }

    @Transactional(readOnly = true)
    fun listPreferences(userId: UUID): List<NotificationPreferenceDto> {
        val existing = preferences.findByUserId(userId).associateBy { it.id.notificationType }
        return NotificationType.entries.map { type ->
            NotificationPreferenceDto(type, existing[type]?.enabled ?: true)
        }
    }

    @Transactional
    fun setPreference(userId: UUID, type: NotificationType, enabled: Boolean) {
        val existing = preferences.findByUserIdAndType(userId, type)
        if (existing != null) {
            existing.enabled = enabled
            preferences.save(existing)
        } else {
            preferences.save(NotificationPreference(id = NotificationPreferenceId(userId, type), enabled = enabled))
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    fun onChampionshipTeamInvited(championshipId: UUID, teamId: UUID) {
        val championship = championships.findById(championshipId).orElse(null) ?: return
        notifyTeamStaff(
            teamId, NotificationType.CHAMPIONSHIP_TEAM_INVITE,
            title = "Convite de campeonato",
            body = "Seu time foi convidado pro campeonato ${championship.name}.",
        )
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    fun onChampionshipTeamInviteResponded(championshipId: UUID, teamId: UUID, accepted: Boolean) {
        val championship = championships.findById(championshipId).orElse(null) ?: return
        val team = teams.findById(teamId).orElse(null)
        val verb = if (accepted) "aceitou" else "recusou"
        val title = "Resposta de convite"
        val body = "${team?.name ?: "Uma equipe"} $verb o convite pro campeonato ${championship.name}."
        championshipStaff.findByChampionshipId(championshipId).forEach {
            notifyUser(it.userId, NotificationType.CHAMPIONSHIP_TEAM_INVITE_RESPONDED, title, body)
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    fun onMatchScheduled(matchId: UUID) {
        val match = matches.findById(matchId).orElse(null) ?: return
        val homeTeam = teams.findById(match.homeTeamId).orElse(null)
        val awayName = match.awayTeamId?.let { teams.findById(it).orElse(null)?.name } ?: match.awayTeamName
        val title = "Partida marcada"
        val body = "${homeTeam?.name ?: "Sua equipe"} x ${awayName ?: "adversario"} — partida marcada."

        notifyTeamMembers(match.homeTeamId, NotificationType.MATCH_SCHEDULED, title, body)
        match.awayTeamId?.let { notifyTeamMembers(it, NotificationType.MATCH_SCHEDULED, title, body) }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    fun onMatchFinished(matchId: UUID) {
        val title = "Votacao aberta"
        val body = "A partida terminou — avalie o desempenho dos seus colegas."
        notifyMatchParticipants(matchId, NotificationType.VOTING_OPENED, title, body)
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    fun onChampionshipKnockoutStarted(championshipId: UUID) {
        val championship = championships.findById(championshipId).orElse(null) ?: return
        val title = "Fase final liberada"
        val body = "O mata-mata do campeonato ${championship.name} comecou — confira o chaveamento."
        championshipTeamEntries.findByChampionshipId(championshipId)
            .filter { it.status == ChampionshipTeamStatus.ACCEPTED }
            .forEach { notifyTeamStaff(it.teamId, NotificationType.CHAMPIONSHIP_KNOCKOUT_STARTED, title, body) }
    }

    private fun notifyTeamStaff(teamId: UUID, type: NotificationType, title: String, body: String) {
        members.findByTeamIdAndStatus(teamId, MembershipStatus.ACTIVE)
            .filter { it.isStaff }
            .forEach { notifyUser(it.userId, type, title, body) }
    }

    private fun notifyTeamMembers(teamId: UUID, type: NotificationType, title: String, body: String) {
        members.findByTeamIdAndStatus(teamId, MembershipStatus.ACTIVE)
            .forEach { notifyUser(it.userId, type, title, body) }
    }

    private fun notifyMatchParticipants(matchId: UUID, type: NotificationType, title: String, body: String) {
        participants.findByMatchId(matchId)
            .filter { it.lineupRole != LineupRole.ABSENT }
            .forEach { notifyUser(it.userId, type, title, body) }
    }

    private fun notifyUser(userId: UUID, type: NotificationType, title: String, body: String) {
        val enabled = preferences.findByUserIdAndType(userId, type)?.enabled ?: true
        if (!enabled) return

        devices.findByUserId(userId).forEach { device ->
            try {
                pushSender.send(device.fcmToken, title, body)
            } catch (e: Exception) {
                log.warn("Falha ao enviar push pro device {}: {}", device.id, e.message)
            }
        }
    }
}
