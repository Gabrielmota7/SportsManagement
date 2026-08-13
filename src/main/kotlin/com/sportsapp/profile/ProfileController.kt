package com.sportsapp.profile

import com.sportsapp.auth.CurrentUser
import com.sportsapp.profile.dto.AthleteProfileDto
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
class ProfileController(private val profileService: ProfileService) {

    /** GET /api/v1/users/{userId}/profile — nota media, estatisticas de carreira, premios e conquistas. */
    @GetMapping("/users/{userId}/profile")
    fun profile(@PathVariable userId: UUID): AthleteProfileDto =
        profileService.publicProfile(userId, CurrentUser.id())
}
