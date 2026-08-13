package com.sportsapp.catalog

import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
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

enum class StatDataType { INTEGER, DECIMAL, PERCENTAGE }
enum class StatAggregation { SUM, AVG, MAX }

@Entity @Table(name = "stat_definitions")
class StatDefinition(
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) var id: Int? = null,
    @Column(name = "sport_id", nullable = false) var sportId: Short = 0,
    @Column(nullable = false) var code: String = "",
    @Column(nullable = false) var label: String = "",
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "data_type", nullable = false) var dataType: StatDataType = StatDataType.INTEGER,
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false) var aggregation: StatAggregation = StatAggregation.SUM,
    @Column(name = "higher_is_better", nullable = false) var higherIsBetter: Boolean = true,
    @Column(name = "is_rankable", nullable = false) var isRankable: Boolean = true,
    @Column(name = "sort_order", nullable = false) var sortOrder: Short = 0,
)

interface SportRepository : JpaRepository<Sport, Short> {
    fun findByCodeAndIsActiveTrue(code: String): Sport?
    fun findByIsActiveTrueOrderByName(): List<Sport>
}

interface SportPositionRepository : JpaRepository<SportPosition, Int> {
    fun findBySportIdAndCode(sportId: Short, code: String): SportPosition?
}

interface AgeCategoryRepository : JpaRepository<AgeCategory, String> {
    fun findByCodeAndIsActiveTrue(code: String): AgeCategory?
    fun findByIsActiveTrueOrderByLabel(): List<AgeCategory>
}

interface StatDefinitionRepository : JpaRepository<StatDefinition, Int> {
    fun findBySportIdOrderBySortOrder(sportId: Short): List<StatDefinition>
    fun findBySportIdAndCode(sportId: Short, code: String): StatDefinition?
}
