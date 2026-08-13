package com.sportsapp.auth

import com.sportsapp.auth.domain.RefreshToken
import com.sportsapp.auth.domain.ProfileVisibility
import com.sportsapp.auth.domain.User
import com.sportsapp.auth.domain.UserVerificationToken
import com.sportsapp.auth.domain.VerificationPurpose
import com.sportsapp.auth.dto.*
import com.sportsapp.common.AppProperties
import com.sportsapp.common.EmailSender
import com.sportsapp.common.Errors
import com.sportsapp.notification.NotificationService
import org.springframework.data.domain.PageRequest
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Service
class AuthService(
    private val users: UserRepository,
    private val refreshTokens: RefreshTokenRepository,
    private val verificationTokens: UserVerificationTokenRepository,
    private val googleVerifier: GoogleTokenVerifier,
    private val jwt: JwtService,
    private val agePolicy: AgePolicy,
    private val passwordEncoder: PasswordEncoder,
    private val emailSender: EmailSender,
    private val notificationService: NotificationService,
    private val props: AppProperties,
) {

    @Transactional
    fun loginWithGoogle(request: GoogleAuthRequest): AuthResponse {
        val identity = googleVerifier.verify(request.idToken)

        // Reconhece a conta por google_sub OU (se ainda nao vinculada) por email —
        // isso cobre quem se cadastrou por email+senha e agora usa "Continuar com Google".
        val byGoogleSub = users.findByGoogleSub(identity.sub)
        val byEmail = byGoogleSub ?: users.findByEmail(identity.email)

        // Checagem de conta excluida ANTES de qualquer escrita, pra nao reabrir conta anonimizada.
        if (byEmail?.isAnonymized == true) {
            throw Errors.forbidden("ACCOUNT_DELETED", "Esta conta foi excluida permanentemente.")
        }

        val isNew = byEmail == null
        val user = byEmail ?: users.save(
            User(
                googleSub = identity.sub,
                email = identity.email,
                displayName = identity.name?.takeIf { it.isNotBlank() } ?: "Atleta",
                photoUrl = identity.pictureUrl,
                emailVerifiedAt = Instant.now(),
            )
        )

        if (!isNew) {
            // Vincula o Google a uma conta ja existente (por google_sub ou, agora, por email
            // de uma conta manual) e sincroniza foto/verificacao — Google ja provou o email.
            user.googleSub = identity.sub
            user.emailVerifiedAt = user.emailVerifiedAt ?: Instant.now()
            identity.pictureUrl?.let { user.photoUrl = it }
        }

        return buildAuthResponse(user, created = isNew, device = request.device)
    }

    @Transactional
    fun register(request: RegisterRequest): AuthResponse {
        val email = request.email.trim()
        users.findByEmail(email)?.let { existing ->
            if (existing.isAnonymized) {
                throw Errors.forbidden("ACCOUNT_DELETED", "Esta conta foi excluida permanentemente.")
            }
            // De proposito: registro NUNCA "adota" uma conta existente (nem Google, nem manual).
            // Deixar isso vincular por email abriria sequestro de conta pra quem so sabe o email alheio.
            throw Errors.conflict(
                "EMAIL_ALREADY_REGISTERED",
                "Este e-mail ja tem conta. Faca login ou recupere sua senha.",
            )
        }

        val user = users.save(
            User(
                email = email,
                passwordHash = passwordEncoder.encode(request.password),
                displayName = request.displayName.trim(),
            )
        )
        issueVerificationToken(user, VerificationPurpose.EMAIL_VERIFICATION)

        return buildAuthResponse(user, created = true, device = request.device)
    }

    @Transactional
    fun login(request: LoginRequest): AuthResponse {
        val user = users.findByEmail(request.email.trim())
        val hash = user?.passwordHash
        // Mesma mensagem generica pra: email nao existe, conta so-Google, conta anonimizada,
        // ou senha errada. Nao da pra deduzir qual caso e, de proposito.
        if (user == null || hash == null || user.isAnonymized || !passwordEncoder.matches(request.password, hash)) {
            throw Errors.unauthorized("INVALID_CREDENTIALS", "E-mail ou senha invalidos.")
        }
        return buildAuthResponse(user, created = false, device = request.device)
    }

    @Transactional
    fun requestPasswordReset(request: RequestPasswordResetRequest) {
        val user = users.findByEmail(request.email.trim())
        if (user != null && user.passwordHash != null && !user.isAnonymized) {
            issueVerificationToken(user, VerificationPurpose.PASSWORD_RESET)
        }
        // Resposta pro chamador e sempre "sucesso" (204), com ou sem conta existente —
        // nao da pra usar este endpoint pra descobrir se um e-mail esta cadastrado.
    }

    @Transactional
    fun confirmPasswordReset(request: ConfirmPasswordResetRequest) {
        val token = consumeToken(request.token, VerificationPurpose.PASSWORD_RESET)
        val user = users.findById(token.userId).orElseThrow {
            Errors.unprocessable("INVALID_TOKEN", "Token invalido ou expirado.")
        }
        user.passwordHash = passwordEncoder.encode(request.newPassword)
        // Forca novo login em todo lugar — mesmo espirito do tratamento de replay em refresh().
        refreshTokens.revokeAllForUser(user.id, Instant.now())
    }

    @Transactional
    fun verifyEmail(request: VerifyEmailRequest) {
        val token = consumeToken(request.token, VerificationPurpose.EMAIL_VERIFICATION)
        val user = users.findById(token.userId).orElseThrow {
            Errors.unprocessable("INVALID_TOKEN", "Token invalido ou expirado.")
        }
        user.emailVerifiedAt = Instant.now()
    }

    @Transactional
    fun resendVerification(userId: UUID) {
        val user = users.findById(userId).orElseThrow { Errors.notFound("Usuario") }
        if (user.emailVerified) {
            throw Errors.conflict("EMAIL_ALREADY_VERIFIED", "Este e-mail ja esta verificado.")
        }
        verificationTokens.invalidateAllForUser(user.id, VerificationPurpose.EMAIL_VERIFICATION, Instant.now())
        issueVerificationToken(user, VerificationPurpose.EMAIL_VERIFICATION)
    }

    @Transactional
    fun completeOnboarding(userId: UUID, request: OnboardingRequest): UserProfileDto {
        val user = users.findById(userId).orElseThrow { Errors.notFound("Usuario") }

        if (request.isCoach != true && request.isAthlete != true) {
            throw Errors.unprocessable("ROLE_REQUIRED", "Escolha ao menos um papel: tecnico ou atleta.")
        }

        // Gate de idade — antes de qualquer persistencia.
        agePolicy.requireEligible(request.birthDate!!)

        user.isCoach = request.isCoach == true
        user.isAthlete = request.isAthlete == true
        user.birthDate = request.birthDate
        user.gender = request.gender
        user.profileVisibility =
            if (request.profileVisibilityPrivate) ProfileVisibility.PRIVATE else ProfileVisibility.PUBLIC
        user.onboardingDoneAt = Instant.now()

        return UserProfileDto.from(user)
    }

    /**
     * Quem sou eu. Sem isso o app so descobre o proprio usuario como efeito
     * colateral de /auth/refresh — e sao esses campos (isCoach, onboardingCompleted,
     * nickname) que decidem qual tela mostrar ao abrir com sessao valida.
     */
    @Transactional(readOnly = true)
    fun me(userId: UUID): UserProfileDto {
        val user = users.findById(userId).orElseThrow { Errors.notFound("Usuario") }
        return UserProfileDto.from(user)
    }

    /** So pode ser definido uma vez — trocar mais de uma vez fica pra uma fatia futura (plano pago). */
    @Transactional
    fun setNickname(userId: UUID, raw: String): UserProfileDto {
        val user = users.findById(userId).orElseThrow { Errors.notFound("Usuario") }
        if (user.nickname != null) {
            throw Errors.conflict("NICKNAME_ALREADY_SET", "Apelido ja foi definido e nao pode ser trocado.")
        }

        val nickname = raw.trim()
        val existing = users.findByNickname(nickname)
        if (existing != null && existing.id != userId) {
            throw Errors.conflict("NICKNAME_TAKEN", "Este apelido ja esta em uso.")
        }

        user.nickname = nickname
        return UserProfileDto.from(user)
    }

    @Transactional(readOnly = true)
    fun searchUsers(rawQuery: String): List<UserSearchResultDto> {
        val query = rawQuery.trim()
        if (query.length < 2) {
            throw Errors.unprocessable("QUERY_TOO_SHORT", "Digite pelo menos 2 caracteres pra buscar.")
        }
        // Escapa curinga de LIKE que o usuario tenha digitado sem querer (% e _).
        val escaped = query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")

        return users.search(escaped, ProfileVisibility.PUBLIC, PageRequest.of(0, 20)).map {
            UserSearchResultDto(id = it.id, displayName = it.displayName, nickname = it.nickname, photoUrl = it.photoUrl)
        }
    }

    /**
     * Rotacao de refresh token: o antigo e revogado e apontado para o novo.
     * Se um token ja revogado for reapresentado, tratamos como indicio de roubo
     * e derrubamos todas as sessoes do usuario.
     */
    @Transactional
    fun refresh(rawToken: String): AuthResponse {
        val stored = refreshTokens.findByTokenHash(jwt.hash(rawToken))
            ?: throw Errors.unauthorized("INVALID_REFRESH_TOKEN", "Sessao invalida.")

        if (stored.revokedAt != null) {
            refreshTokens.revokeAllForUser(stored.userId, Instant.now())
            throw Errors.unauthorized("REFRESH_TOKEN_REUSED", "Sessao encerrada por seguranca.")
        }
        if (!stored.isUsable()) {
            throw Errors.unauthorized("REFRESH_TOKEN_EXPIRED", "Sessao expirada.")
        }

        val user = users.findById(stored.userId).orElseThrow {
            Errors.unauthorized("INVALID_REFRESH_TOKEN", "Sessao invalida.")
        }

        val response = buildAuthResponse(user, created = false, device = DeviceInfo(label = stored.deviceLabel))
        stored.revokedAt = Instant.now()
        return response
    }

    @Transactional
    fun logout(userId: UUID) {
        refreshTokens.revokeAllForUser(userId, Instant.now())
    }

    private fun buildAuthResponse(user: User, created: Boolean, device: DeviceInfo?): AuthResponse {
        val raw = jwt.generateRefreshToken()
        refreshTokens.save(
            RefreshToken(
                userId = user.id,
                tokenHash = jwt.hash(raw),
                deviceLabel = device?.label,
                expiresAt = Instant.now().plus(props.jwt.refreshTokenTtl),
            )
        )
        if (device?.fcmToken != null && device.platform != null) {
            notificationService.registerDevice(user.id, device.fcmToken, device.platform)
        }
        return AuthResponse(
            created = created,
            accessToken = jwt.issueAccessToken(user.id, user.isCoach, user.isAthlete),
            refreshToken = raw,
            expiresIn = props.jwt.accessTokenTtl.seconds,
            user = UserProfileDto.from(user),
        )
    }

    /** Gera o token opaco (reaproveita o mesmo gerador do refresh token), guarda o hash e "envia". */
    private fun issueVerificationToken(user: User, purpose: VerificationPurpose) {
        val raw = jwt.generateRefreshToken()
        val ttl = when (purpose) {
            VerificationPurpose.EMAIL_VERIFICATION -> Duration.ofHours(props.rules.emailVerificationTtlHours)
            VerificationPurpose.PASSWORD_RESET -> Duration.ofMinutes(props.rules.passwordResetTtlMinutes)
        }
        verificationTokens.save(
            UserVerificationToken(
                userId = user.id,
                purpose = purpose,
                tokenHash = jwt.hash(raw),
                expiresAt = Instant.now().plus(ttl),
            )
        )

        val (subject, body) = when (purpose) {
            VerificationPurpose.EMAIL_VERIFICATION ->
                "Confirme seu e-mail" to "Seu codigo de verificacao: $raw"
            VerificationPurpose.PASSWORD_RESET ->
                "Redefinir senha" to "Seu codigo para redefinir a senha: $raw"
        }
        emailSender.send(user.email!!, subject, body)
    }

    private fun consumeToken(rawToken: String, purpose: VerificationPurpose): UserVerificationToken {
        val token = verificationTokens.findByTokenHash(jwt.hash(rawToken))
            ?: throw Errors.unprocessable("INVALID_TOKEN", "Token invalido ou expirado.")
        if (token.purpose != purpose || token.rejectionReason() != null) {
            throw Errors.unprocessable("INVALID_TOKEN", "Token invalido ou expirado.")
        }
        token.usedAt = Instant.now()
        return token
    }
}
