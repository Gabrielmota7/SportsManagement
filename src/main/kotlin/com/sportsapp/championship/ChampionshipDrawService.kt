package com.sportsapp.championship

import com.sportsapp.championship.domain.*
import com.sportsapp.championship.dto.*
import com.sportsapp.common.Errors
import com.sportsapp.match.MatchRepository
import com.sportsapp.match.MatchService
import com.sportsapp.team.TeamRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Service
class ChampionshipDrawService(
    private val championships: ChampionshipRepository,
    private val championshipService: ChampionshipService,
    private val teamEntries: ChampionshipTeamEntryRepository,
    private val bracketEntries: ChampionshipBracketEntryRepository,
    private val matches: MatchRepository,
    private val matchService: MatchService,
    private val teams: TeamRepository,
) {

    @Transactional
    fun draw(championshipId: UUID, actorId: UUID, req: TriggerDrawRequest): DrawResultDto {
        val championship = championships.findByIdAndDeletedAtIsNull(championshipId)
            ?: throw Errors.notFound("Campeonato")
        championshipService.requireStaff(championshipId, actorId)

        if (championship.status != ChampionshipStatus.IN_PROGRESS) {
            throw Errors.conflict("CHAMPIONSHIP_NOT_STARTED", "So e possivel sortear com o campeonato em andamento.")
        }
        if (matches.existsByChampionshipId(championshipId)) {
            throw Errors.conflict("DRAW_ALREADY_DONE", "Este campeonato ja tem partidas — sorteio ja foi feito.")
        }

        val acceptedTeamIds = teamEntries.findByChampionshipId(championshipId)
            .filter { it.status == ChampionshipTeamStatus.ACCEPTED }
            .map { it.teamId }
        if (acceptedTeamIds.size < 2) {
            throw Errors.unprocessable("NOT_ENOUGH_TEAMS", "E preciso pelo menos 2 equipes aceitas pra sortear.")
        }

        // Gravado agora — o mata-mata usa isso pra calcular a data de rodadas futuras,
        // criadas bem depois desta chamada (so quando a rodada anterior termina).
        championship.drawStartDate = req.startDate
        championship.roundIntervalDays = req.roundIntervalDays.toShort()
        championships.save(championship)

        return when (championship.format) {
            ChampionshipFormat.LEAGUE -> generateLeague(championship, acceptedTeamIds, actorId, req)
            ChampionshipFormat.KNOCKOUT -> generateKnockout(championship, acceptedTeamIds, actorId, req)
        }
    }

    /**
     * Metodo da roda (circle method): embaralha os times, completa com um bye
     * ficticio se o numero for impar, e roda N-1 rodadas fixando o primeiro
     * time e girando os demais — cada time joga contra todos os outros
     * exatamente uma vez. Ida e volta reusa as mesmas duplas com mando invertido.
     */
    private fun generateLeague(
        championship: Championship,
        teamIds: List<UUID>,
        actorId: UUID,
        req: TriggerDrawRequest,
    ): DrawResultDto {
        val shuffled: MutableList<UUID?> = teamIds.shuffled().toMutableList()
        if (shuffled.size % 2 != 0) shuffled.add(null)
        val n = shuffled.size
        val roundsPerLeg = n - 1

        val pairingsByRound = mutableListOf<List<Pair<UUID, UUID>>>()
        val current = shuffled.toMutableList()
        repeat(roundsPerLeg) {
            val roundPairs = (0 until n / 2).mapNotNull { i ->
                val a = current[i]
                val b = current[n - 1 - i]
                if (a != null && b != null) a to b else null
            }
            pairingsByRound.add(roundPairs)
            val last = current.removeAt(n - 1)
            current.add(1, last)
        }

        var created = 0
        fun createRound(roundOffset: Int, pairs: List<Pair<UUID, UUID>>, swap: Boolean) {
            pairs.forEach { (a, b) ->
                val home = if (swap) b else a
                val away = if (swap) a else b
                matchService.createChampionshipMatch(
                    championshipId = championship.id,
                    sportId = championship.sportId,
                    homeTeamId = home,
                    awayTeamId = away,
                    actorId = actorId,
                    scheduledAt = req.startDate.plus(Duration.ofDays(roundOffset.toLong() * req.roundIntervalDays)),
                    location = null,
                    round = (roundOffset + 1).toShort(),
                    requiresWinner = false,
                )
                created++
            }
        }

        pairingsByRound.forEachIndexed { idx, pairs -> createRound(idx, pairs, swap = false) }
        var totalRounds = roundsPerLeg
        if (championship.doubleRoundRobin) {
            pairingsByRound.forEachIndexed { idx, pairs -> createRound(roundsPerLeg + idx, pairs, swap = true) }
            totalRounds += roundsPerLeg
        }

        return DrawResultDto(championship.format, totalRounds, created)
    }

    /**
     * bracketSize = proxima potencia de 2 >= N; byes = bracketSize - N (nunca
     * >= bracketSize/2, entao nenhuma posicao da rodada 2 recebe dois byes).
     * Rodada 1 nasce com todas as posicoes; times com bye avancam na hora
     * (advance sincrono); as demais rodadas nascem vazias.
     */
    private fun generateKnockout(
        championship: Championship,
        teamIds: List<UUID>,
        actorId: UUID,
        req: TriggerDrawRequest,
    ): DrawResultDto {
        val n = teamIds.size
        var bracketSize = 1
        while (bracketSize < n) bracketSize *= 2
        val byes = bracketSize - n
        val totalRounds = Integer.numberOfTrailingZeros(bracketSize)

        val slots: List<UUID?> = (teamIds.shuffled() + List(byes) { null }).shuffled()

        var roundSize = bracketSize / 2
        for (round in 1..totalRounds) {
            for (pos in 0 until roundSize) {
                bracketEntries.save(
                    ChampionshipBracketEntry(championshipId = championship.id, round = round.toShort(), position = pos.toShort())
                )
            }
            roundSize /= 2
        }

        var created = 0
        for (i in 0 until bracketSize / 2) {
            val home = slots[2 * i]
            val away = slots[2 * i + 1]
            val entry = bracketEntries.findByChampionshipIdAndRoundAndPosition(championship.id, 1, i.toShort())!!
            entry.homeTeamId = home
            entry.awayTeamId = away

            if (home != null && away != null) {
                val match = matchService.createChampionshipMatch(
                    championshipId = championship.id,
                    sportId = championship.sportId,
                    homeTeamId = home,
                    awayTeamId = away,
                    actorId = actorId,
                    scheduledAt = req.startDate,
                    location = null,
                    round = 1,
                    requiresWinner = true,
                )
                entry.matchId = match.id
                bracketEntries.save(entry)
                created++
            } else {
                bracketEntries.save(entry)
                val advancingTeam = home ?: away
                if (advancingTeam != null) {
                    advance(championship.id, 1, i.toShort(), advancingTeam)
                }
            }
        }

        return DrawResultDto(championship.format, totalRounds, created)
    }

    /**
     * Disparado pelo ChampionshipBracketListener quando uma partida de chaveamento termina.
     *
     * REQUIRES_NEW de proposito: chamado a partir de um @TransactionalEventListener(AFTER_COMMIT),
     * onde o TransactionSynchronizationManager ainda enxerga a transacao original (ja commitada)
     * como "ativa" por uma janela curta. Com a propagacao padrao (REQUIRED) isso faz o Spring
     * tentar reaproveitar essa transacao already-finished em vez de abrir uma nova — a escrita
     * fica orfa, sem excecao nenhuma (achado testando: partida da proxima rodada nunca era criada,
     * apesar do codigo executar sem erro do inicio ao fim). REQUIRES_NEW forca conexao/transacao
     * proprias, sempre.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun advanceFromMatch(championshipId: UUID, matchId: UUID, winnerTeamId: UUID) {
        val entry = bracketEntries.findByMatchId(matchId) ?: return // nao e partida de chaveamento (ex: liga)
        advance(championshipId, entry.round, entry.position, winnerTeamId)
    }

    private fun advance(championshipId: UUID, fromRound: Short, fromPosition: Short, winnerTeamId: UUID) {
        val toRound = (fromRound + 1).toShort()
        val toPosition = (fromPosition / 2).toShort()
        // Sem entrada de destino = fromRound era a final, chaveamento acabou.
        val entry = bracketEntries.findByChampionshipIdAndRoundAndPosition(championshipId, toRound, toPosition) ?: return

        if (fromPosition % 2 == 0) entry.homeTeamId = winnerTeamId else entry.awayTeamId = winnerTeamId

        if (entry.homeTeamId != null && entry.awayTeamId != null) {
            val championship = championships.findById(championshipId).orElseThrow { Errors.notFound("Campeonato") }
            val startDate = championship.drawStartDate ?: Instant.now()
            val interval = (championship.roundIntervalDays ?: 7).toLong()
            val scheduledAt = startDate.plus(Duration.ofDays((toRound - 1) * interval))

            val match = matchService.createChampionshipMatch(
                championshipId = championshipId,
                sportId = championship.sportId,
                homeTeamId = entry.homeTeamId!!,
                awayTeamId = entry.awayTeamId!!,
                actorId = championship.createdBy,
                scheduledAt = scheduledAt,
                location = null,
                round = toRound,
                requiresWinner = true,
            )
            entry.matchId = match.id
        }
        bracketEntries.save(entry)
    }

    @Transactional(readOnly = true)
    fun bracket(championshipId: UUID): BracketDto {
        val championship = championships.findByIdAndDeletedAtIsNull(championshipId) ?: throw Errors.notFound("Campeonato")
        if (championship.format != ChampionshipFormat.KNOCKOUT) {
            throw Errors.unprocessable("NOT_A_KNOCKOUT_CHAMPIONSHIP", "Este campeonato nao e mata-mata.")
        }

        val entries = bracketEntries.findByChampionshipIdOrderByRoundAscPositionAsc(championshipId)
        val teamIds = entries.flatMap { listOfNotNull(it.homeTeamId, it.awayTeamId) }.toSet()
        val teamById = teams.findAllById(teamIds).associateBy { it.id }
        val totalRounds = entries.maxOfOrNull { it.round.toInt() } ?: 0

        return BracketDto(
            totalRounds = totalRounds,
            entries = entries.map { e ->
                BracketEntryDto(
                    round = e.round,
                    position = e.position,
                    homeTeamId = e.homeTeamId,
                    homeTeamName = e.homeTeamId?.let { teamById[it]?.name },
                    awayTeamId = e.awayTeamId,
                    awayTeamName = e.awayTeamId?.let { teamById[it]?.name },
                    matchId = e.matchId,
                )
            },
        )
    }
}
