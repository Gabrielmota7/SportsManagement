package com.sportsapp.auth

import com.sportsapp.auth.domain.ProfileVisibility
import com.sportsapp.auth.domain.RefreshToken
import com.sportsapp.auth.domain.User
import com.sportsapp.auth.domain.UserVerificationToken
import com.sportsapp.auth.domain.VerificationPurpose
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.UUID

interface UserRepository : JpaRepository<User, UUID> {
    fun findByGoogleSub(googleSub: String): User?

    /** Case-insensitive de proposito — mesma semantica do indice uq_users_email_lower (V4). */
    @Query("select u from User u where lower(u.email) = lower(:email)")
    fun findByEmail(@Param("email") email: String): User?

    /** Case-insensitive — mesma semantica do indice uq_users_nickname_lower (V9). */
    @Query("select u from User u where lower(u.nickname) = lower(:nickname)")
    fun findByNickname(@Param("nickname") nickname: String): User?

    /** Substring case-insensitive em apelido OU nome de exibicao. `q` ja vem com % / _ escapados. */
    @Query(
        "select u from User u where u.anonymizedAt is null and u.profileVisibility = :visibility " +
            "and (lower(u.nickname) like lower(concat('%', :q, '%')) escape '\\' " +
            "or lower(u.displayName) like lower(concat('%', :q, '%')) escape '\\') " +
            "order by u.displayName"
    )
    fun search(@Param("q") q: String, @Param("visibility") visibility: ProfileVisibility, pageable: Pageable): List<User>
}

interface RefreshTokenRepository : JpaRepository<RefreshToken, UUID> {
    fun findByTokenHash(tokenHash: ByteArray): RefreshToken?

    @Modifying
    @Query("update RefreshToken t set t.revokedAt = :now where t.userId = :userId and t.revokedAt is null")
    fun revokeAllForUser(@Param("userId") userId: UUID, @Param("now") now: Instant): Int
}

interface UserVerificationTokenRepository : JpaRepository<UserVerificationToken, UUID> {
    fun findByTokenHash(tokenHash: ByteArray): UserVerificationToken?

    @Modifying
    @Query(
        "update UserVerificationToken t set t.usedAt = :now " +
            "where t.userId = :userId and t.purpose = :purpose and t.usedAt is null"
    )
    fun invalidateAllForUser(
        @Param("userId") userId: UUID,
        @Param("purpose") purpose: VerificationPurpose,
        @Param("now") now: Instant,
    ): Int
}
