package com.sportsapp.common

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

interface PushSender {
    fun send(fcmToken: String, title: String, body: String)
}

/**
 * Stub: nao envia nada de verdade, so loga. Troca pra Firebase Admin SDK (ou
 * outro provedor) e implementar essa interface e trocar o bean — zero
 * mudanca em quem chama. Mesmo padrao do LoggingEmailSender.
 */
@Component
class LoggingPushSender : PushSender {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(fcmToken: String, title: String, body: String) {
        log.info("PUSH (stub, ninguem recebe de verdade) token={} title={}\n{}", fcmToken, title, body)
    }
}
