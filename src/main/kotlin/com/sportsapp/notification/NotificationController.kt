package com.sportsapp.notification

import com.sportsapp.auth.CurrentUser
import com.sportsapp.notification.domain.NotificationType
import com.sportsapp.notification.dto.NotificationPreferenceDto
import com.sportsapp.notification.dto.RegisterDeviceRequest
import com.sportsapp.notification.dto.SetNotificationPreferenceRequest
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/users/me")
class NotificationController(private val notificationService: NotificationService) {

    /** POST /api/v1/users/me/devices — registra ou atualiza (upsert por fcmToken) */
    @PostMapping("/devices")
    @ResponseStatus(HttpStatus.CREATED)
    fun registerDevice(@Valid @RequestBody body: RegisterDeviceRequest) {
        notificationService.registerDevice(CurrentUser.id(), body.fcmToken, body.platform)
    }

    /** DELETE /api/v1/users/me/devices?fcmToken=... — query param, token pode ter caractere que atrapalha path */
    @DeleteMapping("/devices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun unregisterDevice(@RequestParam fcmToken: String) {
        notificationService.unregisterDevice(fcmToken)
    }

    @GetMapping("/notification-preferences")
    fun listPreferences(): List<NotificationPreferenceDto> = notificationService.listPreferences(CurrentUser.id())

    @PutMapping("/notification-preferences/{type}")
    fun setPreference(
        @PathVariable type: NotificationType,
        @Valid @RequestBody body: SetNotificationPreferenceRequest,
    ): NotificationPreferenceDto {
        notificationService.setPreference(CurrentUser.id(), type, body.enabled!!)
        return NotificationPreferenceDto(type, body.enabled)
    }
}
