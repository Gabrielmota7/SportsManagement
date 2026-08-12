package com.sportsapp.auth

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpStatus
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter
import java.util.UUID

@Component
class JwtAuthFilter(private val jwt: JwtService) : OncePerRequestFilter() {

    override fun doFilterInternal(
        request: HttpServletRequest,
        response: HttpServletResponse,
        chain: FilterChain,
    ) {
        val header = request.getHeader("Authorization")
        if (header != null && header.startsWith("Bearer ")) {
            jwt.parseUserId(header.removePrefix("Bearer ").trim())?.let { userId ->
                SecurityContextHolder.getContext().authentication =
                    UsernamePasswordAuthenticationToken(userId, null, emptyList())
            }
        }
        chain.doFilter(request, response)
    }
}

@Configuration
class SecurityConfig(private val jwtAuthFilter: JwtAuthFilter) {

    /** BCrypt: unico hash de senha usado no app (register + reset). */
    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun filterChain(http: HttpSecurity): SecurityFilterChain = http
        // API stateless com Bearer token: CSRF nao se aplica.
        // ATENCAO: se a versao web usar cookie para o refresh token,
        // CSRF volta a ser obrigatorio naquele endpoint.
        .csrf { it.disable() }
        .cors { }
        .httpBasic { it.disable() }
        .formLogin { it.disable() }
        .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
        .authorizeHttpRequests {
            it.requestMatchers(
                "/api/v1/auth/google", "/api/v1/auth/refresh",
                "/api/v1/auth/register", "/api/v1/auth/login",
                "/api/v1/auth/password-reset/request", "/api/v1/auth/password-reset/confirm",
                "/api/v1/auth/email/verify",
              ).permitAll()
              .requestMatchers("/actuator/health").permitAll()
              .anyRequest().authenticated()
        }
        .exceptionHandling { ex ->
            ex.authenticationEntryPoint { _, res, _ ->
                res.status = HttpStatus.UNAUTHORIZED.value()
                res.contentType = "application/problem+json"
                res.writer.write("""{"title":"Nao autenticado","status":401,"code":"UNAUTHENTICATED"}""")
            }
        }
        .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter::class.java)
        .build()
}

/** Id do usuario autenticado. Nunca confie em id vindo do body ou da query. */
object CurrentUser {
    fun id(): UUID = SecurityContextHolder.getContext().authentication?.principal as? UUID
        ?: throw IllegalStateException("Rota autenticada sem principal")
}
