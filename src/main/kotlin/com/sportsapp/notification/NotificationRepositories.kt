package com.sportsapp.notification

import com.sportsapp.notification.domain.Device
import com.sportsapp.notification.domain.NotificationPreference
import com.sportsapp.notification.domain.NotificationPreferenceId
import com.sportsapp.notification.domain.NotificationType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface DeviceRepository : JpaRepository<Device, UUID> {
    fun findByUserId(userId: UUID): List<Device>
    fun findByFcmToken(fcmToken: String): Device?
    fun deleteByFcmToken(fcmToken: String)
}

interface NotificationPreferenceRepository : JpaRepository<NotificationPreference, NotificationPreferenceId> {

    @Query("select p from NotificationPreference p where p.id.userId = :userId")
    fun findByUserId(@Param("userId") userId: UUID): List<NotificationPreference>

    @Query("select p from NotificationPreference p where p.id.userId = :userId and p.id.notificationType = :type")
    fun findByUserIdAndType(@Param("userId") userId: UUID, @Param("type") type: NotificationType): NotificationPreference?
}
