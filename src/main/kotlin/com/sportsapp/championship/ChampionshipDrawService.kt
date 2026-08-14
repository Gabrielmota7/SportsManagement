package com.sportsapp.championship

import com.sportsapp.championship.domain.*
import com.sportsapp.championship.dto.*
import com.sportsapp.common.Errors
import com.sportsapp.match.MatchRepository
import com.sportsapp.match.MatchService
import com.sportsapp.match.domain.MatchStatus
import com.sportsapp.team.TeamRepository
import org.springframework.context.ApplicationEventPublisher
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
    private val events: ApplicationEventPublisher,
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
            ChampionshipFormat.GROUP_KNOCKOUT -> generateGroupKnockout(championship, acceptedTeamIds, actorId, req)
        }
    }

    private fun generateLeague(
        championship: Championship,
        teamIds: List<UUID>,
        actorId: UUID,
        req: TriggerDrawRequest,
    ): DrawResultDto {
        val (totalRounds, created) = playRoundRobin(championship, teamIds, actorId, req, groupIndex = null, roundOffsetBase = 0)
        return DrawResultDto(championship.format, totalRounds, created)
    }

    /**
     * Divide as equipes aceitas em `req.groupCount` grupos de tamanho igual
     * (validado par — decisao de produto: deixa o terreno pronto pra series
     * ouro/prata/bronze no futuro, sem grupo quebrado no meio). O mesmo
     * embaralhamento que define os grupos vira o drawOrder de cada equipe,
     * usado como desempate final na classificacao. Cada grupo roda como uma
     * mini-liga (playRoundRobin); a fase final so eh gerada mais tarde,
     * quando os grupos terminam (ver startKnockoutPhase/maybeStartKnockoutPhase).
     */
    private fun generateGroupKnockout(
        championship: Championship,
        acceptedTeamIds: List<UUID>,
        actorId: UUID,
        req: TriggerDrawRequest,
    ): DrawResultDto {
        val groupCount = req.groupCount
        val qualifiersPerGroup = req.qualifiersPerGroup
        if (groupCount == null || qualifiersPerGroup == null) {
            throw Errors.unprocessable(
                "MISSING_GROUP_CONFIG",
                "Informe groupCount e qualifiersPerGroup pra sortear a fase de grupos.",
            )
        }
        if (acceptedTeamIds.size % groupCount != 0) {
            throw Errors.unprocessable(
                "INVALID_GROUP_COUNT",
                "O numero de equipes precisa ser divisivel pelo numero de grupos.",
            )
        }
        val groupSize = acceptedTeamIds.size / groupCount
        if (groupSize % 2 != 0) {
            throw Errors.unprocessable(
                "GROUP_SIZE_MUST_BE_EVEN",
                "Cada grupo precisa ter um numero par de equipes.",
            )
        }
        if (qualifiersPerGroup < 1 || qualifiersPerGroup > groupSize || groupCount * qualifiersPerGroup < 2) {
            throw Errors.unprocessable(
                "INVALID_QUALIFIERS_PER_GROUP",
                "Numero de classificados por grupo invalido pra esse tamanho de grupo.",
            )
        }

        championship.qualifiersPerGroup = qualifiersPerGroup.toShort()
        championships.save(championship)

        // Um unico embaralhamento serve pra duas coisas: distribuicao nos
        // grupos (indice i cai no grupo i % groupCount) e o drawOrder de
        // desempate — grupos ficam com o mesmo tamanho ja validado acima.
        val shuffled = acceptedTeamIds.shuffled()
        val entryByTeam = teamEntries.findByChampionshipId(championship.id).associateBy { it.teamId }
        shuffled.forEachIndexed { index, teamId ->
            val entry = entryByTeam[teamId] ?: return@forEachIndexed
            entry.drawOrder = index.toShort()
            entry.groupIndex = (index % groupCount).toShort()
            teamEntries.save(entry)
        }

        var totalRounds = 0
        var created = 0
        for (g in 0 until groupCount) {
            val groupTeamIds = shuffled.filterIndexed { index, _ -> index % groupCount == g }
            val (rounds, matchesCreated) = playRoundRobin(
                championship, groupTeamIds, actorId, req, groupIndex = g.toShort(), roundOffsetBase = 0,
            )
            totalRounds = rounds
            created += matchesCreated
        }

        return DrawResultDto(championship.format, totalRounds, created)
    }

    /**
     * Metodo da roda (circle method): embaralha os times, completa com um bye
     * ficticio se o numero for impar, e roda N-1 rodadas fixando o primeiro
     * time e girando os demais — cada time joga contra todos os outros
     * exatamente uma vez. Ida e volta reusa as mesmas duplas com mando invertido.
     *
     * groupIndex marca as partidas como de fase de grupos (null = liga
     * inteira, sem grupo). roundOffsetBase desloca a data de inicio — usado
     * quando essa rodada roda depois de outra fase do mesmo campeonato (nao
     * usado aqui ainda, mas mantido simetrico com buildBracket).
     */
    private fun playRoundRobin(
        championship: Championship,
        teamIds: List<UUID>,
        actorId: UUID,
        req: TriggerDrawRequest,
        groupIndex: Short?,
        roundOffsetBase: Int,
    ): Pair<Int, Int> {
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
                    scheduledAt = req.startDate.plus(Duration.ofDays((roundOffsetBase + roundOffset).toLong() * req.roundIntervalDays)),
                    location = null,
                    round = (roundOffset + 1).toShort(),
                    requiresWinner = false,
                    groupIndex = groupIndex,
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

        return totalRounds to created
    }

    private fun generateKnockout(
        championship: Championship,
        teamIds: List<UUID>,
        actorId: UUID,
        req: TriggerDrawRequest,
    ): DrawResultDto = buildBracket(championship, teamIds.shuffled(), actorId, req, roundOffsetBase = 0)

    /**
     * bracketSize = proxima potencia de 2 >= N; byes = bracketSize - N (nunca
     * >= bracketSize/2, entao nenhuma posicao da rodada 2 recebe dois byes).
     * Rodada 1 nasce com todas as posicoes; times com bye avancam na hora
     * (advance sincrono); as demais rodadas nascem vazias.
     *
     * orderedTeamIds decide o seeding: mata-mata puro passa a lista ja
     * embaralhada (aleatorio); a fase final pos-grupos passa a lista ja
     * ranqueada pela classificacao geral (1o colocado na posicao 0, ultimo
     * classificado na ultima), sem embaralhar de novo. Como o bye cai sempre
     * na ponta que sobra do par (posicao i pareia com bracketSize-1-i),
     * manter a ordem ranqueada faz quem se classificou melhor levar o bye —
     * seeding padrao de chaveamento, sem logica extra.
     */
    private fun buildBracket(
        championship: Championship,
        orderedTeamIds: List<UUID>,
        actorId: UUID,
        req: TriggerDrawRequest,
        roundOffsetBase: Int,
    ): DrawResultDto {
        championship.knockoutRoundOffset = roundOffsetBase.toShort()
        championships.save(championship)

        val n = orderedTeamIds.size
        var bracketSize = 1
        while (bracketSize < n) bracketSize *= 2
        val byes = bracketSize - n
        val totalRounds = Integer.numberOfTrailingZeros(bracketSize)

        val slots: List<UUID?> = orderedTeamIds + List(byes) { null }

        var roundSize = bracketSize / 2
        for (round in 1..totalRounds) {
            for (pos in 0 until roundSize) {
                bracketEntries.save(
                    ChampionshipBracketEntry(championshipId = championship.id, round = round.toShort(), position = pos.toShort())
                )
            }
            roundSize /= 2
        }
        // Disputa de 3o lugar opcional: uma entrada extra no round da final (position=1,
        // ja que a final e sempre position=0), so faz sentido se houver semifinal de verdade.
        // Sem essa entrada, advance() nunca acha nada em (totalRounds, 1) e o resto do
        // mecanismo vira no-op sozinho — nao precisa checar thirdPlaceMatch em mais lugar nenhum.
        if (championship.thirdPlaceMatch && totalRounds >= 2) {
            bracketEntries.save(
                ChampionshipBracketEntry(championshipId = championship.id, round = totalRounds.toShort(), position = 1)
            )
        }

        var created = 0
        for (i in 0 until bracketSize / 2) {
            val home = slots[i]
            val away = slots[bracketSize - 1 - i]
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
                    scheduledAt = req.startDate.plus(Duration.ofDays(roundOffsetBase.toLong() * req.roundIntervalDays)),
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
                    // Bye no round 1: nao existe "perdedor" de verdade, entao ninguem cai na
                    // disputa de 3o lugar por essa via.
                    advance(championship.id, 1, i.toShort(), advancingTeam, loserTeamId = null)
                }
            }
        }

        events.publishEvent(ChampionshipKnockoutStartedEvent(championship.id))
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
        val entry = bracketEntries.findByMatchId(matchId) ?: return // nao e partida de chaveamento (ex: liga/grupo)
        val loserTeamId = listOfNotNull(entry.homeTeamId, entry.awayTeamId).firstOrNull { it != winnerTeamId }
        advance(championshipId, entry.round, entry.position, winnerTeamId, loserTeamId)
    }

    /**
     * Avanca o vencedor pra proxima rodada como sempre. Se essa transicao for a de
     * semifinal->final (unico lugar onde uma entrada extra em position=1 pode existir —
     * ver buildBracket), o perdedor cai na disputa de 3o lugar, com a mesma regra de
     * posicao par/impar do vencedor.
     */
    private fun advance(championshipId: UUID, fromRound: Short, fromPosition: Short, winnerTeamId: UUID, loserTeamId: UUID?) {
        val toRound = (fromRound + 1).toShort()
        val toPosition = (fromPosition / 2).toShort()
        // Sem entrada de destino = fromRound era a final, chaveamento acabou.
        val entry = bracketEntries.findByChampionshipIdAndRoundAndPosition(championshipId, toRound, toPosition) ?: return
        if (fromPosition % 2 == 0) entry.homeTeamId = winnerTeamId else entry.awayTeamId = winnerTeamId
        fillEntryIfReady(championshipId, entry, toRound)

        if (loserTeamId != null) {
            val thirdPlaceEntry = bracketEntries.findByChampionshipIdAndRoundAndPosition(championshipId, toRound, 1)
            if (thirdPlaceEntry != null) {
                if (fromPosition % 2 == 0) thirdPlaceEntry.homeTeamId = loserTeamId else thirdPlaceEntry.awayTeamId = loserTeamId
                fillEntryIfReady(championshipId, thirdPlaceEntry, toRound)
            }
        }
    }

    private fun fillEntryIfReady(championshipId: UUID, entry: ChampionshipBracketEntry, round: Short) {
        if (entry.homeTeamId != null && entry.awayTeamId != null && entry.matchId == null) {
            val championship = championships.findById(championshipId).orElseThrow { Errors.notFound("Campeonato") }
            val startDate = championship.drawStartDate ?: Instant.now()
            val interval = (championship.roundIntervalDays ?: 7).toLong()
            val roundOffsetBase = (championship.knockoutRoundOffset ?: 0).toLong()
            val scheduledAt = startDate.plus(Duration.ofDays((roundOffsetBase + round - 1) * interval))

            val match = matchService.createChampionshipMatch(
                championshipId = championshipId,
                sportId = championship.sportId,
                homeTeamId = entry.homeTeamId!!,
                awayTeamId = entry.awayTeamId!!,
                actorId = championship.createdBy,
                scheduledAt = scheduledAt,
                location = null,
                round = round,
                requiresWinner = true,
            )
            entry.matchId = match.id
        }
        bracketEntries.save(entry)
    }

    /** Chamado tanto pelo endpoint manual quanto (indiretamente) pelo listener automatico. */
    @Transactional
    fun startKnockoutPhase(championshipId: UUID, actorId: UUID): DrawResultDto {
        val championship = championships.findByIdAndDeletedAtIsNull(championshipId) ?: throw Errors.notFound("Campeonato")
        championshipService.requireStaff(championshipId, actorId)

        if (championship.format != ChampionshipFormat.GROUP_KNOCKOUT) {
            throw Errors.unprocessable("NOT_A_GROUP_KNOCKOUT_CHAMPIONSHIP", "Este campeonato nao tem fase de grupos.")
        }
        if (bracketEntries.existsByChampionshipId(championshipId)) {
            throw Errors.conflict("KNOCKOUT_ALREADY_STARTED", "A fase final ja foi gerada.")
        }
        if (!matches.existsByChampionshipIdAndGroupIndexIsNotNull(championshipId)) {
            throw Errors.conflict("GROUP_STAGE_NOT_DRAWN", "Sorteie a fase de grupos antes de iniciar o mata-mata.")
        }
        if (matches.countByChampionshipIdAndGroupIndexIsNotNullAndStatusNot(championshipId, MatchStatus.FINISHED) > 0) {
            throw Errors.conflict("GROUP_STAGE_NOT_FINISHED", "Ainda tem partida de fase de grupos nao finalizada.")
        }

        return buildKnockoutPhaseFromGroups(championship, actorId)
    }

    /**
     * Disparado pelo ChampionshipBracketListener a cada partida de grupo que termina —
     * so faz alguma coisa se autoStartKnockoutPhase estiver ligado e essa tiver sido
     * mesmo a ultima. REQUIRES_NEW pelo mesmo motivo de advanceFromMatch (AFTER_COMMIT).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    fun maybeStartKnockoutPhase(championshipId: UUID) {
        val championship = championships.findByIdAndDeletedAtIsNull(championshipId) ?: return
        if (championship.format != ChampionshipFormat.GROUP_KNOCKOUT || !championship.autoStartKnockoutPhase) return
        if (bracketEntries.existsByChampionshipId(championshipId)) return
        if (!matches.existsByChampionshipIdAndGroupIndexIsNotNull(championshipId)) return
        if (matches.countByChampionshipIdAndGroupIndexIsNotNullAndStatusNot(championshipId, MatchStatus.FINISHED) > 0) return

        buildKnockoutPhaseFromGroups(championship, championship.createdBy)
    }

    private fun buildKnockoutPhaseFromGroups(championship: Championship, actorId: UUID): DrawResultDto {
        val qualifiersPerGroup = championship.qualifiersPerGroup?.toInt() ?: 0
        val groupIndexes = teamEntries.findByChampionshipId(championship.id).mapNotNull { it.groupIndex }.distinct().sorted()

        // "Classificacao geral": junta os classificados de todos os grupos numa
        // lista so e reordena pelos mesmos criterios de desempate — 1o geral vai
        // pra posicao 0 (pega o bye se sobrar; ve buildBracket), ultimo pra ponta.
        val rankedTeamIds = groupIndexes
            .flatMap { g -> standingsInternal(championship.id, g).take(qualifiersPerGroup) }
            .sortedWith(
                compareByDescending<StandingsCalculator.Row> { it.points }
                    .thenByDescending { it.goalDiff }
                    .thenByDescending { it.goalsFor }
                    .thenBy { it.drawOrder }
            )
            .map { it.teamId }

        val groupMatches = matches.findByChampionshipIdOrderByScheduledAtDesc(championship.id).filter { it.groupIndex != null }
        val roundOffsetBase = groupMatches.maxOfOrNull { it.round?.toInt() ?: 0 } ?: 0

        val req = TriggerDrawRequest(
            startDate = championship.drawStartDate ?: Instant.now(),
            roundIntervalDays = (championship.roundIntervalDays ?: 7).toInt(),
        )
        return buildBracket(championship, rankedTeamIds, actorId, req, roundOffsetBase)
    }

    /**
     * LEAGUE trata o campeonato inteiro como um grupo implicito (groupIndex=0
     * na resposta, sem grupo de verdade). GROUP_KNOCKOUT continua uma tabela
     * por grupo sorteado. KNOCKOUT puro nao tem classificacao — so chaveamento.
     */
    @Transactional(readOnly = true)
    fun groupStandings(championshipId: UUID): List<GroupStandingsDto> {
        val championship = championships.findByIdAndDeletedAtIsNull(championshipId) ?: throw Errors.notFound("Campeonato")
        return when (championship.format) {
            ChampionshipFormat.KNOCKOUT ->
                throw Errors.unprocessable("NO_STANDINGS_FOR_FORMAT", "Campeonato mata-mata nao tem classificacao — veja o chaveamento.")
            ChampionshipFormat.LEAGUE ->
                listOf(GroupStandingsDto(groupIndex = 0, rows = toStandingRows(leagueStandingsInternal(championshipId))))
            ChampionshipFormat.GROUP_KNOCKOUT -> {
                val groupIndexes = teamEntries.findByChampionshipId(championshipId).mapNotNull { it.groupIndex }.distinct().sorted()
                groupIndexes.map { g -> GroupStandingsDto(groupIndex = g, rows = toStandingRows(standingsInternal(championshipId, g))) }
            }
        }
    }

    private fun toStandingRows(rows: List<StandingsCalculator.Row>): List<StandingRowDto> {
        val teamById = teams.findAllById(rows.map { it.teamId }).associateBy { it.id }
        return rows.map {
            StandingRowDto(
                teamId = it.teamId, teamName = teamById[it.teamId]?.name ?: "Equipe",
                played = it.played, won = it.won, drawn = it.drawn, lost = it.lost,
                goalsFor = it.goalsFor, goalsAgainst = it.goalsAgainst, goalDiff = it.goalDiff,
                points = it.points,
            )
        }
    }

    private fun standingsInternal(championshipId: UUID, groupIndex: Short): List<StandingsCalculator.Row> {
        val groupTeamEntries = teamEntries.findByChampionshipIdAndGroupIndex(championshipId, groupIndex)
        val finished = matches.findByChampionshipIdAndGroupIndexAndStatus(championshipId, groupIndex, MatchStatus.FINISHED)
        return StandingsCalculator.compute(groupTeamEntries, finished)
    }

    private fun leagueStandingsInternal(championshipId: UUID): List<StandingsCalculator.Row> {
        val acceptedEntries = teamEntries.findByChampionshipId(championshipId)
            .filter { it.status == ChampionshipTeamStatus.ACCEPTED && it.groupIndex == null }
        val finished = matches.findByChampionshipIdAndGroupIndexIsNullAndStatus(championshipId, MatchStatus.FINISHED)
        return StandingsCalculator.compute(acceptedEntries, finished)
    }

    @Transactional(readOnly = true)
    fun bracket(championshipId: UUID): BracketDto {
        val championship = championships.findByIdAndDeletedAtIsNull(championshipId) ?: throw Errors.notFound("Campeonato")
        if (championship.format != ChampionshipFormat.KNOCKOUT && championship.format != ChampionshipFormat.GROUP_KNOCKOUT) {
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
