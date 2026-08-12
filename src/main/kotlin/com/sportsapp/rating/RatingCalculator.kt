package com.sportsapp.rating

import com.sportsapp.common.AppProperties
import org.springframework.stereotype.Component
import java.math.BigDecimal
import java.math.RoundingMode

enum class VoterRole { ATHLETE, COACH, REFEREE }

data class Vote(val role: VoterRole, val score: BigDecimal, val weight: Int)

data class RatingResult(
    /** Media dos colegas. null enquanto o quorum nao for atingido. */
    val peerAvg: BigDecimal?,
    val peerVoteCount: Int,
    val coachScore: BigDecimal?,
    val refereeScore: BigDecimal?,
    /** Media ponderada geral. null enquanto nao houver quorum. */
    val weightedAvg: BigDecimal?,
    val totalWeight: Int,
    val quorumReached: Boolean,
)

/**
 * Calculo da nota de desempenho.
 *
 * CORRECAO em relacao a especificacao original:
 *   errado: (soma_notas_atletas * 1 + nota_tecnico * 3) / total_de_votos
 *   certo:  soma(nota_i * peso_i) / soma(peso_i)
 *
 * O denominador de uma media ponderada e a soma dos PESOS, nao a contagem
 * de votos. Com 10 atletas dando 6 e o tecnico dando 10:
 *   formula original -> (60 + 30) / 11  = 8,18   (inflado)
 *   formula correta  -> (60 + 30) / 13  = 6,92
 *
 * O peso vem de cada voto (coluna `weight`, congelada na hora do voto) e nao
 * da configuracao atual — mudar a politica de pesos nao pode reescrever o passado.
 */
@Component
class RatingCalculator(private val props: AppProperties) {

    fun compute(votes: List<Vote>): RatingResult {
        val peer = votes.filter { it.role == VoterRole.ATHLETE }
        val quorumReached = peer.size >= props.rules.peerVoteQuorum

        val coachScore = votes.firstOrNull { it.role == VoterRole.COACH }?.score
        val refereeScore = votes.firstOrNull { it.role == VoterRole.REFEREE }?.score

        val totalWeight = votes.sumOf { it.weight }

        // Enquanto o quorum nao e atingido, nada de media e exposto.
        // Com poucos votantes a media identifica quem votou o que.
        if (!quorumReached || votes.isEmpty()) {
            return RatingResult(
                peerAvg = null, peerVoteCount = peer.size,
                coachScore = coachScore, refereeScore = refereeScore,
                weightedAvg = null, totalWeight = totalWeight, quorumReached = false,
            )
        }

        val peerAvg = peer.sumOf { it.score }
            .divide(BigDecimal(peer.size), 4, RoundingMode.HALF_UP)

        val numerator = votes.fold(BigDecimal.ZERO) { acc, v ->
            acc + v.score.multiply(BigDecimal(v.weight))
        }
        val weightedAvg = numerator.divide(BigDecimal(totalWeight), 4, RoundingMode.HALF_UP)

        return RatingResult(
            peerAvg = display(peerAvg),
            peerVoteCount = peer.size,
            coachScore = coachScore,
            refereeScore = refereeScore,
            weightedAvg = display(weightedAvg),
            totalWeight = totalWeight,
            quorumReached = true,
        )
    }

    /**
     * Arredonda o valor EXIBIDO (padrao: 0,5).
     *
     * A media atualiza a cada voto novo, conforme decidido no produto. O efeito
     * colateral e que a partir do 5o voto da para deduzir a nota individual pela
     * diferenca entre duas leituras. O arredondamento nao elimina o problema,
     * mas faz a maioria dos votos nao mover o numero exibido.
     * Configurar `app.rules.peer-avg-rounding: 0` desativa.
     */
    private fun display(value: BigDecimal): BigDecimal {
        val step = props.rules.peerAvgRounding
        if (step <= 0.0) return value.setScale(2, RoundingMode.HALF_UP)
        val s = BigDecimal.valueOf(step)
        return value.divide(s, 0, RoundingMode.HALF_UP).multiply(s).setScale(2, RoundingMode.HALF_UP)
    }

    fun weightFor(role: VoterRole): Int = when (role) {
        VoterRole.ATHLETE -> props.rules.weightAthlete
        VoterRole.COACH -> props.rules.weightCoach
        VoterRole.REFEREE -> props.rules.weightReferee
    }
}
