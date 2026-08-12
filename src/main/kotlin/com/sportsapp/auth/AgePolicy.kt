package com.sportsapp.auth

import com.sportsapp.common.AppProperties
import com.sportsapp.common.Errors
import org.springframework.stereotype.Component
import java.time.Clock
import java.time.LocalDate
import java.time.Period

/**
 * Gate de idade minima.
 *
 * Decisao de produto (ago/2026): 16 anos. Categorias de base (Sub-15 e abaixo)
 * estao desativadas em `age_categories`. Motivo: LGPD Art. 14 exige consentimento
 * parental especifico para menores de 12, e o Google SSO nao permite contas
 * abaixo de 13 anos — nao ha caminho legitimo para cadastrar essas idades hoje.
 *
 * Reativar base exige: fluxo de responsavel, perfis gerenciados sem login,
 * e revisao juridica. Nao e so mudar este numero.
 */
@Component
class AgePolicy(
    private val props: AppProperties,
    private val clock: Clock = Clock.systemUTC(),
) {
    val minimumAge: Int get() = props.rules.minimumAgeYears

    fun ageOn(birthDate: LocalDate): Int =
        Period.between(birthDate, LocalDate.now(clock)).years

    fun requireEligible(birthDate: LocalDate) {
        val today = LocalDate.now(clock)
        if (birthDate.isAfter(today)) {
            throw Errors.unprocessable("INVALID_BIRTH_DATE", "Data de nascimento invalida.")
        }
        val age = ageOn(birthDate)
        if (age < minimumAge) {
            throw Errors.forbidden(
                "MINIMUM_AGE_NOT_MET",
                "A plataforma esta disponivel apenas para maiores de $minimumAge anos.",
                mapOf("minimumAge" to minimumAge),
            )
        }
    }
}
