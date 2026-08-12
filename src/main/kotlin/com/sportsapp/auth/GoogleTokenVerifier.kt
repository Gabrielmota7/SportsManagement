package com.sportsapp.auth

import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.sportsapp.common.AppProperties
import com.sportsapp.common.Errors
import org.springframework.stereotype.Component

data class GoogleIdentity(
    val sub: String,
    val email: String,
    val name: String?,
    val pictureUrl: String?,
)

/**
 * Valida o id_token do Google.
 *
 * Nao implemente isso a mao. A biblioteca oficial verifica assinatura,
 * rotacao de chaves, `iss`, `aud`, `exp` e clock skew. Cada um desses
 * itens ja foi um CVE em alguma implementacao caseira.
 */
@Component
class GoogleTokenVerifier(props: AppProperties) {

    private val verifier: GoogleIdTokenVerifier =
        GoogleIdTokenVerifier.Builder(NetHttpTransport(), GsonFactory.getDefaultInstance())
            .setAudience(props.google.clientIds)   // aceita android + ios + web
            .build()

    fun verify(idToken: String): GoogleIdentity {
        val token = try {
            verifier.verify(idToken)
        } catch (e: Exception) {
            throw Errors.unauthorized("INVALID_ID_TOKEN", "Token do Google invalido.")
        } ?: throw Errors.unauthorized("INVALID_ID_TOKEN", "Token do Google invalido ou expirado.")

        val payload = token.payload

        // Sem email verificado nao ha identidade confiavel.
        if (payload.emailVerified != true) {
            throw Errors.unauthorized("EMAIL_NOT_VERIFIED", "E-mail do Google nao verificado.")
        }

        return GoogleIdentity(
            sub = payload.subject,
            email = payload.email,
            name = payload["name"] as? String,
            pictureUrl = payload["picture"] as? String,
        )
    }
}
