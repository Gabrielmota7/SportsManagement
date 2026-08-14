package com.sportsapp.rating

import com.sportsapp.common.AppProperties
import java.math.BigDecimal
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RatingCalculatorTest {

    private fun calculator(quorum: Int = 4, rounding: Double = 0.0): RatingCalculator =
        RatingCalculator(
            AppProperties(
                google = AppProperties.Google(listOf("test-client-id")),
                jwt = AppProperties.Jwt(
                    issuer = "test",
                    secret = "0123456789012345678901234567890123",
                    accessTokenTtl = Duration.ofMinutes(15),
                    refreshTokenTtl = Duration.ofDays(30),
                ),
                rules = AppProperties.Rules(
                    minimumAgeYears = 16,
                    peerVoteQuorum = quorum,
                    peerAvgRounding = rounding,
                    weightAthlete = 1,
                    weightCoach = 3,
                    weightReferee = 1,
                    freePlanMaxOwnedTeams = 1,
                    maxTeamsAsCoach = 3,
                    chatWindowHours = 48,
                    votingWindowHours = 72,
                    emailVerificationTtlHours = 24,
                    passwordResetTtlMinutes = 30,
                ),
                cors = AppProperties.Cors(allowedOrigins = emptyList()),
            )
        )

    private fun athlete(score: String) = Vote(VoterRole.ATHLETE, BigDecimal(score), 1)
    private fun coach(score: String) = Vote(VoterRole.COACH, BigDecimal(score), 3)

    @Test
    fun `divide pela soma dos pesos, nao pela contagem de votos`() {
        val votes = List(10) { athlete("6") } + coach("10")
        val result = calculator().compute(votes)

        // (60 + 30) / 13 = 6.9231 -> a formula original daria 8.18
        assertEquals(BigDecimal("6.92"), result.weightedAvg)
        assertEquals(13, result.totalWeight)
    }

    @Test
    fun `nao expoe media antes do quorum de 4 votos`() {
        val result = calculator().compute(listOf(athlete("9"), athlete("3"), coach("8")))

        assertFalse(result.quorumReached)
        assertNull(result.peerAvg)
        assertNull(result.weightedAvg)
        // A nota do tecnico e visivel por design, independente de quorum.
        assertEquals(BigDecimal("8"), result.coachScore)
        assertEquals(2, result.peerVoteCount)
    }

    @Test
    fun `expoe media exatamente no quarto voto de colega`() {
        val votes = List(4) { athlete("7") }
        val result = calculator().compute(votes)

        assertTrue(result.quorumReached)
        assertEquals(BigDecimal("7.00"), result.peerAvg)
    }

    @Test
    fun `arredondamento para 0 ponto 5 absorve variacao de voto unico`() {
        val calc = calculator(rounding = 0.5)

        // 4 votos 7 -> media 7.0
        val before = calc.compute(List(4) { athlete("7") })
        // chega um 5o voto 8 -> media real 7.2, exibida continua 7.0
        val after = calc.compute(List(4) { athlete("7") } + athlete("8"))

        assertEquals(before.peerAvg, after.peerAvg)
    }

    @Test
    fun `usa o peso gravado no voto, nao a configuracao atual`() {
        // Voto antigo registrado quando o tecnico tinha peso 5.
        val legacy = Vote(VoterRole.COACH, BigDecimal("10"), 5)
        val votes = List(4) { athlete("5") } + legacy

        val result = calculator().compute(votes)

        // (20 + 50) / 9 = 7.7778
        assertEquals(BigDecimal("7.78"), result.weightedAvg)
        assertEquals(9, result.totalWeight)
    }

    @Test
    fun `lista vazia nao quebra`() {
        val result = calculator().compute(emptyList())
        assertNull(result.weightedAvg)
        assertEquals(0, result.totalWeight)
    }
}
