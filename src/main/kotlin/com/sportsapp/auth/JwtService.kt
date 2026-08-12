package com.sportsapp.auth

import com.sportsapp.common.AppProperties
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.stereotype.Service
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.Date
import java.util.UUID

@Service
class JwtService(private val props: AppProperties) {

    private val key = Keys.hmacShaKeyFor(props.jwt.secret.toByteArray())
    private val random = SecureRandom()

    fun issueAccessToken(userId: UUID, isCoach: Boolean, isAthlete: Boolean): String {
        val now = Instant.now()
        return Jwts.builder()
            .issuer(props.jwt.issuer)
            .subject(userId.toString())
            .claim("coach", isCoach)
            .claim("athlete", isAthlete)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plus(props.jwt.accessTokenTtl)))
            .signWith(key)
            .compact()
    }

    fun parseUserId(token: String): UUID? = try {
        val claims = Jwts.parser().verifyWith(key).requireIssuer(props.jwt.issuer)
            .build().parseSignedClaims(token).payload
        UUID.fromString(claims.subject)
    } catch (e: Exception) {
        null   // assinatura invalida, expirado, malformado — tudo vira "nao autenticado"
    }

    /**
     * Refresh token e opaco (nao JWT) de proposito: permite revogacao imediata
     * e pode virar cookie HttpOnly na versao web sem mudar o fluxo.
     */
    fun generateRefreshToken(): String {
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun hash(token: String): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(token.toByteArray())
}
