package com.sportsapp.notification.dto

import com.sportsapp.notification.domain.NotificationType
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull

data class RegisterDeviceRequest(
    @field:NotBlank val fcmToken: String,
    @field:NotBlank val platform: String,
)

data class SetNotificationPreferenceRequest(
    @field:NotNull val enabled: Boolean?,
)

data class NotificationPreferenceDto(
    val type: NotificationType,
    val enabled: Boolean,
)
