package com.sportsapp.catalog

import jakarta.persistence.*
import org.springframework.data.jpa.repository.JpaRepository

@Entity @Table(name = "sports")
class Sport(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Short? = null,
    @Column(nullable = false, unique = true) var code: String = "",
    @Column(nullable = false) var name: String = "",
    @Column(name = "requires_team", nullable = false) var requiresTeam: Boolean = true,
    @Column(name = "default_squad_size") var defaultSquadSize: Short? = null,
    @Column(name = "is_active", nullable = false) var isActive: Boolean = true,
)

@Entity @Table(name = "sport_positions")
class SportPosition(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Int? = null,
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "sport_id") var sport: Sport? = null,
    @Column(nullable = false) var code: String = "",
    @Column(nullable = false) var name: String = "",
)

@Entity @Table(name = "age_categories")
class AgeCategory(
    @Id var code: String = "",
    @Column(nullable = false) var label: String = "",
    @Column(name = "min_age") var minAge: Short? = null,
    @Column(name = "max_age") var maxAge: Short? = null,
    @Column(name = "is_active", nullable = false) var isActive: Boolean = true,
)

interface SportRepository : JpaRepository<Sport, Short> {
    fun findByCodeAndIsActiveTrue(code: String): Sport?
}

interface SportPositionRepository : JpaRepository<SportPosition, Int> {
    fun findBySportIdAndCode(sportId: Short, code: String): SportPosition?
}

interface AgeCategoryRepository : JpaRepository<AgeCategory, String> {
    fun findByCodeAndIsActiveTrue(code: String): AgeCategory?
}
