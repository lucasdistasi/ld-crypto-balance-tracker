package com.distasilucas.cryptobalancetracker.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "external")
data class ExternalServicesProperties(
    val ldCryptoService: ServiceUrl = ServiceUrl(),
    val ldTransactionService: ServiceUrl = ServiceUrl(),
) {

    data class ServiceUrl(
        val url: String = ""
    )
}
