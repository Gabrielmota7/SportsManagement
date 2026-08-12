package com.sportsapp.common

import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.net.URI

/**
 * Erro de negocio com codigo estavel. O cliente ramifica por [code],
 * nunca pela mensagem — mensagens mudam, codigos nao.
 */
open class ApiException(
    val status: HttpStatus,
    val code: String,
    override val message: String,
    val extras: Map<String, Any?> = emptyMap(),
) : RuntimeException(message)

object Errors {
    fun notFound(what: String) =
        ApiException(HttpStatus.NOT_FOUND, "NOT_FOUND", "$what nao encontrado.")

    fun forbidden(code: String, msg: String, extras: Map<String, Any?> = emptyMap()) =
        ApiException(HttpStatus.FORBIDDEN, code, msg, extras)

    fun conflict(code: String, msg: String, extras: Map<String, Any?> = emptyMap()) =
        ApiException(HttpStatus.CONFLICT, code, msg, extras)

    fun unprocessable(code: String, msg: String) =
        ApiException(HttpStatus.UNPROCESSABLE_ENTITY, code, msg)

    fun unauthorized(code: String, msg: String) =
        ApiException(HttpStatus.UNAUTHORIZED, code, msg)
}

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(ApiException::class)
    fun handleApi(ex: ApiException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(ex.status, ex.message).apply {
            type = URI.create("https://api.sportsapp.com/problems/" + ex.code.lowercase().replace('_', '-'))
            setProperty("code", ex.code)
            ex.extras.forEach { (k, v) -> setProperty(k, v) }
        }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Dados invalidos.").apply {
            setProperty("code", "VALIDATION_FAILED")
            setProperty("fields", ex.bindingResult.fieldErrors.associate { it.field to it.defaultMessage })
        }

    @ExceptionHandler(Exception::class)
    fun handleUnexpected(ex: Exception): ProblemDetail {
        // Detalhe fica no log, nunca na resposta.
        log.error("Erro nao tratado", ex)
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno.")
            .apply { setProperty("code", "INTERNAL_ERROR") }
    }
}
