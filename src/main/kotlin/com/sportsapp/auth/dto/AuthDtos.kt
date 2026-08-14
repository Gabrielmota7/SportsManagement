package com.sportsapp.auth.dto

import com.sportsapp.auth.domain.Gender
import com.sportsapp.auth.domain.User
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Past
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.LocalDate
import java.util.UUID

data class GoogleAuthRequest(
    @field:NotBlank val idToken: String,
    val device: DeviceInfo? = null,
)

data class DeviceInfo(
    val fcmToken: String? = null,
    val platform: String? = null,
    val label: String? = null,
)

data class RegisterRequest(
    @field:NotBlank @field:Email @field:Size(max = 254) val email: String,
    /** 72 = limite efetivo do bcrypt; senha maior que isso e truncada silenciosamente. */
    @field:NotBlank @field:Size(min = 8, max = 72) val password: String,
    @field:NotBlank @field:Size(min = 2, max = 80) val displayName: String,
    val device: DeviceInfo? = null,
)

data class LoginRequest(
    @field:NotBlank @field:Email val email: String,
    @field:NotBlank val password: String,
    val device: DeviceInfo? = null,
)

data class RequestPasswordResetRequest(
    @field:NotBlank @field:Email val email: String,
)

data class ConfirmPasswordResetRequest(
    @field:NotBlank val token: String,
    @field:NotBlank @field:Size(min = 8, max = 72) val newPassword: String,
)

data class VerifyEmailRequest(
    @field:NotBlank val token: String,
)

data class AuthResponse(
    val created: Boolean,
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long,
    val user: UserProfileDto,
)

data class OnboardingRequest(
    @field:NotNull val isCoach: Boolean?,
    @field:NotNull val isAthlete: Boolean?,
    /** Obrigatoria: alimenta o gate de idade minima. Nunca retornada. */
    @field:NotNull @field:Past val birthDate: LocalDate?,
    val gender: Gender? = null,
    val profileVisibilityPrivate: Boolean = false,
)

/**
 * Note o que NAO existe aqui: CPF e birthDate.
 * O DTO e a fronteira — se o campo nao esta no DTO, ele nao vaza.
 */
data class UserProfileDto(
    val id: UUID,
    val displayName: String,
    /** Cru, sem resolucao — no proprio perfil faz sentido ver os dois campos separados. */
    val nickname: String?,
    val email: String?,
    val emailVerified: Boolean,
    val photoUrl: String?,
    val isCoach: Boolean,
    val isAthlete: Boolean,
    val onboardingCompleted: Boolean,
    val gender: Gender?,
) {
    companion object {
        fun from(u: User) = UserProfileDto(
            id = u.id,
            displayName = u.displayName,
            nickname = u.nickname,
            email = u.email,
            emailVerified = u.emailVerified,
            photoUrl = u.photoUrl,
            isCoach = u.isCoach,
            isAthlete = u.isAthlete,
            onboardingCompleted = u.onboardingCompleted,
            gender = u.gender,
        )
    }
}

/** So pode ser definido uma vez — ver AuthService.setNickname. Trocar mais de uma vez fica pra depois. */
data class SetNicknameRequest(
    @field:NotBlank
    @field:Size(min = 3, max = 24)
    @field:Pattern(regexp = "^[a-zA-Z0-9_.]+$", message = "Apelido so pode ter letras, numeros, ponto e underscore.")
    val nickname: String,
)

data class UserSearchResultDto(
    val id: UUID,
    val displayName: String,
    val nickname: String?,
    val photoUrl: String?,
)
