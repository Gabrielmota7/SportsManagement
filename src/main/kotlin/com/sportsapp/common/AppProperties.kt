package com.sportsapp.common

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties(prefix = "app")
data class AppProperties(
    val google: Google,
    val jwt: Jwt,
    val rules: Rules,
    val cors: Cors,
) {
    /**
     * App nativo nao passa por CORS — isso existe pro build web do Expo e pra
     * qualquer painel futuro. Sem um CorsConfigurationSource, o `.cors { }` do
     * SecurityConfig nao aplica regra nenhuma e o navegador bloqueia tudo.
     */
    data class Cors(
        val allowedOrigins: List<String>,
    )

    data class Google(
        /** Um client ID por plataforma (android, ios, web). Todos aceitos como audience. */
        val clientIds: List<String>,
    ) {
        init { require(clientIds.isNotEmpty()) { "app.google.client-ids nao configurado" } }
    }

    data class Jwt(
        val issuer: String,
        val secret: String,
        val accessTokenTtl: Duration,
        val refreshTokenTtl: Duration,
    ) {
        init {
            // Falhar no boot e melhor do que assinar JWT com segredo fraco em producao.
            require(secret.toByteArray().size >= 32) { "app.jwt.secret precisa ter no minimo 32 bytes" }
        }
    }

    data class Rules(
        val minimumAgeYears: Int,
        /** Media de colegas so e exposta a partir deste numero de votos. */
        val peerVoteQuorum: Int,
        /** Arredondamento da media exibida. 0.5 dificulta deducao por diferenca. 0 desativa. */
        val peerAvgRounding: Double,
        val weightAthlete: Int,
        val weightCoach: Int,
        val weightReferee: Int,
        val freePlanMaxOwnedTeams: Int,
        /** HEAD_COACH + ASSISTANT_COACH somados, contando o proprio time — ver TeamService.requireCoachSlotAvailable. */
        val maxTeamsAsCoach: Int,
        val chatWindowHours: Long,
        /** Janela pra votar depois que a partida termina. Fecha sozinha via job agendado. */
        val votingWindowHours: Long,
        val emailVerificationTtlHours: Long,
        val passwordResetTtlMinutes: Long,
    )
}
