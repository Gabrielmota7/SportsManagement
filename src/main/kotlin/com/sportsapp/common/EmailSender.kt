package com.sportsapp.common

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

interface EmailSender {
    fun send(to: String, subject: String, body: String)
}

/**
 * Stub: nao envia nada de verdade, so loga. Troca de provedor (SES, SendGrid,
 * Resend, SMTP...) e implementar essa interface e trocar o bean — zero
 * mudanca em quem chama.
 */
@Component
class LoggingEmailSender : EmailSender {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(to: String, subject: String, body: String) {
        log.info("EMAIL (stub, ninguem recebe de verdade) to={} subject={}\n{}", to, subject, body)
    }
}
