package com.sportsapp.notification.domain

import jakarta.persistence.*
import java.io.Serializable
import java.time.Instant
import java.util.UUID

enum class NotificationType {
    CHAMPIONSHIP_TEAM_INVITE,
    CHAMPIONSHIP_TEAM_INVITE_RESPONDED,
    MATCH_SCHEDULED,
    VOTING_OPENED,
    CHAMPIONSHIP_KNOCKOUT_STARTED,
}

@Entity
@Table(name = "devices")
class Device(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) var userId: UUID = UUID.randomUUID(),
    @Column(name = "fcm_token", nullable = false, unique = true) var fcmToken: String = "",
    @Column(nullable = false) var platform: String = "",
    @Column(name = "last_seen_at", nullable = false) var lastSeenAt: Instant = Instant.now(),
)

/** Chave composta, mesmo padrao de RedemptionId (team/domain/Team.kt). */
@Embeddable
data class NotificationPreferenceId(
    @Column(name = "user_id") var userId: UUID = UUID.randomUUID(),
    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type") var notificationType: NotificationType = NotificationType.MATCH_SCHEDULED,
) : Serializable

/**
 * Ausencia de linha aqui = notificacao habilitada (default implicito, sem
 * precisar semear uma linha por usuario x tipo). So existe linha quando o
 * usuario mexeu na preferencia — ver NotificationService.notifyUser.
 */
@Entity
@Table(name = "notification_preferences")
class NotificationPreference(
    @EmbeddedId var id: NotificationPreferenceId = NotificationPreferenceId(),
    @Column(nullable = false) var enabled: Boolean = true,
)
