package com.sportsapp.team

import com.sportsapp.team.domain.*
import jakarta.persistence.LockModeType
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.UUID

interface TeamRepository : JpaRepository<Team, UUID> {
    fun findByIdAndDeletedAtIsNull(id: UUID): Team?

    /** Time temporario de campeonato nao conta pro limite de equipes do plano do dono. */
    fun countByOwnerUserIdAndDeletedAtIsNullAndIsTemporaryFalse(ownerUserId: UUID): Long

    /**
     * Substring case-insensitive no nome. `q` ja vem com % / _ escapados.
     * Time temporario de campeonato nunca aparece (nao e um time "de verdade" pra convidar).
     * `sportId` nulo = sem filtro de esporte.
     */
    @Query(
        "select t from Team t where t.deletedAt is null and t.isTemporary = false " +
            "and lower(t.name) like lower(concat('%', :q, '%')) escape '\\' " +
            "and (:sportId is null or t.sportId = :sportId) order by t.name"
    )
    fun search(@Param("q") q: String, @Param("sportId") sportId: Short?, pageable: Pageable): List<Team>
}

interface TeamMemberRepository : JpaRepository<TeamMember, UUID> {
    fun findByTeamIdAndUserId(teamId: UUID, userId: UUID): TeamMember?
    fun findByTeamIdAndStatus(teamId: UUID, status: MembershipStatus): List<TeamMember>
    fun countByTeamIdAndStatus(teamId: UUID, status: MembershipStatus): Long

    /** Times de um usuario — base da aba "Meus times" e da agenda unificada. */
    fun findByUserIdAndStatus(userId: UUID, status: MembershipStatus): List<TeamMember>
    fun existsByTeamIdAndJerseyNumberAndStatus(
        teamId: UUID, jerseyNumber: Short, status: MembershipStatus,
    ): Boolean

    /** Quantos times a pessoa e comissao tecnica hoje — base do limite de 3 (ver TeamService.requireCoachSlotAvailable). */
    fun countByUserIdAndStatusAndRoleIn(
        userId: UUID, status: MembershipStatus, roles: List<TeamMemberRole>,
    ): Long
}

interface TeamInviteRepository : JpaRepository<TeamInvite, UUID> {

    /**
     * Trava a linha ate o fim da transacao. Sem isso, dois atletas clicando
     * no mesmo link ao mesmo tempo estouram o max_uses (race condition classica).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from TeamInvite i where i.tokenHash = :hash")
    fun findByTokenHashForUpdate(@Param("hash") hash: ByteArray): TeamInvite?

    /** Leitura simples pro preview do convite — sem lock, nao consome o token. */
    fun findByTokenHash(hash: ByteArray): TeamInvite?

    @Query("update TeamInvite i set i.revokedAt = :now where i.teamId = :teamId and i.revokedAt is null")
    @org.springframework.data.jpa.repository.Modifying
    fun revokeAllForTeam(@Param("teamId") teamId: UUID, @Param("now") now: Instant): Int
}

interface TeamInviteRedemptionRepository : JpaRepository<TeamInviteRedemption, RedemptionId>

interface TeamAchievementRepository : JpaRepository<TeamAchievement, UUID> {
    fun findByTeamIdOrderByPlacementAsc(teamId: UUID): List<TeamAchievement>
    fun findByChampionshipIdAndTeamId(championshipId: UUID, teamId: UUID): TeamAchievement?
}
