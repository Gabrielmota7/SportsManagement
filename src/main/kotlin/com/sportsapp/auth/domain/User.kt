package com.sportsapp.auth.domain

import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class Gender { MALE, FEMALE, MIXED }
enum class ProfileVisibility { PUBLIC, PRIVATE }
enum class VerificationPurpose { EMAIL_VERIFICATION, PASSWORD_RESET }

@Entity
@Table(name = "users")
class User(
    @Id
    var id: UUID = UUID.randomUUID(),

    @Column(name = "google_sub", unique = true)
    var googleSub: String? = null,

    /**
     * TEXT simples — unicidade e busca case-insensitive vem do indice
     * `uq_users_email_lower (lower(email))` da V4, nao de um CHECK/UNIQUE
     * comum. Ver `UserRepository.findByEmail`.
     */
    var email: String? = null,

    /** Null pra quem so entra via Google. Nunca serializado em nenhum DTO. */
    @Column(name = "password_hash")
    var passwordHash: String? = null,

    @Column(name = "email_verified_at")
    var emailVerifiedAt: Instant? = null,

    @Column(name = "display_name", nullable = false)
    var displayName: String = "",

    /** Unico na plataforma (indice funcional lower() da V9), so pode ser definido uma vez. */
    var nickname: String? = null,

    @Column(name = "photo_url")
    var photoUrl: String? = null,

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    var gender: Gender? = null,

    /**
     * Dado sensivel: usado apenas para o gate de idade minima.
     * Nunca serializado em nenhum DTO de resposta.
     */
    @Column(name = "birth_date")
    var birthDate: LocalDate? = null,

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "profile_visibility", nullable = false)
    var profileVisibility: ProfileVisibility = ProfileVisibility.PUBLIC,

    @Column(name = "is_coach", nullable = false)
    var isCoach: Boolean = false,

    @Column(name = "is_athlete", nullable = false)
    var isAthlete: Boolean = false,

    @Column(name = "onboarding_done_at")
    var onboardingDoneAt: Instant? = null,

    @Column(name = "anonymized_at")
    var anonymizedAt: Instant? = null,

    @Column(name = "created_at", nullable = false)
    var createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    val onboardingCompleted: Boolean get() = onboardingDoneAt != null
    val isAnonymized: Boolean get() = anonymizedAt != null
    val emailVerified: Boolean get() = emailVerifiedAt != null

    @PreUpdate fun touch() { updatedAt = Instant.now() }
}

/**
 * Nome mostrado pros OUTROS (elenco, escalacao, comissao) — apelido substitui
 * o nome de exibicao quando definido. No proprio perfil (UserProfileDto) os
 * dois campos crus continuam expostos sem essa resolucao.
 */
val User.effectiveName: String
    get() = nickname?.takeIf { it.isNotBlank() } ?: displayName

@Entity
@Table(name = "refresh_tokens")
class RefreshToken(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) var userId: UUID = UUID.randomUUID(),
    /** SHA-256 do token. O valor em claro existe apenas na resposta HTTP. */
    @Column(name = "token_hash", nullable = false) var tokenHash: ByteArray = ByteArray(0),
    @Column(name = "device_label") var deviceLabel: String? = null,
    @Column(name = "expires_at", nullable = false) var expiresAt: Instant = Instant.now(),
    @Column(name = "revoked_at") var revokedAt: Instant? = null,
    @Column(name = "replaced_by") var replacedBy: UUID? = null,
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.now(),
) {
    fun isUsable(now: Instant = Instant.now()) = revokedAt == null && expiresAt.isAfter(now)
}

@Entity
@Table(name = "user_verification_tokens")
class UserVerificationToken(
    @Id var id: UUID = UUID.randomUUID(),
    @Column(name = "user_id", nullable = false) var userId: UUID = UUID.randomUUID(),

    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false) var purpose: VerificationPurpose = VerificationPurpose.EMAIL_VERIFICATION,

    /** SHA-256. O valor em claro so existe no email enviado (ou no log do stub). */
    @Column(name = "token_hash", nullable = false) var tokenHash: ByteArray = ByteArray(0),
    @Column(name = "expires_at", nullable = false) var expiresAt: Instant = Instant.now(),
    @Column(name = "used_at") var usedAt: Instant? = null,
    @Column(name = "created_at", nullable = false) var createdAt: Instant = Instant.now(),
) {
    fun rejectionReason(now: Instant = Instant.now()): String? = when {
        usedAt != null -> "TOKEN_ALREADY_USED"
        expiresAt.isBefore(now) -> "TOKEN_EXPIRED"
        else -> null
    }
}
