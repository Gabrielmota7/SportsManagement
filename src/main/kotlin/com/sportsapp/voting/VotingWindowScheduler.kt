package com.sportsapp.voting

import com.sportsapp.match.MatchRepository
import com.sportsapp.match.domain.VotingStatus
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Component
class VotingWindowScheduler(private val matches: MatchRepository) {

    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(fixedDelayString = "PT5M")
    @SchedulerLock(name = "close-expired-voting-windows", lockAtLeastFor = "PT1M", lockAtMostFor = "PT4M")
    @Transactional
    fun closeExpiredWindows() {
        val expired = matches.findByVotingStatusAndVotingClosesAtBefore(VotingStatus.OPEN, Instant.now())
        if (expired.isEmpty()) return

        expired.forEach { it.votingStatus = VotingStatus.CLOSED }
        matches.saveAll(expired)
        log.info("Fechou a votacao de {} partida(s) com janela vencida.", expired.size)
    }
}
