package com.sportsapp.auth

import com.sportsapp.auth.dto.*
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1")
class AuthController(private val authService: AuthService) {

    /** POST /api/v1/auth/google — login e cadastro no mesmo endpoint. */
    @PostMapping("/auth/google")
    fun google(@Valid @RequestBody body: GoogleAuthRequest): AuthResponse =
        authService.loginWithGoogle(body)

    /** POST /api/v1/auth/register — cadastro por email+senha. Conta liberada na hora. */
    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    fun register(@Valid @RequestBody body: RegisterRequest): AuthResponse =
        authService.register(body)

    /** POST /api/v1/auth/login */
    @PostMapping("/auth/login")
    fun login(@Valid @RequestBody body: LoginRequest): AuthResponse =
        authService.login(body)

    @PostMapping("/auth/refresh")
    fun refresh(@Valid @RequestBody body: RefreshRequest): AuthResponse =
        authService.refresh(body.refreshToken)

    @PostMapping("/auth/logout")
    fun logout(): ResponseEntity<Void> {
        authService.logout(CurrentUser.id())
        return ResponseEntity.noContent().build()
    }

    /** POST /api/v1/auth/password-reset/request — sempre 204, mesmo se o email nao existir. */
    @PostMapping("/auth/password-reset/request")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun requestPasswordReset(@Valid @RequestBody body: RequestPasswordResetRequest) {
        authService.requestPasswordReset(body)
    }

    @PostMapping("/auth/password-reset/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun confirmPasswordReset(@Valid @RequestBody body: ConfirmPasswordResetRequest) {
        authService.confirmPasswordReset(body)
    }

    @PostMapping("/auth/email/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun verifyEmail(@Valid @RequestBody body: VerifyEmailRequest) {
        authService.verifyEmail(body)
    }

    /** POST /api/v1/users/me/email/resend-verification — autenticado, sem email no body. */
    @PostMapping("/users/me/email/resend-verification")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun resendVerification() {
        authService.resendVerification(CurrentUser.id())
    }

    /**
     * POST /api/v1/users/me/onboarding
     * Define papel e data de nascimento. E aqui que o gate de 16 anos age —
     * por isso ele nao fica no /auth/google: o Google nao informa idade.
     */
    @PostMapping("/users/me/onboarding")
    fun onboarding(@Valid @RequestBody body: OnboardingRequest): UserProfileDto =
        authService.completeOnboarding(CurrentUser.id(), body)

    /** GET /api/v1/users/me — perfil do usuario autenticado. Primeira chamada do app ao abrir. */
    @GetMapping("/users/me")
    fun me(): UserProfileDto = authService.me(CurrentUser.id())

    /** PUT /api/v1/users/me/nickname — so pode ser chamado uma vez, ver AuthService.setNickname. */
    @PutMapping("/users/me/nickname")
    fun setNickname(@Valid @RequestBody body: SetNicknameRequest): UserProfileDto =
        authService.setNickname(CurrentUser.id(), body.nickname)

    /** GET /api/v1/users/search?q=... — substring case-insensitive em apelido/nome, so perfil PUBLIC. */
    @GetMapping("/users/search")
    fun search(@RequestParam q: String): List<UserSearchResultDto> = authService.searchUsers(q)
}

data class RefreshRequest(@field:NotBlank val refreshToken: String)
